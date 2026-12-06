package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Rectangle;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.CellRendererPane;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import org.junit.Test;

import app.astrosoft.consts.Language;
import app.astrosoft.core.Horoscope;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.dlg.AshtavargaDialog;
import app.astrosoft.ui.dlg.DasaTimelineDialog;
import app.astrosoft.ui.dlg.HouseDetailsDialog;
import app.astrosoft.ui.dlg.PlanetDetailsDialog;
import app.astrosoft.ui.dlg.TransitChartDialog;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.HoroscopeDashboard;
import app.astrosoft.ui.view.ViewManager.View;

/**
 * Multi-scale (100%, 150%, 200%) layout, clipping, table-row, and usable-screen
 * bounds verification for the main horoscope workspace and all Tier C floating dialogs.
 */
public class MainAndFloatingUiScaleTest {

	private static final int[] SCALES = { 100, 150, 200 };
	private static final Rectangle[] VIEWPORTS = {
		new Rectangle(0, 0, 1280, 800),
		new Rectangle(0, 0, 1500, 700),
		new Rectangle(0, 0, 1920, 1080)
	};
	private static final Language[] LANGUAGES = { Language.ENGLISH, Language.TAMIL };

	@Test
	public void testMainScreenAndFloatingDialogsAcrossScales() throws Exception {
		Horoscope horoscope = SampleHoroscopes.getMyHoroscope();
		assertNotNull("Sample horoscope fixture must load", horoscope);

		AstrosoftPref prefs = AstroSoft.getPreferences();
		Language origLang = prefs.getLanguage();
		try {
			for (Language lang : LANGUAGES) {
				prefs.setLanguage(lang);
				UIUtil.syncLookAndFeelFonts();
				for (int scale : SCALES) {
					try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(scale)) {
						for (Rectangle vp : VIEWPORTS) {
							try (AutoCloseable boundsGuard = UIUtil.withScreenBoundsOverrideForTest(vp)) {
								runOnEdt(() -> verifyAllAtScaleAndViewport(horoscope, lang, scale, vp));
							}
						}
					}
				}
			}
		} finally {
			prefs.setLanguage(origLang);
			UIUtil.syncLookAndFeelFonts();
		}
	}

	private void verifyAllAtScaleAndViewport(Horoscope horoscope, Language lang, int scale, Rectangle vp) {
		String ctx = String.format("[%s scale=%d%% vp=%dx%d]", lang.name(), scale, vp.width, vp.height);
		AstroSoft frame = new AstroSoft();
		try {
			frame.setBounds(0, 0, vp.width, vp.height);
			frame.computeHoroscope(horoscope.getBirthData());
			frame.viewChanged(View.CHART_VIEW);
			layoutTree(frame);

			HoroscopeDashboard dashboard = findFirst(frame, HoroscopeDashboard.class);
			assertNotNull("HoroscopeDashboard must be mounted on CHART_VIEW " + ctx, dashboard);
			assertComponentTreeNoClipping(dashboard, ctx + " HoroscopeDashboard");

			// Floating Notes dialog
			frame.undockNotes();
			JDialog notesDlg = frame.getFloatingNotesDialog();
			assertNotNull("floatingNotesDialog must exist " + ctx, notesDlg);
			layoutTree(notesDlg);
			assertDialogWithinUsableBounds(notesDlg, vp, ctx + " floatingNotesDialog");
			assertComponentTreeNoClipping(notesDlg.getContentPane(), ctx + " floatingNotesDialog");

			// 1. PlanetDetailsDialog
			PlanetDetailsDialog pd = PlanetDetailsDialog.showDialog(frame, frame.getHoroscope(), null);
			assertNotNull("PlanetDetailsDialog must open " + ctx, pd);
			layoutTree(pd);
			assertDialogWithinUsableBounds(pd, vp, ctx + " PlanetDetailsDialog");
			assertComponentTreeNoClipping(pd.getContentPane(), ctx + " PlanetDetailsDialog");
			if (scale == 200 && vp.width == 1920 && vp.height == 1080) {
				assertEquals("PlanetDetailsDialog should not clamp on 1920x1080 at 200% " + ctx,
						new Dimension(1440, 780), pd.getSize());
			}

			// 2. HouseDetailsDialog
			HouseDetailsDialog hd = HouseDetailsDialog.showDialog(frame, frame.getHoroscope(), null);
			assertNotNull("HouseDetailsDialog must open " + ctx, hd);
			layoutTree(hd);
			assertDialogWithinUsableBounds(hd, vp, ctx + " HouseDetailsDialog");
			assertComponentTreeNoClipping(hd.getContentPane(), ctx + " HouseDetailsDialog");

			// 3. AshtavargaDialog
			AshtavargaDialog ad = AshtavargaDialog.showDialog(frame, frame.getHoroscope(), null);
			assertNotNull("AshtavargaDialog must open " + ctx, ad);
			layoutTree(ad);
			assertDialogWithinUsableBounds(ad, vp, ctx + " AshtavargaDialog");
			assertComponentTreeNoClipping(ad.getContentPane(), ctx + " AshtavargaDialog");

			// 4. DasaTimelineDialog
			DasaTimelineDialog dt = DasaTimelineDialog.showDialog(frame, frame.getHoroscope(), null);
			assertNotNull("DasaTimelineDialog must open " + ctx, dt);
			layoutTree(dt);
			assertDialogWithinUsableBounds(dt, vp, ctx + " DasaTimelineDialog");
			assertComponentTreeNoClipping(dt.getContentPane(), ctx + " DasaTimelineDialog");

			// 5. TransitChartDialog (collapsed + expanded)
			frame.showTransitChart();
			TransitChartDialog td = frame.getTransitChartDialog();
			assertNotNull("TransitChartDialog must open " + ctx, td);
			layoutTree(td);
			assertDialogWithinUsableBounds(td, vp, ctx + " TransitChartDialog(collapsed)");
			assertComponentTreeNoClipping(td.getContentPane(), ctx + " TransitChartDialog(collapsed)");

			td.setExpanded(true);
			layoutTree(td);
			assertDialogWithinUsableBounds(td, vp, ctx + " TransitChartDialog(expanded)");
			assertComponentTreeNoClipping(td.getContentPane(), ctx + " TransitChartDialog(expanded)");
		} finally {
			PlanetDetailsDialog.closeActiveDialog();
			HouseDetailsDialog.closeActiveDialog();
			AshtavargaDialog.closeActiveDialog();
			DasaTimelineDialog.closeActiveDialog();
			TransitChartDialog td = frame.getTransitChartDialog();
			if (td != null) {
				td.dispose();
			}
			JDialog notesDlg = frame.getFloatingNotesDialog();
			if (notesDlg != null) {
				notesDlg.dispose();
			}
			frame.dispose();
		}
	}

	private static void assertDialogWithinUsableBounds(JDialog dlg, Rectangle usable, String ctx) {
		Rectangle b = dlg.getBounds();
		int maxW = (int) (usable.width * 0.92);
		int maxH = (int) (usable.height * 0.90);
		assertTrue(ctx + " width " + b.width + " exceeds 0.92*usable (" + maxW + ")", b.width <= maxW);
		assertTrue(ctx + " height " + b.height + " exceeds 0.90*usable (" + maxH + ")", b.height <= maxH);
		assertTrue(ctx + " x (" + b.x + ") < usable.x (" + usable.x + ")", b.x >= usable.x);
		assertTrue(ctx + " y (" + b.y + ") < usable.y (" + usable.y + ")", b.y >= usable.y);
		assertTrue(ctx + " right (" + (b.x + b.width) + ") > usable.right (" + (usable.x + usable.width) + ")",
				b.x + b.width <= usable.x + usable.width);
		assertTrue(ctx + " bottom (" + (b.y + b.height) + ") > usable.bottom (" + (usable.y + usable.height) + ")",
				b.y + b.height <= usable.y + usable.height);
	}

	private static void assertComponentTreeNoClipping(Container root, String ctx) {
		List<Component> all = new ArrayList<>();
		collectVisibleComponents(root, all);
		for (Component c : all) {
			if (c instanceof JLabel || c instanceof AbstractButton) {
				if (!isInsideHorizontalScroll(c)) {
					Dimension pref = c.getPreferredSize();
					int actualW = c.getWidth();
					String text = (c instanceof JLabel) ? ((JLabel) c).getText() : ((AbstractButton) c).getText();
					if (text != null && !text.isEmpty() && pref != null && pref.width > 0 && actualW > 0) {
						assertTrue(ctx + " clipped " + c.getClass().getSimpleName() + " '" + text
								+ "' prefW=" + pref.width + " > actualW=" + actualW,
								pref.width <= actualW + 1);
					}
				}
			} else if (c instanceof JTable) {
				JTable table = (JTable) c;
				verifyTableMetrics(table, ctx);
			}

			// Non-scrollable children must fit within their parent container bounds
			Container parent = c.getParent();
			if (parent != null && !(parent instanceof JViewport) && !(parent instanceof JScrollPane)
					&& !(parent instanceof JComboBox) && !(parent instanceof CellRendererPane)
					&& !(c instanceof JScrollBar)) {
				Rectangle cb = c.getBounds();
				if (parent.getWidth() > 0 && parent.getHeight() > 0 && cb.width > 0 && cb.height > 0) {
					assertTrue(ctx + " child " + c.getClass().getSimpleName() + " bounds " + cb
							+ " exceeds parent " + parent.getClass().getSimpleName() + " width " + parent.getWidth(),
							cb.x + cb.width <= parent.getWidth() + 2);
					assertTrue(ctx + " child " + c.getClass().getSimpleName() + " bounds " + cb
							+ " exceeds parent " + parent.getClass().getSimpleName() + " height " + parent.getHeight(),
							cb.y + cb.height <= parent.getHeight() + 2);
				}
			}
		}
	}

	private static void verifyTableMetrics(JTable table, String ctx) {
		if (table.getColumnCount() == 0) {
			return;
		}
		Font cellFont = table.getFont();
		TableCellRenderer cr = table.getCellRenderer(0, 0);
		if (cr != null) {
			Component rc = cr.getTableCellRendererComponent(table, "Ag", false, false, 0, 0);
			if (rc != null && rc.getFont() != null) {
				cellFont = rc.getFont();
			}
		}
		if (cellFont != null) {
			FontMetrics fm = table.getFontMetrics(cellFont);
			assertTrue(ctx + " JTable rowHeight=" + table.getRowHeight()
					+ " < cell FontMetrics height=" + fm.getHeight(),
					table.getRowHeight() >= fm.getHeight());
		}

		JTableHeader header = table.getTableHeader();
		if (header != null && header.getParent() != null && header.isVisible()) {
			Font hdrFont = header.getFont();
			TableCellRenderer hr = header.getDefaultRenderer();
			if (hr != null) {
				Component hc = hr.getTableCellRendererComponent(table, "Ag", false, false, -1, 0);
				if (hc != null && hc.getFont() != null) {
					hdrFont = hc.getFont();
				}
			}
			if (hdrFont != null) {
				FontMetrics hfm = header.getFontMetrics(hdrFont);
				int hdrH = Math.max(header.getHeight(), header.getPreferredSize().height);
				assertTrue(ctx + " JTableHeader height=" + hdrH
						+ " < header FontMetrics height=" + hfm.getHeight(),
						hdrH >= hfm.getHeight());
			}
		}

		Container p = table.getParent();
		if (p instanceof JViewport && p.getWidth() > 0) {
			TableColumnModel cm = table.getColumnModel();
			int totalPrefW = 0;
			for (int i = 0; i < cm.getColumnCount(); i++) {
				TableColumn col = cm.getColumn(i);
				totalPrefW += col.getPreferredWidth();
			}
			if (totalPrefW > p.getWidth()) {
				assertEquals(ctx + " JTable must use AUTO_RESIZE_OFF when columns (" + totalPrefW
						+ ") exceed viewport (" + p.getWidth() + ")",
						JTable.AUTO_RESIZE_OFF, table.getAutoResizeMode());
			}
		}
	}

	private static boolean isInsideHorizontalScroll(Component c) {
		Component cur = c;
		while (cur != null) {
			if (cur instanceof JScrollPane) {
				JScrollPane sp = (JScrollPane) cur;
				if (sp.getHorizontalScrollBarPolicy() != JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
					return true;
				}
			}
			cur = cur.getParent();
		}
		return false;
	}

	private static void collectVisibleComponents(Container root, List<Component> out) {
		for (Component c : root.getComponents()) {
			if (!c.isVisible() || c instanceof CellRendererPane) {
				continue;
			}
			out.add(c);
			if (c instanceof Container && !(c instanceof Chart)) {
				collectVisibleComponents((Container) c, out);
			}
		}
	}

	private static void layoutTree(Container root) {
		root.invalidate();
		root.doLayout();
		for (Component c : root.getComponents()) {
			if (c instanceof Container) {
				layoutTree((Container) c);
			}
		}
		root.validate();
	}

	private static <T extends Component> T findFirst(Container root, Class<T> type) {
		for (Component c : root.getComponents()) {
			if (type.isInstance(c)) {
				return type.cast(c);
			}
			if (c instanceof Container) {
				T found = findFirst((Container) c, type);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static void runOnEdt(Runnable task) throws InterruptedException, InvocationTargetException {
		if (SwingUtilities.isEventDispatchThread()) {
			task.run();
		} else {
			SwingUtilities.invokeAndWait(task);
		}
	}
}
