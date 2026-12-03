package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.Panchang;
import app.astrosoft.core.MyMuhurta;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.CalendarChooser;
import app.astrosoft.ui.comp.CalendarSpinner;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.comp.DateListener;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.TableData;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.ui.dlg.MuhurtaProfileDialog;
import app.astrosoft.ui.dlg.OptionDialog;
import app.astrosoft.consts.Varga;
import java.util.EnumMap;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import java.awt.Color;
import java.awt.Font;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import app.astrosoft.ui.comp.modern.ModernButton;
import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

public class MyMuhurtaView extends AstrosoftView {

    private static final Dimension viewSize = new Dimension(1500, 700);
    private static final Dimension chartSize = new Dimension(348, 296);
    private static final Dimension compactChartSize = new Dimension(272, 200);
    private static final int MIN_CHART_W = 256;
    private static final int MIN_CHART_H = 188;
    
    private static final int KeyColWidth = 140;
    private static final int ValueColWidth = 260;

    private static final java.awt.Color SCREEN_BG = new java.awt.Color(240, 242, 245);
    private static final java.awt.Color PANEL_BORDER_CLR = new java.awt.Color(176, 196, 222);
    private static final java.awt.Color SUB_BORDER_CLR = new java.awt.Color(208, 219, 229);
    private static final java.awt.Color KEY_TEXT_CLR = new java.awt.Color(10, 61, 98);
    private static final java.awt.Color VAL_TEXT_CLR = new java.awt.Color(17, 17, 17);
    private static final java.awt.Color BTN_BG = new java.awt.Color(232, 237, 245);
    private static final java.awt.Color BTN_ARMED_BG = new java.awt.Color(212, 222, 238);
    private static final java.awt.Color BTN_BORDER_CLR = new java.awt.Color(122, 155, 194);
    private static final java.awt.Color BTN_TEXT_CLR = new java.awt.Color(26, 59, 92);
    private static final java.awt.Color SPLIT_BG_CLR = new java.awt.Color(219, 227, 237);
    private static final java.awt.Color SPLIT_DOT_CLR = new java.awt.Color(112, 136, 168);
    
    private java.util.Date selectedDate = new java.util.Date();
    private java.util.Date selectedTime = new java.util.Date();
    private app.astrosoft.beans.Place selectedPlace = app.astrosoft.ui.AstroSoft.getPreferences().getPlace();
    private MuhurtaProfile person1Profile;
    private MuhurtaProfile person2Profile;
    private MuhurtaDocument document = new MuhurtaDocument();
    private javax.swing.JButton person1Btn, person2Btn;
    private javax.swing.JScrollPane chartScrollPane;
    private Dimension currentChartDim = chartSize;
    
    private enum UiMode {
        New,
        Old
    }

    private JPanel summaryInspectorPanel;
    private java.awt.CardLayout leftCardLayout;
    private JPanel leftCardPanel;
    private boolean oldLeftCardCreated = false;
    private app.astrosoft.ui.table.AstrosoftTableModel legacyTableModel;
    private app.astrosoft.ui.table.AstrosoftTable legacyTable;
    private UiMode uiMode = UiMode.New;
    private ModernButton uiNewBtn;
    private ModernButton uiOldBtn;
    private JPanel chartsPanel;
    private JPanel chartControlStrip;
    private JPanel chartControls;
    private JPanel chartContainer;
    private JPanel flyoutHost;
    private javax.swing.JSplitPane centerSplitPane;
    private int savedSplitLocation = -1;
    private boolean updatingSplitLayout = false;
    private app.astrosoft.core.MyMuhurta lastMuhurta;
    private app.astrosoft.ui.comp.BalamCalendarPanel balamFlyout;
    private app.astrosoft.ui.comp.LegacyBalamCalendarPanel legacyBalamFlyout;
    private javax.swing.JButton balamBtn;
    private app.astrosoft.core.BalamFilterMode selectedEventRule = app.astrosoft.core.BalamFilterMode.NONE;

    public app.astrosoft.ui.comp.BalamCalendarPanel getBalamPanel() {
        return balamFlyout;
    }

    private boolean isBalamOpen() {
        return balamFlyout != null || legacyBalamFlyout != null;
    }
    
    private void toggleBalamFlyout() {
        if (!isBalamOpen()) {
            showBalamFlyout();
        } else {
            hideBalamFlyout();
        }
    }

    private void showBalamFlyout() {
        if (isBalamOpen()) {
            return;
        }
        JPanel flyoutPanel;
        if (uiMode == UiMode.Old) {
            legacyBalamFlyout = new app.astrosoft.ui.comp.LegacyBalamCalendarPanel(
                getOrCreateMuhurta(), (startInstant, endInstant) -> applyCalendarDate(startInstant, endInstant),
                person1Profile, person2Profile);
            legacyBalamFlyout.setPeople(person1Profile, person2Profile);
            flyoutPanel = legacyBalamFlyout;
        } else {
            balamFlyout = new app.astrosoft.ui.comp.BalamCalendarPanel(
                getOrCreateMuhurta(), (startInstant, endInstant) -> applyCalendarDate(startInstant, endInstant),
                person1Profile, person2Profile);
            balamFlyout.setPeople(person1Profile, person2Profile);
            balamFlyout.setFilterMode(selectedEventRule);
            balamFlyout.setFilterModeChangeListener(mode -> {
                selectedEventRule = mode != null ? mode : app.astrosoft.core.BalamFilterMode.NONE;
                notifyDocumentModified();
            });
            flyoutPanel = balamFlyout;
        }
        balamBtn.setText("Hide Balam Calendar");

        int targetLoc = savedSplitLocation > 0 ? savedSplitLocation : getPreferredTopSplitHeight(compactChartSize.height);
        updatingSplitLayout = true;
        try {
            flyoutHost.removeAll();
            refreshCharts(getOrCreateMuhurta());
            centerSplitPane = createCenterSplitPane(chartContainer, flyoutPanel);
            flyoutHost.add(centerSplitPane, BorderLayout.CENTER);
            centerSplitPane.setDividerLocation(targetLoc);
        } finally {
            updatingSplitLayout = false;
        }
        flyoutHost.revalidate();
        flyoutHost.repaint();
    }

    private void hideBalamFlyout() {
        if (isBalamOpen()) {
            if (centerSplitPane != null && centerSplitPane.getDividerLocation() > 0) {
                savedSplitLocation = centerSplitPane.getDividerLocation();
            }
            flyoutHost.removeAll();
            balamFlyout = null;
            legacyBalamFlyout = null;
            centerSplitPane = null;
            flyoutHost.add(chartContainer, BorderLayout.NORTH);
            balamBtn.setText("Show Balam Calendar");
            refreshCharts(getOrCreateMuhurta());
            flyoutHost.revalidate();
            flyoutHost.repaint();
        }
    }

    private int getPreferredTopSplitHeight(int targetChartH) {
        int toolbarH = 46;
        int controlH = chartControlStrip != null && chartControlStrip.isVisible() ? 32 : 4;
        return toolbarH + targetChartH + 18 + controlH;
    }

    private javax.swing.JSplitPane createCenterSplitPane(JPanel topComp, JPanel bottomComp) {
        topComp.setMinimumSize(new Dimension(MIN_CHART_W + 20, getPreferredTopSplitHeight(MIN_CHART_H)));
        bottomComp.setMinimumSize(new Dimension(320, 180));

        javax.swing.JSplitPane sp = new javax.swing.JSplitPane(javax.swing.JSplitPane.VERTICAL_SPLIT, true, topComp, bottomComp);
        sp.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            protected Component createDefaultNonContinuousLayoutDivider() {
                JPanel p = new JPanel();
                p.setOpaque(false);
                return p;
            }
            @Override
            public void finishedPaintingChildren(javax.swing.JSplitPane jc, java.awt.Graphics g) {
                // Never paint the dark non-continuous ghost divider bar
            }
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(java.awt.Graphics g) {
                        int w = getWidth();
                        int h = getHeight();
                        g.setColor(SPLIT_BG_CLR);
                        g.fillRect(0, 0, w, h);
                        g.setColor(PANEL_BORDER_CLR);
                        g.drawLine(0, 0, w, 0);
                        g.drawLine(0, h - 1, w, h - 1);
                        g.setColor(SPLIT_DOT_CLR);
                        int cy = h / 2;
                        int cx = w / 2;
                        for (int dx = -12; dx <= 12; dx += 6) {
                            g.fillOval(cx + dx - 1, cy - 1, 3, 3);
                        }
                    }
                };
            }
        });
        sp.setContinuousLayout(true);
        sp.setOneTouchExpandable(false);
        sp.setResizeWeight(0.0);
        sp.setDividerSize(8);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setBackground(SCREEN_BG);
        sp.setToolTipText("Drag divider to adjust Charts and Balam Calendar height");

        sp.addPropertyChangeListener(javax.swing.JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            if (updatingSplitLayout || !isBalamOpen()) return;
            int loc = sp.getDividerLocation();
            if (loc > 0) {
                savedSplitLocation = loc;
                Dimension desired = computeEffectiveChartSize(loc);
                if (Math.abs(desired.width - currentChartDim.width) >= 8 || Math.abs(desired.height - currentChartDim.height) >= 8) {
                    updatingSplitLayout = true;
                    try {
                        refreshCharts(getOrCreateMuhurta());
                    } finally {
                        updatingSplitLayout = false;
                    }
                } else {
                    resizeChartViewport();
                }
            }
        });
        return sp;
    }

    public MyMuhurtaView(Point loc, Horoscope userHoroscope) {
        this(loc, userHoroscope != null ? new MuhurtaProfile(userHoroscope) : null);
    }

    public MyMuhurtaView(Point loc, MuhurtaProfile userProfile) {
        super(viewSize, loc);
        // Person selection is always explicit, independent of the main-screen chart.
        this.setBackground(SCREEN_BG);

        final JPanel mainPanel = new JPanel(new BorderLayout(14, 10));
        mainPanel.setBackground(SCREEN_BG);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        
        chartsPanel = new JPanel(new java.awt.GridLayout(1, 0, 10, 8));
        chartsPanel.setBackground(java.awt.Color.WHITE);
        
        mainPanel.add(createTablePanel(), BorderLayout.WEST);
        chartsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 8));
        chartScrollPane = new javax.swing.JScrollPane(chartsPanel);
        chartScrollPane.setBackground(java.awt.Color.WHITE);
        chartScrollPane.getViewport().setBackground(java.awt.Color.WHITE);
        chartScrollPane.setBorder(javax.swing.BorderFactory.createLineBorder(SUB_BORDER_CLR, 1));
        
        final JPanel scrollWrapper = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        scrollWrapper.setOpaque(false);
        scrollWrapper.add(chartScrollPane);
        JPanel chartArea = new JPanel(new BorderLayout(0, 3));
        chartArea.setOpaque(false);
        JPanel toolbarHost = new JPanel(new BorderLayout());
        toolbarHost.setOpaque(false);
        toolbarHost.add(createPeopleToolbar(), BorderLayout.WEST);
        chartArea.add(toolbarHost, BorderLayout.NORTH);
        chartArea.add(scrollWrapper, BorderLayout.CENTER);
        // Outside the chart viewport border, aligned with the first (Muhurta) chart.
        chartControlStrip = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        chartControlStrip.setOpaque(false);
        chartControlStrip.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        chartControls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 1));
        chartControls.setOpaque(false);
        chartControls.setPreferredSize(new Dimension(chartSize.width, 30));
        chartControls.add(balamBtn);
        chartArea.add(chartControlStrip, BorderLayout.SOUTH);
        chartControlStrip.add(chartControls);

        flyoutHost = new JPanel(new BorderLayout(0, 8));
        flyoutHost.setOpaque(false);
        chartContainer = new JPanel(new BorderLayout());
        chartContainer.setOpaque(false);
        chartContainer.add(chartArea, BorderLayout.CENTER);
        flyoutHost.add(chartContainer, BorderLayout.NORTH);
        mainPanel.add(flyoutHost, BorderLayout.CENTER);
        
        java.awt.event.ComponentAdapter resizeHandler = new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                Dimension desired = computeEffectiveChartSize(centerSplitPane != null ? centerSplitPane.getDividerLocation() : -1);
                if (!desired.equals(currentChartDim)) {
                    refreshCharts(getOrCreateMuhurta());
                } else {
                    resizeChartViewport();
                }
                scrollWrapper.revalidate();
            }
        };
        MyMuhurtaView.this.addComponentListener(resizeHandler);
        flyoutHost.addComponentListener(resizeHandler);
        
        selectedDate = new java.util.Date();
        selectedTime = selectedDate;
        selectedPlace = AstroSoft.getPreferences().getPlace();
        
                // Ensure the content inside mainPanel stays left-aligned relative to itself,
        // but the mainPanel as a whole gets perfectly centered!
        this.removeAll();
        this.setLayout(new java.awt.BorderLayout());

        this.add(createModeStrip(), BorderLayout.NORTH);
        this.add(mainPanel, BorderLayout.CENTER);
        
        // Initial setup
        updateView();
    }
    
    private app.astrosoft.core.MyMuhurta createMuhurta() {
        lastMuhurta = new app.astrosoft.core.MyMuhurta(selectedDate, selectedTime, selectedPlace, person1Profile != null ? person1Profile : person2Profile);
        return lastMuhurta;
    }

    public app.astrosoft.core.MyMuhurta getOrCreateMuhurta() {
        return lastMuhurta != null ? lastMuhurta : createMuhurta();
    }

    public MuhurtaDocument getDocument() {
        syncToDocument();
        return document;
    }

    public void loadDocument(MuhurtaDocument doc) {
        if (doc == null) return;
        this.document = doc;
        if (doc.getDate() != null) {
            this.selectedDate = doc.getDate();
        }
        if (doc.getTime() != null) {
            this.selectedTime = doc.getTime();
        }
        if (doc.getPlace() != null) {
            this.selectedPlace = doc.getPlace();
        }
        this.person1Profile = doc.getPerson1();
        this.person2Profile = doc.getPerson2();
        this.selectedEventRule = doc.getEventRule();
        if (balamFlyout != null) {
            balamFlyout.setFilterMode(this.selectedEventRule);
        }
        updateView();
    }

    private void syncToDocument() {
        if (document == null) {
            document = new MuhurtaDocument();
        }
        document.setDate(selectedDate);
        document.setTime(selectedTime);
        document.setPlace(selectedPlace);
        document.setPerson1(person1Profile);
        document.setPerson2(person2Profile);
        document.setEventRule(selectedEventRule);
    }

    private void notifyDocumentModified() {
        syncToDocument();
        if (document != null) {
            document.setModified(true);
        }
        AstroSoft as = AstroSoft.getInstance();
        if (as != null) {
            as.onDocumentModified();
        }
    }

    private void applyCalendarDate(java.util.Date chosenInstant, java.util.Date endInstant) {
        selectedDate = new java.util.Date(chosenInstant.getTime());
        selectedTime = selectedDate;
        notifyDocumentModified();
        updateView(true);
    }

    private void updateView() {
        updateView(true);
    }

    private void updateView(boolean refreshCalendar) {
        app.astrosoft.core.MyMuhurta muhurta = createMuhurta();
        app.astrosoft.ui.table.TableData<MapTableRow> tableData = muhurta.getTableData();

        populateSummaryInspector(tableData);
        if (oldLeftCardCreated && legacyTableModel != null) {
            legacyTableModel.updateData(tableData);
            applyLegacyRowHeights();
        }
        boolean hasPeople = person1Profile != null || person2Profile != null;
        balamBtn.setEnabled(hasPeople);
        balamBtn.setVisible(hasPeople);
        chartControlStrip.setVisible(hasPeople);
        balamBtn.setToolTipText(hasPeople ? "Show personal Balam calendar" : "Select Person 1 or Person 2 to view personal Balam");
        if (!hasPeople) hideBalamFlyout();
        updatePeopleButtons();

        refreshCharts(muhurta);
        if (refreshCalendar) {
            if (balamFlyout != null) {
                balamFlyout.setPeople(person1Profile, person2Profile);
                balamFlyout.setContext(muhurta);
            } else if (legacyBalamFlyout != null) {
                legacyBalamFlyout.setPeople(person1Profile, person2Profile);
                legacyBalamFlyout.setContext(muhurta);
            }
        }
    }

    private static Color blendColor(Color a, Color b, float bRatio) {
        float aRatio = 1f - bRatio;
        return new Color(
            Math.round(a.getRed() * aRatio + b.getRed() * bRatio),
            Math.round(a.getGreen() * aRatio + b.getGreen() * bRatio),
            Math.round(a.getBlue() * aRatio + b.getBlue() * bRatio)
        );
    }

    private void populateSummaryInspector(TableData<MapTableRow> data) {
        if (summaryInspectorPanel == null || data == null) {
            return;
        }
        summaryInspectorPanel.removeAll();

        final UIConsts.ChartTheme theme = UIConsts.getChartTheme();
        final Color cardBg = theme.getBackground();
        final Color borderClr = theme.getBorderColor();
        final Color dividerClr = blendColor(borderClr, Color.WHITE, 0.72f);
        final Color keyFg = new Color(100, 116, 139);
        final Color titleFg = theme.getLabelColor();
        final Color accentFg = theme.getPrimaryAccentColor();

        String evName = null, evDate = null, evTime = null, evLoc = null;
        String sunrise = null, sunset = null, dayStr = null;
        List<String[]> panchangaRows = new ArrayList<>();
        List<String[]> timingRows = new ArrayList<>();
        List<String[]> balamRows = new ArrayList<>();

        String nameKey = DisplayStrings.NAME_STR.toString();
        String dateKey = DisplayStrings.DATE_STR.toString();
        String riseKey = DisplayStrings.SUNRISE_STR.toString();
        String setKey = DisplayStrings.SUNSET_STR.toString();
        String dayKey = DisplayStrings.DAY_STR.toString();

        for (int i = 0; i < data.getRowCount(); i++) {
            MapTableRow row = data.getRow(i);
            Object kObj = row.getColumnData(AstrosoftTableColumn.Key);
            Object vObj = row.getColumnData(AstrosoftTableColumn.Value);
            String k = kObj != null ? kObj.toString() : "";
            String v = vObj != null ? vObj.toString() : "";

            if (k.equals(nameKey)) {
                evName = v;
            } else if (k.equals(dateKey)) {
                evDate = v;
            } else if (k.equals("Time") || k.equals("\u0BA8\u0BC7\u0BB0\u0BAE\u0BCD")) {
                evTime = v;
            } else if (k.equals("Location") || k.equals("\u0B87\u0B9F\u0BAE\u0BCD")) {
                evLoc = v;
            } else if (k.equals(riseKey)) {
                sunrise = v;
            } else if (k.equals(setKey)) {
                sunset = v;
            } else if (k.equals(dayKey)) {
                dayStr = v;
            } else if (k.contains("Subha Hora") || k.contains(DisplayStrings.AUS_TIME_STR.toString())
                    || k.contains("Abhijit") || k.contains("Brahma")
                    || k.contains("Rahu") || k.contains("Yama")) {
                timingRows.add(new String[] { k, v });
            } else if (k.equals("Tara Balam") || k.equals("Chandra Balam")) {
                balamRows.add(new String[] { k, v });
            } else {
                panchangaRows.add(new String[] { k, v });
            }
        }

        // 1. Event & Sun Header Card
        JPanel eventCard = new JPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(cardBg);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(borderClr);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        eventCard.setOpaque(false);
        eventCard.setLayout(new BoxLayout(eventCard, BoxLayout.Y_AXIS));
        eventCard.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        eventCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel nameLbl = new JLabel(DisplayStrings.NAME_STR.toString() + ": " + (evName != null && !evName.isEmpty() ? evName : "Muhurta"));
        nameLbl.setFont(UIUtil.getFont(Font.BOLD, 13));
        nameLbl.setForeground(titleFg);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        eventCard.add(nameLbl);

        String timePart = "";
        String tzPart = "";
        if (evTime != null && !evTime.isEmpty()) {
            int commaIdx = evTime.indexOf(',');
            if (commaIdx >= 0) {
                timePart = evTime.substring(0, commaIdx).trim();
                tzPart = evTime.substring(commaIdx + 1).trim();
            } else {
                timePart = evTime.trim();
            }
        }
        String dayTimeVal = (evDate != null ? evDate : "")
            + (!timePart.isEmpty() ? " \u00B7 " + timePart : "")
            + (dayStr != null && !dayStr.isEmpty() ? " (" + dayStr + ")" : "");

        JPanel metaGrid = new JPanel(new java.awt.GridBagLayout());
        metaGrid.setOpaque(false);
        metaGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        metaGrid.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        addEventMetaRow(metaGrid, 0, "Date/Time:", dayTimeVal, keyFg);
        if (!tzPart.isEmpty()) {
            addEventMetaRow(metaGrid, 1, "Time zone:", tzPart, keyFg);
        }
        if (evLoc != null && !evLoc.isEmpty()) {
            addEventMetaRow(metaGrid, 2, "Location:", evLoc, keyFg);
        }
        eventCard.add(metaGrid);

        if ((sunrise != null && !sunrise.isEmpty()) || (sunset != null && !sunset.isEmpty())) {
            JPanel sunRow = new JPanel(new BorderLayout(8, 0));
            sunRow.setOpaque(false);
            sunRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            sunRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(7, 0, 0, 0),
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, dividerClr),
                    BorderFactory.createEmptyBorder(5, 0, 0, 0)
                )
            ));
            JLabel riseLbl = new JLabel((riseKey + ": ") + (sunrise != null ? sunrise : "-"));
            riseLbl.setFont(UIUtil.getFont(Font.BOLD, 11));
            riseLbl.setForeground(titleFg);
            JLabel setLbl = new JLabel((setKey + ": ") + (sunset != null ? sunset : "-"));
            setLbl.setFont(UIUtil.getFont(Font.BOLD, 11));
            setLbl.setForeground(titleFg);
            sunRow.add(riseLbl, BorderLayout.WEST);
            sunRow.add(setLbl, BorderLayout.EAST);
            eventCard.add(sunRow);
        }
        eventCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, eventCard.getPreferredSize().height + 16));
        summaryInspectorPanel.add(eventCard);

        // 2. Panchanga Section
        addInspectorSection(summaryInspectorPanel, "PANCHANGA", panchangaRows, accentFg, keyFg, dividerClr, timingRows.isEmpty() && balamRows.isEmpty());

        // 3. Timings Section
        addInspectorSection(summaryInspectorPanel, "MUHURTA & TIMINGS", timingRows, accentFg, keyFg, dividerClr, balamRows.isEmpty());

        // 4. Personal Balam Section
        if (!balamRows.isEmpty()) {
            addInspectorSection(summaryInspectorPanel, "PERSONAL BALAM", balamRows, accentFg, keyFg, dividerClr, true);
        }

        summaryInspectorPanel.revalidate();
        summaryInspectorPanel.repaint();
    }

    private static void addEventMetaRow(JPanel grid, int rowIdx, String key, String val, Color keyFg) {
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridy = rowIdx;
        c.anchor = java.awt.GridBagConstraints.NORTHWEST;
        c.insets = new java.awt.Insets(1, 0, 1, 8);

        JLabel kLbl = new JLabel(key);
        kLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
        kLbl.setForeground(keyFg);
        kLbl.setPreferredSize(new Dimension(UIUtil.scalePx(76), UIUtil.scalePx(16)));
        c.gridx = 0;
        c.weightx = 0.0;
        c.fill = java.awt.GridBagConstraints.NONE;
        grid.add(kLbl, c);

        JLabel vLbl = new JLabel(val);
        vLbl.setFont(UIUtil.getFont(Font.BOLD, 11));
        vLbl.setForeground(VAL_TEXT_CLR);
        c.gridx = 1;
        c.weightx = 1.0;
        c.fill = java.awt.GridBagConstraints.HORIZONTAL;
        grid.add(vLbl, c);
    }

    private void addInspectorSection(JPanel parent, String title, List<String[]> rows,
            Color accentFg, Color keyFg, Color dividerClr, boolean isLastSection) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        JLabel secLbl = new JLabel(title);
        secLbl.setFont(UIUtil.getFont(Font.BOLD, 10));
        secLbl.setForeground(accentFg);
        secLbl.setBorder(BorderFactory.createEmptyBorder(10, 2, 3, 2));
        secLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(secLbl);

        final Font keyFont = UIUtil.getFont(Font.PLAIN, 11);
        final Font valFont = UIUtil.getFont(Font.BOLD, 11);

        for (int idx = 0; idx < rows.size(); idx++) {
            String[] kv = rows.get(idx);
            boolean isLastRow = isLastSection && idx == rows.size() - 1;
            String key = kv[0];
            String rawVal = kv[1];
            String formatted = formatMultiLineValue(key, rawVal, 230);
            if (!valFont.canDisplay('\u2192') && formatted.indexOf('\u2192') >= 0) {
                formatted = formatted.replace("\u2192", "->");
            }
            boolean inauspicious = key.contains("Rahu") || key.contains("Yama");
            Color valFg = inauspicious ? new Color(180, 83, 9) : VAL_TEXT_CLR;

            JPanel rowPanel = new JPanel(new BorderLayout(10, 0));
            rowPanel.setOpaque(false);
            rowPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            rowPanel.setBorder(isLastRow
                ? BorderFactory.createEmptyBorder(4, 2, 2, 2)
                : BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, dividerClr),
                    BorderFactory.createEmptyBorder(4, 2, 4, 2)
                ));
            String help = app.astrosoft.core.PanchangTransitionHelp.forRow(key);
            if (help != null) {
                rowPanel.setToolTipText(help);
            }

            JLabel kLbl = new JLabel(key);
            kLbl.setFont(keyFont);
            kLbl.setForeground(keyFg);
            kLbl.setVerticalAlignment(javax.swing.SwingConstants.TOP);
            kLbl.setPreferredSize(new Dimension(UIUtil.scalePx(128), kLbl.getPreferredSize().height));
            rowPanel.add(kLbl, BorderLayout.WEST);

            if (formatted.indexOf('\n') >= 0) {
                javax.swing.JTextArea vArea = new javax.swing.JTextArea(formatted);
                vArea.setEditable(false);
                vArea.setFocusable(false);
                vArea.setOpaque(false);
                vArea.setLineWrap(false);
                vArea.setFont(valFont);
                vArea.setForeground(valFg);
                vArea.setBorder(BorderFactory.createEmptyBorder());
                if (help != null) {
                    vArea.setToolTipText(help);
                }
                rowPanel.add(vArea, BorderLayout.CENTER);
            } else {
                JLabel vLbl = new JLabel(formatted, javax.swing.SwingConstants.LEFT);
                vLbl.setFont(valFont);
                vLbl.setForeground(valFg);
                rowPanel.add(vLbl, BorderLayout.CENTER);
            }

            rowPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowPanel.getPreferredSize().height + 2));
            parent.add(rowPanel);
        }
    }

    public static String formatMultiLineValue(String key, String value, int width) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        String s = value.trim();
        if (s.startsWith("<html>")) {
            return s;
        }

        if (key != null && key.equals("Time")) {
            s = s.replace(",", "\n");
        } else if (key != null && (key.contains(DisplayStrings.AUS_TIME_STR.toString())
                || key.contains("Auspicious Time") || key.contains("Subha Hora"))) {
            s = s.replace(", ", "\n").replace(",", "\n");
        } else {
            if (s.contains(" → ")) {
                s = s.replace(" → ", " →\n");
            } else if (s.contains(" -> ")) {
                s = s.replace(" -> ", " →\n");
            }

            if (s.contains(" – ")) {
                s = s.replace(" – ", " –\n");
            } else if (s.contains(" - ") && key != null && (key.contains("Muhurta") || key.contains("Brahma") || key.contains("Abhijit"))) {
                s = s.replace(" - ", " –\n");
            }

            if (key != null && key.equals("Location")) {
                if (s.length() > 25 && s.contains(",")) {
                    String[] parts = s.split(",\\s*");
                    if (parts.length == 2) {
                        s = parts[0] + ",\n" + parts[1];
                    } else if (parts.length >= 3) {
                        if ((parts[1] + ", " + parts[2]).length() <= 28) {
                            s = parts[0] + ",\n" + parts[1] + ", " + parts[2];
                        } else {
                            s = parts[0] + ",\n" + parts[1] + ",\n" + parts[2];
                        }
                    }
                }
            }
        }

        return s;
    }

    private Dimension computeEffectiveChartSize(int splitDividerLoc) {
        int chartCount = 1 + (person1Profile != null && person1Profile.getHoroscope() != null ? 1 : 0)
                           + (person2Profile != null && person2Profile.getHoroscope() != null ? 1 : 0);
        int availW = flyoutHost != null && flyoutHost.getWidth() > 0
            ? flyoutHost.getWidth()
            : Math.max(360, getWidth() - KeyColWidth - ValueColWidth - 45);

        int targetW = isBalamOpen() ? compactChartSize.width : chartSize.width;
        int targetH = isBalamOpen() ? compactChartSize.height : chartSize.height;

        if (isBalamOpen() && splitDividerLoc > 0) {
            int overheadH = 46 + 18 + (chartControlStrip != null && chartControlStrip.isVisible() ? 32 : 4);
            int maxFromSplitH = Math.max(MIN_CHART_H, Math.min(chartSize.height, splitDividerLoc - overheadH));
            targetH = maxFromSplitH;
            targetW = Math.max(MIN_CHART_W, Math.min(chartSize.width, (int) Math.round(targetH * (double) compactChartSize.width / compactChartSize.height)));
        }

        if (chartCount >= 2 && availW > 0) {
            int maxPerChartW = (availW - 18 - (chartCount - 1) * 10) / chartCount;
            if (maxPerChartW >= MIN_CHART_W && maxPerChartW < targetW) {
                targetW = maxPerChartW;
            }
        }

        // Snap to multiples of 4 so all 4x4 house cells align cleanly without rounding gaps or clipping.
        int snappedW = (Math.max(MIN_CHART_W, Math.min(chartSize.width, targetW)) / 4) * 4;
        int snappedH = (Math.max(MIN_CHART_H, Math.min(chartSize.height, targetH)) / 4) * 4;
        return new Dimension(snappedW, snappedH);
    }

    private void refreshCharts(app.astrosoft.core.MyMuhurta muhurta) {
        chartsPanel.removeAll();
        currentChartDim = computeEffectiveChartSize(centerSplitPane != null ? centerSplitPane.getDividerLocation() : -1);

        Chart muhurtaRasiChart = new Chart(new app.astrosoft.beans.PlanetChartData(
            app.astrosoft.consts.Varga.Rasi,
            muhurta.getEventHoroscope().getPlanetaryInfo()) {
            public String getChartName() {
                boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
                return isTamil ? "முகூர்த்த\nராசி" : "Muhurta\nRasi";
            }
        }, currentChartDim);
        chartsPanel.add(muhurtaRasiChart);

        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        addPersonChart(isTamil ? "நபர் 1" : "Person 1", person1Profile != null ? person1Profile.getHoroscope() : null);
        addPersonChart(isTamil ? "நபர் 2" : "Person 2", person2Profile != null ? person2Profile.getHoroscope() : null);
        if (chartControls != null) {
            chartControls.setPreferredSize(new Dimension(currentChartDim.width, 30));
        }
        resizeChartViewport();
        chartsPanel.revalidate();
        chartsPanel.repaint();
    }
    
    /** Fit the chart strip to the actual padded right column, including its border. */
    private void resizeChartViewport() {
        if (chartScrollPane == null || flyoutHost == null) return;
        int available = flyoutHost.getWidth();
        if (available <= 0) available = Math.max(100, getWidth() - KeyColWidth - ValueColWidth - 50);
        int count = Math.max(1, chartsPanel.getComponentCount());
        int w = currentChartDim.width;
        int fit = 1;
        for (int k = count; k >= 1; k--) {
            int requiredW = k * w + (k - 1) * 10 + 18;
            if (requiredW <= available) {
                fit = k;
                break;
            }
        }
        int gridW = fit * w + (fit - 1) * 10 + 18;
        int width = Math.min(available, gridW);
        int scrollHeight = count > fit || width < gridW
            ? chartScrollPane.getHorizontalScrollBar().getPreferredSize().height : 0;
        chartScrollPane.setPreferredSize(new Dimension(width, currentChartDim.height + 12 + scrollHeight));
        chartScrollPane.revalidate();
    }

    private static String htmlEscape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void addPersonChart(final String role, final Horoscope person) {
        if (person == null) return;
        chartsPanel.add(new Chart(new PlanetChartData(Varga.Rasi, person.getPlanetaryInfo()) {
            public String getChartName() {
                return role + "\nRasi";
            }
        }, currentChartDim));
    }

    private JPanel createPeopleToolbar() {
        JPanel bar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 3));
        bar.setBackground(java.awt.Color.WHITE);
        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        javax.swing.border.TitledBorder tb = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(SUB_BORDER_CLR, 1),
            isTamil ? "தனிப்பட்ட ஜாதகங்கள்" : "Personal horoscopes"
        );
        tb.setTitleFont(UIUtil.getFont(java.awt.Font.BOLD, 11));
        tb.setTitleColor(KEY_TEXT_CLR);
        bar.setBorder(tb);
        String p1Label = isTamil ? "நபர் 1: தேர்வு செய்..." : "Person 1: Select... ▾";
        String p2Label = isTamil ? "நபர் 2: தேர்வு செய்..." : "Person 2: Select... ▾";
        person1Btn = createRoundedButton(p1Label, java.awt.Font.BOLD, new Dimension(205, 26));
        person2Btn = createRoundedButton(p2Label, java.awt.Font.PLAIN, new Dimension(205, 26));
        person1Btn.addActionListener(e -> showPersonMenu(person1Btn, true));
        person2Btn.addActionListener(e -> showPersonMenu(person2Btn, false));
        bar.add(person1Btn);
        bar.add(person2Btn);
        return bar;
    }

    private void showPersonMenu(javax.swing.JButton sourceBtn, boolean person1) {
        MuhurtaProfile current = person1 ? person1Profile : person2Profile;
        String role = person1 ? "Person 1" : "Person 2";

        JPopupMenu menu = new JPopupMenu();

        // 1. Direct Browse Horoscope File (.ash)...
        String browseText = (current != null && current.hasHoroscope())
            ? "Change Horoscope File (.ash)..."
            : "Browse Horoscope File (.ash)...";
        JMenuItem browseItem = new JMenuItem(browseText);
        browseItem.setFont(UIUtil.getFont("Verdana", Font.PLAIN, 12));
        browseItem.addActionListener(e -> browsePersonHoroscope(person1));
        menu.add(browseItem);

        // 2. Quick Star Entry / Edit Star Details...
        String starText = (current != null && !current.hasHoroscope())
            ? "Edit Star Details..."
            : "Quick Star Entry (Rasi & Nakshatra)...";
        JMenuItem starItem = new JMenuItem(starText);
        starItem.setFont(UIUtil.getFont("Verdana", Font.PLAIN, 12));
        starItem.addActionListener(e -> openStarEntryDialog(person1));
        menu.add(starItem);

        // 3. Clear Profile
        if (current != null) {
            menu.addSeparator();
            String profileName = (current.getName() != null && !current.getName().trim().isEmpty())
                ? current.getName()
                : role;
            JMenuItem clearItem = new JMenuItem("Clear Profile (" + profileName + ")");
            clearItem.setFont(UIUtil.getFont("Verdana", Font.PLAIN, 12));
            clearItem.setForeground(new Color(180, 40, 40));
            clearItem.addActionListener(e -> applyPersonProfile(person1, null));
            menu.add(clearItem);
        }

        menu.show(sourceBtn, 0, sourceBtn.getHeight());
    }

    private void browsePersonHoroscope(boolean person1) {
        String file = FileOps.openFileDialog(
            SwingUtilities.getWindowAncestor(this),
            FileOps.FileDialogMode.OPEN,
            AstrosoftFileFilter.HOROSCOPE_EXTN
        );
        if (file == null) {
            return;
        }

        Horoscope h = Horoscope.createFromFile(file);
        if (h == null) {
            OptionDialog.showMessageDialog(this,
                "Unable to load horoscope file: " + file,
                "Load Horoscope Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        applyPersonProfile(person1, new MuhurtaProfile(h));
    }

    private void openStarEntryDialog(boolean person1) {
        MuhurtaProfile current = person1 ? person1Profile : person2Profile;
        String label = person1 ? "Person 1" : "Person 2";
        MuhurtaProfileDialog dlg = new MuhurtaProfileDialog(
            SwingUtilities.getWindowAncestor(this), label, current);

        if (current == null || !current.hasHoroscope()) {
            dlg.getTabbedPane().setSelectedIndex(1);
        }
        dlg.setVisible(true);
        if (dlg.isApplied()) {
            applyPersonProfile(person1, dlg.getSelectedProfile());
        }
    }

    private void applyPersonProfile(boolean person1, MuhurtaProfile profile) {
        if (person1) {
            person1Profile = profile;
        } else {
            person2Profile = profile;
        }
        notifyDocumentModified();
        updatePeopleButtons();
        updateView();
    }

    public void selectPerson(boolean person1) {
        openStarEntryDialog(person1);
    }

    private void updatePeopleButtons() {
        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        String r1 = isTamil ? "நபர் 1" : "Person 1";
        String r2 = isTamil ? "நபர் 2" : "Person 2";
        person1Btn.setText(getButtonLabel(r1, person1Profile));
        person2Btn.setText(getButtonLabel(r2, person2Profile));
        person1Btn.setToolTipText(getButtonTooltip(r1, person1Profile));
        person2Btn.setToolTipText(getButtonTooltip(r2, person2Profile));
    }

    private String getButtonLabel(String role, MuhurtaProfile profile) {
        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        if (profile == null) {
            return role + (isTamil ? ": தேர்வு செய்..." : ": Select... ▾");
        }
        String name = profile.getName();
        if (name == null || name.trim().isEmpty()) {
            name = role;
        }
        return role + ": " + name + " ▾";
    }

    private String getButtonTooltip(String role, MuhurtaProfile profile) {
        if (profile == null) {
            return role + ": Select... — click for options (Browse file, Star entry, or Clear)";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(profile.getName());
        if (profile.getRasi() != null && profile.getNakshathra() != null) {
            sb.append(" (").append(profile.getRasi()).append(" / ").append(profile.getNakshathra()).append(")");
        }
        if (profile.hasHoroscope()) {
            sb.append(" [Full Horoscope]");
        } else {
            sb.append(" [Quick Entry]");
        }
        sb.append(" — click for options");
        return sb.toString();
    }

    private JPanel createModeStrip() {
        UIConsts.ChartTheme theme = UIConsts.getChartTheme();
        JPanel strip = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 3));
        strip.setBackground(theme.getBackground());
        strip.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.getBorderColor()));

        JLabel label = new JLabel("My Muhurta Mode:");
        label.setFont(UIUtil.getFont(Font.PLAIN, 11));
        label.setForeground(theme.getLabelColor());
        strip.add(label);

        Color accent = theme.getPrimaryAccentColor();
        uiNewBtn = new ModernButton("New", ModernButton.Style.PRIMARY, accent);
        uiNewBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        uiNewBtn.setPreferredSize(new Dimension(68, 22));
        uiNewBtn.addActionListener(e -> setUiMode(UiMode.New));

        uiOldBtn = new ModernButton("Old", ModernButton.Style.SECONDARY, accent);
        uiOldBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        uiOldBtn.setPreferredSize(new Dimension(68, 22));
        uiOldBtn.addActionListener(e -> setUiMode(UiMode.Old));

        strip.add(uiNewBtn);
        strip.add(uiOldBtn);
        return strip;
    }

    private void setUiMode(UiMode mode) {
        if (mode == null || mode == uiMode) {
            return;
        }
        uiMode = mode;
        boolean isNew = (mode == UiMode.New);
        if (uiNewBtn != null) {
            uiNewBtn.setButtonStyle(isNew ? ModernButton.Style.PRIMARY : ModernButton.Style.SECONDARY);
        }
        if (uiOldBtn != null) {
            uiOldBtn.setButtonStyle(isNew ? ModernButton.Style.SECONDARY : ModernButton.Style.PRIMARY);
        }
        if (!isNew) {
            ensureOldLeftCardCreated();
            if (legacyTableModel != null) {
                legacyTableModel.updateData(getOrCreateMuhurta().getTableData());
                applyLegacyRowHeights();
            }
        }
        if (leftCardLayout != null && leftCardPanel != null) {
            leftCardLayout.show(leftCardPanel, mode.name());
        }
        if (isBalamOpen()) {
            hideBalamFlyout();
            showBalamFlyout();
        }
        revalidate();
        repaint();
    }

    private void ensureOldLeftCardCreated() {
        if (oldLeftCardCreated || leftCardPanel == null) {
            return;
        }
        oldLeftCardCreated = true;

        legacyTableModel = new app.astrosoft.ui.table.AstrosoftTableModel(new app.astrosoft.ui.table.DefaultTable(
            app.astrosoft.ui.table.TableDataFactory.getTableData(new ArrayList<MapTableRow>()),
            new app.astrosoft.ui.table.DefaultColumnMetaData(AstrosoftTableColumn.keyvalCols())
        ));

        final Font keyFont = UIUtil.getFont(Font.BOLD, 11);
        final Font valFont = UIUtil.getFont(Font.PLAIN, 11);
        final Color legacyKeyBg = new Color(247, 249, 252);

        legacyTable = new app.astrosoft.ui.table.AstrosoftTable(legacyTableModel, app.astrosoft.consts.TableStyle.GRID) {
            final javax.swing.JTextArea multiLineArea = UIUtil.createWrappingTextArea(valFont, null);
            {
                multiLineArea.setOpaque(true);
                multiLineArea.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            }
            javax.swing.table.TableCellRenderer multiLineRenderer = new javax.swing.table.TableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                        boolean isSelected, boolean hasFocus, int row, int column) {
                    multiLineArea.setFont(valFont);
                    if (isSelected) {
                        multiLineArea.setBackground(table.getSelectionBackground());
                        multiLineArea.setForeground(table.getSelectionForeground());
                    } else {
                        multiLineArea.setBackground(Color.WHITE);
                        multiLineArea.setForeground(VAL_TEXT_CLR);
                    }
                    Object keyVal = table.getValueAt(row, 0);
                    String key = keyVal != null ? keyVal.toString() : "";
                    String valStr = value != null ? value.toString() : "";
                    int colW = table.getColumnModel().getColumn(column).getWidth();
                    if (colW <= 0) colW = ValueColWidth;
                    String formatted = formatMultiLineValue(key, valStr, Math.max(80, colW - 18));
                    if (!valFont.canDisplay('\u2192') && formatted.indexOf('\u2192') >= 0) {
                        formatted = formatted.replace("\u2192", "->");
                    }
                    multiLineArea.setText(formatted);
                    multiLineArea.setSize(colW, Short.MAX_VALUE);
                    return multiLineArea;
                }
            };

            @Override
            public javax.swing.table.TableCellRenderer getCellRenderer(int row, int col) {
                return col == 1 ? multiLineRenderer : super.getCellRenderer(row, col);
            }

            @Override
            public String getToolTipText(java.awt.event.MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                return row < 0 ? null : app.astrosoft.core.PanchangTransitionHelp.forRow(String.valueOf(getValueAt(row, 0)));
            }

            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (column == 0) {
                    c.setFont(keyFont);
                    c.setBackground(legacyKeyBg);
                    c.setForeground(KEY_TEXT_CLR);
                } else {
                    c.setFont(valFont);
                    c.setBackground(Color.WHITE);
                    c.setForeground(VAL_TEXT_CLR);
                }
                if (c instanceof javax.swing.JComponent) {
                    ((javax.swing.JComponent) c).setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
                }
                return c;
            }
        };

        legacyTable.setGridColor(SUB_BORDER_CLR);
        legacyTable.setColumnWidth(ValueColWidth, AstrosoftTableColumn.Value);
        legacyTable.setColumnWidth(KeyColWidth, AstrosoftTableColumn.Key);
        legacyTable.setRowHeight(28);

        javax.swing.JScrollPane tableScrollPane = new javax.swing.JScrollPane(legacyTable);
        tableScrollPane.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScrollPane.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        tableScrollPane.setBorder(BorderFactory.createEmptyBorder());
        tableScrollPane.getViewport().setBackground(Color.WHITE);
        tableScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        tableScrollPane.setPreferredSize(new Dimension(KeyColWidth + ValueColWidth + 16, 560));

        JPanel legacyBottom = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 6));
        legacyBottom.setBackground(new Color(245, 247, 250));
        legacyBottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, PANEL_BORDER_CLR));

        javax.swing.JButton legacySummarizeBtn = createRoundedButton("Summarize", Font.BOLD, new Dimension(104, 28));
        legacySummarizeBtn.addActionListener(e -> showSummaryDialog());
        javax.swing.JButton legacyEditBtn = createRoundedButton("Edit Date/Time", Font.BOLD, new Dimension(124, 28));
        legacyEditBtn.addActionListener(e -> openEditDateTimeDialog());
        legacyBottom.add(legacySummarizeBtn);
        legacyBottom.add(legacyEditBtn);

        JPanel legacyColumn = new JPanel(new BorderLayout(0, 0));
        legacyColumn.setBackground(Color.WHITE);
        legacyColumn.setBorder(BorderFactory.createLineBorder(PANEL_BORDER_CLR, 1));
        legacyColumn.add(tableScrollPane, BorderLayout.CENTER);
        legacyColumn.add(legacyBottom, BorderLayout.SOUTH);

        leftCardPanel.add(legacyColumn, UiMode.Old.name());
    }

    private void applyLegacyRowHeights() {
        if (legacyTable == null || legacyTableModel == null) {
            return;
        }
        for (int i = 0; i < legacyTableModel.getRowCount(); i++) {
            javax.swing.table.TableCellRenderer renderer = legacyTable.getCellRenderer(i, 1);
            Component c = legacyTable.prepareRenderer(renderer, i, 1);
            int prefH = c.getPreferredSize().height;
            int lines = Math.max(1, Math.round((float) prefH / 15f));
            int calculatedHeight = Math.max(25, Math.max(lines * 16 + 7, prefH + 7));
            legacyTable.setRowHeight(i, calculatedHeight);
        }
    }

    private void openEditDateTimeDialog() {
        app.astrosoft.ui.dlg.MuhurtaConfigDialog dlg = new app.astrosoft.ui.dlg.MuhurtaConfigDialog(
            null,
            selectedDate,
            selectedTime,
            selectedPlace,
            new app.astrosoft.ui.dlg.MuhurtaConfigDialog.ConfigListener() {
                public void configChanged(java.util.Date date, java.util.Date time, app.astrosoft.beans.Place place) {
                    selectedDate = date;
                    selectedTime = time;
                    selectedPlace = place;
                    notifyDocumentModified();
                    updateView();
                }
            }
        );
        dlg.showDialog();
    }

    private JPanel createTablePanel() {
        UIConsts.ChartTheme theme = UIConsts.getChartTheme();

        summaryInspectorPanel = new JPanel();
        summaryInspectorPanel.setLayout(new BoxLayout(summaryInspectorPanel, BoxLayout.Y_AXIS));
        summaryInspectorPanel.setBackground(Color.WHITE);
        summaryInspectorPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel enclosingBox = new JPanel(new BorderLayout(0, 0));
        enclosingBox.setBackground(Color.WHITE);
        enclosingBox.setBorder(BorderFactory.createLineBorder(theme.getBorderColor(), 1));
        enclosingBox.add(summaryInspectorPanel, BorderLayout.CENTER);

        JPanel contentStack = new JPanel(new BorderLayout(0, 12));
        contentStack.setOpaque(false);
        contentStack.add(enclosingBox, BorderLayout.NORTH);
        contentStack.add(createBottomPanel(), BorderLayout.SOUTH);

        JPanel leftColumn = new JPanel(new BorderLayout(0, 0));
        leftColumn.setBackground(SCREEN_BG);
        leftColumn.setPreferredSize(new Dimension(UIUtil.scalePx(KeyColWidth + ValueColWidth + 16), UIUtil.scalePx(480)));
        leftColumn.add(contentStack, BorderLayout.NORTH);

        leftCardLayout = new java.awt.CardLayout();
        leftCardPanel = new JPanel(leftCardLayout);
        leftCardPanel.setOpaque(false);
        leftCardPanel.add(leftColumn, UiMode.New.name());
        leftCardLayout.show(leftCardPanel, UiMode.New.name());
        return leftCardPanel;
    }
    
    private JPanel createBottomPanel() {
        UIConsts.ChartTheme theme = UIConsts.getChartTheme();

        JPanel actionRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actionRow.setOpaque(false);

        balamBtn = createRoundedButton("Show Balam Calendar", java.awt.Font.BOLD, new java.awt.Dimension(168, 28));
        balamBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                toggleBalamFlyout();
            }
        });

        ModernButton summarizeBtn = ModernButton.createSecondary("Summarize");
        summarizeBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        summarizeBtn.setForeground(theme.getLabelColor());
        summarizeBtn.setPreferredSize(new Dimension(96, 26));
        summarizeBtn.setToolTipText("Open plain-text summary of Muhurta and planetary positions");
        summarizeBtn.addActionListener(e -> showSummaryDialog());

        ModernButton editBtn = ModernButton.createSecondary("Edit Date/Time");
        editBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        editBtn.setForeground(theme.getLabelColor());
        editBtn.setPreferredSize(new Dimension(114, 26));
        editBtn.addActionListener(e -> openEditDateTimeDialog());

        actionRow.add(summarizeBtn);
        actionRow.add(editBtn);
        return actionRow;
    }

    private void showSummaryDialog() {
        app.astrosoft.core.MyMuhurta muhurta = createMuhurta();
        app.astrosoft.ui.dlg.MuhurtaSummaryDialog dlg = new app.astrosoft.ui.dlg.MuhurtaSummaryDialog(
            javax.swing.SwingUtilities.getWindowAncestor(this),
            muhurta,
            selectedPlace,
            person1Profile,
            person2Profile
        );
        dlg.setVisible(true);
    }

    private javax.swing.JButton createRoundedButton(String text, int fontStyle, java.awt.Dimension preferredSize) {
        javax.swing.JButton button = new javax.swing.JButton(text) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isArmed() || getModel().isPressed()) {
                    g2.setColor(BTN_ARMED_BG);
                } else {
                    g2.setColor(BTN_BG);
                }
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.setColor(BTN_BORDER_CLR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                super.paintComponent(g2);
                g2.dispose();
            }
        };
        button.setBackground(BTN_BG);
        button.setForeground(BTN_TEXT_CLR);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        button.setMargin(new java.awt.Insets(2, 6, 2, 6));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        button.setFont(UIUtil.getFont(fontStyle, 11));
        button.setPreferredSize(preferredSize);
        return button;
    }

    public javax.swing.JButton getPerson1Btn() {
        return person1Btn;
    }

    public javax.swing.JButton getPerson2Btn() {
        return person2Btn;
    }
}
