package app.astrosoft.ui.comp;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

import app.astrosoft.beans.BalamDateCell;
import app.astrosoft.beans.BalamMatchCell;
import app.astrosoft.beans.BalamRowBean;
import app.astrosoft.beans.BalamWindowDetails;
import app.astrosoft.beans.BalamWindowDetails.SubhaHoraSlice;
import app.astrosoft.beans.ChandraBalamResult;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.TaraBalamResult;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.TableStyle;
import app.astrosoft.core.BalamFilterMode;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MuhurtaWindowsCalculator;
import app.astrosoft.core.MyMuhurta;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.modern.ModernButton;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.DefaultColumnMetaData;
import app.astrosoft.ui.table.DefaultTable;
import app.astrosoft.ui.table.MapTableRow;
import app.astrosoft.ui.table.TableData;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

public class BalamCalendarPanel extends JPanel {
    private final java.util.function.BiConsumer<Date, Date> updateAction;
    private java.util.function.Consumer<SubhaHoraSlice> sliceSelectionListener;
    private java.util.function.BiConsumer<SubhaHoraSlice, Date> sliceAutoBindListener;
    private Runnable dateRowChangedListener;
    private JComboBox<BalamFilterMode> filterCombo;
    private JCheckBox hideZeroRowsCheck;
    private MyMuhurta muhurta;
    private int currentYear;
    private int currentMonth;

    private AstrosoftTable table;
    private AstrosoftTableModel tableModel;
    private JComboBox<String> monthChoice;
    private JComboBox<Integer> yearChoice;
    private boolean syncingMonthChoices;
    private boolean syncingFilterMode;
    private java.util.function.Consumer<BalamFilterMode> filterModeChangeListener;
    private MuhurtaProfile partnerProfile;
    private MuhurtaProfile primaryProfile;
    private String primaryLabel = "Person";
    private String partnerLabel = "Person";

    private TimeRibbonBar timeRibbon;
    private JLabel ribbonTitleLabel;
    private JLabel ribbonSpanLabel;
    private PillBadge sliceSummaryLabel;
    private DefaultListModel<SubhaHoraSlice> sliceListModel;
    private JList<SubhaHoraSlice> sliceList;
    private VerdictBanner verdictBanner;
    private JPanel inspectorGridPanel;
    private javax.swing.JTextArea abhijitLabel;
    private javax.swing.JTextArea brahmaLabel;
    private RoundedPanel chartCheckBox;
    private JLabel chartCheckTitleLabel;
    private JTextArea chartCheckTextArea;

    private BalamWindowDetails currentDetails;
    private Nakshathra currentTransitNak;
    private Rasi currentTransitRasi;

    private SwingWorker<TableData<MapTableRow>, Void> tableWorker;
    private long tableRequest;
    private SwingWorker<BalamWindowDetails, Void> detailsWorker;
    private long detailsRequest;
    private boolean syncingSliceSelection;
    private boolean syncingTableSelection;
    private Date selectedWindowStart;
    private Date selectedWindowEnd;
    private JScrollPane scrollPane;

    public JComboBox<BalamFilterMode> getFilterCombo() {
        return filterCombo;
    }

    public JCheckBox getHideZeroRowsCheck() {
        return hideZeroRowsCheck;
    }

    public JList<SubhaHoraSlice> getSliceList() {
        return sliceList;
    }

    public void setFilterModeChangeListener(java.util.function.Consumer<BalamFilterMode> listener) {
        this.filterModeChangeListener = listener;
    }

    public void setSliceSelectionListener(java.util.function.Consumer<SubhaHoraSlice> listener) {
        this.sliceSelectionListener = listener;
    }

    public void setSliceAutoBindListener(java.util.function.BiConsumer<SubhaHoraSlice, Date> listener) {
        this.sliceAutoBindListener = listener;
    }

    public void setDateRowChangedListener(Runnable listener) {
        this.dateRowChangedListener = listener;
    }

    public void setFilterMode(BalamFilterMode mode) {
        BalamFilterMode target = mode != null ? mode : BalamFilterMode.NONE;
        if (filterCombo == null || filterCombo.getSelectedItem() == target) {
            return;
        }
        syncingFilterMode = true;
        try {
            filterCombo.setSelectedItem(target);
            if (hideZeroRowsCheck != null) {
                hideZeroRowsCheck.setEnabled(target != BalamFilterMode.NONE);
            }
        } finally {
            syncingFilterMode = false;
        }
    }

    private void cancelTableRequest() {
        tableRequest++;
        if (tableWorker != null) tableWorker.cancel(true);
        tableWorker = null;
    }

    private void cancelDetailsRequest() {
        detailsRequest++;
        if (detailsWorker != null) detailsWorker.cancel(true);
        detailsWorker = null;
    }

    @Override
    public void removeNotify() {
        cancelTableRequest();
        cancelDetailsRequest();
        super.removeNotify();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (table != null && currentDetails == null && detailsWorker == null) {
            int selectedRow = table.getSelectedRow();
            if (selectedRow >= 0) {
                requestDetails(selectedRow, false);
            }
        }
    }

    public BalamCalendarPanel(MyMuhurta muhurta, java.util.function.BiConsumer<Date, Date> updateAction) {
        this(muhurta, updateAction, (MuhurtaProfile) null, (MuhurtaProfile) null);
    }

    public BalamCalendarPanel(MyMuhurta muhurta, java.util.function.BiConsumer<Date, Date> updateAction, Horoscope person1, Horoscope person2) {
        this(muhurta, updateAction, person1 != null ? new MuhurtaProfile(person1) : null, person2 != null ? new MuhurtaProfile(person2) : null);
    }

    public BalamCalendarPanel(MyMuhurta muhurta, java.util.function.BiConsumer<Date, Date> updateAction, MuhurtaProfile person1, MuhurtaProfile person2) {
        super();
        this.updateAction = updateAction;
        initComponents();
        setPeople(person1, person2);
        setContext(muhurta);

        setPreferredSize(UIUtil.scaleDim(800, 390));
        setMinimumSize(UIUtil.scaleDim(400, 220));
    }

    /** Refresh the context month without discarding the selected partner. */
    public void setContext(MyMuhurta muhurta) {
        if (muhurta == null) {
            throw new IllegalArgumentException("Muhurta context must not be null");
        }
        this.muhurta = muhurta;
        this.selectedWindowStart = null;
        this.selectedWindowEnd = null;
        this.currentDetails = null;
        Calendar cal = (Calendar) muhurta.getPanchang().getDate().clone();
        currentYear = cal.get(Calendar.YEAR);
        currentMonth = cal.get(Calendar.MONTH) + 1;
        updateTable();
    }

    public void setPeople(Horoscope person1, Horoscope person2) {
        setPeople(person1 != null ? new MuhurtaProfile(person1) : null,
                  person2 != null ? new MuhurtaProfile(person2) : null);
    }

    /** Shared selectors are owned by the main MyMuhurta screen. */
    public void setPeople(MuhurtaProfile person1, MuhurtaProfile person2) {
        MuhurtaProfile primary = person1 != null ? person1 : person2;
        primaryProfile = primary;
        partnerProfile = person1 != null ? person2 : null;
        String p1Name = (person1 != null && person1.getName() != null) ? person1.getName().trim() : "";
        String p2Name = (person2 != null && person2.getName() != null) ? person2.getName().trim() : "";
        primaryLabel = person1 != null ? (p1Name.isEmpty() ? "Person 1" : p1Name) : (p2Name.isEmpty() ? "Person 2" : p2Name);
        partnerLabel = !p2Name.isEmpty() ? p2Name : "Person 2";
    }

    private static String htmlEscape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final Color BODY_TEXT = new Color(30, 41, 59);
    private static final Color MUTED_TEXT = new Color(100, 116, 139);
    private static final Color PASS_GREEN = new Color(0x10, 0xB9, 0x81);
    private static final Color PASS_FG = new Color(0x15, 0x80, 0x3D);
    private static final Color PASS_BG = new Color(0xEC, 0xFD, 0xF5);
    private static final Color PASS_BORDER = new Color(0xA7, 0xF3, 0xD0);
    private static final Color FAIL_AMBER = new Color(0xD9, 0x77, 0x06);
    private static final Color AMBER_BG = new Color(0xFF, 0xFB, 0xEB);
    private static final Color AMBER_BORDER = new Color(0xFD, 0xE6, 0x8A);
    private static final Color FAIL_ROSE = new Color(0xE1, 0x1D, 0x48);
    private static final Color FAIL_FG = new Color(0xBE, 0x12, 0x3C);
    private static final Color FAIL_BG = new Color(0xFF, 0xF1, 0xF2);
    private static final Color FAIL_BORDER = new Color(0xFE, 0xCD, 0xD3);
    private static final Color RAHU_KALA_COLOR = new Color(0x88, 0x13, 0x37);
    private static final Color YAMA_KANDA_COLOR = new Color(0x64, 0x74, 0x8B);
    private static final Color ABHIJIT_COLOR = new Color(0xEA, 0xB3, 0x08);
    private static final Color BRAHMA_COLOR = new Color(0x4F, 0x46, 0xE5);

    private static Color blend(Color a, Color b, float bRatio) {
        float aRatio = 1f - bRatio;
        return new Color(
            Math.round(a.getRed() * aRatio + b.getRed() * bRatio),
            Math.round(a.getGreen() * aRatio + b.getGreen() * bRatio),
            Math.round(a.getBlue() * aRatio + b.getBlue() * bRatio)
        );
    }

    private static UIConsts.ChartTheme theme() {
        return UIConsts.getChartTheme();
    }

    private static Color themeHeaderBg() {
        return blend(theme().getBackground(), Color.WHITE, 0.25f);
    }

    private static Color themeTrackBg() {
        return blend(theme().getBackground(), theme().getBorderColor(), 0.22f);
    }

    private static Color themeSubtleBorder() {
        return blend(theme().getBorderColor(), Color.WHITE, 0.45f);
    }

    private static Color themeRowDivider() {
        return blend(theme().getBorderColor(), Color.WHITE, 0.72f);
    }

    private static Color themeTableHeaderBg() {
        return blend(theme().getBackground(), theme().getBorderColor(), 0.28f);
    }

    private static Color themeTableAltBg() {
        return blend(theme().getBackground(), Color.WHITE, 0.55f);
    }

    private static Color themeSelBg() {
        return blend(theme().getPrimaryAccentColor(), Color.WHITE, 0.88f);
    }

    private static Color themeAccent() {
        return theme().getPrimaryAccentColor();
    }

    private static Color themeTitleFg() {
        return theme().getLabelColor();
    }

    private static Color themeCalloutBg() {
        return blend(theme().getPrimaryAccentColor(), Color.WHITE, 0.93f);
    }

    private static Color themeCalloutBorder() {
        return blend(theme().getPrimaryAccentColor(), Color.WHITE, 0.74f);
    }

    @Override
    public Dimension getMinimumSize() {
        Container parent = getParent();
        if (parent != null && parent.getWidth() > 0 && parent.getHeight() > 0) {
            int w = Math.min(UIUtil.scalePx(400), parent.getWidth() / 2);
            int h = Math.min(UIUtil.scalePx(220), (int) (parent.getHeight() * 0.45));
            return new Dimension(Math.max(100, w), Math.max(100, h));
        }
        return UIUtil.scaleDim(400, 220);
    }

    private static ModernButton createNavButton(String text) {
        ModernButton btn = ModernButton.createSecondary(text);
        btn.setFont(UIUtil.getFont(Font.BOLD, 11));
        btn.setForeground(themeTitleFg());
        btn.setPreferredSize(null);
        btn.setBorder(BorderFactory.createEmptyBorder(
                UIUtil.scalePx(4), UIUtil.scalePx(12), UIUtil.scalePx(4), UIUtil.scalePx(12)));
        return btn;
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(theme().getBorderColor(), 1));

        JPanel topPanel = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.CENTER, UIUtil.scalePx(12), UIUtil.scalePx(2)));
        topPanel.setBackground(themeHeaderBg());
        topPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, themeSubtleBorder()),
            BorderFactory.createEmptyBorder(2, UIUtil.scalePx(8), 2, UIUtil.scalePx(8))
        ));
        JPanel navigationPanel = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.CENTER, UIUtil.scalePx(6), UIUtil.scalePx(4)));
        navigationPanel.setOpaque(false);
        JButton prevBtn = createNavButton("< Prev Month");
        JButton nextBtn = createNavButton("Next Month >");

        prevBtn.addActionListener(e -> {
            currentMonth--;
            if (currentMonth < 1) { currentMonth = 12; currentYear--; }
            updateTable();
        });

        nextBtn.addActionListener(e -> {
            currentMonth++;
            if (currentMonth > 12) { currentMonth = 1; currentYear++; }
            updateTable();
        });

        monthChoice = new JComboBox<>(new String[] {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"});
        yearChoice = new JComboBox<>();
        monthChoice.setEditable(false);
        yearChoice.setEditable(false);
        monthChoice.setFont(UIUtil.getFont(Font.PLAIN, 11));
        yearChoice.setFont(UIUtil.getFont(Font.PLAIN, 11));
        monthChoice.setToolTipText("Choose calendar month");
        yearChoice.setToolTipText("Choose calendar year");
        java.awt.event.ActionListener chooseMonth = e -> {
            if (syncingMonthChoices || muhurta == null || yearChoice.getSelectedItem() == null) return;
            currentMonth = monthChoice.getSelectedIndex() + 1;
            currentYear = (Integer) yearChoice.getSelectedItem();
            updateTable();
        };
        monthChoice.addActionListener(chooseMonth);
        yearChoice.addActionListener(chooseMonth);
        navigationPanel.add(prevBtn);
        navigationPanel.add(monthChoice);
        navigationPanel.add(yearChoice);
        navigationPanel.add(nextBtn);
        topPanel.add(navigationPanel);

        hideZeroRowsCheck = new JCheckBox("Hide 0-match rows");
        hideZeroRowsCheck.setOpaque(false);
        hideZeroRowsCheck.setFocusable(false);
        hideZeroRowsCheck.setFont(UIUtil.getFont(Font.PLAIN, 11));
        hideZeroRowsCheck.setForeground(themeTitleFg());
        hideZeroRowsCheck.setEnabled(false);
        hideZeroRowsCheck.setToolTipText("Show only rows that match the selected Event Rule");
        hideZeroRowsCheck.addActionListener(e -> updateTable());

        JLabel ruleLabel = new JLabel("Event Rule:");
        ruleLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
        ruleLabel.setForeground(themeTitleFg());

        filterCombo = new JComboBox<>(BalamFilterMode.values());
        filterCombo.setSelectedItem(BalamFilterMode.NONE);
        filterCombo.setFocusable(false);
        filterCombo.setFont(UIUtil.getFont(Font.PLAIN, 11));
        filterCombo.setToolTipText("Filter or evaluate transit rows and Subha Hora Timings by Event Rule");
        filterCombo.addActionListener(e -> {
            BalamFilterMode mode = getActiveFilterMode();
            hideZeroRowsCheck.setEnabled(mode != BalamFilterMode.NONE);
            if (!syncingFilterMode && filterModeChangeListener != null) {
                filterModeChangeListener.accept(mode);
            }
            updateTable();
        });

        JPanel filterPanel = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.RIGHT, UIUtil.scalePx(8), UIUtil.scalePx(4)));
        filterPanel.setOpaque(false);
        filterPanel.add(hideZeroRowsCheck);
        filterPanel.add(ruleLabel);
        filterPanel.add(filterCombo);
        topPanel.add(filterPanel);
        add(topPanel, BorderLayout.NORTH);

        scrollPane = new JScrollPane();
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, themeSubtleBorder()));
        scrollPane.getViewport().setBackground(Color.WHITE);

        JPanel workbenchPanel = buildWorkbenchPanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, true, scrollPane, workbenchPanel);
        styleSplitPane(splitPane, true);
        splitPane.setResizeWeight(0.40);
        splitPane.setDividerLocation(UIUtil.scalePx(132));
        splitPane.setDividerSize(6);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setOneTouchExpandable(false);
        add(splitPane, BorderLayout.CENTER);
        CalendarResizeHandles.install(this);
    }

    private JPanel buildWorkbenchPanel() {
        JPanel workbench = new JPanel(new BorderLayout(0, 0));
        workbench.setBackground(Color.WHITE);

        // Top Time Ribbon strip with title + span on left, color legend on right
        JPanel ribbonContainer = new JPanel(new BorderLayout(0, 4));
        ribbonContainer.setBackground(themeHeaderBg());
        ribbonContainer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, themeSubtleBorder()),
            BorderFactory.createEmptyBorder(6, 10, 4, 10)
        ));

        JPanel ribbonHeader = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.LEFT, UIUtil.scalePx(8), UIUtil.scalePx(2)));
        ribbonHeader.setOpaque(false);
        JPanel ribbonTitleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ribbonTitleGroup.setOpaque(false);
        ribbonTitleLabel = new JLabel("Select a transit row to inspect Subha Hora Timings...");
        ribbonTitleLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
        ribbonTitleLabel.setForeground(themeTitleFg());
        ribbonSpanLabel = new JLabel("");
        ribbonSpanLabel.setFont(UIUtil.getFont(Font.PLAIN, 11));
        ribbonSpanLabel.setForeground(MUTED_TEXT);
        ribbonTitleGroup.add(ribbonTitleLabel);
        ribbonTitleGroup.add(Box.createHorizontalStrut(8));
        ribbonTitleGroup.add(ribbonSpanLabel);
        ribbonHeader.add(ribbonTitleGroup);

        JPanel legendPanel = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.LEFT, UIUtil.scalePx(10), 0));
        legendPanel.setOpaque(false);
        legendPanel.add(createLegendItem("Suitable", PASS_GREEN, false));
        legendPanel.add(createLegendItem("Tithi / Yoga Issue", FAIL_AMBER, true));
        legendPanel.add(createLegendItem("Excluded (Vara / Star)", FAIL_ROSE, false));
        legendPanel.add(createLegendItem("Rahu Kala", RAHU_KALA_COLOR, false));
        legendPanel.add(createLegendItem("Yama Kanda", YAMA_KANDA_COLOR, false));
        legendPanel.add(createLegendItem("Abhijit", ABHIJIT_COLOR, false));
        legendPanel.add(createLegendItem("Brahma Muhurta", BRAHMA_COLOR, false));
        ribbonHeader.add(legendPanel);

        ribbonContainer.add(ribbonHeader, BorderLayout.NORTH);
        timeRibbon = new TimeRibbonBar();
        ribbonContainer.add(timeRibbon, BorderLayout.CENTER);
        workbench.add(ribbonContainer, BorderLayout.NORTH);

        // Left: Subha Hora Timings card list
        JPanel leftPanel = new JPanel(new BorderLayout(0, 0));
        leftPanel.setBackground(Color.WHITE);
        JPanel leftHeader = new JPanel(UIUtil.createWrapFlowLayout(FlowLayout.LEFT, UIUtil.scalePx(6), UIUtil.scalePx(2)));
        leftHeader.setBackground(themeHeaderBg());
        leftHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, themeSubtleBorder()),
            BorderFactory.createEmptyBorder(5, UIUtil.scalePx(10), 5, UIUtil.scalePx(10))
        ));
        JPanel leftTitleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftTitleGroup.setOpaque(false);
        JLabel timingsHeader = new JLabel("Subha Hora Timings");
        timingsHeader.setFont(UIUtil.getFont(Font.BOLD, 11));
        timingsHeader.setForeground(themeTitleFg());
        JLabel timingsSub = new JLabel("  (all timings shown; click to inspect)");
        timingsSub.setFont(UIUtil.getFont(Font.PLAIN, 10));
        timingsSub.setForeground(MUTED_TEXT);
        leftTitleGroup.add(timingsHeader);
        leftTitleGroup.add(timingsSub);

        sliceSummaryLabel = new PillBadge();
        sliceSummaryLabel.setVisible(false);
        leftHeader.add(leftTitleGroup);
        leftHeader.add(sliceSummaryLabel);

        sliceListModel = new DefaultListModel<>();
        sliceList = new JList<>(sliceListModel);
        sliceList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sliceList.setCellRenderer(new SliceListRenderer());
        FontMetrics tfm = sliceList.getFontMetrics(UIUtil.getFont(Font.BOLD, 11));
        FontMetrics pfm = sliceList.getFontMetrics(UIUtil.getFont(Font.BOLD, 10));
        sliceList.setFixedCellHeight(tfm.getHeight() + pfm.getHeight() + UIUtil.scalePx(20));
        sliceList.setBackground(Color.WHITE);
        sliceList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateInspectorForSelectedSlice();
                timeRibbon.repaint();
                if (!syncingSliceSelection) {
                    SubhaHoraSlice selected = sliceList.getSelectedValue();
                    if (selected != null) {
                        notifySliceSelected(selected);
                    }
                }
            }
        });
        sliceList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = sliceList.locationToIndex(e.getPoint());
                if (idx >= 0 && idx == sliceList.getSelectedIndex() && !syncingSliceSelection) {
                    Rectangle cellBounds = sliceList.getCellBounds(idx, idx);
                    if (cellBounds != null && cellBounds.contains(e.getPoint())) {
                        SubhaHoraSlice selected = sliceList.getModel().getElementAt(idx);
                        if (selected != null) {
                            notifySliceSelected(selected);
                        }
                    }
                }
            }
        });
        JScrollPane leftScroll = new JScrollPane(sliceList);
        leftScroll.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        leftScroll.getViewport().setBackground(Color.WHITE);
        leftScroll.setMinimumSize(UIUtil.scaleDim(220, 60));
        leftPanel.add(leftHeader, BorderLayout.NORTH);
        leftPanel.add(leftScroll, BorderLayout.CENTER);

        // Right: Panchanga Details Inspector + Update Muhurta button
        JPanel rightPanel = new JPanel(new BorderLayout(0, 0));
        rightPanel.setBackground(Color.WHITE);

        JPanel rightHeader = new JPanel(new BorderLayout(6, 0));
        rightHeader.setBackground(themeHeaderBg());
        rightHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, themeSubtleBorder()),
            BorderFactory.createEmptyBorder(4, UIUtil.scalePx(10), 4, UIUtil.scalePx(10))
        ));
        JLabel detailsHeader = new JLabel("Panchanga Details");
        detailsHeader.setFont(UIUtil.getFont(Font.BOLD, 11));
        detailsHeader.setForeground(themeTitleFg());

        rightHeader.add(detailsHeader, BorderLayout.WEST);

        JPanel inspectorContent = UIUtil.createViewportTrackingBoxPanel(BoxLayout.Y_AXIS, 8, 12, 8, 12);
        inspectorContent.setBackground(Color.WHITE);

        verdictBanner = new VerdictBanner();
        verdictBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        verdictBanner.setVisible(false);

        inspectorGridPanel = new JPanel();
        inspectorGridPanel.setLayout(new BoxLayout(inspectorGridPanel, BoxLayout.Y_AXIS));
        inspectorGridPanel.setBackground(Color.WHITE);
        inspectorGridPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        abhijitLabel = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.PLAIN, 11), MUTED_TEXT);
        abhijitLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        brahmaLabel = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.PLAIN, 11), MUTED_TEXT);
        brahmaLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        chartCheckBox = new RoundedPanel(8, themeCalloutBg(), themeCalloutBorder());
        chartCheckBox.setLayout(new BorderLayout(0, 3));
        chartCheckBox.setBorder(BorderFactory.createEmptyBorder(7, 9, 7, 9));
        chartCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCheckTitleLabel = new JLabel("Muhurta Chart Check:");
        chartCheckTitleLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
        chartCheckTitleLabel.setForeground(themeAccent());
        chartCheckTextArea = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.PLAIN, 11), BODY_TEXT);
        chartCheckTextArea.setOpaque(false);
        chartCheckBox.add(chartCheckTitleLabel, BorderLayout.NORTH);
        chartCheckBox.add(chartCheckTextArea, BorderLayout.CENTER);

        inspectorContent.add(verdictBanner);
        inspectorContent.add(Box.createVerticalStrut(6));
        inspectorContent.add(inspectorGridPanel);
        inspectorContent.add(Box.createVerticalStrut(6));
        inspectorContent.add(abhijitLabel);
        inspectorContent.add(Box.createVerticalStrut(2));
        inspectorContent.add(brahmaLabel);
        inspectorContent.add(Box.createVerticalStrut(8));
        inspectorContent.add(chartCheckBox);
        inspectorContent.add(Box.createVerticalGlue());

        JScrollPane rightScroll = new JScrollPane(inspectorContent);
        rightScroll.setBorder(BorderFactory.createEmptyBorder());
        rightScroll.getViewport().setBackground(Color.WHITE);
        rightScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rightScroll.setMinimumSize(UIUtil.scaleDim(200, 60));
        rightScroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                inspectorContent.revalidate();
            }
        });

        rightPanel.add(rightHeader, BorderLayout.NORTH);
        rightPanel.add(rightScroll, BorderLayout.CENTER);

        JSplitPane bottomSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, leftPanel, rightPanel);
        styleSplitPane(bottomSplit, false);
        bottomSplit.setResizeWeight(0.55);
        bottomSplit.setDividerSize(5);
        bottomSplit.setContinuousLayout(true);
        bottomSplit.setBorder(BorderFactory.createEmptyBorder());
        bottomSplit.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> inspectorContent.revalidate());
        SwingUtilities.invokeLater(() -> bottomSplit.setDividerLocation(0.55));

        workbench.add(bottomSplit, BorderLayout.CENTER);
        return workbench;
    }

    private static JPanel createLegendItem(String text, Color color, boolean hatched) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JComponent swatch = new JComponent() {
            @Override
            public Dimension getPreferredSize() { return UIUtil.scaleDim(9, 9); }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 3, 3);
                if (hatched) {
                    g2.setColor(new Color(255, 255, 255, 130));
                    g2.drawLine(0, getHeight(), getWidth(), 0);
                }
                g2.dispose();
            }
        };
        JLabel lbl = new JLabel(text);
        lbl.setFont(UIUtil.getFont(Font.PLAIN, 10));
        lbl.setForeground(MUTED_TEXT);
        p.add(swatch);
        p.add(lbl);
        return p;
    }

    private void notifySliceSelected(final SubhaHoraSlice slice) {
        if (slice == null || sliceSelectionListener == null) {
            return;
        }
        sliceSelectionListener.accept(slice);
    }

    /**
     * Refreshes Panchanga Details and Muhurta Chart Check for a previewed instant
     * without reloading the monthly Balam Calendar table or clearing sliceList selection.
     */
    public void refreshDetailsForInstant(Date previewInstant) {
        updateInspectorForSelectedSlice();
        updateChartCheckNote(getActiveFilterMode());
    }

    private BalamFilterMode getActiveFilterMode() {
        Object sel = filterCombo != null ? filterCombo.getSelectedItem() : null;
        return sel instanceof BalamFilterMode ? (BalamFilterMode) sel : BalamFilterMode.NONE;
    }

    private static void styleSplitPane(final JSplitPane sp, final boolean vertical) {
        sp.setContinuousLayout(true);
        sp.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            protected Component createDefaultNonContinuousLayoutDivider() {
                JPanel p = new JPanel();
                p.setOpaque(false);
                return p;
            }
            @Override
            public void finishedPaintingChildren(JSplitPane jc, Graphics g) {
                // Never paint the dark non-continuous ghost divider bar
            }
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        g.setColor(themeHeaderBg());
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(themeSubtleBorder());
                        if (vertical) {
                            g.drawLine(0, 0, getWidth(), 0);
                            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                        } else {
                            g.drawLine(0, 0, 0, getHeight());
                            g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                        }
                    }
                };
            }
        });
    }

    private void syncMonthChoices() {
        syncingMonthChoices = true;
        try {
            monthChoice.setSelectedIndex(currentMonth - 1);
            if (yearChoice.getItemCount() == 0 || currentYear < yearChoice.getItemAt(0)
                    || currentYear > yearChoice.getItemAt(yearChoice.getItemCount() - 1)) {
                yearChoice.removeAllItems();
                for (int year = Math.max(1, currentYear - 50); year <= currentYear + 50; year++) yearChoice.addItem(year);
            }
            yearChoice.setSelectedItem(currentYear);
        } finally { syncingMonthChoices = false; }
    }

    private void updateTable() {
        cancelTableRequest();
        cancelDetailsRequest();
        syncMonthChoices();

        final MyMuhurta context = muhurta;
        final int yearSnap = currentYear;
        final int monthSnap = currentMonth;
        final BalamFilterMode modeSnap = getActiveFilterMode();
        final boolean hideZeroSnap = modeSnap != BalamFilterMode.NONE && hideZeroRowsCheck != null && hideZeroRowsCheck.isSelected();
        final MuhurtaProfile partnerSnap = partnerProfile;
        final String primarySnap = primaryLabel;
        final String partnerSnapLabel = partnerLabel;

        if (!modeSnap.isEventCategory()) {
            TableData<MapTableRow> data = context.getBalamCalendarTable(yearSnap, monthSnap, partnerSnap, modeSnap, hideZeroSnap);
            applyTableData(data, partnerSnap, primarySnap, partnerSnapLabel);
            return;
        }

        clearWorkbench("Evaluating " + modeSnap + " timings...");

        final long reqId = tableRequest;
        tableWorker = new SwingWorker<TableData<MapTableRow>, Void>() {
            @Override
            protected TableData<MapTableRow> doInBackground() {
                return context.getBalamCalendarTable(yearSnap, monthSnap, partnerSnap, modeSnap, hideZeroSnap);
            }

            @Override
            protected void done() {
                if (isCancelled() || reqId != tableRequest) return;
                try {
                    applyTableData(get(), partnerSnap, primarySnap, partnerSnapLabel);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.CancellationException ignored) {
                } catch (java.util.concurrent.ExecutionException ex) {
                    clearWorkbench("Unable to load calendar: " + ex.getCause().getMessage());
                }
            }
        };
        tableWorker.execute();
    }

    private void applyTableData(TableData<MapTableRow> data, MuhurtaProfile partnerSnap,
            String primarySnap, String partnerSnapLabel) {
        DefaultColumnMetaData meta;
        if (partnerSnap == null) {
            meta = new DefaultColumnMetaData(
                AstrosoftTableColumn.Date,
                AstrosoftTableColumn.TaraBalam,
                AstrosoftTableColumn.ChandraBalam,
                AstrosoftTableColumn.Match
            );
        } else {
            meta = new DefaultColumnMetaData(
                AstrosoftTableColumn.Date,
                AstrosoftTableColumn.TaraBalam,
                AstrosoftTableColumn.ChandraBalam,
                AstrosoftTableColumn.SpouseTaraBalam,
                AstrosoftTableColumn.SpouseChandraBalam,
                AstrosoftTableColumn.Match
            );
        }

        tableModel = new AstrosoftTableModel(new DefaultTable(data, meta));
        table = new AstrosoftTable(tableModel, TableStyle.GRID) {
            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : themeTableAltBg());
                    c.setForeground(BODY_TEXT);
                } else {
                    c.setBackground(themeSelBg());
                    c.setForeground(themeTitleFg());
                }
                return c;
            }

            @Override
            public String getToolTipText(MouseEvent e) {
                Point p = e.getPoint();
                int row = rowAtPoint(p);
                int col = columnAtPoint(p);
                if (row >= 0 && col >= 0) {
                    Object val = getValueAt(row, col);
                    if (val instanceof TaraBalamResult) {
                        TaraBalamResult tr = (TaraBalamResult) val;
                        return "<html><body style='font-family:" + UIUtil.getHtmlFontFamily() + ";'><b>"
                            + htmlEscape(tr.getTara().getName()) + " (" + tr.getTara().getNumber() + ")</b><br>"
                            + "<i>" + htmlEscape(tr.getTara().getEffect()) + "</i></body></html>";
                    } else if (val instanceof ChandraBalamResult) {
                        ChandraBalamResult cr = (ChandraBalamResult) val;
                        return "<html><body style='font-family:" + UIUtil.getHtmlFontFamily() + ";'><b>"
                            + htmlEscape(cr.getHouse().getName()) + "</b><br>"
                            + "<i>" + htmlEscape(cr.getHouse().getEffect()) + "</i></body></html>";
                    }
                }
                return super.getToolTipText(e);
            }
        };

        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setGridColor(themeRowDivider());
        table.setRowHeight(UIUtil.scalePx(24));
        if (table.getTableHeader() != null) {
            table.getTableHeader().setBackground(themeTableHeaderBg());
            table.getTableHeader().setForeground(themeTitleFg());
            table.getTableHeader().setFont(UIUtil.getFont(Font.BOLD, 11));
            Dimension hdrDim = table.getTableHeader().getPreferredSize();
            table.getTableHeader().setPreferredSize(new Dimension(hdrDim.width, UIUtil.scalePx(26)));
        }

        table.setRowSelectionAllowed(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(themeSelBg());
        table.setSelectionForeground(themeTitleFg());

        table.setCellRenderer(new BalamDateCellRenderer(), AstrosoftTableColumn.Date);
        BalamStarRenderer starRenderer = new BalamStarRenderer();
        table.setCellRenderer(starRenderer, AstrosoftTableColumn.TaraBalam);
        table.setCellRenderer(starRenderer, AstrosoftTableColumn.ChandraBalam);
        if (partnerSnap != null) {
            table.setCellRenderer(starRenderer, AstrosoftTableColumn.SpouseTaraBalam);
            table.setCellRenderer(starRenderer, AstrosoftTableColumn.SpouseChandraBalam);
        }

        table.getColumnModel().getColumn(1).setHeaderValue(primarySnap + " \u2014 Tara");
        table.getColumnModel().getColumn(2).setHeaderValue(primarySnap + " \u2014 Chandra");
        if (partnerSnap != null) {
            table.getColumnModel().getColumn(3).setHeaderValue(partnerSnapLabel + " \u2014 Tara");
            table.getColumnModel().getColumn(4).setHeaderValue(partnerSnapLabel + " \u2014 Chandra");
        }
        table.getTableHeader().repaint();
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = table.getSelectedRow();
                boolean valid = selectedRow >= 0 && table.getValueAt(selectedRow, 0) instanceof BalamDateCell;
                boolean userTriggered = !syncingTableSelection;
                if (userTriggered && dateRowChangedListener != null) {
                    dateRowChangedListener.run();
                }
                if (valid) {
                    BalamDateCell cell = (BalamDateCell) table.getValueAt(selectedRow, 0);
                    selectedWindowStart = new Date(cell.getRow().getStartTime().getTime());
                    selectedWindowEnd = new Date(cell.getRow().getEndTime().getTime());
                    requestDetails(selectedRow, userTriggered);
                } else {
                    requestDetails(-1, false);
                }
            }
        });

        scrollPane.setViewportView(table);
        int targetRow = findMatchingRow();
        if (targetRow >= 0) {
            syncingTableSelection = true;
            try {
                table.setRowSelectionInterval(targetRow, targetRow);
                table.scrollRectToVisible(table.getCellRect(targetRow, 0, true));
            } finally {
                syncingTableSelection = false;
            }
        } else {
            if (dateRowChangedListener != null) {
                dateRowChangedListener.run();
            }
            clearWorkbench("Select a row to inspect Subha Hora Timings...");
        }
    }

    private void clearWorkbench(String message) {
        currentDetails = null;
        if (ribbonTitleLabel != null) ribbonTitleLabel.setText(message);
        if (ribbonSpanLabel != null) ribbonSpanLabel.setText("");
        if (sliceSummaryLabel != null) sliceSummaryLabel.setVisible(false);
        if (sliceListModel != null) sliceListModel.clear();
        if (timeRibbon != null) timeRibbon.setData(0L, 0L, Collections.emptyList(), Collections.emptyList());
        if (verdictBanner != null) verdictBanner.setVisible(false);
        if (inspectorGridPanel != null) {
            inspectorGridPanel.removeAll();
            inspectorGridPanel.revalidate();
            inspectorGridPanel.repaint();
        }
        if (abhijitLabel != null) abhijitLabel.setText("");
        if (brahmaLabel != null) brahmaLabel.setText("");
        updateChartCheckNote(getActiveFilterMode());
    }

    private void updateChartCheckNote(BalamFilterMode mode) {
        if (chartCheckTitleLabel == null || chartCheckTextArea == null) return;
        BalamFilterMode effective = mode != null ? mode : BalamFilterMode.NONE;
        chartCheckTitleLabel.setText("Muhurta Chart Check (" + effective + "):");
        chartCheckTitleLabel.setForeground(themeAccent());
        if (chartCheckBox != null) {
            chartCheckBox.setColors(themeCalloutBg(), themeCalloutBorder());
        }
        chartCheckTextArea.setText(effective.getChartCheckNote());
    }

    private int findMatchingRow() {
        if (table == null || table.getRowCount() == 0) return -1;
        if (selectedWindowStart != null) {
            long targetStart = selectedWindowStart.getTime();
            for (int r = 0; r < table.getRowCount(); r++) {
                Object val = table.getValueAt(r, 0);
                if (val instanceof BalamDateCell) {
                    BalamDateCell cell = (BalamDateCell) val;
                    if (cell.getRow() != null && cell.getRow().getStartTime() != null) {
                        if (cell.getRow().getStartTime().getTime() == targetStart) {
                            return r;
                        }
                    }
                }
            }
        }
        if (muhurta != null && muhurta.getEventInstant() != null) {
            long eventMin = BoundedHoraSlider.floorToMinute(muhurta.getEventInstant().getTime());
            for (int r = 0; r < table.getRowCount(); r++) {
                Object val = table.getValueAt(r, 0);
                if (val instanceof BalamDateCell) {
                    BalamDateCell cell = (BalamDateCell) val;
                    if (cell.getRow() != null && cell.getRow().getStartTime() != null && cell.getRow().getEndTime() != null) {
                        long startMin = BoundedHoraSlider.floorToMinute(cell.getRow().getStartTime().getTime());
                        long endMin = BoundedHoraSlider.floorToMinute(cell.getRow().getEndTime().getTime());
                        if (eventMin >= startMin && eventMin <= endMin) {
                            return r;
                        }
                    }
                }
            }
        }
        return -1;
    }

    /** UI lifecycle only: snapshot selection, schedule Core, ignore stale completions. */
    private void requestDetails(int row, final boolean autoBindAtStart) {
        cancelDetailsRequest();
        if (row < 0 || table == null || !(table.getValueAt(row, 0) instanceof BalamDateCell)) {
            clearWorkbench("Select a row to inspect Subha Hora Timings...");
            return;
        }
        final BalamDateCell cell = (BalamDateCell) table.getValueAt(row, 0);
        final BalamRowBean rowBean = cell.getRow();
        final MuhurtaProfile partnerSnap = partnerProfile;
        final BalamFilterMode modeSnap = getActiveFilterMode();
        final Nakshathra nak = rowBean.getTransitNakshathra();
        final Rasi rasi = rowBean.getTransitRasi();

        EnumSet<Nakshathra> foundMatches = EnumSet.noneOf(Nakshathra.class);
        for (int c = 0; c < table.getColumnCount(); c++) {
            Object val = table.getValueAt(row, c);
            if (val instanceof BalamMatchCell) {
                foundMatches = ((BalamMatchCell) val).getMatches();
                break;
            }
        }
        final EnumSet<Nakshathra> matches = foundMatches;
        final MyMuhurta context = muhurta;
        final long request = detailsRequest;

        clearWorkbench("Loading Subha Hora Timings...");
        detailsWorker = new SwingWorker<BalamWindowDetails, Void>() {
            @Override
            protected BalamWindowDetails doInBackground() {
                return context.getBalamWindowDetails(rowBean, partnerSnap, matches, modeSnap);
            }

            @Override
            protected void done() {
                if (isCancelled() || request != detailsRequest) return;
                detailsWorker = null;
                try {
                    BalamWindowDetails details = get();
                    populateWorkbench(details, nak, rasi, context, modeSnap, autoBindAtStart);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.CancellationException ignored) {
                } catch (java.util.concurrent.ExecutionException ex) {
                    clearWorkbench("Unable to load timings: " + ex.getCause().getMessage());
                }
            }
        };
        detailsWorker.execute();
    }

    private void populateWorkbench(BalamWindowDetails details, Nakshathra nak, Rasi rasi,
            MyMuhurta context, BalamFilterMode mode, boolean autoBindAtStart) {
        currentDetails = details;
        currentTransitNak = nak;
        currentTransitRasi = rasi;

        SimpleDateFormat spanFmt = new SimpleDateFormat("dd MMM yyyy, hh:mm a z", Locale.ENGLISH);
        spanFmt.setTimeZone(details.getTimeZone());
        ribbonTitleLabel.setText(nak + " in " + rasi + " (" + nak.getLord() + ")");
        String arrow = normalizeArrows(" \u2192 ");
        ribbonSpanLabel.setText(spanFmt.format(details.getStart()) + arrow + spanFmt.format(details.getEnd()));

        List<SubhaHoraSlice> slices = details.getSubhaHoraSlices();
        timeRibbon.setData(details.getStart().getTime(), details.getEnd().getTime(), slices, collectExtraRibbonWindows(details));

        int passCount = 0;
        for (SubhaHoraSlice s : slices) {
            if (s.isSuitable()) passCount++;
        }
        if (slices.isEmpty()) {
            sliceSummaryLabel.setPill("0 timings", themeTrackBg(), themeSubtleBorder(), MUTED_TEXT);
        } else if (mode == BalamFilterMode.NONE) {
            sliceSummaryLabel.setPill(slices.size() + " timings", themeTrackBg(), themeSubtleBorder(), themeTitleFg());
        } else if (passCount > 0) {
            sliceSummaryLabel.setPill(passCount + " of " + slices.size() + " suitable", PASS_BG, PASS_BORDER, PASS_FG);
        } else {
            sliceSummaryLabel.setPill("0 of " + slices.size() + " suitable", FAIL_BG, FAIL_BORDER, FAIL_FG);
        }

        // Atomic model population + smart default selection
        DefaultListModel<SubhaHoraSlice> newModel = new DefaultListModel<>();
        for (SubhaHoraSlice s : slices) {
            newModel.addElement(s);
        }
        sliceListModel = newModel;
        sliceList.setModel(newModel);

        int matchedIdx = -1;
        int selIdx = -1;
        if (!slices.isEmpty()) {
            if (autoBindAtStart) {
                selIdx = findDefaultSliceIndex(slices, null);
            } else {
                Date eventInstant = context != null ? context.getEventInstant() : null;
                matchedIdx = findMatchingSliceIndex(slices, eventInstant);
                selIdx = matchedIdx >= 0 ? matchedIdx : findDefaultSliceIndex(slices, eventInstant);
            }
            syncingSliceSelection = true;
            try {
                sliceList.setSelectedIndex(selIdx);
                sliceList.ensureIndexIsVisible(selIdx);
            } finally {
                syncingSliceSelection = false;
            }
        }
        updateInspectorForSelectedSlice();
        updateChartCheckNote(mode);
        if (autoBindAtStart && selIdx >= 0 && !slices.isEmpty()) {
            notifySliceSelected(slices.get(selIdx));
        } else if (!autoBindAtStart && matchedIdx >= 0 && sliceAutoBindListener != null && context != null && context.getEventInstant() != null) {
            sliceAutoBindListener.accept(slices.get(matchedIdx), context.getEventInstant());
        }
    }

    public static int findMatchingSliceIndex(List<SubhaHoraSlice> slices, Date eventInstant) {
        if (slices == null || slices.isEmpty() || eventInstant == null) {
            return -1;
        }
        long targetMin = BoundedHoraSlider.floorToMinute(eventInstant.getTime());
        for (int i = 0; i < slices.size(); i++) {
            SubhaHoraSlice s = slices.get(i);
            long startMin = BoundedHoraSlider.floorToMinute(s.getStart());
            long endMin = BoundedHoraSlider.floorToMinute(s.getEnd());
            if (targetMin >= startMin && targetMin <= endMin) {
                return i;
            }
        }
        return -1;
    }

    private int findDefaultSliceIndex(List<SubhaHoraSlice> slices, Date eventInstant) {
        int matched = findMatchingSliceIndex(slices, eventInstant);
        if (matched >= 0) {
            return matched;
        }
        for (int i = 0; i < slices.size(); i++) {
            if (slices.get(i).isSuitable()) {
                return i;
            }
        }
        return 0;
    }

    private void updateInspectorForSelectedSlice() {
        inspectorGridPanel.removeAll();
        if (currentDetails == null) {
            verdictBanner.setVisible(false);
            inspectorGridPanel.revalidate();
            inspectorGridPanel.repaint();
            return;
        }
        BalamFilterMode mode = getActiveFilterMode();
        SubhaHoraSlice slice = sliceList != null ? sliceList.getSelectedValue() : null;

        if (slice == null) {
            verdictBanner.setState(null, themeHeaderBg(), themeSubtleBorder(), MUTED_TEXT,
                "No Subha Hora Timings overlap this transit window (Update uses window start).");
            addGridRow("Transit Star", currentTransitNak + " in " + currentTransitRasi + " (" + currentTransitNak.getLord() + ")");
        } else {
            if (slice.isSuitable()) {
                verdictBanner.setState(Boolean.TRUE, PASS_BG, PASS_BORDER, PASS_FG,
                    mode == BalamFilterMode.NONE
                        ? "Subha Hora Timing (No Event Rule Filter Active)"
                        : "Suitable for " + mode);
            } else {
                boolean isVaraOrStar = hasVaraOrStarReason(slice);
                verdictBanner.setState(Boolean.FALSE,
                    isVaraOrStar ? FAIL_BG : AMBER_BG,
                    isVaraOrStar ? FAIL_BORDER : AMBER_BORDER,
                    isVaraOrStar ? FAIL_FG : FAIL_AMBER,
                    "Not Suitable: " + String.join(", ", slice.getReasons()));
            }

            SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
            tf.setTimeZone(currentDetails.getTimeZone());
            SimpleDateFormat dtf = new SimpleDateFormat("dd MMM, hh:mm a z", Locale.ENGLISH);
            dtf.setTimeZone(currentDetails.getTimeZone());
            String timingStr = dtf.format(new Date(slice.getStart())) + " - " + tf.format(new Date(slice.getEnd()))
                + (slice.isPartial() ? " (partial)" : "");

            addGridRow("Subha Hora Timing", timingStr);
            addGridRow("Civil Date", normalizeArrows(slice.getCivilDateDisplay()));
            addGridRow("Transit Star", currentTransitNak + " in " + currentTransitRasi);
            addGridRow("Solar Vara", slice.getVara() != null ? slice.getVara().toString() : "-");
            addGridRow("Hora Lord", normalizeArrows(slice.getHoraLordDisplay()));
            addGridRow("Paksha & Thithi", (slice.getPaksha() != null ? slice.getPaksha() + " " : "")
                + (slice.getThithi() != null ? slice.getThithi().toString() : "-"));
            addGridRow("Amirthathi Yoga", slice.getAmirthathiYoga() != null ? slice.getAmirthathiYoga().toString() : "-");
            addGridRow("Nitya Yoga", normalizeArrows(slice.getNityaYogaDisplay()));
            addGridRow("Karana", normalizeArrows(slice.getKaranaDisplay()));
        }

        abhijitLabel.setText("Abhijit Muhurta: " + formatOtherTiming("Abhijit Muhurta"));
        brahmaLabel.setText("Brahma Muhurta: " + formatOtherTiming("Brahma Muhurta"));

        inspectorGridPanel.revalidate();
        inspectorGridPanel.repaint();
    }

    private String formatOtherTiming(String kind) {
        if (currentDetails == null) return "Not Applicable";
        StringBuilder sb = new StringBuilder();
        for (MuhurtaWindowsCalculator.Window w : currentDetails.getTimingWindows()) {
            if (kind.equals(w.kind)) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(MuhurtaWindowsCalculator.format(w, currentDetails.getTimeZone()));
            }
        }
        return sb.length() > 0 ? sb.toString() : "Not Applicable";
    }

    private static boolean hasVaraOrStarReason(SubhaHoraSlice s) {
        if (s == null) return false;
        for (String r : s.getReasons()) {
            if ("Tuesday".equals(r) || "Saturday".equals(r)
                    || r.startsWith("Star") || r.startsWith("Tara") || r.startsWith("Chandra")) {
                return true;
            }
        }
        return false;
    }

    private void addGridRow(String key, String value) {
        JPanel row = new JPanel(new BorderLayout(UIUtil.scalePx(10), 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, themeRowDivider()),
            BorderFactory.createEmptyBorder(4, 2, 4, 2)
        ));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel kLbl = new JLabel(key);
        kLbl.setFont(UIUtil.getFont(Font.PLAIN, 11));
        kLbl.setForeground(MUTED_TEXT);
        kLbl.setVerticalAlignment(SwingConstants.TOP);

        javax.swing.JTextArea vArea = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 11), BODY_TEXT);
        vArea.setText(value != null ? value : "");

        row.add(kLbl, BorderLayout.WEST);
        row.add(vArea, BorderLayout.CENTER);
        inspectorGridPanel.add(row);
    }

    private static String normalizeArrows(String text) {
        if (text == null || text.isEmpty()) return "-";
        Font f = UIUtil.getFont(Font.PLAIN, 11);
        if (!f.canDisplay('\u2192') && text.indexOf('\u2192') >= 0) {
            return text.replace("\u2192", "->");
        }
        return text;
    }

    /** Presentation only: retained for BalamWindowDetailsTest & MuhurtaWindowsCalculatorTest. */
    static String buildDetailsHtml(BalamWindowDetails details,
            Nakshathra nak, Rasi rasi) {
        StringBuilder sb = new StringBuilder("<html><body style='font-family:" + UIUtil.getHtmlFontFamily() + "; padding:8px;'><table width='100%' cellpadding='8'><tr><td width='57%' valign='top'>");
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a z", Locale.ENGLISH);
        dateFormat.setTimeZone(details.getTimeZone());
        sb.append("<div style='margin:0 0 6px 0;'><b>Start:</b> ")
          .append(htmlEscape(dateFormat.format(details.getStart())))
          .append("<br><b>End:</b> ").append(htmlEscape(dateFormat.format(details.getEnd())));
        if (details.getSunrises() != null && !details.getSunrises().isEmpty()) {
            SimpleDateFormat sunriseDayFormat = new SimpleDateFormat("MMM d", Locale.ENGLISH);
            sunriseDayFormat.setTimeZone(details.getTimeZone());
            SimpleDateFormat sunriseTimeFormat = new SimpleDateFormat("hh:mm a z", Locale.ENGLISH);
            sunriseTimeFormat.setTimeZone(details.getTimeZone());
            for (Date sunrise : details.getSunrises()) {
                sb.append("<br><b>Sunrise on ").append(sunriseDayFormat.format(sunrise)).append(":</b> ")
                  .append(htmlEscape(sunriseTimeFormat.format(sunrise)));
            }
        }
        sb.append("</div>");
        for (BalamWindowDetails.Suitability item : details.getSuitabilities()) {
            sb.append("<b>").append(htmlEscape(item.getStar().toString())).append(":</b> ");
            EnumSet<app.astrosoft.consts.MuhurtaEvent> events = item.getEvents();
            if (events.isEmpty()) sb.append("<font color='red'>Not recommended</font>");
            else {
                boolean first = true;
                for (app.astrosoft.consts.MuhurtaEvent event : events) {
                    if (!first) sb.append(", ");
                    sb.append(htmlEscape(event.toString()));
                    first = false;
                }
            }
            sb.append("<br>");
        }
        if (!details.getSuitabilities().isEmpty()) sb.append("<br>");
        sb.append("<b>Transit Moon:</b> ").append(nak.toString()).append(" in ").append(rasi.toString())
          .append("  (").append(nak.getLord().toString()).append(")<br><br>");
        StringBuilder thithis = new StringBuilder();
        StringBuilder varams = new StringBuilder();
        StringBuilder amirthathiYogas = new StringBuilder();
        StringBuilder yogas = new StringBuilder(), karanas = new StringBuilder();
        app.astrosoft.consts.Yoga previousYoga = null;
        app.astrosoft.consts.Karana previousKarana = null;
        SimpleDateFormat transitionFormat = new SimpleDateFormat("dd MMM, hh:mm a z", Locale.ENGLISH);
        transitionFormat.setTimeZone(details.getTimeZone());
        app.astrosoft.consts.AmirthathiYoga previousAmirthathiYoga = null;
        String previousThithi = null;
        int previousVaram = -1;
        String[] weekdays = new java.text.DateFormatSymbols().getWeekdays();
        for (BalamWindowDetails.Entry entry : details.getEntries()) {
            app.astrosoft.consts.AmirthathiYoga amirthathiYoga = entry.getAmirthathiYoga();
            if (amirthathiYoga != null && amirthathiYoga != previousAmirthathiYoga) {
                if (amirthathiYogas.length() > 0) amirthathiYogas.append(" &rarr; (").append(htmlEscape(transitionFormat.format(entry.getStart()))).append(") ");
                boolean isMarana = (amirthathiYoga == app.astrosoft.consts.AmirthathiYoga.Marana);
                if (isMarana) amirthathiYogas.append("<font color='red'>");
                amirthathiYogas.append(htmlEscape(amirthathiYoga.toString()));
                if (isMarana) amirthathiYogas.append("</font>");
                previousAmirthathiYoga = amirthathiYoga;
            }
            if (entry.getYoga() != null && entry.getYoga() != previousYoga) {
                if (yogas.length() > 0) yogas.append(" &rarr; (").append(htmlEscape(transitionFormat.format(entry.getStart()))).append(") ");
                yogas.append(htmlEscape(entry.getYoga().toString())); previousYoga = entry.getYoga();
            }
            if (entry.getKarana() != null && entry.getKarana() != previousKarana) {
                if (karanas.length() > 0) karanas.append(" &rarr; (").append(htmlEscape(transitionFormat.format(entry.getStart()))).append(") ");
                karanas.append(htmlEscape(entry.getKarana().toString())); previousKarana = entry.getKarana();
            }
            String thithi = htmlEscape(entry.getPaksha().toString()) + " " + htmlEscape(entry.getThithi().toString());
            if (!thithi.equals(previousThithi)) {
                if (thithis.length() > 0) thithis.append(" &rarr; (").append(htmlEscape(transitionFormat.format(entry.getStart()))).append(") ");
                boolean isWarningThithi = entry.isWarning()
                    || entry.getThithi() == app.astrosoft.consts.Thithi.Amavasya
                    || entry.getThithi() == app.astrosoft.consts.Thithi.Prathamai
                    || entry.getThithi() == app.astrosoft.consts.Thithi.Ashtami
                    || entry.getThithi() == app.astrosoft.consts.Thithi.Navami;
                if (isWarningThithi) thithis.append("<font color='red'>");
                thithis.append(thithi);
                if (isWarningThithi) thithis.append("</font>");
                previousThithi = thithi;
            }
            if (entry.getWeekday() != previousVaram) {
                if (varams.length() > 0) varams.append(" &rarr; ");
                boolean isRedVara = (entry.getWeekday() == Calendar.TUESDAY || entry.getWeekday() == Calendar.SATURDAY);
                if (isRedVara) varams.append("<font color='red'>");
                varams.append(htmlEscape(weekdays[entry.getWeekday()]));
                if (isRedVara) varams.append("</font>");
                previousVaram = entry.getWeekday();
            }
        }
        sb.append("<b>Thithi:</b> ").append(thithis).append("<br>")
          .append("<b>Varam:</b> ").append(varams).append("<br>");
        if (amirthathiYogas.length() > 0)
            sb.append("<b>Amirthathi Yoga:</b> ").append(amirthathiYogas).append("<br>");
        if (yogas.length() > 0) sb.append("<b>Yoga (Nitya Yoga):</b> ").append(yogas).append("<br>");
        if (karanas.length() > 0) sb.append("<b>Karana:</b> ").append(karanas).append("<br>");
        sb.append("</td><td width='43%' valign='top'>");
        for(String kind:new String[]{"Subha Hora","Abhijit Muhurta","Brahma Muhurta"}){
            sb.append("<b>").append(kind).append(":</b><br>");boolean found=false;
            for(MuhurtaWindowsCalculator.Window window:details.getTimingWindows())if(window.kind.equals(kind)){
                sb.append(htmlEscape(MuhurtaWindowsCalculator.format(window,details.getTimeZone()))).append("<br>");found=true;
            }
            if(!found)sb.append("Not Applicable<br>");
            sb.append("<br>");
        }
        sb.append("</td></tr></table></body></html>");
        return sb.toString();
    }

    private static List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> collectExtraRibbonWindows(BalamWindowDetails details) {
        if (details == null) return Collections.emptyList();
        List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> out = new ArrayList<>();
        if (details.getRahuYamaWindows() != null) {
            for (app.astrosoft.core.MuhurtaWindowsCalculator.Window w : details.getRahuYamaWindows()) {
                if ("Rahu Kala".equals(w.kind) || "Yama Kanda".equals(w.kind)) {
                    out.add(w);
                }
            }
        }
        if (details.getTimingWindows() != null) {
            for (app.astrosoft.core.MuhurtaWindowsCalculator.Window w : details.getTimingWindows()) {
                if ("Abhijit Muhurta".equals(w.kind) || "Brahma Muhurta".equals(w.kind)) {
                    out.add(w);
                }
            }
        }
        return out;
    }

    /** Horizontal visual strip of Subha Hora Timings and daily Kala/Muhurta windows across [rowStart, rowEnd). */
    private class TimeRibbonBar extends JComponent {
        private static final int BAR_TOP = 2;
        private final int barH;
        private long rowStart, rowEnd;
        private List<SubhaHoraSlice> slices = Collections.emptyList();
        private List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> extraWindows = Collections.emptyList();

        TimeRibbonBar() {
            this.barH = UIUtil.scalePx(18);
            FontMetrics fm = getFontMetrics(UIUtil.getFont(Font.PLAIN, 10));
            int prefH = BAR_TOP + barH + UIUtil.scalePx(3) + fm.getHeight() + UIUtil.scalePx(2);
            setPreferredSize(new Dimension(UIUtil.scalePx(200), prefH));
            setMinimumSize(new Dimension(UIUtil.scalePx(100), prefH));
            setToolTipText("");
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int idx = sliceIndexAt(e.getX());
                    if (idx >= 0 && sliceList != null && idx < sliceList.getModel().getSize()) {
                        boolean alreadySelected = idx == sliceList.getSelectedIndex();
                        sliceList.setSelectedIndex(idx);
                        sliceList.ensureIndexIsVisible(idx);
                        if (alreadySelected && !syncingSliceSelection) {
                            SubhaHoraSlice selected = sliceList.getModel().getElementAt(idx);
                            if (selected != null) {
                                notifySliceSelected(selected);
                            }
                        }
                    }
                }
            });
        }

        void setData(long start, long end, List<SubhaHoraSlice> slices,
                List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> extraWindows) {
            this.rowStart = start;
            this.rowEnd = end;
            this.slices = slices != null ? slices : Collections.emptyList();
            this.extraWindows = extraWindows != null ? extraWindows : Collections.emptyList();
            repaint();
        }

        private int sliceIndexAt(int x) {
            if (rowEnd <= rowStart || getWidth() <= 0) return -1;
            long span = rowEnd - rowStart;
            for (int i = 0; i < slices.size(); i++) {
                SubhaHoraSlice s = slices.get(i);
                int x1 = (int) ((s.getStart() - rowStart) * getWidth() / span);
                int x2 = Math.max(x1 + 4, (int) ((s.getEnd() - rowStart) * getWidth() / span));
                if (x >= x1 && x <= x2) return i;
            }
            return -1;
        }

        private List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> extraWindowsAt(int x) {
            if (rowEnd <= rowStart || getWidth() <= 0 || extraWindows.isEmpty()) return Collections.emptyList();
            long span = rowEnd - rowStart;
            List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> hits = new ArrayList<>();
            for (app.astrosoft.core.MuhurtaWindowsCalculator.Window ew : extraWindows) {
                int x1 = (int) ((ew.start - rowStart) * getWidth() / span);
                int x2 = Math.max(x1 + 4, (int) ((ew.end - rowStart) * getWidth() / span));
                if (x >= x1 && x <= x2) hits.add(ew);
            }
            return hits;
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            if (currentDetails == null) return null;
            int idx = sliceIndexAt(e.getX());
            List<app.astrosoft.core.MuhurtaWindowsCalculator.Window> hits = extraWindowsAt(e.getX());
            if (idx < 0 && hits.isEmpty()) return null;

            SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
            tf.setTimeZone(currentDetails.getTimeZone());
            List<String> parts = new ArrayList<>();
            if (idx >= 0) {
                SubhaHoraSlice s = slices.get(idx);
                String range = tf.format(new Date(s.getStart())) + " - " + tf.format(new Date(s.getEnd()));
                parts.add(s.isSuitable()
                        ? "Subha Hora: " + range + " (Suitable)"
                        : "Subha Hora: " + range + " (" + String.join(", ", s.getReasons()) + ")");
            }
            for (app.astrosoft.core.MuhurtaWindowsCalculator.Window ew : hits) {
                String range = tf.format(new Date(ew.start)) + " - " + tf.format(new Date(ew.end));
                parts.add(ew.kind + ": " + range);
            }
            if (parts.size() == 1) return parts.get(0);
            return "<html>" + String.join("<br>", parts) + "</html>";
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            g2.setColor(themeTrackBg());
            g2.fillRoundRect(0, BAR_TOP, w - 1, barH, 6, 6);
            g2.setColor(themeSubtleBorder());
            g2.drawRoundRect(0, BAR_TOP, w - 1, barH, 6, 6);

            if (rowEnd > rowStart && w > 10) {
                long span = rowEnd - rowStart;
                int selIdx = sliceList != null ? sliceList.getSelectedIndex() : -1;
                Shape oldClip = g2.getClip();
                g2.clipRect(1, BAR_TOP + 1, Math.max(0, w - 2), barH - 2);

                // 1. Inauspicious Kala windows (Rahu Kala, Yama Kanda) in background gaps
                for (app.astrosoft.core.MuhurtaWindowsCalculator.Window ew : extraWindows) {
                    if (!"Rahu Kala".equals(ew.kind) && !"Yama Kanda".equals(ew.kind)) continue;
                    int x1 = Math.max(1, (int) ((ew.start - rowStart) * (w - 2) / span));
                    int x2 = Math.min(w - 1, Math.max(x1 + 4, (int) ((ew.end - rowStart) * (w - 2) / span)));
                    g2.setColor(extraWindowColor(ew.kind));
                    g2.fillRect(x1, BAR_TOP + 1, x2 - x1, barH - 2);
                }

                // 2. Subha Hora slices
                for (int i = 0; i < slices.size(); i++) {
                    SubhaHoraSlice s = slices.get(i);
                    int x1 = Math.max(1, (int) ((s.getStart() - rowStart) * (w - 2) / span));
                    int x2 = Math.min(w - 1, Math.max(x1 + 4, (int) ((s.getEnd() - rowStart) * (w - 2) / span)));
                    Color col = sliceColor(s);
                    g2.setColor(col);
                    g2.fillRect(x1, BAR_TOP + 1, x2 - x1, barH - 2);
                    if (col == FAIL_AMBER) {
                        g2.setColor(new Color(255, 255, 255, 95));
                        for (int hx = x1 - barH; hx < x2 + barH; hx += 6) {
                            g2.drawLine(hx, BAR_TOP + barH, hx + barH, BAR_TOP);
                        }
                    }
                }

                // 3. Auspicious solar Muhurtas (Abhijit, Brahma); if overlapping a Subha Hora, draw as top band
                for (app.astrosoft.core.MuhurtaWindowsCalculator.Window ew : extraWindows) {
                    if (!"Abhijit Muhurta".equals(ew.kind) && !"Brahma Muhurta".equals(ew.kind)) continue;
                    int x1 = Math.max(1, (int) ((ew.start - rowStart) * (w - 2) / span));
                    int x2 = Math.min(w - 1, Math.max(x1 + 4, (int) ((ew.end - rowStart) * (w - 2) / span)));
                    boolean overlapsSlice = false;
                    for (SubhaHoraSlice s : slices) {
                        if (ew.start < s.getEnd() && ew.end > s.getStart()) {
                            overlapsSlice = true;
                            break;
                        }
                    }
                    int drawH = overlapsSlice ? Math.max(4, (barH - 2) * 2 / 5) : (barH - 2);
                    g2.setColor(extraWindowColor(ew.kind));
                    g2.fillRect(x1, BAR_TOP + 1, x2 - x1, drawH);
                }

                g2.setClip(oldClip);

                if (selIdx >= 0 && selIdx < slices.size()) {
                    SubhaHoraSlice sel = slices.get(selIdx);
                    int sx1 = Math.max(1, (int) ((sel.getStart() - rowStart) * (w - 2) / span));
                    int sx2 = Math.min(w - 1, Math.max(sx1 + 4, (int) ((sel.getEnd() - rowStart) * (w - 2) / span)));
                    g2.setColor(themeAccent());
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(sx1, BAR_TOP, Math.max(4, sx2 - sx1), barH, 4, 4);
                }

                if (currentDetails != null) {
                    SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
                    tf.setTimeZone(currentDetails.getTimeZone());
                    g2.setFont(UIUtil.getFont(Font.PLAIN, 10));
                    g2.setColor(MUTED_TEXT);
                    FontMetrics fm = g2.getFontMetrics();
                    int tickY = BAR_TOP + barH + fm.getAscent() + UIUtil.scalePx(3);
                    for (int t = 0; t <= 4; t++) {
                        long tickMs = rowStart + (span * t) / 4;
                        String lbl = tf.format(new Date(tickMs));
                        int lw = fm.stringWidth(lbl);
                        int tx = (int) ((w - 1) * (t / 4.0)) - (lw / 2);
                        tx = Math.max(0, Math.min(w - lw, tx));
                        g2.drawString(lbl, tx, tickY);
                    }
                }
            }
            g2.dispose();
        }

        private Color sliceColor(SubhaHoraSlice s) {
            if (s.isSuitable()) return PASS_GREEN;
            return hasVaraOrStarReason(s) ? FAIL_ROSE : FAIL_AMBER;
        }

        private Color extraWindowColor(String kind) {
            if ("Rahu Kala".equals(kind)) return RAHU_KALA_COLOR;
            if ("Yama Kanda".equals(kind)) return YAMA_KANDA_COLOR;
            if ("Abhijit Muhurta".equals(kind)) return ABHIJIT_COLOR;
            return BRAHMA_COLOR;
        }
    }

    private static void drawCheckOrCross(Graphics2D g2, int cx, int cy, boolean pass) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (pass) {
            g2.setColor(PASS_GREEN);
            g2.drawLine(cx - 4, cy, cx - 1, cy + 3);
            g2.drawLine(cx - 1, cy + 3, cx + 4, cy - 3);
        } else {
            g2.setColor(FAIL_ROSE);
            g2.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
            g2.drawLine(cx - 3, cy + 3, cx + 3, cy - 3);
        }
    }

    /** Renders Date cell with a vector green checkmark or red X when an Event Rule / Personal Balam is active. */
    private static class BalamDateCellRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private Boolean suitable;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            setFont(UIUtil.getFont(Font.PLAIN, 11));
            if (value instanceof BalamDateCell) {
                BalamDateCell cell = (BalamDateCell) value;
                suitable = cell.getSuitable();
                setText(cell.toString());
                setBorder(BorderFactory.createEmptyBorder(0, suitable != null ? 20 : 6, 0, 4));
            } else {
                suitable = null;
                setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (suitable != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                drawCheckOrCross(g2, 10, getHeight() / 2, suitable);
                g2.dispose();
            }
        }
    }

    /** Renders each Subha Hora Timing row as a rounded card with left accent bar, metadata, and status pill. */
    private class SliceListRenderer extends JPanel implements ListCellRenderer<SubhaHoraSlice> {
        private final JLabel timeLabel = new JLabel();
        private final JLabel metaLabel = new JLabel();
        private final PillBadge statusPill = new PillBadge();
        private boolean suitable;
        private boolean selected;
        private Color accentBarColor = PASS_GREEN;

        SliceListRenderer() {
            setLayout(new BorderLayout(0, UIUtil.scalePx(2)));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, UIUtil.scalePx(10), 4, UIUtil.scalePx(10)));

            timeLabel.setFont(UIUtil.getFont(Font.BOLD, 11));
            metaLabel.setFont(UIUtil.getFont(Font.PLAIN, 10));

            JPanel topRow = new JPanel(new BorderLayout(UIUtil.scalePx(8), 0));
            topRow.setOpaque(false);
            topRow.add(timeLabel, BorderLayout.WEST);
            topRow.add(metaLabel, BorderLayout.EAST);

            JPanel bottomRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bottomRow.setOpaque(false);
            bottomRow.add(statusPill);

            add(topRow, BorderLayout.NORTH);
            add(bottomRow, BorderLayout.SOUTH);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends SubhaHoraSlice> list, SubhaHoraSlice value,
                int index, boolean isSelected, boolean cellHasFocus) {
            this.suitable = value.isSuitable();
            this.selected = isSelected;
            boolean varaOrStar = !suitable && hasVaraOrStarReason(value);
            this.accentBarColor = suitable ? PASS_GREEN : (varaOrStar ? FAIL_ROSE : FAIL_AMBER);

            if (currentDetails != null) {
                SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
                tf.setTimeZone(currentDetails.getTimeZone());
                SimpleDateFormat dtf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH);
                dtf.setTimeZone(currentDetails.getTimeZone());
                Calendar calRow = Calendar.getInstance(currentDetails.getTimeZone());
                calRow.setTime(currentDetails.getStart());
                Calendar calSlice = Calendar.getInstance(currentDetails.getTimeZone());
                calSlice.setTimeInMillis(value.getStart());
                boolean sameDay = calRow.get(Calendar.YEAR) == calSlice.get(Calendar.YEAR)
                    && calRow.get(Calendar.DAY_OF_YEAR) == calSlice.get(Calendar.DAY_OF_YEAR);
                String startStr = sameDay ? tf.format(new Date(value.getStart())) : dtf.format(new Date(value.getStart()));
                timeLabel.setText(startStr + " - " + tf.format(new Date(value.getEnd()))
                    + (value.isPartial() ? " (partial)" : ""));
            } else {
                timeLabel.setText("");
            }
            timeLabel.setForeground(suitable ? BODY_TEXT : MUTED_TEXT);

            String thithiPart = (value.getPaksha() != null ? value.getPaksha() + " " : "")
                + (value.getThithi() != null ? value.getThithi().toString() : "");
            String amirtha = value.getAmirthathiYoga() != null ? " \u00B7 " + value.getAmirthathiYoga() : "";
            metaLabel.setText(thithiPart + amirtha);
            metaLabel.setForeground(MUTED_TEXT);

            if (suitable) {
                statusPill.setPill("\u2713 Suitable", PASS_BG, PASS_BORDER, PASS_FG);
            } else {
                String reason = String.join(", ", value.getReasons());
                statusPill.setPill("\u2717 " + reason,
                    varaOrStar ? FAIL_BG : AMBER_BG,
                    varaOrStar ? FAIL_BORDER : AMBER_BORDER,
                    varaOrStar ? FAIL_FG : FAIL_AMBER);
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = 2, y = 2, w = getWidth() - 4, h = getHeight() - 4;
            g2.setColor(selected ? themeSelBg() : (suitable ? Color.WHITE : themeTableAltBg()));
            g2.fillRoundRect(x, y, w, h, 8, 8);

            Shape oldClip = g2.getClip();
            g2.clip(new java.awt.geom.RoundRectangle2D.Float(x, y, w, h, 8, 8));
            g2.setColor(accentBarColor);
            g2.fillRect(x, y, 4, h);
            g2.setClip(oldClip);

            g2.setColor(selected ? themeAccent() : themeSubtleBorder());
            g2.setStroke(new BasicStroke(selected ? 1.5f : 1f));
            g2.drawRoundRect(x, y, w - 1, h - 1, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int arc;
        private Color bg;
        private Color border;

        RoundedPanel(int arc, Color bg, Color border) {
            this.arc = arc;
            this.bg = bg;
            this.border = border;
            setOpaque(false);
        }

        void setColors(Color bg, Color border) {
            this.bg = bg;
            this.border = border;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PillBadge extends JLabel {
        private Color bg = Color.WHITE;
        private Color border = Color.LIGHT_GRAY;

        PillBadge() {
            setFont(UIUtil.getFont(Font.BOLD, 10));
            setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            setOpaque(false);
        }

        void setPill(String text, Color bg, Color border, Color fg) {
            this.bg = bg;
            this.border = border;
            setForeground(fg);
            setText(text);
            setVisible(true);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, h - 1, h - 1, h - 1);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, h - 1, h - 1, h - 1);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class VerdictBanner extends JPanel {
        private final javax.swing.JTextArea textLabel = UIUtil.createWrappingTextArea(UIUtil.getFont(Font.BOLD, 11), PASS_FG);
        private Boolean state;
        private Color bg = PASS_BG;
        private Color border = PASS_BORDER;

        VerdictBanner() {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(
                    UIUtil.scalePx(6), UIUtil.scalePx(26), UIUtil.scalePx(6), UIUtil.scalePx(12)));
            add(textLabel, BorderLayout.CENTER);
        }

        void setState(Boolean state, Color bg, Color border, Color fg, String text) {
            this.state = state;
            this.bg = bg;
            this.border = border;
            textLabel.setForeground(fg);
            textLabel.setText(text);
            setVisible(true);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            if (state != null) {
                FontMetrics fm = g2.getFontMetrics(textLabel.getFont());
                int iconY = UIUtil.scalePx(6) + fm.getHeight() / 2;
                drawCheckOrCross(g2, UIUtil.scalePx(13), iconY, state);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Renders Tara and Chandra cells as "N (stars)" using Muthu's thumb rules.
     * Tara:    2/6/9 = 2 green, 4/8 = 1 green, 7 = 1 red, others = 1 yellow.
     * Chandra: 3/6/10/11 = 3 green, 1/7 = 2 green, 8 = 1 red, others = 1 green.
     */
    static class BalamStarRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private static final Color GREEN = new Color(0x1E, 0x9E, 0x3A);
        private static final Color RED = new Color(0xD3, 0x2F, 0x2F);
        private static final Color YELLOW = new Color(0xE0, 0xA8, 0x00);

        private int number = 0;
        private int starCount = 0;
        private Color starColor = null;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            setText("");
            if (value instanceof TaraBalamResult) {
                app.astrosoft.consts.Tara tara = ((TaraBalamResult) value).getTara();
                switch (tara.getThumbRuleGrade()) {
                    case BEST:  setStarData(tara.getNumber(), 2, GREEN);  break;
                    case GOOD:  setStarData(tara.getNumber(), 1, GREEN);  break;
                    case AVOID: setStarData(tara.getNumber(), 1, RED);    break;
                    default:    setStarData(tara.getNumber(), 1, YELLOW); break;
                }
            } else if (value instanceof ChandraBalamResult) {
                app.astrosoft.consts.ChandraHouse house = ((ChandraBalamResult) value).getHouse();
                switch (house.getThumbRuleGrade()) {
                    case BEST:  setStarData(house.getHouseNumber(), 3, GREEN); break;
                    case GOOD:  setStarData(house.getHouseNumber(), 2, GREEN); break;
                    case AVOID: setStarData(house.getHouseNumber(), 1, RED);   break;
                    default:    setStarData(house.getHouseNumber(), 1, GREEN); break;
                }
            } else {
                number = 0;
                starCount = 0;
                starColor = null;
                setText(value != null ? value.toString() : "-");
            }
            return this;
        }

        private void setStarData(int num, int count, Color col) {
            this.number = num;
            this.starCount = count;
            this.starColor = col;
            setText(num + " (" + count + ")");
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (starCount <= 0 || starColor == null) {
                super.paintComponent(g);
                return;
            }
            if (isOpaque()) {
                g.setColor(getBackground());
                g.fillRect(0, 0, getWidth(), getHeight());
            }

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();

            String prefix = number + " (";
            String suffix = ")";
            int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();

            int outerR = UIUtil.scalePx(5);
            int innerR = Math.max(1, UIUtil.scalePx(2));
            int x = UIUtil.scalePx(6);
            g2.setColor(getForeground());
            g2.drawString(prefix, x, textY);
            x += fm.stringWidth(prefix);

            int starY = getHeight() / 2;
            for (int i = 0; i < starCount; i++) {
                drawStar(g2, x + outerR, starY, outerR, innerR, starColor);
                x += UIUtil.scalePx(12);
            }

            g2.setColor(getForeground());
            g2.drawString(suffix, x - 1, textY);
            g2.dispose();
        }

        private void drawStar(Graphics2D g2, int cx, int cy, int outerR, int innerR, Color color) {
            int[] x = new int[10];
            int[] y = new int[10];
            for (int i = 0; i < 10; i++) {
                double r = (i % 2 == 0) ? outerR : innerR;
                double angle = i * Math.PI / 5 - Math.PI / 2;
                x[i] = (int) (cx + r * Math.cos(angle));
                y[i] = (int) (cy + r * Math.sin(angle));
            }
            g2.setColor(color);
            g2.fillPolygon(x, y, 10);
        }
    }

    public JTable getTable() {
        return table;
    }
}
