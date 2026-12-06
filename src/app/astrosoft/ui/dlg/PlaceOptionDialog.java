/**
 * PlaceOptionDialog.java
 * Created On 2006, Mar 11, 2006 3:13:01 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.dlg;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.PlaceChooser;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.util.Timer;

public class PlaceOptionDialog extends AstrosoftDialog {

	private static final Dimension dlgSize = new Dimension(400,280);
	private JButton okButton = new JButton(DisplayStrings.OK_STR.toString());
	private PlaceChooser placeChooser;
	//private Timer t = new Timer();
	
	public PlaceOptionDialog( AstroSoft parent ) {
		 
	     super( parent, "Set Default Location", dlgSize );
	     //t.printAndReset();
	     
	     initComponents();
	     //t.printAndReset();
	     okButton.setFont(UIUtil.getFont(java.awt.Font.BOLD, 11));
	     okButton.addActionListener(new ActionListener(){

			public void actionPerformed(ActionEvent e) {
				okClicked();
			}
	     });
	     //t.printAndReset();
	     if (!java.awt.GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("astrosoft.test.unattended")) {
	         setVisible(true);
	     }
	     //t.printAndReset();
	}

	private void initComponents() {
		
		placeChooser = new PlaceChooser(new Dimension(dlgSize.width - 50, dlgSize.height - 80), true);
		if (UIUtil.getUiScalePercent() > 100) {
			dlgPanel.setLayout(new java.awt.BorderLayout());
			JPanel body = new JPanel(new FlowLayout());
			body.add(placeChooser);
			JPanel footer = new JPanel(new FlowLayout());
			footer.add(okButton);
			UIUtil.setPanelBackground(body, UIConsts.THEME_CLR);
			UIUtil.setPanelBackground(footer, UIConsts.THEME_CLR);
			setScrollableBodyAndFooter(body, footer);
		} else {
			dlgPanel.setLayout(new FlowLayout());
			dlgPanel.add(placeChooser);
			dlgPanel.add(okButton);
			add(dlgPanel);
		}
		
		setBackground(UIConsts.THEME_CLR);
		
	}
	
	private void okClicked() {
		
		try{
		AstroSoft.getPreferences().setPlace(placeChooser.getSelectedPlace());
		if (parent != null) {
			parent.onDefaultPlaceOrPanTimeChanged();
		}
		closeDialog();
		}catch(Exception e){
			OptionDialog.showDialog("Place Enter Valid Latitude/Longitude ", JOptionPane.ERROR_MESSAGE);
		}
	}
}
