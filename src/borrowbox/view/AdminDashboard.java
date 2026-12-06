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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Full-featured Campus Administration Console with persistent sidebar, live statistics,
 * student/item/transaction moderation, damage & lost-found review, and summary reporting.
 */
public class AdminDashboard extends JFrame {
    private final DataContext context;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, Runnable> refreshers = new LinkedHashMap<>();
    private final Map<String, StudentDashboard.SidebarItemButton> navButtons = new LinkedHashMap<>();

    // Overview components
    private JPanel overviewStatsGrid;
    private DefaultTableModel popularModel;

    // Students components
    private JTextField studentSearchField;
    private DefaultTableModel studentsModel;
    private List<Student> shownStudents;

    // Items components
    private DefaultTableModel itemsModel;
    private List<Item> shownItems;

    // Transactions components
    private DefaultTableModel txModel;
    private List<BorrowTransaction> shownTx;

    // Damage & Lost/Found components
    private DefaultTableModel damageModel;
    private List<DamageReport> shownDamage;
    private DefaultTableModel lfModel;
    private List<LostFoundReport> shownLf;

    // Reports & Settings components
    private JSpinner maxLimitSpinner;
    private JTextArea summaryArea;
    private BorrowingAgreementPanel agreementsPanel;
    private AdminFineManagementPanel fineManagementPanel;
    private AdminCaseManagementPanel caseManagementPanel;
    private RestrictedStudentsPanel restrictedStudentsPanel;

    public AdminDashboard(DataContext context) {
        this.context = context;
        Admin admin = context.getAuthController().getCurrentAdmin();
        if (admin == null || !admin.canManageSystem()) {
            throw new SecurityException("Administrator privileges required.");
        }
        setTitle(admin.getDashboardTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);

        initUi(admin);
        navigateTo("OVERVIEW");
    }

    private void initUi(Admin admin) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.BG_MAIN);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(ThemeManager.BG_SECONDARY);
        sidebar.setPreferredSize(new Dimension(246, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeManager.BORDER));

        JPanel logoHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoHeader.setOpaque(false);
        logoHeader.setBorder(new EmptyBorder(22, 18, 18, 18));
        JLabel logoIcon = new JLabel(IconFactory.icon(IconFactory.IconType.LOGO, 26, ThemeManager.HIGHLIGHT));
        JPanel logoText = new JPanel();
        logoText.setOpaque(false);
        logoText.setLayout(new BoxLayout(logoText, BoxLayout.Y_AXIS));
        JLabel appName = new JLabel("BorrowBox");
        appName.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 18));
        JLabel appSub = new JLabel("Admin Console");
        appSub.setFont(ThemeManager.FONT_MICRO);
        appSub.setForeground(ThemeManager.TEXT_SECONDARY);
        logoText.add(appName);
        logoText.add(appSub);
        logoHeader.add(logoIcon);
        logoHeader.add(logoText);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(4, 12, 12, 12));

        registerTab("OVERVIEW", "Overview & Stats", IconFactory.IconType.DASHBOARD,
                buildOverviewPanel(), this::refreshOverview, navList);
        registerTab("STUDENTS", "Students", IconFactory.IconType.PROFILE,
                buildStudentsPanel(), this::refreshStudents, navList);
        registerTab("ITEMS", "Listed Items", IconFactory.IconType.EXPLORE,
                buildItemsPanel(), this::refreshItems, navList);
        registerTab("TRANSACTIONS", "Transactions", IconFactory.IconType.HISTORY,
                buildTransactionsPanel(), this::refreshTransactions, navList);
        agreementsPanel = new BorrowingAgreementPanel(context, true);
        registerTab("AGREEMENTS", "Agreement Records", IconFactory.IconType.SHIELD,
                agreementsPanel, () -> agreementsPanel.refreshData(), navList);
        fineManagementPanel = new AdminFineManagementPanel(context);
        registerTab("FINE_MGMT", "Fine Management", IconFactory.IconType.ALERT,
                fineManagementPanel, () -> fineManagementPanel.refreshData(), navList);
        caseManagementPanel = new AdminCaseManagementPanel(context);
        registerTab("CASE_MGMT", "Case Management", IconFactory.IconType.REQUESTS,
                caseManagementPanel, () -> caseManagementPanel.refreshData(), navList);
        restrictedStudentsPanel = new RestrictedStudentsPanel(context);
        registerTab("RESTRICTED", "Restricted Students", IconFactory.IconType.TRUST,
                restrictedStudentsPanel, () -> restrictedStudentsPanel.refreshData(), navList);
        registerTab("REPORTS_MOD", "Damage & Lost/Found", IconFactory.IconType.ALERT,
                buildModerationPanel(), this::refreshModeration, navList);
        registerTab("SETTINGS", "Summaries & Limits", IconFactory.IconType.ADMIN,
                buildSummarySettingsPanel(), this::refreshSettings, navList);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(10, 12, 16, 12));

        JLabel adminLbl = new JLabel(admin.getFullName() + " • " + admin.getIdentifier());
        adminLbl.setFont(ThemeManager.FONT_MICRO);
        adminLbl.setForeground(ThemeManager.TEXT_SECONDARY);
        adminLbl.setBorder(new EmptyBorder(0, 10, 8, 10));
        adminLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        StudentDashboard.SidebarItemButton logoutBtn = new StudentDashboard.SidebarItemButton(
                "Logout", IconFactory.IconType.LOGOUT);
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                context.getAuthController().logout();
                dispose();
                new LoginFrame(context).setVisible(true);
            }
        });
        footer.add(adminLbl);
        footer.add(logoutBtn);

        sidebar.add(logoHeader, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);

        contentArea.setBackground(ThemeManager.BG_MAIN);
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentArea, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void registerTab(String route, String title, IconFactory.IconType icon,
                             JPanel panel, Runnable refresher, JPanel navList) {
        contentArea.add(panel, route);
        refreshers.put(route, refresher);
        StudentDashboard.SidebarItemButton btn = new StudentDashboard.SidebarItemButton(title, icon);
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                navigateTo(route);
            }
        });
        navButtons.put(route, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
    }

    private void navigateTo(String route) {
        for (Map.Entry<String, StudentDashboard.SidebarItemButton> e : navButtons.entrySet()) {
            e.getValue().setActive(e.getKey().equals(route));
        }
        Runnable r = refreshers.get(route);
        if (r != null) r.run();
        cardLayout.show(contentArea, route);
    }

    private JPanel buildOverviewPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        UiComponents.StyledButton refreshBtn = new UiComponents.StyledButton("Refresh Stats", UiComponents.ButtonVariant.SECONDARY);
        refreshBtn.addActionListener(e -> refreshOverview());
        p.add(UiComponents.createPageHeader(
                "System Overview",
                "Live campus metrics, transaction health, and most borrowed items",
                refreshBtn), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        overviewStatsGrid = new JPanel(new GridLayout(2, 3, 14, 14));
        overviewStatsGrid.setOpaque(false);
        overviewStatsGrid.setPreferredSize(new Dimension(0, 230));

        UiComponents.RoundedCard popCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        popCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel popTitle = new JLabel("Most Popular Campus Items");
        popTitle.setFont(ThemeManager.FONT_TITLE);

        popularModel = new DefaultTableModel(
                new String[]{"Item Name", "Category", "Owner", "Total Borrows", "Rating", "Availability"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable popTable = new JTable(popularModel);
        UiComponents.styleTable(popTable);
        popTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.statusColumnRenderer());

        popCard.add(popTitle, BorderLayout.NORTH);
        popCard.add(UiComponents.wrapCardScroll(popTable), BorderLayout.CENTER);

        body.add(overviewStatsGrid, BorderLayout.NORTH);
        body.add(popCard, BorderLayout.CENTER);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private void refreshOverview() {
        Map<String, Integer> stats = context.getAdminController().getSystemStatistics();
        overviewStatsGrid.removeAll();
        overviewStatsGrid.add(UiComponents.createStatCard("Registered Students",
                String.valueOf(stats.get("students")), "Active campus accounts", ThemeManager.HIGHLIGHT));
        overviewStatsGrid.add(UiComponents.createStatCard("Total Listed Items",
                String.valueOf(stats.get("items")), "Shared across departments", ThemeManager.ACCENT_PRIMARY));
        overviewStatsGrid.add(UiComponents.createStatCard("Active Borrowings",
                String.valueOf(stats.get("activeBorrowings")), "Reserved or currently out", ThemeManager.WARNING));
        overviewStatsGrid.add(UiComponents.createStatCard("Pending Requests",
                String.valueOf(stats.get("pendingRequests")), "Awaiting owner review", ThemeManager.ACCENT_SECONDARY));
        overviewStatsGrid.add(UiComponents.createStatCard("Overdue Transactions",
                String.valueOf(stats.get("overdue")), "Needs immediate follow-up",
                stats.get("overdue") > 0 ? ThemeManager.ERROR : ThemeManager.SUCCESS));
        overviewStatsGrid.add(UiComponents.createStatCard("Completed Transactions",
                String.valueOf(stats.get("completed")), "Successfully returned", ThemeManager.SUCCESS));

        popularModel.setRowCount(0);
        for (Item item : context.getAdminController().getMostPopularItems(10)) {
            popularModel.addRow(new Object[]{
                    item.getName(),
                    item.getCategory().getLabel(),
                    item.getOwnerName(),
                    item.getBorrowCount(),
                    item.getReviewCount() > 0 ? String.format("%.1f/5", item.getAverageRating()) : "-",
                    item.isCurrentlyAvailable() ? "Available" : "Unavailable"
            });
        }
        overviewStatsGrid.revalidate();
        overviewStatsGrid.repaint();
    }

    private JPanel buildStudentsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchRow.setOpaque(false);
        studentSearchField = UiComponents.createTextField("Search by USN, name, or dept...");
        studentSearchField.setPreferredSize(new Dimension(240, 36));
        studentSearchField.addActionListener(e -> refreshStudents());
        UiComponents.StyledButton searchBtn = new UiComponents.StyledButton("Search", UiComponents.ButtonVariant.SECONDARY);
        searchBtn.addActionListener(e -> refreshStudents());
        searchRow.add(studentSearchField);
        searchRow.add(searchBtn);

        p.add(UiComponents.createPageHeader(
                "Manage Students",
                "Search registered students by USN, inspect trust standing, and suspend or reactivate accounts",
                searchRow), BorderLayout.NORTH);

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        studentsModel = new DefaultTableModel(
                new String[]{"USN", "Full Name", "Department", "Sem", "Email", "Trust Score", "Borrowed / Lent", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(studentsModel);
        UiComponents.styleTable(tbl);
        tbl.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton toggleBtn = new UiComponents.StyledButton("Suspend / Reactivate Selected", UiComponents.ButtonVariant.DANGER);
        toggleBtn.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row < 0 || row >= shownStudents.size()) {
                UiComponents.showError(this, "Select a student row first.");
                return;
            }
            Student s = shownStudents.get(row);
            String action = s.getStatus() == Enums.AccountStatus.ACTIVE ? "suspend" : "reactivate";
            if (UiComponents.showConfirm(this, "Confirm Account Update",
                    "Are you sure you want to " + action + " " + s.getFullName() + " (" + s.getUsn() + ")?")) {
                context.getAdminController().toggleStudentStatus(s);
                refreshStudents();
            }
        });
        actions.add(toggleBtn);

        card.add(UiComponents.wrapCardScroll(tbl), BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    private void refreshStudents() {
        shownStudents = context.getAdminController().searchStudents(studentSearchField.getText());
        studentsModel.setRowCount(0);
        for (Student s : shownStudents) {
            studentsModel.addRow(new Object[]{
                    s.getUsn(), s.getFullName(), s.getDepartment(), "Sem " + s.getSemester(),
                    s.getEmail(), s.getTrustScore() + " (" + s.getTrustLevel().getLabel() + ")",
                    s.getTotalBorrowed() + " / " + s.getTotalLent(),
                    s.getStatus().getLabel()
            });
        }
    }

    private JPanel buildItemsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        p.add(UiComponents.createPageHeader(
                "Manage Listed Items",
                "Inspect all campus listings and remove inappropriate or policy-violating items",
                null), BorderLayout.NORTH);

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        itemsModel = new DefaultTableModel(
                new String[]{"Item ID", "Name", "Category", "Owner", "Dept", "Max Days", "Borrows", "Availability"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(itemsModel);
        UiComponents.styleTable(tbl);
        tbl.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton removeBtn = new UiComponents.StyledButton("Remove Selected Listing", UiComponents.ButtonVariant.DANGER);
        removeBtn.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row < 0 || row >= shownItems.size()) {
                UiComponents.showError(this, "Select an item listing first.");
                return;
            }
            Item item = shownItems.get(row);
            String reason = JOptionPane.showInputDialog(this,
                    "Enter removal reason for \"" + item.getName() + "\":",
                    "Inappropriate or duplicate listing");
            if (reason == null) return;
            context.getAdminController().removeListing(item, reason);
            UiComponents.showSuccess(this, "Listing removed and owner notified.");
            refreshItems();
        });
        actions.add(removeBtn);

        card.add(UiComponents.wrapCardScroll(tbl), BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    private void refreshItems() {
        shownItems = context.getAdminController().getAllItems();
        itemsModel.setRowCount(0);
        for (Item item : shownItems) {
            itemsModel.addRow(new Object[]{
                    item.getId(), item.getName(), item.getCategory().getLabel(),
                    item.getOwnerName(), item.getOwnerDepartment(),
                    item.getMaxBorrowDays() + " days", item.getBorrowCount(),
                    item.isCurrentlyAvailable() ? "Available" : "Unavailable"
            });
        }
    }

    private JPanel buildTransactionsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        p.add(UiComponents.createPageHeader(
                "Transaction Monitor",
                "Audit active borrowings, overdue cases, and confirmed return outcomes across campus",
                null), BorderLayout.NORTH);

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        txModel = new DefaultTableModel(
                new String[]{"Txn ID", "Item", "Borrower", "Owner", "Start", "Due Date", "Returned", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(txModel);
        UiComponents.styleTable(tbl);
        tbl.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton failBtn = new UiComponents.StyledButton("Mark Failed Return (-20 Trust)", UiComponents.ButtonVariant.DANGER);
        failBtn.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row < 0 || row >= shownTx.size()) {
                UiComponents.showError(this, "Select a transaction first.");
                return;
            }
            BorrowTransaction tx = shownTx.get(row);
            if (tx.getStatus() == Enums.BorrowStatus.RETURNED) {
                UiComponents.showError(this, "Completed transactions cannot be marked as failed return.");
                return;
            }
            if (UiComponents.showConfirm(this, "Confirm Failure to Return",
                    "Apply -20 trust score penalty to " + tx.getBorrowerName() + " for " + tx.getItemName() + "?")) {
                context.getAdminController().markTransactionFailedReturn(tx.getId());
                refreshTransactions();
            }
        });
        actions.add(failBtn);

        card.add(UiComponents.wrapCardScroll(tbl), BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    private void refreshTransactions() {
        shownTx = context.getAdminController().getAllTransactions();
        txModel.setRowCount(0);
        for (BorrowTransaction tx : shownTx) {
            txModel.addRow(new Object[]{
                    tx.getId(), tx.getItemName(), tx.getBorrowerName(), tx.getOwnerName(),
                    DateUtils.formatDate(tx.getStartDate()), DateUtils.formatDate(tx.getDueDate()),
                    DateUtils.formatDate(tx.getActualReturnDate()), tx.getStatus().getLabel()
            });
        }
    }

    private JPanel buildModerationPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        p.add(UiComponents.createPageHeader(
                "Damage & Lost-Found Moderation",
                "Review submitted item damage reports and track campus Lost & Found resolutions",
                null), BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(2, 1, 0, 16));
        split.setOpaque(false);

        // Top: Damage reports
        UiComponents.RoundedCard dmgCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        dmgCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel dmgTitle = new JLabel("Damage Reports");
        dmgTitle.setFont(ThemeManager.FONT_SUBTITLE);

        damageModel = new DefaultTableModel(
                new String[]{"Report ID", "Txn ID", "Item", "Reporter", "Date", "Description", "Status", "Resolution"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable dmgTable = new JTable(damageModel);
        UiComponents.styleTable(dmgTable);
        dmgTable.getColumnModel().getColumn(6).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel dmgBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        dmgBtns.setOpaque(false);
        UiComponents.StyledButton reviewBtn = new UiComponents.StyledButton("Mark Under Review", UiComponents.ButtonVariant.SECONDARY);
        reviewBtn.addActionListener(e -> updateDamage(dmgTable, Enums.DamageStatus.UNDER_REVIEW));
        UiComponents.StyledButton resolveBtn = new UiComponents.StyledButton("Mark Resolved", UiComponents.ButtonVariant.PRIMARY);
        resolveBtn.addActionListener(e -> updateDamage(dmgTable, Enums.DamageStatus.RESOLVED));
        dmgBtns.add(reviewBtn);
        dmgBtns.add(resolveBtn);

        dmgCard.add(dmgTitle, BorderLayout.NORTH);
        dmgCard.add(UiComponents.wrapCardScroll(dmgTable), BorderLayout.CENTER);
        dmgCard.add(dmgBtns, BorderLayout.SOUTH);

        // Bottom: Lost & Found
        UiComponents.RoundedCard lfCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        lfCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel lfTitle = new JLabel("Lost & Found Reports");
        lfTitle.setFont(ThemeManager.FONT_SUBTITLE);

        lfModel = new DefaultTableModel(
                new String[]{"Type", "Item", "Category", "Location", "Reporter", "Date", "Contact", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable lfTable = new JTable(lfModel);
        UiComponents.styleTable(lfTable);
        lfTable.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel lfBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        lfBtns.setOpaque(false);
        UiComponents.StyledButton recBtn = new UiComponents.StyledButton("Mark Recovered", UiComponents.ButtonVariant.PRIMARY);
        recBtn.addActionListener(e -> {
            int row = lfTable.getSelectedRow();
            if (row < 0 || row >= shownLf.size()) {
                UiComponents.showError(this, "Select a Lost & Found report first.");
                return;
            }
            context.getCommunityController().markLostFoundRecovered(shownLf.get(row));
            refreshModeration();
        });
        lfBtns.add(recBtn);

        lfCard.add(lfTitle, BorderLayout.NORTH);
        lfCard.add(UiComponents.wrapCardScroll(lfTable), BorderLayout.CENTER);
        lfCard.add(lfBtns, BorderLayout.SOUTH);

        split.add(dmgCard);
        split.add(lfCard);
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void updateDamage(JTable dmgTable, Enums.DamageStatus status) {
        int row = dmgTable.getSelectedRow();
        if (row < 0 || row >= shownDamage.size()) {
            UiComponents.showError(this, "Select a damage report first.");
            return;
        }
        String note = JOptionPane.showInputDialog(this, "Resolution / admin note:",
                status == Enums.DamageStatus.RESOLVED ? "Resolved with both students" : "Investigating item condition");
        if (note == null) return;
        context.getAdminController().updateDamageReportStatus(shownDamage.get(row), status, note);
        refreshModeration();
    }

    private void refreshModeration() {
        shownDamage = context.getAdminController().getAllDamageReports();
        damageModel.setRowCount(0);
        for (DamageReport dr : shownDamage) {
            damageModel.addRow(new Object[]{
                    dr.getId(), dr.getTransactionId(), dr.getItemName(), dr.getReporterName(),
                    DateUtils.formatDate(dr.getReportDate()), dr.getDescription(),
                    dr.getStatus().getLabel(), dr.getResolutionNote()
            });
        }

        shownLf = context.getAdminController().getAllLostFoundReports();
        lfModel.setRowCount(0);
        for (LostFoundReport lf : shownLf) {
            lfModel.addRow(new Object[]{
                    lf.getReportType().getLabel(), lf.getItemName(), lf.getCategory().getLabel(),
                    lf.getLocation(), lf.getReporterName(), DateUtils.formatDate(lf.getIncidentDate()),
                    lf.getContactInfo(), lf.getStatus().getLabel()
            });
        }
    }

    private JPanel buildSummarySettingsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(ThemeManager.BG_MAIN);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        p.add(UiComponents.createPageHeader(
                "Transaction Summaries & System Limits",
                "Configure simultaneous borrowing limits and export campus transaction summary reports",
                null), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);

        UiComponents.RoundedCard configCard = new UiComponents.RoundedCard(new FlowLayout(FlowLayout.LEFT, 14, 6));
        configCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel limLbl = new JLabel("Max Simultaneous Borrowings per Student:");
        limLbl.setFont(ThemeManager.FONT_BODY_BOLD);
        maxLimitSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        UiComponents.styleInputField(maxLimitSpinner);
        UiComponents.StyledButton saveLimBtn = new UiComponents.StyledButton("Save Limit", UiComponents.ButtonVariant.PRIMARY);
        saveLimBtn.addActionListener(e -> {
            int val = (Integer) maxLimitSpinner.getValue();
            context.getAdminController().setMaxSimultaneousBorrowings(val);
            UiComponents.showSuccess(this, "Borrowing limit updated to " + val + " items per student.");
        });
        configCard.add(limLbl);
        configCard.add(maxLimitSpinner);
        configCard.add(saveLimBtn);

        UiComponents.RoundedCard reportCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        reportCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel repTitle = new JLabel("Campus Transaction Summary");
        repTitle.setFont(ThemeManager.FONT_TITLE);

        summaryArea = UiComponents.createTextArea(14);
        summaryArea.setEditable(false);
        summaryArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JPanel repBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        repBtns.setOpaque(false);
        UiComponents.StyledButton genBtn = new UiComponents.StyledButton("Regenerate Summary", UiComponents.ButtonVariant.SECONDARY);
        genBtn.addActionListener(e -> refreshSettings());
        UiComponents.StyledButton exportBtn = new UiComponents.StyledButton("Export Summary (.txt)", UiComponents.ButtonVariant.PRIMARY);
        exportBtn.addActionListener(e -> exportSummary());
        repBtns.add(genBtn);
        repBtns.add(exportBtn);

        reportCard.add(repTitle, BorderLayout.NORTH);
        reportCard.add(UiComponents.wrapCardScroll(summaryArea), BorderLayout.CENTER);
        reportCard.add(repBtns, BorderLayout.SOUTH);

        body.add(configCard, BorderLayout.NORTH);
        body.add(reportCard, BorderLayout.CENTER);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private void refreshSettings() {
        maxLimitSpinner.setValue(context.getAdminController().getMaxSimultaneousBorrowings());
        summaryArea.setText(context.getAdminController().generateTransactionSummaryReport());
    }

    private void exportSummary() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("borrowbox_summary.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path target = chooser.getSelectedFile().toPath();
            try {
                Files.writeString(target, summaryArea.getText(), StandardCharsets.UTF_8);
                UiComponents.showSuccess(this, "Summary exported to:\n" + target.toAbsolutePath());
            } catch (IOException ex) {
                UiComponents.showError(this, "Could not save file: " + ex.getMessage());
            }
        }
    }
}
