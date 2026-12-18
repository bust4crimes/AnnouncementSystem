/*
 * LatestCardPanel.java
 * Prominent card on the Client home page showing the latest active
 * announcement, or a friendly empty state when there is none.
 */
package com.announcement.client.home;

import com.announcement.client.model.Announcement;
import com.announcement.client.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

public class LatestCardPanel extends JPanel {

    private final CardLayout states = new CardLayout();
    private final JPanel statePanel = new JPanel(states);

    private final JLabel titleLabel = new JLabel();
    private final JLabel metaLabel = new JLabel(" ");
    private final JTextArea messageArea = new JTextArea();

    public LatestCardPanel() {
        setLayout(new BorderLayout());
        setOpaque(false);

        statePanel.setOpaque(false);
        statePanel.add(buildAnnouncementCard(), "CONTENT");
        statePanel.add(buildEmptyCard(), "EMPTY");
        add(statePanel, BorderLayout.CENTER);

        setAnnouncement(null);
    }

    private JPanel buildAnnouncementCard() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(22, 24, 22, 24)));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        JLabel badge = new JLabel("LATEST ANNOUNCEMENT");
        badge.setFont(Theme.font(Font.BOLD, 10));
        badge.setForeground(Theme.PRIMARY);
        badge.setOpaque(true);
        badge.setBackground(Theme.PALE_BLUE);
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        JPanel badgeRow = new JPanel(new BorderLayout());
        badgeRow.setOpaque(false);
        badgeRow.add(badge, BorderLayout.WEST);
        header.add(badgeRow, BorderLayout.NORTH);

        titleLabel.setFont(Theme.font(Font.BOLD, 22));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setVerticalAlignment(SwingConstants.TOP);
        header.add(titleLabel, BorderLayout.CENTER);

        metaLabel.setFont(Theme.font(Font.PLAIN, 12));
        metaLabel.setForeground(Theme.MUTED);
        header.add(metaLabel, BorderLayout.SOUTH);

        card.add(header, BorderLayout.NORTH);

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(Theme.font(Font.PLAIN, 15));
        messageArea.setForeground(Theme.TEXT);
        messageArea.setBackground(Theme.CARD);
        messageArea.setBorder(new EmptyBorder(4, 0, 4, 0));

        JScrollPane scroll = new JScrollPane(messageArea);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xEEF2F7)));
        scroll.getViewport().setBackground(Theme.CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildEmptyCard() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new java.awt.GridBagLayout());

        JPanel center = new JPanel();
        center.setLayout(new javax.swing.BoxLayout(center, javax.swing.BoxLayout.Y_AXIS));
        center.setOpaque(false);

        JLabel icon = new JLabel(Theme.logoIcon(44));
        icon.setAlignmentX(CENTER_ALIGNMENT);
        center.add(icon);
        center.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("No announcements yet");
        title.setFont(Theme.font(Font.BOLD, 18));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(CENTER_ALIGNMENT);
        center.add(title);
        center.add(Box.createVerticalStrut(6));

        JLabel hint = new JLabel("New announcements will appear here automatically.");
        hint.setFont(Theme.font(Font.PLAIN, 13));
        hint.setForeground(Theme.MUTED);
        hint.setAlignmentX(CENTER_ALIGNMENT);
        center.add(hint);

        card.add(center);
        return card;
    }

    /** Shows the given announcement, or the empty state when null. */
    public void setAnnouncement(Announcement announcement) {
        if (announcement == null) {
            states.show(statePanel, "EMPTY");
            return;
        }
        titleLabel.setText("<html><body style='width:620px'>"
                + Theme.escapeHtml(announcement.getTitle()) + "</body></html>");
        metaLabel.setText("Posted " + announcement.getCreatedAtText()
                + "  \u2022  Duration: " + announcement.getDuration());
        messageArea.setText(announcement.getMessage());
        messageArea.setCaretPosition(0);
        states.show(statePanel, "CONTENT");
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(d.height, 300));
    }
}
