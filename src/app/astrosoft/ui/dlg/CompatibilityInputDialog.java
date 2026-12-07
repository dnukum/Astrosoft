/**
 * CompactibilityInputDialog.java
 * Created On 2006, Jun 3, 2006 3:26:28 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.dlg;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SpringLayout;

import app.astrosoft.beans.BirthData;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.Horoscope;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.BirthDataPanel;
import app.astrosoft.ui.comp.RasiNakshathraChooser;
import app.astrosoft.ui.util.SpringUtilities;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

public class CompatibilityInputDialog extends AstrosoftDialog {

	private static final Dimension dlgSize = new Dimension(740, 430);
	private static final Dimension panelSize = new Dimension(dlgSize.width - 10 , dlgSize.height );

	private static final Dimension couplePanelSize = new Dimension(((int)panelSize.width / 2)  , panelSize.height - 90);


	private JTabbedPane tabbedPane;

	private BirthDataPanel boyDataPanel;
	private BirthDataPanel girlDataPanel;

	private RasiNakshathraChooser bRasiNakChooser;

	private RasiNakshathraChooser gRasiNakChooser;

	private JButton horOkButton = new JButton(DisplayStrings.OK_STR.toString());
	private JButton starOkButton = new JButton(DisplayStrings.OK_STR.toString());

	private JTextField boyName = new JTextField(14);
	private JTextField girlName = new JTextField(14);

	private boolean isMarriageMatch = false;

	public CompatibilityInputDialog(AstroSoft parent){
		this(parent, false);
	}

	public CompatibilityInputDialog(AstroSoft parent, boolean isMarriageMatch){
		this(parent, isMarriageMatch, true);
	}

	public CompatibilityInputDialog(AstroSoft parent, boolean isMarriageMatch, boolean autoShow){
		super( parent, isMarriageMatch ? "Enter Birth Details - Marriage Match" : "Enter Birth Details - Marriage Compatibility", dlgSize );
		this.isMarriageMatch = isMarriageMatch;
		initComponents();
		addComponents();
		if (autoShow && !java.awt.GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("astrosoft.test.unattended")) {
			setVisible(true);
		}
	}

	public CompatibilityInputDialog(AstroSoft parent, String boyName, String girlName, Rasi boyRasi, Rasi girlRasi, Nakshathra boyNak, Nakshathra girlNak){
		this(parent);

		this.boyName.setText(boyName);
		this.girlName.setText(girlName);

		bRasiNakChooser.setSelectedRasiNakshthra(boyRasi, boyNak);
		gRasiNakChooser.setSelectedRasiNakshthra(girlRasi, girlNak);
		tabbedPane.setSelectedIndex(1);
	}

	public CompatibilityInputDialog(AstroSoft parent, BirthData boyBirthData, BirthData girlBirthData){
		this(parent);
		boyDataPanel.setBirthData(boyBirthData);
		girlDataPanel.setBirthData(girlBirthData);

	}

	private void initComponents() {

		tabbedPane = new JTabbedPane();
		tabbedPane.setFont(UIUtil.getFont(Font.BOLD, 11));
		horOkButton.setFont(UIUtil.getFont(Font.BOLD, 11));
		starOkButton.setFont(UIUtil.getFont(Font.BOLD, 11));
		horOkButton.setPreferredSize(UIUtil.scaleDim(88, 30));
		starOkButton.setPreferredSize(UIUtil.scaleDim(88, 30));
		boyName.setFont(UIUtil.getFont(Font.PLAIN, 11));
		girlName.setFont(UIUtil.getFont(Font.PLAIN, 11));


		horOkButton.addActionListener(new ActionListener(){

			public void actionPerformed(ActionEvent e) {

				Horoscope boyHoroscope = new Horoscope(boyDataPanel.getBirthData());
				Horoscope girlHoroscope = new Horoscope(girlDataPanel.getBirthData());
				if (isMarriageMatch) {
					parent.displayMarriageMatch(boyHoroscope, girlHoroscope);
				} else {
					parent.displayCompatibility(boyHoroscope, girlHoroscope);
				}
				closeDialog();
			}

		});

		starOkButton.addActionListener(new ActionListener(){

			public void actionPerformed(ActionEvent e) {

				Rasi bRasi = bRasiNakChooser.getSelectedRasi();
		        Rasi gRasi = gRasiNakChooser.getSelectedRasi();

		        Nakshathra bNak = bRasiNakChooser.getSelectedNakshathra();
		        Nakshathra gNak = gRasiNakChooser.getSelectedNakshathra();

		        if (isMarriageMatch) {
		        	parent.displayMarriageMatch(boyName.getText(), girlName.getText(), bRasi, gRasi, bNak, gNak);
		        } else {
		        	parent.displayCompatibility(boyName.getText(), girlName.getText(), bRasi, gRasi, bNak, gNak);
		        }
		        closeDialog();
			}
		});
	}

	private void addComponents() {

		dlgPanel.setLayout(new BorderLayout());

		tabbedPane.add(DisplayStrings.HOROSCOPE_STR.toString(), createHoroscopePanel());
		tabbedPane.add(DisplayStrings.STAR_STR.toString(), createStarPanel());

		dlgPanel.add(tabbedPane, BorderLayout.CENTER);
		add(dlgPanel);
		setBackground(UIConsts.getChartBackground());
	}

	private JPanel createHoroscopePanel(){

		JPanel p = new JPanel(new BorderLayout());

		boyDataPanel = new BirthDataPanel(couplePanelSize, DisplayStrings.BOY_DATA_STR.toString());
		girlDataPanel = new BirthDataPanel(couplePanelSize, DisplayStrings.GIRL_DATA_STR.toString());

		JPanel formsPanel = new JPanel(new BorderLayout());
		formsPanel.setOpaque(false);
		formsPanel.add(boyDataPanel, BorderLayout.WEST);
		formsPanel.add(girlDataPanel, BorderLayout.EAST);

		if (UIUtil.getUiScalePercent() > 100) {
			javax.swing.JScrollPane sp = new javax.swing.JScrollPane(formsPanel,
					javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
					javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
			sp.setBorder(javax.swing.BorderFactory.createEmptyBorder());
			sp.getViewport().setBackground(UIConsts.getChartBackground());
			sp.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
			sp.getHorizontalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
			p.add(sp, BorderLayout.CENTER);
		} else {
			p.add(formsPanel, BorderLayout.CENTER);
		}

		JPanel okButtonPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, UIUtil.scalePx(8), UIUtil.scalePx(6)));
		okButtonPanel.add(horOkButton);
		p.add(okButtonPanel, BorderLayout.PAGE_END);

		UIUtil.setPanelBackground(p, UIConsts.getChartBackground());
		return p;
	}

	private JPanel createStarPanel(){

		JPanel p = new JPanel(new BorderLayout());
		bRasiNakChooser = new RasiNakshathraChooser(new Dimension(couplePanelSize.width - 12 ,couplePanelSize.height -150));
		gRasiNakChooser = new RasiNakshathraChooser(new Dimension(couplePanelSize.width - 12,couplePanelSize.height - 150));


		JPanel boyPanel = new JPanel(new BorderLayout());
		JPanel girlPanel = new JPanel(new BorderLayout());

		JPanel bNamePanel = new JPanel();
		JPanel gNamePanel = new JPanel();


		JLabel bNameLabel = new JLabel("  " + DisplayStrings.NAME_STR.toString() + "                      ");
		bNameLabel.setFont(UIUtil.getFont(Font.BOLD, 12));
		bNamePanel.add(bNameLabel);
		bNamePanel.add(boyName);

		boyPanel.add(bNamePanel, BorderLayout.PAGE_START);
		boyPanel.add(bRasiNakChooser, BorderLayout.CENTER);


		JLabel gNameLabel = new JLabel("  " + DisplayStrings.NAME_STR.toString() + "                      ");
		gNameLabel.setFont(UIUtil.getFont(Font.BOLD, 12));
		gNamePanel.add(gNameLabel);
		gNamePanel.add(girlName);

		girlPanel.add(gNamePanel, BorderLayout.PAGE_START);
		girlPanel.add(gRasiNakChooser, BorderLayout.CENTER);

		boyPanel.setBorder(UIConsts.getTitleBorder(DisplayStrings.BOY_DATA_STR));
		girlPanel.setBorder(UIConsts.getTitleBorder(DisplayStrings.GIRL_DATA_STR));

		JPanel formsPanel = new JPanel(new BorderLayout());
		formsPanel.setOpaque(false);
		formsPanel.add(boyPanel, BorderLayout.WEST);
		formsPanel.add(girlPanel, BorderLayout.EAST);

		if (UIUtil.getUiScalePercent() > 100) {
			javax.swing.JScrollPane sp = new javax.swing.JScrollPane(formsPanel,
					javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
					javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
			sp.setBorder(javax.swing.BorderFactory.createEmptyBorder());
			sp.getViewport().setBackground(UIConsts.getChartBackground());
			sp.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
			sp.getHorizontalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
			p.add(sp, BorderLayout.CENTER);
		} else {
			p.add(formsPanel, BorderLayout.CENTER);
		}

		JPanel okButtonPanel = new JPanel();
		okButtonPanel.add(starOkButton);
		p.add(okButtonPanel, BorderLayout.PAGE_END);
		UIUtil.setPanelBackground(p, UIConsts.getChartBackground());
		return p;
	}

	public BirthDataPanel getBoyDataPanel() {
		return boyDataPanel;
	}

	public BirthDataPanel getGirlDataPanel() {
		return girlDataPanel;
	}

}
