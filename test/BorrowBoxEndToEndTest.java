import borrowbox.model.*;
import borrowbox.service.BorrowingEligibilityService;
import borrowbox.service.DataContext;
import borrowbox.util.PasswordUtils;
import borrowbox.util.ThemeManager;
import borrowbox.view.*;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Comprehensive verification suite covering all 5 BorrowBox Expansion test workflows,
 * security invariants, immutable snapshots, simulated payments, and Swing UI initialization.
 */
public class BorrowBoxEndToEndTest {
    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("borrowbox-expansion-test-");
        try {
            testPasswordHashing();
            test1NormalBorrowingAndAgreementSnapshot(tempDir);
            test2LostItemCompensationAndSimulatedPayment(tempDir);
            test3DamageDisputeAndBorrowBoxCaseDecision(tempDir);
            test4BorrowingRestrictionAndAutoRestoration(tempDir);
            test5PersistenceAcrossRestart(tempDir);
            testUiInstantiation(tempDir);
            System.out.println("ALL MODULE 9 WORKFLOW & PERSISTENCE TESTS PASSED!");
        } finally {
            deleteRecursively(tempDir);
        }
        System.exit(0);
    }

    private static void deleteRecursively(Path dir) {
        try {
            if (Files.exists(dir)) {
                try (var stream = Files.walk(dir)) {
                    stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    private static void testPasswordHashing() {
        String hash = PasswordUtils.hashPassword("Campus@2026");
        assertTrue(!hash.contains("Campus@2026"), "Password hash must not store plaintext.");
        assertTrue(PasswordUtils.verifyPassword("Campus@2026", hash), "Correct password must verify.");
        assertTrue(!PasswordUtils.verifyPassword("WrongPass1", hash), "Incorrect password must fail.");
        System.out.println("[PASS] PBKDF2 password hashing");
    }

    /**
     * Test 1: Normal Borrowing + Digital Agreement (checkbox, decline release, immutable snapshot, handover, return, trust).
     */
    private static void test1NormalBorrowingAndAgreementSnapshot(Path dir) throws Exception {
        DataContext ctx = new DataContext(dir);

        Student lender = ctx.getAuthController().registerStudent(
                "Kavya Menon", "1MS23CS099", "kavya@campus.edu",
                "Secret12", "Secret12", "Computer Science", 3, "9900112233");
        Student borrower = ctx.getAuthController().registerStudent(
                "Siddharth Rao", "1MS23IS055", "sid@campus.edu",
                "Secret12", "Secret12", "Information Science", 3, "9900445566");

        Item item = ctx.getItemController().addItem(
                lender, "Casio ClassWiz fx-991CW", Enums.ItemCategory.CALCULATORS,
                "Programmable-free engineering calculator with slide cover.",
                Enums.ItemCondition.LIKE_NEW, 7, true, 800.0);

        // Decline test first: request -> approve -> decline agreement -> reservation released
        BorrowRequest reqDecline = ctx.getBorrowController().submitBorrowRequest(
                borrower, item, LocalDate.now(), LocalDate.now().plusDays(1), "Practice quiz");
        BorrowTransaction txDecline = ctx.getBorrowController().approveRequest(
                reqDecline.getId(), lender.getId(), LocalDate.now().plusDays(1), "Library Gate", "Bring ID");
        BorrowingAgreement agDecline = ctx.getAgreementService().getForTransaction(txDecline.getId()).orElseThrow();
        ctx.getAgreementService().declineAgreement(agDecline.getAgreementId(), borrower.getId());
        assertTrue(txDecline.getStatus() == Enums.BorrowStatus.DECLINED, "Declined agreement must cancel transaction.");
        assertTrue(reqDecline.getStatus() == Enums.BorrowStatus.DECLINED, "Declined agreement must update request.");

        // Normal borrowing test on same dates (must succeed since reservation released!)
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(2);
        BorrowRequest req = ctx.getBorrowController().submitBorrowRequest(
                borrower, item, start, end, "Circuit analysis exam");
        BorrowTransaction tx = ctx.getBorrowController().approveRequest(
                req.getId(), lender.getId(), end, "CSE Atrium", "Handle with care");

        BorrowingAgreement ag = ctx.getAgreementService().getForTransaction(tx.getId()).orElseThrow();
        assertTrue(ag.getProposedLostCompensation() == 800.0,
                "Calculator compensation should be max(200, 800) = 800.");

        // Handover blocked until agreement accepted
        boolean handoverBlocked = false;
        try {
            ctx.getBorrowController().verifyHandover(tx.getId(), lender.getId(), tx.getHandoverCode());
        } catch (IllegalStateException expected) {
            handoverBlocked = true;
        }
        assertTrue(handoverBlocked, "Handover must be blocked until borrower accepts agreement.");

        // Checkbox required
        boolean checkboxBlocked = false;
        try {
            ctx.getAgreementService().acceptAgreement(ag.getAgreementId(), borrower.getId(), false);
        } catch (IllegalArgumentException expected) {
            checkboxBlocked = true;
        }
        assertTrue(checkboxBlocked, "Accepting agreement without checkbox must fail.");

        ctx.getAgreementService().acceptAgreement(ag.getAgreementId(), borrower.getId(), true);
        assertTrue(ag.getStatus() == Enums.AgreementStatus.ACCEPTED, "Agreement should be ACCEPTED.");

        // Verify immutable snapshot even if policy changes later
        ctx.getCompensationService().updateCategoryMinimum(Enums.ItemCategory.CALCULATORS, 999.0);
        assertTrue(ag.getCategoryMinimumCompensation() == 200.0,
                "Accepted agreement snapshot must remain immutable when policy changes.");
        ctx.getCompensationService().updateCategoryMinimum(Enums.ItemCategory.CALCULATORS, 200.0);

        // Dual handover verification
        assertTrue(ctx.getBorrowController().verifyHandover(tx.getId(), lender.getId(), tx.getHandoverCode()));
        assertTrue(ctx.getBorrowController().verifyHandover(tx.getId(), borrower.getId(), tx.getHandoverCode()));
        assertTrue(tx.getStatus() == Enums.BorrowStatus.BORROWED, "Status must be BORROWED.");

        // Return + confirmation + trust score (+5 capped at 100)
        assertTrue(ctx.getBorrowController().requestReturn(tx.getId(), borrower.getId(), "Returning in person"));
        assertTrue(ctx.getBorrowController().confirmReturn(tx.getId(), lender.getId(), "Perfect condition"));
        assertTrue(tx.getStatus() == Enums.BorrowStatus.RETURNED);
        assertTrue(borrower.getTotalReturnedOnTime() == 1 && borrower.getTrustScore() == 100);

        // Late-return fine & owner extension check
        BorrowRequest extReq = ctx.getBorrowController().submitBorrowRequest(
                borrower, item, LocalDate.now(), LocalDate.now().plusDays(1), "Extension check");
        BorrowTransaction extTx = ctx.getBorrowController().approveRequest(
                extReq.getId(), lender.getId(), LocalDate.now().plusDays(1), "Library", "");
        BorrowingAgreement extAg = ctx.getAgreementService().getForTransaction(extTx.getId()).orElseThrow();
        ctx.getAgreementService().acceptAgreement(extAg.getAgreementId(), borrower.getId(), true);
        ctx.getBorrowController().verifyHandover(extTx.getId(), lender.getId(), extTx.getHandoverCode());
        ctx.getBorrowController().verifyHandover(extTx.getId(), borrower.getId(), extTx.getHandoverCode());
        ctx.getReturnManagementService().grantDueExtension(extTx.getId(), lender.getId(), LocalDate.now().plusDays(4));
        ctx.getBorrowController().confirmReturn(extTx.getId(), lender.getId(), "Returned within agreed extension");
        assertTrue(ctx.getFineManagementService().getFinesForBorrower(borrower.getId()).isEmpty(),
                "No late fine should be issued when returned within owner-extended due date.");

        ctx.shutdown();
        System.out.println("[PASS] Test 1: Normal Borrowing, Digital Agreement & Immutable Snapshot");
    }

    /**
     * Test 2: Lost Item Reporting, Compensation = max(catMin, declared), Simulated Payment & Admin Verification.
     */
    private static void test2LostItemCompensationAndSimulatedPayment(Path dir) throws Exception {
        DataContext ctx = new DataContext(dir);
        Student lender = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23CS099").orElseThrow();
        Student borrower = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23IS055").orElseThrow();
        Admin admin = (Admin) ctx.getStudentRepository().findByLoginIdentifier("ADMIN01").orElseThrow();

        Item calc = ctx.getItemController().getItemsByOwner(lender.getId()).get(0);
        BorrowRequest req = ctx.getBorrowController().submitBorrowRequest(
                borrower, calc, LocalDate.now(), LocalDate.now().plusDays(2), "Lab exam");
        BorrowTransaction tx = ctx.getBorrowController().approveRequest(
                req.getId(), lender.getId(), LocalDate.now().plusDays(2), "ECE Block", "");
        BorrowingAgreement ag = ctx.getAgreementService().getForTransaction(tx.getId()).orElseThrow();
        ctx.getAgreementService().acceptAgreement(ag.getAgreementId(), borrower.getId(), true);
        ctx.getBorrowController().verifyHandover(tx.getId(), lender.getId(), tx.getHandoverCode());
        ctx.getBorrowController().verifyHandover(tx.getId(), borrower.getId(), tx.getHandoverCode());

        // Borrower reports item lost
        LostItemReport lostReport = ctx.getFineManagementService().reportLostItem(
                tx.getId(), borrower.getId(), "Misplaced in seminar hall after exam.", LocalDate.now());
        assertTrue(tx.getStatus() == Enums.BorrowStatus.LOST);
        assertTrue(lostReport.getCalculatedCompensation() == 800.0,
                "Compensation must equal Max(200, 800) = 800.");

        // Lender confirms lost report -> generates fine
        Fine fine = ctx.getFineManagementService().lenderConfirmLostItem(
                lostReport.getReportId(), lender.getId(), "Confirmed lost");
        assertTrue(fine.getAmount() == 800.0 && fine.getStatus() == Enums.FineStatus.PENDING);

        // Simulated payment -> MUST remain PAYMENT_PENDING until Admin verifies!
        FinePayment payment = ctx.getPaymentSimulationService().submitSimulatedPayment(
                fine.getFineId(), borrower.getId(), "Simulated Campus Ledger", "Paid at desk");
        assertTrue(fine.getStatus() == Enums.FineStatus.PAYMENT_PENDING,
                "Fine must NOT be marked Paid immediately on submission.");

        // Student cannot verify payment (only Admin) -> Admin verifies payment
        ctx.getPaymentSimulationService().verifyPayment(payment.getPaymentId(), admin.getId(), true, "Ledger matched");
        assertTrue(fine.getStatus() == Enums.FineStatus.PAID, "Fine must become PAID after admin verification.");
        assertTrue(lostReport.getStatus() == Enums.LostIncidentStatus.RESOLVED, "Lost report should resolve.");

        ctx.shutdown();
        System.out.println("[PASS] Test 2: Lost Item Compensation & Simulated Payment Verification");
    }

    /**
     * Test 3: Damage Dispute -> Borrower Denies -> Lender Files Case -> Borrower Responds -> Admin Decision.
     */
    private static void test3DamageDisputeAndBorrowBoxCaseDecision(Path dir) throws Exception {
        DataContext ctx = new DataContext(dir);
        Student lender = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23CS099").orElseThrow();
        Student borrower = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23IS055").orElseThrow();
        Admin admin = (Admin) ctx.getStudentRepository().findByLoginIdentifier("ADMIN01").orElseThrow();

        Item kit = ctx.getItemController().addItem(
                lender, "Multimeter Digital Pro", Enums.ItemCategory.ELECTRONICS,
                "True RMS digital multimeter with probes.", Enums.ItemCondition.LIKE_NEW, 5, true, 900.0);

        BorrowRequest req = ctx.getBorrowController().submitBorrowRequest(
                borrower, kit, LocalDate.now(), LocalDate.now().plusDays(2), "Circuits lab");
        BorrowTransaction tx = ctx.getBorrowController().approveRequest(
                req.getId(), lender.getId(), LocalDate.now().plusDays(2), "Lab 3", "");
        BorrowingAgreement ag = ctx.getAgreementService().getForTransaction(tx.getId()).orElseThrow();
        ctx.getAgreementService().acceptAgreement(ag.getAgreementId(), borrower.getId(), true);
        ctx.getBorrowController().verifyHandover(tx.getId(), lender.getId(), tx.getHandoverCode());
        ctx.getBorrowController().verifyHandover(tx.getId(), borrower.getId(), tx.getHandoverCode());
        ctx.getBorrowController().confirmReturn(tx.getId(), lender.getId(), "Returned with cracked screen");

        // Lender reports damage
        DamageReport dr = ctx.getDamageManagementService().reportDamageByLender(
                tx.getId(), lender.getId(), "LCD screen cracked on top corner", "photo_dmg_1.jpg", 450.0);
        assertTrue(dr.getBorrowerResponseStatus() == Enums.DamageResponseStatus.AWAITING_BORROWER,
                "Responsibility must not be auto-assigned.");

        // Borrower denies responsibility
        ctx.getDamageManagementService().respondToDamageReport(
                dr.getId(), borrower.getId(), false,
                "Crack was already hairline before pickup.", "pickup_note.txt");
        assertTrue(dr.getBorrowerResponseStatus() == Enums.DamageResponseStatus.DENIED_RESPONSIBILITY);

        // Lender files BorrowBox Case
        CaseComplaint cc = ctx.getCaseManagementService().fileCase(
                tx.getId(), lender.getId(), Enums.CaseComplaintType.DAMAGE_DISPUTE,
                "Multimeter returned with fresh screen crack; borrower denies fault.",
                LocalDate.now(), 450.0, "Return Inspection Photo", "crack_closeup.png", dr.getId());

        // Duplicate active case prevented
        boolean dupCaseBlocked = false;
        try {
            ctx.getCaseManagementService().fileCase(
                    tx.getId(), lender.getId(), Enums.CaseComplaintType.DAMAGE_DISPUTE,
                    "Duplicate filing attempt for same incident", LocalDate.now(), 450.0, "", "", dr.getId());
        } catch (IllegalStateException expected) {
            dupCaseBlocked = true;
        }
        assertTrue(dupCaseBlocked, "Duplicate active case for same transaction/type must be blocked.");

        // Borrower responds
        ctx.getCaseManagementService().submitBorrowerResponse(
                cc.getCaseId(), borrower.getId(), false,
                "I kept it in a padded sleeve; hairline mark existed earlier.",
                "Sleeve Photo", "sleeve.png");
        assertTrue(cc.getStatus() == Enums.CaseStatus.UNDER_ADMIN_REVIEW);

        // Admin reviews evidence & issues decision modifying compensation with recorded reason
        int scoreBefore = borrower.getTrustScore();
        CaseDecision dec = ctx.getCaseManagementService().adminIssueDecision(
                cc.getCaseId(), admin, Enums.CaseStatus.UPHELD, 300.0,
                "Partial screen replacement cost agreed after reviewing photos.",
                "Upheld for ₹300 repair compensation.");
        assertTrue(dec.getDeterminedCompensation() == 300.0);
        assertTrue(!cc.getLinkedFineId().isBlank(), "Compensation fine must be created after admin decision.");
        assertTrue(borrower.getTrustScore() < scoreBefore, "Trust score must deduct once after upheld decision.");

        // Verify duplicate trust score deduction does NOT happen
        int scoreAfterFirst = borrower.getTrustScore();
        boolean secondDeduction = ctx.getTrustScoreService().recordIncidentDeduction(
                borrower.getId(), tx.getId(), cc.getCaseId(), -10, "Duplicate attempt");
        assertTrue(!secondDeduction && borrower.getTrustScore() == scoreAfterFirst,
                "Duplicate trust deduction for same case must be prevented.");

        ctx.shutdown();
        System.out.println("[PASS] Test 3: Damage Dispute, BorrowBox Case & Admin Decision");
    }

    /**
     * Test 4: Automatic 4+ Unresolved Case Borrowing Restriction, Return Still Allowed, Auto-Restoration (< 4).
     */
    private static void test4BorrowingRestrictionAndAutoRestoration(Path dir) throws Exception {
        DataContext ctx = new DataContext(dir);
        Student lender = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23CS099").orElseThrow();
        Student borrower = (Student) ctx.getStudentRepository().findByLoginIdentifier("1MS23IS055").orElseThrow();
        Admin admin = (Admin) ctx.getStudentRepository().findByLoginIdentifier("ADMIN01").orElseThrow();

        // Raise simultaneous borrowing limit temporarily so we can create 4 clean transactions
        ctx.getAdminController().setMaxSimultaneousBorrowings(10);

        Item activeItem = ctx.getItemController().addItem(
                lender, "Active Item While Restricted", Enums.ItemCategory.BOOKS_NOTES,
                "Book kept by borrower while restriction triggers.", Enums.ItemCondition.GOOD, 7, true, 150.0);

        BorrowRequest activeReq = ctx.getBorrowController().submitBorrowRequest(
                borrower, activeItem, LocalDate.now(), LocalDate.now().plusDays(3), "Reading");
        BorrowTransaction activeTx = ctx.getBorrowController().approveRequest(
                activeReq.getId(), lender.getId(), LocalDate.now().plusDays(3), "Library", "");
        BorrowingAgreement activeAg = ctx.getAgreementService().getForTransaction(activeTx.getId()).orElseThrow();
        ctx.getAgreementService().acceptAgreement(activeAg.getAgreementId(), borrower.getId(), true);
        ctx.getBorrowController().verifyHandover(activeTx.getId(), lender.getId(), activeTx.getHandoverCode());
        ctx.getBorrowController().verifyHandover(activeTx.getId(), borrower.getId(), activeTx.getHandoverCode());

        // Create 3 more unresolved cases (borrower already has 1 UPHELD unresolved case from Test 3 -> total 4!)
        CaseComplaint lastCase = null;
        for (int i = 1; i <= 3; i++) {
            Item it = ctx.getItemController().addItem(
                    lender, "Disputed Lab Kit #" + i, Enums.ItemCategory.LAB_EQUIPMENT,
                    "Lab equipment item #" + i + " for testing restriction.", Enums.ItemCondition.GOOD, 5, true, 300.0);
            BorrowRequest r = ctx.getBorrowController().submitBorrowRequest(
                    borrower, it, LocalDate.now(), LocalDate.now().plusDays(2), "Lab " + i);
            BorrowTransaction t = ctx.getBorrowController().approveRequest(
                    r.getId(), lender.getId(), LocalDate.now().plusDays(2), "Lab", "");
            BorrowingAgreement ag = ctx.getAgreementService().getForTransaction(t.getId()).orElseThrow();
            ctx.getAgreementService().acceptAgreement(ag.getAgreementId(), borrower.getId(), true);
            ctx.getBorrowController().verifyHandover(t.getId(), lender.getId(), t.getHandoverCode());
            ctx.getBorrowController().verifyHandover(t.getId(), borrower.getId(), t.getHandoverCode());
            ctx.getBorrowController().confirmReturn(t.getId(), lender.getId(), "Returned");

            lastCase = ctx.getCaseManagementService().fileCase(
                    t.getId(), lender.getId(), Enums.CaseComplaintType.DAMAGE_DISPUTE,
                    "Dispute #" + i + " over component condition.", LocalDate.now(), 300.0,
                    "Photo " + i, "evidence_" + i + ".jpg", "");
        }

        Enums.BorrowingEligibility elig = ctx.getBorrowingEligibilityService().recalculateForStudent(borrower.getId());
        assertTrue(borrower.getUnresolvedCaseCount() == 4 && elig == Enums.BorrowingEligibility.RESTRICTED,
                "4 unresolved cases must set eligibility to RESTRICTED.");

        // Attempt new borrowing request -> MUST be blocked with restriction message!
        Item newTarget = ctx.getItemController().addItem(
                lender, "New Item Blocked", Enums.ItemCategory.ACCESSORIES,
                "USB hub available for peers.", Enums.ItemCondition.GOOD, 4, true, 200.0);
        boolean requestBlocked = false;
        try {
            ctx.getBorrowController().submitBorrowRequest(
                    borrower, newTarget, LocalDate.now(), LocalDate.now().plusDays(1), "Need hub");
        } catch (InvalidBorrowRequestException expected) {
            requestBlocked = expected.getMessage().contains(BorrowingEligibilityService.RESTRICTION_MESSAGE);
        }
        assertTrue(requestBlocked, "Restricted student must be blocked from submitting new borrow requests.");

        // Verify restricted student CAN still return an already borrowed item!
        assertTrue(ctx.getBorrowController().requestReturn(activeTx.getId(), borrower.getId(), "Returning while restricted"),
                "Restricted student must still be allowed to request return.");
        assertTrue(ctx.getBorrowController().confirmReturn(activeTx.getId(), lender.getId(), "Returned safely"),
                "Owner must be able to confirm return of restricted student's item.");

        // Reject 1 case -> count becomes 3 -> eligibility automatically restores to FINAL_WARNING!
        int scoreBeforeReject = borrower.getTrustScore();
        ctx.getCaseManagementService().adminIssueDecision(
                lastCase.getCaseId(), admin, Enums.CaseStatus.REJECTED, 0.0,
                "", "Insufficient evidence; complaint rejected.");
        assertTrue(borrower.getTrustScore() == scoreBeforeReject, "Rejected complaint must NOT deduct trust score.");
        assertTrue(borrower.getUnresolvedCaseCount() == 3, "Unresolved count should drop to 3.");
        assertTrue(borrower.getBorrowingEligibility() == Enums.BorrowingEligibility.FINAL_WARNING,
                "Eligibility must automatically restore to Final Warning at 3 unresolved cases.");

        // Confirm student can submit a new borrowing request again!
        BorrowRequest restoredReq = ctx.getBorrowController().submitBorrowRequest(
                borrower, newTarget, LocalDate.now(), LocalDate.now().plusDays(1), "Now eligible again");
        assertTrue(restoredReq != null, "Restored student should be able to submit new borrow requests.");

        ctx.shutdown();
        System.out.println("[PASS] Test 4: Borrowing Restrictions, Return Allowed & Auto-Restoration");
    }

    /**
     * Test 5: Persistence across restart.
     */
    private static void test5PersistenceAcrossRestart(Path dir) throws Exception {
        DataContext reloaded = new DataContext(dir);
        Student borrower = (Student) reloaded.getAuthController().login("1MS23IS055", "Secret12");
        assertTrue(!reloaded.getAgreementService().getForStudent(borrower.getId()).isEmpty(),
                "Agreements must persist across restart.");
        assertTrue(!reloaded.getFineManagementService().getFinesForBorrower(borrower.getId()).isEmpty(),
                "Fines must persist across restart.");
        assertTrue(!reloaded.getPaymentSimulationService().getPaymentsForStudent(borrower.getId()).isEmpty(),
                "Payments must persist across restart.");
        assertTrue(reloaded.getCaseManagementService().getCasesForStudent(borrower.getId()).size() >= 4,
                "Cases must persist across restart.");
        assertTrue(borrower.getUnresolvedCaseCount() == 3
                        && borrower.getBorrowingEligibility() == Enums.BorrowingEligibility.FINAL_WARNING,
                "Recalculated eligibility and unresolved case count must persist.");

        Map<String, Integer> stats = reloaded.getAdminController().getSystemStatistics();
        assertTrue(stats.get("completed") >= 2, "Completed stats must persist.");
        reloaded.shutdown();
        System.out.println("[PASS] Test 5: Full CSV Persistence Across Restart");
    }

    private static void testUiInstantiation(Path dir) throws Exception {
        ThemeManager.applyGlobalTheme();
        DataContext ctx = new DataContext(dir);
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame login = new LoginFrame(ctx);
            RegisterFrame reg = new RegisterFrame(ctx);

            ctx.getAuthController().login("1MS23IS055", "Secret12");
            ctx.getAuthController().consumeLoginReminders();
            StudentDashboard studentDash = new StudentDashboard(ctx);
            for (String route : new String[]{
                    "DASHBOARD", "EXPLORE", "ADD_ITEM", "BORROWINGS", "RETURNS",
                    "REQUESTS", "AGREEMENTS", "FINES", "CASES",
                    "HISTORY", "TRUST", "LOST_FOUND", "WISHLIST", "NOTIFICATIONS", "PROFILE"
            }) {
                studentDash.navigateTo(route);
            }

            ctx.getAuthController().login("ADMIN01", "Admin@123");
            AdminDashboard adminDash = new AdminDashboard(ctx);

            login.dispose();
            reg.dispose();
            studentDash.dispose();
            adminDash.dispose();
        });
        ctx.shutdown();
        System.out.println("[PASS] UI Instantiation across all 15 Student routes and Admin Console");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("ASSERTION FAILED: " + message);
        }
    }

    private static void assertTrue(boolean condition) {
        assertTrue(condition, "Expected condition to be true.");
    }
}
