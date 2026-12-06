package borrowbox.model;

/**
 * Represents a campus student who can lend, borrow, review, and earn trust & badges.
 */
public class Student extends User implements Reviewable {
    public static final int DEFAULT_TRUST_SCORE = 100;
    public static final int MIN_TRUST_SCORE = 0;
    public static final int MAX_TRUST_SCORE = 100;

    private int semester;
    private int trustScore;
    private int totalBorrowed;
    private int totalReturnedOnTime;
    private int totalLateReturns;
    private int totalFailedReturns;
    private int totalLent;
    private double averageRating;
    private int reviewCount;
    private boolean dueRemindersEnabled = true;
    private int unresolvedCaseCount;
    private Enums.BorrowingEligibility borrowingEligibility = Enums.BorrowingEligibility.ELIGIBLE;
    private boolean adminBorrowingRestricted;
    private String adminRestrictionReason = "";

    public Student() {
        super();
        setRole(Enums.UserRole.STUDENT);
        this.trustScore = DEFAULT_TRUST_SCORE;
    }

    public Student(String id, String fullName, String usn, String email,
                   String passwordHash, String department, int semester, String phoneNumber) {
        super(id, fullName, usn, email, passwordHash, department, phoneNumber, Enums.UserRole.STUDENT);
        this.semester = semester;
        this.trustScore = DEFAULT_TRUST_SCORE;
    }

    public String getUsn() {
        return getIdentifier();
    }

    public void setUsn(String usn) {
        setIdentifier(usn);
    }

    public Enums.TrustLevel getTrustLevel() {
        return Enums.TrustLevel.forScore(trustScore);
    }

    public double getSuccessRate() {
        int completed = totalReturnedOnTime + totalLateReturns + totalFailedReturns;
        if (completed == 0) {
            return 100.0;
        }
        return (totalReturnedOnTime * 100.0) / completed;
    }

    public void adjustTrustScore(int delta) {
        int updated = this.trustScore + delta;
        this.trustScore = Math.max(MIN_TRUST_SCORE, Math.min(MAX_TRUST_SCORE, updated));
    }

    @Override
    public String getDashboardTitle() {
        return "BorrowBox Student Workspace";
    }

    @Override
    public boolean canBorrowItems() {
        return isActive()
                && trustScore >= 20
                && !adminBorrowingRestricted
                && borrowingEligibility != Enums.BorrowingEligibility.RESTRICTED;
    }

    @Override
    public boolean canManageSystem() {
        return false;
    }

    @Override
    public String getRoleSummary() {
        return getDepartment() + " • Sem " + semester + " • Trust " + trustScore;
    }

    @Override
    public boolean canReceiveNotification(Enums.NotificationType type) {
        if (!super.canReceiveNotification(type)) return false;
        if (type == Enums.NotificationType.DUE_REMINDER && !dueRemindersEnabled) {
            return false;
        }
        return true;
    }

    @Override
    public String getReviewTargetId() {
        return getId();
    }

    @Override
    public String getReviewTargetName() {
        return getFullName();
    }

    @Override
    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }

    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }

    public int getTrustScore() { return trustScore; }
    public void setTrustScore(int trustScore) {
        this.trustScore = Math.max(MIN_TRUST_SCORE, Math.min(MAX_TRUST_SCORE, trustScore));
    }

    public int getTotalBorrowed() { return totalBorrowed; }
    public void setTotalBorrowed(int totalBorrowed) { this.totalBorrowed = totalBorrowed; }

    public int getTotalReturnedOnTime() { return totalReturnedOnTime; }
    public void setTotalReturnedOnTime(int totalReturnedOnTime) { this.totalReturnedOnTime = totalReturnedOnTime; }

    public int getTotalLateReturns() { return totalLateReturns; }
    public void setTotalLateReturns(int totalLateReturns) { this.totalLateReturns = totalLateReturns; }

    public int getTotalFailedReturns() { return totalFailedReturns; }
    public void setTotalFailedReturns(int totalFailedReturns) { this.totalFailedReturns = totalFailedReturns; }

    public int getTotalLent() { return totalLent; }
    public void setTotalLent(int totalLent) { this.totalLent = totalLent; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public boolean isDueRemindersEnabled() { return dueRemindersEnabled; }
    public void setDueRemindersEnabled(boolean dueRemindersEnabled) { this.dueRemindersEnabled = dueRemindersEnabled; }

    public int getUnresolvedCaseCount() { return unresolvedCaseCount; }
    public void setUnresolvedCaseCount(int unresolvedCaseCount) {
        this.unresolvedCaseCount = Math.max(0, unresolvedCaseCount);
    }

    public Enums.BorrowingEligibility getBorrowingEligibility() { return borrowingEligibility; }
    public void setBorrowingEligibility(Enums.BorrowingEligibility borrowingEligibility) {
        this.borrowingEligibility = borrowingEligibility == null ? Enums.BorrowingEligibility.ELIGIBLE : borrowingEligibility;
    }

    public boolean isAdminBorrowingRestricted() { return adminBorrowingRestricted; }
    public void setAdminBorrowingRestricted(boolean adminBorrowingRestricted) {
        this.adminBorrowingRestricted = adminBorrowingRestricted;
    }

    public String getAdminRestrictionReason() { return adminRestrictionReason; }
    public void setAdminRestrictionReason(String adminRestrictionReason) {
        this.adminRestrictionReason = adminRestrictionReason == null ? "" : adminRestrictionReason;
    }
}
