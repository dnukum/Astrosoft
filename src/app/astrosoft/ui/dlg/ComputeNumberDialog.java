/**
 * ComputeNumberDialog.java
 * Created On 2007, Sep 16, 2007 6:54:02 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.dlg;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ComponentListener;

import javax.swing.JButton;
import javax.swing.JPanel;

import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.ComputeNumberPanel;
import app.astrosoft.ui.comp.NameAddPanel;
import app.astrosoft.ui.util.UIConsts;

public class ComputeNumberDialog extends AstrosoftDialog {

	private static final Dimension dlgSize = new Dimension(400,200);
	private static final Dimension panelSize = new Dimension((int)(dlgSize.width * 0.90), (int)(dlgSize.height * 0.65));
	
	public ComputeNumberDialog(AstroSoft parent){
		super(parent,DisplayStrings.COMPUTE_NUMBER_STR.toString(),dlgSize);
		addComponents();
		if (!java.awt.GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("astrosoft.test.unattended")) {
			setVisible(true);
		}
	}

	private void addComponents() {
		
		JButton close = new JButton("Close");
		close.setFont(app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.BOLD, 11));
		close.addActionListener(closeListener);
		
		if (app.astrosoft.ui.util.UIUtil.getUiScalePercent() > 100) {
			JPanel body = new JPanel(new FlowLayout());
			body.add(new ComputeNumberPanel(panelSize));
			JPanel footer = new JPanel(new FlowLayout());
			footer.add(close);
			app.astrosoft.ui.util.UIUtil.setPanelBackground(body, UIConsts.THEME_CLR);
			app.astrosoft.ui.util.UIUtil.setPanelBackground(footer, UIConsts.THEME_CLR);
			setScrollableBodyAndFooter(body, footer);
		} else {
			dlgPanel.setLayout(new FlowLayout());
			dlgPanel.add(new ComputeNumberPanel(panelSize));
			dlgPanel.add(close);
			add(dlgPanel);
		}
		setBackground(UIConsts.THEME_CLR);
		
	}
	
	
	
}
