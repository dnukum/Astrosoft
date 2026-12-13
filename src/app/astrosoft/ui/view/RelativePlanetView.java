package app.astrosoft.ui.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Path2D;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.table.DefaultTableCellRenderer;

import app.astrosoft.beans.NakshathraPada;
import app.astrosoft.beans.PlanetCharacter;
import app.astrosoft.beans.PlanetStatus;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.Dignity;
import app.astrosoft.consts.FunctionalRole;
import app.astrosoft.consts.Karaka;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Roman;
import app.astrosoft.consts.SignRelationship;
import app.astrosoft.consts.TableStyle;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.PlanetStatusCalculator;
import app.astrosoft.core.ShadBala;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.DefaultColumnMetaData;
import app.astrosoft.ui.table.ListTableData;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.TableDataFactory;
import app.astrosoft.ui.util.PlanetLabels;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.util.AstroUtil;

/**
 * Multi-tab "Planet Details" panel for the Horoscope Dashboard.
 * Provides 2 clean perspectives via subtle rounded pill tabs:
 * 1. Positions: Classical coordinates, signs, retrogrades, dignities, Nakshatra, Pada, Star Lord, and Jaimini Chara Karakas.
 * 2. Shadbala: Colored horizontal strength bars with 100% threshold guideline and rich tooltips.
 */
public class RelativePlanetView extends JPanel {

	private final JLabel title;
	private final JButton resizeBtn;
	private final JButton popoutBtn;
	private final PillTabBar pillBar;
	private final CardLayout cardLayout;
	private final JPanel contentCards;

	private final PlanetaryInfo planetaryInfo;
	private final Rasi ascendant;
	private final ShadBala shadBala;

	private static final int CARD_WIDTH = 530;
	private static final int CARD_HEIGHT = 232;
	private static final int DEFAULT_HOUSES_HEIGHT = 380;

	private int cardHeight = CARD_HEIGHT;
	private boolean userCustomizedHeight = false;
	private boolean floatingMode = false;

	private final List<AstrosoftTable> overviewTables = new ArrayList<AstrosoftTable>();
	private final List<JLabel> natureLabels = new ArrayList<JLabel>();
	private JPanel unifiedTableContainer;
	private JPanel positionsInnerPanel;
	private JPanel natureColsPanel;
	private JPanel leftNatureLines;
	private JPanel rightNatureLines;
	private ShadbalaBarPanel shadbalaBarPanel;
	private JScrollPane positionsScroll;
	private JScrollPane shadbalaScroll;

	private static final String TAB_POSITIONS = "POSITIONS";
	private static final String TAB_SHADBALA = "SHADBALA";

	private static final Planet[] NAK_LORDS = {
		Planet.Ketu, Planet.Venus, Planet.Sun, Planet.Moon, Planet.Mars,
		Planet.Rahu, Planet.Jupiter, Planet.Saturn, Planet.Mercury
	};

	public RelativePlanetView(PlanetaryInfo planetaryInfo) {
		this(planetaryInfo, null, null);
	}

	public RelativePlanetView(PlanetaryInfo planetaryInfo, Horoscope horoscope) {
		this(planetaryInfo, horoscope != null ? horoscope.getAscendant() : null,
				horoscope != null ? horoscope.getShadBala() : null);
	}

	public RelativePlanetView(PlanetaryInfo planetaryInfo, Rasi ascendant, ShadBala shadBala) {
		this.planetaryInfo = planetaryInfo;
		this.ascendant = ascendant;
		this.shadBala = shadBala;

		setLayout(null);
		setOpaque(false);

		final Dimension panelSize = new Dimension(UIUtil.scalePx(CARD_WIDTH), UIUtil.scalePx(CARD_HEIGHT));
		this.cardHeight = UIUtil.scalePx(CARD_HEIGHT);
		setPreferredSize(panelSize);
		setMinimumSize(panelSize);
		setMaximumSize(panelSize);

		EnumMap<Planet, Rasi> planetRasi = planetaryInfo != null ? planetaryInfo.getPlanetRasi() : null;
		final EnumMap<Planet, Double> planetPos = planetaryInfo != null ? planetaryInfo.getPlanetPosition() : null;

		Rasi ascRasi = ascendant != null ? ascendant : (planetRasi != null ? planetRasi.get(Planet.Ascendant) : Rasi.Mesha);
		int ascIndex = ascRasi.ordinal();

		// Sort planets based on active chart style:
		// South Indian: arrange from ASC going clockwise through the zodiac
		// North Indian: standard order (Sun, Moon, Mars, ..., ending with Ascendant)
		List<Planet> sortedPlanets = new ArrayList<Planet>();
		UIConsts.ChartStyle style = UIConsts.getChartStyle();

		if (style == UIConsts.ChartStyle.NORTH_INDIAN) {
			sortedPlanets.addAll(Planet.planetsAsc());
		} else {
			for (int i = 0; i < 12; i++) {
				int rasiIndex = (ascIndex + i) % 12;
				Rasi currentRasi = Rasi.values()[rasiIndex];

				List<Planet> planetsInSign = new ArrayList<Planet>();
				for (Planet p : Planet.values()) {
					if (planetRasi != null && planetRasi.get(p) == currentRasi) {
						planetsInSign.add(p);
					}
				}

				Collections.sort(planetsInSign, new Comparator<Planet>() {
					public int compare(Planet p1, Planet p2) {
						if (p1.isAsc()) return -1;
						if (p2.isAsc()) return 1;
						Double pos1 = (planetPos != null && planetPos.containsKey(p1)) ? (planetPos.get(p1) % 30.0) : 0.0;
						Double pos2 = (planetPos != null && planetPos.containsKey(p2)) ? (planetPos.get(p2) % 30.0) : 0.0;
						return pos1.compareTo(pos2);
					}
				});

				sortedPlanets.addAll(planetsInSign);
			}
		}

		// Header title
		title = new JLabel("Planet Details", SwingConstants.LEFT);
		title.setFont(UIUtil.getFont(Font.BOLD, 12));
		title.setForeground(UIConsts.TEXT_DARK_NAVY);
		title.setBounds(20, 3, 88, 22);
		add(title);

		// Header vertical expand/compact button [↕]
		resizeBtn = new JButton("↕") {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				boolean isHover = getModel().isRollover();
				int w = getWidth();
				int h = getHeight();
				g2.setColor(isHover ? new Color(228, 238, 250) : Color.WHITE);
				g2.fillRoundRect(1, 1, w - 2, h - 2, 6, 6);
				g2.setColor(new Color(180, 195, 215));
				g2.drawRoundRect(1, 1, w - 3, h - 3, 6, 6);

				FontMetrics fm = g2.getFontMetrics(getFont());
				int tw = fm.stringWidth(getText());
				int th = fm.getAscent();
				g2.setColor(new Color(44, 82, 130));
				g2.setFont(getFont());
				g2.drawString(getText(), (w - tw) / 2, (h + th) / 2 - 2);
				g2.dispose();
			}
		};
		resizeBtn.setFont(UIUtil.getFont(Font.BOLD, 10));
		resizeBtn.setFocusPainted(false);
		resizeBtn.setBorderPainted(false);
		resizeBtn.setContentAreaFilled(false);
		resizeBtn.setOpaque(false);
		resizeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		resizeBtn.setToolTipText("Expand / Compact card vertically (or drag the bottom border)");
		resizeBtn.setBounds(UIUtil.scalePx(110), UIUtil.scalePx(4), UIUtil.scalePx(18), UIUtil.scalePx(20));
		resizeBtn.addActionListener(e -> toggleHeight());
		add(resizeBtn);

		// Header pop-out / float button [⧉]
		popoutBtn = new JButton("⧉") {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				boolean isHover = getModel().isRollover();
				int w = getWidth();
				int h = getHeight();
				g2.setColor(isHover ? new Color(228, 238, 250) : Color.WHITE);
				g2.fillRoundRect(1, 1, w - 2, h - 2, 6, 6);
				g2.setColor(new Color(180, 195, 215));
				g2.drawRoundRect(1, 1, w - 3, h - 3, 6, 6);

				FontMetrics fm = g2.getFontMetrics(getFont());
				int tw = fm.stringWidth(getText());
				int th = fm.getAscent();
				g2.setColor(new Color(44, 82, 130));
				g2.setFont(getFont());
				g2.drawString(getText(), (w - tw) / 2, (h + th) / 2 - 2);
				g2.dispose();
			}
		};
		popoutBtn.setFont(UIUtil.getFont(Font.BOLD, 10));
		popoutBtn.setFocusPainted(false);
		popoutBtn.setBorderPainted(false);
		popoutBtn.setContentAreaFilled(false);
		popoutBtn.setOpaque(false);
		popoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		popoutBtn.setToolTipText("Open in floating, resizable window");
		popoutBtn.setBounds(UIUtil.scalePx(132), UIUtil.scalePx(4), UIUtil.scalePx(18), UIUtil.scalePx(20));
		popoutBtn.addActionListener(e -> openFloatingDialog());
		add(popoutBtn);

		// Multi-tab Card layout container
		cardLayout = new CardLayout();
		contentCards = new JPanel(cardLayout);
		contentCards.setOpaque(false);
		contentCards.setBounds(UIUtil.scalePx(18), UIUtil.scalePx(30),
				UIUtil.scalePx(CARD_WIDTH - 36), cardHeight - UIUtil.scalePx(38));

		// Build the 2 clean perspective panels
		JPanel positionsPanel = createPositionsPanel(planetaryInfo, sortedPlanets, planetRasi, planetPos, ascRasi);
		shadbalaBarPanel = new ShadbalaBarPanel(shadBala);
		JPanel shadbalaTabContent = shadbalaBarPanel.buildTabContainer();

		positionsScroll = wrapBorderlessScroll(positionsPanel);
		shadbalaScroll = wrapBorderlessScroll(shadbalaTabContent);

		contentCards.add(positionsScroll, TAB_POSITIONS);
		contentCards.add(shadbalaScroll, TAB_SHADBALA);

		add(contentCards);

		// Header subtle rounded pill tab bar
		pillBar = new PillTabBar(tabIndex -> {
			switch (tabIndex) {
				case 0:
					cardLayout.show(contentCards, TAB_POSITIONS);
					break;
				case 1:
					cardLayout.show(contentCards, TAB_SHADBALA);
					break;
			}
		});
		pillBar.setBounds(UIUtil.scalePx(CARD_WIDTH - 240), UIUtil.scalePx(3),
				UIUtil.scalePx(232), UIUtil.scalePx(24));
		add(pillBar);

		// Interactive bottom-edge drag to resize (docked card only)
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (!floatingMode && e.getClickCount() == 2 && e.getY() >= getHeight() - 14) {
					toggleHeight();
				}
			}
		});

		addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				if (floatingMode) {
					if (getCursor().getType() != Cursor.DEFAULT_CURSOR) {
						setCursor(Cursor.getDefaultCursor());
					}
					return;
				}
				if (e.getY() >= getHeight() - 14) {
					setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
				} else {
					setCursor(Cursor.getDefaultCursor());
				}
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (!floatingMode && getCursor().getType() == Cursor.N_RESIZE_CURSOR) {
					int newH = e.getY();
					setCardHeight(newH, true);
				}
			}
		});
	}

	private static JScrollPane wrapBorderlessScroll(JComponent comp) {
		JScrollPane scroll = new JScrollPane(comp);
		scroll.setBorder(null);
		scroll.setOpaque(false);
		scroll.getViewport().setOpaque(false);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		scroll.getHorizontalScrollBar().setUnitIncrement(16);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
		return scroll;
	}

	public void toggleHeight() {
		int baseH = UIUtil.scalePx(CARD_HEIGHT);
		if (cardHeight > baseH) {
			setCardHeight(baseH, true);
		} else {
			setCardHeight(UIUtil.scalePx(DEFAULT_HOUSES_HEIGHT), true);
		}
	}

	public void setPopoutVisible(boolean visible) {
		if (popoutBtn != null) {
			popoutBtn.setVisible(visible);
		}
	}

	/**
	 * Configures this view for floating dialog presentation: hides docked resize/popout
	 * controls and bottom drag grip and removes rigid card size bounds so the content
	 * reflows smoothly across the resized window width and height.
	 */
	public void setFloatingMode(boolean floating) {
		this.floatingMode = floating;
		if (resizeBtn != null) {
			resizeBtn.setVisible(!floating);
		}
		if (popoutBtn != null) {
			popoutBtn.setVisible(!floating);
		}
		if (floating) {
			setMinimumSize(null);
			setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
			setCursor(Cursor.getDefaultCursor());
		} else {
			Dimension d = new Dimension(UIUtil.scalePx(CARD_WIDTH), this.cardHeight);
			setPreferredSize(d);
			setMinimumSize(d);
			setMaximumSize(d);
		}
		revalidate();
		repaint();
	}

	public boolean isFloatingMode() {
		return floatingMode;
	}

	public void openFloatingDialog() {
		Window owner = SwingUtilities.getWindowAncestor(this);
		app.astrosoft.ui.dlg.PlanetDetailsDialog.showDialog(owner, planetaryInfo, ascendant, shadBala, null);
	}

	@Override
	public void doLayout() {
		super.doLayout();
		int currentW = getWidth();
		if (currentW <= 0) currentW = UIUtil.scalePx(CARD_WIDTH);
		int currentH = getHeight();
		if (currentH <= 0) currentH = cardHeight;

		FontMetrics tfm = title.getFontMetrics(title.getFont());
		int titleW = Math.max(UIUtil.scalePx(88), tfm.stringWidth(title.getText()) + UIUtil.scalePx(8));
		int topY = UIUtil.scalePx(3);
		int titleX = UIUtil.scalePx(20);
		int titleH = Math.max(UIUtil.scalePx(22), tfm.getHeight() + UIUtil.scalePx(4));
		title.setBounds(titleX, topY, titleW, titleH);
		int btnY = UIUtil.scalePx(4);
		int btnW = UIUtil.scalePx(18);
		int btnH = UIUtil.scalePx(20);
		int btnX = titleX + titleW + UIUtil.scalePx(4);
		if (resizeBtn != null) {
			resizeBtn.setBounds(btnX, btnY, btnW, btnH);
			btnX += btnW + UIUtil.scalePx(4);
		}
		if (popoutBtn != null) {
			popoutBtn.setBounds(btnX, btnY, btnW, btnH);
			btnX += btnW + UIUtil.scalePx(4);
		}
		int padX = UIUtil.scalePx(18);
		int topInset = UIUtil.scalePx(30);
		int bottomInset = UIUtil.scalePx(38);
		contentCards.setBounds(padX, topInset, Math.max(UIUtil.scalePx(60), currentW - padX * 2),
				Math.max(UIUtil.scalePx(40), currentH - bottomInset));
		if (pillBar != null) {
			Dimension pillPref = pillBar.getPreferredSize();
			int pillW = pillPref != null ? pillPref.width : UIUtil.scalePx(160);
			int pillH = Math.max(UIUtil.scalePx(24), pillPref != null ? pillPref.height : UIUtil.scalePx(24));
			int minPillX = (floatingMode ? titleX + titleW : btnX) + UIUtil.scalePx(8);
			int centeredX = (currentW - pillW) / 2;
			int pillX = Math.max(minPillX, Math.min(centeredX, currentW - pillW - UIUtil.scalePx(13)));
			pillBar.setBounds(pillX, topY, pillW, pillH);
			pillBar.doLayout();
		}
		contentCards.validate();
	}

	public void setCardHeight(int newHeight) {
		setCardHeight(newHeight, true);
	}

	public void setCardHeight(int newHeight, boolean fromUserDrag) {
		this.cardHeight = Math.max(UIUtil.scalePx(CARD_HEIGHT), Math.min(UIUtil.scalePx(650), newHeight));
		if (fromUserDrag) {
			this.userCustomizedHeight = true;
		}
		Dimension d = new Dimension(UIUtil.scalePx(CARD_WIDTH), this.cardHeight);
		setPreferredSize(d);
		setMinimumSize(d);
		setMaximumSize(d);
		contentCards.setBounds(UIUtil.scalePx(18), UIUtil.scalePx(30),
				UIUtil.scalePx(494), this.cardHeight - UIUtil.scalePx(38));
		revalidate();
		repaint();

		Container p = getParent();
		while (p != null) {
			if (p instanceof HoroscopeDashboard) {
				((HoroscopeDashboard) p).updateLayout();
			}
			p.revalidate();
			p.repaint();
			p = p.getParent();
		}
	}

	public int getCardHeight() {
		return cardHeight;
	}

	public void switchToTab(int tabIndex) {
		if (pillBar != null) {
			pillBar.selectTab(tabIndex);
		}
	}

	// -------------------------------------------------------------------------
	// Tab 1: Positions (Coordinates, Signs, Dignities + Nakshatra Tooltips)
	// -------------------------------------------------------------------------
	private JPanel createPositionsPanel(PlanetaryInfo planetaryInfo, List<Planet> sortedPlanets,
			EnumMap<Planet, Rasi> planetRasi, EnumMap<Planet, Double> planetPos, Rasi ascRasi) {
		EnumMap<Planet, Boolean> planetDir = planetaryInfo != null ? planetaryInfo.getPlanetDirection() : null;
		Map<Planet, PlanetStatus> planetStatus = planetaryInfo != null ? PlanetLabels.statuses(planetaryInfo) : Collections.emptyMap();
		EnumMap<Planet, NakshathraPada> nakMap = planetaryInfo != null ? planetaryInfo.getPlanetNakshathra() : null;
		EnumMap<Planet, Karaka> planetKaraka = planetaryInfo != null ? planetaryInfo.getPlanetKaraka() : null;

		List<MapTableRow> rows = new ArrayList<MapTableRow>();
		Map<String, String> tooltips = new HashMap<String, String>();
		Map<String, String> copyTexts = new HashMap<String, String>();

		for (Planet p : sortedPlanets) {
			MapTableRow row = new MapTableRow();
			boolean isRetro = planetDir != null && planetDir.containsKey(p) && Boolean.TRUE.equals(planetDir.get(p));
			boolean isCombust = planetaryInfo != null && planetaryInfo.getPlanetCombustion() != null
					&& planetaryInfo.getPlanetCombustion().containsKey(p)
					&& Boolean.TRUE.equals(planetaryInfo.getPlanetCombustion().get(p));

			PlanetStatus status = p.isAsc() ? null : planetStatus.get(p);
			String name = PlanetLabels.label(p.toString(), isRetro, isCombust, status);
			row.addColumn(AstrosoftTableColumn.Planet, name);

			double offset = (planetPos != null && planetPos.containsKey(p)) ? (planetPos.get(p) % 30.0) : 0.0;
			int[] dmsArr = AstroUtil.int_dms(offset);
			Rasi r = (planetRasi != null) ? planetRasi.get(p) : null;
			String sign = (r != null) ? r.twoLetterCode() : "";
			String posStr = AstroUtil.twoDigit(dmsArr[0]) + "° " + sign + " " + AstroUtil.twoDigit(dmsArr[1]) + "' " + AstroUtil.twoDigit(dmsArr[2]) + "\"";
			row.addColumn(AstrosoftTableColumn.Longitude, posStr);

			double abs = (planetPos != null && planetPos.containsKey(p)) ? planetPos.get(p) : 0.0;
			String absStr = AstroUtil.dms(abs).replace(" : ", ":");
			row.addColumn(AstrosoftTableColumn.TotalLongitude, absStr);

			NakshathraPada np = (nakMap != null) ? nakMap.get(p) : null;
			if (np == null && planetPos != null && planetPos.containsKey(p)) {
				np = new NakshathraPada(planetPos.get(p));
			}
			String nakPadaStr = (np != null) ? (np.getNak().toString() + " ~ " + np.getPada()) : "—";
			row.addColumn(AstrosoftTableColumn.NakshathraPada, nakPadaStr);

			Karaka k = (planetKaraka != null) ? planetKaraka.get(p) : null;
			if (p.isAsc() || p == Planet.Rahu || p == Planet.Ketu || k == null || k == Karaka.NoKaraka) {
				row.addColumn(AstrosoftTableColumn.JaiminiKaraka, "──");
			} else {
				String kAbbr = getKarakaAbbr(k);
				String karakaStr = k.toString() + " (" + kAbbr + ")";
				row.addColumn(AstrosoftTableColumn.JaiminiKaraka, karakaStr);
			}

			rows.add(row);

			// Build rich HTML tooltip for Positions
			StringBuilder tt = new StringBuilder("<html><div style='padding: 2px 4px;'>");
			tt.append("<b style='color: #1a365d;'>").append(p.name()).append("</b>");
			if (r != null) {
				tt.append(" in <b>").append(r.name()).append("</b> (").append(r.toString()).append(")");
			}
			tt.append("<br><span style='color: #4a5568;'>Exact Longitude: ").append(dmsArr[0]).append("&deg; ")
			  .append(AstroUtil.twoDigit(dmsArr[1])).append("' ")
			  .append(AstroUtil.twoDigit(dmsArr[2])).append("\"</span>");
			tt.append("<hr style='border: 0; border-top: 1px solid #cbd5e0; margin: 3px 0;'>");

			StringBuilder pt = new StringBuilder();
			pt.append(p.name());
			if (r != null) {
				pt.append(" in ").append(r.name()).append(" (").append(r.toString()).append(")");
			}
			pt.append("\nExact Longitude: ").append(dmsArr[0]).append("° ")
			  .append(AstroUtil.twoDigit(dmsArr[1])).append("' ")
			  .append(AstroUtil.twoDigit(dmsArr[2])).append("\"\n");

			if (np != null) {
				Nakshathra nak = np.getNak();
				int pada = np.getPada();
				Planet starLord = NAK_LORDS[nak.ordinal() % 9];
				tt.append("<b>Nakshatra:</b> ").append(nak.name()).append(" (Pada ").append(pada).append(")<br>");
				tt.append("<b>Star Lord:</b> ").append(starLord.name()).append("<br>");
				pt.append("Nakshatra: ").append(nak.name()).append(" (Pada ").append(pada).append(")\n");
				pt.append("Star Lord: ").append(starLord.name()).append("\n");
			}

			if (k != null) {
				tt.append("<b>Jaimini Chara Karaka:</b> ").append(getKarakaSignification(k)).append("<br>");
				pt.append("Jaimini Chara Karaka: ").append(getKarakaSignificationPlain(k)).append("\n");
			}

			List<String> states = new ArrayList<String>();
			if (isRetro) states.add("Retrograde (Vakra)");
			if (isCombust) states.add("Combust (Asta)");
			if (status != null) {
				if (status.getDignity() == Dignity.EXALTED) states.add("Exalted (Ucha)");
				else if (status.getDignity() == Dignity.DEBILITATED) states.add("Debilitated (Neecha)");
				else if (status.getDignity() == Dignity.MOOLATRIKONA) states.add("Moolatrikona");
				else if (status.getDignity() == Dignity.OWN) states.add("Own Sign (Swakshetra)");
				if (status.isVargottama()) states.add("Vargottama");
			}
			if (!states.isEmpty()) {
				tt.append("<b>Dignity / State:</b> ").append(String.join(", ", states));
				pt.append("Dignity / State: ").append(String.join(", ", states));
			} else if (!p.isAsc()) {
				tt.append("<b>Dignity:</b> Direct / Neutral");
				pt.append("Dignity: Direct / Neutral");
			}

			tt.append("</div></html>");
			tooltips.put(name, tt.toString());
			copyTexts.put(name, pt.toString().trim());
		}

		unifiedTableContainer = buildUnifiedTablePanel(rows, tooltips, copyTexts);

		positionsInnerPanel = new JPanel(new BorderLayout(0, 4));
		positionsInnerPanel.setOpaque(false);
		positionsInnerPanel.add(unifiedTableContainer, BorderLayout.NORTH);
		positionsInnerPanel.add(createFunctionalNaturePanel(ascRasi), BorderLayout.CENTER);

		// Wrap inner content in NORTH of a scrollable container so Functional Nature stays
		// compact below the tables instead of stretching lines apart when expanded vertically.
		return new ScrollableNorthPanel(positionsInnerPanel);
	}

	private static class ScrollableNorthPanel extends JPanel implements Scrollable {
		private final JPanel inner;

		ScrollableNorthPanel(JPanel inner) {
			super(new BorderLayout());
			this.inner = inner;
			setOpaque(false);
			add(inner, BorderLayout.NORTH);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
			return 48;
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {
			return false;
		}

		@Override
		public Dimension getPreferredSize() {
			return inner.getPreferredSize();
		}
	}

	private JPanel createFunctionalNaturePanel(Rasi ascRasi) {
		JPanel naturePanel = new JPanel();
		naturePanel.setLayout(new BoxLayout(naturePanel, BoxLayout.Y_AXIS));
		naturePanel.setOpaque(false);

		// Horizontal Divider
		JSeparator sep = new JSeparator() {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setColor(new Color(216, 210, 194));
				g2.drawLine(0, getHeight() / 2, getWidth(), getHeight() / 2);
				g2.dispose();
			}
		};
		sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
		sep.setPreferredSize(new Dimension(100, 4));
		naturePanel.add(Box.createVerticalStrut(3));
		naturePanel.add(sep);
		naturePanel.add(Box.createVerticalStrut(4));

		// Left Column: Kendra & Trikona Lords + Yogakaraka
		List<Planet> kendraLords = PlanetCharacter.getKendraLords(ascRasi);
		List<Planet> trikonaLords = PlanetCharacter.getTrikonaLords(ascRasi);
		Planet yogakaraka = PlanetCharacter.getYogakaraka(ascRasi);

		boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
		String kendraStr = formatPlanetListNames(kendraLords);
		String trikonaStr = formatPlanetListNames(trikonaLords);
		String yogaStr = yogakaraka != null ? yogakaraka.toString() : (isTamil ? "இல்லை" : "None");

		Font lineFont = UIUtil.getFont(Font.PLAIN, 11);

		String kendraTitle = isTamil ? "கேந்திர அதிபதிகள் (1,4,7,10):" : "Kendra Lords (1,4,7,10):";
		String trikonaTitle = isTamil ? "திரிகோண அதிபதிகள் (1,5,9):" : "Trikona Lords (1,5,9):";
		String yogaTitle = isTamil ? "யோககாரகன்:" : "Yogakaraka:";
		String bTitle = isTamil ? "சுப கிரகங்கள்:" : "Functional Benefics:";
		String nTitle = isTamil ? "சம கிரகங்கள்:" : "Functional Neutrals:";
		String mTitle = isTamil ? "அசுப கிரகங்கள்:" : "Functional Malefics:";

		JLabel kendraLabel = new JLabel("<html><font color='#1a365d'><b>" + kendraTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + kendraStr + "</font></html>");
		kendraLabel.setFont(lineFont);
		kendraLabel.setToolTipText("<html><b>Kendra Lords (Houses 1, 4, 7, 10)</b><br/>Vishnusthanas &mdash; Pillars of strength, worldly activity, and sustained support.</html>");

		JLabel trikonaLabel = new JLabel("<html><font color='#5b21b6'><b>" + trikonaTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + trikonaStr + "</font></html>");
		trikonaLabel.setFont(lineFont);
		trikonaLabel.setToolTipText("<html><b>Trikona Lords (Houses 1, 5, 9)</b><br/>Lakshmisthanas &mdash; Houses of dharma, fortune, purvapunya, and divine grace.</html>");

		JLabel yogaLabel = new JLabel("<html><font color='#b45309'><b>" + yogaTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + yogaStr + "</font></html>");
		yogaLabel.setFont(lineFont);
		yogaLabel.setToolTipText("<html><b>Yogakaraka</b><br/>Single planet simultaneously ruling a Kendra and a Trikona &mdash; confers supreme auspiciousness and Raja Yoga (B.V. Raman).</html>");

		leftNatureLines = new JPanel(new GridLayout(3, 1, 0, 2));
		leftNatureLines.setOpaque(false);
		leftNatureLines.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 2, 2, 6));
		leftNatureLines.add(kendraLabel);
		leftNatureLines.add(trikonaLabel);
		leftNatureLines.add(yogaLabel);

		// Right Column: Functional Nature (Benefics, Neutrals, Malefics)
		Set<Planet> benefics = PlanetCharacter.getFunctionalBenefics(ascRasi);
		Set<Planet> neutrals = PlanetCharacter.getFunctionalNeutrals(ascRasi);
		Set<Planet> malefics = PlanetCharacter.getFunctionalMalefics(ascRasi);

		String bStr = formatPlanetListNames(benefics);
		String nStr = formatPlanetListNames(neutrals);
		String mStr = formatPlanetListNames(malefics);

		JLabel bLabel = new JLabel("<html><font color='#1b5e20'><b>" + bTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + bStr + "</font></html>");
		bLabel.setFont(lineFont);
		bLabel.setToolTipText("<html><b>Functional Benefics</b><br/>Planets producing auspicious results for this Lagna based on house rulerships (Parasara / B.V. Raman).</html>");

		JLabel nLabel = new JLabel("<html><font color='#4a5568'><b>" + nTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + nStr + "</font></html>");
		nLabel.setFont(lineFont);
		nLabel.setToolTipText("<html><b>Functional Neutrals</b><br/>Planets having neutral, mixed, or conditional functional influence for this Lagna.</html>");

		JLabel mLabel = new JLabel("<html><font color='#b71c1c'><b>" + mTitle + "</b></font>&nbsp;&nbsp;<font color='#2d3748'>" + mStr + "</font></html>");
		mLabel.setFont(lineFont);
		mLabel.setToolTipText("<html><b>Functional Malefics</b><br/>Planets producing adverse results for this Lagna due to trik (6, 8, 12) or adverse rulership.</html>");

		natureLabels.add(kendraLabel);
		natureLabels.add(trikonaLabel);
		natureLabels.add(yogaLabel);
		natureLabels.add(bLabel);
		natureLabels.add(nLabel);
		natureLabels.add(mLabel);

		for (JLabel lbl : natureLabels) {
			UIUtil.enableHtmlDisplayProperties(lbl);
			lbl.setFont(lineFont);
		}

		rightNatureLines = new JPanel(new GridLayout(3, 1, 0, 2));
		rightNatureLines.setOpaque(false);
		rightNatureLines.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 2, 2));
		rightNatureLines.add(bLabel);
		rightNatureLines.add(nLabel);
		rightNatureLines.add(mLabel);

		// 2-Column layout with centered vertical divider
		natureColsPanel = new JPanel(new GridLayout(1, 2, 16, 0)) {
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setColor(new Color(216, 210, 194));
				int midX = getWidth() / 2;
				g2.drawLine(midX, 2, midX, getHeight() - 2);
				g2.dispose();
			}
		};
		natureColsPanel.setOpaque(false);
		natureColsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		natureColsPanel.add(leftNatureLines);
		natureColsPanel.add(rightNatureLines);

		naturePanel.add(natureColsPanel);

		return naturePanel;
	}

	private static String formatPlanetListNames(Collection<Planet> planets) {
		if (planets == null || planets.isEmpty()) {
			return "None";
		}
		List<Planet> list = new ArrayList<Planet>(planets);
		Collections.sort(list);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(list.get(i).toString());
		}
		return sb.toString();
	}

	private static String getKarakaAbbr(Karaka k) {
		if (k == null) return "—";
		switch (k) {
			case AtmaKaraka: return "AK";
			case AmatyaKaraka: return "AmK";
			case BhratruKaraka: return "BK";
			case MatruKaraka: return "MK";
			case PuthraKaraka: return "PK";
			case GnatiKaraka: return "GK";
			case DaraKaraka: return "DK";
			default: return "—";
		}
	}

	private static String getKarakaSignification(Karaka k) {
		String plain = getKarakaSignificationPlain(k);
		return plain != null ? plain.replace("—", "&mdash;") : null;
	}

	private static String getKarakaSignificationPlain(Karaka k) {
		if (k == null) return null;
		switch (k) {
			case AtmaKaraka:
				return "Atmakaraka (AK) — Soul significator, self, and prime life lessons (Rank 1)";
			case AmatyaKaraka:
				return "Amatyakaraka (AmK) — Career, intellect, status, and profession (Rank 2)";
			case BhratruKaraka:
				return "Bhratrukaraka (BK) — Siblings, courage, motivation, and guru (Rank 3)";
			case MatruKaraka:
				return "Matrukaraka (MK) — Mother, emotional mind, education, and property (Rank 4)";
			case PuthraKaraka:
				return "Putrakaraka (PK) — Children, wisdom, intellect, and creativity (Rank 5)";
			case GnatiKaraka:
				return "Gnatikaraka (GK) — Obstacles, rivals, disease, and disputes (Rank 6)";
			case DaraKaraka:
				return "Darakaraka (DK) — Spouse, marital partner, and trade (Rank 7)";
			default:
				return null;
		}
	}

	// -------------------------------------------------------------------------
	// Tab 4: Shadbala Colored Horizontal Bar Panel
	// -------------------------------------------------------------------------
	private class ShadbalaBarPanel extends JPanel {
		private final ShadBala shadBala;
		private final List<ShadBalaBarView.PlanetBalaItem> items = new ArrayList<>();
		private double scaleMax = 100.0;
		private int hoveredIndex = -1;
		private Planet selectedPlanet = Planet.Sun;
		private boolean sortByScore = false;
		private final JButton sortBtn;
		private final ShadbalaDetailStrip detailStrip;

		private static final int TRACK_X = 66;
		private static final int PCT_WIDTH = 55;
		private static final int START_Y = 28;
		private static final int ROW_HEIGHT = 20;
		private static final int BAR_HEIGHT = 12;

		private final DecimalFormat pctFmt = new DecimalFormat("0.0'%'");

		public ShadbalaBarPanel(ShadBala shadBala) {
			this.shadBala = shadBala;
			setLayout(null);
			setOpaque(false);
			if (shadBala != null) {
				List<ShadBalaBarView.PlanetBalaItem> extracted = ShadBalaBarView.extractItems(shadBala);
				double maxP = 0.0;
				for (ShadBalaBarView.PlanetBalaItem item : extracted) {
					items.add(item);
					if (item.balaPercent > maxP) {
						maxP = item.balaPercent;
					}
				}
				applySortOrder();
				scaleMax = Math.max(100.0, maxP);
			}

			sortBtn = new JButton("Sort") {
				@Override
				protected void paintComponent(Graphics g) {
					paintPillButton(g, this, sortByScore);
				}
			};
			sortBtn.setFont(UIUtil.getFont(Font.BOLD, 10));
			sortBtn.setMargin(new java.awt.Insets(0, 0, 0, 0));
			sortBtn.setFocusPainted(false);
			sortBtn.setBorderPainted(false);
			sortBtn.setContentAreaFilled(false);
			sortBtn.setOpaque(false);
			sortBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			sortBtn.setToolTipText("Rank planets by Shadbala score (High to Low)");
			sortBtn.addActionListener(e -> setSortByScore(!sortByScore));
			add(sortBtn);

			detailStrip = new ShadbalaDetailStrip();
			updateDetailStrip();

			ToolTipManager.sharedInstance().registerComponent(this);

			addMouseMotionListener(new MouseMotionAdapter() {
				@Override
				public void mouseMoved(MouseEvent e) {
					int prev = hoveredIndex;
					hoveredIndex = getRowAt(e.getPoint());
					setCursor(Cursor.getPredefinedCursor(hoveredIndex >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
					if (prev != hoveredIndex) {
						repaint();
					}
				}
			});
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					int idx = getRowAt(e.getPoint());
					if (idx >= 0 && idx < items.size()) {
						selectPlanet(items.get(idx).planet);
					}
				}

				@Override
				public void mouseExited(MouseEvent e) {
					if (hoveredIndex != -1) {
						hoveredIndex = -1;
						setCursor(Cursor.getDefaultCursor());
						repaint();
					}
				}
			});
		}

		public JPanel buildTabContainer() {
			JPanel inner = new JPanel(new BorderLayout(0, UIUtil.scalePx(8)));
			inner.setOpaque(false);
			inner.add(this, BorderLayout.NORTH);
			if (!items.isEmpty()) {
				inner.add(detailStrip, BorderLayout.CENTER);
			}
			return new ScrollableNorthPanel(inner);
		}

		public Planet getSelectedPlanet() {
			return selectedPlanet;
		}

		public void selectPlanet(Planet planet) {
			if (planet == null) return;
			this.selectedPlanet = planet;
			updateDetailStrip();
			repaint();
		}

		private void updateDetailStrip() {
			if (detailStrip == null || items.isEmpty()) return;
			ShadBalaBarView.PlanetBalaItem match = items.get(0);
			for (ShadBalaBarView.PlanetBalaItem item : items) {
				if (item.planet == selectedPlanet) {
					match = item;
					break;
				}
			}
			selectedPlanet = match.planet;
			detailStrip.update(shadBala, match);
		}

		public boolean isSortByScore() {
			return sortByScore;
		}

		public void setSortByScore(boolean sortByScore) {
			this.sortByScore = sortByScore;
			applySortOrder();
			hoveredIndex = -1;
			sortBtn.repaint();
			repaint();
		}

		public List<ShadBalaBarView.PlanetBalaItem> getItems() {
			return Collections.unmodifiableList(items);
		}

		private void applySortOrder() {
			if (sortByScore) {
				Collections.sort(items, (a, b) -> {
					int cmp = Double.compare(b.balaPercent, a.balaPercent);
					return cmp != 0 ? cmp : Integer.compare(a.planet.ordinal(), b.planet.ordinal());
				});
			} else {
				// Traditional astrological order: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn
				Collections.sort(items, Comparator.comparingInt(o -> o.planet.ordinal()));
			}
		}

		@Override
		public void doLayout() {
			super.doLayout();
			if (sortBtn != null) {
				int currentW = getWidth();
				if (currentW <= 0) currentW = UIUtil.scalePx(494);
				FontMetrics fm = sortBtn.getFontMetrics(sortBtn.getFont());
				int btnW = fm.stringWidth(sortBtn.getText()) + UIUtil.scalePx(16);
				int btnH = UIUtil.scalePx(19);
				int tx = trackX();
				int pw = pctWidth();
				int trackWidth = Math.max(UIUtil.scalePx(80), currentW - tx - pw);
				FontMetrics fmPct = getFontMetrics(UIUtil.getFont(Font.BOLD, 10));
				int pctCenterX = tx + trackWidth + UIUtil.scalePx(8) + fmPct.stringWidth("100.0%") / 2;
				int btnX = Math.max(0, Math.min(pctCenterX - btnW / 2, currentW - btnW));
				sortBtn.setBounds(btnX, UIUtil.scalePx(2), btnW, btnH);
			}
		}

		private int trackX() { return UIUtil.scalePx(TRACK_X); }
		private int pctWidth() { return UIUtil.scalePx(PCT_WIDTH); }
		private int startY() { return UIUtil.scalePx(START_Y); }
		private int rowHeight() { return UIUtil.scalePx(ROW_HEIGHT); }
		private int barHeight() { return UIUtil.scalePx(BAR_HEIGHT); }

		@Override
		public Dimension getPreferredSize() {
			int prefH = startY() + Math.max(1, items.size()) * rowHeight() + UIUtil.scalePx(8);
			return new Dimension(UIUtil.scalePx(420), prefH);
		}

		private int getRowAt(Point pt) {
			int sy = startY();
			int rh = rowHeight();
			if (pt.y >= sy && pt.y < sy + items.size() * rh) {
				return (pt.y - sy) / rh;
			}
			return -1;
		}

		@Override
		public String getToolTipText(MouseEvent e) {
			int index = getRowAt(e.getPoint());
			if (index >= 0 && index < items.size()) {
				return ShadBalaBarView.buildTooltipHtml(items.get(index));
			}
			return null;
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (items.isEmpty()) {
				g.setColor(Color.GRAY);
				g.setFont(UIUtil.getFont(Font.ITALIC, 11));
				g.drawString("Shadbala data calculated when chart is loaded", 130, 70);
				return;
			}

			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			int currentW = getWidth();
			if (currentW <= 0) currentW = UIUtil.scalePx(494);
			int tx = trackX();
			int pw = pctWidth();
			int sy = startY();
			int rh = rowHeight();
			int bh = barHeight();
			int trackWidth = Math.max(UIUtil.scalePx(80), currentW - tx - pw);

			// 100% reference line X & Y bounds
			int x100 = tx + (int) Math.round((100.0 / scaleMax) * trackWidth);
			int lineTop = sy - UIUtil.scalePx(2);
			int lineBottom = sy + items.size() * rh;

			Font labelFont = UIUtil.getFont(Font.BOLD, 10);
			Font pctFont = UIUtil.getFont(Font.BOLD, 10);
			FontMetrics fmLabel = g2.getFontMetrics(labelFont);

			for (int i = 0; i < items.size(); i++) {
				ShadBalaBarView.PlanetBalaItem item = items.get(i);
				int rowY = sy + i * rh;
				int barY = rowY + (rh - bh) / 2;

				// Selected or hover background highlight
				boolean isSel = (item.planet == selectedPlanet);
				if (isSel) {
					g2.setColor(new Color(219, 234, 254, 185));
					g2.fillRoundRect(2, rowY, currentW - 4, rh, 5, 5);
					g2.setColor(new Color(147, 180, 220));
					g2.drawRoundRect(2, rowY, currentW - 5, rh - 1, 5, 5);
				} else if (i == hoveredIndex) {
					g2.setColor(new Color(230, 240, 255, 120));
					g2.fillRoundRect(2, rowY, currentW - 4, rh, 5, 5);
				}

				// Planet Name (Right-aligned at tx - 6)
				g2.setFont(labelFont);
				if (item.planet == Planet.Moon) {
					g2.setColor(UIConsts.getChartMoonColor());
				} else {
					g2.setColor(UIConsts.getChartPlanetForeground());
				}
				String pName = item.planet.name();
				int nameW = fmLabel.stringWidth(pName);
				g2.drawString(pName, tx - UIUtil.scalePx(6) - nameW, barY + bh - UIUtil.scalePx(2));

				// Background gray track
				g2.setColor(new Color(238, 238, 240));
				g2.fillRoundRect(tx, barY, trackWidth, bh, 4, 4);

				// Colored horizontal bar
				int fillW = (int) Math.round((item.balaPercent / scaleMax) * trackWidth);
				fillW = Math.max(3, Math.min(fillW, trackWidth));

				Color barColor = ShadBalaBarView.getVedicPlanetColor(item.planet);
				g2.setColor(barColor);
				g2.fillRoundRect(tx, barY, fillW, bh, 4, 4);

				// Glossy top edge highlight
				g2.setColor(new Color(255, 255, 255, 45));
				g2.fillRect(tx + 1, barY + 1, fillW - 2, bh / 2);

				// Percentage label on the right
				g2.setFont(pctFont);
				boolean isStrong = item.balaPercent >= 100.0;
				g2.setColor(isStrong ? new Color(20, 130, 40) : new Color(200, 35, 35));
				String pctStr = pctFmt.format(item.balaPercent);
				g2.drawString(pctStr, tx + trackWidth + UIUtil.scalePx(8), barY + bh - UIUtil.scalePx(2));
			}

			ShadBalaBarView.drawMinGuideline(g2, x100, lineTop, lineBottom);

			g2.dispose();
		}
	}

	/** Compact 6-Bala breakdown strip rendered below the Shadbala bars for the selected planet. */
	private static class ShadbalaDetailStrip extends JPanel {
		private final JLabel headerTitle = new JLabel();
		private final JLabel headerHint = new JLabel("Click any planet bar to inspect");
		private final JLabel[] balaVals = new JLabel[6];
		private final JLabel resLabel = new JLabel();
		private final JLabel ishtaLabel = new JLabel();
		private final JLabel kashtaLabel = new JLabel();

		private final DecimalFormat valFmt = new DecimalFormat("0.00");
		private final DecimalFormat pctFmt = new DecimalFormat("0.0'%'");

		private static final ShadBala.Bala[] SIX_BALAS = {
			ShadBala.Bala.SthanaBala,
			ShadBala.Bala.DigBala,
			ShadBala.Bala.KalaBala,
			ShadBala.Bala.ChestaBala,
			ShadBala.Bala.DrikBala,
			ShadBala.Bala.NaisargikaBala
		};
		private static final String[] SIX_LABELS = {
			"Sthana", "Dig", "Kala", "Chesta", "Drik", "Naisargika"
		};

		ShadbalaDetailStrip() {
			setLayout(new BorderLayout(0, UIUtil.scalePx(8)));
			setOpaque(false);
			setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 213, 189)),
					BorderFactory.createEmptyBorder(UIUtil.scalePx(10), UIUtil.scalePx(4),
							UIUtil.scalePx(4), UIUtil.scalePx(4))));

			JPanel top = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
			top.setOpaque(false);
			headerTitle.setFont(UIUtil.getFont(Font.BOLD, 11));
			headerTitle.setForeground(new Color(27, 40, 56));
			headerHint.setFont(UIUtil.getFont(Font.PLAIN, 10));
			headerHint.setForeground(new Color(90, 102, 118));
			top.add(headerTitle, BorderLayout.WEST);
			top.add(headerHint, BorderLayout.EAST);
			add(top, BorderLayout.NORTH);

			JPanel grid = new JPanel(new java.awt.GridLayout(1, 6, UIUtil.scalePx(6), 0));
			grid.setOpaque(false);
			Font lblFont = UIUtil.getFont(Font.BOLD, 10);
			Font valFont = UIUtil.getFont(Font.BOLD, 11);
			for (int i = 0; i < 6; i++) {
				JPanel tile = new JPanel(new java.awt.GridLayout(2, 1, 0, UIUtil.scalePx(2)));
				tile.setBackground(new Color(249, 246, 238));
				tile.setBorder(BorderFactory.createCompoundBorder(
						BorderFactory.createLineBorder(new Color(229, 220, 201), 1),
						BorderFactory.createEmptyBorder(UIUtil.scalePx(5), UIUtil.scalePx(4),
								UIUtil.scalePx(5), UIUtil.scalePx(4))));
				JLabel lbl = new JLabel(SIX_LABELS[i], SwingConstants.CENTER);
				lbl.setFont(lblFont);
				lbl.setForeground(new Color(30, 78, 140));
				JLabel val = new JLabel("-", SwingConstants.CENTER);
				val.setFont(valFont);
				val.setForeground(new Color(31, 41, 55));
				balaVals[i] = val;
				tile.add(lbl);
				tile.add(val);
				grid.add(tile);
			}
			add(grid, BorderLayout.CENTER);

			JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, UIUtil.scalePx(16), 0));
			footer.setOpaque(false);
			Font footFont = UIUtil.getFont(Font.BOLD, 10);
			resLabel.setFont(footFont);
			resLabel.setForeground(new Color(55, 65, 81));
			ishtaLabel.setFont(footFont);
			ishtaLabel.setForeground(new Color(0, 100, 0));
			kashtaLabel.setFont(footFont);
			kashtaLabel.setForeground(new Color(178, 34, 34));
			footer.add(resLabel);
			footer.add(ishtaLabel);
			footer.add(kashtaLabel);
			add(footer, BorderLayout.SOUTH);
		}

		void update(ShadBala shadBala, ShadBalaBarView.PlanetBalaItem item) {
			if (shadBala == null || item == null) {
				return;
			}
			String rankStr = item.rank > 0 ? Roman.of(item.rank).toString() : "-";
			headerTitle.setText(item.planet.name() + " (Rank " + rankStr + ")  \u00B7  "
					+ pctFmt.format(item.balaPercent) + "  (" + valFmt.format(item.virupas)
					+ " Virupas / " + valFmt.format(item.rupa) + " Rupa  \u00B7  Req: "
					+ valFmt.format(item.minVirupas) + ")");

			for (int i = 0; i < 6; i++) {
				Double v = shadBala.getPlanetBala(SIX_BALAS[i], item.planet);
				balaVals[i].setText(v != null ? valFmt.format(v) : "-");
			}
			Double res = shadBala.getPlanetBala(ShadBala.Bala.ResidentialStrength, item.planet);
			resLabel.setText("Residential Strength: " + (res != null ? pctFmt.format(res) : "-"));
			ishtaLabel.setText("Ishta: " + valFmt.format(item.ishtaBala));
			kashtaLabel.setText("Kashta: " + valFmt.format(item.kashtaBala));
		}
	}

	// -------------------------------------------------------------------------
	// Unified 5-Column Table Panel Helper (Planet | Sign & Degree | Absolute | Nakshatra | Karaka)
	// -------------------------------------------------------------------------
	private JPanel buildUnifiedTablePanel(List<MapTableRow> rows,
			final Map<String, String> tooltips, final Map<String, String> copyTexts) {
		ListTableData<MapTableRow> tableData = new ListTableData<MapTableRow>(rows);
		DefaultColumnMetaData colMetaData = new DefaultColumnMetaData(
				AstrosoftTableColumn.Planet,
				AstrosoftTableColumn.Longitude,
				AstrosoftTableColumn.TotalLongitude,
				AstrosoftTableColumn.NakshathraPada,
				AstrosoftTableColumn.JaiminiKaraka);

		AstrosoftTableModel tableModel = new AstrosoftTableModel(tableData, colMetaData) {
			@Override
			public String getColumnName(int col) {
				boolean isTamil = AstroSoft.getPreferences() != null && AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
				switch (col) {
					case 0: return isTamil ? "கிரகம்" : "Planet";
					case 1: return isTamil ? "ராசி & பாகை" : "Sign & Degree";
					case 2: return isTamil ? "முழு பாகை (360°)" : "Absolute (360°)";
					case 3: return isTamil ? "நட்சத்திர பாதம்" : "Nakshatra & Pada";
					case 4: return isTamil ? "ஜைமினி காரகர்" : "Jaimini Karaka";
					default: return super.getColumnName(col);
				}
			}
		};

		AstrosoftTable table = new AstrosoftTable(tableModel, TableStyle.NONE) {
			@Override
			public String getToolTipText(MouseEvent event) {
				if (tooltips != null) {
					int row = rowAtPoint(event.getPoint());
					if (row >= 0 && row < tableData.getRowCount()) {
						MapTableRow r = tableData.getRow(row);
						Object pObj = r.getColumnData(AstrosoftTableColumn.Planet);
						if (pObj != null) {
							String tt = tooltips.get(pObj.toString());
							if (tt != null) return tt;
						}
					}
				}
				return super.getToolTipText(event);
			}
		};
		table.setOpaque(false);
		table.setRowHeight(21);
		table.setShowGrid(false);
		table.setShowHorizontalLines(true);
		table.setGridColor(new Color(243, 238, 226));
		ToolTipManager.sharedInstance().registerComponent(table);

		if (copyTexts != null) {
			MouseAdapter popupListener = new MouseAdapter() {
				@Override
				public void mousePressed(MouseEvent e) {
					if (e.isPopupTrigger()) {
						showPopup(e);
					}
				}

				@Override
				public void mouseReleased(MouseEvent e) {
					if (e.isPopupTrigger()) {
						showPopup(e);
					}
				}

				private void showPopup(MouseEvent e) {
					int row = table.rowAtPoint(e.getPoint());
					if (row >= 0 && row < tableData.getRowCount()) {
						table.setRowSelectionInterval(row, row);
						MapTableRow r = tableData.getRow(row);
						Object pObj = r.getColumnData(AstrosoftTableColumn.Planet);
						if (pObj != null) {
							final String textToCopy = copyTexts.get(pObj.toString());
							if (textToCopy != null) {
								JPopupMenu popup = new JPopupMenu();
								JMenuItem copyItem = new JMenuItem("Copy Planet Summary");
								copyItem.addActionListener(evt -> {
									StringSelection sel = new StringSelection(textToCopy);
									Toolkit.getDefaultToolkit().getSystemClipboard().setContents(sel, sel);
								});
								popup.add(copyItem);
								popup.show(e.getComponent(), e.getX(), e.getY());
							}
						}
					}
				}
			};
			table.addMouseListener(popupListener);
		}

		// Table Header Styling
		javax.swing.table.JTableHeader header = table.getTableHeader();
		header.setReorderingAllowed(false);
		header.setResizingAllowed(true);
		if (UIUtil.getUiScalePercent() <= 100) {
			header.setPreferredSize(new Dimension(header.getPreferredSize().width, 24));
		}
		header.setDefaultRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				l.setFont(UIUtil.getFont(Font.BOLD, 11));
				l.setForeground(new Color(120, 53, 15)); // Warm amber-brown
				l.setBackground(new Color(250, 245, 235)); // Light cream
				l.setBorder(javax.swing.BorderFactory.createCompoundBorder(
						javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(225, 218, 202)),
						javax.swing.BorderFactory.createEmptyBorder(2, 6, 2, 6)
				));
				l.setOpaque(true);
				return l;
			}
		});

		// Column Widths
		javax.swing.table.TableColumn pCol = table.getColumnModel().getColumn(0); // Planet
		javax.swing.table.TableColumn lCol = table.getColumnModel().getColumn(1); // Sign & Degree
		javax.swing.table.TableColumn aCol = table.getColumnModel().getColumn(2); // Absolute (360°)
		javax.swing.table.TableColumn nCol = table.getColumnModel().getColumn(3); // Nakshatra & Pada
		javax.swing.table.TableColumn kCol = table.getColumnModel().getColumn(4); // Jaimini Karaka

		pCol.setPreferredWidth(UIUtil.scalePx(115));
		pCol.setMinWidth(UIUtil.scalePx(95));
		pCol.setMaxWidth(UIUtil.scalePx(140));

		lCol.setPreferredWidth(UIUtil.scalePx(125));
		lCol.setMinWidth(UIUtil.scalePx(110));
		lCol.setMaxWidth(UIUtil.scalePx(155));

		aCol.setPreferredWidth(UIUtil.scalePx(110));
		aCol.setMinWidth(UIUtil.scalePx(90));
		aCol.setMaxWidth(UIUtil.scalePx(135));

		nCol.setPreferredWidth(UIUtil.scalePx(145));
		nCol.setMinWidth(UIUtil.scalePx(120));
		nCol.setMaxWidth(UIUtil.scalePx(185));

		kCol.setPreferredWidth(UIUtil.scalePx(140));
		kCol.setMinWidth(UIUtil.scalePx(115));
		kCol.setMaxWidth(UIUtil.scalePx(185));

		UIUtil.scaleTableRowHeight(table, 21, 24);
		if (UIUtil.getUiScalePercent() > 100) {
			table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
		}

		// Col 0: Planet Renderer
		pCol.setCellRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				Component comp = super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				comp.setFont(UIUtil.getFont(Font.BOLD, 11));
				String text = (val != null) ? val.toString() : "";
				if (text.startsWith("Ascendant") || text.equals("As") || text.startsWith("லக்னம்")) {
					comp.setForeground(UIConsts.getChartAscendantColor());
				} else if (text.startsWith("Moon") || text.startsWith("சந்")) {
					comp.setForeground(UIConsts.getChartMoonColor());
				} else {
					comp.setForeground(UIConsts.getChartPlanetForeground());
				}
				setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 4));
				setOpaque(false);
				return comp;
			}
		});

		// Col 1: Sign & Degree Renderer
		lCol.setCellRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				Component comp = super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				comp.setFont(UIUtil.getFont(Font.BOLD, 11));
				comp.setForeground(UIConsts.TEXT_DARK_NAVY);
				setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 4));
				setOpaque(false);
				return comp;
			}
		});

		// Col 2: Absolute (360°) Renderer
		aCol.setCellRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				Component comp = super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				comp.setFont(UIUtil.getFont(Font.PLAIN, 11));
				comp.setForeground(new Color(95, 105, 120));
				setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 4));
				setOpaque(false);
				return comp;
			}
		});

		// Col 3: Nakshatra & Pada Renderer
		nCol.setCellRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				Component comp = super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				comp.setFont(UIUtil.getFont(Font.PLAIN, 11));
				comp.setForeground(new Color(55, 65, 81));
				setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 4));
				setOpaque(false);
				return comp;
			}
		});

		// Col 4: Jaimini Karaka Renderer
		kCol.setCellRenderer(new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int r, int c) {
				Component comp = super.getTableCellRendererComponent(t, val, isSel, hasFoc, r, c);
				comp.setFont(UIUtil.getFont(Font.PLAIN, 11));
				String text = (val != null) ? val.toString() : "";
				if ("──".equals(text) || "—".equals(text) || text.isEmpty()) {
					comp.setForeground(new Color(165, 175, 185));
				} else {
					comp.setForeground(new Color(146, 64, 14));
				}
				setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 6, 0, 4));
				setOpaque(false);
				return comp;
			}
		});

		overviewTables.add(table);

		JPanel container = new JPanel(new BorderLayout());
		container.setOpaque(false);
		container.setBorder(javax.swing.BorderFactory.createCompoundBorder(
				javax.swing.BorderFactory.createLineBorder(new Color(225, 218, 202), 1),
				javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0)
		));
		container.add(header, BorderLayout.NORTH);
		container.add(table, BorderLayout.CENTER);

		return container;
	}

	// -------------------------------------------------------------------------
	// Subtle Rounded Pill Tabs Header Component
	// -------------------------------------------------------------------------
	private static void paintPillButton(Graphics g, JButton btn, boolean isSelected) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		boolean isHover = btn.getModel().isRollover();

		int w = btn.getWidth();
		int h = btn.getHeight();
		int arc = UIUtil.scalePx(12);

		Color textColor;
		if (isSelected) {
			g2.setColor(new Color(44, 82, 130));
			g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
			g2.setColor(new Color(30, 60, 95));
			g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
			textColor = Color.WHITE;
		} else if (isHover) {
			g2.setColor(new Color(228, 238, 250));
			g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
			g2.setColor(new Color(110, 140, 175));
			g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
			textColor = new Color(25, 45, 75);
		} else {
			g2.setColor(Color.WHITE);
			g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
			g2.setColor(new Color(145, 165, 188));
			g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
			textColor = new Color(30, 50, 80);
		}

		FontMetrics fm = g2.getFontMetrics(btn.getFont());
		int textW = fm.stringWidth(btn.getText());
		int textX = (w - textW) / 2;
		int textY = (h + fm.getAscent() - fm.getDescent()) / 2;

		g2.setColor(textColor);
		g2.setFont(btn.getFont());
		g2.drawString(btn.getText(), textX, textY);
		g2.dispose();
	}

	private class PillTabBar extends JPanel {
		private final String[] tabs = {"Overview", "Shadbala"};
		private int selectedTab = 0;
		private final Consumer<Integer> onTabSelected;
		private final List<JButton> buttons = new ArrayList<JButton>();

		public PillTabBar(Consumer<Integer> onTabSelected) {
			this.onTabSelected = onTabSelected;
			setLayout(new FlowLayout(FlowLayout.CENTER, UIUtil.scalePx(4), 0));
			setOpaque(false);

			for (int i = 0; i < tabs.length; i++) {
				final int idx = i;
				JButton btn = new JButton(tabs[i]) {
					@Override
					protected void paintComponent(Graphics g) {
						paintPillButton(g, this, idx == selectedTab);
					}
				};

				btn.setFont(UIUtil.getFont(Font.BOLD, 10));
				btn.setMargin(new java.awt.Insets(0, 0, 0, 0));
				btn.setFocusPainted(false);
				btn.setBorderPainted(false);
				btn.setContentAreaFilled(false);
				btn.setOpaque(false);
				btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				FontMetrics fm = btn.getFontMetrics(btn.getFont());
				int textW = fm.stringWidth(tabs[i]);
				btn.setPreferredSize(new Dimension(textW + UIUtil.scalePx(16), UIUtil.scalePx(22)));

				btn.addActionListener(e -> {
					selectedTab = idx;
					for (JButton b : buttons) {
						b.repaint();
					}
					if (onTabSelected != null) {
						onTabSelected.accept(idx);
					}
				});

				buttons.add(btn);
				add(btn);
			}
		}

		public void selectTab(int idx) {
			if (idx >= 0 && idx < buttons.size()) {
				selectedTab = idx;
				for (JButton b : buttons) {
					b.repaint();
				}
				if (onTabSelected != null) {
					onTabSelected.accept(idx);
				}
			}
		}

		public int getSelectedTab() {
			return selectedTab;
		}
	}

	public int getSelectedTab() {
		return (pillBar != null) ? pillBar.getSelectedTab() : 0;
	}

	public void setSelectedTab(int tabIndex) {
		if (pillBar != null) {
			pillBar.selectTab(tabIndex);
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		int currentW = getWidth();
		if (currentW <= 0) currentW = CARD_WIDTH;
		int currentH = getHeight();
		if (currentH <= 0) currentH = CARD_HEIGHT;

		int arc = 12;
		int gap = 8;

		int boxLeft = 2;
		int boxRight = currentW - 4;
		int boxTop = 12;
		int boxBottom = currentH - 5;

		// Card background
		g2.setColor(UIConsts.getChartBackground());
		g2.fillRoundRect(boxLeft, boxTop, boxRight - boxLeft, boxBottom - boxTop, arc, arc);

		title.setForeground(UIConsts.getChartPlanetForeground());

		FontMetrics fm = title.getFontMetrics(title.getFont());
		int textW = fm.stringWidth(title.getText());
		int textX = 20;

		Path2D p = new Path2D.Double();
		// Top-left corner to title cutout
		p.moveTo(boxLeft + arc, boxTop);
		p.lineTo(Math.max(boxLeft + arc, textX - gap), boxTop);

		// Top line from title cutout to right corner
		p.moveTo(textX + textW + gap, boxTop);
		p.lineTo(boxRight - arc, boxTop);

		// Top-right rounded corner
		p.quadTo(boxRight, boxTop, boxRight, boxTop + arc);

		// Right vertical border
		p.lineTo(boxRight, boxBottom - arc);

		// Bottom-right rounded corner
		p.quadTo(boxRight, boxBottom, boxRight - arc, boxBottom);

		// Bottom horizontal border
		p.lineTo(boxLeft + arc, boxBottom);

		// Bottom-left rounded corner
		p.quadTo(boxLeft, boxBottom, boxLeft, boxBottom - arc);

		// Left vertical border
		p.lineTo(boxLeft, boxTop + arc);

		// Top-left rounded corner
		p.quadTo(boxLeft, boxTop, boxLeft + arc, boxTop);

		g2.setColor(UIConsts.getChartBorderColor());
		g2.setStroke(new BasicStroke(1.5f));
		g2.draw(p);

		// Subtle bottom-center grip handle indicating vertical resizability (docked card only)
		if (!floatingMode) {
			int gripW = 40;
			int gripX = (currentW - gripW) / 2;
			int gripY = boxBottom - 2;
			g2.setColor(new Color(160, 180, 205));
			g2.fillRoundRect(gripX, gripY - 1, gripW, 3, 2, 2);
		}

		g2.dispose();
	}
}
