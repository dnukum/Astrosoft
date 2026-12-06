/*
 * MuhurthaInput.java
 *
 * Created on October 30, 2005, 6:40 PM
 *
 * @author E. Rajasekar
 */

package app.astrosoft.ui.dlg;

import app.astrosoft.consts.DisplayConsts;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.core.Muhurtha;
import app.astrosoft.ui.comp.RasiNakshathraChooser;
import app.astrosoft.ui.util.LocationGenerator;
import app.astrosoft.ui.util.UIConsts;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import org.netbeans.lib.awtextra.AbsoluteConstraints;
import org.netbeans.lib.awtextra.AbsoluteLayout;


public class MuhurthaInput extends AstrosoftDialog {
    
    private static final Dimension dlgSize = new Dimension(300,350);
    private static final Dimension nakChooserSize = new Dimension(dlgSize.width - 60,100);
    private static final Point origin = new Point (30,30);
    private static final Rectangle nakPanelLoc = new Rectangle(new Point(30,30), nakChooserSize);
    private static final Rectangle filterPanelLoc = new Rectangle(nakPanelLoc.x, nakPanelLoc.y + nakPanelLoc.height + 20, nakPanelLoc.width, nakPanelLoc.height);
    
    private JCheckBox chandraFilter;
    private JCheckBox nakFilter;
    private JButton okButton;
    private RasiNakshathraChooser nakPanel;
    
    /** Creates a new instance of MuhurthaInput */
    public MuhurthaInput(AstroSoft parent) {
        
        super( parent, "Muhurtha For", dlgSize);
        initComponents();
    }
    
    public void initComponents(){
        
        //Init controls
        nakPanel = new RasiNakshathraChooser(DisplayStrings.NAK_STR.toString(),
                app.astrosoft.ui.util.UIUtil.scaleDim(nakChooserSize));
        JPanel filterPanel = new JPanel();
        filterPanel.setLayout(new javax.swing.BoxLayout(filterPanel, javax.swing.BoxLayout.Y_AXIS));
        chandraFilter = new JCheckBox(DisplayStrings.FILTER_BY_CHANDRA_STR.toString(), true);
        nakFilter = new JCheckBox(DisplayStrings.FILTER_BY_MUHURTHA_STR.toString());
        okButton = new JButton("Ok");
        java.awt.Font f = app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.PLAIN, 11);
        chandraFilter.setFont(f);
        nakFilter.setFont(f);
        chandraFilter.setOpaque(false);
        nakFilter.setOpaque(false);
        okButton.setFont(app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.BOLD, 11));
        filterPanel.setBorder(UIConsts.getTitleBorder(DisplayStrings.FILTER_STR.toString()));
        okButton.addActionListener(new ActionListener(){
            public void actionPerformed(ActionEvent e){
                okButtonClicked();
            }
        });
        
        filterPanel.add(chandraFilter);
        filterPanel.add(javax.swing.Box.createVerticalStrut(app.astrosoft.ui.util.UIUtil.scalePx(4)));
        filterPanel.add(nakFilter);

        dlgPanel.setLayout(new java.awt.GridBagLayout());
        int pad = app.astrosoft.ui.util.UIUtil.scalePx(16);
        dlgPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(pad, pad, pad / 2, pad));
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gbc.insets = new java.awt.Insets(0, 0, app.astrosoft.ui.util.UIUtil.scalePx(12), 0);
        dlgPanel.add(nakPanel, gbc);

        gbc.gridy = 1;
        gbc.insets = new java.awt.Insets(0, 0, 0, 0);
        dlgPanel.add(filterPanel, gbc);

        JPanel footer = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER));
        footer.add(okButton);
        app.astrosoft.ui.util.UIUtil.setPanelBackground(footer, UIConsts.THEME_CLR);

        setScrollableBodyAndFooter(dlgPanel, footer);
        setBackground(UIConsts.THEME_CLR);
        if (!java.awt.GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("astrosoft.test.unattended")) {
            setVisible(true);
        }
    }
    
    private void okButtonClicked(){
        Muhurtha m = new Muhurtha(AstroSoft.today, nakPanel.getSelectedRasi(), nakPanel.getSelectedNakshathra(), chandraFilter.isSelected(), nakFilter.isSelected(), 2);
        parent.displayMuhurtha(m);
        closeDialog();
    }
    
}

