package borrowbox.service;

import borrowbox.model.Enums;

/**
 * Specialized notification dispatcher for Agreements, Fines, Payments, Cases, and Eligibility updates.
 */
public class CaseNotificationService {
    private final NotificationService notificationService;

    public CaseNotificationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    public void notifyAgreementCreated(String borrowerId, String itemName, String agreementId) {
        notificationService.sendToUserId(borrowerId, Enums.NotificationType.AGREEMENT_CREATED,
                "Digital Agreement Ready",
                "Please review and accept the borrowing agreement (" + agreementId + ") for \"" + itemName + "\" before pickup.",
                agreementId);
    }

    public void notifyAgreementAccepted(String lenderId, String borrowerName, String itemName, String agreementId) {
        notificationService.sendToUserId(lenderId, Enums.NotificationType.AGREEMENT_ACCEPTED,
                "Agreement Accepted",
                borrowerName + " accepted the borrowing agreement (" + agreementId + ") for \"" + itemName + "\".",
                agreementId);
    }

    public void notifyAgreementDeclined(String lenderId, String borrowerName, String itemName, String agreementId) {
        notificationService.sendToUserId(lenderId, Enums.NotificationType.AGREEMENT_DECLINED,
                "Agreement Declined",
                borrowerName + " declined the borrowing agreement for \"" + itemName + "\". Reservation released.",
                agreementId);
    }

    public void notifyItemReportedLost(String lenderId, String borrowerName, String itemName, String reportId) {
        notificationService.sendToUserId(lenderId, Enums.NotificationType.ITEM_REPORTED_LOST,
                "Borrowed Item Reported Lost",
                borrowerName + " reported \"" + itemName + "\" as lost (" + reportId + "). Please confirm or dispute.",
                reportId);
    }

    public void notifyDamageReported(String borrowerId, String lenderName, String itemName, String reportId, double proposedAmount) {
        notificationService.sendToUserId(borrowerId, Enums.NotificationType.DAMAGE_REPORTED,
                "Damage Report Filed",
                lenderName + " reported damage on \"" + itemName + "\" (Proposed: ₹"
                        + String.format("%.2f", proposedAmount) + "). Please respond.",
                reportId);
    }

    public void notifyFineIssued(String borrowerId, String itemName, String fineId, double amount, String categoryLabel) {
        notificationService.sendToUserId(borrowerId, Enums.NotificationType.FINE_ISSUED,
                "New Fine Issued (" + categoryLabel + ")",
                "A fine of ₹" + String.format("%.2f", amount) + " was issued for \"" + itemName + "\" (" + fineId + ").",
                fineId);
    }

    public void notifyPaymentPending(String payerId, String lenderId, String fineId, String paymentRef, double amount) {
        notificationService.sendToUserId(payerId, Enums.NotificationType.PAYMENT_PENDING,
                "Payment Verification Pending",
                "Simulated payment ₹" + String.format("%.2f", amount) + " (Ref: " + paymentRef
                        + ") recorded for " + fineId + ". Awaiting admin verification.",
                fineId);
        if (lenderId != null && !lenderId.isBlank()) {
            notificationService.sendToUserId(lenderId, Enums.NotificationType.PAYMENT_PENDING,
                    "Fine Payment Submitted",
                    "Payment attempt (Ref: " + paymentRef + ") submitted for fine " + fineId + ".",
                    fineId);
        }
    }

    public void notifyPaymentVerified(String payerId, String lenderId, String fineId, String paymentRef, double amount) {
        notificationService.sendToUserId(payerId, Enums.NotificationType.PAYMENT_VERIFIED,
                "Payment Verified",
                "Simulated payment ₹" + String.format("%.2f", amount) + " (" + paymentRef + ") for fine " + fineId + " has been verified.",
                fineId);
        if (lenderId != null && !lenderId.isBlank()) {
            notificationService.sendToUserId(lenderId, Enums.NotificationType.PAYMENT_VERIFIED,
                    "Compensation Payment Verified",
                    "Fine " + fineId + " (₹" + String.format("%.2f", amount) + ") has been verified by administration.",
                    fineId);
        }
    }

    public void notifyCaseFiled(String borrowerId, String lenderName, String itemName, String caseId) {
        notificationService.sendToUserId(borrowerId, Enums.NotificationType.CASE_FILED,
                "BorrowBox Case Filed",
                lenderName + " filed case " + caseId + " regarding \"" + itemName + "\". Please submit your response.",
                caseId);
    }

    public void notifyCaseResponseReceived(String lenderId, String borrowerName, String caseId, boolean accepted) {
        notificationService.sendToUserId(lenderId, Enums.NotificationType.CASE_RESPONSE_RECEIVED,
                "Borrower Responded to Case",
                borrowerName + (accepted ? " accepted the claim" : " disputed the claim") + " for case " + caseId + ".",
                caseId);
    }

    public void notifyCaseDecision(String borrowerId, String lenderId, String caseId, String outcome, String note) {
        String msg = "Admin decision for " + caseId + ": " + outcome + (note == null || note.isBlank() ? "" : " — " + note);
        notificationService.sendToUserId(borrowerId, Enums.NotificationType.CASE_DECISION_ISSUED,
                "Case Decision Issued", msg, caseId);
        notificationService.sendToUserId(lenderId, Enums.NotificationType.CASE_DECISION_ISSUED,
                "Case Decision Issued", msg, caseId);
    }

    public void notifyRestrictionApplied(String studentId, int unresolvedCount) {
        notificationService.sendToUserId(studentId, Enums.NotificationType.RESTRICTION_APPLIED,
                "Borrowing Privileges Restricted",
                "Your BorrowBox borrowing privileges have been temporarily suspended because you currently have "
                        + unresolvedCount + " unresolved cases. Resolve your pending cases to restore eligibility.",
                studentId);
    }

    public void notifyPrivilegesRestored(String studentId, String newLevelLabel) {
        notificationService.sendToUserId(studentId, Enums.NotificationType.PRIVILEGES_RESTORED,
                "Borrowing Privileges Restored",
                "Your unresolved case count fell below 4. Borrowing eligibility is now: " + newLevelLabel + ".",
                studentId);
    }
}
