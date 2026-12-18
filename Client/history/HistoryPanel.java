/*
 * HistoryPanel.java
 * Client announcement history with live search and read-only details.
 */
package com.announcement.client.history;

import com.announcement.client.model.Announcement;
import com.announcement.client.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class HistoryPanel extends JPanel {

    private final Consumer<Announcement> onOpen;

    private final JTextField searchField = new JTextField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Title", "Date & Time", "Duration"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JButton detailsButton = Theme.primaryButton("View Details");
    private final JLabel countLabel = Theme.mutedLabel(" ");

    private List<Announcement> announcements = new ArrayList<>();
    private List<Announcement> visible = new ArrayList<>();

    public HistoryPanel(Consumer<Announcement> onOpen) {
        this.onOpen = onOpen;

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        detailsButton.addActionListener(e -> openSelected());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelected();
                }
            }
        });

        updateButtons();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Announcement History");
        heading.setFont(Theme.font(Font.BOLD, 24));
        heading.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("All announcements received from the Server. Read-only.");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.MUTED);
        titles.add(heading);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        search.setOpaque(false);
        JLabel label = new JLabel("Search:");
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        search.add(label);
        Theme.styleField(searchField);
        searchField.setToolTipText("Filter by title or message text");
        search.add(searchField);
        header.add(search, BorderLayout.EAST);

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
        table.getColumnModel().getColumn(0).setPreferredWidth(420);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CARD);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(detailsButton);
        left.add(countLabel);
        footer.add(left, BorderLayout.WEST);

        JLabel hint = new JLabel("Double-click a row to read the full announcement.");
        hint.setFont(Theme.font(Font.PLAIN, 12));
        hint.setForeground(Theme.MUTED);
        footer.add(hint, BorderLayout.EAST);
        return footer;
    }

    /** Replaces the history data and re-applies the current search filter. */
    public void setAnnouncements(List<Announcement> list) {
        announcements = new ArrayList<>(list);
        announcements.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed());
        applyFilter();
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        visible = new ArrayList<>();
        for (Announcement a : announcements) {
            if (query.isEmpty()
                    || a.getTitle().toLowerCase().contains(query)
                    || a.getMessage().toLowerCase().contains(query)) {
                visible.add(a);
            }
        }

        model.setRowCount(0);
        long now = System.currentTimeMillis();
        for (Announcement a : visible) {
            model.addRow(new Object[]{
                    a.getTitle(),
                    a.getCreatedAtText(),
                    a.getDuration() + (a.isActive(now) ? "" : " (expired)")
            });
        }
        countLabel.setText(visible.size() + " announcement(s)");
        updateButtons();
    }

    private void updateButtons() {
        detailsButton.setEnabled(table.getSelectedRow() >= 0);
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visible.size()) {
            return;
        }
        onOpen.accept(visible.get(row));
    }
}
