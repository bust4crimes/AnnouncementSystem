/*
- DetailDialog.java
- Read-only dialog showing one announcement in full.
 */
package com.announcement.client.history; // Puts this file inside the client history folder.

import com.announcement.client.model.Announcement; // Data model holding an announcement's title, message, and dates.
import com.announcement.client.ui.Theme; // Shared colors, fonts, borders, and button styles.

import javax.swing.BorderFactory; // Helper for creating simple borders around panels/scroll panes.
import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.BoxLayout; // Stacks elements vertically.
import javax.swing.JButton; // Clickable button.
import javax.swing.JDialog; // Popup window that can block the parent window until closed.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JScrollPane; // Scrollable container for long messages.
import javax.swing.JTextArea; // Multi-line text area.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places parts in North, Center, or South regions.
import java.awt.Dimension; // Stores width and height limits.
import java.awt.FlowLayout; // Lines up buttons horizontally.
import java.awt.Font; // Stores text font style and size.
import java.awt.Frame; // Parent window type for modal dialogs.

public class DetailDialog extends JDialog { // Read-only popup showing the full text and info for one announcement.

    public DetailDialog(Frame owner, Announcement announcement) { // Builds and positions the popup dialog.
        super(owner, "Announcement Details", true); // Sets parent window, title, and modal behavior (blocks until closed).

        JPanel content = new JPanel(new BorderLayout(0, 14)); // Main popup layout with 14px vertical gaps.
        content.setBackground(Theme.BACKGROUND); // Light grey background matching the app.
        content.setBorder(new EmptyBorder(24, 24, 20, 24)); // Inner padding around the dialog edges.

        // Header: title and meta information.
        JPanel header = new JPanel(); // Vertical container for title and metadata.
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS)); // Stacks title above metadata.
        header.setOpaque(false); // Transparent so the grey background shows.

        JLabel title = new JLabel("<html><body style='width:520px'><b>" // Wraps long titles at 520px in bold.
                + Theme.escapeHtml(announcement.getTitle()) + "</b></body></html>"); // Safely escapes special characters in the title.
        title.setFont(Theme.font(Font.BOLD, 20)); // Large bold title font.
        title.setForeground(Theme.TEXT); // Dark text color.
        title.setAlignmentX(LEFT_ALIGNMENT); // Aligns to the left edge.

        JLabel meta = new JLabel("Posted " + announcement.getCreatedAtText() // Shows when the announcement was posted.
                + "  \u2022  Duration: " + announcement.getDuration()); // Separates with a bullet and shows duration.
        meta.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt metadata font.
        meta.setForeground(Theme.MUTED); // Softer grey text.
        meta.setAlignmentX(LEFT_ALIGNMENT); // Aligns to the left edge.

        header.add(title); // Adds the title to the header.
        header.add(Box.createVerticalStrut(8)); // 8px gap between title and metadata.
        header.add(meta); // Adds the metadata line.
        content.add(header, BorderLayout.NORTH); // Places the header at the top of the dialog.

        // Full message inside a scroll pane.
        JTextArea messageArea = new JTextArea(announcement.getMessage()); // Loads the full announcement body.
        messageArea.setEditable(false); // Read-only so users cannot edit the text here.
        messageArea.setLineWrap(true); // Wraps long lines to fit the box.
        messageArea.setWrapStyleWord(true); // Breaks lines cleanly at word boundaries.
        messageArea.setFont(Theme.font(Font.PLAIN, 15)); // Comfortable 15pt reading font.
        messageArea.setForeground(Theme.TEXT); // Dark text color.
        messageArea.setBackground(Theme.CARD); // White card surface.
        messageArea.setBorder(new EmptyBorder(14, 14, 14, 14)); // Inner padding around the message.
        messageArea.setCaretPosition(0); // Starts scrolled to the very top of the message.

        JScrollPane scroll = new JScrollPane(messageArea); // Wraps the text area so long posts can scroll.
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER)); // Visible border around the message box.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps the scroll viewport white.
        scroll.getVerticalScrollBar().setUnitIncrement(16); // Smoothly scrolls 16px per wheel notch.
        content.add(scroll, BorderLayout.CENTER); // Fills the middle area with the scrollable message.

        // Footer with Close button.
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); // Right-aligned button bar.
        footer.setOpaque(false); // Transparent background.
        JButton close = Theme.primaryButton("Close"); // Styled blue Close button.
        close.addActionListener(e -> dispose()); // Closes and destroys the dialog when clicked.
        footer.add(close); // Adds the Close button.
        content.add(footer, BorderLayout.SOUTH); // Places the footer at the bottom.

        setContentPane(content); // Applies the layout as the dialog's main content.
        setSize(620, 500); // Default popup size.
        setMinimumSize(new Dimension(480, 360)); // Prevents shrinking the dialog too small.
        setLocationRelativeTo(owner); // Centers the popup over the parent window.
    }
}