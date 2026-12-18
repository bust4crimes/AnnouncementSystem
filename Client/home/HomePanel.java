/*
 * HomePanel.java
 * Client dashboard: welcome banner, latest announcement card and the list of
 * recent announcements. Announcements are pushed in by ClientFrame whenever
 * the socket listener reports an update.
 */
package com.announcement.client.home;

import com.announcement.client.model.Announcement;
import com.announcement.client.ui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

public class HomePanel extends JPanel {

    private final LatestCardPanel latestCard = new LatestCardPanel();
    private final RecentListPanel recentList;
    private final JLabel lastUpdatedLabel = Theme.mutedLabel("Last updated: \u2014");

    public HomePanel(Consumer<Announcement> onOpen, Runnable onViewAll, Runnable onRefresh) {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        recentList = new RecentListPanel(onOpen, onViewAll);

        add(buildWelcomeBanner(), BorderLayout.NORTH);

        // Body: latest announcement takes the free space (the card can shrink
        // and its message area scrolls); the recent list keeps a fixed height.
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        JPanel latestHeader = sectionHeader("Latest Announcement");
        JPanel refreshArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        refreshArea.setOpaque(false);
        refreshArea.add(lastUpdatedLabel);
        JButton refreshButton = Theme.secondaryButton("Refresh");
        refreshButton.addActionListener(e -> onRefresh.run());
        refreshArea.add(refreshButton);
        latestHeader.add(refreshArea, BorderLayout.EAST);
        body.add(latestHeader, BorderLayout.NORTH);

        body.add(latestCard, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(0, 8));
        lower.setOpaque(false);
        lower.add(sectionHeader("Recent Announcements"), BorderLayout.NORTH);
        lower.add(recentList, BorderLayout.CENTER);
        body.add(lower, BorderLayout.SOUTH);

        add(body, BorderLayout.CENTER);

        setAnnouncements(Collections.emptyList());
    }

    private JPanel sectionHeader(String text) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 18));
        label.setForeground(Theme.TEXT);
        row.add(label, BorderLayout.WEST);
        return row;
    }

    private JPanel buildWelcomeBanner() {
        JPanel banner = new BannerPanel();
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(new EmptyBorder(20, 26, 20, 26));

        JLabel title = new JLabel("Welcome!");
        title.setFont(Theme.font(Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Stay updated with the latest announcements.");
        subtitle.setFont(Theme.font(Font.PLAIN, 14));
        subtitle.setForeground(new Color(0xDBEAFE));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        banner.add(title);
        banner.add(Box.createVerticalStrut(4));
        banner.add(subtitle);
        return banner;
    }

    /**
     * Called by ClientFrame on the Event Dispatch Thread with the full list
     * of announcements received from the Server.
     */
    public void setAnnouncements(List<Announcement> received) {
        long now = System.currentTimeMillis();
        List<Announcement> active = new ArrayList<>();
        for (Announcement a : received) {
            // Expired announcements are never shown as active on the dashboard.
            if (a.isActive(now)) {
                active.add(a);
            }
        }
        active.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed());

        Announcement latest = active.isEmpty() ? null : active.get(0);
        latestCard.setAnnouncement(latest);

        List<Announcement> recent = active.size() > 1
                ? active.subList(1, Math.min(active.size(), 6))
                : Collections.emptyList();
        recentList.setAnnouncements(recent);

        lastUpdatedLabel.setText("Last updated: "
                + new SimpleDateFormat("HH:mm:ss").format(new Date()));
    }

    /** Banner with a blue gradient background. */
    private static class BannerPanel extends JPanel {
        BannerPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY, getWidth(), getHeight(), Theme.SECONDARY));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
