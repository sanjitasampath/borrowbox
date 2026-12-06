package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Administrative review decision recorded for a BorrowBox Case.
 */
public class CaseDecision {
    private String decisionId;
    private String caseId;
    private String adminId;
    private String adminName;
    private Enums.CaseStatus outcome;
    private double determinedCompensation;
    private String compensationAdjustmentReason;
    private String decisionNote;
    private LocalDateTime decidedAt;

    public CaseDecision() {
        this.decidedAt = LocalDateTime.now();
        this.compensationAdjustmentReason = "";
        this.decisionNote = "";
    }

    public String getDecisionId() { return decisionId; }
    public void setDecisionId(String decisionId) { this.decisionId = decisionId; }

    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }

    public String getAdminId() { return adminId; }
    public void setAdminId(String adminId) { this.adminId = adminId; }

    public String getAdminName() { return adminName; }
    public void setAdminName(String adminName) { this.adminName = adminName; }

    public Enums.CaseStatus getOutcome() { return outcome; }
    public void setOutcome(Enums.CaseStatus outcome) { this.outcome = outcome; }

    public double getDeterminedCompensation() { return determinedCompensation; }
    public void setDeterminedCompensation(double determinedCompensation) { this.determinedCompensation = Math.max(0.0, determinedCompensation); }

    public String getCompensationAdjustmentReason() { return compensationAdjustmentReason; }
    public void setCompensationAdjustmentReason(String compensationAdjustmentReason) {
        this.compensationAdjustmentReason = compensationAdjustmentReason == null ? "" : compensationAdjustmentReason;
    }

    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote == null ? "" : decisionNote; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }
}
