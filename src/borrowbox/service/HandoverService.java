package borrowbox.service;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.TransactionRepository;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Generates SecureRandom handover verification codes and coordinates dual-party handover confirmation.
 */
public class HandoverService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final NotificationService notificationService;

    public HandoverService(TransactionRepository txRepo, ItemRepository itemRepo,
                           NotificationService notificationService) {
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.notificationService = notificationService;
    }

    public String generateVerificationCode() {
        StringBuilder sb = new StringBuilder("BB-");
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(SECURE_RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    public synchronized boolean confirmHandover(String transactionId, String userId, String enteredCode) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId).orElse(null);
        if (tx == null || tx.getStatus() != Enums.BorrowStatus.ACCEPTED) {
            return false;
        }
        if (!tx.isAgreementAccepted()) {
            throw new IllegalStateException("Borrowing agreement must be accepted by the borrower before handover verification.");
        }
        if (enteredCode == null || !enteredCode.trim().equalsIgnoreCase(tx.getHandoverCode())) {
            return false;
        }

        if (userId.equals(tx.getOwnerId())) {
            tx.setOwnerHandoverConfirmed(true);
        } else if (userId.equals(tx.getBorrowerId())) {
            tx.setBorrowerHandoverConfirmed(true);
        } else {
            return false;
        }

        tx.setUpdatedAt(LocalDateTime.now());
        if (tx.isHandoverComplete()) {
            tx.setStatus(Enums.BorrowStatus.BORROWED);
            Item item = itemRepo.findById(tx.getItemId()).orElse(null);
            if (item != null) {
                item.setBorrowCount(item.getBorrowCount() + 1);
                itemRepo.saveItem(item);
            }
            notificationService.sendToUserId(tx.getBorrowerId(), Enums.NotificationType.HANDOVER,
                    "Handover Verified",
                    "Both parties verified handover for " + tx.getItemName() + ". Due on " + tx.getDueDate() + ".",
                    tx.getId());
            notificationService.sendToUserId(tx.getOwnerId(), Enums.NotificationType.HANDOVER,
                    "Item Handed Over",
                    tx.getItemName() + " is now marked as Borrowed by " + tx.getBorrowerName() + ".",
                    tx.getId());
        }
        txRepo.saveTransactions();
        return true;
    }
}
