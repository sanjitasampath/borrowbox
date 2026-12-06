package borrowbox.controller;

import borrowbox.model.*;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;
import borrowbox.service.NotificationService;
import borrowbox.util.ValidationUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coordinates community features: Reviews, Wishlists, Lost & Found reports, and Damage reports.
 */
public class CommunityController {
    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final StudentRepository studentRepo;
    private final NotificationService notificationService;

    public CommunityController(TransactionRepository txRepo, ItemRepository itemRepo,
                               StudentRepository studentRepo, NotificationService notificationService) {
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.studentRepo = studentRepo;
        this.notificationService = notificationService;
    }

    // --- Reviews ---
    public boolean hasUserReviewedTransaction(String transactionId, String reviewerId) {
        return txRepo.getReviews().stream()
                .anyMatch(r -> transactionId.equals(r.getTransactionId()) && reviewerId.equals(r.getReviewerId()));
    }

    public Review submitReview(BorrowTransaction tx, Student reviewer,
                               int communication, int timelyReturn, int itemCondition, int overall,
                               String comment) {
        if (tx == null || tx.getStatus() != Enums.BorrowStatus.RETURNED) {
            throw new IllegalStateException("Reviews can only be submitted after the transaction is completed.");
        }
        if (hasUserReviewedTransaction(tx.getId(), reviewer.getId())) {
            throw new IllegalStateException("You have already reviewed this transaction.");
        }
        String targetId;
        String targetName;
        if (reviewer.getId().equals(tx.getBorrowerId())) {
            targetId = tx.getOwnerId();
            targetName = tx.getOwnerName();
        } else if (reviewer.getId().equals(tx.getOwnerId())) {
            targetId = tx.getBorrowerId();
            targetName = tx.getBorrowerName();
        } else {
            throw new IllegalArgumentException("Only participants of the transaction can leave a review.");
        }

        Review rev = new Review();
        rev.setId("REV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rev.setTransactionId(tx.getId());
        rev.setItemId(tx.getItemId());
        rev.setItemName(tx.getItemName());
        rev.setReviewerId(reviewer.getId());
        rev.setReviewerName(reviewer.getFullName());
        rev.setTargetUserId(targetId);
        rev.setTargetUserName(targetName);
        rev.setCommunicationRating(clampStar(communication));
        rev.setTimelyReturnRating(clampStar(timelyReturn));
        rev.setItemConditionRating(clampStar(itemCondition));
        rev.setOverallRating(clampStar(overall));
        rev.setComment(comment == null ? "" : comment.trim());
        txRepo.addReview(rev);

        recalculateRatings(tx.getItemId(), targetId);
        notificationService.sendToUserId(targetId, Enums.NotificationType.REVIEW_RECEIVED,
                "New Review Received",
                reviewer.getFullName() + " rated you " + rev.getOverallRating() + "/5 for \"" + tx.getItemName() + "\".",
                rev.getId());
        return rev;
    }

    private void recalculateRatings(String itemId, String targetUserId) {
        List<Review> itemReviews = txRepo.getReviews().stream()
                .filter(r -> itemId.equals(r.getItemId()))
                .toList();
        itemRepo.findById(itemId).ifPresent(item -> {
            item.setReviewCount(itemReviews.size());
            item.setAverageRating(itemReviews.stream().mapToInt(Review::getOverallRating).average().orElse(0.0));
            itemRepo.saveItem(item);
        });

        List<Review> userReviews = txRepo.getReviews().stream()
                .filter(r -> targetUserId.equals(r.getTargetUserId()))
                .toList();
        studentRepo.findStudentById(targetUserId).ifPresent(student -> {
            student.setReviewCount(userReviews.size());
            student.setAverageRating(userReviews.stream().mapToDouble(Review::getCompositeScore).average().orElse(0.0));
            studentRepo.saveStudent(student);
        });
    }

    public List<Review> getReviewsForUser(String userId) {
        return txRepo.getReviews().stream()
                .filter(r -> userId.equals(r.getTargetUserId()))
                .collect(Collectors.toList());
    }

    public List<Review> getReviewsForItem(String itemId) {
        return txRepo.getReviews().stream()
                .filter(r -> itemId.equals(r.getItemId()))
                .collect(Collectors.toList());
    }

    private int clampStar(int val) {
        return Math.max(1, Math.min(5, val));
    }

    // --- Wishlist ---
    public boolean isWishlisted(String studentId, String itemId) {
        return itemRepo.isWishlisted(studentId, itemId);
    }

    public boolean toggleWishlist(String studentId, String itemId) {
        return itemRepo.toggleWishlist(studentId, itemId);
    }

    public List<Item> getWishlist(String studentId) {
        return itemRepo.getWishlistItems(studentId);
    }

    // --- Lost & Found ---
    public LostFoundReport submitLostFoundReport(Student reporter, Enums.LostFoundType type,
                                                 String itemName, Enums.ItemCategory category,
                                                 String description, LocalDate date,
                                                 String location, String contactInfo) {
        if (ValidationUtils.isBlank(itemName) || ValidationUtils.isBlank(location) || ValidationUtils.isBlank(contactInfo)) {
            throw new IllegalArgumentException("Item name, location, and contact details are required.");
        }
        LostFoundReport report = new LostFoundReport();
        report.setId("LFR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        report.setReporterId(reporter.getId());
        report.setReporterName(reporter.getFullName());
        report.setReportType(type);
        report.setItemName(itemName.trim());
        report.setCategory(category);
        report.setDescription(description == null ? "" : description.trim());
        report.setIncidentDate(date != null ? date : LocalDate.now());
        report.setLocation(location.trim());
        report.setContactInfo(contactInfo.trim());
        txRepo.addLostFoundReport(report);
        return report;
    }

    public void markLostFoundRecovered(LostFoundReport report) {
        report.setStatus(Enums.LostFoundStatus.RECOVERED);
        txRepo.saveLostFoundReports();
    }

    public List<LostFoundReport> filterLostFound(String query, Enums.ItemCategory category, Enums.LostFoundType type) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return txRepo.getLostFoundReports().stream()
                .filter(r -> q.isEmpty()
                        || r.getItemName().toLowerCase().contains(q)
                        || r.getLocation().toLowerCase().contains(q)
                        || r.getDescription().toLowerCase().contains(q))
                .filter(r -> category == null || r.getCategory() == category)
                .filter(r -> type == null || r.getReportType() == type)
                .collect(Collectors.toList());
    }

    // --- Damage Reports ---
    public DamageReport submitDamageReport(BorrowTransaction tx, Student reporter, String description) {
        if (ValidationUtils.isBlank(description) || description.trim().length() < 6) {
            throw new IllegalArgumentException("Please describe the damage (at least 6 characters).");
        }
        DamageReport dr = new DamageReport();
        dr.setId("DMG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        dr.setTransactionId(tx.getId());
        dr.setItemId(tx.getItemId());
        dr.setItemName(tx.getItemName());
        dr.setReporterId(reporter.getId());
        dr.setReporterName(reporter.getFullName());
        dr.setDescription(description.trim());
        dr.setReportDate(LocalDate.now());
        txRepo.addDamageReport(dr);
        return dr;
    }

    public List<DamageReport> getDamageReportsForUser(String userId) {
        return txRepo.getDamageReports().stream()
                .filter(d -> userId.equals(d.getReporterId()))
                .collect(Collectors.toList());
    }
}
