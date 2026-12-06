package borrowbox.view;

import borrowbox.model.Enums;
import borrowbox.model.LostFoundReport;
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
 * Campus Lost & Found hub allowing students to report lost/found items, search/filter, and mark recovered.
 */
public class LostFoundPanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JComboBox<Enums.LostFoundType> reportTypeCombo;
    private JTextField itemNameField;
    private JComboBox<Enums.ItemCategory> reportCategoryCombo;
    private JTextField dateField;
    private JTextField locationField;
    private JTextField contactField;
    private JTextArea descArea;

    private JTextField searchField;
    private JComboBox<String> filterTypeCombo;
    private JComboBox<String> filterCatCombo;
    private DefaultTableModel model;
    private JTable table;
    private List<LostFoundReport> reports;

    public LostFoundPanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        add(UiComponents.createPageHeader(
                "Campus Lost & Found",
                "Report missing belongings or found campus items so peers can reconnect with them quickly",
                null), BorderLayout.NORTH);

        JPanel split = new JPanel(new BorderLayout(18, 0));
        split.setOpaque(false);

        // Left: Report Form
        UiComponents.RoundedCard formCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        formCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        formCard.setPreferredSize(new Dimension(360, 0));

        JLabel formTitle = new JLabel("Submit Lost / Found Report");
        formTitle.setFont(ThemeManager.FONT_TITLE);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));

        reportTypeCombo = UiComponents.createComboBox(Enums.LostFoundType.values());
        itemNameField = UiComponents.createTextField("e.g. Black USB-C Laptop Charger");
        reportCategoryCombo = UiComponents.createComboBox(Enums.ItemCategory.values());
        dateField = UiComponents.createTextField("YYYY-MM-DD");
        dateField.setText(DateUtils.toStorageDate(LocalDate.now()));
        locationField = UiComponents.createTextField("e.g. Library 2nd Floor / CSE Block");
        contactField = UiComponents.createTextField("Email or phone number");
        descArea = UiComponents.createTextArea(3);

        fields.add(labeled("Report Type", reportTypeCombo));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Item Name", itemNameField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Category", reportCategoryCombo));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Date Lost / Found (YYYY-MM-DD)", dateField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Location", locationField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Contact Info", contactField));
        fields.add(Box.createVerticalStrut(8));
        fields.add(labeled("Description", UiComponents.wrapCardScroll(descArea)));

        UiComponents.StyledButton submitBtn = new UiComponents.StyledButton("Post Report", UiComponents.ButtonVariant.PRIMARY);
        submitBtn.addActionListener(e -> handleSubmit());

        formCard.add(formTitle, BorderLayout.NORTH);
        formCard.add(fields, BorderLayout.CENTER);
        formCard.add(submitBtn, BorderLayout.SOUTH);

        // Right: Filterable Reports Table
        UiComponents.RoundedCard listCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        listCard.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        searchField = UiComponents.createTextField("Search item or location...");
        searchField.setPreferredSize(new Dimension(210, 34));
        filterTypeCombo = UiComponents.createComboBox(new String[]{"All Types", "Lost", "Found"});

        Enums.ItemCategory[] cats = Enums.ItemCategory.values();
        String[] catOpts = new String[cats.length + 1];
        catOpts[0] = "All Categories";
        for (int i = 0; i < cats.length; i++) catOpts[i + 1] = cats[i].getLabel();
        filterCatCombo = UiComponents.createComboBox(catOpts);

        UiComponents.StyledButton filterBtn = new UiComponents.StyledButton("Filter", UiComponents.ButtonVariant.SECONDARY);
        filterBtn.addActionListener(e -> applyFilters());
        searchField.addActionListener(e -> applyFilters());
        filterTypeCombo.addActionListener(e -> applyFilters());
        filterCatCombo.addActionListener(e -> applyFilters());

        filters.add(searchField);
        filters.add(filterTypeCombo);
        filters.add(filterCatCombo);
        filters.add(filterBtn);

        model = new DefaultTableModel(
                new String[]{"Type", "Item", "Category", "Date", "Location", "Reporter", "Contact", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.statusColumnRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        UiComponents.StyledButton recoverBtn = new UiComponents.StyledButton("Mark as Recovered", UiComponents.ButtonVariant.PRIMARY);
        recoverBtn.addActionListener(e -> handleMarkRecovered());
        UiComponents.StyledButton detailsBtn = new UiComponents.StyledButton("View Details", UiComponents.ButtonVariant.SECONDARY);
        detailsBtn.addActionListener(e -> handleViewDetails());
        actions.add(recoverBtn);
        actions.add(detailsBtn);

        listCard.add(filters, BorderLayout.NORTH);
        listCard.add(UiComponents.wrapCardScroll(table), BorderLayout.CENTER);
        listCard.add(actions, BorderLayout.SOUTH);

        split.add(formCard, BorderLayout.WEST);
        split.add(listCard, BorderLayout.CENTER);
        add(split, BorderLayout.CENTER);
    }

    private JPanel labeled(String text, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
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
        Student s = context.getAuthController().getCurrentStudent();
        if (s != null && contactField.getText().isBlank()) {
            contactField.setText(s.getEmail() + " / " + s.getPhoneNumber());
        }
        applyFilters();
    }

    private void applyFilters() {
        String typeStr = (String) filterTypeCombo.getSelectedItem();
        Enums.LostFoundType type = "Lost".equalsIgnoreCase(typeStr) ? Enums.LostFoundType.LOST
                : ("Found".equalsIgnoreCase(typeStr) ? Enums.LostFoundType.FOUND : null);
        String catStr = (String) filterCatCombo.getSelectedItem();
        Enums.ItemCategory cat = (catStr == null || "All Categories".equals(catStr))
                ? null : Enums.ItemCategory.fromLabel(catStr);

        reports = context.getCommunityController().filterLostFound(searchField.getText(), cat, type);
        model.setRowCount(0);
        for (LostFoundReport r : reports) {
            model.addRow(new Object[]{
                    r.getReportType().getLabel(),
                    r.getItemName(),
                    r.getCategory().getLabel(),
                    DateUtils.formatDate(r.getIncidentDate()),
                    r.getLocation(),
                    r.getReporterName(),
                    r.getContactInfo(),
                    r.getStatus().getLabel()
            });
        }
    }

    private void handleSubmit() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;
        LocalDate date = DateUtils.parseDate(dateField.getText());
        if (date == null) {
            UiComponents.showError(this, "Invalid date format. Please use YYYY-MM-DD.");
            return;
        }
        try {
            context.getCommunityController().submitLostFoundReport(
                    student,
                    (Enums.LostFoundType) reportTypeCombo.getSelectedItem(),
                    itemNameField.getText(),
                    (Enums.ItemCategory) reportCategoryCombo.getSelectedItem(),
                    descArea.getText(),
                    date,
                    locationField.getText(),
                    contactField.getText()
            );
            itemNameField.setText("");
            locationField.setText("");
            descArea.setText("");
            UiComponents.showSuccess(this, "Lost & Found report posted!");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleMarkRecovered() {
        int row = table.getSelectedRow();
        if (row < 0 || reports == null || row >= reports.size()) {
            UiComponents.showError(this, "Select a Lost & Found report first.");
            return;
        }
        LostFoundReport report = reports.get(row);
        if (report.getStatus() == Enums.LostFoundStatus.RECOVERED) {
            UiComponents.showSuccess(this, "This item is already marked as Recovered.");
            return;
        }
        context.getCommunityController().markLostFoundRecovered(report);
        UiComponents.showSuccess(this, "Marked \"" + report.getItemName() + "\" as Recovered.");
        refreshData();
    }

    private void handleViewDetails() {
        int row = table.getSelectedRow();
        if (row < 0 || reports == null || row >= reports.size()) {
            UiComponents.showError(this, "Select a report to view details.");
            return;
        }
        LostFoundReport r = reports.get(row);
        UiComponents.showSuccess(this,
                r.getReportType().getLabel() + ": " + r.getItemName()
                        + "\nCategory: " + r.getCategory().getLabel()
                        + "\nDate: " + DateUtils.formatDate(r.getIncidentDate())
                        + "\nLocation: " + r.getLocation()
                        + "\nReporter: " + r.getReporterName()
                        + "\nContact: " + r.getContactInfo()
                        + "\nStatus: " + r.getStatus().getLabel()
                        + "\n\nDescription:\n" + r.getDescription());
    }
}
