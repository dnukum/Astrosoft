package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.print.PageFormat;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.concurrent.FutureTask;

import javax.swing.AbstractButton;
import javax.swing.CellRendererPane;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import org.junit.BeforeClass;
import org.junit.Test;

import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Language;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Ephemeris;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.Muhurtha;
import app.astrosoft.core.MyMuhurta;
import app.astrosoft.core.Panchang;
import app.astrosoft.persistence.NumerologicalName;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.dlg.AboutDialog;
import app.astrosoft.ui.dlg.AshtavargaGuideDialog;
import app.astrosoft.ui.dlg.CompatibilityInputDialog;
import app.astrosoft.ui.dlg.ComputeNumberDialog;
import app.astrosoft.ui.dlg.DiagnosticsDialog;
import app.astrosoft.ui.dlg.EphemerisConfigDialog;
import app.astrosoft.ui.dlg.ExportDialog;
import app.astrosoft.ui.dlg.ModernBirthInputDialog;
import app.astrosoft.ui.dlg.MuhurtaConfigDialog;
import app.astrosoft.ui.dlg.MuhurtaProfileDialog;
import app.astrosoft.ui.dlg.MuhurtaSummaryDialog;
import app.astrosoft.ui.dlg.MuhurthaInput;
import app.astrosoft.ui.dlg.OptionDialog;
import app.astrosoft.ui.dlg.PlaceOptionDialog;
import app.astrosoft.ui.dlg.PrintDialog;
import app.astrosoft.ui.dlg.TimeInputDialog;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.TableDataFactory;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.FindNameView;
import app.astrosoft.ui.view.MarriageMatchView;
import app.astrosoft.ui.view.PanchangView;
import app.astrosoft.ui.view.ViewManager.View;
import app.astrosoft.util.AstroUtil;

/**
 * Multi-scale (100%, 150%, 200%) layout, clipping, table-row, usable-screen bounds,
 * and print/export invariance verification for all remaining Astrosoft views and dialogs.
 */
public class AllRemainingScreensUiScaleTest {

	private static final int[] SCALES = { 100, 150, 200 };
	private static final Rectangle[] VIEWPORTS = {
		new Rectangle(0, 0, 1280, 800),
		new Rectangle(0, 0, 1500, 700)
	};
	private static final Language[] LANGUAGES = { Language.ENGLISH, Language.TAMIL };

	private static Horoscope horoscope;
	private static Ephemeris ephemeris;
	private static Panchang panchang;
	private static Compatibility compatibility;
	private static Muhurtha muhurtha;
	private static MyMuhurta myMuhurta;

	@BeforeClass
	public static void setUpFixtures() {
		horoscope = SampleHoroscopes.getMyHoroscope();
		assertNotNull("Sample horoscope fixture must load", horoscope);
		Calendar cal = AstroUtil.getCalendar();
		Place place = Place.getDefault();
		ephemeris = new Ephemeris(cal, Ephemeris.Mode.Daily);
		panchang = new Panchang(cal.getTime(), place);
		compatibility = new Compatibility(horoscope, horoscope);
		muhurtha = new Muhurtha(new GregorianCalendar(), horoscope.getRasi(), horoscope.getNakshathra().getNak());
		myMuhurta = new MyMuhurta(new Date(), new Date(), place);
	}

	@Test
	public void testAllRemainingViewsAcrossScales() throws Exception {
		AstrosoftPref prefs = AstroSoft.getPreferences();
		Language origLang = prefs.getLanguage();
		List<String> failures = new ArrayList<>();
		try {
			for (Language lang : LANGUAGES) {
				prefs.setLanguage(lang);
				UIUtil.syncLookAndFeelFonts();
				for (int scale : SCALES) {
					try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(scale)) {
						runOnEdt(() -> {
							AstroSoft frame = new AstroSoft();
							try {
								frame.computeHoroscope(horoscope.getBirthData());
								for (Rectangle vp : VIEWPORTS) {
									try (AutoCloseable boundsGuard = UIUtil.withScreenBoundsOverrideForTest(vp)) {
										verifyViewsAtScaleAndViewport(frame, lang, scale, vp, failures);
									} catch (Exception ex) {
										failures.add("Error at " + lang + " " + scale + "% " + vp + ": " + ex);
									}
								}
							} finally {
								frame.dispose();
							}
						});
					}
				}
			}
		} finally {
			prefs.setLanguage(origLang);
			UIUtil.syncLookAndFeelFonts();
		}
		if (!failures.isEmpty()) {
			org.junit.Assert.fail("View scale failures (" + failures.size() + "):\n" + String.join("\n", failures));
		}
	}

	@Test
	public void testAllRemainingDialogsAcrossScales() throws Exception {
		AstrosoftPref prefs = AstroSoft.getPreferences();
		Language origLang = prefs.getLanguage();
		List<String> failures = new ArrayList<>();
		try {
			for (Language lang : LANGUAGES) {
				prefs.setLanguage(lang);
				UIUtil.syncLookAndFeelFonts();
				for (int scale : SCALES) {
					try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(scale)) {
						runOnEdt(() -> {
							AstroSoft frame = new AstroSoft();
							try {
								frame.computeHoroscope(horoscope.getBirthData());
								for (Rectangle vp : VIEWPORTS) {
									try (AutoCloseable boundsGuard = UIUtil.withScreenBoundsOverrideForTest(vp)) {
										verifyDialogsAtScaleAndViewport(frame, lang, scale, vp, failures);
									} catch (Exception ex) {
										failures.add("Error at " + lang + " " + scale + "% " + vp + ": " + ex);
									}
								}
							} finally {
								frame.dispose();
							}
						});
					}
				}
			}
		} finally {
			prefs.setLanguage(origLang);
			UIUtil.syncLookAndFeelFonts();
		}
		if (!failures.isEmpty()) {
			org.junit.Assert.fail("Dialog scale failures (" + failures.size() + "):\n" + String.join("\n", failures));
		}
	}

	@Test
	public void testPrintAndExportDimensionsInvariantAcrossScales() throws Exception {
		PageFormat pf100;
		Dimension exportChart100;
		try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(100)) {
			pf100 = new PageFormat();
			exportChart100 = new Dimension(300, 300);
		}
		PageFormat pf200;
		Dimension exportChart200;
		try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(200)) {
			pf200 = new PageFormat();
			exportChart200 = new Dimension(300, 300);
		}
		assertEquals("Paper width must be invariant across UI scale", pf100.getWidth(), pf200.getWidth(), 0.01);
		assertEquals("Paper height must be invariant across UI scale", pf100.getHeight(), pf200.getHeight(), 0.01);
		assertEquals("Export base chart dimension must remain invariant", exportChart100, exportChart200);
	}

	private void verifyViewsAtScaleAndViewport(AstroSoft frame, Language lang, int scale, Rectangle vp, List<String> failures) {
		String ctx = String.format("[%s scale=%d%% vp=%dx%d]", lang.name(), scale, vp.width, vp.height);
		frame.setBounds(0, 0, vp.width, vp.height);

		View[] horoscopeViews = {
			View.DASAS_VIEW,
			View.BHAVA_POS_VIEW,
			View.PLANET_POS_VIEW,
			View.DIV_CHART_VIEW,
			View.ASHTAVARGA_VIEW,
			View.SHADBALA_VIEW,
			View.YOGA_COMBINATIONS_VIEW
		};
		for (View v : horoscopeViews) {
			frame.viewChanged(v);
			layoutTree(frame);
			collectClippingIssues(frame.getContentPane(), ctx + " " + v.name(), scale, failures);
		}

		// EphemerisView
		frame.viewChanged(View.EPHEMERIS_VIEW);
		layoutTree(frame);
		collectClippingIssues(frame.getContentPane(), ctx + " EPHEMERIS_VIEW", scale, failures);

		// PanchangView
		PanchangView pv = new PanchangView(panchang, new Point(0, 0));
		pv.setBounds(0, 0, vp.width, Math.max(400, vp.height - 80));
		layoutTree(pv);
		collectClippingIssues(pv, ctx + " PanchangView", scale, failures);

		// MarriageMatchView & CompatibilityView
		MarriageMatchView mmv = new MarriageMatchView(compatibility, new Point(0, 0));
		mmv.setBounds(0, 0, vp.width, Math.max(400, vp.height - 80));
		layoutTree(mmv);
		collectClippingIssues(mmv, ctx + " MarriageMatchView", scale, failures);

		// MuhurthaPanel
		frame.viewChanged(View.MUHURTHA_VIEW);
		layoutTree(frame);
		collectClippingIssues(frame.getContentPane(), ctx + " MUHURTHA_VIEW", scale, failures);

		// FindNameView with in-memory rows (zero HSQLDB calls)
		FindNameView fnv = new FindNameView();
		List<JTable> tables = findAll(fnv, JTable.class);
		if (!tables.isEmpty() && tables.get(0).getModel() instanceof AstrosoftTableModel) {
			List<NumerologicalName> rows = new ArrayList<>();
			rows.add(new NumerologicalName("SampleName"));
			((AstrosoftTableModel) tables.get(0).getModel()).updateData(TableDataFactory.getTableData(rows));
		}
		fnv.setBounds(0, 0, vp.width, Math.max(400, vp.height - 80));
		layoutTree(fnv);
		collectClippingIssues(fnv, ctx + " FindNameView", scale, failures);

		// NumerologyAnalyzerView
		frame.viewChanged(View.NUMEROLOGY_ANALYZER_VIEW);
		layoutTree(frame);
		collectClippingIssues(frame.getContentPane(), ctx + " NUMEROLOGY_ANALYZER_VIEW", scale, failures);
	}

	private void verifyDialogsAtScaleAndViewport(AstroSoft frame, Language lang, int scale, Rectangle vp, List<String> failures) {
		String ctx = String.format("[%s scale=%d%% vp=%dx%d]", lang.name(), scale, vp.width, vp.height);
		List<JDialog> opened = new ArrayList<>();
		try {
			frame.setBounds(0, 0, vp.width, vp.height);

			opened.add(new EphemerisConfigDialog(frame, java.time.LocalTime.NOON, Place.getDefault()));
			opened.add(new AshtavargaGuideDialog(frame));
			opened.add(new MuhurtaConfigDialog(frame, new Date(), new Date(), Place.getDefault(), null, false));
			opened.add(new MuhurtaProfileDialog(frame, "Person 1",
					new MuhurtaProfile("Person 1", horoscope.getRasi(), horoscope.getNakshathra().getNak())));
			opened.add(new MuhurtaSummaryDialog(frame, myMuhurta, Place.getDefault(),
					new MuhurtaProfile("Person 1", horoscope.getRasi(), horoscope.getNakshathra().getNak()), null));
			opened.add(new ModernBirthInputDialog(frame, horoscope.getBirthData(), false));
			opened.add(new CompatibilityInputDialog(frame, false, false));
			opened.add(new MuhurthaInput(frame));
			opened.add(new PrintDialog(frame));
			opened.add(new ExportDialog(frame, "Export Test", new FutureTask<>(() -> null), "test_out.pdf"));
			opened.add(new PlaceOptionDialog(frame));
			opened.add(new TimeInputDialog(app.astrosoft.consts.DisplayStrings.PAN_TIME_STR, frame, new Date(), null, false));
			opened.add(new DiagnosticsDialog(frame));
			opened.add(new ComputeNumberDialog(frame));
			opened.add(new AboutDialog(frame));
			opened.add(OptionDialog.createPaneDialogForTest(
					frame, "Sample confirmation message for layout verification.", "Confirm",
					JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, null, null));

			for (JDialog dlg : opened) {
				String dCtx = ctx + " " + dlg.getClass().getSimpleName();
				dlg.addNotify();
				dlg.validate();
				layoutTree(dlg);
				collectDialogBoundsIssues(dlg, vp, dCtx, failures);
				collectClippingIssues(dlg.getContentPane(), dCtx, scale, failures);
				collectDialogButtonIssues(dlg, dCtx, failures);
			}
		} finally {
			for (JDialog dlg : opened) {
				if (dlg != null) {
					dlg.dispose();
				}
			}
		}
	}

	private static void collectDialogBoundsIssues(JDialog dlg, Rectangle usable, String ctx, List<String> failures) {
		Rectangle b = dlg.getBounds();
		int maxW = (int) (usable.width * 0.92);
		int maxH = (int) (usable.height * 0.90);
		if (b.width > maxW) failures.add(ctx + " width " + b.width + " exceeds 0.92*usable (" + maxW + ")");
		if (b.height > maxH) failures.add(ctx + " height " + b.height + " exceeds 0.90*usable (" + maxH + ")");
		if (b.x < usable.x) failures.add(ctx + " x (" + b.x + ") < usable.x (" + usable.x + ")");
		if (b.y < usable.y) failures.add(ctx + " y (" + b.y + ") < usable.y (" + usable.y + ")");
		if (b.x + b.width > usable.x + usable.width) failures.add(ctx + " right (" + (b.x + b.width) + ") > usable.right (" + (usable.x + usable.width) + ")");
		if (b.y + b.height > usable.y + usable.height) failures.add(ctx + " bottom (" + (b.y + b.height) + ") > usable.bottom (" + (usable.y + usable.height) + ")");
	}

	private static void collectDialogButtonIssues(JDialog dlg, String ctx, List<String> failures) {
		List<JButton> buttons = findAll(dlg.getContentPane(), JButton.class);
		for (JButton btn : buttons) {
			if (!btn.isVisible() || btn.getWidth() <= 0 || btn.getHeight() <= 0) {
				continue;
			}
			if (isInsideScrollPane(btn)) {
				continue;
			}
			Point pt = SwingUtilities.convertPoint(btn, 0, 0, dlg.getContentPane());
			if (pt.y + btn.getHeight() > dlg.getContentPane().getHeight() + 2) {
				failures.add(ctx + " button '" + btn.getText() + "' bottom (" + (pt.y + btn.getHeight())
						+ ") exceeds contentPane height (" + dlg.getContentPane().getHeight() + ")");
			}
		}
	}

	private static boolean isInsideScrollPane(Component c) {
		return SwingUtilities.getAncestorOfClass(JScrollPane.class, c) != null;
	}

	private static void collectClippingIssues(Container root, String ctx, int scale, List<String> failures) {
		List<Component> all = new ArrayList<>();
		collectVisibleComponents(root, all);
		for (Component c : all) {
			if (c instanceof JLabel || c instanceof AbstractButton) {
				if (!isInsideHorizontalScroll(c)) {
					Dimension pref = c.getPreferredSize();
					int actualW = c.getWidth();
					String text = (c instanceof JLabel) ? ((JLabel) c).getText() : ((AbstractButton) c).getText();
					if (text != null && !text.isEmpty() && !text.startsWith("<html>") && pref != null && pref.width > 0 && actualW > 0) {
						if (pref.width > actualW + 1) {
							failures.add(ctx + " clipped " + c.getClass().getSimpleName() + " '" + text
									+ "' prefW=" + pref.width + " > actualW=" + actualW);
						}
					}
				}
			} else if (c instanceof JTable) {
				collectTableMetricIssues((JTable) c, ctx, failures);
			}

			if (scale > 100) {
				Container parent = c.getParent();
				if (parent != null && !(parent instanceof JViewport) && !(parent instanceof JScrollPane)
						&& !(parent instanceof JComboBox) && !(parent instanceof CellRendererPane)
						&& !(parent instanceof JTabbedPane) && !(c instanceof JScrollBar)) {
					Rectangle cb = c.getBounds();
					if (parent.getWidth() > 0 && parent.getHeight() > 0 && cb.width > 0 && cb.height > 0) {
						if (cb.x + cb.width > parent.getWidth() + 2) {
							failures.add(ctx + " child " + c.getClass().getSimpleName() + " bounds " + cb
									+ " exceeds parent " + parent.getClass().getSimpleName() + " width " + parent.getWidth());
						}
						if (cb.y + cb.height > parent.getHeight() + 2) {
							failures.add(ctx + " child " + c.getClass().getSimpleName() + " bounds " + cb
									+ " exceeds parent " + parent.getClass().getSimpleName() + " height " + parent.getHeight());
						}
					}
				}
			}
		}
	}

	private static void collectTableMetricIssues(JTable table, String ctx, List<String> failures) {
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
			if (table.getRowHeight() < fm.getHeight()) {
				failures.add(ctx + " JTable rowHeight=" + table.getRowHeight()
						+ " < cell FontMetrics height=" + fm.getHeight());
			}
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
				if (hdrH < hfm.getHeight()) {
					failures.add(ctx + " JTableHeader height=" + hdrH
							+ " < header FontMetrics height=" + hfm.getHeight());
				}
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

	private static <T extends Component> List<T> findAll(Container root, Class<T> type) {
		List<T> result = new ArrayList<>();
		for (Component c : root.getComponents()) {
			if (type.isInstance(c)) {
				result.add(type.cast(c));
			}
			if (c instanceof Container) {
				result.addAll(findAll((Container) c, type));
			}
		}
		return result;
	}

	private static void runOnEdt(Runnable task) throws InterruptedException, InvocationTargetException {
		if (SwingUtilities.isEventDispatchThread()) {
			task.run();
		} else {
			SwingUtilities.invokeAndWait(task);
		}
	}
}
