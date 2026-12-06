package borrowbox.repository;

import borrowbox.model.Enums;
import borrowbox.model.FinePayment;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Persistent CSV repository for simulated fine payments and verification records.
 */
public class PaymentRepository {
    private static final String PAYMENTS_FILE = "fine_payments.csv";
    private final FileStorageManager storage;
    private final List<FinePayment> payments = new ArrayList<>();

    public PaymentRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        payments.clear();
        for (List<String> r : storage.readCsv(PAYMENTS_FILE)) {
            if (r.size() < 10) continue;
            FinePayment p = new FinePayment();
            p.setPaymentId(FileStorageManager.col(r, 0));
            p.setFineId(FileStorageManager.col(r, 1));
            p.setTransactionId(FileStorageManager.col(r, 2));
            p.setPayerId(FileStorageManager.col(r, 3));
            p.setPayerName(FileStorageManager.col(r, 4));
            p.setAmount(FileStorageManager.colDouble(r, 5, 0.0));
            p.setPaymentMethod(FileStorageManager.col(r, 6));
            p.setReferenceNumber(FileStorageManager.col(r, 7));
            p.setPaidAt(DateUtils.parseDateTime(FileStorageManager.col(r, 8)));
            p.setVerificationStatus(Enums.PaymentVerificationStatus.fromText(FileStorageManager.col(r, 9)));
            p.setVerifiedByAdminId(FileStorageManager.col(r, 10));
            String verAt = FileStorageManager.col(r, 11);
            p.setVerifiedAt(verAt.isBlank() ? null : DateUtils.parseDateTime(verAt));
            p.setReceiptNote(FileStorageManager.col(r, 12));
            payments.add(p);
        }
    }

    public synchronized void saveAll() {
        List<List<String>> rows = new ArrayList<>();
        for (FinePayment p : payments) {
            rows.add(Arrays.asList(
                    p.getPaymentId(), p.getFineId(), p.getTransactionId(),
                    p.getPayerId(), p.getPayerName(), String.format("%.2f", p.getAmount()),
                    p.getPaymentMethod(), p.getReferenceNumber(),
                    DateUtils.toStorageDateTime(p.getPaidAt()),
                    p.getVerificationStatus().name(), p.getVerifiedByAdminId(),
                    DateUtils.toStorageDateTime(p.getVerifiedAt()), p.getReceiptNote()
            ));
        }
        storage.writeCsv(PAYMENTS_FILE, Arrays.asList(
                "paymentId", "fineId", "transactionId", "payerId", "payerName", "amount",
                "paymentMethod", "referenceNumber", "paidAt", "verificationStatus",
                "verifiedByAdminId", "verifiedAt", "receiptNote"
        ), rows);
    }

    public synchronized void add(FinePayment payment) {
        payments.add(0, payment);
        saveAll();
    }

    public synchronized List<FinePayment> findAll() {
        return new ArrayList<>(payments);
    }

    public synchronized List<FinePayment> findByFineId(String fineId) {
        return payments.stream().filter(p -> fineId.equals(p.getFineId())).toList();
    }

    public synchronized Optional<FinePayment> findById(String paymentId) {
        return payments.stream().filter(p -> paymentId.equals(p.getPaymentId())).findFirst();
    }
}
