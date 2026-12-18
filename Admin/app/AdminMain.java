/*
 * AdminMain.java
 * Entry point of the Admin application.
 *
 * Usage:  java -cp out com.announcement.admin.app.AdminMain
 */
package com.announcement.admin.app;

import com.announcement.admin.ui.AdminFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class AdminMain {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the default Swing look and feel.
        }
        SwingUtilities.invokeLater(() -> new AdminFrame().setVisible(true));
    }
}
