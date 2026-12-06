/*
 * UIUtil.java
 *
 * Created on November 5, 2005, 7:34 PM
 *
 * @author E. Rajasekar.
 */

package app.astrosoft.ui.util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.net.URL;
import java.util.Collection;
import java.util.Iterator;
import java.util.Vector;

import app.astrosoft.consts.Language;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.Cell;

import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;

public class UIUtil {

	// public static final String fontTag = " <font face='" +
	// getFont().getFamily() + "' color='#00468C'> ";
	public static final String closeFontTag = "</font> ";

	public static final String htmlTag = "<html> ";

	public static final String closeHtmlTag = "</html> ";

	public static final String brTag = "<br> ";

	public static final ClassLoader classLoader = UIUtil.class.getClassLoader();

	public static final String imagePath = "/resources/images/";

	/** Returns an ImageIcon, or null if the path was invalid. */
	public static ImageIcon createImageIcon(String imageName) {

		String image = imagePath + imageName.trim() + ".gif";

		URL imgURL = UIUtil.class.getResource(image);
		if (imgURL != null) {
			return new ImageIcon(imgURL);
		}
		return null;

	}

	/** Event source cell of JTable based on mouse position * */
	public static Cell getSourceTableCell(MouseEvent e) {

		JTable table = (JTable) e.getSource();
		AstrosoftTableModel model = (AstrosoftTableModel) table.getModel();

		int row = table.rowAtPoint(e.getPoint());
		int col = table.convertColumnIndexToModel(table.columnAtPoint(e
				.getPoint()));

		return new Cell(row, model.getColumn(col));
	}

	private static final java.util.logging.Logger log = java.util.logging.Logger.getLogger(UIUtil.class.getName());

	private static boolean customFontsRegistered = false;
	private static String resolvedTamilFontName = null;
	private static Language lastSyncedLanguage = null;
	private static int lastSyncedUiScale = -1;
	private static volatile Integer startupUiScale = null;
	private static volatile Integer uiScaleOverrideForTest = null;

	public static int getUiScalePercent() {
		Integer override = uiScaleOverrideForTest;
		if (override != null) {
			return override.intValue();
		}
		if (startupUiScale != null) {
			return startupUiScale.intValue();
		}
		try {
			app.astrosoft.pref.AstrosoftPref prefs = AstroSoft.getPreferences();
			if (prefs != null) {
				int scale = prefs.getUIScale();
				startupUiScale = Integer.valueOf(scale);
				return scale;
			}
			return 100;
		} catch (Throwable ignored) {
			return 100;
		}
	}

	/**
	 * Temporarily overrides the UI scale percentage for headless multi-scale tests,
	 * re-syncing Swing UIManager fonts on entry and restoring the prior state on close.
	 */
	public static AutoCloseable withUiScaleOverrideForTest(int pct) {
		final Integer prev = uiScaleOverrideForTest;
		uiScaleOverrideForTest = Integer.valueOf(pct);
		syncLookAndFeelFonts();
		return new AutoCloseable() {
			@Override
			public void close() {
				uiScaleOverrideForTest = prev;
				syncLookAndFeelFonts();
			}
		};
	}

	public static double getUiScaleFactor() {
		return getUiScalePercent() / 100.0;
	}

	public static int scaleFontSize(int size) {
		int pct = getUiScalePercent();
		if (pct == 100) {
			return size;
		}
		return Math.max(8, (int) Math.round(size * (pct / 100.0)));
	}

	public static int scalePx(int px) {
		int pct = getUiScalePercent();
		if (pct == 100) {
			return px;
		}
		return Math.max(1, (int) Math.round(px * (pct / 100.0)));
	}

	public static Dimension scaleDim(int w, int h) {
		return new Dimension(scalePx(w), scalePx(h));
	}

	public static Dimension scaleDim(Dimension d) {
		if (d == null) {
			return null;
		}
		return new Dimension(scalePx(d.width), scalePx(d.height));
	}

	public static boolean isTightLogicalWidth(int viewportWidthPx, int thresholdLogicalPx) {
		return viewportWidthPx > 0 && (viewportWidthPx / getUiScaleFactor()) < thresholdLogicalPx;
	}

	public static synchronized void registerCustomFonts() {
		if (customFontsRegistered) {
			return;
		}
		customFontsRegistered = true;

		String[] fontFiles = {
			"NotoSansTamil-Regular.ttf",
			"NotoSansTamil-Bold.ttf",
			"tscarial.ttf"
		};

		java.awt.GraphicsEnvironment ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();

		for (String fontFile : fontFiles) {
			try {
				java.io.InputStream in = UIUtil.class.getResourceAsStream("/resources/fonts/" + fontFile);
				if (in == null) {
					in = UIUtil.class.getResourceAsStream("/fonts/" + fontFile);
				}
				if (in == null && classLoader != null) {
					in = classLoader.getResourceAsStream("resources/fonts/" + fontFile);
				}
				if (in == null && classLoader != null) {
					in = classLoader.getResourceAsStream("fonts/" + fontFile);
				}
				if (in == null) {
					java.io.File f = new java.io.File("resources/fonts/" + fontFile);
					if (!f.exists()) {
						f = new java.io.File("fonts/" + fontFile);
					}
					if (f.exists()) {
						in = new java.io.FileInputStream(f);
					}
				}
				if (in != null) {
					try (java.io.InputStream fontStream = in) {
						Font customFont = Font.createFont(Font.TRUETYPE_FONT, fontStream);
						ge.registerFont(customFont);
						log.fine("Successfully registered custom font: " + customFont.getFontName() + " (" + customFont.getFamily() + ")");
					}
				} else {
					log.fine("Font file not found: " + fontFile);
				}
			} catch (Exception e) {
				log.log(java.util.logging.Level.WARNING, "Failed to register custom font " + fontFile, e);
			}
		}
		syncHtmlDefaultStyleSheet();
	}

	public static synchronized String getTamilFontName() {
		if (resolvedTamilFontName != null) {
			return resolvedTamilFontName;
		}
		registerCustomFonts();

		java.awt.GraphicsEnvironment ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();
		String[] fontFamilies = ge.getAvailableFontFamilyNames();
		java.util.Set<String> families = new java.util.HashSet<String>(java.util.Arrays.asList(fontFamilies));

		String testWord = "சூரியன்"; // Sample Tamil word to verify glyph coverage

		String os = System.getProperty("os.name", "").toLowerCase();
		boolean isMac = os.contains("mac");
		boolean isWindows = os.contains("win");

		// Candidate list in priority order based on platform capability:
		// On macOS, native 'Tamil Sangam MN' provides dual-script coverage (Latin + Tamil) without tofu.
		// On Windows, 'Nirmala UI' (Win 8/10/11) provides dual-script, followed by bundled 'Noto Sans Tamil'.
		String[] candidates;
		if (isMac) {
			candidates = new String[] {
				"Tamil Sangam MN",
				"Tamil MN",
				"Noto Sans Tamil",
				"Arial Unicode MS"
			};
		} else if (isWindows) {
			candidates = new String[] {
				"Nirmala UI",
				"Noto Sans Tamil",
				"Latha",
				"Vijaya",
				"Arial Unicode MS"
			};
		} else {
			candidates = new String[] {
				"Noto Sans Tamil",
				"Lohit Tamil",
				"Nirmala UI",
				"Arial Unicode MS"
			};
		}

		for (String candidate : candidates) {
			if (families.contains(candidate)) {
				Font f = new Font(candidate, Font.PLAIN, 12);
				if (f.canDisplayUpTo(testWord) == -1) {
					resolvedTamilFontName = candidate;
					log.fine("Resolved Tamil font: " + resolvedTamilFontName + " on " + System.getProperty("os.name"));
					return resolvedTamilFontName;
				}
			}
		}

		// Fallback: search all registered font families for any that can display Tamil
		for (String family : fontFamilies) {
			Font f = new Font(family, Font.PLAIN, 12);
			if (f.canDisplayUpTo(testWord) == -1) {
				resolvedTamilFontName = family;
				log.fine("Resolved fallback Tamil font: " + resolvedTamilFontName + " on " + System.getProperty("os.name"));
				return resolvedTamilFontName;
			}
		}

		resolvedTamilFontName = "SansSerif";
		log.warning("No font with Tamil Unicode glyph coverage found; falling back to SansSerif");
		return resolvedTamilFontName;
	}

	/** Returns font depending on prefered language option. * */
	public static Font getFont(int style, int size) {
		Language language = AstroSoft.getPreferences().getLanguage();
		ensureLookAndFeelSynced(language);
		int scaled = scaleFontSize(size);
		if (language == Language.TAMIL) {
			return new Font(getTamilFontName(), style, scaled);
		}
		return new Font(language.font(), style, scaled);
	}

	public static Font getFont() {
		return getFont(Font.BOLD, 12);
	}

	public static Font getFont(String name, int style, int size) {
		Language language = AstroSoft.getPreferences().getLanguage();
		ensureLookAndFeelSynced(language);
		int scaled = scaleFontSize(size);
		if (language == Language.TAMIL) {
			return new Font(getTamilFontName(), style, scaled);
		}
		return new Font(name, style, scaled);
	}

	public static Font getFont(String name, int style, int en_size, int ta_size) {
		Language language = AstroSoft.getPreferences().getLanguage();
		ensureLookAndFeelSynced(language);
		if (language == Language.TAMIL) {
			return new Font(getTamilFontName(), style, scaleFontSize(ta_size));
		}
		return new Font(name, style, scaleFontSize(en_size));
	}

	public static Font getFont(int en_style, int en_size, int ta_style,
			int ta_size) {
		Language language = AstroSoft.getPreferences().getLanguage();
		ensureLookAndFeelSynced(language);
		if (language == Language.TAMIL) {
			return new Font(getTamilFontName(), ta_style, scaleFontSize(ta_size));
		}
		return new Font(language.font(), en_style, scaleFontSize(en_size));
	}

	public static Font getFont(Language lang, int style, int size) {
		int scaled = scaleFontSize(size);
		if (lang == Language.TAMIL) {
			return new Font(getTamilFontName(), style, scaled);
		}
		return new Font(lang.font(), style, scaled);
	}

	/**
	 * Derives the active UI font scaled directly by {@code scaleFactor} (bypassing
	 * global UI scale) so compact components like charts can clamp fonts to bounds.
	 */
	public static Font getFontAtScale(int style, int baseSize, double scaleFactor) {
		Language language = (AstroSoft.getPreferences() != null)
				? AstroSoft.getPreferences().getLanguage()
				: Language.ENGLISH;
		ensureLookAndFeelSynced(language);
		int scaled = Math.max(7, (int) Math.round(baseSize * scaleFactor));
		if (language == Language.TAMIL) {
			return new Font(getTamilFontName(), style, scaled);
		}
		return new Font(language.font(), style, scaled);
	}

	/**
	 * Returns a CSS-quoted font-family list suitable for Swing BasicHTML / HTMLEditorKit
	 * so Tamil fonts with spaces (e.g. 'Nirmala UI', 'Noto Sans Tamil') are not dropped.
	 */
	public static String getHtmlFontFamily() {
		Language language = (AstroSoft.getPreferences() != null)
				? AstroSoft.getPreferences().getLanguage()
				: Language.ENGLISH;
		String family = (language == Language.TAMIL) ? getTamilFontName() : language.font();
		if (family == null || family.trim().isEmpty()) {
			return "sans-serif";
		}
		String safeFamily = family.replace("'", "").trim();
		return "'" + safeFamily + "', sans-serif";
	}

	/**
	 * Ensures Swing HTML components honor their assigned Font instead of falling back
	 * to Look & Feel default logical fonts that may lack Tamil glyphs on Windows.
	 */
	public static void enableHtmlDisplayProperties(JComponent comp) {
		if (comp != null) {
			comp.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
		}
	}

	private static void ensureLookAndFeelSynced(Language language) {
		if (language == null) {
			return;
		}
		String expectedFamily = (language == Language.TAMIL) ? getTamilFontName() : language.font();
		Font currentTipFont = javax.swing.UIManager.getFont("ToolTip.font");
		boolean tipMatches = currentTipFont != null
				&& (expectedFamily.equalsIgnoreCase(currentTipFont.getFamily())
						|| expectedFamily.equalsIgnoreCase(currentTipFont.getName()));
		int uiScale = getUiScalePercent();
		if (language != lastSyncedLanguage || uiScale != lastSyncedUiScale || !tipMatches) {
			syncLookAndFeelFonts(language);
		}
	}

	/**
	 * Synchronizes Swing's UIManager component font keys (including TonicLookAndFeel's
	 * TabbedPane.selectedFont and ToolTip.font) with the active language's font.
	 */
	public static void syncLookAndFeelFonts() {
		Language language = (AstroSoft.getPreferences() != null)
				? AstroSoft.getPreferences().getLanguage()
				: Language.ENGLISH;
		syncLookAndFeelFonts(language);
	}

	public static void syncLookAndFeelFonts(Language language) {
		if (language == null) {
			language = Language.ENGLISH;
		}
		lastSyncedLanguage = language;
		lastSyncedUiScale = getUiScalePercent();
		String family = (language == Language.TAMIL) ? getTamilFontName() : language.font();
		int plainSize = scaleFontSize(11);
		int tabSize = scaleFontSize((language == Language.TAMIL) ? 9 : 11);
		int menuSize = scaleFontSize(12);
		javax.swing.plaf.FontUIResource plainFont = new javax.swing.plaf.FontUIResource(family, Font.PLAIN, plainSize);
		javax.swing.plaf.FontUIResource boldFont = new javax.swing.plaf.FontUIResource(family, Font.BOLD, plainSize);
		javax.swing.plaf.FontUIResource tabFont = new javax.swing.plaf.FontUIResource(family, Font.BOLD, tabSize);
		javax.swing.plaf.FontUIResource menuFont = new javax.swing.plaf.FontUIResource(Language.ENGLISH.font(), Font.BOLD, menuSize);

		String[] plainKeys = {
			"ToolTip.font",
			"ComboBox.font",
			"List.font",
			"Label.font",
			"Table.font",
			"Tree.font",
			"TextField.font",
			"TextArea.font",
			"FormattedTextField.font",
			"CheckBox.font",
			"RadioButton.font",
			"OptionPane.font",
			"OptionPane.messageFont"
		};
		for (String key : plainKeys) {
			javax.swing.UIManager.put(key, plainFont);
		}

		String[] boldKeys = {
			"Button.font",
			"TableHeader.font",
			"TitledBorder.font",
			"OptionPane.buttonFont"
		};
		for (String key : boldKeys) {
			javax.swing.UIManager.put(key, boldFont);
		}

		String[] menuKeys = {
			"Menu.font",
			"MenuBar.font",
			"MenuItem.font",
			"RadioButtonMenuItem.font",
			"CheckBoxMenuItem.font",
			"PopupMenu.font"
		};
		for (String key : menuKeys) {
			javax.swing.UIManager.put(key, menuFont);
		}

		javax.swing.UIManager.put("TabbedPane.font", tabFont);
		javax.swing.UIManager.put("TabbedPane.selectedFont", tabFont);
		javax.swing.UIManager.put("TabbedPane.tabInsets", new java.awt.Insets(1, 6, 1, 6));
	}

	/**
	 * Synchronizes Swing's shared HTMLEditorKit default StyleSheet and UIManager
	 * default fonts with the active language's resolved font-family.
	 */
	public static void syncHtmlDefaultStyleSheet() {
		syncLookAndFeelFonts();
		try {
			StyleSheet ss = new HTMLEditorKit().getStyleSheet();
			if (ss != null) {
				ss.addRule("body, p, div, span, table, td, th, li, font { font-family: " + getHtmlFontFamily() + "; }");
			}
		} catch (Exception e) {
			log.fine("Could not update HTMLEditorKit default StyleSheet: " + e.getMessage());
		}
	}

	/**
	 * Creates a rich-HTML JLabel with HONOR_DISPLAY_PROPERTIES enabled and the given Font.
	 */
	public static JLabel createHtmlLabel(String html, Font font) {
		JLabel label = new JLabel(html);
		enableHtmlDisplayProperties(label);
		if (font != null) {
			label.setFont(font);
		}
		return label;
	}

	/**
	 * Creates a read-only rich-HTML JEditorPane with HONOR_DISPLAY_PROPERTIES enabled and the given Font.
	 */
	public static JEditorPane createHtmlPane(String html, Font font) {
		JEditorPane pane = new JEditorPane("text/html", html);
		pane.setEditable(false);
		pane.setOpaque(false);
		enableHtmlDisplayProperties(pane);
		if (font != null) {
			pane.setFont(font);
		}
		return pane;
	}

	/**
	 * Creates a non-editable, word-wrapping JTextArea configured with the given Font and
	 * foreground color for plain multi-line display without Swing HTML rendering overhead.
	 */
	public static JTextArea createWrappingTextArea(Font font, Color fg) {
		return createWrappingTextArea(font, fg, 0);
	}

	/**
	 * Creates a read-only, transparent, word-wrapping JTextArea.
	 * When fallbackWrapWidth > 0, constrains initial width during layout passes
	 * before the component has a real width so wrapped lines report true height.
	 */
	public static JTextArea createWrappingTextArea(Font font, Color fg, int fallbackWrapWidth) {
		JTextArea area = (fallbackWrapWidth > 0) ? new JTextArea() {
			@Override
			public Dimension getPreferredSize() {
				if (getWidth() <= 0) {
					setSize(fallbackWrapWidth, Short.MAX_VALUE);
				}
				return super.getPreferredSize();
			}
		} : new JTextArea();
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setEditable(false);
		area.setFocusable(false);
		area.setOpaque(false);
		area.setBorder(null);
		if (font != null) {
			area.setFont(font);
		}
		if (fg != null) {
			area.setForeground(fg);
		}
		return area;
	}

	/**
	 * Creates a {@link JPanel} implementing {@link javax.swing.Scrollable} that tracks
	 * its parent scroll viewport's width (enabling true word wrapping on resize) while
	 * allowing vertical scrolling, with scaled empty border insets.
	 */
	public static JPanel createViewportTrackingPanel(LayoutManager layout, int padTop, int padLeft, int padBottom, int padRight) {
		JPanel panel = new ViewportTrackingPanel(layout);
		panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(
				padTop > 0 ? scalePx(padTop) : 0,
				padLeft > 0 ? scalePx(padLeft) : 0,
				padBottom > 0 ? scalePx(padBottom) : 0,
				padRight > 0 ? scalePx(padRight) : 0));
		return panel;
	}

	/**
	 * Creates a {@link javax.swing.Scrollable} viewport-tracking panel configured with
	 * a {@link javax.swing.BoxLayout} along {@code axis} and scaled empty border insets.
	 */
	public static JPanel createViewportTrackingBoxPanel(int axis, int padTop, int padLeft, int padBottom, int padRight) {
		JPanel panel = createViewportTrackingPanel(null, padTop, padLeft, padBottom, padRight);
		panel.setLayout(new javax.swing.BoxLayout(panel, axis));
		return panel;
	}

	private static final class ViewportTrackingPanel extends JPanel implements javax.swing.Scrollable {
		private ViewportTrackingPanel(LayoutManager layout) {
			super(layout);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
			return scalePx(16);
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
			int step = scalePx(16);
			int span = (orientation == javax.swing.SwingConstants.VERTICAL)
					? visibleRect.height
					: visibleRect.width;
			return Math.max(step, span - step);
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {
			return false;
		}
	}

	/**
	 * Creates a {@link java.awt.FlowLayout} that wraps components onto additional rows
	 * and reports the wrapped height in {@code preferredLayoutSize} when constrained by parent width.
	 */
	public static java.awt.FlowLayout createWrapFlowLayout(int align, int hgap, int vgap) {
		return new java.awt.FlowLayout(align, hgap, vgap) {
			@Override
			public Dimension preferredLayoutSize(Container target) {
				return layoutSize(target, true);
			}

			@Override
			public Dimension minimumLayoutSize(Container target) {
				Dimension min = layoutSize(target, false);
				min.width -= (getHgap() + 1);
				return min;
			}

			private Dimension layoutSize(Container target, boolean preferred) {
				synchronized (target.getTreeLock()) {
					int targetWidth = (target.getParent() != null && target.getParent().getWidth() > 0)
							? target.getParent().getWidth()
							: target.getWidth();
					Container container = target;
					while (targetWidth <= 0 && container.getParent() != null) {
						container = container.getParent();
						targetWidth = container.getWidth();
					}
					if (targetWidth <= 0) {
						targetWidth = Integer.MAX_VALUE;
					}
					int hgapVal = getHgap();
					int vgapVal = getVgap();
					java.awt.Insets insets = target.getInsets();
					int maxWidth = targetWidth - (insets.left + insets.right + hgapVal * 2);

					Dimension dim = new Dimension(0, 0);
					int rowWidth = 0;
					int rowHeight = 0;
					int nmembers = target.getComponentCount();
					for (int i = 0; i < nmembers; i++) {
						Component m = target.getComponent(i);
						if (m.isVisible()) {
							Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
							if (rowWidth + d.width > maxWidth && rowWidth > 0) {
								dim.width = Math.max(dim.width, rowWidth);
								if (dim.height > 0) {
									dim.height += vgapVal;
								}
								dim.height += rowHeight;
								rowWidth = 0;
								rowHeight = 0;
							}
							if (rowWidth > 0) {
								rowWidth += hgapVal;
							}
							rowWidth += d.width;
							rowHeight = Math.max(rowHeight, d.height);
						}
					}
					dim.width = Math.max(dim.width, rowWidth);
					if (dim.height > 0) {
						dim.height += vgapVal;
					}
					dim.height += rowHeight;
					dim.width += insets.left + insets.right + hgapVal * 2;
					dim.height += insets.top + insets.bottom + vgapVal * 2;
					return dim;
				}
			}
		};
	}

	public static void setPanelBackground(JComponent panel, Color color) {
		if (panel!=null){
			panel.setBackground(color);
			for (Component c : panel.getComponents()) {
				if (c instanceof JPanel) {
					setPanelBackground((JPanel) c, color);
				}
			}
		}	
	}

	public static String getFontTag() {
		return " <font face='" + getFont().getFamily() + "' color='#00468C'> ";
	}

	public static void applyOptionPaneBackground(JOptionPane optionPane,
			Color color) {
		optionPane.setBackground(color);
		for (Iterator i = getComponents(optionPane).iterator(); i.hasNext();) {
			Component comp = (Component) i.next();
			//if (comp instanceof JPanel) {
				comp.setBackground(color);
			//}
		}
	}

	public final static Collection getComponents(Container container) {
		Collection components = new Vector();
		Component[] comp = container.getComponents();
		for (int i = 0, n = comp.length; i < n; i++) {
			components.add(comp[i]);
			if (comp[i] instanceof Container) {
				components.addAll(getComponents((Container) comp[i]));
			}
		}
		return components;
	}
	
	public static void setWindowLocation(Window window, Component parentComponent) {
		
		Point comboLocation =
			parentComponent.getLocationOnScreen(  );
        Dimension size = parentComponent.getSize(  );
        Dimension windowSize = window.getSize(  );
        Dimension screenSize =
            Toolkit.getDefaultToolkit(  ).getScreenSize(  );

        if ( 
            ( ( comboLocation.x
                - ( windowSize.width - size.width ) ) <= 0 )
                && ( ( comboLocation.y + size.height
                + windowSize.height ) >= screenSize.height ) ) {
            window.setLocation( 
                0, comboLocation.y - windowSize.height );
        } else if ( 
            ( comboLocation.x
                - ( windowSize.width - size.width ) ) <= 0 ) {
            window.setLocation( 
                0, comboLocation.y + size.height );
        } else if ( 
            ( comboLocation.y + size.height
                + windowSize.height ) >= screenSize.height ) {
            window.setLocation( 
                comboLocation.x
                - ( windowSize.width - size.width ),
                comboLocation.y - windowSize.height );
        } else {
            window.setLocation( 
                comboLocation.x
                - ( windowSize.width - size.width ),
                comboLocation.y + size.height );
        }
	}

	/** Blends {@code c1} into {@code c2} by {@code ratio} in [0, 1]. */
	public static Color blendColors(Color c1, Color c2, float ratio) {
		float inv = 1.0f - ratio;
		int r = Math.round(c1.getRed() * ratio + c2.getRed() * inv);
		int g = Math.round(c1.getGreen() * ratio + c2.getGreen() * inv);
		int b = Math.round(c1.getBlue() * ratio + c2.getBlue() * inv);
		return new Color(Math.min(255, Math.max(0, r)),
				Math.min(255, Math.max(0, g)),
				Math.min(255, Math.max(0, b)));
	}
}
