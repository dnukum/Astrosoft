package app.astrosoft.ui.comp;

import app.astrosoft.ui.util.UIUtil;

import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * Shared rounded-track and themed-thumb SliderUI for time scrubbers.
 */
public class TimeScrubberSliderUI extends BasicSliderUI {

    private final Color trackUnfilled;
    private final Color accent;
    private final Color borderColor;

    public TimeScrubberSliderUI(JSlider slider, Color trackUnfilled, Color accent, Color borderColor) {
        super(slider);
        this.trackUnfilled = trackUnfilled;
        this.accent = accent;
        this.borderColor = borderColor;
    }

    @Override
    protected Dimension getThumbSize() {
        int d = UIUtil.scalePx(16);
        return new Dimension(d, d);
    }

    protected Rectangle getScrubberTrackRect() {
        return trackRect;
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int th = Math.max(5, UIUtil.scalePx(6));
        int ty = trackRect.y + (trackRect.height - th) / 2;
        int tx = trackRect.x;
        int tw = trackRect.width;
        int thumbCx = thumbRect.x + thumbRect.width / 2;

        g2.setColor(trackUnfilled);
        g2.fillRoundRect(tx, ty, tw, th, th, th);

        if (slider.isEnabled()) {
            int fillW = Math.max(0, Math.min(tw, thumbCx - tx));
            if (fillW > 0) {
                g2.setColor(accent);
                g2.fillRoundRect(tx, ty, fillW, th, th, th);
            }
        }

        g2.setColor(borderColor);
        g2.drawRoundRect(tx, ty, Math.max(1, tw - 1), th, th, th);
        paintTrackOverlay(g2, trackRect);
        g2.dispose();
    }

    protected void paintTrackOverlay(Graphics2D g2, Rectangle trackBounds) {
        // Subclasses may paint markers along trackBounds.
    }

    @Override
    public void paintThumb(Graphics g) {
        if (!slider.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int d = Math.min(thumbRect.width, thumbRect.height) - 2;
        int x = thumbRect.x + (thumbRect.width - d) / 2;
        int y = thumbRect.y + (thumbRect.height - d) / 2;
        g2.setColor(Color.WHITE);
        g2.fillOval(x, y, d, d);
        g2.setColor(accent);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(x, y, d, d);
        paintThumbOverlay(g2, thumbRect);
        g2.dispose();
    }

    protected void paintThumbOverlay(Graphics2D g2, Rectangle thumbBounds) {
        // Subclasses may paint indicators so markers remain visible under the thumb.
    }
}
