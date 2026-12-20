/*
- Theme.java
- Shared colours, fonts and small component factories for the Client UI.
 */
package com.announcement.client.ui; // Puts this file inside the client UI folder.

import javax.swing.BorderFactory; // Helper for combining borders.
import javax.swing.Icon; // Interface for small images/icons used on labels.
import javax.swing.ImageIcon; // Wraps a drawn image so Swing labels can show it.
import javax.swing.JButton; // Clickable button widget.
import javax.swing.JLabel; // Text label widget.
import javax.swing.JPanel; // Container for grouping UI elements.
import javax.swing.JTextField; // Single-line text input box.
import javax.swing.border.EmptyBorder; // Adds invisible inner padding.
import javax.swing.border.LineBorder; // Draws a solid colored outline around a component.
import java.awt.Color; // RGB/hex color values.
import java.awt.Cursor; // Controls mouse pointer shapes (like a hand icon).
import java.awt.Font; // Stores text font family, style, and size.
import java.awt.FontMetrics; // Measures text width and height for centering.
import java.awt.Graphics2D; // 2D drawing canvas for custom icons.
import java.awt.RenderingHints; // Smooths edges and text during drawing.
import java.awt.image.BufferedImage; // In-memory image used to generate the logo icon.

public final class Theme { // Utility class holding the Client's shared colors, fonts, and styled widgets.

    // Shared colour palette
    public static final Color NAVY = new Color(0x172F5F); // Dark navy sidebar background.
    public static final Color PRIMARY = new Color(0x2563EB); // Main blue for primary buttons and badges.
    public static final Color SECONDARY = new Color(0x3B82F6); // Accent blue used for the app logo badge.
    public static final Color PALE_BLUE = new Color(0xEAF1FF); // Soft blue tint for hover states and pills.
    public static final Color BACKGROUND = new Color(0xE5E7EB); // Light grey window background.
    public static final Color CARD = Color.WHITE; // Crisp white card surface.
    public static final Color TEXT = new Color(0x172554); // Dark navy-slate text for strong readability.
    public static final Color MUTED = new Color(0x64748B); // Muted grey for subtitles and hints.
    public static final Color ONLINE = new Color(0x22C55E); // Green for connected status.
    public static final Color WARNING = new Color(0xF59E0B); // Amber for connecting/warning states.
    public static final Color ERROR = new Color(0xDC2626); // Red for errors and disconnected status.
    public static final Color BORDER = new Color(0x94A3B8); // Visible slate border around cards.

    private static final String FONT_FAMILY = "Segoe UI"; // Clean default UI font family.

    private Theme() { // Private constructor so no one creates a `Theme` instance.
        // Utility class - prevent instantiation. // All members are static helpers.
    }

    public static Font font(int style, int size) { // Builds a font using the shared family, style, and size.
        return new Font(FONT_FAMILY, style, size); // Returns the configured `Font`.
    }

    public static JButton primaryButton(String text) { // Creates a solid blue action button.
        JButton button = new JButton(text); // Button with the given label.
        button.setFont(font(Font.BOLD, 14)); // Bold 14pt text.
        button.setForeground(Color.WHITE); // White text.
        button.setBackground(PRIMARY); // Primary blue fill.
        button.setOpaque(true); // Ensures background color paints.
        button.setContentAreaFilled(true); // Fills the button interior.
        button.setBorderPainted(false); // No default system border.
        button.setFocusPainted(false); // Hides dotted focus box.
        button.setBorder(new EmptyBorder(10, 18, 10, 18)); // Comfortable button padding.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Hand cursor on hover.
        return button; // Returns the styled button.
    }

    public static JButton secondaryButton(String text) { // Creates a soft pale-blue secondary button.
        JButton button = new JButton(text); // Button with the given label.
        button.setFont(font(Font.BOLD, 14)); // Bold 14pt text.
        button.setForeground(PRIMARY); // Blue text color.
        button.setBackground(PALE_BLUE); // Soft blue background.
        button.setOpaque(true); // Ensures background color paints.
        button.setContentAreaFilled(true); // Fills the button interior.
        button.setBorderPainted(false); // No default system border.
        button.setFocusPainted(false); // Hides dotted focus box.
        button.setBorder(new EmptyBorder(10, 18, 10, 18)); // Comfortable button padding.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Hand cursor on hover.
        return button; // Returns the styled button.
    }

    public static JButton sidebarButton(String text) { // Creates a full-width navigation button for the dark sidebar.
        JButton button = new JButton(text); // Button with the tab name.
        button.setFont(font(Font.PLAIN, 14)); // Normal 14pt text.
        button.setForeground(new Color(0xC7D2FE)); // Soft light-indigo label.
        button.setBackground(NAVY); // Matches the navy sidebar.
        button.setOpaque(true); // Ensures background color paints.
        button.setContentAreaFilled(true); // Fills the button interior.
        button.setBorderPainted(false); // Flat look inside the sidebar.
        button.setFocusPainted(false); // Hides dotted focus box.
        button.setHorizontalAlignment(JButton.LEFT); // Left-aligns text with the sidebar.
        button.setBorder(new EmptyBorder(10, 14, 10, 14)); // Inner padding.
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // Hand cursor on hover.
        button.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 42)); // Stretches horizontally, caps height at 42px.
        button.setAlignmentX(JButton.LEFT_ALIGNMENT); // Aligns cleanly inside `BoxLayout`.
        return button; // Returns the sidebar button.
    }

    public static void styleField(JTextField field) { // Applies consistent borders, padding, and colors to a text field.
        field.setFont(font(Font.PLAIN, 14)); // 14pt readable input font.
        field.setForeground(TEXT); // Dark text color.
        field.setBackground(Color.WHITE); // White input surface.
        field.setCaretColor(TEXT); // Matches cursor color to text.
        field.setBorder(BorderFactory.createCompoundBorder( // Combines outline and inner padding.
                new LineBorder(new Color(0xC4C9D2), 1, true), // Subtle rounded input border.
                new EmptyBorder(8, 10, 8, 10))); // Padding around typed text.
    }

    public static JPanel cardPanel() { // Creates a white card container with a visible border and padding.
        JPanel panel = new JPanel(); // Container panel.
        panel.setBackground(CARD); // White card fill.
        panel.setBorder(BorderFactory.createCompoundBorder( // Combines outer border and inner padding.
                new LineBorder(BORDER, 1, true), // Visible rounded border.
                new EmptyBorder(20, 20, 20, 20))); // 20px inner breathing room.
        return panel; // Returns the card panel.
    }

    public static Icon logoIcon(int size) { // Draws a rounded blue square containing a centered white "A".
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB); // Transparent square canvas.
        Graphics2D g = image.createGraphics(); // Gets the 2D drawing context.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // Smooths shapes.
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, // Smooths the letter edges.
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON); // Enables text antialiasing.
        g.setColor(SECONDARY); // Accent blue badge color.
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3); // Draws the rounded square.
        g.setColor(Color.WHITE); // White foreground for the letter.
        g.setFont(font(Font.BOLD, size / 2)); // Bold letter sized to half the icon.
        FontMetrics fm = g.getFontMetrics(); // Measures exact text bounds.
        String letter = "A"; // Brand monogram.
        g.drawString(letter, // Draws the centered "A".
                (size - fm.stringWidth(letter)) / 2, // Horizontal center.
                (size - fm.getHeight()) / 2 + fm.getAscent()); // Vertical baseline center.
        g.dispose(); // Releases graphics resources.
        return new ImageIcon(image); // Wraps the finished image as an `Icon`.
    }

    public static String escapeHtml(String text) { // Escapes special characters so HTML labels stay safe and keep line breaks.
        if (text == null) { // Handles missing text safely.
            return ""; // Empty string instead of null.
        }
        return text.replace("&", "&amp;") // Escapes ampersands first.
                .replace("<", "&lt;") // Prevents raw HTML tags.
                .replace(">", "&gt;") // Prevents closing tags.
                .replace("\n", "<br>"); // Converts newlines into HTML line breaks.
    }

    public static JLabel mutedLabel(String text) { // Creates a small grey helper/hint label.
        JLabel label = new JLabel(text); // Label with the hint text.
        label.setFont(font(Font.PLAIN, 12)); // Compact 12pt font.
        label.setForeground(MUTED); // Muted grey color.
        return label; // Returns the helper label.
    }
}