package borrowbox.service;

import borrowbox.model.*;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.TransactionRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages lender damage claims, borrower responsibility responses, and fine generation.
 * Never automatically assumes borrower responsibility until accepted or decided via BorrowBox Cases.
 */
public class DamageManagementService {
    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final FineManagementService fineManagementService;
    private final TrustScoreService trustScoreService;
    private final CaseNotificationService caseNotificationService;

    public DamageManagementService(TransactionRepository txRepo, ItemRepository itemRepo,
                                   FineManagementService fineManagementService,
                                   TrustScoreService trustScoreService,
                                   CaseNotificationService caseNotificationService) {
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.fineManagementService = fineManagementService;
        this.trustScoreService = trustScoreService;
        this.caseNotificationService = caseNotificationService;
    }

    public synchronized DamageReport reportDamageByLender(String transactionId, String lenderId,
                                                         String description, String evidenceRef,
                                                         double proposedCompensation) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));
        if (!lenderId.equals(tx.getOwnerId())) {
            throw new SecurityException("Only the original lender can submit a damage claim for compensation.");
        }
        if (description == null || description.trim().length() < 6) {
            throw new IllegalArgumentException("Please describe the damage (at least 6 characters).");
        }
        if (proposedCompensation < 0) {
            throw new IllegalArgumentException("Proposed compensation cannot be negative.");
        }

        DamageReport dr = new DamageReport();
        dr.setId("DMG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        dr.setTransactionId(tx.getId());
        dr.setItemId(tx.getItemId());
        dr.setItemName(tx.getItemName());
        dr.setReporterId(tx.getOwnerId());
        dr.setReporterName(tx.getOwnerName());
        dr.setBorrowerId(tx.getBorrowerId());
        dr.setBorrowerName(tx.getBorrowerName());
        dr.setLenderId(tx.getOwnerId());
        dr.setLenderName(tx.getOwnerName());
        dr.setDescription(description.trim());
        dr.setLenderEvidence(evidenceRef == null ? "" : evidenceRef.trim());
        dr.setProposedCompensation(proposedCompensation);
        dr.setReportDate(LocalDate.now());
        dr.setStatus(Enums.DamageStatus.OPEN);
        dr.setBorrowerResponseStatus(Enums.DamageResponseStatus.AWAITING_BORROWER);
        txRepo.addDamageReport(dr);

        caseNotificationService.notifyDamageReported(
                tx.getBorrowerId(), tx.getOwnerName(), tx.getItemName(), dr.getId(), proposedCompensation);
        return dr;
    }

    public synchronized DamageReport respondToDamageReport(String reportId, String borrowerId,
                                                            boolean acceptResponsibility,
                                                            String explanation, String borrowerEvidence) {
        DamageReport dr = findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Damage report not found: " + reportId));
        if (!borrowerId.equals(dr.getBorrowerId())) {
            throw new SecurityException("Only the borrower named in this transaction can respond.");
        }
        if (dr.getBorrowerResponseStatus() == Enums.DamageResponseStatus.ACCEPTED_RESPONSIBILITY
                || dr.getBorrowerResponseStatus() == Enums.DamageResponseStatus.CASE_INITIATED
                || dr.getStatus() == Enums.DamageStatus.RESOLVED) {
            throw new IllegalStateException("This damage report has already been responded to or escalated.");
        }
        if (explanation == null || explanation.trim().length() < 4) {
            throw new IllegalArgumentException("Please provide a brief explanation for your response.");
        }

        dr.setBorrowerExplanation(explanation.trim());
        dr.setBorrowerEvidence(borrowerEvidence == null ? "" : borrowerEvidence.trim());

        if (acceptResponsibility) {
            dr.setBorrowerResponseStatus(Enums.DamageResponseStatus.ACCEPTED_RESPONSIBILITY);
            dr.setStatus(Enums.DamageStatus.RESOLVED);
            dr.setResolutionNote("Borrower accepted responsibility; compensation fine issued.");

            Fine fine = fineManagementService.createFineIfNotDuplicate(
                    dr.getTransactionId(),
                    dr.getItemId(),
                    dr.getItemName(),
                    dr.getBorrowerId(),
                    dr.getBorrowerName(),
                    dr.getLenderId(),
                    dr.getLenderName(),
                    Enums.FineCategory.DAMAGE_COMPENSATION,
                    dr.getProposedCompensation(),
                    "Accepted damage repair/replacement claim (" + dr.getId() + "): ₹"
                            + String.format("%.2f", dr.getProposedCompensation()),
                    Enums.FineStatus.PENDING,
                    "",
                    dr.getId(),
                    "Borrower accepted responsibility."
            );
            dr.setLinkedFineId(fine.getFineId());

            int deduction = calculateProportionateDamageDeduction(dr.getProposedCompensation(), dr.getItemId());
            trustScoreService.recordIncidentDeduction(
                    dr.getBorrowerId(),
                    dr.getTransactionId(),
                    dr.getId(),
                    deduction,
                    "Confirmed item damage (" + dr.getItemName() + ")"
            );
        } else {
            // Do NOT automatically decide responsibility; lender may now file a BorrowBox Case
            dr.setBorrowerResponseStatus(Enums.DamageResponseStatus.DENIED_RESPONSIBILITY);
            dr.setStatus(Enums.DamageStatus.UNDER_REVIEW);
            dr.setResolutionNote("Borrower denied responsibility. Lender may initiate a BorrowBox Case.");
        }
        txRepo.saveDamageReports();
        return dr;
    }

    public int calculateProportionateDamageDeduction(double compensationAmount, String itemId) {
        Item item = itemRepo.findById(itemId).orElse(null);
        double baseValue = item != null && item.getDeclaredReplacementValue() > 0
                ? item.getDeclaredReplacementValue() : 500.0;
        double ratio = compensationAmount / baseValue;
        if (ratio >= 0.75 || compensationAmount >= 500.0) return -15;
        if (ratio >= 0.35 || compensationAmount >= 200.0) return -10;
        return -5;
    }

    public Optional<DamageReport> findById(String reportId) {
        return txRepo.getDamageReports().stream()
                .filter(d -> d.getId().equals(reportId))
                .findFirst();
    }

    public List<DamageReport> getReportsInvolvingStudent(String studentId) {
        return txRepo.getDamageReports().stream()
                .filter(d -> studentId.equals(d.getBorrowerId())
                        || studentId.equals(d.getLenderId())
                        || studentId.equals(d.getReporterId()))
                .toList();
    }

    public void saveReports() {
        txRepo.saveDamageReports();
    }
}
