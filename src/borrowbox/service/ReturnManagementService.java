package borrowbox.service;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.model.Student;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Automates due-date checks, login reminders, return requests, and owner return confirmations.
 */
public class ReturnManagementService {
    private final TransactionRepository txRepo;
    private final StudentRepository studentRepo;
    private final ItemRepository itemRepo;
    private final TrustScoreService trustScoreService;
    private final AchievementService achievementService;
    private final NotificationService notificationService;
    private FineManagementService fineManagementService;

    public ReturnManagementService(TransactionRepository txRepo, StudentRepository studentRepo,
                                   ItemRepository itemRepo, TrustScoreService trustScoreService,
                                   AchievementService achievementService, NotificationService notificationService) {
        this.txRepo = txRepo;
        this.studentRepo = studentRepo;
        this.itemRepo = itemRepo;
        this.trustScoreService = trustScoreService;
        this.achievementService = achievementService;
        this.notificationService = notificationService;
    }

    public void setFineManagementService(FineManagementService fineManagementService) {
        this.fineManagementService = fineManagementService;
    }

    public synchronized void refreshOverdueStatuses() {
        boolean changed = false;
        LocalDate today = LocalDate.now();
        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (tx.getStatus() == Enums.BorrowStatus.BORROWED && tx.getDueDate() != null && today.isAfter(tx.getDueDate())) {
                tx.setStatus(Enums.BorrowStatus.OVERDUE);
                tx.setUpdatedAt(LocalDateTime.now());
                changed = true;
            }
        }
        if (changed) {
            txRepo.saveTransactions();
        }
    }

    public List<String> evaluateLoginReminders(String studentId) {
        refreshOverdueStatuses();
        List<String> reminders = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (!studentId.equals(tx.getBorrowerId())) continue;
            if (tx.getStatus() == Enums.BorrowStatus.OVERDUE) {
                long days = Math.abs(ChronoUnit.DAYS.between(today, tx.getDueDate()));
                String msg = "OVERDUE: \"" + tx.getItemName() + "\" was due on " + tx.getDueDate() + " (" + days + " day(s) late).";
                reminders.add(msg);
                notificationService.sendDailyReminderIfNotSent(
                        studentId, Enums.NotificationType.OVERDUE_ALERT,
                        "Overdue Item Alert", msg, tx.getId());
            } else if ((tx.getStatus() == Enums.BorrowStatus.BORROWED || tx.getStatus() == Enums.BorrowStatus.RETURN_REQUESTED)
                    && tx.getDueDate() != null) {
                long remaining = ChronoUnit.DAYS.between(today, tx.getDueDate());
                if (remaining >= 0 && remaining <= 1) {
                    String when = remaining == 0 ? "today" : "tomorrow";
                    String msg = "DUE SOON: \"" + tx.getItemName() + "\" is due " + when + " (" + tx.getDueDate() + ").";
                    reminders.add(msg);
                    notificationService.sendDailyReminderIfNotSent(
                            studentId, Enums.NotificationType.DUE_REMINDER,
                            "Return Deadline Approaching", msg, tx.getId());
                }
            }
        }
        return reminders;
    }

    public synchronized boolean requestReturn(String transactionId, String borrowerId, String notes) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId).orElse(null);
        if (tx == null || !borrowerId.equals(tx.getBorrowerId())) {
            return false;
        }
        if (tx.getStatus() != Enums.BorrowStatus.BORROWED && tx.getStatus() != Enums.BorrowStatus.OVERDUE) {
            return false;
        }
        tx.setStatus(Enums.BorrowStatus.RETURN_REQUESTED);
        tx.setReturnNotes(notes == null ? "" : notes.trim());
        tx.setUpdatedAt(LocalDateTime.now());
        txRepo.saveTransactions();

        notificationService.sendToUserId(tx.getOwnerId(), Enums.NotificationType.RETURN_CONFIRMED,
                "Return Requested",
                tx.getBorrowerName() + " requested return confirmation for " + tx.getItemName() + ".",
                tx.getId());
        return true;
    }

    public synchronized boolean confirmReturn(String transactionId, String ownerId, String notes) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId).orElse(null);
        if (tx == null || !ownerId.equals(tx.getOwnerId())) {
            return false;
        }
        if (tx.getStatus() != Enums.BorrowStatus.BORROWED
                && tx.getStatus() != Enums.BorrowStatus.RETURN_REQUESTED
                && tx.getStatus() != Enums.BorrowStatus.OVERDUE) {
            return false;
        }

        tx.setActualReturnDate(LocalDate.now());
        tx.setStatus(Enums.BorrowStatus.RETURNED);
        if (notes != null && !notes.isBlank()) {
            tx.setReturnNotes(notes.trim());
        }
        tx.setUpdatedAt(LocalDateTime.now());
        txRepo.saveTransactions();

        Item item = itemRepo.findById(tx.getItemId()).orElse(null);
        if (item != null) {
            item.setAvailable(true);
            itemRepo.saveItem(item);
        }

        Student owner = studentRepo.findStudentById(tx.getOwnerId()).orElse(null);
        if (owner != null) {
            owner.setTotalLent(owner.getTotalLent() + 1);
            studentRepo.saveStudent(owner);
            achievementService.evaluateAndUnlock(owner);
        }

        trustScoreService.recordReturnOutcome(tx, false);
        if (fineManagementService != null) {
            fineManagementService.issueLateReturnFineIfApplicable(tx);
        }
        Student borrower = studentRepo.findStudentById(tx.getBorrowerId()).orElse(null);
        if (borrower != null) {
            achievementService.evaluateAndUnlock(borrower);
            notificationService.send(borrower, Enums.NotificationType.RETURN_CONFIRMED,
                    "Return Confirmed",
                    "Owner confirmed return of " + tx.getItemName() + ". Trust score: " + borrower.getTrustScore() + ".",
                    tx.getId());
        }
        return true;
    }

    public synchronized boolean markFailedReturn(String transactionId) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId).orElse(null);
        if (tx == null || tx.getStatus() == Enums.BorrowStatus.RETURNED) {
            return false;
        }
        tx.setStatus(Enums.BorrowStatus.OVERDUE);
        tx.setReturnNotes("Confirmed failure to return by administration.");
        tx.setUpdatedAt(LocalDateTime.now());
        txRepo.saveTransactions();

        trustScoreService.recordReturnOutcome(tx, true);
        Student borrower = studentRepo.findStudentById(tx.getBorrowerId()).orElse(null);
        if (borrower != null) {
            notificationService.send(borrower, Enums.NotificationType.OVERDUE_ALERT,
                    "Failed Return Penalty Applied",
                    "Trust score reduced by 20 points for unreturned item: " + tx.getItemName(),
                    tx.getId());
        }
        return true;
    }

    public synchronized boolean grantDueExtension(String transactionId, String ownerId, LocalDate newDueDate) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId).orElse(null);
        if (tx == null || !ownerId.equals(tx.getOwnerId())) {
            throw new SecurityException("Only the original lender can extend the return date.");
        }
        if (newDueDate == null || (tx.getDueDate() != null && newDueDate.isBefore(tx.getDueDate()))) {
            throw new IllegalArgumentException("Extended due date must be on or after the current due date.");
        }
        if (tx.getOriginalDueDate() == null) {
            tx.setOriginalDueDate(tx.getDueDate());
        }
        tx.setDueDate(newDueDate);
        tx.setReturnDateExtended(true);
        if (tx.getStatus() == Enums.BorrowStatus.OVERDUE && !LocalDate.now().isAfter(newDueDate)) {
            tx.setStatus(Enums.BorrowStatus.BORROWED);
        }
        tx.setUpdatedAt(LocalDateTime.now());
        txRepo.saveTransactions();

        notificationService.sendToUserId(tx.getBorrowerId(), Enums.NotificationType.DUE_REMINDER,
                "Return Date Extended",
                tx.getOwnerName() + " extended the due date for \"" + tx.getItemName() + "\" to " + newDueDate + ". No late fee applies within the new deadline.",
                tx.getId());
        return true;
    }
}
