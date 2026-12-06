package borrowbox.view;

import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Searchable, filterable campus catalog for browsing items, viewing availability, and submitting requests.
 */
public class ExploreItemsPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JTextField searchField;
    private JComboBox<String> categoryCombo;
    private JComboBox<String> availabilityCombo;
    private JComboBox<String> departmentCombo;
    private JComboBox<String> sortCombo;
    private JPanel gridPanel;
    private JLabel countLabel;

    public ExploreItemsPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        countLabel = new JLabel("");
        countLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        countLabel.setForeground(ThemeManager.TEXT_SECONDARY);
        top.add(UiComponents.createPageHeader(
                "Explore Campus Items",
                "Browse verified peer listings across departments and check live availability",
                countLabel), BorderLayout.NORTH);

        UiComponents.RoundedCard filterBar = new UiComponents.RoundedCard(new GridBagLayout());
        filterBar.setBorder(new EmptyBorder(12, 14, 12, 14));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 0, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        searchField = UiComponents.createTextField("Search by item name, description, owner, or dept...");
        gbc.gridx = 0; gbc.weightx = 1.6;
        filterBar.add(searchField, gbc);

        categoryCombo = UiComponents.createComboBox(buildCategoryOptions());
        gbc.gridx = 1; gbc.weightx = 0.6;
        filterBar.add(categoryCombo, gbc);

        availabilityCombo = UiComponents.createComboBox(new String[]{"All Availability", "Available Only", "Unavailable Only"});
        gbc.gridx = 2; gbc.weightx = 0.5;
        filterBar.add(availabilityCombo, gbc);

        departmentCombo = UiComponents.createComboBox(new String[]{"All Departments"});
        gbc.gridx = 3; gbc.weightx = 0.6;
        filterBar.add(departmentCombo, gbc);

        sortCombo = UiComponents.createComboBox(new String[]{"Recently Added", "Most Popular", "Highest Rated"});
        gbc.gridx = 4; gbc.weightx = 0.5; gbc.insets = new Insets(0, 0, 0, 10);
        filterBar.add(sortCombo, gbc);

        UiComponents.StyledButton searchBtn = new UiComponents.StyledButton("Apply", UiComponents.ButtonVariant.PRIMARY);
        searchBtn.addActionListener(e -> applyFilters());
        gbc.gridx = 5; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 0);
        filterBar.add(searchBtn, gbc);

        searchField.addActionListener(e -> applyFilters());
        categoryCombo.addActionListener(e -> applyFilters());
        availabilityCombo.addActionListener(e -> applyFilters());
        departmentCombo.addActionListener(e -> applyFilters());
        sortCombo.addActionListener(e -> applyFilters());

        top.add(filterBar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        gridPanel = new JPanel(new GridLayout(0, 3, 14, 14));
        gridPanel.setBackground(ThemeManager.BG_MAIN);
        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setBackground(ThemeManager.BG_MAIN);
        gridWrapper.add(gridPanel, BorderLayout.NORTH);

        add(UiComponents.wrapScroll(gridWrapper), BorderLayout.CENTER);
    }

    private String[] buildCategoryOptions() {
        Enums.ItemCategory[] cats = Enums.ItemCategory.values();
        String[] arr = new String[cats.length + 1];
        arr[0] = "All Categories";
        for (int i = 0; i < cats.length; i++) {
            arr[i + 1] = cats[i].getLabel();
        }
        return arr;
    }

    @Override
    public void refreshData() {
        Object selectedDept = departmentCombo.getSelectedItem();
        Set<String> depts = new LinkedHashSet<>();
        depts.add("All Departments");
        for (Item item : context.getItemRepository().findAll()) {
            if (item.getOwnerDepartment() != null && !item.getOwnerDepartment().isBlank()) {
                depts.add(item.getOwnerDepartment());
            }
        }
        departmentCombo.setModel(new DefaultComboBoxModel<>(depts.toArray(new String[0])));
        if (selectedDept != null && depts.contains(selectedDept.toString())) {
            departmentCombo.setSelectedItem(selectedDept);
        }
        applyFilters();
    }

    private void applyFilters() {
        String catStr = (String) categoryCombo.getSelectedItem();
        Enums.ItemCategory cat = (catStr == null || "All Categories".equals(catStr))
                ? null : Enums.ItemCategory.fromLabel(catStr);
        String availStr = (String) availabilityCombo.getSelectedItem();
        String deptStr = (String) departmentCombo.getSelectedItem();
        String sortStr = (String) sortCombo.getSelectedItem();

        List<Item> items = context.getItemController().searchAndFilter(
                searchField.getText(), cat, availStr, deptStr, sortStr);

        gridPanel.removeAll();
        countLabel.setText(items.size() + (items.size() == 1 ? " item found" : " items found"));

        if (items.isEmpty()) {
            gridPanel.setLayout(new BorderLayout());
            gridPanel.add(UiComponents.createEmptyState(
                    IconFactory.IconType.EXPLORE,
                    "No matching items found",
                    "Try clearing one of your category or availability filters, or list a new item to share with campus."
            ), BorderLayout.CENTER);
        } else {
            gridPanel.setLayout(new GridLayout(0, 3, 14, 14));
            Student currentStudent = context.getAuthController().getCurrentStudent();
            for (Item item : items) {
                gridPanel.add(createItemCard(item, currentStudent));
            }
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private UiComponents.RoundedCard createItemCard(Item item, Student currentStudent) {
        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        UiComponents.StatusBadge catBadge = new UiComponents.StatusBadge(item.getCategory().getLabel());
        catBadge.setCustomColors(ThemeManager.BG_SECONDARY, ThemeManager.TEXT_MAIN);
        catBadge.setFont(ThemeManager.FONT_MICRO);

        UiComponents.StatusBadge availBadge = new UiComponents.StatusBadge(
                item.isCurrentlyAvailable() ? "Available" : "Unavailable");
        availBadge.setFont(ThemeManager.FONT_MICRO);

        topRow.add(catBadge, BorderLayout.WEST);
        topRow.add(availBadge, BorderLayout.EAST);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel nameLbl = new JLabel("<html><b>" + UiComponents.escapeHtml(item.getName()) + "</b></html>");
        nameLbl.setFont(ThemeManager.FONT_SUBTITLE);
        nameLbl.setForeground(ThemeManager.TEXT_MAIN);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        String snippet = item.getDescription();
        if (snippet.length() > 95) snippet = snippet.substring(0, 92) + "...";
        JLabel descLbl = new JLabel("<html><div style='width:230px;color:#85847C;'>"
                + UiComponents.escapeHtml(snippet) + "</div></html>");
        descLbl.setFont(ThemeManager.FONT_SMALL);
        descLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel metaLbl = new JLabel("Owner: " + item.getOwnerName() + " (" + item.getOwnerDepartment() + ")");
        metaLbl.setFont(ThemeManager.FONT_MICRO);
        metaLbl.setForeground(ThemeManager.TEXT_SECONDARY);
        metaLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel statsLbl = new JLabel(item.getCondition().getLabel()
                + " • Max " + item.getMaxBorrowDays() + "d • " + item.getBorrowCount() + " borrows"
                + (item.getReviewCount() > 0 ? String.format(" • %.1f★", item.getAverageRating()) : ""));
        statsLbl.setFont(ThemeManager.FONT_MICRO);
        statsLbl.setForeground(ThemeManager.HIGHLIGHT);
        statsLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(nameLbl);
        body.add(Box.createVerticalStrut(6));
        body.add(descLbl);
        body.add(Box.createVerticalStrut(10));
        body.add(metaLbl);
        body.add(Box.createVerticalStrut(3));
        body.add(statsLbl);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);

        boolean isOwn = currentStudent != null && currentStudent.getId().equals(item.getOwnerId());
        UiComponents.StyledButton openBtn = new UiComponents.StyledButton(
                isOwn ? "View Listing" : "View & Borrow",
                isOwn ? UiComponents.ButtonVariant.SECONDARY : UiComponents.ButtonVariant.PRIMARY);
        openBtn.setFont(ThemeManager.FONT_SMALL_BOLD);
        openBtn.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            new ItemDetailDialog(w instanceof Frame f ? f : null, context, item,
                    currentStudent, this::refreshData).setVisible(true);
        });

        footer.add(openBtn, BorderLayout.CENTER);
        if (currentStudent != null && !isOwn) {
            boolean saved = context.getCommunityController().isWishlisted(currentStudent.getId(), item.getId());
            UiComponents.StyledButton wishBtn = new UiComponents.StyledButton("", UiComponents.ButtonVariant.GHOST);
            wishBtn.setIcon(IconFactory.icon(IconFactory.IconType.HEART, 15,
                    saved ? ThemeManager.ERROR : ThemeManager.TEXT_SECONDARY));
            wishBtn.setToolTipText("Toggle Wishlist");
            wishBtn.setBorder(new EmptyBorder(7, 10, 7, 10));
            wishBtn.addActionListener(e -> {
                boolean nowSaved = context.getCommunityController().toggleWishlist(currentStudent.getId(), item.getId());
                wishBtn.setIcon(IconFactory.icon(IconFactory.IconType.HEART, 15,
                        nowSaved ? ThemeManager.ERROR : ThemeManager.TEXT_SECONDARY));
            });
            footer.add(wishBtn, BorderLayout.EAST);
        }

        card.add(topRow, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }
}
