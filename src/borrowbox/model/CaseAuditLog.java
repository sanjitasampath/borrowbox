package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Immutable audit trail entry capturing every state change on a BorrowBox Case.
 */
public class CaseAuditLog {
    private String logId;
    private String caseId;
    private String actorId;
    private String actorName;
    private String action;
    private String details;
    private LocalDateTime timestamp;

    public CaseAuditLog() {
        this.timestamp = LocalDateTime.now();
    }

    public CaseAuditLog(String logId, String caseId, String actorId, String actorName,
                        String action, String details) {
        this.logId = logId;
        this.caseId = caseId;
        this.actorId = actorId;
        this.actorName = actorName;
        this.action = action;
        this.details = details;
        this.timestamp = LocalDateTime.now();
    }

    public String getLogId() { return logId; }
    public void setLogId(String logId) { this.logId = logId; }

    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
