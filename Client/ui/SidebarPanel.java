/*
 * SidebarPanel.java
 * Dark navigation sidebar for the Client window, including the live
 * connection status indicator at the bottom.
 */
package com.announcement.client.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class SidebarPanel extends JPanel {

    private static final Color SELECTED_BACKGROUND = new Color(0x24457F);

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel statusDot = new JLabel("\u25CF");
    private final JLabel statusText = new JLabel("Connecting...");

    public SidebarPanel(Consumer<String> onNavigate) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.NAVY);
        setPreferredSize(new Dimension(240, 0));
        setBorder(new EmptyBorder(24, 18, 20, 18));

        add(buildBrand());
        add(Box.createVerticalStrut(28));

        addNavButton("HOME", "Home", onNavigate);
        add(Box.createVerticalStrut(6));
        addNavButton("HISTORY", "History", onNavigate);
        add(Box.createVerticalStrut(6));
        addNavButton("ABOUT", "About", onNavigate);

        add(Box.createVerticalGlue());
        add(buildStatusPanel());

        statusDot.setFont(new Font("Dialog", Font.PLAIN, 14));
        setStatus("Connecting...", Theme.WARNING);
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
        JLabel sub = new JLabel("System");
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

    private JPanel buildStatusPanel() {
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        status.setOpaque(false);
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        statusDot.setForeground(Theme.WARNING);
        statusText.setFont(Theme.font(Font.PLAIN, 12));
        statusText.setForeground(new Color(0xC7D2FE));

        status.add(statusDot);
        status.add(statusText);
        return status;
    }

    private void setStatus(String text, Color color) {
        statusDot.setForeground(color);
        statusText.setText(text);
    }

    /** Updates the connection indicator. */
    public void setConnected(boolean connected) {
        if (connected) {
            setStatus("Connected to Server", Theme.ONLINE);
        } else {
            setStatus("Disconnected from Server", Theme.ERROR);
        }
    }

    /** Highlights the navigation entry for the visible page. */
    public void setSelected(String key) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean selected = entry.getKey().equals(key);
            entry.getValue().setBackground(selected ? SELECTED_BACKGROUND : Theme.NAVY);
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(0xC7D2FE));
        }
    }
}
