package borrowbox.service;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.model.TrustScoreEntry;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Calculates and persists student trust score updates while preventing duplicate scoring.
 */
public class TrustScoreService {
    public static final int POINTS_ON_TIME = 5;
    public static final int POINTS_LATE = -5;
    public static final int POINTS_FAILED_RETURN = -20;
    public static final int POINTS_CONFIRMED_LOST = -15;
    public static final int POINTS_CONFIRMED_DAMAGE = -10;

    private final StudentRepository studentRepo;
    private final TransactionRepository txRepo;

    public TrustScoreService(StudentRepository studentRepo, TransactionRepository txRepo) {
        this.studentRepo = studentRepo;
        this.txRepo = txRepo;
    }

    public synchronized void recordReturnOutcome(BorrowTransaction tx, boolean failedToReturn) {
        if (tx == null || tx.isTrustScoreProcessed()) {
            return;
        }
        boolean alreadyInHistory = txRepo.getTrustHistory().stream()
                .anyMatch(e -> tx.getId().equals(e.getTransactionId()));
        if (alreadyInHistory) {
            tx.setTrustScoreProcessed(true);
            txRepo.saveTransactions();
            return;
        }

        Student borrower = studentRepo.findStudentById(tx.getBorrowerId()).orElse(null);
        if (borrower == null) return;

        int delta;
        String reason;
        if (failedToReturn) {
            delta = POINTS_FAILED_RETURN;
            borrower.setTotalFailedReturns(borrower.getTotalFailedReturns() + 1);
            reason = "Confirmed failure to return: " + tx.getItemName();
        } else {
            LocalDate returnDate = tx.getActualReturnDate() != null ? tx.getActualReturnDate() : LocalDate.now();
            boolean onTime = tx.getDueDate() == null || !returnDate.isAfter(tx.getDueDate());
            if (onTime) {
                delta = POINTS_ON_TIME;
                borrower.setTotalReturnedOnTime(borrower.getTotalReturnedOnTime() + 1);
                reason = "On-time return of " + tx.getItemName();
            } else {
                delta = POINTS_LATE;
                borrower.setTotalLateReturns(borrower.getTotalLateReturns() + 1);
                reason = "Late return of " + tx.getItemName();
            }
        }

        borrower.adjustTrustScore(delta);
        tx.setTrustScoreProcessed(true);
        studentRepo.saveStudent(borrower);
        txRepo.saveTransactions();

        txRepo.addTrustEntry(new TrustScoreEntry(
                "TST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                borrower.getId(), tx.getId(), delta, borrower.getTrustScore(), reason, tx.getId()
        ));
    }

    /**
     * Applies a one-time trust score deduction for a confirmed lost item, damage, or upheld case.
     * Duplicate deductions for the same referenceId + studentId are strictly prevented.
     */
    public synchronized boolean recordIncidentDeduction(String studentId, String transactionId,
                                                        String referenceId, int negativePoints,
                                                        String reason) {
        if (studentId == null || referenceId == null || referenceId.isBlank()) {
            return false;
        }
        boolean duplicate = txRepo.getTrustHistory().stream().anyMatch(e ->
                studentId.equals(e.getStudentId()) && referenceId.equals(e.getReferenceId()));
        if (duplicate) {
            return false;
        }
        Student student = studentRepo.findStudentById(studentId).orElse(null);
        if (student == null) return false;

        int delta = negativePoints > 0 ? -negativePoints : negativePoints;
        student.adjustTrustScore(delta);
        studentRepo.saveStudent(student);

        txRepo.addTrustEntry(new TrustScoreEntry(
                "TST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                studentId,
                transactionId == null ? "" : transactionId,
                delta,
                student.getTrustScore(),
                reason,
                referenceId
        ));
        return true;
    }

    public List<TrustScoreEntry> getHistoryForStudent(String studentId) {
        return txRepo.getTrustHistory().stream()
                .filter(e -> studentId.equals(e.getStudentId()))
                .collect(Collectors.toList());
    }

    public Enums.TrustLevel getTrustLevel(Student student) {
        return student == null ? Enums.TrustLevel.AVERAGE : student.getTrustLevel();
    }
}
