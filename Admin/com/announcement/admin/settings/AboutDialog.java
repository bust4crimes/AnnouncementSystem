/*
- AboutDialog.java
- Simple About dialog for the Admin application.
 */
package com.announcement.admin.settings; // Puts this file inside the admin settings folder.

import com.announcement.admin.ui.Theme; // Gives us shared colors, fonts, icons, and buttons.

import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.BoxLayout; // Stacks elements in a single column or row.
import javax.swing.JButton; // Clickable button.
import javax.swing.JDialog; // Popup dialog window.
import javax.swing.JLabel; // Text or icon display label.
import javax.swing.JPanel; // Container for grouping controls.
import javax.swing.SwingConstants; // Alignment options like centered text.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.Dimension; // Stores width and height sizes.
import java.awt.Font; // Stores text font style and size.
import java.awt.Frame; // Parent window type that can own this popup.

public class AboutDialog extends JDialog { // Popup window showing app info, version, and credits.

    public AboutDialog(Frame owner) { // Builds the About dialog attached to the main Admin window.
        super(owner, "About - Announcement System Admin", true); // Sets parent, title bar text, and modal (blocks main window until closed).

        JPanel content = new JPanel(); // Main container inside the dialog.
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS)); // Stacks items vertically from top to bottom.
        content.setBackground(Theme.CARD); // Uses the white card background.
        content.setBorder(new EmptyBorder(28, 32, 24, 32)); // Adds inner padding (top, left, bottom, right).

        JLabel icon = new JLabel(Theme.logoIcon(64)); // Displays the app logo at 64px.
        icon.setAlignmentX(CENTER_ALIGNMENT); // Centers the logo horizontally.
        content.add(icon); // Adds the logo to the popup.
        content.add(Box.createVerticalStrut(12)); // 12px gap below the logo.

        JLabel name = new JLabel("Announcement System - Admin Panel"); // App title shown in the popup.
        name.setFont(Theme.font(Font.BOLD, 18)); // Bold 18pt heading.
        name.setForeground(Theme.TEXT); // Dark text color.
        name.setAlignmentX(CENTER_ALIGNMENT); // Centers the title.
        content.add(name); // Adds the title.

        JLabel version = new JLabel("Version 1.0"); // Version number label.
        version.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        version.setForeground(Theme.MUTED); // Softer grey text.
        version.setAlignmentX(CENTER_ALIGNMENT); // Centers the version text.
        content.add(version); // Adds the version label.
        content.add(Box.createVerticalStrut(18)); // 18px gap before the description.

        JLabel description = new JLabel("<html><body style='width:340px; text-align:center'>" // Wraps and centers the summary text.
                + "A LAN-based announcement system built with Java Swing and TCP sockets. " // Explains the app's network setup.
                + "Administrators can post, edit and delete announcements, which are stored " // Summarizes admin actions.
                + "on the Server and delivered to every connected Client." // Explains how updates reach users.
                + "</body></html>"); // Closes the HTML wrapper.
        description.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt reading font.
        description.setForeground(Theme.TEXT); // Dark text color.
        description.setAlignmentX(CENTER_ALIGNMENT); // Centers the label inside the column.
        description.setHorizontalAlignment(SwingConstants.CENTER); // Centers its text lines.
        content.add(description); // Adds the description.
        content.add(Box.createVerticalStrut(18)); // 18px gap before project notes.

        JLabel project = new JLabel("<html><body style='text-align:center'>" // Short project metadata block.
                + "Student project<br>" // Project type line.
                + "Java SE &bull; Swing &bull; TCP Socket Programming<br>" // Tech stack summary with bullet dots.
                + "Default admin account: admin / admin123" // Helpful default login note.
                + "</body></html>"); // Closes HTML text.
        project.setFont(Theme.font(Font.PLAIN, 12)); // Compact 12pt font.
        project.setForeground(Theme.MUTED); // Soft grey text.
        project.setAlignmentX(CENTER_ALIGNMENT); // Centers the metadata block.
        project.setHorizontalAlignment(SwingConstants.CENTER); // Centers each line.
        content.add(project); // Adds the metadata label.
        content.add(Box.createVerticalStrut(22)); // 22px gap above the Close button.

        JButton close = Theme.primaryButton("Close"); // Main button to dismiss the dialog.
        close.setAlignmentX(CENTER_ALIGNMENT); // Centers the button.
        close.addActionListener(e -> dispose()); // Closes and frees the popup when clicked.
        content.add(close); // Adds the Close button.

        setContentPane(content); // Sets this panel as the popup's main content.
        setPreferredSize(new Dimension(440, 420)); // Preferred popup width and height.
        pack(); // Sizes the dialog to fit its contents cleanly.
        setLocationRelativeTo(owner); // Centers the popup over the parent window.
    }
}