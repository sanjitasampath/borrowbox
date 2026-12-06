package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a borrowing request submitted by a student for an item.
 */
public class BorrowRequest {
    private String id;
    private String itemId;
    private String itemName;
    private String borrowerId;
    private String borrowerName;
    private String ownerId;
    private String ownerName;
    private LocalDate requestedStartDate;
    private LocalDate requestedEndDate;
    private String purposeNote;
    private Enums.BorrowStatus status;
    private LocalDateTime createdAt;
    private String decisionNote;
    private String pickupLocation;

    public BorrowRequest() {
        this.status = Enums.BorrowStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public BorrowRequest(String id, String itemId, String itemName,
                         String borrowerId, String borrowerName,
                         String ownerId, String ownerName,
                         LocalDate requestedStartDate, LocalDate requestedEndDate,
                         String purposeNote) {
        this.id = id;
        this.itemId = itemId;
        this.itemName = itemName;
        this.borrowerId = borrowerId;
        this.borrowerName = borrowerName;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.requestedStartDate = requestedStartDate;
        this.requestedEndDate = requestedEndDate;
        this.purposeNote = purposeNote;
        this.status = Enums.BorrowStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.pickupLocation = "Central Library Lobby";
        this.decisionNote = "";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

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

    public LocalDate getRequestedStartDate() { return requestedStartDate; }
    public void setRequestedStartDate(LocalDate requestedStartDate) { this.requestedStartDate = requestedStartDate; }

    public LocalDate getRequestedEndDate() { return requestedEndDate; }
    public void setRequestedEndDate(LocalDate requestedEndDate) { this.requestedEndDate = requestedEndDate; }

    public String getPurposeNote() { return purposeNote; }
    public void setPurposeNote(String purposeNote) { this.purposeNote = purposeNote; }

    public Enums.BorrowStatus getStatus() { return status; }
    public void setStatus(Enums.BorrowStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) { this.pickupLocation = pickupLocation; }
}
