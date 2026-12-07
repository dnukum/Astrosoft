package app.astrosoft.ui.comp.modern;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/**
 * Modern rounded button with antialiased rendering, subtle depth gradients,
 * interactive hover/press states, and zero Look & Feel boxiness.
 */
public class ModernButton extends JButton {

    public enum Style {
        PRIMARY,
        SECONDARY
    }

    private Style style;
    private Color primaryColor;
    private int cornerRadius = 10;
    private boolean isHovered = false;
    private boolean isPressed = false;
    private Color secBg;
    private Color secHoverBg;
    private Color secPressedBg;
    private Color secBorder;
    private Color secText;
    private boolean secDrawBorder = true;

    public ModernButton(String text, Style style, Color primaryColor) {
        super(text);
        this.style = style;
        this.primaryColor = (primaryColor != null) ? primaryColor : new Color(25, 118, 210);

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setFocusable(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        if (style == Style.PRIMARY) {
            setFont(app.astrosoft.ui.util.UIUtil.getFont(Font.BOLD, 12));
            setForeground(Color.WHITE);
        } else {
            setFont(app.astrosoft.ui.util.UIUtil.getFont(Font.PLAIN, 12));
            setForeground(new Color(51, 65, 85));
        }

        setPreferredSize(app.astrosoft.ui.util.UIUtil.scaleDim(86, 30));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = true;
                    repaint();
                }
            }
            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                repaint();
            }
            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    isPressed = true;
                    repaint();
                }
            }
            @Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }

    public static ModernButton createPrimary(String text, Color primaryColor) {
        return new ModernButton(text, Style.PRIMARY, primaryColor);
    }

    public static ModernButton createSecondary(String text) {
        return new ModernButton(text, Style.SECONDARY, null);
    }

    /** Switches between PRIMARY and SECONDARY visual styles (useful for segmented toggles). */
    public void setButtonStyle(Style style) {
        if (style == null || this.style == style) {
            return;
        }
        this.style = style;
        setForeground(style == Style.PRIMARY ? Color.WHITE : new Color(51, 65, 85));
        repaint();
    }

    public void setPrimaryColor(Color c) {
        if (c != null) {
            this.primaryColor = c;
            repaint();
        }
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    /** Overrides default slate SECONDARY colors with theme-matched surface, border (null to omit), and text. */
    public void setSecondaryPalette(Color bg, Color hoverBg, Color pressedBg, Color border, Color text) {
        this.secBg = bg;
        this.secHoverBg = hoverBg;
        this.secPressedBg = pressedBg;
        this.secBorder = border;
        this.secText = text;
        this.secDrawBorder = (border != null);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return applyScaleFloor(super.getPreferredSize());
    }

    @Override
    public Dimension getMinimumSize() {
        return applyScaleFloor(super.getMinimumSize());
    }

    private Dimension applyScaleFloor(Dimension base) {
        Dimension d = (base != null) ? new Dimension(base) : new Dimension(0, 0);
        if (app.astrosoft.ui.util.UIUtil.getUiScalePercent() <= 100) {
            return d;
        }
        Font font = getFont();
        if (font != null) {
            FontMetrics fm = getFontMetrics(font);
            String text = getText();
            int textW = (text != null) ? fm.stringWidth(text) : 0;
            int minW = textW + app.astrosoft.ui.util.UIUtil.scalePx(20);
            int minH = fm.getHeight() + app.astrosoft.ui.util.UIUtil.scalePx(8);
            d.width = Math.max(d.width, minW);
            d.height = Math.max(d.height, minH);
        }
        return d;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int r = cornerRadius;

        if (style == Style.PRIMARY) {
            // Primary Button: Smooth gradient from slightly lighter to base, or solid with subtle top glow
            Color topColor;
            Color bottomColor;

            if (isPressed) {
                topColor = darker(primaryColor, 0.85f);
                bottomColor = darker(primaryColor, 0.75f);
            } else if (isHovered) {
                topColor = brighter(primaryColor, 1.15f);
                bottomColor = primaryColor;
            } else {
                topColor = brighter(primaryColor, 1.08f);
                bottomColor = darker(primaryColor, 0.95f);
            }

            LinearGradientPaint gradient = new LinearGradientPaint(
                0, 1, 0, h - 2,
                new float[]{0.0f, 1.0f},
                new Color[]{topColor, bottomColor}
            );
            g2.setPaint(gradient);
            g2.fillRoundRect(1, 1, w - 2, h - 2, r, r);

            // Subtle top highlight line for modern glass/depth feel
            g2.setColor(new Color(255, 255, 255, isPressed ? 30 : 65));
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(1, 1, w - 2, h - 2, r, r);

            // Crisp white centered text
            g2.setColor(Color.WHITE);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h + fm.getAscent() - fm.getDescent()) / 2 + (isPressed ? 1 : 0);
            g2.drawString(getText(), tx, ty);

        } else {
            // Secondary Button: Modern soft card button with smooth border and subtle hover tint
            Color bg;
            Color border;
            Color text;

            if (isPressed) {
                bg = (secPressedBg != null) ? secPressedBg : new Color(226, 232, 240); // #E2E8F0
                border = (secBorder != null) ? secBorder : new Color(148, 163, 184); // #94A3B8
                text = (secText != null) ? secText : new Color(15, 23, 42);
            } else if (isHovered) {
                bg = (secHoverBg != null) ? secHoverBg : new Color(241, 245, 249); // #F1F5F9
                border = (secBorder != null) ? secBorder : new Color(148, 163, 184);
                text = (secText != null) ? secText : new Color(15, 23, 42);
            } else {
                bg = (secBg != null) ? secBg : Color.WHITE;
                border = (secBorder != null) ? secBorder : new Color(203, 213, 225); // #CBD5E1
                text = (secText != null) ? secText : new Color(51, 65, 85);      // #334155
            }

            g2.setColor(bg);
            g2.fillRoundRect(1, 1, w - 2, h - 2, r, r);

            if (secDrawBorder) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawRoundRect(1, 1, w - 2, h - 2, r, r);
            }

            // Centered text
            g2.setColor(text);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h + fm.getAscent() - fm.getDescent()) / 2 + (isPressed ? 1 : 0);
            g2.drawString(getText(), tx, ty);
        }

        g2.dispose();
    }

    private Color brighter(Color c, float factor) {
        int r = Math.min(255, (int)(c.getRed() * factor));
        int g = Math.min(255, (int)(c.getGreen() * factor));
        int b = Math.min(255, (int)(c.getBlue() * factor));
        return new Color(r, g, b, c.getAlpha());
    }

    private Color darker(Color c, float factor) {
        int r = Math.max(0, (int)(c.getRed() * factor));
        int g = Math.max(0, (int)(c.getGreen() * factor));
        int b = Math.max(0, (int)(c.getBlue() * factor));
        return new Color(r, g, b, c.getAlpha());
    }
}