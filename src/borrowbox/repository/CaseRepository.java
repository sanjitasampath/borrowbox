package borrowbox.repository;

import borrowbox.model.*;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Repository persisting BorrowBox Case complaints, borrower responses, evidence, and admin decisions.
 */
public class CaseRepository {
    private static final String CASES_FILE = "cases.csv";
    private static final String RESPONSES_FILE = "case_responses.csv";
    private static final String EVIDENCE_FILE = "case_evidence.csv";
    private static final String DECISIONS_FILE = "case_decisions.csv";

    private final FileStorageManager storage;
    private final List<CaseComplaint> cases = new ArrayList<>();
    private final List<CaseResponse> responses = new ArrayList<>();
    private final List<CaseEvidence> evidenceList = new ArrayList<>();
    private final List<CaseDecision> decisions = new ArrayList<>();

    public CaseRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        cases.clear();
        responses.clear();
        evidenceList.clear();
        decisions.clear();

        for (List<String> r : storage.readCsv(CASES_FILE)) {
            if (r.size() < 20) continue;
            CaseComplaint c = new CaseComplaint();
            c.setCaseId(FileStorageManager.col(r, 0));
            c.setTransactionId(FileStorageManager.col(r, 1));
            c.setAgreementId(FileStorageManager.col(r, 2));
            c.setItemId(FileStorageManager.col(r, 3));
            c.setItemName(FileStorageManager.col(r, 4));
            c.setItemCategory(Enums.ItemCategory.fromLabel(FileStorageManager.col(r, 5)));
            c.setBorrowerId(FileStorageManager.col(r, 6));
            c.setBorrowerName(FileStorageManager.col(r, 7));
            c.setBorrowerUsn(FileStorageManager.col(r, 8));
            c.setBorrowerDepartment(FileStorageManager.col(r, 9));
            c.setLenderId(FileStorageManager.col(r, 10));
            c.setLenderName(FileStorageManager.col(r, 11));
            c.setLenderUsn(FileStorageManager.col(r, 12));
            c.setComplaintType(Enums.CaseComplaintType.fromText(FileStorageManager.col(r, 13)));
            c.setDescription(FileStorageManager.col(r, 14));
            c.setIncidentDate(DateUtils.parseDate(FileStorageManager.col(r, 15)));
            c.setClaimedCompensation(FileStorageManager.colDouble(r, 16, 0.0));
            c.setDeterminedCompensation(FileStorageManager.colDouble(r, 17, 0.0));
            c.setCompensationReason(FileStorageManager.col(r, 18));
            c.setStatus(Enums.CaseStatus.fromText(FileStorageManager.col(r, 19)));
            c.setFiledAt(DateUtils.parseDateTime(FileStorageManager.col(r, 20)));
            c.setResponseDeadline(DateUtils.parseDate(FileStorageManager.col(r, 21)));
            c.setUpdatedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 22)));
            c.setLinkedFineId(FileStorageManager.col(r, 23));
            c.setSourceReportId(FileStorageManager.col(r, 24));
            c.setFinalized(FileStorageManager.colBool(r, 25, false));
            cases.add(c);
        }

        for (List<String> r : storage.readCsv(RESPONSES_FILE)) {
            if (r.size() < 7) continue;
            CaseResponse cr = new CaseResponse();
            cr.setResponseId(FileStorageManager.col(r, 0));
            cr.setCaseId(FileStorageManager.col(r, 1));
            cr.setResponderId(FileStorageManager.col(r, 2));
            cr.setResponderName(FileStorageManager.col(r, 3));
            cr.setClaimAccepted(FileStorageManager.colBool(r, 4, false));
            cr.setExplanation(FileStorageManager.col(r, 5));
            cr.setRespondedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 6)));
            responses.add(cr);
        }

        for (List<String> r : storage.readCsv(EVIDENCE_FILE)) {
            if (r.size() < 8) continue;
            CaseEvidence ev = new CaseEvidence();
            ev.setEvidenceId(FileStorageManager.col(r, 0));
            ev.setCaseId(FileStorageManager.col(r, 1));
            ev.setSubmittedById(FileStorageManager.col(r, 2));
            ev.setSubmittedByName(FileStorageManager.col(r, 3));
            ev.setPartyRole(FileStorageManager.col(r, 4));
            ev.setTitle(FileStorageManager.col(r, 5));
            ev.setReferenceOrNotes(FileStorageManager.col(r, 6));
            ev.setSubmittedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 7)));
            evidenceList.add(ev);
        }

        for (List<String> r : storage.readCsv(DECISIONS_FILE)) {
            if (r.size() < 9) continue;
            CaseDecision d = new CaseDecision();
            d.setDecisionId(FileStorageManager.col(r, 0));
            d.setCaseId(FileStorageManager.col(r, 1));
            d.setAdminId(FileStorageManager.col(r, 2));
            d.setAdminName(FileStorageManager.col(r, 3));
            d.setOutcome(Enums.CaseStatus.fromText(FileStorageManager.col(r, 4)));
            d.setDeterminedCompensation(FileStorageManager.colDouble(r, 5, 0.0));
            d.setCompensationAdjustmentReason(FileStorageManager.col(r, 6));
            d.setDecisionNote(FileStorageManager.col(r, 7));
            d.setDecidedAt(DateUtils.parseDateTime(FileStorageManager.col(r, 8)));
            decisions.add(d);
        }
    }

    public synchronized void saveCases() {
        List<List<String>> rows = new ArrayList<>();
        for (CaseComplaint c : cases) {
            rows.add(Arrays.asList(
                    c.getCaseId(), c.getTransactionId(), c.getAgreementId(),
                    c.getItemId(), c.getItemName(),
                    c.getItemCategory() != null ? c.getItemCategory().name() : Enums.ItemCategory.OTHER.name(),
                    c.getBorrowerId(), c.getBorrowerName(), c.getBorrowerUsn(), c.getBorrowerDepartment(),
                    c.getLenderId(), c.getLenderName(), c.getLenderUsn(),
                    c.getComplaintType().name(), c.getDescription(),
                    DateUtils.toStorageDate(c.getIncidentDate()),
                    String.format("%.2f", c.getClaimedCompensation()),
                    String.format("%.2f", c.getDeterminedCompensation()),
                    c.getCompensationReason(), c.getStatus().name(),
                    DateUtils.toStorageDateTime(c.getFiledAt()),
                    DateUtils.toStorageDate(c.getResponseDeadline()),
                    DateUtils.toStorageDateTime(c.getUpdatedAt()),
                    c.getLinkedFineId(), c.getSourceReportId(),
                    String.valueOf(c.isFinalized())
            ));
        }
        storage.writeCsv(CASES_FILE, Arrays.asList(
                "caseId", "transactionId", "agreementId", "itemId", "itemName", "itemCategory",
                "borrowerId", "borrowerName", "borrowerUsn", "borrowerDepartment",
                "lenderId", "lenderName", "lenderUsn", "complaintType", "description",
                "incidentDate", "claimedCompensation", "determinedCompensation", "compensationReason",
                "status", "filedAt", "responseDeadline", "updatedAt", "linkedFineId", "sourceReportId", "finalized"
        ), rows);
    }

    public synchronized void saveResponses() {
        List<List<String>> rows = new ArrayList<>();
        for (CaseResponse cr : responses) {
            rows.add(Arrays.asList(
                    cr.getResponseId(), cr.getCaseId(), cr.getResponderId(), cr.getResponderName(),
                    String.valueOf(cr.isClaimAccepted()), cr.getExplanation(),
                    DateUtils.toStorageDateTime(cr.getRespondedAt())
            ));
        }
        storage.writeCsv(RESPONSES_FILE, Arrays.asList(
                "responseId", "caseId", "responderId", "responderName", "claimAccepted", "explanation", "respondedAt"
        ), rows);
    }

    public synchronized void saveEvidence() {
        List<List<String>> rows = new ArrayList<>();
        for (CaseEvidence ev : evidenceList) {
            rows.add(Arrays.asList(
                    ev.getEvidenceId(), ev.getCaseId(), ev.getSubmittedById(), ev.getSubmittedByName(),
                    ev.getPartyRole(), ev.getTitle(), ev.getReferenceOrNotes(),
                    DateUtils.toStorageDateTime(ev.getSubmittedAt())
            ));
        }
        storage.writeCsv(EVIDENCE_FILE, Arrays.asList(
                "evidenceId", "caseId", "submittedById", "submittedByName", "partyRole",
                "title", "referenceOrNotes", "submittedAt"
        ), rows);
    }

    public synchronized void saveDecisions() {
        List<List<String>> rows = new ArrayList<>();
        for (CaseDecision d : decisions) {
            rows.add(Arrays.asList(
                    d.getDecisionId(), d.getCaseId(), d.getAdminId(), d.getAdminName(),
                    d.getOutcome().name(), String.format("%.2f", d.getDeterminedCompensation()),
                    d.getCompensationAdjustmentReason(), d.getDecisionNote(),
                    DateUtils.toStorageDateTime(d.getDecidedAt())
            ));
        }
        storage.writeCsv(DECISIONS_FILE, Arrays.asList(
                "decisionId", "caseId", "adminId", "adminName", "outcome",
                "determinedCompensation", "adjustmentReason", "decisionNote", "decidedAt"
        ), rows);
    }

    public synchronized List<CaseComplaint> getAllCases() { return new ArrayList<>(cases); }
    public synchronized void addCase(CaseComplaint c) { cases.add(0, c); saveCases(); }
    public synchronized Optional<CaseComplaint> findCaseById(String caseId) {
        return cases.stream().filter(c -> c.getCaseId().equals(caseId)).findFirst();
    }

    public synchronized List<CaseResponse> getResponsesForCase(String caseId) {
        return responses.stream().filter(r -> caseId.equals(r.getCaseId())).toList();
    }
    public synchronized void addResponse(CaseResponse r) { responses.add(r); saveResponses(); }

    public synchronized List<CaseEvidence> getEvidenceForCase(String caseId) {
        return evidenceList.stream().filter(e -> caseId.equals(e.getCaseId())).toList();
    }
    public synchronized void addEvidence(CaseEvidence ev) { evidenceList.add(ev); saveEvidence(); }

    public synchronized List<CaseDecision> getDecisionsForCase(String caseId) {
        return decisions.stream().filter(d -> caseId.equals(d.getCaseId())).toList();
    }
    public synchronized void addDecision(CaseDecision d) { decisions.add(d); saveDecisions(); }
}
