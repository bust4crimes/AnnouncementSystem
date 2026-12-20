/*
- AdminFrame.java
- Main window of the Admin application. Uses a CardLayout to switch between
- the login screen and the dashboard, and another CardLayout for the pages
- (Post Announcement, History, Settings).
 */
package com.announcement.admin.ui; // Puts this file inside the admin UI folder.

import com.announcement.admin.auth.AuthService; // Handles login, logout, and the Server connection.
import com.announcement.admin.auth.LoginPanel; // Admin sign-in screen.
import com.announcement.admin.compose.ComposePanel; // Form for writing and sending announcements.
import com.announcement.admin.compose.PreviewPanel; // Live side-by-side preview of the announcement.
import com.announcement.admin.history.HistoryPanel; // Table for viewing, editing, and deleting past announcements.
import com.announcement.admin.model.AdminSession; // Holds the currently logged-in admin's info.
import com.announcement.admin.settings.AboutDialog; // Popup showing app info and version.
import com.announcement.admin.settings.SettingsPanel; // Screen for changing the Server IP and port.

import javax.swing.Box; // Invisible spacer used for vertical gaps.
import javax.swing.BoxLayout; // Stacks elements vertically or horizontally.
import javax.swing.JButton; // Clickable button.
import javax.swing.JFrame; // Main application window.
import javax.swing.JLabel; // Text label.
import javax.swing.JOptionPane; // Built-in confirmation popup.
import javax.swing.JPanel; // Container for grouping screen elements.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places parts in North, South, East, West, or Center.
import java.awt.CardLayout; // Deck-of-cards layout that swaps one screen/page at a time.
import java.awt.Dimension; // Stores width and height sizes.
import java.awt.FlowLayout; // Lines elements up side by side.
import java.awt.Font; // Stores text font style and size.
import java.awt.GridBagLayout; // Layout that easily centers a panel inside the window.
import java.awt.GridLayout; // Equal-sized grid (used here for the 2-column compose/preview split).

public class AdminFrame extends JFrame { // Main window that coordinates all Admin screens and navigation.

    private final AuthService authService = new AuthService(); // Shared login and Server client manager.

    private final CardLayout rootLayout = new CardLayout(); // Switches the whole window between LOGIN and DASHBOARD.
    private final JPanel rootPanel = new JPanel(rootLayout); // Root container holding those two top-level views.

    private final CardLayout contentLayout = new CardLayout(); // Switches the main area between COMPOSE, HISTORY, and SETTINGS.
    private final JPanel contentPanel = new JPanel(contentLayout); // Container for the dashboard's inner pages.

    private final SidebarPanel sidebarPanel; // Left navigation menu inside the dashboard.

    private LoginPanel loginPanel; // Login card instance.
    private ComposePanel composePanel; // Announcement form instance.
    private PreviewPanel previewPanel; // Live preview card instance.
    private HistoryPanel historyPanel; // History table screen instance.
    private SettingsPanel settingsPanel; // Settings screen instance.

    public AdminFrame() { // Builds and configures the main Admin window.
        super("Announcement System \u2013 Admin Panel"); // Sets window title with an en-dash.
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exits the app when the window's X button is clicked.
        setMinimumSize(new Dimension(1040, 660)); // Prevents shrinking the window too small.
        setSize(1220, 780); // Default starting window size.
        setLocationRelativeTo(null); // Centers the window on the screen.
        getContentPane().setBackground(Theme.BACKGROUND); // Sets the light grey background behind the window.

        sidebarPanel = new SidebarPanel(this::showPage, this::showAbout, this::logout); // Wires sidebar navigation, About, and Logout.
        previewPanel = new PreviewPanel(); // Creates the live preview card.
        composePanel = new ComposePanel(authService); // Creates the compose form.
        composePanel.setPreviewPanel(previewPanel); // Connects typing in the form to the live preview.
        historyPanel = new HistoryPanel(authService); // Creates the announcement history panel.
        composePanel.setOnPosted(historyPanel::refresh); // Refreshes history automatically after a new post succeeds.
        settingsPanel = new SettingsPanel(this); // Creates the settings panel linked to this window.

        rootPanel.setBackground(Theme.BACKGROUND); // Applies the light grey background to the root view.
        rootPanel.add(buildLoginPage(), "LOGIN"); // Registers the centered login screen.
        rootPanel.add(buildDashboardPage(), "DASHBOARD"); // Registers the sidebar + pages dashboard.
        setContentPane(rootPanel); // Makes `rootPanel` the window's main content.
        rootLayout.show(rootPanel, "LOGIN"); // Starts on the login screen.
    }

    private JPanel buildLoginPage() { // Wraps `LoginPanel` on a centered light grey background.
        JPanel page = new JPanel(new GridBagLayout()); // Centers its child in the middle of the window.
        page.setBackground(Theme.BACKGROUND); // Uses the app's light grey background.
        loginPanel = new LoginPanel(authService, this::onLoginSuccess); // Creates the login card and its success callback.
        page.add(loginPanel); // Adds the login card to the centered page.
        return page; // Returns the login page.
    }

    private JPanel buildDashboardPage() { // Builds the logged-in layout: sidebar on the left, pages on the right.
        JPanel page = new JPanel(new BorderLayout()); // Left/center layout container.
        page.setBackground(Theme.BACKGROUND); // Light grey background.
        page.add(sidebarPanel, BorderLayout.WEST); // Pins the sidebar to the left edge.

        contentPanel.setBackground(Theme.BACKGROUND); // Light grey background behind pages.
        contentPanel.add(buildComposePage(), "COMPOSE"); // Registers the Post Announcement page.
        contentPanel.add(historyPanel, "HISTORY"); // Registers the History page.
        contentPanel.add(settingsPanel, "SETTINGS"); // Registers the Settings page.
        page.add(contentPanel, BorderLayout.CENTER); // Places the swappable pages in the main area.
        return page; // Returns the dashboard layout.
    }

    private JPanel buildComposePage() { // Builds the "Post a New Announcement" header + split form/preview view.
        JPanel page = new JPanel(new BorderLayout(0, 16)); // Top header above the 2-column area with a 16px gap.
        page.setBackground(Theme.BACKGROUND); // Light grey background.
        page.setBorder(new EmptyBorder(24, 24, 24, 24)); // Adds 24px breathing room around the page.

        JPanel header = new JPanel(new BorderLayout()); // Title on the left, "View All" button on the right.
        header.setOpaque(false); // Transparent so the grey page background shows.

        JPanel titles = new JPanel(); // Vertical stack for heading and description.
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS)); // Stacks heading over description.
        titles.setOpaque(false); // Transparent background.
        JLabel heading = new JLabel("Post a New Announcement"); // Main page heading.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Large bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        JLabel description = new JLabel("Share important updates with all users on the LAN."); // Short helper subtitle.
        description.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        description.setForeground(Theme.MUTED); // Soft grey text.
        titles.add(heading); // Adds heading.
        titles.add(Box.createVerticalStrut(4)); // Small 4px gap.
        titles.add(description); // Adds description.
        header.add(titles, BorderLayout.WEST); // Places titles on the left.

        JButton viewAll = Theme.secondaryButton("View All"); // Shortcut button to jump straight to History.
        viewAll.addActionListener(e -> showPage("HISTORY")); // Opens the History tab on click.
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); // Right-aligned button wrapper.
        right.setOpaque(false); // Transparent background.
        right.add(viewAll); // Adds "View All".
        header.add(right, BorderLayout.EAST); // Places "View All" on the top right.

        page.add(header, BorderLayout.NORTH); // Puts the header at the top of the page.

        JPanel split = new JPanel(new GridLayout(1, 2, 16, 0)); // Two equal columns side by side with a 16px gap.
        split.setOpaque(false); // Transparent background.
        split.add(composePanel); // Left column: compose form.
        split.add(previewPanel); // Right column: live preview.
        page.add(split, BorderLayout.CENTER); // Places the split view in the center.
        return page; // Returns the completed compose page.
    }

    private void onLoginSuccess() { // Runs right after the Server accepts the admin's login.
        AdminSession session = authService.getSession(); // Gets the active login session.
        sidebarPanel.setUsername(session == null ? "" : session.getUsername()); // Shows the logged-in admin in the sidebar.
        sidebarPanel.setSelected("COMPOSE"); // Highlights the Compose tab.
        showPage("COMPOSE"); // Opens the Compose page first.
        rootLayout.show(rootPanel, "DASHBOARD"); // Switches from the login card to the dashboard.
        historyPanel.refresh(); // Preloads the latest history in the background.
    }

    private void showPage(String key) { // Switches the dashboard's main content to the chosen page.
        contentLayout.show(contentPanel, key); // Displays the matching CardLayout page.
        sidebarPanel.setSelected(key); // Updates which sidebar button looks active.
        if ("HISTORY".equals(key)) { // Whenever History is opened...
            historyPanel.refresh(); // ...fetches fresh records from the Server.
        }
    }

    private void showAbout() { // Opens the modal About dialog.
        new AboutDialog(this).setVisible(true); // Shows the popup centered over this frame.
    }

    private void logout() { // Confirms with the admin, disconnects, and returns to the login screen.
        int choice = JOptionPane.showConfirmDialog( // Asks before logging out.
                this, // Parent window.
                "Are you sure you want to log out?", // Confirmation question.
                "Confirm Logout", // Popup title.
                JOptionPane.YES_NO_OPTION, // Yes/No buttons.
                JOptionPane.QUESTION_MESSAGE); // Question icon.
        if (choice != JOptionPane.YES_OPTION) { // If user clicked No or closed the dialog...
            return; // Stay logged in.
        }
        authService.logout(); // Disconnects from the Server and clears the session.
        sidebarPanel.setUsername(""); // Clears the sidebar username display.
        loginPanel.reset(); // Clears login fields and refreshes the Server label.
        rootLayout.show(rootPanel, "LOGIN"); // Returns to the login screen.
    }

    /**
- Called by SettingsPanel after new connection settings were saved.
- Returns to the login screen so the new address is used.
     */
    public void logoutForSettingsChange() { // Forces re-login without a confirmation popup after saving new Server settings.
        authService.logout(); // Closes the old Server connection and clears the session.
        sidebarPanel.setUsername(""); // Clears the sidebar username.
        loginPanel.reset(); // Refreshes the login screen with the updated host/port.
        rootLayout.show(rootPanel, "LOGIN"); // Switches back to the login view.
    }
}