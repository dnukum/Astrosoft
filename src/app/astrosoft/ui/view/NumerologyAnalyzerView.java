package app.astrosoft.ui.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.NumerologyAnalysis;
import app.astrosoft.beans.NumerologyAnalysis.InputMode;
import app.astrosoft.beans.NumerologyAnalysis.LetterValue;
import app.astrosoft.beans.NumerologyAnalysis.WordBreakdown;
import app.astrosoft.beans.NumerologyReading;
import app.astrosoft.consts.Alphabet;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.NumerologyVerdict;
import app.astrosoft.consts.Planet;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.NumerologyEngine;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.modern.ModernButton;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

/**
 * Interactive <b>Numerology Analyzer</b> ({@code எண் கணித ஆய்வு}) workspace screen
 * mounted under {@code Numerology -> Numerology Analyzer} ({@link ViewManager.View#NUMEROLOGY_ANALYZER_VIEW}).
 * <p>
 * Layout &amp; HCI architecture:
 * <ul>
 *   <li><b>3-Card Vertical Workspace</b>:
 *     <ol>
 *       <li><i>Input &amp; Hero Summary Card</i>: Live English-only input box, auto-detected mode badge
 *           ({@code NAME}, {@code DOB}, {@code NUMBER}), optional {@code Active Horoscope} quick-fill buttons
 *           (automatically hidden when no horoscope is open), and a 3-column (or 2-column for DOB) hero strip.</li>
 *       <li><i>Letter &amp; Sub-Word Chaldean Breakdown Card</i>: Interactive <b>Focused Chip View</b>
 *           strip ({@code Overall Total} chip plus numbered sub-word chips) and a visual letter-to-number cell
 *           strip with inter-word spacing.</li>
 *       <li><i>Signification Card</i>: Displays the bilingual (English/Tamil) <i>Athirsta Vignanam</i>
 *           compound reading, 108-cycle wrapped reading (when {@code > 108}), and ruling planet general nature
 *           for the currently selected chip.</li>
 *     </ol>
 *   </li>
 *   <li><b>Theme &amp; Localization Integration</b>: Dynamically binds to the active
 *       {@link UIConsts.ChartTheme} and {@link Language}, preserving user input and focused chip selection
 *       across live preference changes via {@link #restoreSessionState(String, int)}.</li>
 * </ul>
 */
public class NumerologyAnalyzerView extends AstrosoftView {

	private static final Dimension VIEW_SIZE = new Dimension(990, 600);
	private static final String DEFAULT_SAMPLE_INPUT = "W.V. PANNATH";

	private static final Color BADGE_AUSP_BG = new Color(0xEAF2EB);
	private static final Color BADGE_AUSP_FG = new Color(0x005A00);
	private static final Color BADGE_AUSP_BORDER = new Color(0x4B944B);

	private static final Color BADGE_MIXED_BG = new Color(0xFEF3C7);
	private static final Color BADGE_MIXED_FG = new Color(0x92400E);
	private static final Color BADGE_MIXED_BORDER = new Color(0xD97706);

	private static final Color BADGE_INAUSP_BG = new Color(0xFFF0F0);
	private static final Color BADGE_INAUSP_FG = new Color(0xB91C1C);
	private static final Color BADGE_INAUSP_BORDER = new Color(0xDC2626);

	private final UIConsts.ChartTheme theme;
	private JTextField inputField;
	private JLabel filterNoticeLabel;
	private JLabel dirtyNoticeLabel;
	private ModernButton analyzeBtn;
	private JLabel modeValueLabel;
	private JPanel activeChartPanel;
	private ModernButton useChartNameBtn;
	private ModernButton useChartDobBtn;

	private JPanel heroStripPanel;
	private JPanel breakdownCard;
	private JPanel significationCard;
	private JLabel initialsRuleLabel;
	private JPanel wordChipsPanel;
	private JPanel letterBoxesPanel;
	private JLabel focusedTargetLabel;
	private JPanel readingsContainer;

	private int selectedWordIndex = -1;
	private NumerologyAnalysis currentAnalysis;
	private String lastSubmittedInput = "";
	private boolean inputDirty = false;
	private boolean suppressDocumentEvents = false;

	public NumerologyAnalyzerView() {
		this(new Point(10, 10));
	}

	public NumerologyAnalyzerView(Point loc) {
		super(VIEW_SIZE, loc);
		setName("NumerologyAnalyzerView");
		this.theme = UIConsts.getChartTheme();

		setLayout(new BorderLayout());
		setBackground(UIConsts.CANVAS_BACKGROUND);

		JPanel workspaceBody = UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 16, 16, 16, 16);
		workspaceBody.setOpaque(false);

		workspaceBody.add(createInputAndHeroCard());
		workspaceBody.add(Box.createVerticalStrut(UIUtil.scalePx(14)));
		workspaceBody.add(createBreakdownCard());
		workspaceBody.add(Box.createVerticalStrut(UIUtil.scalePx(14)));
		workspaceBody.add(createSignificationCard());
		workspaceBody.add(Box.createVerticalGlue());

		JScrollPane scroll = new JScrollPane(
				workspaceBody,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getViewport().setBackground(UIConsts.CANVAS_BACKGROUND);
		scroll.setOpaque(false);
		add(scroll, BorderLayout.CENTER);

		refreshActiveChartButtons();
		Horoscope h = resolveActiveHoroscope();
		String initialInput = (h != null && h.getPersonName() != null && !h.getPersonName().isBlank())
				? sanitizeToAllowedAscii(h.getPersonName())
				: DEFAULT_SAMPLE_INPUT;
		if (initialInput.isBlank()) {
			initialInput = DEFAULT_SAMPLE_INPUT;
		}
		setInputText(initialInput);
	}

	private JPanel createSectionCard() {
		int arc = UIUtil.scalePx(12);
		JPanel card = UIUtil.createRoundedPanel(theme.getBackground(), theme.getBorderColor(), arc);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(14), UIUtil.scalePx(16), UIUtil.scalePx(14), UIUtil.scalePx(16)));
		return card;
	}

	private JPanel createSectionHeaderRow(DisplayStrings titleKey, Component rightAccessory, Language lang) {
		JPanel header = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
		header.setOpaque(false);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, theme.getBorderColor()),
				BorderFactory.createEmptyBorder(0, 0, UIUtil.scalePx(6), 0)));

		String titleText = titleKey.toString(lang);
		if (lang == Language.ENGLISH) {
			titleText = titleText.toUpperCase(Locale.US);
		}
		JLabel titleLbl = new JLabel(titleText);
		titleLbl.setFont(UIUtil.getFont(Font.BOLD, 12));
		titleLbl.setForeground(theme.getPrimaryAccentColor());
		header.add(titleLbl, BorderLayout.WEST);

		if (rightAccessory != null) {
			header.add(rightAccessory, BorderLayout.EAST);
		}
		return header;
	}

	private JPanel createInputAndHeroCard() {
		JPanel card = createSectionCard();
		Language lang = AstroSoft.getPreferences().getLanguage();

		activeChartPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIUtil.scalePx(6), 0));
		activeChartPanel.setOpaque(false);
		JLabel activeChartLbl = new JLabel(lang == Language.TAMIL ? "ஜாதகம்:" : "Active Horoscope:");
		activeChartLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
		activeChartLbl.setForeground(theme.getLabelColor());
		activeChartPanel.add(activeChartLbl);

		useChartNameBtn = new ModernButton(
				lang == Language.TAMIL ? "ஜாதகப் பெயர்" : "Use Chart Name",
				ModernButton.Style.SECONDARY,
				theme.getPrimaryAccentColor());
		useChartNameBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
		UIUtil.applySecondaryButtonTheme(useChartNameBtn, theme, true);
		useChartNameBtn.addActionListener(e -> loadActiveChartName());
		activeChartPanel.add(useChartNameBtn);

		useChartDobBtn = new ModernButton(
				lang == Language.TAMIL ? "பிறந்த தேதி" : "Use Chart DOB",
				ModernButton.Style.SECONDARY,
				theme.getPrimaryAccentColor());
		useChartDobBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
		UIUtil.applySecondaryButtonTheme(useChartDobBtn, theme, true);
		useChartDobBtn.addActionListener(e -> loadActiveChartDob());
		activeChartPanel.add(useChartDobBtn);

		card.add(createSectionHeaderRow(DisplayStrings.NUMEROLOGY_ANALYZER_STR, activeChartPanel, lang));
		card.add(Box.createVerticalStrut(UIUtil.scalePx(10)));

		// Row 1.2: Prompt & Filter Notice
		JPanel promptRow = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
		promptRow.setOpaque(false);
		promptRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		String promptStr = (lang == Language.TAMIL)
				? "பெயர் (ஆங்கில எழுத்துக்கள் A–Z) / பிறந்த தேதி (DD-MM-YYYY) / எண்:"
				: "Name / Date Of Birth / Number (English A–Z & Digits):";
		JLabel promptLbl = new JLabel(promptStr);
		promptLbl.setFont(UIUtil.getFont(Font.BOLD, 12));
		promptLbl.setForeground(theme.getLabelColor());
		promptRow.add(promptLbl, BorderLayout.WEST);

		String noticeStr = (lang == Language.TAMIL)
				? "ஆங்கில எழுத்துக்கள் (A–Z) மற்றும் எண்கள் (0–9) மட்டுமே ஏற்கப்படும்."
				: "Only English letters (A–Z), digits (0–9), and spaces/.-/ are accepted in v1.";
		filterNoticeLabel = new JLabel(noticeStr);
		filterNoticeLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
		filterNoticeLabel.setForeground(theme.getNatalHighlightColor());
		filterNoticeLabel.setVisible(false);
		promptRow.add(filterNoticeLabel, BorderLayout.EAST);

		card.add(promptRow);
		card.add(Box.createVerticalStrut(UIUtil.scalePx(6)));

		// Row 1.3: Input Field + Detected Mode Pill
		JPanel inputRow = new JPanel(new BorderLayout(UIUtil.scalePx(10), 0)) {
			@Override
			public Dimension getMaximumSize() {
				Dimension pref = getPreferredSize();
				return new Dimension(Integer.MAX_VALUE, pref.height);
			}
		};
		inputRow.setOpaque(false);
		inputRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel inputBoxWrap = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(8));
		inputBoxWrap.setLayout(new BorderLayout(UIUtil.scalePx(4), 0));
		inputBoxWrap.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(6), UIUtil.scalePx(12), UIUtil.scalePx(6), UIUtil.scalePx(8)));

		inputField = new JTextField();
		inputField.setName("numeroInputField");
		inputField.setBorder(BorderFactory.createEmptyBorder());
		inputField.setOpaque(false);
		inputField.setFont(new Font(Font.MONOSPACED, Font.BOLD, UIUtil.scaleFontSize(16)));
		inputField.setForeground(theme.getPlanetForeground());
		if (inputField.getDocument() instanceof AbstractDocument adoc) {
			adoc.setDocumentFilter(new EnglishAsciiDocumentFilter());
		}
		inputField.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				onInputChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				onInputChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				onInputChanged();
			}
		});

		inputField.addActionListener(e -> submitAnalyze());

		JButton clearBtn = new JButton("✕");
		clearBtn.setName("clearInputButton");
		clearBtn.setFont(UIUtil.getFont(Font.BOLD, 12));
		clearBtn.setForeground(theme.getLabelColor());
		clearBtn.setBorder(BorderFactory.createEmptyBorder(0, UIUtil.scalePx(6), 0, UIUtil.scalePx(4)));
		clearBtn.setContentAreaFilled(false);
		clearBtn.setFocusPainted(false);
		clearBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		clearBtn.addActionListener(e -> setInputText(""));

		inputBoxWrap.add(inputField, BorderLayout.CENTER);
		inputBoxWrap.add(clearBtn, BorderLayout.EAST);

		JPanel modePill = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(8));
		modePill.setLayout(new FlowLayout(FlowLayout.LEFT, UIUtil.scalePx(8), UIUtil.scalePx(4)));
		modePill.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(2), UIUtil.scalePx(8), UIUtil.scalePx(2), UIUtil.scalePx(8)));

		JPanel dot = new JPanel() {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(theme.getPrimaryAccentColor());
				g2.fillOval(0, 0, getWidth(), getHeight());
				g2.dispose();
			}
		};
		dot.setOpaque(false);
		int dotSz = UIUtil.scalePx(9);
		dot.setPreferredSize(new Dimension(dotSz, dotSz));
		modePill.add(dot);

		JPanel modeTextStack = new JPanel();
		modeTextStack.setOpaque(false);
		modeTextStack.setLayout(new BoxLayout(modeTextStack, BoxLayout.Y_AXIS));
		JLabel modeCaption = new JLabel(lang == Language.TAMIL ? "வகை" : "DETECTED MODE");
		modeCaption.setFont(UIUtil.getFont(Font.BOLD, 10));
		modeCaption.setForeground(theme.getLabelColor());
		modeValueLabel = new JLabel("NAME MODE");
		modeValueLabel.setFont(UIUtil.getFont(Font.BOLD, 12));
		modeValueLabel.setForeground(theme.getPlanetForeground());
		modeTextStack.add(modeCaption);
		modeTextStack.add(modeValueLabel);
		modePill.add(modeTextStack);

		analyzeBtn = new ModernButton(
				lang == Language.TAMIL ? "ஆய்வு செய்" : "Analyze",
				ModernButton.Style.PRIMARY,
				theme.getPrimaryAccentColor());
		analyzeBtn.setName("analyzeButton");
		analyzeBtn.setFont(UIUtil.getFont(Font.BOLD, 12));
		analyzeBtn.addActionListener(e -> submitAnalyze());

		JPanel inputControlsRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, UIUtil.scalePx(8), 0));
		inputControlsRight.setOpaque(false);
		inputControlsRight.add(analyzeBtn);
		inputControlsRight.add(modePill);

		inputRow.add(inputBoxWrap, BorderLayout.CENTER);
		inputRow.add(inputControlsRight, BorderLayout.EAST);

		card.add(inputRow);

		dirtyNoticeLabel = new JLabel(lang == Language.TAMIL
				? "உள்ளீடு மாற்றப்பட்டுள்ளது — புதுப்பிக்க 'ஆய்வு செய்' பொத்தானை அழுத்தவும்."
				: "Input changed — press Analyze (or Enter) to update.");
		dirtyNoticeLabel.setName("dirtyNoticeLabel");
		dirtyNoticeLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
		dirtyNoticeLabel.setForeground(BADGE_MIXED_FG);
		dirtyNoticeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		dirtyNoticeLabel.setBorder(BorderFactory.createEmptyBorder(UIUtil.scalePx(6), UIUtil.scalePx(2), 0, 0));
		dirtyNoticeLabel.setVisible(false);
		card.add(dirtyNoticeLabel);

		card.add(Box.createVerticalStrut(UIUtil.scalePx(12)));

		// Row 1.4: Hero Summary Grid
		heroStripPanel = new JPanel(new GridLayout(1, 3, UIUtil.scalePx(12), 0)) {
			@Override
			public Dimension getMaximumSize() {
				Dimension pref = getPreferredSize();
				return new Dimension(Integer.MAX_VALUE, pref.height);
			}
		};
		heroStripPanel.setOpaque(false);
		heroStripPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(heroStripPanel);

		return card;
	}

	private JPanel createBreakdownCard() {
		breakdownCard = createSectionCard();
		breakdownCard.setName("breakdownCard");
		Language lang = AstroSoft.getPreferences().getLanguage();

		initialsRuleLabel = new JLabel();
		initialsRuleLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
		initialsRuleLabel.setForeground(theme.getNatalHighlightColor());

		breakdownCard.add(createSectionHeaderRow(DisplayStrings.WORD_BREAKDOWN_STR, initialsRuleLabel, lang));
		breakdownCard.add(Box.createVerticalStrut(UIUtil.scalePx(10)));

		wordChipsPanel = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.LEFT, UIUtil.scalePx(8), UIUtil.scalePx(8))) {
			@Override
			public Dimension getMaximumSize() {
				Dimension pref = getPreferredSize();
				return new Dimension(Integer.MAX_VALUE, pref.height);
			}
		};
		wordChipsPanel.setOpaque(false);
		wordChipsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		breakdownCard.add(wordChipsPanel);
		breakdownCard.add(Box.createVerticalStrut(UIUtil.scalePx(8)));

		letterBoxesPanel = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(8));
		letterBoxesPanel.setLayout(UIUtil.createWrapFlowLayout(FlowLayout.LEFT, UIUtil.scalePx(6), UIUtil.scalePx(6)));
		letterBoxesPanel.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(8), UIUtil.scalePx(10), UIUtil.scalePx(8), UIUtil.scalePx(10)));
		letterBoxesPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		breakdownCard.add(letterBoxesPanel);

		return breakdownCard;
	}

	private JPanel createSignificationCard() {
		significationCard = createSectionCard();
		significationCard.setName("significationCard");
		Language lang = AstroSoft.getPreferences().getLanguage();

		focusedTargetLabel = new JLabel();
		focusedTargetLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
		focusedTargetLabel.setForeground(theme.getPlanetForeground());

		significationCard.add(createSectionHeaderRow(DisplayStrings.SIGNIFICATION_STR, focusedTargetLabel, lang));
		significationCard.add(Box.createVerticalStrut(UIUtil.scalePx(10)));

		readingsContainer = new JPanel();
		readingsContainer.setOpaque(false);
		readingsContainer.setLayout(new BoxLayout(readingsContainer, BoxLayout.Y_AXIS));
		readingsContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
		significationCard.add(readingsContainer);

		return significationCard;
	}

	private void onInputChanged() {
		if (suppressDocumentEvents) {
			return;
		}
		String trimmed = inputField != null ? inputField.getText().trim() : "";
		if (analyzeBtn != null) {
			analyzeBtn.setEnabled(!trimmed.isEmpty());
		}
		inputDirty = currentAnalysis != null
				&& currentAnalysis.mode() != InputMode.EMPTY
				&& !trimmed.equals(lastSubmittedInput);
		if (dirtyNoticeLabel != null) {
			dirtyNoticeLabel.setVisible(inputDirty && !trimmed.isEmpty());
		}
	}

	public void submitAnalyze() {
		selectedWordIndex = -1;
		lastSubmittedInput = inputField != null ? inputField.getText().trim() : "";
		inputDirty = false;
		if (dirtyNoticeLabel != null) {
			dirtyNoticeLabel.setVisible(false);
		}
		if (analyzeBtn != null) {
			analyzeBtn.setEnabled(!lastSubmittedInput.isEmpty());
		}
		evaluateAndRender();
	}

	private void evaluateAndRender() {
		refreshActiveChartButtons();
		String raw = inputField != null ? inputField.getText() : "";
		currentAnalysis = NumerologyEngine.analyze(raw);
		Language lang = AstroSoft.getPreferences().getLanguage();

		updateModePill(currentAnalysis.mode(), lang);
		renderHeroStrip(currentAnalysis, lang);
		renderBreakdownSection(currentAnalysis, lang);
		renderSignificationSection(currentAnalysis, lang);

		revalidate();
		repaint();
	}

	private void updateModePill(InputMode mode, Language lang) {
		if (modeValueLabel == null) {
			return;
		}
		String label = switch (mode) {
			case EMPTY -> lang == Language.TAMIL ? "காலி (EMPTY)" : "EMPTY";
			case DOB -> lang == Language.TAMIL ? "பிறந்த தேதி (DOB)" : "DOB MODE";
			case NUMBER -> lang == Language.TAMIL ? "எண் (NUMBER)" : "NUMBER MODE";
			case NAME -> lang == Language.TAMIL ? "பெயர் (NAME)" : "NAME MODE";
			case INVALID_DATE -> lang == Language.TAMIL ? "தவறான தேதி" : "INVALID DATE";
		};
		modeValueLabel.setText(label);
		modeValueLabel.setForeground(mode == InputMode.INVALID_DATE ? BADGE_INAUSP_FG : theme.getPlanetForeground());
	}

	private void renderHeroStrip(NumerologyAnalysis analysis, Language lang) {
		heroStripPanel.removeAll();

		if (analysis.mode() == InputMode.INVALID_DATE) {
			heroStripPanel.setLayout(new GridLayout(1, 1));
			JPanel errorCard = UIUtil.createRoundedPanel(BADGE_INAUSP_BG, BADGE_INAUSP_BORDER, UIUtil.scalePx(10));
			errorCard.setBorder(BorderFactory.createEmptyBorder(
					UIUtil.scalePx(14), UIUtil.scalePx(14), UIUtil.scalePx(14), UIUtil.scalePx(14)));
			String errText = lang == Language.TAMIL
					? "தவறான தேதி (" + analysis.rawInput() + ")"
					: "Invalid calendar date (" + analysis.rawInput() + ")";
			JLabel msg = new JLabel(errText, SwingConstants.CENTER);
			msg.setName("invalidInputMessage");
			msg.setFont(UIUtil.getFont(Font.BOLD, 12));
			msg.setForeground(BADGE_INAUSP_FG);
			errorCard.add(msg);
			heroStripPanel.add(errorCard);
			return;
		}

		if (analysis.mode() == InputMode.EMPTY) {
			heroStripPanel.setLayout(new GridLayout(1, 1));
			JPanel emptyCard = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(10));
			emptyCard.setBorder(BorderFactory.createEmptyBorder(
					UIUtil.scalePx(14), UIUtil.scalePx(14), UIUtil.scalePx(14), UIUtil.scalePx(14)));
			JLabel msg = new JLabel(
					lang == Language.TAMIL
							? "பெயர், பிறந்த தேதி (DD-MM-YYYY) அல்லது எண்ணை உள்ளிடவும்."
							: "Enter an English Name (e.g. W.V. PANNATH), DOB (17-10-1931), or Number to compute Chaldean numerology.",
					SwingConstants.CENTER);
			msg.setFont(UIUtil.getFont(Font.PLAIN, 12));
			msg.setForeground(theme.getLabelColor());
			emptyCard.add(msg);
			heroStripPanel.add(emptyCard);
			return;
		}

		if (analysis.mode() == InputMode.DOB) {
			heroStripPanel.setLayout(new GridLayout(1, 2, UIUtil.scalePx(12), 0));
			NumerologyVerdict bdVerdict = analysis.birthDayCompoundReading() != null
					? analysis.birthDayCompoundReading().verdict()
					: NumerologyVerdict.AUSPICIOUS;
			String bdSub = (lang == Language.TAMIL ? "மூல எண்: " : "Root ")
					+ analysis.birthDayRoot() + " • " + formatPlanetName(analysis.birthDayRuler(), lang);
			heroStripPanel.add(createHeroSubcard(
					DisplayStrings.BIRTH_DAY_NUMBER_STR.toString(lang),
					String.valueOf(analysis.birthDayNumber()),
					bdSub,
					bdVerdict,
					null,
					lang));

			NumerologyVerdict destVerdict = analysis.primaryCompoundReading() != null
					? analysis.primaryCompoundReading().verdict()
					: NumerologyVerdict.AUSPICIOUS;
			String destSub = (lang == Language.TAMIL ? "மூல எண்: " : "Root ")
					+ analysis.rootNumber() + " • " + formatPlanetName(analysis.planetaryRuler(), lang);
			heroStripPanel.add(createHeroSubcard(
					DisplayStrings.DESTINY_NUMBER_STR.toString(lang),
					String.valueOf(analysis.compoundSum()),
					destSub,
					destVerdict,
					null,
					lang));
			return;
		}

		// NAME or NUMBER mode: 3 equal-width hero cards
		heroStripPanel.setLayout(new GridLayout(1, 3, UIUtil.scalePx(12), 0));
		NumerologyVerdict verdict = resolveEffectiveVerdict(
				analysis.primaryCompoundReading(), analysis.wrappedCompoundReading());

		String compSub;
		if (analysis.compoundSum() <= 2) {
			compSub = lang == Language.TAMIL
					? "தனி எண் (ஆதிக்க கிரகப் பலன்)"
					: "Single Digit (Evaluated by Planetary Ruler)";
		} else if (analysis.wordBreakdowns().size() > 1) {
			StringBuilder sumExpr = new StringBuilder();
			for (int i = 0; i < analysis.wordBreakdowns().size(); i++) {
				if (i > 0) {
					sumExpr.append(" + ");
				}
				sumExpr.append(analysis.wordBreakdowns().get(i).compoundSum());
			}
			sumExpr.append(" = ").append(analysis.compoundSum());
			compSub = sumExpr.toString();
		} else {
			compSub = lang == Language.TAMIL ? "அதிர்ஷ்ட விஞ்ஞானம் (3–108)" : "Athirsta Vignanam (3–108)";
		}

		String wrappedBadgeText = null;
		if (analysis.wrappedCompoundNumber() != null) {
			wrappedBadgeText = DisplayStrings.WRAPPED_CYCLE_REF_STR.toString(lang)
					+ ": #" + analysis.wrappedCompoundNumber();
		}

		heroStripPanel.add(createHeroSubcard(
				DisplayStrings.COMPOUND_NUMBER_STR.toString(lang),
				String.valueOf(analysis.compoundSum()),
				compSub,
				verdict,
				wrappedBadgeText,
				lang));

		String rootSub = lang == Language.TAMIL
				? "கூட்டு எண்ணின் ஒற்றை எண்"
				: "Digital Root (" + analysis.compoundSum() + " → " + analysis.rootNumber() + ")";
		heroStripPanel.add(createHeroSubcard(
				DisplayStrings.ROOT_NUMBER_STR.toString(lang),
				String.valueOf(analysis.rootNumber()),
				rootSub,
				null,
				null,
				lang));

		String rulerMain = formatPlanetName(analysis.planetaryRuler(), lang);
		String rulerSub = (lang == Language.TAMIL ? "எண் " : "Chaldean Ruler of Number ") + analysis.rootNumber();
		heroStripPanel.add(createHeroSubcard(
				DisplayStrings.PLANETARY_RULER_STR.toString(lang),
				rulerMain,
				rulerSub,
				null,
				null,
				lang));
	}

	private JPanel createHeroSubcard(
			String caption,
			String mainValue,
			String subCaption,
			NumerologyVerdict verdict,
			String extraPillText,
			Language lang) {
		JPanel sub = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(10));
		sub.setLayout(new BoxLayout(sub, BoxLayout.Y_AXIS));
		sub.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(10), UIUtil.scalePx(14), UIUtil.scalePx(10), UIUtil.scalePx(14)));

		JPanel topRow = new JPanel(new BorderLayout(UIUtil.scalePx(6), 0));
		topRow.setOpaque(false);
		topRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		String capText = (lang == Language.ENGLISH) ? caption.toUpperCase(Locale.US) : caption;
		JLabel capLbl = new JLabel(capText);
		capLbl.setFont(UIUtil.getFont(Font.BOLD, 11));
		capLbl.setForeground(theme.getLabelColor());
		topRow.add(capLbl, BorderLayout.WEST);

		if (verdict != null) {
			topRow.add(createVerdictBadge(verdict, lang), BorderLayout.EAST);
		}
		sub.add(topRow);
		sub.add(Box.createVerticalStrut(UIUtil.scalePx(4)));

		JLabel valLbl = new JLabel(mainValue);
		boolean isNumeric = mainValue.chars().allMatch(c -> (c >= '0' && c <= '9'));
		if (isNumeric) {
			valLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, UIUtil.scaleFontSize(26)));
		} else {
			valLbl.setFont(UIUtil.getFont(Font.BOLD, 19));
		}
		valLbl.setForeground(theme.getPlanetForeground());
		valLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
		sub.add(valLbl);
		sub.add(Box.createVerticalStrut(UIUtil.scalePx(4)));

		JLabel subLbl = new JLabel(subCaption);
		subLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
		subLbl.setForeground(theme.getLabelColor());
		subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
		sub.add(subLbl);

		if (extraPillText != null && !extraPillText.isBlank()) {
			sub.add(Box.createVerticalStrut(UIUtil.scalePx(4)));
			JLabel wrapPill = createRoundedPillLabel(
					extraPillText,
					UIUtil.getFont(Font.BOLD, 10),
					theme.getBackground(),
					theme.getNatalHighlightColor(),
					theme.getBorderColor());
			wrapPill.setAlignmentX(Component.LEFT_ALIGNMENT);
			sub.add(wrapPill);
		}

		return sub;
	}

	private void renderBreakdownSection(NumerologyAnalysis analysis, Language lang) {
		if (analysis.mode() != InputMode.NAME || analysis.wordBreakdowns().isEmpty()) {
			breakdownCard.setVisible(false);
			return;
		}
		breakdownCard.setVisible(true);

		boolean hasCoalescedInitials = analysis.wordBreakdowns().stream()
				.anyMatch(w -> w.token().contains(".") && w.letters().size() >= 2);
		if (hasCoalescedInitials) {
			initialsRuleLabel.setText(lang == Language.TAMIL
					? "குறிப்பு: அடுத்தடுத்த முதலெழுத்துக்கள் ஒன்றாகக் கூட்டப்பட்டுள்ளன (பக். 56)"
					: "Rule (p. 56): Consecutive initials coalesced into one sub-total");
		} else {
			initialsRuleLabel.setText("");
		}

		wordChipsPanel.removeAll();
		List<WordBreakdown> words = analysis.wordBreakdowns();
		if (selectedWordIndex >= words.size()) {
			selectedWordIndex = -1;
		}

		// Chip 0: Overall Total (-1)
		NumerologyVerdict overallVerdict = resolveEffectiveVerdict(
				analysis.primaryCompoundReading(), analysis.wrappedCompoundReading());
		String overallTitle = "★ " + (lang == Language.TAMIL ? "மொத்த எண்: " : "Overall Total: ") + analysis.compoundSum();
		String overallSub = (lang == Language.TAMIL ? "மூல எண் " : "Root ")
				+ analysis.rootNumber() + " • " + formatPlanetName(analysis.planetaryRuler(), lang);
		JPanel overallChip = createSelectableChip(
				"chip_overall",
				overallTitle,
				overallSub,
				overallVerdict,
				selectedWordIndex == -1,
				lang,
				() -> setSelectedWordIndex(-1));
		wordChipsPanel.add(overallChip);

		// Sub-word chips (0..N-1)
		for (int i = 0; i < words.size(); i++) {
			final int wordIdx = i;
			WordBreakdown wb = words.get(i);
			NumerologyVerdict wbVerdict = resolveEffectiveVerdict(
					wb.compoundReading(), wb.wrappedCompoundReading());
			String chipTitle = (i + 1) + ". " + wb.token() + " = " + wb.compoundSum();
			String chipSub = (lang == Language.TAMIL ? "மூல எண் " : "Root ")
					+ wb.rootNumber() + " • " + formatPlanetName(wb.ruler(), lang);
			JPanel chip = createSelectableChip(
					"chip_word_" + i,
					chipTitle,
					chipSub,
					wbVerdict,
					selectedWordIndex == i,
					lang,
					() -> setSelectedWordIndex(wordIdx));
			wordChipsPanel.add(chip);
		}

		// Letter cells strip for active selection
		letterBoxesPanel.removeAll();
		List<WordBreakdown> wordsToShow = (selectedWordIndex == -1)
				? words
				: List.of(words.get(selectedWordIndex));

		for (int wIdx = 0; wIdx < wordsToShow.size(); wIdx++) {
			WordBreakdown wb = wordsToShow.get(wIdx);
			JPanel groupPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UIUtil.scalePx(4), UIUtil.scalePx(2)));
			groupPanel.setOpaque(false);
			if (wIdx < wordsToShow.size() - 1) {
				groupPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, UIUtil.scalePx(18)));
			}
			for (LetterValue lv : wb.letters()) {
				groupPanel.add(createLetterCell(lv.character(), lv.value()));
			}
			JLabel sumPill = createRoundedPillLabel(
					"= " + wb.compoundSum(),
					new Font(Font.MONOSPACED, Font.BOLD, UIUtil.scaleFontSize(12)),
					theme.getBackground(),
					theme.getPrimaryAccentColor(),
					theme.getBorderColor());
			groupPanel.add(sumPill);
			letterBoxesPanel.add(groupPanel);
		}
	}

	private JPanel createSelectableChip(
			String name,
			String title,
			String subtitle,
			NumerologyVerdict verdict,
			boolean active,
			Language lang,
			Runnable onClick) {
		final Color borderClr = active ? theme.getPrimaryAccentColor() : theme.getBorderColor();
		final float strokeW = active ? 2.0f : 1.25f;
		final int arc = UIUtil.scalePx(10);

		JPanel chip = new JPanel() {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth();
				int h = getHeight();
				g2.setColor(Color.WHITE);
				g2.fillRoundRect(1, 1, w - 3, h - 3, arc, arc);
				g2.setColor(borderClr);
				g2.setStroke(new BasicStroke(strokeW));
				g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
				g2.dispose();
			}
		};
		chip.setName(name);
		chip.setOpaque(false);
		chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		chip.setLayout(new BoxLayout(chip, BoxLayout.Y_AXIS));
		chip.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(7), UIUtil.scalePx(11), UIUtil.scalePx(7), UIUtil.scalePx(11)));

		JPanel topRow = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
		topRow.setOpaque(false);
		topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel titleLbl = new JLabel(title);
		titleLbl.setFont(UIUtil.getFont(Font.BOLD, 12));
		titleLbl.setForeground(active ? theme.getPrimaryAccentColor() : theme.getPlanetForeground());
		topRow.add(titleLbl, BorderLayout.WEST);

		if (verdict != null) {
			topRow.add(createVerdictBadge(verdict, lang), BorderLayout.EAST);
		}
		chip.add(topRow);
		chip.add(Box.createVerticalStrut(UIUtil.scalePx(2)));

		JLabel subLbl = new JLabel(subtitle);
		subLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
		subLbl.setForeground(theme.getLabelColor());
		subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
		chip.add(subLbl);

		MouseAdapter clickAdapter = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				onClick.run();
			}
		};
		attachMouseClickRecursively(chip, clickAdapter);
		return chip;
	}

	private static void attachMouseClickRecursively(Component comp, MouseAdapter adapter) {
		comp.addMouseListener(adapter);
		if (comp instanceof java.awt.Container container) {
			for (Component child : container.getComponents()) {
				attachMouseClickRecursively(child, adapter);
			}
		}
	}

	private JPanel createLetterCell(char ch, int val) {
		int w = UIUtil.scalePx(32);
		int h = UIUtil.scalePx(42);
		int arc = UIUtil.scalePx(6);
		JPanel cell = UIUtil.createRoundedPanel(theme.getBackground(), theme.getBorderColor(), arc);
		cell.setLayout(new GridLayout(2, 1));
		cell.setPreferredSize(new Dimension(w, h));
		cell.setMinimumSize(new Dimension(w, h));

		JLabel chLbl = new JLabel(String.valueOf(ch), SwingConstants.CENTER);
		chLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, UIUtil.scaleFontSize(12)));
		chLbl.setForeground(theme.getPlanetForeground());

		JLabel valLbl = new JLabel(String.valueOf(val), SwingConstants.CENTER);
		valLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, UIUtil.scaleFontSize(12)));
		valLbl.setForeground(theme.getNatalHighlightColor());

		cell.add(chLbl);
		cell.add(valLbl);
		return cell;
	}

	private void renderSignificationSection(NumerologyAnalysis analysis, Language lang) {
		readingsContainer.removeAll();

		if (analysis.mode() == InputMode.EMPTY || analysis.mode() == InputMode.INVALID_DATE) {
			focusedTargetLabel.setText("");
			if (significationCard != null) {
				significationCard.setVisible(false);
			}
			return;
		}
		if (significationCard != null) {
			significationCard.setVisible(true);
		}

		if (analysis.mode() == InputMode.DOB) {
			focusedTargetLabel.setText(lang == Language.TAMIL
					? "பிறந்த தேதி மற்றும் விதி எண் பலன்கள்"
					: "Showing: Birth Day & Destiny Number Significations");

			if (analysis.birthDayCompoundReading() != null) {
				String bdHeader = DisplayStrings.BIRTH_DAY_NUMBER_STR.toString(lang)
						+ ": #" + analysis.birthDayNumber()
						+ " (" + (lang == Language.TAMIL ? "மூல எண் " : "Root ")
						+ analysis.birthDayRoot() + " — " + formatPlanetName(analysis.birthDayRuler(), lang) + ")";
				readingsContainer.add(createReadingSubcard(
						bdHeader,
						analysis.birthDayCompoundReading().getSummary(lang),
						analysis.birthDayCompoundReading().verdict(),
						lang));
				readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
			} else if (analysis.birthDayRulerReading() != null) {
				String bdHeader = DisplayStrings.BIRTH_DAY_NUMBER_STR.toString(lang)
						+ ": #" + analysis.birthDayNumber()
						+ " — " + formatPlanetName(analysis.birthDayRuler(), lang);
				readingsContainer.add(createReadingSubcard(
						bdHeader,
						analysis.birthDayRulerReading().getSummary(lang),
						NumerologyVerdict.AUSPICIOUS,
						lang));
				readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
			}

			if (analysis.primaryCompoundReading() != null) {
				String destHeader = DisplayStrings.DESTINY_NUMBER_STR.toString(lang)
						+ ": #" + analysis.compoundSum()
						+ " (" + (lang == Language.TAMIL ? "மூல எண் " : "Root ")
						+ analysis.rootNumber() + " — " + formatPlanetName(analysis.planetaryRuler(), lang) + ")";
				readingsContainer.add(createReadingSubcard(
						destHeader,
						analysis.primaryCompoundReading().getSummary(lang),
						analysis.primaryCompoundReading().verdict(),
						lang));
				readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
			}

			if (analysis.rulerReading() != null) {
				String rulerHeader = (lang == Language.TAMIL ? "ஆதிக்க கிரகப் பொதுக் குணம்: எண் " : "Ruling Planet General Nature: Number ")
						+ analysis.rootNumber() + " — " + formatPlanetName(analysis.planetaryRuler(), lang);
				readingsContainer.add(createReadingSubcard(
						rulerHeader,
						analysis.rulerReading().getSummary(lang),
						null,
						lang));
			}
			return;
		}

		// NAME or NUMBER mode: resolve whether Overall Total (-1) or a Sub-Word (0..N-1) is focused
		boolean isSubWord = (analysis.mode() == InputMode.NAME
				&& selectedWordIndex >= 0
				&& selectedWordIndex < analysis.wordBreakdowns().size());

		int targetCompound;
		int targetRoot;
		Planet targetRuler;
		NumerologyReading targetCompoundReading;
		Integer targetWrappedNum;
		NumerologyReading targetWrappedReading;
		NumerologyReading targetRulerReading;
		String scopeTitle;

		if (isSubWord) {
			WordBreakdown wb = analysis.wordBreakdowns().get(selectedWordIndex);
			targetCompound = wb.compoundSum();
			targetRoot = wb.rootNumber();
			targetRuler = wb.ruler();
			targetCompoundReading = wb.compoundReading();
			targetWrappedNum = wb.wrappedCompoundNumber();
			targetWrappedReading = wb.wrappedCompoundReading();
			targetRulerReading = wb.rulerReading();
			scopeTitle = (lang == Language.TAMIL ? "பகுதி " : "Sub-Word ")
					+ (selectedWordIndex + 1) + ": \"" + wb.token() + "\" (#" + targetCompound + ")";
		} else {
			targetCompound = analysis.compoundSum();
			targetRoot = analysis.rootNumber();
			targetRuler = analysis.planetaryRuler();
			targetCompoundReading = analysis.primaryCompoundReading();
			targetWrappedNum = analysis.wrappedCompoundNumber();
			targetWrappedReading = analysis.wrappedCompoundReading();
			targetRulerReading = analysis.rulerReading();
			scopeTitle = "★ " + (lang == Language.TAMIL ? "மொத்தப் பெயர் எண்" : "Overall Total")
					+ " (#" + targetCompound + ")";
		}

		focusedTargetLabel.setText((lang == Language.TAMIL ? "காண்பது: " : "Showing: ") + scopeTitle);

		// Subcard A: Primary Compound Reading (if 3..108) or Out-of-Range Notice (1..2)
		if (targetCompoundReading != null) {
			String compHdr = scopeTitle + " — "
					+ (lang == Language.TAMIL ? "மூல எண் " : "Root ")
					+ targetRoot + " — " + formatPlanetName(targetRuler, lang);
			readingsContainer.add(createReadingSubcard(
					compHdr,
					targetCompoundReading.getSummary(lang),
					targetCompoundReading.verdict(),
					lang));
			readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
		} else if (targetCompound <= 2) {
			String noteHdr = scopeTitle + " — "
					+ (lang == Language.TAMIL ? "தனி எண் (ஆதிக்க கிரகப் பலன்)" : "Single-Digit Total (Root & Planetary Ruler)");
			String noteBody = (lang == Language.TAMIL)
					? "அதிர்ஷ்ட விஞ்ஞானத்தில் 1 மற்றும் 2 அதிகாரங்களின் கூட்டு எண் பலன்கள் 10 மற்றும் 11 முதல் தொடங்குகின்றன. எனவே கூட்டு எண் "
							+ targetCompound + "-க்கு கீழே உள்ள அதன் ஆதிக்க கிரகப் பொதுப் பலன்களே பொருந்தும்."
					: "In Athirsta Vignanam, Chapters 1 and 2 begin their compound number tables at 10 and 11 (whereas Chapters 3–9 begin at 3–9). A total of "
							+ targetCompound + " is therefore governed directly by its Root Number (" + targetRoot
							+ ") and Planetary Ruler below.";
			readingsContainer.add(createReadingSubcard(noteHdr, noteBody, NumerologyVerdict.AUSPICIOUS, lang));
			readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
		}

		// Subcard B: Secondary Wrapped 108-Cycle Reading (when > 108)
		if (targetWrappedNum != null) {
			String wrapHdr = DisplayStrings.WRAPPED_CYCLE_REF_STR.toString(lang)
					+ ": " + targetCompound + " → #" + targetWrappedNum
					+ " (12 Rasis × 9 Planets = 108 Cycle)";
			String wrapBody = (targetWrappedReading != null)
					? targetWrappedReading.getSummary(lang)
					: (targetRulerReading != null ? targetRulerReading.getSummary(lang) : "");
			NumerologyVerdict wrapVerdict = (targetWrappedReading != null)
					? targetWrappedReading.verdict()
					: NumerologyVerdict.AUSPICIOUS;
			readingsContainer.add(createReadingSubcard(wrapHdr, wrapBody, wrapVerdict, lang));
			readingsContainer.add(Box.createVerticalStrut(UIUtil.scalePx(10)));
		}

		// Subcard C: Ruling Planet General Nature
		if (targetRulerReading != null) {
			String rulerHdr = (lang == Language.TAMIL ? "ஆதிக்க கிரகப் பொதுக் குணம்: எண் " : "Ruling Planet General Nature: Number ")
					+ targetRoot + " — " + formatPlanetName(targetRuler, lang);
			readingsContainer.add(createReadingSubcard(
					rulerHdr,
					targetRulerReading.getSummary(lang),
					null,
					lang));
		}
	}

	private JPanel createReadingSubcard(
			String title,
			String bodyText,
			NumerologyVerdict verdict,
			Language lang) {
		JPanel subcard = UIUtil.createRoundedPanel(Color.WHITE, theme.getBorderColor(), UIUtil.scalePx(10));
		subcard.setLayout(new BoxLayout(subcard, BoxLayout.Y_AXIS));
		subcard.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(12), UIUtil.scalePx(14), UIUtil.scalePx(12), UIUtil.scalePx(14)));
		subcard.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel hdrRow = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
		hdrRow.setOpaque(false);
		hdrRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel titleLbl = new JLabel(title);
		titleLbl.setFont(UIUtil.getFont(Font.BOLD, 13, Font.BOLD, 14));
		titleLbl.setForeground(theme.getPlanetForeground());
		titleLbl.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(2), UIUtil.scalePx(4), UIUtil.scalePx(2), UIUtil.scalePx(4)));
		hdrRow.add(titleLbl, BorderLayout.WEST);

		if (verdict != null) {
			hdrRow.add(createVerdictBadge(verdict, lang), BorderLayout.EAST);
		}
		subcard.add(hdrRow);
		subcard.add(Box.createVerticalStrut(UIUtil.scalePx(6)));

		JTextArea bodyArea = UIUtil.createWrappingTextArea(
				UIUtil.getFont(Font.PLAIN, 13, Font.PLAIN, 14),
				theme.getPlanetForeground(),
				UIUtil.scalePx(880));
		bodyArea.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(4), UIUtil.scalePx(6), UIUtil.scalePx(6), UIUtil.scalePx(6)));
		bodyArea.setText(bodyText);
		bodyArea.setAlignmentX(Component.LEFT_ALIGNMENT);
		subcard.add(bodyArea);

		return subcard;
	}

	private JLabel createVerdictBadge(NumerologyVerdict verdict, Language lang) {
		Color bg = switch (verdict) {
			case AUSPICIOUS -> BADGE_AUSP_BG;
			case MIXED -> BADGE_MIXED_BG;
			case INAUSPICIOUS -> BADGE_INAUSP_BG;
		};
		Color fg = switch (verdict) {
			case AUSPICIOUS -> BADGE_AUSP_FG;
			case MIXED -> BADGE_MIXED_FG;
			case INAUSPICIOUS -> BADGE_INAUSP_FG;
		};
		Color border = switch (verdict) {
			case AUSPICIOUS -> BADGE_AUSP_BORDER;
			case MIXED -> BADGE_MIXED_BORDER;
			case INAUSPICIOUS -> BADGE_INAUSP_BORDER;
		};
		return createRoundedPillLabel(
				verdict.toString(lang),
				UIUtil.getFont(Font.BOLD, 11),
				bg,
				fg,
				border);
	}

	private static JLabel createRoundedPillLabel(
			String text,
			Font font,
			final Color bg,
			final Color fg,
			final Color borderClr) {
		final int arc = UIUtil.scalePx(12);
		JLabel pill = new JLabel(text) {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				int w = getWidth();
				int h = getHeight();
				g2.setColor(bg);
				g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
				if (borderClr != null) {
					g2.setColor(borderClr);
					g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
				}
				g2.dispose();
				super.paintComponent(g);
			}
		};
		pill.setOpaque(false);
		pill.setFont(font);
		pill.setForeground(fg);
		pill.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(2), UIUtil.scalePx(8), UIUtil.scalePx(2), UIUtil.scalePx(8)));
		return pill;
	}

	private static NumerologyVerdict resolveEffectiveVerdict(
			NumerologyReading primary, NumerologyReading wrapped) {
		if (primary != null && primary.verdict() != null) {
			return primary.verdict();
		}
		if (wrapped != null && wrapped.verdict() != null) {
			return wrapped.verdict();
		}
		return NumerologyVerdict.AUSPICIOUS;
	}

	private static String formatPlanetName(Planet p, Language lang) {
		if (p == null) {
			return "-";
		}
		if (lang == Language.TAMIL) {
			return p.toString() + " (" + p.name() + ")";
		}
		return p.name();
	}

	private Horoscope resolveActiveHoroscope() {
		AstroSoft app = AstroSoft.getInstance();
		return app != null ? app.getHoroscope() : null;
	}

	public void refreshActiveChartButtons() {
		Horoscope h = resolveActiveHoroscope();
		boolean hasChart = (h != null && h.getBirthData() != null);
		if (activeChartPanel != null) {
			activeChartPanel.setVisible(hasChart);
		}
		if (useChartNameBtn != null) {
			useChartNameBtn.setEnabled(hasChart);
		}
		if (useChartDobBtn != null) {
			useChartDobBtn.setEnabled(hasChart);
		}
	}

	public void loadActiveChartName() {
		Horoscope h = resolveActiveHoroscope();
		if (h != null && h.getPersonName() != null) {
			setInputText(sanitizeToAllowedAscii(h.getPersonName()));
		}
	}

	public void loadActiveChartDob() {
		Horoscope h = resolveActiveHoroscope();
		if (h != null && h.getBirthData() != null) {
			BirthData bd = h.getBirthData();
			String formattedDob = String.format(Locale.US, "%02d-%02d-%04d", bd.date(), bd.month(), bd.year());
			setInputText(formattedDob);
		}
	}

	public String getInputText() {
		return inputField != null ? inputField.getText() : "";
	}

	public void setInputText(String text) {
		if (inputField == null) {
			return;
		}
		suppressDocumentEvents = true;
		try {
			inputField.setText(text != null ? sanitizeToAllowedAscii(text) : "");
		} finally {
			suppressDocumentEvents = false;
		}
		selectedWordIndex = -1;
		submitAnalyze();
	}

	public boolean isInputDirty() {
		return inputDirty;
	}

	public int getSelectedWordIndex() {
		return selectedWordIndex;
	}

	public void setSelectedWordIndex(int index) {
		this.selectedWordIndex = index;
		if (currentAnalysis != null) {
			Language lang = AstroSoft.getPreferences().getLanguage();
			renderBreakdownSection(currentAnalysis, lang);
			renderSignificationSection(currentAnalysis, lang);
			revalidate();
			repaint();
		}
	}

	public NumerologyAnalysis getCurrentAnalysis() {
		return currentAnalysis;
	}

	public void restoreSessionState(String savedInputText, int savedWordIndex) {
		if (inputField != null) {
			suppressDocumentEvents = true;
			try {
				inputField.setText(savedInputText != null ? sanitizeToAllowedAscii(savedInputText) : "");
			} finally {
				suppressDocumentEvents = false;
			}
		}
		this.selectedWordIndex = savedWordIndex;
		this.lastSubmittedInput = inputField != null ? inputField.getText().trim() : "";
		this.inputDirty = false;
		if (dirtyNoticeLabel != null) {
			dirtyNoticeLabel.setVisible(false);
		}
		if (analyzeBtn != null) {
			analyzeBtn.setEnabled(!lastSubmittedInput.isEmpty());
		}
		evaluateAndRender();
	}

	private static boolean isAllowedAsciiChar(char c) {
		return Alphabet.isChaldeanLetter(c)
				|| (c >= '0' && c <= '9')
				|| c == ' '
				|| c == '.'
				|| c == '-'
				|| c == '/';
	}

	private static String sanitizeToAllowedAscii(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (isAllowedAsciiChar(c)) {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private final class EnglishAsciiDocumentFilter extends DocumentFilter {
		@Override
		public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
				throws BadLocationException {
			if (string == null) {
				return;
			}
			String filtered = filter(string);
			if (!filtered.isEmpty() || string.isEmpty()) {
				super.insertString(fb, offset, filtered, attr);
			}
		}

		@Override
		public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
				throws BadLocationException {
			if (text == null) {
				super.replace(fb, offset, length, null, attrs);
				return;
			}
			String filtered = filter(text);
			super.replace(fb, offset, length, filtered, attrs);
		}

		private String filter(String input) {
			StringBuilder sb = new StringBuilder(input.length());
			boolean rejected = false;
			for (int i = 0; i < input.length(); i++) {
				char c = input.charAt(i);
				if (isAllowedAsciiChar(c)) {
					sb.append(c);
				} else {
					rejected = true;
				}
			}
			if (filterNoticeLabel != null) {
				filterNoticeLabel.setVisible(rejected);
			}
			return sb.toString();
		}
	}
}
