package borrowbox.view;

import borrowbox.model.Achievement;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.model.TrustScoreEntry;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.util.List;
import java.util.Map;

/**
 * Displays the student's Borrower Trust Score gauge, reliability breakdown, score history, and achievement badges.
 */
public class TrustScorePanel extends JPanel implements RefreshablePanel {
    private final DataContext context;

    private TrustGaugePanel gaugePanel;
    private JLabel levelBadgeHolder;
    private UiComponents.StatusBadge levelBadge;
    private JPanel metricsPanel;
    private JPanel badgesGrid;
    private DefaultTableModel historyModel;

    public TrustScorePanel(DataContext context) {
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
                "Trust Score & Achievements",
                "Build campus credibility through punctual returns (+5), avoid late penalties (-5), and unlock badges",
                null);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(header);

        // Top Summary Row
        JPanel topRow = new JPanel(new BorderLayout(16, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 225));

        UiComponents.RoundedCard gaugeCard = new UiComponents.RoundedCard(new BorderLayout(0, 8));
        gaugeCard.setBorder(new EmptyBorder(16, 22, 16, 22));
        gaugeCard.setPreferredSize(new Dimension(260, 220));

        gaugePanel = new TrustGaugePanel();
        levelBadge = new UiComponents.StatusBadge("Excellent");
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.CENTER));
        badgeWrap.setOpaque(false);
        badgeWrap.add(levelBadge);

        gaugeCard.add(gaugePanel, BorderLayout.CENTER);
        gaugeCard.add(badgeWrap, BorderLayout.SOUTH);

        metricsPanel = new JPanel(new GridLayout(2, 3, 12, 12));
        metricsPanel.setOpaque(false);

        topRow.add(gaugeCard, BorderLayout.WEST);
        topRow.add(metricsPanel, BorderLayout.CENTER);
        content.add(topRow);
        content.add(Box.createVerticalStrut(18));

        // Achievements Grid
        UiComponents.RoundedCard achCard = new UiComponents.RoundedCard(new BorderLayout(0, 12));
        achCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        achCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel achTitle = new JLabel("Achievements & Campus Badges");
        achTitle.setFont(ThemeManager.FONT_TITLE);
        badgesGrid = new JPanel(new GridLayout(2, 3, 12, 12));
        badgesGrid.setOpaque(false);

        achCard.add(achTitle, BorderLayout.NORTH);
        achCard.add(badgesGrid, BorderLayout.CENTER);
        content.add(achCard);
        content.add(Box.createVerticalStrut(18));

        // Trust Score History Table
        UiComponents.RoundedCard histCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        histCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        histCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        histCard.setPreferredSize(new Dimension(0, 240));

        JLabel histTitle = new JLabel("Trust Score Activity Log");
        histTitle.setFont(ThemeManager.FONT_TITLE);

        historyModel = new DefaultTableModel(
                new String[]{"Timestamp", "Transaction", "Related Case / Fine", "Change", "Score After", "Reason"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable histTable = new JTable(historyModel);
        UiComponents.styleTable(histTable);

        histCard.add(histTitle, BorderLayout.NORTH);
        histCard.add(UiComponents.wrapCardScroll(histTable), BorderLayout.CENTER);
        content.add(histCard);

        add(UiComponents.wrapScroll(content), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = context.getAuthController().getCurrentStudent();
        if (student == null) return;

        context.getAchievementService().evaluateAndUnlock(student);

        int score = student.getTrustScore();
        Enums.TrustLevel level = student.getTrustLevel();
        gaugePanel.setScore(score);
        levelBadge.updateStatus(level.getLabel());

        metricsPanel.removeAll();
        metricsPanel.add(UiComponents.createStatCard("Success Rate",
                String.format("%.0f%%", student.getSuccessRate()),
                "On-time ratio", ThemeManager.SUCCESS));
        metricsPanel.add(UiComponents.createStatCard("Total Borrowed",
                String.valueOf(student.getTotalBorrowed()),
                "Approved borrowings", ThemeManager.HIGHLIGHT));
        metricsPanel.add(UiComponents.createStatCard("On-Time Returns",
                String.valueOf(student.getTotalReturnedOnTime()),
                "+5 trust pts each", ThemeManager.SUCCESS));
        metricsPanel.add(UiComponents.createStatCard("Late Returns",
                String.valueOf(student.getTotalLateReturns()),
                "-5 trust pts each", student.getTotalLateReturns() > 0 ? ThemeManager.WARNING : ThemeManager.TEXT_SECONDARY));
        metricsPanel.add(UiComponents.createStatCard("Items Lent",
                String.valueOf(student.getTotalLent()),
                "Completed loans", ThemeManager.ACCENT_PRIMARY));
        metricsPanel.add(UiComponents.createStatCard("Peer Rating",
                student.getReviewCount() > 0 ? String.format("%.1f / 5.0", student.getAverageRating()) : "No ratings",
                student.getReviewCount() + " reviews", ThemeManager.ACCENT_SECONDARY));

        // Badges
        Map<Enums.AchievementType, Achievement> earnedMap = context.getAchievementService().getEarnedMap(student.getId());
        badgesGrid.removeAll();
        for (Enums.AchievementType type : Enums.AchievementType.values()) {
            Achievement earned = earnedMap.get(type);
            boolean unlocked = earned != null;

            UiComponents.RoundedCard badgeCard = new UiComponents.RoundedCard(
                    12,
                    unlocked ? ThemeManager.BG_SAGE_TINT : ThemeManager.BG_MAIN,
                    unlocked ? ThemeManager.ACCENT_PRIMARY : ThemeManager.BORDER,
                    false);
            badgeCard.setLayout(new BorderLayout(10, 6));
            badgeCard.setBorder(new EmptyBorder(12, 14, 12, 14));

            JLabel icon = new JLabel(IconFactory.icon(
                    unlocked ? IconFactory.IconType.SHIELD : IconFactory.IconType.STAR,
                    24,
                    unlocked ? ThemeManager.SUCCESS : ThemeManager.TEXT_SECONDARY));

            JPanel txt = new JPanel();
            txt.setOpaque(false);
            txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
            JLabel t = new JLabel(type.getTitle());
            t.setFont(ThemeManager.FONT_SMALL_BOLD);
            t.setForeground(unlocked ? ThemeManager.TEXT_MAIN : ThemeManager.TEXT_SECONDARY);
            JLabel d = new JLabel("<html><div style='width:180px;'>" + UiComponents.escapeHtml(type.getDescription()) + "</div></html>");
            d.setFont(ThemeManager.FONT_MICRO);
            d.setForeground(ThemeManager.TEXT_SECONDARY);
            JLabel st = new JLabel(unlocked
                    ? "Unlocked " + DateUtils.formatDate(earned.getUnlockedAt().toLocalDate())
                    : "Locked");
            st.setFont(ThemeManager.FONT_MICRO);
            st.setForeground(unlocked ? ThemeManager.SUCCESS : ThemeManager.TEXT_SECONDARY);

            txt.add(t);
            txt.add(Box.createVerticalStrut(3));
            txt.add(d);
            txt.add(Box.createVerticalStrut(4));
            txt.add(st);

            badgeCard.add(icon, BorderLayout.WEST);
            badgeCard.add(txt, BorderLayout.CENTER);
            badgesGrid.add(badgeCard);
        }

        // History
        historyModel.setRowCount(0);
        List<TrustScoreEntry> entries = context.getTrustScoreService().getHistoryForStudent(student.getId());
        for (TrustScoreEntry entry : entries) {
            String deltaStr = (entry.getDelta() >= 0 ? "+" : "") + entry.getDelta();
            String ref = entry.getReferenceId() == null || entry.getReferenceId().isBlank() ? "-" : entry.getReferenceId();
            historyModel.addRow(new Object[]{
                    DateUtils.formatDateTime(entry.getTimestamp()),
                    entry.getTransactionId(),
                    ref,
                    deltaStr,
                    entry.getScoreAfter() + "/100",
                    entry.getReason()
            });
        }

        revalidate();
        repaint();
    }

    private static final class TrustGaugePanel extends JPanel {
        private int score = 100;

        TrustGaugePanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(170, 150));
        }

        void setScore(int score) {
            this.score = score;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight()) - 20;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;

            g2.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(ThemeManager.BG_SECONDARY);
            g2.draw(new Arc2D.Double(x, y, size, size, 225, -270, Arc2D.OPEN));

            Color arcColor = score >= 90 ? ThemeManager.SUCCESS
                    : (score >= 75 ? ThemeManager.HIGHLIGHT
                    : (score >= 50 ? ThemeManager.WARNING : ThemeManager.ERROR));
            g2.setColor(arcColor);
            double sweep = -270.0 * (score / 100.0);
            g2.draw(new Arc2D.Double(x, y, size, size, 225, sweep, Arc2D.OPEN));

            g2.setColor(ThemeManager.TEXT_MAIN);
            g2.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 32));
            String sText = String.valueOf(score);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(sText, (getWidth() - fm.stringWidth(sText)) / 2, getHeight() / 2 + 8);

            g2.setColor(ThemeManager.TEXT_SECONDARY);
            g2.setFont(ThemeManager.FONT_MICRO);
            String cap = "TRUST SCORE";
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(cap, (getWidth() - fm2.stringWidth(cap)) / 2, getHeight() / 2 + 28);
            g2.dispose();
        }
    }
}
