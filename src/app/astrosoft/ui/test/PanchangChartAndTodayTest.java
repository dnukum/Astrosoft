package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

import javax.swing.JButton;
import javax.swing.JLabel;

import org.junit.Test;

import app.astrosoft.beans.Place;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Karana;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Thithi;
import app.astrosoft.consts.WeekDay;
import app.astrosoft.consts.Yoga;
import app.astrosoft.core.Panchang;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.PanchangView;

/**
 * Verifies Tier 1/2 Panchang fields, Muhurtha additions, Transit Chart Quick Step
 * navigation, Today/Edit controls, view-local Place isolation, and 100%/125% UI scaling.
 */
public class PanchangChartAndTodayTest {

	@Test
	public void testConstsLordsAndNityaDevi() {
		assertEquals(Planet.Saturn, WeekDay.Saturday.getLord());
		assertEquals(Planet.Moon, Thithi.Dvithiyai.getLord());
		assertEquals("Bhaga Maalini", Thithi.Dvithiyai.getNityaDevi());
		assertEquals(Planet.Sun, Yoga.Subha.getLord());
		assertEquals(Planet.Mercury, Karana.Taitula.getLord());
	}

	@Test
	public void testQuickStepTodayAndEditControls() {
		TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata");
		Calendar cal = new GregorianCalendar(ist);
		cal.set(2024, Calendar.JANUARY, 31, 14, 30, 0);
		cal.set(Calendar.MILLISECOND, 0);
		Place chennai = new Place("Chennai", "TN", "India", 13.0827, 80.2707, "Asia/Kolkata");

		Panchang initial = new Panchang(cal.getTime(), chennai, true);
		PanchangView view = new PanchangView(initial, new Point(0, 0));

		// Top toolbar / .ash loading removed; Today and Edit... live in Current Date/Time header
		assertNull("Load Chart (.ash)... must be removed", findButton(view, "Load Chart (.ash)..."));
		JButton todayBtn = findButton(view, "Today");
		JButton editBtn = findButton(view, "Edit...");
		assertNotNull("Today button must exist", todayBtn);
		assertNotNull("Edit... button must exist", editBtn);
		assertTrue("Transit Chart title must exist", hasLabelContaining(view, "Transit Chart"));
		assertTrue("Quick Step header must exist", hasLabelContaining(view, "Quick Step"));

		AstrosoftTable table = findFirst(view, AstrosoftTable.class);
		assertNotNull("Panchanga table must exist", table);
		assertEquals(5, table.getRowCount());
		assertEquals(4, table.getColumnCount());
		assertEquals("Vara (Solar)", table.getValueAt(0, 0));
		assertEquals(DisplayStrings.THITHI_STR.toString(), table.getValueAt(1, 0));
		assertTrue("Tithi % left formatted", table.getValueAt(1, 2).toString().endsWith("%"));

		List<JButton> prevBtns = findAllButtons(view, "<");
		List<JButton> nextBtns = findAllButtons(view, ">");
		assertEquals("Three < step buttons (Day, Month, Year)", 3, prevBtns.size());
		assertEquals("Three > step buttons (Day, Month, Year)", 3, nextBtns.size());

		// Step Month > from Jan 31, 2024 -> Feb 29, 2024 (leap year clamp)
		nextBtns.get(1).doClick();
		assertTrue("Badge switches to Custom after stepping", hasLabelContaining(view, "Custom"));
		assertEquals(2024, view.getPanchang().getDate().get(Calendar.YEAR));
		assertEquals(Calendar.FEBRUARY, view.getPanchang().getDate().get(Calendar.MONTH));
		assertEquals(29, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));

		// Step Year > from Feb 29, 2024 -> Feb 28, 2025 (non-leap year clamp)
		nextBtns.get(2).doClick();
		assertEquals(2025, view.getPanchang().getDate().get(Calendar.YEAR));
		assertEquals(Calendar.FEBRUARY, view.getPanchang().getDate().get(Calendar.MONTH));
		assertEquals(28, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));

		// Step Day > from Feb 28, 2025 -> Mar 1, 2025
		nextBtns.get(0).doClick();
		assertEquals(Calendar.MARCH, view.getPanchang().getDate().get(Calendar.MONTH));
		assertEquals(1, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));

		// Step Day < back to Feb 28, 2025
		prevBtns.get(0).doClick();
		assertEquals(Calendar.FEBRUARY, view.getPanchang().getDate().get(Calendar.MONTH));
		assertEquals(28, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));

		// Click Today
		todayBtn.doClick();
		assertTrue("Badge switches to Today (Live)", hasLabelContaining(view, "Today (Live)"));
		assertTrue("Top card title remains Current Date/Time", hasLabelContaining(view, "Current Date/Time"));

		// Verify chart presence, unclipped controls, exact table row heights/zero gap, and offscreen paint
		assertNotNull("Transit Chart must exist", findFirst(view, Chart.class));
		view.setSize(990, 600);
		layoutTree(view);
		assertEquals("Tithi row height must remain 44px after refresh", 44, table.getRowHeight(1));
		int sumRowHeights = 0;
		for (int r = 0; r < table.getRowCount(); r++) {
			sumRowHeights += table.getRowHeight(r);
		}
		assertEquals("Table height must equal sum of row heights (0px bottom gap)", sumRowHeights, table.getHeight());
		assertTrue("Today button must not be clipped vertically (h=" + todayBtn.getHeight() + ")", todayBtn.getHeight() >= 26);
		assertTrue("Edit... button must not be clipped vertically (h=" + editBtn.getHeight() + ")", editBtn.getHeight() >= 26);
		Calendar panCal = view.getPanchang().getDate();
		assertTrue("Day pill value must be visible at 100%",
				findLabelWithMinWidth(view, String.valueOf(panCal.get(Calendar.DAY_OF_MONTH)), 16));
		assertTrue("Year pill value must be visible at 100%",
				findLabelWithMinWidth(view, String.valueOf(panCal.get(Calendar.YEAR)), 20));

		BufferedImage img = new BufferedImage(990, 600, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = img.createGraphics();
		try {
			view.paint(g2);
		} finally {
			g2.dispose();
		}
	}

	@Test
	public void testDstSpringForwardPreservesAnchorTime() {
		TimeZone pt = TimeZone.getTimeZone("America/Los_Angeles");
		Calendar cal = new GregorianCalendar(pt);
		cal.set(2026, Calendar.MARCH, 7, 2, 30, 0);
		cal.set(Calendar.MILLISECOND, 0);
		Place sf = new Place("San Francisco", "CA", "USA", 37.7749, -122.4194, "America/Los_Angeles");

		PanchangView view = new PanchangView(new Panchang(cal.getTime(), sf, true), new Point(0, 0));
		List<JButton> nextBtns = findAllButtons(view, ">");
		// Step across 2026-03-08 DST spring-forward gap (02:30 -> 03:30 on gap day)
		nextBtns.get(0).doClick();
		assertEquals(8, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));
		// Step to 2026-03-09: anchor time 02:30 must be restored
		nextBtns.get(0).doClick();
		Calendar after = view.getPanchang().getDate();
		assertEquals(9, after.get(Calendar.DAY_OF_MONTH));
		assertEquals(2, after.get(Calendar.HOUR_OF_DAY));
		assertEquals(30, after.get(Calendar.MINUTE));
	}

	@Test
	public void testViewLocalPlaceIsolationAndTodayPreservesPlace() {
		Place globalBefore = AstroSoft.getPreferences().getPlace();
		Place mumbai = new Place("Mumbai", "MH", "India", 19.0760, 72.8777, "Asia/Kolkata");
		assertFalse(mumbai.equals(globalBefore));

		TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata");
		Calendar cal = new GregorianCalendar(ist);
		cal.set(2026, Calendar.NOVEMBER, 19, 10, 0, 0);
		cal.set(Calendar.MILLISECOND, 0);
		Date fixedInstant = cal.getTime();

		PanchangView view = new PanchangView(new Panchang(new Date()), new Point(0, 0));
		view.restoreSessionState(fixedInstant, mumbai, false, true);

		assertEquals("Global preference place must not be mutated", globalBefore.toString(),
				AstroSoft.getPreferences().getPlace().toString());
		assertEquals(mumbai, view.getActivePlace());
		assertTrue(view.hasLocalPlaceOverride());
		assertFalse(view.isLive());

		// reloadDefaultPlace() must preserve local override and stepped instant when !isLive
		view.reloadDefaultPlace();
		assertEquals(mumbai, view.getActivePlace());
		assertEquals(Calendar.NOVEMBER, view.getPanchang().getDate().get(Calendar.MONTH));
		assertEquals(19, view.getPanchang().getDate().get(Calendar.DAY_OF_MONTH));

		// Today resets instant to live now while preserving view-local Place
		JButton todayBtn = findButton(view, "Today");
		assertNotNull(todayBtn);
		todayBtn.doClick();
		assertTrue(view.isLive());
		assertEquals(mumbai, view.getActivePlace());
		assertTrue(view.hasLocalPlaceOverride());
	}

	@Test
	public void testUiScale125QuickStepNoClipping() throws Exception {
		try (AutoCloseable scope = UIUtil.withUiScaleOverrideForTest(125)) {
			PanchangView view = new PanchangView(new Panchang(new Date()), new Point(0, 0));
			view.setSize(UIUtil.scaleDim(990, 600));
			layoutTree(view);

			JButton todayBtn = findButton(view, "Today");
			JButton editBtn = findButton(view, "Edit...");
			assertNotNull(todayBtn);
			assertNotNull(editBtn);
			assertTrue("125% Today button clipped", todayBtn.getWidth() > 0 && todayBtn.getHeight() >= 28);
			assertTrue("125% Edit button clipped", editBtn.getWidth() > 0 && editBtn.getHeight() >= 28);

			for (JButton arrow : findAllButtons(view, "<")) {
				assertTrue("125% < button clipped", arrow.getWidth() > 0 && arrow.getHeight() >= 24);
			}
			for (JButton arrow : findAllButtons(view, ">")) {
				assertTrue("125% > button clipped", arrow.getWidth() > 0 && arrow.getHeight() >= 24);
			}
			assertTrue("Day value label visible at 125%", findLabelWithMinWidth(view, "Day", 16));
			assertTrue("Month value label visible at 125%", findLabelWithMinWidth(view, "Month", 20));
			assertTrue("Year value label visible at 125%", findLabelWithMinWidth(view, "Year", 20));
			Calendar panCal = view.getPanchang().getDate();
			assertTrue("Day pill value visible at 125%",
					findLabelWithMinWidth(view, String.valueOf(panCal.get(Calendar.DAY_OF_MONTH)), 16));
			assertTrue("Year pill value visible at 125%",
					findLabelWithMinWidth(view, String.valueOf(panCal.get(Calendar.YEAR)), 20));
		}
	}

	private static boolean findLabelWithMinWidth(Container root, String text, int minWidth) {
		for (Component c : root.getComponents()) {
			if (c instanceof JLabel && text.equals(((JLabel) c).getText())) {
				return c.getWidth() >= minWidth && c.getHeight() > 0;
			}
			if (c instanceof Container && findLabelWithMinWidth((Container) c, text, minWidth)) {
				return true;
			}
		}
		return false;
	}

	private static void layoutTree(Container root) {
		root.doLayout();
		for (Component c : root.getComponents()) {
			if (c instanceof Container) {
				layoutTree((Container) c);
			}
		}
	}

	@Test
	public void testNextDayNakshatraEndUsesTraditional24PlusHours() {
		// Nov 19, 2026 06:57 AM IST in Mumbai: Purva Bhadrapada ends Nov 20 ~06:56 AM (<24h elapsed, next calendar day)
		TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata");
		Calendar cal = new GregorianCalendar(ist);
		cal.set(2026, Calendar.NOVEMBER, 19, 6, 57, 0);
		cal.set(Calendar.MILLISECOND, 0);
		Place mumbai = new Place("Mumbai", "", "India", 19.0760, 72.8777, "Asia/Kolkata");
		Panchang pan = new Panchang(cal.getTime(), mumbai, true);
		assertTrue("Next-day nakshatra end must stay >= 24.0 in traditional style (was " + pan.getNakshathraEnd() + ")",
				pan.getNakshathraEnd() >= 24.0);

		PanchangView mumbaiView = new PanchangView(pan, new Point(0, 0));
		AstrosoftTable mumbaiTable = findFirst(mumbaiView, AstrosoftTable.class);
		assertNotNull(mumbaiTable);
		String nakEndCell = mumbaiTable.getValueAt(2, 3).toString();
		assertTrue("Next-day nakshatra End must format as AM/PM + (Fri), got: " + nakEndCell,
				nakEndCell.contains("AM (Fri)"));
		String yogaEndCell = mumbaiTable.getValueAt(3, 3).toString();
		assertTrue("Same-day Yoga End must format as AM/PM, got: " + yogaEndCell,
				yogaEndCell.endsWith("AM") || yogaEndCell.endsWith("PM"));
	}

	private static JButton findButton(Container root, String text) {
		for (Component c : root.getComponents()) {
			if (c instanceof JButton && text.equals(((JButton) c).getText())) {
				return (JButton) c;
			}
			if (c instanceof Container) {
				JButton found = findButton((Container) c, text);
				if (found != null) return found;
			}
		}
		return null;
	}

	private static List<JButton> findAllButtons(Container root, String text) {
		List<JButton> result = new ArrayList<>();
		for (Component c : root.getComponents()) {
			if (c instanceof JButton && text.equals(((JButton) c).getText())) {
				result.add((JButton) c);
			}
			if (c instanceof Container) {
				result.addAll(findAllButtons((Container) c, text));
			}
		}
		return result;
	}

	private static boolean hasLabelContaining(Container root, String needle) {
		for (Component c : root.getComponents()) {
			if (c instanceof JLabel) {
				String t = ((JLabel) c).getText();
				if (t != null && t.contains(needle)) {
					return true;
				}
			}
			if (c instanceof Container && hasLabelContaining((Container) c, needle)) {
				return true;
			}
		}
		return false;
	}

	private static <T extends Component> T findFirst(Container root, Class<T> cls) {
		for (Component c : root.getComponents()) {
			if (cls.isInstance(c)) {
				return cls.cast(c);
			}
			if (c instanceof Container) {
				T found = findFirst((Container) c, cls);
				if (found != null) return found;
			}
		}
		return null;
	}
}
