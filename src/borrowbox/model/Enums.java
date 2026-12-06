package borrowbox.model;

/**
 * Custom exceptions and domain enumerations for BorrowBox.
 */
public final class Enums {
    private Enums() {}

    public enum UserRole {
        STUDENT("Student"),
        ADMIN("Administrator");

        private final String label;
        UserRole(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum AccountStatus {
        ACTIVE("Active"),
        SUSPENDED("Suspended");

        private final String label;
        AccountStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum ItemCategory {
        BOOKS_NOTES("Books and Notes"),
        ELECTRONICS("Electronics"),
        CALCULATORS("Calculators"),
        LAB_EQUIPMENT("Lab Equipment"),
        ACCESSORIES("Accessories"),
        STATIONERY("Stationery"),
        SPORTS_EQUIPMENT("Sports Equipment"),
        CLOTHING("Clothing"),
        OTHER("Other");

        private final String label;
        ItemCategory(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static ItemCategory fromLabel(String text) {
            if (text == null) return OTHER;
            for (ItemCategory c : values()) {
                if (c.name().equalsIgnoreCase(text.trim()) || c.label.equalsIgnoreCase(text.trim())) {
                    return c;
                }
            }
            return OTHER;
        }
    }

    public enum ItemCondition {
        LIKE_NEW("Like New"),
        GOOD("Good"),
        FAIR("Fair"),
        WORN("Gently Worn");

        private final String label;
        ItemCondition(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static ItemCondition fromLabel(String text) {
            if (text == null) return GOOD;
            for (ItemCondition c : values()) {
                if (c.name().equalsIgnoreCase(text.trim()) || c.label.equalsIgnoreCase(text.trim())) {
                    return c;
                }
            }
            return GOOD;
        }
    }

    public enum BorrowStatus {
        PENDING("Pending"),
        ACCEPTED("Accepted"),
        DECLINED("Declined"),
        REJECTED("Rejected"),
        BORROWED("Borrowed"),
        RETURN_REQUESTED("Return Requested"),
        RETURNED("Returned"),
        OVERDUE("Overdue"),
        LOST("Lost"),
        CANCELLED("Cancelled");

        private final String label;
        BorrowStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static BorrowStatus fromLabel(String text) {
            if (text == null) return PENDING;
            for (BorrowStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) {
                    return s;
                }
            }
            return PENDING;
        }
    }

    public enum TrustLevel {
        EXCELLENT("Excellent", 90, 100),
        RELIABLE("Reliable", 75, 89),
        AVERAGE("Average", 50, 74),
        NEEDS_IMPROVEMENT("Needs Improvement", 0, 49);

        private final String label;
        private final int min;
        private final int max;

        TrustLevel(String label, int min, int max) {
            this.label = label;
            this.min = min;
            this.max = max;
        }

        public String getLabel() { return label; }
        public int getMin() { return min; }
        public int getMax() { return max; }

        public static TrustLevel forScore(int score) {
            if (score >= 90) return EXCELLENT;
            if (score >= 75) return RELIABLE;
            if (score >= 50) return AVERAGE;
            return NEEDS_IMPROVEMENT;
        }
    }

    public enum LostFoundType {
        LOST("Lost"),
        FOUND("Found");

        private final String label;
        LostFoundType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum LostFoundStatus {
        OPEN("Open"),
        RECOVERED("Recovered");

        private final String label;
        LostFoundStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum DamageStatus {
        OPEN("Open"),
        UNDER_REVIEW("Under Review"),
        RESOLVED("Resolved");

        private final String label;
        DamageStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum DamageResponseStatus {
        AWAITING_BORROWER("Awaiting Borrower Response"),
        ACCEPTED_RESPONSIBILITY("Accepted Responsibility"),
        DENIED_RESPONSIBILITY("Denied Responsibility"),
        CASE_INITIATED("Case Initiated"),
        RESOLVED("Resolved");

        private final String label;
        DamageResponseStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static DamageResponseStatus fromText(String text) {
            if (text == null) return AWAITING_BORROWER;
            for (DamageResponseStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return AWAITING_BORROWER;
        }
    }

    public enum AgreementStatus {
        PENDING_ACCEPTANCE("Pending Acceptance"),
        ACCEPTED("Accepted"),
        DECLINED("Declined");

        private final String label;
        AgreementStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static AgreementStatus fromText(String text) {
            if (text == null) return PENDING_ACCEPTANCE;
            for (AgreementStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return PENDING_ACCEPTANCE;
        }
    }

    public enum FineCategory {
        LATE_RETURN("Late Return Fine"),
        LOST_ITEM("Lost Item Compensation"),
        DAMAGE_COMPENSATION("Damage Compensation");

        private final String label;
        FineCategory(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static FineCategory fromText(String text) {
            if (text == null) return LATE_RETURN;
            for (FineCategory c : values()) {
                if (c.name().equalsIgnoreCase(text.trim()) || c.label.equalsIgnoreCase(text.trim())) return c;
            }
            return LATE_RETURN;
        }
    }

    public enum FineStatus {
        PENDING("Pending"),
        AWAITING_OWNER_CONFIRMATION("Awaiting Owner Confirmation"),
        AWAITING_ADMIN_APPROVAL("Awaiting Admin Approval"),
        PAYMENT_PENDING("Payment Pending"),
        DISPUTED("Disputed"),
        PAID("Paid"),
        RESOLVED("Resolved"),
        REJECTED("Rejected");

        private final String label;
        FineStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static FineStatus fromText(String text) {
            if (text == null) return PENDING;
            for (FineStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return PENDING;
        }
    }

    public enum PaymentVerificationStatus {
        PENDING_VERIFICATION("Pending Verification"),
        VERIFIED("Verified"),
        REJECTED("Rejected");

        private final String label;
        PaymentVerificationStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static PaymentVerificationStatus fromText(String text) {
            if (text == null) return PENDING_VERIFICATION;
            for (PaymentVerificationStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return PENDING_VERIFICATION;
        }
    }

    public enum LostIncidentStatus {
        REPORTED("Reported"),
        OWNER_CONFIRMED("Owner Confirmed"),
        DISPUTED("Disputed"),
        RESOLVED("Resolved");

        private final String label;
        LostIncidentStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static LostIncidentStatus fromText(String text) {
            if (text == null) return REPORTED;
            for (LostIncidentStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return REPORTED;
        }
    }

    public enum CaseComplaintType {
        LOST_ITEM_DISPUTE("Lost Item Dispute"),
        DAMAGE_DISPUTE("Damage Dispute"),
        COMPENSATION_DISPUTE("Compensation Dispute");

        private final String label;
        CaseComplaintType(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static CaseComplaintType fromText(String text) {
            if (text == null) return DAMAGE_DISPUTE;
            for (CaseComplaintType t : values()) {
                if (t.name().equalsIgnoreCase(text.trim()) || t.label.equalsIgnoreCase(text.trim())) return t;
            }
            return DAMAGE_DISPUTE;
        }
    }

    public enum CaseStatus {
        FILED("Filed"),
        AWAITING_BORROWER_RESPONSE("Awaiting Borrower Response"),
        UNDER_ADMIN_REVIEW("Under Admin Review"),
        AWAITING_ADDITIONAL_EVIDENCE("Awaiting Additional Evidence"),
        UPHELD("Upheld"),
        REJECTED("Rejected"),
        RESOLVED("Resolved"),
        CLOSED("Closed");

        private final String label;
        CaseStatus(String label) { this.label = label; }
        public String getLabel() { return label; }

        public boolean isUnresolved() {
            return this == FILED
                    || this == AWAITING_BORROWER_RESPONSE
                    || this == UNDER_ADMIN_REVIEW
                    || this == AWAITING_ADDITIONAL_EVIDENCE
                    || this == UPHELD;
        }

        public boolean isFinalized() {
            return this == REJECTED || this == RESOLVED || this == CLOSED;
        }

        public static CaseStatus fromText(String text) {
            if (text == null) return FILED;
            for (CaseStatus s : values()) {
                if (s.name().equalsIgnoreCase(text.trim()) || s.label.equalsIgnoreCase(text.trim())) return s;
            }
            return FILED;
        }
    }

    public enum BorrowingEligibility {
        ELIGIBLE("Eligible"),
        WARNING("Warning"),
        FINAL_WARNING("Final Warning"),
        RESTRICTED("Restricted");

        private final String label;
        BorrowingEligibility(String label) { this.label = label; }
        public String getLabel() { return label; }

        public static BorrowingEligibility fromText(String text) {
            if (text == null) return ELIGIBLE;
            for (BorrowingEligibility e : values()) {
                if (e.name().equalsIgnoreCase(text.trim()) || e.label.equalsIgnoreCase(text.trim())) return e;
            }
            return ELIGIBLE;
        }
    }

    public enum NotificationType {
        BORROW_REQUEST("Borrow Request"),
        REQUEST_APPROVED("Request Approved"),
        REQUEST_REJECTED("Request Rejected"),
        AGREEMENT_CREATED("New Agreement"),
        AGREEMENT_ACCEPTED("Agreement Accepted"),
        AGREEMENT_DECLINED("Agreement Declined"),
        HANDOVER("Handover Update"),
        DUE_REMINDER("Due Reminder"),
        OVERDUE_ALERT("Overdue Alert"),
        RETURN_CONFIRMED("Return Confirmed"),
        ITEM_REPORTED_LOST("Item Reported Lost"),
        DAMAGE_REPORTED("Damage Reported"),
        FINE_ISSUED("New Fine Issued"),
        PAYMENT_PENDING("Payment Pending"),
        PAYMENT_VERIFIED("Payment Verified"),
        CASE_FILED("Case Filed"),
        CASE_RESPONSE_RECEIVED("Borrower Response"),
        CASE_DECISION_ISSUED("Admin Case Decision"),
        RESTRICTION_APPLIED("Borrowing Restricted"),
        PRIVILEGES_RESTORED("Privileges Restored"),
        REVIEW_RECEIVED("New Review"),
        ACHIEVEMENT_UNLOCKED("Achievement Unlocked"),
        SYSTEM("System");

        private final String label;
        NotificationType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum AchievementType {
        FIRST_BORROW("First Borrow", "Complete your first borrowing transaction."),
        RESPONSIBLE_BORROWER("Responsible Borrower", "Complete 5 on-time returns."),
        PERFECT_RECORD("Perfect Record", "Complete at least 3 borrowings with zero late returns."),
        SUPER_LENDER("Super Lender", "Successfully lend 5 items to fellow students."),
        COMMUNITY_CONTRIBUTOR("Community Contributor", "List 5 items for campus sharing."),
        TRUSTED_MEMBER("Trusted Member", "Reach a trust score of 95 or higher.");

        private final String title;
        private final String description;

        AchievementType(String title, String description) {
            this.title = title;
            this.description = description;
        }

        public String getTitle() { return title; }
        public String getDescription() { return description; }
    }
}
