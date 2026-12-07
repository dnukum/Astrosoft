package app.astrosoft.ui.dlg;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Varga;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.util.AstroUtil;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import app.astrosoft.consts.DisplayFormat;
import app.astrosoft.consts.Language;
import app.astrosoft.ui.util.UIUtil;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TransitChartDialog extends AstrosoftDialog {

    private static final Logger log = Logger.getLogger(TransitChartDialog.class.getName());

    public static final String CHART_TITLE = "Transit (D1)";
    private static final Dimension BASE_DLG_SIZE = new Dimension(380, 395);
    private static final Dimension BASE_MIN_DLG_SIZE = new Dimension(360, 360);
    private static final Dimension BASE_CHART_SIZE = new Dimension(300, 300);

    private final JButton editButton;
    private final JButton moreButton;
    private final JButton prevButton;
    private final JButton updateButton;
    private final JButton nextButton;
    private final JPanel updateButtonBar;
    private final JPanel chartHolder;
    private final JScrollPane detailsScrollPane;
    private final JTable detailsTable;
    private final DefaultTableModel tableModel;
    private final TransitChartComputation computation;
    private final List<Date> rowTransitionDates = new ArrayList<>();

    private Place currentPlace;
    private Date selectedInstant;
    private Date tableInstant;
    private Chart chart;
    private boolean isExpanded = false;

    public TransitChartDialog(AstroSoft parent, Date initInstant, Place initPlace) {
        this(parent, initInstant, initPlace, new DefaultTransitChartComputation());
    }

    public TransitChartDialog(AstroSoft parent, Date initInstant, Place initPlace, TransitChartComputation computation) {
        super(parent, AstroSoft.getPreferences().getLanguage() == Language.TAMIL ? "கோசார ராசி" : "Transit Chart", UIUtil.scaleDim(BASE_DLG_SIZE));
        setModalityType(ModalityType.MODELESS);
        setAlwaysOnTop(false);
        this.computation = computation;
        this.currentPlace = initPlace != null ? initPlace : AstroSoft.getPreferences().getPlace();
        this.selectedInstant = initInstant != null ? initInstant : new Date();
        this.tableInstant = this.selectedInstant;

        setResizable(true);
        setMinimumSize(UIUtil.scaleDim(BASE_MIN_DLG_SIZE));
        UIUtil.clampDialogBounds(this, UIUtil.scaleDim(BASE_DLG_SIZE), null);

        dlgPanel.setLayout(new BorderLayout(0, 0));
        java.awt.Color bg = UIConsts.getChartBackground();
        java.awt.Color borderClr = UIConsts.getChartBorderColor();

        // Center: vertical container for the chart and the expandable table
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(bg);

        // Clean bounding border box around the chart (no text label on the border line)
        chartHolder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, UIUtil.scalePx(4)));
        chartHolder.setAlignmentX(Component.CENTER_ALIGNMENT);
        chartHolder.setBackground(bg);
        chartHolder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(UIUtil.scalePx(6), UIUtil.scalePx(8), UIUtil.scalePx(4), UIUtil.scalePx(8)),
                BorderFactory.createLineBorder(borderClr, 1)
        ));
        chartHolder.setPreferredSize(UIUtil.scaleDim(318, 318));
        chartHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIUtil.scalePx(318)));
        contentPanel.add(chartHolder);

        // Control buttons bar: [Edit...] and [More...] / [Less...] placed between chart and table
        JPanel buttonBar = new JPanel(UIUtil.getUiScalePercent() > 100
                ? UIUtil.createWrapFlowLayout(FlowLayout.CENTER, UIUtil.scalePx(18), UIUtil.scalePx(6))
                : new FlowLayout(FlowLayout.CENTER, 18, 6));
        buttonBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttonBar.setBackground(bg);

        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;

        editButton = new JButton(isTamil ? "மாற்று..." : "Edit...");
        editButton.setFont(UIUtil.getFont(Font.PLAIN, 12));
        editButton.addActionListener(e -> openEditDialog());
        buttonBar.add(editButton);

        moreButton = new JButton(isTamil ? "விரிவாக்கு..." : "More...");
        moreButton.setFont(UIUtil.getFont(Font.PLAIN, 12));
        moreButton.addActionListener(e -> toggleMore());
        buttonBar.add(moreButton);

        contentPanel.add(buttonBar);

        // Expandable table with 3 columns: Planet, Sign Change, Date Change
        String[] columnNames = isTamil
                ? new String[]{"கிரகம்", "ராசி மாற்றம்", "தேதி மாற்றம்"}
                : new String[]{"Planet", "Sign Change", "Date Change"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        detailsTable = new JTable(tableModel);
        detailsTable.setRowHeight(20);
        detailsTable.setFont(UIUtil.getFont("Verdana", Font.PLAIN, 11));
        detailsTable.getTableHeader().setFont(UIUtil.getFont("Verdana", Font.BOLD, 11));
        detailsTable.getTableHeader().setReorderingAllowed(false);
        detailsTable.setRowSelectionAllowed(true);
        detailsTable.setColumnSelectionAllowed(false);
        detailsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        detailsTable.setFocusable(true);
        detailsTable.setSelectionBackground(new java.awt.Color(198, 222, 255));
        detailsTable.setSelectionForeground(new java.awt.Color(0, 0, 120));
        detailsTable.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        detailsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateControlButtonsState();
            }
        });
        detailsTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                    onUpdateClicked();
                }
            }
        });

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        detailsTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        detailsTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);

        int col0W = UIUtil.scalePx(60);
        int col1W = UIUtil.scalePx(130);
        int col2W = UIUtil.scalePx(155);
        int totalColW = col0W + col1W + col2W;
        detailsTable.getColumnModel().getColumn(0).setPreferredWidth(col0W);
        detailsTable.getColumnModel().getColumn(1).setPreferredWidth(col1W);
        detailsTable.getColumnModel().getColumn(2).setPreferredWidth(col2W);
        UIUtil.scaleTableRowHeight(detailsTable, 20, 24);

        detailsScrollPane = new JScrollPane(detailsTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED) {
            @Override
            public void doLayout() {
                super.doLayout();
                int vw = getViewport().getWidth();
                if (vw > 0) {
                    int mode = (vw < totalColW)
                            ? JTable.AUTO_RESIZE_OFF
                            : JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS;
                    if (detailsTable.getAutoResizeMode() != mode) {
                        detailsTable.setAutoResizeMode(mode);
                    }
                }
            }
        };
        if (UIUtil.getUiScalePercent() > 100) {
            detailsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }
        detailsScrollPane.setAlignmentX(Component.CENTER_ALIGNMENT);
        detailsScrollPane.setPreferredSize(UIUtil.scaleDim(345, 228));
        detailsScrollPane.setMinimumSize(UIUtil.scaleDim(320, 100));
        detailsScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        detailsScrollPane.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(4, 10, 8, 10),
                BorderFactory.createLineBorder(borderClr, 1)
        ));
        detailsScrollPane.setVisible(false);
        contentPanel.add(detailsScrollPane);

        // Control buttons bar below table: [ << ]  [ Update ]  [ >> ]
        updateButtonBar = new JPanel(UIUtil.getUiScalePercent() > 100
                ? UIUtil.createWrapFlowLayout(FlowLayout.CENTER, UIUtil.scalePx(8), UIUtil.scalePx(6))
                : new FlowLayout(FlowLayout.CENTER, 8, 6));
        updateButtonBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        updateButtonBar.setBackground(bg);

        prevButton = new JButton("<<");
        prevButton.setEnabled(false);
        prevButton.addActionListener(e -> onPrevClicked());
        updateButtonBar.add(prevButton);

        updateButton = new JButton(isTamil ? "புதுப்பி" : "Update");
        updateButton.setFont(UIUtil.getFont(Font.PLAIN, 12));
        updateButton.setEnabled(false);
        updateButton.addActionListener(e -> onUpdateClicked());
        updateButtonBar.add(updateButton);

        nextButton = new JButton(">>");
        nextButton.setEnabled(false);
        nextButton.addActionListener(e -> onNextClicked());
        updateButtonBar.add(nextButton);

        updateButtonBar.setVisible(false);
        contentPanel.add(updateButtonBar);

        JScrollPane contentScroll = new JScrollPane(contentPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        contentScroll.setBorder(null);
        contentScroll.getViewport().setBackground(bg);
        dlgPanel.add(contentScroll, BorderLayout.CENTER);

        add(dlgPanel);
        setBackground(bg);

        updateChart();
    }

    public void showDialog() {
        setVisible(true);
    }

    public void toggleMore() {
        setExpanded(!isExpanded);
    }

    public void setExpanded(boolean expanded) {
        this.isExpanded = expanded;
        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        moreButton.setText(isExpanded ? (isTamil ? "சுருக்கு..." : "Less...") : (isTamil ? "விரிவாக்கு..." : "More..."));
        detailsScrollPane.setVisible(isExpanded);
        updateButtonBar.setVisible(isExpanded);
        if (isExpanded) {
            setMinimumSize(UIUtil.scaleDim(360, 600));
            UIUtil.clampDialogBounds(this,
                    new Dimension(Math.max(getWidth(), UIUtil.scalePx(380)), UIUtil.scalePx(675)),
                    getLocation());
        } else {
            setMinimumSize(UIUtil.scaleDim(BASE_MIN_DLG_SIZE));
            UIUtil.clampDialogBounds(this,
                    new Dimension(getWidth(), UIUtil.scalePx(395)),
                    getLocation());
        }
        dlgPanel.revalidate();
        dlgPanel.repaint();
    }

    private void openEditDialog() {
        new MuhurtaConfigDialog(parent, getSelectedInstant(), getSelectedInstant(), currentPlace, (date, time, place) -> {
            applyConfigUpdate(date, time, place);
        }).showDialog();
    }

    public void applyConfigUpdate(Date date, Date time, Place place) {
        if (place != null) {
            currentPlace = place;
        }
        if (date != null) {
            selectedInstant = date;
        } else if (time != null) {
            selectedInstant = time;
        }
        tableInstant = selectedInstant;
        updateChart();
    }

    private void updateChart() {
        if (currentPlace == null) {
            return;
        }
        try {
            tableInstant = selectedInstant;
            PlanetaryInfo planetaryInfo = computation.compute(getSelectedInstant(), currentPlace);
            boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
            String effectiveChartTitle = isTamil ? "கோசார ராசி" : CHART_TITLE;
            PlanetChartData chartData = new PlanetChartData(effectiveChartTitle, Varga.Rasi, planetaryInfo);
            String subtitle = formatSubtitle(getSelectedInstant(), currentPlace);

            if (chart == null) {
                // showHouseNumber = false so tooltips show planet orbs without house numbers
                chart = new Chart(chartData, UIUtil.scaleDim(BASE_CHART_SIZE), subtitle, false);
                if (UIUtil.getUiScalePercent() > 100) {
                    chart.setClampFontToChartBounds(true);
                }
                chartHolder.add(chart);
            } else {
                chart.updateChartData(chartData, subtitle);
            }

            updateTable(planetaryInfo);

            chartHolder.revalidate();
            chartHolder.repaint();
        } catch (IllegalArgumentException ex) {
            log.log(Level.WARNING, "Invalid transit input: " + ex.getMessage());
        }
    }

    private void updateTable(PlanetaryInfo planetaryInfo) {
        if (tableModel == null) {
            return;
        }
        tableModel.setRowCount(0);
        rowTransitionDates.clear();

        Map<Planet, TransitChartComputation.SignTransition> transitions =
                computation.computeSignTransitions(getTableInstant(), currentPlace, planetaryInfo);

        SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a");
        if (currentPlace != null && currentPlace.astrosoftTimeZone() != null) {
            sdf.setTimeZone(currentPlace.astrosoftTimeZone().getTimeZone());
        }

        // 1. ASC as the first row
        TransitChartComputation.SignTransition ascTrans = transitions != null ? transitions.get(Planet.Ascendant) : null;
        String ascSignChangeStr = ascTrans != null ? ascTrans.getTransitionString() : "—";
        Date roundedAscDate = (ascTrans != null && ascTrans.getTransitionDate() != null)
                ? roundUpToMinute(ascTrans.getTransitionDate())
                : null;
        String ascDateChangeStr = (roundedAscDate != null)
                ? sdf.format(roundedAscDate)
                : "—";

        boolean isTamil = AstroSoft.getPreferences().getLanguage() == Language.TAMIL;
        String ascLabel = isTamil ? Planet.Ascendant.toString(DisplayFormat.SYMBOL) : "ASC";
        rowTransitionDates.add(roundedAscDate);
        tableModel.addRow(new Object[]{ascLabel, ascSignChangeStr, ascDateChangeStr});

        // 2. Grahas (Sun, Moon, etc.)
        for (Planet p : Planet.allPlanets()) {
            TransitChartComputation.SignTransition trans = transitions != null ? transitions.get(p) : null;
            String signChangeStr = trans != null ? trans.getTransitionString() : "—";
            Date roundedDate = (trans != null && trans.getTransitionDate() != null)
                    ? roundUpToMinute(trans.getTransitionDate())
                    : null;
            String dateChangeStr = (roundedDate != null)
                    ? sdf.format(roundedDate)
                    : "—";

            rowTransitionDates.add(roundedDate);
            tableModel.addRow(new Object[]{p.toString(), signChangeStr, dateChangeStr});
        }
        if (detailsTable != null) {
            detailsTable.clearSelection();
        }
        updateControlButtonsState();
    }

    public static Planet getPlanetForRow(int row) {
        if (row == 0) return Planet.Ascendant;
        int i = 1;
        for (Planet p : Planet.allPlanets()) {
            if (i == row) return p;
            i++;
        }
        return null;
    }

    private void updateControlButtonsState() {
        if (updateButtonBar == null || detailsTable == null) {
            return;
        }
        int selectedRow = detailsTable.getSelectedRow();
        boolean hasRowSelection = selectedRow >= 0 && selectedRow < rowTransitionDates.size();

        if (prevButton != null) {
            prevButton.setEnabled(hasRowSelection);
        }
        if (nextButton != null) {
            nextButton.setEnabled(hasRowSelection && rowTransitionDates.get(selectedRow) != null);
        }
        if (updateButton != null) {
            boolean timePending = (tableInstant != null && !tableInstant.equals(selectedInstant));
            boolean rowCanUpdate = (hasRowSelection && rowTransitionDates.get(selectedRow) != null);
            updateButton.setEnabled(timePending || rowCanUpdate);
        }
    }

    private void onNextClicked() {
        int selectedRow = detailsTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < rowTransitionDates.size()) {
            Date targetDate = rowTransitionDates.get(selectedRow);
            if (targetDate != null) {
                tableInstant = targetDate;
                PlanetaryInfo planetaryInfo = computation.compute(tableInstant, currentPlace);
                updateTable(planetaryInfo);
                if (selectedRow >= 0 && selectedRow < detailsTable.getRowCount()) {
                    detailsTable.setRowSelectionInterval(selectedRow, selectedRow);
                }
                updateControlButtonsState();
            }
        }
    }

    private void onPrevClicked() {
        int selectedRow = detailsTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < detailsTable.getRowCount()) {
            Planet p = getPlanetForRow(selectedRow);
            if (p != null) {
                Date curTime = getTableInstant();
                TransitChartComputation.SignTransition prevTrans =
                        computation.computePreviousSignTransition(curTime, currentPlace, p);
                if (prevTrans != null && prevTrans.getTransitionDate() != null) {
                    Date targetDate = roundUpToMinute(prevTrans.getTransitionDate());
                    tableInstant = targetDate;
                    PlanetaryInfo planetaryInfo = computation.compute(tableInstant, currentPlace);
                    updateTable(planetaryInfo);
                    if (selectedRow >= 0 && selectedRow < detailsTable.getRowCount()) {
                        detailsTable.setRowSelectionInterval(selectedRow, selectedRow);
                    }
                    updateControlButtonsState();
                }
            }
        }
    }

    private void onUpdateClicked() {
        // If table has stepped to a new time via >> or <<, apply tableInstant to chart
        if (tableInstant != null && !tableInstant.equals(selectedInstant)) {
            selectedInstant = tableInstant;
            updateChart();
            return;
        }
        // Otherwise, update chart to the selected row's transition date
        int selectedRow = detailsTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < rowTransitionDates.size()) {
            Date targetDate = rowTransitionDates.get(selectedRow);
            if (targetDate != null) {
                selectedInstant = targetDate;
                tableInstant = targetDate;
                updateChart();
            }
        }
    }

    /**
     * Rounds up a transition date to the next full minute (ceiling) if there are non-zero seconds or millis.
     * This guarantees that when a user views or inputs this rounded minute into the chart, the planet
     * will have already entered the destination sign and chart positions will match.
     */
    public static Date roundUpToMinute(Date date) {
        return AstroUtil.roundUpToMinute(date);
    }

    private String formatSubtitle(Date instant, Place place) {
        SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a");
        if (place.astrosoftTimeZone() != null) {
            sdf.setTimeZone(place.astrosoftTimeZone().getTimeZone());
        }
        String dateTimeStr = sdf.format(instant);

        String city = place.city() != null ? place.city().trim() : "";
        String country = place.country() != null ? place.country().trim() : "";
        String placeStr;
        if (!city.isEmpty() && !country.isEmpty()) {
            placeStr = city + ", " + country;
        } else if (!city.isEmpty()) {
            placeStr = city;
        } else {
            placeStr = country;
        }

        return "<html><center><font color='#14328c'><b>" + dateTimeStr + "</b></font><br><font color='#555555'>" + placeStr + "</font></center></html>";
    }

    public Date getSelectedInstant() {
        return selectedInstant != null ? selectedInstant : new Date();
    }

    public Place getCurrentPlace() {
        return currentPlace;
    }

    public Chart getChart() {
        return chart;
    }

    public JButton getEditButton() {
        return editButton;
    }

    public JButton getMoreButton() {
        return moreButton;
    }

    public JButton getUpdateButton() {
        return updateButton;
    }

    public JButton getPrevButton() {
        return prevButton;
    }

    public JButton getNextButton() {
        return nextButton;
    }

    public Date getTableInstant() {
        return tableInstant != null ? tableInstant : selectedInstant;
    }

    public JTable getDetailsTable() {
        return detailsTable;
    }

    public boolean isExpanded() {
        return isExpanded;
    }
}
