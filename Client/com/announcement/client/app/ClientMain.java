/*
- ClientMain.java
- Entry point of the Client application.
 *
- Usage:  java -cp out com.announcement.client.app.ClientMain
 */
package com.announcement.client.app; // Puts this file inside the client app folder.

import com.announcement.client.ui.ClientFrame; // Brings in the main Client window.

import javax.swing.SwingUtilities; // Helper for safely launching Swing UI code on the UI thread.
import javax.swing.UIManager; // Controls the overall visual style (Look and Feel) of the app.

public class ClientMain { // Starting class that launches the Client desktop app.

    public static void main(String[] args) { // Program entry point run by Java.
        try { // Safely tries to match the operating system's native window look.
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); // Applies Windows/system styling.
        } catch (Exception ignored) { // If that fails for any reason...
            // Fall back to the default Swing look and feel. // ...keep Java's built-in UI appearance instead.
        }
        SwingUtilities.invokeLater(() -> new ClientFrame().setVisible(true)); // Creates and shows the Client window on the UI thread.
    }
}