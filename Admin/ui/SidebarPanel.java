/*
 * SidebarPanel.java
 * Dark navigation sidebar for the Admin dashboard.
 */
package com.announcement.admin.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class SidebarPanel extends JPanel {

    private static final Color SELECTED_BACKGROUND = new Color(0x24457F);

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel userLabel = new JLabel(" ");

    public SidebarPanel(Consumer<String> onNavigate, Runnable onAbout, Runnable onLogout) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.NAVY);
        setPreferredSize(new Dimension(240, 0));
        setBorder(new EmptyBorder(24, 18, 20, 18));

        add(buildBrand());
        add(Box.createVerticalStrut(28));

        addNavButton("COMPOSE", "Post Announcement", onNavigate);
        add(Box.createVerticalStrut(6));
        addNavButton("HISTORY", "History", onNavigate);
        add(Box.createVerticalStrut(6));
        addNavButton("SETTINGS", "Settings", onNavigate);
        add(Box.createVerticalStrut(6));

        JButton aboutButton = Theme.sidebarButton("About");
        aboutButton.addActionListener(e -> onAbout.run());
        add(aboutButton);

        add(Box.createVerticalGlue());

        userLabel.setFont(Theme.font(Font.PLAIN, 12));
        userLabel.setForeground(new Color(0xC7D2FE));
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(userLabel);
        add(Box.createVerticalStrut(10));

        JButton logoutButton = Theme.sidebarButton("Logout");
        logoutButton.setForeground(new Color(0xFCA5A5));
        logoutButton.addActionListener(e -> onLogout.run());
        add(logoutButton);
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel icon = new JLabel(Theme.logoIcon(40));
        brand.add(icon);
        brand.add(Box.createHorizontalStrut(10));

        JPanel names = new JPanel();
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.setOpaque(false);
        JLabel name = new JLabel("Announcement");
        name.setFont(Theme.font(Font.BOLD, 15));
        name.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Admin Panel");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(new Color(0x93A5D6));
        names.add(name);
        names.add(sub);
        brand.add(names);

        return brand;
    }

    private void addNavButton(String key, String text, Consumer<String> onNavigate) {
        JButton button = Theme.sidebarButton(text);
        button.addActionListener(e -> onNavigate.accept(key));
        navButtons.put(key, button);
        add(button);
    }

    /** Highlights the navigation entry for the visible page. */
    public void setSelected(String key) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean selected = entry.getKey().equals(key);
            entry.getValue().setBackground(selected ? SELECTED_BACKGROUND : Theme.NAVY);
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(0xC7D2FE));
        }
    }

    public void setUsername(String username) {
        userLabel.setText(username == null || username.isEmpty()
                ? " " : "Logged in as: " + username);
    }
}
