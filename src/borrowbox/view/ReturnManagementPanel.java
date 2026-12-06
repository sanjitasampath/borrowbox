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
 * Smart Return Management workspace for due-date tracking, borrower return requests, and owner return confirmations.
 */
public class ReturnManagementPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private DefaultTableModel borrowerModel;
    private JTable borrowerTable;
    private List<BorrowTransaction> borrowerDueList;

    private DefaultTableModel ownerModel;
    private JTable ownerTable;
    private List<BorrowTransaction> ownerLendList;

    public ReturnManagementPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                "Smart Return Management",
                "Monitor due dates, overdue alerts, borrower return requests, and owner return confirmations",
                null), BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(2, 1, 0, 16));
        split.setOpaque(false);

        // Top Card: Items I Need to Return
        UiComponents.RoundedCard borrowCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        borrowCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel bTitle = new JLabel("Items I Need to Return");
        bTitle.setFont(ThemeManager.FONT_SUBTITLE);

        borrowerModel = new DefaultTableModel(
                new String[]{"Txn ID", "Item", "Owner", "Due Date", "Remaining / Overdue", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        borrowerTable = new JTable(borrowerModel);
        UiComponents.styleTable(borrowerTable);
        borrowerTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel bActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bActions.setOpaque(false);
        UiComponents.StyledButton reqBtn = new UiComponents.StyledButton("Request Return Confirmation", UiComponents.ButtonVariant.PRIMARY);
        reqBtn.addActionListener(e -> handleBorrowerRequestReturn());
        bActions.add(reqBtn);

        borrowCard.add(bTitle, BorderLayout.NORTH);
        borrowCard.add(UiComponents.wrapCardScroll(borrowerTable), BorderLayout.CENTER);
        borrowCard.add(bActions, BorderLayout.SOUTH);

        // Bottom Card: Items I Lent (Confirm Returns)
        UiComponents.RoundedCard ownerCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        ownerCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel oTitle = new JLabel("Items I Lent — Pending Return Confirmation");
        oTitle.setFont(ThemeManager.FONT_SUBTITLE);

        ownerModel = new DefaultTableModel(
                new String[]{"Txn ID", "Item", "Borrower", "Due Date", "Remaining / Overdue", "Return Note", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        ownerTable = new JTable(ownerModel);
        UiComponents.styleTable(ownerTable);
        ownerTable.getColumnModel().getColumn(6).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel oActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        oActions.setOpaque(false);
        UiComponents.StyledButton confirmBtn = new UiComponents.StyledButton("Confirm Item Returned", UiComponents.ButtonVariant.PRIMARY);
        confirmBtn.addActionListener(e -> handleOwnerConfirmReturn());
        UiComponents.StyledButton extendBtn = new UiComponents.StyledButton("Extend Due Date (No Late Fee)", UiComponents.ButtonVariant.SECONDARY);
        extendBtn.addActionListener(e -> handleExtendDueDate());
        UiComponents.StyledButton dmgBtn = new UiComponents.StyledButton("Report Return Damage", UiComponents.ButtonVariant.DANGER);
        dmgBtn.addActionListener(e -> handleOwnerReportDamage());
        UiComponents.StyledButton caseBtn = new UiComponents.StyledButton("File a Case", UiComponents.ButtonVariant.GHOST);
        caseBtn.addActionListener(e -> handleOwnerFileCase());
        oActions.add(confirmBtn);
        oActions.add(extendBtn);
        oActions.add(dmgBtn);
        oActions.add(caseBtn);

        ownerCard.add(oTitle, BorderLayout.NORTH);
        ownerCard.add(UiComponents.wrapCardScroll(ownerTable), BorderLayout.CENTER);
        ownerCard.add(oActions, BorderLayout.SOUTH);

        split.add(borrowCard);
        split.add(ownerCard);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        borrowerDueList = context.getBorrowController().getActiveBorrowingsForBorrower(student.getId()).stream()
                .filter(tx -> tx.getStatus() != Enums.BorrowStatus.ACCEPTED)
                .collect(Collectors.toList());
        borrowerModel.setRowCount(0);
        for (BorrowTransaction tx : borrowerDueList) {
            borrowerModel.addRow(new Object[]{
                    tx.getId(), tx.getItemName(), tx.getOwnerName(),
                    DateUtils.formatDate(tx.getDueDate()),
                    DateUtils.formatRelativeDue(tx.getDueDate()),
                    tx.getStatus().getLabel()
            });
        }

        ownerLendList = context.getBorrowController().getLendingTransactionsForOwner(student.getId()).stream()
                .filter(tx -> tx.getStatus() == Enums.BorrowStatus.BORROWED
                        || tx.getStatus() == Enums.BorrowStatus.RETURN_REQUESTED
                        || tx.getStatus() == Enums.BorrowStatus.OVERDUE)
                .collect(Collectors.toList());
        ownerModel.setRowCount(0);
        for (BorrowTransaction tx : ownerLendList) {
            ownerModel.addRow(new Object[]{
                    tx.getId(), tx.getItemName(), tx.getBorrowerName(),
                    DateUtils.formatDate(tx.getDueDate()),
                    DateUtils.formatRelativeDue(tx.getDueDate()),
                    tx.getReturnNotes(),
                    tx.getStatus().getLabel()
            });
        }
    }

    private void handleBorrowerRequestReturn() {
        int row = borrowerTable.getSelectedRow();
        if (row < 0 || row >= borrowerDueList.size()) {
            UiComponents.showError(this, "Select an item you need to return.");
            return;
        }
        BorrowTransaction tx = borrowerDueList.get(row);
        if (tx.getStatus() == Enums.BorrowStatus.RETURN_REQUESTED) {
            UiComponents.showSuccess(this, "Return confirmation is already pending owner verification.");
            return;
        }
        String note = JOptionPane.showInputDialog(this, "Add return note for " + tx.getOwnerName() + ":",
                "Returned in person");
        if (note == null) return;
        context.getBorrowController().requestReturn(
                tx.getId(), context.getAuthController().getCurrentStudent().getId(), note);
        UiComponents.showSuccess(this, "Return request sent to " + tx.getOwnerName() + ".");
        refreshData();
    }

    private void handleOwnerConfirmReturn() {
        int row = ownerTable.getSelectedRow();
        if (row < 0 || row >= ownerLendList.size()) {
            UiComponents.showError(this, "Select a lent item to confirm return.");
            return;
        }
        BorrowTransaction tx = ownerLendList.get(row);
        String note = JOptionPane.showInputDialog(this, "Confirm condition / return note:",
                "Received back in good condition");
        if (note == null) return;
        boolean ok = context.getBorrowController().confirmReturn(
                tx.getId(), context.getAuthController().getCurrentStudent().getId(), note);
        if (ok) {
            UiComponents.showSuccess(this,
                    "Return confirmed for \"" + tx.getItemName() + "\"!\n"
                            + "Item availability restored and borrower trust score updated.");
            refreshData();
        }
    }

    private void handleExtendDueDate() {
        int row = ownerTable.getSelectedRow();
        if (row < 0 || row >= ownerLendList.size()) {
            UiComponents.showError(this, "Select a lent item to extend its due date.");
            return;
        }
        BorrowTransaction tx = ownerLendList.get(row);
        String current = tx.getDueDate() != null ? DateUtils.toStorageDate(tx.getDueDate()) : DateUtils.toStorageDate(java.time.LocalDate.now());
        String suggested = DateUtils.toStorageDate((tx.getDueDate() != null ? tx.getDueDate() : java.time.LocalDate.now()).plusDays(3));
        String input = JOptionPane.showInputDialog(this,
                "Current Due Date: " + current + "\nEnter agreed new return date (YYYY-MM-DD):", suggested);
        if (input == null || input.isBlank()) return;
        java.time.LocalDate newDue = DateUtils.parseDate(input);
        if (newDue == null) {
            UiComponents.showError(this, "Invalid date format. Use YYYY-MM-DD.");
            return;
        }
        try {
            context.getReturnManagementService().grantDueExtension(
                    tx.getId(), context.getAuthController().getCurrentStudent().getId(), newDue);
            UiComponents.showSuccess(this, "Due date extended to " + newDue + ". Late fees waived within the extended deadline.");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleOwnerFileCase() {
        int row = ownerTable.getSelectedRow();
        if (row < 0 || row >= ownerLendList.size()) {
            UiComponents.showError(this, "Select a lent item transaction first.");
            return;
        }
        BorrowTransaction tx = ownerLendList.get(row);
        FileCasePanel.showDialog(this, context, tx,
                context.getAuthController().getCurrentStudent(),
                Enums.CaseComplaintType.COMPENSATION_DISPUTE, 250.0, "", this::refreshData);
    }

    private void handleOwnerReportDamage() {
        int row = ownerTable.getSelectedRow();
        if (row < 0 || row >= ownerLendList.size()) {
            UiComponents.showError(this, "Select a lent item first.");
            return;
        }
        BorrowTransaction tx = ownerLendList.get(row);
        DamageReportPanel.showFileDamageDialog(
                this, context, tx, context.getAuthController().getCurrentStudent(), this::refreshData);
    }
}
