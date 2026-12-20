/*
- RecentTableModel.java
- Table model for the Admin announcement history.
 */
package com.announcement.admin.history; // Puts this file inside the admin history folder.

import com.announcement.admin.model.Announcement; // Brings in the Announcement data class.

import javax.swing.table.AbstractTableModel; // Base class that supplies rows and columns to a Swing JTable.
import java.util.ArrayList; // Resizable list used to store announcements.
import java.util.List; // Ordered list type.

public class RecentTableModel extends AbstractTableModel { // Supplies the rows and columns for the Admin history table.

    private static final String[] COLUMNS = {"Date & Time", "Title", "Duration"}; // Column headers shown at the top of the table.

    private List<Announcement> announcements = new ArrayList<>(); // Current list of announcements shown in the table.

    public void setAnnouncements(List<Announcement> list) { // Replaces the table data with a fresh list.
        announcements = new ArrayList<>(list); // Copies the list so outside edits don't surprise the table.
        fireTableDataChanged(); // Tells the table to redraw itself with the new rows.
    }

    public Announcement getAnnouncementAt(int row) { // Finds the announcement belonging to a clicked row.
        if (row < 0 || row >= announcements.size()) { // Checks that the row index is inside valid bounds.
            return null; // Returns nothing if no valid row is selected.
        }
        return announcements.get(row); // Returns the matching announcement.
    }

    @Override
    public int getRowCount() { // Tells the table how many rows to display.
        return announcements.size(); // One row per announcement.
    }

    @Override
    public int getColumnCount() { // Tells the table how many columns to display.
        return COLUMNS.length; // Always 3 columns.
    }

    @Override
    public String getColumnName(int column) { // Returns the header text for a given column.
        return COLUMNS[column]; // Matches "Date & Time", "Title", or "Duration".
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) { // Returns the cell text for a specific row and column.
        Announcement a = announcements.get(rowIndex); // Grabs the announcement for this row.
        switch (columnIndex) { // Chooses which field to show based on the column.
            case 0:
                return a.getCreatedAtText(); // Column 0: formatted date and time when posted.
            case 1:
                return a.getTitle(); // Column 1: announcement headline.
            case 2:
                return a.getDuration() // Column 2: chosen duration...
                        + (a.isActive(System.currentTimeMillis()) ? "" : " (expired)"); // ...plus "(expired)" if its time is up.
            default:
                return ""; // Safe fallback if an unknown column index is ever asked for.
        }
    }
}