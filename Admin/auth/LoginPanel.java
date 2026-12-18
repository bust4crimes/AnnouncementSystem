/*
 * LoginPanel.java
 * Admin login card. Credentials are validated by the Server.
 */
package com.announcement.admin.auth;

import com.announcement.admin.config.AdminConfig;
import com.announcement.admin.model.AdminSession;
import com.announcement.admin.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginPanel extends JPanel {

    private final AuthService authService;
    private final Runnable onLoginSuccess;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = Theme.primaryButton("Login");
    private final JLabel errorLabel = new JLabel(" ");
    private final JLabel serverLabel = Theme.mutedLabel("");

    public LoginPanel(AuthService authService, Runnable onLoginSuccess) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        setLayout(new GridBagLayout());
        setOpaque(false);
        add(buildCard());

        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        updateServerLabel();
    }

    private JPanel buildCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xDCE4F2), 1, true),
                new EmptyBorder(32, 32, 32, 32)));
        card.setPreferredSize(new Dimension(420, 520));
        card.setMaximumSize(new Dimension(420, 520));

        JLabel icon = new JLabel(Theme.logoIcon(56));
        icon.setAlignmentX(CENTER_ALIGNMENT);
        card.add(icon);
        card.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("Announcement System");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(CENTER_ALIGNMENT);
        card.add(title);

        JLabel subtitle = new JLabel("Admin Panel");
        subtitle.setFont(Theme.font(Font.PLAIN, 14));
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(28));

        card.add(fieldLabel("Username"));
        card.add(Box.createVerticalStrut(6));
        Theme.styleField(usernameField);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(14));

        card.add(fieldLabel("Password"));
        card.add(Box.createVerticalStrut(6));
        Theme.styleField(passwordField);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(20));

        loginButton.setAlignmentX(CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        card.add(loginButton);
        card.add(Box.createVerticalStrut(10));

        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        errorLabel.setForeground(Theme.ERROR);
        errorLabel.setAlignmentX(CENTER_ALIGNMENT);
        errorLabel.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(errorLabel);

        card.add(Box.createVerticalGlue());

        serverLabel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(serverLabel);

        return card;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter username and password.");
            return;
        }

        loginButton.setEnabled(false);
        errorLabel.setText("Connecting...");

        SwingWorker<AdminSession, Void> worker = new SwingWorker<>() {
            @Override
            protected AdminSession doInBackground() throws Exception {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                try {
                    get();
                    errorLabel.setText(" ");
                    passwordField.setText("");
                    onLoginSuccess.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String message = cause.getMessage();
                    if (cause instanceof java.net.ConnectException) {
                        message = "Cannot reach the Server at " + AdminConfig.getHost()
                                + ":" + AdminConfig.getPort() + ". Is it running?";
                    } else if (cause instanceof java.net.SocketTimeoutException) {
                        message = "Connection to the Server timed out.";
                    }
                    errorLabel.setText(message == null || message.isEmpty()
                            ? "Login failed." : message);
                }
            }
        };
        worker.execute();
    }

    /** Clears the form and refreshes the server address display. */
    public void reset() {
        usernameField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
        loginButton.setEnabled(true);
        updateServerLabel();
        usernameField.requestFocusInWindow();
    }

    public void updateServerLabel() {
        serverLabel.setText("Server: " + AdminConfig.getHost() + ":" + AdminConfig.getPort());
    }
}
