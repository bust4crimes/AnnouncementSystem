/*
 * RecentListPanel.java
 * Shows a short list of recent announcements (title and date/time).
 * Clicking an item opens the full details.
 */
package com.announcement.client.home;

import com.announcement.client.model.Announcement;
import com.announcement.client.ui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

public class RecentListPanel extends JPanel {

    private final Consumer<Announcement> onOpen;
    private final JPanel itemsPanel = new JPanel();

    public RecentListPanel(Consumer<Announcement> onOpen, Runnable onViewAll) {
        this.onOpen = onOpen;

        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel card = Theme.cardPanel();
        card.setLayout(new BorderLayout(0, 8));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel hint = new JLabel("Click an announcement to read the full message.");
        hint.setFont(Theme.font(Font.PLAIN, 12));
        hint.setForeground(Theme.MUTED);
        header.add(hint, BorderLayout.WEST);

        JButton viewAll = Theme.secondaryButton("View All");
        viewAll.addActionListener(e -> onViewAll.run());
        header.add(viewAll, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
        itemsPanel.setBackground(Theme.CARD);

        JScrollPane scroll = new JScrollPane(itemsPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CARD);
        scroll.setPreferredSize(new Dimension(0, 150));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);

        add(card, BorderLayout.CENTER);
    }

    /** Rebuilds the item list. */
    public void setAnnouncements(List<Announcement> announcements) {
        itemsPanel.removeAll();
        if (announcements == null || announcements.isEmpty()) {
            JLabel empty = new JLabel("No other announcements yet.");
            empty.setFont(Theme.font(Font.PLAIN, 13));
            empty.setForeground(Theme.MUTED);
            empty.setBorder(new EmptyBorder(12, 4, 12, 4));
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            itemsPanel.add(empty);
        } else {
            for (Announcement a : announcements) {
                itemsPanel.add(buildItem(a));
            }
        }
        itemsPanel.add(Box.createVerticalGlue());
        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    private JPanel buildItem(Announcement a) {
        JPanel item = new JPanel(new BorderLayout(12, 0));
        item.setBackground(Theme.CARD);
        item.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEEF2F7)),
                new EmptyBorder(10, 4, 10, 4)));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.setToolTipText(a.getTitle());

        JLabel title = new JLabel(a.getTitle());
        title.setFont(Theme.font(Font.BOLD, 14));
        title.setForeground(Theme.TEXT);

        JLabel date = new JLabel(a.getCreatedAtText());
        date.setFont(Theme.font(Font.PLAIN, 12));
        date.setForeground(Theme.MUTED);

        item.add(title, BorderLayout.CENTER);
        item.add(date, BorderLayout.EAST);

        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onOpen.accept(a);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                item.setBackground(Theme.PALE_BLUE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                item.setBackground(Theme.CARD);
            }
        };
        item.addMouseListener(click);
        title.addMouseListener(click);
        date.addMouseListener(click);

        return item;
    }
}
