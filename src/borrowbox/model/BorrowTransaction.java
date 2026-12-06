package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Represents an approved borrowing lifecycle including handover verification and return tracking.
 */
public class BorrowTransaction {
    private String id;
    private String requestId;
    private String itemId;
    private String itemName;
    private String borrowerId;
    private String borrowerName;
    private String ownerId;
    private String ownerName;
    private LocalDate startDate;
    private LocalDate dueDate;
    private LocalDate actualReturnDate;
    private Enums.BorrowStatus status;
    private String pickupLocation;
    private String handoverCode;
    private boolean ownerHandoverConfirmed;
    private boolean borrowerHandoverConfirmed;
    private boolean trustScoreProcessed;
    private String agreementId;
    private boolean agreementAccepted;
    private boolean returnDateExtended;
    private LocalDate originalDueDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String returnNotes;

    public BorrowTransaction() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = Enums.BorrowStatus.ACCEPTED;
    }

    public long getDaysRemaining() {
        if (dueDate == null) return 0;
        return ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
    }

    public boolean isOverdueNow() {
        if (dueDate == null) return false;
        boolean active = status == Enums.BorrowStatus.BORROWED
                || status == Enums.BorrowStatus.RETURN_REQUESTED
                || status == Enums.BorrowStatus.OVERDUE;
        return active && LocalDate.now().isAfter(dueDate);
    }

    public boolean isHandoverComplete() {
        return ownerHandoverConfirmed && borrowerHandoverConfirmed;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getBorrowerId() { return borrowerId; }
    public void setBorrowerId(String borrowerId) { this.borrowerId = borrowerId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public void setActualReturnDate(LocalDate actualReturnDate) { this.actualReturnDate = actualReturnDate; }

    public Enums.BorrowStatus getStatus() { return status; }
    public void setStatus(Enums.BorrowStatus status) { this.status = status; }

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) { this.pickupLocation = pickupLocation; }

    public String getHandoverCode() { return handoverCode; }
    public void setHandoverCode(String handoverCode) { this.handoverCode = handoverCode; }

    public boolean isOwnerHandoverConfirmed() { return ownerHandoverConfirmed; }
    public void setOwnerHandoverConfirmed(boolean ownerHandoverConfirmed) { this.ownerHandoverConfirmed = ownerHandoverConfirmed; }

    public boolean isBorrowerHandoverConfirmed() { return borrowerHandoverConfirmed; }
    public void setBorrowerHandoverConfirmed(boolean borrowerHandoverConfirmed) { this.borrowerHandoverConfirmed = borrowerHandoverConfirmed; }

    public boolean isTrustScoreProcessed() { return trustScoreProcessed; }
    public void setTrustScoreProcessed(boolean trustScoreProcessed) { this.trustScoreProcessed = trustScoreProcessed; }

    public String getAgreementId() { return agreementId; }
    public void setAgreementId(String agreementId) { this.agreementId = agreementId; }

    public boolean isAgreementAccepted() { return agreementAccepted; }
    public void setAgreementAccepted(boolean agreementAccepted) { this.agreementAccepted = agreementAccepted; }

    public boolean isReturnDateExtended() { return returnDateExtended; }
    public void setReturnDateExtended(boolean returnDateExtended) { this.returnDateExtended = returnDateExtended; }

    public LocalDate getOriginalDueDate() { return originalDueDate; }
    public void setOriginalDueDate(LocalDate originalDueDate) { this.originalDueDate = originalDueDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getReturnNotes() { return returnNotes; }
    public void setReturnNotes(String returnNotes) { this.returnNotes = returnNotes; }
}
