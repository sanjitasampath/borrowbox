package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Represents a simulated campus fine payment attempt requiring admin verification.
 */
public class FinePayment {
    private String paymentId;
    private String fineId;
    private String transactionId;
    private String payerId;
    private String payerName;
    private double amount;
    private String paymentMethod;
    private String referenceNumber;
    private LocalDateTime paidAt;
    private Enums.PaymentVerificationStatus verificationStatus;
    private String verifiedByAdminId;
    private LocalDateTime verifiedAt;
    private String receiptNote;

    public FinePayment() {
        this.paidAt = LocalDateTime.now();
        this.verificationStatus = Enums.PaymentVerificationStatus.PENDING_VERIFICATION;
        this.verifiedByAdminId = "";
        this.receiptNote = "";
    }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }

    public String getFineId() { return fineId; }
    public void setFineId(String fineId) { this.fineId = fineId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getPayerId() { return payerId; }
    public void setPayerId(String payerId) { this.payerId = payerId; }

    public String getPayerName() { return payerName; }
    public void setPayerName(String payerName) { this.payerName = payerName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public Enums.PaymentVerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(Enums.PaymentVerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }

    public String getVerifiedByAdminId() { return verifiedByAdminId; }
    public void setVerifiedByAdminId(String verifiedByAdminId) { this.verifiedByAdminId = verifiedByAdminId == null ? "" : verifiedByAdminId; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public String getReceiptNote() { return receiptNote; }
    public void setReceiptNote(String receiptNote) { this.receiptNote = receiptNote == null ? "" : receiptNote; }
}
