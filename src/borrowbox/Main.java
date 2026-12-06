package borrowbox;

import borrowbox.service.DataContext;
import borrowbox.util.ThemeManager;
import borrowbox.view.LoginFrame;

import javax.swing.*;

/**
 * Application entry point for BorrowBox — Campus Item Sharing & Borrowing Management System.
 */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        ThemeManager.applyGlobalTheme();
        DataContext context = new DataContext();
        Runtime.getRuntime().addShutdownHook(new Thread(context::shutdown));

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(context);
            loginFrame.setVisible(true);
        });
    }
}
