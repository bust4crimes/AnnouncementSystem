/*
- AboutPanel.java
- About page of the Client application.
 */
package com.announcement.client.about; // Puts this file inside the client about folder.

import com.announcement.client.ui.Theme; // Gives us shared colors, fonts, and card styling.

import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.BoxLayout; // Stacks elements in a single column.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places parts in top/center/bottom areas.
import java.awt.Component; // Base UI type used for left-alignment.
import java.awt.Font; // Stores text font style and size.

public class AboutPanel extends JPanel { // Info page showing what the Client app is and what it can do.

    public AboutPanel() { // Builds the About screen when opened.
        setLayout(new BorderLayout()); // Lets the content sit cleanly inside the panel.
        setBackground(Theme.BACKGROUND); // Uses the app's light grey background.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // Adds 24px breathing room around the edges.

        JPanel wrapper = new JPanel(); // Outer vertical stack for heading and card.
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS)); // Stacks items from top to bottom.
        wrapper.setOpaque(false); // Transparent so the grey background shows.

        JLabel heading = new JLabel("About"); // Main page title.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Big bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        heading.setAlignmentX(Component.LEFT_ALIGNMENT); // Lines up with the left edge.
        wrapper.add(heading); // Adds the heading.
        wrapper.add(Box.createVerticalStrut(16)); // 16px gap below the heading.

        JPanel card = Theme.cardPanel(); // White card container with border and padding.
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS)); // Stacks text lines vertically inside the card.
        card.setAlignmentX(Component.LEFT_ALIGNMENT); // Lines up with the left edge.
        card.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 420)); // Lets it fill width, capped at 420px tall.

       

        JLabel name = new JLabel("LAN Announcement System - Client"); // App name shown at the top of the card.
        name.setFont(Theme.font(Font.BOLD, 20)); // Bold 20pt title.
        name.setForeground(Theme.TEXT); // Dark text color.
        name.setAlignmentX(Component.LEFT_ALIGNMENT); // Left-aligns the name.
        card.add(name); // Adds the app name.

        JLabel version = new JLabel("Version 1.0"); // Version label.
        version.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        version.setForeground(Theme.MUTED); // Softer grey text.
        version.setAlignmentX(Component.LEFT_ALIGNMENT); // Left-aligns the version.
        card.add(version); // Adds the version label.
        card.add(Box.createVerticalStrut(14)); // 14px gap before the summary.

        JLabel description = new JLabel("<html><body style='width:560px'>" // Wraps the overview text at 560px wide.
                + "A read-only desktop application that receives announcements from the " // Explains that users can only view, not post.
                + "LAN Announcement Server. New, edited and deleted announcements are " // Mentions live sync behavior.
                + "pushed to this application automatically over a TCP socket connection, " // Notes the network connection type.
                + "so you always see the latest updates without restarting." // Explains the convenience benefit.
                + "</body></html>"); // Closes the HTML wrapper.
        description.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt reading font.
        description.setForeground(Theme.TEXT); // Dark text color.
        description.setAlignmentX(Component.LEFT_ALIGNMENT); // Left-aligns the description.
        card.add(description); // Adds the description.
        card.add(Box.createVerticalStrut(14)); // 14px gap before the feature list.

        JLabel details = new JLabel("<html><body style='width:560px'>" // Wraps feature bullets and tech notes.
                + "<b>Features</b><br>" // Features subheading.
                + "&bull; Latest announcement card and recent announcements list<br>" // Home screen overview.
                + "&bull; Searchable announcement history with full details<br>" // History tab overview.
                + "&bull; Live connection status and automatic reconnection<br>" // Reliability feature.
                + "&bull; Automatic updates whenever the Server broadcasts a change<br><br>" // Real-time push feature.
                + "<b>Technology</b><br>" // Tech stack subheading.
                + "Java SE &bull; Swing &bull; TCP Sockets<br><br>" // Stack summary with bullet dots.
                + "Student project - for use on a local area network." // Short footer note.
                + "</body></html>"); // Closes the HTML wrapper.
        details.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt detail text.
        details.setForeground(Theme.MUTED); // Softer grey text.
        details.setAlignmentX(Component.LEFT_ALIGNMENT); // Left-aligns the details block.
        card.add(details); // Adds the details block to the card.

        wrapper.add(card); // Places the card inside the vertical wrapper.
        add(wrapper, BorderLayout.NORTH); // Anchors the About section near the top of the panel.
    }
}