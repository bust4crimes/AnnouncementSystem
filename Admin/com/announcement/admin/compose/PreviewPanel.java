/*
- PreviewPanel.java
- Live preview of the announcement being composed. It never sends or changes
- anything on the Server; it only mirrors the form fields.
 */
package com.announcement.admin.compose; // Puts this file inside the admin compose folder.

import com.announcement.admin.ui.Theme; // Gives us shared colors, fonts, icons, and card styles.

import javax.swing.BorderFactory; // Helper for creating borders or removing them.
import javax.swing.Box; // Invisible spacer used for gaps.
import javax.swing.BoxLayout; // Stacks items in a straight line.
import javax.swing.JLabel; // Text or icon display box.
import javax.swing.JPanel; // Container for grouping screen elements.
import javax.swing.JScrollPane; // Adds scrollbars when content gets tall.
import javax.swing.JTextArea; // Read-only multi-line text box for the preview body.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places items at the top, center, left, or right.
import java.awt.Dimension; // Stores width and height values.
import java.awt.Font; // Stores font style and size.
import java.text.SimpleDateFormat; // Formats the current time into text.
import java.util.Date; // Represents the current date and time.

public class PreviewPanel extends JPanel { // Live side-by-side preview of the announcement being typed.

    private final JLabel titleLabel = new JLabel(); // Shows the preview title.
    private final JLabel metaLabel = Theme.mutedLabel(" "); // Shows how long the announcement will stay visible.
    private final JTextArea messageArea = new JTextArea(); // Shows the preview message body.
    private final JLabel timestampLabel = Theme.mutedLabel("Live preview"); // Shows when the preview last updated.

    public PreviewPanel() { // Sets up the preview panel when first created.
        setLayout(new BorderLayout()); // Lets the card fill the available space.
        setOpaque(false); // Transparent so the grey background behind it shows through.
        add(buildCard(), BorderLayout.CENTER); // Builds the white preview card and places it in the center.
        updatePreview("", "", (String) null); // Starts with friendly placeholder text.
    }

    private JPanel buildCard() { // Builds the styled white preview card.
        JPanel card = Theme.cardPanel(); // Starts with a white card that already has border and padding.
        card.setLayout(new BorderLayout(0, 12)); // Top-to-center layout with a 12px vertical gap.

        JPanel header = new JPanel(new BorderLayout()); // Top row inside the card.
        header.setOpaque(false); // Transparent so the card color shows.
        JLabel heading = new JLabel("Preview"); // Section title on the left.
        heading.setFont(Theme.font(Font.BOLD, 16)); // Bold 16pt heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        header.add(heading, BorderLayout.WEST); // Puts "Preview" on the left.
        header.add(timestampLabel, BorderLayout.EAST); // Puts the update time on the right.
        card.add(header, BorderLayout.NORTH); // Places the header at the top of the card.

        JPanel body = new JPanel(); // Main vertical column for the preview content.
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS)); // Stacks items from top to bottom.
        body.setOpaque(false); // Transparent so the card color shows.

        JLabel badge = new JLabel("LATEST"); // Small tag showing this looks like a new announcement.
        badge.setFont(Theme.font(Font.BOLD, 10)); // Tiny bold tag text.
        badge.setForeground(Theme.PRIMARY); // Blue label text.
        badge.setOpaque(true); // Turns on background color fill for the pill/tag.
        badge.setBackground(Theme.PALE_BLUE); // Light blue tag background.
        badge.setBorder(new EmptyBorder(3, 8, 3, 8)); // Snug padding around the tag text.
        badge.setAlignmentX(LEFT_ALIGNMENT); // Lines the tag up with the left edge.
        body.add(badge); // Adds the badge to the preview body.
        body.add(Box.createVerticalStrut(10)); // Small 10px gap below the badge.

        titleLabel.setFont(Theme.font(Font.BOLD, 18)); // Bold 18pt font for the preview title.
        titleLabel.setForeground(Theme.TEXT); // Dark text color.
        titleLabel.setAlignmentX(LEFT_ALIGNMENT); // Lines up with the left edge.
        body.add(titleLabel); // Adds the title label.
        body.add(Box.createVerticalStrut(6)); // Small 6px gap below the title.

        metaLabel.setAlignmentX(LEFT_ALIGNMENT); // Lines up the duration text on the left.
        body.add(metaLabel); // Adds the duration label.
        body.add(Box.createVerticalStrut(12)); // Gap before the message text.

        messageArea.setEditable(false); // Stops users from typing directly into the preview.
        messageArea.setLineWrap(true); // Wraps long lines automatically.
        messageArea.setWrapStyleWord(true); // Breaks lines at spaces instead of mid-word.
        messageArea.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt reading size.
        messageArea.setForeground(Theme.TEXT); // Dark text color.
        messageArea.setBackground(Theme.CARD); // Matches the white card background.
        messageArea.setBorder(new EmptyBorder(4, 0, 4, 0)); // Slight top/bottom breathing room.

        JScrollPane scroll = new JScrollPane(messageArea); // Adds scrolling if the preview message is long.
        scroll.setBorder(BorderFactory.createEmptyBorder()); // Removes the default scroll-box border.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps empty scroll space white too.
        scroll.setAlignmentX(LEFT_ALIGNMENT); // Lines up with the left edge.
        scroll.setPreferredSize(new Dimension(0, 240)); // Starting height of 240px.
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE)); // Lets it expand as the window grows.
        body.add(scroll); // Adds the scrollable message preview.

        card.add(body, BorderLayout.CENTER); // Places the preview body in the middle of the card.
        return card; // Returns the finished preview card.
    }

    /**
- Mirrors the current form values. Empty values show a friendly
- placeholder so the administrator can see the final shape.
     */
    public void updatePreview(String title, String message, String duration) { // Refreshes the preview from the compose form.
        String safeTitle = title == null ? "" : title.trim(); // Cleans up null or extra-space titles.
        String safeMessage = message == null ? "" : message.trim(); // Cleans up null or extra-space messages.
        String safeDuration = duration == null || duration.isEmpty() ? "1 Day" : duration; // Falls back to "1 Day" if empty.

        if (safeTitle.isEmpty()) { // If no title has been typed yet...
            titleLabel.setText("<html><body style='width:320px'>" // Uses simple HTML to wrap placeholder text.
                    + "<span style='color:#94A3B8'>Your title will appear here</span>" // Grey hint text.
                    + "</body></html>"); // Closes the HTML wrapper.
        } else { // When the user has typed a title...
            titleLabel.setText("<html><body style='width:320px'><b>" // Wraps and bolds the title safely.
                    + Theme.escapeHtml(safeTitle) + "</b></body></html>"); // Escapes special symbols so HTML doesn't break.
        }

        if (safeMessage.isEmpty()) { // If no message has been typed yet...
            messageArea.setText("Your message preview will appear here."); // Shows placeholder message text.
            messageArea.setForeground(new java.awt.Color(0x94A3B8)); // Dims the placeholder in grey.
        } else { // When the user has typed a message...
            messageArea.setText(safeMessage); // Shows the actual typed message.
            messageArea.setForeground(Theme.TEXT); // Uses normal dark text color.
        }

        metaLabel.setText("Visible for: " + safeDuration); // Updates the duration text.
        timestampLabel.setText("Live preview \u2022 " // Shows the dot separator before the clock time.
                + new SimpleDateFormat("HH:mm:ss").format(new Date())); // Appends current hour:minute:second.
    }

    /** Restores the empty preview state. */
    public void reset() { // Clears the preview back to its starting placeholders.
        updatePreview("", "", (String) null); // Reuses updatePreview with blank values.
    }
}