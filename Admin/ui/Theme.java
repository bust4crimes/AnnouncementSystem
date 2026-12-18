/*
 * Theme.java
 * Shared colours, fonts and small component factories for the Admin UI.
 */
package com.announcement.admin.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class Theme {

    // Shared colour palette
    public static final Color NAVY = new Color(0x172F5F);
    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color SECONDARY = new Color(0x3B82F6);
    public static final Color PALE_BLUE = new Color(0xEAF1FF);
    public static final Color BACKGROUND = new Color(0xF5F8FF);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x172554);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color ONLINE = new Color(0x22C55E);
    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color ERROR = new Color(0xDC2626);
    public static final Color BORDER = new Color(0xE2E8F0);

    private static final String FONT_FAMILY = "Segoe UI";

    private Theme() {
        // Utility class - prevent instantiation.
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    /** Solid primary action button. */
    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 18, 10, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Light secondary button. */
    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(PRIMARY);
        button.setBackground(PALE_BLUE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 18, 10, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Navigation button used inside the dark sidebar. */
    public static JButton sidebarButton(String text) {
        JButton button = new JButton(text);
        button.setFont(font(Font.PLAIN, 14));
        button.setForeground(new Color(0xC7D2FE));
        button.setBackground(NAVY);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBorder(new EmptyBorder(10, 14, 10, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 42));
        button.setAlignmentX(JButton.LEFT_ALIGNMENT);
        return button;
    }

    /** Standard text field styling. */
    public static void styleField(JTextField field) {
        field.setFont(font(Font.PLAIN, 14));
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCBD5E1), 1, true),
                new EmptyBorder(8, 10, 8, 10)));
    }

    /** White card panel with padding and a light border. */
    public static JPanel cardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(20, 20, 20, 20)));
        return panel;
    }

    /** Small circular logo icon with a white letter A. */
    public static Icon logoIcon(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(SECONDARY);
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        g.setColor(Color.WHITE);
        g.setFont(font(Font.BOLD, size / 2));
        FontMetrics fm = g.getFontMetrics();
        String letter = "A";
        g.drawString(letter,
                (size - fm.stringWidth(letter)) / 2,
                (size - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
        return new ImageIcon(image);
    }

    /** Escapes text so it can safely be placed inside simple HTML labels. */
    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    /** Creates a muted small label. */
    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }
}
