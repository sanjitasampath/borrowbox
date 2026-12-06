package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Represents a historical change to a student's trust score.
 */
public class TrustScoreEntry {
    private String id;
    private String studentId;
    private String transactionId;
    private int delta;
    private int scoreAfter;
    private String reason;
    private String referenceId;
    private LocalDateTime timestamp;

    public TrustScoreEntry() {
        this.timestamp = LocalDateTime.now();
        this.referenceId = "";
    }

    public TrustScoreEntry(String id, String studentId, String transactionId,
                           int delta, int scoreAfter, String reason) {
        this(id, studentId, transactionId, delta, scoreAfter, reason, "");
    }

    public TrustScoreEntry(String id, String studentId, String transactionId,
                           int delta, int scoreAfter, String reason, String referenceId) {
        this.id = id;
        this.studentId = studentId;
        this.transactionId = transactionId;
        this.delta = delta;
        this.scoreAfter = scoreAfter;
        this.reason = reason;
        this.referenceId = referenceId == null ? "" : referenceId;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public int getDelta() { return delta; }
    public void setDelta(int delta) { this.delta = delta; }

    public int getScoreAfter() { return scoreAfter; }
    public void setScoreAfter(int scoreAfter) { this.scoreAfter = scoreAfter; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId == null ? "" : referenceId; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
