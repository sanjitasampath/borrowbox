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
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin Case Management console: 8 live statistics cards, multi-criteria search/filters,
 * and full neutral case review & decision workflow.
 */
public class AdminCaseManagementPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JPanel statsGrid;
    private JTextField searchField;
    private JComboBox<String> statusFilter;
    private JComboBox<String> typeFilter;
    private JTextField dateFilterField;
    private JComboBox<String> deptFilter;

    private DefaultTableModel model;
    private JTable table;
    private List<CaseComplaint> shownCases;

    public AdminCaseManagementPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        UiComponents.StyledButton refreshBtn = new UiComponents.StyledButton("Refresh Cases", UiComponents.ButtonVariant.SECONDARY);
        refreshBtn.addActionListener(e -> refreshData());

        add(UiComponents.createPageHeader(
                "BorrowBox Case Management",
                "Review lender complaints, borrower explanations, evidence, and issue neutral administrative decisions",
                refreshBtn), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        statsGrid = new JPanel(new GridLayout(2, 4, 12, 10));
        statsGrid.setOpaque(false);
        statsGrid.setPreferredSize(new Dimension(0, 198));

        UiComponents.RoundedCard filterBar = new UiComponents.RoundedCard(new GridBagLayout());
        filterBar.setBorder(new EmptyBorder(10, 12, 10, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 0, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        searchField = UiComponents.createTextField("Search Case ID, Borrower/Lender USN, Item, Txn ID...");
        gbc.gridx = 0; gbc.weightx = 1.5;
        filterBar.add(searchField, gbc);

        statusFilter = UiComponents.createComboBox(buildStatusOptions());
        gbc.gridx = 1; gbc.weightx = 0.6;
        filterBar.add(statusFilter, gbc);

        typeFilter = UiComponents.createComboBox(buildTypeOptions());
        gbc.gridx = 2; gbc.weightx = 0.6;
        filterBar.add(typeFilter, gbc);

        dateFilterField = UiComponents.createTextField("Date YYYY-MM-DD");
        gbc.gridx = 3; gbc.weightx = 0.45;
        filterBar.add(dateFilterField, gbc);

        deptFilter = UiComponents.createComboBox(new String[]{"All Departments"});
        gbc.gridx = 4; gbc.weightx = 0.55;
        filterBar.add(deptFilter, gbc);

        UiComponents.StyledButton applyBtn = new UiComponents.StyledButton("Filter", UiComponents.ButtonVariant.PRIMARY);
        applyBtn.addActionListener(e -> applyFilters());
        gbc.gridx = 5; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 0);
        filterBar.add(applyBtn, gbc);

        searchField.addActionListener(e -> applyFilters());
        statusFilter.addActionListener(e -> applyFilters());
        typeFilter.addActionListener(e -> applyFilters());
        deptFilter.addActionListener(e -> applyFilters());

        UiComponents.RoundedCard tableCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        model = new DefaultTableModel(
                new String[]{"Case ID", "Txn ID", "Item", "Lender (USN)", "Borrower (USN)", "Type", "Claimed", "Filed Date", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(8).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton reviewBtn = new UiComponents.StyledButton("Open Admin Case Review & Decision", UiComponents.ButtonVariant.PRIMARY);
        reviewBtn.addActionListener(e -> handleOpenAdminReview());
        actions.add(reviewBtn);

        tableCard.add(filterBar, BorderLayout.NORTH);
        tableCard.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
        tableCard.add(actions, BorderLayout.SOUTH);

        center.add(statsGrid, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    private String[] buildStatusOptions() {
        Enums.CaseStatus[] vals = Enums.CaseStatus.values();
        String[] arr = new String[vals.length + 1];
        arr[0] = "All Statuses";
        for (int i = 0; i < vals.length; i++) arr[i + 1] = vals[i].getLabel();
        return arr;
    }

    private String[] buildTypeOptions() {
        Enums.CaseComplaintType[] vals = Enums.CaseComplaintType.values();
        String[] arr = new String[vals.length + 1];
        arr[0] = "All Complaint Types";
        for (int i = 0; i < vals.length; i++) arr[i + 1] = vals[i].getLabel();
        return arr;
    }

    @Override
    public void refreshData() {
        context.getCaseManagementService().flagTimedOutCasesForAdminReview();

        List<CaseComplaint> all = context.getCaseRepository().getAllCases();
        int total = all.size();
        int pending = (int) all.stream().filter(c -> c.getStatus().isUnresolved()).count();
        int awaitingResp = (int) all.stream().filter(c -> c.getStatus() == Enums.CaseStatus.AWAITING_BORROWER_RESPONSE).count();
        int underReview = (int) all.stream().filter(c -> c.getStatus() == Enums.CaseStatus.UNDER_ADMIN_REVIEW
                || c.getStatus() == Enums.CaseStatus.AWAITING_ADDITIONAL_EVIDENCE).count();
        int upheld = (int) all.stream().filter(c -> c.getStatus() == Enums.CaseStatus.UPHELD).count();
        int rejected = (int) all.stream().filter(c -> c.getStatus() == Enums.CaseStatus.REJECTED).count();
        int resolved = (int) all.stream().filter(c -> c.getStatus() == Enums.CaseStatus.RESOLVED
                || c.getStatus() == Enums.CaseStatus.CLOSED).count();
        int restrictedStudents = (int) context.getStudentRepository().findAllStudents().stream()
                .filter(s -> context.getBorrowingEligibilityService().recalculateForStudent(s.getId())
                        == Enums.BorrowingEligibility.RESTRICTED)
                .count();

        statsGrid.removeAll();
        statsGrid.add(UiComponents.createStatCard("Total Cases Filed", String.valueOf(total), "All time", ThemeManager.HIGHLIGHT));
        statsGrid.add(UiComponents.createStatCard("Pending Cases", String.valueOf(pending), "Unresolved cases", ThemeManager.WARNING));
        statsGrid.add(UiComponents.createStatCard("Awaiting Response", String.valueOf(awaitingResp), "Borrower reply window", ThemeManager.ACCENT_SECONDARY));
        statsGrid.add(UiComponents.createStatCard("Under Review", String.valueOf(underReview), "Ready for decision", ThemeManager.WARNING));
        statsGrid.add(UiComponents.createStatCard("Upheld Cases", String.valueOf(upheld), "Claims upheld", ThemeManager.ERROR));
        statsGrid.add(UiComponents.createStatCard("Rejected Cases", String.valueOf(rejected), "No borrower penalty", ThemeManager.SUCCESS));
        statsGrid.add(UiComponents.createStatCard("Resolved / Closed", String.valueOf(resolved), "Settled cases", ThemeManager.SUCCESS));
        statsGrid.add(UiComponents.createStatCard("Restricted Students", String.valueOf(restrictedStudents), "4+ unresolved or admin",
                restrictedStudents > 0 ? ThemeManager.ERROR : ThemeManager.SUCCESS));

        Object prevDept = deptFilter.getSelectedItem();
        Set<String> depts = new LinkedHashSet<>();
        depts.add("All Departments");
        for (CaseComplaint c : all) {
            if (c.getBorrowerDepartment() != null && !c.getBorrowerDepartment().isBlank()) {
                depts.add(c.getBorrowerDepartment());
            }
        }
        deptFilter.setModel(new DefaultComboBoxModel<>(depts.toArray(new String[0])));
        if (prevDept != null && depts.contains(prevDept.toString())) {
            deptFilter.setSelectedItem(prevDept);
        }

        statsGrid.revalidate();
        statsGrid.repaint();
        applyFilters();
    }

    private void applyFilters() {
        String stStr = (String) statusFilter.getSelectedItem();
        Enums.CaseStatus st = (stStr == null || "All Statuses".equals(stStr))
                ? null : Enums.CaseStatus.fromText(stStr);

        String tpStr = (String) typeFilter.getSelectedItem();
        Enums.CaseComplaintType tp = (tpStr == null || "All Complaint Types".equals(tpStr))
                ? null : Enums.CaseComplaintType.fromText(tpStr);

        LocalDate dateFilter = dateFilterField.getText().isBlank() ? null : DateUtils.parseDate(dateFilterField.getText());
        String dept = (String) deptFilter.getSelectedItem();

        shownCases = context.getCaseManagementService().searchAndFilterCases(
                searchField.getText(), st, tp, dateFilter, dept);

        model.setRowCount(0);
        for (CaseComplaint c : shownCases) {
            model.addRow(new Object[]{
                    c.getCaseId(),
                    c.getTransactionId(),
                    c.getItemName(),
                    c.getLenderName() + " (" + c.getLenderUsn() + ")",
                    c.getBorrowerName() + " (" + c.getBorrowerUsn() + ")",
                    c.getComplaintType().getLabel(),
                    String.format("₹%.2f", c.getClaimedCompensation()),
                    DateUtils.formatDate(c.getFiledAt().toLocalDate()),
                    c.getStatus().getLabel()
            });
        }
    }

    private void handleOpenAdminReview() {
        int row = table.getSelectedRow();
        if (row < 0 || shownCases == null || row >= shownCases.size()) {
            UiComponents.showError(this, "Select a case row first.");
            return;
        }
        CaseComplaint cc = shownCases.get(row);
        showAdminCaseReviewDialog(cc);
    }

    private void showAdminCaseReviewDialog(CaseComplaint cc) {
        Admin admin = context.getAuthController().getCurrentAdmin();
        if (admin == null) return;

        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Admin Case Review — " + cc.getCaseId(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(860, 720);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Info & History Card
        UiComponents.RoundedCard infoCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        infoCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        Student borrower = context.getStudentRepository().findStudentById(cc.getBorrowerId()).orElse(null);
        long prevCasesCount = context.getCaseManagementService().getCasesForStudent(cc.getBorrowerId()).stream()
                .filter(other -> !other.getCaseId().equals(cc.getCaseId()) && cc.getBorrowerId().equals(other.getBorrowerId()))
                .count();

        JLabel header = new JLabel("<html><b>" + cc.getCaseId() + " — " + cc.getItemName() + " (" + cc.getComplaintType().getLabel() + ")</b><br>"
                + "Status: <b>" + cc.getStatus().getLabel() + "</b>  •  Transaction: " + cc.getTransactionId()
                + "  •  Agreement: " + (cc.getAgreementId().isBlank() ? "-" : cc.getAgreementId()) + "<br>"
                + (borrower != null
                ? "Borrower Trust: <b>" + borrower.getTrustScore() + "/100</b> (" + borrower.getTrustLevel().getLabel()
                  + ")  •  Eligibility: <b>" + borrower.getBorrowingEligibility().getLabel()
                  + "</b>  •  Prior Cases: " + prevCasesCount
                : "")
                + "</html>");
        header.setFont(ThemeManager.FONT_SMALL);

        JTextArea detailArea = UiComponents.createTextArea(15);
        detailArea.setEditable(false);
        detailArea.setFont(new Font(ThemeManager.FONT_FAMILY, Font.PLAIN, 12));
        detailArea.setText(buildFullAdminSummary(cc));
        detailArea.setCaretPosition(0);

        infoCard.add(header, BorderLayout.NORTH);
        infoCard.add(UiComponents.wrapCardScroll(detailArea), BorderLayout.CENTER);

        // Decision Controls Card
        UiComponents.RoundedCard decCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        decCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel form = new JPanel(new GridLayout(3, 2, 10, 8));
        form.setOpaque(false);

        JComboBox<Enums.CaseStatus> outcomeCombo = UiComponents.createComboBox(new Enums.CaseStatus[]{
                Enums.CaseStatus.AWAITING_ADDITIONAL_EVIDENCE,
                Enums.CaseStatus.UPHELD,
                Enums.CaseStatus.REJECTED,
                Enums.CaseStatus.RESOLVED,
                Enums.CaseStatus.CLOSED
        });
        JTextField compField = UiComponents.createTextField("Final compensation in ₹");
        compField.setText(String.format("%.2f",
                cc.getDeterminedCompensation() > 0 ? cc.getDeterminedCompensation() : cc.getClaimedCompensation()));
        JTextField compReasonField = UiComponents.createTextField("Required if modifying proposed compensation");
        compReasonField.setText(cc.getCompensationReason());

        form.add(new JLabel("Administrative Outcome / Action:"));
        form.add(outcomeCombo);
        form.add(new JLabel("Determined Compensation (₹):"));
        form.add(compField);
        form.add(new JLabel("Compensation Reason (if modified):"));
        form.add(compReasonField);

        JTextArea noteArea = UiComponents.createTextArea(2);
        JPanel noteWrap = new JPanel(new BorderLayout(0, 4));
        noteWrap.setOpaque(false);
        JLabel nLbl = new JLabel("Administrative Decision Note");
        nLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        noteWrap.add(nLbl, BorderLayout.NORTH);
        noteWrap.add(UiComponents.wrapCardScroll(noteArea), BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        if (!cc.getAgreementId().isBlank()) {
            UiComponents.StyledButton agBtn = new UiComponents.StyledButton("View Agreement", UiComponents.ButtonVariant.GHOST);
            agBtn.addActionListener(e -> context.getAgreementRepository().findById(cc.getAgreementId()).ifPresent(ag ->
                    new AgreementDialog((Frame) SwingUtilities.getWindowAncestor(this), context, ag, null, null).setVisible(true)));
            btnRow.add(agBtn);
        }

        UiComponents.StyledButton cancelBtn = new UiComponents.StyledButton("Close", UiComponents.ButtonVariant.SECONDARY);
        cancelBtn.addActionListener(e -> dlg.dispose());

        UiComponents.StyledButton issueBtn = new UiComponents.StyledButton("Issue Decision", UiComponents.ButtonVariant.PRIMARY);
        issueBtn.addActionListener(e -> {
            try {
                Enums.CaseStatus outcome = (Enums.CaseStatus) outcomeCombo.getSelectedItem();
                double amount = outcome == Enums.CaseStatus.REJECTED || outcome == Enums.CaseStatus.AWAITING_ADDITIONAL_EVIDENCE
                        ? 0.0 : Double.parseDouble(compField.getText().trim());
                context.getCaseManagementService().adminIssueDecision(
                        cc.getCaseId(), admin, outcome, amount, compReasonField.getText(), noteArea.getText());
                UiComponents.showSuccess(dlg, "Decision issued for " + cc.getCaseId() + " (" + outcome.getLabel() + ").");
                dlg.dispose();
                refreshData();
            } catch (NumberFormatException nfe) {
                UiComponents.showError(dlg, "Enter a valid numeric compensation amount.");
            } catch (Exception ex) {
                UiComponents.showError(dlg, ex.getMessage());
            }
        });

        btnRow.add(cancelBtn);
        btnRow.add(issueBtn);

        decCard.add(form, BorderLayout.NORTH);
        decCard.add(noteWrap, BorderLayout.CENTER);
        decCard.add(btnRow, BorderLayout.SOUTH);

        root.add(infoCard, BorderLayout.CENTER);
        root.add(decCard, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private String buildFullAdminSummary(CaseComplaint cc) {
        StringBuilder sb = new StringBuilder();
        context.getTransactionRepository().findTransactionById(cc.getTransactionId()).ifPresent(tx -> {
            sb.append("TRANSACTION DETAILS\n");
            sb.append("  Pickup: ").append(tx.getPickupLocation())
              .append(" | Start: ").append(DateUtils.formatDate(tx.getStartDate()))
              .append(" | Due: ").append(DateUtils.formatDate(tx.getDueDate()))
              .append(" | Txn Status: ").append(tx.getStatus().getLabel()).append("\n\n");
        });
        sb.append("LENDER COMPLAINT\n");
        sb.append("  ").append(cc.getLenderName()).append(" (").append(cc.getLenderUsn()).append(") claims ₹")
          .append(String.format("%.2f", cc.getClaimedCompensation())).append("\n");
        sb.append("  Description: ").append(cc.getDescription()).append("\n\n");

        sb.append("BORROWER RESPONSES\n");
        List<CaseResponse> responses = context.getCaseManagementService().getResponses(cc.getCaseId());
        if (responses.isEmpty()) {
            sb.append("  No borrower response submitted yet.\n\n");
        } else {
            for (CaseResponse r : responses) {
                sb.append("  [").append(DateUtils.formatDateTime(r.getRespondedAt())).append("] ")
                  .append(r.isClaimAccepted() ? "ACCEPTED CLAIM" : "DENIED/DISPUTED")
                  .append(" — ").append(r.getExplanation()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("SUBMITTED EVIDENCE\n");
        List<CaseEvidence> evs = context.getCaseManagementService().getEvidence(cc.getCaseId());
        if (evs.isEmpty()) {
            sb.append("  None\n\n");
        } else {
            for (CaseEvidence ev : evs) {
                sb.append("  • [").append(ev.getPartyRole()).append("] ").append(ev.getTitle())
                  .append(": ").append(ev.getReferenceOrNotes()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("PREVIOUS DECISIONS & AUDIT LOG\n");
        for (CaseAuditLog log : context.getCaseManagementService().getAuditLogs(cc.getCaseId())) {
            sb.append("  [").append(DateUtils.formatDateTime(log.getTimestamp())).append("] ")
              .append(log.getActorName()).append(" • ").append(log.getAction())
              .append(" — ").append(log.getDetails()).append("\n");
        }
        return sb.toString();
    }
}
