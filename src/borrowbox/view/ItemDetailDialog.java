package borrowbox.view;

import borrowbox.model.*;
import borrowbox.service.DataContext;
import borrowbox.util.DateUtils;
import borrowbox.util.IconFactory;
import borrowbox.util.ThemeManager;
import borrowbox.util.UiComponents;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Modal dialog displaying full item details, owner trust/reviews, interactive Availability Calendar,
 * wishlist toggle, and borrow request submission.
 */
public class ItemDetailDialog extends JDialog {
    private final DataContext context;
    private final Item item;
    private final Student currentStudent;
    private final Runnable onActionCompleted;

    private YearMonth displayMonth = YearMonth.now();
    private JPanel calendarGrid;
    private JLabel monthLabel;
    private JTextField startField;
    private JTextField endField;
    private JTextArea purposeArea;
    private UiComponents.StyledButton wishlistBtn;

    public ItemDetailDialog(Frame owner, DataContext context, Item item,
                            Student currentStudent, Runnable onActionCompleted) {
        super(owner, item.getName() + " — Item Details", true);
        this.context = context;
        this.item = item;
        this.currentStudent = currentStudent;
        this.onActionCompleted = onActionCompleted;

        setSize(860, 650);
        setMinimumSize(new Dimension(760, 580));
        setLocationRelativeTo(owner);
        initUi();
    }

    private void initUi() {
        JPanel root = new JPanel(new BorderLayout(18, 16));
        root.setBackground(ThemeManager.BG_MAIN);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        // Top Summary Header
        UiComponents.RoundedCard headerCard = new UiComponents.RoundedCard(new BorderLayout(16, 8));
        headerCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        JPanel pillRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pillRow.setOpaque(false);
        UiComponents.StatusBadge catBadge = new UiComponents.StatusBadge(item.getCategory().getLabel());
        catBadge.setCustomColors(ThemeManager.BG_SECONDARY, ThemeManager.TEXT_MAIN);
        UiComponents.StatusBadge condBadge = new UiComponents.StatusBadge(item.getCondition().getLabel());
        condBadge.setCustomColors(ThemeManager.BG_OLIVE_TINT, ThemeManager.HIGHLIGHT);
        UiComponents.StatusBadge availBadge = new UiComponents.StatusBadge(
                item.isCurrentlyAvailable() ? "Available" : "Unavailable");
        pillRow.add(catBadge);
        pillRow.add(condBadge);
        pillRow.add(availBadge);

        JLabel titleLbl = new JLabel(item.getName());
        titleLbl.setFont(ThemeManager.FONT_TITLE);
        titleLbl.setForeground(ThemeManager.TEXT_MAIN);

        double catMin = context.getCompensationService().getCategoryMinimum(item.getCategory());
        double lostCap = context.getCompensationService().calculateLostItemCompensation(item);
        JLabel metaLbl = new JLabel("Listed " + DateUtils.formatDate(item.getDateListed())
                + "  •  Max " + item.getMaxBorrowDays() + " days"
                + "  •  Borrowed " + item.getBorrowCount() + " times"
                + String.format("  •  Value ₹%.0f (Lost Cap ₹%.0f / Cat Min ₹%.0f)",
                item.getDeclaredReplacementValue(), lostCap, catMin)
                + (item.getReviewCount() > 0 ? String.format("  •  %.1f/5 (%d reviews)", item.getAverageRating(), item.getReviewCount()) : ""));
        metaLbl.setFont(ThemeManager.FONT_SMALL);
        metaLbl.setForeground(ThemeManager.TEXT_SECONDARY);

        titleStack.add(pillRow);
        titleStack.add(Box.createVerticalStrut(8));
        titleStack.add(titleLbl);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(metaLbl);

        headerCard.add(titleStack, BorderLayout.CENTER);

        if (currentStudent != null && !currentStudent.getId().equals(item.getOwnerId())) {
            boolean saved = context.getCommunityController().isWishlisted(currentStudent.getId(), item.getId());
            wishlistBtn = new UiComponents.StyledButton(saved ? "Saved in Wishlist" : "Save to Wishlist",
                    UiComponents.ButtonVariant.SECONDARY);
            wishlistBtn.setIcon(IconFactory.icon(IconFactory.IconType.HEART, 15,
                    saved ? ThemeManager.ERROR : ThemeManager.TEXT_MAIN));
            wishlistBtn.addActionListener(e -> {
                boolean nowSaved = context.getCommunityController().toggleWishlist(currentStudent.getId(), item.getId());
                wishlistBtn.setText(nowSaved ? "Saved in Wishlist" : "Save to Wishlist");
                wishlistBtn.setIcon(IconFactory.icon(IconFactory.IconType.HEART, 15,
                        nowSaved ? ThemeManager.ERROR : ThemeManager.TEXT_MAIN));
                if (onActionCompleted != null) onActionCompleted.run();
            });
            JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            rightWrap.setOpaque(false);
            rightWrap.add(wishlistBtn);
            headerCard.add(rightWrap, BorderLayout.EAST);
        }

        // Main 2-column content
        JPanel body = new JPanel(new GridLayout(1, 2, 16, 0));
        body.setOpaque(false);

        // Left: Description + Owner Info + Reviews
        JPanel leftCol = new JPanel();
        leftCol.setOpaque(false);
        leftCol.setLayout(new BoxLayout(leftCol, BoxLayout.Y_AXIS));

        UiComponents.RoundedCard descCard = new UiComponents.RoundedCard(new BorderLayout(0, 8));
        descCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel descHead = new JLabel("Item Description");
        descHead.setFont(ThemeManager.FONT_SUBTITLE);
        JTextArea descText = UiComponents.createTextArea(4);
        descText.setText(item.getDescription());
        descText.setEditable(false);
        descText.setOpaque(false);
        descText.setBorder(null);
        descCard.add(descHead, BorderLayout.NORTH);
        descCard.add(descText, BorderLayout.CENTER);

        // Owner Card
        Student ownerStudent = context.getStudentRepository().findStudentById(item.getOwnerId()).orElse(null);
        UiComponents.RoundedCard ownerCard = new UiComponents.RoundedCard(new BorderLayout(10, 6));
        ownerCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel ownerHead = new JLabel("Owner Details");
        ownerHead.setFont(ThemeManager.FONT_SUBTITLE);

        String ownerDetailsHtml = "<html><b>" + UiComponents.escapeHtml(item.getOwnerName()) + "</b> ("
                + UiComponents.escapeHtml(item.getOwnerDepartment()) + ")<br>"
                + (ownerStudent != null
                ? "USN: " + UiComponents.escapeHtml(ownerStudent.getUsn())
                  + " &nbsp;•&nbsp; Sem " + ownerStudent.getSemester()
                  + "<br>Trust Score: <b>" + ownerStudent.getTrustScore() + "/100</b> (" + ownerStudent.getTrustLevel().getLabel() + ")"
                  + " &nbsp;•&nbsp; Items Lent: " + ownerStudent.getTotalLent()
                : "Campus Student") + "</html>";
        JLabel ownerInfo = new JLabel(ownerDetailsHtml);
        ownerInfo.setFont(ThemeManager.FONT_BODY);
        ownerInfo.setForeground(ThemeManager.TEXT_MAIN);
        ownerCard.add(ownerHead, BorderLayout.NORTH);
        ownerCard.add(ownerInfo, BorderLayout.CENTER);

        // Reviews Card
        UiComponents.RoundedCard reviewCard = new UiComponents.RoundedCard(new BorderLayout(0, 8));
        reviewCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel revHead = new JLabel("Recent Reviews");
        revHead.setFont(ThemeManager.FONT_SUBTITLE);
        reviewCard.add(revHead, BorderLayout.NORTH);

        List<Review> itemReviews = context.getCommunityController().getReviewsForItem(item.getId());
        if (itemReviews.isEmpty()) {
            JLabel none = new JLabel("No reviews yet for this item.");
            none.setFont(ThemeManager.FONT_SMALL);
            none.setForeground(ThemeManager.TEXT_SECONDARY);
            reviewCard.add(none, BorderLayout.CENTER);
        } else {
            JPanel revList = new JPanel();
            revList.setOpaque(false);
            revList.setLayout(new BoxLayout(revList, BoxLayout.Y_AXIS));
            for (int i = 0; i < Math.min(3, itemReviews.size()); i++) {
                Review r = itemReviews.get(i);
                JLabel rl = new JLabel("<html><b>" + UiComponents.escapeHtml(r.getReviewerName()) + "</b> — "
                        + r.getOverallRating() + "/5 ★<br><span style='color:#85847C;'>"
                        + UiComponents.escapeHtml(r.getComment()) + "</span></html>");
                rl.setFont(ThemeManager.FONT_SMALL);
                revList.add(rl);
                revList.add(Box.createVerticalStrut(6));
            }
            reviewCard.add(revList, BorderLayout.CENTER);
        }

        leftCol.add(descCard);
        leftCol.add(Box.createVerticalStrut(12));
        leftCol.add(ownerCard);
        leftCol.add(Box.createVerticalStrut(12));
        leftCol.add(reviewCard);

        // Right: Availability Calendar + Borrow Request Form
        JPanel rightCol = new JPanel();
        rightCol.setOpaque(false);
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));

        UiComponents.RoundedCard calCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        calCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel calHeader = new JPanel(new BorderLayout());
        calHeader.setOpaque(false);
        JLabel calTitle = new JLabel("Availability Calendar");
        calTitle.setFont(ThemeManager.FONT_SUBTITLE);

        JPanel navBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        navBtns.setOpaque(false);
        UiComponents.StyledButton prevM = new UiComponents.StyledButton("<", UiComponents.ButtonVariant.GHOST);
        prevM.setBorder(new EmptyBorder(3, 8, 3, 8));
        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(ThemeManager.FONT_SMALL_BOLD);
        UiComponents.StyledButton nextM = new UiComponents.StyledButton(">", UiComponents.ButtonVariant.GHOST);
        nextM.setBorder(new EmptyBorder(3, 8, 3, 8));

        prevM.addActionListener(e -> { displayMonth = displayMonth.minusMonths(1); renderCalendar(); });
        nextM.addActionListener(e -> { displayMonth = displayMonth.plusMonths(1); renderCalendar(); });

        navBtns.add(prevM);
        navBtns.add(monthLabel);
        navBtns.add(nextM);
        calHeader.add(calTitle, BorderLayout.WEST);
        calHeader.add(navBtns, BorderLayout.EAST);

        calendarGrid = new JPanel(new GridLayout(0, 7, 4, 4));
        calendarGrid.setOpaque(false);
        renderCalendar();

        LocalDate earliest = context.getAvailabilityService().getEarliestAvailableDate(item);
        JLabel legendLbl = new JLabel("<html><span style='color:#758D72;'>■ Available</span> &nbsp;&nbsp; "
                + "<span style='color:#C48D70;'>■ Reserved/Borrowed</span> &nbsp;&nbsp; "
                + "<span style='color:#B77975;'>■ Blocked</span><br>"
                + "Earliest Available: <b>" + (earliest != null ? DateUtils.formatDate(earliest) : "Unavailable") + "</b></html>");
        legendLbl.setFont(ThemeManager.FONT_MICRO);

        calCard.add(calHeader, BorderLayout.NORTH);
        calCard.add(calendarGrid, BorderLayout.CENTER);
        calCard.add(legendLbl, BorderLayout.SOUTH);

        // Request Borrow Form
        UiComponents.RoundedCard reqCard = new UiComponents.RoundedCard(new BorderLayout(0, 10));
        reqCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel reqHead = new JLabel("Submit Borrowing Request");
        reqHead.setFont(ThemeManager.FONT_SUBTITLE);

        if (currentStudent == null) {
            JLabel adminNote = new JLabel("Administrators oversee items and cannot submit student borrow requests.");
            adminNote.setFont(ThemeManager.FONT_SMALL);
            adminNote.setForeground(ThemeManager.TEXT_SECONDARY);
            reqCard.add(reqHead, BorderLayout.NORTH);
            reqCard.add(adminNote, BorderLayout.CENTER);
        } else if (currentStudent.getId().equals(item.getOwnerId())) {
            JLabel ownNote = new JLabel("This is your own listed item. Use 'List an Item' to edit or block dates.");
            ownNote.setFont(ThemeManager.FONT_SMALL);
            ownNote.setForeground(ThemeManager.TEXT_SECONDARY);
            reqCard.add(reqHead, BorderLayout.NORTH);
            reqCard.add(ownNote, BorderLayout.CENTER);
        } else if (context.getBorrowingEligibilityService().recalculateForStudent(currentStudent.getId())
                == Enums.BorrowingEligibility.RESTRICTED) {
            JTextArea restrictedMsg = UiComponents.createTextArea(5);
            restrictedMsg.setEditable(false);
            restrictedMsg.setForeground(ThemeManager.ERROR);
            restrictedMsg.setText(context.getBorrowingEligibilityService().buildRestrictionExplanation(currentStudent));
            reqCard.add(reqHead, BorderLayout.NORTH);
            reqCard.add(UiComponents.wrapCardScroll(restrictedMsg), BorderLayout.CENTER);
        } else {
            JPanel fields = new JPanel(new GridLayout(2, 2, 10, 8));
            fields.setOpaque(false);

            LocalDate suggestedStart = earliest != null ? earliest : LocalDate.now();
            LocalDate suggestedEnd = suggestedStart.plusDays(Math.min(2, Math.max(0, item.getMaxBorrowDays() - 1)));
            startField = UiComponents.createTextField("YYYY-MM-DD");
            startField.setText(DateUtils.toStorageDate(suggestedStart));
            endField = UiComponents.createTextField("YYYY-MM-DD");
            endField.setText(DateUtils.toStorageDate(suggestedEnd));

            fields.add(labeledSmall("Pickup Date (YYYY-MM-DD)", startField));
            fields.add(labeledSmall("Return Date (YYYY-MM-DD)", endField));

            purposeArea = UiComponents.createTextArea(2);
            JScrollPane purposeScroll = UiComponents.wrapCardScroll(purposeArea);

            JPanel centerReq = new JPanel(new BorderLayout(0, 8));
            centerReq.setOpaque(false);
            centerReq.add(fields, BorderLayout.NORTH);
            centerReq.add(labeledSmall("Purpose / Pickup Note", purposeScroll), BorderLayout.CENTER);

            UiComponents.StyledButton submitBtn = new UiComponents.StyledButton("Request to Borrow", UiComponents.ButtonVariant.PRIMARY);
            submitBtn.setEnabled(item.isAvailable());
            submitBtn.addActionListener(e -> handleSubmitBorrow());

            reqCard.add(reqHead, BorderLayout.NORTH);
            reqCard.add(centerReq, BorderLayout.CENTER);
            reqCard.add(submitBtn, BorderLayout.SOUTH);
        }

        rightCol.add(calCard);
        rightCol.add(Box.createVerticalStrut(12));
        rightCol.add(reqCard);

        body.add(leftCol);
        body.add(rightCol);

        root.add(headerCard, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel labeledSmall(String text, Component comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeManager.FONT_MICRO);
        lbl.setForeground(ThemeManager.TEXT_SECONDARY);
        p.add(lbl, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void renderCalendar() {
        calendarGrid.removeAll();
        monthLabel.setText(displayMonth.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                + " " + displayMonth.getYear());

        String[] days = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
        for (String d : days) {
            JLabel h = new JLabel(d, SwingConstants.CENTER);
            h.setFont(ThemeManager.FONT_MICRO);
            h.setForeground(ThemeManager.TEXT_SECONDARY);
            calendarGrid.add(h);
        }

        Set<LocalDate> reserved = context.getAvailabilityService().getReservedDates(item.getId());
        LocalDate first = displayMonth.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < offset; i++) {
            calendarGrid.add(new JLabel(""));
        }

        int len = displayMonth.lengthOfMonth();
        LocalDate today = LocalDate.now();
        for (int day = 1; day <= len; day++) {
            LocalDate date = displayMonth.atDay(day);
            JLabel cell = new JLabel(String.valueOf(day), SwingConstants.CENTER);
            cell.setOpaque(true);
            cell.setFont(ThemeManager.FONT_MICRO);
            cell.setBorder(BorderFactory.createLineBorder(
                    date.equals(today) ? ThemeManager.TEXT_MAIN : ThemeManager.BORDER, 1));

            if (!item.isAvailable() || item.getBlockedDates().contains(date)) {
                cell.setBackground(ThemeManager.BG_ERROR_TINT);
                cell.setForeground(ThemeManager.ERROR);
            } else if (reserved.contains(date)) {
                cell.setBackground(ThemeManager.BG_WARNING_TINT);
                cell.setForeground(ThemeManager.WARNING);
            } else if (date.isBefore(today)) {
                cell.setBackground(ThemeManager.BG_MAIN);
                cell.setForeground(ThemeManager.TEXT_SECONDARY);
            } else {
                cell.setBackground(ThemeManager.BG_SUCCESS_TINT);
                cell.setForeground(ThemeManager.SUCCESS);
            }
            calendarGrid.add(cell);
        }
        calendarGrid.revalidate();
        calendarGrid.repaint();
    }

    private void handleSubmitBorrow() {
        LocalDate start = DateUtils.parseDate(startField.getText());
        LocalDate end = DateUtils.parseDate(endField.getText());
        try {
            BorrowRequest req = context.getBorrowController().submitBorrowRequest(
                    currentStudent, item, start, end, purposeArea.getText());
            UiComponents.showSuccess(this,
                    "Borrow request submitted (" + req.getId() + ")!\n"
                            + item.getOwnerName() + " has been notified.");
            if (onActionCompleted != null) onActionCompleted.run();
            dispose();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }
}
