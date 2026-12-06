package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * Student profile, account settings, password management, earned/locked badges, and received peer reviews.
 */
public class ProfilePanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private JLabel avatarName;
    private JLabel avatarMeta;
    private JTextField nameField;
    private JTextField deptField;
    private JComboBox<Integer> semCombo;
    private JTextField phoneField;
    private JCheckBox remindersCheck;

    private JPasswordField currentPassField;
    private JPasswordField newPassField;
    private JPasswordField confirmPassField;

    private JPanel badgesSummaryPanel;
    private JPanel reviewsListPanel;
    private JPanel damageListPanel;

    public ProfilePanel(DataContext context) {
        this.context = context;
        setBackground(ThemeManager.BG_MAIN);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        initUi();
    }

    private void initUi() {
        JPanel content = new JPanel();
        content.setBackground(ThemeManager.BG_MAIN);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel header = UiComponents.createPageHeader(
                "Profile & Settings",
                "Manage your campus details, password security, notification preferences, badges, and reviews",
                null);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(header);

        // Top Summary Banner
        UiComponents.RoundedCard banner = new UiComponents.RoundedCard(new BorderLayout(16, 6));
        banner.setBorder(new EmptyBorder(18, 22, 18, 22));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        avatarName = new JLabel("Student Name");
        avatarName.setFont(ThemeManager.FONT_TITLE);
        avatarMeta = new JLabel("USN • Email • Trust");
        avatarMeta.setFont(ThemeManager.FONT_BODY);
        avatarMeta.setForeground(ThemeManager.TEXT_SECONDARY);

        JPanel textStack = new JPanel();
        textStack.setOpaque(false);
        textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));
        textStack.add(avatarName);
        textStack.add(Box.createVerticalStrut(4));
        textStack.add(avatarMeta);
        banner.add(textStack, BorderLayout.CENTER);
        content.add(banner);
        content.add(Box.createVerticalStrut(16));

        // Middle 2-col: Profile Settings & Password Change
        JPanel settingsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        settingsRow.setOpaque(false);
        settingsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiComponents.RoundedCard profCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        profCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel profHead = new JLabel("Personal Details & Preferences");
        profHead.setFont(ThemeManager.FONT_SUBTITLE);

        JPanel profForm = new JPanel(new GridLayout(5, 2, 10, 10));
        profForm.setOpaque(false);
        nameField = UiComponents.createTextField("");
        deptField = UiComponents.createTextField("");
        semCombo = UiComponents.createComboBox(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8});
        phoneField = UiComponents.createTextField("");
        remindersCheck = new JCheckBox("Enable 24-hour due reminders", true);
        remindersCheck.setOpaque(false);

        profForm.add(new JLabel("Full Name"));
        profForm.add(nameField);
        profForm.add(new JLabel("Department"));
        profForm.add(deptField);
        profForm.add(new JLabel("Semester"));
        profForm.add(semCombo);
        profForm.add(new JLabel("Phone Number"));
        profForm.add(phoneField);
        profForm.add(new JLabel("Reminders"));
        profForm.add(remindersCheck);

        UiComponents.StyledButton saveProfBtn = new UiComponents.StyledButton("Save Profile Changes", UiComponents.ButtonVariant.PRIMARY);
        saveProfBtn.addActionListener(e -> handleSaveProfile());
        profCard.add(profHead, BorderLayout.NORTH);
        profCard.add(profForm, BorderLayout.CENTER);
        profCard.add(saveProfBtn, BorderLayout.SOUTH);

        UiComponents.RoundedCard passCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        passCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel passHead = new JLabel("Change Password (PBKDF2 Secured)");
        passHead.setFont(ThemeManager.FONT_SUBTITLE);

        JPanel passForm = new JPanel(new GridLayout(3, 2, 10, 12));
        passForm.setOpaque(false);
        currentPassField = UiComponents.createPasswordField();
        newPassField = UiComponents.createPasswordField();
        confirmPassField = UiComponents.createPasswordField();

        passForm.add(new JLabel("Current Password"));
        passForm.add(currentPassField);
        passForm.add(new JLabel("New Password"));
        passForm.add(newPassField);
        passForm.add(new JLabel("Confirm New Password"));
        passForm.add(confirmPassField);

        UiComponents.StyledButton updatePassBtn = new UiComponents.StyledButton("Update Password", UiComponents.ButtonVariant.SECONDARY);
        updatePassBtn.addActionListener(e -> handleChangePassword());
        passCard.add(passHead, BorderLayout.NORTH);
        passCard.add(passForm, BorderLayout.CENTER);
        passCard.add(updatePassBtn, BorderLayout.SOUTH);

        settingsRow.add(profCard);
        settingsRow.add(passCard);
        content.add(settingsRow);
        content.add(Box.createVerticalStrut(16));

        // Bottom: Badges + Reviews Received + Damage Reports
        JPanel bottomRow = new JPanel(new GridLayout(1, 3, 14, 0));
        bottomRow.setOpaque(false);
        bottomRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiComponents.RoundedCard badgesCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        badgesCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel bTitle = new JLabel("My Badges");
        bTitle.setFont(ThemeManager.FONT_SUBTITLE);
        badgesSummaryPanel = new JPanel();
        badgesSummaryPanel.setOpaque(false);
        badgesSummaryPanel.setLayout(new BoxLayout(badgesSummaryPanel, BoxLayout.Y_AXIS));
        badgesCard.add(bTitle, BorderLayout.NORTH);
        badgesCard.add(badgesSummaryPanel, BorderLayout.CENTER);

        UiComponents.RoundedCard reviewsCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        reviewsCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel rTitle = new JLabel("Peer Reviews Received");
        rTitle.setFont(ThemeManager.FONT_SUBTITLE);
        reviewsListPanel = new JPanel();
        reviewsListPanel.setOpaque(false);
        reviewsListPanel.setLayout(new BoxLayout(reviewsListPanel, BoxLayout.Y_AXIS));
        reviewsCard.add(rTitle, BorderLayout.NORTH);
        reviewsCard.add(reviewsListPanel, BorderLayout.CENTER);

        UiComponents.RoundedCard dmgCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        dmgCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel dTitle = new JLabel("Damage Reports Filed");
        dTitle.setFont(ThemeManager.FONT_SUBTITLE);
        damageListPanel = new JPanel();
        damageListPanel.setOpaque(false);
        damageListPanel.setLayout(new BoxLayout(damageListPanel, BoxLayout.Y_AXIS));
        dmgCard.add(dTitle, BorderLayout.NORTH);
        dmgCard.add(damageListPanel, BorderLayout.CENTER);

        bottomRow.add(badgesCard);
        bottomRow.add(reviewsCard);
        bottomRow.add(dmgCard);
        content.add(bottomRow);

        add(UiComponents.wrapScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        context.getBorrowingEligibilityService().recalculateForStudent(student.getId());
        avatarName.setText(student.getFullName());
        avatarMeta.setText(student.getUsn() + "  •  " + student.getEmail()
                + "  •  Trust Score: " + student.getTrustScore() + "/100 (" + student.getTrustLevel().getLabel() + ")"
                + "  •  Pending Cases: " + student.getUnresolvedCaseCount()
                + " (" + student.getBorrowingEligibility().getLabel() + ")");
        nameField.setText(student.getFullName());
        deptField.setText(student.getDepartment());
        semCombo.setSelectedItem(student.getSemester());
        phoneField.setText(student.getPhoneNumber());
        remindersCheck.setSelected(student.isDueRemindersEnabled());

        // Badges
        badgesSummaryPanel.removeAll();
        Map<Enums.AchievementType, Achievement> earned = context.getAchievementService().getEarnedMap(student.getId());
        for (Enums.AchievementType type : Enums.AchievementType.values()) {
            boolean has = earned.containsKey(type);
            JLabel lbl = new JLabel((has ? "✓ " : "○ ") + type.getTitle() + (has ? " (Earned)" : " (Locked)"));
            lbl.setFont(has ? ThemeManager.FONT_SMALL_BOLD : ThemeManager.FONT_SMALL);
            lbl.setForeground(has ? ThemeManager.SUCCESS : ThemeManager.TEXT_SECONDARY);
            lbl.setBorder(new EmptyBorder(3, 0, 3, 0));
            badgesSummaryPanel.add(lbl);
        }

        // Reviews
        reviewsListPanel.removeAll();
        List<Review> reviews = context.getCommunityController().getReviewsForUser(student.getId());
        if (reviews.isEmpty()) {
            JLabel empty = new JLabel("No peer reviews yet.");
            empty.setFont(ThemeManager.FONT_SMALL);
            empty.setForeground(ThemeManager.TEXT_SECONDARY);
            reviewsListPanel.add(empty);
        } else {
            for (Review r : reviews) {
                JLabel lbl = new JLabel("<html><b>" + UiComponents.escapeHtml(r.getReviewerName()) + "</b> ("
                        + String.format("%.1f★", r.getCompositeScore()) + ") on <i>"
                        + UiComponents.escapeHtml(r.getItemName()) + "</i><br><span style='color:#85847C;'>"
                        + UiComponents.escapeHtml(r.getComment()) + "</span></html>");
                lbl.setFont(ThemeManager.FONT_SMALL);
                lbl.setBorder(new EmptyBorder(4, 0, 6, 0));
                reviewsListPanel.add(lbl);
            }
        }

        // Damage reports
        damageListPanel.removeAll();
        List<DamageReport> dmgs = context.getCommunityController().getDamageReportsForUser(student.getId());
        if (dmgs.isEmpty()) {
            JLabel empty = new JLabel("No damage reports filed.");
            empty.setFont(ThemeManager.FONT_SMALL);
            empty.setForeground(ThemeManager.TEXT_SECONDARY);
            damageListPanel.add(empty);
        } else {
            for (DamageReport dr : dmgs) {
                JLabel lbl = new JLabel("<html><b>" + UiComponents.escapeHtml(dr.getItemName()) + "</b> ["
                        + dr.getStatus().getLabel() + "]<br><span style='color:#85847C;'>"
                        + DateUtils.formatDate(dr.getReportDate()) + " — "
                        + UiComponents.escapeHtml(dr.getDescription()) + "</span></html>");
                lbl.setFont(ThemeManager.FONT_SMALL);
                lbl.setBorder(new EmptyBorder(4, 0, 6, 0));
                damageListPanel.add(lbl);
            }
        }

        revalidate();
        repaint();
    }

    private void handleSaveProfile() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;
        try {
            int sem = semCombo.getSelectedItem() instanceof Integer i ? i : 3;
            context.getAuthController().updateProfile(
                    student, nameField.getText(), deptField.getText(), sem,
                    phoneField.getText(), remindersCheck.isSelected());
            UiComponents.showSuccess(this, "Profile and preferences saved.");
            refreshData();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void handleChangePassword() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;
        try {
            context.getAuthController().changePassword(
                    student,
                    new String(currentPassField.getPassword()),
                    new String(newPassField.getPassword()),
                    new String(confirmPassField.getPassword())
            );
            currentPassField.setText("");
            newPassField.setText("");
            confirmPassField.setText("");
            UiComponents.showSuccess(this, "Password updated securely.");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
