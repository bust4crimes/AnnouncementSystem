/*
- HistoryPanel.java
- Client announcement history with live search and read-only details.
 */
package com.announcement.client.history; // Puts this file inside the client history folder.

import com.announcement.client.model.Announcement; // Data model representing one announcement.
import com.announcement.client.ui.Theme; // Shared colors, fonts, borders, and button styles.

import javax.swing.BorderFactory; // Helper for creating simple panel/scroll borders.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JScrollPane; // Scrollable wrapper around the table.
import javax.swing.JTable; // Grid table for displaying announcements.
import javax.swing.JTextField; // Single-line search input box.
import javax.swing.ListSelectionModel; // Controls single-row table selection.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import javax.swing.event.DocumentEvent; // Signals text changes inside the search box.
import javax.swing.event.DocumentListener; // Listens for typing, pasting, or deleting in the search box.
import javax.swing.table.DefaultTableCellRenderer; // Draws table cells (used here for left padding).
import javax.swing.table.DefaultTableModel; // Holds the rows and columns shown by `JTable`.
import java.awt.BorderLayout; // Places header, table card, and footer in top/center/bottom spots.
import java.awt.Dimension; // Stores width/height spacing values.
import java.awt.FlowLayout; // Lines up buttons and labels horizontally.
import java.awt.Font; // Stores text font style and size.
import java.awt.event.MouseAdapter; // Convenience adapter for mouse events (used for double-click).
import java.awt.event.MouseEvent; // Details about a mouse click.
import java.util.ArrayList; // Resizable list implementation.
import java.util.Comparator; // Used to sort announcements newest-first.
import java.util.List; // Ordered collection type.
import java.util.function.Consumer; // Callback that opens the selected announcement in a dialog.

public class HistoryPanel extends JPanel { // Read-only Client history screen with live search and a details button.

    private final Consumer<Announcement> onOpen; // Callback triggered when viewing an announcement.

    private final JTextField searchField = new JTextField(20); // Search box for filtering by title or message.
    private final DefaultTableModel model = new DefaultTableModel( // Table data model with 3 columns and 0 initial rows.
            new Object[]{"Title", "Date & Time", "Duration"}, 0) { // Column headers.
        @Override
        public boolean isCellEditable(int row, int column) { // Prevents direct cell editing in the table.
            return false; // Keeps the history strictly read-only.
        }
    };
    private final JTable table = new JTable(model); // Table widget displaying the filtered announcements.
    private final JButton detailsButton = Theme.primaryButton("View Details"); // Button to open the selected post.
    private final JLabel countLabel = Theme.mutedLabel(" "); // Shows how many announcements match the filter.

    private List<Announcement> announcements = new ArrayList<>(); // Full sorted list received from the Server.
    private List<Announcement> visible = new ArrayList<>(); // Subset currently matching the search box.

    public HistoryPanel(Consumer<Announcement> onOpen) { // Builds the history screen and wires interactions.
        this.onOpen = onOpen; // Saves the callback used to open `DetailDialog`.

        setLayout(new BorderLayout(0, 12)); // 12px vertical gap between header, table, and footer.
        setBackground(Theme.BACKGROUND); // Light grey background matching the Client app.
        setBorder(new EmptyBorder(24, 24, 24, 24)); // 24px outer padding.

        add(buildHeader(), BorderLayout.NORTH); // Places heading and search bar at the top.
        add(buildTableCard(), BorderLayout.CENTER); // Places the bordered table card in the middle.
        add(buildFooter(), BorderLayout.SOUTH); // Places View Details, count, and hint at the bottom.

        detailsButton.addActionListener(e -> openSelected()); // Opens the selected announcement when clicked.
        table.getSelectionModel().addListSelectionListener(e -> updateButtons()); // Enables/disables View Details on selection change.

        searchField.getDocument().addDocumentListener(new DocumentListener() { // Re-filters whenever the search text changes.
            @Override
            public void insertUpdate(DocumentEvent e) { // Character typed or pasted.
                applyFilter(); // Updates visible rows.
            }

            @Override
            public void removeUpdate(DocumentEvent e) { // Character deleted.
                applyFilter(); // Updates visible rows.
            }

            @Override
            public void changedUpdate(DocumentEvent e) { // Attribute/style change (rare in plain text).
                applyFilter(); // Updates visible rows.
            }
        });

        table.addMouseListener(new MouseAdapter() { // Listens for double-clicks on rows.
            @Override
            public void mouseClicked(MouseEvent e) { // Runs on mouse click.
                if (e.getClickCount() == 2) { // Double-click opens full details.
                    openSelected(); // Opens the clicked announcement.
                }
            }
        });

        updateButtons(); // Starts with View Details disabled until a row is selected.
    }

    private JPanel buildHeader() { // Builds the title block on the left and the Search field on the right.
        JPanel header = new JPanel(new BorderLayout(12, 0)); // Horizontal header with 12px gap.
        header.setOpaque(false); // Transparent so the grey background shows.

        JPanel titles = new JPanel(); // Vertical stack for heading and subtitle.
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS)); // Stacks text lines.
        titles.setOpaque(false); // Transparent background.
        JLabel heading = new JLabel("Announcement History"); // Screen title.
        heading.setFont(Theme.font(Font.BOLD, 24)); // Large bold heading font.
        heading.setForeground(Theme.TEXT); // Dark text color.
        JLabel subtitle = new JLabel("All announcements received from the Server. Read-only."); // Short description.
        subtitle.setFont(Theme.font(Font.PLAIN, 13)); // Normal 13pt font.
        subtitle.setForeground(Theme.MUTED); // Softer grey text.
        titles.add(heading); // Adds heading.
        titles.add(subtitle); // Adds subtitle.
        header.add(titles, BorderLayout.WEST); // Places titles on the left.

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); // Right-aligned search controls.
        search.setOpaque(false); // Transparent background.
        JLabel label = new JLabel("Search:"); // Search box label.
        label.setFont(Theme.font(Font.BOLD, 13)); // Bold 13pt label.
        label.setForeground(Theme.TEXT); // Dark text color.
        search.add(label); // Adds label.
        Theme.styleField(searchField); // Applies standard input styling.
        searchField.setToolTipText("Filter by title or message text"); // Hover hint explaining what gets searched.
        search.add(searchField); // Adds search input.
        header.add(search, BorderLayout.EAST); // Places search bar on the right.

        return header; // Returns the completed header.
    }

    private JPanel buildTableCard() { // Builds the white card housing the styled announcement table.
        JPanel card = Theme.cardPanel(); // Starts with the shared card styling.
        card.setLayout(new BorderLayout()); // Lets the scroll pane fill the card.
        card.setBorder(BorderFactory.createCompoundBorder( // Overrides card padding with a tighter table frame.
        BorderFactory.createLineBorder(Theme.BORDER, 1, true), // Visible rounded slate border.
        new EmptyBorder(8, 8, 8, 8))); // 8px padding around the table.


        table.setFont(Theme.font(Font.PLAIN, 13)); // Clean 13pt row font.
        table.setRowHeight(34); // Comfortable row height for readability.
        table.setForeground(Theme.TEXT); // Dark row text.
        table.setBackground(Theme.CARD); // White table background.
        table.setSelectionBackground(Theme.PALE_BLUE); // Soft blue highlight for selected row.
        table.setSelectionForeground(Theme.TEXT); // Keeps selected text dark and readable.
        table.setShowVerticalLines(false); // Hides vertical gridlines for a cleaner look.
        table.setShowHorizontalLines(true); // Keeps subtle horizontal row dividers.
        table.setGridColor(new java.awt.Color(0xEDF2F7)); // Very light divider color.
        table.setIntercellSpacing(new Dimension(0, 1)); // 1px vertical spacing between rows.
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Allows picking one row at a time.
        table.setFillsViewportHeight(true); // Fills empty space when there are few rows.
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 13)); // Bold column headers.
        table.getTableHeader().setBackground(new java.awt.Color(0xF8FAFF)); // Soft off-white header fill.
        table.getTableHeader().setForeground(Theme.TEXT); // Dark header text.

        DefaultTableCellRenderer padded = new DefaultTableCellRenderer(); // Renderer that adds left/right cell padding.
        padded.setBorder(new EmptyBorder(0, 8, 0, 8)); // 8px horizontal padding inside cells.
        table.getColumnModel().getColumn(0).setCellRenderer(padded); // Pads Title column.
        table.getColumnModel().getColumn(1).setCellRenderer(padded); // Pads Date & Time column.
        table.getColumnModel().getColumn(2).setCellRenderer(padded); // Pads Duration column.
        table.getColumnModel().getColumn(0).setPreferredWidth(420); // Gives Title the widest space.
        table.getColumnModel().getColumn(1).setPreferredWidth(160); // Medium width for timestamp.
        table.getColumnModel().getColumn(2).setPreferredWidth(120); // Compact width for duration.

        JScrollPane scroll = new JScrollPane(table); // Wraps the table so it scrolls vertically/horizontally.
        scroll.setBorder(BorderFactory.createEmptyBorder()); // Removes extra scroll pane border.
        scroll.getViewport().setBackground(Theme.CARD); // Keeps the viewport white.
        card.add(scroll, BorderLayout.CENTER); // Adds the table to the card.
        return card; // Returns the finished table card.
    }

    private JPanel buildFooter() { // Builds the bottom bar with View Details, row count, and double-click tip.
        JPanel footer = new JPanel(new BorderLayout()); // Left actions, right hint.
        footer.setOpaque(false); // Transparent background.

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); // Groups button and count label.
        left.setOpaque(false); // Transparent background.
        left.add(detailsButton); // Adds View Details button.
        left.add(countLabel); // Adds matching row count.
        footer.add(left, BorderLayout.WEST); // Places on the left.

        JLabel hint = new JLabel("Double-click a row to read the full announcement."); // Helpful user tip.
        hint.setFont(Theme.font(Font.PLAIN, 12)); // Small 12pt hint font.
        hint.setForeground(Theme.MUTED); // Softer grey text.
        footer.add(hint, BorderLayout.EAST); // Places on the right.
        return footer; // Returns the footer.
    }

    /** Replaces the history data and re-applies the current search filter. */
    public void setAnnouncements(List<Announcement> list) { // Updates the stored list and refreshes the table.
        announcements = new ArrayList<>(list); // Copies the incoming list so external changes don't surprise us.
        announcements.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed()); // Sorts newest announcements first.
        applyFilter(); // Rebuilds the visible rows using the current search query.
    }

    private void applyFilter() { // Filters announcements by the search text and refreshes table rows.
        String query = searchField.getText().trim().toLowerCase(); // Normalized search term.
        visible = new ArrayList<>(); // Clears previous matches.
        for (Announcement a : announcements) { // Checks every announcement in order.
            if (query.isEmpty() // Include everything when search is blank...
                    || a.getTitle().toLowerCase().contains(query) // ...or title matches...
                    || a.getMessage().toLowerCase().contains(query)) { // ...or message body matches.
                visible.add(a); // Keeps this announcement in the visible list.
            }
        }

        model.setRowCount(0); // Clears existing rows before repopulating.
        long now = System.currentTimeMillis(); // Current time used to check expiration.
        for (Announcement a : visible) { // Adds one table row per visible announcement.
            model.addRow(new Object[]{ // Row values matching the 3 columns.
                    a.getTitle(), // Title.
                    a.getCreatedAtText(), // Formatted date & time.
                    a.getDuration() + (a.isActive(now) ? "" : " (expired)") // Duration plus an expired tag if needed.
            });
        }
        countLabel.setText(visible.size() + " announcement(s)"); // Updates the count label.
        updateButtons(); // Refreshes View Details enabled state.
    }

    private void updateButtons() { // Enables View Details only when a row is selected.
        detailsButton.setEnabled(table.getSelectedRow() >= 0); // True if at least one row is highlighted.
    }

    private void openSelected() { // Opens the currently selected announcement via the callback.
        int row = table.getSelectedRow(); // Gets selected row index (-1 if none).
        if (row < 0 || row >= visible.size()) { // Guards against stale or out-of-range selections.
            return; // Do nothing.
        }
        onOpen.accept(visible.get(row)); // Passes the chosen announcement to the parent listener.
    }
}