package app.astrosoft.core.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

import org.junit.Test;

import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.ui.comp.BalamCalendarPanel;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.MyMuhurtaView;

public class MyMuhurtaUiScaleTest {

    private static final int[] SCALES = { 100, 150, 200 };
    private static final int[][] VIEWPORTS = {
        { 1280, 800 },
        { 1500, 700 },
        { 1920, 1080 }
    };

    @Test
    public void testMultiScaleAndViewportLayouts() throws Exception {
        Horoscope h1 = Horoscope.createFromFile("tests/charts/sample_chart_1.ash");
        Horoscope h2 = Horoscope.createFromFile("tests/charts/sample_chart_2.ash");
        assertNotNull("Fixture sample_chart_1.ash must load", h1);
        assertNotNull("Fixture sample_chart_2.ash must load", h2);
        MuhurtaProfile profile1 = new MuhurtaProfile(h1);
        MuhurtaProfile profile2 = new MuhurtaProfile(h2);

        for (int scale : SCALES) {
            try (AutoCloseable ignored = UIUtil.withUiScaleOverrideForTest(scale)) {
                for (int[] vp : VIEWPORTS) {
                    int vw = vp[0];
                    int vh = vp[1];
                    runOnEdt(() -> verifyViewportAtScale(profile1, profile2, scale, vw, vh));
                }
            }
        }
    }

    private void verifyViewportAtScale(MuhurtaProfile profile1, MuhurtaProfile profile2, int scale, int vw, int vh) {
        JPanel host = new JPanel(new BorderLayout());
        host.setSize(vw, vh);

        MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), profile1);
        MuhurtaDocument doc = new MuhurtaDocument();
        doc.setPerson1(profile1);
        doc.setPerson2(profile2);
        view.loadDocument(doc);
        host.add(view, BorderLayout.CENTER);
        layoutRecursively(host, vw, vh);

        // 1. Verify Chart opt-in font clamp is enabled across all 3 Rasi charts
        List<Chart> charts = findAll(view, Chart.class);
        assertEquals("MyMuhurtaView should render 3 Rasi charts when Person 1 & Person 2 are loaded", 3, charts.size());
        for (Chart c : charts) {
            assertTrue("Chart inside MyMuhurtaView should enable clampFontToChartBounds", c.isClampFontToChartBounds());
        }

        // 2. Verify key MyMuhurtaView buttons and Balam Calendar checkbox fit their preferred sizes
        JCheckBox balamCheck = null;
        for (JCheckBox cb : findAll(view, JCheckBox.class)) {
            if ("Balam Calendar".equals(cb.getText())) {
                balamCheck = cb;
                break;
            }
        }
        assertNotNull("Balam Calendar checkbox should exist", balamCheck);
        assertTrue("Balam Calendar checkbox width must fit preferred size", balamCheck.getWidth() >= balamCheck.getPreferredSize().width);
        assertButtonFits(view.getPerson1Btn(), scale, vw, vh);
        assertButtonFits(view.getPerson2Btn(), scale, vw, vh);

        JButton summarizeBtn = findButtonByText(view, "Summarize");
        assertNotNull("Summarize button should exist", summarizeBtn);
        assertButtonFits(summarizeBtn, scale, vw, vh);

        JButton editBtn = findButtonByText(view, "Edit Date/Time");
        assertNotNull("Edit Date/Time button should exist", editBtn);
        assertButtonFits(editBtn, scale, vw, vh);

        // 3. Verify Scrollable viewport tracking on summaryInspectorPanel
        List<Scrollable> scrollables = findAll(view, Scrollable.class);
        boolean foundSummaryScrollable = false;
        for (Scrollable s : scrollables) {
            if (s instanceof JPanel) {
                assertTrue("Viewport-tracking panel must track viewport width", s.getScrollableTracksViewportWidth());
                assertFalse("Viewport-tracking panel must not lock viewport height", s.getScrollableTracksViewportHeight());
                foundSummaryScrollable = true;
            }
        }
        assertTrue("Expected at least one Scrollable JPanel in MyMuhurtaView", foundSummaryScrollable);

        // 4. Verify < 920 logical-px vertical reflow vs side-by-side layout
        boolean expectedVertical = (vw / (scale / 100.0)) < 920.0;
        JPanel mainPanel = (JPanel) view.getComponent(0);
        Component leftCol = null;
        Component flyoutHost = null;
        for (Component c : mainPanel.getComponents()) {
            Object constraint = ((BorderLayout) mainPanel.getLayout()).getConstraints(c);
            if (BorderLayout.CENTER.equals(constraint)) {
                flyoutHost = c;
            } else {
                leftCol = c;
            }
        }
        assertNotNull("leftColumn must exist", leftCol);
        assertNotNull("flyoutHost must exist", flyoutHost);
        if (expectedVertical) {
            assertTrue("Expected vertical reflow (NORTH) at " + vw + "x" + vh + " @" + scale + "%",
                    leftCol.getY() < flyoutHost.getY() && flyoutHost.getHeight() > 0);
        } else {
            assertTrue("Expected side-by-side (WEST) at " + vw + "x" + vh + " @" + scale + "%",
                    leftCol.getX() < flyoutHost.getX() && flyoutHost.getWidth() > 0);
        }

        // 5. Open BalamCalendarPanel and verify its controls, Scrollable inspector, and SliceList
        balamCheck.doClick();
        layoutRecursively(host, vw, vh);

        BalamCalendarPanel balam = view.getBalamPanel();
        assertNotNull("BalamCalendarPanel should open", balam);
        assertTrue("BalamCalendarPanel must have positive bounds at " + vw + "x" + vh + " @" + scale + "%",
                balam.getWidth() > 0 && balam.getHeight() > 0);

        JButton prevBtn = findButtonByText(balam, "< Prev Month");
        JButton nextBtn = findButtonByText(balam, "Next Month >");
        assertNotNull(prevBtn);
        assertNotNull(nextBtn);
        assertButtonFits(prevBtn, scale, vw, vh);
        assertButtonFits(nextBtn, scale, vw, vh);

        List<Scrollable> balamScrollables = findAll(balam, Scrollable.class);
        boolean foundBalamInspector = false;
        for (Scrollable s : balamScrollables) {
            if (s instanceof JPanel) {
                assertTrue("Balam inspectorContent must track viewport width", s.getScrollableTracksViewportWidth());
                assertFalse("Balam inspectorContent must not lock viewport height", s.getScrollableTracksViewportHeight());
                foundBalamInspector = true;
            }
        }
        assertTrue("Expected Scrollable inspectorContent in BalamCalendarPanel", foundBalamInspector);

        assertNotNull("Slice pill list must not be null", balam.getSliceButtons());
        for (javax.swing.JToggleButton pill : balam.getSliceButtons()) {
            assertTrue("Slice pill preferred height should be positive", pill.getPreferredSize().height > 0);
        }

        List<JScrollPane> scrolls = findAll(balam, JScrollPane.class);
        assertFalse("BalamCalendarPanel should have scroll panes", scrolls.isEmpty());
        assertEquals(scale, UIUtil.getUiScalePercent());
    }

    private static void assertButtonFits(JButton btn, int scale, int vw, int vh) {
        Dimension pref = btn.getPreferredSize();
        assertTrue("Button '" + btn.getText() + "' width " + btn.getWidth() + " < pref " + pref.width
                + " at " + vw + "x" + vh + " @" + scale + "%", btn.getWidth() >= pref.width);
        assertTrue("Button '" + btn.getText() + "' height " + btn.getHeight() + " < pref " + pref.height
                + " at " + vw + "x" + vh + " @" + scale + "%", btn.getHeight() >= pref.height);
    }

    private static void layoutRecursively(Container root, int w, int h) {
        root.setSize(w, h);
        doLayoutPass(root, true);
        doLayoutPass(root, false);
    }

    private static void doLayoutPass(Container c, boolean dispatchResize) {
        c.invalidate();
        c.doLayout();
        if (dispatchResize) {
            c.dispatchEvent(new ComponentEvent(c, ComponentEvent.COMPONENT_RESIZED));
            c.doLayout();
        }
        for (Component child : c.getComponents()) {
            if (child instanceof Container) {
                doLayoutPass((Container) child, dispatchResize);
            }
        }
    }

    private static JButton findButtonByText(Container root, String text) {
        for (JButton b : findAll(root, JButton.class)) {
            if (text.equals(b.getText())) {
                return b;
            }
        }
        return null;
    }

    private static <T> List<T> findAll(Container root, Class<T> type) {
        List<T> result = new ArrayList<>();
        collect(root, type, result);
        return result;
    }

    private static <T> void collect(Container root, Class<T> type, List<T> out) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                out.add(type.cast(c));
            }
            if (c instanceof Container) {
                collect((Container) c, type, out);
            }
        }
    }

    private static void runOnEdt(Runnable r) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeAndWait(r);
        }
    }
}
