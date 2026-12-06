package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.CaseComplaint;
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
 * Student workspace for BorrowBox Cases: displays eligibility banner, pending case count,
 * cases filed by/against the student, and allows opening case details or filing a new complaint.
 */
public class BorrowBoxCasesPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JPanel eligibilityBannerHost;
    private JLabel summaryLabel;
    private JPanel tableHost;
    private DefaultTableModel model;
    private JTable table;
    private List<CaseComplaint> myCases;

    public BorrowBoxCasesPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        summaryLabel = new JLabel("");
        summaryLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        summaryLabel.setForeground(ThemeManager.TEXT_SECONDARY);

        add(UiComponents.createPageHeader(
                "BorrowBox Cases",
                "Internal dispute resolution for unresolved lost, damage, or compensation claims",
                summaryLabel), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        eligibilityBannerHost = new JPanel(new BorderLayout());
        eligibilityBannerHost.setOpaque(false);

        tableHost = new JPanel(new BorderLayout());
        tableHost.setOpaque(false);

        model = new DefaultTableModel(
                new String[]{"Case ID", "Role", "Item", "Type", "Claimed", "Decided", "Deadline", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        center.add(eligibilityBannerHost, BorderLayout.NORTH);
        center.add(tableHost, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);

        UiComponents.StyledButton openBtn = new UiComponents.StyledButton("Open Case & Respond / Evidence", UiComponents.ButtonVariant.PRIMARY);
        openBtn.addActionListener(e -> handleOpenCase());

        UiComponents.StyledButton fileBtn = new UiComponents.StyledButton("File a Case (Lender)", UiComponents.ButtonVariant.SECONDARY);
        fileBtn.addActionListener(e -> handleFileNewCase());

        actions.add(openBtn);
        actions.add(fileBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        Enums.BorrowingEligibility elig = context.getBorrowingEligibilityService().recalculateForStudent(student.getId());
        int unresolved = student.getUnresolvedCaseCount();
        summaryLabel.setText("Pending Cases: " + unresolved + "  •  Eligibility: " + elig.getLabel());

        eligibilityBannerHost.removeAll();
        if (elig == Enums.BorrowingEligibility.RESTRICTED) {
            UiComponents.RoundedCard banner = new UiComponents.RoundedCard(12, ThemeManager.BG_ERROR_TINT, ThemeManager.ERROR, false);
            banner.setLayout(new BorderLayout(12, 4));
            banner.setBorder(new EmptyBorder(12, 16, 12, 16));
            JLabel msg = new JLabel("<html><b>Borrowing Privileges Restricted (" + unresolved + " unresolved cases):</b> "
                    + UiComponents.escapeHtml(context.getBorrowingEligibilityService().buildRestrictionExplanation(student).replace("\n", "<br>"))
                    + "</html>");
            msg.setFont(ThemeManager.FONT_SMALL);
            banner.add(msg, BorderLayout.CENTER);
            eligibilityBannerHost.add(banner, BorderLayout.CENTER);
        } else if (elig == Enums.BorrowingEligibility.WARNING || elig == Enums.BorrowingEligibility.FINAL_WARNING) {
            UiComponents.RoundedCard banner = new UiComponents.RoundedCard(12, ThemeManager.BG_WARNING_TINT, ThemeManager.WARNING, false);
            banner.setLayout(new BorderLayout(12, 4));
            banner.setBorder(new EmptyBorder(10, 16, 10, 16));
            JLabel msg = new JLabel("<html><b>" + elig.getLabel() + ":</b> You currently have " + unresolved
                    + " unresolved case(s). Reaching 4 or more unresolved cases will temporarily restrict new borrowing requests.</html>");
            msg.setFont(ThemeManager.FONT_SMALL);
            banner.add(msg, BorderLayout.CENTER);
            eligibilityBannerHost.add(banner, BorderLayout.CENTER);
        }

        myCases = context.getCaseManagementService().getCasesForStudent(student.getId());
        tableHost.removeAll();
        if (myCases.isEmpty()) {
            tableHost.add(UiComponents.createEmptyState(
                    IconFactory.IconType.SHIELD,
                    "No BorrowBox Cases",
                    "You have no filed complaints or disputes against you. Good standing!"
            ), BorderLayout.CENTER);
        } else {
            model.setRowCount(0);
            for (CaseComplaint cc : myCases) {
                boolean isLender = student.getId().equals(cc.getLenderId());
                model.addRow(new Object[]{
                        cc.getCaseId(),
                        isLender ? "Complainant (Lender)" : "Respondent (Borrower)",
                        cc.getItemName(),
                        cc.getComplaintType().getLabel(),
                        String.format("₹%.2f", cc.getClaimedCompensation()),
                        cc.getDeterminedCompensation() > 0 ? String.format("₹%.2f", cc.getDeterminedCompensation()) : "-",
                        DateUtils.formatDate(cc.getResponseDeadline()),
                        cc.getStatus().getLabel()
                });
            }
            UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout());
            card.setBorder(new EmptyBorder(10, 10, 10, 10));
            card.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
            tableHost.add(card, BorderLayout.CENTER);
        }

        eligibilityBannerHost.revalidate();
        eligibilityBannerHost.repaint();
        tableHost.revalidate();
        tableHost.repaint();
    }

    private void handleOpenCase() {
        int row = table.getSelectedRow();
        if (row < 0 || myCases == null || row >= myCases.size()) {
            UiComponents.showError(this, "Select a case row first.");
            return;
        }
        CaseComplaint cc = myCases.get(row);
        Window w = SwingUtilities.getWindowAncestor(this);
        new CaseDetailsPanel(w instanceof Frame f ? f : null, context, cc,
                context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
    }

    private void handleFileNewCase() {
        Student lender = context.getAuthController().getCurrentStudent();
        List<BorrowTransaction> lentTxs = context.getBorrowController().getLendingTransactionsForOwner(lender.getId());
        if (lentTxs.isEmpty()) {
            UiComponents.showError(this, "You have no lending transactions eligible for filing a case.");
            return;
        }
        String[] choices = lentTxs.stream()
                .map(t -> t.getId() + " — " + t.getItemName() + " (Borrower: " + t.getBorrowerName() + ")")
                .toArray(String[]::new);
        Object selected = JOptionPane.showInputDialog(this,
                "Select the lending transaction to file a BorrowBox Case for:",
                "File a BorrowBox Case", JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
        if (selected == null) return;
        String chosenId = selected.toString().split(" — ")[0].trim();
        BorrowTransaction tx = lentTxs.stream().filter(t -> t.getId().equals(chosenId)).findFirst().orElse(null);
        if (tx == null) return;

        FileCasePanel.showDialog(this, context, tx, lender,
                Enums.CaseComplaintType.DAMAGE_DISPUTE, 250.0, "", this::refreshData);
    }
}
