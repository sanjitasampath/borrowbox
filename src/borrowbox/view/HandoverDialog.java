package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dual-party QR & SecureRandom verification dialog required before a reserved transaction becomes Borrowed.
 */
public class HandoverDialog extends JDialog {
    private final DataContext context;
    private final BorrowTransaction tx;
    private final Student currentStudent;
    private final Runnable onUpdated;
    private JTextField codeField;

    public HandoverDialog(Frame owner, DataContext context, BorrowTransaction tx,
                          Student currentStudent, Runnable onUpdated) {
        super(owner, "Secure Handover Verification — " + tx.getItemName(), true);
        this.context = context;
        this.tx = tx;
        this.currentStudent = currentStudent;
        this.onUpdated = onUpdated;

        setSize(520, 470);
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(16, 14));
        card.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Handover Verification");
        title.setFont(ThemeManager.FONT_TITLE);
        JLabel sub = new JLabel("Both owner and borrower confirm this code at pickup (" + tx.getPickupLocation() + ")");
        sub.setFont(ThemeManager.FONT_SMALL);
        sub.setForeground(ThemeManager.TEXT_SECONDARY);
        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(sub);

        JPanel center = new JPanel(new BorderLayout(18, 0));
        center.setOpaque(false);

        JComponent qr = IconFactory.createHandoverQrPanel(tx.getId() + ":" + tx.getHandoverCode(), 156);
        JPanel qrWrap = new JPanel(new GridBagLayout());
        qrWrap.setOpaque(false);
        qrWrap.add(qr);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));

        JLabel codeCap = new JLabel("VERIFICATION CODE");
        codeCap.setFont(ThemeManager.FONT_MICRO);
        codeCap.setForeground(ThemeManager.TEXT_SECONDARY);

        JLabel codeLbl = new JLabel(tx.getHandoverCode());
        codeLbl.setFont(new Font("Monospaced", Font.BOLD, 22));
        codeLbl.setForeground(ThemeManager.HIGHLIGHT);

        JLabel datesLbl = new JLabel("<html>Pickup: <b>" + DateUtils.formatDate(tx.getStartDate())
                + "</b><br>Due Date: <b>" + DateUtils.formatDate(tx.getDueDate()) + "</b></html>");
        datesLbl.setFont(ThemeManager.FONT_SMALL);

        UiComponents.StatusBadge ownerBadge = new UiComponents.StatusBadge(
                tx.isOwnerHandoverConfirmed() ? "Owner Confirmed" : "Owner Pending");
        if (!tx.isOwnerHandoverConfirmed()) {
            ownerBadge.setCustomColors(ThemeManager.BG_WARNING_TINT, ThemeManager.WARNING);
        } else {
            ownerBadge.setCustomColors(ThemeManager.BG_SUCCESS_TINT, ThemeManager.SUCCESS);
        }

        UiComponents.StatusBadge borrowerBadge = new UiComponents.StatusBadge(
                tx.isBorrowerHandoverConfirmed() ? "Borrower Confirmed" : "Borrower Pending");
        if (!tx.isBorrowerHandoverConfirmed()) {
            borrowerBadge.setCustomColors(ThemeManager.BG_WARNING_TINT, ThemeManager.WARNING);
        } else {
            borrowerBadge.setCustomColors(ThemeManager.BG_SUCCESS_TINT, ThemeManager.SUCCESS);
        }

        details.add(codeCap);
        details.add(codeLbl);
        details.add(Box.createVerticalStrut(10));
        details.add(datesLbl);
        details.add(Box.createVerticalStrut(12));
        details.add(ownerBadge);
        details.add(Box.createVerticalStrut(6));
        details.add(borrowerBadge);

        center.add(qrWrap, BorderLayout.WEST);
        center.add(details, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(10, 8));
        bottom.setOpaque(false);

        boolean alreadyConfirmedByMe = (currentStudent.getId().equals(tx.getOwnerId()) && tx.isOwnerHandoverConfirmed())
                || (currentStudent.getId().equals(tx.getBorrowerId()) && tx.isBorrowerHandoverConfirmed());

        if (!tx.isAgreementAccepted()) {
            boolean isBorrower = currentStudent.getId().equals(tx.getBorrowerId());
            JLabel waitLbl = new JLabel(isBorrower
                    ? "Accept the Digital Borrowing Agreement before confirming handover."
                    : "Waiting for borrower to accept the Digital Borrowing Agreement.");
            waitLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
            waitLbl.setForeground(ThemeManager.WARNING);
            bottom.add(waitLbl, BorderLayout.CENTER);
            if (isBorrower) {
                UiComponents.StyledButton openAgBtn = new UiComponents.StyledButton("Review Agreement", UiComponents.ButtonVariant.PRIMARY);
                openAgBtn.addActionListener(e -> {
                    context.getAgreementService().getForTransaction(tx.getId()).ifPresent(ag -> {
                        Window w = SwingUtilities.getWindowAncestor(this);
                        new AgreementDialog(w instanceof Frame f ? f : null, context, ag, currentStudent, () -> {
                            if (onUpdated != null) onUpdated.run();
                            dispose();
                        }).setVisible(true);
                    });
                });
                bottom.add(openAgBtn, BorderLayout.EAST);
            } else {
                UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.SECONDARY);
                closeBtn.addActionListener(e -> dispose());
                bottom.add(closeBtn, BorderLayout.EAST);
            }
        } else if (alreadyConfirmedByMe) {
            JLabel waitLbl = new JLabel("You have already confirmed handover. Waiting for the other party.");
            waitLbl.setFont(ThemeManager.FONT_BODY_BOLD);
            waitLbl.setForeground(ThemeManager.SUCCESS);
            UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.SECONDARY);
            closeBtn.addActionListener(e -> dispose());
            bottom.add(waitLbl, BorderLayout.CENTER);
            bottom.add(closeBtn, BorderLayout.EAST);
        } else {
            codeField = UiComponents.createTextField("Enter verification code (e.g. " + tx.getHandoverCode() + ")");
            UiComponents.StyledButton confirmBtn = new UiComponents.StyledButton("Confirm Handover", UiComponents.ButtonVariant.PRIMARY);
            confirmBtn.addActionListener(e -> handleConfirm());
            bottom.add(codeField, BorderLayout.CENTER);
            bottom.add(confirmBtn, BorderLayout.EAST);
        }

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void handleConfirm() {
        try {
            boolean ok = context.getBorrowController().verifyHandover(
                    tx.getId(), currentStudent.getId(), codeField.getText());
            if (!ok) {
                UiComponents.showError(this, "Verification code did not match. Please check the code on the handover card.");
                return;
            }
            String message = tx.isHandoverComplete()
                    ? "Both parties verified! Item status is now Borrowed."
                    : "Your handover confirmation is recorded. Waiting for the other party to confirm.";
            UiComponents.showSuccess(this, message);
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
