package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dynamic Student Dashboard displaying summary metrics, due reminders, recommendations,
 * popular & recent items, and recent campus activity.
 */
public class DashboardHomePanel extends JPanel implements RefreshablePanel {
    private final DataContext context;
    private final Consumer<String> navigator;

    private JLabel greetingTitle;
    private JLabel greetingSub;
    private JPanel reminderBannerHost;
    private JPanel statsGrid;
    private JPanel middleGrid;
    private JPanel bottomGrid;

    public DashboardHomePanel(DataContext context, Consumer<String> navigator) {
        this.context = context;
        this.navigator = navigator;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout());
        initUi();
    }

    private void initUi() {
        JPanel content = new JPanel();
        content.setBackground(ThemeManager.BG_MAIN);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(24, 28, 28, 28));

        // Header Row
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel greetLeft = new JPanel();
        greetLeft.setOpaque(false);
        greetLeft.setLayout(new BoxLayout(greetLeft, BoxLayout.Y_AXIS));
        greetingTitle = new JLabel("Welcome back");
        greetingTitle.setFont(ThemeManager.FONT_DISPLAY);
        greetingTitle.setForeground(ThemeManager.TEXT_MAIN);
        greetingSub = new JLabel("Here is your campus sharing overview");
        greetingSub.setFont(ThemeManager.FONT_BODY);
        greetingSub.setForeground(ThemeManager.TEXT_SECONDARY);
        greetLeft.add(greetingTitle);
        greetLeft.add(Box.createVerticalStrut(3));
        greetLeft.add(greetingSub);

        JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        quickBtns.setOpaque(false);
        UiComponents.StyledButton exploreBtn = new UiComponents.StyledButton("Explore Catalog", UiComponents.ButtonVariant.SECONDARY);
        exploreBtn.addActionListener(e -> navigator.accept("EXPLORE"));
        UiComponents.StyledButton listBtn = new UiComponents.StyledButton("+ List an Item", UiComponents.ButtonVariant.PRIMARY);
        listBtn.addActionListener(e -> navigator.accept("ADD_ITEM"));
        quickBtns.add(exploreBtn);
        quickBtns.add(listBtn);

        header.add(greetLeft, BorderLayout.CENTER);
        header.add(quickBtns, BorderLayout.EAST);

        reminderBannerHost = new JPanel(new BorderLayout());
        reminderBannerHost.setOpaque(false);
        reminderBannerHost.setAlignmentX(Component.LEFT_ALIGNMENT);

        statsGrid = new JPanel(new GridLayout(1, 5, 14, 14));
        statsGrid.setOpaque(false);
        statsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        statsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        middleGrid = new JPanel(new GridLayout(1, 3, 14, 14));
        middleGrid.setOpaque(false);
        middleGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        bottomGrid = new JPanel(new GridLayout(1, 3, 14, 14));
        bottomGrid.setOpaque(false);
        bottomGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(header);
        content.add(Box.createVerticalStrut(12));
        content.add(reminderBannerHost);
        content.add(statsGrid);
        content.add(Box.createVerticalStrut(18));
        content.add(middleGrid);
        content.add(Box.createVerticalStrut(18));
        content.add(bottomGrid);

        add(UiComponents.wrapScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        context.getReturnManagementService().refreshOverdueStatuses();
        Enums.BorrowingEligibility elig = context.getBorrowingEligibilityService().recalculateForStudent(student.getId());
        greetingTitle.setText("Good day, " + student.getFullName());
        greetingSub.setText(student.getUsn() + "  •  " + student.getDepartment()
                + "  •  Semester " + student.getSemester()
                + "  •  Pending Cases: " + student.getUnresolvedCaseCount()
                + " (" + elig.getLabel() + ")");

        // Due within 24h / Overdue / Restriction Banner
        reminderBannerHost.removeAll();
        List<String> alerts = context.getReturnManagementService().evaluateLoginReminders(student.getId());
        if (elig == Enums.BorrowingEligibility.RESTRICTED) {
            UiComponents.RoundedCard rBanner = new UiComponents.RoundedCard(12, ThemeManager.BG_ERROR_TINT, ThemeManager.ERROR, false);
            rBanner.setLayout(new BorderLayout(12, 6));
            rBanner.setBorder(new EmptyBorder(12, 16, 12, 16));
            JLabel icon = new JLabel(IconFactory.icon(IconFactory.IconType.ALERT, 20, ThemeManager.ERROR));
            JLabel msg = new JLabel("<html><b>Borrowing Restricted (" + student.getUnresolvedCaseCount()
                    + " unresolved cases):</b> " + UiComponents.escapeHtml(
                    borrowbox.service.BorrowingEligibilityService.RESTRICTION_MESSAGE) + "</html>");
            msg.setFont(ThemeManager.FONT_SMALL);
            UiComponents.StyledButton openCases = new UiComponents.StyledButton("View Cases", UiComponents.ButtonVariant.DANGER);
            openCases.setFont(ThemeManager.FONT_SMALL_BOLD);
            openCases.addActionListener(e -> navigator.accept("CASES"));
            rBanner.add(icon, BorderLayout.WEST);
            rBanner.add(msg, BorderLayout.CENTER);
            rBanner.add(openCases, BorderLayout.EAST);
            reminderBannerHost.add(rBanner, BorderLayout.CENTER);
            reminderBannerHost.setBorder(new EmptyBorder(0, 0, 14, 0));
        } else if (!alerts.isEmpty()) {
            UiComponents.RoundedCard banner = new UiComponents.RoundedCard(12, ThemeManager.BG_WARNING_TINT, ThemeManager.WARNING, false);
            banner.setLayout(new BorderLayout(12, 6));
            banner.setBorder(new EmptyBorder(12, 16, 12, 16));
            JLabel icon = new JLabel(IconFactory.icon(IconFactory.IconType.ALERT, 20, ThemeManager.WARNING));
            StringBuilder sb = new StringBuilder("<html><b>Return Reminders:</b> ");
            for (int i = 0; i < Math.min(2, alerts.size()); i++) {
                if (i > 0) sb.append(" &nbsp;|&nbsp; ");
                sb.append(UiComponents.escapeHtml(alerts.get(i)));
            }
            sb.append("</html>");
            JLabel msg = new JLabel(sb.toString());
            msg.setFont(ThemeManager.FONT_SMALL);
            UiComponents.StyledButton openReturns = new UiComponents.StyledButton("Manage Returns", UiComponents.ButtonVariant.SECONDARY);
            openReturns.setFont(ThemeManager.FONT_SMALL_BOLD);
            openReturns.addActionListener(e -> navigator.accept("RETURNS"));
            banner.add(icon, BorderLayout.WEST);
            banner.add(msg, BorderLayout.CENTER);
            banner.add(openReturns, BorderLayout.EAST);
            reminderBannerHost.add(banner, BorderLayout.CENTER);
            reminderBannerHost.setBorder(new EmptyBorder(0, 0, 14, 0));
        } else {
            reminderBannerHost.setBorder(new EmptyBorder(0, 0, 0, 0));
        }

        // 5 Summary Stat Cards
        statsGrid.removeAll();
        long availableItems = context.getItemRepository().findAll().stream()
                .filter(Item::isCurrentlyAvailable).count();
        List<BorrowTransaction> activeBorrowings = context.getBorrowController()
                .getActiveBorrowingsForBorrower(student.getId());
        long pendingIncoming = context.getBorrowController().getIncomingRequests(student.getId()).stream()
                .filter(r -> r.getStatus() == Enums.BorrowStatus.PENDING).count();
        long pendingOutgoing = context.getBorrowController().getOutgoingRequests(student.getId()).stream()
                .filter(r -> r.getStatus() == Enums.BorrowStatus.PENDING).count();
        long overdueCount = activeBorrowings.stream()
                .filter(tx -> tx.getStatus() == Enums.BorrowStatus.OVERDUE || tx.isOverdueNow()).count();

        statsGrid.add(UiComponents.createStatCard("Items Available", String.valueOf(availableItems),
                "Ready to borrow now", ThemeManager.SUCCESS));
        statsGrid.add(UiComponents.createStatCard("Active Borrowings",
                activeBorrowings.size() + " / " + context.getBorrowController().getMaxSimultaneousBorrowings(),
                "Simultaneous limit", ThemeManager.HIGHLIGHT));
        statsGrid.add(UiComponents.createStatCard("Pending Requests",
                String.valueOf(pendingIncoming + pendingOutgoing),
                pendingIncoming + " incoming • " + pendingOutgoing + " sent", ThemeManager.WARNING));
        statsGrid.add(UiComponents.createStatCard("Overdue Items", String.valueOf(overdueCount),
                overdueCount == 0 ? "All returns on track" : "Action required",
                overdueCount == 0 ? ThemeManager.SUCCESS : ThemeManager.ERROR));
        statsGrid.add(UiComponents.createStatCard("Trust Score", String.valueOf(student.getTrustScore()),
                student.getTrustLevel().getLabel() + " standing", ThemeManager.ACCENT_PRIMARY));

        // Middle Row: Recommended, Popular, Recently Added
        middleGrid.removeAll();
        middleGrid.add(buildItemListCard("Recommended For You",
                context.getRecommendationService().getRecommendedForStudent(student.getId(), student.getDepartment(), 4),
                student, "EXPLORE"));
        middleGrid.add(buildItemListCard("Popular on Campus",
                context.getRecommendationService().getPopularItems(4),
                student, "EXPLORE"));
        middleGrid.add(buildItemListCard("Recently Added",
                context.getRecommendationService().getRecentlyAddedItems(4),
                student, "EXPLORE"));

        // Bottom Row: Upcoming Deadlines, Recent Activity, Notifications
        bottomGrid.removeAll();
        bottomGrid.add(buildDeadlinesCard(activeBorrowings));
        bottomGrid.add(buildRecentActivityCard(student.getId()));
        bottomGrid.add(buildNotificationsCard(student.getId()));

        revalidate();
        repaint();
    }

    private UiComponents.RoundedCard buildItemListCard(String title, List<Item> items,
                                                       Student currentStudent, String targetRoute) {
        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(ThemeManager.FONT_SUBTITLE);
        UiComponents.StyledButton seeAll = new UiComponents.StyledButton("View all", UiComponents.ButtonVariant.GHOST);
        seeAll.setFont(ThemeManager.FONT_MICRO);
        seeAll.setBorder(new EmptyBorder(3, 8, 3, 8));
        seeAll.addActionListener(e -> navigator.accept(targetRoute));
        head.add(t, BorderLayout.WEST);
        head.add(seeAll, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        if (items.isEmpty()) {
            JLabel empty = new JLabel("No items available yet.");
            empty.setFont(ThemeManager.FONT_SMALL);
            empty.setForeground(ThemeManager.TEXT_SECONDARY);
            list.add(empty);
        } else {
            for (Item item : items) {
                JPanel row = new JPanel(new BorderLayout(8, 2));
                row.setOpaque(true);
                row.setBackground(ThemeManager.BG_MAIN);
                row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                        new EmptyBorder(8, 10, 8, 10)
                ));
                row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                JLabel nameLbl = new JLabel(item.getName());
                nameLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
                JLabel metaLbl = new JLabel(item.getCategory().getLabel() + " • " + item.getOwnerName()
                        + " • " + item.getBorrowCount() + " borrows");
                metaLbl.setFont(ThemeManager.FONT_MICRO);
                metaLbl.setForeground(ThemeManager.TEXT_SECONDARY);
                info.add(nameLbl);
                info.add(metaLbl);

                UiComponents.StatusBadge badge = new UiComponents.StatusBadge(
                        item.isCurrentlyAvailable() ? "Available" : "Reserved");
                badge.setFont(ThemeManager.FONT_MICRO);

                row.add(info, BorderLayout.CENTER);
                row.add(badge, BorderLayout.EAST);
                row.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        Window w = SwingUtilities.getWindowAncestor(DashboardHomePanel.this);
                        new ItemDetailDialog(w instanceof Frame f ? f : null, context, item,
                                currentStudent, DashboardHomePanel.this::refreshData).setVisible(true);
                    }
                });

                list.add(row);
                list.add(Box.createVerticalStrut(7));
            }
        }

        card.add(head, BorderLayout.NORTH);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private UiComponents.RoundedCard buildDeadlinesCard(List<BorrowTransaction> active) {
        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel("Upcoming Return Deadlines");
        t.setFont(ThemeManager.FONT_SUBTITLE);
        UiComponents.StyledButton btn = new UiComponents.StyledButton("Returns", UiComponents.ButtonVariant.GHOST);
        btn.setFont(ThemeManager.FONT_MICRO);
        btn.setBorder(new EmptyBorder(3, 8, 3, 8));
        btn.addActionListener(e -> navigator.accept("RETURNS"));
        head.add(t, BorderLayout.WEST);
        head.add(btn, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        if (active.isEmpty()) {
            JLabel none = new JLabel("No active borrowings right now.");
            none.setFont(ThemeManager.FONT_SMALL);
            none.setForeground(ThemeManager.TEXT_SECONDARY);
            list.add(none);
        } else {
            for (int i = 0; i < Math.min(4, active.size()); i++) {
                BorrowTransaction tx = active.get(i);
                JPanel row = new JPanel(new BorderLayout(8, 2));
                row.setOpaque(true);
                row.setBackground(ThemeManager.BG_MAIN);
                row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                        new EmptyBorder(8, 10, 8, 10)
                ));
                JLabel nameLbl = new JLabel(tx.getItemName());
                nameLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
                JLabel dueLbl = new JLabel("Due " + DateUtils.formatDate(tx.getDueDate())
                        + " (" + DateUtils.formatRelativeDue(tx.getDueDate()) + ")");
                dueLbl.setFont(ThemeManager.FONT_MICRO);
                dueLbl.setForeground(tx.isOverdueNow() ? ThemeManager.ERROR : ThemeManager.TEXT_SECONDARY);

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                info.add(nameLbl);
                info.add(dueLbl);

                UiComponents.StatusBadge badge = new UiComponents.StatusBadge(tx.getStatus().getLabel());
                badge.setFont(ThemeManager.FONT_MICRO);
                row.add(info, BorderLayout.CENTER);
                row.add(badge, BorderLayout.EAST);
                list.add(row);
                list.add(Box.createVerticalStrut(7));
            }
        }
        card.add(head, BorderLayout.NORTH);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private UiComponents.RoundedCard buildRecentActivityCard(String studentId) {
        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel("Recent Activity");
        t.setFont(ThemeManager.FONT_SUBTITLE);
        UiComponents.StyledButton btn = new UiComponents.StyledButton("History", UiComponents.ButtonVariant.GHOST);
        btn.setFont(ThemeManager.FONT_MICRO);
        btn.setBorder(new EmptyBorder(3, 8, 3, 8));
        btn.addActionListener(e -> navigator.accept("HISTORY"));
        head.add(t, BorderLayout.WEST);
        head.add(btn, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        List<BorrowTransaction> history = context.getBorrowController().getAllHistoryForStudent(studentId);
        if (history.isEmpty()) {
            JLabel none = new JLabel("No borrowing or lending activity yet.");
            none.setFont(ThemeManager.FONT_SMALL);
            none.setForeground(ThemeManager.TEXT_SECONDARY);
            list.add(none);
        } else {
            for (int i = 0; i < Math.min(4, history.size()); i++) {
                BorrowTransaction tx = history.get(i);
                String role = studentId.equals(tx.getBorrowerId()) ? "Borrowed from " + tx.getOwnerName()
                        : "Lent to " + tx.getBorrowerName();
                JLabel lbl = new JLabel("<html><b>" + UiComponents.escapeHtml(tx.getItemName()) + "</b><br>"
                        + "<span style='color:#85847C;'>" + UiComponents.escapeHtml(role)
                        + " • " + tx.getStatus().getLabel() + "</span></html>");
                lbl.setFont(ThemeManager.FONT_SMALL);
                lbl.setBorder(new EmptyBorder(4, 0, 6, 0));
                list.add(lbl);
            }
        }
        card.add(head, BorderLayout.NORTH);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private UiComponents.RoundedCard buildNotificationsCard(String studentId) {
        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel("Notifications");
        t.setFont(ThemeManager.FONT_SUBTITLE);
        UiComponents.StyledButton btn = new UiComponents.StyledButton("Open inbox", UiComponents.ButtonVariant.GHOST);
        btn.setFont(ThemeManager.FONT_MICRO);
        btn.setBorder(new EmptyBorder(3, 8, 3, 8));
        btn.addActionListener(e -> navigator.accept("NOTIFICATIONS"));
        head.add(t, BorderLayout.WEST);
        head.add(btn, BorderLayout.EAST);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        List<Notification> notes = context.getNotificationService().getForUser(studentId);
        if (notes.isEmpty()) {
            JLabel none = new JLabel("You are all caught up.");
            none.setFont(ThemeManager.FONT_SMALL);
            none.setForeground(ThemeManager.TEXT_SECONDARY);
            list.add(none);
        } else {
            for (int i = 0; i < Math.min(4, notes.size()); i++) {
                Notification n = notes.get(i);
                String prefix = n.isRead() ? "" : "● ";
                JLabel lbl = new JLabel("<html><b>" + prefix + UiComponents.escapeHtml(n.getTitle()) + "</b><br>"
                        + "<span style='color:#85847C;'>" + UiComponents.escapeHtml(n.getMessage()) + "</span></html>");
                lbl.setFont(ThemeManager.FONT_SMALL);
                lbl.setBorder(new EmptyBorder(4, 0, 6, 0));
                list.add(lbl);
            }
        }
        card.add(head, BorderLayout.NORTH);
        card.add(list, BorderLayout.CENTER);
        return card;
    }
}
