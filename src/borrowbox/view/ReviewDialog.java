package borrowbox.view;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Student;
import borrowbox.service.DataContext;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Transaction-linked 4-category review and 1-5 star rating dialog.
 */
public class ReviewDialog extends JDialog {
    private final DataContext context;
    private final BorrowTransaction tx;
    private final Student reviewer;
    private final Runnable onSubmitted;

    private JComboBox<Integer> commCombo;
    private JComboBox<Integer> timelyCombo;
    private JComboBox<Integer> condCombo;
    private JComboBox<Integer> overallCombo;
    private JTextArea commentArea;

    public ReviewDialog(Frame owner, DataContext context, BorrowTransaction tx,
                        Student reviewer, Runnable onSubmitted) {
        super(owner, "Rate & Review — " + tx.getItemName(), true);
        this.context = context;
        this.tx = tx;
        this.reviewer = reviewer;
        this.onSubmitted = onSubmitted;

        setSize(480, 440);
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        UiComponents.RoundedCard card = new UiComponents.RoundedCard(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        String partner = reviewer.getId().equals(tx.getBorrowerId()) ? tx.getOwnerName() : tx.getBorrowerName();
        JLabel head = new JLabel("<html><b>Review your transaction with " + UiComponents.escapeHtml(partner)
                + "</b><br><span style='color:#85847C;'>Item: " + UiComponents.escapeHtml(tx.getItemName()) + "</span></html>");
        head.setFont(ThemeManager.FONT_BODY);

        JPanel grid = new JPanel(new GridLayout(4, 2, 10, 10));
        grid.setOpaque(false);
        Integer[] stars = {5, 4, 3, 2, 1};
        commCombo = UiComponents.createComboBox(stars);
        timelyCombo = UiComponents.createComboBox(stars);
        condCombo = UiComponents.createComboBox(stars);
        overallCombo = UiComponents.createComboBox(stars);

        grid.add(new JLabel("Communication (1–5 ★)"));
        grid.add(commCombo);
        grid.add(new JLabel("Timely Return (1–5 ★)"));
        grid.add(timelyCombo);
        grid.add(new JLabel("Item Condition (1–5 ★)"));
        grid.add(condCombo);
        grid.add(new JLabel("Overall Experience (1–5 ★)"));
        grid.add(overallCombo);

        commentArea = UiComponents.createTextArea(3);
        JPanel commentWrap = new JPanel(new BorderLayout(0, 6));
        commentWrap.setOpaque(false);
        JLabel cLbl = new JLabel("Written Feedback");
        cLbl.setFont(ThemeManager.FONT_SMALL_BOLD);
        commentWrap.add(cLbl, BorderLayout.NORTH);
        commentWrap.add(UiComponents.wrapCardScroll(commentArea), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(grid, BorderLayout.NORTH);
        center.add(commentWrap, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        UiComponents.StyledButton cancel = new UiComponents.StyledButton("Cancel", UiComponents.ButtonVariant.GHOST);
        cancel.addActionListener(e -> dispose());
        UiComponents.StyledButton submit = new UiComponents.StyledButton("Submit Review", UiComponents.ButtonVariant.PRIMARY);
        submit.addActionListener(e -> handleSubmit());
        btns.add(cancel);
        btns.add(submit);

        card.add(head, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(btns, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void handleSubmit() {
        try {
            context.getCommunityController().submitReview(
                    tx, reviewer,
                    (Integer) commCombo.getSelectedItem(),
                    (Integer) timelyCombo.getSelectedItem(),
                    (Integer) condCombo.getSelectedItem(),
                    (Integer) overallCombo.getSelectedItem(),
                    commentArea.getText()
            );
            UiComponents.showSuccess(this, "Thank you! Your review has been saved.");
            if (onSubmitted != null) onSubmitted.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
