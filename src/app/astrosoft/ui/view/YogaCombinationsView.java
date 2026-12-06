/**
 * YogaCombinationsView.java
 * Created On 2007, Nov 16, 2007 3:21:40 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.Varga;
import app.astrosoft.consts.YogaCombination;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.comp.VargaChartPanel;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.xps.yoga.YogaResults;

public class YogaCombinationsView extends AstrosoftView{
	
	private static final Logger log = Logger.getLogger(YogaCombinationsView.class.getName());
	

	private static final Dimension viewSize = new Dimension(790, 470);
	
	private static final Dimension yogaSize = new Dimension((int)(viewSize.width * 0.20), viewSize.height);
	
	private static final Dimension chartSize = new Dimension((int)(viewSize.width * 0.50), (int) (viewSize.height * 0.60));
	
	private static final Point viewLoc = new Point(0,0);
	
	private JPanel chartPanel;
	
	private PlanetaryInfo planetaryInfo;

	private YogaResults yogaResults;

	private JEditorPane editorPane;

	private JList yogaList;
	
	public YogaCombinationsView(String title, YogaResults yogaResults, PlanetaryInfo planetaryInfo) {
		
		super(viewSize, viewLoc);
		this.planetaryInfo = planetaryInfo;
		this.yogaResults = yogaResults;
		
		JPanel yogaPanel = (UIUtil.getUiScalePercent() > 100) ? new JPanel(new BorderLayout()) : new JPanel();
		
		yogaList = new JList(yogaResults.getYogas().toArray());
		yogaList.setFont(UIUtil.getFont("Tahoma", Font.PLAIN, 11));
		
		yogaList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		yogaList.setSelectedIndex(0);
		
		if (UIUtil.getUiScalePercent() > 100) {
			javax.swing.JScrollPane listScroll = new javax.swing.JScrollPane(yogaList,
					javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
					javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
			listScroll.setBorder(BorderFactory.createEmptyBorder());
			yogaPanel.add(listScroll, BorderLayout.CENTER);
		} else {
			yogaPanel.add(yogaList);
		}
		
		yogaPanel.setPreferredSize(yogaSize);	
		
		
		final JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, yogaPanel, createResultPane());
		
		yogaPanel.setBorder(BorderFactory.createEtchedBorder());
		splitPane.setBorder(BorderFactory.createEmptyBorder());
		
		yogaList.addListSelectionListener(new ListSelectionListener(){

			public void valueChanged(ListSelectionEvent e) {
				//splitPane.remove(chartPanel);
				yogaChanged((YogaResults.Result)yogaList.getSelectedValue());
				//splitPane.add(chartPanel);
			}
		});
		
		add(splitPane,BorderLayout.CENTER);
		if (UIUtil.getUiScalePercent() > 100) {
			Dimension pref = getPreferredSize();
			setPreferredSize(new Dimension(Math.min(pref.width, 1220), pref.height));
			yogaPanel.setPreferredSize(new Dimension(Math.min(UIUtil.scalePx(yogaSize.width), 260), yogaPanel.getPreferredSize().height));
			splitPane.setDividerLocation(Math.min(UIUtil.scalePx(yogaSize.width), 260));
		}
	}
	
	private void yogaChanged(YogaResults.Result selectedYoga) {
		
		editorPane.setText(selectedYoga.getYoga().getHtmlString());
		
		/*try {
			editorPane.setPage("file://C:\\Documents and Settings\\Raja\\Desktop\\AstroScrap.java.html");
		} catch (IOException e) {
			log.log(Level.SEVERE, "Exception in creation yoga detail html" , e);

		}*/
	}

	private JSplitPane createResultPane(){
		
		chartPanel = new JPanel(new BorderLayout());
		
		//chartPanel.add(new Chart(new PlanetChartData(Varga.Rasi, planetaryInfo), chartSize), BorderLayout.CENTER);
		
		Dimension effectiveChartSize = chartSize;
		if (UIUtil.getUiScalePercent() > 100) {
			int cappedW = Math.min(UIUtil.scalePx(chartSize.width), 540);
			int cappedH = Math.min(UIUtil.scalePx(chartSize.height), 360);
			double scale = UIUtil.getUiScalePercent() / 100.0;
			effectiveChartSize = new Dimension((int) Math.round(cappedW / scale), (int) Math.round(cappedH / scale));
		}
		chartPanel.add(new VargaChartPanel(planetaryInfo, effectiveChartSize), BorderLayout.CENTER);
		
		final JSplitPane yogaResultPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chartPanel, createYogaDetailPane());
		
		chartPanel.setBorder(BorderFactory.createEtchedBorder());
		yogaResultPane.setBorder(BorderFactory.createEmptyBorder());
		
		return yogaResultPane;
	}
	
	private Component createYogaDetailPane(){
		
		//JPanel yogaDetail= new JPanel();
		
		editorPane = UIUtil.createHtmlPane("", UIUtil.getFont(Font.PLAIN, 12));
		editorPane.setOpaque(true);
		if (editorPane.getEditorKit() instanceof javax.swing.text.html.HTMLEditorKit) {
			((javax.swing.text.html.HTMLEditorKit) editorPane.getEditorKit()).getStyleSheet()
					.addRule("body, p, div, span, li, ul, table, td, th, font { font-family: "
							+ UIUtil.getHtmlFontFamily() + "; font-size: " + UIUtil.scaleFontSize(12) + "px; }");
		}
				
		yogaChanged((YogaResults.Result)yogaList.getSelectedValue()); 
		
		editorPane.setBorder(BorderFactory.createEtchedBorder());
		javax.swing.JScrollPane detailScroll = new javax.swing.JScrollPane(editorPane,
				javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		detailScroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());
		return detailScroll;
		
		
	}
}

