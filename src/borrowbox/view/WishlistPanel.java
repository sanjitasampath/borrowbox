package borrowbox.view;

import borrowbox.model.Item;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Displays items saved to the student's personal Wishlist for future borrowing.
 */
public class WishlistPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;
    private JPanel listHost;
    private JLabel countLabel;

    public WishlistPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        countLabel = new JLabel("");
        countLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        countLabel.setForeground(ThemeManager.TEXT_SECONDARY);
        add(UiComponents.createPageHeader(
                "Saved Wishlist",
                "Keep track of campus items you plan to borrow later",
                countLabel), BorderLayout.NORTH);

        listHost = new JPanel();
        listHost.setBackground(ThemeManager.BG_MAIN);
        listHost.setLayout(new BoxLayout(listHost, BoxLayout.Y_AXIS));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(ThemeManager.BG_MAIN);
        wrapper.add(listHost, BorderLayout.NORTH);
        add(UiComponents.wrapScroll(wrapper), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        List<Item> items = context.getCommunityController().getWishlist(student.getId());
        countLabel.setText(items.size() + (items.size() == 1 ? " saved item" : " saved items"));

        listHost.removeAll();
        if (items.isEmpty()) {
            listHost.add(UiComponents.createEmptyState(
                    IconFactory.IconType.WISHLIST,
                    "Your wishlist is empty",
                    "Explore the campus catalog and tap the heart button on items you want to save for later."
            ));
        } else {
            for (Item item : items) {
                UiComponents.RoundedCard row = new UiComponents.RoundedCard(new BorderLayout(14, 6));
                row.setBorder(new EmptyBorder(14, 18, 14, 18));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

                JPanel info = new JPanel();
                info.setOpaque(false);
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                JLabel title = new JLabel(item.getName());
                title.setFont(ThemeManager.FONT_SUBTITLE);
                JLabel meta = new JLabel(item.getCategory().getLabel()
                        + " • Owner: " + item.getOwnerName()
                        + " (" + item.getOwnerDepartment() + ") • Max " + item.getMaxBorrowDays() + " days");
                meta.setFont(ThemeManager.FONT_SMALL);
                meta.setForeground(ThemeManager.TEXT_SECONDARY);
                info.add(title);
                info.add(Box.createVerticalStrut(4));
                info.add(meta);

                JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
                right.setOpaque(false);
                UiComponents.StatusBadge badge = new UiComponents.StatusBadge(
                        item.isCurrentlyAvailable() ? "Available" : "Unavailable");
                UiComponents.StyledButton openBtn = new UiComponents.StyledButton("View & Borrow", UiComponents.ButtonVariant.PRIMARY);
                openBtn.setFont(ThemeManager.FONT_SMALL_BOLD);
                openBtn.addActionListener(e -> {
                    Window w = SwingUtilities.getWindowAncestor(this);
                    new ItemDetailDialog(w instanceof Frame f ? f : null, context, item,
                            student, this::refreshData).setVisible(true);
                });
                UiComponents.StyledButton removeBtn = new UiComponents.StyledButton("Remove", UiComponents.ButtonVariant.GHOST);
                removeBtn.setFont(ThemeManager.FONT_SMALL_BOLD);
                removeBtn.addActionListener(e -> {
                    context.getCommunityController().toggleWishlist(student.getId(), item.getId());
                    refreshData();
                });

                right.add(badge);
                right.add(openBtn);
                right.add(removeBtn);

                row.add(info, BorderLayout.CENTER);
                row.add(right, BorderLayout.EAST);
                listHost.add(row);
                listHost.add(Box.createVerticalStrut(10));
            }
        }
        listHost.revalidate();
        listHost.repaint();
    }
}
