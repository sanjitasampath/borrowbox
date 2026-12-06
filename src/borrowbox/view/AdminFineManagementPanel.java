package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Admin Fine & Compensation Management console: verify simulated payments, manage fines,
 * and configure category minimum fines, daily/max late fees, and case response days.
 */
public class AdminFineManagementPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private DefaultTableModel paymentsModel;
    private JTable paymentsTable;
    private List<FinePayment> shownPayments;

    private DefaultTableModel finesModel;
    private JTable finesTable;
    private List<Fine> shownFines;

    private final Map<Enums.ItemCategory, JTextField> catMinFields = new EnumMap<>(Enums.ItemCategory.class);
    private JTextField dailyFeeField;
    private JTextField maxFeeField;
    private JSpinner responseDaysSpinner;

    public AdminFineManagementPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                "Fine & Compensation Management",
                "Verify simulated fine payments, audit issued fines, and configure compensation & late-fee policies",
                null), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.FONT_BODY_BOLD);

        // Tab 1: Simulated Payments Queue
        UiComponents.RoundedCard payCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        payCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        paymentsModel = new DefaultTableModel(
                new String[]{"Payment ID", "Fine ID", "Payer", "Ref Number", "Amount", "Method", "Submitted At", "Verification"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        paymentsTable = new JTable(paymentsModel);
        UiComponents.styleTable(paymentsTable);
        paymentsTable.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel payBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        payBtns.setOpaque(false);
        UiComponents.StyledButton verifyBtn = new UiComponents.StyledButton("Verify Payment (Mark Fine Paid)", UiComponents.ButtonVariant.PRIMARY);
        verifyBtn.addActionListener(e -> handleVerifyPayment(true));
        UiComponents.StyledButton rejectPayBtn = new UiComponents.StyledButton("Reject Payment", UiComponents.ButtonVariant.DANGER);
        rejectPayBtn.addActionListener(e -> handleVerifyPayment(false));
        payBtns.add(verifyBtn);
        payBtns.add(rejectPayBtn);

        payCard.add(UiComponents.wrapCardScroll(paymentsTable), BorderLayout.CENTER);
        payCard.add(payBtns, BorderLayout.SOUTH);

        // Tab 2: All Fines
        UiComponents.RoundedCard fineCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        fineCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        finesModel = new DefaultTableModel(
                new String[]{"Fine ID", "Txn ID", "Item", "Borrower", "Category", "Amount", "Issued", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        finesTable = new JTable(finesModel);
        UiComponents.styleTable(finesTable);
        finesTable.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel fineBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        fineBtns.setOpaque(false);
        UiComponents.StyledButton updateFineBtn = new UiComponents.StyledButton("Update Fine Status / Amount", UiComponents.ButtonVariant.SECONDARY);
        updateFineBtn.addActionListener(e -> handleAdminUpdateFine());
        fineBtns.add(updateFineBtn);

        fineCard.add(UiComponents.wrapCardScroll(finesTable), BorderLayout.CENTER);
        fineCard.add(fineBtns, BorderLayout.SOUTH);

        // Tab 3: Policy Configuration
        UiComponents.RoundedCard policyCard = new UiComponents.RoundedCard(new BorderLayout(0, 14));
        policyCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel grid = new JPanel(new GridLayout(0, 4, 12, 10));
        grid.setOpaque(false);
        for (Enums.ItemCategory cat : Enums.ItemCategory.values()) {
            JTextField tf = UiComponents.createTextField("₹");
            catMinFields.put(cat, tf);
            grid.add(new JLabel(cat.getLabel() + " Min (₹):"));
            grid.add(tf);
        }

        dailyFeeField = UiComponents.createTextField("₹/day");
        maxFeeField = UiComponents.createTextField("₹ cap");
        responseDaysSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 14, 1));
        UiComponents.styleInputField(responseDaysSpinner);

        grid.add(new JLabel("Daily Late Fee (₹):"));
        grid.add(dailyFeeField);
        grid.add(new JLabel("Max Late Fee Cap (₹):"));
        grid.add(maxFeeField);
        grid.add(new JLabel("Case Response Window (days):"));
        grid.add(responseDaysSpinner);

        JPanel policyFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        policyFooter.setOpaque(false);
        UiComponents.StyledButton savePolicyBtn = new UiComponents.StyledButton("Save Policy Configuration", UiComponents.ButtonVariant.PRIMARY);
        savePolicyBtn.addActionListener(e -> handleSavePolicy());
        policyFooter.add(savePolicyBtn);

        JLabel policyNote = new JLabel("Note: Changes apply to future agreements & calculations; accepted agreements preserve their immutable snapshot.");
        policyNote.setFont(ThemeManager.FONT_SMALL);
        policyNote.setForeground(ThemeManager.TEXT_SECONDARY);

        policyCard.add(policyNote, BorderLayout.NORTH);
        policyCard.add(UiComponents.wrapScroll(grid), BorderLayout.CENTER);
        policyCard.add(policyFooter, BorderLayout.SOUTH);

        tabs.addTab("Payment Verifications", payCard);
        tabs.addTab("All Issued Fines", fineCard);
        tabs.addTab("Compensation & Late-Fee Policy", policyCard);

        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        shownPayments = context.getPaymentSimulationService().getAllPayments();
        paymentsModel.setRowCount(0);
        for (FinePayment p : shownPayments) {
            paymentsModel.addRow(new Object[]{
                    p.getPaymentId(), p.getFineId(), p.getPayerName(), p.getReferenceNumber(),
                    String.format("₹%.2f", p.getAmount()), p.getPaymentMethod(),
                    DateUtils.formatDateTime(p.getPaidAt()), p.getVerificationStatus().getLabel()
            });
        }

        shownFines = context.getFineManagementService().getAllFines();
        finesModel.setRowCount(0);
        for (Fine f : shownFines) {
            finesModel.addRow(new Object[]{
                    f.getFineId(), f.getTransactionId(), f.getItemName(), f.getBorrowerName(),
                    f.getCategory().getLabel(), String.format("₹%.2f", f.getAmount()),
                    DateUtils.formatDate(f.getIssuedDate()), f.getStatus().getLabel()
            });
        }

        for (Enums.ItemCategory cat : Enums.ItemCategory.values()) {
            JTextField tf = catMinFields.get(cat);
            if (tf != null) {
                tf.setText(String.format("%.0f", context.getCompensationService().getCategoryMinimum(cat)));
            }
        }
        dailyFeeField.setText(String.format("%.0f", context.getCompensationService().getDailyLateFee()));
        maxFeeField.setText(String.format("%.0f", context.getCompensationService().getMaxLateFee()));
        responseDaysSpinner.setValue(context.getFineRepository().getCaseResponseDays());
    }

    private void handleVerifyPayment(boolean approve) {
        int row = paymentsTable.getSelectedRow();
        if (row < 0 || shownPayments == null || row >= shownPayments.size()) {
            UiComponents.showError(this, "Select a simulated payment row first.");
            return;
        }
        FinePayment p = shownPayments.get(row);
        if (p.getVerificationStatus() != Enums.PaymentVerificationStatus.PENDING_VERIFICATION) {
            UiComponents.showError(this, "This payment has already been verified or rejected.");
            return;
        }
        String note = JOptionPane.showInputDialog(this,
                (approve ? "Verification note for " : "Rejection reason for ") + p.getReferenceNumber() + ":",
                approve ? "Verified against campus simulated ledger" : "Reference mismatch");
        if (note == null) return;
        try {
            Admin admin = context.getAuthController().getCurrentAdmin();
            context.getPaymentSimulationService().verifyPayment(p.getPaymentId(), admin.getId(), approve, note);
            UiComponents.showSuccess(this, approve ? "Payment verified and fine marked Paid." : "Payment rejected.");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleAdminUpdateFine() {
        int row = finesTable.getSelectedRow();
        if (row < 0 || shownFines == null || row >= shownFines.size()) {
            UiComponents.showError(this, "Select a fine row first.");
            return;
        }
        Fine f = shownFines.get(row);
        JComboBox<Enums.FineStatus> statusBox = UiComponents.createComboBox(Enums.FineStatus.values());
        statusBox.setSelectedItem(f.getStatus());
        JTextField amtField = UiComponents.createTextField("");
        amtField.setText(String.format("%.2f", f.getAmount()));
        JTextField noteField = UiComponents.createTextField("Admin note");
        noteField.setText(f.getAdminNote());

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Fine Status:"));
        form.add(statusBox);
        form.add(new JLabel("Amount (₹):"));
        form.add(amtField);
        form.add(new JLabel("Admin Note:"));
        form.add(noteField);

        if (JOptionPane.showConfirmDialog(this, form, "Update Fine " + f.getFineId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double amt = Double.parseDouble(amtField.getText().trim());
            context.getFineManagementService().adminUpdateFine(
                    f.getFineId(), (Enums.FineStatus) statusBox.getSelectedItem(), amt, noteField.getText());
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleSavePolicy() {
        try {
            for (Enums.ItemCategory cat : Enums.ItemCategory.values()) {
                double val = Double.parseDouble(catMinFields.get(cat).getText().trim());
                context.getCompensationService().updateCategoryMinimum(cat, val);
            }
            double daily = Double.parseDouble(dailyFeeField.getText().trim());
            double max = Double.parseDouble(maxFeeField.getText().trim());
            context.getCompensationService().updateLateFeePolicy(daily, max);
            context.getFineRepository().setCaseResponseDays((Integer) responseDaysSpinner.getValue());
            UiComponents.showSuccess(this, "Compensation minimums, late-fee policy, and response window saved.");
        } catch (NumberFormatException nfe) {
            UiComponents.showError(this, "Please enter valid numbers for all fee fields.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
