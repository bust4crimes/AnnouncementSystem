/*
 * ClientMain.java
 * Entry point of the Client application.
 *
 * Usage:  java -cp out com.announcement.client.app.ClientMain
 */
package com.announcement.client.app;

import com.announcement.client.ui.ClientFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class ClientMain {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the default Swing look and feel.
        }
        SwingUtilities.invokeLater(() -> new ClientFrame().setVisible(true));
    }
}
