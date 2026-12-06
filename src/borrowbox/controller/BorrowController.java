package borrowbox.controller;

import borrowbox.model.*;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;
import borrowbox.service.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coordinates the end-to-end borrowing workflow: requests, approvals, handover verification, and returns.
 */
public class BorrowController {
    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final StudentRepository studentRepo;
    private final AvailabilityService availabilityService;
    private final HandoverService handoverService;
    private final ReturnManagementService returnService;
    private final NotificationService notificationService;
    private AgreementService agreementService;
    private BorrowingEligibilityService eligibilityService;

    public BorrowController(TransactionRepository txRepo, ItemRepository itemRepo,
                            StudentRepository studentRepo, AvailabilityService availabilityService,
                            HandoverService handoverService, ReturnManagementService returnService,
                            NotificationService notificationService) {
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.studentRepo = studentRepo;
        this.availabilityService = availabilityService;
        this.handoverService = handoverService;
        this.returnService = returnService;
        this.notificationService = notificationService;
    }

    public void setAgreementService(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    public void setEligibilityService(BorrowingEligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    public synchronized BorrowRequest submitBorrowRequest(Student borrower, Item item,
                                                          LocalDate startDate, LocalDate endDate,
                                                          String purposeNote)
            throws InvalidBorrowRequestException, ItemUnavailableException, ReturnDateException {

        if (borrower == null) {
            throw new InvalidBorrowRequestException("Your account is currently not eligible to borrow items.");
        }
        if (eligibilityService != null) {
            Enums.BorrowingEligibility elig = eligibilityService.recalculateForStudent(borrower.getId());
            if (elig == Enums.BorrowingEligibility.RESTRICTED) {
                throw new InvalidBorrowRequestException(eligibilityService.buildRestrictionExplanation(borrower));
            }
        }
        if (!borrower.canBorrowItems()) {
            throw new InvalidBorrowRequestException("Your account is currently not eligible to borrow items.");
        }
        if (item == null) {
            throw new ItemUnavailableException("Selected item does not exist.");
        }
        if (borrower.getId().equals(item.getOwnerId())) {
            throw new InvalidBorrowRequestException("You cannot borrow your own listed item.");
        }
        if (!item.isAvailable()) {
            throw new ItemUnavailableException("This item is currently marked unavailable by the owner.");
        }
        if (startDate == null || endDate == null) {
            throw new ReturnDateException("Please select valid start and return dates.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new ReturnDateException("Start date cannot be in the past.");
        }
        if (endDate.isBefore(startDate)) {
            throw new ReturnDateException("Return date cannot be earlier than the pickup date.");
        }
        long durationDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (durationDays > item.getMaxBorrowDays()) {
            throw new ReturnDateException("Requested duration (" + durationDays
                    + " days) exceeds owner's limit of " + item.getMaxBorrowDays() + " days.");
        }

        // Prevent duplicate pending requests from the same borrower for the same item
        boolean duplicatePending = txRepo.getRequests().stream().anyMatch(r ->
                r.getItemId().equals(item.getId())
                        && r.getBorrowerId().equals(borrower.getId())
                        && r.getStatus() == Enums.BorrowStatus.PENDING);
        if (duplicatePending) {
            throw new InvalidBorrowRequestException("You already have a pending request for this item.");
        }

        // Check configurable simultaneous borrowing limit
        long activeCount = getActiveBorrowingsForBorrower(borrower.getId()).size();
        int maxLimit = txRepo.getMaxSimultaneousBorrowings();
        if (activeCount >= maxLimit) {
            throw new InvalidBorrowRequestException("Borrowing limit reached (" + activeCount + "/" + maxLimit
                    + " simultaneous borrowings). Please return an active item first.");
        }

        // Prevent overlapping bookings
        if (!availabilityService.isItemAvailableForRange(item, startDate, endDate)) {
            LocalDate earliest = availabilityService.getEarliestAvailableDate(item);
            throw new ItemUnavailableException("Item is reserved or blocked during the selected dates. Earliest available: "
                    + (earliest != null ? earliest : "Unknown"));
        }

        BorrowRequest req = new BorrowRequest(
                "REQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                item.getId(),
                item.getName(),
                borrower.getId(),
                borrower.getFullName(),
                item.getOwnerId(),
                item.getOwnerName(),
                startDate,
                endDate,
                purposeNote == null ? "" : purposeNote.trim()
        );
        txRepo.addRequest(req);

        notificationService.sendToUserId(item.getOwnerId(), Enums.NotificationType.BORROW_REQUEST,
                "New Borrow Request",
                borrower.getFullName() + " requested \"" + item.getName() + "\" (" + startDate + " to " + endDate + ").",
                req.getId());
        return req;
    }

    public synchronized BorrowTransaction approveRequest(String requestId, String ownerId,
                                                         LocalDate confirmedDueDate, String pickupLocation,
                                                         String note)
            throws InvalidBorrowRequestException, ItemUnavailableException, ReturnDateException {

        BorrowRequest req = txRepo.findRequestById(requestId)
                .orElseThrow(() -> new InvalidBorrowRequestException("Borrow request not found."));
        if (!ownerId.equals(req.getOwnerId())) {
            throw new InvalidBorrowRequestException("Only the item owner can approve this request.");
        }
        if (req.getStatus() != Enums.BorrowStatus.PENDING) {
            throw new InvalidBorrowRequestException("This request has already been processed.");
        }
        Item item = itemRepo.findById(req.getItemId())
                .orElseThrow(() -> new ItemUnavailableException("Item no longer exists."));

        LocalDate dueDate = confirmedDueDate != null ? confirmedDueDate : req.getRequestedEndDate();
        if (dueDate.isBefore(req.getRequestedStartDate())) {
            throw new ReturnDateException("Due date cannot be before the pickup date.");
        }
        if (!availabilityService.isItemAvailableForRange(item, req.getRequestedStartDate(), dueDate)) {
            throw new ItemUnavailableException("Dates overlap an existing confirmed reservation.");
        }

        req.setStatus(Enums.BorrowStatus.ACCEPTED);
        req.setRequestedEndDate(dueDate);
        req.setPickupLocation(pickupLocation == null || pickupLocation.isBlank() ? "Main Campus Library" : pickupLocation.trim());
        req.setDecisionNote(note == null ? "" : note.trim());

        BorrowTransaction tx = new BorrowTransaction();
        tx.setId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setRequestId(req.getId());
        tx.setItemId(item.getId());
        tx.setItemName(item.getName());
        tx.setBorrowerId(req.getBorrowerId());
        tx.setBorrowerName(req.getBorrowerName());
        tx.setOwnerId(req.getOwnerId());
        tx.setOwnerName(req.getOwnerName());
        tx.setStartDate(req.getRequestedStartDate());
        tx.setDueDate(dueDate);
        tx.setStatus(Enums.BorrowStatus.ACCEPTED);
        tx.setPickupLocation(req.getPickupLocation());
        tx.setHandoverCode(handoverService.generateVerificationCode());
        tx.setOriginalDueDate(dueDate);
        tx.setReturnNotes("");

        txRepo.saveRequests();
        txRepo.addTransaction(tx);

        if (agreementService != null) {
            agreementService.createAgreementForTransaction(tx, item);
        } else {
            tx.setAgreementAccepted(true);
            txRepo.saveTransactions();
        }

        Student borrower = studentRepo.findStudentById(req.getBorrowerId()).orElse(null);
        if (borrower != null) {
            borrower.setTotalBorrowed(borrower.getTotalBorrowed() + 1);
            studentRepo.saveStudent(borrower);
            notificationService.send(borrower, Enums.NotificationType.REQUEST_APPROVED,
                    "Request Approved",
                    "Your request for \"" + item.getName() + "\" was approved. Pickup: " + tx.getPickupLocation()
                            + " | Code: " + tx.getHandoverCode(),
                    tx.getId());
        }
        return tx;
    }

    public synchronized void rejectRequest(String requestId, String ownerId, String reason) {
        BorrowRequest req = txRepo.findRequestById(requestId).orElse(null);
        if (req == null || !ownerId.equals(req.getOwnerId()) || req.getStatus() != Enums.BorrowStatus.PENDING) {
            return;
        }
        req.setStatus(Enums.BorrowStatus.REJECTED);
        req.setDecisionNote(reason == null ? "Declined by owner." : reason.trim());
        txRepo.saveRequests();

        notificationService.sendToUserId(req.getBorrowerId(), Enums.NotificationType.REQUEST_REJECTED,
                "Request Declined",
                "Your request for \"" + req.getItemName() + "\" was declined. " + req.getDecisionNote(),
                req.getId());
    }

    public synchronized void cancelRequest(String requestId, String borrowerId) {
        BorrowRequest req = txRepo.findRequestById(requestId).orElse(null);
        if (req == null || !borrowerId.equals(req.getBorrowerId()) || req.getStatus() != Enums.BorrowStatus.PENDING) {
            return;
        }
        req.setStatus(Enums.BorrowStatus.CANCELLED);
        txRepo.saveRequests();
    }

    public boolean verifyHandover(String transactionId, String userId, String code) {
        return handoverService.confirmHandover(transactionId, userId, code);
    }

    public boolean requestReturn(String transactionId, String borrowerId, String notes) {
        return returnService.requestReturn(transactionId, borrowerId, notes);
    }

    public boolean confirmReturn(String transactionId, String ownerId, String notes) {
        return returnService.confirmReturn(transactionId, ownerId, notes);
    }

    public List<BorrowRequest> getIncomingRequests(String ownerId) {
        return txRepo.getRequests().stream()
                .filter(r -> ownerId.equals(r.getOwnerId()))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
    }

    public List<BorrowRequest> getOutgoingRequests(String borrowerId) {
        return txRepo.getRequests().stream()
                .filter(r -> borrowerId.equals(r.getBorrowerId()))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
    }

    public List<BorrowTransaction> getActiveBorrowingsForBorrower(String borrowerId) {
        returnService.refreshOverdueStatuses();
        return txRepo.getTransactions().stream()
                .filter(tx -> borrowerId.equals(tx.getBorrowerId()))
                .filter(tx -> tx.getStatus() == Enums.BorrowStatus.ACCEPTED
                        || tx.getStatus() == Enums.BorrowStatus.BORROWED
                        || tx.getStatus() == Enums.BorrowStatus.RETURN_REQUESTED
                        || tx.getStatus() == Enums.BorrowStatus.OVERDUE)
                .collect(Collectors.toList());
    }

    public List<BorrowTransaction> getLendingTransactionsForOwner(String ownerId) {
        returnService.refreshOverdueStatuses();
        return txRepo.getTransactions().stream()
                .filter(tx -> ownerId.equals(tx.getOwnerId()))
                .sorted((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()))
                .collect(Collectors.toList());
    }

    public List<BorrowTransaction> getAllHistoryForStudent(String studentId) {
        returnService.refreshOverdueStatuses();
        return txRepo.getTransactions().stream()
                .filter(tx -> studentId.equals(tx.getBorrowerId()) || studentId.equals(tx.getOwnerId()))
                .sorted((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()))
                .collect(Collectors.toList());
    }

    public int getMaxSimultaneousBorrowings() {
        return txRepo.getMaxSimultaneousBorrowings();
    }
}
