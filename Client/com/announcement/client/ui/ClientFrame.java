/*
- ClientFrame.java
- Main window of the read-only Client application. Uses a CardLayout for the
- pages (Home, History, About) and forwards socket-listener events to the
- Swing Event Dispatch Thread.
 */
package com.announcement.client.ui; // Puts this file inside the client UI folder.

import com.announcement.client.about.AboutPanel; // Info screen describing the Client app.
import com.announcement.client.history.DetailDialog; // Popup dialog showing one announcement in full.
import com.announcement.client.history.HistoryPanel; // Searchable read-only history table screen.
import com.announcement.client.home.HomePanel; // Main dashboard with banner, latest card, and recent list.
import com.announcement.client.model.Announcement; // Data model representing an announcement post.
import com.announcement.client.network.ClientSocketListener; // Background TCP client that syncs with the Server.
import com.announcement.client.settings.SettingsPanel; // Form for viewing and saving Server IP and port.

import javax.swing.JDialog; // Popup window container (used for the modal Settings dialog).
import javax.swing.JFrame; // Main desktop application window.
import javax.swing.JPanel; // Container for grouping UI components.
import javax.swing.SwingUtilities; // Safely hops background network updates onto the UI thread.
import java.awt.BorderLayout; // Places sidebar on the left and pages in the center.
import java.awt.CardLayout; // Deck-of-cards layout that swaps between pages.
import java.awt.Dialog; // Modality options for popups.
import java.awt.Dimension; // Width and height size limits.
import java.awt.event.WindowAdapter; // Convenience listener for window close events.
import java.awt.event.WindowEvent; // Details about window state changes.
import java.util.List; // Ordered collection type.

public class ClientFrame extends JFrame implements ClientSocketListener.Listener { // Main Client window that wires pages, dialogs, and live Server updates.

    private final CardLayout cardLayout = new CardLayout(); // Switches the main area between HOME, HISTORY, and ABOUT.
    private final JPanel contentPanel = new JPanel(cardLayout); // Container holding the swappable Client pages.

    private final SidebarPanel sidebarPanel; // Left navigation bar with connection status indicator.
    private final HomePanel homePanel; // Home dashboard page.
    private final HistoryPanel historyPanel; // History table page.
    private final AboutPanel aboutPanel; // About page.
    private final ClientSocketListener socketListener; // Background socket worker managing the Server connection.

    public ClientFrame() { // Builds the Client window, wires callbacks, and starts networking.
        super("LAN Announcement System \u2013 Client"); // Sets window title with an en-dash.
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Marks the frame to close on exit (cleanup handled in listener below).
        setMinimumSize(new Dimension(1040, 660)); // Prevents shrinking the window too small.
        setSize(1220, 780); // Default starting window size.
        setLocationRelativeTo(null); // Centers the window on screen.
        getContentPane().setBackground(Theme.BACKGROUND); // Light grey background matching the Client theme.

        socketListener = new ClientSocketListener(this); // Creates the background listener and registers this frame for callbacks.

        sidebarPanel = new SidebarPanel(this::showPage, this::openSettingsDialog); // Connects sidebar navigation and Settings popup.
        homePanel = new HomePanel( // Creates the Home dashboard and wires its actions.
                this::openDetails, // Opens a clicked announcement in `DetailDialog`.
                () -> showPage("HISTORY"), // Jumps to the History tab when "View All" is clicked.
                socketListener::requestRefresh); // Sends a manual `LIST` refresh to the Server.
        historyPanel = new HistoryPanel(this::openDetails); // Creates the History page with detail popup support.
        aboutPanel = new AboutPanel(); // Creates the About page.

        contentPanel.setBackground(Theme.BACKGROUND); // Uses the light grey background behind pages.
        contentPanel.add(homePanel, "HOME"); // Registers the Home page.
        contentPanel.add(historyPanel, "HISTORY"); // Registers the History page.
        contentPanel.add(aboutPanel, "ABOUT"); // Registers the About page.

        add(sidebarPanel, BorderLayout.WEST); // Pins the sidebar along the left edge.
        add(contentPanel, BorderLayout.CENTER); // Places the swappable pages in the main area.

        showPage("HOME"); // Opens the Home screen first.

        addWindowListener(new WindowAdapter() { // Cleans up network resources when the user closes the window.
            @Override
            public void windowClosing(WindowEvent e) { // Runs right as the window is closing.
                socketListener.stop(); // Stops the reconnect loop and closes the TCP socket.
                dispose(); // Releases window resources.
                System.exit(0); // Exits the JVM cleanly.
            }
        });

        // Start connecting only after the window is built.
        socketListener.start(); // Launches the background thread so initial callbacks hit a ready UI.
    }

    private void showPage(String key) { // Switches the visible page and highlights its sidebar button.
        cardLayout.show(contentPanel, key); // Displays the matching card.
        sidebarPanel.setSelected(key); // Updates the active sidebar state.
    }

    private void openDetails(Announcement announcement) { // Opens a modal read-only popup for one announcement.
        new DetailDialog(this, announcement).setVisible(true); // Centers the dialog over `ClientFrame`.
    }

    private void openSettingsDialog() { // Opens a modal popup for changing the Server IP and port.
        JDialog dialog = new JDialog(this, "Connection Settings", Dialog.ModalityType.APPLICATION_MODAL); // Blocks app until closed.
        dialog.setLayout(new BorderLayout()); // Lets `SettingsPanel` fill the popup.

        SettingsPanel panel = new SettingsPanel(() -> { // Runs after the user saves valid settings.
            socketListener.reconnect(); // Drops the old connection and reconnects using the new config.
            dialog.dispose(); // Closes the Settings popup automatically.
        });

        dialog.add(panel, BorderLayout.CENTER); // Adds the settings form to the dialog.
        dialog.setSize(560, 420); // Comfortable popup size.
        dialog.setLocationRelativeTo(this); // Centers over the main Client window.
        dialog.setVisible(true); // Displays the popup.
    }

    // ----- ClientSocketListener callbacks (called from background thread) --

    @Override
    public void onConnectionChanged(boolean connected) { // Receives online/offline status from the socket thread.
        SwingUtilities.invokeLater(() -> sidebarPanel.setConnected(connected)); // Safely updates the sidebar badge on the UI thread.
    }

    @Override
    public void onAnnouncementsChanged(List<Announcement> announcements) { // Receives fresh/broadcasted posts from the socket thread.
        SwingUtilities.invokeLater(() -> { // Hops onto Swing's Event Dispatch Thread before touching components.
            homePanel.setAnnouncements(announcements); // Updates Latest card, Recent list, and clock.
            historyPanel.setAnnouncements(announcements); // Refreshes the searchable History table.
        });
    }
}