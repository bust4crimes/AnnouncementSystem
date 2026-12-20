/*
- AdminMain.java
- Entry point of the Admin application.
 *
- Usage:  java -cp out com.announcement.admin.app.AdminMain
 */
package com.announcement.admin.app; // Tells Java which folder/package this file belongs to.

import com.announcement.admin.ui.AdminFrame; // Brings in the main Admin window so we can open it.

import javax.swing.SwingUtilities; // Helper tool for safely starting Swing windows.
import javax.swing.UIManager; // Controls how buttons, boxes, and windows look.

public class AdminMain { // The main starting class for the Admin app.

    public static void main(String[] args) { // The first code Java runs when the app starts.
        try { // Tries to apply the computer's normal window style.
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); // Matches the app's look to your OS (like Windows).
        } catch (Exception ignored) { // If that style fails to load, don't crash the app.
            // Fall back to the default Swing look and feel.
        } // Ends the style setup.
        SwingUtilities.invokeLater(() -> new AdminFrame().setVisible(true)); // Opens the main Admin window safely on the screen thread.
    } // Ends the main method.
} // Ends the AdminMain class.