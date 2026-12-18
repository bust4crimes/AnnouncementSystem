/*
 * HistoryPanel.java
 * Admin announcement history: loads records from the Server, allows editing
 * and deleting them, and refreshes after each successful change.
 */
package com.announcement.admin.history;

import com.announcement.admin.auth.AuthService;
import com.announcement.admin.model.Announcement;
import com.announcement.admin.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HistoryPanel extends JPanel {

    private final AuthService authService;
    private final RecentTableModel tableModel = new RecentTableModel();
    private final JTable table = new JTable(tableModel);

    private final JButton refreshButton = Theme.secondaryButton("Refresh");
    private final JButton editButton = Theme.primaryButton("Edit");
    private final JButton deleteButton = Theme.secondaryButton("Delete");
    private final JLabel statusLabel = Theme.mutedLabel(" ");

    public HistoryPanel(AuthService authService) {
        this.authService = authService;

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        refreshButton.addActionListener(e -> refresh());
        editButton.addActionListener(e -> editSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        updateButtons();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Announcement History");
        heading.setFont(Theme.font(Font.BOLD, 24));
        heading.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("All announcements stored on the Server, including expired records.");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.MUTED);
        titles.add(heading);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(refreshButton);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildTableCard() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(8, 8, 8, 8));

        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setRowHeight(34);
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.CARD);
        table.setSelectionBackground(Theme.PALE_BLUE);
        table.setSelectionForeground(Theme.TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new java.awt.Color(0xEDF2F7));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 13));
        table.getTableHeader().setBackground(new java.awt.Color(0xF8FAFF));
        table.getTableHeader().setForeground(Theme.TEXT);

        DefaultTableCellRenderer padded = new DefaultTableCellRenderer();
        padded.setBorder(new EmptyBorder(0, 8, 0, 8));
        table.getColumnModel().getColumn(0).setCellRenderer(padded);
        table.getColumnModel().getColumn(1).setCellRenderer(padded);
        table.getColumnModel().getColumn(2).setCellRenderer(padded);

        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(430);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CARD);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(editButton);
        buttons.add(deleteButton);
        footer.add(buttons, BorderLayout.WEST);
        footer.add(statusLabel, BorderLayout.EAST);
        return footer;
    }

    private void updateButtons() {
        boolean hasSelection = table.getSelectedRow() >= 0;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
    }

    /** Reloads the history from the Server on a background thread. */
    public void refresh() {
        statusLabel.setText("Loading history...");
        refreshButton.setEnabled(false);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);

        SwingWorker<List<Announcement>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Announcement> doInBackground() throws Exception {
                return authService.getClient().listAnnouncements();
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<Announcement> list = new ArrayList<>(get());
                    // Newest first for the history table.
                    list.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed());
                    tableModel.setAnnouncements(list);
                    statusLabel.setText(list.size() + " announcement(s) loaded.");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setText("Could not load history: " + cause.getMessage());
                }
                updateButtons();
            }
        };
        worker.execute();
    }

    private void editSelected() {
        Announcement selected = tableModel.getAnnouncementAt(table.getSelectedRow());
        if (selected == null) {
            return;
        }

        JTextField titleField = new JTextField(selected.getTitle());
        Theme.styleField(titleField);

        JTextArea messageArea = new JTextArea(selected.getMessage(), 8, 36);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(Theme.font(Font.PLAIN, 14));
        messageArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xCBD5E1)));

        JComboBox<String> durationCombo = new JComboBox<>(Announcement.DURATIONS);
        durationCombo.setSelectedItem(selected.getDuration());
        durationCombo.setFont(Theme.font(Font.PLAIN, 14));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 6, 0);

        gbc.gridy = 0;
        form.add(new JLabel("Title"), gbc);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(titleField, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        form.add(new JLabel("Message"), gbc);
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(messageScroll, gbc);

        gbc.gridy = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        form.add(new JLabel("Duration"), gbc);
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        form.add(durationCombo, gbc);

        form.setPreferredSize(new Dimension(520, 420));

        int result = JOptionPane.showConfirmDialog(
                this, form, "Edit Announcement",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String title = titleField.getText().trim();
        String message = messageArea.getText().trim();
        String duration = (String) durationCombo.getSelectedItem();
        if (title.isEmpty() || message.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Title and message must not be empty.",
                    "Invalid Announcement", JOptionPane.WARNING_MESSAGE);
            return;
        }

        statusLabel.setText("Saving changes...");
        SwingWorker<Announcement, Void> worker = new SwingWorker<>() {
            @Override
            protected Announcement doInBackground() throws Exception {
                return authService.getClient()
                        .editAnnouncement(selected.getId(), title, message, duration);
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(HistoryPanel.this,
                            "Announcement updated.", "Saved",
                            JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(HistoryPanel.this,
                            "Could not update announcement: " + cause.getMessage(),
                            "Update Failed", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("Update failed.");
                }
            }
        };
        worker.execute();
    }

    private void deleteSelected() {
        Announcement selected = tableModel.getAnnouncementAt(table.getSelectedRow());
        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Delete \"" + selected.getTitle() + "\"?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        statusLabel.setText("Deleting...");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                authService.getClient().deleteAnnouncement(selected.getId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(HistoryPanel.this,
                            "Announcement deleted.", "Deleted",
                            JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(HistoryPanel.this,
                            "Could not delete announcement: " + cause.getMessage(),
                            "Delete Failed", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("Delete failed.");
                }
            }
        };
        worker.execute();
    }
}
