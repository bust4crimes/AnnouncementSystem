/*
 * PreviewPanel.java
 * Live preview of the announcement being composed. It never sends or changes
 * anything on the Server; it only mirrors the form fields.
 */
package com.announcement.admin.compose;

import com.announcement.admin.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.text.SimpleDateFormat;
import java.util.Date;

public class PreviewPanel extends JPanel {

    private final JLabel titleLabel = new JLabel();
    private final JLabel metaLabel = Theme.mutedLabel(" ");
    private final JTextArea messageArea = new JTextArea();
    private final JLabel timestampLabel = Theme.mutedLabel("Live preview");

    public PreviewPanel() {
        setLayout(new BorderLayout());
        setOpaque(false);
        add(buildCard(), BorderLayout.CENTER);
        updatePreview("", "", (String) null);
    }

    private JPanel buildCard() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel heading = new JLabel("Preview");
        heading.setFont(Theme.font(Font.BOLD, 16));
        heading.setForeground(Theme.TEXT);
        header.add(heading, BorderLayout.WEST);
        header.add(timestampLabel, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel badge = new JLabel("LATEST");
        badge.setFont(Theme.font(Font.BOLD, 10));
        badge.setForeground(Theme.PRIMARY);
        badge.setOpaque(true);
        badge.setBackground(Theme.PALE_BLUE);
        badge.setBorder(new EmptyBorder(3, 8, 3, 8));
        badge.setAlignmentX(LEFT_ALIGNMENT);
        body.add(badge);
        body.add(Box.createVerticalStrut(10));

        titleLabel.setFont(Theme.font(Font.BOLD, 18));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(titleLabel);
        body.add(Box.createVerticalStrut(6));

        metaLabel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(metaLabel);
        body.add(Box.createVerticalStrut(12));

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(Theme.font(Font.PLAIN, 14));
        messageArea.setForeground(Theme.TEXT);
        messageArea.setBackground(Theme.CARD);
        messageArea.setBorder(new EmptyBorder(4, 0, 4, 0));

        JScrollPane scroll = new JScrollPane(messageArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CARD);
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(0, 240));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        body.add(scroll);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /**
     * Mirrors the current form values. Empty values show a friendly
     * placeholder so the administrator can see the final shape.
     */
    public void updatePreview(String title, String message, String duration) {
        String safeTitle = title == null ? "" : title.trim();
        String safeMessage = message == null ? "" : message.trim();
        String safeDuration = duration == null || duration.isEmpty() ? "1 Day" : duration;

        if (safeTitle.isEmpty()) {
            titleLabel.setText("<html><body style='width:320px'>"
                    + "<span style='color:#94A3B8'>Your title will appear here</span>"
                    + "</body></html>");
        } else {
            titleLabel.setText("<html><body style='width:320px'><b>"
                    + Theme.escapeHtml(safeTitle) + "</b></body></html>");
        }

        if (safeMessage.isEmpty()) {
            messageArea.setText("Your message preview will appear here.");
            messageArea.setForeground(new java.awt.Color(0x94A3B8));
        } else {
            messageArea.setText(safeMessage);
            messageArea.setForeground(Theme.TEXT);
        }

        metaLabel.setText("Visible for: " + safeDuration);
        timestampLabel.setText("Live preview \u2022 "
                + new SimpleDateFormat("HH:mm:ss").format(new Date()));
    }

    /** Restores the empty preview state. */
    public void reset() {
        updatePreview("", "", (String) null);
    }
}
