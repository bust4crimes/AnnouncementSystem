/*
 * AboutDialog.java
 * Simple About dialog for the Admin application.
 */
package com.announcement.admin.settings;

import com.announcement.admin.ui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;

public class AboutDialog extends JDialog {

    public AboutDialog(Frame owner) {
        super(owner, "About - Announcement System Admin", true);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(new EmptyBorder(28, 32, 24, 32));

        JLabel icon = new JLabel(Theme.logoIcon(64));
        icon.setAlignmentX(CENTER_ALIGNMENT);
        content.add(icon);
        content.add(Box.createVerticalStrut(12));

        JLabel name = new JLabel("Announcement System - Admin Panel");
        name.setFont(Theme.font(Font.BOLD, 18));
        name.setForeground(Theme.TEXT);
        name.setAlignmentX(CENTER_ALIGNMENT);
        content.add(name);

        JLabel version = new JLabel("Version 1.0");
        version.setFont(Theme.font(Font.PLAIN, 13));
        version.setForeground(Theme.MUTED);
        version.setAlignmentX(CENTER_ALIGNMENT);
        content.add(version);
        content.add(Box.createVerticalStrut(18));

        JLabel description = new JLabel("<html><body style='width:340px; text-align:center'>"
                + "A LAN-based announcement system built with Java Swing and TCP sockets. "
                + "Administrators can post, edit and delete announcements, which are stored "
                + "on the Server and delivered to every connected Client."
                + "</body></html>");
        description.setFont(Theme.font(Font.PLAIN, 13));
        description.setForeground(Theme.TEXT);
        description.setAlignmentX(CENTER_ALIGNMENT);
        description.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(description);
        content.add(Box.createVerticalStrut(18));

        JLabel project = new JLabel("<html><body style='text-align:center'>"
                + "Student project<br>"
                + "Java SE &bull; Swing &bull; TCP Socket Programming<br>"
                + "Default admin account: admin / admin123"
                + "</body></html>");
        project.setFont(Theme.font(Font.PLAIN, 12));
        project.setForeground(Theme.MUTED);
        project.setAlignmentX(CENTER_ALIGNMENT);
        project.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(project);
        content.add(Box.createVerticalStrut(22));

        JButton close = Theme.primaryButton("Close");
        close.setAlignmentX(CENTER_ALIGNMENT);
        close.addActionListener(e -> dispose());
        content.add(close);

        setContentPane(content);
        setPreferredSize(new Dimension(440, 420));
        pack();
        setLocationRelativeTo(owner);
    }
}
