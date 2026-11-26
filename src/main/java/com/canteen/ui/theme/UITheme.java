package com.canteen.ui.theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Modern Dark Restaurant Design System for Campus Canteen.
 * Inspired by high-end dark restaurant applications:
 * - Charcoal & slate backgrounds (#121214 to #1E1E24)
 * - Warm yellow accent (#FFC93C) for buttons, prices, and highlights
 * - Soft white text (#F5F5F7) and muted gray (#9A9AA2)
 * - Java2D rounded corners, smooth hover effects, custom drawn icons (no broken emojis)
 */
public final class UITheme {

    // === Color Palette ===
    public static final Color BG_DARKEST = new Color(0x12, 0x12, 0x14);   // #121214 Deepest charcoal
    public static final Color BG_DARK = new Color(0x18, 0x18, 0x1B);      // #18181B Primary window background
    public static final Color BG_PANEL = new Color(0x1E, 0x1E, 0x24);     // #1E1E24 Navbars and headers
    public static final Color CARD_BG = new Color(0x24, 0x24, 0x2C);      // #24242C Card surface
    public static final Color CARD_HOVER = new Color(0x2C, 0x2C, 0x36);   // #2C2C36 Hovered card
    public static final Color INPUT_BG = new Color(0x1E, 0x1E, 0x26);     // #1E1E26 Text inputs
    public static final Color BORDER = new Color(0x38, 0x38, 0x44);       // #383844 Subtle border
    public static final Color BORDER_LIGHT = new Color(0x48, 0x48, 0x56); // #484856 Focused/highlighted border

    // Accent Colors
    public static final Color ACCENT_YELLOW = new Color(0xFF, 0xC9, 0x3C);       // #FFC93C Warm restaurant yellow
    public static final Color ACCENT_YELLOW_HOVER = new Color(0xFF, 0xD6, 0x66); // #FFD666
    public static final Color ACCENT_YELLOW_DARK = new Color(0xE0, 0xAC, 0x25);  // #E0AC25
    public static final Color ACCENT_DARK_TEXT = new Color(0x12, 0x12, 0x14);    // Text on yellow button

    // Status Colors
    public static final Color SUCCESS = new Color(0x22, 0xC5, 0x5E);      // #22C55E Emerald green
    public static final Color SUCCESS_HOVER = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_LIGHT = new Color(0x14, 0x38, 0x22);
    public static final Color WARNING = new Color(0xF5, 0x9E, 0x0B);      // #F59E0B Amber
    public static final Color WARNING_LIGHT = new Color(0x3A, 0x2C, 0x10);
    public static final Color DANGER = new Color(0xEF, 0x44, 0x44);       // #EF4444 Red
    public static final Color DANGER_LIGHT = new Color(0x3E, 0x18, 0x18);

    // Text Colors
    public static final Color TEXT_PRIMARY = new Color(0xF5, 0xF5, 0xF7); // Soft crisp white
    public static final Color TEXT_SECONDARY = new Color(0x9A, 0x9A, 0xA2);// Muted subtitle gray
    public static final Color TEXT_MUTED = new Color(0x6E, 0x6E, 0x78);   // Darker hint gray

    // Legacy Aliases for existing code compatibility
    public static final Color PRIMARY = ACCENT_YELLOW;
    public static final Color PRIMARY_HOVER = ACCENT_YELLOW_HOVER;
    public static final Color PRIMARY_LIGHT = new Color(0x3A, 0x32, 0x18);
    public static final Color BG_LIGHT = BG_DARK;
    public static final Color SIDEBAR_BG = BG_PANEL;
    public static final Color TEXT_LIGHT = TEXT_PRIMARY;

    // === Typography ===
    public static final Font FONT_HERO = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font FONT_HEADER_LARGE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_HEADER_MEDIUM = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_HEADER_SMALL = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FONT_PRICE = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_MONO = new Font("Consolas", Font.BOLD, 14);

    private UITheme() {
    }

    public static void applySystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("Panel.background", BG_DARK);
            UIManager.put("OptionPane.background", BG_PANEL);
            UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
            UIManager.put("Button.font", FONT_BODY_BOLD);
            UIManager.put("Label.font", FONT_BODY);
            UIManager.put("Label.foreground", TEXT_PRIMARY);
            UIManager.put("TextField.font", FONT_BODY);
            UIManager.put("TextField.background", INPUT_BG);
            UIManager.put("TextField.foreground", TEXT_PRIMARY);
            UIManager.put("TextField.caretForeground", ACCENT_YELLOW);
            UIManager.put("PasswordField.background", INPUT_BG);
            UIManager.put("PasswordField.foreground", TEXT_PRIMARY);
            UIManager.put("PasswordField.caretForeground", ACCENT_YELLOW);
            UIManager.put("Table.background", CARD_BG);
            UIManager.put("Table.foreground", TEXT_PRIMARY);
            UIManager.put("Table.gridColor", BORDER);
            UIManager.put("Table.selectionBackground", new Color(0x38, 0x38, 0x48));
            UIManager.put("Table.selectionForeground", ACCENT_YELLOW);
            UIManager.put("TableHeader.background", BG_PANEL);
            UIManager.put("TableHeader.foreground", ACCENT_YELLOW);
            UIManager.put("TableHeader.font", FONT_HEADER_SMALL);
        } catch (Exception ignored) {
        }
    }

    public static void setupAntialiasing(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    // === Custom UI Components ===

    /**
     * Primary restaurant warm yellow button.
     */
    public static class YellowButton extends JButton {
        private int cornerRadius = 12;

        public YellowButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(ACCENT_DARK_TEXT);
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 20, 10, 20));
        }

        public void setCornerRadius(int radius) {
            this.cornerRadius = radius;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            if (!isEnabled()) {
                g2.setColor(new Color(0x40, 0x3E, 0x38));
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, cornerRadius, cornerRadius));
                g2.dispose();
                super.paintComponent(g);
                return;
            }

            Color baseColor;
            if (getModel().isPressed()) {
                baseColor = ACCENT_YELLOW_DARK;
            } else if (getModel().isRollover()) {
                baseColor = ACCENT_YELLOW_HOVER;
            } else {
                baseColor = ACCENT_YELLOW;
            }

            g2.setColor(baseColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, cornerRadius, cornerRadius));
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * Dark secondary button or ghost button.
     */
    public static class DarkButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private final Color textColor;
        private int cornerRadius = 12;

        public DarkButton(String text) {
            this(text, CARD_BG, CARD_HOVER, TEXT_PRIMARY);
        }

        public DarkButton(String text, Color normalBg, Color hoverBg, Color textColor) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.textColor = textColor;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(textColor);
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));
        }

        public void setCornerRadius(int radius) {
            this.cornerRadius = radius;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            Color bg;
            if (!isEnabled()) {
                bg = new Color(0x1E, 0x1E, 0x22);
            } else if (getModel().isPressed()) {
                bg = hoverBg.darker();
            } else if (getModel().isRollover()) {
                bg = hoverBg;
            } else {
                bg = normalBg;
            }

            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, cornerRadius, cornerRadius));
            g2.setColor(BORDER);
            g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, cornerRadius, cornerRadius));
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * RoundedButton for backwards compatibility with existing UI views.
     */
    public static class RoundedButton extends JButton {
        private Color normalColor;
        private Color hoverColor;
        private int cornerRadius = 12;

        public RoundedButton(String text, Color normalColor, Color hoverColor, Color textColor) {
            super(text);
            this.normalColor = normalColor;
            this.hoverColor = hoverColor;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(textColor);
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));
        }

        public RoundedButton(String text) {
            this(text, ACCENT_YELLOW, ACCENT_YELLOW_HOVER, ACCENT_DARK_TEXT);
        }

        public void setCornerRadius(int radius) {
            this.cornerRadius = radius;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            if (!isEnabled()) {
                g2.setColor(new Color(0x28, 0x28, 0x30));
            } else if (getModel().isPressed()) {
                g2.setColor(hoverColor.darker());
            } else if (getModel().isRollover()) {
                g2.setColor(hoverColor);
            } else {
                g2.setColor(normalColor);
            }

            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, cornerRadius, cornerRadius));
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * Pixel-perfect quantity button drawing [-] and [+] via Java2D lines.
     * Guaranteed NO squares, NO broken fonts, high DPI antialiasing.
     */
    public static class QtyButton extends JButton {
        private final boolean isPlus;

        public QtyButton(boolean isPlus) {
            this.isPlus = isPlus;
            setPreferredSize(new Dimension(28, 28));
            setMinimumSize(new Dimension(28, 28));
            setMaximumSize(new Dimension(28, 28));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            Color circleBg;
            Color iconColor;

            if (!isEnabled()) {
                circleBg = new Color(0x24, 0x24, 0x2A);
                iconColor = new Color(0x55, 0x55, 0x60);
            } else if (getModel().isPressed()) {
                circleBg = ACCENT_YELLOW_DARK;
                iconColor = ACCENT_DARK_TEXT;
            } else if (getModel().isRollover()) {
                circleBg = ACCENT_YELLOW;
                iconColor = ACCENT_DARK_TEXT;
            } else {
                circleBg = new Color(0x32, 0x32, 0x3C);
                iconColor = TEXT_PRIMARY;
            }

            g2.setColor(circleBg);
            g2.fillOval(2, 2, w - 4, h - 4);

            g2.setColor(BORDER_LIGHT);
            g2.drawOval(2, 2, w - 4, h - 4);

            // Draw line(s) for - or +
            g2.setColor(iconColor);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int cx = w / 2;
            int cy = h / 2;
            int len = 4;

            // Horizontal line (both - and + have this)
            g2.drawLine(cx - len, cy, cx + len, cy);

            // Vertical line for + only
            if (isPlus) {
                g2.drawLine(cx, cy - len, cx, cy + len);
            }

            g2.dispose();
        }
    }

    /**
     * CardPanel with dark background, rounded corners and subtle border.
     */
    public static class CardPanel extends JPanel {
        private int cornerRadius = 16;
        private Color borderColor = BORDER;

        public CardPanel() {
            this(16);
        }

        public CardPanel(int cornerRadius) {
            this.cornerRadius = cornerRadius;
            setOpaque(false);
            setBackground(CARD_BG);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, cornerRadius, cornerRadius));

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, cornerRadius, cornerRadius));
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Category chip toggle button (e.g. "All", "Breakfast", "Meals").
     */
    public static class CategoryChip extends JButton {
        private boolean selected = false;

        public CategoryChip(String label, boolean isSelected) {
            super(label);
            this.selected = isSelected;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 16, 8, 16));
        }

        public void setSelectedState(boolean selected) {
            this.selected = selected;
            repaint();
        }

        public boolean isSelectedState() {
            return selected;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            int w = getWidth();
            int h = getHeight();

            if (selected) {
                g2.setColor(ACCENT_YELLOW);
                setForeground(ACCENT_DARK_TEXT);
            } else if (getModel().isRollover()) {
                g2.setColor(CARD_HOVER);
                setForeground(TEXT_PRIMARY);
            } else {
                g2.setColor(CARD_BG);
                setForeground(TEXT_SECONDARY);
            }

            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 20, 20));
            g2.setColor(selected ? ACCENT_YELLOW_HOVER : BORDER);
            g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 20, 20));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Navigation tab button with active yellow underline indicator.
     */
    public static class NavTabButton extends JButton {
        private boolean active;

        public NavTabButton(String text, boolean active) {
            super(text);
            this.active = active;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(FONT_HEADER_SMALL);
            setForeground(active ? ACCENT_YELLOW : TEXT_SECONDARY);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 16, 12, 16));
        }

        public void setActive(boolean active) {
            this.active = active;
            setForeground(active ? ACCENT_YELLOW : TEXT_SECONDARY);
            repaint();
        }

        public boolean isActive() {
            return active;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (active) {
                Graphics2D g2 = (Graphics2D) g.create();
                setupAntialiasing(g2);
                g2.setColor(ACCENT_YELLOW);
                int underlineHeight = 3;
                g2.fillRoundRect(8, getHeight() - underlineHeight, getWidth() - 16, underlineHeight, 3, 3);
                g2.dispose();
            }
        }
    }

    /**
     * Dark Modern Text Field with subtle rounded corners and yellow focus border.
     */
    public static class ModernTextField extends JTextField {
        private final int cornerRadius = 10;

        public ModernTextField() {
            this("");
        }

        public ModernTextField(String text) {
            super(text);
            setOpaque(false);
            setBackground(INPUT_BG);
            setForeground(TEXT_PRIMARY);
            setCaretColor(ACCENT_YELLOW);
            setFont(FONT_BODY);
            setBorder(new EmptyBorder(8, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, cornerRadius, cornerRadius));

            g2.setColor(hasFocus() ? ACCENT_YELLOW : BORDER);
            g2.setStroke(new BasicStroke(hasFocus() ? 1.5f : 1.0f));
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, cornerRadius, cornerRadius));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Dark Modern Password Field.
     */
    public static class ModernPasswordField extends JPasswordField {
        private final int cornerRadius = 10;

        public ModernPasswordField() {
            this("");
        }

        public ModernPasswordField(String text) {
            super(text);
            setOpaque(false);
            setBackground(INPUT_BG);
            setForeground(TEXT_PRIMARY);
            setCaretColor(ACCENT_YELLOW);
            setFont(FONT_BODY);
            setBorder(new EmptyBorder(8, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);

            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, cornerRadius, cornerRadius));

            g2.setColor(hasFocus() ? ACCENT_YELLOW : BORDER);
            g2.setStroke(new BasicStroke(hasFocus() ? 1.5f : 1.0f));
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, cornerRadius, cornerRadius));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Pill-shaped badge for displaying order/payment statuses in dark theme.
     */
    public static class BadgeLabel extends JLabel {
        private Color bgColor;
        private Color fgColor;

        public BadgeLabel(String text, String statusType) {
            super(text, SwingConstants.CENTER);
            setFont(FONT_SMALL_BOLD);
            setStatusType(statusType);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        public void setStatusType(String status) {
            if (status == null) status = "";
            switch (status.toUpperCase()) {
                case "PLACED":
                    bgColor = new Color(0x1B, 0x30, 0x48);
                    fgColor = new Color(0x60, 0xA5, 0xFA);
                    break;
                case "PREPARING":
                    bgColor = WARNING_LIGHT;
                    fgColor = WARNING;
                    break;
                case "READY":
                case "SUCCESS":
                    bgColor = SUCCESS_LIGHT;
                    fgColor = SUCCESS;
                    break;
                case "COLLECTED":
                    bgColor = new Color(0x28, 0x28, 0x32);
                    fgColor = TEXT_SECONDARY;
                    break;
                case "CANCELLED":
                case "FAILED":
                    bgColor = DANGER_LIGHT;
                    fgColor = DANGER;
                    break;
                default:
                    bgColor = CARD_BG;
                    fgColor = TEXT_PRIMARY;
                    break;
            }
            setForeground(fgColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);
            g2.setColor(bgColor != null ? bgColor : CARD_BG);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Sleek dark scrollbar UI.
     */
    public static class DarkScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            this.thumbColor = new Color(0x40, 0x40, 0x4E);
            this.trackColor = BG_DARK;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createZeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createZeroButton();
        }

        private JButton createZeroButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            setupAntialiasing(g2);
            g2.setColor(isThumbRollover() ? new Color(0x55, 0x55, 0x66) : thumbColor);
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2, thumbBounds.width - 4, thumbBounds.height - 4, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(trackColor);
            g2.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
            g2.dispose();
        }
    }
}
