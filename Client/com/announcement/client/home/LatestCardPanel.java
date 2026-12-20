/*
- LatestCardPanel.java
- Prominent card on the Client home page showing the latest active
- announcement, or a friendly empty state when there is none.
 */
package com.announcement.client.home; // Puts this file inside the client home dashboard folder.

import com.announcement.client.model.Announcement; // Data model holding an announcement's title, message, and metadata.
import com.announcement.client.ui.Theme; // Shared colors, fonts, borders, and logo helpers.

import javax.swing.BorderFactory; // Helper for creating card and scroll-pane borders.
import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.JLabel; // Text or icon label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JScrollPane; // Scrollable container for long announcement bodies.
import javax.swing.JTextArea; // Read-only multi-line text area.
import javax.swing.SwingConstants; // Alignment constants (used for top-aligning the title).
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places header and message area in top/center regions.
import java.awt.CardLayout; // Deck-of-cards layout that swaps between CONTENT and EMPTY cards.
import java.awt.Color; // RGB/hex color values.
import java.awt.Dimension; // Stores width and height sizes.
import java.awt.Font; // Stores text font style and size.

public class LatestCardPanel extends JPanel { // Hero card on the Client home screen for the newest active post.

    private final CardLayout states = new CardLayout(); // Switches between the announcement card and empty state.
    private final JPanel statePanel = new JPanel(states); // Container holding both card states.

    private final JLabel titleLabel = new JLabel(); // Displays the latest announcement's title.
    private final JLabel metaLabel = new JLabel(" "); // Displays posted time and duration.
    private final JTextArea messageArea = new JTextArea(); // Displays the full scrollable announcement body.

    public LatestCardPanel() { // Sets up the card switcher and starts in the empty state.
        setLayout(new BorderLayout()); // Lets the card fill the available space in `HomePanel`.
        setOpaque(false); // Transparent so the parent layout shows cleanly.

        statePanel.setOpaque(false); // Transparent switcher panel.
        statePanel.add(buildAnnouncementCard(), "CONTENT"); // Registers the active announcement view.
        statePanel.add(buildEmptyCard(), "EMPTY"); // Registers the "no announcements yet" view.
        add(statePanel, BorderLayout.CENTER); // Places the switcher in the center.

        setAnnouncement(null); // Shows the empty state until data arrives.
    }

    private JPanel buildAnnouncementCard() { // Builds the white card displaying an active announcement.
        JPanel card = Theme.cardPanel(); // Starts with the shared card surface and border.
        card.setLayout(new BorderLayout(0, 10)); // 10px gap between the header and message area.
        card.setBorder(BorderFactory.createCompoundBorder( // Applies slightly wider padding for the hero card.
                BorderFactory.createLineBorder(Theme.BORDER, 1, true), // Visible rounded slate border.
                new EmptyBorder(22, 24, 22, 24))); // Inner padding (top, left, bottom, right).

        JPanel header = new JPanel(new BorderLayout(0, 8)); // Holds badge, title, and metadata.
        header.setOpaque(false); // Transparent background.

        JLabel badge = new JLabel("LATEST ANNOUNCEMENT"); // Small pill label at the top of the card.
        badge.setFont(Theme.font(Font.BOLD, 10)); // Tiny bold uppercase badge font.
        badge.setForeground(Theme.PRIMARY); // Blue badge text.
        badge.setOpaque(true); // Enables solid pill background.
        badge.setBackground(Theme.PALE_BLUE); // Soft blue pill fill.
        badge.setBorder(new EmptyBorder(4, 10, 4, 10)); // Compact pill padding.
        JPanel badgeRow = new JPanel(new BorderLayout()); // Keeps the badge left-aligned instead of stretching.
        badgeRow.setOpaque(false); // Transparent background.
        badgeRow.add(badge, BorderLayout.WEST); // Pins badge to the left.
        header.add(badgeRow, BorderLayout.NORTH); // Places the badge at the top of the header.

        titleLabel.setFont(Theme.font(Font.BOLD, 22)); // Large bold headline font.
        titleLabel.setForeground(Theme.TEXT); // Dark text color.
        titleLabel.setVerticalAlignment(SwingConstants.TOP); // Aligns title near the top of its box.
        header.add(titleLabel, BorderLayout.CENTER); // Places the title in the middle of the header.

        metaLabel.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt metadata font.
        metaLabel.setForeground(Theme.MUTED); // Softer grey text.
        header.add(metaLabel, BorderLayout.SOUTH); // Places timestamp & duration under the title.

        card.add(header, BorderLayout.NORTH); // Attaches the header to the top of the card.

        messageArea.setEditable(false); // Read-only so users cannot edit the post.
        messageArea.setLineWrap(true); // Wraps long lines to fit the card.
        messageArea.setWrapStyleWord(true); // Breaks lines cleanly between words.
        messageArea.setFont(Theme.font(Font.PLAIN, 15)); // Comfortable 15pt reading font.
        messageArea.setForeground(Theme.TEXT); // Dark text color.
        messageArea.setBackground(Theme.CARD); // White background matching the card.
        messageArea.setBorder(new EmptyBorder(4, 0, 4, 0)); // Subtle vertical breathing room.

        JScrollPane scroll = new JScrollPane(messageArea); // Allows scrolling when a post is very long.
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xEEF2F7))); // Thin divider line above the body.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps the scroll background white.
        scroll.getVerticalScrollBar().setUnitIncrement(16); // Smooth mouse-wheel scrolling.
        card.add(scroll, BorderLayout.CENTER); // Fills the rest of the card with the message.

        return card; // Returns the completed announcement card.
    }

    private JPanel buildEmptyCard() { // Builds the centered placeholder shown when there are no active posts.
        JPanel card = Theme.cardPanel(); // Starts with the shared white card and border.
        card.setLayout(new java.awt.GridBagLayout()); // Centers the placeholder stack vertically and horizontally.

        JPanel center = new JPanel(); // Vertical stack for icon, heading, and hint.
        center.setLayout(new javax.swing.BoxLayout(center, javax.swing.BoxLayout.Y_AXIS)); // Stacks items top to bottom.
        center.setOpaque(false); // Transparent background.

        JLabel icon = new JLabel(Theme.logoIcon(44)); // App badge icon at 44px.
        icon.setAlignmentX(CENTER_ALIGNMENT); // Centers the icon horizontally.
        center.add(icon); // Adds the icon.
        center.add(Box.createVerticalStrut(12)); // 12px gap below the icon.

        JLabel title = new JLabel("No announcements yet"); // Friendly empty-state heading.
        title.setFont(Theme.font(Font.BOLD, 18)); // Bold 18pt heading.
        title.setForeground(Theme.TEXT); // Dark text color.
        title.setAlignmentX(CENTER_ALIGNMENT); // Centers the heading.
        center.add(title); // Adds the heading.
        center.add(Box.createVerticalStrut(6)); // Small 6px gap.

        JLabel hint = new JLabel("New announcements will appear here automatically."); // Reassuring subtitle.
        hint.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt hint text.
        hint.setForeground(Theme.MUTED); // Softer grey text.
        hint.setAlignmentX(CENTER_ALIGNMENT); // Centers the hint.
        center.add(hint); // Adds the hint.

        card.add(center); // Places the centered stack inside the card.
        return card; // Returns the empty-state card.
    }

    /** Shows the given announcement, or the empty state when null. */
    public void setAnnouncement(Announcement announcement) { // Updates card contents or switches to EMPTY if null.
        if (announcement == null) { // No active announcement to display...
            states.show(statePanel, "EMPTY"); // ...show the friendly empty state.
            return; // Stop here.
        }
        titleLabel.setText("<html><body style='width:620px'>" // Wraps long titles in HTML at 620px.
                + Theme.escapeHtml(announcement.getTitle()) + "</body></html>"); // Safely escapes title text.
        metaLabel.setText("Posted " + announcement.getCreatedAtText() // Shows when it was posted.
                + "  \u2022  Duration: " + announcement.getDuration()); // Adds bullet separator and duration.
        messageArea.setText(announcement.getMessage()); // Loads the full announcement message.
        messageArea.setCaretPosition(0); // Scrolls back to the top of the message.
        states.show(statePanel, "CONTENT"); // Switches to the announcement card.
    }

    @Override
    public Dimension getPreferredSize() { // Ensures the card stays at least 300px tall.
        Dimension d = super.getPreferredSize(); // Gets the natural layout size.
        return new Dimension(d.width, Math.max(d.height, 300)); // Enforces a 300px minimum height.
    }
}