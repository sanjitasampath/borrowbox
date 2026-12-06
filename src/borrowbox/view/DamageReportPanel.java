package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.DamageReport;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Interactive dialog / panel for Lender damage claim filing and Borrower responsibility response.
 */
public class DamageReportPanel extends JDialog {
    private final DataContext context;
    private final Student currentStudent;
    private final Runnable onUpdated;

    // Filing mode fields
    private BorrowTransaction filingTx;
    private JTextArea descArea;
    private JTextField evidenceField;
    private JTextField compField;

    // Response / inspection mode fields
    private DamageReport existingReport;
    private JTextArea borrowerExplainArea;
    private JTextField borrowerEvidenceField;

    public static void showFileDamageDialog(Component parent, DataContext context,
                                            BorrowTransaction tx, Student lender, Runnable onUpdated) {
        Window w = SwingUtilities.getWindowAncestor(parent);
        new DamageReportPanel(w instanceof Frame f ? f : null, context, tx, null, lender, onUpdated).setVisible(true);
    }

    public static void showRespondOrViewDialog(Component parent, DataContext context,
                                               DamageReport report, Student student, Runnable onUpdated) {
        Window w = SwingUtilities.getWindowAncestor(parent);
        new DamageReportPanel(w instanceof Frame f ? f : null, context, null, report, student, onUpdated).setVisible(true);
    }

    private DamageReportPanel(Frame owner, DataContext context, BorrowTransaction filingTx,
                              DamageReport existingReport, Student currentStudent, Runnable onUpdated) {
        super(owner, existingReport == null
                ? "Report Item Damage — " + filingTx.getItemName()
                : "Damage Claim Details — " + existingReport.getId(), true);
        this.context = context;
        this.filingTx = filingTx;
        this.existingReport = existingReport;
        this.currentStudent = currentStudent;
        this.onUpdated = onUpdated;

        setSize(580, existingReport == null ? 430 : 540);
        setLocationRelativeTo(owner);
        if (existingReport == null) {
            initFileUi();
        } else {
            initReviewOrRespondUi();
        }
    }

    private void initFileUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Lender Damage Claim — " + filingTx.getItemName());
        title.setFont(ThemeManager.FONT_TITLE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        descArea = UiComponents.createTextArea(4);
        evidenceField = UiComponents.createTextField("e.g. Photo filename, scratch/crack location, lab witness");
        compField = UiComponents.createTextField("Proposed repair/replacement amount in ₹");
        compField.setText("250");

        form.add(labeled("Describe the Observed Damage", UiComponents.wrapCardScroll(descArea)));
        form.add(Box.createVerticalStrut(10));
        form.add(labeled("Supporting Evidence / Reference", evidenceField));
        form.add(Box.createVerticalStrut(10));
        form.add(labeled("Proposed Compensation (₹)", compField));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        UiComponents.StyledButton cancel = new UiComponents.StyledButton("Cancel", UiComponents.ButtonVariant.GHOST);
        cancel.addActionListener(e -> dispose());
        UiComponents.StyledButton submit = new UiComponents.StyledButton("Submit Damage Claim", UiComponents.ButtonVariant.DANGER);
        submit.addActionListener(e -> handleFileSubmit());
        btns.add(cancel);
        btns.add(submit);

        card.add(title, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(btns, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void initReviewOrRespondUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel(existingReport.getId() + " — " + existingReport.getItemName());
        title.setFont(ThemeManager.FONT_TITLE);
        UiComponents.StatusBadge badge = new UiComponents.StatusBadge(existingReport.getBorrowerResponseStatus().getLabel());
        top.add(title, BorderLayout.WEST);
        top.add(badge, BorderLayout.EAST);

        JTextArea infoArea = UiComponents.createTextArea(7);
        infoArea.setEditable(false);
        infoArea.setText("Transaction ID        : " + existingReport.getTransactionId()
                + "\nReport Date           : " + DateUtils.formatDate(existingReport.getReportDate())
                + "\nLender / Reporter     : " + existingReport.getReporterName()
                + "\nBorrower              : " + existingReport.getBorrowerName()
                + "\nProposed Compensation : ₹" + String.format("%.2f", existingReport.getProposedCompensation())
                + "\nDamage Description    : " + existingReport.getDescription()
                + "\nLender Evidence       : " + (existingReport.getLenderEvidence().isBlank() ? "-" : existingReport.getLenderEvidence())
                + "\nBorrower Explanation  : " + (existingReport.getBorrowerExplanation().isBlank() ? "-" : existingReport.getBorrowerExplanation())
                + "\nBorrower Evidence     : " + (existingReport.getBorrowerEvidence().isBlank() ? "-" : existingReport.getBorrowerEvidence())
                + "\nResolution Note       : " + (existingReport.getResolutionNote().isBlank() ? "-" : existingReport.getResolutionNote()));

        boolean isBorrower = currentStudent != null && currentStudent.getId().equals(existingReport.getBorrowerId());
        boolean awaitingBorrower = existingReport.getBorrowerResponseStatus() == Enums.DamageResponseStatus.AWAITING_BORROWER;

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(UiComponents.wrapCardScroll(infoArea), BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);

        if (isBorrower && awaitingBorrower) {
            JPanel respBox = new JPanel();
            respBox.setOpaque(false);
            respBox.setLayout(new BoxLayout(respBox, BoxLayout.Y_AXIS));
            borrowerExplainArea = UiComponents.createTextArea(3);
            borrowerEvidenceField = UiComponents.createTextField("Optional counter-evidence / handover photo reference");
            respBox.add(labeled("Your Explanation", UiComponents.wrapCardScroll(borrowerExplainArea)));
            respBox.add(Box.createVerticalStrut(8));
            respBox.add(labeled("Supporting Evidence (Optional)", borrowerEvidenceField));
            center.add(respBox, BorderLayout.SOUTH);

            UiComponents.StyledButton denyBtn = new UiComponents.StyledButton("Deny Responsibility", UiComponents.ButtonVariant.DANGER);
            denyBtn.addActionListener(e -> handleBorrowerResponse(false));
            UiComponents.StyledButton acceptBtn = new UiComponents.StyledButton("Accept Responsibility", UiComponents.ButtonVariant.PRIMARY);
            acceptBtn.addActionListener(e -> handleBorrowerResponse(true));
            btns.add(denyBtn);
            btns.add(acceptBtn);
        }

        UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.GHOST);
        closeBtn.addActionListener(e -> dispose());
        btns.add(closeBtn);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(btns, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel labeled(String text, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void handleFileSubmit() {
        try {
            double amount = Double.parseDouble(compField.getText().trim());
            DamageReport dr = context.getDamageManagementService().reportDamageByLender(
                    filingTx.getId(), currentStudent.getId(),
                    descArea.getText(), evidenceField.getText(), amount);
            UiComponents.showSuccess(this,
                    "Damage claim filed (" + dr.getId() + ").\n"
                            + filingTx.getBorrowerName() + " has been notified to accept or deny responsibility.");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (NumberFormatException nfe) {
            UiComponents.showError(this, "Enter a valid numeric compensation amount.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleBorrowerResponse(boolean accept) {
        try {
            DamageReport updated = context.getDamageManagementService().respondToDamageReport(
                    existingReport.getId(), currentStudent.getId(), accept,
                    borrowerExplainArea.getText(), borrowerEvidenceField.getText());
            UiComponents.showSuccess(this, accept
                    ? "Responsibility accepted. Damage compensation fine " + updated.getLinkedFineId() + " has been issued."
                    : "Response recorded as Denied Responsibility. The lender may escalate via BorrowBox Cases if unresolved.");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
