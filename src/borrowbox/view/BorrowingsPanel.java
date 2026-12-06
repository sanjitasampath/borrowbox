package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Displays the student's active borrowings, handover verification codes, return requests, and damage reporting.
 */
public class BorrowingsPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JLabel limitLabel;
    private JPanel tableHost;
    private DefaultTableModel model;
    private JTable table;
    private List<BorrowTransaction> activeList;

    public BorrowingsPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        limitLabel = new JLabel("");
        limitLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        limitLabel.setForeground(ThemeManager.TEXT_SECONDARY);

        add(UiComponents.createPageHeader(
                "My Borrowings",
                "Track reserved pickups, active borrowed items, handover verification, and deadlines",
                limitLabel), BorderLayout.NORTH);

        tableHost = new JPanel(new BorderLayout());
        tableHost.setOpaque(false);

        model = new DefaultTableModel(
                new String[]{"Txn ID", "Item", "Owner", "Pickup", "Due Date", "Time Left", "Handover Code", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        add(tableHost, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);

        UiComponents.StyledButton agBtn = new UiComponents.StyledButton("View / Accept Agreement", UiComponents.ButtonVariant.SECONDARY);
        agBtn.addActionListener(e -> handleOpenAgreement());

        UiComponents.StyledButton handoverBtn = new UiComponents.StyledButton("Verify Handover (QR/Code)", UiComponents.ButtonVariant.PRIMARY);
        handoverBtn.addActionListener(e -> handleVerifyHandover());

        UiComponents.StyledButton reqReturnBtn = new UiComponents.StyledButton("Request Return Confirmation", UiComponents.ButtonVariant.SECONDARY);
        reqReturnBtn.addActionListener(e -> handleRequestReturn());

        UiComponents.StyledButton damageBtn = new UiComponents.StyledButton("Report Damage", UiComponents.ButtonVariant.GHOST);
        damageBtn.addActionListener(e -> handleReportDamage());

        UiComponents.StyledButton lostBtn = new UiComponents.StyledButton("Report Lost Item", UiComponents.ButtonVariant.DANGER);
        lostBtn.addActionListener(e -> handleReportLostItem());

        actions.add(agBtn);
        actions.add(handoverBtn);
        actions.add(reqReturnBtn);
        actions.add(damageBtn);
        actions.add(lostBtn);

        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        activeList = context.getBorrowController().getActiveBorrowingsForBorrower(student.getId());
        limitLabel.setText("Active Limit: " + activeList.size() + " / "
                + context.getBorrowController().getMaxSimultaneousBorrowings() + " simultaneous items");

        tableHost.removeAll();
        if (activeList.isEmpty()) {
            tableHost.add(UiComponents.createEmptyState(
                    IconFactory.IconType.BORROWINGS,
                    "No active borrowings",
                    "Items you reserve or currently borrow will appear here with handover codes and return timers."
            ), BorderLayout.CENTER);
        } else {
            model.setRowCount(0);
            for (BorrowTransaction tx : activeList) {
                model.addRow(new Object[]{
                        tx.getId(),
                        tx.getItemName(),
                        tx.getOwnerName(),
                        tx.getPickupLocation(),
                        DateUtils.formatDate(tx.getDueDate()),
                        DateUtils.formatRelativeDue(tx.getDueDate()),
                        tx.isHandoverComplete() ? "Verified (" + tx.getHandoverCode() + ")" : tx.getHandoverCode(),
                        tx.getStatus().getLabel()
                });
            }
            UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout());
            card.setBorder(new EmptyBorder(10, 10, 10, 10));
            card.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
            tableHost.add(card, BorderLayout.CENTER);
        }
        tableHost.revalidate();
        tableHost.repaint();
    }

    private BorrowTransaction getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || activeList == null || row >= activeList.size()) {
            UiComponents.showError(this, "Select a borrowing transaction first.");
            return null;
        }
        return activeList.get(row);
    }

    private void handleOpenAgreement() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        context.getAgreementService().getForTransaction(tx.getId()).ifPresentOrElse(ag -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            new AgreementDialog(w instanceof Frame f ? f : null, context, ag,
                    context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
        }, () -> UiComponents.showError(this, "No borrowing agreement record found for this transaction."));
    }

    private void handleVerifyHandover() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        if (tx.getStatus() != Enums.BorrowStatus.ACCEPTED) {
            UiComponents.showSuccess(this, "Handover is already completed for this item.");
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this);
        new HandoverDialog(w instanceof Frame f ? f : null, context, tx,
                context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
    }

    private void handleRequestReturn() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        if (tx.getStatus() != Enums.BorrowStatus.BORROWED && tx.getStatus() != Enums.BorrowStatus.OVERDUE) {
            UiComponents.showError(this, "Return can only be requested when status is Borrowed or Overdue.");
            return;
        }
        String note = JOptionPane.showInputDialog(this, "Optional return handover note (location/time):",
                "Returning at library counter today");
        if (note == null) return;
        boolean ok = context.getBorrowController().requestReturn(
                tx.getId(), context.getAuthController().getCurrentStudent().getId(), note);
        if (ok) {
            UiComponents.showSuccess(this, "Return confirmation requested! The owner has been notified.");
            refreshData();
        }
    }

    private void handleReportDamage() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        String desc = JOptionPane.showInputDialog(this, "Describe any accidental damage for " + tx.getItemName() + ":");
        if (desc == null) return;
        try {
            context.getCommunityController().submitDamageReport(
                    tx, context.getAuthController().getCurrentStudent(), desc);
            UiComponents.showSuccess(this, "Damage report logged and visible to administration.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleReportLostItem() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        JTextArea descArea = UiComponents.createTextArea(3);
        JTextField dateField = UiComponents.createTextField("YYYY-MM-DD");
        dateField.setText(DateUtils.toStorageDate(java.time.LocalDate.now()));

        JPanel form = new JPanel(new BorderLayout(0, 8));
        JPanel top = new JPanel(new GridLayout(1, 2, 8, 0));
        top.add(new JLabel("Date Lost (YYYY-MM-DD):"));
        top.add(dateField);
        form.add(top, BorderLayout.NORTH);
        form.add(UiComponents.wrapCardScroll(descArea), BorderLayout.CENTER);
        form.setPreferredSize(new Dimension(420, 170));

        int res = JOptionPane.showConfirmDialog(this, form,
                "Report Lost Item — " + tx.getItemName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        java.time.LocalDate incDate = DateUtils.parseDate(dateField.getText());
        if (incDate == null) {
            UiComponents.showError(this, "Invalid date format. Use YYYY-MM-DD.");
            return;
        }
        try {
            borrowbox.model.LostItemReport report = context.getFineManagementService().reportLostItem(
                    tx.getId(), context.getAuthController().getCurrentStudent().getId(),
                    descArea.getText(), incDate);
            UiComponents.showSuccess(this,
                    "Lost item report submitted (" + report.getReportId() + ").\n"
                            + "Original lender (" + tx.getOwnerName() + ") has been notified.\n"
                            + "Assessment: " + report.getCalculationBreakdown());
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
