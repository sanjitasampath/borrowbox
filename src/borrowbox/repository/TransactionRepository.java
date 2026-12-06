package borrowbox.repository;

import borrowbox.model.*;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Repository managing borrow requests, transactions, reviews, notifications,
 * lost & found reports, damage reports, achievements, trust history, and system settings.
 */
public class TransactionRepository {
    private static final String REQUESTS_FILE = "borrow_requests.csv";
    private static final String TRANSACTIONS_FILE = "borrow_transactions.csv";
    private static final String REVIEWS_FILE = "reviews.csv";
    private static final String NOTIFICATIONS_FILE = "notifications.csv";
    private static final String LOST_FOUND_FILE = "lost_found_reports.csv";
    private static final String DAMAGE_FILE = "damage_reports.csv";
    private static final String ACHIEVEMENTS_FILE = "achievements.csv";
    private static final String TRUST_FILE = "trust_history.csv";
    private static final String SETTINGS_FILE = "settings.csv";

    private final FileStorageManager storage;
    private final List<BorrowRequest> requests = new ArrayList<>();
    private final List<BorrowTransaction> transactions = new ArrayList<>();
    private final List<Review> reviews = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final List<LostFoundReport> lostFoundReports = new ArrayList<>();
    private final List<DamageReport> damageReports = new ArrayList<>();
    private final List<Achievement> achievements = new ArrayList<>();
    private final List<TrustScoreEntry> trustHistory = new ArrayList<>();
    private int maxSimultaneousBorrowings = 3;

    public TransactionRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        requests.clear();
        transactions.clear();
        reviews.clear();
        notifications.clear();
        lostFoundReports.clear();
        damageReports.clear();
        achievements.clear();
        trustHistory.clear();

        for (List<String> r : storage.readCsv(REQUESTS_FILE)) {
            if (r.size() < 10) continue;
            BorrowRequest br = new BorrowRequest();
            br.setId(FileStorageManager.col(r, 0));
            br.setItemId(FileStorageManager.col(r, 1));
            br.setItemName(FileStorageManager.col(r, 2));
            br.setBorrowerId(FileStorageManager.col(r, 3));
            br.setBorrowerName(FileStorageManager.col(r, 4));
            br.setOwnerId(FileStorageManager.col(r, 5));
            br.setOwnerName(FileStorageManager.col(r, 6));
            br.setRequestedStartDate(DateUtils.parseDate(FileStorageManager.col(r, 7)));
            br.setRequestedEndDate(DateUtils.parseDate(FileStorageManager.col(r, 8)));
            br.setPurposeNote(FileStorageManager.col(r, 9));
            br.setStatus(Enums.BorrowStatus.fromLabel(FileStorageManager.col(r, 10)));
            br.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 11)));
            br.setDecisionNote(FileStorageManager.col(r, 12));
            br.setPickupLocation(FileStorageManager.col(r, 13));
            requests.add(br);
        }

        for (List<String> r : storage.readCsv(TRANSACTIONS_FILE)) {
            if (r.size() < 11) continue;
            BorrowTransaction tx = new BorrowTransaction();
            tx.setId(FileStorageManager.col(r, 0));
            tx.setRequestId(FileStorageManager.col(r, 1));
            tx.setItemId(FileStorageManager.col(r, 2));
            tx.setItemName(FileStorageManager.col(r, 3));
            tx.setBorrowerId(FileStorageManager.col(r, 4));
            tx.setBorrowerName(FileStorageManager.col(r, 5));
            tx.setOwnerId(FileStorageManager.col(r, 6));
            tx.setOwnerName(FileStorageManager.col(r, 7));
            tx.setStartDate(DateUtils.parseDate(FileStorageManager.col(r, 8)));
            tx.setDueDate(DateUtils.parseDate(FileStorageManager.col(r, 9)));
            tx.setActualReturnDate(DateUtils.parseDate(FileStorageManager.col(r, 10)));
            tx.setStatus(Enums.BorrowStatus.fromLabel(FileStorageManager.col(r, 11)));
            tx.setPickupLocation(FileStorageManager.col(r, 12));
            tx.setHandoverCode(FileStorageManager.col(r, 13));
            tx.setOwnerHandoverConfirmed(FileStorageManager.colBool(r, 14, false));
            tx.setBorrowerHandoverConfirmed(FileStorageManager.colBool(r, 15, false));
            tx.setTrustScoreProcessed(FileStorageManager.colBool(r, 16, false));
            tx.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 17)));
            tx.setUpdatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 18)));
            tx.setReturnNotes(FileStorageManager.col(r, 19));
            tx.setAgreementId(FileStorageManager.col(r, 20));
            tx.setAgreementAccepted(FileStorageManager.colBool(r, 21, true));
            tx.setReturnDateExtended(FileStorageManager.colBool(r, 22, false));
            tx.setOriginalDueDate(DateUtils.parseDate(FileStorageManager.col(r, 23)));
            transactions.add(tx);
        }

        for (List<String> r : storage.readCsv(REVIEWS_FILE)) {
            if (r.size() < 12) continue;
            Review rev = new Review();
            rev.setId(FileStorageManager.col(r, 0));
            rev.setTransactionId(FileStorageManager.col(r, 1));
            rev.setItemId(FileStorageManager.col(r, 2));
            rev.setItemName(FileStorageManager.col(r, 3));
            rev.setReviewerId(FileStorageManager.col(r, 4));
            rev.setReviewerName(FileStorageManager.col(r, 5));
            rev.setTargetUserId(FileStorageManager.col(r, 6));
            rev.setTargetUserName(FileStorageManager.col(r, 7));
            rev.setCommunicationRating(FileStorageManager.colInt(r, 8, 5));
            rev.setTimelyReturnRating(FileStorageManager.colInt(r, 9, 5));
            rev.setItemConditionRating(FileStorageManager.colInt(r, 10, 5));
            rev.setOverallRating(FileStorageManager.colInt(r, 11, 5));
            rev.setComment(FileStorageManager.col(r, 12));
            rev.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 13)));
            reviews.add(rev);
        }

        for (List<String> r : storage.readCsv(NOTIFICATIONS_FILE)) {
            if (r.size() < 6) continue;
            Notification n = new Notification();
            n.setId(FileStorageManager.col(r, 0));
            n.setUserId(FileStorageManager.col(r, 1));
            try {
                n.setType(Enums.NotificationType.valueOf(FileStorageManager.col(r, 2)));
            } catch (Exception e) {
                n.setType(Enums.NotificationType.SYSTEM);
            }
            n.setTitle(FileStorageManager.col(r, 3));
            n.setMessage(FileStorageManager.col(r, 4));
            n.setReferenceId(FileStorageManager.col(r, 5));
            n.setRead(FileStorageManager.colBool(r, 6, false));
            n.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 7)));
            notifications.add(n);
        }

        for (List<String> r : storage.readCsv(LOST_FOUND_FILE)) {
            if (r.size() < 10) continue;
            LostFoundReport lf = new LostFoundReport();
            lf.setId(FileStorageManager.col(r, 0));
            lf.setReporterId(FileStorageManager.col(r, 1));
            lf.setReporterName(FileStorageManager.col(r, 2));
            lf.setReportType("FOUND".equalsIgnoreCase(FileStorageManager.col(r, 3))
                    ? Enums.LostFoundType.FOUND : Enums.LostFoundType.LOST);
            lf.setItemName(FileStorageManager.col(r, 4));
            lf.setCategory(Enums.ItemCategory.fromLabel(FileStorageManager.col(r, 5)));
            lf.setDescription(FileStorageManager.col(r, 6));
            lf.setIncidentDate(DateUtils.parseDate(FileStorageManager.col(r, 7)));
            lf.setLocation(FileStorageManager.col(r, 8));
            lf.setContactInfo(FileStorageManager.col(r, 9));
            lf.setStatus("RECOVERED".equalsIgnoreCase(FileStorageManager.col(r, 10))
                    ? Enums.LostFoundStatus.RECOVERED : Enums.LostFoundStatus.OPEN);
            lf.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 11)));
            lostFoundReports.add(lf);
        }

        for (List<String> r : storage.readCsv(DAMAGE_FILE)) {
            if (r.size() < 8) continue;
            DamageReport dr = new DamageReport();
            dr.setId(FileStorageManager.col(r, 0));
            dr.setTransactionId(FileStorageManager.col(r, 1));
            dr.setItemId(FileStorageManager.col(r, 2));
            dr.setItemName(FileStorageManager.col(r, 3));
            dr.setReporterId(FileStorageManager.col(r, 4));
            dr.setReporterName(FileStorageManager.col(r, 5));
            dr.setDescription(FileStorageManager.col(r, 6));
            dr.setReportDate(DateUtils.parseDate(FileStorageManager.col(r, 7)));
            try {
                dr.setStatus(Enums.DamageStatus.valueOf(FileStorageManager.col(r, 8)));
            } catch (Exception e) {
                dr.setStatus(Enums.DamageStatus.OPEN);
            }
            dr.setResolutionNote(FileStorageManager.col(r, 9));
            dr.setBorrowerId(FileStorageManager.col(r, 10));
            dr.setBorrowerName(FileStorageManager.col(r, 11));
            dr.setLenderId(FileStorageManager.col(r, 12));
            dr.setLenderName(FileStorageManager.col(r, 13));
            dr.setLenderEvidence(FileStorageManager.col(r, 14));
            dr.setProposedCompensation(FileStorageManager.colDouble(r, 15, 0.0));
            dr.setBorrowerResponseStatus(Enums.DamageResponseStatus.fromText(FileStorageManager.col(r, 16)));
            dr.setBorrowerExplanation(FileStorageManager.col(r, 17));
            dr.setBorrowerEvidence(FileStorageManager.col(r, 18));
            dr.setLinkedFineId(FileStorageManager.col(r, 19));
            dr.setLinkedCaseId(FileStorageManager.col(r, 20));
            damageReports.add(dr);
        }

        for (List<String> r : storage.readCsv(ACHIEVEMENTS_FILE)) {
            if (r.size() < 3) continue;
            Achievement a = new Achievement();
            a.setId(FileStorageManager.col(r, 0));
            a.setStudentId(FileStorageManager.col(r, 1));
            try {
                a.setType(Enums.AchievementType.valueOf(FileStorageManager.col(r, 2)));
            } catch (Exception e) {
                continue;
            }
            a.setUnlockedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 3)));
            achievements.add(a);
        }

        for (List<String> r : storage.readCsv(TRUST_FILE)) {
            if (r.size() < 6) continue;
            TrustScoreEntry entry = new TrustScoreEntry();
            entry.setId(FileStorageManager.col(r, 0));
            entry.setStudentId(FileStorageManager.col(r, 1));
            entry.setTransactionId(FileStorageManager.col(r, 2));
            entry.setDelta(FileStorageManager.colInt(r, 3, 0));
            entry.setScoreAfter(FileStorageManager.colInt(r, 4, 100));
            entry.setReason(FileStorageManager.col(r, 5));
            entry.setTimestamp(DateUtils.parseDateTime(FileStorageManager.col(r, 6)));
            entry.setReferenceId(FileStorageManager.col(r, 7));
            trustHistory.add(entry);
        }

        for (List<String> r : storage.readCsv(SETTINGS_FILE)) {
            if (r.size() >= 2 && "maxSimultaneousBorrowings".equals(FileStorageManager.col(r, 0))) {
                maxSimultaneousBorrowings = Math.max(1, FileStorageManager.colInt(r, 1, 3));
            }
        }
    }

    public synchronized void saveRequests() {
        List<List<String>> rows = new ArrayList<>();
        for (BorrowRequest br : requests) {
            rows.add(Arrays.asList(
                    br.getId(), br.getItemId(), br.getItemName(), br.getBorrowerId(), br.getBorrowerName(),
                    br.getOwnerId(), br.getOwnerName(), DateUtils.toStorageDate(br.getRequestedStartDate()),
                    DateUtils.toStorageDate(br.getRequestedEndDate()), br.getPurposeNote(),
                    br.getStatus().name(), DateUtils.toStorageDateTime(br.getCreatedAt()),
                    br.getDecisionNote(), br.getPickupLocation()
            ));
        }
        storage.writeCsv(REQUESTS_FILE, Arrays.asList(
                "id", "itemId", "itemName", "borrowerId", "borrowerName", "ownerId", "ownerName",
                "startDate", "endDate", "purpose", "status", "createdAt", "decisionNote", "pickupLocation"
        ), rows);
    }

    public synchronized void saveTransactions() {
        List<List<String>> rows = new ArrayList<>();
        for (BorrowTransaction tx : transactions) {
            rows.add(Arrays.asList(
                    tx.getId(), tx.getRequestId(), tx.getItemId(), tx.getItemName(),
                    tx.getBorrowerId(), tx.getBorrowerName(), tx.getOwnerId(), tx.getOwnerName(),
                    DateUtils.toStorageDate(tx.getStartDate()), DateUtils.toStorageDate(tx.getDueDate()),
                    DateUtils.toStorageDate(tx.getActualReturnDate()), tx.getStatus().name(),
                    tx.getPickupLocation(), tx.getHandoverCode(),
                    String.valueOf(tx.isOwnerHandoverConfirmed()), String.valueOf(tx.isBorrowerHandoverConfirmed()),
                    String.valueOf(tx.isTrustScoreProcessed()), DateUtils.toStorageDateTime(tx.getCreatedAt()),
                    DateUtils.toStorageDateTime(tx.getUpdatedAt()), tx.getReturnNotes(),
                    tx.getAgreementId() == null ? "" : tx.getAgreementId(),
                    String.valueOf(tx.isAgreementAccepted()),
                    String.valueOf(tx.isReturnDateExtended()),
                    DateUtils.toStorageDate(tx.getOriginalDueDate())
            ));
        }
        storage.writeCsv(TRANSACTIONS_FILE, Arrays.asList(
                "id", "requestId", "itemId", "itemName", "borrowerId", "borrowerName", "ownerId", "ownerName",
                "startDate", "dueDate", "actualReturnDate", "status", "pickupLocation", "handoverCode",
                "ownerConfirmed", "borrowerConfirmed", "trustProcessed", "createdAt", "updatedAt", "returnNotes",
                "agreementId", "agreementAccepted", "returnDateExtended", "originalDueDate"
        ), rows);
    }

    public synchronized void saveReviews() {
        List<List<String>> rows = new ArrayList<>();
        for (Review rev : reviews) {
            rows.add(Arrays.asList(
                    rev.getId(), rev.getTransactionId(), rev.getItemId(), rev.getItemName(),
                    rev.getReviewerId(), rev.getReviewerName(), rev.getTargetUserId(), rev.getTargetUserName(),
                    String.valueOf(rev.getCommunicationRating()), String.valueOf(rev.getTimelyReturnRating()),
                    String.valueOf(rev.getItemConditionRating()), String.valueOf(rev.getOverallRating()),
                    rev.getComment(), DateUtils.toStorageDateTime(rev.getCreatedAt())
            ));
        }
        storage.writeCsv(REVIEWS_FILE, Arrays.asList(
                "id", "transactionId", "itemId", "itemName", "reviewerId", "reviewerName",
                "targetUserId", "targetUserName", "communication", "timelyReturn",
                "itemCondition", "overall", "comment", "createdAt"
        ), rows);
    }

    public synchronized void saveNotifications() {
        List<List<String>> rows = new ArrayList<>();
        for (Notification n : notifications) {
            rows.add(Arrays.asList(
                    n.getId(), n.getUserId(), n.getType().name(), n.getTitle(),
                    n.getMessage(), n.getReferenceId(), String.valueOf(n.isRead()),
                    DateUtils.toStorageDateTime(n.getCreatedAt())
            ));
        }
        storage.writeCsv(NOTIFICATIONS_FILE, Arrays.asList(
                "id", "userId", "type", "title", "message", "referenceId", "read", "createdAt"
        ), rows);
    }

    public synchronized void saveLostFoundReports() {
        List<List<String>> rows = new ArrayList<>();
        for (LostFoundReport lf : lostFoundReports) {
            rows.add(Arrays.asList(
                    lf.getId(), lf.getReporterId(), lf.getReporterName(), lf.getReportType().name(),
                    lf.getItemName(), lf.getCategory().name(), lf.getDescription(),
                    DateUtils.toStorageDate(lf.getIncidentDate()), lf.getLocation(),
                    lf.getContactInfo(), lf.getStatus().name(), DateUtils.toStorageDateTime(lf.getCreatedAt())
            ));
        }
        storage.writeCsv(LOST_FOUND_FILE, Arrays.asList(
                "id", "reporterId", "reporterName", "reportType", "itemName", "category",
                "description", "incidentDate", "location", "contactInfo", "status", "createdAt"
        ), rows);
    }

    public synchronized void saveDamageReports() {
        List<List<String>> rows = new ArrayList<>();
        for (DamageReport dr : damageReports) {
            rows.add(Arrays.asList(
                    dr.getId(), dr.getTransactionId(), dr.getItemId(), dr.getItemName(),
                    dr.getReporterId(), dr.getReporterName(), dr.getDescription(),
                    DateUtils.toStorageDate(dr.getReportDate()), dr.getStatus().name(), dr.getResolutionNote(),
                    dr.getBorrowerId() == null ? "" : dr.getBorrowerId(),
                    dr.getBorrowerName() == null ? "" : dr.getBorrowerName(),
                    dr.getLenderId() == null ? "" : dr.getLenderId(),
                    dr.getLenderName() == null ? "" : dr.getLenderName(),
                    dr.getLenderEvidence(), String.format("%.2f", dr.getProposedCompensation()),
                    dr.getBorrowerResponseStatus().name(), dr.getBorrowerExplanation(),
                    dr.getBorrowerEvidence(), dr.getLinkedFineId(), dr.getLinkedCaseId()
            ));
        }
        storage.writeCsv(DAMAGE_FILE, Arrays.asList(
                "id", "transactionId", "itemId", "itemName", "reporterId", "reporterName",
                "description", "reportDate", "status", "resolutionNote",
                "borrowerId", "borrowerName", "lenderId", "lenderName", "lenderEvidence",
                "proposedCompensation", "borrowerResponseStatus", "borrowerExplanation",
                "borrowerEvidence", "linkedFineId", "linkedCaseId"
        ), rows);
    }

    public synchronized void saveAchievements() {
        List<List<String>> rows = new ArrayList<>();
        for (Achievement a : achievements) {
            rows.add(Arrays.asList(
                    a.getId(), a.getStudentId(), a.getType().name(), DateUtils.toStorageDateTime(a.getUnlockedAt())
            ));
        }
        storage.writeCsv(ACHIEVEMENTS_FILE, Arrays.asList("id", "studentId", "type", "unlockedAt"), rows);
    }

    public synchronized void saveTrustHistory() {
        List<List<String>> rows = new ArrayList<>();
        for (TrustScoreEntry entry : trustHistory) {
            rows.add(Arrays.asList(
                    entry.getId(), entry.getStudentId(), entry.getTransactionId(),
                    String.valueOf(entry.getDelta()), String.valueOf(entry.getScoreAfter()),
                    entry.getReason(), DateUtils.toStorageDateTime(entry.getTimestamp()),
                    entry.getReferenceId() == null ? "" : entry.getReferenceId()
            ));
        }
        storage.writeCsv(TRUST_FILE, Arrays.asList(
                "id", "studentId", "transactionId", "delta", "scoreAfter", "reason", "timestamp", "referenceId"
        ), rows);
    }

    public synchronized void saveSettings() {
        List<List<String>> rows = Collections.singletonList(
                Arrays.asList("maxSimultaneousBorrowings", String.valueOf(maxSimultaneousBorrowings))
        );
        storage.writeCsv(SETTINGS_FILE, Arrays.asList("key", "value"), rows);
    }

    public synchronized List<BorrowRequest> getRequests() { return new ArrayList<>(requests); }
    public synchronized void addRequest(BorrowRequest req) { requests.add(req); saveRequests(); }

    public synchronized List<BorrowTransaction> getTransactions() { return new ArrayList<>(transactions); }
    public synchronized void addTransaction(BorrowTransaction tx) { transactions.add(tx); saveTransactions(); }

    public synchronized Optional<BorrowTransaction> findTransactionById(String id) {
        return transactions.stream().filter(t -> t.getId().equals(id)).findFirst();
    }

    public synchronized Optional<BorrowRequest> findRequestById(String id) {
        return requests.stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    public synchronized List<Review> getReviews() { return new ArrayList<>(reviews); }
    public synchronized void addReview(Review rev) { reviews.add(rev); saveReviews(); }

    public synchronized List<Notification> getNotifications() { return new ArrayList<>(notifications); }
    public synchronized void addNotification(Notification n) { notifications.add(0, n); saveNotifications(); }

    public synchronized List<LostFoundReport> getLostFoundReports() { return new ArrayList<>(lostFoundReports); }
    public synchronized void addLostFoundReport(LostFoundReport r) { lostFoundReports.add(0, r); saveLostFoundReports(); }

    public synchronized List<DamageReport> getDamageReports() { return new ArrayList<>(damageReports); }
    public synchronized void addDamageReport(DamageReport dr) { damageReports.add(0, dr); saveDamageReports(); }

    public synchronized List<Achievement> getAchievements() { return new ArrayList<>(achievements); }
    public synchronized void addAchievement(Achievement a) { achievements.add(a); saveAchievements(); }

    public synchronized List<TrustScoreEntry> getTrustHistory() { return new ArrayList<>(trustHistory); }
    public synchronized void addTrustEntry(TrustScoreEntry entry) { trustHistory.add(0, entry); saveTrustHistory(); }

    public synchronized int getMaxSimultaneousBorrowings() { return maxSimultaneousBorrowings; }
    public synchronized void setMaxSimultaneousBorrowings(int limit) {
        this.maxSimultaneousBorrowings = Math.max(1, limit);
        saveSettings();
    }
}
