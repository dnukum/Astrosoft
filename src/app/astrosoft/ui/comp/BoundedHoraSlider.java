package app.astrosoft.ui.comp;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.SignTransition;
import app.astrosoft.consts.DisplayFormat;
import app.astrosoft.consts.Planet;
import app.astrosoft.ui.util.UIUtil;

import javax.swing.JSlider;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Bounded minute-resolution slider for scrubbing within a Subha Hora window,
 * painting D-1 sign-change red dots directly on the track with lazy localized tooltips.
 */
public class BoundedHoraSlider extends JSlider {

    private static final String DISABLED_TOOLTIP = "Select a Subha Hora timing to scrub";
    private static final String SHORT_WINDOW_TOOLTIP = "Window shorter than 1 minute";
    private static final long MS_PER_MINUTE = 60_000L;
    private static final int HOVER_INITIAL_DELAY_MS = 350;
    private static final int HOVER_DISMISS_DELAY_MS = 5_000;
    private static final int HOVER_RESHOW_DELAY_MS = 150;
    private static final Color TRACK_UNFILLED = new Color(229, 231, 235);
    private static final Color ACCENT_BLUE = new Color(37, 99, 235);
    private static final Color BORDER_GRAY = new Color(209, 213, 219);
    private static final Color MARKER_RED = new Color(220, 38, 38);

    private Date windowStart;
    private Date windowEnd;
    private Place place;
    private List<SignTransition> transitions = Collections.emptyList();
    private final TimeScrubberSliderUI sliderUi;
    private boolean hoverDelaysActive;
    private int savedInitialDelay;
    private int savedDismissDelay;
    private int savedReshowDelay;

    public BoundedHoraSlider() {
        super(0, 0, 0);
        setOpaque(false);
        setFocusable(true);
        setMinorTickSpacing(1);
        this.sliderUi = new TimeScrubberSliderUI(this, TRACK_UNFILLED, ACCENT_BLUE, BORDER_GRAY) {
            @Override
            protected void paintTrackOverlay(Graphics2D g2, Rectangle trackBounds) {
                paintTransitionDots(g2, trackBounds);
            }

            @Override
            protected void paintThumbOverlay(Graphics2D g2, Rectangle thumbBounds) {
                if (!transitions.isEmpty() && windowStart != null && windowEnd != null) {
                    int thumbCenter = thumbBounds.x + thumbBounds.width / 2;
                    Rectangle tr = getScrubberTrackRect();
                    int hitRadius = Math.max(5, UIUtil.scalePx(6));
                    for (SignTransition t : transitions) {
                        int dotX = computeDotX(t, tr);
                        if (Math.abs(dotX - thumbCenter) <= hitRadius) {
                            int d = Math.max(4, UIUtil.scalePx(5));
                            int cy = thumbBounds.y + thumbBounds.height / 2;
                            g2.setColor(MARKER_RED);
                            g2.fillOval(thumbCenter - d / 2, cy - d / 2, d, d);
                            break;
                        }
                    }
                }
            }
        };
        setUI(sliderUi);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                applyHoverDelays();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                restoreHoverDelays();
            }
        });
        clearWindow();
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    private void applyHoverDelays() {
        ToolTipManager ttm = ToolTipManager.sharedInstance();
        if (!hoverDelaysActive) {
            savedInitialDelay = ttm.getInitialDelay();
            savedDismissDelay = ttm.getDismissDelay();
            savedReshowDelay = ttm.getReshowDelay();
            hoverDelaysActive = true;
        }
        ttm.setInitialDelay(HOVER_INITIAL_DELAY_MS);
        ttm.setDismissDelay(HOVER_DISMISS_DELAY_MS);
        ttm.setReshowDelay(HOVER_RESHOW_DELAY_MS);
    }

    private void restoreHoverDelays() {
        if (!hoverDelaysActive) {
            return;
        }
        ToolTipManager ttm = ToolTipManager.sharedInstance();
        ttm.setInitialDelay(savedInitialDelay);
        ttm.setDismissDelay(savedDismissDelay);
        ttm.setReshowDelay(savedReshowDelay);
        hoverDelaysActive = false;
    }

    @Override
    public void removeNotify() {
        restoreHoverDelays();
        super.removeNotify();
    }

    @Override
    public JToolTip createToolTip() {
        JToolTip tip = super.createToolTip();
        UIUtil.enableHtmlDisplayProperties(tip);
        return tip;
    }

    public static long floorToMinute(long epochMs) {
        return Math.floorDiv(epochMs, MS_PER_MINUTE) * MS_PER_MINUTE;
    }

    public void bindWindow(Date start, Date end, Place place) {
        if (start == null || end == null || !end.after(start)) {
            clearWindow();
            return;
        }
        if (end.getTime() - start.getTime() < MS_PER_MINUTE) {
            clearWindow(SHORT_WINDOW_TOOLTIP);
            return;
        }
        long normStart = floorToMinute(start.getTime());
        long normEnd = floorToMinute(end.getTime());
        long spanMinutes = Math.max(1L, (normEnd - normStart) / MS_PER_MINUTE);
        this.windowStart = new Date(normStart);
        this.windowEnd = new Date(normEnd);
        this.place = place;
        this.transitions = Collections.emptyList();
        setMinimum(0);
        setMaximum((int) spanMinutes);
        setValue(0);
        setEnabled(true);
        setToolTipText(null);
        ToolTipManager.sharedInstance().registerComponent(this);
        repaint();
    }

    public void setTransitions(List<SignTransition> transitions) {
        this.transitions = transitions != null
                ? new ArrayList<>(transitions)
                : Collections.emptyList();
        repaint();
    }

    public void clearWindow() {
        clearWindow(DISABLED_TOOLTIP);
    }

    private void clearWindow(String disabledTooltip) {
        this.windowStart = null;
        this.windowEnd = null;
        this.place = null;
        this.transitions = Collections.emptyList();
        setMinimum(0);
        setMaximum(0);
        setValue(0);
        setEnabled(false);
        setToolTipText(disabledTooltip);
        repaint();
    }

    public Date getWindowStart() {
        return windowStart != null ? new Date(windowStart.getTime()) : null;
    }

    public Date getWindowEnd() {
        return windowEnd != null ? new Date(windowEnd.getTime()) : null;
    }

    public Date getSelectedInstant() {
        if (windowStart == null) {
            return null;
        }
        return new Date(windowStart.getTime() + getValue() * MS_PER_MINUTE);
    }

    public void setSelectedInstant(Date instant) {
        if (windowStart == null || windowEnd == null || instant == null) {
            return;
        }
        long targetMin = floorToMinute(instant.getTime());
        int mins = (int) ((targetMin - windowStart.getTime()) / MS_PER_MINUTE);
        setValue(Math.max(getMinimum(), Math.min(getMaximum(), mins)));
    }

    public boolean containsInstant(Date instant) {
        if (windowStart == null || windowEnd == null || instant == null) {
            return false;
        }
        long targetMin = floorToMinute(instant.getTime());
        return targetMin >= windowStart.getTime() && targetMin <= windowEnd.getTime();
    }

    private void paintTransitionDots(Graphics2D g2, Rectangle trackBounds) {
        if (!isEnabled() || transitions.isEmpty() || windowStart == null || windowEnd == null) {
            return;
        }
        int dotSize = Math.max(5, UIUtil.scalePx(7));
        int cy = trackBounds.y + trackBounds.height / 2;
        for (SignTransition t : transitions) {
            int dotX = computeDotX(t, trackBounds);
            g2.setColor(Color.WHITE);
            g2.fillOval(dotX - (dotSize + 2) / 2, cy - (dotSize + 2) / 2, dotSize + 2, dotSize + 2);
            g2.setColor(MARKER_RED);
            g2.fillOval(dotX - dotSize / 2, cy - dotSize / 2, dotSize, dotSize);
        }
    }

    private int computeDotX(SignTransition t, Rectangle trackBounds) {
        long startMs = windowStart.getTime();
        long spanMs = Math.max(1L, windowEnd.getTime() - startMs);
        long tMs = t.getTransitionDate() != null ? t.getTransitionDate().getTime() : startMs;
        double frac = Math.max(0.0, Math.min(1.0, (tMs - startMs) / (double) spanMs));
        return trackBounds.x + (int) Math.round(frac * trackBounds.width);
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        if (!isEnabled() || windowStart == null || windowEnd == null) {
            String tip = getToolTipText();
            return tip != null ? tip : DISABLED_TOOLTIP;
        }
        if (event == null || getValueIsAdjusting() || transitions.isEmpty()) {
            return null;
        }
        Rectangle trackBounds = sliderUi.getScrubberTrackRect();
        if (trackBounds == null || trackBounds.width <= 0) {
            if (getWidth() <= 0) {
                return null;
            }
            trackBounds = new Rectangle(0, 0, getWidth(), getHeight());
        }
        int hitRadius = Math.max(5, UIUtil.scalePx(6));
        int mx = event.getX();
        List<SignTransition> nearby = new ArrayList<>();
        for (SignTransition t : transitions) {
            int dotX = computeDotX(t, trackBounds);
            if (Math.abs(mx - dotX) <= hitRadius) {
                nearby.add(t);
            }
        }
        if (nearby.isEmpty()) {
            return null;
        }
        TimeZone tz = (place != null && place.astrosoftTimeZone() != null)
                ? place.astrosoftTimeZone().getTimeZone()
                : TimeZone.getDefault();
        SimpleDateFormat fmt = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
        fmt.setTimeZone(tz);

        if (nearby.size() == 1) {
            return formatTransition(nearby.get(0), fmt);
        }
        StringBuilder html = new StringBuilder("<html><body style='font-family: ")
                .append(UIUtil.getHtmlFontFamily())
                .append("; font-size: ")
                .append(UIUtil.scalePx(11))
                .append("pt;'>");
        for (int i = 0; i < nearby.size(); i++) {
            if (i > 0) {
                html.append("<br>");
            }
            html.append(formatTransition(nearby.get(i), fmt));
        }
        html.append("</body></html>");
        return html.toString();
    }

    private static String formatTransition(SignTransition t, SimpleDateFormat fmt) {
        String bodyLabel = (t.getBody() == null || t.getBody() == Planet.Ascendant)
                ? "ASC"
                : t.getBody().toString(DisplayFormat.FULL_NAME);
        String timeStr = t.getTransitionDate() != null ? fmt.format(t.getTransitionDate()) : "";
        return bodyLabel + ": " + t.getFromRasi() + " -> " + t.getToRasi() + " at " + timeStr;
    }
}
