package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a fine or compensation obligation issued under BorrowBox policies.
 */
public class Fine {
    private String fineId;
    private String transactionId;
    private String itemId;
    private String itemName;
    private String borrowerId;
    private String borrowerName;
    private String lenderId;
    private String lenderName;
    private Enums.FineCategory category;
    private double amount;
    private String calculationBreakdown;
    private LocalDate issuedDate;
    private LocalDate paymentDeadline;
    private Enums.FineStatus status;
    private String relatedCaseId;
    private String relatedReportId;
    private String adminNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Fine() {
        this.issuedDate = LocalDate.now();
        this.paymentDeadline = LocalDate.now().plusDays(7);
        this.status = Enums.FineStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.relatedCaseId = "";
        this.relatedReportId = "";
        this.adminNote = "";
    }

    public String getFineId() { return fineId; }
    public void setFineId(String fineId) { this.fineId = fineId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getBorrowerId() { return borrowerId; }
    public void setBorrowerId(String borrowerId) { this.borrowerId = borrowerId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getLenderId() { return lenderId; }
    public void setLenderId(String lenderId) { this.lenderId = lenderId; }

    public String getLenderName() { return lenderName; }
    public void setLenderName(String lenderName) { this.lenderName = lenderName; }

    public Enums.FineCategory getCategory() { return category; }
    public void setCategory(Enums.FineCategory category) { this.category = category; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = Math.max(0.0, amount); }

    public String getCalculationBreakdown() { return calculationBreakdown; }
    public void setCalculationBreakdown(String calculationBreakdown) { this.calculationBreakdown = calculationBreakdown; }

    public LocalDate getIssuedDate() { return issuedDate; }
    public void setIssuedDate(LocalDate issuedDate) { this.issuedDate = issuedDate; }

    public LocalDate getPaymentDeadline() { return paymentDeadline; }
    public void setPaymentDeadline(LocalDate paymentDeadline) { this.paymentDeadline = paymentDeadline; }

    public Enums.FineStatus getStatus() { return status; }
    public void setStatus(Enums.FineStatus status) { this.status = status; }

    public String getRelatedCaseId() { return relatedCaseId; }
    public void setRelatedCaseId(String relatedCaseId) { this.relatedCaseId = relatedCaseId == null ? "" : relatedCaseId; }

    public String getRelatedReportId() { return relatedReportId; }
    public void setRelatedReportId(String relatedReportId) { this.relatedReportId = relatedReportId == null ? "" : relatedReportId; }

    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote == null ? "" : adminNote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
