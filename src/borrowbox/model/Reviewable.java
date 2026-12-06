package borrowbox.model;

/**
 * Contract for entities (items and users) that can receive star ratings and reviews.
 */
public interface Reviewable {
    String getReviewTargetId();
    String getReviewTargetName();
    double getAverageRating();
}
