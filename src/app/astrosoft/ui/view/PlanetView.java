/**
 * PlanetPanel.java
 *
 * Created on January 10, 2003, 3:45 PM
 * @author  E. Rajasekar
 */
package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;

import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.DisplayFormat;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.TableStyle;
import app.astrosoft.ui.comp.TitleLabel;
import app.astrosoft.ui.comp.TitledTable;
import app.astrosoft.ui.table.AstrosoftTable;
import app.astrosoft.ui.table.AstrosoftTableModel;
import app.astrosoft.ui.table.ColumnMetaData;
import app.astrosoft.ui.table.PlanetCellRenderer;
import app.astrosoft.ui.util.PlanetLabels;
import app.astrosoft.ui.util.UIUtil;


public class PlanetView extends AstrosoftView {

	PlanetaryInfo planetaryInfo;

	/** Creates a new instance of PlanetPanel 
     */
    public PlanetView(String title, PlanetaryInfo planetaryInfo) {

    	super(title, new Dimension(720, 295));
    	this.planetaryInfo = planetaryInfo;

    	ColumnMetaData colMetaData = planetaryInfo.getPlanateryInfoColumnMetaData();
    	AstrosoftTable planetTable = new AstrosoftTable(new AstrosoftTableModel(
				planetaryInfo.getPlanateryInfoTableData(), colMetaData), TableStyle.STANDARD);
		planetTable.setColumnWidth(170, AstrosoftTableColumn.Longitude);
		planetTable.setColumnWidth(160, AstrosoftTableColumn.NakshathraPada);
		planetTable.setColumnWidth(150, AstrosoftTableColumn.Planet);



    	
    	PlanetCellRenderer planetRenderer = new PlanetCellRenderer(planetTable.getCellRenderer(AstrosoftTableColumn.Planet), DisplayFormat.FULL_NAME, true, true, planetaryInfo.getPlanetDirection());
		planetRenderer.setPlanetStatus(PlanetLabels.statuses(planetaryInfo));
		planetRenderer.setPlanetCombustion(planetaryInfo.getPlanetCombustion());
		planetTable.setCellRenderer(planetRenderer, AstrosoftTableColumn.Planet);

		planetTable.setCellRenderer(new DefaultTableCellRenderer() {
			{
				putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
				setHorizontalAlignment(JLabel.CENTER);
				setFont(UIUtil.getFont("Verdana", Font.PLAIN, 10));
			}

			@Override
			public Component getTableCellRendererComponent(JTable table, Object value,
					boolean isSelected, boolean hasFocus, int row, int column) {
				super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
				String raw = (value != null) ? value.toString().trim() : "";
				int paren = raw.indexOf('(');
				if (paren > 0) {
					String line1 = raw.substring(0, paren).trim();
					String line2 = raw.substring(paren).trim();
					setText("<html><center style='font-family:" + UIUtil.getHtmlFontFamily() + ";'>"
							+ line1 + "<br>" + line2 + "</center></html>");
				} else {
					setText(raw);
				}
				return this;
			}
		}, AstrosoftTableColumn.Longitude);

		planetTable.enableHorizontalScrollFit(70);
		FontMetrics fm = planetTable.getFontMetrics(UIUtil.getFont("Verdana", Font.PLAIN, 10));
		int twoLineHeight = fm.getHeight() * 2 + UIUtil.scalePx(8);
		if (planetTable.getRowHeight() < twoLineHeight) {
			planetTable.setRowHeight(twoLineHeight);
		}
		TitleLabel label = new TitleLabel(DisplayStrings.PLANET_POS_STR);

		TitledTable tablePanel = new TitledTable(label, planetTable, viewSize);
		
		add(tablePanel,BorderLayout.CENTER);
		
		this.setVisible(true);

    }

}
