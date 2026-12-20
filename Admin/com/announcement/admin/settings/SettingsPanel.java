/*
- SettingsPanel.java
- Lets the administrator view, edit and save the Server IP address and port.
- The settings are stored locally in admin-config.properties.
 */
package com.announcement.admin.settings; // Puts this file inside the admin settings folder.

import com.announcement.admin.config.AdminConfig; // Reads, updates, and saves the Server IP and port.
import com.announcement.admin.ui.AdminFrame; // Main Admin window (used when saving from inside the dashboard).
import com.announcement.admin.ui.Theme; // Shared colors, fonts, buttons, and box styles.

import javax.swing.JButton; // Clickable button.
import javax.swing.JLabel; // Plain text label.
import javax.swing.JOptionPane; // Built-in popup message box.
import javax.swing.JPanel; // Container for grouping controls.
import javax.swing.JTextField; // Single-line input box.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import java.awt.BorderLayout; // Places parts in top/center/bottom areas.
import java.awt.FlowLayout; // Lines buttons up side by side.
import java.awt.Font; // Stores text font style and size.
import java.awt.GridBagConstraints; // Rules for placing items in a grid layout.
import java.awt.GridBagLayout; // Flexible vertical/grid layout for the form.
import java.awt.Insets; // Outer spacing around each row.

public class SettingsPanel extends JPanel { // Screen or popup for viewing and saving the Server address.

    private final AdminFrame frame; // Reference to the main window (null when opened from the login screen).

    private final JTextField hostField = new JTextField(AdminConfig.getHost(), 18); // Input box pre-filled with the current Server IP.
    private final JTextField portField = new JTextField(String.valueOf(AdminConfig.getPort()), 8); // Input box pre-filled with the current port.
    private final JLabel statusLabel = Theme.mutedLabel(" "); // Shows validation errors or save confirmation.
    private final Runnable onSavedCallback; // Extra action to run after saving (like logging out or closing a popup).

    public SettingsPanel(AdminFrame frame) { // Constructor used when opened from the main Admin window.
        this(frame, frame == null ? null : frame::logoutForSettingsChange); // Logs out after saving so the new Server is used.
    }

    public SettingsPanel(Runnable onSavedCallback) { // Constructor used from the login popup where there's no active session.
        this(null, onSavedCallback); // Skips logout and just runs the callback.
    }

    private SettingsPanel(AdminFrame frame, Runnable onSavedCallback) { // Shared setup for both constructors.
        this.frame = frame; // Saves the main window reference.
        this.onSavedCallback = onSavedCallback; // Saves the post-save callback.

        setLayout(new BorderLayout()); // Lets the settings column sit cleanly at the top.
        setBackground(Theme.BACKGROUND); // Uses the app's light grey background.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // Adds 24px breathing room around the panel.

        JPanel column = new JPanel(new BorderLayout()); // Vertical wrapper for header and card.
        column.setOpaque(false); // Transparent so the grey background shows.
        column.add(buildHeader(), BorderLayout.NORTH); // Places the title at the top.
        column.add(buildCard(), BorderLayout.CENTER); // Places the white settings card underneath.
        add(column, BorderLayout.NORTH); // Keeps the form anchored near the top instead of stretching tall.
    }

    private JPanel buildHeader() { // Builds the Settings heading and subtitle.
        JPanel header = new JPanel(); // Container for title lines.
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS)); // Stacks heading over subtitle.
        header.setOpaque(false); // Transparent background.
        header.setBorder(new EmptyBorder(0, 0, 16, 0)); // Adds 16px space below the header.

        JLabel heading = new JLabel("Settings"); // Main screen title.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Big bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        JLabel subtitle = new JLabel("Configure which Server the Admin application connects to."); // Short description.
        subtitle.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        subtitle.setForeground(Theme.MUTED); // Softer grey text.
        header.add(heading); // Adds the heading.
        header.add(subtitle); // Adds the subtitle.
        return header; // Returns the header.
    }

    private JPanel buildCard() { // Builds the white card holding the IP, port, and action buttons.
        JPanel card = Theme.cardPanel(); // Starts with a styled white card.
        card.setLayout(new GridBagLayout()); // Lines up labels, boxes, and buttons cleanly.

        GridBagConstraints gbc = new GridBagConstraints(); // Reusable positioning rules.
        gbc.gridx = 0; // Single column.
        gbc.gridy = 0; // Start at row 0.
        gbc.weightx = 1; // Stretch across the card width.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Stretch inputs horizontally.
        gbc.anchor = GridBagConstraints.WEST; // Align items to the left.
        gbc.insets = new Insets(0, 0, 6, 0); // Small gap under label.

        card.add(fieldLabel("Server IP address"), gbc); // Adds the IP label.
        gbc.gridy++; // Next row.
        gbc.insets = new Insets(0, 0, 6, 0); // Gap below IP box.
        Theme.styleField(hostField); // Applies shared font, padding, and border.
        card.add(hostField, gbc); // Adds the IP input box.

        gbc.gridy++; // Next row.
        gbc.insets = new Insets(0, 0, 14, 0); // Gap below helper hint.
        card.add(Theme.mutedLabel( // Adds a short tip explaining what IP to enter.
                "Use 127.0.0.1 for same-computer testing, or the Server PC's LAN IPv4 address."), gbc); // Helpful local/LAN guidance.

        gbc.gridy++; // Next row.
        gbc.insets = new Insets(0, 0, 6, 0); // Gap under port label.
        card.add(fieldLabel("Server port"), gbc); // Adds the port label.

        gbc.gridy++; // Next row.
        gbc.insets = new Insets(0, 0, 18, 0); // Gap below port box.
        Theme.styleField(portField); // Applies shared font, padding, and border.
        card.add(portField, gbc); // Adds the port input box.

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); // Row for Save and Reset buttons.
        actions.setOpaque(false); // Transparent background.

        JButton saveButton = Theme.primaryButton("Save Settings"); // Main blue Save button.
        saveButton.addActionListener(e -> save()); // Validates and saves when clicked.
        actions.add(saveButton); // Adds Save button.

        JButton resetButton = new JButton("Reset to Default"); // Button to restore 127.0.0.1 and 8080.
        resetButton.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt text.
        resetButton.setFocusPainted(false); // Hides dotted click outline.
        resetButton.addActionListener(e -> resetToDefault()); // Fills in default values when clicked.
        actions.add(resetButton); // Adds Reset button.

        gbc.gridy++; // Next row.
        gbc.insets = new Insets(0, 0, 10, 0); // Gap under button row.
        card.add(actions, gbc); // Adds the buttons.

        statusLabel.setFont(Theme.font(Font.PLAIN, 12)); // Small status/error font.
        gbc.gridy++; // Last row.
        gbc.insets = new Insets(0, 0, 0, 0); // No extra space below status.
        card.add(statusLabel, gbc); // Adds the status label.

        return card; // Returns the finished settings card.
    }

    private JLabel fieldLabel(String text) { // Helper for bold form field labels.
        JLabel label = new JLabel(text); // Creates the label text.
        label.setFont(Theme.font(Font.BOLD, 13)); // Bold 13pt app font.
        label.setForeground(Theme.TEXT); // Dark text color.
        return label; // Returns the styled label.
    }

    private void resetToDefault() { // Copies the default IP and port back into the boxes (doesn't save yet).
        hostField.setText(AdminConfig.DEFAULT_HOST); // Sets default IP (`127.0.0.1`).
        portField.setText(String.valueOf(AdminConfig.DEFAULT_PORT)); // Sets default port (`8080`).
        statusLabel.setForeground(Theme.MUTED); // Soft grey feedback color.
        statusLabel.setText("Defaults loaded. Click Save Settings to apply."); // Reminds user to click Save.
    }

    private void save() { // Checks the IP and port, writes them to disk, and applies the change.
        String host = hostField.getText().trim(); // Reads IP and trims extra spaces.
        String portText = portField.getText().trim(); // Reads port text and trims spaces.

        if (host.isEmpty()) { // Blocks saving a blank IP.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Server IP address must not be empty."); // Explains what's missing.
            return; // Stop saving.
        }

        int port; // Parsed port number.
        try { // Tries to convert the port text into a whole number.
            port = Integer.parseInt(portText); // Parses port string.
        } catch (NumberFormatException e) { // Runs if the user typed letters or symbols.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Port must be a whole number."); // Explains the invalid port.
            return; // Stop saving.
        }
        if (port < 1 || port > 65535) { // Checks that the port is inside the valid TCP range.
            statusLabel.setForeground(Theme.ERROR); // Red error text.
            statusLabel.setText("Port must be between 1 and 65535."); // Explains the valid range.
            return; // Stop saving.
        }

        AdminConfig.setHost(host); // Updates the IP in memory.
        AdminConfig.setPort(port); // Updates the port in memory.
        AdminConfig.save(); // Writes the settings to `SaveSettings/admin-config.properties`.

        statusLabel.setForeground(Theme.MUTED); // Soft grey confirmation color.
        statusLabel.setText("Settings saved to admin-config.properties."); // Confirms saving.

        if (frame != null) { // If saved while already logged into the dashboard...
            // The current connection still points at the old server, so return to
            // the login screen where the new address is used.
            JOptionPane.showMessageDialog(this, // Tells the admin they'll need to log in again.
                    "Settings saved. Please log in again using the new Server address.", // Message text.
                    "Settings Saved", JOptionPane.INFORMATION_MESSAGE); // Title and info icon.
        }

        if (onSavedCallback != null) { // Runs any follow-up action (logout or close dialog).
            onSavedCallback.run(); // Executes callback.
        }
    }
}