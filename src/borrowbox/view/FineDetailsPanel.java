package borrowbox.view;

import borrowbox.model.Enums;
import borrowbox.model.Fine;
import borrowbox.model.FinePayment;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Detailed breakdown and simulated payment confirmation dialog for a specific fine.
 */
public class FineDetailsPanel extends JDialog {
    private final DataContext context;
    private final Fine fine;
    private final Student currentStudent;
    private final Runnable onUpdated;

    public FineDetailsPanel(Frame owner, DataContext context, Fine fine,
                            Student currentStudent, Runnable onUpdated) {
        super(owner, "Fine Details — " + fine.getFineId(), true);
        this.context = context;
        this.fine = fine;
        this.currentStudent = currentStudent;
        this.onUpdated = onUpdated;

        setSize(620, 520);
        setMinimumSize(new Dimension(560, 460));
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(10, 4));
        top.setOpaque(false);
        JLabel title = new JLabel(fine.getFineId() + " — " + fine.getCategory().getLabel());
        title.setFont(ThemeManager.FONT_TITLE);
        UiComponents.StatusBadge badge = new UiComponents.StatusBadge(fine.getStatus().getLabel());
        top.add(title, BorderLayout.WEST);
        top.add(badge, BorderLayout.EAST);

        JPanel detailsGrid = new JPanel(new GridLayout(4, 2, 12, 8));
        detailsGrid.setOpaque(false);
        detailsGrid.add(cell("Item", fine.getItemName()));
        detailsGrid.add(cell("Transaction ID", fine.getTransactionId()));
        detailsGrid.add(cell("Borrower", fine.getBorrowerName()));
        detailsGrid.add(cell("Lender", fine.getLenderName()));
        detailsGrid.add(cell("Amount Due", String.format("₹%.2f", fine.getAmount())));
        detailsGrid.add(cell("Issued / Deadline", DateUtils.formatDate(fine.getIssuedDate())
                + " → " + DateUtils.formatDate(fine.getPaymentDeadline())));
        detailsGrid.add(cell("Related Case / Report",
                (!fine.getRelatedCaseId().isBlank() ? fine.getRelatedCaseId() : "")
                        + (!fine.getRelatedReportId().isBlank() ? " " + fine.getRelatedReportId() : "-")));
        detailsGrid.add(cell("Admin Note", fine.getAdminNote().isBlank() ? "-" : fine.getAdminNote()));

        JTextArea breakdownArea = UiComponents.createTextArea(5);
        breakdownArea.setEditable(false);
        breakdownArea.setText("Calculation Breakdown:\n" + fine.getCalculationBreakdown()
                + "\n\nSimulated Payment Policy:\n"
                + "BorrowBox uses an internal simulated payment ledger (no real payment gateway). "
                + "Submitting a simulated payment generates a reference number and places the fine in "
                + "'Payment Pending' until verified by an administrator.");

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(detailsGrid, BorderLayout.NORTH);
        center.add(UiComponents.wrapCardScroll(breakdownArea), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        List<FinePayment> payments = context.getPaymentRepository().findByFineId(fine.getFineId());
        if (!payments.isEmpty()) {
            UiComponents.StyledButton receiptBtn = new UiComponents.StyledButton("View Payment Receipt", UiComponents.ButtonVariant.SECONDARY);
            receiptBtn.addActionListener(e -> {
                FinePayment latest = payments.get(0);
                JTextArea rArea = UiComponents.createTextArea(16);
                rArea.setEditable(false);
                rArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
                rArea.setText(context.getPaymentSimulationService().formatReceipt(latest, fine));
                JScrollPane sp = UiComponents.wrapCardScroll(rArea);
                sp.setPreferredSize(new Dimension(520, 340));
                JOptionPane.showMessageDialog(this, sp, "Simulated Payment Receipt", JOptionPane.PLAIN_MESSAGE);
            });
            actions.add(receiptBtn);
        }

        boolean canPay = currentStudent != null
                && currentStudent.getId().equals(fine.getBorrowerId())
                && (fine.getStatus() == Enums.FineStatus.PENDING
                    || fine.getStatus() == Enums.FineStatus.DISPUTED
                    || fine.getStatus() == Enums.FineStatus.AWAITING_OWNER_CONFIRMATION);

        if (canPay) {
            UiComponents.StyledButton payBtn = new UiComponents.StyledButton("Pay Fine (Simulated)", UiComponents.ButtonVariant.PRIMARY);
            payBtn.addActionListener(e -> handleSimulatedPayment());
            actions.add(payBtn);
        }

        UiComponents.StyledButton closeBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.GHOST);
        closeBtn.addActionListener(e -> dispose());
        actions.add(closeBtn);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel cell(String label, String val) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(true);
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                new EmptyBorder(6, 9, 6, 9)
        ));
        JLabel l = new JLabel(label.toUpperCase());
        l.setFont(ThemeManager.FONT_MICRO);
        l.setForeground(ThemeManager.TEXT_SECONDARY);
        JLabel v = new JLabel(val);
        v.setFont(ThemeManager.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private void handleSimulatedPayment() {
        JComboBox<String> methodCombo = UiComponents.createComboBox(new String[]{
                "Simulated Campus Ledger", "Simulated Student UPI Ref", "Simulated Campus Cash Desk"
        });
        JTextField noteField = UiComponents.createTextField("Optional reference note");
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Fine Amount:"));
        form.add(new JLabel(String.format("₹%.2f (Simulated — not a real monetary charge)", fine.getAmount())));
        form.add(new JLabel("Simulation Method:"));
        form.add(methodCombo);
        form.add(new JLabel("Payment Note:"));
        form.add(noteField);

        int res = JOptionPane.showConfirmDialog(this, form, "Confirm Simulated Fine Payment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        try {
            FinePayment payment = context.getPaymentSimulationService().submitSimulatedPayment(
                    fine.getFineId(), currentStudent.getId(),
                    (String) methodCombo.getSelectedItem(), noteField.getText());
            UiComponents.showSuccess(this,
                    "Simulated payment recorded!\n"
                            + "Reference: " + payment.getReferenceNumber()
                            + "\nTime: " + DateUtils.formatDateTime(payment.getPaidAt())
                            + "\nStatus: Pending Admin Verification (not marked Paid yet).");
            if (onUpdated != null) onUpdated.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
