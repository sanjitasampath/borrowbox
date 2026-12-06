package borrowbox.service;

import borrowbox.model.*;
import borrowbox.repository.AgreementRepository;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;
import borrowbox.util.DateUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Generates immutable-snapshot Digital Borrowing Agreements and manages borrower acceptance or decline.
 */
public class AgreementService {
    private final AgreementRepository agreementRepo;
    private final TransactionRepository txRepo;
    private final StudentRepository studentRepo;
    private final CompensationService compensationService;
    private final CaseNotificationService caseNotificationService;

    public AgreementService(AgreementRepository agreementRepo, TransactionRepository txRepo,
                            StudentRepository studentRepo, CompensationService compensationService,
                            CaseNotificationService caseNotificationService) {
        this.agreementRepo = agreementRepo;
        this.txRepo = txRepo;
        this.studentRepo = studentRepo;
        this.compensationService = compensationService;
        this.caseNotificationService = caseNotificationService;
    }

    public synchronized BorrowingAgreement createAgreementForTransaction(BorrowTransaction tx, Item item) {
        Optional<BorrowingAgreement> existing = agreementRepo.findByTransactionId(tx.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        Student borrower = studentRepo.findStudentById(tx.getBorrowerId()).orElse(null);
        Student lender = studentRepo.findStudentById(tx.getOwnerId()).orElse(null);

        double catMin = compensationService.getCategoryMinimum(item.getCategory());
        double declared = item.getDeclaredReplacementValue();
        double proposedLost = compensationService.calculateLostItemCompensation(item);
        double dailyLate = compensationService.getDailyLateFee();
        double maxLate = compensationService.getMaxLateFee();

        BorrowingAgreement ag = new BorrowingAgreement();
        ag.setAgreementId("AGR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ag.setTransactionId(tx.getId());
        ag.setRequestId(tx.getRequestId());
        ag.setBorrowerId(tx.getBorrowerId());
        ag.setBorrowerName(borrower != null ? borrower.getFullName() : tx.getBorrowerName());
        ag.setBorrowerUsn(borrower != null ? borrower.getUsn() : "N/A");
        ag.setLenderId(tx.getOwnerId());
        ag.setLenderName(lender != null ? lender.getFullName() : tx.getOwnerName());
        ag.setLenderUsn(lender != null ? lender.getUsn() : "N/A");
        ag.setItemId(item.getId());
        ag.setItemName(item.getName());
        ag.setItemCategory(item.getCategory());
        ag.setItemDescription(item.getDescription());
        ag.setItemCondition(item.getCondition());
        ag.setDeclaredReplacementValue(declared);
        ag.setCategoryMinimumCompensation(catMin);
        ag.setProposedLostCompensation(proposedLost);
        ag.setBorrowingDate(tx.getStartDate());
        ag.setExpectedReturnDate(tx.getDueDate());
        ag.setDailyLateFeeSnapshot(dailyLate);
        ag.setMaxLateFeeSnapshot(maxLate);
        ag.setStatus(Enums.AgreementStatus.PENDING_ACCEPTANCE);
        ag.setTermsTextSnapshot(buildImmutableTermsSnapshot(ag));

        agreementRepo.save(ag);

        tx.setAgreementId(ag.getAgreementId());
        tx.setAgreementAccepted(false);
        txRepo.saveTransactions();

        caseNotificationService.notifyAgreementCreated(ag.getBorrowerId(), ag.getItemName(), ag.getAgreementId());
        return ag;
    }

    private String buildImmutableTermsSnapshot(BorrowingAgreement ag) {
        return "BORROWBOX DIGITAL BORROWING AGREEMENT\n"
                + "============================================================\n"
                + "Agreement ID           : " + ag.getAgreementId() + "\n"
                + "Transaction ID         : " + ag.getTransactionId() + "\n"
                + "Generated On           : " + DateUtils.formatDateTime(ag.getCreatedAt()) + "\n\n"
                + "1. PARTIES\n"
                + "   Borrower            : " + ag.getBorrowerName() + " (USN: " + ag.getBorrowerUsn() + ")\n"
                + "   Lender              : " + ag.getLenderName() + " (USN: " + ag.getLenderUsn() + ")\n\n"
                + "2. ITEM & VALUATION SNAPSHOT\n"
                + "   Item Name           : " + ag.getItemName() + "\n"
                + "   Category            : " + ag.getItemCategory().getLabel() + "\n"
                + "   Existing Condition  : " + ag.getItemCondition().getLabel() + "\n"
                + "   Description         : " + ag.getItemDescription() + "\n"
                + "   Declared Value      : ₹" + String.format("%.2f", ag.getDeclaredReplacementValue()) + "\n"
                + "   Category Minimum    : ₹" + String.format("%.2f", ag.getCategoryMinimumCompensation()) + "\n"
                + "   Lost Compensation   : ₹" + String.format("%.2f", ag.getProposedLostCompensation())
                + " (Max of Category Minimum & Declared Value)\n\n"
                + "3. BORROWING SCHEDULE\n"
                + "   Borrowing Date      : " + DateUtils.formatDate(ag.getBorrowingDate()) + "\n"
                + "   Expected Return     : " + DateUtils.formatDate(ag.getExpectedReturnDate()) + "\n\n"
                + "4. LATE-RETURN FINE POLICY\n"
                + "   Overdue returns incur ₹" + String.format("%.2f", ag.getDailyLateFeeSnapshot())
                + " per overdue day, capped at ₹" + String.format("%.2f", ag.getMaxLateFeeSnapshot()) + ".\n"
                + "   No late fee applies if the lender formally agrees to extend the return date.\n\n"
                + "5. LOST-ITEM COMPENSATION POLICY\n"
                + "   If the item is lost while in the borrower's custody, the borrower must report it\n"
                + "   immediately under My Borrowings. Compensation is assessed as the maximum of the\n"
                + "   category minimum (₹" + String.format("%.2f", ag.getCategoryMinimumCompensation())
                + ") and declared replacement value (₹" + String.format("%.2f", ag.getDeclaredReplacementValue()) + ").\n\n"
                + "6. DAMAGE COMPENSATION POLICY\n"
                + "   The borrower must return the item in its documented condition (" + ag.getItemCondition().getLabel() + ").\n"
                + "   If damage is reported by the lender, the borrower may accept responsibility for\n"
                + "   repair/replacement assessment or deny responsibility for BorrowBox Case review.\n\n"
                + "7. DISPUTE-RESOLUTION POLICY (BORROWBOX CASES)\n"
                + "   Unresolved disputes are handled internally via BorrowBox Cases. Both parties may\n"
                + "   submit explanations and evidence for neutral administrative review. Four (4) or more\n"
                + "   unresolved cases automatically suspend new borrowing privileges until resolved.\n\n"
                + "8. BORROWING RESTRICTIONS & RESPONSIBILITIES\n"
                + "   - Do not transfer, sub-lend, or alter the item without written lender consent.\n"
                + "   - Complete dual-party handover verification before collecting the item.\n"
                + "   - Return the item on or before the expected return date.\n";
    }

    public synchronized BorrowingAgreement acceptAgreement(String agreementId, String borrowerId, boolean checkboxChecked) {
        if (!checkboxChecked) {
            throw new IllegalArgumentException("You must check the acceptance box before accepting the agreement.");
        }
        BorrowingAgreement ag = agreementRepo.findById(agreementId)
                .orElseThrow(() -> new IllegalArgumentException("Agreement not found: " + agreementId));
        if (!borrowerId.equals(ag.getBorrowerId())) {
            throw new SecurityException("Only the named borrower can accept this borrowing agreement.");
        }
        if (ag.getStatus() == Enums.AgreementStatus.DECLINED) {
            throw new IllegalStateException("This agreement was declined and cannot be accepted.");
        }
        if (ag.getStatus() == Enums.AgreementStatus.ACCEPTED) {
            return ag;
        }

        ag.setStatus(Enums.AgreementStatus.ACCEPTED);
        ag.setAcceptedAt(LocalDateTime.now());
        agreementRepo.save(ag);

        txRepo.findTransactionById(ag.getTransactionId()).ifPresent(tx -> {
            tx.setAgreementAccepted(true);
            tx.setUpdatedAt(LocalDateTime.now());
            txRepo.saveTransactions();
        });

        caseNotificationService.notifyAgreementAccepted(
                ag.getLenderId(), ag.getBorrowerName(), ag.getItemName(), ag.getAgreementId());
        return ag;
    }

    public synchronized BorrowingAgreement declineAgreement(String agreementId, String borrowerId) {
        BorrowingAgreement ag = agreementRepo.findById(agreementId)
                .orElseThrow(() -> new IllegalArgumentException("Agreement not found: " + agreementId));
        if (!borrowerId.equals(ag.getBorrowerId())) {
            throw new SecurityException("Only the named borrower can decline this borrowing agreement.");
        }
        if (ag.getStatus() == Enums.AgreementStatus.ACCEPTED) {
            throw new IllegalStateException("Accepted agreements cannot be declined.");
        }
        if (ag.getStatus() == Enums.AgreementStatus.DECLINED) {
            return ag;
        }

        ag.setStatus(Enums.AgreementStatus.DECLINED);
        agreementRepo.save(ag);

        txRepo.findTransactionById(ag.getTransactionId()).ifPresent(tx -> {
            tx.setAgreementAccepted(false);
            tx.setStatus(Enums.BorrowStatus.DECLINED);
            tx.setReturnNotes("Borrower declined the digital borrowing agreement.");
            tx.setUpdatedAt(LocalDateTime.now());
            txRepo.saveTransactions();
        });

        txRepo.findRequestById(ag.getRequestId()).ifPresent(req -> {
            req.setStatus(Enums.BorrowStatus.DECLINED);
            req.setDecisionNote("Borrower declined the digital borrowing agreement; reservation released.");
            txRepo.saveRequests();
        });

        caseNotificationService.notifyAgreementDeclined(
                ag.getLenderId(), ag.getBorrowerName(), ag.getItemName(), ag.getAgreementId());
        return ag;
    }

    public Optional<BorrowingAgreement> getForTransaction(String transactionId) {
        return agreementRepo.findByTransactionId(transactionId);
    }

    public List<BorrowingAgreement> getForStudent(String studentId) {
        return agreementRepo.findForStudent(studentId);
    }

    public List<BorrowingAgreement> getAllAgreements() {
        return agreementRepo.findAll();
    }
}
