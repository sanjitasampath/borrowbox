package borrowbox.view;

import borrowbox.model.BorrowingAgreement;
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
 * Displays digital borrowing agreements for either a Student (their agreements) or Admin (all campus records).
 */
public class BorrowingAgreementPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;
    private final boolean adminMode;

    private JPanel tableHost;
    private DefaultTableModel model;
    private JTable table;
    private List<BorrowingAgreement> shownAgreements;

    public BorrowingAgreementPanel(DataContext context, boolean adminMode) {
        this.context = context;
        this.adminMode = adminMode;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                adminMode ? "Agreement Records" : "Borrowing Agreements",
                adminMode
                        ? "Immutable digital borrowing agreement snapshots across all campus transactions"
                        : "Review, accept, or inspect immutable borrowing agreements before handover",
                null), BorderLayout.NORTH);

        tableHost = new JPanel(new BorderLayout());
        tableHost.setOpaque(false);

        model = new DefaultTableModel(
                new String[]{"Agreement ID", "Txn ID", "Item", "Borrower", "Lender", "Return Due", "Lost Cap", "Accepted At", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(8).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton openBtn = new UiComponents.StyledButton(
                adminMode ? "View Agreement Snapshot" : "Open / Review Agreement", UiComponents.ButtonVariant.PRIMARY);
        openBtn.addActionListener(e -> handleOpenSelected());
        actions.add(openBtn);

        add(tableHost, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        if (adminMode) {
            shownAgreements = context.getAgreementService().getAllAgreements();
        } else {
            Student s = context.getAuthController().getCurrentStudent();
            if (s == null) return;
            shownAgreements = context.getAgreementService().getForStudent(s.getId());
        }

        tableHost.removeAll();
        if (shownAgreements.isEmpty()) {
            tableHost.add(UiComponents.createEmptyState(
                    IconFactory.IconType.SHIELD,
                    "No borrowing agreements yet",
                    "Digital agreements are automatically generated when a borrowing request is approved."
            ), BorderLayout.CENTER);
        } else {
            model.setRowCount(0);
            for (BorrowingAgreement ag : shownAgreements) {
                model.addRow(new Object[]{
                        ag.getAgreementId(),
                        ag.getTransactionId(),
                        ag.getItemName(),
                        ag.getBorrowerName() + " (" + ag.getBorrowerUsn() + ")",
                        ag.getLenderName() + " (" + ag.getLenderUsn() + ")",
                        DateUtils.formatDate(ag.getExpectedReturnDate()),
                        String.format("₹%.2f", ag.getProposedLostCompensation()),
                        ag.getAcceptedAt() == null ? "-" : DateUtils.formatDateTime(ag.getAcceptedAt()),
                        ag.getStatus().getLabel()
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

    private void handleOpenSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || shownAgreements == null || row >= shownAgreements.size()) {
            UiComponents.showError(this, "Please select an agreement row first.");
            return;
        }
        BorrowingAgreement ag = shownAgreements.get(row);
        Window w = SwingUtilities.getWindowAncestor(this);
        new AgreementDialog(
                w instanceof Frame f ? f : null,
                context,
                ag,
                adminMode ? null : context.getAuthController().getCurrentStudent(),
                this::refreshData
        ).setVisible(true);
    }
}
