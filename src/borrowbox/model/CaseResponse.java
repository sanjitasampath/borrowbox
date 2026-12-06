package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Borrower's formal response to a BorrowBox Case complaint.
 */
public class CaseResponse {
    private String responseId;
    private String caseId;
    private String responderId;
    private String responderName;
    private boolean claimAccepted;
    private String explanation;
    private LocalDateTime respondedAt;

    public CaseResponse() {
        this.respondedAt = LocalDateTime.now();
    }

    public String getResponseId() { return responseId; }
    public void setResponseId(String responseId) { this.responseId = responseId; }

    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }

    public String getResponderId() { return responderId; }
    public void setResponderId(String responderId) { this.responderId = responderId; }

    public String getResponderName() { return responderName; }
    public void setResponderName(String responderName) { this.responderName = responderName; }

    public boolean isClaimAccepted() { return claimAccepted; }
    public void setClaimAccepted(boolean claimAccepted) { this.claimAccepted = claimAccepted; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
}
