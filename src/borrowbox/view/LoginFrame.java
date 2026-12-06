package borrowbox.view;

import borrowbox.model.Admin;
import borrowbox.model.Student;
import borrowbox.model.User;
import borrowbox.service.DataContext;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Warm-neutral login window supporting USN/email sign-in, password visibility toggle, and role routing.
 */
public class LoginFrame extends JFrame {
    private final DataContext context;
    private JTextField identifierField;
    private JPasswordField passwordField;
    private JLabel errorLabel;
    private boolean passwordVisible = false;

    public LoginFrame(DataContext context) {
        this.context = context;
        setTitle("BorrowBox — Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(940, 600);
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(ThemeManager.BG_MAIN);

        // Left Editorial Brand Panel
        JPanel brandPanel = new JPanel(new BorderLayout());
        brandPanel.setBackground(ThemeManager.BG_SECONDARY);
        brandPanel.setBorder(new EmptyBorder(42, 42, 42, 42));

        JPanel brandTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandTop.setOpaque(false);
        JLabel logoIcon = new JLabel(IconFactory.icon(IconFactory.IconType.LOGO, 30, ThemeManager.HIGHLIGHT));
        JLabel brandName = new JLabel("BorrowBox");
        brandName.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 22));
        brandName.setForeground(ThemeManager.TEXT_MAIN);
        brandTop.add(logoIcon);
        brandTop.add(brandName);

        JPanel brandCenter = new JPanel();
        brandCenter.setOpaque(false);
        brandCenter.setLayout(new BoxLayout(brandCenter, BoxLayout.Y_AXIS));

        JLabel headline = new JLabel("<html>Campus item sharing,<br>built on student trust.</html>");
        headline.setFont(new Font(ThemeManager.FONT_FAMILY, Font.BOLD, 28));
        headline.setForeground(ThemeManager.TEXT_MAIN);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:320px;line-height:1.45;'>"
                + "Lend textbooks, lab kits, calculators, and campus essentials to peers. "
                + "Track due dates, verify handovers securely, and grow your campus Trust Score."
                + "</div></html>");
        desc.setFont(ThemeManager.FONT_BODY);
        desc.setForeground(ThemeManager.TEXT_SECONDARY);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandCenter.add(Box.createVerticalGlue());
        brandCenter.add(headline);
        brandCenter.add(Box.createVerticalStrut(14));
        brandCenter.add(desc);
        brandCenter.add(Box.createVerticalStrut(28));

        // Demo Quick-Fill Card
        UiComponents.RoundedCard demoCard = new UiComponents.RoundedCard(12, ThemeManager.BG_CARD, ThemeManager.BORDER, false);
        demoCard.setLayout(new BoxLayout(demoCard, BoxLayout.Y_AXIS));
        demoCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        demoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoCard.setMaximumSize(new Dimension(360, 145));

        JLabel demoTitle = new JLabel("DEMO ACCOUNTS FOR TESTING");
        demoTitle.setFont(ThemeManager.FONT_MICRO);
        demoTitle.setForeground(ThemeManager.TEXT_SECONDARY);

        JPanel demoBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        demoBtns.setOpaque(false);
        UiComponents.StyledButton fillStudent = new UiComponents.StyledButton("Student (Aarav)", UiComponents.ButtonVariant.SECONDARY);
        fillStudent.setFont(ThemeManager.FONT_SMALL_BOLD);
        fillStudent.addActionListener(e -> {
            identifierField.setText("1MS23CS001");
            passwordField.setText("Pass@123");
            errorLabel.setText(" ");
        });

        UiComponents.StyledButton fillAdmin = new UiComponents.StyledButton("Admin Console", UiComponents.ButtonVariant.SECONDARY);
        fillAdmin.setFont(ThemeManager.FONT_SMALL_BOLD);
        fillAdmin.addActionListener(e -> {
            identifierField.setText("ADMIN01");
            passwordField.setText("Admin@123");
            errorLabel.setText(" ");
        });

        demoBtns.add(fillStudent);
        demoBtns.add(fillAdmin);

        JLabel demoHint = new JLabel("<html>Student: <b>1MS23CS001</b> / Pass@123 &nbsp;•&nbsp; Admin: <b>ADMIN01</b> / Admin@123</html>");
        demoHint.setFont(ThemeManager.FONT_MICRO);
        demoHint.setForeground(ThemeManager.TEXT_SECONDARY);

        demoCard.add(demoTitle);
        demoCard.add(Box.createVerticalStrut(8));
        demoCard.add(demoBtns);
        demoCard.add(Box.createVerticalStrut(8));
        demoCard.add(demoHint);
        brandCenter.add(demoCard);
        brandCenter.add(Box.createVerticalGlue());

        JLabel footerNote = new JLabel("VTU Java Microproject • Native Desktop Edition");
        footerNote.setFont(ThemeManager.FONT_MICRO);
        footerNote.setForeground(ThemeManager.TEXT_SECONDARY);

        brandPanel.add(brandTop, BorderLayout.NORTH);
        brandPanel.add(brandCenter, BorderLayout.CENTER);
        brandPanel.add(footerNote, BorderLayout.SOUTH);

        // Right Sign-In Form Panel
        JPanel formOuter = new JPanel(new GridBagLayout());
        formOuter.setBackground(ThemeManager.BG_MAIN);
        formOuter.setBorder(new EmptyBorder(32, 36, 32, 36));

        UiComponents.RoundedCard formCard = new UiComponents.RoundedCard();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(32, 32, 32, 32));
        formCard.setPreferredSize(new Dimension(380, 420));

        JLabel title = new JLabel("Welcome back");
        title.setFont(ThemeManager.FONT_DISPLAY);
        title.setForeground(ThemeManager.TEXT_MAIN);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in using your USN or college email");
        subtitle.setFont(ThemeManager.FONT_BODY);
        subtitle.setForeground(ThemeManager.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel idLbl = new JLabel("USN or College Email");
        idLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        idLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        identifierField = UiComponents.createTextField("e.g. 1MS23CS001 or aarav@campus.edu");
        identifierField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        identifierField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel passRow = new JPanel(new BorderLayout(8, 0));
        passRow.setOpaque(false);
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField = UiComponents.createPasswordField();
        char defaultEcho = passwordField.getEchoChar();

        UiComponents.StyledButton toggleVisBtn = new UiComponents.StyledButton("Show", UiComponents.ButtonVariant.GHOST);
        toggleVisBtn.setFont(ThemeManager.FONT_SMALL_BOLD);
        toggleVisBtn.setBorder(new EmptyBorder(8, 12, 8, 12));
        toggleVisBtn.addActionListener(e -> {
            passwordVisible = !passwordVisible;
            passwordField.setEchoChar(passwordVisible ? (char) 0 : defaultEcho);
            toggleVisBtn.setText(passwordVisible ? "Hide" : "Show");
        });

        passRow.add(passwordField, BorderLayout.CENTER);
        passRow.add(toggleVisBtn, BorderLayout.EAST);

        errorLabel = new JLabel(" ");
        errorLabel.setFont(ThemeManager.FONT_SMALL);
        errorLabel.setForeground(ThemeManager.ERROR);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiComponents.StyledButton loginBtn = new UiComponents.StyledButton("Sign In", UiComponents.ButtonVariant.PRIMARY);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.addActionListener(e -> handleLogin());

        JPanel regRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        regRow.setOpaque(false);
        regRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        regRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel noAcc = new JLabel("New to BorrowBox?");
        noAcc.setFont(ThemeManager.FONT_BODY);
        noAcc.setForeground(ThemeManager.TEXT_SECONDARY);

        UiComponents.StyledButton registerBtn = new UiComponents.StyledButton("Create Student Account", UiComponents.ButtonVariant.GHOST);
        registerBtn.setFont(ThemeManager.FONT_SMALL_BOLD);
        registerBtn.setBorder(new EmptyBorder(6, 10, 6, 10));
        registerBtn.addActionListener(e -> openRegister());

        regRow.add(noAcc);
        regRow.add(registerBtn);

        formCard.add(title);
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(subtitle);
        formCard.add(Box.createVerticalStrut(24));
        formCard.add(idLbl);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(identifierField);
        formCard.add(Box.createVerticalStrut(14));
        formCard.add(passLbl);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(passRow);
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(errorLabel);
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(loginBtn);
        formCard.add(Box.createVerticalStrut(16));
        formCard.add(regRow);

        formOuter.add(formCard);

        root.add(brandPanel);
        root.add(formOuter);
        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
    }

    private void handleLogin() {
        errorLabel.setText(" ");
        try {
            User user = context.getAuthController().login(
                    identifierField.getText(),
                    new String(passwordField.getPassword())
            );
            dispose();
            if (user instanceof Admin) {
                new AdminDashboard(context).setVisible(true);
            } else if (user instanceof Student) {
                new StudentDashboard(context).setVisible(true);
            }
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    private void openRegister() {
        dispose();
        new RegisterFrame(context).setVisible(true);
    }
}
