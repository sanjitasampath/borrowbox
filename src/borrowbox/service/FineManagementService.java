package borrowbox.service;

import borrowbox.model.*;
import borrowbox.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages Lost Item reporting, automatic late-return fines, compensation calculation, and fine statuses.
 */
public class FineManagementService {
    private final FineRepository fineRepo;
    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final AgreementRepository agreementRepo;
    private final CompensationService compensationService;
    private final TrustScoreService trustScoreService;
    private final CaseNotificationService caseNotificationService;

    public FineManagementService(FineRepository fineRepo, TransactionRepository txRepo,
                                 ItemRepository itemRepo, AgreementRepository agreementRepo,
                                 CompensationService compensationService, TrustScoreService trustScoreService,
                                 CaseNotificationService caseNotificationService) {
        this.fineRepo = fineRepo;
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.agreementRepo = agreementRepo;
        this.compensationService = compensationService;
        this.trustScoreService = trustScoreService;
        this.caseNotificationService = caseNotificationService;
    }

    public synchronized LostItemReport reportLostItem(String transactionId, String borrowerId,
                                                      String description, LocalDate incidentDate) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Borrowing transaction not found."));
        if (!borrowerId.equals(tx.getBorrowerId())) {
            throw new SecurityException("Only the borrower can report this borrowed item as lost.");
        }
        if (tx.getStatus() != Enums.BorrowStatus.BORROWED
                && tx.getStatus() != Enums.BorrowStatus.OVERDUE
                && tx.getStatus() != Enums.BorrowStatus.RETURN_REQUESTED) {
            throw new IllegalStateException("Only active borrowed items can be reported lost.");
        }
        if (description == null || description.trim().length() < 8) {
            throw new IllegalArgumentException("Please describe how the item was lost (at least 8 characters).");
        }
        boolean alreadyReported = fineRepo.getLostItemReports().stream()
                .anyMatch(r -> transactionId.equals(r.getTransactionId()));
        if (alreadyReported) {
            throw new IllegalStateException("A lost item report already exists for this transaction.");
        }

        Item item = itemRepo.findById(tx.getItemId()).orElse(null);
        double calculatedComp;
        String breakdown;
        Optional<BorrowingAgreement> agOpt = agreementRepo.findByTransactionId(tx.getId());
        if (agOpt.isPresent()) {
            BorrowingAgreement ag = agOpt.get();
            calculatedComp = ag.getProposedLostCompensation();
            breakdown = String.format("Per Agreement %s: Max(Cat Min ₹%.2f, Declared ₹%.2f) = ₹%.2f",
                    ag.getAgreementId(), ag.getCategoryMinimumCompensation(),
                    ag.getDeclaredReplacementValue(), calculatedComp);
        } else {
            calculatedComp = compensationService.calculateLostItemCompensation(item);
            breakdown = item != null ? compensationService.explainLostItemCompensation(item) : "Default ₹100.00";
        }

        LostItemReport report = new LostItemReport();
        report.setReportId("LIR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        report.setTransactionId(tx.getId());
        report.setItemId(tx.getItemId());
        report.setItemName(tx.getItemName());
        report.setBorrowerId(tx.getBorrowerId());
        report.setBorrowerName(tx.getBorrowerName());
        report.setLenderId(tx.getOwnerId());
        report.setLenderName(tx.getOwnerName());
        report.setDescription(description.trim());
        report.setIncidentDate(incidentDate != null ? incidentDate : LocalDate.now());
        report.setStatus(Enums.LostIncidentStatus.REPORTED);
        report.setCalculatedCompensation(calculatedComp);
        report.setCalculationBreakdown(breakdown);
        fineRepo.addLostItemReport(report);

        tx.setStatus(Enums.BorrowStatus.LOST);
        tx.setReturnNotes("Reported lost by borrower: " + report.getReportId());
        tx.setUpdatedAt(LocalDateTime.now());
        txRepo.saveTransactions();

        if (item != null) {
            item.setAvailable(false);
            itemRepo.saveItem(item);
        }

        caseNotificationService.notifyItemReportedLost(
                tx.getOwnerId(), tx.getBorrowerName(), tx.getItemName(), report.getReportId());
        return report;
    }

    public synchronized Fine lenderConfirmLostItem(String reportId, String lenderId, String note) {
        LostItemReport report = fineRepo.findLostReportById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Lost item report not found."));
        if (!lenderId.equals(report.getLenderId())) {
            throw new SecurityException("Only the original lender can confirm this lost item report.");
        }
        if (report.getStatus() == Enums.LostIncidentStatus.OWNER_CONFIRMED && !report.getLinkedFineId().isBlank()) {
            return fineRepo.findFineById(report.getLinkedFineId()).orElse(null);
        }

        report.setStatus(Enums.LostIncidentStatus.OWNER_CONFIRMED);
        report.setLenderNote(note == null ? "Confirmed lost report; compensation assessment issued." : note.trim());

        Fine fine = createFineIfNotDuplicate(
                report.getTransactionId(),
                report.getItemId(),
                report.getItemName(),
                report.getBorrowerId(),
                report.getBorrowerName(),
                report.getLenderId(),
                report.getLenderName(),
                Enums.FineCategory.LOST_ITEM,
                report.getCalculatedCompensation(),
                report.getCalculationBreakdown(),
                Enums.FineStatus.PENDING,
                "",
                report.getReportId(),
                "Lost item confirmed by lender."
        );

        report.setLinkedFineId(fine.getFineId());
        fineRepo.saveLostItemReports();

        trustScoreService.recordIncidentDeduction(
                report.getBorrowerId(),
                report.getTransactionId(),
                report.getReportId(),
                TrustScoreService.POINTS_CONFIRMED_LOST,
                "Confirmed lost item: " + report.getItemName()
        );
        return fine;
    }

    public synchronized void lenderDisputeLostItem(String reportId, String lenderId, String reason) {
        LostItemReport report = fineRepo.findLostReportById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Lost item report not found."));
        if (!lenderId.equals(report.getLenderId())) {
            throw new SecurityException("Only the original lender can dispute this report.");
        }
        report.setStatus(Enums.LostIncidentStatus.DISPUTED);
        report.setLenderNote(reason == null ? "Disputed by lender — escalated for review." : reason.trim());
        fineRepo.saveLostItemReports();
    }

    public synchronized Optional<Fine> issueLateReturnFineIfApplicable(BorrowTransaction tx) {
        if (tx == null || tx.getDueDate() == null) return Optional.empty();
        LocalDate returnedOn = tx.getActualReturnDate() != null ? tx.getActualReturnDate() : LocalDate.now();
        long overdueDays = compensationService.calculateOverdueDays(tx.getDueDate(), returnedOn, tx.isReturnDateExtended());
        if (overdueDays <= 0) {
            return Optional.empty();
        }
        double fee = compensationService.calculateLateReturnFine(overdueDays);
        if (fee <= 0) return Optional.empty();

        // Check duplicate late fine for same transaction
        Optional<Fine> existing = fineRepo.getAllFines().stream()
                .filter(f -> tx.getId().equals(f.getTransactionId()) && f.getCategory() == Enums.FineCategory.LATE_RETURN)
                .findFirst();
        if (existing.isPresent()) return existing;

        String breakdown = compensationService.explainLateReturnFine(overdueDays);
        Fine fine = createFineIfNotDuplicate(
                tx.getId(), tx.getItemId(), tx.getItemName(),
                tx.getBorrowerId(), tx.getBorrowerName(),
                tx.getOwnerId(), tx.getOwnerName(),
                Enums.FineCategory.LATE_RETURN,
                fee, breakdown,
                Enums.FineStatus.PENDING,
                "", "", "Automatic late-return fine"
        );
        return Optional.of(fine);
    }

    public synchronized Fine createFineIfNotDuplicate(String transactionId, String itemId, String itemName,
                                                      String borrowerId, String borrowerName,
                                                      String lenderId, String lenderName,
                                                      Enums.FineCategory category, double amount,
                                                      String breakdown, Enums.FineStatus initialStatus,
                                                      String relatedCaseId, String relatedReportId,
                                                      String adminNote) {
        if (amount < 0) throw new IllegalArgumentException("Fine amount cannot be negative.");

        Optional<Fine> existing = fineRepo.getAllFines().stream()
                .filter(f -> transactionId.equals(f.getTransactionId())
                        && f.getCategory() == category
                        && ((relatedCaseId != null && !relatedCaseId.isBlank() && relatedCaseId.equals(f.getRelatedCaseId()))
                            || (relatedReportId != null && !relatedReportId.isBlank() && relatedReportId.equals(f.getRelatedReportId()))
                            || (category == Enums.FineCategory.LATE_RETURN)))
                .findFirst();
        if (existing.isPresent()) {
            return existing.get();
        }

        Fine fine = new Fine();
        fine.setFineId("FIN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        fine.setTransactionId(transactionId);
        fine.setItemId(itemId);
        fine.setItemName(itemName);
        fine.setBorrowerId(borrowerId);
        fine.setBorrowerName(borrowerName);
        fine.setLenderId(lenderId);
        fine.setLenderName(lenderName);
        fine.setCategory(category);
        fine.setAmount(amount);
        fine.setCalculationBreakdown(breakdown == null ? "" : breakdown);
        fine.setIssuedDate(LocalDate.now());
        fine.setPaymentDeadline(LocalDate.now().plusDays(7));
        fine.setStatus(initialStatus != null ? initialStatus : Enums.FineStatus.PENDING);
        fine.setRelatedCaseId(relatedCaseId);
        fine.setRelatedReportId(relatedReportId);
        fine.setAdminNote(adminNote);
        fineRepo.addFine(fine);

        caseNotificationService.notifyFineIssued(
                borrowerId, itemName, fine.getFineId(), fine.getAmount(), category.getLabel());
        return fine;
    }

    public synchronized void adminUpdateFine(String fineId, Enums.FineStatus newStatus, double newAmount, String note) {
        Fine fine = fineRepo.findFineById(fineId)
                .orElseThrow(() -> new IllegalArgumentException("Fine not found: " + fineId));
        if (newAmount < 0) throw new IllegalArgumentException("Fine amount cannot be negative.");
        fine.setAmount(newAmount);
        fine.setStatus(newStatus);
        if (note != null && !note.isBlank()) {
            fine.setAdminNote(note.trim());
        }
        fine.setUpdatedAt(LocalDateTime.now());
        fineRepo.saveFines();
    }

    public List<Fine> getFinesForBorrower(String borrowerId) {
        return fineRepo.getAllFines().stream()
                .filter(f -> borrowerId.equals(f.getBorrowerId()))
                .toList();
    }

    public List<Fine> getFinesForLender(String lenderId) {
        return fineRepo.getAllFines().stream()
                .filter(f -> lenderId.equals(f.getLenderId()))
                .toList();
    }

    public List<Fine> getAllFines() {
        return fineRepo.getAllFines();
    }

    public List<LostItemReport> getLostReportsForLender(String lenderId) {
        return fineRepo.getLostItemReports().stream()
                .filter(r -> lenderId.equals(r.getLenderId()))
                .toList();
    }

    public List<LostItemReport> getLostReportsForBorrower(String borrowerId) {
        return fineRepo.getLostItemReports().stream()
                .filter(r -> borrowerId.equals(r.getBorrowerId()))
                .toList();
    }
}
