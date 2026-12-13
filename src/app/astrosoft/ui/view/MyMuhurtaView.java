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
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MyMuhurta;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.core.SignTransitionWindowFinder;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.beans.SignTransition;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.TableData;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.ui.dlg.MuhurtaProfileDialog;
import app.astrosoft.ui.dlg.OptionDialog;
import app.astrosoft.consts.Varga;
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
    
    private JPanel summaryInspectorPanel;
    private JPanel mainPanel;
    private JPanel leftColumn;
    private JPanel toolbarHost;
    private JPanel chartsPanel;
    private JPanel chartContainer;
    private JPanel flyoutHost;
    private javax.swing.JSplitPane centerSplitPane;
    private int savedSplitLocation = -1;
    private boolean updatingSplitLayout = false;
    private boolean lastVerticalStack = false;
    private int currentLeftColWidth = UIUtil.scalePx(KeyColWidth + ValueColWidth + 16);
    private app.astrosoft.core.MyMuhurta lastMuhurta;
    private app.astrosoft.ui.comp.BalamCalendarPanel balamFlyout;
    private app.astrosoft.ui.comp.BoundedHoraSlider horaSlider;
    private javax.swing.JCheckBox balamCheckBox;
    private Chart muhurtaRasiChart;
    private java.util.Date boundWindowStart;
    private java.util.Date boundWindowEnd;
    private java.util.Date previewInstant;
    private boolean syncingSlider;
    private boolean syncingBalamCheck;
    private long transitionRequest;
    private javax.swing.SwingWorker<java.util.List<SignTransition>, Void> transitionWorker;
    private app.astrosoft.core.BalamFilterMode selectedEventRule = app.astrosoft.core.BalamFilterMode.NONE;

    public app.astrosoft.ui.comp.BalamCalendarPanel getBalamPanel() {
        return balamFlyout;
    }

    private boolean isBalamOpen() {
        return balamFlyout != null;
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
        java.util.Date effInstant = getEffectiveInstant();
        app.astrosoft.core.MyMuhurta balamContext = (previewInstant != null && effInstant != null)
                ? new app.astrosoft.core.MyMuhurta(effInstant, effInstant, selectedPlace,
                        person1Profile != null ? person1Profile : person2Profile)
                : getOrCreateMuhurta();
        balamFlyout = new app.astrosoft.ui.comp.BalamCalendarPanel(
            balamContext, (startInstant, endInstant) -> applyCalendarDate(startInstant, endInstant),
            person1Profile, person2Profile);
        balamFlyout.setPeople(person1Profile, person2Profile);
        balamFlyout.setFilterMode(selectedEventRule);
        balamFlyout.setFilterModeChangeListener(mode -> {
            selectedEventRule = mode != null ? mode : app.astrosoft.core.BalamFilterMode.NONE;
            notifyDocumentModified();
        });
        balamFlyout.setSliceSelectionListener(slice -> bindSubhaHoraSlice(slice, null));
        balamFlyout.setSliceAutoBindListener((slice, eventInstant) -> {
            if (boundWindowStart == null) {
                bindSubhaHoraSlice(slice, eventInstant);
            }
        });
        balamFlyout.setDateRowChangedListener(() -> {
            clearBoundWindow();
            app.astrosoft.core.MyMuhurta baseMuhurta = getOrCreateMuhurta();
            refreshCharts(baseMuhurta);
            populateSummaryInspector(baseMuhurta.getTableData());
        });
        setBalamCheckSelected(true);

        int targetLoc = savedSplitLocation > 0 ? savedSplitLocation : getPreferredTopSplitHeight(UIUtil.scalePx(compactChartSize.height));
        updatingSplitLayout = true;
        try {
            flyoutHost.removeAll();
            refreshCharts(getOrCreateMuhurta());
            centerSplitPane = createCenterSplitPane(chartContainer, balamFlyout);
            flyoutHost.add(centerSplitPane, BorderLayout.CENTER);
            int hostH = flyoutHost.getHeight();
            if (hostH > 0) {
                int minTop = chartContainer.getMinimumSize().height;
                int minBot = balamFlyout.getMinimumSize().height;
                int divSize = centerSplitPane.getDividerSize();
                if (hostH > minTop + minBot + divSize) {
                    targetLoc = Math.max(minTop, Math.min(targetLoc, hostH - minBot - divSize));
                } else if (hostH > divSize) {
                    targetLoc = (hostH - divSize) / 2;
                }
            }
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
            centerSplitPane = null;
            flyoutHost.add(chartContainer, BorderLayout.NORTH);
            setBalamCheckSelected(false);
            app.astrosoft.core.MyMuhurta baseMuhurta = getOrCreateMuhurta();
            refreshCharts(baseMuhurta);
            if (previewInstant == null) {
                populateSummaryInspector(baseMuhurta.getTableData());
            }
            flyoutHost.revalidate();
            flyoutHost.repaint();
        }
    }

    private void setBalamCheckSelected(boolean selected) {
        if (balamCheckBox == null || balamCheckBox.isSelected() == selected) {
            return;
        }
        syncingBalamCheck = true;
        try {
            balamCheckBox.setSelected(selected);
        } finally {
            syncingBalamCheck = false;
        }
    }

    private int getTopSplitOverheadHeight() {
        int toolbarH = (toolbarHost != null && toolbarHost.getPreferredSize().height > 0)
                ? toolbarHost.getPreferredSize().height
                : UIUtil.scalePx(46);
        int footerH = horaSlider != null
                ? Math.max(UIUtil.scalePx(28), horaSlider.getPreferredSize().height + UIUtil.scalePx(6))
                : UIUtil.scalePx(32);
        return toolbarH + UIUtil.scalePx(18) + footerH;
    }

    private int getPreferredTopSplitHeight(int targetChartH) {
        return targetChartH + getTopSplitOverheadHeight();
    }

    private javax.swing.JSplitPane createCenterSplitPane(JPanel topComp, JPanel bottomComp) {
        topComp.setMinimumSize(new Dimension(UIUtil.scalePx(MIN_CHART_W + 20), getPreferredTopSplitHeight(MIN_CHART_H)));
        bottomComp.setMinimumSize(UIUtil.scaleDim(320, 180));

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

        mainPanel = new JPanel(new BorderLayout(UIUtil.scalePx(14), UIUtil.scalePx(10)));
        mainPanel.setBackground(SCREEN_BG);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(
                UIUtil.scalePx(10), UIUtil.scalePx(12), UIUtil.scalePx(12), UIUtil.scalePx(12)));
        
        chartsPanel = new JPanel(new java.awt.GridLayout(1, 0, UIUtil.scalePx(10), UIUtil.scalePx(8)));
        chartsPanel.setBackground(java.awt.Color.WHITE);
        
        leftColumn = createTablePanel();
        mainPanel.add(leftColumn, BorderLayout.WEST);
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
        toolbarHost = new JPanel(new BorderLayout());
        toolbarHost.setOpaque(false);
        toolbarHost.add(createPeopleToolbar(), BorderLayout.WEST);
        chartArea.add(toolbarHost, BorderLayout.NORTH);
        chartArea.add(scrollWrapper, BorderLayout.CENTER);
        initSliderAndBalamCheck();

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
                updateResponsiveLayout();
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

    public void bindDocument(MuhurtaDocument doc) {
        this.document = doc;
    }

    public void loadDocument(MuhurtaDocument doc) {
        if (doc == null) return;
        this.document = doc;
        clearBoundWindow();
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

    public java.util.Date getEffectiveInstant() {
        if (previewInstant != null) {
            return new java.util.Date(previewInstant.getTime());
        }
        java.util.Date base = selectedTime != null ? selectedTime : selectedDate;
        return base != null ? new java.util.Date(base.getTime()) : null;
    }

    public boolean hasPendingPreview() {
        if (previewInstant == null) {
            return false;
        }
        java.util.Date saved = selectedTime != null ? selectedTime : selectedDate;
        return saved == null || previewInstant.getTime() != saved.getTime();
    }

    public void commitPendingPreview() {
        if (previewInstant == null) {
            return;
        }
        selectedDate = new java.util.Date(previewInstant.getTime());
        selectedTime = new java.util.Date(previewInstant.getTime());
        previewInstant = null;
        syncToDocument();
        lastMuhurta = createMuhurta();
    }

    private void initSliderAndBalamCheck() {
        horaSlider = new app.astrosoft.ui.comp.BoundedHoraSlider();
        horaSlider.addChangeListener(e -> onHoraSliderChanged());

        balamCheckBox = new javax.swing.JCheckBox("Balam Calendar");
        balamCheckBox.setFont(UIUtil.getFont(java.awt.Font.BOLD, 11));
        balamCheckBox.setOpaque(false);
        balamCheckBox.setFocusable(false);
        balamCheckBox.addItemListener(e -> {
            if (syncingBalamCheck) {
                return;
            }
            if (balamCheckBox.isSelected()) {
                showBalamFlyout();
            } else {
                hideBalamFlyout();
            }
        });
    }

    private void bindSubhaHoraSlice(SubhaHoraSlice slice, java.util.Date initialInstant) {
        if (slice == null) {
            clearBoundWindow();
            return;
        }
        java.util.Date start = new java.util.Date(slice.getStart());
        java.util.Date end = new java.util.Date(slice.getEnd());
        boundWindowStart = start;
        boundWindowEnd = end;

        syncingSlider = true;
        try {
            horaSlider.bindWindow(start, end, selectedPlace);
            if (!horaSlider.isEnabled()) {
                previewInstant = new java.util.Date(start.getTime());
            } else {
                if (initialInstant != null) {
                    horaSlider.setSelectedInstant(initialInstant);
                }
                previewInstant = horaSlider.getSelectedInstant();
            }
        } finally {
            syncingSlider = false;
        }
        applyTier1Preview(previewInstant);
        applyTier2ReleaseRefresh(previewInstant);
        if (horaSlider.isEnabled()) {
            startTransitionWorker(start, end);
        }
    }

    private void clearBoundWindow() {
        transitionRequest++;
        if (transitionWorker != null) {
            transitionWorker.cancel(true);
            transitionWorker = null;
        }
        boundWindowStart = null;
        boundWindowEnd = null;
        previewInstant = null;
        if (horaSlider != null) {
            syncingSlider = true;
            try {
                horaSlider.clearWindow();
            } finally {
                syncingSlider = false;
            }
        }
    }

    private void startTransitionWorker(final java.util.Date start, final java.util.Date end) {
        if (start == null || end == null || selectedPlace == null) {
            return;
        }
        final long reqId = ++transitionRequest;
        if (transitionWorker != null) {
            transitionWorker.cancel(true);
        }
        final Place placeSnap = selectedPlace;
        final Ayanamsa ayanamsaSnap = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getAyanamsa() : Ayanamsa.LAHARI;
        final RahuNode nodeSnap = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getRahuNode() : RahuNode.MEAN;
        transitionWorker = new javax.swing.SwingWorker<java.util.List<SignTransition>, Void>() {
            @Override
            protected java.util.List<SignTransition> doInBackground() {
                return SignTransitionWindowFinder.findTransitions(start, end, placeSnap, ayanamsaSnap, nodeSnap);
            }

            @Override
            protected void done() {
                if (isCancelled() || reqId != transitionRequest) {
                    return;
                }
                if (boundWindowStart == null || boundWindowEnd == null
                        || boundWindowStart.getTime() != start.getTime()
                        || boundWindowEnd.getTime() != end.getTime()) {
                    return;
                }
                try {
                    java.util.List<SignTransition> transitions = get();
                    if (horaSlider != null) {
                        horaSlider.setTransitions(transitions);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.CancellationException | java.util.concurrent.ExecutionException ignored) {
                }
            }
        };
        transitionWorker.execute();
    }

    private void onHoraSliderChanged() {
        if (syncingSlider || horaSlider == null || !horaSlider.isEnabled()) {
            return;
        }
        java.util.Date instant = horaSlider.getSelectedInstant();
        if (instant == null) {
            return;
        }
        previewInstant = instant;
        applyTier1Preview(instant);
        if (!horaSlider.getValueIsAdjusting()) {
            applyTier2ReleaseRefresh(instant);
        }
    }

    private void applyTier1Preview(java.util.Date instant) {
        if (muhurtaRasiChart == null || selectedPlace == null || instant == null) {
            return;
        }
        Ayanamsa ayanamsa = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getAyanamsa() : Ayanamsa.LAHARI;
        RahuNode node = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getRahuNode() : RahuNode.MEAN;
        PlanetaryInfo previewInfo = SignTransitionWindowFinder.computeD1Preview(instant, selectedPlace, ayanamsa, node);
        muhurtaRasiChart.updateChartData(new PlanetChartData(Varga.Rasi, previewInfo) {
            @Override
            public String getChartName() {
                return formatMuhurtaChartTitle();
            }
        }, formatBoundRangeSubtitle());
    }

    private void applyTier2ReleaseRefresh(java.util.Date instant) {
        if (instant == null) {
            return;
        }
        app.astrosoft.core.MyMuhurta previewMuhurta = new app.astrosoft.core.MyMuhurta(
                instant, instant, selectedPlace, person1Profile != null ? person1Profile : person2Profile);
        populateSummaryInspector(previewMuhurta.getTableData());
        if (balamFlyout != null) {
            balamFlyout.refreshDetailsForInstant(instant);
        }
    }

    public void onPreferencesChanged(boolean recomputeTransitions) {
        if (boundWindowStart != null && boundWindowEnd != null && recomputeTransitions && selectedPlace != null) {
            startTransitionWorker(new java.util.Date(boundWindowStart.getTime()), new java.util.Date(boundWindowEnd.getTime()));
        }
        if (previewInstant != null) {
            applyTier1Preview(previewInstant);
            applyTier2ReleaseRefresh(previewInstant);
        } else {
            refreshCharts(getOrCreateMuhurta());
        }
    }

    private String formatClockTime(java.util.Date instant) {
        java.util.TimeZone tz = (selectedPlace != null && selectedPlace.astrosoftTimeZone() != null)
                ? selectedPlace.astrosoftTimeZone().getTimeZone()
                : java.util.TimeZone.getDefault();
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.ENGLISH);
        fmt.setTimeZone(tz);
        return fmt.format(instant);
    }

    private String formatBoundRangeSubtitle() {
        if (boundWindowStart == null || boundWindowEnd == null) {
            return null;
        }
        return "(" + formatClockTime(boundWindowStart) + " - " + formatClockTime(boundWindowEnd) + ")";
    }

    private String formatMuhurtaChartTitle() {
        boolean isTamil = AstroSoft.getPreferences() != null && AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        String base = isTamil ? "முகூர்த்தம்" : "Muhurta";
        java.util.Date eff = getEffectiveInstant();
        if (eff == null) {
            return isTamil ? "முகூர்த்த\nராசி" : "Muhurta\nRasi";
        }
        String timeStr = formatClockTime(eff);
        boolean isNorth = AstroSoft.getPreferences() != null
                && AstroSoft.getPreferences().getChartStyle() == UIConsts.ChartStyle.NORTH_INDIAN;
        return isNorth ? (base + " \u00b7 " + timeStr) : (base + "\n" + timeStr);
    }

    private void applyCalendarDate(java.util.Date chosenInstant, java.util.Date endInstant) {
        clearBoundWindow();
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
        boolean hasPeople = person1Profile != null || person2Profile != null;
        if (balamCheckBox != null) {
            balamCheckBox.setEnabled(hasPeople);
            balamCheckBox.setToolTipText(hasPeople ? "Show personal Balam calendar" : "Select Person 1 or Person 2 to view personal Balam");
        }
        if (!hasPeople) {
            hideBalamFlyout();
            setBalamCheckSelected(false);
        }
        updatePeopleButtons();

        refreshCharts(muhurta);
        if (refreshCalendar && balamFlyout != null) {
            balamFlyout.setPeople(person1Profile, person2Profile);
            balamFlyout.setContext(muhurta);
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

        javax.swing.JTextArea nameLbl = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 13), titleFg, Math.max(120, currentLeftColWidth - UIUtil.scalePx(48)));
        nameLbl.setText(DisplayStrings.NAME_STR.toString() + ": " + (evName != null && !evName.isEmpty() ? evName : "Muhurta"));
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
            JPanel sunRow = new JPanel(new java.awt.GridLayout(0, 1, 0, UIUtil.scalePx(2)));
            sunRow.setOpaque(false);
            sunRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            sunRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(7, 0, 0, 0),
                BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, dividerClr),
                    BorderFactory.createEmptyBorder(5, 0, 0, 0)
                )
            ));
            int sunWrapW = Math.max(120, currentLeftColWidth - UIUtil.scalePx(48));
            javax.swing.JTextArea riseLbl = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 11), titleFg, sunWrapW);
            riseLbl.setText((riseKey + ": ") + (sunrise != null ? sunrise : "-"));
            javax.swing.JTextArea setLbl = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 11), titleFg, sunWrapW);
            setLbl.setText((setKey + ": ") + (sunset != null ? sunset : "-"));
            sunRow.add(riseLbl);
            sunRow.add(setLbl);
            eventCard.add(sunRow);
        }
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

    private void addEventMetaRow(JPanel grid, int rowIdx, String key, String val, Color keyFg) {
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridy = rowIdx;
        c.anchor = java.awt.GridBagConstraints.NORTHWEST;
        c.insets = new java.awt.Insets(1, 0, 1, 8);

        JLabel kLbl = new JLabel(key);
        kLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
        kLbl.setForeground(keyFg);
        c.gridx = 0;
        c.weightx = 0.0;
        c.fill = java.awt.GridBagConstraints.NONE;
        grid.add(kLbl, c);

        int wrapW = Math.max(100, currentLeftColWidth - UIUtil.scalePx(120));
        javax.swing.JTextArea vLbl = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 11), VAL_TEXT_CLR, wrapW);
        vLbl.setText(val != null ? val : "");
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

            int leftColW = getEffectiveLeftColumnWidth();
            int kColW = Math.min(UIUtil.scalePx(128), (int) (leftColW * 0.38));

            JLabel kLbl = new JLabel(key);
            kLbl.setFont(keyFont);
            kLbl.setForeground(keyFg);
            kLbl.setVerticalAlignment(javax.swing.SwingConstants.TOP);
            kLbl.setPreferredSize(new Dimension(kColW, kLbl.getPreferredSize().height));
            rowPanel.add(kLbl, BorderLayout.WEST);

            int valWrapW = Math.max(100, leftColW - kColW - UIUtil.scalePx(42));
            javax.swing.JTextArea vArea = UIUtil.createWrappingTextArea(valFont, valFg, valWrapW);
            vArea.setText(formatted);
            if (help != null) {
                vArea.setToolTipText(help);
            }
            rowPanel.add(vArea, BorderLayout.CENTER);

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

    private int getContainerWidthPx() {
        if (mainPanel != null && mainPanel.getWidth() > 0) {
            return mainPanel.getWidth();
        }
        if (getWidth() > 0) {
            return getWidth();
        }
        return getPreferredSize() != null && getPreferredSize().width > 0
                ? getPreferredSize().width
                : viewSize.width;
    }

    private int getContainerHeightPx() {
        if (mainPanel != null && mainPanel.getHeight() > 0) {
            return mainPanel.getHeight();
        }
        if (getHeight() > 0) {
            return getHeight();
        }
        return getPreferredSize() != null && getPreferredSize().height > 0
                ? getPreferredSize().height
                : viewSize.height;
    }

    private int getEffectiveLeftColumnWidth() {
        int containerW = getContainerWidthPx();
        if (UIUtil.isTightLogicalWidth(containerW, 920)) {
            return Math.max(200, containerW - UIUtil.scalePx(24));
        }
        int availW = Math.max(300, containerW - UIUtil.scalePx(24));
        return Math.min(UIUtil.scalePx(KeyColWidth + ValueColWidth + 16), (int) (availW * 0.36));
    }

    private void updateResponsiveLayout() {
        if (mainPanel == null || leftColumn == null) {
            return;
        }
        int containerW = getContainerWidthPx();
        int containerH = getContainerHeightPx();
        boolean verticalStack = UIUtil.isTightLogicalWidth(containerW, 920);
        int leftW = getEffectiveLeftColumnWidth();
        currentLeftColWidth = leftW;

        if (verticalStack) {
            int availH = Math.max(200, containerH - UIUtil.scalePx(22));
            int boundedH = Math.max(UIUtil.scalePx(140), Math.min(UIUtil.scalePx(480), (int) (availH * 0.34)));
            leftColumn.setPreferredSize(new Dimension(leftW, boundedH));
        } else {
            leftColumn.setPreferredSize(new Dimension(leftW, UIUtil.scalePx(480)));
        }

        if (verticalStack != lastVerticalStack) {
            mainPanel.remove(leftColumn);
            mainPanel.add(leftColumn, verticalStack ? BorderLayout.NORTH : BorderLayout.WEST);
            lastVerticalStack = verticalStack;
            mainPanel.revalidate();
            mainPanel.repaint();
        }
    }

    private Dimension computeEffectiveChartSize(int splitDividerLoc) {
        int chartCount = 1 + (person1Profile != null && person1Profile.getHoroscope() != null ? 1 : 0)
                           + (person2Profile != null && person2Profile.getHoroscope() != null ? 1 : 0);
        int containerW = getContainerWidthPx();
        boolean verticalStack = UIUtil.isTightLogicalWidth(containerW, 920);
        int leftReserve = verticalStack ? 0 : getEffectiveLeftColumnWidth();
        int availW = flyoutHost != null && flyoutHost.getWidth() > 0
            ? flyoutHost.getWidth()
            : Math.max(360, containerW - leftReserve - UIUtil.scalePx(45));

        int maxChartW = UIUtil.scalePx(chartSize.width);
        int maxChartH = UIUtil.scalePx(chartSize.height);
        int targetW = isBalamOpen() ? UIUtil.scalePx(compactChartSize.width) : maxChartW;
        int targetH = isBalamOpen() ? UIUtil.scalePx(compactChartSize.height) : maxChartH;

        if (isBalamOpen() && splitDividerLoc > 0) {
            int overheadH = getTopSplitOverheadHeight();
            int maxFromSplitH = Math.max(MIN_CHART_H, Math.min(maxChartH, splitDividerLoc - overheadH));
            targetH = maxFromSplitH;
            targetW = Math.max(MIN_CHART_W, Math.min(maxChartW, (int) Math.round(targetH * (double) compactChartSize.width / compactChartSize.height)));
        }

        if (chartCount >= 2 && availW > 0) {
            int gap = UIUtil.scalePx(10);
            int pad = UIUtil.scalePx(18);
            int maxPerChartW = (availW - pad - (chartCount - 1) * gap) / chartCount;
            if (maxPerChartW >= MIN_CHART_W && maxPerChartW < targetW) {
                targetW = maxPerChartW;
                if (!isBalamOpen()) {
                    targetH = Math.max(MIN_CHART_H, Math.min(maxChartH,
                            (int) Math.round(targetW * (double) chartSize.height / chartSize.width)));
                }
            }
        }

        int snappedW = (Math.max(MIN_CHART_W, Math.min(maxChartW, targetW)) / 4) * 4;
        int snappedH = (Math.max(MIN_CHART_H, Math.min(maxChartH, targetH)) / 4) * 4;
        return new Dimension(snappedW, snappedH);
    }

    private void refreshCharts(app.astrosoft.core.MyMuhurta muhurta) {
        chartsPanel.removeAll();
        updateResponsiveLayout();
        currentChartDim = computeEffectiveChartSize(centerSplitPane != null ? centerSplitPane.getDividerLocation() : -1);

        PlanetaryInfo chartInfo = muhurta.getEventHoroscope().getPlanetaryInfo();
        if (previewInstant != null && selectedPlace != null) {
            Ayanamsa ayanamsa = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getAyanamsa() : Ayanamsa.LAHARI;
            RahuNode node = AstroSoft.getPreferences() != null ? AstroSoft.getPreferences().getRahuNode() : RahuNode.MEAN;
            chartInfo = SignTransitionWindowFinder.computeD1Preview(previewInstant, selectedPlace, ayanamsa, node);
        }
        muhurtaRasiChart = new Chart(new app.astrosoft.beans.PlanetChartData(
            app.astrosoft.consts.Varga.Rasi,
            chartInfo) {
            public String getChartName() {
                return formatMuhurtaChartTitle();
            }
        }, currentChartDim);
        muhurtaRasiChart.setClampFontToChartBounds(true);
        muhurtaRasiChart.setSmartPlanetLayout(true);
        String rangeSub = formatBoundRangeSubtitle();
        if (rangeSub != null) {
            muhurtaRasiChart.setSubtitle(rangeSub);
        }

        int footerH = UIUtil.scalePx(26);
        boolean isTamil = AstroSoft.getPreferences() == null ? false : AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        Horoscope p1Horo = person1Profile != null ? person1Profile.getHoroscope() : null;
        Horoscope p2Horo = person2Profile != null ? person2Profile.getHoroscope() : null;
        boolean hasAnyPerson = (person1Profile != null || person2Profile != null);
        boolean balamPlaced = false;

        JPanel slot1 = new JPanel(new BorderLayout(0, UIUtil.scalePx(4)));
        slot1.setOpaque(false);
        slot1.add(muhurtaRasiChart, BorderLayout.CENTER);
        horaSlider.setPreferredSize(new Dimension(currentChartDim.width, footerH));
        if (p1Horo == null && p2Horo == null && hasAnyPerson) {
            JPanel slot1South = new JPanel(new BorderLayout(0, UIUtil.scalePx(2)));
            slot1South.setOpaque(false);
            slot1South.add(horaSlider, BorderLayout.NORTH);
            JPanel balamCheckWrap = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
            balamCheckWrap.setOpaque(false);
            balamCheckWrap.setPreferredSize(new Dimension(currentChartDim.width, footerH));
            balamCheckWrap.add(balamCheckBox);
            slot1South.add(balamCheckWrap, BorderLayout.SOUTH);
            slot1.add(slot1South, BorderLayout.SOUTH);
            balamPlaced = true;
        } else {
            slot1.add(horaSlider, BorderLayout.SOUTH);
        }
        chartsPanel.add(slot1);

        if (p1Horo != null) {
            JPanel slot2 = new JPanel(new BorderLayout(0, UIUtil.scalePx(4)));
            slot2.setOpaque(false);
            slot2.add(createPersonChart(isTamil ? "நபர் 1" : "Person 1", p1Horo), BorderLayout.CENTER);
            JPanel balamCheckWrap = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
            balamCheckWrap.setOpaque(false);
            balamCheckWrap.setPreferredSize(new Dimension(currentChartDim.width, footerH));
            balamCheckWrap.add(balamCheckBox);
            slot2.add(balamCheckWrap, BorderLayout.SOUTH);
            chartsPanel.add(slot2);
            balamPlaced = true;
        }

        if (p2Horo != null) {
            JPanel slot3 = new JPanel(new BorderLayout(0, UIUtil.scalePx(4)));
            slot3.setOpaque(false);
            slot3.add(createPersonChart(isTamil ? "நபர் 2" : "Person 2", p2Horo), BorderLayout.CENTER);
            if (!balamPlaced) {
                JPanel balamCheckWrap = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
                balamCheckWrap.setOpaque(false);
                balamCheckWrap.setPreferredSize(new Dimension(currentChartDim.width, footerH));
                balamCheckWrap.add(balamCheckBox);
                slot3.add(balamCheckWrap, BorderLayout.SOUTH);
                balamPlaced = true;
            } else {
                slot3.add(Box.createRigidArea(new Dimension(currentChartDim.width, footerH)), BorderLayout.SOUTH);
            }
            chartsPanel.add(slot3);
        }

        if (!balamPlaced && balamCheckBox.isSelected()) {
            hideBalamFlyout();
        }

        resizeChartViewport();
        chartsPanel.revalidate();
        chartsPanel.repaint();
    }

    /** Fit the chart strip to the actual padded right column, including its border. */
    private void resizeChartViewport() {
        if (chartScrollPane == null || flyoutHost == null) return;
        int containerW = getContainerWidthPx();
        int leftReserve = UIUtil.isTightLogicalWidth(containerW, 920) ? 0 : getEffectiveLeftColumnWidth();
        int available = flyoutHost.getWidth();
        if (available <= 0) available = Math.max(100, containerW - leftReserve - UIUtil.scalePx(50));
        int count = Math.max(1, chartsPanel.getComponentCount());
        int w = currentChartDim.width;
        int gap = UIUtil.scalePx(10);
        int pad = UIUtil.scalePx(18);
        int fit = 1;
        for (int k = count; k >= 1; k--) {
            int requiredW = k * w + (k - 1) * gap + pad;
            if (requiredW <= available) {
                fit = k;
                break;
            }
        }
        int gridW = fit * w + (fit - 1) * gap + pad;
        int width = Math.min(available, gridW);
        int scrollHeight = count > fit || width < gridW
            ? chartScrollPane.getHorizontalScrollBar().getPreferredSize().height : 0;
        int footerH = UIUtil.scalePx(30);
        chartScrollPane.setPreferredSize(new Dimension(width, currentChartDim.height + footerH + UIUtil.scalePx(12) + scrollHeight));
        chartScrollPane.revalidate();
    }

    private static String htmlEscape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private Chart createPersonChart(final String role, final Horoscope person) {
        Chart personChart = new Chart(new PlanetChartData(Varga.Rasi, person.getPlanetaryInfo()) {
            public String getChartName() {
                return role + "\nRasi";
            }
        }, currentChartDim);
        personChart.setClampFontToChartBounds(true);
        personChart.setSmartPlanetLayout(true);
        return personChart;
    }

    private JPanel createPeopleToolbar() {
        JPanel bar = new JPanel(UIUtil.createWrapFlowLayout(java.awt.FlowLayout.LEFT, UIUtil.scalePx(8), UIUtil.scalePx(3)));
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
        person1Btn = createRoundedButton(p1Label, java.awt.Font.BOLD);
        person2Btn = createRoundedButton(p2Label, java.awt.Font.PLAIN);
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
        clearBoundWindow();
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

    private void openEditDateTimeDialog() {
        java.util.Date effective = getEffectiveInstant();
        app.astrosoft.ui.dlg.MuhurtaConfigDialog dlg = new app.astrosoft.ui.dlg.MuhurtaConfigDialog(
            null,
            effective != null ? effective : selectedDate,
            effective != null ? effective : selectedTime,
            selectedPlace,
            new app.astrosoft.ui.dlg.MuhurtaConfigDialog.ConfigListener() {
                public void configChanged(java.util.Date date, java.util.Date time, app.astrosoft.beans.Place place) {
                    boolean placeChanged = (selectedPlace == null && place != null)
                            || (selectedPlace != null && !selectedPlace.equals(place));
                    selectedDate = date;
                    selectedTime = time;
                    selectedPlace = place;
                    previewInstant = null;
                    if (horaSlider != null && horaSlider.isEnabled()) {
                        if (placeChanged || !horaSlider.containsInstant(time)) {
                            clearBoundWindow();
                        } else {
                            syncingSlider = true;
                            try {
                                horaSlider.setSelectedInstant(time);
                            } finally {
                                syncingSlider = false;
                            }
                        }
                    }
                    notifyDocumentModified();
                    updateView();
                }
            }
        );
        dlg.showDialog();
    }

    private JPanel createTablePanel() {
        summaryInspectorPanel = UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 15, 12);
        summaryInspectorPanel.setOpaque(false);

        final int arc = UIUtil.scalePx(10);
        JPanel enclosingBox = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                UIConsts.ChartTheme theme = UIConsts.getChartTheme();
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                g2.setColor(theme.getBorderColor());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        enclosingBox.setOpaque(false);
        enclosingBox.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        enclosingBox.add(summaryInspectorPanel, BorderLayout.CENTER);

        JPanel contentStack = new JPanel(new BorderLayout(0, UIUtil.scalePx(10)));
        contentStack.setOpaque(false);
        contentStack.add(enclosingBox, BorderLayout.NORTH);
        contentStack.add(createBottomPanel(), BorderLayout.SOUTH);

        JPanel scrollWrapper = UIUtil.createViewportTrackingPanel(new BorderLayout(0, 0), 0, 0, 0, 0);
        scrollWrapper.setOpaque(false);
        scrollWrapper.add(contentStack, BorderLayout.NORTH);

        javax.swing.JScrollPane inspectorScroll = new javax.swing.JScrollPane(
                scrollWrapper,
                javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        inspectorScroll.setBorder(BorderFactory.createEmptyBorder());
        inspectorScroll.setOpaque(false);
        inspectorScroll.getViewport().setOpaque(false);
        inspectorScroll.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));

        JPanel leftCol = new JPanel(new BorderLayout(0, 0));
        leftCol.setBackground(SCREEN_BG);
        int initW = getEffectiveLeftColumnWidth();
        currentLeftColWidth = initW;
        leftCol.setPreferredSize(new Dimension(initW, UIUtil.scalePx(480)));
        leftCol.add(inspectorScroll, BorderLayout.CENTER);

        return leftCol;
    }
    
    private JPanel createBottomPanel() {
        UIConsts.ChartTheme theme = UIConsts.getChartTheme();

        JPanel actionRow = new JPanel(UIUtil.createWrapFlowLayout(java.awt.FlowLayout.RIGHT, UIUtil.scalePx(8), UIUtil.scalePx(2)));
        actionRow.setOpaque(false);

        ModernButton summarizeBtn = ModernButton.createSecondary("Summarize");
        summarizeBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        summarizeBtn.setForeground(theme.getLabelColor());
        summarizeBtn.setPreferredSize(null);
        summarizeBtn.setBorder(BorderFactory.createEmptyBorder(
                UIUtil.scalePx(4), UIUtil.scalePx(12), UIUtil.scalePx(4), UIUtil.scalePx(12)));
        summarizeBtn.setToolTipText("Open plain-text summary of Muhurta and planetary positions");
        summarizeBtn.addActionListener(e -> showSummaryDialog());

        ModernButton editBtn = ModernButton.createSecondary("Edit Date/Time");
        editBtn.setFont(UIUtil.getFont(Font.BOLD, 11));
        editBtn.setForeground(theme.getLabelColor());
        editBtn.setPreferredSize(null);
        editBtn.setBorder(BorderFactory.createEmptyBorder(
                UIUtil.scalePx(4), UIUtil.scalePx(12), UIUtil.scalePx(4), UIUtil.scalePx(12)));
        editBtn.addActionListener(e -> openEditDateTimeDialog());

        actionRow.add(summarizeBtn);
        actionRow.add(editBtn);
        return actionRow;
    }

    private void showSummaryDialog() {
        java.util.Date effective = getEffectiveInstant();
        app.astrosoft.core.MyMuhurta muhurta = effective != null
                ? new app.astrosoft.core.MyMuhurta(effective, effective, selectedPlace, person1Profile != null ? person1Profile : person2Profile)
                : createMuhurta();
        app.astrosoft.ui.dlg.MuhurtaSummaryDialog dlg = new app.astrosoft.ui.dlg.MuhurtaSummaryDialog(
            javax.swing.SwingUtilities.getWindowAncestor(this),
            muhurta,
            selectedPlace,
            person1Profile,
            person2Profile
        );
        dlg.setVisible(true);
    }

    private javax.swing.JButton createRoundedButton(String text, int fontStyle) {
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
        button.setBorder(BorderFactory.createEmptyBorder(
                UIUtil.scalePx(4), UIUtil.scalePx(12), UIUtil.scalePx(4), UIUtil.scalePx(12)));
        button.setMargin(new java.awt.Insets(2, 6, 2, 6));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        button.setFont(UIUtil.getFont(fontStyle, 11));
        return button;
    }

    public javax.swing.JButton getPerson1Btn() {
        return person1Btn;
    }

    public javax.swing.JButton getPerson2Btn() {
        return person2Btn;
    }
}
