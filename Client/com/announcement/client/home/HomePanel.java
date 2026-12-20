/*
- HomePanel.java
- Client dashboard: welcome banner, latest announcement card and the list of
- recent announcements. Announcements are pushed in by ClientFrame whenever
- the socket listener reports an update.
 */
package com.announcement.client.home; // Puts this file inside the client home dashboard folder.

import com.announcement.client.model.Announcement; // Data model for an announcement post.
import com.announcement.client.ui.Theme; // Shared colors, fonts, and button styles.

import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.BoxLayout; // Stacks elements vertically.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places sections in North, Center, or South areas.
import java.awt.Color; // RGB/hex color values.
import java.awt.Component; // Base UI type used for left-alignment.
import java.awt.FlowLayout; // Lines up labels and buttons on the right.
import java.awt.Font; // Stores text font style and size.
import java.awt.GradientPaint; // Smooth two-color gradient for the welcome banner.
import java.awt.Graphics; // Base 2D drawing context.
import java.awt.Graphics2D; // Extended 2D drawing tools (used for rounded gradient fill).
import java.awt.RenderingHints; // Smooths edges and text during custom painting.
import java.text.SimpleDateFormat; // Formats the "Last updated" clock timestamp.
import java.util.ArrayList; // Resizable list for active announcements.
import java.util.Collections; // Helpers for empty lists and sublists.
import java.util.Comparator; // Sorts announcements from newest to oldest.
import java.util.Date; // Current time object for the refresh label.
import java.util.List; // Ordered collection type.
import java.util.function.Consumer; // Callback that opens an announcement in a detail dialog.

public class HomePanel extends JPanel { // Main Client home screen showing the banner, latest post, and recent list.

    private final LatestCardPanel latestCard = new LatestCardPanel(); // Big card showing the newest active announcement.
    private final RecentListPanel recentList; // Compact list showing the next few recent active announcements.
    private final JLabel lastUpdatedLabel = Theme.mutedLabel("Last updated: \u2014"); // Clock readout with an em-dash placeholder.

    public HomePanel(Consumer<Announcement> onOpen, Runnable onViewAll, Runnable onRefresh) { // Builds the dashboard layout.
        setLayout(new BorderLayout(0, 16)); // 16px vertical gap between banner and body.
        setBackground(Theme.BACKGROUND); // Light grey background matching the Client UI.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // 24px outer padding.

        recentList = new RecentListPanel(onOpen, onViewAll); // Wires row clicks and "View All" navigation.

        add(buildWelcomeBanner(), BorderLayout.NORTH); // Places the blue gradient welcome banner at the top.

        // Body: latest announcement takes the free space (the card can shrink
        // and its message area scrolls); the recent list keeps a fixed height.
        JPanel body = new JPanel(new BorderLayout(0, 12)); // Main content area with 12px gaps.
        body.setOpaque(false); // Transparent so the grey background shows.

        JPanel latestHeader = sectionHeader("Latest Announcement"); // Section title on the left.
        JPanel refreshArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); // Timestamp + Refresh button on the right.
        refreshArea.setOpaque(false); // Transparent background.
        refreshArea.add(lastUpdatedLabel); // Shows when announcements were last synced.
        JButton refreshButton = Theme.secondaryButton("Refresh"); // Button to manually ask the Server for updates.
        refreshButton.addActionListener(e -> onRefresh.run()); // Triggers the refresh callback when clicked.
        refreshArea.add(refreshButton); // Adds the Refresh button.
        latestHeader.add(refreshArea, BorderLayout.EAST); // Places controls on the top right of the section.
        body.add(latestHeader, BorderLayout.NORTH); // Adds the Latest Announcement header.

        body.add(latestCard, BorderLayout.CENTER); // Expands the latest card to fill middle space.

        JPanel lower = new JPanel(new BorderLayout(0, 8)); // Wrapper for Recent Announcements header + list.
        lower.setOpaque(false); // Transparent background.
        lower.add(sectionHeader("Recent Announcements"), BorderLayout.NORTH); // Section heading.
        lower.add(recentList, BorderLayout.CENTER); // Recent announcements list.
        body.add(lower, BorderLayout.SOUTH); // Pins the recent list at the bottom.

        add(body, BorderLayout.CENTER); // Places the dashboard body under the banner.

        setAnnouncements(Collections.emptyList()); // Initializes empty states and sets the initial timestamp.
    }

    private JPanel sectionHeader(String text) { // Helper for bold section titles above dashboard blocks.
        JPanel row = new JPanel(new BorderLayout()); // Full-width header row.
        row.setOpaque(false); // Transparent background.
        JLabel label = new JLabel(text); // Section title text.
        label.setFont(Theme.font(Font.BOLD, 18)); // Medium-large bold heading.
        label.setForeground(Theme.TEXT); // Dark text color.
        row.add(label, BorderLayout.WEST); // Left-aligns the title.
        return row; // Returns the header row.
    }

    private JPanel buildWelcomeBanner() { // Builds the rounded blue greeting banner at the top.
        JPanel banner = new BannerPanel(); // Custom gradient panel.
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS)); // Stacks title over subtitle.
        banner.setBorder(new EmptyBorder(20, 26, 20, 26)); // Generous inner padding.

        JLabel title = new JLabel("Welcome!"); // Greeting heading.
        title.setFont(Theme.font(Font.BOLD, 26)); // Large bold banner title.
        title.setForeground(Color.WHITE); // Crisp white text.
        title.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns to the left edge.

        JLabel subtitle = new JLabel("Stay updated with the latest announcements."); // Short helper line.
        subtitle.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt font.
        subtitle.setForeground(new Color(0xDBEAFE)); // Soft pale-blue subtitle text.
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns to the left edge.

        banner.add(title); // Adds the greeting.
        banner.add(Box.createVerticalStrut(4)); // Small 4px gap.
        banner.add(subtitle); // Adds the subtitle.
        return banner; // Returns the finished banner.
    }

    /**
- Called by ClientFrame on the Event Dispatch Thread with the full list
- of announcements received from the Server.
     */
    public void setAnnouncements(List<Announcement> received) { // Filters active posts, updates Latest & Recent, and stamps the time.
        long now = System.currentTimeMillis(); // Current time used to filter out expired posts.
        List<Announcement> active = new ArrayList<>(); // Holds only currently active announcements.
        for (Announcement a : received) { // Checks every post sent by the Server.
            // Expired announcements are never shown as active on the dashboard.
            if (a.isActive(now)) { // Keeps posts that haven't passed their duration.
                active.add(a); // Adds active announcement.
            }
        }
        active.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed()); // Newest announcements come first.

        Announcement latest = active.isEmpty() ? null : active.get(0); // Picks the newest active post (or null if none).
        latestCard.setAnnouncement(latest); // Updates the hero card.

        List<Announcement> recent = active.size() > 1 // Takes up to 5 runner-up posts (indices 1..5).
                ? active.subList(1, Math.min(active.size(), 6)) // Caps the recent list so the home screen stays tidy.
                : Collections.emptyList(); // Empty list if there is 0 or 1 active announcement.
        recentList.setAnnouncements(recent); // Updates the Recent Announcements list.

        lastUpdatedLabel.setText("Last updated: " // Updates the sync clock to current local time.
                + new SimpleDateFormat("HH:mm:ss").format(new Date())); // Formats as 24-hour HH:mm:ss.
    }

    /** Banner with a blue gradient background. */
    private static class BannerPanel extends JPanel { // Custom panel that paints a rounded blue gradient banner.
        BannerPanel() { // Sets up transparency so rounded corners don't leave square edges.
            setOpaque(false); // Lets the parent light grey background show outside the rounded shape.
        }

        @Override
        protected void paintComponent(Graphics g) { // Draws the gradient background behind the banner labels.
            Graphics2D g2 = (Graphics2D) g.create(); // Makes a safe copy of the graphics context.
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // Smooths the rounded corners.
            g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY, getWidth(), getHeight(), Theme.SECONDARY)); // Diagonal blue gradient.
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20); // Fills a 20px-radius rounded rectangle.
            g2.dispose(); // Releases the graphics copy.
            super.paintComponent(g); // Paints the child labels on top of the banner.
        }
    }
}