package borrowbox.view;

import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main Student Workspace window featuring a persistent warm-neutral sidebar and CardLayout sections.
 */
public class StudentDashboard extends JFrame {
    private final DataContext context;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, RefreshablePanel> panels = new LinkedHashMap<>();
    private final Map<String, SidebarItemButton> navButtons = new LinkedHashMap<>();
    private String activeRoute = "DASHBOARD";
    private JLabel userBadgeLabel;

    public StudentDashboard(DataContext context) {
        this.context = context;
        Student student = context.getAuthController().getCurrentStudent();
        setTitle(student != null ? student.getDashboardTitle() : "BorrowBox — Student");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);

        initUi();
        navigateTo("DASHBOARD");
        showPendingLoginReminders();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.BG_MAIN);

        // Persistent Left Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(ThemeManager.BG_SECONDARY);
        sidebar.setPreferredSize(new Dimension(246, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeManager.BORDER));

        // Logo header
        JPanel logoHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoHeader.setOpaque(false);
        logoHeader.setBorder(new EmptyBorder(22, 18, 18, 18));
        JLabel logoIcon = new JLabel(IconFactory.icon(IconFactory.IconType.LOGO, 26, ThemeManager.HIGHLIGHT));
        JPanel logoText = new JPanel();
        logoText.setOpaque(false);
        logoText.setLayout(new BoxLayout(logoText, BoxLayout.Y_AXIS));
        JLabel appName = new JLabel("BorrowBox");
        appName.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 18));
        appName.setForeground(ThemeManager.TEXT_MAIN);
        JLabel appSub = new JLabel("Campus Sharing");
        appSub.setFont(ThemeManager.FONT_MICRO);
        appSub.setForeground(ThemeManager.TEXT_SECONDARY);
        logoText.add(appName);
        logoText.add(appSub);
        logoHeader.add(logoIcon);
        logoHeader.add(logoText);

        // Navigation Items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(4, 12, 12, 12));

        registerSection("DASHBOARD", "Dashboard", IconFactory.IconType.DASHBOARD,
                new DashboardHomePanel(context, this::navigateTo), navList);
        registerSection("EXPLORE", "Explore", IconFactory.IconType.EXPLORE,
                new ExploreItemsPanel(context), navList);
        registerSection("ADD_ITEM", "List an Item", IconFactory.IconType.ADD_ITEM,
                new AddItemPanel(context), navList);
        registerSection("BORROWINGS", "My Borrowings", IconFactory.IconType.BORROWINGS,
                new BorrowingsPanel(context), navList);
        registerSection("RETURNS", "Returns", IconFactory.IconType.RETURNS,
                new ReturnManagementPanel(context), navList);
        registerSection("REQUESTS", "Requests", IconFactory.IconType.REQUESTS,
                new RequestsPanel(context), navList);
        registerSection("AGREEMENTS", "Agreements", IconFactory.IconType.SHIELD,
                new BorrowingAgreementPanel(context, false), navList);
        registerSection("FINES", "My Fines", IconFactory.IconType.ALERT,
                new MyFinesPanel(context), navList);
        registerSection("CASES", "BorrowBox Cases", IconFactory.IconType.SHIELD,
                new BorrowBoxCasesPanel(context), navList);
        registerSection("HISTORY", "History", IconFactory.IconType.HISTORY,
                new HistoryPanel(context), navList);
        registerSection("TRUST", "Trust Score", IconFactory.IconType.TRUST,
                new TrustScorePanel(context), navList);
        registerSection("LOST_FOUND", "Lost & Found", IconFactory.IconType.LOST_FOUND,
                new LostFoundPanel(context), navList);
        registerSection("WISHLIST", "Wishlist", IconFactory.IconType.WISHLIST,
                new WishlistPanel(context), navList);
        registerSection("NOTIFICATIONS", "Notifications", IconFactory.IconType.NOTIFICATIONS,
                new NotificationsPanel(context, this::updateNotificationBadge), navList);
        registerSection("PROFILE", "Profile", IconFactory.IconType.PROFILE,
                new ProfilePanel(context), navList);

        // Bottom User Footer + Logout
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(10, 12, 16, 12));

        Student s = context.getAuthController().getCurrentStudent();
        userBadgeLabel = new JLabel(s != null ? s.getFullName() + " • " + s.getUsn() : "Student");
        userBadgeLabel.setFont(ThemeManager.FONT_MICRO);
        userBadgeLabel.setForeground(ThemeManager.TEXT_SECONDARY);
        userBadgeLabel.setBorder(new EmptyBorder(0, 10, 8, 10));
        userBadgeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        SidebarItemButton logoutBtn = new SidebarItemButton("Logout", IconFactory.IconType.LOGOUT);
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                context.getAuthController().logout();
                dispose();
                new LoginFrame(context).setVisible(true);
            }
        });

        footer.add(userBadgeLabel);
        footer.add(logoutBtn);

        sidebar.add(logoHeader, BorderLayout.NORTH);
        sidebar.add(UiComponents.wrapScroll(navList), BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);

        contentArea.setBackground(ThemeManager.BG_MAIN);
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentArea, BorderLayout.CENTER);
        setContentPane(root);
        updateNotificationBadge();
    }

    private void registerSection(String route, String label, IconFactory.IconType iconType,
                                 JPanel panel, JPanel navList) {
        if (panel instanceof RefreshablePanel rp) {
            panels.put(route, rp);
        }
        contentArea.add(panel, route);
        SidebarItemButton btn = new SidebarItemButton(label, iconType);
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                navigateTo(route);
            }
        });
        navButtons.put(route, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(3));
    }

    public void navigateTo(String route) {
        activeRoute = route;
        for (Map.Entry<String, SidebarItemButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(route));
        }
        RefreshablePanel rp = panels.get(route);
        if (rp != null) {
            rp.refreshData();
        }
        cardLayout.show(contentArea, route);
        updateNotificationBadge();
    }

    private void updateNotificationBadge() {
        Student s = context.getAuthController().getCurrentStudent();
        if (s == null) return;
        long unread = context.getNotificationService().getUnreadCount(s.getId());
        SidebarItemButton notifBtn = navButtons.get("NOTIFICATIONS");
        if (notifBtn != null) {
            notifBtn.setBadgeCount((int) unread);
        }
        userBadgeLabel.setText(s.getFullName() + " • Trust " + s.getTrustScore());
    }

    private void showPendingLoginReminders() {
        List<String> reminders = context.getAuthController().consumeLoginReminders();
        if (reminders.isEmpty()) return;
        SwingUtilities.invokeLater(() -> {
            StringBuilder msg = new StringBuilder("Heads up on your upcoming / overdue returns:\n\n");
            for (String r : reminders) {
                msg.append("• ").append(r).append("\n");
            }
            JOptionPane.showMessageDialog(this, msg.toString(),
                    "BorrowBox Return Reminders", JOptionPane.WARNING_MESSAGE);
        });
    }

    static final class SidebarItemButton extends JPanel {
        private final String baseText;
        private final IconFactory.IconType iconType;
        private final JLabel iconLabel;
        private final JLabel textLabel;
        private final JLabel badgeLabel;
        private boolean active = false;
        private boolean hovered = false;

        SidebarItemButton(String text, IconFactory.IconType iconType) {
            this.baseText = text;
            this.iconType = iconType;
            setLayout(new BorderLayout(10, 0));
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setPreferredSize(new Dimension(216, 38));
            setBorder(new EmptyBorder(7, 12, 7, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            iconLabel = new JLabel(IconFactory.icon(iconType, 17, ThemeManager.TEXT_SECONDARY));
            textLabel = new JLabel(text);
            textLabel.setFont(ThemeManager.FONT_BODY);
            textLabel.setForeground(ThemeManager.TEXT_MAIN);

            badgeLabel = new JLabel("");
            badgeLabel.setFont(ThemeManager.FONT_MICRO);
            badgeLabel.setForeground(Color.WHITE);
            badgeLabel.setOpaque(true);
            badgeLabel.setBackground(ThemeManager.WARNING);
            badgeLabel.setBorder(new EmptyBorder(2, 6, 2, 6));
            badgeLabel.setVisible(false);

            add(iconLabel, BorderLayout.WEST);
            add(textLabel, BorderLayout.CENTER);
            add(badgeLabel, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            textLabel.setFont(active ? ThemeManager.FONT_BODY_BOLD : ThemeManager.FONT_BODY);
            textLabel.setForeground(active ? ThemeManager.TEXT_MAIN : ThemeManager.TEXT_MAIN);
            iconLabel.setIcon(IconFactory.icon(iconType, 17,
                    active ? ThemeManager.HIGHLIGHT : ThemeManager.TEXT_SECONDARY));
            repaint();
        }

        void setBadgeCount(int count) {
            if (count > 0) {
                badgeLabel.setText(String.valueOf(count));
                badgeLabel.setVisible(true);
            } else {
                badgeLabel.setVisible(false);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(ThemeManager.BG_CARD);
                g2.fillRoundRect(0, 1, getWidth() - 1, getHeight() - 2, 10, 10);
                g2.setColor(ThemeManager.HIGHLIGHT);
                g2.fillRoundRect(2, 8, 3, getHeight() - 16, 3, 3);
            } else if (hovered) {
                g2.setColor(new Color(0xFF, 0xFE, 0xFA, 140));
                g2.fillRoundRect(0, 1, getWidth() - 1, getHeight() - 2, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
