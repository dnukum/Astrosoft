/**
 * EphemerisView.java
 * Created On 2006, Apr 6, 2006 3:33:23 PM
 * @author E. Rajasekar
 */
package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Calendar;
import java.util.Date;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.JTableHeader;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.TableStyle;
import app.astrosoft.core.Ephemeris;
import app.astrosoft.core.Ephemeris.Mode;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.CalendarChooser;
import app.astrosoft.ui.comp.CalendarSpinner;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.comp.DateListener;
import app.astrosoft.ui.comp.TitleLabel;
import app.astrosoft.ui.comp.TitledTable;
import app.astrosoft.ui.comp.modern.DatePickerDialog;
import app.astrosoft.ui.comp.modern.ModernButton;
import app.astrosoft.ui.comp.modern.ModernScrollBarUI;
import app.astrosoft.ui.dlg.EphemerisConfigDialog;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.EphemerisCellRenderer;
import app.astrosoft.ui.table.Table;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.util.AstroUtil;
import app.astrosoft.util.Internalization;

public class EphemerisView extends AstrosoftView {

	public enum UiMode {
		Basic,
		Advanced
	}

	private static final Logger log = Logger.getLogger(EphemerisView.class.getName());

	private static final Dimension viewSize = new Dimension(860, 500);
	private static final Dimension basicDailyTableSize = new Dimension(viewSize.width, 468);
	private static final Dimension monthyTableSize = new Dimension(viewSize.width, 330);
	private static final Dimension D1_CHART_SIZE = new Dimension(316, 316);
	private static final int CARD_ARC = 12;

	private static final Integer[] HOUR_STEPS = { 1, 2, 3, 4, 6, 12 };
	private static final Integer[] MINUTE_STEPS = { 1, 5, 10, 15, 30, 45 };
	private static final AstrosoftTableColumn[] PLANET_COLS = {
			AstrosoftTableColumn.Sun, AstrosoftTableColumn.Moon, AstrosoftTableColumn.Mars,
			AstrosoftTableColumn.Mercury, AstrosoftTableColumn.Jupiter, AstrosoftTableColumn.Venus,
			AstrosoftTableColumn.Saturn, AstrosoftTableColumn.Rahu, AstrosoftTableColumn.Ketu
	};

	// Table & model
	private AstrosoftTableModel tableModel;
	private AstrosoftTable advTable;

	// Advanced mode controls
	private ModernButton advDateBtn;
	private ModernButton advLocTimeBtn;
	private ModernButton hrBackBtn;
	private JComboBox<Integer> hrStepCombo;
	private ModernButton hrFwdBtn;
	private ModernButton minBackBtn;
	private JComboBox<Integer> minStepCombo;
	private ModernButton minFwdBtn;
	private ModernButton advDailyBtn;
	private ModernButton advMonthlyBtn;

	// Advanced D1 chart panel & time controls
	private JPanel chartCard;
	private JLabel chartSubtitleLabel;
	private JPanel chartContainer;
	private JSplitPane advSplitPane;
	private JLabel timeRefLabel;
	private ModernButton nowBtn;
	private javax.swing.JSlider dayScrubber;
	private boolean isSyncingControls = false;

	// Body cards
	private CardLayout bodyCardLayout;
	private JPanel bodyCardPanel;

	// State
	private UiMode uiMode = UiMode.Advanced;
	private Ephemeris currentEphemeris;
	private Calendar ephDate;
	private Calendar activeDateTime;
	private Place sessionPlace;
	private Mode ephMode;
	private int selectedMonthRow = 0;
	private boolean isUpdatingTable = false;

	public EphemerisView(Ephemeris eph, Point loc) {
		super(viewSize, loc);

		this.currentEphemeris = eph;
		this.ephMode = eph.getMode();
		this.ephDate = (Calendar) eph.getDate().clone();
		initSessionStateFromPrefs();

		tableModel = new AstrosoftTableModel(eph.getEphemerisTable());

		bodyCardLayout = new CardLayout();
		bodyCardPanel = new JPanel(bodyCardLayout);
		ensureAdvancedCardCreated();
		syncAdvancedControls();
		bodyCardLayout.show(bodyCardPanel, UiMode.Advanced.name());
		add(bodyCardPanel, BorderLayout.CENTER);
		updateEphTable();
	}

	private void ensureAdvancedCardCreated() {
		if (advTable != null) {
			return;
		}
		UIConsts.ChartTheme theme = UIConsts.getChartTheme();
		advTable = new AstrosoftTable(tableModel, TableStyle.SCROLL_SINGLE_ROW_SELECT);
		advTable.setDefaultRenderer(Ephemeris.EphData.class, new EphemerisCellRenderer(true));
		advTable.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
		applyThemeToAdvancedTable(theme);
		setEphemerisColumnWidths(advTable, true);
		advTable.getSelectionModel().addListSelectionListener(e -> onTableRowSelected(advTable, e.getValueIsAdjusting()));

		bodyCardPanel.add(wrapAdvancedForScale(createAdvancedBodyCard(theme)), UiMode.Advanced.name());
	}

	private JPanel createAdvancedBodyCard(UIConsts.ChartTheme theme) {
		JPanel advRoot = new JPanel(new BorderLayout(0, 12));
		advRoot.setBackground(UIConsts.CANVAS_BACKGROUND);
		advRoot.setBorder(BorderFactory.createEmptyBorder(12, 16, 14, 16));

		advRoot.add(createAdvancedToolbarCard(theme), BorderLayout.NORTH);

		// Left: Expandable themed table card
		JPanel tableCard = createRoundedCard(theme);
		tableCard.setLayout(new BorderLayout(0, 6));
		tableCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

		JScrollPane tableScroll = new JScrollPane(advTable);
		tableScroll.setBorder(BorderFactory.createEmptyBorder());
		tableScroll.getViewport().setBackground(theme.getBackground());
		tableScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
		tableScroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
		tableCard.add(tableScroll, BorderLayout.CENTER);

		// Right: Live D1 Chart card + Day Scrubber & Nudge Bar (Daily mode only)
		chartCard = createRoundedCard(theme);
		chartCard.setLayout(new BorderLayout(0, 8));
		chartCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
		chartCard.setPreferredSize(UIUtil.scaleDim(372, 480));
		chartCard.setMinimumSize(UIUtil.scaleDim(356, 440));

		JPanel chartHeader = new JPanel(new BorderLayout());
		chartHeader.setOpaque(false);
		JLabel chartTitle = new JLabel("D1 Rasi Chart");
		chartTitle.setFont(UIUtil.getFont(Font.BOLD, 13));
		chartTitle.setForeground(theme.getLabelColor());

		chartSubtitleLabel = new JLabel("");
		chartSubtitleLabel.setFont(UIUtil.getFont(Font.PLAIN, 11));
		chartSubtitleLabel.setForeground(theme.getPlanetForeground());

		chartHeader.add(chartTitle, BorderLayout.WEST);
		chartHeader.add(chartSubtitleLabel, BorderLayout.EAST);
		chartCard.add(chartHeader, BorderLayout.NORTH);

		chartContainer = new JPanel(new GridBagLayout());
		chartContainer.setOpaque(false);
		chartContainer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

		JPanel controlsDeck = createTimeControlsDeck(theme);
		controlsDeck.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
		int deckW = UIUtil.scalePx(D1_CHART_SIZE.width);
		int deckH = controlsDeck.getPreferredSize().height;
		controlsDeck.setPreferredSize(new Dimension(deckW, deckH));
		controlsDeck.setMaximumSize(new Dimension(deckW, deckH));

		JPanel chartStack = new JPanel();
		chartStack.setLayout(new javax.swing.BoxLayout(chartStack, javax.swing.BoxLayout.Y_AXIS));
		chartStack.setOpaque(false);
		chartStack.add(chartContainer);
		chartStack.add(javax.swing.Box.createVerticalStrut(UIUtil.scalePx(20)));
		chartStack.add(controlsDeck);

		JPanel centerHost = new JPanel(new GridBagLayout());
		centerHost.setOpaque(false);
		centerHost.add(chartStack);
		chartCard.add(centerHost, BorderLayout.CENTER);

		advSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableCard, chartCard);
		advSplitPane.setResizeWeight(1.0);
		advSplitPane.setContinuousLayout(true);
		advSplitPane.setBorder(null);
		advSplitPane.setOpaque(false);
		advSplitPane.setDividerSize(8);

		chartCard.setVisible(ephMode.isDaily());
		advSplitPane.setDividerSize(ephMode.isDaily() ? 8 : 0);

		advRoot.add(advSplitPane, BorderLayout.CENTER);
		return advRoot;
	}

	private JPanel createRoundedCard(final UIConsts.ChartTheme theme) {
		JPanel card = new JPanel() {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth();
				int h = getHeight();
				g2.setColor(theme.getBackground());
				g2.fillRoundRect(0, 0, w - 1, h - 1, CARD_ARC, CARD_ARC);
				g2.setColor(theme.getBorderColor());
				g2.drawRoundRect(0, 0, w - 1, h - 1, CARD_ARC, CARD_ARC);
				g2.dispose();
			}
		};
		card.setOpaque(false);
		return card;
	}

	private void applyThemeToAdvancedTable(UIConsts.ChartTheme theme) {
		advTable.setBackground(theme.getBackground());
		advTable.setForeground(theme.getPlanetForeground());
		advTable.setGridColor(theme.getBorderColor());
		advTable.setShowVerticalLines(false);
		advTable.setShowHorizontalLines(true);
		advTable.setIntercellSpacing(new Dimension(0, 1));
		advTable.setSelectionBackground(theme.getPrimaryAccentColor());
		advTable.setSelectionForeground(Color.WHITE);

		JTableHeader th = advTable.getTableHeader();
		if (th != null) {
			th.setBackground(theme.getBackground());
			th.setForeground(theme.getLabelColor());
			if (UIUtil.getUiScalePercent() <= 100) {
				th.setPreferredSize(new Dimension(th.getPreferredSize().width, 30));
			} else {
				UIUtil.scaleTableHeaderHeight(advTable, 30);
			}
			th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.getBorderColor()));
		}
	}

	private void onTableRowSelected(AstrosoftTable sourceTable, boolean adjusting) {
		if (isUpdatingTable || adjusting) {
			return;
		}
		int row = sourceTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		if (ephMode.isDaily()) {
			int maxDay = activeDateTime.getActualMaximum(Calendar.DAY_OF_MONTH);
			int day = Math.min(row + 1, maxDay);
			activeDateTime.set(Calendar.DAY_OF_MONTH, day);
			log.fine("Ephemeris active day selected: " + day);
		} else {
			selectedMonthRow = Math.min(row, 11);
		}
		if (uiMode == UiMode.Advanced) {
			updateD1Chart(row);
		}
	}

	private void initSessionStateFromPrefs() {
		AstrosoftPref prefs = AstroSoft.getPreferences();
		sessionPlace = prefs.getPlace();
		activeDateTime = (Calendar) ephDate.clone();
		double calcHours = prefs.getEphCalcTime();
		int hr = (int) Math.floor(calcHours);
		int min = (int) Math.round((calcHours - hr) * 60.0);
		if (min == 60) {
			hr = (hr + 1) % 24;
			min = 0;
		}
		activeDateTime.set(Calendar.HOUR_OF_DAY, hr);
		activeDateTime.set(Calendar.MINUTE, min);
		activeDateTime.set(Calendar.SECOND, 0);
		activeDateTime.set(Calendar.MILLISECOND, 0);
		if (ephDate != null) {
			activeDateTime.set(Calendar.YEAR, ephDate.get(Calendar.YEAR));
			activeDateTime.set(Calendar.MONTH, ephDate.get(Calendar.MONTH));
			int maxDay = activeDateTime.getActualMaximum(Calendar.DAY_OF_MONTH);
			if (activeDateTime.get(Calendar.DAY_OF_MONTH) > maxDay) {
				activeDateTime.set(Calendar.DAY_OF_MONTH, maxDay);
			}
		}
		selectedMonthRow = activeDateTime.get(Calendar.MONTH);
	}

	private JPanel createAdvancedToolbarCard(UIConsts.ChartTheme theme) {
		JPanel bar = createRoundedCard(theme);
		bar.setLayout(new BorderLayout(8, 0));
		bar.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

		Color accent = theme.getPrimaryAccentColor();
		Color fgClr = theme.getLabelColor();

		// Left: Date button + Time & Location pill
		JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		leftPanel.setOpaque(false);

		advDateBtn = new ModernButton("", ModernButton.Style.SECONDARY, accent);
		advDateBtn.setFont(UIUtil.getFont(Font.BOLD, 12));
		if (UIUtil.getUiScalePercent() <= 100) {
			advDateBtn.setPreferredSize(new Dimension(98, 28));
		} else {
			advDateBtn.setPreferredSize(null);
		}
		advDateBtn.addActionListener(e -> openAdvancedDatePicker());

		advLocTimeBtn = new ModernButton("", ModernButton.Style.SECONDARY, accent);
		advLocTimeBtn.setFont(UIUtil.getFont(Font.PLAIN, 12));
		if (UIUtil.getUiScalePercent() <= 100) {
			advLocTimeBtn.setPreferredSize(new Dimension(210, 28));
		} else {
			advLocTimeBtn.setPreferredSize(null);
		}
		advLocTimeBtn.addActionListener(e -> openTimeAndLocationDialog());

		leftPanel.add(advDateBtn);
		leftPanel.add(advLocTimeBtn);

		// Right: Daily / Monthly toggle
		JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
		modePanel.setOpaque(false);

		advDailyBtn = new ModernButton(Internalization.getString(Mode.Daily.name()), ModernButton.Style.PRIMARY, accent);
		advDailyBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
		if (UIUtil.getUiScalePercent() <= 100) {
			advDailyBtn.setPreferredSize(new Dimension(68, 28));
		} else {
			advDailyBtn.setPreferredSize(null);
		}
		advDailyBtn.addActionListener(e -> switchEphMode(Mode.Daily));

		advMonthlyBtn = new ModernButton(Internalization.getString(Mode.Monthly.name()), ModernButton.Style.SECONDARY, accent);
		advMonthlyBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
		if (UIUtil.getUiScalePercent() <= 100) {
			advMonthlyBtn.setPreferredSize(new Dimension(76, 28));
		} else {
			advMonthlyBtn.setPreferredSize(null);
		}
		advMonthlyBtn.addActionListener(e -> switchEphMode(Mode.Monthly));

		modePanel.add(advDailyBtn);
		modePanel.add(advMonthlyBtn);

		bar.add(leftPanel, BorderLayout.WEST);
		bar.add(modePanel, BorderLayout.EAST);

		return bar;
	}

	/** Option 2: Day Scrubber + Nudge Bar placed 20px directly below the D1 Rasi Chart. */
	private JPanel createTimeControlsDeck(final UIConsts.ChartTheme theme) {
		final Color accent = theme.getPrimaryAccentColor();
		final Color borderClr = theme.getBorderColor();
		final Color deckBg = blendColor(theme.getBackground(), borderClr, 0.14f);
		final Color trackUnfilled = blendColor(theme.getBackground(), borderClr, 0.35f);

		JPanel deck = new JPanel(new BorderLayout(0, UIUtil.scalePx(6))) {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(deckBg);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
				g2.setColor(borderClr);
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
				g2.dispose();
			}
		};
		deck.setOpaque(false);
		deck.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(8), UIUtil.scalePx(10), UIUtil.scalePx(8), UIUtil.scalePx(10)));

		// Row 1: Current time reference + Now reset
		JPanel topRow = new JPanel(new BorderLayout(UIUtil.scalePx(6), 0));
		topRow.setOpaque(false);
		timeRefLabel = new JLabel("");
		timeRefLabel.setFont(UIUtil.getFont(Font.BOLD, 12));
		timeRefLabel.setForeground(theme.getPlanetForeground());

		nowBtn = new ModernButton("Now", ModernButton.Style.SECONDARY, accent);
		nowBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
		nowBtn.setToolTipText("Reset to current date & time");
		if (UIUtil.getUiScalePercent() <= 100) {
			nowBtn.setPreferredSize(new Dimension(52, 24));
		} else {
			nowBtn.setPreferredSize(null);
		}
		nowBtn.addActionListener(e -> resetToNow());

		topRow.add(timeRefLabel, BorderLayout.WEST);
		topRow.add(nowBtn, BorderLayout.EAST);

		// Row 2: 24-hour Day Scrubber + 12a/6a/12p/6p/11:59p ticks
		JPanel scrubberPanel = new JPanel(new BorderLayout(0, 0));
		scrubberPanel.setOpaque(false);
		dayScrubber = new javax.swing.JSlider(0, 1439, 0);
		dayScrubber.setOpaque(false);
		dayScrubber.setFocusable(false);
		dayScrubber.setPreferredSize(UIUtil.scaleDim(280, 22));
		dayScrubber.setUI(new javax.swing.plaf.basic.BasicSliderUI(dayScrubber) {
			@Override
			protected Dimension getThumbSize() {
				int d = UIUtil.scalePx(16);
				return new Dimension(d, d);
			}

			@Override
			public void paintTrack(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int th = Math.max(5, UIUtil.scalePx(6));
				int ty = trackRect.y + (trackRect.height - th) / 2;
				int tx = trackRect.x;
				int tw = trackRect.width;
				int thumbCx = thumbRect.x + thumbRect.width / 2;

				g2.setColor(trackUnfilled);
				g2.fillRoundRect(tx, ty, tw, th, th, th);

				int fillW = Math.max(0, Math.min(tw, thumbCx - tx));
				if (fillW > 0) {
					g2.setColor(accent);
					g2.fillRoundRect(tx, ty, fillW, th, th, th);
				}

				g2.setColor(borderClr);
				g2.drawRoundRect(tx, ty, tw - 1, th, th, th);
				g2.dispose();
			}

			@Override
			public void paintThumb(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int d = Math.min(thumbRect.width, thumbRect.height) - 2;
				int x = thumbRect.x + (thumbRect.width - d) / 2;
				int y = thumbRect.y + (thumbRect.height - d) / 2;
				g2.setColor(Color.WHITE);
				g2.fillOval(x, y, d, d);
				g2.setColor(accent);
				g2.setStroke(new java.awt.BasicStroke(2.5f));
				g2.drawOval(x, y, d, d);
				g2.dispose();
			}
		});
		dayScrubber.addChangeListener(e -> {
			if (isSyncingControls || !ephMode.isDaily()) {
				return;
			}
			int mins = dayScrubber.getValue();
			activeDateTime.set(Calendar.HOUR_OF_DAY, mins / 60);
			activeDateTime.set(Calendar.MINUTE, mins % 60);
			activeDateTime.set(Calendar.SECOND, 0);
			ephDate = (Calendar) activeDateTime.clone();
			syncAdvancedControls();
			if (!dayScrubber.getValueIsAdjusting()) {
				updateEphTable();
			} else {
				updateD1Chart(Math.max(0, activeDateTime.get(Calendar.DAY_OF_MONTH) - 1));
			}
		});

		JPanel tickRow = new JPanel(new java.awt.GridLayout(1, 5));
		tickRow.setOpaque(false);
		String[] ticks = { "12a", "6a", "12p", "6p", "11:59p" };
		for (int i = 0; i < ticks.length; i++) {
			JLabel lbl = new JLabel(ticks[i]);
			lbl.setFont(UIUtil.getFont(Font.PLAIN, 10));
			lbl.setForeground(theme.getLabelColor());
			lbl.setHorizontalAlignment(i == 0 ? JLabel.LEFT : (i == ticks.length - 1 ? JLabel.RIGHT : JLabel.CENTER));
			tickRow.add(lbl);
		}
		scrubberPanel.add(dayScrubber, BorderLayout.CENTER);
		scrubberPanel.add(tickRow, BorderLayout.SOUTH);

		// Row 3: Compact Hour & Minute nudge groups
		JPanel nudgeRow = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.CENTER, UIUtil.scalePx(4), UIUtil.scalePx(2)));
		nudgeRow.setOpaque(false);

		hrBackBtn = createStepButton("\u2039", accent, e -> stepActiveMinutes(-getSelectedStep(hrStepCombo) * 60));
		hrStepCombo = createStepCombo(HOUR_STEPS, 1, "hr");
		hrFwdBtn = createStepButton("\u203A", accent, e -> stepActiveMinutes(getSelectedStep(hrStepCombo) * 60));

		minBackBtn = createStepButton("\u2039", accent, e -> stepActiveMinutes(-getSelectedStep(minStepCombo)));
		minStepCombo = createStepCombo(MINUTE_STEPS, 15, "min");
		minFwdBtn = createStepButton("\u203A", accent, e -> stepActiveMinutes(getSelectedStep(minStepCombo)));

		nudgeRow.add(hrBackBtn);
		nudgeRow.add(hrStepCombo);
		nudgeRow.add(hrFwdBtn);
		nudgeRow.add(javax.swing.Box.createHorizontalStrut(UIUtil.scalePx(6)));
		nudgeRow.add(minBackBtn);
		nudgeRow.add(minStepCombo);
		nudgeRow.add(minFwdBtn);

		deck.add(topRow, BorderLayout.NORTH);
		deck.add(scrubberPanel, BorderLayout.CENTER);
		deck.add(nudgeRow, BorderLayout.SOUTH);
		return deck;
	}

	private static Color blendColor(Color base, Color tint, float ratio) {
		float r = Math.max(0f, Math.min(1f, ratio));
		int red = Math.round(base.getRed() * (1f - r) + tint.getRed() * r);
		int green = Math.round(base.getGreen() * (1f - r) + tint.getGreen() * r);
		int blue = Math.round(base.getBlue() * (1f - r) + tint.getBlue() * r);
		return new Color(red, green, blue);
	}

	private JPanel wrapAdvancedForScale(JPanel advRoot) {
		if (UIUtil.getUiScalePercent() <= 100) {
			return advRoot;
		}
		JScrollPane advScroll = new JScrollPane(advRoot,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		advScroll.setBorder(BorderFactory.createEmptyBorder());
		advScroll.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
		advScroll.getHorizontalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
		JPanel host = new JPanel(new BorderLayout());
		host.add(advScroll, BorderLayout.CENTER);
		return host;
	}

	private ModernButton createStepButton(String text, Color accent, ActionListener listener) {
		ModernButton btn = new ModernButton(text, ModernButton.Style.SECONDARY, accent);
		btn.setFont(UIUtil.getFont(Font.BOLD, 12));
		btn.setMargin(new java.awt.Insets(2, 4, 2, 4));
		btn.setPreferredSize(UIUtil.scaleDim(28, 26));
		btn.addActionListener(listener);
		return btn;
	}

	private JComboBox<Integer> createStepCombo(Integer[] values, int defaultVal, final String unit) {
		JComboBox<Integer> combo = new JComboBox<>(values);
		combo.setSelectedItem(defaultVal);
		combo.setFont(UIUtil.getFont(Font.PLAIN, 11));
		combo.setPreferredSize(UIUtil.scaleDim(66, 26));
		combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
			@Override
			public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
					boolean isSelected, boolean cellHasFocus) {
				super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
				if (value != null && unit != null) {
					setText(value + " " + unit);
				}
				return this;
			}
		});
		return combo;
	}

	private int getSelectedStep(JComboBox<Integer> combo) {
		Object val = combo.getSelectedItem();
		return (val instanceof Integer) ? (Integer) val : 1;
	}

	public void setUiMode(UiMode mode) {
		// Basic mode is disabled; keep Advanced mode active.
		this.uiMode = UiMode.Advanced;
		ensureAdvancedCardCreated();
		syncAdvancedControls();
		bodyCardLayout.show(bodyCardPanel, UiMode.Advanced.name());
		updateEphTable();
	}

	private void switchEphMode(Mode newMode) {
		if (newMode == null || newMode == ephMode) {
			return;
		}
		int selectedRow = advTable != null ? advTable.getSelectedRow() : -1;
		if (selectedRow == -1 && ephMode.isMonthly()) {
			selectedRow = selectedMonthRow;
		}
		ephMode = newMode;

		if (ephMode.isMonthly()) {
			selectedMonthRow = activeDateTime.get(Calendar.MONTH);
		} else {
			if (selectedRow >= 0 && selectedRow < 12) {
				ephDate.set(Calendar.MONTH, selectedRow);
				activeDateTime.set(Calendar.MONTH, selectedRow);
				activeDateTime.set(Calendar.DAY_OF_MONTH, 1);
				selectedMonthRow = selectedRow;
			}
		}

		syncAdvancedControls();
		updateEphTable();
	}

	private void syncAdvancedControls() {
		if (advDateBtn == null) {
			return;
		}
		SimpleDateFormat fmt = new SimpleDateFormat(ephMode.isMonthly() ? "yyyy" : "MMM yyyy");
		advDateBtn.setText(fmt.format(activeDateTime.getTime()) + " \u25BE");

		String city = sessionPlace.city();
		String shortCity = (city.length() > 14) ? city.substring(0, 12) + "..." : city;
		String timeStr = AstroUtil.timeFormat(toCalcHours(activeDateTime));
		advLocTimeBtn.setText(shortCity + " \u2022 " + timeStr);
		advLocTimeBtn.setToolTipText(sessionPlace.toString() + " (" + timeStr + ")");

		boolean isDaily = ephMode.isDaily();
		if (hrBackBtn != null) {
			hrBackBtn.setEnabled(isDaily);
			hrStepCombo.setEnabled(isDaily);
			hrFwdBtn.setEnabled(isDaily);
			minBackBtn.setEnabled(isDaily);
			minStepCombo.setEnabled(isDaily);
			minFwdBtn.setEnabled(isDaily);
		}
		if (nowBtn != null) {
			nowBtn.setEnabled(isDaily);
		}
		if (dayScrubber != null) {
			dayScrubber.setEnabled(isDaily);
			isSyncingControls = true;
			try {
				int mins = activeDateTime.get(Calendar.HOUR_OF_DAY) * 60 + activeDateTime.get(Calendar.MINUTE);
				dayScrubber.setValue(Math.max(0, Math.min(1439, mins)));
			} finally {
				isSyncingControls = false;
			}
		}
		if (timeRefLabel != null) {
			String dateStr = new SimpleDateFormat("MMM d, yyyy").format(activeDateTime.getTime());
			timeRefLabel.setText(dateStr + " \u2022 " + timeStr);
		}

		advDailyBtn.setButtonStyle(isDaily ? ModernButton.Style.PRIMARY : ModernButton.Style.SECONDARY);
		advMonthlyBtn.setButtonStyle(isDaily ? ModernButton.Style.SECONDARY : ModernButton.Style.PRIMARY);

		if (chartCard != null && advSplitPane != null) {
			chartCard.setVisible(isDaily);
			advSplitPane.setDividerSize(isDaily ? 8 : 0);
			advSplitPane.revalidate();
			advSplitPane.repaint();
		}
	}

	private void openAdvancedDatePicker() {
		int clampedYear = Math.max(DatePickerDialog.MIN_YEAR,
				Math.min(DatePickerDialog.MAX_YEAR, activeDateTime.get(Calendar.YEAR)));
		LocalDate initial = LocalDate.of(
				clampedYear,
				activeDateTime.get(Calendar.MONTH) + 1,
				activeDateTime.get(Calendar.DAY_OF_MONTH));

		LocalDate picked = DatePickerDialog.showDatePicker(this, initial);
		if (picked == null) {
			return;
		}
		activeDateTime.set(Calendar.YEAR, picked.getYear());
		if (ephMode.isDaily()) {
			activeDateTime.set(Calendar.MONTH, picked.getMonthValue() - 1);
			activeDateTime.set(Calendar.DAY_OF_MONTH, picked.getDayOfMonth());
			selectedMonthRow = picked.getMonthValue() - 1;
		}
		ephDate = (Calendar) activeDateTime.clone();
		syncAdvancedControls();
		updateEphTable();
	}

	private void openTimeAndLocationDialog() {
		LocalTime initialTime = LocalTime.of(
				activeDateTime.get(Calendar.HOUR_OF_DAY),
				activeDateTime.get(Calendar.MINUTE));
		EphemerisConfigDialog.Result res = EphemerisConfigDialog.showConfigDialog(this, initialTime, sessionPlace);
		if (res == null) {
			return;
		}
		activeDateTime.set(Calendar.HOUR_OF_DAY, res.getTime().getHour());
		activeDateTime.set(Calendar.MINUTE, res.getTime().getMinute());
		activeDateTime.set(Calendar.SECOND, 0);
		if (res.getPlace() != null) {
			sessionPlace = res.getPlace();
		}
		syncAdvancedControls();
		updateEphTable();
	}

	public void stepActiveMinutes(int deltaMinutes) {
		if (uiMode != UiMode.Advanced || !ephMode.isDaily()) {
			return;
		}
		activeDateTime.add(Calendar.MINUTE, deltaMinutes);
		int yr = activeDateTime.get(Calendar.YEAR);
		if (yr < DatePickerDialog.MIN_YEAR) {
			activeDateTime.set(DatePickerDialog.MIN_YEAR, Calendar.JANUARY, 1, 0, 0, 0);
		} else if (yr > DatePickerDialog.MAX_YEAR) {
			activeDateTime.set(DatePickerDialog.MAX_YEAR, Calendar.DECEMBER, 31, 23, 59, 0);
		}
		ephDate = (Calendar) activeDateTime.clone();
		selectedMonthRow = activeDateTime.get(Calendar.MONTH);
		log.fine("Stepped Ephemeris time by " + deltaMinutes + "m -> " + activeDateTime.getTime());
		syncAdvancedControls();
		updateEphTable();
	}

	private static double toCalcHours(Calendar cal) {
		return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0;
	}

	private void setEphemerisColumnWidths(AstrosoftTable targetTable, boolean advancedMode) {
		UIUtil.scaleTableRowHeight(targetTable, 26, 26);
		boolean showAsc = advancedMode && ephMode.isDaily();

		if (ephMode != null && ephMode.isMonthly()) {
			targetTable.setColumnWidth(60, AstrosoftTableColumn.Month);
			targetTable.setColumnWidth(80, PLANET_COLS);
		} else if (showAsc) {
			targetTable.setColumnWidth(45, AstrosoftTableColumn.Date);
			targetTable.setColumnWidth(72, AstrosoftTableColumn.Ascendant);
			targetTable.setColumnWidth(72, PLANET_COLS);
		} else {
			targetTable.setColumnWidth(50, AstrosoftTableColumn.Date);
			targetTable.setColumnWidth(80, PLANET_COLS);
		}
	}

	private void updateEphTable() {
		currentEphemeris = new Ephemeris(activeDateTime, ephMode, toCalcHours(activeDateTime), sessionPlace, true);

		Table table = currentEphemeris.getEphemerisTable();

		isUpdatingTable = true;
		try {
			tableModel.updateColumns(table.getColumnMetaData());
			tableModel.updateData(table.getTableData());

			if (advTable != null) {
				advTable.localizeColumns();
				setEphemerisColumnWidths(advTable, true);
			}

			if (advTable != null) {
				int targetRow = ephMode.isDaily()
						? (activeDateTime.get(Calendar.DAY_OF_MONTH) - 1)
						: selectedMonthRow;
				if (targetRow >= 0 && targetRow < advTable.getRowCount()) {
					advTable.setRowSelectionInterval(targetRow, targetRow);
					final int scrollRow = targetRow;
					SwingUtilities.invokeLater(() -> {
						Rectangle rect = advTable.getCellRect(scrollRow, 0, true);
						advTable.scrollRectToVisible(rect);
					});
					if (ephMode.isDaily()) {
						updateD1Chart(targetRow);
					}
				}
			}
		} finally {
			isUpdatingTable = false;
		}
	}

	private void updateD1Chart(int rowIndex) {
		if (chartContainer == null || currentEphemeris == null || !ephMode.isDaily()) {
			return;
		}
		PlanetChartData chartData = currentEphemeris.getPlanetChartData(rowIndex);
		if (chartData == null) {
			return;
		}

		Calendar displayCal = (Calendar) activeDateTime.clone();
		if (ephMode.isDaily()) {
			displayCal.set(Calendar.DAY_OF_MONTH, rowIndex + 1);
		} else {
			displayCal.set(Calendar.MONTH, rowIndex);
			displayCal.set(Calendar.DAY_OF_MONTH, 1);
		}
		String tzId = sessionPlace.astrosoftTimeZone().getTimeZone().getDisplayName(false, java.util.TimeZone.SHORT, java.util.Locale.ENGLISH);
		chartSubtitleLabel.setText(sessionPlace.city() + " (" + tzId + ")");

		UIConsts.ChartTheme theme = UIConsts.getChartTheme();
		Chart d1Chart = new Chart(chartData, UIUtil.scaleDim(D1_CHART_SIZE));
		if (UIUtil.getUiScalePercent() > 100) {
			d1Chart.setClampFontToChartBounds(true);
		}
		d1Chart.setSmartPlanetLayout(true);
		d1Chart.setGridLineThickness(2.0f);
		d1Chart.setTitleBadge(theme.getPrimaryAccentColor(), theme.getBorderColor(), Color.WHITE);

		chartContainer.removeAll();
		chartContainer.add(d1Chart);
		chartContainer.revalidate();
		chartContainer.repaint();
	}

	/** Restores Advanced/Basic session state including the selected Monthly row. */
	public void restoreSessionState(UiMode mode, Calendar dateTime, Place place, Mode ephMode, int monthRow) {
		if (place != null) {
			this.sessionPlace = place;
		}
		if (dateTime != null) {
			this.activeDateTime = (Calendar) dateTime.clone();
			this.ephDate = (Calendar) dateTime.clone();
		}
		if (ephMode != null) {
			this.ephMode = ephMode;
		}
		this.selectedMonthRow = Math.max(0, Math.min(monthRow, 11));
		this.uiMode = UiMode.Advanced;
		ensureAdvancedCardCreated();

		bodyCardLayout.show(bodyCardPanel, UiMode.Advanced.name());
		syncAdvancedControls();
		updateEphTable();
	}

	/** Resets the active Ephemeris date/time to the current wall-clock instant in the active timezone. */
	public void resetToNow() {
		if (!ephMode.isDaily()) {
			return;
		}
		Calendar now = Calendar.getInstance(sessionPlace.astrosoftTimeZone().getTimeZone());
		activeDateTime.set(Calendar.YEAR, now.get(Calendar.YEAR));
		activeDateTime.set(Calendar.MONTH, now.get(Calendar.MONTH));
		activeDateTime.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH));
		activeDateTime.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY));
		activeDateTime.set(Calendar.MINUTE, now.get(Calendar.MINUTE));
		activeDateTime.set(Calendar.SECOND, 0);
		ephDate = (Calendar) activeDateTime.clone();
		selectedMonthRow = activeDateTime.get(Calendar.MONTH);
		syncAdvancedControls();
		updateEphTable();
	}

	public UiMode getUiMode() {
		return uiMode;
	}

	public Calendar getActiveDateTime() {
		return (Calendar) activeDateTime.clone();
	}

	public Place getSessionPlace() {
		return sessionPlace;
	}

	public Mode getEphMode() {
		return ephMode;
	}

	public int getSelectedMonthRow() {
		return selectedMonthRow;
	}

	public AstrosoftTable getEphTable() {
		return advTable;
	}

	public AstrosoftTable getAdvTable() {
		return advTable;
	}

	public JPanel getChartContainer() {
		return chartContainer;
	}

	public JPanel getChartCard() {
		return chartCard;
	}

	public ModernButton getHrFwdBtn() {
		return hrFwdBtn;
	}

	public ModernButton getMinFwdBtn() {
		return minFwdBtn;
	}

	public javax.swing.JSlider getDayScrubber() {
		return dayScrubber;
	}

	public ModernButton getNowBtn() {
		return nowBtn;
	}

	public JLabel getTimeRefLabel() {
		return timeRefLabel;
	}
}
