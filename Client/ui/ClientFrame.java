/*
 * ClientFrame.java
 * Main window of the read-only Client application. Uses a CardLayout for the
 * pages (Home, History, About) and forwards socket-listener events to the
 * Swing Event Dispatch Thread.
 */
package com.announcement.client.ui;

import com.announcement.client.about.AboutPanel;
import com.announcement.client.history.DetailDialog;
import com.announcement.client.history.HistoryPanel;
import com.announcement.client.home.HomePanel;
import com.announcement.client.model.Announcement;
import com.announcement.client.network.ClientSocketListener;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

public class ClientFrame extends JFrame implements ClientSocketListener.Listener {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private final SidebarPanel sidebarPanel;
    private final HomePanel homePanel;
    private final HistoryPanel historyPanel;
    private final AboutPanel aboutPanel;
    private final ClientSocketListener socketListener;

    public ClientFrame() {
        super("LAN Announcement System \u2013 Client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 660));
        setSize(1220, 780);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BACKGROUND);

        socketListener = new ClientSocketListener(this);

        sidebarPanel = new SidebarPanel(this::showPage);
        homePanel = new HomePanel(
                this::openDetails,
                () -> showPage("HISTORY"),
                socketListener::requestRefresh);
        historyPanel = new HistoryPanel(this::openDetails);
        aboutPanel = new AboutPanel();

        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.add(homePanel, "HOME");
        contentPanel.add(historyPanel, "HISTORY");
        contentPanel.add(aboutPanel, "ABOUT");

        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        showPage("HOME");

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                socketListener.stop();
                dispose();
                System.exit(0);
            }
        });

        // Start connecting only after the window is built.
        socketListener.start();
    }

    private void showPage(String key) {
        cardLayout.show(contentPanel, key);
        sidebarPanel.setSelected(key);
    }

    private void openDetails(Announcement announcement) {
        new DetailDialog(this, announcement).setVisible(true);
    }

    // ----- ClientSocketListener callbacks (called from background thread) --

    @Override
    public void onConnectionChanged(boolean connected) {
        SwingUtilities.invokeLater(() -> sidebarPanel.setConnected(connected));
    }

    @Override
    public void onAnnouncementsChanged(List<Announcement> announcements) {
        SwingUtilities.invokeLater(() -> {
            homePanel.setAnnouncements(announcements);
            historyPanel.setAnnouncements(announcements);
        });
    }
}
