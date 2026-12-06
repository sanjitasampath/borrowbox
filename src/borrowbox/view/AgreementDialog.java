package borrowbox.view;

import borrowbox.model.BorrowingAgreement;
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
 * Scrollable Digital Borrowing Agreement screen displaying immutable snapshot terms,
 * responsibility checkbox, and Accept / Decline / View Full Agreement actions.
 */
public class AgreementDialog extends JDialog {
    private final DataContext context;
    private final BorrowingAgreement agreement;
    private final Student currentStudent;
    private final Runnable onUpdated;

    private JCheckBox agreeCheck;
    private UiComponents.StyledButton acceptBtn;
    private UiComponents.StyledButton declineBtn;

    public AgreementDialog(Frame owner, DataContext context, BorrowingAgreement agreement,
                           Student currentStudent, Runnable onUpdated) {
        super(owner, "Digital Borrowing Agreement — " + agreement.getAgreementId(), true);
        this.context = context;
        this.agreement = agreement;
        this.currentStudent = currentStudent;
        this.onUpdated = onUpdated;

        setSize(760, 680);
        setMinimumSize(new Dimension(660, 560));
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        // Header Card
        UiComponents.RoundedCard headerCard = new UiComponents.RoundedCard(new BorderLayout(12, 4));
        headerCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("BorrowBox Digital Borrowing Agreement");
        title.setFont(ThemeManager.FONT_TITLE);
        JLabel meta = new JLabel("Agreement ID: " + agreement.getAgreementId()
                + "  •  Transaction: " + agreement.getTransactionId()
                + "  •  Generated: " + DateUtils.formatDateTime(agreement.getCreatedAt()));
        meta.setFont(ThemeManager.FONT_SMALL);
        meta.setForeground(ThemeManager.TEXT_SECONDARY);
        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(meta);

        UiComponents.StatusBadge statusBadge = new UiComponents.StatusBadge(agreement.getStatus().getLabel());
        headerCard.add(left, BorderLayout.CENTER);
        headerCard.add(statusBadge, BorderLayout.EAST);

        // Structured Summary + Scrollable Terms Card
        UiComponents.RoundedCard bodyCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        bodyCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel summaryGrid = new JPanel(new GridLayout(3, 2, 12, 8));
        summaryGrid.setOpaque(false);
        summaryGrid.add(infoBox("Borrower", agreement.getBorrowerName() + " (" + agreement.getBorrowerUsn() + ")"));
        summaryGrid.add(infoBox("Lender", agreement.getLenderName() + " (" + agreement.getLenderUsn() + ")"));
        summaryGrid.add(infoBox("Item & Category", agreement.getItemName() + " • " + agreement.getItemCategory().getLabel()
                + " (" + agreement.getItemCondition().getLabel() + ")"));
        summaryGrid.add(infoBox("Borrowing Period", DateUtils.formatDate(agreement.getBorrowingDate())
                + " → " + DateUtils.formatDate(agreement.getExpectedReturnDate())));
        summaryGrid.add(infoBox("Compensation Basis", String.format("Declared: ₹%.2f | Cat Min: ₹%.2f | Lost Cap: ₹%.2f",
                agreement.getDeclaredReplacementValue(),
                agreement.getCategoryMinimumCompensation(),
                agreement.getProposedLostCompensation())));
        summaryGrid.add(infoBox("Late-Return Policy", String.format("₹%.2f/day (Max ₹%.2f)",
                agreement.getDailyLateFeeSnapshot(), agreement.getMaxLateFeeSnapshot())));

        JTextArea termsArea = UiComponents.createTextArea(16);
        termsArea.setText(agreement.getTermsTextSnapshot());
        termsArea.setEditable(false);
        termsArea.setCaretPosition(0);
        termsArea.setFont(new Font(ThemeManager.FONT_FAMILY, Font.PLAIN, 12));
        JScrollPane termsScroll = UiComponents.wrapCardScroll(termsArea);

        bodyCard.add(summaryGrid, BorderLayout.NORTH);
        bodyCard.add(termsScroll, BorderLayout.CENTER);

        // Bottom Acceptance Controls
        UiComponents.RoundedCard footerCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        footerCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        boolean isBorrower = currentStudent != null && currentStudent.getId().equals(agreement.getBorrowerId());
        boolean pending = agreement.getStatus() == Enums.AgreementStatus.PENDING_ACCEPTANCE;

        if (isBorrower && pending) {
            agreeCheck = new JCheckBox(
                    "<html>I have read and agree to the BorrowBox borrowing agreement. I accept responsibility for the borrowed item until it is returned and confirmed by the lender.</html>");
            agreeCheck.setOpaque(false);
            agreeCheck.setFont(ThemeManager.FONT_SMALL_BOLD);

            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            btnRow.setOpaque(false);

            UiComponents.StyledButton fullBtn = new UiComponents.StyledButton("View Full Agreement", UiComponents.ButtonVariant.GHOST);
            fullBtn.addActionListener(e -> showFullAgreementWindow());

            declineBtn = new UiComponents.StyledButton("Decline Agreement", UiComponents.ButtonVariant.DANGER);
            declineBtn.addActionListener(e -> handleDecline());

            acceptBtn = new UiComponents.StyledButton("Accept Agreement", UiComponents.ButtonVariant.PRIMARY);
            acceptBtn.setEnabled(false);
            acceptBtn.addActionListener(e -> handleAccept());

            agreeCheck.addActionListener(e -> acceptBtn.setEnabled(agreeCheck.isSelected()));

            btnRow.add(fullBtn);
            btnRow.add(declineBtn);
            btnRow.add(acceptBtn);

            footerCard.add(agreeCheck, BorderLayout.NORTH);
            footerCard.add(btnRow, BorderLayout.SOUTH);
        } else {
            String note = agreement.getStatus() == Enums.AgreementStatus.ACCEPTED
                    ? "Accepted on " + DateUtils.formatDateTime(agreement.getAcceptedAt()) + " (Immutable Record)"
                    : (agreement.getStatus() == Enums.AgreementStatus.DECLINED
                    ? "Declined by borrower; reservation released."
                    : "Awaiting borrower acceptance.");
            JLabel statusInfo = new JLabel(note);
            statusInfo.setFont(ThemeManager.FONT_BODY_BOLD);
            statusInfo.setForeground(ThemeManager.statusColor(agreement.getStatus().getLabel()));

            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            btnRow.setOpaque(false);
            UiComponents.StyledButton fullBtn = new UiComponents.StyledButton("View Full Agreement", UiComponents.ButtonVariant.SECONDARY);
            fullBtn.addActionListener(e -> showFullAgreementWindow());
            UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.GHOST);
            closeBtn.addActionListener(e -> dispose());
            btnRow.add(fullBtn);
            btnRow.add(closeBtn);

            footerCard.add(statusInfo, BorderLayout.WEST);
            footerCard.add(btnRow, BorderLayout.EAST);
        }

        root.add(headerCard, BorderLayout.NORTH);
        root.add(bodyCard, BorderLayout.CENTER);
        root.add(footerCard, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel infoBox(String title, String value) {
        JPanel box = new JPanel(new BorderLayout(0, 2));
        box.setOpaque(true);
        box.setBackground(ThemeManager.BG_MAIN);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(ThemeManager.FONT_MICRO);
        t.setForeground(ThemeManager.TEXT_SECONDARY);
        JLabel v = new JLabel("<html>" + UiComponents.escapeHtml(value) + "</html>");
        v.setFont(ThemeManager.FONT_SMALL_BOLD);
        box.add(t, BorderLayout.NORTH);
        box.add(v, BorderLayout.CENTER);
        return box;
    }

    private void showFullAgreementWindow() {
        JTextArea area = UiComponents.createTextArea(24);
        area.setText(agreement.getTermsTextSnapshot());
        area.setEditable(false);
        area.setCaretPosition(0);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane sp = UiComponents.wrapCardScroll(area);
        sp.setPreferredSize(new Dimension(640, 440));
        JOptionPane.showMessageDialog(this, sp, "Full Immutable Agreement — " + agreement.getAgreementId(),
                JOptionPane.PLAIN_MESSAGE);
    }

    private void handleAccept() {
        try {
            context.getAgreementService().acceptAgreement(
                    agreement.getAgreementId(), currentStudent.getId(), agreeCheck.isSelected());
            UiComponents.showSuccess(this,
                    "Agreement " + agreement.getAgreementId() + " accepted!\n"
                            + "You may now complete handover verification with the lender.");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleDecline() {
        if (!UiComponents.showConfirm(this, "Decline Borrowing Agreement",
                "Declining this agreement will cancel the reservation and notify the lender. Continue?")) {
            return;
        }
        try {
            context.getAgreementService().declineAgreement(agreement.getAgreementId(), currentStudent.getId());
            UiComponents.showSuccess(this, "Agreement declined and reservation released.");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
