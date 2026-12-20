/*
- LoginPanel.java
- Admin login card. Credentials are validated by the Server.
 */
package com.announcement.admin.auth; // Puts this file inside the admin login/auth folder.

import com.announcement.admin.config.AdminConfig; // Lets us read the saved Server IP and port.
import com.announcement.admin.model.AdminSession; // Holds the login info returned after signing in.
import com.announcement.admin.ui.Theme; // Gives us shared colors, fonts, buttons, and field styles.
import com.announcement.admin.settings.SettingsPanel; // The Server settings screen opened from the card.

import java.awt.BorderLayout; // Layout helper for placing items in top/center/bottom spots.
import javax.swing.BorderFactory; // Helper for creating borders around boxes.
import javax.swing.Box; // Invisible spacer used to add gaps between items.
import javax.swing.BoxLayout; // Stacks items in a row or column.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Basic container for grouping widgets.
import javax.swing.JPasswordField; // Text box that hides typed characters as dots.
import javax.swing.JTextField; // Normal single-line text box.
import javax.swing.SwingConstants; // Alignment constants like centered text.
import javax.swing.SwingWorker; // Runs network work in the background so the window stays responsive.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import javax.swing.border.LineBorder; // Draws a thin outline around a box.
import javax.swing.JDialog; // Popup window.
import javax.swing.SwingUtilities; // Helpers for working with the window UI thread.


import java.awt.Dimension; // Stores width and height sizes.
import java.awt.Font; // Stores text font style and size.
import java.awt.GridBagLayout; // Layout that easily centers a card inside a panel.
import java.awt.Dialog; // Controls whether a popup blocks the window behind it.
import java.awt.Window; // Parent window reference for popups.


public class LoginPanel extends JPanel { // The login screen shown before entering the Admin dashboard.

    private final AuthService authService; // Handles talking to the Server to check login details.
    private final Runnable onLoginSuccess; // Action to run after login succeeds (switches to dashboard).

    private final JTextField usernameField = new JTextField(); // Input box for the admin username.
    private final JPasswordField passwordField = new JPasswordField(); // Input box for the admin password.
    private final JButton loginButton = Theme.primaryButton("Login"); // Main blue Login button.
    private final JLabel errorLabel = new JLabel(" "); // Shows login errors or "Connecting..." text.
    private final JLabel serverLabel = Theme.mutedLabel(""); // Shows which Server IP and port will be used.

    public LoginPanel(AuthService authService, Runnable onLoginSuccess) { // Sets up the login screen.
        this.authService = authService; // Saves the auth helper.
        this.onLoginSuccess = onLoginSuccess; // Saves what to do once logged in.

        setLayout(new GridBagLayout()); // Centers the login card in the middle of the screen.
        setOpaque(false); // Lets the grey background behind this panel show through.
        add(buildCard()); // Builds and adds the white login card.

        loginButton.addActionListener(e -> doLogin()); // Starts login when Login is clicked.
        passwordField.addActionListener(e -> doLogin()); // Also starts login when pressing Enter in password.
        updateServerLabel(); // Fills in the current Server address label.
    }

    private JPanel buildCard() { // Creates the white login box and all its controls.
        JPanel card = new JPanel(); // Box that holds the login form.
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS)); // Stacks items vertically from top to bottom.
        card.setBackground(Theme.CARD); // Makes the card white.
        card.setBorder(BorderFactory.createCompoundBorder( // Combines an outer outline with inner padding.
                new LineBorder(Theme.BORDER, 1, true), // Draws a thin rounded border around the card.
                new EmptyBorder(32, 32, 32, 32))); // Adds 32px breathing room inside the card.
        card.setPreferredSize(new Dimension(420, 520)); // Sets the default card size.
        card.setMaximumSize(new Dimension(420, 520)); // Keeps the card from stretching too big.

        

        JLabel title = new JLabel("Announcement System"); // Main heading at the top of the card.
        title.setFont(Theme.font(Font.BOLD, 22)); // Makes the heading bold and 22pt.
        title.setForeground(Theme.TEXT); // Uses the dark text color.
        title.setAlignmentX(CENTER_ALIGNMENT); // Centers the heading horizontally.
        card.add(title); // Adds the heading to the card.

        JLabel subtitle = new JLabel("Admin Panel"); // Smaller subtitle under the main heading.
        subtitle.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt font.
        subtitle.setForeground(Theme.MUTED); // Softer grey text color.
        subtitle.setAlignmentX(CENTER_ALIGNMENT); // Centers the subtitle.
        card.add(subtitle); // Adds the subtitle to the card.
        card.add(Box.createVerticalStrut(28)); // Leaves a 28px gap before the form fields.

        card.add(fieldLabel("Username")); // Adds the Username label.
        card.add(Box.createVerticalStrut(6)); // Small gap above the input box.
        Theme.styleField(usernameField); // Applies the app's border, padding, and font to username.
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38)); // Lets it fill the width, 38px tall.
        card.add(usernameField); // Adds the username input box.
        card.add(Box.createVerticalStrut(14)); // Gap between username and password.

        card.add(fieldLabel("Password")); // Adds the Password label.
        card.add(Box.createVerticalStrut(6)); // Small gap above the password box.
        Theme.styleField(passwordField); // Applies the app's styling to password.
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38)); // Lets it fill the width, 38px tall.
        card.add(passwordField); // Adds the password input box.
        card.add(Box.createVerticalStrut(20)); // Gap before the Login button.

        loginButton.setAlignmentX(CENTER_ALIGNMENT); // Centers the button in the stack.
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); // Makes the button full-width, 42px tall.
        card.add(loginButton); // Adds the Login button.
        card.add(Box.createVerticalStrut(10)); // Small gap under the button.

        errorLabel.setFont(Theme.font(Font.PLAIN, 12)); // Small text for status or error messages.
        errorLabel.setForeground(Theme.ERROR); // Red text for errors.
        errorLabel.setAlignmentX(CENTER_ALIGNMENT); // Centers the label.
        errorLabel.setHorizontalAlignment(SwingConstants.CENTER); // Keeps multi-word text centered.
        card.add(errorLabel); // Adds the error/status label.

        card.add(Box.createVerticalGlue()); // Pushes the Settings button and server label down to the bottom.

        JButton settingsButton = new JButton("Settings"); // Button to change Server IP and port before logging in.
        settingsButton.setFont(Theme.font(Font.PLAIN, 12)); // Compact button text.
        settingsButton.setFocusPainted(false); // Hides the dotted focus outline on click.
        settingsButton.setAlignmentX(CENTER_ALIGNMENT); // Centers the Settings button.
        settingsButton.addActionListener(e -> openServerSettingsDialog()); // Opens the settings popup on click.
        card.add(settingsButton); // Adds the Settings button.

        card.add(Box.createVerticalStrut(6)); // Small gap between Settings and the server address.

        serverLabel.setAlignmentX(CENTER_ALIGNMENT); // Centers the server address text.
        card.add(serverLabel); // Adds the server address label.

        return card; // Returns the finished login card.
    }

    private JPanel fieldLabel(String text) { // Helper that left-aligns a form label inside the vertical card.
    JLabel label = new JLabel(text); // Creates the label text.
    label.setFont(Theme.font(Font.BOLD, 13)); // Bold 13pt label text.
    label.setForeground(Theme.TEXT); // Dark text color.

    JPanel row = new JPanel(new BorderLayout()); // Wrapper row so the label can sit on the left.
    row.setOpaque(false); // Transparent so the card background shows.
    row.add(label, BorderLayout.WEST); // Pins the label to the left edge.
    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, label.getPreferredSize().height)); // Keeps row height snug.
    return row; // Returns the label row.
}
    private void doLogin() { // Validates inputs and sends the login request in the background.
        String username = usernameField.getText().trim(); // Reads username and trims extra spaces.
        String password = new String(passwordField.getPassword()); // Reads password text.

        if (username.isEmpty() || password.isEmpty()) { // Stops early if either box is blank.
            errorLabel.setText("Please enter username and password."); // Tells the user what's missing.
            return; // Cancels the login attempt.
        }

        loginButton.setEnabled(false); // Prevents double-clicking while connecting.
        errorLabel.setText("Connecting..."); // Shows progress feedback.

        SwingWorker<AdminSession, Void> worker = new SwingWorker<>() { // Background task for network login.
            @Override
            protected AdminSession doInBackground() throws Exception { // Runs off the UI thread.
                return authService.login(username, password); // Connects and checks credentials with the Server.
            }

            @Override
            protected void done() { // Runs back on the UI thread when login finishes.
                loginButton.setEnabled(true); // Re-enables the Login button.
                try { // Checks if login succeeded.
                    get(); // Throws if doInBackground failed.
                    errorLabel.setText(" "); // Clears any previous error message.
                    passwordField.setText(""); // Wipes the password box for safety.
                    onLoginSuccess.run(); // Opens the Admin dashboard.
                } catch (Exception ex) { // Handles failed login or network errors.
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex; // Unwraps the real error.
                    String message = cause.getMessage(); // Grabs the error text if available.
                    if (cause instanceof java.net.ConnectException) { // Server isn't reachable.
                        message = "Cannot reach the Server at " + AdminConfig.getHost()
                                + ":" + AdminConfig.getPort() + ". Is it running?"; // Helpful offline hint.
                    } else if (cause instanceof java.net.SocketTimeoutException) { // Server took too long.
                        message = "Connection to the Server timed out."; // Helpful timeout hint.
                    }
                    errorLabel.setText(message == null || message.isEmpty()
                            ? "Login failed." : message); // Shows a fallback message if none exists.
                }
            }
        };
        worker.execute(); // Starts the background login task.
    }

    /** Clears the form and refreshes the server address display. */
    public void reset() { // Resets the login screen (used after logging out).
        usernameField.setText(""); // Clears the username field.
        passwordField.setText(""); // Clears the password field.
        errorLabel.setText(" "); // Clears any error message.
        loginButton.setEnabled(true); // Makes sure Login is clickable again.
        updateServerLabel(); // Refreshes the displayed Server IP and port.
        usernameField.requestFocusInWindow(); // Puts the cursor back in the username box.
    }

    public void updateServerLabel() { // Updates the label with the current saved Server address.
        serverLabel.setText("Server: " + AdminConfig.getHost() + ":" + AdminConfig.getPort()); // Formats host:port.
    }

    
    private void openServerSettingsDialog() { // Opens a popup to edit the Server IP and port.
        Window owner = SwingUtilities.getWindowAncestor(this); // Finds the main window owning this panel.
        JDialog dialog = new JDialog(owner, "Server Settings", Dialog.ModalityType.APPLICATION_MODAL); // Blocks login until closed.
        dialog.setLayout(new BorderLayout()); // Lets the settings panel fill the popup.

        SettingsPanel panel = new SettingsPanel(() -> { // Creates the settings form with a save callback.
            updateServerLabel(); // Updates the Server label after saving.
            errorLabel.setText(" "); // Clears any old connection error.
            dialog.dispose(); // Closes the settings popup.
        });

        dialog.add(panel, BorderLayout.CENTER); // Places the settings panel inside the popup.
        dialog.setSize(520, 380); // Sets the popup window size.
        dialog.setLocationRelativeTo(this); // Centers the popup over the login screen.
        dialog.setVisible(true); // Shows the popup and waits until it closes.
    }


}