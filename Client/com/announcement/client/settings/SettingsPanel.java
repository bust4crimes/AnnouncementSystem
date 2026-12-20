/*
- SettingsPanel.java
- Lets the Client user view, edit and save the Server IP address and port.
- The settings are stored locally in SaveSettings/client-config.properties.
 */
package com.announcement.client.settings; // Puts this file inside the client settings folder.

import com.announcement.client.config.ClientConfig; // Reads, updates, and saves the Client's Server IP and port.
import com.announcement.client.ui.Theme; // Shared colors, fonts, borders, and button styles.

import javax.swing.BoxLayout; // Stacks the heading and subtitle vertically.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping form controls.
import javax.swing.JTextField; // Single-line input box.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places parts in North, Center, or South spots.
import java.awt.FlowLayout; // Lines buttons up side by side.
import java.awt.Font; // Stores text font style and size.
import java.awt.GridBagConstraints; // Rules for positioning rows inside the form grid.
import java.awt.GridBagLayout; // Flexible layout for labels, inputs, and buttons.
import java.awt.Insets; // Outer spacing around each form row.

public class SettingsPanel extends JPanel { // Screen where the Client user views and saves the Server IP and port.

    private final JTextField hostField = new JTextField(ClientConfig.getHost(), 18); // Input pre-filled with the saved Server IP.
    private final JTextField portField = new JTextField(String.valueOf(ClientConfig.getPort()), 8); // Input pre-filled with the saved port.
    private final JLabel statusLabel = Theme.mutedLabel(" "); // Displays validation errors or save confirmation.
    private final Runnable onSavedCallback; // Optional callback run after saving (such as reconnecting the socket).

    public SettingsPanel() { // Convenience constructor when no post-save action is needed.
        this(null); // Delegates to the main constructor with no callback.
    }

    public SettingsPanel(Runnable onSavedCallback) { // Builds the Connection Settings screen and stores the callback.
        this.onSavedCallback = onSavedCallback; // Saves the callback to run after saving.

        setLayout(new BorderLayout()); // Anchors the settings column cleanly at the top.
        setBackground(Theme.BACKGROUND); // Light grey background matching the Client UI.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // 24px padding around the edges.

        JPanel column = new JPanel(new BorderLayout()); // Vertical wrapper for header and card.
        column.setOpaque(false); // Transparent so the grey background shows.
        column.add(buildHeader(), BorderLayout.NORTH); // Places the title and subtitle at the top.
        column.add(buildCard(), BorderLayout.CENTER); // Places the white settings card underneath.
        add(column, BorderLayout.NORTH); // Keeps the form compact near the top instead of stretching tall.
    }

    private JPanel buildHeader() { // Builds the "Connection Settings" heading and subtitle.
        JPanel header = new JPanel(); // Container for title lines.
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS)); // Stacks heading over subtitle.
        header.setOpaque(false); // Transparent background.
        header.setBorder(new EmptyBorder(0, 0, 16, 0)); // 16px gap below the header.

        JLabel heading = new JLabel("Connection Settings"); // Screen title.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Large bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        JLabel subtitle = new JLabel("Configure which Server the Client application connects to."); // Short description.
        subtitle.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        subtitle.setForeground(Theme.MUTED); // Softer grey text.
        header.add(heading); // Adds the heading.
        header.add(subtitle); // Adds the subtitle.
        return header; // Returns the completed header.
    }

    private JPanel buildCard() { // Builds the white card holding the IP input, port input, and buttons.
        JPanel card = Theme.cardPanel(); // Starts with a styled white card and visible border.
        card.setLayout(new GridBagLayout()); // Lines up form rows cleanly.

        GridBagConstraints gbc = new GridBagConstraints(); // Reusable row positioning rules.
        gbc.gridx = 0; // Single column.
        gbc.gridy = 0; // Start at row 0.
        gbc.weightx = 1; // Stretch across the card width.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Stretch inputs horizontally.
        gbc.anchor = GridBagConstraints.WEST; // Left-align form elements.
        gbc.insets = new Insets(0, 0, 6, 0); // Small gap below label.

        card.add(fieldLabel("Server IP address"), gbc); // Adds the IP label.
        gbc.gridy++; // Move to next row.
        Theme.styleField(hostField); // Applies shared border, padding, and font.
        card.add(hostField, gbc); // Adds the IP input box.

        gbc.gridy++; // Move to next row.
        gbc.insets = new Insets(0, 0, 14, 0); // Larger gap below helper hint.
        card.add(Theme.mutedLabel( // Explains what IP address to enter.
                "Use 127.0.0.1 for same-computer testing, or the Server PC's LAN IPv4 address."), gbc); // Local vs. LAN tip.

        gbc.gridy++; // Move to next row.
        gbc.insets = new Insets(0, 0, 6, 0); // Small gap below port label.
        card.add(fieldLabel("Server port"), gbc); // Adds the port label.

        gbc.gridy++; // Move to next row.
        gbc.insets = new Insets(0, 0, 18, 0); // Gap below port box before buttons.
        Theme.styleField(portField); // Applies shared border, padding, and font.
        card.add(portField, gbc); // Adds the port input box.

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); // Row for Save and Reset buttons.
        actions.setOpaque(false); // Transparent background.

        JButton saveButton = Theme.primaryButton("Save Settings"); // Main blue Save button.
        saveButton.addActionListener(e -> save()); // Validates and writes settings when clicked.
        actions.add(saveButton); // Adds Save button.

        JButton resetButton = new JButton("Reset to Default"); // Button to restore 127.0.0.1 and 8000 in the boxes.
        resetButton.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        resetButton.setFocusPainted(false); // Hides dotted focus outline.
        resetButton.addActionListener(e -> resetToDefault()); // Loads defaults when clicked.
        actions.add(resetButton); // Adds Reset button.

        gbc.gridy++; // Move to next row.
        gbc.insets = new Insets(0, 0, 10, 0); // Gap below button row.
        card.add(actions, gbc); // Adds the action buttons.

        statusLabel.setFont(Theme.font(Font.PLAIN, 12)); // Small status/error font.
        gbc.gridy++; // Last row.
        gbc.insets = new Insets(0, 0, 0, 0); // No extra space below status.
        card.add(statusLabel, gbc); // Adds the status label.

        return card; // Returns the finished settings card.
    }

    private JLabel fieldLabel(String text) { // Helper for bold form field labels.
        JLabel label = new JLabel(text); // Creates the label.
        label.setFont(Theme.font(Font.BOLD, 13)); // Bold 13pt app font.
        label.setForeground(Theme.TEXT); // Dark text color.
        return label; // Returns the styled label.
    }

    /** Fills the fields with the defaults. Nothing is saved until Save Settings is clicked. */
    private void resetToDefault() { // Copies default host and port into the inputs without saving to disk yet.
        hostField.setText(ClientConfig.DEFAULT_HOST); // Sets default IP (`127.0.0.1`).
        portField.setText(String.valueOf(ClientConfig.DEFAULT_PORT)); // Sets default port (`8000`).
        statusLabel.setForeground(Theme.MUTED); // Soft grey feedback color.
        statusLabel.setText("Defaults loaded. Click Save Settings to apply."); // Reminds the user to save.
    }

    private void save() { // Checks the entered IP and port, writes them to disk, and triggers the callback.
        String host = hostField.getText().trim(); // Reads IP and trims extra spaces.
        String portText = portField.getText().trim(); // Reads port text and trims spaces.

        if (host.isEmpty()) { // Blocks saving a blank IP address.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Server IP address must not be empty."); // Explains the error.
            return; // Stop saving.
        }

        int port; // Parsed port number.
        try { // Tries to turn the port text into a whole number.
            port = Integer.parseInt(portText); // Parses port integer.
        } catch (NumberFormatException e) { // Runs if non-numeric text was typed.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Port must be a whole number."); // Explains the invalid port.
            return; // Stop saving.
        }
        if (port < 1 || port > 65535) { // Checks that the port falls in the valid TCP range.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Port must be between 1 and 65535."); // Explains the valid range.
            return; // Stop saving.
        }

        ClientConfig.setHost(host); // Updates the IP in memory.
        ClientConfig.setPort(port); // Updates the port in memory.
        ClientConfig.save(); // Saves to `SaveSettings/client-config.properties`.

        statusLabel.setForeground(Theme.MUTED); // Soft grey confirmation text.
        statusLabel.setText("Settings saved to SaveSettings/client-config.properties."); // Confirms saving.

        if (onSavedCallback != null) { // If the frame gave us a reconnect callback...
            onSavedCallback.run(); // ...reconnect immediately using the new address.
        }
    }
}