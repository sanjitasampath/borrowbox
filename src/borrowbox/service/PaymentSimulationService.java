package borrowbox.service;

import borrowbox.model.Enums;
import borrowbox.model.Fine;
import borrowbox.model.FinePayment;
import borrowbox.repository.FineRepository;
import borrowbox.repository.PaymentRepository;
import borrowbox.repository.TransactionRepository;
import borrowbox.util.DateUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Simulated Java payment mechanism for fine settlements.
 * Never marks a fine Paid immediately; every payment attempt requires admin verification.
 */
public class PaymentSimulationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final PaymentRepository paymentRepo;
    private final FineRepository fineRepo;
    private final TransactionRepository txRepo;
    private final CaseNotificationService caseNotificationService;

    public PaymentSimulationService(PaymentRepository paymentRepo, FineRepository fineRepo,
                                    TransactionRepository txRepo, CaseNotificationService caseNotificationService) {
        this.paymentRepo = paymentRepo;
        this.fineRepo = fineRepo;
        this.txRepo = txRepo;
        this.caseNotificationService = caseNotificationService;
    }

    public synchronized FinePayment submitSimulatedPayment(String fineId, String payerId,
                                                         String method, String note) {
        Fine fine = fineRepo.findFineById(fineId)
                .orElseThrow(() -> new IllegalArgumentException("Fine record not found: " + fineId));
        if (!payerId.equals(fine.getBorrowerId())) {
            throw new SecurityException("Only the billed borrower can submit payment for this fine.");
        }
        if (fine.getStatus() == Enums.FineStatus.PAID || fine.getStatus() == Enums.FineStatus.RESOLVED) {
            throw new IllegalStateException("This fine is already settled.");
        }
        if (fine.getStatus() == Enums.FineStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("A payment attempt is already pending admin verification.");
        }
        if (fine.getStatus() == Enums.FineStatus.REJECTED) {
            throw new IllegalStateException("Rejected fines do not require payment.");
        }

        FinePayment payment = new FinePayment();
        payment.setPaymentId("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setFineId(fine.getFineId());
        payment.setTransactionId(fine.getTransactionId());
        payment.setPayerId(payerId);
        payment.setPayerName(fine.getBorrowerName());
        payment.setAmount(fine.getAmount());
        payment.setPaymentMethod(method == null || method.isBlank() ? "Simulated Campus Ledger" : method.trim());
        payment.setReferenceNumber("SIM-" + (100000 + RANDOM.nextInt(900000)));
        payment.setPaidAt(LocalDateTime.now());
        payment.setVerificationStatus(Enums.PaymentVerificationStatus.PENDING_VERIFICATION);
        payment.setReceiptNote(note == null ? "Simulated payment awaiting admin confirmation." : note.trim());
        paymentRepo.add(payment);

        fine.setStatus(Enums.FineStatus.PAYMENT_PENDING);
        fine.setUpdatedAt(LocalDateTime.now());
        fineRepo.saveFines();

        caseNotificationService.notifyPaymentPending(
                fine.getBorrowerId(), fine.getLenderId(), fine.getFineId(),
                payment.getReferenceNumber(), payment.getAmount());
        return payment;
    }

    public synchronized FinePayment verifyPayment(String paymentId, String adminId,
                                                boolean approve, String adminNote) {
        FinePayment payment = paymentRepo.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment record not found: " + paymentId));
        if (payment.getVerificationStatus() != Enums.PaymentVerificationStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("This payment has already been processed.");
        }
        Fine fine = fineRepo.findFineById(payment.getFineId())
                .orElseThrow(() -> new IllegalArgumentException("Linked fine not found."));

        payment.setVerifiedByAdminId(adminId);
        payment.setVerifiedAt(LocalDateTime.now());
        if (adminNote != null && !adminNote.isBlank()) {
            payment.setReceiptNote(adminNote.trim());
        }

        if (approve) {
            payment.setVerificationStatus(Enums.PaymentVerificationStatus.VERIFIED);
            fine.setStatus(Enums.FineStatus.PAID);
            fine.setUpdatedAt(LocalDateTime.now());
            fineRepo.saveFines();

            // Resolve linked lost report if present
            if (!fine.getRelatedReportId().isBlank()) {
                fineRepo.findLostReportById(fine.getRelatedReportId()).ifPresent(lr -> {
                    lr.setStatus(Enums.LostIncidentStatus.RESOLVED);
                    fineRepo.saveLostItemReports();
                });
            }
            // Mark LOST transaction as RETURNED/resolved note if fine paid
            txRepo.findTransactionById(fine.getTransactionId()).ifPresent(tx -> {
                if (tx.getStatus() == Enums.BorrowStatus.LOST) {
                    tx.setReturnNotes("Lost item compensated & settled (" + fine.getFineId() + ")");
                    tx.setUpdatedAt(LocalDateTime.now());
                    txRepo.saveTransactions();
                }
            });

            caseNotificationService.notifyPaymentVerified(
                    fine.getBorrowerId(), fine.getLenderId(), fine.getFineId(),
                    payment.getReferenceNumber(), payment.getAmount());
        } else {
            payment.setVerificationStatus(Enums.PaymentVerificationStatus.REJECTED);
            fine.setStatus(Enums.FineStatus.PENDING);
            fine.setAdminNote("Payment verification rejected: " + (adminNote == null ? "Invalid reference" : adminNote));
            fine.setUpdatedAt(LocalDateTime.now());
            fineRepo.saveFines();
        }
        paymentRepo.saveAll();
        return payment;
    }

    public List<FinePayment> getPaymentsForStudent(String studentId) {
        return paymentRepo.findAll().stream()
                .filter(p -> studentId.equals(p.getPayerId()))
                .toList();
    }

    public List<FinePayment> getAllPayments() {
        return paymentRepo.findAll();
    }

    public String formatReceipt(FinePayment p, Fine fine) {
        return "BORROWBOX SIMULATED PAYMENT RECEIPT\n"
                + "=============================================\n"
                + "Note: Simulated campus ledger record (no real gateway).\n\n"
                + "Payment ID          : " + p.getPaymentId() + "\n"
                + "Reference Number    : " + p.getReferenceNumber() + "\n"
                + "Fine ID             : " + p.getFineId() + "\n"
                + "Transaction ID      : " + p.getTransactionId() + "\n"
                + "Item                : " + (fine != null ? fine.getItemName() : "-") + "\n"
                + "Category            : " + (fine != null ? fine.getCategory().getLabel() : "-") + "\n"
                + "Payer               : " + p.getPayerName() + "\n"
                + "Amount              : ₹" + String.format("%.2f", p.getAmount()) + "\n"
                + "Method              : " + p.getPaymentMethod() + "\n"
                + "Submitted At        : " + DateUtils.formatDateTime(p.getPaidAt()) + "\n"
                + "Verification Status : " + p.getVerificationStatus().getLabel() + "\n"
                + "Verified At         : " + (p.getVerifiedAt() == null ? "Pending" : DateUtils.formatDateTime(p.getVerifiedAt())) + "\n"
                + "Notes               : " + p.getReceiptNote() + "\n";
    }
}
