package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Tracks a borrower's report of losing an actively borrowed item and the lender's response.
 */
public class LostItemReport {
    private String reportId;
    private String transactionId;
    private String itemId;
    private String itemName;
    private String borrowerId;
    private String borrowerName;
    private String lenderId;
    private String lenderName;
    private String description;
    private LocalDate incidentDate;
    private Enums.LostIncidentStatus status;
    private String lenderNote;
    private double calculatedCompensation;
    private String calculationBreakdown;
    private String linkedFineId;
    private String linkedCaseId;
    private LocalDateTime createdAt;

    public LostItemReport() {
        this.incidentDate = LocalDate.now();
        this.status = Enums.LostIncidentStatus.REPORTED;
        this.createdAt = LocalDateTime.now();
        this.lenderNote = "";
        this.linkedFineId = "";
        this.linkedCaseId = "";
    }

    public String getReportId() { return reportId; }
    public void setReportId(String reportId) { this.reportId = reportId; }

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

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getIncidentDate() { return incidentDate; }
    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }

    public Enums.LostIncidentStatus getStatus() { return status; }
    public void setStatus(Enums.LostIncidentStatus status) { this.status = status; }

    public String getLenderNote() { return lenderNote; }
    public void setLenderNote(String lenderNote) { this.lenderNote = lenderNote == null ? "" : lenderNote; }

    public double getCalculatedCompensation() { return calculatedCompensation; }
    public void setCalculatedCompensation(double calculatedCompensation) { this.calculatedCompensation = calculatedCompensation; }

    public String getCalculationBreakdown() { return calculationBreakdown; }
    public void setCalculationBreakdown(String calculationBreakdown) { this.calculationBreakdown = calculationBreakdown; }

    public String getLinkedFineId() { return linkedFineId; }
    public void setLinkedFineId(String linkedFineId) { this.linkedFineId = linkedFineId == null ? "" : linkedFineId; }

    public String getLinkedCaseId() { return linkedCaseId; }
    public void setLinkedCaseId(String linkedCaseId) { this.linkedCaseId = linkedCaseId == null ? "" : linkedCaseId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
