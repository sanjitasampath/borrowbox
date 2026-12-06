package borrowbox.model;

import java.time.LocalDate;

/**
 * Represents a damage report filed against a borrowing transaction, including lender evidence,
 * proposed compensation, and borrower responsibility response.
 */
public class DamageReport {
    private String id;
    private String transactionId;
    private String itemId;
    private String itemName;
    private String reporterId;
    private String reporterName;
    private String borrowerId;
    private String borrowerName;
    private String lenderId;
    private String lenderName;
    private String description;
    private LocalDate reportDate;
    private Enums.DamageStatus status;
    private String resolutionNote;
    private String lenderEvidence;
    private double proposedCompensation;
    private Enums.DamageResponseStatus borrowerResponseStatus;
    private String borrowerExplanation;
    private String borrowerEvidence;
    private String linkedFineId;
    private String linkedCaseId;

    public DamageReport() {
        this.reportDate = LocalDate.now();
        this.status = Enums.DamageStatus.OPEN;
        this.resolutionNote = "";
        this.lenderEvidence = "";
        this.borrowerResponseStatus = Enums.DamageResponseStatus.AWAITING_BORROWER;
        this.borrowerExplanation = "";
        this.borrowerEvidence = "";
        this.linkedFineId = "";
        this.linkedCaseId = "";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getReporterId() { return reporterId; }
    public void setReporterId(String reporterId) { this.reporterId = reporterId; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public String getBorrowerId() { return borrowerId; }
    public void setBorrowerId(String borrowerId) { this.borrowerId = borrowerId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getLenderId() { return lenderId; }
    public void setLenderId(String lenderId) { this.lenderId = lenderId; }

    public String getLenderName() { return lenderName; }
    public void setLenderName(String lenderName) { this.lenderName = lenderName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }

    public Enums.DamageStatus getStatus() { return status; }
    public void setStatus(Enums.DamageStatus status) { this.status = status; }

    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }

    public String getLenderEvidence() { return lenderEvidence; }
    public void setLenderEvidence(String lenderEvidence) { this.lenderEvidence = lenderEvidence == null ? "" : lenderEvidence; }

    public double getProposedCompensation() { return proposedCompensation; }
    public void setProposedCompensation(double proposedCompensation) { this.proposedCompensation = Math.max(0.0, proposedCompensation); }

    public Enums.DamageResponseStatus getBorrowerResponseStatus() { return borrowerResponseStatus; }
    public void setBorrowerResponseStatus(Enums.DamageResponseStatus borrowerResponseStatus) {
        this.borrowerResponseStatus = borrowerResponseStatus == null ? Enums.DamageResponseStatus.AWAITING_BORROWER : borrowerResponseStatus;
    }

    public String getBorrowerExplanation() { return borrowerExplanation; }
    public void setBorrowerExplanation(String borrowerExplanation) { this.borrowerExplanation = borrowerExplanation == null ? "" : borrowerExplanation; }

    public String getBorrowerEvidence() { return borrowerEvidence; }
    public void setBorrowerEvidence(String borrowerEvidence) { this.borrowerEvidence = borrowerEvidence == null ? "" : borrowerEvidence; }

    public String getLinkedFineId() { return linkedFineId; }
    public void setLinkedFineId(String linkedFineId) { this.linkedFineId = linkedFineId == null ? "" : linkedFineId; }

    public String getLinkedCaseId() { return linkedCaseId; }
    public void setLinkedCaseId(String linkedCaseId) { this.linkedCaseId = linkedCaseId == null ? "" : linkedCaseId; }
}
