/*
 * AboutPanel.java
 * About page of the Client application.
 */
package com.announcement.client.about;

import com.announcement.client.ui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;

public class AboutPanel extends JPanel {

    public AboutPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setOpaque(false);

        JLabel heading = new JLabel("About");
        heading.setFont(Theme.font(Font.BOLD, 24));
        heading.setForeground(Theme.TEXT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(heading);
        wrapper.add(Box.createVerticalStrut(16));

        JPanel card = Theme.cardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 420));

        JLabel icon = new JLabel(Theme.logoIcon(64));
        icon.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(icon);
        card.add(Box.createVerticalStrut(12));

        JLabel name = new JLabel("LAN Announcement System - Client");
        name.setFont(Theme.font(Font.BOLD, 20));
        name.setForeground(Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(name);

        JLabel version = new JLabel("Version 1.0");
        version.setFont(Theme.font(Font.PLAIN, 13));
        version.setForeground(Theme.MUTED);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(version);
        card.add(Box.createVerticalStrut(14));

        JLabel description = new JLabel("<html><body style='width:560px'>"
                + "A read-only desktop application that receives announcements from the "
                + "LAN Announcement Server. New, edited and deleted announcements are "
                + "pushed to this application automatically over a TCP socket connection, "
                + "so you always see the latest updates without restarting."
                + "</body></html>");
        description.setFont(Theme.font(Font.PLAIN, 14));
        description.setForeground(Theme.TEXT);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(description);
        card.add(Box.createVerticalStrut(14));

        JLabel details = new JLabel("<html><body style='width:560px'>"
                + "<b>Features</b><br>"
                + "&bull; Latest announcement card and recent announcements list<br>"
                + "&bull; Searchable announcement history with full details<br>"
                + "&bull; Live connection status and automatic reconnection<br>"
                + "&bull; Automatic updates whenever the Server broadcasts a change<br><br>"
                + "<b>Technology</b><br>"
                + "Java SE &bull; Swing &bull; TCP Sockets<br><br>"
                + "Student project - for use on a local area network."
                + "</body></html>");
        details.setFont(Theme.font(Font.PLAIN, 13));
        details.setForeground(Theme.MUTED);
        details.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(details);

        wrapper.add(card);
        add(wrapper, BorderLayout.NORTH);
    }
}
