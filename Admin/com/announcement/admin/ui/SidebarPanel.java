/*
- SidebarPanel.java
- Dark navigation sidebar for the Admin dashboard.
 */
package com.announcement.admin.ui; // Puts this file inside the admin UI folder.

import javax.swing.Box; // Invisible spacer used for gaps.
import javax.swing.BoxLayout; // Stacks components in a row or column.
import javax.swing.JButton; // Clickable button.
import javax.swing.JLabel; // Text or icon label.
import javax.swing.JPanel; // Container for grouping sidebar elements.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.Color; // Represents colors.
import java.awt.Component; // Base type for UI elements (used for left-alignment).
import java.awt.Dimension; // Stores width and height values.
import java.awt.Font; // Stores text font style and size.
import java.util.LinkedHashMap; // Map that remembers the order navigation buttons were added.
import java.util.Map; // Key-value lookup type.
import java.util.function.Consumer; // Callback type that accepts one value (the page key).

public class SidebarPanel extends JPanel { // Left navy menu used to switch dashboard pages, open About, or log out.

    private static final Color SELECTED_BACKGROUND = new Color(0x24457F); // Highlight color for the active menu button.

    private final Map<String, JButton> navButtons = new LinkedHashMap<>(); // Stores page buttons by key (`COMPOSE`, `HISTORY`, `SETTINGS`).
    private final JLabel userLabel = new JLabel(" "); // Shows who is currently logged in at the bottom.

    public SidebarPanel(Consumer<String> onNavigate, Runnable onAbout, Runnable onLogout) { // Builds the sidebar and wires its callbacks.
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); // Stacks branding, menu buttons, and footer vertically.
        setBackground(Theme.NAVY); // Dark navy sidebar background.
        setPreferredSize(new Dimension(240, 0)); // Fixed 240px width; height stretches with the window.
        setBorder(new EmptyBorder(24, 18, 20, 18)); // Inner padding (top, left, bottom, right).

        add(buildBrand()); // Adds the app logo and title at the top.
        add(Box.createVerticalStrut(28)); // Gap before the menu links.

        addNavButton("COMPOSE", "Post Announcement", onNavigate); // Adds the Compose page button.
        add(Box.createVerticalStrut(6)); // Small spacing between buttons.
        addNavButton("HISTORY", "History", onNavigate); // Adds the History page button.
        add(Box.createVerticalStrut(6)); // Small spacing between buttons.
        addNavButton("SETTINGS", "Settings", onNavigate); // Adds the Settings page button.
        add(Box.createVerticalStrut(6)); // Small spacing before About.

        JButton aboutButton = Theme.sidebarButton("About"); // Creates the About menu button.
        aboutButton.addActionListener(e -> onAbout.run()); // Opens the About popup when clicked.
        add(aboutButton); // Adds About to the sidebar.

        add(Box.createVerticalGlue()); // Pushes the logged-in user label and Logout button to the bottom.

        userLabel.setFont(Theme.font(Font.PLAIN, 12)); // Compact 12pt label font.
        userLabel.setForeground(new Color(0xC7D2FE)); // Soft light-indigo text on the dark navy background.
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge of the sidebar.
        add(userLabel); // Adds the logged-in user label.
        add(Box.createVerticalStrut(10)); // Gap above Logout.

        JButton logoutButton = Theme.sidebarButton("Logout"); // Creates the Logout button.
        logoutButton.setForeground(new Color(0xFCA5A5)); // Soft red tint so Logout stands out.
        logoutButton.addActionListener(e -> onLogout.run()); // Runs the logout flow when clicked.
        add(logoutButton); // Adds Logout to the bottom.
    }

    private JPanel buildBrand() { // Builds the logo icon and "Announcement / Admin Panel" header.
        JPanel brand = new JPanel(); // Horizontal row for icon + text.
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS)); // Places items side by side.
        brand.setOpaque(false); // Transparent so the navy sidebar shows.
        brand.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge.
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44)); // Caps header height at 44px.

        JLabel icon = new JLabel(Theme.logoIcon(40)); // Renders the app logo at 40px.
        brand.add(icon); // Adds the logo.
        brand.add(Box.createHorizontalStrut(10)); // Gap between logo and text.

        JPanel names = new JPanel(); // Vertical stack for the title and subtitle.
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS)); // Stacks title above subtitle.
        names.setOpaque(false); // Transparent background.
        JLabel name = new JLabel("Announcement"); // Main brand name.
        name.setFont(Theme.font(Font.BOLD, 15)); // Bold 15pt text.
        name.setForeground(Color.WHITE); // Crisp white text.
        JLabel sub = new JLabel("Admin Panel"); // Secondary label.
        sub.setFont(Theme.font(Font.PLAIN, 11)); // Small 11pt font.
        sub.setForeground(new Color(0x93A5D6)); // Muted periwinkle-grey text.
        names.add(name); // Adds the brand title.
        names.add(sub); // Adds the subtitle.
        brand.add(names); // Adds the text stack to the brand row.

        return brand; // Returns the finished brand header.
    }

    private void addNavButton(String key, String text, Consumer<String> onNavigate) { // Helper to create and register a page button.
        JButton button = Theme.sidebarButton(text); // Creates a styled sidebar button.
        button.addActionListener(e -> onNavigate.accept(key)); // Switches to `key` when clicked.
        navButtons.put(key, button); // Saves it so `setSelected` can highlight it later.
        add(button); // Adds the button to the sidebar.
    }

    /** Highlights the navigation entry for the visible page. */
    public void setSelected(String key) { // Updates button colors to show which page is currently open.
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) { // Loops through all page buttons.
            boolean selected = entry.getKey().equals(key); // True for the active page.
            entry.getValue().setBackground(selected ? SELECTED_BACKGROUND : Theme.NAVY); // Highlights active button.
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(0xC7D2FE)); // Brightens active text.
        }
    }

    public void setUsername(String username) { // Updates the "Logged in as: ..." label at the bottom.
        userLabel.setText(username == null || username.isEmpty() // If nobody is logged in...
                ? " " : "Logged in as: " + username); // ...keep a blank space; otherwise show the username.
    }
}