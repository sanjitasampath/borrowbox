package borrowbox.service;

import borrowbox.model.CaseComplaint;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.repository.CaseRepository;
import borrowbox.repository.StudentRepository;

import java.util.List;

/**
 * Computes unresolved case counts, enforces automatic 4+ unresolved case borrowing restrictions,
 * and automatically restores borrowing eligibility when unresolved cases drop below 4.
 */
public class BorrowingEligibilityService {
    public static final int RESTRICTION_THRESHOLD = 4;
    public static final String RESTRICTION_MESSAGE =
            "Your BorrowBox borrowing privileges have been temporarily suspended because you currently have 4 or more unresolved cases. Resolve your pending cases to restore your borrowing eligibility.";

    private final CaseRepository caseRepo;
    private final StudentRepository studentRepo;
    private final CaseNotificationService caseNotificationService;

    public BorrowingEligibilityService(CaseRepository caseRepo, StudentRepository studentRepo,
                                       CaseNotificationService caseNotificationService) {
        this.caseRepo = caseRepo;
        this.studentRepo = studentRepo;
        this.caseNotificationService = caseNotificationService;
    }

    public List<CaseComplaint> getUnresolvedCasesForBorrower(String studentId) {
        return caseRepo.getAllCases().stream()
                .filter(c -> studentId.equals(c.getBorrowerId()) && c.getStatus().isUnresolved())
                .toList();
    }

    public Enums.BorrowingEligibility computeEligibilityForCount(int unresolvedCount, boolean adminRestricted) {
        if (adminRestricted || unresolvedCount >= RESTRICTION_THRESHOLD) {
            return Enums.BorrowingEligibility.RESTRICTED;
        }
        if (unresolvedCount == 3) {
            return Enums.BorrowingEligibility.FINAL_WARNING;
        }
        if (unresolvedCount == 2) {
            return Enums.BorrowingEligibility.WARNING;
        }
        return Enums.BorrowingEligibility.ELIGIBLE;
    }

    public synchronized Enums.BorrowingEligibility recalculateForStudent(String studentId) {
        Student student = studentRepo.findStudentById(studentId).orElse(null);
        if (student == null) return Enums.BorrowingEligibility.ELIGIBLE;

        Enums.BorrowingEligibility previous = student.getBorrowingEligibility();
        int unresolvedCount = getUnresolvedCasesForBorrower(studentId).size();
        Enums.BorrowingEligibility updated = computeEligibilityForCount(
                unresolvedCount, student.isAdminBorrowingRestricted());

        student.setUnresolvedCaseCount(unresolvedCount);
        student.setBorrowingEligibility(updated);
        studentRepo.saveStudent(student);

        if (previous != Enums.BorrowingEligibility.RESTRICTED && updated == Enums.BorrowingEligibility.RESTRICTED) {
            caseNotificationService.notifyRestrictionApplied(studentId, unresolvedCount);
        } else if (previous == Enums.BorrowingEligibility.RESTRICTED && updated != Enums.BorrowingEligibility.RESTRICTED) {
            caseNotificationService.notifyPrivilegesRestored(studentId, updated.getLabel());
        }
        return updated;
    }

    public void setAdminRestriction(String studentId, boolean restricted, String reason) {
        Student student = studentRepo.findStudentById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found."));
        student.setAdminBorrowingRestricted(restricted);
        student.setAdminRestrictionReason(restricted ? (reason == null ? "Administrative restriction" : reason.trim()) : "");
        studentRepo.saveStudent(student);
        recalculateForStudent(studentId);
    }

    public String buildRestrictionExplanation(Student student) {
        if (student == null) return "";
        List<CaseComplaint> unresolved = getUnresolvedCasesForBorrower(student.getId());
        StringBuilder sb = new StringBuilder();
        if (unresolved.size() >= RESTRICTION_THRESHOLD) {
            sb.append(RESTRICTION_MESSAGE).append("\n\n");
        } else if (student.isAdminBorrowingRestricted()) {
            sb.append("Your borrowing privileges are restricted by administration: ")
              .append(student.getAdminRestrictionReason()).append("\n\n");
        }
        if (!unresolved.isEmpty()) {
            sb.append("Unresolved Cases (").append(unresolved.size()).append("):\n");
            for (CaseComplaint c : unresolved) {
                sb.append(" • ").append(c.getCaseId()).append(" — ")
                  .append(c.getItemName()).append(" [").append(c.getStatus().getLabel()).append("]\n");
            }
        }
        sb.append("\nHow to restore eligibility: Respond to pending cases, submit any requested evidence, "
                + "or settle confirmed compensation in My Fines until fewer than 4 unresolved cases remain.");
        return sb.toString();
    }
}
