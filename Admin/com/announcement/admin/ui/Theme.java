/*
- Theme.java
- Shared colours, fonts and small component factories for the Admin UI.
 */
package com.announcement.admin.ui; // Puts this file inside the admin UI folder.

import javax.swing.BorderFactory; // Helper for combining borders.
import javax.swing.Icon; // Generic icon interface for Swing labels.
import javax.swing.ImageIcon; // Wraps a drawn image so it can be used as an icon.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text or icon label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JTextField; // Single-line text input box.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import javax.swing.border.LineBorder; // Draws a thin outline around a component.
import java.awt.Color; // Represents RGB/hex colors.
import java.awt.Cursor; // Controls mouse pointer shapes (like a hand on hover).
import java.awt.Font; // Stores typeface, style, and size.
import java.awt.FontMetrics; // Measures text width and height for centering.
import java.awt.Graphics2D; // 2D drawing canvas for custom icons.
import java.awt.RenderingHints; // Smooths edges and text when drawing icons.
import java.awt.image.BufferedImage; // In-memory image buffer used to build the logo icon.

public final class Theme { // Central styling helper holding colors, fonts, and pre-styled UI widgets.

    // Shared colour palette
    public static final Color NAVY = new Color(0x172F5F); // Dark navy used for the sidebar.
    public static final Color PRIMARY = new Color(0x2563EB); // Main blue for primary buttons and accents.
    public static final Color SECONDARY = new Color(0x3B82F6); // Lighter blue used in the app logo.
    public static final Color PALE_BLUE = new Color(0xEAF1FF); // Soft blue tint for secondary buttons and highlights.
    public static final Color BACKGROUND = new Color(0xE5E7EB); // Light slate-grey window background.
    public static final Color CARD = Color.WHITE; // Crisp white surface for cards and panels.
    public static final Color TEXT = new Color(0x172554); // Deep navy-slate for main readable text.
    public static final Color MUTED = new Color(0x64748B); // Muted grey for subtitles, hints, and timestamps.
    public static final Color ONLINE = new Color(0x22C55E); // Green indicator color.
    public static final Color WARNING = new Color(0xF59E0B); // Amber warning color.
    public static final Color ERROR = new Color(0xDC2626); // Red color for errors and validation messages.
    public static final Color BORDER = new Color(0x94A3B8); // Visible slate outline for cards and boxes.

    private static final String FONT_FAMILY = "Segoe UI"; // Clean default desktop font family.

    private Theme() { // Private constructor so nobody instantiates Theme directly.
        // Utility class - prevent instantiation. // Reminder that all members are static constants/helpers.
    }

    public static Font font(int style, int size) { // Creates a Segoe UI font with the requested style and size.
        return new Font(FONT_FAMILY, style, size); // Returns the new Font object.
    }

    /** Solid primary action button. */
    public static JButton primaryButton(String text) { // Builds a bold blue main action button.
        JButton button = new JButton(text); // Creates the button with its label.
        button.setFont(font(Font.BOLD, 14)); // Bold 14pt button text.
        button.setForeground(Color.WHITE); // White text for high contrast.
        button.setBackground(PRIMARY); // Solid primary blue fill.
        button.setOpaque(true); // Ensures background color paints solidly.
        button.setContentAreaFilled(true); // Fills the button area.
        button.setBorderPainted(false); // No default OS border around the button.
        button.setFocusPainted(false); // Hides the dotted focus ring.
        button.setBorder(new EmptyBorder(10, 18, 10, 18)); // Comfortable inner padding.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Shows a pointer hand on hover.
        return button; // Returns the styled button.
    }

    /** Light secondary button. */
    public static JButton secondaryButton(String text) { // Builds a soft pale-blue secondary action button.
        JButton button = new JButton(text); // Creates the button with its label.
        button.setFont(font(Font.BOLD, 14)); // Bold 14pt button text.
        button.setForeground(PRIMARY); // Blue text matching the primary accent.
        button.setBackground(PALE_BLUE); // Light blue background fill.
        button.setOpaque(true); // Paints the background solidly.
        button.setContentAreaFilled(true); // Fills the button area.
        button.setBorderPainted(false); // Removes default border.
        button.setFocusPainted(false); // Hides focus ring.
        button.setBorder(new EmptyBorder(10, 18, 10, 18)); // Comfortable inner padding.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Shows a pointer hand on hover.
        return button; // Returns the styled button.
    }

    /** Navigation button used inside the dark sidebar. */
    public static JButton sidebarButton(String text) { // Builds a left-aligned button for the navy sidebar.
        JButton button = new JButton(text); // Creates the sidebar button.
        button.setFont(font(Font.PLAIN, 14)); // Clean 14pt navigation text.
        button.setForeground(new Color(0xC7D2FE)); // Soft light-indigo text.
        button.setBackground(NAVY); // Matches the sidebar background by default.
        button.setOpaque(true); // Paints background solidly when selected.
        button.setContentAreaFilled(true); // Fills the button area.
        button.setBorderPainted(false); // Removes default border.
        button.setFocusPainted(false); // Hides focus ring.
        button.setHorizontalAlignment(JButton.LEFT); // Aligns text to the left edge.
        button.setBorder(new EmptyBorder(10, 14, 10, 14)); // Comfortable padding inside the menu item.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Hand cursor on hover.
        button.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 42)); // Full sidebar width, 42px tall.
        button.setAlignmentX(JButton.LEFT_ALIGNMENT); // Aligns cleanly inside vertical BoxLayout.
        return button; // Returns the sidebar button.
    }

    /** Standard text field styling. */
    public static void styleField(JTextField field) { // Applies consistent look and padding to text inputs.
        field.setFont(font(Font.PLAIN, 14)); // Normal 14pt input text.
        field.setForeground(TEXT); // Dark text color.
        field.setBackground(Color.WHITE); // White input box.
        field.setCaretColor(TEXT); // Matches cursor color to text.
        field.setBorder(BorderFactory.createCompoundBorder( // Combines outline and inner padding.
                new LineBorder(new Color(0xC4C9D2), 1, true), // Soft rounded grey border.
                new EmptyBorder(8, 10, 8, 10))); // Breathing room around typed text.
    }

    /** White card panel with padding and a light border. */
    public static JPanel cardPanel() { // Creates a standard white card container with a visible border.
        JPanel panel = new JPanel(); // New panel instance.
        panel.setBackground(CARD); // White card surface.
        panel.setBorder(BorderFactory.createCompoundBorder( // Combines outer border and inner padding.
                new LineBorder(new Color(0x94, 0xA3, 0xB8),1, true), // 1px rounded slate border.
                new EmptyBorder(20, 20, 20, 20))); // 20px padding inside the card.
        return panel; // Returns the styled card panel.
    }

    /** Small circular logo icon with a white letter A. */
    public static Icon logoIcon(int size) { // Draws a rounded blue square badge containing a white "A".
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB); // Transparent image buffer.
        Graphics2D g = image.createGraphics(); // Gets drawing tools for the image.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // Smooths rounded corners.
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, // Smooths the letter "A".
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON); // Enables anti-aliased text.
        g.setColor(SECONDARY); // Blue badge fill.
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3); // Draws the rounded badge shape.
        g.setColor(Color.WHITE); // White letter color.
        g.setFont(font(Font.BOLD, size / 2)); // Bold letter scaled to half the icon size.
        FontMetrics fm = g.getFontMetrics(); // Measures text dimensions for centering.
        String letter = "A"; // Badge monogram.
        g.drawString(letter, // Draws the "A" centered horizontally and vertically.
                (size - fm.stringWidth(letter)) / 2, // Horizontal center offset.
                (size - fm.getHeight()) / 2 + fm.getAscent()); // Vertical baseline offset.
        g.dispose(); // Frees graphics resources.
        return new ImageIcon(image); // Wraps the finished badge as a Swing Icon.
    }

    /** Escapes text so it can safely be placed inside simple HTML labels. */
    public static String escapeHtml(String text) { // Converts special characters and newlines into safe HTML.
        if (text == null) { // Handles missing text safely.
            return ""; // Returns an empty string instead of null.
        }
        return text.replace("&", "&amp;") // Escapes ampersands first so we don't double-escape.
                .replace("<", "&lt;") // Prevents HTML tag injection.
                .replace(">", "&gt;") // Closes escaped tags safely.
                .replace("\n", "<br>"); // Turns line breaks into HTML line breaks.
    }

    /** Creates a muted small label. */
    public static JLabel mutedLabel(String text) { // Builds a compact grey helper/status label.
        JLabel label = new JLabel(text); // Creates the label.
        label.setFont(font(Font.PLAIN, 12)); // Small 12pt font.
        label.setForeground(MUTED); // Muted slate-grey color.
        return label; // Returns the muted label.
    }
}