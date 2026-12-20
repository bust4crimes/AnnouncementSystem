/*
- RecentListPanel.java
- Shows a short list of recent announcements (title and date/time).
- Clicking an item opens the full details.
 */
package com.announcement.client.home; // Puts this file inside the client home dashboard folder.

import com.announcement.client.model.Announcement; // Data model holding an announcement's title, message, and timestamp.
import com.announcement.client.ui.Theme; // Shared colors, fonts, card styling, and buttons.

import javax.swing.Box; // Invisible spacer used to push empty list items up cleanly.
import javax.swing.BoxLayout; // Stacks rows vertically inside the list.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JScrollPane; // Scrollable container for recent rows.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places header and scroll list in top/center areas.
import java.awt.Color; // RGB/hex color values.
import java.awt.Component; // Base UI type used for left-alignment.
import java.awt.Cursor; // Controls mouse cursor shapes (hand pointer on hover).
import java.awt.Dimension; // Stores width and height limits.
import java.awt.Font; // Stores text font style and size.
import java.awt.event.MouseAdapter; // Convenience listener for clicks and hover states.
import java.awt.event.MouseEvent; // Event details for mouse actions.
import java.util.List; // Ordered collection type.
import java.util.function.Consumer; // Callback that opens the clicked announcement.

public class RecentListPanel extends JPanel { // Compact card showing recent active announcements with click-to-read rows.

    private final Consumer<Announcement> onOpen; // Callback triggered when a user clicks an announcement row.
    private final JPanel itemsPanel = new JPanel(); // Vertical container holding each announcement row.

    public RecentListPanel(Consumer<Announcement> onOpen, Runnable onViewAll) { // Builds the recent list card and wires actions.
        this.onOpen = onOpen; // Saves the callback for opening full details.

        setLayout(new BorderLayout()); // Lets the card fill the panel.
        setOpaque(false); // Transparent so the parent layout shows cleanly.

        JPanel card = Theme.cardPanel(); // White card container with a visible border and padding.
        card.setLayout(new BorderLayout(0, 8)); // 8px gap between the header row and the list.

        JPanel header = new JPanel(new BorderLayout()); // Hint on the left, "View All" button on the right.
        header.setOpaque(false); // Transparent background.
        JLabel hint = new JLabel("Click an announcement to read the full message."); // Short usage tip.
        hint.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt hint font.
        hint.setForeground(Theme.MUTED); // Softer grey text.
        header.add(hint, BorderLayout.WEST); // Left-aligns the hint.

        JButton viewAll = Theme.secondaryButton("View All"); // Button to jump to the full History tab.
        viewAll.addActionListener(e -> onViewAll.run()); // Runs the navigation callback when clicked.
        header.add(viewAll, BorderLayout.EAST); // Places "View All" on the right.
        card.add(header, BorderLayout.NORTH); // Attaches the header to the top of the card.

        itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS)); // Stacks announcement rows top to bottom.
        itemsPanel.setBackground(Theme.CARD); // White background matching the card.

        JScrollPane scroll = new JScrollPane(itemsPanel); // Allows scrolling if the list grows taller than the box.
        scroll.setBorder(null); // Removes extra scroll-pane border inside the card.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps the viewport background white.
        scroll.setPreferredSize(new Dimension(0, 150)); // Keeps the recent section compact (150px tall).
        scroll.getVerticalScrollBar().setUnitIncrement(16); // Smooth mouse-wheel scrolling.
        card.add(scroll, BorderLayout.CENTER); // Places the scrollable list in the card body.

        add(card, BorderLayout.CENTER); // Adds the card to this panel.
    }

    /** Rebuilds the item list. */
    public void setAnnouncements(List<Announcement> announcements) { // Clears and repopulates the recent rows.
        itemsPanel.removeAll(); // Removes old rows before adding new ones.
        if (announcements == null || announcements.isEmpty()) { // Nothing extra to show...
            JLabel empty = new JLabel("No other announcements yet."); // Friendly empty message.
            empty.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
            empty.setForeground(Theme.MUTED); // Softer grey text.
            empty.setBorder(new EmptyBorder(12, 4, 12, 4)); // Breathing room around the empty label.
            empty.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge.
            itemsPanel.add(empty); // Adds the empty message.
        } else { // One or more runner-up announcements exist...
            for (Announcement a : announcements) { // Loops through each announcement in order.
                itemsPanel.add(buildItem(a)); // Builds and adds a clickable row.
            }
        }
        itemsPanel.add(Box.createVerticalGlue()); // Absorbs extra vertical space at the bottom.
        itemsPanel.revalidate(); // Recalculates layout for the updated rows.
        itemsPanel.repaint(); // Redraws the list on screen.
    }

    private JPanel buildItem(Announcement a) { // Builds a single clickable row showing title and date/time.
        JPanel item = new JPanel(new BorderLayout(12, 0)); // Title on the left, date/time on the right, 12px gap.
        item.setBackground(Theme.CARD); // White default row background.
        item.setBorder(javax.swing.BorderFactory.createCompoundBorder( // Combines bottom divider line and padding.
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEEF2F7)), // Subtle horizontal row divider.
                new EmptyBorder(10, 4, 10, 4))); // Top/bottom and side padding inside the row.
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); // Caps row height at 46px while allowing full width.
        item.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge of `BoxLayout`.
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Shows a hand pointer on hover.
        item.setToolTipText(a.getTitle()); // Shows full title tooltip if truncated.

        JLabel title = new JLabel(a.getTitle()); // Announcement headline.
        title.setFont(Theme.font(Font.BOLD, 14)); // Bold 14pt title.
        title.setForeground(Theme.TEXT); // Dark text color.

        JLabel date = new JLabel(a.getCreatedAtText()); // Formatted date & time string.
        date.setFont(Theme.font(Font.PLAIN, 12)); // Compact 12pt timestamp.
        date.setForeground(Theme.MUTED); // Softer grey text.

        item.add(title, BorderLayout.CENTER); // Places the title in the main middle area.
        item.add(date, BorderLayout.EAST); // Pins the timestamp to the right edge.

        MouseAdapter click = new MouseAdapter() { // Shared handler for clicking and hovering the row.
            @Override
            public void mouseClicked(MouseEvent e) { // Opens the announcement's full details on click.
                onOpen.accept(a); // Sends this announcement to the dialog opener.
            }

            @Override
            public void mouseEntered(MouseEvent e) { // Highlights the row in pale blue when hovered.
                item.setBackground(Theme.PALE_BLUE); // Soft highlight tint.
            }

            @Override
            public void mouseExited(MouseEvent e) { // Restores the white row background when the cursor leaves.
                item.setBackground(Theme.CARD); // Back to normal card color.
            }
        };
        item.addMouseListener(click); // Listens for hover/click on the row container.
        title.addMouseListener(click); // Also handles hover/click directly on the title label.
        date.addMouseListener(click); // Also handles hover/click directly on the date label.

        return item; // Returns the finished row.
    }
}