package app.astrosoft.ui.test;

import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.Test;

import app.astrosoft.core.Horoscope;
import app.astrosoft.test.SampleHoroscopes;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.FileChooserPanel;
import app.astrosoft.ui.dlg.PrintDialog;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

/**
 * Verifies that FileChooserPanel and PrintDialog keep all buttons visible
 * without horizontal clipping or overflow at >100% UI scale.
 */
public class PrintDialogLayoutTest {

	@Test
	public void testFileChooserPanelWidthBoundedWithLongPathAt125And150() throws Exception {
		for (int scale : new int[] { 125, 150 }) {
			try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(scale)) {
				SwingUtilities.invokeAndWait(() -> {
					Dimension baseSize = new Dimension(390, 60);
					String longPath = "/Users/example/Documents/Astrology/Horoscopes/CaseStudies/VeryLongChartName_Horoscope.pdf";
					FileChooserPanel panel = new FileChooserPanel(
							baseSize, longPath, "Output File ",
							FileOps.FileDialogMode.SAVE,
							AstrosoftFileFilter.PDF_EXTN);
					int maxExpectedWidth = UIUtil.scaleDim(baseSize).width;
					assertTrue("Scale " + scale + "%: FileChooserPanel preferred width ("
							+ panel.getPreferredSize().width + ") must not exceed scaled width ("
							+ maxExpectedWidth + ")",
							panel.getPreferredSize().width <= maxExpectedWidth);
				});
			}
		}
	}

	@Test
	public void testPrintDialogButtonsFitWithoutHorizontalScrollAt125() throws Exception {
		try (AutoCloseable scaleGuard = UIUtil.withUiScaleOverrideForTest(125)) {
			SwingUtilities.invokeAndWait(() -> {
				AstroSoft frame = new AstroSoft();
				PrintDialog dlg = null;
				try {
					Horoscope h = SampleHoroscopes.getMyHoroscope();
					frame.computeHoroscope(h.getBirthData());
					dlg = new PrintDialog(frame);
					dlg.addNotify();
					dlg.validate();
					layoutTree(dlg);

					int contentWidth = dlg.getContentPane().getWidth();
					assertTrue("Dialog content width must be positive", contentWidth > 0);

					List<JButton> buttons = findAll(dlg.getContentPane(), JButton.class);
					assertTrue("PrintDialog must have Browse, Print, Cancel buttons", buttons.size() >= 3);
					for (JButton btn : buttons) {
						if (!btn.isShowing() && btn.getWidth() == 0) {
							continue;
						}
						Point loc = SwingUtilities.convertPoint(btn, 0, 0, dlg.getContentPane());
						assertTrue("Button '" + btn.getText() + "' right edge (" + (loc.x + btn.getWidth())
								+ ") exceeds dialog width (" + contentWidth + ")",
								loc.x >= 0 && (loc.x + btn.getWidth()) <= contentWidth);
					}

					for (JScrollPane sp : findAll(dlg.getContentPane(), JScrollPane.class)) {
						assertTrue("Horizontal scrollbar should not be needed (view width "
								+ sp.getViewport().getViewSize().width + " vs viewport "
								+ sp.getViewport().getExtentSize().width + ")",
								sp.getViewport().getViewSize().width <= sp.getViewport().getExtentSize().width);
					}
				} finally {
					if (dlg != null) {
						dlg.dispose();
					}
					frame.dispose();
				}
			});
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
}
