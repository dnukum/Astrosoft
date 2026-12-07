package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.Calendar;
import java.util.EnumMap;
import java.util.GregorianCalendar;
import java.util.List;

import org.junit.Test;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Varga;
import app.astrosoft.core.Ephemeris;
import app.astrosoft.core.Ephemeris.Mode;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.comp.chart.SmartSouthIndianHousePanel;
import app.astrosoft.ui.comp.chart.SmartSouthIndianHousePanel.PlacedLabel;
import app.astrosoft.ui.view.EphemerisView;
import app.astrosoft.ui.view.EphemerisView.UiMode;

/**
 * Unit and headless UI tests for {@link SmartSouthIndianHousePanel} and {@link Chart#setSmartPlanetLayout(boolean)}.
 */
public class SmartSouthIndianLayoutTest {

    private static EnumMap<Planet, Integer> defaultPositions() {
        EnumMap<Planet, Integer> pos = new EnumMap<>(Planet.class);
        for (Planet p : Planet.planetsAsc()) {
            pos.put(p, 12);
        }
        return pos;
    }

    @Test
    public void testGeminiThreePlanetsUniformFontAndNoSquishing() {
        EnumMap<Planet, Integer> pos = defaultPositions();
        EnumMap<Planet, Boolean> dir = new EnumMap<>(Planet.class);
        EnumMap<Planet, Nakshathra> stars = new EnumMap<>(Planet.class);
        EnumMap<Planet, Double> lons = new EnumMap<>(Planet.class);
        EnumMap<Planet, Boolean> comb = new EnumMap<>(Planet.class);

        pos.put(Planet.Ascendant, 1);
        pos.put(Planet.Sun, 3);
        pos.put(Planet.Mercury, 3);
        pos.put(Planet.Venus, 3);
        lons.put(Planet.Ascendant, 10.0);
        lons.put(Planet.Sun, 70.0);     // 10 deg Gem
        lons.put(Planet.Mercury, 73.0); // 13 deg Gem
        lons.put(Planet.Venus, 82.0);   // 22 deg Gem
        dir.put(Planet.Mercury, true);
        comb.put(Planet.Mercury, true);

        PlanetChartData pcd = new PlanetChartData(Varga.Rasi, pos, dir, stars, lons);
        pcd.setPlanetCombustion(comb);

        SmartSouthIndianHousePanel panel = new SmartSouthIndianHousePanel(
                pcd, Rasi.Mithuna, new Dimension(75, 75), 0, true);

        List<PlacedLabel> labels = panel.getPlacedLabels();
        assertEquals(3, labels.size());
        assertEquals("Su", labels.get(0).getText());
        assertEquals("Me(C)", labels.get(1).getText());
        assertEquals("Ve", labels.get(2).getText());
        assertTrue(labels.get(1).isRetrograde());
        assertTrue("Uniform font size should stay >= 9pt", panel.getResolvedFontSize() >= 9);
        for (PlacedLabel pl : labels) {
            assertTrue("Label must fit inside 75px width: " + pl.getText(),
                    pl.getBounds().getMaxX() <= 75.0);
        }
    }

    @Test
    public void testTwoPlanetsVerticallyStackedAndCentered() {
        EnumMap<Planet, Integer> pos = defaultPositions();
        EnumMap<Planet, Boolean> dir = new EnumMap<>(Planet.class);
        EnumMap<Planet, Nakshathra> stars = new EnumMap<>(Planet.class);
        EnumMap<Planet, Double> lons = new EnumMap<>(Planet.class);

        pos.put(Planet.Ascendant, 1);
        pos.put(Planet.Mars, 4);
        pos.put(Planet.Jupiter, 4);
        lons.put(Planet.Ascendant, 5.0);
        lons.put(Planet.Mars, 95.0);     // 5 deg Can
        lons.put(Planet.Jupiter, 110.0); // 20 deg Can

        PlanetChartData pcd = new PlanetChartData(Varga.Rasi, pos, dir, stars, lons);
        SmartSouthIndianHousePanel panel = new SmartSouthIndianHousePanel(
                pcd, Rasi.Kataka, new Dimension(75, 75), 0, true);

        List<PlacedLabel> labels = panel.getPlacedLabels();
        assertEquals(2, labels.size());
        assertTrue("2nd planet must be strictly below 1st",
                labels.get(1).getBounds().getY() > labels.get(0).getBounds().getMaxY());
        double center1 = labels.get(0).getBounds().getCenterX();
        double center2 = labels.get(1).getBounds().getCenterX();
        assertTrue("1st label horizontally centered", Math.abs(center1 - 37.5) < 2.0);
        assertTrue("2nd label horizontally centered", Math.abs(center2 - 37.5) < 2.0);
    }

    @Test
    public void testTooltipsBackgroundAndChartRebuildPreservesSmartLayout() {
        Calendar cal = new GregorianCalendar(2026, Calendar.OCTOBER, 26, 0, 0, 0);
        Ephemeris eph = new Ephemeris(cal, Mode.Daily, 0.0, Place.getDefault(), true);
        EphemerisView view = new EphemerisView(eph, new Point(10, 2));
        view.restoreSessionState(UiMode.Advanced, cal, Place.getDefault(), Mode.Daily, Calendar.OCTOBER);

        Chart d1 = (Chart) view.getChartContainer().getComponent(0);
        assertTrue(d1.isSmartPlanetLayout());
        d1.rebuild();
        assertTrue("Chart.rebuild() must preserve smartPlanetLayout", d1.isSmartPlanetLayout());

        d1.setHouseBackground(Rasi.Mesha, Color.CYAN);
        SmartSouthIndianHousePanel panel = findSmartPanel(d1);
        assertNotNull(panel);
        List<PlacedLabel> labels = panel.getPlacedLabels();
        assertFalse(labels.isEmpty());

        PlacedLabel first = labels.get(0);
        MouseEvent overPlanet = new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0,
                (int) first.getBounds().getCenterX(), (int) first.getBounds().getCenterY(), 0, false);
        String planetTip = panel.getToolTipText(overPlanet);
        assertNotNull(planetTip);

        MouseEvent emptyCorner = new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0, 1, 1, 0, false);
        String houseTip = panel.getToolTipText(emptyCorner);
        assertNotNull(houseTip);
        assertTrue("House tooltip should contain HTML", houseTip.startsWith("<html>"));
    }

    @Test
    public void testClampedCompactChartThreePlanetHouseFontDoesNotCollapse() {
        EnumMap<Planet, Integer> pos = new EnumMap<>(Planet.class);
        EnumMap<Planet, Boolean> dir = new EnumMap<>(Planet.class);
        EnumMap<Planet, Nakshathra> stars = new EnumMap<>(Planet.class);
        EnumMap<Planet, Double> lons = new EnumMap<>(Planet.class);

        // Spread other planets across houses so maxPlanets == 3 (in Dhanus)
        int houseIdx = 1;
        for (Planet p : Planet.planetsAsc()) {
            pos.put(p, houseIdx);
            houseIdx = (houseIdx % 8) + 1;
        }
        pos.put(Planet.Ascendant, 9);
        pos.put(Planet.Sun, 9);
        pos.put(Planet.Mercury, 9);
        lons.put(Planet.Ascendant, 245.0);
        lons.put(Planet.Sun, 250.0);
        lons.put(Planet.Mercury, 255.0);

        PlanetChartData pcd = new PlanetChartData(Varga.Rasi, pos, dir, stars, lons);

        // Option A: clamped legacy houseTable at Muhurta chart sizes (272x200 and 348x296)
        Chart compact = new Chart(pcd, new Dimension(272, 200));
        compact.setClampFontToChartBounds(true);
        javax.swing.JTable compactTable = findHouseTable(compact);
        assertNotNull("Expected AstrosoftTable in 272x200 chart", compactTable);
        assertTrue("3-planet house font in 272x200 chart should stay >= 8pt, was " + compactTable.getFont().getSize(),
                compactTable.getFont().getSize() >= 8);

        Chart regular = new Chart(pcd, new Dimension(348, 296));
        regular.setClampFontToChartBounds(true);
        javax.swing.JTable regularTable = findHouseTable(regular);
        assertNotNull("Expected AstrosoftTable in 348x296 chart", regularTable);
        assertTrue("3-planet house font in 348x296 chart should stay >= 10pt, was " + regularTable.getFont().getSize(),
                regularTable.getFont().getSize() >= 10);

        // Option B: smartPlanetLayout at compact 272x200 (68x50 house)
        compact.setSmartPlanetLayout(true);
        SmartSouthIndianHousePanel smartPanel = findSmartPanelWithCount(compact, 3);
        assertNotNull("Expected 3-planet SmartSouthIndianHousePanel when smartPlanetLayout enabled", smartPanel);
        assertEquals(3, smartPanel.getPlacedLabels().size());
        assertTrue("Smart 3-planet house font in 272x200 chart should stay >= 9pt, was " + smartPanel.getResolvedFontSize(),
                smartPanel.getResolvedFontSize() >= 9);
        for (PlacedLabel pl : smartPanel.getPlacedLabels()) {
            assertTrue("Label must fit inside 68px house width: " + pl.getText(),
                    pl.getBounds().getMaxX() <= 68.0);
        }
    }

    private static javax.swing.JTable findHouseTable(java.awt.Container root) {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof javax.swing.JTable) {
                javax.swing.JTable t = (javax.swing.JTable) c;
                if (t.getRowCount() > 0 && t.getColumnCount() > 0) {
                    for (int r = 0; r < t.getRowCount(); r++) {
                        for (int col = 0; col < t.getColumnCount(); col++) {
                            if (t.getValueAt(r, col) != null) {
                                return t;
                            }
                        }
                    }
                }
            } else if (c instanceof java.awt.Container) {
                javax.swing.JTable found = findHouseTable((java.awt.Container) c);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static SmartSouthIndianHousePanel findSmartPanelWithCount(java.awt.Container root, int count) {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof SmartSouthIndianHousePanel) {
                SmartSouthIndianHousePanel p = (SmartSouthIndianHousePanel) c;
                if (p.getPlacedLabels().size() == count) {
                    return p;
                }
            } else if (c instanceof java.awt.Container) {
                SmartSouthIndianHousePanel found = findSmartPanelWithCount((java.awt.Container) c, count);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static SmartSouthIndianHousePanel findSmartPanel(java.awt.Container root) {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof SmartSouthIndianHousePanel) {
                SmartSouthIndianHousePanel p = (SmartSouthIndianHousePanel) c;
                if (!p.getPlacedLabels().isEmpty()) {
                    return p;
                }
            } else if (c instanceof java.awt.Container) {
                SmartSouthIndianHousePanel found = findSmartPanel((java.awt.Container) c);
                if (found != null) return found;
            }
        }
        return null;
    }
}
