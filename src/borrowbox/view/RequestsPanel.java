package borrowbox.view;

import borrowbox.model.BorrowRequest;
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
import java.time.LocalDate;
import java.util.List;

/**
 * Manages incoming borrow requests (lender approvals/rejections) and outgoing requests (borrower tracking).
 */
public class RequestsPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private DefaultTableModel incomingModel;
    private JTable incomingTable;
    private List<BorrowRequest> incomingList;

    private DefaultTableModel outgoingModel;
    private JTable outgoingTable;
    private List<BorrowRequest> outgoingList;

    public RequestsPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                "Borrow Requests",
                "Review incoming requests for your items, approve pickup dates, and track sent requests",
                null), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.FONT_BODY_BOLD);
        tabs.setBackground(ThemeManager.BG_MAIN);

        // Tab 1: Incoming Requests
        UiComponents.RoundedCard incomingCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        incomingCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        incomingModel = new DefaultTableModel(
                new String[]{"Request ID", "Item", "Borrower", "Borrower Trust", "Dates", "Purpose", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        incomingTable = new JTable(incomingModel);
        UiComponents.styleTable(incomingTable);
        incomingTable.getColumnModel().getColumn(6).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel inActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        inActions.setOpaque(false);
        UiComponents.StyledButton approveBtn = new UiComponents.StyledButton("Accept & Set Pickup", UiComponents.ButtonVariant.PRIMARY);
        approveBtn.addActionListener(e -> handleApprove());
        UiComponents.StyledButton rejectBtn = new UiComponents.StyledButton("Reject Request", UiComponents.ButtonVariant.DANGER);
        rejectBtn.addActionListener(e -> handleReject());
        UiComponents.StyledButton handoverInBtn = new UiComponents.StyledButton("Verify Handover (QR/Code)", UiComponents.ButtonVariant.SECONDARY);
        handoverInBtn.addActionListener(e -> handleOpenHandoverFromIncoming());
        inActions.add(approveBtn);
        inActions.add(rejectBtn);
        inActions.add(handoverInBtn);

        incomingCard.add(UiComponents.wrapCardScroll(incomingTable), BorderLayout.CENTER);
        incomingCard.add(inActions, BorderLayout.SOUTH);

        // Tab 2: Outgoing Requests
        UiComponents.RoundedCard outgoingCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        outgoingCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        outgoingModel = new DefaultTableModel(
                new String[]{"Request ID", "Item", "Owner", "Dates", "Pickup / Note", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        outgoingTable = new JTable(outgoingModel);
        UiComponents.styleTable(outgoingTable);
        outgoingTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel outActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        outActions.setOpaque(false);
        UiComponents.StyledButton agOutBtn = new UiComponents.StyledButton("Review / Accept Agreement", UiComponents.ButtonVariant.SECONDARY);
        agOutBtn.addActionListener(e -> handleOpenAgreementFromOutgoing());
        UiComponents.StyledButton handoverOutBtn = new UiComponents.StyledButton("Verify Handover (QR/Code)", UiComponents.ButtonVariant.PRIMARY);
        handoverOutBtn.addActionListener(e -> handleOpenHandoverFromOutgoing());
        UiComponents.StyledButton cancelBtn = new UiComponents.StyledButton("Cancel Pending Request", UiComponents.ButtonVariant.SECONDARY);
        cancelBtn.addActionListener(e -> handleCancel());
        outActions.add(agOutBtn);
        outActions.add(handoverOutBtn);
        outActions.add(cancelBtn);

        outgoingCard.add(UiComponents.wrapCardScroll(outgoingTable), BorderLayout.CENTER);
        outgoingCard.add(outActions, BorderLayout.SOUTH);

        tabs.addTab("Incoming Requests (My Items)", incomingCard);
        tabs.addTab("Sent Requests (My Applications)", outgoingCard);

        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        incomingList = context.getBorrowController().getIncomingRequests(student.getId());
        incomingModel.setRowCount(0);
        for (BorrowRequest r : incomingList) {
            Student b = context.getStudentRepository().findStudentById(r.getBorrowerId()).orElse(null);
            String trust = b != null ? b.getTrustScore() + " (" + b.getTrustLevel().getLabel() + ")" : "-";
            incomingModel.addRow(new Object[]{
                    r.getId(), r.getItemName(), r.getBorrowerName(), trust,
                    DateUtils.formatDate(r.getRequestedStartDate()) + " → " + DateUtils.formatDate(r.getRequestedEndDate()),
                    r.getPurposeNote(), r.getStatus().getLabel()
            });
        }

        outgoingList = context.getBorrowController().getOutgoingRequests(student.getId());
        outgoingModel.setRowCount(0);
        for (BorrowRequest r : outgoingList) {
            String note = r.getStatus() == Enums.BorrowStatus.ACCEPTED
                    ? "Pickup: " + r.getPickupLocation()
                    : (r.getDecisionNote().isBlank() ? r.getPurposeNote() : r.getDecisionNote());
            outgoingModel.addRow(new Object[]{
                    r.getId(), r.getItemName(), r.getOwnerName(),
                    DateUtils.formatDate(r.getRequestedStartDate()) + " → " + DateUtils.formatDate(r.getRequestedEndDate()),
                    note, r.getStatus().getLabel()
            });
        }
    }

    private void handleApprove() {
        int row = incomingTable.getSelectedRow();
        if (row < 0 || row >= incomingList.size()) {
            UiComponents.showError(this, "Select an incoming request first.");
            return;
        }
        BorrowRequest req = incomingList.get(row);
        if (req.getStatus() != Enums.BorrowStatus.PENDING) {
            UiComponents.showError(this, "Only Pending requests can be approved.");
            return;
        }

        JTextField pickupField = UiComponents.createTextField("Main Campus Library Steps");
        pickupField.setText("Central Library Lobby");
        JTextField dueField = UiComponents.createTextField("YYYY-MM-DD");
        dueField.setText(DateUtils.toStorageDate(req.getRequestedEndDate()));
        JTextField noteField = UiComponents.createTextField("Optional instructions for borrower");

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.add(new JLabel("Pickup Location:"));
        panel.add(pickupField);
        panel.add(new JLabel("Confirmed Return Date (YYYY-MM-DD):"));
        panel.add(dueField);
        panel.add(new JLabel("Owner Note:"));
        panel.add(noteField);

        int res = JOptionPane.showConfirmDialog(this, panel, "Approve Borrow Request",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        LocalDate dueDate = DateUtils.parseDate(dueField.getText());
        if (dueDate == null) {
            UiComponents.showError(this, "Invalid return date format. Use YYYY-MM-DD.");
            return;
        }

        try {
            Student owner = context.getAuthController().getCurrentStudent();
            BorrowTransaction tx = context.getBorrowController().approveRequest(
                    req.getId(), owner.getId(), dueDate, pickupField.getText(), noteField.getText());
            UiComponents.showSuccess(this,
                    "Request approved! Handover Code: " + tx.getHandoverCode()
                            + "\nBoth parties must verify this code at pickup.");
            refreshData();
            Window w = SwingUtilities.getWindowAncestor(this);
            new HandoverDialog(w instanceof Frame f ? f : null, context, tx, owner, this::refreshData).setVisible(true);
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleReject() {
        int row = incomingTable.getSelectedRow();
        if (row < 0 || row >= incomingList.size()) {
            UiComponents.showError(this, "Select an incoming request first.");
            return;
        }
        BorrowRequest req = incomingList.get(row);
        if (req.getStatus() != Enums.BorrowStatus.PENDING) {
            UiComponents.showError(this, "Only Pending requests can be rejected.");
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Reason for declining (optional):", "Need it for upcoming exam");
        if (reason == null) return;
        context.getBorrowController().rejectRequest(
                req.getId(), context.getAuthController().getCurrentStudent().getId(), reason);
        refreshData();
    }

    private void handleCancel() {
        int row = outgoingTable.getSelectedRow();
        if (row < 0 || row >= outgoingList.size()) {
            UiComponents.showError(this, "Select a sent request first.");
            return;
        }
        BorrowRequest req = outgoingList.get(row);
        if (req.getStatus() != Enums.BorrowStatus.PENDING) {
            UiComponents.showError(this, "Only Pending requests can be cancelled.");
            return;
        }
        context.getBorrowController().cancelRequest(
                req.getId(), context.getAuthController().getCurrentStudent().getId());
        refreshData();
    }

    private void handleOpenHandoverFromIncoming() {
        int row = incomingTable.getSelectedRow();
        if (row < 0 || row >= incomingList.size()) {
            UiComponents.showError(this, "Select an Accepted request first.");
            return;
        }
        openHandoverForRequest(incomingList.get(row));
    }

    private void handleOpenAgreementFromOutgoing() {
        int row = outgoingTable.getSelectedRow();
        if (row < 0 || row >= outgoingList.size()) {
            UiComponents.showError(this, "Select an Accepted request first.");
            return;
        }
        BorrowRequest req = outgoingList.get(row);
        BorrowTransaction tx = context.getTransactionRepository().getTransactions().stream()
                .filter(t -> req.getId().equals(t.getRequestId()))
                .findFirst().orElse(null);
        if (tx == null) {
            UiComponents.showError(this, "An agreement is generated after the owner accepts your request.");
            return;
        }
        context.getAgreementService().getForTransaction(tx.getId()).ifPresentOrElse(ag -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            new AgreementDialog(w instanceof Frame f ? f : null, context, ag,
                    context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
        }, () -> UiComponents.showError(this, "Agreement not found."));
    }

    private void handleOpenHandoverFromOutgoing() {
        int row = outgoingTable.getSelectedRow();
        if (row < 0 || row >= outgoingList.size()) {
            UiComponents.showError(this, "Select an Accepted request first.");
            return;
        }
        openHandoverForRequest(outgoingList.get(row));
    }

    private void openHandoverForRequest(BorrowRequest req) {
        BorrowTransaction tx = context.getTransactionRepository().getTransactions().stream()
                .filter(t -> req.getId().equals(t.getRequestId()))
                .findFirst().orElse(null);
        if (tx == null) {
            UiComponents.showError(this, "No handover transaction exists until the request is accepted.");
            return;
        }
        if (tx.getStatus() != Enums.BorrowStatus.ACCEPTED) {
            UiComponents.showSuccess(this, "Handover is already completed (Status: " + tx.getStatus().getLabel() + ").");
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this);
        new HandoverDialog(w instanceof Frame f ? f : null, context, tx,
                context.getAuthController().getCurrentStudent(), this::refreshData).setVisible(true);
    }
}
