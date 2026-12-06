package borrowbox.util;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Generates crisp vector line icons, the BorrowBox emblem, and deterministic handover QR matrices using Java2D.
 */
public final class IconFactory {
    public enum IconType {
        LOGO, DASHBOARD, EXPLORE, ADD_ITEM, BORROWINGS, RETURNS, REQUESTS,
        HISTORY, TRUST, LOST_FOUND, WISHLIST, NOTIFICATIONS, PROFILE, LOGOUT,
        ADMIN, SEARCH, STAR, CHECK, ALERT, CALENDAR, SHIELD, QR, HEART
    }

    private IconFactory() {}

    public static Icon icon(IconType type, int size, Color color) {
        return new VectorIcon(type, size, color);
    }

    /**
     * Paints a crisp 21x21 deterministic QR-style verification matrix derived from a handover token.
     */
    public static JComponent createHandoverQrPanel(String token, int pixelSize) {
        return new JPanel() {
            {
                setPreferredSize(new Dimension(pixelSize, pixelSize));
                setMinimumSize(new Dimension(pixelSize, pixelSize));
                setMaximumSize(new Dimension(pixelSize, pixelSize));
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int pad = 10;
                int size = Math.min(getWidth(), getHeight());
                g2.setColor(ThemeManager.BG_CARD);
                g2.fillRoundRect(0, 0, size - 1, size - 1, 14, 14);
                g2.setColor(ThemeManager.BORDER);
                g2.drawRoundRect(0, 0, size - 1, size - 1, 14, 14);

                int grid = 21;
                int cell = Math.max(2, (size - pad * 2) / grid);
                int offset = (size - cell * grid) / 2;

                boolean[][] matrix = buildMatrix(token == null ? "BORROWBOX" : token, grid);
                g2.setColor(ThemeManager.TEXT_MAIN);
                for (int r = 0; r < grid; r++) {
                    for (int c = 0; c < grid; c++) {
                        if (matrix[r][c]) {
                            g2.fillRoundRect(offset + c * cell, offset + r * cell, cell, cell, 2, 2);
                        }
                    }
                }
                g2.dispose();
            }
        };
    }

    private static boolean[][] buildMatrix(String token, int grid) {
        boolean[][] m = new boolean[grid][grid];
        drawFinder(m, 0, 0);
        drawFinder(m, 0, grid - 7);
        drawFinder(m, grid - 7, 0);

        byte[] digest;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            digest = md.digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            digest = token.getBytes(StandardCharsets.UTF_8);
        }

        int bitIndex = 0;
        for (int r = 0; r < grid; r++) {
            for (int c = 0; c < grid; c++) {
                boolean inTopLeft = r < 8 && c < 8;
                boolean inTopRight = r < 8 && c >= grid - 8;
                boolean inBottomLeft = r >= grid - 8 && c < 8;
                if (inTopLeft || inTopRight || inBottomLeft) continue;
                int byteIdx = (bitIndex / 8) % digest.length;
                int bit = (digest[byteIdx] >> (bitIndex % 8)) & 1;
                m[r][c] = bit == 1;
                bitIndex++;
            }
        }
        return m;
    }

    private static void drawFinder(boolean[][] m, int row, int col) {
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 7; c++) {
                boolean border = r == 0 || r == 6 || c == 0 || c == 6;
                boolean center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                m[row + r][col + c] = border || center;
            }
        }
    }

    private static final class VectorIcon implements Icon {
        private final IconType type;
        private final int size;
        private final Color color;

        VectorIcon(IconType type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() { return size; }

        @Override
        public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.setColor(color);
            float stroke = Math.max(1.4f, size / 12f);
            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            double s = size;
            switch (type) {
                case LOGO -> drawBoxLogo(g2, s);
                case DASHBOARD -> drawDashboard(g2, s);
                case EXPLORE -> drawExplore(g2, s);
                case ADD_ITEM -> drawAdd(g2, s);
                case BORROWINGS -> drawBorrowings(g2, s);
                case RETURNS -> drawReturns(g2, s);
                case REQUESTS -> drawRequests(g2, s);
                case HISTORY -> drawHistory(g2, s);
                case TRUST -> drawShield(g2, s);
                case LOST_FOUND -> drawPin(g2, s);
                case WISHLIST, HEART -> drawHeart(g2, s);
                case NOTIFICATIONS -> drawBell(g2, s);
                case PROFILE -> drawUser(g2, s);
                case LOGOUT -> drawLogout(g2, s);
                case ADMIN -> drawSliders(g2, s);
                case SEARCH -> drawSearch(g2, s);
                case STAR -> drawStar(g2, s);
                case CHECK -> drawCheck(g2, s);
                case ALERT -> drawAlert(g2, s);
                case CALENDAR -> drawCalendar(g2, s);
                case SHIELD -> drawShield(g2, s);
                case QR -> drawQr(g2, s);
            }
            g2.dispose();
        }

        private void drawBoxLogo(Graphics2D g2, double s) {
            Path2D hex = new Path2D.Double();
            hex.moveTo(s * 0.5, s * 0.1);
            hex.lineTo(s * 0.88, s * 0.3);
            hex.lineTo(s * 0.88, s * 0.7);
            hex.lineTo(s * 0.5, s * 0.9);
            hex.lineTo(s * 0.12, s * 0.7);
            hex.lineTo(s * 0.12, s * 0.3);
            hex.closePath();
            g2.draw(hex);
            g2.draw(new Line2D.Double(s * 0.12, s * 0.3, s * 0.5, s * 0.5));
            g2.draw(new Line2D.Double(s * 0.88, s * 0.3, s * 0.5, s * 0.5));
            g2.draw(new Line2D.Double(s * 0.5, s * 0.5, s * 0.5, s * 0.9));
        }

        private void drawDashboard(Graphics2D g2, double s) {
            double r = s * 0.32;
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.14, r, r, 3, 3));
            g2.draw(new RoundRectangle2D.Double(s * 0.54, s * 0.14, r, r, 3, 3));
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.54, r, r, 3, 3));
            g2.draw(new RoundRectangle2D.Double(s * 0.54, s * 0.54, r, r, 3, 3));
        }

        private void drawExplore(Graphics2D g2, double s) {
            g2.draw(new Ellipse2D.Double(s * 0.14, s * 0.14, s * 0.72, s * 0.72));
            Path2D needle = new Path2D.Double();
            needle.moveTo(s * 0.65, s * 0.35);
            needle.lineTo(s * 0.55, s * 0.58);
            needle.lineTo(s * 0.35, s * 0.65);
            needle.lineTo(s * 0.45, s * 0.42);
            needle.closePath();
            g2.draw(needle);
        }

        private void drawAdd(Graphics2D g2, double s) {
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.14, s * 0.72, s * 0.72, 5, 5));
            g2.draw(new Line2D.Double(s * 0.5, s * 0.32, s * 0.5, s * 0.68));
            g2.draw(new Line2D.Double(s * 0.32, s * 0.5, s * 0.68, s * 0.5));
        }

        private void drawBorrowings(Graphics2D g2, double s) {
            g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.24, s * 0.68, s * 0.6, 5, 5));
            g2.draw(new Arc2D.Double(s * 0.34, s * 0.12, s * 0.32, s * 0.24, 0, 180, Arc2D.OPEN));
        }

        private void drawReturns(Graphics2D g2, double s) {
            g2.draw(new Arc2D.Double(s * 0.16, s * 0.18, s * 0.68, s * 0.64, 45, 250, Arc2D.OPEN));
            g2.draw(new Line2D.Double(s * 0.65, s * 0.18, s * 0.80, s * 0.28));
            g2.draw(new Line2D.Double(s * 0.80, s * 0.28, s * 0.66, s * 0.38));
        }

        private void drawRequests(Graphics2D g2, double s) {
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.2, s * 0.72, s * 0.6, 4, 4));
            g2.draw(new Line2D.Double(s * 0.16, s * 0.24, s * 0.5, s * 0.54));
            g2.draw(new Line2D.Double(s * 0.84, s * 0.24, s * 0.5, s * 0.54));
        }

        private void drawHistory(Graphics2D g2, double s) {
            g2.draw(new Ellipse2D.Double(s * 0.15, s * 0.15, s * 0.7, s * 0.7));
            g2.draw(new Line2D.Double(s * 0.5, s * 0.3, s * 0.5, s * 0.52));
            g2.draw(new Line2D.Double(s * 0.5, s * 0.52, s * 0.66, s * 0.62));
        }

        private void drawShield(Graphics2D g2, double s) {
            Path2D p = new Path2D.Double();
            p.moveTo(s * 0.5, s * 0.12);
            p.lineTo(s * 0.84, s * 0.26);
            p.curveTo(s * 0.84, s * 0.58, s * 0.7, s * 0.78, s * 0.5, s * 0.88);
            p.curveTo(s * 0.3, s * 0.78, s * 0.16, s * 0.58, s * 0.16, s * 0.26);
            p.closePath();
            g2.draw(p);
            g2.draw(new Line2D.Double(s * 0.36, s * 0.5, s * 0.46, s * 0.6));
            g2.draw(new Line2D.Double(s * 0.46, s * 0.6, s * 0.66, s * 0.38));
        }

        private void drawPin(Graphics2D g2, double s) {
            g2.draw(new Arc2D.Double(s * 0.22, s * 0.14, s * 0.56, s * 0.56, -20, 220, Arc2D.OPEN));
            g2.draw(new Line2D.Double(s * 0.24, s * 0.5, s * 0.5, s * 0.88));
            g2.draw(new Line2D.Double(s * 0.76, s * 0.5, s * 0.5, s * 0.88));
            g2.draw(new Ellipse2D.Double(s * 0.41, s * 0.32, s * 0.18, s * 0.18));
        }

        private void drawHeart(Graphics2D g2, double s) {
            Path2D p = new Path2D.Double();
            p.moveTo(s * 0.5, s * 0.82);
            p.curveTo(s * 0.14, s * 0.56, s * 0.14, s * 0.24, s * 0.34, s * 0.22);
            p.curveTo(s * 0.44, s * 0.21, s * 0.5, s * 0.3, s * 0.5, s * 0.34);
            p.curveTo(s * 0.5, s * 0.3, s * 0.56, s * 0.21, s * 0.66, s * 0.22);
            p.curveTo(s * 0.86, s * 0.24, s * 0.86, s * 0.56, s * 0.5, s * 0.82);
            g2.draw(p);
        }

        private void drawBell(Graphics2D g2, double s) {
            Path2D p = new Path2D.Double();
            p.moveTo(s * 0.26, s * 0.66);
            p.lineTo(s * 0.26, s * 0.42);
            p.curveTo(s * 0.26, s * 0.2, s * 0.74, s * 0.2, s * 0.74, s * 0.42);
            p.lineTo(s * 0.74, s * 0.66);
            p.lineTo(s * 0.82, s * 0.72);
            p.lineTo(s * 0.18, s * 0.72);
            p.closePath();
            g2.draw(p);
            g2.draw(new Arc2D.Double(s * 0.4, s * 0.72, s * 0.2, s * 0.14, 180, 180, Arc2D.OPEN));
        }

        private void drawUser(Graphics2D g2, double s) {
            g2.draw(new Ellipse2D.Double(s * 0.34, s * 0.16, s * 0.32, s * 0.32));
            g2.draw(new Arc2D.Double(s * 0.18, s * 0.54, s * 0.64, s * 0.46, 0, 180, Arc2D.OPEN));
        }

        private void drawLogout(Graphics2D g2, double s) {
            Path2D door = new Path2D.Double();
            door.moveTo(s * 0.48, s * 0.16);
            door.lineTo(s * 0.2, s * 0.16);
            door.lineTo(s * 0.2, s * 0.84);
            door.lineTo(s * 0.48, s * 0.84);
            g2.draw(door);
            g2.draw(new Line2D.Double(s * 0.42, s * 0.5, s * 0.84, s * 0.5));
            g2.draw(new Line2D.Double(s * 0.68, s * 0.34, s * 0.84, s * 0.5));
            g2.draw(new Line2D.Double(s * 0.68, s * 0.66, s * 0.84, s * 0.5));
        }

        private void drawSliders(Graphics2D g2, double s) {
            g2.draw(new Line2D.Double(s * 0.16, s * 0.3, s * 0.84, s * 0.3));
            g2.draw(new Line2D.Double(s * 0.16, s * 0.52, s * 0.84, s * 0.52));
            g2.draw(new Line2D.Double(s * 0.16, s * 0.74, s * 0.84, s * 0.74));
            g2.fill(new Ellipse2D.Double(s * 0.28, s * 0.22, s * 0.14, s * 0.14));
            g2.fill(new Ellipse2D.Double(s * 0.58, s * 0.44, s * 0.14, s * 0.14));
            g2.fill(new Ellipse2D.Double(s * 0.36, s * 0.66, s * 0.14, s * 0.14));
        }

        private void drawSearch(Graphics2D g2, double s) {
            g2.draw(new Ellipse2D.Double(s * 0.16, s * 0.16, s * 0.52, s * 0.52));
            g2.draw(new Line2D.Double(s * 0.6, s * 0.6, s * 0.84, s * 0.84));
        }

        private void drawStar(Graphics2D g2, double s) {
            Path2D p = new Path2D.Double();
            double cx = s / 2.0, cy = s / 2.0, outer = s * 0.38, inner = s * 0.17;
            for (int i = 0; i < 10; i++) {
                double angle = Math.toRadians(-90 + i * 36);
                double r = (i % 2 == 0) ? outer : inner;
                double px = cx + Math.cos(angle) * r;
                double py = cy + Math.sin(angle) * r;
                if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            p.closePath();
            g2.draw(p);
        }

        private void drawCheck(Graphics2D g2, double s) {
            g2.draw(new Line2D.Double(s * 0.2, s * 0.52, s * 0.42, s * 0.74));
            g2.draw(new Line2D.Double(s * 0.42, s * 0.74, s * 0.82, s * 0.28));
        }

        private void drawAlert(Graphics2D g2, double s) {
            g2.draw(new Ellipse2D.Double(s * 0.14, s * 0.14, s * 0.72, s * 0.72));
            g2.draw(new Line2D.Double(s * 0.5, s * 0.3, s * 0.5, s * 0.54));
            g2.fill(new Ellipse2D.Double(s * 0.46, s * 0.64, s * 0.08, s * 0.08));
        }

        private void drawCalendar(Graphics2D g2, double s) {
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.2, s * 0.72, s * 0.64, 4, 4));
            g2.draw(new Line2D.Double(s * 0.14, s * 0.38, s * 0.86, s * 0.38));
            g2.draw(new Line2D.Double(s * 0.34, s * 0.12, s * 0.34, s * 0.26));
            g2.draw(new Line2D.Double(s * 0.66, s * 0.12, s * 0.66, s * 0.26));
        }

        private void drawQr(Graphics2D g2, double s) {
            g2.draw(new Rectangle2D.Double(s * 0.16, s * 0.16, s * 0.26, s * 0.26));
            g2.draw(new Rectangle2D.Double(s * 0.58, s * 0.16, s * 0.26, s * 0.26));
            g2.draw(new Rectangle2D.Double(s * 0.16, s * 0.58, s * 0.26, s * 0.26));
            g2.draw(new Rectangle2D.Double(s * 0.58, s * 0.58, s * 0.12, s * 0.12));
            g2.draw(new Rectangle2D.Double(s * 0.72, s * 0.72, s * 0.12, s * 0.12));
        }
    }
}
