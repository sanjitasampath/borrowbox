package borrowbox.view;

import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Student registration window with field validation and PBKDF2 account creation.
 */
public class RegisterFrame extends JFrame {
    private final DataContext context;
    private JTextField nameField;
    private JTextField usnField;
    private JTextField emailField;
    private JPasswordField passField;
    private JPasswordField confirmField;
    private JComboBox<String> deptCombo;
    private JComboBox<Integer> semCombo;
    private JTextField phoneField;
    private JLabel errorLabel;

    public RegisterFrame(DataContext context) {
        this.context = context;
        setTitle("BorrowBox — Student Registration");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(680, 680);
        setMinimumSize(new Dimension(560, 620));
        setLocationRelativeTo(null);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(24, 24, 24, 24));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard();
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(28, 32, 28, 32));
        card.setPreferredSize(new Dimension(540, 590));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Create Student Account");
        title.setFont(ThemeManager.FONT_DISPLAY);
        title.setForeground(ThemeManager.TEXT_MAIN);
        JLabel sub = new JLabel("Join the campus sharing network with a starting Trust Score of 100");
        sub.setFont(ThemeManager.FONT_BODY);
        sub.setForeground(ThemeManager.TEXT_SECONDARY);
        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(sub);

        JPanel form = new JPanel(new GridLayout(4, 2, 14, 12));
        form.setOpaque(false);

        nameField = UiComponents.createTextField("e.g. Ananya Rao");
        usnField = UiComponents.createTextField("e.g. 1MS23CS045");
        emailField = UiComponents.createTextField("e.g. ananya@campus.edu");
        phoneField = UiComponents.createTextField("10-digit mobile number");
        passField = UiComponents.createPasswordField();
        confirmField = UiComponents.createPasswordField();

        deptCombo = UiComponents.createComboBox(new String[]{
                "Computer Science", "Information Science", "Electronics & Comm.",
                "Electrical Engg.", "Mechanical Engg.", "Civil Engg.",
                "AI & Machine Learning", "Biotechnology"
        });
        deptCombo.setEditable(true);
        semCombo = UiComponents.createComboBox(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8});
        semCombo.setSelectedItem(3);

        form.add(labeled("Full Name", nameField));
        form.add(labeled("USN", usnField));
        form.add(labeled("College Email", emailField));
        form.add(labeled("Phone Number", phoneField));
        form.add(labeled("Department", deptCombo));
        form.add(labeled("Semester", semCombo));
        form.add(labeled("Password (letters + digits)", passField));
        form.add(labeled("Confirm Password", confirmField));

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(ThemeManager.FONT_SMALL);
        errorLabel.setForeground(ThemeManager.ERROR);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiComponents.StyledButton backBtn = new UiComponents.StyledButton("Back to Sign In", UiComponents.ButtonVariant.GHOST);
        backBtn.addActionListener(e -> {
            dispose();
            new LoginFrame(context).setVisible(true);
        });

        UiComponents.StyledButton createBtn = new UiComponents.StyledButton("Register Account", UiComponents.ButtonVariant.PRIMARY);
        createBtn.addActionListener(e -> handleRegister());

        actions.add(backBtn);
        actions.add(createBtn);

        bottom.add(errorLabel);
        bottom.add(Box.createVerticalStrut(10));
        bottom.add(actions);

        card.add(top, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        root.add(card);
        setContentPane(root);
        getRootPane().setDefaultButton(createBtn);
    }

    private JPanel labeled(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        lbl.setForeground(ThemeManager.TEXT_MAIN);
        p.add(lbl, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void handleRegister() {
        errorLabel.setText(" ");
        try {
            String dept = deptCombo.getSelectedItem() == null ? "" : deptCombo.getSelectedItem().toString();
            int sem = semCombo.getSelectedItem() instanceof Integer i ? i : 3;
            Student student = context.getAuthController().registerStudent(
                    nameField.getText(),
                    usnField.getText(),
                    emailField.getText(),
                    new String(passField.getPassword()),
                    new String(confirmField.getPassword()),
                    dept,
                    sem,
                    phoneField.getText()
            );
            UiComponents.showSuccess(this,
                    "Welcome to BorrowBox, " + student.getFullName() + "!\nYour account is ready. Please sign in.");
            dispose();
            new LoginFrame(context).setVisible(true);
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        }
    }
}
