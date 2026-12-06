package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Full Case inspection, borrower response, evidence submission, and audit log dialog.
 * Enforces access control (involved parties or admin only) and immutability of finalized cases.
 */
public class CaseDetailsPanel extends JDialog {
    private final DataContext context;
    private final CaseComplaint caseComplaint;
    private final User viewer;
    private final Runnable onUpdated;

    private JTextArea timelineArea;
    private JTextArea responseExplainArea;
    private JTextField respEvidenceTitleField;
    private JTextArea respEvidenceArea;
    private JRadioButton acceptClaimRadio;
    private JRadioButton disputeClaimRadio;

    public CaseDetailsPanel(Frame owner, DataContext context, CaseComplaint caseComplaint,
                            User viewer, Runnable onUpdated) {
        super(owner, "BorrowBox Case — " + caseComplaint.getCaseId(), true);
        if (!context.getCaseManagementService().canViewCase(caseComplaint, viewer)) {
            throw new SecurityException("Access denied: Only involved parties or administrators can view this case.");
        }
        this.context = context;
        this.caseComplaint = caseComplaint;
        this.viewer = viewer;
        this.onUpdated = onUpdated;

        setSize(820, 680);
        setMinimumSize(new Dimension(720, 580));
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Header Card
        UiComponents.RoundedCard headerCard = new UiComponents.RoundedCard(new BorderLayout(12, 4));
        headerCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel title = new JLabel(caseComplaint.getCaseId() + " — " + caseComplaint.getComplaintType().getLabel());
        title.setFont(ThemeManager.FONT_TITLE);
        JLabel sub = new JLabel("Item: " + caseComplaint.getItemName()
                + "  •  Transaction: " + caseComplaint.getTransactionId()
                + "  •  Agreement: " + (caseComplaint.getAgreementId().isBlank() ? "-" : caseComplaint.getAgreementId())
                + "  •  Response Due: " + DateUtils.formatDate(caseComplaint.getResponseDeadline()));
        sub.setFont(ThemeManager.FONT_SMALL);
        sub.setForeground(ThemeManager.TEXT_SECONDARY);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(Box.createVerticalStrut(3));
        left.add(sub);

        UiComponents.StatusBadge badge = new UiComponents.StatusBadge(caseComplaint.getStatus().getLabel());
        headerCard.add(left, BorderLayout.CENTER);
        headerCard.add(badge, BorderLayout.EAST);

        // Center: Parties + Timeline / Evidence / Decisions
        UiComponents.RoundedCard detailsCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        detailsCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel parties = new JPanel(new GridLayout(1, 3, 10, 0));
        parties.setOpaque(false);
        parties.add(miniBox("Lender (Complainant)", caseComplaint.getLenderName() + " (" + caseComplaint.getLenderUsn() + ")"));
        parties.add(miniBox("Borrower (Respondent)", caseComplaint.getBorrowerName() + " (" + caseComplaint.getBorrowerUsn() + ")"));
        parties.add(miniBox("Claimed / Determined", String.format("Claimed: ₹%.2f | Decided: ₹%.2f",
                caseComplaint.getClaimedCompensation(), caseComplaint.getDeterminedCompensation())));

        timelineArea = UiComponents.createTextArea(14);
        timelineArea.setEditable(false);
        timelineArea.setFont(new Font(ThemeManager.FONT_FAMILY, Font.PLAIN, 12));
        refreshTimelineText();

        detailsCard.add(parties, BorderLayout.NORTH);
        detailsCard.add(UiComponents.wrapCardScroll(timelineArea), BorderLayout.CENTER);

        // Bottom: Actions (View Agreement, Add Evidence, Borrower Response if applicable)
        UiComponents.RoundedCard actionCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        actionCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        boolean isBorrower = viewer != null && viewer.getId().equals(caseComplaint.getBorrowerId());
        boolean finalized = caseComplaint.isFinalized() || caseComplaint.getStatus().isFinalized();
        boolean canRespond = isBorrower && !finalized
                && (caseComplaint.getStatus() == Enums.CaseStatus.AWAITING_BORROWER_RESPONSE
                    || caseComplaint.getStatus() == Enums.CaseStatus.FILED
                    || caseComplaint.getStatus() == Enums.CaseStatus.AWAITING_ADDITIONAL_EVIDENCE);

        if (canRespond) {
            JPanel respPanel = new JPanel();
            respPanel.setOpaque(false);
            respPanel.setLayout(new BoxLayout(respPanel, BoxLayout.Y_AXIS));

            JPanel radioRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            radioRow.setOpaque(false);
            radioRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            acceptClaimRadio = new JRadioButton("Accept Claim & Responsibility");
            disputeClaimRadio = new JRadioButton("Dispute Claim (Submit Counter-Explanation)", true);
            acceptClaimRadio.setOpaque(false);
            disputeClaimRadio.setOpaque(false);
            ButtonGroup bg = new ButtonGroup();
            bg.add(acceptClaimRadio);
            bg.add(disputeClaimRadio);
            radioRow.add(new JLabel("Your Response:"));
            radioRow.add(disputeClaimRadio);
            radioRow.add(acceptClaimRadio);

            responseExplainArea = UiComponents.createTextArea(3);
            respEvidenceTitleField = UiComponents.createTextField("Evidence title (optional)");
            respEvidenceArea = UiComponents.createTextArea(2);

            respPanel.add(radioRow);
            respPanel.add(Box.createVerticalStrut(6));
            respPanel.add(labeled("Explanation", UiComponents.wrapCardScroll(responseExplainArea)));
            respPanel.add(Box.createVerticalStrut(6));
            respPanel.add(labeled("Supporting Evidence Reference (Optional)", respEvidenceTitleField));
            respPanel.add(Box.createVerticalStrut(4));
            respPanel.add(UiComponents.wrapCardScroll(respEvidenceArea));
            actionCard.add(respPanel, BorderLayout.CENTER);
        }

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        if (!caseComplaint.getAgreementId().isBlank()) {
            UiComponents.StyledButton viewAgBtn = new UiComponents.StyledButton("View Original Agreement", UiComponents.ButtonVariant.GHOST);
            viewAgBtn.addActionListener(e -> context.getAgreementRepository().findById(caseComplaint.getAgreementId()).ifPresent(ag -> {
                Window w = SwingUtilities.getWindowAncestor(this);
                new AgreementDialog(w instanceof Frame f ? f : null, context, ag, null, null).setVisible(true);
            }));
            btnRow.add(viewAgBtn);
        }

        if (!finalized) {
            UiComponents.StyledButton addEvBtn = new UiComponents.StyledButton("Submit Additional Evidence", UiComponents.ButtonVariant.SECONDARY);
            addEvBtn.addActionListener(e -> handleAddEvidence());
            btnRow.add(addEvBtn);
        }

        if (canRespond) {
            UiComponents.StyledButton submitRespBtn = new UiComponents.StyledButton("Submit Response", UiComponents.ButtonVariant.PRIMARY);
            submitRespBtn.addActionListener(e -> handleSubmitResponse());
            btnRow.add(submitRespBtn);
        }

        UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.GHOST);
        closeBtn.addActionListener(e -> dispose());
        btnRow.add(closeBtn);
        actionCard.add(btnRow, BorderLayout.SOUTH);

        root.add(headerCard, BorderLayout.NORTH);
        root.add(detailsCard, BorderLayout.CENTER);
        root.add(actionCard, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel miniBox(String title, String val) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(true);
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                new EmptyBorder(6, 9, 6, 9)
        ));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(ThemeManager.FONT_MICRO);
        t.setForeground(ThemeManager.TEXT_SECONDARY);
        JLabel v = new JLabel(val);
        v.setFont(ThemeManager.FONT_SMALL_BOLD);
        p.add(t, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private JPanel labeled(String text, Component c) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.FONT_MICRO);
        l.setForeground(ThemeManager.TEXT_SECONDARY);
        p.add(l, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private void refreshTimelineText() {
        StringBuilder sb = new StringBuilder();
        sb.append("LENDER COMPLAINT\n");
        sb.append("Filed On      : ").append(DateUtils.formatDateTime(caseComplaint.getFiledAt())).append("\n");
        sb.append("Incident Date : ").append(DateUtils.formatDate(caseComplaint.getIncidentDate())).append("\n");
        sb.append("Description   : ").append(caseComplaint.getDescription()).append("\n");
        if (!caseComplaint.getLinkedFineId().isBlank()) {
            sb.append("Linked Fine   : ").append(caseComplaint.getLinkedFineId()).append("\n");
        }
        sb.append("\nBORROWER RESPONSES\n");
        List<CaseResponse> responses = context.getCaseManagementService().getResponses(caseComplaint.getCaseId());
        if (responses.isEmpty()) {
            sb.append("  (No borrower response recorded yet)\n");
        } else {
            for (CaseResponse r : responses) {
                sb.append("  [").append(DateUtils.formatDateTime(r.getRespondedAt())).append("] ")
                  .append(r.getResponderName()).append(" — ")
                  .append(r.isClaimAccepted() ? "ACCEPTED CLAIM" : "DISPUTED CLAIM")
                  .append("\n  Explanation: ").append(r.getExplanation()).append("\n");
            }
        }
        sb.append("\nEVIDENCE SUBMITTED\n");
        List<CaseEvidence> evs = context.getCaseManagementService().getEvidence(caseComplaint.getCaseId());
        if (evs.isEmpty()) {
            sb.append("  (No evidence items submitted)\n");
        } else {
            for (CaseEvidence ev : evs) {
                sb.append("  • [").append(ev.getPartyRole()).append("] ").append(ev.getTitle())
                  .append(" — ").append(ev.getReferenceOrNotes())
                  .append(" (").append(DateUtils.formatDateTime(ev.getSubmittedAt())).append(")\n");
            }
        }
        sb.append("\nADMINISTRATIVE DECISIONS\n");
        List<CaseDecision> decs = context.getCaseManagementService().getDecisions(caseComplaint.getCaseId());
        if (decs.isEmpty()) {
            sb.append("  (Pending neutral administrative review)\n");
        } else {
            for (CaseDecision d : decs) {
                sb.append("  • [").append(DateUtils.formatDateTime(d.getDecidedAt())).append("] ")
                  .append(d.getAdminName()).append(" -> ").append(d.getOutcome().getLabel())
                  .append(" | Compensation: ₹").append(String.format("%.2f", d.getDeterminedCompensation())).append("\n");
                if (!d.getCompensationAdjustmentReason().isBlank()) {
                    sb.append("    Adjustment Reason: ").append(d.getCompensationAdjustmentReason()).append("\n");
                }
                if (!d.getDecisionNote().isBlank()) {
                    sb.append("    Decision Note: ").append(d.getDecisionNote()).append("\n");
                }
            }
        }
        sb.append("\nAUDIT TRAIL\n");
        for (CaseAuditLog log : context.getCaseManagementService().getAuditLogs(caseComplaint.getCaseId())) {
            sb.append("  [").append(DateUtils.formatDateTime(log.getTimestamp())).append("] ")
              .append(log.getActorName()).append(" — ").append(log.getAction())
              .append(": ").append(log.getDetails()).append("\n");
        }
        timelineArea.setText(sb.toString());
        timelineArea.setCaretPosition(0);
    }

    private void handleSubmitResponse() {
        try {
            context.getCaseManagementService().submitBorrowerResponse(
                    caseComplaint.getCaseId(),
                    viewer.getId(),
                    acceptClaimRadio.isSelected(),
                    responseExplainArea.getText(),
                    respEvidenceTitleField.getText(),
                    respEvidenceArea.getText()
            );
            UiComponents.showSuccess(this, "Your response has been recorded and sent for Admin Review.");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleAddEvidence() {
        JTextField tField = UiComponents.createTextField("Evidence title");
        JTextArea nArea = UiComponents.createTextArea(3);
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(tField, BorderLayout.NORTH);
        p.add(UiComponents.wrapCardScroll(nArea), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(420, 150));

        if (JOptionPane.showConfirmDialog(this, p, "Submit Additional Evidence",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            context.getCaseManagementService().submitAdditionalEvidence(
                    caseComplaint.getCaseId(), viewer, tField.getText(), nArea.getText());
            refreshTimelineText();
            if (onUpdated != null) onUpdated.run();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
