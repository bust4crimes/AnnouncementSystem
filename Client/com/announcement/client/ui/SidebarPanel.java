/*
- SidebarPanel.java
- Dark navigation sidebar for the Client window, including the live
- connection status indicator at the bottom.
 */
package com.announcement.client.ui; // Puts this file inside the client UI folder.

import javax.swing.Box; // Invisible spacers for vertical/horizontal gaps and glue.
import javax.swing.BoxLayout; // Stacks sidebar items vertically (or brand items horizontally).
import javax.swing.JButton; // Clickable navigation and settings buttons.
import javax.swing.JLabel; // Text and icon labels.
import javax.swing.JPanel; // Container for grouping sidebar elements.
import javax.swing.border.EmptyBorder; // Adds outer padding around the sidebar.
import java.awt.Color; // RGB/hex color values.
import java.awt.Component; // Base UI type used for left-alignment.
import java.awt.Dimension; // Stores width and height sizes.
import java.awt.FlowLayout; // Places the status dot and text side by side.
import java.awt.Font; // Stores font family, style, and size.
import java.util.LinkedHashMap; // Preserves insertion order for navigation buttons.
import java.util.Map; // Key-value lookup structure.
import java.util.function.Consumer; // Callback that switches to a chosen page key.

public class SidebarPanel extends JPanel { // Left navigation rail for the Client window with brand, tabs, Settings, and status dot.

    private static final Color SELECTED_BACKGROUND = new Color(0x24457F); // Highlight fill for the currently active tab.

    private final Map<String, JButton> navButtons = new LinkedHashMap<>(); // Maps page keys ("HOME", etc.) to their buttons.
    private final JLabel statusDot = new JLabel("\u25CF"); // Colored circle dot showing connection state.
    private final JLabel statusText = new JLabel("Connecting..."); // Short label beside the status dot.

    public SidebarPanel(Consumer<String> onNavigate) { // Convenience constructor without a Settings button.
        this(onNavigate, null); // Delegates to the main constructor.
    }

    public SidebarPanel(Consumer<String> onNavigate, Runnable onOpenSettings) { // Builds the sidebar layout and controls.
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); // Stacks brand, tabs, Settings, and status top-to-bottom.
        setBackground(Theme.NAVY); // Dark navy sidebar background.
        setPreferredSize(new Dimension(240, 0)); // Fixes sidebar width at 240px.
        setBorder(new EmptyBorder(24, 18, 20, 18)); // Inner padding around all four edges.

        add(buildBrand()); // Adds the logo and "Announcement System" title.
        add(Box.createVerticalStrut(28)); // 28px gap before the navigation tabs.

        addNavButton("HOME", "Home", onNavigate); // Home dashboard button.
        add(Box.createVerticalStrut(6)); // Small gap between buttons.
        addNavButton("HISTORY", "History", onNavigate); // History table button.
        add(Box.createVerticalStrut(6)); // Small gap between buttons.
        addNavButton("ABOUT", "About", onNavigate); // About screen button.

        add(Box.createVerticalGlue()); // Pushes Settings and the status bar down to the bottom.
        if (onOpenSettings != null) { // Only shows Settings if a callback was provided.
            JButton settingsButton = Theme.sidebarButton("Settings"); // Styled sidebar button for Server IP/port.
            settingsButton.addActionListener(e -> onOpenSettings.run()); // Opens the Connection Settings popup.
            add(settingsButton); // Adds the Settings button.
            add(Box.createVerticalStrut(8)); // Gap above the connection status row.
        }
        add(buildStatusPanel()); // Adds the live connection indicator at the bottom.

        statusDot.setFont(new Font("Dialog", Font.PLAIN, 14)); // Sizes the dot cleanly across platforms.
        setStatus("Connecting...", Theme.WARNING); // Starts in amber/warning state until first socket check.
    }

    private JPanel buildBrand() { // Builds the app icon and title block at the top of the sidebar.
        JPanel brand = new JPanel(); // Horizontal container for logo and text.
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS)); // Places icon and labels side by side.
        brand.setOpaque(false); // Lets the navy sidebar show through.
        brand.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge.
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44)); // Caps brand height.

        JLabel icon = new JLabel(Theme.logoIcon(40)); // 40px app badge icon.
        brand.add(icon); // Adds the icon.
        brand.add(Box.createHorizontalStrut(10)); // 10px gap between icon and text.

        JPanel names = new JPanel(); // Vertical stack for title and subtitle.
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS)); // Stacks "Announcement" over "System".
        names.setOpaque(false); // Transparent background.
        JLabel name = new JLabel("Announcement"); // Main product name.
        name.setFont(Theme.font(Font.BOLD, 15)); // Bold 15pt title.
        name.setForeground(Color.WHITE); // Crisp white text.
        JLabel sub = new JLabel("System"); // Secondary label.
        sub.setFont(Theme.font(Font.PLAIN, 11)); // Small 11pt subtitle.
        sub.setForeground(new Color(0x93A5D6)); // Soft periwinkle-grey text.
        names.add(name); // Adds main title.
        names.add(sub); // Adds subtitle.
        brand.add(names); // Attaches the text stack to the brand row.

        return brand; // Returns the finished brand header.
    }

    private void addNavButton(String key, String text, Consumer<String> onNavigate) { // Creates, wires, and registers a tab button.
        JButton button = Theme.sidebarButton(text); // Builds a full-width sidebar button.
        button.addActionListener(e -> onNavigate.accept(key)); // Notifies `ClientFrame` when clicked.
        navButtons.put(key, button); // Saves reference for active-tab highlighting.
        add(button); // Adds the button to the sidebar.
    }

    private JPanel buildStatusPanel() { // Builds the bottom row showing the colored dot and connection text.
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); // Left-aligned row with 6px gap.
        status.setOpaque(false); // Transparent over the navy background.
        status.setAlignmentX(Component.LEFT_ALIGNMENT); // Aligns with the left edge.
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28)); // Keeps the footer compact.

        statusDot.setForeground(Theme.WARNING); // Initial warning color for the dot.
        statusText.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt status font.
        statusText.setForeground(new Color(0xC7D2FE)); // Light indigo text for readability.

        status.add(statusDot); // Adds the dot.
        status.add(statusText); // Adds the status text.
        return status; // Returns the status row.
    }

    private void setStatus(String text, Color color) { // Updates both the dot color and status text together.
        statusDot.setForeground(color); // Changes dot color (warning, online, or error).
        statusText.setText(text); // Updates the status message.
    }

    /** Updates the connection indicator. */
    public void setConnected(boolean connected) { // Switches the footer between online and disconnected states.
        if (connected) { // Active TCP session with the Server...
            setStatus("Connected to Server", Theme.ONLINE); // ...green dot and connected label.
        } else { // Lost or not-yet-established connection...
            setStatus("Disconnected from Server", Theme.ERROR); // ...red dot and disconnected label.
        }
    }

    /** Highlights the navigation entry for the visible page. */
    public void setSelected(String key) { // Visually marks the active page button and resets the others.
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) { // Loops through all nav tabs.
            boolean selected = entry.getKey().equals(key); // True for the currently open page.
            entry.getValue().setBackground(selected ? SELECTED_BACKGROUND : Theme.NAVY); // Highlights active tab.
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(0xC7D2FE)); // Brightens active label.
        }
    }
}