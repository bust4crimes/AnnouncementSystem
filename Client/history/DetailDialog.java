/*
 * DetailDialog.java
 * Read-only dialog showing one announcement in full.
 */
package com.announcement.client.history;

import com.announcement.client.model.Announcement;
import com.announcement.client.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;

public class DetailDialog extends JDialog {

    public DetailDialog(Frame owner, Announcement announcement) {
        super(owner, "Announcement Details", true);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(new EmptyBorder(24, 24, 20, 24));

        // Header: title and meta information.
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("<html><body style='width:520px'><b>"
                + Theme.escapeHtml(announcement.getTitle()) + "</b></body></html>");
        title.setFont(Theme.font(Font.BOLD, 20));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel meta = new JLabel("Posted " + announcement.getCreatedAtText()
                + "  \u2022  Duration: " + announcement.getDuration());
        meta.setFont(Theme.font(Font.PLAIN, 12));
        meta.setForeground(Theme.MUTED);
        meta.setAlignmentX(LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(8));
        header.add(meta);
        content.add(header, BorderLayout.NORTH);

        // Full message inside a scroll pane.
        JTextArea messageArea = new JTextArea(announcement.getMessage());
        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(Theme.font(Font.PLAIN, 15));
        messageArea.setForeground(Theme.TEXT);
        messageArea.setBackground(Theme.CARD);
        messageArea.setBorder(new EmptyBorder(14, 14, 14, 14));
        messageArea.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(messageArea);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        content.add(scroll, BorderLayout.CENTER);

        // Footer with Close button.
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        JButton close = Theme.primaryButton("Close");
        close.addActionListener(e -> dispose());
        footer.add(close);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
        setSize(620, 500);
        setMinimumSize(new Dimension(480, 360));
        setLocationRelativeTo(owner);
    }
}
