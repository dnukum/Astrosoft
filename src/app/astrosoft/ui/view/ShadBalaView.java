/**
 * ShadPanel.java
 *
 * Created on July 12, 2003, 4:02 PM
 * @ author E. Rajasekar.
 */
package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.text.DecimalFormat;

import javax.swing.JScrollPane;

import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.TableStyle;
import app.astrosoft.core.ShadBala;
import app.astrosoft.ui.comp.AstrosoftTabbedPane;
import app.astrosoft.ui.comp.TitledTable;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.SortableTable;
import app.astrosoft.ui.table.SortableTableModel;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

public class ShadBalaView extends AstrosoftView {

	ShadBala shadBala;

	private static final Dimension planetBalaTableSize = new Dimension(710, 222);
	private static final Dimension bhavaBalaTableSize = new Dimension(630, 288);
	private static final Dimension tabbedPaneSize = new Dimension(750, 380);
	private static final Dimension panelSize = new Dimension(
			tabbedPaneSize.width, tabbedPaneSize.height + 20);
	
	/*
	 * Creates a new instance of EphPanel
	 * 
	 */
	public ShadBalaView(String title, ShadBala shadBala, Point loc) {

		super(title, panelSize, loc);
		this.shadBala = shadBala;

		TitledTable shadBalaTablePanel = makeFittedTitledTable(makePlanetBalaTable(), planetBalaTableSize);
		TitledTable sthanaBalaTablePanel = makeFittedTitledTable(makeSthanaBalaTable(), planetBalaTableSize);
		TitledTable kalaBalaTablePanel = makeFittedTitledTable(makeKalaBalaTable(), planetBalaTableSize);
		TitledTable bhavaBalaTablePanel = makeFittedTitledTable(makeBhavaBalaTable(), bhavaBalaTableSize);

		AstrosoftTabbedPane tabbedPane = new AstrosoftTabbedPane();
		tabbedPane.setFont(UIUtil.getFont(Font.BOLD, 12));

		tabbedPane.addTab(AstrosoftTableColumn.ShadBala.toString(),
				shadBalaTablePanel);
		tabbedPane.addTab(AstrosoftTableColumn.SthanaBala.toString(),
				sthanaBalaTablePanel);
		tabbedPane.addTab(AstrosoftTableColumn.KalaBala.toString(),
				kalaBalaTablePanel);
		tabbedPane.addTab(AstrosoftTableColumn.BhavaBala.toString(),
				bhavaBalaTablePanel);

		add(tabbedPane, BorderLayout.CENTER);
		setRawContentSize(tabbedPane.getPreferredSize());

		this.setVisible(true);
	}

	private TitledTable makeFittedTitledTable(AstrosoftTable table, Dimension fallbackSize) {
		TitledTable titled = new TitledTable(table, fallbackSize);
		JScrollPane sp = titled.getScrollPane();
		if (sp != null && table != null) {
			Insets insets = sp.getInsets();
			int prefColW = table.getPreferredSize().width;
			int headerH = table.getTableHeader() != null
					? table.getTableHeader().getPreferredSize().height
					: UIUtil.scalePx(22);
			int rowsH = table.getRowCount() * table.getRowHeight();
			int rawW = prefColW + insets.left + insets.right + 2;
			int rawH = headerH + rowsH + insets.top + insets.bottom + 2;
			Rectangle screen = UIUtil.getUsableScreenBounds(this);
			int maxW = Math.max(UIUtil.scalePx(fallbackSize.width), screen.width - UIUtil.scalePx(120));
			titled.setScrollPanePreferredSizeRaw(new Dimension(Math.min(rawW, maxW), rawH));
		}
		return titled;
	}

	private AstrosoftTable makeKalaBalaTable() {
		AstrosoftTable kalaBalaTable = new AstrosoftTable(
				new AstrosoftTableModel(shadBala.getPlanetBalaTableData(),
						shadBala.getKalaBalaColumnMetaData()),
				TableStyle.STANDARD);
		
		kalaBalaTable.setColumnWidth(100, AstrosoftTableColumn.NatonnataBala);
		kalaBalaTable.setColumnColor(AstrosoftTableColumn.KalaBala, Color.RED);
		kalaBalaTable.enableHorizontalScrollFit(64);
		
		return kalaBalaTable;
	}

	private AstrosoftTable makeSthanaBalaTable() {
		AstrosoftTable sthanaBalaTable = new AstrosoftTable(
				new AstrosoftTableModel(shadBala.getPlanetBalaTableData(),
						shadBala.getSthanaBalaColumnMetaData()),
				TableStyle.STANDARD);
		
		sthanaBalaTable.setColumnWidth(120, AstrosoftTableColumn.OjaYugmarasyamsaBala);
		sthanaBalaTable.setColumnWidth(100, AstrosoftTableColumn.SaptavargajaBala);
		sthanaBalaTable.setColumnColor(AstrosoftTableColumn.SthanaBala, Color.RED);
		sthanaBalaTable.enableHorizontalScrollFit(64);
		
		return sthanaBalaTable;
	}

	private AstrosoftTable makeBhavaBalaTable() {
		SortableTable bhavaBalaTable = new SortableTable(
				new SortableTableModel(shadBala.getBhavaBalaTableData(),
						shadBala.getBhavaBalaColumnMetaData()),
				TableStyle.STANDARD);

		bhavaBalaTable.setColumnWidth(100, AstrosoftTableColumn.BhavaAdhipathiBala);
		bhavaBalaTable.setColumnColor(AstrosoftTableColumn.Rank, UIConsts.DARK_RED);
		bhavaBalaTable.setColumnColor(AstrosoftTableColumn.BhavaBala, Color.RED);
		bhavaBalaTable.setColumnColor(AstrosoftTableColumn.Rupa, Color.RED);
		bhavaBalaTable.setColumnNumberFormat(AstrosoftTableColumn.Rupa, new DecimalFormat("0.0"));
		bhavaBalaTable.enableHorizontalScrollFit(64);
		
		return bhavaBalaTable;
	}

	private AstrosoftTable makePlanetBalaTable() {
		SortableTable planetBalaTable = new SortableTable(
				new SortableTableModel(shadBala.getPlanetBalaTableData(),
						shadBala.getPlanetBalaColumnMetaData()),
				TableStyle.STANDARD);

		planetBalaTable.setColumnColor(AstrosoftTableColumn.Rank, UIConsts.DARK_RED);
		planetBalaTable.setColumnColor(AstrosoftTableColumn.ShadBala, Color.RED);
		planetBalaTable.setColumnColor(AstrosoftTableColumn.BalaPercentage, Color.RED);
		planetBalaTable.setColumnColor(AstrosoftTableColumn.Rupa, Color.RED);
		planetBalaTable.setColumnColor(AstrosoftTableColumn.KashtaBala, Color.BLACK);
		planetBalaTable.setColumnColor(AstrosoftTableColumn.IshtaBala, UIConsts.DARK_GREEN);
		planetBalaTable.setColumnNumberFormat(AstrosoftTableColumn.Rupa, new DecimalFormat("0.0"));
		planetBalaTable.setColumnNumberFormat(AstrosoftTableColumn.ResidentialStrength, new DecimalFormat("00.0"));
		planetBalaTable.enableHorizontalScrollFit(64);
		
		return planetBalaTable;
	}

}
