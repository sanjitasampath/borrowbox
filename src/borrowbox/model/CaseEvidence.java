package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Evidence or attachment reference submitted by lender, borrower, or admin in a BorrowBox Case.
 */
public class CaseEvidence {
    private String evidenceId;
    private String caseId;
    private String submittedById;
    private String submittedByName;
    private String partyRole; // LENDER, BORROWER, ADMIN
    private String title;
    private String referenceOrNotes;
    private LocalDateTime submittedAt;

    public CaseEvidence() {
        this.submittedAt = LocalDateTime.now();
    }

    public String getEvidenceId() { return evidenceId; }
    public void setEvidenceId(String evidenceId) { this.evidenceId = evidenceId; }

    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }

    public String getSubmittedById() { return submittedById; }
    public void setSubmittedById(String submittedById) { this.submittedById = submittedById; }

    public String getSubmittedByName() { return submittedByName; }
    public void setSubmittedByName(String submittedByName) { this.submittedByName = submittedByName; }

    public String getPartyRole() { return partyRole; }
    public void setPartyRole(String partyRole) { this.partyRole = partyRole; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getReferenceOrNotes() { return referenceOrNotes; }
    public void setReferenceOrNotes(String referenceOrNotes) { this.referenceOrNotes = referenceOrNotes; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
