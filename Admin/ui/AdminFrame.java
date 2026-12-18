/*
 * AdminFrame.java
 * Main window of the Admin application. Uses a CardLayout to switch between
 * the login screen and the dashboard, and another CardLayout for the pages
 * (Post Announcement, History, Settings).
 */
package com.announcement.admin.ui;

import com.announcement.admin.auth.AuthService;
import com.announcement.admin.auth.LoginPanel;
import com.announcement.admin.compose.ComposePanel;
import com.announcement.admin.compose.PreviewPanel;
import com.announcement.admin.history.HistoryPanel;
import com.announcement.admin.model.AdminSession;
import com.announcement.admin.settings.AboutDialog;
import com.announcement.admin.settings.SettingsPanel;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

public class AdminFrame extends JFrame {

    private final AuthService authService = new AuthService();

    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout);

    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);

    private final SidebarPanel sidebarPanel;

    private LoginPanel loginPanel;
    private ComposePanel composePanel;
    private PreviewPanel previewPanel;
    private HistoryPanel historyPanel;
    private SettingsPanel settingsPanel;

    public AdminFrame() {
        super("Announcement System \u2013 Admin Panel");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 660));
        setSize(1220, 780);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BACKGROUND);

        sidebarPanel = new SidebarPanel(this::showPage, this::showAbout, this::logout);
        previewPanel = new PreviewPanel();
        composePanel = new ComposePanel(authService);
        composePanel.setPreviewPanel(previewPanel);
        historyPanel = new HistoryPanel(authService);
        composePanel.setOnPosted(historyPanel::refresh);
        settingsPanel = new SettingsPanel(this);

        rootPanel.setBackground(Theme.BACKGROUND);
        rootPanel.add(buildLoginPage(), "LOGIN");
        rootPanel.add(buildDashboardPage(), "DASHBOARD");
        setContentPane(rootPanel);
        rootLayout.show(rootPanel, "LOGIN");
    }

    private JPanel buildLoginPage() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Theme.BACKGROUND);
        loginPanel = new LoginPanel(authService, this::onLoginSuccess);
        page.add(loginPanel);
        return page;
    }

    private JPanel buildDashboardPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BACKGROUND);
        page.add(sidebarPanel, BorderLayout.WEST);

        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.add(buildComposePage(), "COMPOSE");
        contentPanel.add(historyPanel, "HISTORY");
        contentPanel.add(settingsPanel, "SETTINGS");
        page.add(contentPanel, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildComposePage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Post a New Announcement");
        heading.setFont(Theme.font(Font.BOLD, 24));
        heading.setForeground(Theme.TEXT);
        JLabel description = new JLabel("Share important updates with all users on the LAN.");
        description.setFont(Theme.font(Font.PLAIN, 13));
        description.setForeground(Theme.MUTED);
        titles.add(heading);
        titles.add(Box.createVerticalStrut(4));
        titles.add(description);
        header.add(titles, BorderLayout.WEST);

        JButton viewAll = Theme.secondaryButton("View All");
        viewAll.addActionListener(e -> showPage("HISTORY"));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(viewAll);
        header.add(right, BorderLayout.EAST);

        page.add(header, BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(1, 2, 16, 0));
        split.setOpaque(false);
        split.add(composePanel);
        split.add(previewPanel);
        page.add(split, BorderLayout.CENTER);
        return page;
    }

    private void onLoginSuccess() {
        AdminSession session = authService.getSession();
        sidebarPanel.setUsername(session == null ? "" : session.getUsername());
        sidebarPanel.setSelected("COMPOSE");
        showPage("COMPOSE");
        rootLayout.show(rootPanel, "DASHBOARD");
        historyPanel.refresh();
    }

    private void showPage(String key) {
        contentLayout.show(contentPanel, key);
        sidebarPanel.setSelected(key);
        if ("HISTORY".equals(key)) {
            historyPanel.refresh();
        }
    }

    private void showAbout() {
        new AboutDialog(this).setVisible(true);
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to log out?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        authService.logout();
        sidebarPanel.setUsername("");
        loginPanel.reset();
        rootLayout.show(rootPanel, "LOGIN");
    }

    /**
     * Called by SettingsPanel after new connection settings were saved.
     * Returns to the login screen so the new address is used.
     */
    public void logoutForSettingsChange() {
        authService.logout();
        sidebarPanel.setUsername("");
        loginPanel.reset();
        rootLayout.show(rootPanel, "LOGIN");
    }
}
