/*
 * ComposePanel.java
 * Form used by the administrator to create a new announcement.
 * The form validates input, sends the request on a background thread and
 * only clears the fields after a successful server acknowledgement.
 */
package com.announcement.admin.compose;

import com.announcement.admin.auth.AuthService;
import com.announcement.admin.model.Announcement;
import com.announcement.admin.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class ComposePanel extends JPanel {

    private static final int TITLE_LIMIT = 100;

    private final AuthService authService;

    private final JTextField titleField = new JTextField();
    private final JTextArea messageArea = new JTextArea(10, 30);
    private final JComboBox<String> durationCombo = new JComboBox<>(Announcement.DURATIONS);
    private final JButton sendButton = Theme.primaryButton("Send Announcement");
    private final JButton clearButton = Theme.secondaryButton("Clear");
    private final JLabel statusLabel = new JLabel(" ");

    private PreviewPanel previewPanel;
    private Runnable onPosted = () -> { };

    public ComposePanel(AuthService authService) {
        this.authService = authService;
        setLayout(new BorderLayout());
        setOpaque(false);
        add(buildCard(), BorderLayout.CENTER);
        installListeners();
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

        card.add(sectionLabel("Title"), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 4, 0);
        Theme.styleField(titleField);
        titleField.setToolTipText("Maximum " + TITLE_LIMIT + " characters");
        card.add(titleField, gbc);

        JLabel counter = Theme.mutedLabel("0 / " + TITLE_LIMIT);
        counter.setHorizontalAlignment(JLabel.RIGHT);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(counter, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(sectionLabel("Message"), gbc);

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(Theme.font(Font.PLAIN, 14));
        messageArea.setForeground(Theme.TEXT);
        messageArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane scroll = new JScrollPane(messageArea);
        scroll.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xCBD5E1)));
        scroll.setPreferredSize(new Dimension(0, 230));

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 14, 0);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        card.add(scroll, gbc);

        gbc.gridy++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        card.add(sectionLabel("Duration"), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 18, 0);
        durationCombo.setFont(Theme.font(Font.PLAIN, 14));
        durationCombo.setBackground(java.awt.Color.WHITE);
        durationCombo.setMaximumRowCount(4);
        card.add(durationCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(sendButton);
        buttons.add(clearButton);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(buttons, gbc);

        statusLabel.setFont(Theme.font(Font.PLAIN, 12));
        statusLabel.setForeground(Theme.MUTED);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, gbc);

        // Live character counter for the title.
        titleField.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                counter.setText(titleField.getText().length() + " / " + TITLE_LIMIT);
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                update();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                update();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                update();
            }
        });

        // Enforce the title length limit.
        ((AbstractDocument) titleField.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, string, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null) {
                    text = "";
                }
                int currentLength = fb.getDocument().getLength();
                int allowed = TITLE_LIMIT - (currentLength - length);
                if (allowed <= 0) {
                    return;
                }
                if (text.length() > allowed) {
                    text = text.substring(0, allowed);
                }
                super.replace(fb, offset, length, text, attrs);
            }
        });

        return card;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private void installListeners() {
        DocumentListener previewListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePreview();
            }
        };
        titleField.getDocument().addDocumentListener(previewListener);
        messageArea.getDocument().addDocumentListener(previewListener);
        durationCombo.addActionListener(e -> updatePreview());

        sendButton.addActionListener(e -> sendAnnouncement());
        clearButton.addActionListener(e -> {
            clearForm();
            setStatus(" ", false);
        });
    }

    public void setPreviewPanel(PreviewPanel previewPanel) {
        this.previewPanel = previewPanel;
        updatePreview();
    }

    public void setOnPosted(Runnable onPosted) {
        this.onPosted = onPosted;
    }

    private void updatePreview() {
        if (previewPanel != null) {
            previewPanel.updatePreview(
                    titleField.getText(),
                    messageArea.getText(),
                    (String) durationCombo.getSelectedItem());
        }
    }

    private void sendAnnouncement() {
        String title = titleField.getText().trim();
        String message = messageArea.getText().trim();
        String duration = (String) durationCombo.getSelectedItem();

        if (title.isEmpty()) {
            setStatus("Please enter a title.", true);
            titleField.requestFocusInWindow();
            return;
        }
        if (message.isEmpty()) {
            setStatus("Please enter a message.", true);
            messageArea.requestFocusInWindow();
            return;
        }

        // Disable the button so a second click cannot post twice.
        sendButton.setEnabled(false);
        clearButton.setEnabled(false);
        setStatus("Sending announcement...", false);

        SwingWorker<Announcement, Void> worker = new SwingWorker<>() {
            @Override
            protected Announcement doInBackground() throws Exception {
                return authService.getClient().postAnnouncement(title, message, duration);
            }

            @Override
            protected void done() {
                sendButton.setEnabled(true);
                clearButton.setEnabled(true);
                try {
                    get();
                    setStatus("Announcement sent successfully.", false);
                    clearForm();
                    onPosted.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String reason = cause.getMessage() == null ? "Unknown error" : cause.getMessage();
                    // Keep the draft so the administrator can retry.
                    setStatus("Could not send announcement: " + reason, true);
                }
            }
        };
        worker.execute();
    }

    private void clearForm() {
        titleField.setText("");
        messageArea.setText("");
        durationCombo.setSelectedIndex(0);
        updatePreview();
    }

    private void setStatus(String text, boolean error) {
        statusLabel.setForeground(error ? Theme.ERROR : Theme.MUTED);
        statusLabel.setText("<html><body style='width:360px'>"
                + Theme.escapeHtml(text) + "</body></html>");
    }
}
