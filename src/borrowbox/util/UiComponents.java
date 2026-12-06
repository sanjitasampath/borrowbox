package borrowbox.util;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Reusable warm-neutral custom Swing components with rounded surfaces, hover states, and refined typography.
 */
public final class UiComponents {
    private UiComponents() {}

    public enum ButtonVariant {
        PRIMARY, SECONDARY, GHOST, DANGER
    }

    public static class RoundedCard extends JPanel {
        private int radius = 14;
        private Color fillColor = ThemeManager.BG_CARD;
        private Color borderColor = ThemeManager.BORDER;
        private boolean drawShadow = true;

        public RoundedCard() {
            setOpaque(false);
        }

        public RoundedCard(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        public RoundedCard(int radius, Color fillColor, Color borderColor, boolean drawShadow) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            this.drawShadow = drawShadow;
            setOpaque(false);
        }

        public void setFillColor(Color fillColor) {
            this.fillColor = fillColor;
            repaint();
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int shadowOffset = drawShadow ? 2 : 0;

            if (drawShadow) {
                g2.setColor(ThemeManager.SHADOW);
                g2.fill(new RoundRectangle2D.Double(1, 2, w - 2, h - 2, radius, radius));
            }
            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1 - shadowOffset, radius, radius));
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2 - shadowOffset, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class StyledButton extends JButton {
        private final ButtonVariant variant;
        private boolean hovered = false;
        private boolean pressed = false;
        private int radius = 10;

        public StyledButton(String text, ButtonVariant variant) {
            super(text);
            this.variant = variant;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(ThemeManager.FONT_BODY_BOLD);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override
                public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override
                public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override
                public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        public void setRadius(int radius) {
            this.radius = radius;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg;
            Color fg;
            Color border = null;

            switch (variant) {
                case PRIMARY -> {
                    bg = pressed ? ThemeManager.HIGHLIGHT.darker()
                            : (hovered ? ThemeManager.HIGHLIGHT : ThemeManager.ACCENT_PRIMARY);
                    fg = Color.WHITE;
                    if (!isEnabled()) {
                        bg = ThemeManager.BG_SECONDARY;
                        fg = ThemeManager.TEXT_SECONDARY;
                    }
                }
                case SECONDARY -> {
                    bg = pressed ? ThemeManager.BORDER
                            : (hovered ? ThemeManager.BG_HOVER : ThemeManager.BG_SECONDARY);
                    fg = ThemeManager.TEXT_MAIN;
                    border = ThemeManager.BORDER;
                }
                case DANGER -> {
                    bg = pressed ? ThemeManager.ERROR.darker()
                            : (hovered ? new Color(0xA6, 0x67, 0x63) : ThemeManager.ERROR);
                    fg = Color.WHITE;
                }
                default -> { // GHOST
                    bg = pressed ? ThemeManager.BG_SECONDARY
                            : (hovered ? ThemeManager.BG_HOVER : new Color(0, 0, 0, 0));
                    fg = ThemeManager.TEXT_MAIN;
                    border = ThemeManager.BORDER;
                }
            }

            setForeground(fg);
            if (bg.getAlpha() > 0) {
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            }
            if (border != null) {
                g2.setColor(border);
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class StatusBadge extends JLabel {
        private Color pillBg;
        private Color pillFg;

        public StatusBadge(String text) {
            super(text, SwingConstants.CENTER);
            setFont(ThemeManager.FONT_SMALL_BOLD);
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
            updateStatus(text);
        }

        public void updateStatus(String text) {
            setText(text == null ? "" : text);
            this.pillFg = ThemeManager.statusColor(text);
            this.pillBg = ThemeManager.statusTint(text);
            setForeground(pillFg);
            repaint();
        }

        public void setCustomColors(Color bg, Color fg) {
            this.pillBg = bg;
            this.pillFg = fg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JTextField createTextField(String placeholder) {
        JTextField field = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && placeholder != null && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(ThemeManager.TEXT_SECONDARY);
                    g2.setFont(ThemeManager.FONT_BODY);
                    Insets ins = getInsets();
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, ins.left, y);
                    g2.dispose();
                }
            }
        };
        styleInputField(field);
        return field;
    }

    public static JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        styleInputField(field);
        return field;
    }

    public static void styleInputField(JComponent field) {
        field.setFont(ThemeManager.FONT_BODY);
        field.setBackground(ThemeManager.BG_CARD);
        field.setForeground(ThemeManager.TEXT_MAIN);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true),
                new EmptyBorder(8, 11, 8, 11)
        ));
    }

    public static JTextArea createTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(ThemeManager.FONT_BODY);
        area.setBackground(ThemeManager.BG_CARD);
        area.setForeground(ThemeManager.TEXT_MAIN);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        return area;
    }

    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        combo.setFont(ThemeManager.FONT_BODY);
        combo.setBackground(ThemeManager.BG_CARD);
        combo.setForeground(ThemeManager.TEXT_MAIN);
        combo.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true));
        return combo;
    }

    public static JScrollPane wrapScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(ThemeManager.BG_MAIN);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static JScrollPane wrapCardScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true));
        sp.getViewport().setBackground(ThemeManager.BG_CARD);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(38);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(ThemeManager.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setBackground(ThemeManager.BG_CARD);
        table.setSelectionBackground(ThemeManager.BG_SECONDARY);
        table.setSelectionForeground(ThemeManager.TEXT_MAIN);
        table.setFont(ThemeManager.FONT_BODY);

        JTableHeader header = table.getTableHeader();
        header.setBackground(ThemeManager.BG_SECONDARY);
        header.setForeground(ThemeManager.TEXT_MAIN);
        header.setFont(ThemeManager.FONT_SMALL_BOLD);
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                if (isSelected) {
                    setBackground(ThemeManager.BG_SECONDARY);
                    setForeground(ThemeManager.TEXT_MAIN);
                } else {
                    setBackground(row % 2 == 0 ? ThemeManager.BG_CARD : ThemeManager.BG_ROW_ALT);
                    setForeground(ThemeManager.TEXT_MAIN);
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static TableCellRenderer statusColumnRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 7));
                wrapper.setBackground(isSelected ? ThemeManager.BG_SECONDARY
                        : (row % 2 == 0 ? ThemeManager.BG_CARD : ThemeManager.BG_ROW_ALT));
                StatusBadge badge = new StatusBadge(value == null ? "-" : value.toString());
                wrapper.add(badge);
                return wrapper;
            }
        };
    }

    public static JPanel createPageHeader(String title, String subtitle, JComponent rightAction) {
        JPanel header = new JPanel(new BorderLayout(16, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemeManager.FONT_DISPLAY);
        titleLbl.setForeground(ThemeManager.TEXT_MAIN);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(ThemeManager.FONT_BODY);
        subLbl.setForeground(ThemeManager.TEXT_SECONDARY);

        left.add(titleLbl);
        left.add(Box.createVerticalStrut(3));
        left.add(subLbl);
        header.add(left, BorderLayout.CENTER);

        if (rightAction != null) {
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            right.setOpaque(false);
            right.add(rightAction);
            header.add(right, BorderLayout.EAST);
        }
        return header;
    }

    public static RoundedCard createStatCard(String label, String value, String hint, Color accentColor) {
        RoundedCard card = new RoundedCard(new BorderLayout(6, 6));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel titleLbl = new JLabel(label);
        titleLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        titleLbl.setForeground(ThemeManager.TEXT_SECONDARY);
        top.add(titleLbl, BorderLayout.WEST);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentColor);
                g2.fillOval(0, 2, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(12, 14));
        top.add(dot, BorderLayout.EAST);

        JLabel valueLbl = new JLabel(value);
        valueLbl.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 26));
        valueLbl.setForeground(ThemeManager.TEXT_MAIN);

        JLabel hintLbl = new JLabel(hint);
        hintLbl.setFont(ThemeManager.FONT_MICRO);
        hintLbl.setForeground(ThemeManager.TEXT_SECONDARY);

        card.add(top, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);
        card.add(hintLbl, BorderLayout.SOUTH);
        return card;
    }

    public static JPanel createEmptyState(IconFactory.IconType iconType, String title, String message) {
        RoundedCard card = new RoundedCard(new GridBagLayout());
        card.setBorder(new EmptyBorder(36, 24, 36, 24));
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel iconLbl = new JLabel(IconFactory.icon(iconType, 42, ThemeManager.ACCENT_SECONDARY));
        iconLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemeManager.FONT_SUBTITLE);
        titleLbl.setForeground(ThemeManager.TEXT_MAIN);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msgLbl = new JLabel("<html><div style='text-align:center;width:320px;'>" + escapeHtml(message) + "</div></html>");
        msgLbl.setFont(ThemeManager.FONT_BODY);
        msgLbl.setForeground(ThemeManager.TEXT_SECONDARY);
        msgLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        msgLbl.setHorizontalAlignment(SwingConstants.CENTER);

        inner.add(iconLbl);
        inner.add(Box.createVerticalStrut(12));
        inner.add(titleLbl);
        inner.add(Box.createVerticalStrut(6));
        inner.add(msgLbl);

        card.add(inner);
        return card;
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "BorrowBox", JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "BorrowBox", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean showConfirm(Component parent, String title, String message) {
        int res = JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return res == JOptionPane.YES_OPTION;
    }

    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;");
    }
}
