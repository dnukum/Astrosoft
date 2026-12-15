package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

import javax.swing.JEditorPane;
import javax.swing.JList;
import javax.swing.JTabbedPane;
import javax.swing.JTree;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import app.astrosoft.beans.AshtaVargaChartData;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Varga;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Ephemeris;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.Muhurtha;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.util.AstroUtil;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.view.ViewManager.View;
import app.astrosoft.ui.comp.AstrosoftTabbedPane;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.view.AshtavargaView;
import app.astrosoft.ui.view.BhavaView;
import app.astrosoft.ui.view.CompatibilityView;
import app.astrosoft.ui.view.EphemerisView;
import app.astrosoft.ui.view.FindNameView;
import app.astrosoft.ui.view.MuhurthaPanel;
import app.astrosoft.ui.view.PlanetView;
import app.astrosoft.ui.view.ShadBalaBarView;
import app.astrosoft.ui.view.ShadBalaView;
import app.astrosoft.ui.view.VargaChartView;
import app.astrosoft.ui.view.VimDasaView;
import app.astrosoft.ui.view.YogaCombinationsView;

/**
 * Headless regression test suite covering all 13 original legacy Astrosoft screens.
 * Validates component instantiation, structural contract (tabs, tables, charts),
 * and headless rendering without a physical display.
 */
public class LegacyScreensRegressionTest {

    private static Horoscope h;
    private static Ephemeris eph;
    private static Compatibility compatibility;
    private static Muhurtha muhurtha;
    private static app.astrosoft.ui.util.UIConsts.ChartStyle originalStyle;

    @BeforeClass
    public static void setUp() {
        originalStyle = app.astrosoft.ui.util.UIConsts.getChartStyle();
        app.astrosoft.ui.util.UIConsts.setChartStyle(app.astrosoft.ui.util.UIConsts.ChartStyle.SOUTH_INDIAN);
        h = SampleHoroscopes.getHoroscope("tests/charts/sample_chart_1.ash");
        assertNotNull("Sample horoscope must load", h);

        Calendar today = new GregorianCalendar();
        eph = new Ephemeris(AstroUtil.getCalendar(), Ephemeris.Mode.Daily);
        compatibility = new Compatibility(h, h);
        muhurtha = new Muhurtha(today, h.getRasi(), h.getNakshathra().getNak());
    }

    @AfterClass
    public static void tearDownClass() {
        if (originalStyle != null) {
            app.astrosoft.ui.util.UIConsts.setChartStyle(originalStyle);
        }
    }

    private static void renderOffscreen(Component comp, int width, int height) {
        comp.setSize(width, height);
        comp.doLayout();
        layoutDeep(comp);
        BufferedImage img = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        comp.paint(g);
        g.dispose();
    }

    private static void layoutDeep(Component comp) {
        if (comp instanceof Container) {
            Container container = (Container) comp;
            container.doLayout();
            for (Component child : container.getComponents()) {
                layoutDeep(child);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> List<T> findComponents(Container parent, Class<T> clazz) {
        List<T> list = new ArrayList<T>();
        for (Component c : parent.getComponents()) {
            if (clazz.isInstance(c)) {
                list.add((T) c);
            }
            if (c instanceof Container) {
                list.addAll(findComponents((Container) c, clazz));
            }
        }
        return list;
    }

    @Test
    public void testLegacyAshtavargaView() {
        AshtavargaView view = new AshtavargaView(h.getTitle(), h.getAshtaVarga(), h.getAscendant(), h.getRasi(), h.getPlanetRasis(), new Point(0, 0));
        assertNotNull("AshtavargaView created", view);

        AstrosoftTabbedPane tabbedPane = findComponents(view, AstrosoftTabbedPane.class).get(0);
        assertNotNull("Tabbed pane must exist", tabbedPane);
        assertEquals("Must contain 8 tabs", 8, tabbedPane.getTabCount());

        String[] expectedTabs = {"Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "SarvaAshtavarga"};
        for (int i = 0; i < expectedTabs.length; i++) {
            assertEquals("Tab " + i + " title", expectedTabs[i], tabbedPane.getTitleAt(i));

            Container tabContent = (Container) tabbedPane.getComponentAt(i);
            assertNotNull("Tab content panel " + i, tabContent);
            List<Chart> tabCharts = findComponents(tabContent, Chart.class);
            List<AstrosoftTable> tabTables = findComponents(tabContent, AstrosoftTable.class);

            // Every tab (Sun through Saturn and SarvaAshtavarga) has exactly 3 charts: Main, Trikona, Ekathipathya
            assertEquals("Tab " + expectedTabs[i] + " must have 3 charts", 3, tabCharts.size());

            // Chart 1 is Main (BAV for planets, SAV for SarvaAshtavarga)
            Chart mainChart = tabCharts.get(0);
            AshtaVargaChartData mainData = (AshtaVargaChartData) mainChart.getChartData();
            assertTrue("Main chart must be marked BAV/SAV for coloring", mainData.isBAV());

            // Trikona chart must NOT be marked BAV (no background color)
            Chart trikonaChart = tabCharts.get(1);
            AshtaVargaChartData trikonaData = (AshtaVargaChartData) trikonaChart.getChartData();
            assertFalse("Trikona chart must not have background coloring", trikonaData.isBAV());

            // Ekathipathya chart must NOT be marked BAV (no background color)
            Chart ekathipathyaChart = tabCharts.get(2);
            AshtaVargaChartData ekathipathyaData = (AshtaVargaChartData) ekathipathyaChart.getChartData();
            assertFalse("Ekathipathya chart must not have background coloring", ekathipathyaData.isBAV());

            if (i < 7) {
                // Planetary BAV chart must have natal rasi set for circle marker
                assertNotNull("BAV chart must have natal rasi set for circle marker", mainData.getNatalRasi());

                // Each planet tab must have exactly 1 Guna table
                assertEquals("Tab " + expectedTabs[i] + " must have 1 Guna table", 1, tabTables.size());
            } else {
                // SarvaAshtavarga tab has no natal planet circle and no Guna table
                assertEquals("SarvaAshtavarga tab has no Guna table", 0, tabTables.size());
            }

            // Render each individual tab off-screen to ensure layout and drawing succeed
            renderOffscreen(tabContent, 750, 380);
        }

        // Verify total charts across the entire view (8 tabs * 3 charts = 24 charts)
        List<Chart> allCharts = findComponents(view, Chart.class);
        assertEquals("Total charts in AshtavargaView must be 24 (3 charts across 8 tabs)", 24, allCharts.size());

        renderOffscreen(view, 750, 430);
    }

    @Test
    public void testLegacyVimDasaView() {
        VimDasaView view = new VimDasaView(h.getTitle(), h.getVimshottariDasa());
        assertNotNull("VimDasaView created", view);

        List<JTree> trees = findComponents(view, JTree.class);
        assertEquals("Must contain Dasa tree", 1, trees.size());

        List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
        assertEquals("Must contain Dasa table", 1, tables.size());

        renderOffscreen(view, 580, 400);
    }

    @Test
    public void testLegacyBhavaPositionsView() {
        BhavaView view = new BhavaView(h.getTitle(), h.getHousePosition());
        assertNotNull("BhavaView created", view);

        List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
        assertEquals("Must contain Bhava table", 1, tables.size());
        assertEquals("Must have 12 houses", 12, tables.get(0).getRowCount());

        renderOffscreen(view, 600, 340);
    }

    @Test
    public void testLegacyPlanetaryPositionsView() {
        PlanetView view = new PlanetView(h.getTitle(), h.getPlanetaryInfo());
        assertNotNull("PlanetView created", view);

        List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
        assertEquals("Must contain Planetary Positions table", 1, tables.size());
        assertTrue("Must have rows for all planets", tables.get(0).getRowCount() >= 9);

        renderOffscreen(view, 720, 295);
    }

    @Test
    public void testLegacyDivisionalChartsView() {
        VargaChartView view = new VargaChartView(h.getTitle(), h.getPlanetaryInfo());
        assertNotNull("VargaChartView created", view);

        List<JList> lists = findComponents(view, JList.class);
        assertEquals("Must contain Varga selection list", 1, lists.size());
        assertEquals("Must list all 16 Varga divisional charts", Varga.values().length, lists.get(0).getModel().getSize());

        List<Chart> charts = findComponents(view, Chart.class);
        assertTrue("Must display at least one divisional chart", !charts.isEmpty());

        renderOffscreen(view, 650, 400);
    }

    @Test
    public void testLegacyShadbalaView() throws Exception {
        for (int scale : new int[] { 100, 125 }) {
            try (AutoCloseable ignoredBounds = app.astrosoft.ui.util.UIUtil.withScreenBoundsOverrideForTest(new java.awt.Rectangle(0, 0, 1920, 1080));
                 AutoCloseable ignored = app.astrosoft.ui.util.UIUtil.withUiScaleOverrideForTest(scale)) {
                ShadBalaView view = new ShadBalaView(h.getTitle(), h.getShadBala(), new Point(30, 20));
                assertNotNull("ShadBalaView created at " + scale + "%", view);

                List<AstrosoftTabbedPane> tabbedPanes = findComponents(view, AstrosoftTabbedPane.class);
                assertEquals("Must contain Shadbala tabbed pane", 1, tabbedPanes.size());
                AstrosoftTabbedPane tabs = tabbedPanes.get(0);
                assertEquals("Must contain 4 tabs: ShadBala, SthanaBala, KalaBala, and BhavaBala", 4, tabs.getTabCount());

                List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
                assertEquals("Must contain 4 tables for Shadbala tabs", 4, tables.size());

                Dimension pref = view.getPreferredSize();
                renderOffscreen(view, pref.width, pref.height);

                for (int i = 0; i < tabs.getTabCount(); i++) {
                    tabs.setSelectedIndex(i);
                    view.doLayout();
                    renderOffscreen(view, pref.width, pref.height);
                    javax.swing.JScrollPane sp = findComponents(
                            (java.awt.Container) tabs.getComponentAt(i), javax.swing.JScrollPane.class).get(0);
                    AstrosoftTable t = (AstrosoftTable) sp.getViewport().getView();
                    Dimension vp = sp.getViewport().getExtentSize();
                    Dimension tp = t.getPreferredSize();
                    assertTrue("Tab " + i + " width at " + scale + "% (" + vp.width + " < " + tp.width + ")",
                            vp.width >= tp.width);
                    assertTrue("Tab " + i + " height at " + scale + "% (" + vp.height + " < " + tp.height + ")",
                            vp.height >= tp.height);
                }
            }
        }

        // Also test ShadBalaBarView
        ShadBalaBarView barView = new ShadBalaBarView(h.getShadBala());
        assertNotNull("ShadBalaBarView created", barView);
        renderOffscreen(barView, 530, 218);
    }

    @Test
    public void testShadbalaBarSortAndIshtaKashtaTooltip() {
        List<ShadBalaBarView.PlanetBalaItem> extracted = ShadBalaBarView.extractItems(h.getShadBala());
        assertEquals(7, extracted.size());
        String tip = ShadBalaBarView.buildTooltipHtml(extracted.get(0));
        assertNotNull(tip);
        assertTrue("Tooltip must include Ishta", tip.contains("Ishta:"));
        assertTrue("Tooltip must include Kashta", tip.contains("Kashta:"));

        app.astrosoft.ui.view.RelativePlanetView rpv = new app.astrosoft.ui.view.RelativePlanetView(
                h.getPlanetaryInfo(), h.getAscendant(), h.getShadBala());
        rpv.switchToTab(1);
        renderOffscreen(rpv, 680, 340);

        List<javax.swing.JLabel> labels = findComponents(rpv, javax.swing.JLabel.class);
        boolean hasSthana = false, hasResidential = false, hasSunHeader = false;
        for (javax.swing.JLabel lbl : labels) {
            String txt = lbl.getText();
            if ("Sthana".equals(txt)) hasSthana = true;
            if (txt != null && txt.startsWith("Residential Strength:")) hasResidential = true;
            if (txt != null && txt.startsWith("Sun (Rank")) hasSunHeader = true;
        }
        assertTrue("6-Bala detail strip must show Sthana", hasSthana);
        assertTrue("Detail strip must show Residential Strength", hasResidential);
        assertTrue("Detail strip defaults to Sun", hasSunHeader);

        List<javax.swing.JButton> btns = findComponents(rpv, javax.swing.JButton.class);
        javax.swing.JButton sortBtn = null;
        for (javax.swing.JButton b : btns) {
            if ("Sort".equals(b.getText())) {
                sortBtn = b;
                break;
            }
        }
        assertNotNull("Sort button must be present in ShadbalaBarPanel", sortBtn);
        assertTrue("Sort button must sit on the right side above % values", sortBtn.getX() > rpv.getWidth() / 2);

        sortBtn.doClick();
        renderOffscreen(rpv, 680, 340);
        boolean stillSunHeader = false;
        for (javax.swing.JLabel lbl : findComponents(rpv, javax.swing.JLabel.class)) {
            if (lbl.getText() != null && lbl.getText().startsWith("Sun (Rank")) {
                stillSunHeader = true;
                break;
            }
        }
        assertTrue("Selected planet must remain Sun after Sort toggle", stillSunHeader);
    }

    @Test
    public void testLegacyYogaCombinationsView() {
        app.astrosoft.xps.yoga.YogaResults yogas = h.getYogaCombinations();
        assertNotNull("Yoga combinations must evaluate", yogas);
        assertTrue("Must discover yoga combinations for horoscope", !yogas.getYogas().isEmpty());

        YogaCombinationsView view = new YogaCombinationsView(h.getTitle(), yogas, h.getPlanetaryInfo());
        assertNotNull("YogaCombinationsView created", view);

        List<JList> lists = findComponents(view, JList.class);
        assertEquals("Must contain Yoga combinations list", 1, lists.size());
        assertTrue("Yoga combinations list must be populated", lists.get(0).getModel().getSize() > 0);

        List<JEditorPane> editors = findComponents(view, JEditorPane.class);
        assertEquals("Must contain Yoga definition/results editor pane", 1, editors.size());
        String htmlText = editors.get(0).getText();
        assertTrue("Editor pane must display definition and results HTML",
            htmlText != null && htmlText.contains("Definition") && htmlText.contains("Results"));

        renderOffscreen(view, 790, 470);
    }

    @Test
    public void testLegacyEphemerisView() {
        EphemerisView view = new EphemerisView(eph, new Point(10, 2));
        assertNotNull("EphemerisView created", view);

        List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
        assertEquals("Must contain Ephemeris table", 1, tables.size());

        renderOffscreen(view, 780, 480);

        // Exercise mode switching: Daily -> Monthly -> Daily
        List<javax.swing.JButton> buttons = findComponents(view, javax.swing.JButton.class);
        javax.swing.JButton monthlyBtn = null;
        javax.swing.JButton dailyBtn = null;
        for (javax.swing.JButton btn : buttons) {
            if ("Monthly".equalsIgnoreCase(btn.getText())) {
                monthlyBtn = btn;
            } else if ("Daily".equalsIgnoreCase(btn.getText())) {
                dailyBtn = btn;
            }
        }
        assertNotNull("Must contain Monthly mode button", monthlyBtn);
        assertNotNull("Must contain Daily mode button", dailyBtn);
        monthlyBtn.doClick();
        renderOffscreen(view, 780, 480);

        dailyBtn.doClick();
        renderOffscreen(view, 780, 480);
    }

    @Test
    public void testLegacyMarriageCompatibilityView() {
        CompatibilityView view = new CompatibilityView(DisplayStrings.MRAG_COMP_STR.toString(Language.ENGLISH), compatibility, new Point(30, 20));
        assertNotNull("CompatibilityView created", view);

        List<AstrosoftTabbedPane> tabs = findComponents(view, AstrosoftTabbedPane.class);
        assertEquals("Must contain Compatibility tabbed pane", 1, tabs.size());

        List<AstrosoftTable> tables = findComponents(view, AstrosoftTable.class);
        assertTrue("Must contain Kuta/Porutham scoring table", !tables.isEmpty());

        renderOffscreen(view, 750, 400);
    }

    @Test
    public void testLegacyMuhurthaPanel() {
        MuhurthaPanel panel = new MuhurthaPanel(muhurtha, null);
        assertNotNull("MuhurthaPanel created", panel);

        List<AstrosoftTable> tables = findComponents(panel, AstrosoftTable.class);
        assertEquals("Must contain Muhurtha table", 1, tables.size());

        renderOffscreen(panel, 800, 500);
    }

    @Test
    public void testLegacyFindNameView() {
        FindNameView view = new FindNameView();
        assertNotNull("FindNameView created", view);

        List<JTabbedPane> tabs = findComponents(view, JTabbedPane.class);
        assertEquals("Must contain Numerology tabbed pane", 1, tabs.size());
        assertEquals("Must have Search and Add tabs", 2, tabs.get(0).getTabCount());

        renderOffscreen(view, 700, 436);
    }

    @Test
    public void testLegacyHoroscopeDashboard() {
        app.astrosoft.ui.view.InfoView infoView = new app.astrosoft.ui.view.InfoView(h.getHoroscopeInfo(), new Point(20, 20));
        app.astrosoft.ui.view.RelativePlanetView relativePlanets = new app.astrosoft.ui.view.RelativePlanetView(h.getPlanetaryInfo());
        ShadBalaBarView shadbalaBar = new ShadBalaBarView(h.getShadBala());

        Chart rasi = new Chart(new app.astrosoft.beans.PlanetChartData(Varga.Rasi, h.getPlanetaryInfo()), new Dimension(418, 365));
        Chart navamsa = new Chart(new app.astrosoft.beans.PlanetChartData(Varga.Navamsa, h.getPlanetaryInfo()), new Dimension(418, 365));
        javax.swing.JPanel charts = new javax.swing.JPanel(new java.awt.GridLayout(1, 2, 22, 0));
        charts.add(rasi);
        charts.add(navamsa);

        javax.swing.JComponent ashtavargaGrid = AshtavargaView.createAshtavargaGridPanel(h.getAshtaVarga(), h.getAscendant(), h.getRasi(), h.getPlanetRasis());

        app.astrosoft.ui.view.HoroscopeDashboard dashboard = new app.astrosoft.ui.view.HoroscopeDashboard(
                infoView, relativePlanets, shadbalaBar, charts, ashtavargaGrid, false, c -> {});
        assertNotNull("Dashboard created", dashboard);

        renderOffscreen(dashboard, 1428, 900);
    }

    @Test
    public void testLegacyViewsMountingViaViewManager() throws Exception {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        AstroSoft frame = null;
        try {
            frame = new AstroSoft();
            frame.computeHoroscope(h.getBirthData());

            // 1. View -> Chart
            frame.viewChanged(View.CHART_VIEW);
            assertEquals("Current view must be CHART_VIEW", View.CHART_VIEW, frame.getCurrentView());
            assertNotNull("HoroscopeDashboard must be mounted", frame.getCurrentDashboard());

            // 2. View -> Dasa
            frame.viewChanged(View.DASAS_VIEW);
            assertEquals("Current view must be DASAS_VIEW", View.DASAS_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be VimDasaView", frame.getHome().getComponent(0) instanceof VimDasaView);

            // 3. View -> Planetary Position
            frame.viewChanged(View.PLANET_POS_VIEW);
            assertEquals("Current view must be PLANET_POS_VIEW", View.PLANET_POS_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be PlanetView", frame.getHome().getComponent(0) instanceof PlanetView);

            // 4. View -> House Position
            frame.viewChanged(View.BHAVA_POS_VIEW);
            assertEquals("Current view must be BHAVA_POS_VIEW", View.BHAVA_POS_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be BhavaView", frame.getHome().getComponent(0) instanceof BhavaView);

            // 5. View -> Divisional Charts
            frame.viewChanged(View.DIV_CHART_VIEW);
            assertEquals("Current view must be DIV_CHART_VIEW", View.DIV_CHART_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be VargaChartView", frame.getHome().getComponent(0) instanceof VargaChartView);

            // 6. View -> Ashtavarga
            frame.viewChanged(View.ASHTAVARGA_VIEW);
            assertEquals("Current view must be ASHTAVARGA_VIEW", View.ASHTAVARGA_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be AshtavargaView", frame.getHome().getComponent(0) instanceof AshtavargaView);

            // 7. View -> Shadbala
            frame.viewChanged(View.SHADBALA_VIEW);
            assertEquals("Current view must be SHADBALA_VIEW", View.SHADBALA_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be ShadBalaView", frame.getHome().getComponent(0) instanceof ShadBalaView);

            // 8. View -> Yoga Combinations
            frame.viewChanged(View.YOGA_COMBINATIONS_VIEW);
            assertEquals("Current view must be YOGA_COMBINATIONS_VIEW", View.YOGA_COMBINATIONS_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be YogaCombinationsView", frame.getHome().getComponent(0) instanceof YogaCombinationsView);

            // 9. View -> Ephemeris
            frame.viewChanged(View.EPHEMERIS_VIEW);
            assertEquals("Current view must be EPHEMERIS_VIEW", View.EPHEMERIS_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be EphemerisView", frame.getHome().getComponent(0) instanceof EphemerisView);

            // 10. Numerology -> Find Name
            frame.viewChanged(View.FIND_NAME_VIEW);
            assertEquals("Current view must be FIND_NAME_VIEW", View.FIND_NAME_VIEW, frame.getCurrentView());
            assertTrue("Mounted view must be FindNameView", frame.getHome().getComponent(0) instanceof FindNameView);
        } finally {
            if (frame != null) {
                frame.dispose();
            }
        }
    }
}
