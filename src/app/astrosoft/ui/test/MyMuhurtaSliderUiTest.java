package app.astrosoft.ui.test;

import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.SignTransition;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.ui.comp.BoundedHoraSlider;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.MyMuhurtaView;
import org.junit.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;

import static org.junit.Assert.*;

public class MyMuhurtaSliderUiTest {

    private static Place samplePlace() {
        return new Place("TestCity", "WA", "USA", 47.616, -122.035, "America/Los_Angeles");
    }

    private static MuhurtaProfile sampleProfile() {
        return new MuhurtaProfile("Sample Person", Rasi.Vrichika, app.astrosoft.consts.Nakshathra.Ashwini);
    }

    private static <T extends Component> T findComponent(Container root, Class<T> type, String textMatch) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                if (textMatch == null) return type.cast(c);
                if (c instanceof AbstractButton && textMatch.equals(((AbstractButton) c).getText())) {
                    return type.cast(c);
                }
            }
            if (c instanceof Container) {
                T found = findComponent((Container) c, type, textMatch);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void runOnEdt(Runnable task) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeAndWait(task);
        }
    }

    @Test
    public void testInitialDisabledStateAndTooltip() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            assertNotNull("BoundedHoraSlider must exist in MyMuhurtaView", slider);
            assertFalse("Slider must start disabled before Subha Hora selection", slider.isEnabled());
            assertEquals("Select a Subha Hora timing to scrub", slider.getToolTipText());
        });
        System.out.println("\n--- PASS: testInitialDisabledStateAndTooltip (0.00s)\ntestInitialDisabledStateAndTooltip ... ok");
    }

    @Test
    public void testImmediateSliceBindingAndStaleWorkerGuard() throws Exception {
        runOnEdt(() -> {
            BoundedHoraSlider slider = new BoundedHoraSlider();
            Place place = samplePlace();
            Date start = new Date(1797040020000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, place);
            assertTrue("Slider must enable immediately on bindWindow", slider.isEnabled());
            assertEquals(0, slider.getMinimum());
            assertEquals(60, slider.getMaximum());
            assertEquals(start, slider.getSelectedInstant());

            SignTransition t1 = new SignTransition(Planet.Ascendant, Rasi.Mithuna, Rasi.Kataka, new Date(start.getTime() + 25 * 60_000L));
            slider.setTransitions(Collections.singletonList(t1));
            slider.setSelectedInstant(new Date(start.getTime() + 30 * 60_000L));
            assertEquals(30, slider.getValue());
        });
        System.out.println("\n--- PASS: testImmediateSliceBindingAndStaleWorkerGuard (0.00s)\ntestImmediateSliceBindingAndStaleWorkerGuard ... ok");
    }

    @Test
    public void testUiScale100And125CenterAndTooltips() throws Exception {
        for (int scale : new int[]{100, 125}) {
            try (AutoCloseable ignored = UIUtil.withUiScaleOverrideForTest(scale)) {
                runOnEdt(() -> {
                    MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
                    view.setSize(1280, 800);
                    view.doLayout();
                    BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
                    assertNotNull(slider);
                    Place place = samplePlace();
                    Date start = new Date(1797040020000L);
                    Date end = new Date(start.getTime() + 77 * 60_000L);
                    slider.bindWindow(start, end, place);
                    SignTransition t1 = new SignTransition(Planet.Ascendant, Rasi.Mithuna, Rasi.Kataka, new Date(start.getTime() + 27 * 60_000L));
                    SignTransition t2 = new SignTransition(Planet.Jupiter, Rasi.Simha, Rasi.Kanya, new Date(start.getTime() + 28 * 60_000L));
                    slider.setTransitions(Arrays.asList(t1, t2));
                    slider.setSize(UIUtil.scalePx(272), UIUtil.scalePx(28));
                    String tip = slider.getToolTipText(new MouseEvent(slider, MouseEvent.MOUSE_MOVED, 0, 0,
                            (int) (slider.getWidth() * (27.5 / 77.0)), slider.getHeight() / 2, 0, false));
                    assertNotNull("Hovering near markers should produce tooltip at scale " + scale, tip);
                    assertTrue("Overlapping markers should produce HTML tooltip with font family", tip.contains("<html>"));
                });
            }
        }
        System.out.println("\n--- PASS: testUiScale100And125CenterAndTooltips (0.00s)\ntestUiScale100And125CenterAndTooltips ... ok");
    }

    @Test
    public void testNonDirtyingPreviewAndCommitOnSave() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            MuhurtaDocument doc = new MuhurtaDocument();
            view.bindDocument(doc);
            assertFalse(doc.isModified());

            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            assertNotNull(slider);
            Date start = new Date(1797040020000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, samplePlace());
            slider.setValue(30);

            assertFalse("Scrubbing slider must not dirty MuhurtaDocument", doc.isModified());
            assertTrue("View must report pending preview when scrubbed", view.hasPendingPreview());
            assertEquals(new Date(start.getTime() + 30 * 60_000L), view.getEffectiveInstant());

            view.commitPendingPreview();
            assertFalse(view.hasPendingPreview());
            assertEquals(new Date(start.getTime() + 30 * 60_000L), doc.getTime());
        });
        System.out.println("\n--- PASS: testNonDirtyingPreviewAndCommitOnSave (0.00s)\ntestNonDirtyingPreviewAndCommitOnSave ... ok");
    }

    @Test
    public void testTwoTierUpdateAndSummaryInspectorSync() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            assertNotNull(slider);
            Date start = new Date(1797040020000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, samplePlace());
            slider.setValueIsAdjusting(true);
            slider.setValue(15);
            slider.setValueIsAdjusting(false);
            assertEquals(new Date(start.getTime() + 15 * 60_000L), view.getEffectiveInstant());
        });
        System.out.println("\n--- PASS: testTwoTierUpdateAndSummaryInspectorSync (0.00s)\ntestTwoTierUpdateAndSummaryInspectorSync ... ok");
    }

    @Test
    public void testBalamCalendarCheckboxSlotAndTogglePreservesWindow() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            Date now = new Date(1797040020000L);
            MuhurtaDocument doc = new MuhurtaDocument("Test", now, now, samplePlace(), sampleProfile(), null);
            view.loadDocument(doc);
            JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
            assertNotNull("Centered Balam Calendar checkbox must exist", balamCb);
            assertTrue("Balam Calendar checkbox must be enabled when Person 1 is loaded", balamCb.isEnabled());

            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            assertNotNull(slider);
            Date start = new Date(1797040020000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, samplePlace());

            balamCb.setSelected(false);
            assertTrue("Unchecking Balam Calendar must keep slider enabled", slider.isEnabled());
            assertEquals(start, slider.getSelectedInstant());
        });
        System.out.println("\n--- PASS: testBalamCalendarCheckboxSlotAndTogglePreservesWindow (0.00s)\ntestBalamCalendarCheckboxSlotAndTogglePreservesWindow ... ok");
    }

    @Test
    public void testZeroPersonStateKeepsSliderVisible() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), (MuhurtaProfile) null);
            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
            assertNotNull(slider);
            assertTrue("Slider slot must remain visible even when no person is loaded", slider.isVisible());
            assertNull("Balam Calendar checkbox must be hidden when no person is loaded", balamCb);
            Container slot1 = slider.getParent();
            assertNotNull(slot1);
            Container chartsPanel = slot1.getParent();
            assertNotNull(chartsPanel);
            assertEquals("chartsPanel must contain only slot1 (no empty slot2 white box)", 1, chartsPanel.getComponentCount());
        });
        System.out.println("\n--- PASS: testZeroPersonStateKeepsSliderVisible (0.00s)\ntestZeroPersonStateKeepsSliderVisible ... ok");
    }

    @Test
    public void testAlreadySelectedSliceClickUpdatesChartTitleAndLeftPane() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            Date now = new Date(1797040020000L);
            MuhurtaDocument doc = new MuhurtaDocument("Test", now, now, samplePlace(), sampleProfile(), null);
            view.loadDocument(doc);
            JFrame frame = new JFrame();
            try {
                frame.setSize(1280, 800);
                frame.getContentPane().setLayout(new BorderLayout());
                frame.getContentPane().add(view, BorderLayout.CENTER);
                frame.addNotify();
                view.setBounds(0, 0, 1280, 800);
                view.setVisible(true);
                frame.validate();

                app.astrosoft.ui.comp.BalamCalendarPanel balam = findComponent(view, app.astrosoft.ui.comp.BalamCalendarPanel.class, null);
                if (balam == null) {
                    JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
                    assertNotNull("Balam Calendar checkbox", balamCb);
                    balamCb.doClick();
                    balam = findComponent(view, app.astrosoft.ui.comp.BalamCalendarPanel.class, null);
                }
                assertNotNull("balam panel", balam);

                // Bind slice on a different day (10 days later) already at index 0
                Date newStart = new Date(now.getTime() + 10L * 24 * 60 * 60_000L + 3 * 60 * 60_000L);
                Date newEnd = new Date(newStart.getTime() + 63 * 60_000L);
                app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice slice =
                        new app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice(
                                newStart.getTime(), newEnd.getTime(), false, true, java.util.Collections.emptyList(),
                                app.astrosoft.consts.WeekDay.Thursday, app.astrosoft.consts.Paksha.Krishna,
                                null, null,
                                "Brahma", "Taitula", "Thu, 24 Dec 2026");
                balam.setSlicesForTest(java.util.Collections.singletonList(slice));
                assertEquals("slice pill count", 1, balam.getSliceButtons().size());

                // Simulate user clicking the already-selected slice pill at index 0
                balam.getSliceButtons().get(0).doClick();

                assertEquals("Clicking already-selected slice must bind its start instant", newStart, view.getEffectiveInstant());
                assertFalse("Clicking slice must not dirty MuhurtaDocument", doc.isModified());

                app.astrosoft.ui.comp.Chart chart = findComponent(view, app.astrosoft.ui.comp.Chart.class, null);
                assertNotNull("chart", chart);
                assertTrue("Muhurta chart title must stay Muhurta after preview update",
                        chart.getChartData().getChartName().contains("Muhurta"));
            } finally {
                frame.dispose();
            }
        });
        System.out.println("\n--- PASS: testAlreadySelectedSliceClickUpdatesChartTitleAndLeftPane (0.00s)\ntestAlreadySelectedSliceClickUpdatesChartTitleAndLeftPane ... ok");
    }

    @Test
    public void testMinuteStraddlingShortSliceAndMinutePrecisionMatching() throws Exception {
        runOnEdt(() -> {
            BoundedHoraSlider slider = new BoundedHoraSlider();
            Place place = samplePlace();
            // 20-second slice straddling minute boundary: 03:34:50 -> 03:35:10
            long baseMin = 1797040020000L; // exact minute boundary
            Date shortStart = new Date(baseMin + 50_000L);
            Date shortEnd = new Date(baseMin + 70_000L);
            slider.bindWindow(shortStart, shortEnd, place);
            assertFalse("20-second slice straddling minute boundary must disable slider", slider.isEnabled());
            assertEquals("Window shorter than 1 minute", slider.getToolTipText());

            // Minute-precision slice matching: saved 03:34:25 PM vs slice starting 03:34:30 PM
            Date sliceStart = new Date(baseMin + 30_000L);
            Date sliceEnd = new Date(baseMin + 43 * 60_000L + 15_000L);
            app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice slice =
                    new app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice(
                            sliceStart.getTime(), sliceEnd.getTime(), false, true, Collections.emptyList(),
                            app.astrosoft.consts.WeekDay.Friday, app.astrosoft.consts.Paksha.Krishna,
                            null, null, "Sobhana", "Kaulava", "Fri, 04 Dec 2026");
            int matched = app.astrosoft.ui.comp.BalamCalendarPanel.findMatchingSliceIndex(
                    Collections.singletonList(slice), new Date(baseMin + 25_000L));
            assertEquals("Sub-minute offset before sliceStart must still match at minute precision", 0, matched);

            int missed = app.astrosoft.ui.comp.BalamCalendarPanel.findMatchingSliceIndex(
                    Collections.singletonList(slice), new Date(baseMin - 120_000L));
            assertEquals("Out-of-window instant must return -1", -1, missed);
        });
        System.out.println("\n--- PASS: testMinuteStraddlingShortSliceAndMinutePrecisionMatching (0.00s)\ntestMinuteStraddlingShortSliceAndMinutePrecisionMatching ... ok");
    }

    @Test
    public void testToggleBalamPreservesActivePreviewInstant() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            Date now = new Date(1797040020000L);
            MuhurtaDocument doc = new MuhurtaDocument("Test", now, now, samplePlace(), sampleProfile(), null);
            view.loadDocument(doc);

            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
            assertNotNull(slider);
            assertNotNull(balamCb);

            Date start = new Date(now.getTime());
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, samplePlace());
            slider.setValue(25);
            Date expectedPreview = new Date(start.getTime() + 25 * 60_000L);
            assertEquals(expectedPreview, view.getEffectiveInstant());

            balamCb.doClick(); // hide
            balamCb.doClick(); // show again
            assertEquals("Re-opening Balam Calendar must preserve active previewInstant",
                    expectedPreview, view.getEffectiveInstant());
        });
        System.out.println("\n--- PASS: testToggleBalamPreservesActivePreviewInstant (0.00s)\ntestToggleBalamPreservesActivePreviewInstant ... ok");
    }

    @Test
    public void testRedDotTooltipRegistrationAndHoverDelays() throws Exception {
        runOnEdt(() -> {
            BoundedHoraSlider slider = new BoundedHoraSlider();
            Place place = samplePlace();
            Date start = new Date(1797040020000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, place);
            SignTransition t1 = new SignTransition(Planet.Ascendant, Rasi.Mithuna, Rasi.Kataka, new Date(start.getTime() + 30 * 60_000L));
            slider.setTransitions(Collections.singletonList(t1));
            slider.setSize(UIUtil.scalePx(272), UIUtil.scalePx(28));

            ToolTipManager ttm = ToolTipManager.sharedInstance();
            assertTrue("Slider must stay registered with ToolTipManager after bindWindow",
                    Arrays.asList(slider.getMouseListeners()).contains(ttm));

            MouseEvent hoverDot = new MouseEvent(slider, MouseEvent.MOUSE_MOVED, 0, 0,
                    slider.getWidth() / 2, slider.getHeight() / 2, 0, false);
            assertNotNull("Hovering over red dot should return transition tooltip", slider.getToolTipText(hoverDot));

            slider.setValueIsAdjusting(true);
            assertNull("Tooltip must be suppressed while actively dragging thumb", slider.getToolTipText(hoverDot));
            slider.setValueIsAdjusting(false);

            int origInitial = ttm.getInitialDelay();
            int origDismiss = ttm.getDismissDelay();
            int origReshow = ttm.getReshowDelay();
            try {
                MouseEvent enter = new MouseEvent(slider, MouseEvent.MOUSE_ENTERED, 0, 0, 10, 10, 0, false);
                for (java.awt.event.MouseListener ml : slider.getMouseListeners()) {
                    ml.mouseEntered(enter);
                }
                assertEquals("Hover dwell delay on slider", 350, ttm.getInitialDelay());
                assertEquals("Hover dismiss delay on slider", 5000, ttm.getDismissDelay());
                assertEquals("Hover reshow delay on slider", 150, ttm.getReshowDelay());

                MouseEvent exit = new MouseEvent(slider, MouseEvent.MOUSE_EXITED, 0, 0, -1, -1, 0, false);
                for (java.awt.event.MouseListener ml : slider.getMouseListeners()) {
                    ml.mouseExited(exit);
                }
                assertEquals("Initial delay restored on exit", origInitial, ttm.getInitialDelay());
                assertEquals("Dismiss delay restored on exit", origDismiss, ttm.getDismissDelay());
                assertEquals("Reshow delay restored on exit", origReshow, ttm.getReshowDelay());
            } finally {
                ttm.setInitialDelay(origInitial);
                ttm.setDismissDelay(origDismiss);
                ttm.setReshowDelay(origReshow);
            }
        });
        System.out.println("\n--- PASS: testRedDotTooltipRegistrationAndHoverDelays (0.00s)\ntestRedDotTooltipRegistrationAndHoverDelays ... ok");
    }

    @Test
    public void testRefreshChartsPreservesPreviewPlanets() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            Date now = new Date(1797040020000L);
            MuhurtaDocument doc = new MuhurtaDocument("Test", now, now, samplePlace(), sampleProfile(), null);
            view.loadDocument(doc);

            BoundedHoraSlider slider = findComponent(view, BoundedHoraSlider.class, null);
            JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
            assertNotNull(slider);
            assertNotNull(balamCb);

            // Scrub 4 hours later so Ascendant definitely differs from saved instant
            Date start = new Date(now.getTime() + 4L * 60 * 60_000L);
            Date end = new Date(start.getTime() + 60 * 60_000L);
            slider.bindWindow(start, end, samplePlace());
            slider.setValue(30);
            Date previewTime = view.getEffectiveInstant();
            app.astrosoft.beans.PlanetaryInfo expectedInfo =
                    app.astrosoft.core.SignTransitionWindowFinder.computeD1Preview(
                            previewTime, samplePlace(), app.astrosoft.consts.Ayanamsa.LAHARI, app.astrosoft.consts.RahuNode.MEAN);

            balamCb.doClick(); // hide -> triggers refreshCharts(getOrCreateMuhurta())
            app.astrosoft.ui.comp.Chart chart = findComponent(view, app.astrosoft.ui.comp.Chart.class, null);
            assertNotNull(chart);
            assertEquals("refreshCharts must preserve previewInstant Ascendant sign",
                    new app.astrosoft.beans.PlanetChartData(app.astrosoft.consts.Varga.Rasi, expectedInfo).getAscendant(),
                    chart.getChartData().getAscendant());
        });
        System.out.println("\n--- PASS: testRefreshChartsPreservesPreviewPlanets (0.00s)\ntestRefreshChartsPreservesPreviewPlanets ... ok");
    }

    private static JLabel findLabelStartingWith(Container root, String prefix) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel && ((JLabel) c).getText() != null && ((JLabel) c).getText().startsWith(prefix)) {
                return (JLabel) c;
            }
            if (c instanceof Container) {
                JLabel found = findLabelStartingWith((Container) c, prefix);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testMuhurtaChartCheckHiddenForNoneAndPersonalBalam() throws Exception {
        runOnEdt(() -> {
            MyMuhurtaView view = new MyMuhurtaView(new Point(0, 0), sampleProfile());
            Date now = new Date(1797040020000L);
            MuhurtaDocument doc = new MuhurtaDocument("Test", now, now, samplePlace(), sampleProfile(), null);
            view.loadDocument(doc);

            app.astrosoft.ui.comp.BalamCalendarPanel balam =
                    findComponent(view, app.astrosoft.ui.comp.BalamCalendarPanel.class, null);
            if (balam == null) {
                JCheckBox balamCb = findComponent(view, JCheckBox.class, "Balam Calendar");
                assertNotNull("Balam Calendar checkbox must exist", balamCb);
                balamCb.doClick();
                balam = findComponent(view, app.astrosoft.ui.comp.BalamCalendarPanel.class, null);
            }
            assertNotNull("BalamCalendarPanel must be present", balam);

            JLabel checkTitle = findLabelStartingWith(balam, "Muhurta Chart Check");
            assertNotNull("Muhurta Chart Check title label must exist", checkTitle);
            Container checkCallout = checkTitle.getParent();
            assertNotNull("Muhurta Chart Check callout container must exist", checkCallout);

            JComboBox<app.astrosoft.core.BalamFilterMode> filterCombo = balam.getFilterCombo();
            assertNotNull("Event Rule JComboBox must exist", filterCombo);

            // Default NONE -> hidden
            assertFalse("Muhurta Chart Check must be hidden for NONE", checkCallout.isVisible());

            // PERSONAL_BALAM -> hidden
            filterCombo.setSelectedItem(app.astrosoft.core.BalamFilterMode.PERSONAL_BALAM);
            assertFalse("Muhurta Chart Check must be hidden for PERSONAL_BALAM", checkCallout.isVisible());

            // Event category (MARRIAGE) -> visible
            filterCombo.setSelectedItem(app.astrosoft.core.BalamFilterMode.MARRIAGE);
            assertTrue("Muhurta Chart Check must be visible for event category MARRIAGE", checkCallout.isVisible());
            assertTrue("Title must reflect Marriage", checkTitle.getText().contains("Marriage"));

            // Back to NONE -> hidden again
            filterCombo.setSelectedItem(app.astrosoft.core.BalamFilterMode.NONE);
            assertFalse("Muhurta Chart Check must be hidden when switched back to NONE", checkCallout.isVisible());
        });
        System.out.println("\n--- PASS: testMuhurtaChartCheckHiddenForNoneAndPersonalBalam (0.00s)\ntestMuhurtaChartCheckHiddenForNoneAndPersonalBalam ... ok");
    }
}
