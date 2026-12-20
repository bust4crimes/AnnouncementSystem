/*
- HistoryPanel.java
- Admin announcement history: loads records from the Server, allows editing
- and deleting them, and refreshes after each successful change.
 */
package com.announcement.admin.history; // Puts this file inside the admin history folder.

import com.announcement.admin.auth.AuthService; // Gives us the active login session and Server link.
import com.announcement.admin.model.Announcement; // Holds announcement details like title, message, and duration.
import com.announcement.admin.ui.Theme; // Shared colors, fonts, buttons, and box styles.

import javax.swing.BorderFactory; // Helper for drawing borders around components.
import javax.swing.JButton; // Clickable button.
import javax.swing.JComboBox; // Dropdown menu.
import javax.swing.JLabel; // Plain text label.
import javax.swing.JOptionPane; // Built-in popup boxes for editing, confirming, and alerts.
import javax.swing.JPanel; // Container for grouping screen elements.
import javax.swing.JScrollPane; // Adds scrollbars when content gets tall.
import javax.swing.JTable; // Table widget for listing announcements.
import javax.swing.JTextArea; // Multi-line text box.
import javax.swing.JTextField; // Single-line text box.
import javax.swing.ListSelectionModel; // Controls how rows can be selected in the table.
import javax.swing.SwingWorker; // Runs Server calls in the background so the window stays responsive.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import javax.swing.table.DefaultTableCellRenderer; // Controls how individual table cells are drawn.
import java.awt.BorderLayout; // Places parts at the top, center, bottom, left, or right.
import java.awt.Dimension; // Stores width and height values.
import java.awt.FlowLayout; // Lines items up side by side.
import java.awt.Font; // Stores text style and size.
import java.awt.GridBagConstraints; // Rules for placing items inside a GridBagLayout.
import java.awt.GridBagLayout; // Flexible grid layout for the edit form.
import java.awt.Insets; // Outer spacing around each form item.
import java.util.ArrayList; // Resizable list for sorting announcements.
import java.util.Comparator; // Rule used to sort announcements by time.
import java.util.List; // Ordered collection type.

public class HistoryPanel extends JPanel { // Screen that shows past announcements and lets admins edit or delete them.

    private final AuthService authService; // Handles talking to the Server using the logged-in admin.
    private final RecentTableModel tableModel = new RecentTableModel(); // Holds the table rows and columns.
    private final JTable table = new JTable(tableModel); // Visual table showing announcement history.

    private final JButton refreshButton = Theme.secondaryButton("Refresh"); // Reloads the list from the Server.
    private final JButton editButton = Theme.primaryButton("Edit"); // Opens an edit popup for the selected row.
    private final JButton deleteButton = Theme.secondaryButton("Delete"); // Deletes the selected announcement.
    private final JLabel statusLabel = Theme.mutedLabel(" "); // Shows loading, count, or error messages.

    public HistoryPanel(AuthService authService) { // Sets up the History screen.
        this.authService = authService; // Saves the auth/connection helper.

        setLayout(new BorderLayout(0, 12)); // Stacks header, table, and footer with a 12px gap.
        setBackground(Theme.BACKGROUND); // Uses the app's light grey background.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // Adds 24px breathing room around the edges.

        add(buildHeader(), BorderLayout.NORTH); // Puts the title and Refresh button at the top.
        add(buildTableCard(), BorderLayout.CENTER); // Puts the main history table card in the middle.
        add(buildFooter(), BorderLayout.SOUTH); // Puts Edit, Delete, and status text at the bottom.

        refreshButton.addActionListener(e -> refresh()); // Reloads history when Refresh is clicked.
        editButton.addActionListener(e -> editSelected()); // Opens the edit popup when Edit is clicked.
        deleteButton.addActionListener(e -> deleteSelected()); // Asks to delete when Delete is clicked.
        table.getSelectionModel().addListSelectionListener(e -> updateButtons()); // Enables/disables buttons when a row is picked.
        updateButtons(); // Starts with Edit and Delete disabled until a row is selected.
    }

    private JPanel buildHeader() { // Builds the top heading and Refresh button.
        JPanel header = new JPanel(new BorderLayout()); // Row for title on the left and button on the right.
        header.setOpaque(false); // Transparent so the grey background shows.

        JPanel titles = new JPanel(); // Box for heading and subtitle.
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS)); // Stacks heading above subtitle.
        titles.setOpaque(false); // Transparent background.
        JLabel heading = new JLabel("Announcement History"); // Main screen title.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Big bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        JLabel subtitle = new JLabel("All announcements stored on the Server, including expired records."); // Short explanation under the title.
        subtitle.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt text.
        subtitle.setForeground(Theme.MUTED); // Softer grey text.
        titles.add(heading); // Adds the heading.
        titles.add(subtitle); // Adds the subtitle.
        header.add(titles, BorderLayout.WEST); // Places the titles on the left.

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); // Container for the right-side button.
        right.setOpaque(false); // Transparent background.
        right.add(refreshButton); // Adds the Refresh button.
        header.add(right, BorderLayout.EAST); // Places Refresh on the top right.
        return header; // Returns the finished header.
    }

    private JPanel buildTableCard() { // Builds the white card holding the announcements table.
        JPanel card = Theme.cardPanel(); // Starts with a styled card panel.
        card.setLayout(new BorderLayout()); // Lets the table fill the card.
        card.setBorder(BorderFactory.createCompoundBorder( // Combines an outer outline with inner padding.
        BorderFactory.createLineBorder(Theme.BORDER, 1, true), // Thin rounded border around the card.
        new EmptyBorder(8, 8, 8, 8))); // 8px padding inside the card.

        table.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt text for rows.
        table.setRowHeight(34); // Makes each row 34px tall so it's easy to read.
        table.setForeground(Theme.TEXT); // Dark text color.
        table.setBackground(Theme.CARD); // White row background.
        table.setSelectionBackground(Theme.PALE_BLUE); // Light blue highlight for the selected row.
        table.setSelectionForeground(Theme.TEXT); // Keeps selected text dark and readable.
        table.setShowVerticalLines(false); // Hides vertical dividers between columns.
        table.setShowHorizontalLines(true); // Shows thin horizontal lines between rows.
        table.setGridColor(new java.awt.Color(0xEDF2F7)); // Very soft grey row divider color.
        table.setIntercellSpacing(new Dimension(0, 1)); // Tiny 1px vertical spacing between cells.
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Lets you pick only one row at a time.
        table.setFillsViewportHeight(true); // Stretches the table to fill empty vertical space.
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 13)); // Bold column headers.
        table.getTableHeader().setBackground(new java.awt.Color(0xF8FAFF)); // Soft off-white header background.
        table.getTableHeader().setForeground(Theme.TEXT); // Dark header text.

        DefaultTableCellRenderer padded = new DefaultTableCellRenderer(); // Custom cell painter for adding left/right padding.
        padded.setBorder(new EmptyBorder(0, 8, 0, 8)); // Adds 8px horizontal padding inside cells.
        table.getColumnModel().getColumn(0).setCellRenderer(padded); // Applies padding to column 0 (Date & Time).
        table.getColumnModel().getColumn(1).setCellRenderer(padded); // Applies padding to column 1 (Title).
        table.getColumnModel().getColumn(2).setCellRenderer(padded); // Applies padding to column 2 (Duration).

        table.getColumnModel().getColumn(0).setPreferredWidth(150); // Starting width for Date & Time.
        table.getColumnModel().getColumn(1).setPreferredWidth(430); // Starting width for Title.
        table.getColumnModel().getColumn(2).setPreferredWidth(130); // Starting width for Duration.

        JScrollPane scroll = new JScrollPane(table); // Wraps the table so it can scroll.
        scroll.setBorder(BorderFactory.createEmptyBorder()); // Removes extra border around the scroll box.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps empty space behind the table white.
        card.add(scroll, BorderLayout.CENTER); // Places the scrollable table inside the card.
        return card; // Returns the finished card.
    }

    private JPanel buildFooter() { // Builds the bottom bar with Edit, Delete, and status text.
        JPanel footer = new JPanel(new BorderLayout()); // Row for buttons on the left and status on the right.
        footer.setOpaque(false); // Transparent background.

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); // Side-by-side button group with 10px gap.
        buttons.setOpaque(false); // Transparent background.
        buttons.add(editButton); // Adds Edit button.
        buttons.add(deleteButton); // Adds Delete button.
        footer.add(buttons, BorderLayout.WEST); // Puts buttons on the bottom left.
        footer.add(statusLabel, BorderLayout.EAST); // Puts status text on the bottom right.
        return footer; // Returns the footer.
    }

    private void updateButtons() { // Enables Edit and Delete only when a row is selected.
        boolean hasSelection = table.getSelectedRow() >= 0; // True if at least one row is highlighted.
        editButton.setEnabled(hasSelection); // Turns Edit on or off.
        deleteButton.setEnabled(hasSelection); // Turns Delete on or off.
    }

    /** Reloads the history from the Server on a background thread. */
    public void refresh() { // Fetches the latest announcements list from the Server.
        statusLabel.setText("Loading history..."); // Shows loading feedback.
        refreshButton.setEnabled(false); // Pauses Refresh while loading.
        editButton.setEnabled(false); // Pauses Edit while loading.
        deleteButton.setEnabled(false); // Pauses Delete while loading.

        SwingWorker<List<Announcement>, Void> worker = new SwingWorker<>() { // Background task so loading doesn't freeze the UI.
            @Override
            protected List<Announcement> doInBackground() throws Exception { // Runs off the screen thread.
                return authService.getClient().listAnnouncements(); // Asks the Server for all announcements.
            }

            @Override
            protected void done() { // Runs back on the screen thread when loading finishes.
                refreshButton.setEnabled(true); // Re-enables Refresh.
                try { // Tries to update the table with the received list.
                    List<Announcement> list = new ArrayList<>(get()); // Copies the returned announcements.
                    // Newest first for the history table.
                    list.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed()); // Puts newest announcements at the top.
                    tableModel.setAnnouncements(list); // Updates the table rows.
                    statusLabel.setText(list.size() + " announcement(s) loaded."); // Shows how many items loaded.
                } catch (Exception ex) { // Runs if loading failed.
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex; // Gets the underlying error.
                    statusLabel.setText("Could not load history: " + cause.getMessage()); // Displays the error in the footer.
                }
                updateButtons(); // Restores Edit/Delete states based on current selection.
            }
        };
        worker.execute(); // Starts the background load.
    }

    private void editSelected() { // Opens a popup to edit the selected announcement.
        Announcement selected = tableModel.getAnnouncementAt(table.getSelectedRow()); // Gets the picked announcement.
        if (selected == null) { // Stops if nothing is selected.
            return; // Exit early.
        }

        JTextField titleField = new JTextField(selected.getTitle()); // Pre-filled box for editing the title.
        Theme.styleField(titleField); // Applies shared input styling.

        JTextArea messageArea = new JTextArea(selected.getMessage(), 8, 36); // Pre-filled box for editing the message.
        messageArea.setLineWrap(true); // Wraps long lines automatically.
        messageArea.setWrapStyleWord(true); // Breaks lines at spaces.
        messageArea.setFont(Theme.font(Font.PLAIN, 14)); // Normal 14pt reading font.
        messageArea.setBorder(new EmptyBorder(6, 8, 6, 8)); // Small inner padding.
        JScrollPane messageScroll = new JScrollPane(messageArea); // Adds scrolling for long messages.
        messageScroll.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xCBD5E1))); // Soft border around the message box.

        JComboBox<String> durationCombo = new JComboBox<>(Announcement.DURATIONS); // Duration choices dropdown.
        durationCombo.setSelectedItem(selected.getDuration()); // Picks the announcement's current duration.
        durationCombo.setFont(Theme.font(Font.PLAIN, 14)); // Matches the app font.

        JPanel form = new JPanel(new GridBagLayout()); // Layout container for the edit fields.
        form.setBackground(Theme.CARD); // White form background.
        GridBagConstraints gbc = new GridBagConstraints(); // Reusable layout rules.
        gbc.gridx = 0; // Single column.
        gbc.weightx = 1; // Stretch across the popup width.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Stretch horizontally.
        gbc.anchor = GridBagConstraints.WEST; // Align labels/fields to the left.
        gbc.insets = new Insets(0, 0, 6, 0); // Small gap under labels.

        gbc.gridy = 0; // Row 0.
        form.add(new JLabel("Title"), gbc); // Adds Title label.
        gbc.gridy = 1; // Row 1.
        gbc.insets = new Insets(0, 0, 12, 0); // Gap below Title box.
        form.add(titleField, gbc); // Adds Title input.

        gbc.gridy = 2; // Row 2.
        gbc.insets = new Insets(0, 0, 6, 0); // Gap below Message label.
        form.add(new JLabel("Message"), gbc); // Adds Message label.
        gbc.gridy = 3; // Row 3.
        gbc.fill = GridBagConstraints.BOTH; // Let Message box grow wide and tall.
        gbc.weighty = 1; // Extra vertical space goes to the message box.
        gbc.insets = new Insets(0, 0, 12, 0); // Gap below Message box.
        form.add(messageScroll, gbc); // Adds Message box.

        gbc.gridy = 4; // Row 4.
        gbc.fill = GridBagConstraints.HORIZONTAL; // Back to horizontal stretch only.
        gbc.weighty = 0; // No extra vertical growth.
        gbc.insets = new Insets(0, 0, 6, 0); // Gap below Duration label.
        form.add(new JLabel("Duration"), gbc); // Adds Duration label.
        gbc.gridy = 5; // Row 5.
        gbc.insets = new Insets(0, 0, 0, 0); // No extra gap at the bottom.
        form.add(durationCombo, gbc); // Adds Duration dropdown.

        form.setPreferredSize(new Dimension(520, 420)); // Sets the popup form size.

        int result = JOptionPane.showConfirmDialog( // Shows OK/Cancel edit dialog.
                this, form, "Edit Announcement", // Parent panel, form contents, and dialog title.
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); // OK/Cancel buttons without an icon.
        if (result != JOptionPane.OK_OPTION) { // If user clicked Cancel or closed the popup...
            return; // Do nothing.
        }

        String title = titleField.getText().trim(); // Trimmed new title.
        String message = messageArea.getText().trim(); // Trimmed new message.
        String duration = (String) durationCombo.getSelectedItem(); // Selected new duration.
        if (title.isEmpty() || message.isEmpty()) { // Blocks saving blank title or message.
            JOptionPane.showMessageDialog(this, // Shows a warning popup.
                    "Title and message must not be empty.", // Warning text.
                    "Invalid Announcement", JOptionPane.WARNING_MESSAGE); // Title and warning icon.
            return; // Cancel the update.
        }

        statusLabel.setText("Saving changes..."); // Shows saving feedback.
        SwingWorker<Announcement, Void> worker = new SwingWorker<>() { // Sends the edit in the background.
            @Override
            protected Announcement doInBackground() throws Exception { // Runs off the screen thread.
                return authService.getClient() // Gets the Server client.
                        .editAnnouncement(selected.getId(), title, message, duration); // Sends updated fields to the Server.
            }

            @Override
            protected void done() { // Runs back on the screen thread when done.
                try { // Checks if the edit succeeded.
                    get(); // Throws if saving failed.
                    JOptionPane.showMessageDialog(HistoryPanel.this, // Confirms the save.
                            "Announcement updated.", "Saved", // Message and popup title.
                            JOptionPane.INFORMATION_MESSAGE); // Info icon.
                    refresh(); // Reloads the table so you see the updated row.
                } catch (Exception ex) { // Runs if saving failed.
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex; // Gets the underlying error.
                    JOptionPane.showMessageDialog(HistoryPanel.this, // Shows error popup.
                            "Could not update announcement: " + cause.getMessage(), // Error details.
                            "Update Failed", JOptionPane.ERROR_MESSAGE); // Error icon.
                    statusLabel.setText("Update failed."); // Updates footer status.
                }
            }
        };
        worker.execute(); // Starts the background update.
    }

    private void deleteSelected() { // Confirms and deletes the selected announcement.
        Announcement selected = tableModel.getAnnouncementAt(table.getSelectedRow()); // Gets the picked announcement.
        if (selected == null) { // Stops if nothing is selected.
            return; // Exit early.
        }

        int choice = JOptionPane.showConfirmDialog(this, // Asks the admin to confirm deletion.
                "Delete \"" + selected.getTitle() + "\"?\nThis cannot be undone.", // Warning prompt with the title.
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE); // Yes/No buttons and warning icon.
        if (choice != JOptionPane.YES_OPTION) { // If user clicked No or closed the dialog...
            return; // Cancel deletion.
        }

        statusLabel.setText("Deleting..."); // Shows deleting feedback.
        SwingWorker<Void, Void> worker = new SwingWorker<>() { // Deletes in the background.
            @Override
            protected Void doInBackground() throws Exception { // Runs off the screen thread.
                authService.getClient().deleteAnnouncement(selected.getId()); // Tells the Server to remove the announcement.
                return null; // No return value needed.
            }

            @Override
            protected void done() { // Runs back on the screen thread when done.
                try { // Checks if deletion succeeded.
                    get(); // Throws if deleting failed.
                    JOptionPane.showMessageDialog(HistoryPanel.this, // Confirms deletion.
                            "Announcement deleted.", "Deleted", // Message and popup title.
                            JOptionPane.INFORMATION_MESSAGE); // Info icon.
                    refresh(); // Reloads the table so the deleted row disappears.
                } catch (Exception ex) { // Runs if deletion failed.
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex; // Gets the underlying error.
                    JOptionPane.showMessageDialog(HistoryPanel.this, // Shows error popup.
                            "Could not delete announcement: " + cause.getMessage(), // Error details.
                            "Delete Failed", JOptionPane.ERROR_MESSAGE); // Error icon.
                    statusLabel.setText("Delete failed."); // Updates footer status.
                }
            }
        };
        worker.execute(); // Starts the background delete.
    }
}