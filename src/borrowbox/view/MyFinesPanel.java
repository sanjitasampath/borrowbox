package borrowbox.view;

import borrowbox.model.*;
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
 * Dedicated My Fines dashboard showing summary cards, category breakdown,
 * pending/paid/disputed fines, lost item reports for lenders, and simulated payment history.
 */
public class MyFinesPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JPanel summaryGrid;
    private JLabel breakdownLabel;

    private DefaultTableModel finesModel;
    private JTable finesTable;
    private List<Fine> myFines;

    private DefaultTableModel paymentsModel;
    private JTable paymentsTable;
    private List<FinePayment> myPayments;

    private DefaultTableModel lostModel;
    private JTable lostTable;
    private List<LostItemReport> lenderLostReports;

    private DefaultTableModel damageModel;
    private JTable damageTable;
    private List<DamageReport> myDamageReports;

    public MyFinesPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        breakdownLabel = new JLabel("");
        breakdownLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        breakdownLabel.setForeground(ThemeManager.TEXT_SECONDARY);

        add(UiComponents.createPageHeader(
                "My Fines & Compensation",
                "Track late-return fines, lost/damage compensation, and simulated payment receipts",
                breakdownLabel), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);

        summaryGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        summaryGrid.setOpaque(false);
        summaryGrid.setPreferredSize(new Dimension(0, 108));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.FONT_BODY_BOLD);

        // Tab 1: My Fines
        UiComponents.RoundedCard finesCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        finesCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        finesModel = new DefaultTableModel(
                new String[]{"Fine ID", "Txn ID", "Item", "Category", "Amount", "Issued", "Deadline", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        finesTable = new JTable(finesModel);
        UiComponents.styleTable(finesTable);
        finesTable.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel fineBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        fineBtns.setOpaque(false);
        UiComponents.StyledButton openFineBtn = new UiComponents.StyledButton("View Details / Pay Fine", UiComponents.ButtonVariant.PRIMARY);
        openFineBtn.addActionListener(e -> handleOpenFine());
        fineBtns.add(openFineBtn);

        finesCard.add(UiComponents.wrapCardScroll(finesTable), BorderLayout.CENTER);
        finesCard.add(fineBtns, BorderLayout.SOUTH);

        // Tab 2: Payment History
        UiComponents.RoundedCard payCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        payCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        paymentsModel = new DefaultTableModel(
                new String[]{"Payment ID", "Fine ID", "Ref Number", "Amount", "Method", "Submitted At", "Verification"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        paymentsTable = new JTable(paymentsModel);
        UiComponents.styleTable(paymentsTable);
        paymentsTable.getColumnModel().getColumn(6).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel payBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        payBtns.setOpaque(false);
        UiComponents.StyledButton receiptBtn = new UiComponents.StyledButton("View Payment Receipt", UiComponents.ButtonVariant.SECONDARY);
        receiptBtn.addActionListener(e -> handleViewReceipt());
        payBtns.add(receiptBtn);

        payCard.add(UiComponents.wrapCardScroll(paymentsTable), BorderLayout.CENTER);
        payCard.add(payBtns, BorderLayout.SOUTH);

        // Tab 3: Lost Item Reports (For Lenders to Confirm or Dispute)
        UiComponents.RoundedCard lostCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        lostCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        lostModel = new DefaultTableModel(
                new String[]{"Report ID", "Txn ID", "Item", "Borrower", "Incident Date", "Proposed Comp.", "Description", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        lostTable = new JTable(lostModel);
        UiComponents.styleTable(lostTable);
        lostTable.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel lostBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        lostBtns.setOpaque(false);
        UiComponents.StyledButton confirmLostBtn = new UiComponents.StyledButton("Confirm Lost & Issue Compensation", UiComponents.ButtonVariant.PRIMARY);
        confirmLostBtn.addActionListener(e -> handleConfirmLost());
        UiComponents.StyledButton disputeLostBtn = new UiComponents.StyledButton("Dispute Lost Report", UiComponents.ButtonVariant.DANGER);
        disputeLostBtn.addActionListener(e -> handleDisputeLost());
        lostBtns.add(confirmLostBtn);
        lostBtns.add(disputeLostBtn);
        UiComponents.StyledButton fileLostCaseBtn = new UiComponents.StyledButton("File a Case", UiComponents.ButtonVariant.GHOST);
        fileLostCaseBtn.addActionListener(e -> handleFileCaseFromLost());
        lostBtns.add(fileLostCaseBtn);

        lostCard.add(UiComponents.wrapCardScroll(lostTable), BorderLayout.CENTER);
        lostCard.add(lostBtns, BorderLayout.SOUTH);

        // Tab 4: Damage Claims (Lender & Borrower)
        UiComponents.RoundedCard dmgCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        dmgCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        damageModel = new DefaultTableModel(
                new String[]{"Report ID", "Txn ID", "Item", "Lender", "Borrower", "Proposed", "Response Status", "Admin Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        damageTable = new JTable(damageModel);
        UiComponents.styleTable(damageTable);
        damageTable.getColumnModel().getColumn(6).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel dmgBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        dmgBtns.setOpaque(false);
        UiComponents.StyledButton openDmgBtn = new UiComponents.StyledButton("View / Respond to Damage Claim", UiComponents.ButtonVariant.PRIMARY);
        openDmgBtn.addActionListener(e -> handleOpenDamageClaim());
        UiComponents.StyledButton fileDmgCaseBtn = new UiComponents.StyledButton("File a Case (Lender)", UiComponents.ButtonVariant.DANGER);
        fileDmgCaseBtn.addActionListener(e -> handleFileCaseFromDamage());
        dmgBtns.add(openDmgBtn);
        dmgBtns.add(fileDmgCaseBtn);

        dmgCard.add(UiComponents.wrapCardScroll(damageTable), BorderLayout.CENTER);
        dmgCard.add(dmgBtns, BorderLayout.SOUTH);

        tabs.addTab("Issued Fines", finesCard);
        tabs.addTab("Simulated Payment History", payCard);
        tabs.addTab("Lost Reports on My Items", lostCard);
        tabs.addTab("Damage Claims", dmgCard);

        body.add(summaryGrid, BorderLayout.NORTH);
        body.add(tabs, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        myFines = context.getFineManagementService().getFinesForBorrower(student.getId());
        double totalAmt = 0, pendingAmt = 0, paidAmt = 0, disputedAmt = 0;
        double lostAmt = 0, damageAmt = 0, lateAmt = 0;

        finesModel.setRowCount(0);
        for (Fine f : myFines) {
            totalAmt += f.getAmount();
            if (f.getStatus() == Enums.FineStatus.PAID || f.getStatus() == Enums.FineStatus.RESOLVED) {
                paidAmt += f.getAmount();
            } else if (f.getStatus() == Enums.FineStatus.DISPUTED) {
                disputedAmt += f.getAmount();
            } else if (f.getStatus() != Enums.FineStatus.REJECTED) {
                pendingAmt += f.getAmount();
            }

            if (f.getCategory() == Enums.FineCategory.LOST_ITEM) lostAmt += f.getAmount();
            else if (f.getCategory() == Enums.FineCategory.DAMAGE_COMPENSATION) damageAmt += f.getAmount();
            else if (f.getCategory() == Enums.FineCategory.LATE_RETURN) lateAmt += f.getAmount();

            finesModel.addRow(new Object[]{
                    f.getFineId(), f.getTransactionId(), f.getItemName(),
                    f.getCategory().getLabel(), String.format("₹%.2f", f.getAmount()),
                    DateUtils.formatDate(f.getIssuedDate()), DateUtils.formatDate(f.getPaymentDeadline()),
                    f.getStatus().getLabel()
            });
        }

        breakdownLabel.setText(String.format("Lost: ₹%.0f  •  Damage: ₹%.0f  •  Late: ₹%.0f",
                lostAmt, damageAmt, lateAmt));

        summaryGrid.removeAll();
        summaryGrid.add(UiComponents.createStatCard("Total Fines", String.format("₹%.2f", totalAmt),
                myFines.size() + " fine record(s)", ThemeManager.HIGHLIGHT));
        summaryGrid.add(UiComponents.createStatCard("Pending Fines", String.format("₹%.2f", pendingAmt),
                "Includes payment pending", pendingAmt > 0 ? ThemeManager.WARNING : ThemeManager.SUCCESS));
        summaryGrid.add(UiComponents.createStatCard("Paid / Settled", String.format("₹%.2f", paidAmt),
                "Admin-verified payments", ThemeManager.SUCCESS));
        summaryGrid.add(UiComponents.createStatCard("Disputed Fines", String.format("₹%.2f", disputedAmt),
                "Under case/admin review", disputedAmt > 0 ? ThemeManager.ERROR : ThemeManager.TEXT_SECONDARY));

        myPayments = context.getPaymentSimulationService().getPaymentsForStudent(student.getId());
        paymentsModel.setRowCount(0);
        for (FinePayment p : myPayments) {
            paymentsModel.addRow(new Object[]{
                    p.getPaymentId(), p.getFineId(), p.getReferenceNumber(),
                    String.format("₹%.2f", p.getAmount()), p.getPaymentMethod(),
                    DateUtils.formatDateTime(p.getPaidAt()), p.getVerificationStatus().getLabel()
            });
        }

        lenderLostReports = context.getFineManagementService().getLostReportsForLender(student.getId());
        lostModel.setRowCount(0);
        for (LostItemReport lr : lenderLostReports) {
            lostModel.addRow(new Object[]{
                    lr.getReportId(), lr.getTransactionId(), lr.getItemName(),
                    lr.getBorrowerName(), DateUtils.formatDate(lr.getIncidentDate()),
                    String.format("₹%.2f", lr.getCalculatedCompensation()),
                    lr.getDescription(), lr.getStatus().getLabel()
            });
        }

        myDamageReports = context.getDamageManagementService().getReportsInvolvingStudent(student.getId());
        damageModel.setRowCount(0);
        for (DamageReport dr : myDamageReports) {
            damageModel.addRow(new Object[]{
                    dr.getId(), dr.getTransactionId(), dr.getItemName(),
                    dr.getLenderName(), dr.getBorrowerName(),
                    String.format("₹%.2f", dr.getProposedCompensation()),
                    dr.getBorrowerResponseStatus().getLabel(),
                    dr.getStatus().getLabel()
            });
        }

        summaryGrid.revalidate();
        summaryGrid.repaint();
    }

    private void handleOpenFine() {
        int row = finesTable.getSelectedRow();
        if (row < 0 || myFines == null || row >= myFines.size()) {
            UiComponents.showError(this, "Select a fine record first.");
            return;
        }
        Fine fine = myFines.get(row);
        Window w = SwingUtilities.getWindowAncestor(this);
        new FineDetailsPanel(w instanceof Frame f ? f : null, context, fine,
                context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
    }

    private void handleViewReceipt() {
        int row = paymentsTable.getSelectedRow();
        if (row < 0 || myPayments == null || row >= myPayments.size()) {
            UiComponents.showError(this, "Select a simulated payment row first.");
            return;
        }
        FinePayment p = myPayments.get(row);
        Fine fine = context.getFineRepository().findFineById(p.getFineId()).orElse(null);
        JTextArea area = UiComponents.createTextArea(16);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setText(context.getPaymentSimulationService().formatReceipt(p, fine));
        JScrollPane sp = UiComponents.wrapCardScroll(area);
        sp.setPreferredSize(new Dimension(520, 340));
        JOptionPane.showMessageDialog(this, sp, "Simulated Payment Receipt", JOptionPane.PLAIN_MESSAGE);
    }

    private void handleConfirmLost() {
        int row = lostTable.getSelectedRow();
        if (row < 0 || lenderLostReports == null || row >= lenderLostReports.size()) {
            UiComponents.showError(this, "Select a lost item report first.");
            return;
        }
        LostItemReport lr = lenderLostReports.get(row);
        if (lr.getStatus() == Enums.LostIncidentStatus.OWNER_CONFIRMED
                || lr.getStatus() == Enums.LostIncidentStatus.RESOLVED) {
            UiComponents.showSuccess(this, "This lost report has already been confirmed.");
            return;
        }
        String note = JOptionPane.showInputDialog(this,
                "Compensation Calculation:\n" + lr.getCalculationBreakdown()
                        + "\n\nAdd confirmation note for borrower:",
                "Confirmed lost; compensation issued per agreement.");
        if (note == null) return;
        try {
            Fine fine = context.getFineManagementService().lenderConfirmLostItem(
                    lr.getReportId(), context.getAuthController().getCurrentStudent().getId(), note);
            UiComponents.showSuccess(this,
                    "Lost item confirmed! Compensation fine " + fine.getFineId()
                            + " (₹" + String.format("%.2f", fine.getAmount()) + ") issued.");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleFileCaseFromLost() {
        int row = lostTable.getSelectedRow();
        if (row < 0 || lenderLostReports == null || row >= lenderLostReports.size()) {
            UiComponents.showError(this, "Select a lost item report first.");
            return;
        }
        LostItemReport lr = lenderLostReports.get(row);
        BorrowTransaction tx = context.getTransactionRepository().findTransactionById(lr.getTransactionId()).orElse(null);
        if (tx == null) return;
        FileCasePanel.showDialog(this, context, tx, context.getAuthController().getCurrentStudent(),
                Enums.CaseComplaintType.LOST_ITEM_DISPUTE, lr.getCalculatedCompensation(), lr.getReportId(), this::refreshData);
    }

    private void handleFileCaseFromDamage() {
        int row = damageTable.getSelectedRow();
        if (row < 0 || myDamageReports == null || row >= myDamageReports.size()) {
            UiComponents.showError(this, "Select a damage claim row first.");
            return;
        }
        DamageReport dr = myDamageReports.get(row);
        Student student = context.getAuthController().getCurrentStudent();
        if (!student.getId().equals(dr.getLenderId())) {
            UiComponents.showError(this, "Only the original lender can initiate a BorrowBox Case.");
            return;
        }
        if (dr.getBorrowerResponseStatus() != Enums.DamageResponseStatus.DENIED_RESPONSIBILITY) {
            UiComponents.showError(this, "A BorrowBox Case is initiated after the borrower denies responsibility.");
            return;
        }
        BorrowTransaction tx = context.getTransactionRepository().findTransactionById(dr.getTransactionId()).orElse(null);
        if (tx == null) return;
        FileCasePanel.showDialog(this, context, tx, student,
                Enums.CaseComplaintType.DAMAGE_DISPUTE, dr.getProposedCompensation(), dr.getId(), this::refreshData);
    }

    private void handleOpenDamageClaim() {
        int row = damageTable.getSelectedRow();
        if (row < 0 || myDamageReports == null || row >= myDamageReports.size()) {
            UiComponents.showError(this, "Select a damage claim row first.");
            return;
        }
        DamageReportPanel.showRespondOrViewDialog(
                this, context, myDamageReports.get(row),
                context.getAuthController().getCurrentStudent(), this::refreshData);
    }

    private void handleDisputeLost() {
        int row = lostTable.getSelectedRow();
        if (row < 0 || lenderLostReports == null || row >= lenderLostReports.size()) {
            UiComponents.showError(this, "Select a lost item report first.");
            return;
        }
        LostItemReport lr = lenderLostReports.get(row);
        String reason = JOptionPane.showInputDialog(this,
                "Reason for disputing \"" + lr.getItemName() + "\" lost report:");
        if (reason == null) return;
        try {
            context.getFineManagementService().lenderDisputeLostItem(
                    lr.getReportId(), context.getAuthController().getCurrentStudent().getId(), reason);
            UiComponents.showSuccess(this,
                    "Lost report marked Disputed. You can now file a BorrowBox Case if unresolved.");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
