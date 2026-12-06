package borrowbox.util;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized warm-neutral aesthetic palette, typography, and Swing Look-and-Feel configuration.
 */
public final class ThemeManager {
    // Exact Warm-Neutral Colour Palette
    public static final Color BG_MAIN = Color.decode("#F7F5F0");        // Warm Ivory
    public static final Color BG_SECONDARY = Color.decode("#EAE5DC");   // Soft Beige
    public static final Color BG_CARD = Color.decode("#FFFEFA");        // Off White
    public static final Color ACCENT_PRIMARY = Color.decode("#9BAA91"); // Muted Sage
    public static final Color ACCENT_SECONDARY = Color.decode("#B7A99A"); // Warm Taupe
    public static final Color HIGHLIGHT = Color.decode("#858C70");      // Dusty Olive
    public static final Color TEXT_MAIN = Color.decode("#343630");      // Deep Charcoal
    public static final Color TEXT_SECONDARY = Color.decode("#85847C"); // Warm Grey
    public static final Color BORDER = Color.decode("#DDD9D0");         // Light Stone
    public static final Color SUCCESS = Color.decode("#758D72");        // Muted Green
    public static final Color WARNING = Color.decode("#C48D70");        // Muted Terracotta
    public static final Color ERROR = Color.decode("#B77975");          // Dusty Rose

    // Subtle derived tints for hover, pills, and alternating rows
    public static final Color BG_HOVER = Color.decode("#F1EDE4");
    public static final Color BG_ROW_ALT = Color.decode("#FAF8F3");
    public static final Color BG_SAGE_TINT = new Color(0x9B, 0xAA, 0x91, 34);
    public static final Color BG_OLIVE_TINT = new Color(0x85, 0x8C, 0x70, 28);
    public static final Color BG_SUCCESS_TINT = new Color(0x75, 0x8D, 0x72, 30);
    public static final Color BG_WARNING_TINT = new Color(0xC4, 0x8D, 0x70, 32);
    public static final Color BG_ERROR_TINT = new Color(0xB7, 0x79, 0x75, 32);
    public static final Color SHADOW = new Color(0x34, 0x36, 0x30, 14);

    public static final String FONT_FAMILY = resolveFontFamily();

    public static final Font FONT_DISPLAY = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 19);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_MICRO = new Font(FONT_FAMILY, Font.PLAIN, 11);
    public static final Font FONT_MONO = new Font("Monospaced", Font.BOLD, 14);

    private ThemeManager() {}

    private static String resolveFontFamily() {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> set = new HashSet<>(Arrays.asList(available));
        for (String candidate : new String[]{"Inter", "SF Pro Text", "SF Pro Display", "Segoe UI", "Helvetica Neue", "SansSerif"}) {
            if (set.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }

    public static void applyGlobalTheme() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        UIManager.put("Panel.background", BG_MAIN);
        UIManager.put("OptionPane.background", BG_CARD);
        UIManager.put("OptionPane.messageForeground", TEXT_MAIN);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("Label.foreground", TEXT_MAIN);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("TextField.background", BG_CARD);
        UIManager.put("TextField.foreground", TEXT_MAIN);
        UIManager.put("TextField.caretForeground", TEXT_MAIN);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.background", BG_CARD);
        UIManager.put("PasswordField.foreground", TEXT_MAIN);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("TextArea.background", BG_CARD);
        UIManager.put("TextArea.foreground", TEXT_MAIN);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("ComboBox.background", BG_CARD);
        UIManager.put("ComboBox.foreground", TEXT_MAIN);
        UIManager.put("ComboBox.selectionBackground", BG_SECONDARY);
        UIManager.put("ComboBox.selectionForeground", TEXT_MAIN);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.background", BG_CARD);
        UIManager.put("Table.foreground", TEXT_MAIN);
        UIManager.put("Table.selectionBackground", BG_SECONDARY);
        UIManager.put("Table.selectionForeground", TEXT_MAIN);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.background", BG_SECONDARY);
        UIManager.put("TableHeader.foreground", TEXT_MAIN);
        UIManager.put("TableHeader.font", FONT_SMALL_BOLD);
        UIManager.put("ScrollPane.background", BG_MAIN);
        UIManager.put("Viewport.background", BG_MAIN);
        UIManager.put("TabbedPane.background", BG_MAIN);
        UIManager.put("TabbedPane.foreground", TEXT_MAIN);
        UIManager.put("TabbedPane.selected", BG_CARD);
        UIManager.put("TabbedPane.contentAreaColor", BG_CARD);
        UIManager.put("TabbedPane.font", FONT_BODY_BOLD);
        UIManager.put("CheckBox.background", BG_CARD);
        UIManager.put("CheckBox.foreground", TEXT_MAIN);
        UIManager.put("CheckBox.font", FONT_BODY);
        UIManager.put("Button.font", FONT_BODY_BOLD);
        UIManager.put("ToolTip.background", TEXT_MAIN);
        UIManager.put("ToolTip.foreground", BG_CARD);
        UIManager.put("ToolTip.font", FONT_SMALL);
    }

    public static Color statusColor(String status) {
        if (status == null) return TEXT_SECONDARY;
        String s = status.toLowerCase();
        if (s.contains("returned") || s.contains("active") || s.contains("excellent")
                || s.contains("recovered") || s.contains("resolved") || s.contains("available")
                || s.contains("accepted") || s.contains("paid") || s.contains("verified")
                || s.contains("eligible") || s.contains("confirmed")) {
            return SUCCESS;
        }
        if (s.contains("overdue") || s.contains("rejected") || s.contains("suspended")
                || s.contains("unavailable") || s.contains("needs") || s.contains("declined")
                || s.contains("restricted") || s.contains("lost") || s.contains("upheld")
                || s.contains("denied")) {
            return ERROR;
        }
        if (s.contains("pending") || s.contains("request") || s.contains("borrowed")
                || s.contains("warning") || s.contains("review") || s.contains("disputed")
                || s.contains("awaiting") || s.contains("filed") || s.contains("reported")) {
            return WARNING;
        }
        return HIGHLIGHT;
    }

    public static Color statusTint(String status) {
        Color c = statusColor(status);
        if (c.equals(SUCCESS)) return BG_SUCCESS_TINT;
        if (c.equals(ERROR)) return BG_ERROR_TINT;
        if (c.equals(WARNING)) return BG_WARNING_TINT;
        return BG_OLIVE_TINT;
    }
}
