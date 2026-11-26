package app.astrosoft.ui.comp.chart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;

import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.consts.DisplayFormat;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

/**
 * Count- and width-aware South Indian house panel that renders multiple planets
 * in a sign with balanced row geometry and a single uniform font size.
 */
public class SmartSouthIndianHousePanel extends JPanel {

    public static final class PlacedLabel {
        private final Planet planet;
        private final String text;
        private final Rectangle2D bounds;
        private final Color color;
        private final boolean retrograde;
        private final double baselineY;

        PlacedLabel(Planet planet, String text, Rectangle2D bounds, Color color, boolean retrograde, double baselineY) {
            this.planet = planet;
            this.text = text;
            this.bounds = bounds;
            this.color = color;
            this.retrograde = retrograde;
            this.baselineY = baselineY;
        }

        public Planet getPlanet() {
            return planet;
        }

        public String getText() {
            return text;
        }

        public Rectangle2D getBounds() {
            return bounds;
        }

        public Color getColor() {
            return color;
        }

        public boolean isRetrograde() {
            return retrograde;
        }
    }

    private static final int MIN_PT = 6;
    private static final BufferedImage MEASURE_IMG = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    private final PlanetChartData chartData;
    private final Rasi house;
    private final Dimension fallbackSize;
    private final int fontOffset;
    private final boolean showHouseNumber;

    private List<PlacedLabel> placedLabels = Collections.emptyList();
    private int resolvedFontSize = 12;
    private int cachedW = -1;
    private int cachedH = -1;

    public SmartSouthIndianHousePanel(
            PlanetChartData chartData,
            Rasi house,
            Dimension houseSize,
            int fontOffset,
            boolean showHouseNumber) {
        this.chartData = chartData;
        this.house = house;
        this.fallbackSize = (houseSize != null) ? new Dimension(houseSize) : new Dimension(75, 75);
        this.fontOffset = fontOffset;
        this.showHouseNumber = showHouseNumber;

        setOpaque(true);
        setBackground(UIConsts.getChartBackground());
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** Returns row sizes for a given planet count {@code n}. */
    static int[] computeRowSizes(int n) {
        if (n <= 0) return new int[0];
        switch (n) {
            case 1: return new int[] { 1 };
            case 2: return new int[] { 1, 1 };
            case 3: return new int[] { 2, 1 };
            case 4: return new int[] { 2, 2 };
            case 5: return new int[] { 2, 2, 1 };
            case 6: return new int[] { 2, 2, 2 };
            case 7: return new int[] { 3, 2, 2 };
            case 8: return new int[] { 3, 3, 2 };
            default: {
                int rows = (n + 2) / 3;
                int[] sizes = new int[rows];
                int rem = n;
                for (int i = 0; i < rows; i++) {
                    sizes[i] = Math.min(3, rem);
                    rem -= sizes[i];
                }
                return sizes;
            }
        }
    }

    private synchronized void ensureLayout() {
        int w = (getWidth() > 0) ? getWidth() : fallbackSize.width;
        int h = (getHeight() > 0) ? getHeight() : fallbackSize.height;
        if (cachedW == w && cachedH == h) {
            return;
        }
        cachedW = w;
        cachedH = h;

        EnumMap<Rasi, List<Planet>> map = (chartData != null) ? chartData.getPlanetsInRasi() : null;
        List<Planet> raw = (map != null) ? map.get(house) : null;
        if (raw == null || raw.isEmpty()) {
            placedLabels = Collections.emptyList();
            return;
        }

        List<Planet> ordered = new ArrayList<>(raw);
        int n = ordered.size();
        int[] rowSizes = computeRowSizes(n);

        boolean highlightRetro = chartData.highlightRetrogrades();
        EnumMap<Planet, Boolean> planetDir = chartData.getPlanetDir();
        EnumMap<Planet, Boolean> planetComb = chartData.getPlanetCombustion();

        List<String> texts = new ArrayList<>(n);
        List<Color> colors = new ArrayList<>(n);
        List<Boolean> retros = new ArrayList<>(n);

        for (Planet p : ordered) {
            String sym = p.toString(DisplayFormat.SYMBOL);
            boolean isCombust = !p.isAsc() && planetComb != null && Boolean.TRUE.equals(planetComb.get(p));
            if (isCombust) {
                sym = sym + "(C)";
            }
            boolean isRetro = !p.isAsc() && p != Planet.Moon && highlightRetro
                    && planetDir != null && Boolean.TRUE.equals(planetDir.get(p));

            Color clr;
            if (p.isAsc()) {
                clr = UIConsts.getChartAscendantColor();
            } else if (p == Planet.Moon) {
                clr = UIConsts.getChartMoonColor();
            } else {
                clr = UIConsts.getChartPlanetForeground();
            }

            texts.add(sym);
            colors.add(clr);
            retros.add(isRetro);
        }

        int baseStart;
        if (h < 68) {
            baseStart = (h < 52) ? 9 : 11;
        } else if (h < 80) {
            baseStart = (n <= 2) ? 14 : ((n <= 4) ? 13 : 11);
        } else {
            baseStart = (n <= 2) ? 15 : ((n <= 4) ? 14 : 12);
        }
        int targetPt = Math.max(MIN_PT, baseStart + fontOffset);

        Graphics2D mg = MEASURE_IMG.createGraphics();
        try {
            int chosenPt = MIN_PT;
            int chosenHPad = 3;
            int chosenVPad = 3;
            int chosenItemGap = 6;
            int chosenRowGap = 4;

            for (int pt = targetPt; pt >= MIN_PT; pt--) {
                int hPad = (pt <= 8) ? 1 : 3;
                int vPad = (pt <= 8) ? 1 : 3;
                int itemGap = (pt <= 8) ? 4 : 6;
                int rowGap = (pt <= 8) ? 1 : ((n == 2) ? 6 : 3);

                double availW = Math.max(4, w - 2.0 * hPad);
                double availH = Math.max(4, h - 2.0 * vPad);

                Font font = UIUtil.getFont(Font.BOLD, pt);
                FontMetrics fm = mg.getFontMetrics(font);
                int lineH = fm.getAscent() + fm.getDescent();

                boolean fits = true;
                int idx = 0;
                for (int r = 0; r < rowSizes.length; r++) {
                    int count = rowSizes[r];
                    double rowW = 0;
                    for (int c = 0; c < count; c++) {
                        rowW += fm.stringWidth(texts.get(idx++));
                    }
                    rowW += (count - 1) * itemGap;
                    if (rowW > availW) {
                        fits = false;
                        break;
                    }
                }
                double totalH = rowSizes.length * lineH + Math.max(0, rowSizes.length - 1) * rowGap;
                if (fits && totalH <= availH) {
                    chosenPt = pt;
                    chosenHPad = hPad;
                    chosenVPad = vPad;
                    chosenItemGap = itemGap;
                    chosenRowGap = rowGap;
                    break;
                }
            }

            resolvedFontSize = chosenPt;
            Font font = UIUtil.getFont(Font.BOLD, chosenPt);
            FontMetrics fm = mg.getFontMetrics(font);
            int ascent = fm.getAscent();
            int lineH = ascent + fm.getDescent();
            double totalH = rowSizes.length * lineH + Math.max(0, rowSizes.length - 1) * chosenRowGap;
            double startY = Math.max(chosenVPad, (h - totalH) / 2.0);

            List<PlacedLabel> result = new ArrayList<>(n);
            int idx = 0;
            double curY = startY;
            for (int r = 0; r < rowSizes.length; r++) {
                int count = rowSizes[r];
                double[] widths = new double[count];
                double rowW = 0;
                for (int c = 0; c < count; c++) {
                    widths[c] = fm.stringWidth(texts.get(idx + c));
                    rowW += widths[c];
                }
                rowW += (count - 1) * chosenItemGap;
                double curX = Math.max(chosenHPad, (w - rowW) / 2.0);
                double baselineY = curY + ascent;

                for (int c = 0; c < count; c++) {
                    int itemIdx = idx + c;
                    Rectangle2D bounds = new Rectangle2D.Double(curX, curY, widths[c], lineH);
                    result.add(new PlacedLabel(
                            ordered.get(itemIdx),
                            texts.get(itemIdx),
                            bounds,
                            colors.get(itemIdx),
                            retros.get(itemIdx),
                            baselineY));
                    curX += widths[c] + chosenItemGap;
                }
                idx += count;
                curY += lineH + chosenRowGap;
            }
            placedLabels = Collections.unmodifiableList(result);
        } finally {
            mg.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        ensureLayout();
        if (placedLabels.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font font = UIUtil.getFont(Font.BOLD, resolvedFontSize);
            g2.setFont(font);
            Stroke defaultStroke = g2.getStroke();
            Stroke retroStroke = new BasicStroke(2.0f);

            for (PlacedLabel pl : placedLabels) {
                g2.setColor(pl.color);
                g2.drawString(pl.text, (float) pl.bounds.getX(), (float) pl.baselineY);
                if (pl.retrograde) {
                    g2.setStroke(retroStroke);
                    double ulY = pl.baselineY + 2.0;
                    g2.draw(new Line2D.Double(
                            pl.bounds.getX(), ulY,
                            pl.bounds.getX() + pl.bounds.getWidth(), ulY));
                    g2.setStroke(defaultStroke);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        ensureLayout();
        if (event != null) {
            double x = event.getX();
            double y = event.getY();
            for (PlacedLabel pl : placedLabels) {
                Rectangle2D b = pl.bounds;
                if (x >= b.getX() - 2 && x <= b.getMaxX() + 2
                        && y >= b.getY() - 2 && y <= b.getMaxY() + 2) {
                    String tip = ChartTooltips.planetToolTip(chartData, pl.planet);
                    if (tip != null) {
                        return tip;
                    }
                }
            }
        }
        String explicit = super.getToolTipText(event);
        if (explicit != null) {
            return explicit;
        }
        return ChartTooltips.houseToolTip(chartData, house, showHouseNumber);
    }

    public List<PlacedLabel> getPlacedLabels() {
        ensureLayout();
        return placedLabels;
    }

    public int getResolvedFontSize() {
        ensureLayout();
        return resolvedFontSize;
    }
}
