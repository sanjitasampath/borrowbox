package borrowbox.view;

import borrowbox.model.Notification;
import borrowbox.model.User;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * In-app notification center showing requests, approvals, reminders, reviews, and unlocked badges.
 */
public class NotificationsPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;
    private final Runnable onBadgeChanged;

    private JPanel listPanel;
    private JLabel unreadLabel;

    public NotificationsPanel(DataContext context, Runnable onBadgeChanged) {
        this.context = context;
        this.onBadgeChanged = onBadgeChanged;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        unreadLabel = new JLabel("");
        unreadLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        unreadLabel.setForeground(ThemeManager.TEXT_SECONDARY);

        UiComponents.StyledButton markAllBtn = new UiComponents.StyledButton("Mark All as Read", UiComponents.ButtonVariant.SECONDARY);
        markAllBtn.addActionListener(e -> {
            User u = context.getAuthController().getCurrentUser();
            if (u != null) {
                context.getNotificationService().markAllAsRead(u.getId());
                refreshData();
                if (onBadgeChanged != null) onBadgeChanged.run();
            }
        });
        right.add(unreadLabel);
        right.add(markAllBtn);

        add(UiComponents.createPageHeader(
                "Notifications",
                "Stay updated on borrow requests, handover verifications, return deadlines, and achievements",
                right), BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setBackground(ThemeManager.BG_MAIN);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(ThemeManager.BG_MAIN);
        wrapper.add(listPanel, BorderLayout.NORTH);

        add(UiComponents.wrapScroll(wrapper), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        User user = context.getAuthController().getCurrentUser();
        if (user == null) return;

        List<Notification> notifications = context.getNotificationService().getForUser(user.getId());
        long unread = context.getNotificationService().getUnreadCount(user.getId());
        unreadLabel.setText(unread + " unread");

        listPanel.removeAll();
        if (notifications.isEmpty()) {
            listPanel.add(UiComponents.createEmptyState(
                    IconFactory.IconType.NOTIFICATIONS,
                    "No notifications yet",
                    "You will receive updates here when peers request items, approve pickups, or leave reviews."
            ));
        } else {
            for (Notification n : notifications) {
                UiComponents.RoundedCard card = new UiComponents.RoundedCard(
                        12,
                        n.isRead() ? ThemeManager.BG_CARD : ThemeManager.BG_SAGE_TINT,
                        n.isRead() ? ThemeManager.BORDER : ThemeManager.ACCENT_PRIMARY,
                        false);
                card.setLayout(new BorderLayout(12, 4));
                card.setBorder(new EmptyBorder(12, 16, 12, 16));
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

                JPanel textCol = new JPanel();
                textCol.setOpaque(false);
                textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));

                JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                top.setOpaque(false);
                UiComponents.StatusBadge typeBadge = new UiComponents.StatusBadge(n.getType().getLabel());
                typeBadge.setFont(ThemeManager.FONT_MICRO);
                JLabel titleLbl = new JLabel(n.getTitle());
                titleLbl.setFont(ThemeManager.FONT_BODY_BOLD);
                JLabel timeLbl = new JLabel("• " + DateUtils.formatDateTime(n.getCreatedAt()));
                timeLbl.setFont(ThemeManager.FONT_MICRO);
                timeLbl.setForeground(ThemeManager.TEXT_SECONDARY);
                top.add(typeBadge);
                top.add(titleLbl);
                top.add(timeLbl);

                JLabel msgLbl = new JLabel(n.getMessage());
                msgLbl.setFont(ThemeManager.FONT_SMALL);
                msgLbl.setForeground(ThemeManager.TEXT_MAIN);
                msgLbl.setBorder(new EmptyBorder(4, 4, 0, 0));

                textCol.add(top);
                textCol.add(msgLbl);

                card.add(textCol, BorderLayout.CENTER);
                if (!n.isRead()) {
                    UiComponents.StyledButton readBtn = new UiComponents.StyledButton("Mark Read", UiComponents.ButtonVariant.GHOST);
                    readBtn.setFont(ThemeManager.FONT_MICRO);
                    readBtn.addActionListener(e -> {
                        context.getNotificationService().markAsRead(n.getId());
                        refreshData();
                        if (onBadgeChanged != null) onBadgeChanged.run();
                    });
                    card.add(readBtn, BorderLayout.EAST);
                }

                listPanel.add(card);
                listPanel.add(Box.createVerticalStrut(10));
            }
        }
        listPanel.revalidate();
        listPanel.repaint();
    }
}
