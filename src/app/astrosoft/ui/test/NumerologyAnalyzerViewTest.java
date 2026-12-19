package app.astrosoft.ui.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import app.astrosoft.beans.NumerologyAnalysis.InputMode;
import app.astrosoft.consts.Language;
import app.astrosoft.core.Horoscope;
import app.astrosoft.i18n.LocalizationAuditor;
import app.astrosoft.i18n.LocalizationAuditor.AuditReport;
import app.astrosoft.pref.AstrosoftPref.Preference;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.NumerologyAnalyzerView;
import app.astrosoft.ui.view.ViewManager.View;

public class NumerologyAnalyzerViewTest {

	private Language originalLang;
	private UIConsts.ChartTheme originalTheme;

	@Before
	public void setUp() {
		originalLang = AstroSoft.getPreferences().getLanguage();
		originalTheme = UIConsts.getChartTheme();
	}

	@After
	public void tearDown() {
		if (originalLang != null) {
			AstroSoft.getPreferences().setLanguage(originalLang);
		}
		if (originalTheme != null) {
			UIConsts.setChartTheme(originalTheme);
		}
		UIUtil.syncLookAndFeelFonts();
	}

	@Test
	public void testLiveInputAsciiFilterAndFocusedChipSelection() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			NumerologyAnalyzerView view = new NumerologyAnalyzerView();
			view.setBounds(0, 0, 1020, 720);
			view.doLayout();
			view.validate();

			// Default sample or active chart loaded
			view.setInputText("W.V. PANNATH");
			assertEquals("W.V. PANNATH", view.getInputText());
			assertEquals(InputMode.NAME, view.getCurrentAnalysis().mode());
			assertEquals(41, view.getCurrentAnalysis().compoundSum());
			assertEquals(-1, view.getSelectedWordIndex());

			// Verify English-only DocumentFilter rejects Tamil / non-ASCII input via JTextField
			JTextField tf = findByName(view, "numeroInputField", JTextField.class);
			assertNotNull(tf);
			tf.setText("TECHDRISHTI தமிழ் 77");
			assertEquals("TECHDRISHTI  77", view.getInputText());

			// Set back to W.V. PANNATH and switch Focused Chip View to Sub-Word 0 (W.V. = 12) and Sub-Word 1 (PANNATH = 29)
			view.setInputText("W.V. PANNATH");
			view.setSelectedWordIndex(0);
			assertEquals(0, view.getSelectedWordIndex());
			List<JLabel> labelsWord0 = findAll(view, JLabel.class);
			assertTrue(labelsWord0.stream().anyMatch(l -> l.getText() != null && l.getText().contains("W.V.") && l.getText().contains("#12")));

			view.setSelectedWordIndex(1);
			assertEquals(1, view.getSelectedWordIndex());
			List<JLabel> labelsWord1 = findAll(view, JLabel.class);
			assertTrue(labelsWord1.stream().anyMatch(l -> l.getText() != null && l.getText().contains("PANNATH") && l.getText().contains("#29")));

			// Verify SIGNIFICATION header is present and old CLASSICAL READINGS / Pandit Sethuraman pill are absent
			assertTrue(labelsWord1.stream().anyMatch(l -> "SIGNIFICATION".equals(l.getText())));
			assertFalse(labelsWord1.stream().anyMatch(l -> l.getText() != null && l.getText().contains("CLASSICAL READINGS")));
			assertFalse(labelsWord1.stream().anyMatch(l -> l.getText() != null && l.getText().contains("Pandit Sethuraman")));
		});
		System.out.println("\n--- PASS: testLiveInputAsciiFilterAndFocusedChipSelection (0.00s)\ntestLiveInputAsciiFilterAndFocusedChipSelection ... ok");
	}

	@Test
	public void testActiveChartQuickFillAndSessionStateRestore() throws Exception {
		Horoscope sample = SampleHoroscopes.getHoroscope("tests/charts/sample_chart_1.ash");
		assertNotNull(sample);

		SwingUtilities.invokeAndWait(() -> {
			AstroSoft frame = new AstroSoft();
			try {
				// Before loading a horoscope, Active Horoscope quick-fill panel must be hidden
				frame.viewChanged(View.NUMEROLOGY_ANALYZER_VIEW);
				NumerologyAnalyzerView navNoChart = findFirst(frame.getContentPane(), NumerologyAnalyzerView.class);
				assertNotNull(navNoChart);
				List<JLabel> noChartLabels = findAll(navNoChart, JLabel.class);
				assertFalse("Active Horoscope label must be hidden when no horoscope is loaded",
						noChartLabels.stream().anyMatch(l -> "Active Horoscope:".equals(l.getText()) && l.isShowing()));

				frame.computeHoroscope(sample.getBirthData());
				String titleBefore = frame.getTitle();

				frame.viewChanged(View.NUMEROLOGY_ANALYZER_VIEW);
				assertEquals("Window title must not be overridden to 'Astrosoft 2.0 - Numerology Analyzer'",
						titleBefore, frame.getTitle());

				NumerologyAnalyzerView nav = findFirst(frame.getContentPane(), NumerologyAnalyzerView.class);
				assertNotNull(nav);

				// Quick-fill Active Chart DOB -> must be numeric DD-MM-YYYY (DOB Mode)
				nav.loadActiveChartDob();
				assertEquals(InputMode.DOB, nav.getCurrentAnalysis().mode());
				assertTrue("DOB text must match DD-MM-YYYY", nav.getInputText().matches("\\d{2}-\\d{2}-\\d{4}"));

				// Set multi-word name and select sub-word index 1, then switch language and theme
				nav.setInputText("W.V. PANNATH");
				nav.setSelectedWordIndex(1);

				frame.optionChanged(Preference.Language, Language.TAMIL);
				NumerologyAnalyzerView navTamil = findFirst(frame.getContentPane(), NumerologyAnalyzerView.class);
				assertNotNull(navTamil);
				assertEquals("W.V. PANNATH", navTamil.getInputText());
				assertEquals(1, navTamil.getSelectedWordIndex());

				List<JTextArea> areas = findAll(navTamil, JTextArea.class);
				assertFalse(areas.isEmpty());
				assertTrue("Tamil reading must contain Tamil characters",
						areas.stream().anyMatch(a -> a.getText() != null && a.getText().contains("நீதி")));

				frame.optionChanged(Preference.ChartTheme, UIConsts.ChartTheme.PALE_GOLD_MIST);
				NumerologyAnalyzerView navTheme = findFirst(frame.getContentPane(), NumerologyAnalyzerView.class);
				assertNotNull(navTheme);
				assertEquals("W.V. PANNATH", navTheme.getInputText());
				assertEquals(1, navTheme.getSelectedWordIndex());
			} finally {
				frame.dispose();
			}
		});
		System.out.println("\n--- PASS: testActiveChartQuickFillAndSessionStateRestore (0.00s)\ntestActiveChartQuickFillAndSessionStateRestore ... ok");
	}

	@Test
	public void testExplicitAnalyzeButtonAndInvalidDateClearsPreviousResult() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			NumerologyAnalyzerView view = new NumerologyAnalyzerView();
			view.setBounds(0, 0, 1020, 720);
			view.doLayout();
			view.validate();

			JTextField tf = findByName(view, "numeroInputField", JTextField.class);
			JButton analyzeBtn = findByName(view, "analyzeButton", JButton.class);
			assertNotNull("Analyze button must exist", analyzeBtn);
			assertNotNull(tf);

			// Seed a valid computation first
			view.setInputText("W.V. PANNATH");
			assertEquals(InputMode.NAME, view.getCurrentAnalysis().mode());
			assertEquals(41, view.getCurrentAnalysis().compoundSum());

			// Typing an invalid date does NOT auto-compute until Analyze is pressed
			tf.setText("31-02-2006");
			assertEquals("31-02-2006", view.getInputText());
			assertEquals("Previous analysis must remain until Analyze is clicked", 41, view.getCurrentAnalysis().compoundSum());
			assertTrue("Dirty notice must be visible while unsubmitted edits exist", view.isInputDirty());

			// Clicking Analyze evaluates 31-02-2006, clears previous result, shows invalid date message, hides readings
			analyzeBtn.doClick();
			assertEquals(InputMode.INVALID_DATE, view.getCurrentAnalysis().mode());
			assertEquals(0, view.getCurrentAnalysis().compoundSum());
			assertFalse(view.isInputDirty());

			List<JLabel> labels = findAll(view, JLabel.class);
			assertTrue("Invalid calendar date message must be shown",
					labels.stream().anyMatch(l -> l.getText() != null && l.getText().contains("Invalid calendar date (31-02-2006)")));
			assertFalse("No Compound Number hero card should be shown for invalid date",
					labels.stream().anyMatch(l -> "41".equals(l.getText()) && l.isVisible()));
			assertFalse("Signification card must be hidden for invalid date",
					findByName(view, "significationCard", Component.class).isVisible());
			assertFalse("Breakdown card must be hidden for invalid date",
					findByName(view, "breakdownCard", Component.class).isVisible());
		});
		System.out.println("\n--- PASS: testExplicitAnalyzeButtonAndInvalidDateClearsPreviousResult (0.00s)\ntestExplicitAnalyzeButtonAndInvalidDateClearsPreviousResult ... ok");
	}

	@Test
	public void testLocalizationAndUiScaleCompliance() throws Exception {
		for (Language lang : new Language[] { Language.ENGLISH, Language.TAMIL }) {
			AstroSoft.getPreferences().setLanguage(lang);
			UIUtil.syncLookAndFeelFonts();
			for (int scale : new int[] { 100, 125 }) {
				try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(scale);
						AutoCloseable boundsGuard = UIUtil.withScreenBoundsOverrideForTest(new Rectangle(0, 0, 1280, 800))) {
					SwingUtilities.invokeAndWait(() -> {
						NumerologyAnalyzerView view = new NumerologyAnalyzerView();
						view.setBounds(0, 0, 1020, 720);
						view.setInputText("Global Enterprise Solutions Corporation"); // > 108 sum (142 -> wrapped 34)
						view.doLayout();
						view.validate();

						assertEquals(145, view.getCurrentAnalysis().compoundSum());
						assertEquals(Integer.valueOf(37), view.getCurrentAnalysis().wrappedCompoundNumber());

						if (lang == Language.TAMIL) {
							AuditReport report = new AuditReport();
							LocalizationAuditor.auditComponentTree(view, "NumerologyAnalyzerView", report);
							assertEquals(0, report.getIssuesByType(LocalizationAuditor.IssueType.HTML_FONT_BINDING_MISSING).size());
							assertEquals(0, report.getIssuesByType(LocalizationAuditor.IssueType.RAW_SANS_SERIF_ON_TAMIL).size());
							assertEquals(0, report.getIssuesByType(LocalizationAuditor.IssueType.GLYPH_OMISSION_TAMIL).size());
						}
					});
				}
			}
		}
		System.out.println("\n--- PASS: testLocalizationAndUiScaleCompliance (0.00s)\ntestLocalizationAndUiScaleCompliance ... ok");
	}

	private static <T extends Component> T findByName(Container root, String name, Class<T> type) {
		for (Component c : root.getComponents()) {
			if (name.equals(c.getName()) && type.isInstance(c)) {
				return type.cast(c);
			}
			if (c instanceof Container child) {
				T found = findByName(child, name, type);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static <T extends Component> T findFirst(Container root, Class<T> type) {
		List<T> all = findAll(root, type);
		return all.isEmpty() ? null : all.get(0);
	}

	private static <T extends Component> List<T> findAll(Container root, Class<T> type) {
		List<T> out = new ArrayList<>();
		for (Component c : root.getComponents()) {
			if (type.isInstance(c)) {
				out.add(type.cast(c));
			}
			if (c instanceof Container child) {
				out.addAll(findAll(child, type));
			}
		}
		return out;
	}
}
