package borrowbox.view;

import borrowbox.model.Enums;
import borrowbox.model.Item;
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
 * Allows students to list new items, edit or delete existing listings, toggle availability,
 * and specify unavailable blocked dates.
 */
public class AddItemPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JTextField nameField;
    private JComboBox<Enums.ItemCategory> categoryCombo;
    private JComboBox<Enums.ItemCondition> conditionCombo;
    private JSpinner maxDaysSpinner;
    private JTextField replacementValueField;
    private JCheckBox availableCheck;
    private JTextArea descArea;
    private UiComponents.StyledButton saveBtn;
    private UiComponents.StyledButton cancelEditBtn;
    private JLabel formTitle;

    private Item editingItem = null;
    private DefaultTableModel tableModel;
    private JTable itemsTable;
    private List<Item> myItems;

    public AddItemPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                "List & Manage Your Items",
                "Share textbooks, electronics, lab equipment, and essentials with fellow students",
                null), BorderLayout.NORTH);

        JPanel split = new JPanel(new BorderLayout(18, 0));
        split.setOpaque(false);

        // Left: Add / Edit Form
        UiComponents.RoundedCard formCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        formCard.setBorder(new EmptyBorder(20, 20, 20, 20));
        formCard.setPreferredSize(new Dimension(370, 0));

        formTitle = new JLabel("Add New Item");
        formTitle.setFont(ThemeManager.FONT_TITLE);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));

        nameField = UiComponents.createTextField("e.g. Raspberry Pi 4 Kit");
        categoryCombo = UiComponents.createComboBox(Enums.ItemCategory.values());
        conditionCombo = UiComponents.createComboBox(Enums.ItemCondition.values());
        maxDaysSpinner = new JSpinner(new SpinnerNumberModel(7, 1, 60, 1));
        UiComponents.styleInputField(maxDaysSpinner);
        replacementValueField = UiComponents.createTextField("e.g. 800 (INR)");
        replacementValueField.setText("0");

        availableCheck = new JCheckBox("Available for borrowing immediately", true);
        availableCheck.setOpaque(false);
        availableCheck.setFont(ThemeManager.FONT_BODY);

        descArea = UiComponents.createTextArea(4);
        JScrollPane descScroll = UiComponents.wrapCardScroll(descArea);

        fields.add(labeled("Item Name", nameField));
        fields.add(Box.createVerticalStrut(10));
        fields.add(labeled("Category", categoryCombo));
        fields.add(Box.createVerticalStrut(10));
        fields.add(labeled("Condition", conditionCombo));
        fields.add(Box.createVerticalStrut(10));
        fields.add(labeled("Max Borrowing Duration (days)", maxDaysSpinner));
        fields.add(Box.createVerticalStrut(10));
        fields.add(labeled("Declared Replacement Value (₹)", replacementValueField));
        fields.add(Box.createVerticalStrut(10));
        fields.add(labeled("Description & Included Accessories", descScroll));
        fields.add(Box.createVerticalStrut(10));
        fields.add(availableCheck);

        JPanel formActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        formActions.setOpaque(false);
        cancelEditBtn = new UiComponents.StyledButton("Cancel Edit", UiComponents.ButtonVariant.GHOST);
        cancelEditBtn.setVisible(false);
        cancelEditBtn.addActionListener(e -> resetForm());

        saveBtn = new UiComponents.StyledButton("Publish Listing", UiComponents.ButtonVariant.PRIMARY);
        saveBtn.addActionListener(e -> handleSave());
        formActions.add(cancelEditBtn);
        formActions.add(saveBtn);

        formCard.add(formTitle, BorderLayout.NORTH);
        formCard.add(fields, BorderLayout.CENTER);
        formCard.add(formActions, BorderLayout.SOUTH);

        // Right: My Listings Table + Controls
        UiComponents.RoundedCard listCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        listCard.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel listTitle = new JLabel("My Listed Items");
        listTitle.setFont(ThemeManager.FONT_TITLE);

        tableModel = new DefaultTableModel(
                new String[]{"Item Name", "Category", "Condition", "Max Days", "Borrows", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        itemsTable = new JTable(tableModel);
        UiComponents.styleTable(itemsTable);
        itemsTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel listActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        listActions.setOpaque(false);

        UiComponents.StyledButton editBtn = new UiComponents.StyledButton("Edit Selected", UiComponents.ButtonVariant.SECONDARY);
        editBtn.addActionListener(e -> loadSelectedForEdit());

        UiComponents.StyledButton toggleBtn = new UiComponents.StyledButton("Toggle Availability", UiComponents.ButtonVariant.SECONDARY);
        toggleBtn.addActionListener(e -> handleToggleAvailability());

        UiComponents.StyledButton blockDateBtn = new UiComponents.StyledButton("Block Unavailable Dates", UiComponents.ButtonVariant.SECONDARY);
        blockDateBtn.addActionListener(e -> handleBlockDates());

        UiComponents.StyledButton deleteBtn = new UiComponents.StyledButton("Delete", UiComponents.ButtonVariant.DANGER);
        deleteBtn.addActionListener(e -> handleDelete());

        listActions.add(editBtn);
        listActions.add(toggleBtn);
        listActions.add(blockDateBtn);
        listActions.add(deleteBtn);

        listCard.add(listTitle, BorderLayout.NORTH);
        listCard.add(UiComponents.wrapCardScroll(itemsTable), BorderLayout.CENTER);
        listCard.add(listActions, BorderLayout.SOUTH);

        split.add(formCard, BorderLayout.WEST);
        split.add(listCard, BorderLayout.CENTER);
        add(split, BorderLayout.CENTER);
    }

    private JPanel labeled(String text, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        p.add(lbl, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;
        myItems = context.getItemController().getItemsByOwner(student.getId());
        tableModel.setRowCount(0);
        for (Item item : myItems) {
            tableModel.addRow(new Object[]{
                    item.getName(),
                    item.getCategory().getLabel(),
                    item.getCondition().getLabel(),
                    item.getMaxBorrowDays() + " days",
                    item.getBorrowCount(),
                    item.isAvailable() ? "Available" : "Unavailable"
            });
        }
    }

    private void handleSave() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;
        try {
            Enums.ItemCategory cat = (Enums.ItemCategory) categoryCombo.getSelectedItem();
            Enums.ItemCondition cond = (Enums.ItemCondition) conditionCombo.getSelectedItem();
            int maxDays = (Integer) maxDaysSpinner.getValue();
            boolean avail = availableCheck.isSelected();
            double repValue = 0.0;
            String valStr = replacementValueField.getText().trim();
            if (!valStr.isEmpty()) {
                repValue = Double.parseDouble(valStr);
            }

            if (editingItem == null) {
                context.getItemController().addItem(
                        student, nameField.getText(), cat, descArea.getText(), cond, maxDays, avail, repValue);
                UiComponents.showSuccess(this, "Item listed successfully!");
            } else {
                context.getItemController().updateItem(
                        editingItem, nameField.getText(), cat, descArea.getText(), cond, maxDays, avail, repValue);
                UiComponents.showSuccess(this, "Item updated successfully!");
            }
            resetForm();
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private Item getSelectedItem() {
        int row = itemsTable.getSelectedRow();
        if (row < 0 || myItems == null || row >= myItems.size()) {
            UiComponents.showError(this, "Please select an item from your listings table first.");
            return null;
        }
        return myItems.get(row);
    }

    private void loadSelectedForEdit() {
        Item item = getSelectedItem();
        if (item == null) return;
        editingItem = item;
        formTitle.setText("Edit Listing");
        saveBtn.setText("Save Changes");
        cancelEditBtn.setVisible(true);
        nameField.setText(item.getName());
        categoryCombo.setSelectedItem(item.getCategory());
        conditionCombo.setSelectedItem(item.getCondition());
        maxDaysSpinner.setValue(item.getMaxBorrowDays());
        replacementValueField.setText(String.format("%.0f", item.getDeclaredReplacementValue()));
        availableCheck.setSelected(item.isAvailable());
        descArea.setText(item.getDescription());
    }

    private void resetForm() {
        editingItem = null;
        formTitle.setText("Add New Item");
        saveBtn.setText("Publish Listing");
        cancelEditBtn.setVisible(false);
        nameField.setText("");
        categoryCombo.setSelectedIndex(0);
        conditionCombo.setSelectedIndex(0);
        maxDaysSpinner.setValue(7);
        replacementValueField.setText("0");
        availableCheck.setSelected(true);
        descArea.setText("");
    }

    private void handleToggleAvailability() {
        Item item = getSelectedItem();
        if (item == null) return;
        context.getItemController().toggleAvailability(item);
        refreshData();
    }

    private void handleBlockDates() {
        Item item = getSelectedItem();
        if (item == null) return;
        String current = item.getBlockedDates().isEmpty()
                ? "None"
                : item.getBlockedDates().stream().map(DateUtils::toStorageDate).reduce((a, b) -> a + ", " + b).orElse("");
        String input = JOptionPane.showInputDialog(this,
                "Currently blocked dates: " + current + "\nEnter a date (YYYY-MM-DD) to block or unblock:",
                DateUtils.toStorageDate(LocalDate.now().plusDays(1)));
        if (input == null || input.isBlank()) return;
        LocalDate parsed = DateUtils.parseDate(input);
        if (parsed == null) {
            UiComponents.showError(this, "Invalid date format. Please use YYYY-MM-DD.");
            return;
        }
        context.getItemController().toggleBlockedDate(item, parsed);
        UiComponents.showSuccess(this, "Updated blocked dates for " + item.getName() + ".");
        refreshData();
    }

    private void handleDelete() {
        Item item = getSelectedItem();
        if (item == null) return;
        if (!UiComponents.showConfirm(this, "Delete Listing",
                "Are you sure you want to remove \"" + item.getName() + "\"?")) {
            return;
        }
        try {
            context.getItemController().deleteItem(item);
            if (item.equals(editingItem)) resetForm();
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
