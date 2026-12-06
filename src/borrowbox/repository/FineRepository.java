package borrowbox.repository;

import borrowbox.model.Enums;
import borrowbox.model.Fine;
import borrowbox.model.LostItemReport;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Repository persisting Fines, Lost Item Reports, and configurable compensation/late-fee rules.
 */
public class FineRepository {
    private static final String FINES_FILE = "fines.csv";
    private static final String LOST_REPORTS_FILE = "lost_item_reports.csv";
    private static final String POLICY_FILE = "compensation_config.csv";

    private final FileStorageManager storage;
    private final List<Fine> fines = new ArrayList<>();
    private final List<LostItemReport> lostItemReports = new ArrayList<>();
    private final Map<Enums.ItemCategory, Double> categoryMinimums = new EnumMap<>(Enums.ItemCategory.class);
    private double dailyLateFee = 10.0;
    private double maxLateFee = 200.0;
    private int caseResponseDays = 3;

    public FineRepository(FileStorageManager storage) {
        this.storage = storage;
        initDefaultCategoryMinimums();
        reload();
    }

    private void initDefaultCategoryMinimums() {
        categoryMinimums.put(Enums.ItemCategory.BOOKS_NOTES, 100.0);
        categoryMinimums.put(Enums.ItemCategory.ELECTRONICS, 500.0);
        categoryMinimums.put(Enums.ItemCategory.CALCULATORS, 200.0);
        categoryMinimums.put(Enums.ItemCategory.LAB_EQUIPMENT, 300.0);
        categoryMinimums.put(Enums.ItemCategory.ACCESSORIES, 100.0);
        categoryMinimums.put(Enums.ItemCategory.STATIONERY, 50.0);
        categoryMinimums.put(Enums.ItemCategory.SPORTS_EQUIPMENT, 200.0);
        categoryMinimums.put(Enums.ItemCategory.CLOTHING, 150.0);
        categoryMinimums.put(Enums.ItemCategory.OTHER, 100.0);
    }

    public synchronized void reload() {
        fines.clear();
        lostItemReports.clear();

        for (List<String> r : storage.readCsv(FINES_FILE)) {
            if (r.size() < 14) continue;
            Fine f = new Fine();
            f.setFineId(FileStorageManager.col(r, 0));
            f.setTransactionId(FileStorageManager.col(r, 1));
            f.setItemId(FileStorageManager.col(r, 2));
            f.setItemName(FileStorageManager.col(r, 3));
            f.setBorrowerId(FileStorageManager.col(r, 4));
            f.setBorrowerName(FileStorageManager.col(r, 5));
            f.setLenderId(FileStorageManager.col(r, 6));
            f.setLenderName(FileStorageManager.col(r, 7));
            f.setCategory(Enums.FineCategory.fromText(FileStorageManager.col(r, 8)));
            f.setAmount(FileStorageManager.colDouble(r, 9, 0.0));
            f.setCalculationBreakdown(FileStorageManager.col(r, 10));
            f.setIssuedDate(DateUtils.parseDate(FileStorageManager.col(r, 11)));
            f.setPaymentDeadline(DateUtils.parseDate(FileStorageManager.col(r, 12)));
            f.setStatus(Enums.FineStatus.fromText(FileStorageManager.col(r, 13)));
            f.setRelatedCaseId(FileStorageManager.col(r, 14));
            f.setRelatedReportId(FileStorageManager.col(r, 15));
            f.setAdminNote(FileStorageManager.col(r, 16));
            f.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 17)));
            f.setUpdatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 18)));
            fines.add(f);
        }

        for (List<String> r : storage.readCsv(LOST_REPORTS_FILE)) {
            if (r.size() < 12) continue;
            LostItemReport lr = new LostItemReport();
            lr.setReportId(FileStorageManager.col(r, 0));
            lr.setTransactionId(FileStorageManager.col(r, 1));
            lr.setItemId(FileStorageManager.col(r, 2));
            lr.setItemName(FileStorageManager.col(r, 3));
            lr.setBorrowerId(FileStorageManager.col(r, 4));
            lr.setBorrowerName(FileStorageManager.col(r, 5));
            lr.setLenderId(FileStorageManager.col(r, 6));
            lr.setLenderName(FileStorageManager.col(r, 7));
            lr.setDescription(FileStorageManager.col(r, 8));
            lr.setIncidentDate(DateUtils.parseDate(FileStorageManager.col(r, 9)));
            lr.setStatus(Enums.LostIncidentStatus.fromText(FileStorageManager.col(r, 10)));
            lr.setLenderNote(FileStorageManager.col(r, 11));
            lr.setCalculatedCompensation(FileStorageManager.colDouble(r, 12, 0.0));
            lr.setCalculationBreakdown(FileStorageManager.col(r, 13));
            lr.setLinkedFineId(FileStorageManager.col(r, 14));
            lr.setLinkedCaseId(FileStorageManager.col(r, 15));
            lr.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 16)));
            lostItemReports.add(lr);
        }

        for (List<String> r : storage.readCsv(POLICY_FILE)) {
            if (r.size() < 2) continue;
            String key = FileStorageManager.col(r, 0);
            double val = FileStorageManager.colDouble(r, 1, -1);
            if (val < 0) continue;
            if ("dailyLateFee".equals(key)) {
                dailyLateFee = val;
            } else if ("maxLateFee".equals(key)) {
                maxLateFee = val;
            } else if ("caseResponseDays".equals(key)) {
                caseResponseDays = Math.max(1, (int) Math.round(val));
            } else if (key.startsWith("CAT_")) {
                try {
                    Enums.ItemCategory cat = Enums.ItemCategory.valueOf(key.substring(4));
                    categoryMinimums.put(cat, val);
                } catch (Exception ignored) {}
            }
        }
    }

    public synchronized void saveFines() {
        List<List<String>> rows = new ArrayList<>();
        for (Fine f : fines) {
            rows.add(Arrays.asList(
                    f.getFineId(), f.getTransactionId(), f.getItemId(), f.getItemName(),
                    f.getBorrowerId(), f.getBorrowerName(), f.getLenderId(), f.getLenderName(),
                    f.getCategory().name(), String.format("%.2f", f.getAmount()),
                    f.getCalculationBreakdown(), DateUtils.toStorageDate(f.getIssuedDate()),
                    DateUtils.toStorageDate(f.getPaymentDeadline()), f.getStatus().name(),
                    f.getRelatedCaseId(), f.getRelatedReportId(), f.getAdminNote(),
                    DateUtils.toStorageDateTime(f.getCreatedAt()), DateUtils.toStorageDateTime(f.getUpdatedAt())
            ));
        }
        storage.writeCsv(FINES_FILE, Arrays.asList(
                "fineId", "transactionId", "itemId", "itemName", "borrowerId", "borrowerName",
                "lenderId", "lenderName", "category", "amount", "breakdown", "issuedDate",
                "paymentDeadline", "status", "relatedCaseId", "relatedReportId", "adminNote",
                "createdAt", "updatedAt"
        ), rows);
    }

    public synchronized void saveLostItemReports() {
        List<List<String>> rows = new ArrayList<>();
        for (LostItemReport lr : lostItemReports) {
            rows.add(Arrays.asList(
                    lr.getReportId(), lr.getTransactionId(), lr.getItemId(), lr.getItemName(),
                    lr.getBorrowerId(), lr.getBorrowerName(), lr.getLenderId(), lr.getLenderName(),
                    lr.getDescription(), DateUtils.toStorageDate(lr.getIncidentDate()),
                    lr.getStatus().name(), lr.getLenderNote(),
                    String.format("%.2f", lr.getCalculatedCompensation()), lr.getCalculationBreakdown(),
                    lr.getLinkedFineId(), lr.getLinkedCaseId(), DateUtils.toStorageDateTime(lr.getCreatedAt())
            ));
        }
        storage.writeCsv(LOST_REPORTS_FILE, Arrays.asList(
                "reportId", "transactionId", "itemId", "itemName", "borrowerId", "borrowerName",
                "lenderId", "lenderName", "description", "incidentDate", "status", "lenderNote",
                "calculatedCompensation", "breakdown", "linkedFineId", "linkedCaseId", "createdAt"
        ), rows);
    }

    public synchronized void savePolicyConfig() {
        List<List<String>> rows = new ArrayList<>();
        rows.add(Arrays.asList("dailyLateFee", String.format("%.2f", dailyLateFee)));
        rows.add(Arrays.asList("maxLateFee", String.format("%.2f", maxLateFee)));
        rows.add(Arrays.asList("caseResponseDays", String.valueOf(caseResponseDays)));
        for (Map.Entry<Enums.ItemCategory, Double> e : categoryMinimums.entrySet()) {
            rows.add(Arrays.asList("CAT_" + e.getKey().name(), String.format("%.2f", e.getValue())));
        }
        storage.writeCsv(POLICY_FILE, Arrays.asList("key", "value"), rows);
    }

    public synchronized List<Fine> getAllFines() { return new ArrayList<>(fines); }
    public synchronized void addFine(Fine fine) { fines.add(0, fine); saveFines(); }
    public synchronized Optional<Fine> findFineById(String fineId) {
        return fines.stream().filter(f -> f.getFineId().equals(fineId)).findFirst();
    }

    public synchronized List<LostItemReport> getLostItemReports() { return new ArrayList<>(lostItemReports); }
    public synchronized void addLostItemReport(LostItemReport lr) { lostItemReports.add(0, lr); saveLostItemReports(); }
    public synchronized Optional<LostItemReport> findLostReportById(String reportId) {
        return lostItemReports.stream().filter(r -> r.getReportId().equals(reportId)).findFirst();
    }

    public synchronized double getCategoryMinimum(Enums.ItemCategory category) {
        return categoryMinimums.getOrDefault(category == null ? Enums.ItemCategory.OTHER : category, 100.0);
    }

    public synchronized Map<Enums.ItemCategory, Double> getAllCategoryMinimums() {
        return new EnumMap<>(categoryMinimums);
    }

    public synchronized void setCategoryMinimum(Enums.ItemCategory category, double amount) {
        categoryMinimums.put(category, Math.max(0.0, amount));
        savePolicyConfig();
    }

    public synchronized double getDailyLateFee() { return dailyLateFee; }
    public synchronized void setDailyLateFee(double dailyLateFee) {
        this.dailyLateFee = Math.max(0.0, dailyLateFee);
        savePolicyConfig();
    }

    public synchronized double getMaxLateFee() { return maxLateFee; }
    public synchronized void setMaxLateFee(double maxLateFee) {
        this.maxLateFee = Math.max(0.0, maxLateFee);
        savePolicyConfig();
    }

    public synchronized int getCaseResponseDays() { return caseResponseDays; }
    public synchronized void setCaseResponseDays(int days) {
        this.caseResponseDays = Math.max(1, days);
        savePolicyConfig();
    }
}
