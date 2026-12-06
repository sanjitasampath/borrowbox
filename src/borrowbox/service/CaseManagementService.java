package borrowbox.service;

import borrowbox.model.*;
import borrowbox.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Core service for BorrowBox Cases: lender filing, borrower responses, evidence,
 * timeout escalation, neutral administrative decisions, and audit logging.
 */
public class CaseManagementService {
    private final CaseRepository caseRepo;
    private final CaseAuditRepository auditRepo;
    private final TransactionRepository txRepo;
    private final AgreementRepository agreementRepo;
    private final StudentRepository studentRepo;
    private final ItemRepository itemRepo;
    private final FineRepository fineRepo;
    private final FineManagementService fineManagementService;
    private final DamageManagementService damageManagementService;
    private final TrustScoreService trustScoreService;
    private final BorrowingEligibilityService eligibilityService;
    private final CaseNotificationService caseNotificationService;

    public CaseManagementService(CaseRepository caseRepo, CaseAuditRepository auditRepo,
                                 TransactionRepository txRepo, AgreementRepository agreementRepo,
                                 StudentRepository studentRepo, ItemRepository itemRepo,
                                 FineRepository fineRepo, FineManagementService fineManagementService,
                                 DamageManagementService damageManagementService,
                                 TrustScoreService trustScoreService,
                                 BorrowingEligibilityService eligibilityService,
                                 CaseNotificationService caseNotificationService) {
        this.caseRepo = caseRepo;
        this.auditRepo = auditRepo;
        this.txRepo = txRepo;
        this.agreementRepo = agreementRepo;
        this.studentRepo = studentRepo;
        this.itemRepo = itemRepo;
        this.fineRepo = fineRepo;
        this.fineManagementService = fineManagementService;
        this.damageManagementService = damageManagementService;
        this.trustScoreService = trustScoreService;
        this.eligibilityService = eligibilityService;
        this.caseNotificationService = caseNotificationService;
    }

    public synchronized CaseComplaint fileCase(String transactionId, String lenderId,
                                               Enums.CaseComplaintType complaintType,
                                               String description, LocalDate incidentDate,
                                               double claimedCompensation, String evidenceTitle,
                                               String evidenceDetails, String sourceReportId) {
        BorrowTransaction tx = txRepo.findTransactionById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Borrowing transaction not found: " + transactionId));
        if (!lenderId.equals(tx.getOwnerId())) {
            throw new SecurityException("Only the original lender can initiate a BorrowBox Case for this transaction.");
        }
        if (description == null || description.trim().length() < 10) {
            throw new IllegalArgumentException("Please provide a detailed incident description (at least 10 characters).");
        }
        if (claimedCompensation < 0) {
            throw new IllegalArgumentException("Claimed compensation amount cannot be negative.");
        }

        // Prevent duplicate active case for the same transaction and complaint type
        boolean duplicate = caseRepo.getAllCases().stream().anyMatch(c ->
                transactionId.equals(c.getTransactionId())
                        && c.getComplaintType() == complaintType
                        && c.getStatus().isUnresolved());
        if (duplicate) {
            throw new IllegalStateException("An unresolved " + complaintType.getLabel()
                    + " case already exists for transaction " + transactionId + ".");
        }

        Student borrower = studentRepo.findStudentById(tx.getBorrowerId()).orElse(null);
        Student lender = studentRepo.findStudentById(tx.getOwnerId()).orElse(null);
        Item item = itemRepo.findById(tx.getItemId()).orElse(null);
        BorrowingAgreement ag = agreementRepo.findByTransactionId(tx.getId()).orElse(null);

        CaseComplaint cc = new CaseComplaint();
        cc.setCaseId("CASE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        cc.setTransactionId(tx.getId());
        cc.setAgreementId(ag != null ? ag.getAgreementId() : (tx.getAgreementId() == null ? "" : tx.getAgreementId()));
        cc.setItemId(tx.getItemId());
        cc.setItemName(tx.getItemName());
        cc.setItemCategory(item != null ? item.getCategory() : Enums.ItemCategory.OTHER);
        cc.setBorrowerId(tx.getBorrowerId());
        cc.setBorrowerName(borrower != null ? borrower.getFullName() : tx.getBorrowerName());
        cc.setBorrowerUsn(borrower != null ? borrower.getUsn() : "N/A");
        cc.setBorrowerDepartment(borrower != null ? borrower.getDepartment() : "N/A");
        cc.setLenderId(tx.getOwnerId());
        cc.setLenderName(lender != null ? lender.getFullName() : tx.getOwnerName());
        cc.setLenderUsn(lender != null ? lender.getUsn() : "N/A");
        cc.setComplaintType(complaintType);
        cc.setDescription(description.trim());
        cc.setIncidentDate(incidentDate != null ? incidentDate : LocalDate.now());
        cc.setClaimedCompensation(claimedCompensation);
        cc.setDeterminedCompensation(0.0);
        cc.setStatus(Enums.CaseStatus.AWAITING_BORROWER_RESPONSE);
        cc.setResponseDeadline(LocalDate.now().plusDays(fineRepo.getCaseResponseDays()));
        cc.setSourceReportId(sourceReportId == null ? "" : sourceReportId);
        caseRepo.addCase(cc);

        if (evidenceDetails != null && !evidenceDetails.isBlank()) {
            addEvidenceInternal(cc.getCaseId(), cc.getLenderId(), cc.getLenderName(), "LENDER",
                    evidenceTitle == null || evidenceTitle.isBlank() ? "Initial Lender Evidence" : evidenceTitle.trim(),
                    evidenceDetails.trim());
        }

        // Link back to DamageReport or LostItemReport if applicable
        if (sourceReportId != null && !sourceReportId.isBlank()) {
            damageManagementService.findById(sourceReportId).ifPresent(dr -> {
                dr.setLinkedCaseId(cc.getCaseId());
                dr.setBorrowerResponseStatus(Enums.DamageResponseStatus.CASE_INITIATED);
                damageManagementService.saveReports();
            });
            fineRepo.findLostReportById(sourceReportId).ifPresent(lr -> {
                lr.setLinkedCaseId(cc.getCaseId());
                fineRepo.saveLostItemReports();
            });
        }

        logAudit(cc.getCaseId(), cc.getLenderId(), cc.getLenderName(),
                "CASE_FILED", "Filed " + complaintType.getLabel() + " claiming ₹" + String.format("%.2f", claimedCompensation));
        caseNotificationService.notifyCaseFiled(cc.getBorrowerId(), cc.getLenderName(), cc.getItemName(), cc.getCaseId());
        eligibilityService.recalculateForStudent(cc.getBorrowerId());
        return cc;
    }

    public synchronized CaseResponse submitBorrowerResponse(String caseId, String borrowerId,
                                                            boolean claimAccepted, String explanation,
                                                            String evidenceTitle, String evidenceDetails) {
        CaseComplaint cc = caseRepo.findCaseById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Case not found: " + caseId));
        if (!borrowerId.equals(cc.getBorrowerId())) {
            throw new SecurityException("Only the named borrower can submit a response to this case.");
        }
        if (cc.isFinalized() || cc.getStatus().isFinalized()) {
            throw new IllegalStateException("Finalized case records cannot be edited.");
        }
        if (explanation == null || explanation.trim().length() < 6) {
            throw new IllegalArgumentException("Please provide a clear explanation (at least 6 characters).");
        }

        CaseResponse resp = new CaseResponse();
        resp.setResponseId("RSP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        resp.setCaseId(cc.getCaseId());
        resp.setResponderId(borrowerId);
        resp.setResponderName(cc.getBorrowerName());
        resp.setClaimAccepted(claimAccepted);
        resp.setExplanation(explanation.trim());
        caseRepo.addResponse(resp);

        if (evidenceDetails != null && !evidenceDetails.isBlank()) {
            addEvidenceInternal(cc.getCaseId(), borrowerId, cc.getBorrowerName(), "BORROWER",
                    evidenceTitle == null || evidenceTitle.isBlank() ? "Borrower Supporting Evidence" : evidenceTitle.trim(),
                    evidenceDetails.trim());
        }

        cc.setStatus(Enums.CaseStatus.UNDER_ADMIN_REVIEW);
        cc.setUpdatedAt(LocalDateTime.now());
        caseRepo.saveCases();

        logAudit(cc.getCaseId(), borrowerId, cc.getBorrowerName(),
                "BORROWER_RESPONDED",
                (claimAccepted ? "Accepted claim: " : "Disputed claim: ") + explanation.trim());
        caseNotificationService.notifyCaseResponseReceived(
                cc.getLenderId(), cc.getBorrowerName(), cc.getCaseId(), claimAccepted);
        return resp;
    }

    public synchronized CaseEvidence submitAdditionalEvidence(String caseId, User actor,
                                                            String title, String referenceOrNotes) {
        CaseComplaint cc = caseRepo.findCaseById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Case not found: " + caseId));
        if (!canViewCase(cc, actor)) {
            throw new SecurityException("You are not authorized to access this case.");
        }
        boolean isAdmin = actor instanceof Admin;
        if (!isAdmin && (cc.isFinalized() || cc.getStatus().isFinalized())) {
            throw new IllegalStateException("Students cannot modify finalized case records.");
        }
        if (referenceOrNotes == null || referenceOrNotes.trim().length() < 4) {
            throw new IllegalArgumentException("Please enter evidence details or attachment reference.");
        }
        String role = isAdmin ? "ADMIN" : (actor.getId().equals(cc.getLenderId()) ? "LENDER" : "BORROWER");
        CaseEvidence ev = addEvidenceInternal(caseId, actor.getId(), actor.getFullName(), role,
                title == null || title.isBlank() ? "Additional Evidence" : title.trim(),
                referenceOrNotes.trim());

        if (cc.getStatus() == Enums.CaseStatus.AWAITING_ADDITIONAL_EVIDENCE) {
            cc.setStatus(Enums.CaseStatus.UNDER_ADMIN_REVIEW);
            cc.setUpdatedAt(LocalDateTime.now());
            caseRepo.saveCases();
        }
        logAudit(caseId, actor.getId(), actor.getFullName(), "EVIDENCE_ADDED", ev.getTitle() + ": " + ev.getReferenceOrNotes());
        return ev;
    }

    private CaseEvidence addEvidenceInternal(String caseId, String userId, String userName,
                                             String role, String title, String details) {
        CaseEvidence ev = new CaseEvidence();
        ev.setEvidenceId("EVD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ev.setCaseId(caseId);
        ev.setSubmittedById(userId);
        ev.setSubmittedByName(userName);
        ev.setPartyRole(role);
        ev.setTitle(title);
        ev.setReferenceOrNotes(details);
        caseRepo.addEvidence(ev);
        return ev;
    }

    /**
     * Flags cases whose borrower response window expired for neutral Admin Review
     * instead of automatically finding the borrower guilty.
     */
    public synchronized void flagTimedOutCasesForAdminReview() {
        LocalDate today = LocalDate.now();
        boolean changed = false;
        for (CaseComplaint cc : caseRepo.getAllCases()) {
            if (cc.getStatus() == Enums.CaseStatus.AWAITING_BORROWER_RESPONSE
                    && cc.getResponseDeadline() != null
                    && today.isAfter(cc.getResponseDeadline())) {
                cc.setStatus(Enums.CaseStatus.UNDER_ADMIN_REVIEW);
                cc.setUpdatedAt(LocalDateTime.now());
                changed = true;
                logAudit(cc.getCaseId(), "SYSTEM", "BorrowBox Scheduler",
                        "DEADLINE_ESCALATION", "Response deadline elapsed; flagged for Admin Review (no automatic fault).");
            }
        }
        if (changed) {
            caseRepo.saveCases();
        }
    }

    public synchronized CaseDecision adminIssueDecision(String caseId, Admin admin,
                                                      Enums.CaseStatus outcome,
                                                      double determinedCompensation,
                                                      String compensationReason,
                                                      String decisionNote) {
        if (admin == null || !admin.canManageSystem()) {
            throw new SecurityException("Only authorized administrators can issue case decisions.");
        }
        CaseComplaint cc = caseRepo.findCaseById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Case not found: " + caseId));
        if (determinedCompensation < 0) {
            throw new IllegalArgumentException("Compensation amount cannot be negative.");
        }

        boolean compensationModified = Math.abs(determinedCompensation - cc.getClaimedCompensation()) > 0.009;
        if ((outcome == Enums.CaseStatus.UPHELD || outcome == Enums.CaseStatus.RESOLVED)
                && compensationModified
                && (compensationReason == null || compensationReason.trim().length() < 4)) {
            throw new IllegalArgumentException("Please record a reason when modifying the proposed compensation amount.");
        }

        CaseDecision decision = new CaseDecision();
        decision.setDecisionId("DEC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        decision.setCaseId(cc.getCaseId());
        decision.setAdminId(admin.getId());
        decision.setAdminName(admin.getFullName());
        decision.setOutcome(outcome);
        decision.setDeterminedCompensation(determinedCompensation);
        decision.setCompensationAdjustmentReason(compensationReason == null ? "" : compensationReason.trim());
        decision.setDecisionNote(decisionNote == null ? "" : decisionNote.trim());
        caseRepo.addDecision(decision);

        cc.setStatus(outcome);
        cc.setDeterminedCompensation(determinedCompensation);
        cc.setCompensationReason(decision.getCompensationAdjustmentReason());
        cc.setUpdatedAt(LocalDateTime.now());
        if (outcome.isFinalized()) {
            cc.setFinalized(true);
        }

        // Apply compensation & trust penalty ONLY after admin review upholds/resolves liability
        if ((outcome == Enums.CaseStatus.UPHELD || outcome == Enums.CaseStatus.RESOLVED)
                && determinedCompensation > 0) {
            Enums.FineCategory fineCat = cc.getComplaintType() == Enums.CaseComplaintType.LOST_ITEM_DISPUTE
                    ? Enums.FineCategory.LOST_ITEM
                    : Enums.FineCategory.DAMAGE_COMPENSATION;

            String breakdown = String.format("Case %s Decision (%s): ₹%.2f%s",
                    cc.getCaseId(), outcome.getLabel(), determinedCompensation,
                    decision.getCompensationAdjustmentReason().isBlank() ? ""
                            : " — " + decision.getCompensationAdjustmentReason());

            Fine fine = fineManagementService.createFineIfNotDuplicate(
                    cc.getTransactionId(), cc.getItemId(), cc.getItemName(),
                    cc.getBorrowerId(), cc.getBorrowerName(),
                    cc.getLenderId(), cc.getLenderName(),
                    fineCat, determinedCompensation, breakdown,
                    Enums.FineStatus.PENDING, cc.getCaseId(), cc.getSourceReportId(),
                    decision.getDecisionNote()
            );
            cc.setLinkedFineId(fine.getFineId());

            int penalty = cc.getComplaintType() == Enums.CaseComplaintType.LOST_ITEM_DISPUTE
                    ? TrustScoreService.POINTS_CONFIRMED_LOST
                    : damageManagementService.calculateProportionateDamageDeduction(determinedCompensation, cc.getItemId());
            trustScoreService.recordIncidentDeduction(
                    cc.getBorrowerId(), cc.getTransactionId(), cc.getCaseId(),
                    penalty, "Upheld BorrowBox Case (" + cc.getCaseId() + "): " + cc.getItemName());
        }

        if (outcome == Enums.CaseStatus.REJECTED && !cc.getLinkedFineId().isBlank()) {
            fineManagementService.adminUpdateFine(cc.getLinkedFineId(), Enums.FineStatus.REJECTED, 0.0,
                    "Case rejected after administrative review.");
        }

        if (!cc.getSourceReportId().isBlank()) {
            damageManagementService.findById(cc.getSourceReportId()).ifPresent(dr -> {
                if (outcome.isFinalized() || outcome == Enums.CaseStatus.UPHELD) {
                    dr.setStatus(Enums.DamageStatus.RESOLVED);
                    dr.setResolutionNote("Case " + cc.getCaseId() + " -> " + outcome.getLabel());
                    if (!cc.getLinkedFineId().isBlank()) dr.setLinkedFineId(cc.getLinkedFineId());
                    damageManagementService.saveReports();
                }
            });
        }

        caseRepo.saveCases();
        logAudit(cc.getCaseId(), admin.getId(), admin.getFullName(),
                "ADMIN_DECISION_" + outcome.name(),
                "Compensation: ₹" + String.format("%.2f", determinedCompensation)
                        + (decisionNote == null || decisionNote.isBlank() ? "" : " | Note: " + decisionNote));

        caseNotificationService.notifyCaseDecision(
                cc.getBorrowerId(), cc.getLenderId(), cc.getCaseId(), outcome.getLabel(), decisionNote);
        eligibilityService.recalculateForStudent(cc.getBorrowerId());
        return decision;
    }

    public boolean canViewCase(CaseComplaint c, User viewer) {
        if (c == null || viewer == null) return false;
        if (viewer instanceof Admin && viewer.canManageSystem()) return true;
        return viewer.getId().equals(c.getBorrowerId()) || viewer.getId().equals(c.getLenderId());
    }

    public List<CaseComplaint> getCasesForStudent(String studentId) {
        flagTimedOutCasesForAdminReview();
        return caseRepo.getAllCases().stream()
                .filter(c -> studentId.equals(c.getBorrowerId()) || studentId.equals(c.getLenderId()))
                .toList();
    }

    public List<CaseComplaint> searchAndFilterCases(String query, Enums.CaseStatus status,
                                                    Enums.CaseComplaintType type,
                                                    LocalDate filedDate, String department) {
        flagTimedOutCasesForAdminReview();
        String q = query == null ? "" : query.trim().toLowerCase();
        return caseRepo.getAllCases().stream()
                .filter(c -> q.isEmpty()
                        || c.getCaseId().toLowerCase().contains(q)
                        || c.getBorrowerUsn().toLowerCase().contains(q)
                        || c.getLenderUsn().toLowerCase().contains(q)
                        || c.getItemName().toLowerCase().contains(q)
                        || c.getTransactionId().toLowerCase().contains(q))
                .filter(c -> status == null || c.getStatus() == status)
                .filter(c -> type == null || c.getComplaintType() == type)
                .filter(c -> filedDate == null || c.getFiledAt().toLocalDate().equals(filedDate))
                .filter(c -> department == null || "All Departments".equalsIgnoreCase(department)
                        || department.equalsIgnoreCase(c.getBorrowerDepartment()))
                .toList();
    }

    public List<CaseResponse> getResponses(String caseId) { return caseRepo.getResponsesForCase(caseId); }
    public List<CaseEvidence> getEvidence(String caseId) { return caseRepo.getEvidenceForCase(caseId); }
    public List<CaseDecision> getDecisions(String caseId) { return caseRepo.getDecisionsForCase(caseId); }
    public List<CaseAuditLog> getAuditLogs(String caseId) { return auditRepo.findForCase(caseId); }

    private void logAudit(String caseId, String actorId, String actorName, String action, String details) {
        auditRepo.addLog(new CaseAuditLog(
                "LOG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                caseId, actorId, actorName, action, details
        ));
    }
}
