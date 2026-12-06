package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;

/**
 * Dialog allowing an original lender to formally file a BorrowBox Case for an unresolved
 * lost-item, damage, or compensation dispute.
 */
public class FileCasePanel extends JDialog {
    private final DataContext context;
    private final BorrowTransaction tx;
    private final Student lender;
    private final String sourceReportId;
    private final Runnable onFiled;

    private JComboBox<Enums.CaseComplaintType> typeCombo;
    private JTextField incidentDateField;
    private JTextField claimedAmountField;
    private JTextArea descArea;
    private JTextField evidenceTitleField;
    private JTextArea evidenceNotesArea;

    public static void showDialog(Component parent, DataContext context, BorrowTransaction tx,
                                  Student lender, Enums.CaseComplaintType defaultType,
                                  double suggestedAmount, String sourceReportId, Runnable onFiled) {
        Window w = SwingUtilities.getWindowAncestor(parent);
        new FileCasePanel(w instanceof Frame f ? f : null, context, tx, lender,
                defaultType, suggestedAmount, sourceReportId, onFiled).setVisible(true);
    }

    private FileCasePanel(Frame owner, DataContext context, BorrowTransaction tx, Student lender,
                          Enums.CaseComplaintType defaultType, double suggestedAmount,
                          String sourceReportId, Runnable onFiled) {
        super(owner, "File a BorrowBox Case — " + tx.getItemName(), true);
        this.context = context;
        this.tx = tx;
        this.lender = lender;
        this.sourceReportId = sourceReportId == null ? "" : sourceReportId;
        this.onFiled = onFiled;

        setSize(660, 620);
        setMinimumSize(new Dimension(580, 540));
        setLocationRelativeTo(owner);
        initUi(defaultType, suggestedAmount);
    }

    private void initUi(Enums.CaseComplaintType defaultType, double suggestedAmount) {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Initiate BorrowBox Case");
        title.setFont(ThemeManager.FONT_TITLE);

        String agreementRef = context.getAgreementService().getForTransaction(tx.getId())
                .map(BorrowingAgreement::getAgreementId).orElse(tx.getAgreementId());

        JLabel meta = new JLabel("<html>Transaction: <b>" + UiComponents.escapeHtml(tx.getId())
                + "</b> &nbsp;•&nbsp; Agreement: <b>" + UiComponents.escapeHtml(agreementRef == null || agreementRef.isBlank() ? "-" : agreementRef)
                + "</b><br>Borrower: <b>" + UiComponents.escapeHtml(tx.getBorrowerName())
                + "</b> &nbsp;•&nbsp; Item: <b>" + UiComponents.escapeHtml(tx.getItemName()) + "</b></html>");
        meta.setFont(ThemeManager.FONT_SMALL);
        meta.setForeground(ThemeManager.TEXT_SECONDARY);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(meta);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new GridLayout(1, 3, 10, 0));
        row1.setOpaque(false);
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);
        typeCombo = UiComponents.createComboBox(Enums.CaseComplaintType.values());
        if (defaultType != null) typeCombo.setSelectedItem(defaultType);
        incidentDateField = UiComponents.createTextField("YYYY-MM-DD");
        incidentDateField.setText(DateUtils.toStorageDate(LocalDate.now()));
        claimedAmountField = UiComponents.createTextField("₹");
        claimedAmountField.setText(String.format("%.0f", suggestedAmount > 0 ? suggestedAmount : 200.0));

        row1.add(labeled("Complaint Type", typeCombo));
        row1.add(labeled("Incident Date", incidentDateField));
        row1.add(labeled("Claimed Compensation (₹)", claimedAmountField));

        descArea = UiComponents.createTextArea(4);
        evidenceTitleField = UiComponents.createTextField("e.g. Return Inspection Photo / Handover Log");
        evidenceNotesArea = UiComponents.createTextArea(3);

        form.add(row1);
        form.add(Box.createVerticalStrut(10));
        form.add(labeled("Incident Description (Explain what occurred and why dispute remains unresolved)", UiComponents.wrapCardScroll(descArea)));
        form.add(Box.createVerticalStrut(10));
        form.add(labeled("Supporting Evidence Title", evidenceTitleField));
        form.add(Box.createVerticalStrut(8));
        form.add(labeled("Evidence Reference / Attachment Notes", UiComponents.wrapCardScroll(evidenceNotesArea)));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        UiComponents.StyledButton cancel = new UiComponents.StyledButton("Cancel", UiComponents.ButtonVariant.GHOST);
        cancel.addActionListener(e -> dispose());
        UiComponents.StyledButton submit = new UiComponents.StyledButton("Submit BorrowBox Case", UiComponents.ButtonVariant.DANGER);
        submit.addActionListener(e -> handleSubmit());
        btns.add(cancel);
        btns.add(submit);

        card.add(top, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(btns, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel labeled(String text, Component comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void handleSubmit() {
        LocalDate incDate = DateUtils.parseDate(incidentDateField.getText());
        if (incDate == null) {
            UiComponents.showError(this, "Invalid incident date. Please use YYYY-MM-DD.");
            return;
        }
        try {
            double amount = Double.parseDouble(claimedAmountField.getText().trim());
            CaseComplaint cc = context.getCaseManagementService().fileCase(
                    tx.getId(), lender.getId(),
                    (Enums.CaseComplaintType) typeCombo.getSelectedItem(),
                    descArea.getText(), incDate, amount,
                    evidenceTitleField.getText(), evidenceNotesArea.getText(),
                    sourceReportId
            );
            UiComponents.showSuccess(this,
                    "BorrowBox Case " + cc.getCaseId() + " filed.\n"
                            + cc.getBorrowerName() + " has been notified and given until "
                            + DateUtils.formatDate(cc.getResponseDeadline()) + " to respond.");
            if (onFiled != null) onFiled.run();
            dispose();
        } catch (NumberFormatException nfe) {
            UiComponents.showError(this, "Enter a valid numeric compensation amount.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
