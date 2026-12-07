/*
 * AstrosoftDialog.java
 *
 * Created on October 30, 2005, 8:08 PM
 *
 * @author unknown
 */

package  app.astrosoft.ui.dlg;

import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JDialog;
import javax.swing.JPanel;
import org.netbeans.lib.awtextra.AbsoluteLayout;

public abstract class AstrosoftDialog extends javax.swing.JDialog {
    
    protected AstroSoft parent;
    protected JPanel dlgPanel;
    
    protected  ActionListener closeListener = new ActionListener(){

		public void actionPerformed(ActionEvent e) {
			
			closeDialog();
		}
    	
    };
    
    /** Creates a new instance of AstrosoftDialog */
    public AstrosoftDialog(AstroSoft parent, String title, Dimension size) {
        
        super( parent, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL );
        this.parent = parent;
        dlgPanel = new JPanel(new AbsoluteLayout());
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        
        /*java.awt.Dimension screenSize =
            java.awt.Toolkit.getDefaultToolkit(  ).getScreenSize(  );*/
        
        UIUtil.clampDialogBounds(this, UIUtil.scaleDim(size), null);
        this.setResizable(false);
        this.setAlwaysOnTop(true);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                toFront();
                requestFocus();
            }
        });

        getRootPane().registerKeyboardAction(
            closeListener,
            javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }
    
    public void setBackground(Color bgColor){
    	super.setBackground(bgColor);
    	getContentPane().setBackground(bgColor);
        UIUtil.setPanelBackground(dlgPanel, bgColor);
    }
    
    // Sets background to theme color
    public void setBackground(){
    	setBackground(UIConsts.getChartBackground());
    }
    
    public void closeDialog(){
        setVisible(false);
        dispose();
    }

    protected void setScrollableBodyAndFooter(javax.swing.JComponent body, javax.swing.JComponent footer) {
        javax.swing.JScrollPane scrollPane = new javax.swing.JScrollPane(
                body,
                javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
        scrollPane.getHorizontalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
        if (body != null && body.isOpaque()) {
            scrollPane.getViewport().setBackground(body.getBackground());
        }

        java.awt.Container content = getContentPane();
        content.removeAll();
        content.setLayout(new java.awt.BorderLayout());
        content.add(scrollPane, java.awt.BorderLayout.CENTER);
        if (footer != null) {
            content.add(footer, java.awt.BorderLayout.SOUTH);
        }
        content.revalidate();
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible && getModalityType() != java.awt.Dialog.ModalityType.MODELESS
                && (java.awt.GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended"))) {
            return;
        }
        if (visible) {
            javax.swing.SwingUtilities.invokeLater(() -> {
                toFront();
                requestFocus();
            });
        }
        super.setVisible(visible);
    }
    
    public void resetSize(Dimension size){
        UIUtil.clampDialogBounds(this, UIUtil.scaleDim(size), null);
    }
}
