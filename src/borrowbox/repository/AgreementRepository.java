package borrowbox.repository;

import borrowbox.model.BorrowingAgreement;
import borrowbox.model.Enums;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Persistent CSV repository for Digital Borrowing Agreements and their immutable term snapshots.
 */
public class AgreementRepository {
    private static final String AGREEMENTS_FILE = "agreements.csv";
    private static final List<String> HEADERS = Arrays.asList(
            "agreementId", "transactionId", "requestId",
            "borrowerId", "borrowerName", "borrowerUsn",
            "lenderId", "lenderName", "lenderUsn",
            "itemId", "itemName", "itemCategory", "itemDescription", "itemCondition",
            "declaredReplacementValue", "categoryMinimumCompensation", "proposedLostCompensation",
            "borrowingDate", "expectedReturnDate", "dailyLateFeeSnapshot", "maxLateFeeSnapshot",
            "termsTextSnapshot", "createdAt", "acceptedAt", "status"
    );

    private final FileStorageManager storage;
    private final Map<String, BorrowingAgreement> byId = new LinkedHashMap<>();

    public AgreementRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        byId.clear();
        for (List<String> r : storage.readCsv(AGREEMENTS_FILE)) {
            if (r.size() < 20) continue;
            BorrowingAgreement ag = new BorrowingAgreement();
            ag.setAgreementId(FileStorageManager.col(r, 0));
            ag.setTransactionId(FileStorageManager.col(r, 1));
            ag.setRequestId(FileStorageManager.col(r, 2));
            ag.setBorrowerId(FileStorageManager.col(r, 3));
            ag.setBorrowerName(FileStorageManager.col(r, 4));
            ag.setBorrowerUsn(FileStorageManager.col(r, 5));
            ag.setLenderId(FileStorageManager.col(r, 6));
            ag.setLenderName(FileStorageManager.col(r, 7));
            ag.setLenderUsn(FileStorageManager.col(r, 8));
            ag.setItemId(FileStorageManager.col(r, 9));
            ag.setItemName(FileStorageManager.col(r, 10));
            ag.setItemCategory(Enums.ItemCategory.fromLabel(FileStorageManager.col(r, 11)));
            ag.setItemDescription(FileStorageManager.col(r, 12));
            ag.setItemCondition(Enums.ItemCondition.fromLabel(FileStorageManager.col(r, 13)));
            ag.setDeclaredReplacementValue(FileStorageManager.colDouble(r, 14, 0.0));
            ag.setCategoryMinimumCompensation(FileStorageManager.colDouble(r, 15, 100.0));
            ag.setProposedLostCompensation(FileStorageManager.colDouble(r, 16, 100.0));
            ag.setBorrowingDate(DateUtils.parseDate(FileStorageManager.col(r, 17)));
            ag.setExpectedReturnDate(DateUtils.parseDate(FileStorageManager.col(r, 18)));
            ag.setDailyLateFeeSnapshot(FileStorageManager.colDouble(r, 19, 10.0));
            ag.setMaxLateFeeSnapshot(FileStorageManager.colDouble(r, 20, 200.0));
            ag.setTermsTextSnapshot(FileStorageManager.col(r, 21));
            ag.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 22)));
            String acc = FileStorageManager.col(r, 23);
            ag.setAcceptedAt(acc.isBlank() ? null : DateUtils.parseDateTime(acc));
            ag.setStatus(Enums.AgreementStatus.fromText(FileStorageManager.col(r, 24)));
            if (!ag.getAgreementId().isBlank()) {
                byId.put(ag.getAgreementId(), ag);
            }
        }
    }

    public synchronized void saveAll() {
        List<List<String>> rows = new ArrayList<>();
        for (BorrowingAgreement ag : byId.values()) {
            rows.add(Arrays.asList(
                    ag.getAgreementId(), ag.getTransactionId(), ag.getRequestId(),
                    ag.getBorrowerId(), ag.getBorrowerName(), ag.getBorrowerUsn(),
                    ag.getLenderId(), ag.getLenderName(), ag.getLenderUsn(),
                    ag.getItemId(), ag.getItemName(),
                    ag.getItemCategory() != null ? ag.getItemCategory().name() : Enums.ItemCategory.OTHER.name(),
                    ag.getItemDescription(),
                    ag.getItemCondition() != null ? ag.getItemCondition().name() : Enums.ItemCondition.GOOD.name(),
                    String.format("%.2f", ag.getDeclaredReplacementValue()),
                    String.format("%.2f", ag.getCategoryMinimumCompensation()),
                    String.format("%.2f", ag.getProposedLostCompensation()),
                    DateUtils.toStorageDate(ag.getBorrowingDate()),
                    DateUtils.toStorageDate(ag.getExpectedReturnDate()),
                    String.format("%.2f", ag.getDailyLateFeeSnapshot()),
                    String.format("%.2f", ag.getMaxLateFeeSnapshot()),
                    ag.getTermsTextSnapshot(),
                    DateUtils.toStorageDateTime(ag.getCreatedAt()),
                    DateUtils.toStorageDateTime(ag.getAcceptedAt()),
                    ag.getStatus().name()
            ));
        }
        storage.writeCsv(AGREEMENTS_FILE, HEADERS, rows);
    }

    public synchronized void save(BorrowingAgreement agreement) {
        byId.put(agreement.getAgreementId(), agreement);
        saveAll();
    }

    public synchronized Optional<BorrowingAgreement> findById(String agreementId) {
        return Optional.ofNullable(byId.get(agreementId));
    }

    public synchronized Optional<BorrowingAgreement> findByTransactionId(String transactionId) {
        return byId.values().stream()
                .filter(a -> transactionId != null && transactionId.equals(a.getTransactionId()))
                .findFirst();
    }

    public synchronized List<BorrowingAgreement> findAll() {
        List<BorrowingAgreement> list = new ArrayList<>(byId.values());
        Collections.reverse(list);
        return list;
    }

    public synchronized List<BorrowingAgreement> findForStudent(String studentId) {
        List<BorrowingAgreement> list = new ArrayList<>();
        for (BorrowingAgreement ag : byId.values()) {
            if (studentId.equals(ag.getBorrowerId()) || studentId.equals(ag.getLenderId())) {
                list.add(ag);
            }
        }
        Collections.reverse(list);
        return list;
    }
}
