package borrowbox.view;

import borrowbox.model.CaseComplaint;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Admin console showing Restricted, Final Warning, and Warning students alongside unresolved case references.
 */
public class RestrictedStudentsPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;
    private DefaultTableModel model;
    private JTable table;
    private List<Student> shownStudents;

    public RestrictedStudentsPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        UiComponents.StyledButton refreshBtn = new UiComponents.StyledButton("Recalculate All", UiComponents.ButtonVariant.SECONDARY);
        refreshBtn.addActionListener(e -> refreshData());

        add(UiComponents.createPageHeader(
                "Restricted & Watchlist Students",
                "Students with 2+ unresolved cases or administrative borrowing restrictions (4+ unresolved auto-restricts)",
                refreshBtn), BorderLayout.NORTH);

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        model = new DefaultTableModel(
                new String[]{"USN", "Name", "Department", "Trust", "Unresolved Cases", "Case IDs", "Admin Override", "Eligibility"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton restrictBtn = new UiComponents.StyledButton("Apply Admin Restriction", UiComponents.ButtonVariant.DANGER);
        restrictBtn.addActionListener(e -> toggleAdminRestriction(true));
        UiComponents.StyledButton liftBtn = new UiComponents.StyledButton("Lift Admin Restriction", UiComponents.ButtonVariant.PRIMARY);
        liftBtn.addActionListener(e -> toggleAdminRestriction(false));
        actions.add(restrictBtn);
        actions.add(liftBtn);

        card.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        List<Student> all = context.getStudentRepository().findAllStudents();
        for (Student s : all) {
            context.getBorrowingEligibilityService().recalculateForStudent(s.getId());
        }
        shownStudents = all.stream()
                .filter(s -> s.getUnresolvedCaseCount() >= 2
                        || s.isAdminBorrowingRestricted()
                        || s.getBorrowingEligibility() != Enums.BorrowingEligibility.ELIGIBLE)
                .toList();
        if (shownStudents.isEmpty()) {
            shownStudents = all; // show all students with 0/1 cases too so admin can always apply manual restriction if needed
        }

        model.setRowCount(0);
        for (Student s : shownStudents) {
            List<CaseComplaint> unresolved = context.getBorrowingEligibilityService().getUnresolvedCasesForBorrower(s.getId());
            String ids = unresolved.isEmpty() ? "-"
                    : unresolved.stream().map(CaseComplaint::getCaseId).collect(Collectors.joining(", "));
            model.addRow(new Object[]{
                    s.getUsn(), s.getFullName(), s.getDepartment(),
                    s.getTrustScore() + "/100",
                    s.getUnresolvedCaseCount(),
                    ids,
                    s.isAdminBorrowingRestricted() ? "Yes (" + s.getAdminRestrictionReason() + ")" : "No",
                    s.getBorrowingEligibility().getLabel()
            });
        }
    }

    private void toggleAdminRestriction(boolean restrict) {
        int row = table.getSelectedRow();
        if (row < 0 || shownStudents == null || row >= shownStudents.size()) {
            UiComponents.showError(this, "Select a student row first.");
            return;
        }
        Student s = shownStudents.get(row);
        String reason = "";
        if (restrict) {
            reason = JOptionPane.showInputDialog(this,
                    "Enter administrative restriction reason for " + s.getFullName() + ":",
                    "Repeated policy violations");
            if (reason == null) return;
        }
        context.getBorrowingEligibilityService().setAdminRestriction(s.getId(), restrict, reason);
        UiComponents.showSuccess(this,
                s.getFullName() + " borrowing eligibility updated to: " + s.getBorrowingEligibility().getLabel());
        refreshData();
    }
}
