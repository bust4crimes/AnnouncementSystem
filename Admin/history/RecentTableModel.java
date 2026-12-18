/*
 * RecentTableModel.java
 * Table model for the Admin announcement history.
 */
package com.announcement.admin.history;

import com.announcement.admin.model.Announcement;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class RecentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Date & Time", "Title", "Duration"};

    private List<Announcement> announcements = new ArrayList<>();

    public void setAnnouncements(List<Announcement> list) {
        announcements = new ArrayList<>(list);
        fireTableDataChanged();
    }

    public Announcement getAnnouncementAt(int row) {
        if (row < 0 || row >= announcements.size()) {
            return null;
        }
        return announcements.get(row);
    }

    @Override
    public int getRowCount() {
        return announcements.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Announcement a = announcements.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return a.getCreatedAtText();
            case 1:
                return a.getTitle();
            case 2:
                return a.getDuration()
                        + (a.isActive(System.currentTimeMillis()) ? "" : " (expired)");
            default:
                return "";
        }
    }
}
