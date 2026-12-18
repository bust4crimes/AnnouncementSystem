/*
 * SettingsPanel.java
 * Lets the administrator view, edit and save the Server IP address and port.
 * The settings are stored locally in admin-config.properties.
 */
package com.announcement.admin.settings;

import com.announcement.admin.config.AdminConfig;
import com.announcement.admin.ui.AdminFrame;
import com.announcement.admin.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class SettingsPanel extends JPanel {

    private final AdminFrame frame;

    private final JTextField hostField = new JTextField(AdminConfig.getHost(), 18);
    private final JTextField portField = new JTextField(String.valueOf(AdminConfig.getPort()), 8);
    private final JLabel statusLabel = Theme.mutedLabel(" ");

    public SettingsPanel(AdminFrame frame) {
        this.frame = frame;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);
        column.add(buildHeader(), BorderLayout.NORTH);
        column.add(buildCard(), BorderLayout.CENTER);
        add(column, BorderLayout.NORTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JLabel heading = new JLabel("Settings");
        heading.setFont(Theme.font(Font.BOLD, 24));
        heading.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("Configure which Server the Admin application connects to.");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.MUTED);
        header.add(heading);
        header.add(subtitle);
        return header;
    }

    private JPanel buildCard() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 6, 0);

        card.add(fieldLabel("Server IP address"), gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        Theme.styleField(hostField);
        card.add(hostField, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(Theme.mutedLabel(
                "Use 127.0.0.1 for same-computer testing, or the Server PC's LAN IPv4 address."), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(fieldLabel("Server port"), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 18, 0);
        Theme.styleField(portField);
        card.add(portField, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        JButton saveButton = Theme.primaryButton("Save Settings");
        saveButton.addActionListener(e -> save());
        actions.add(saveButton);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(actions, gbc);

        statusLabel.setFont(Theme.font(Font.PLAIN, 12));
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, gbc);

        return card;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private void save() {
        String host = hostField.getText().trim();
        String portText = portField.getText().trim();

        if (host.isEmpty()) {
            statusLabel.setForeground(Theme.ERROR);
            statusLabel.setText("Server IP address must not be empty.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            statusLabel.setForeground(Theme.ERROR);
            statusLabel.setText("Port must be a whole number.");
            return;
        }
        if (port < 1 || port > 65535) {
            statusLabel.setForeground(Theme.ERROR);
            statusLabel.setText("Port must be between 1 and 65535.");
            return;
        }

        AdminConfig.setHost(host);
        AdminConfig.setPort(port);
        AdminConfig.save();

        statusLabel.setForeground(Theme.MUTED);
        statusLabel.setText("Settings saved to admin-config.properties.");

        // The current connection still points at the old server, so return to
        // the login screen where the new address is used.
        JOptionPane.showMessageDialog(this,
                "Settings saved. Please log in again using the new Server address.",
                "Settings Saved", JOptionPane.INFORMATION_MESSAGE);
        frame.logoutForSettingsChange();
    }
}
