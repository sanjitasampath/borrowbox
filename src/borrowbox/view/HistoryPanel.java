package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Displays complete borrowing and lending history and lets students submit transaction-linked reviews.
 */
public class HistoryPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JComboBox<String> roleFilter;
    private DefaultTableModel model;
    private JTable table;
    private List<BorrowTransaction> displayedList;

    public HistoryPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        roleFilter = UiComponents.createComboBox(new String[]{"All Transactions", "Items I Borrowed", "Items I Lent"});
        roleFilter.addActionListener(e -> refreshData());

        add(UiComponents.createPageHeader(
                "Borrowing History",
                "Complete audit trail of your campus borrowings, returns, and peer reviews",
                roleFilter), BorderLayout.NORTH);

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        model = new DefaultTableModel(
                new String[]{"Txn ID", "Role", "Item", "Peer", "Start Date", "Due Date", "Returned On", "Status", "Review"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton agBtn = new UiComponents.StyledButton("View Agreement", UiComponents.ButtonVariant.SECONDARY);
        agBtn.addActionListener(e -> handleViewAgreement());
        UiComponents.StyledButton reviewBtn = new UiComponents.StyledButton("Leave Review (1–5 ★)", UiComponents.ButtonVariant.PRIMARY);
        reviewBtn.addActionListener(e -> handleReview());
        UiComponents.StyledButton dmgBtn = new UiComponents.StyledButton("Report Damage", UiComponents.ButtonVariant.SECONDARY);
        dmgBtn.addActionListener(e -> handleDamage());
        UiComponents.StyledButton caseBtn = new UiComponents.StyledButton("File a Case (Lender)", UiComponents.ButtonVariant.DANGER);
        caseBtn.addActionListener(e -> handleFileCase());
        actions.add(agBtn);
        actions.add(reviewBtn);
        actions.add(dmgBtn);
        actions.add(caseBtn);

        card.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        String filter = (String) roleFilter.getSelectedItem();
        displayedList = context.getBorrowController().getAllHistoryForStudent(student.getId()).stream()
                .filter(tx -> {
                    if ("Items I Borrowed".equals(filter)) return student.getId().equals(tx.getBorrowerId());
                    if ("Items I Lent".equals(filter)) return student.getId().equals(tx.getOwnerId());
                    return true;
                })
                .collect(Collectors.toList());

        model.setRowCount(0);
        for (BorrowTransaction tx : displayedList) {
            boolean isBorrower = student.getId().equals(tx.getBorrowerId());
            boolean reviewed = context.getCommunityController().hasUserReviewedTransaction(tx.getId(), student.getId());
            String reviewCol = tx.getStatus() != Enums.BorrowStatus.RETURNED
                    ? "-"
                    : (reviewed ? "Submitted" : "Pending");
            model.addRow(new Object[]{
                    tx.getId(),
                    isBorrower ? "Borrowed" : "Lent",
                    tx.getItemName(),
                    isBorrower ? tx.getOwnerName() : tx.getBorrowerName(),
                    DateUtils.formatDate(tx.getStartDate()),
                    DateUtils.formatDate(tx.getDueDate()),
                    DateUtils.formatDate(tx.getActualReturnDate()),
                    tx.getStatus().getLabel(),
                    reviewCol
            });
        }
    }

    private BorrowTransaction getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || displayedList == null || row >= displayedList.size()) {
            UiComponents.showError(this, "Select a transaction from the history table first.");
            return null;
        }
        return displayedList.get(row);
    }

    private void handleViewAgreement() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        context.getAgreementService().getForTransaction(tx.getId()).ifPresentOrElse(ag -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            new AgreementDialog(w instanceof Frame f ? f : null, context, ag,
                    context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
        }, () -> UiComponents.showError(this, "No agreement record was stored for this transaction."));
    }

    private void handleReview() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        Student student = context.getAuthController().getCurrentStudent();
        if (tx.getStatus() != Enums.BorrowStatus.RETURNED) {
            UiComponents.showError(this, "Only completed (Returned) transactions can be reviewed.");
            return;
        }
        if (context.getCommunityController().hasUserReviewedTransaction(tx.getId(), student.getId())) {
            UiComponents.showError(this, "You have already submitted a review for this transaction.");
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this);
        new ReviewDialog(w instanceof Frame f ? f : null, context, tx, student, this::refreshData).setVisible(true);
    }

    private void handleFileCase() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        Student student = context.getAuthController().getCurrentStudent();
        if (!student.getId().equals(tx.getOwnerId())) {
            UiComponents.showError(this, "Only the original lender can initiate a BorrowBox Case for this transaction.");
            return;
        }
        FileCasePanel.showDialog(this, context, tx, student,
                Enums.CaseComplaintType.DAMAGE_DISPUTE, 250.0, "", this::refreshData);
    }

    private void handleDamage() {
        BorrowTransaction tx = getSelected();
        if (tx == null) return;
        Student student = context.getAuthController().getCurrentStudent();
        if (student.getId().equals(tx.getOwnerId())) {
            DamageReportPanel.showFileDamageDialog(this, context, tx, student, this::refreshData);
            return;
        }
        String desc = JOptionPane.showInputDialog(this, "Describe the damage for \"" + tx.getItemName() + "\":");
        if (desc == null) return;
        try {
            context.getCommunityController().submitDamageReport(tx, student, desc);
            UiComponents.showSuccess(this, "Damage report logged.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
