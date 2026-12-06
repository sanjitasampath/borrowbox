package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents an internal BorrowBox Case filed by an original lender for an unresolved lost/damage/compensation dispute.
 */
public class CaseComplaint {
    private String caseId;
    private String transactionId;
    private String agreementId;
    private String itemId;
    private String itemName;
    private Enums.ItemCategory itemCategory;
    private String borrowerId;
    private String borrowerName;
    private String borrowerUsn;
    private String borrowerDepartment;
    private String lenderId;
    private String lenderName;
    private String lenderUsn;
    private Enums.CaseComplaintType complaintType;
    private String description;
    private LocalDate incidentDate;
    private double claimedCompensation;
    private double determinedCompensation;
    private String compensationReason;
    private Enums.CaseStatus status;
    private LocalDateTime filedAt;
    private LocalDate responseDeadline;
    private LocalDateTime updatedAt;
    private String linkedFineId;
    private String sourceReportId;
    private boolean finalized;

    public CaseComplaint() {
        this.status = Enums.CaseStatus.AWAITING_BORROWER_RESPONSE;
        this.filedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.incidentDate = LocalDate.now();
        this.responseDeadline = LocalDate.now().plusDays(3);
        this.agreementId = "";
        this.compensationReason = "";
        this.linkedFineId = "";
        this.sourceReportId = "";
    }

    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getAgreementId() { return agreementId; }
    public void setAgreementId(String agreementId) { this.agreementId = agreementId == null ? "" : agreementId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Enums.ItemCategory getItemCategory() { return itemCategory; }
    public void setItemCategory(Enums.ItemCategory itemCategory) { this.itemCategory = itemCategory; }

    public String getBorrowerId() { return borrowerId; }
    public void setBorrowerId(String borrowerId) { this.borrowerId = borrowerId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getBorrowerUsn() { return borrowerUsn; }
    public void setBorrowerUsn(String borrowerUsn) { this.borrowerUsn = borrowerUsn; }

    public String getBorrowerDepartment() { return borrowerDepartment; }
    public void setBorrowerDepartment(String borrowerDepartment) { this.borrowerDepartment = borrowerDepartment; }

    public String getLenderId() { return lenderId; }
    public void setLenderId(String lenderId) { this.lenderId = lenderId; }

    public String getLenderName() { return lenderName; }
    public void setLenderName(String lenderName) { this.lenderName = lenderName; }

    public String getLenderUsn() { return lenderUsn; }
    public void setLenderUsn(String lenderUsn) { this.lenderUsn = lenderUsn; }

    public Enums.CaseComplaintType getComplaintType() { return complaintType; }
    public void setComplaintType(Enums.CaseComplaintType complaintType) { this.complaintType = complaintType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getIncidentDate() { return incidentDate; }
    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }

    public double getClaimedCompensation() { return claimedCompensation; }
    public void setClaimedCompensation(double claimedCompensation) { this.claimedCompensation = Math.max(0.0, claimedCompensation); }

    public double getDeterminedCompensation() { return determinedCompensation; }
    public void setDeterminedCompensation(double determinedCompensation) { this.determinedCompensation = Math.max(0.0, determinedCompensation); }

    public String getCompensationReason() { return compensationReason; }
    public void setCompensationReason(String compensationReason) { this.compensationReason = compensationReason == null ? "" : compensationReason; }

    public Enums.CaseStatus getStatus() { return status; }
    public void setStatus(Enums.CaseStatus status) { this.status = status; }

    public LocalDateTime getFiledAt() { return filedAt; }
    public void setFiledAt(LocalDateTime filedAt) { this.filedAt = filedAt; }

    public LocalDate getResponseDeadline() { return responseDeadline; }
    public void setResponseDeadline(LocalDate responseDeadline) { this.responseDeadline = responseDeadline; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getLinkedFineId() { return linkedFineId; }
    public void setLinkedFineId(String linkedFineId) { this.linkedFineId = linkedFineId == null ? "" : linkedFineId; }

    public String getSourceReportId() { return sourceReportId; }
    public void setSourceReportId(String sourceReportId) { this.sourceReportId = sourceReportId == null ? "" : sourceReportId; }

    public boolean isFinalized() { return finalized; }
    public void setFinalized(boolean finalized) { this.finalized = finalized; }
}
