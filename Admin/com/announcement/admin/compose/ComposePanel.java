/*
- ComposePanel.java
- Form used by the administrator to create a new announcement.
- The form validates input, sends the request on a background thread and
- only clears the fields after a successful server acknowledgement.
 */
package com.announcement.admin.compose; // Puts this file inside the admin compose folder.

import com.announcement.admin.auth.AuthService; // Gives us access to the logged-in Server connection.
import com.announcement.admin.model.Announcement; // Holds announcement data and the duration choices.
import com.announcement.admin.ui.Theme; // Gives us shared colors, fonts, buttons, and box styles.

import javax.swing.BorderFactory; // Helper for drawing borders around boxes.
import javax.swing.JButton; // Clickable button.
import javax.swing.JComboBox; // Dropdown menu.
import javax.swing.JLabel; // Plain text label.
import javax.swing.JPanel; // Box used to hold and group other parts.
import javax.swing.JScrollPane; // Adds scrollbars when text gets too long.
import javax.swing.JTextArea; // Big multi-line text box.
import javax.swing.JTextField; // Single-line text box.
import javax.swing.SwingWorker; // Runs sending in the background so the window stays responsive.
import javax.swing.border.EmptyBorder; // Invisible inner padding/breathing room.
import javax.swing.text.AbstractDocument; // Lets us attach rules to what can be typed into a text box.
import javax.swing.text.AttributeSet; // Formatting info for typed text (passed along by Java).
import javax.swing.text.BadLocationException; // Error Java uses if a text position is invalid.
import javax.swing.text.DocumentFilter; // Lets us block extra letters when a box hits its limit.
import javax.swing.event.DocumentEvent; // Notice sent whenever text in a box changes.
import javax.swing.event.DocumentListener; // Watches a text box for typing or deleting.
import java.awt.BorderLayout; // Places items in edges/center of a box.
import java.awt.Dimension; // Stores width and height sizes.
import java.awt.FlowLayout; // Lines items up side by side.
import java.awt.Font; // Stores text style and size.
import java.awt.GridBagConstraints; // Rules for placing an item inside a GridBagLayout.
import java.awt.GridBagLayout; // Flexible grid layout for lining up the form.
import java.awt.Insets; // Spacing outside each item (top, left, bottom, right).

public class ComposePanel extends JPanel { // The form screen for writing and sending announcements.

    private static final int TITLE_LIMIT = 100; // Maximum letters allowed in the title.

    private final AuthService authService; // Holds the active login session and Server link.

    private final JTextField titleField = new JTextField(); // Input box for the announcement title.
    private final JTextArea messageArea = new JTextArea(10, 30); // Input box for the message (10 rows tall, 30 wide default).
    private final JComboBox<String> durationCombo = new JComboBox<>(Announcement.DURATIONS); // Dropdown for how long it stays visible.
    private final JButton sendButton = Theme.primaryButton("Send Announcement"); // Main blue button to post.
    private final JButton clearButton = Theme.secondaryButton("Clear"); // Secondary button to wipe the form.
    private final JLabel statusLabel = new JLabel(" "); // Shows feedback like "Sending..." or error messages.

    private PreviewPanel previewPanel; // Reference to the live preview card beside this form.
    private Runnable onPosted = () -> { }; // Optional extra action to run after posting (empty by default).

    public ComposePanel(AuthService authService) { // Sets up the compose form when created.
        this.authService = authService; // Saves the auth/connection helper for later.
        setLayout(new BorderLayout()); // Lets the white card fill this panel.
        setOpaque(false); // Transparent so the grey background behind it shows through.
        add(buildCard(), BorderLayout.CENTER); // Builds the white form card and puts it in the center.
        installListeners(); // Connects typing, dropdown, and button clicks to actions.
    }

    private JPanel buildCard() { // Creates the white card holding all form controls.
        JPanel card = Theme.cardPanel(); // Starts with a styled white card that has border and padding.
        card.setLayout(new GridBagLayout()); // Stacks the form parts cleanly from top to bottom.

        GridBagConstraints gbc = new GridBagConstraints(); // Reusable positioning settings for each row.
        gbc.gridx = 0; // Put items in column 0 (one single column).
        gbc.gridy = 0; // Start at row 0 (top).
        gbc.weightx = 1; // Let rows stretch to fill the full card width.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Stretch items left-to-right.
        gbc.anchor = GridBagConstraints.WEST; // Keep items lined up to the left side.
        gbc.insets = new Insets(0, 0, 6, 0); // Leave a 6px gap below this row.

        card.add(sectionLabel("Title"), gbc); // Adds the "Title" heading.

        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 4, 0); // Small 4px gap under the title box.
        Theme.styleField(titleField); // Applies the shared font, padding, and border to the title box.
        titleField.setToolTipText("Maximum " + TITLE_LIMIT + " characters"); // Hover tip showing the 100-letter limit.
        card.add(titleField, gbc); // Adds the title text box.

        JLabel counter = Theme.mutedLabel("0 / " + TITLE_LIMIT); // Grey counter showing typed letters vs. 100.
        counter.setHorizontalAlignment(JLabel.RIGHT); // Pushes the counter text to the right edge.
        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 14, 0); // Larger 14px gap before the Message section.
        card.add(counter, gbc); // Adds the letter counter.

        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 6, 0); // 6px gap below the "Message" heading.
        card.add(sectionLabel("Message"), gbc); // Adds the "Message" heading.

        messageArea.setLineWrap(true); // Wraps long lines automatically so you don't scroll sideways.
        messageArea.setWrapStyleWord(true); // Breaks lines at spaces instead of cutting words in half.
        messageArea.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt app font for the message box.
        messageArea.setForeground(Theme.TEXT); // Dark text color.
        messageArea.setBorder(new EmptyBorder(6, 8, 6, 8)); // Small inner padding around typed text.
        JScrollPane scroll = new JScrollPane(messageArea); // Wraps the message box so it can scroll vertically.
        scroll.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xCBD5E1))); // Soft slate-grey outline around the box.
        scroll.setPreferredSize(new Dimension(0, 230)); // Aims for a starting height of 230px.

        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 14, 0); // 14px gap below the message box.
        gbc.fill = GridBagConstraints.BOTH; // Let the message box grow both wide and tall.
        gbc.weighty = 1; // Give extra vertical window space to the message box.
        card.add(scroll, gbc); // Adds the scrollable message box.

        gbc.gridy++; // Move down to the next row.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Go back to stretching only left-to-right.
        gbc.weighty = 0; // Stop giving extra vertical height to lower rows.
        gbc.insets = new Insets(0, 0, 6, 0); // 6px gap below the "Duration" heading.
        card.add(sectionLabel("Duration"), gbc); // Adds the "Duration" heading.

        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 18, 0); // 18px gap before the buttons.
        durationCombo.setFont(Theme.font(Font.PLAIN, 14)); // Matches the 14pt app font.
        durationCombo.setBackground(java.awt.Color.WHITE); // White dropdown background.
        durationCombo.setMaximumRowCount(4); // Shows up to 4 options at once before scrolling.
        card.add(durationCombo, gbc); // Adds the duration dropdown.

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); // Row holding the two buttons with a 10px gap.
        buttons.setOpaque(false); // Transparent so the white card shows behind them.
        buttons.add(sendButton); // Adds the Send Announcement button.
        buttons.add(clearButton); // Adds the Clear button.
        gbc.gridy++; // Move down to the next row.
        gbc.insets = new Insets(0, 0, 10, 0); // 10px gap under the button row.
        card.add(buttons, gbc); // Adds the button row.

        statusLabel.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt text for status/error updates.
        statusLabel.setForeground(Theme.MUTED); // Starts as soft grey text.
        gbc.gridy++; // Move down to the last row.
        gbc.insets = new Insets(0, 0, 0, 0); // No extra space below the status line.
        card.add(statusLabel, gbc); // Adds the status message label.

        // Live character counter for the title.
        titleField.getDocument().addDocumentListener(new DocumentListener() { // Watches the title box for any edits.
            private void update() { // Helper to refresh the "X / 100" text.
                counter.setText(titleField.getText().length() + " / " + TITLE_LIMIT); // Counts current letters and updates the label.
            }

            @Override
            public void insertUpdate(DocumentEvent e) { // Runs when characters are typed or pasted.
                update(); // Refresh the counter.
            }

            @Override
            public void removeUpdate(DocumentEvent e) { // Runs when characters are deleted.
                update(); // Refresh the counter.
            }

            @Override
            public void changedUpdate(DocumentEvent e) { // Runs when text styling changes (rare in plain fields).
                update(); // Refresh the counter.
            }
        });

        // Enforce the title length limit.
        ((AbstractDocument) titleField.getDocument()).setDocumentFilter(new DocumentFilter() { // Adds a rule blocking extra characters over 100.
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) // Runs on direct inserts.
                    throws BadLocationException { // Declares the text-position error Java requires.
                replace(fb, offset, 0, string, attr); // Reuses the replace logic below so there's one rule.
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) // Runs on typing, pasting, or replacing selected text.
                    throws BadLocationException { // Declares the text-position error Java requires.
                if (text == null) { // Safety check in case empty/null text comes in.
                    text = ""; // Treat null as an empty string.
                }
                int currentLength = fb.getDocument().getLength(); // How many letters are in the title right now.
                int allowed = TITLE_LIMIT - (currentLength - length); // How many new letters can still fit (accounting for overwritten ones).
                if (allowed <= 0) { // No room left at all.
                    return; // Block the extra typing completely.
                }
                if (text.length() > allowed) { // If pasted text is longer than the remaining room...
                    text = text.substring(0, allowed); // Cut it off so it stops right at 100 letters.
                }
                super.replace(fb, offset, length, text, attrs); // Actually puts the allowed text into the box.
            }
        });

        return card; // Hands back the finished form card.
    }

    private JLabel sectionLabel(String text) { // Small helper for bold field headings (Title, Message, Duration).
        JLabel label = new JLabel(text); // Creates the heading text.
        label.setFont(Theme.font(Font.BOLD, 13)); // Bold 13pt app font.
        label.setForeground(Theme.TEXT); // Dark text color.
        return label; // Returns the styled heading.
    }

    private void installListeners() { // Hooks up live preview updates and button clicks.
        DocumentListener previewListener = new DocumentListener() { // Listener that refreshes the preview whenever you edit text.
            @Override
            public void insertUpdate(DocumentEvent e) { // Runs when text is added.
                updatePreview(); // Syncs the preview card.
            }

            @Override
            public void removeUpdate(DocumentEvent e) { // Runs when text is deleted.
                updatePreview(); // Syncs the preview card.
            }

            @Override
            public void changedUpdate(DocumentEvent e) { // Runs when text properties change.
                updatePreview(); // Syncs the preview card.
            }
        };
        titleField.getDocument().addDocumentListener(previewListener); // Updates preview as you edit the title.
        messageArea.getDocument().addDocumentListener(previewListener); // Updates preview as you edit the message.
        durationCombo.addActionListener(e -> updatePreview()); // Updates preview when you pick a new duration.

        sendButton.addActionListener(e -> sendAnnouncement()); // Starts sending when Send Announcement is clicked.
        clearButton.addActionListener(e -> { // Clears the form when Clear is clicked.
            clearForm(); // Wipes fields and resets dropdown/preview.
            setStatus(" ", false); // Clears any old status or error message.
        });
    }

    public void setPreviewPanel(PreviewPanel previewPanel) { // Connects the side-by-side PreviewPanel to this form.
        this.previewPanel = previewPanel; // Saves the preview panel reference.
        updatePreview(); // Immediately pushes the current (blank) form values to it.
    }

    public void setOnPosted(Runnable onPosted) { // Lets the parent screen decide what happens after a successful post.
        this.onPosted = onPosted; // Saves that follow-up action.
    }

    private void updatePreview() { // Copies what's in the form over to the live preview card.
        if (previewPanel != null) { // Only run if a preview panel is connected.
            previewPanel.updatePreview( // Sends the latest form content to the preview.
                    titleField.getText(), // Current title text.
                    messageArea.getText(), // Current message text.
                    (String) durationCombo.getSelectedItem()); // Currently selected duration text.
        }
    }

    private void sendAnnouncement() { // Checks the form and sends the announcement to the Server.
        String title = titleField.getText().trim(); // Reads the title without extra start/end spaces.
        String message = messageArea.getText().trim(); // Reads the message without extra start/end spaces.
        String duration = (String) durationCombo.getSelectedItem(); // Gets the chosen duration label.

        if (title.isEmpty()) { // Stops if the title is blank.
            setStatus("Please enter a title.", true); // Shows a red error message.
            titleField.requestFocusInWindow(); // Moves the cursor into the title box.
            return; // Cancels sending.
        }
        if (message.isEmpty()) { // Stops if the message is blank.
            setStatus("Please enter a message.", true); // Shows a red error message.
            messageArea.requestFocusInWindow(); // Moves the cursor into the message box.
            return; // Cancels sending.
        }

        // Disable the button so a second click cannot post twice.
        sendButton.setEnabled(false); // Locks the Send button while sending.
        clearButton.setEnabled(false); // Locks the Clear button while sending.
        setStatus("Sending announcement...", false); // Shows grey progress text.

        SwingWorker<Announcement, Void> worker = new SwingWorker<>() { // Background job so sending doesn't freeze the window.
            @Override
            protected Announcement doInBackground() throws Exception { // Runs away from the screen thread.
                return authService.getClient().postAnnouncement(title, message, duration); // Sends the announcement to the Server.
            }

            @Override
            protected void done() { // Runs back on the screen thread when sending finishes.
                sendButton.setEnabled(true); // Unlocks the Send button.
                clearButton.setEnabled(true); // Unlocks the Clear button.
                try { // Checks if the Server accepted it.
                    get(); // Throws an error if sending failed in the background.
                    setStatus("Announcement sent successfully.", false); // Shows success text.
                    clearForm(); // Clears the fields only after the Server confirms.
                    onPosted.run(); // Runs the follow-up action (like refreshing history).
                } catch (Exception ex) { // Runs if something went wrong while sending.
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex; // Unwraps the real underlying error.
                    String reason = cause.getMessage() == null ? "Unknown error" : cause.getMessage(); // Uses the error message or a fallback.
                    // Keep the draft so the administrator can retry.
                    setStatus("Could not send announcement: " + reason, true); // Shows the red error message without wiping the form.
                }
            }
        };
        worker.execute(); // Starts the background send task.
    }

    private void clearForm() { // Resets the form back to blank defaults.
        titleField.setText(""); // Empties the title box.
        messageArea.setText(""); // Empties the message box.
        durationCombo.setSelectedIndex(0); // Resets the dropdown to the first option.
        updatePreview(); // Refreshes the preview card so it clears too.
    }

    private void setStatus(String text, boolean error) { // Updates the feedback line with optional error color.
        statusLabel.setForeground(error ? Theme.ERROR : Theme.MUTED); // Red for errors, soft grey for normal messages.
        statusLabel.setText("<html><body style='width:360px'>" // Wraps long status text cleanly using basic HTML.
                + Theme.escapeHtml(text) + "</body></html>"); // Escapes special characters so they display literally.
    }
}