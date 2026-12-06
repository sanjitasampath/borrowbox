package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Represents a transaction-linked rating and review between borrower and owner.
 */
public class Review {
    private String id;
    private String transactionId;
    private String itemId;
    private String itemName;
    private String reviewerId;
    private String reviewerName;
    private String targetUserId;
    private String targetUserName;
    private int communicationRating;
    private int timelyReturnRating;
    private int itemConditionRating;
    private int overallRating;
    private String comment;
    private LocalDateTime createdAt;

    public Review() {
        this.createdAt = LocalDateTime.now();
    }

    public double getCompositeScore() {
        return (communicationRating + timelyReturnRating + itemConditionRating + overallRating) / 4.0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getReviewerId() { return reviewerId; }
    public void setReviewerId(String reviewerId) { this.reviewerId = reviewerId; }

    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }

    public String getTargetUserId() { return targetUserId; }
    public void setTargetUserId(String targetUserId) { this.targetUserId = targetUserId; }

    public String getTargetUserName() { return targetUserName; }
    public void setTargetUserName(String targetUserName) { this.targetUserName = targetUserName; }

    public int getCommunicationRating() { return communicationRating; }
    public void setCommunicationRating(int communicationRating) { this.communicationRating = communicationRating; }

    public int getTimelyReturnRating() { return timelyReturnRating; }
    public void setTimelyReturnRating(int timelyReturnRating) { this.timelyReturnRating = timelyReturnRating; }

    public int getItemConditionRating() { return itemConditionRating; }
    public void setItemConditionRating(int itemConditionRating) { this.itemConditionRating = itemConditionRating; }

    public int getOverallRating() { return overallRating; }
    public void setOverallRating(int overallRating) { this.overallRating = overallRating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
