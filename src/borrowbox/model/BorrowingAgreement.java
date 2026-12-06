package borrowbox.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Immutable-snapshot Digital Borrowing Agreement linked to a borrowing transaction.
 * Policy terms are captured at creation time so later administrative policy edits
 * never retroactively modify accepted agreements.
 */
public class BorrowingAgreement {
    private String agreementId;
    private String transactionId;
    private String requestId;
    private String borrowerId;
    private String borrowerName;
    private String borrowerUsn;
    private String lenderId;
    private String lenderName;
    private String lenderUsn;
    private String itemId;
    private String itemName;
    private Enums.ItemCategory itemCategory;
    private String itemDescription;
    private Enums.ItemCondition itemCondition;
    private double declaredReplacementValue;
    private double categoryMinimumCompensation;
    private double proposedLostCompensation;
    private LocalDate borrowingDate;
    private LocalDate expectedReturnDate;
    private double dailyLateFeeSnapshot;
    private double maxLateFeeSnapshot;
    private String termsTextSnapshot;
    private LocalDateTime createdAt;
    private LocalDateTime acceptedAt;
    private Enums.AgreementStatus status;

    public BorrowingAgreement() {
        this.createdAt = LocalDateTime.now();
        this.status = Enums.AgreementStatus.PENDING_ACCEPTANCE;
    }

    public String getAgreementId() { return agreementId; }
    public void setAgreementId(String agreementId) { this.agreementId = agreementId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getBorrowerId() { return borrowerId; }
    public void setBorrowerId(String borrowerId) { this.borrowerId = borrowerId; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getBorrowerUsn() { return borrowerUsn; }
    public void setBorrowerUsn(String borrowerUsn) { this.borrowerUsn = borrowerUsn; }

    public String getLenderId() { return lenderId; }
    public void setLenderId(String lenderId) { this.lenderId = lenderId; }

    public String getLenderName() { return lenderName; }
    public void setLenderName(String lenderName) { this.lenderName = lenderName; }

    public String getLenderUsn() { return lenderUsn; }
    public void setLenderUsn(String lenderUsn) { this.lenderUsn = lenderUsn; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Enums.ItemCategory getItemCategory() { return itemCategory; }
    public void setItemCategory(Enums.ItemCategory itemCategory) { this.itemCategory = itemCategory; }

    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }

    public Enums.ItemCondition getItemCondition() { return itemCondition; }
    public void setItemCondition(Enums.ItemCondition itemCondition) { this.itemCondition = itemCondition; }

    public double getDeclaredReplacementValue() { return declaredReplacementValue; }
    public void setDeclaredReplacementValue(double declaredReplacementValue) { this.declaredReplacementValue = declaredReplacementValue; }

    public double getCategoryMinimumCompensation() { return categoryMinimumCompensation; }
    public void setCategoryMinimumCompensation(double categoryMinimumCompensation) { this.categoryMinimumCompensation = categoryMinimumCompensation; }

    public double getProposedLostCompensation() { return proposedLostCompensation; }
    public void setProposedLostCompensation(double proposedLostCompensation) { this.proposedLostCompensation = proposedLostCompensation; }

    public LocalDate getBorrowingDate() { return borrowingDate; }
    public void setBorrowingDate(LocalDate borrowingDate) { this.borrowingDate = borrowingDate; }

    public LocalDate getExpectedReturnDate() { return expectedReturnDate; }
    public void setExpectedReturnDate(LocalDate expectedReturnDate) { this.expectedReturnDate = expectedReturnDate; }

    public double getDailyLateFeeSnapshot() { return dailyLateFeeSnapshot; }
    public void setDailyLateFeeSnapshot(double dailyLateFeeSnapshot) { this.dailyLateFeeSnapshot = dailyLateFeeSnapshot; }

    public double getMaxLateFeeSnapshot() { return maxLateFeeSnapshot; }
    public void setMaxLateFeeSnapshot(double maxLateFeeSnapshot) { this.maxLateFeeSnapshot = maxLateFeeSnapshot; }

    public String getTermsTextSnapshot() { return termsTextSnapshot; }
    public void setTermsTextSnapshot(String termsTextSnapshot) { this.termsTextSnapshot = termsTextSnapshot; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }

    public Enums.AgreementStatus getStatus() { return status; }
    public void setStatus(Enums.AgreementStatus status) { this.status = status; }
}
