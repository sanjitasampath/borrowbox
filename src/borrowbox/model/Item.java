package borrowbox.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a campus item listed for sharing by a student.
 */
public class Item implements Borrowable, Reviewable {
    private String id;
    private String name;
    private Enums.ItemCategory category;
    private String description;
    private Enums.ItemCondition condition;
    private boolean available;
    private String ownerId;
    private String ownerName;
    private String ownerDepartment;
    private int maxBorrowDays;
    private LocalDate dateListed;
    private int borrowCount;
    private double averageRating;
    private int reviewCount;
    private double declaredReplacementValue;
    private final List<LocalDate> blockedDates = new ArrayList<>();

    public Item() {
        this.available = true;
        this.dateListed = LocalDate.now();
        this.maxBorrowDays = 7;
    }

    public Item(String id, String name, Enums.ItemCategory category, String description,
                Enums.ItemCondition condition, boolean available, String ownerId,
                String ownerName, String ownerDepartment, int maxBorrowDays) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.condition = condition;
        this.available = available;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.ownerDepartment = ownerDepartment;
        this.maxBorrowDays = maxBorrowDays;
        this.dateListed = LocalDate.now();
    }

    @Override
    public boolean isCurrentlyAvailable() {
        return available && !blockedDates.contains(LocalDate.now());
    }

    @Override
    public boolean isAvailableOn(LocalDate startDate, LocalDate endDate) {
        if (!available || startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return false;
        }
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            if (blockedDates.contains(cursor)) {
                return false;
            }
            cursor = cursor.plusDays(1);
        }
        return true;
    }

    @Override
    public int getMaxBorrowDays() { return maxBorrowDays; }

    @Override
    public String getOwnerId() { return ownerId; }

    @Override
    public String getReviewTargetId() { return id; }

    @Override
    public String getReviewTargetName() { return name; }

    @Override
    public double getAverageRating() { return averageRating; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Enums.ItemCategory getCategory() { return category; }
    public void setCategory(Enums.ItemCategory category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Enums.ItemCondition getCondition() { return condition; }
    public void setCondition(Enums.ItemCondition condition) { this.condition = condition; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getOwnerDepartment() { return ownerDepartment; }
    public void setOwnerDepartment(String ownerDepartment) { this.ownerDepartment = ownerDepartment; }

    public void setMaxBorrowDays(int maxBorrowDays) { this.maxBorrowDays = maxBorrowDays; }

    public LocalDate getDateListed() { return dateListed; }
    public void setDateListed(LocalDate dateListed) { this.dateListed = dateListed; }

    public int getBorrowCount() { return borrowCount; }
    public void setBorrowCount(int borrowCount) { this.borrowCount = borrowCount; }

    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public double getDeclaredReplacementValue() { return declaredReplacementValue; }
    public void setDeclaredReplacementValue(double declaredReplacementValue) {
        this.declaredReplacementValue = Math.max(0.0, declaredReplacementValue);
    }

    public List<LocalDate> getBlockedDates() { return blockedDates; }
    public void setBlockedDates(List<LocalDate> dates) {
        blockedDates.clear();
        if (dates != null) {
            for (LocalDate d : dates) {
                if (d != null && !blockedDates.contains(d)) {
                    blockedDates.add(d);
                }
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Item other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
