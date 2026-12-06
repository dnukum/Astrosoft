/*
 * AstrosoftMenuBar.java
 *
 * Created on August 6, 2005, 7:51 PM
 *
 * @author E. Rajasekar.
 */

package app.astrosoft.ui.comp;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenuBar;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

import app.astrosoft.consts.Command;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.AstrosoftActionManager;
import app.astrosoft.ui.dlg.OptionDialog;

public class AstrosoftMenuBar extends JMenuBar
{
	
	List<JMenu> menus;
	JMenu[] viewSubMenus;
	JMenu[] optionSubMenus;
	JMenuItem[] fileMenuItems;
	JMenuItem[] editMenuItems;
	JMenuItem[] viewMenuItems;
	JMenuItem[] computeMenuItems;
	JMenuItem[] optionMenuItems;
	JRadioButtonMenuItem[] ayaMenuItems;
    JRadioButtonMenuItem[] nodeMenuItems;
    JRadioButtonMenuItem[] langMenuItems;
    JRadioButtonMenuItem[] themeMenuItems;
    JRadioButtonMenuItem[] styleMenuItems;
    private JCheckBoxMenuItem notesMenuItem;
 	
    AstrosoftActionManager actionMgr;
   
    public AstrosoftMenuBar(AstrosoftActionManager actionMgr) {
        
    	this.actionMgr = actionMgr;
    	
    	menus = new ArrayList<JMenu>();

    	// File Menu
    	JMenu menu = new JMenu( "File" );
    	
    	EnumSet<Command> fileItems = Command.fileMenuItems();
    	fileMenuItems = new JMenuItem[fileItems.size()];

    	int i = 0;
    	for(Command fileItem : fileItems){
    		fileMenuItems[i++] = new JMenuItem( actionMgr.getAction( fileItem ));
    	}
    	
    	menus.add(menu);
    	addMenuItems(menu, fileMenuItems);
    	
    	// Edit Menu
    	EnumSet<Command> editItems = Command.editMenuItems();
        menu = new JMenu( "Edit " );
        editMenuItems = new JMenuItem[editItems.size()];
    	
        i = 0;
    	for(Command editItem : editItems){
    		editMenuItems[i++] = new JMenuItem( actionMgr.getAction( editItem ));
    	}
    	
        addMenuItems(menu, editMenuItems);
        
        menus.add(menu);
        
        //AstrosoftView Menu
        menu = new JMenu( "View" );
        viewSubMenus = new JMenu[1];
        
        viewMenuItems = new JMenuItem[12];
        
        viewMenuItems[0] = new JMenuItem( actionMgr.getAction( Command.CHART_VIEW));
        addMenuItems(menu,viewMenuItems,0,0);
        
        viewMenuItems[1] = new JMenuItem( actionMgr.getAction( Command.DASAS_VIEW )) ;
        viewMenuItems[2] = new JMenuItem( actionMgr.getAction( Command.PLANET_POS_VIEW )) ;
        viewMenuItems[3] = new JMenuItem( actionMgr.getAction( Command.BHAVA_POS_VIEW)) ;
        viewMenuItems[4] = new JMenuItem( actionMgr.getAction( Command.DIV_CHART_VIEW ) ) ;
        viewMenuItems[5] = new JMenuItem( actionMgr.getAction( Command.ASHTAVARGA_VIEW )) ;
        viewMenuItems[6] = new JMenuItem( actionMgr.getAction( Command.SHADBALA_VIEW ) );
        viewMenuItems[7] = new JMenuItem( actionMgr.getAction( Command.YOGA_COMBINATIONS_VIEW ) );
        addMenuItems(menu,viewMenuItems,1,7 );
        menu.add(new JSeparator(SwingConstants.HORIZONTAL));
        viewMenuItems[8] = new JMenuItem( actionMgr.getAction( Command.EPHEMERIS_VIEW ) );
        viewMenuItems[9] = new JMenuItem( actionMgr.getAction( Command.PANCHANG_VIEW ) );
        viewMenuItems[10] = new JMenuItem( actionMgr.getAction( Command.MY_MUHURTA_VIEW ) );
        viewMenuItems[11] = new JMenuItem( actionMgr.getAction( Command.TRANSIT_CHART ) );
        addMenuItems(menu,viewMenuItems,8,11 );
        menu.add(new JSeparator(SwingConstants.HORIZONTAL));
        
        notesMenuItem = new JCheckBoxMenuItem(actionMgr.getAction(Command.NOTES));
        notesMenuItem.setIcon(null);
        menu.add(notesMenuItem);
        
        menus.add(menu);
        
        // Compute Menu
        menu = new JMenu( "Compute" );

        EnumSet<Command> compItems = Command.computeMenuItems();
        computeMenuItems = new JMenuItem[compItems.size()];
        
        i = 0;
        for(Command compItem : compItems){
        	computeMenuItems[i++] = new JMenuItem( actionMgr.getAction( compItem ) );	
        }
        
        addMenuItems(menu, computeMenuItems);
        
        menus.add(menu);

        constructNumerologyMenu();
        //constructExportMenu();
        
        // Option Menu
        menu = new JMenu( "Options" );

        // Option Ayanamsa Sub Menu
        JMenu ayaSubMenu = new JMenu( "Ayanamsa " );
        ButtonGroup ayaBtnGrp = new ButtonGroup(  );
        EnumSet<Command> ayaOptions = Command.ayanamsaOptions();
        ayaMenuItems = new JRadioButtonMenuItem[ayaOptions.size()];
        i = 0;
        for ( Command ayanamsa : ayaOptions ) {
            ayaMenuItems[i] = new JRadioButtonMenuItem( actionMgr.getAction( ayanamsa) );
            ayaSubMenu.add( ayaMenuItems[i] );
            ayaBtnGrp.add( ayaMenuItems[i] );
            i++;
        }
        menu.add( ayaSubMenu );

        // Option Lunar Nodes Sub Menu
        JMenu nodeSubMenu = new JMenu( "Lunar Nodes " );
        ButtonGroup nodeBtnGrp = new ButtonGroup(  );
        EnumSet<Command> nodeOptions = Command.nodeOptions();
        nodeMenuItems = new JRadioButtonMenuItem[nodeOptions.size()];
        i = 0;
        for ( Command nodeOpt : nodeOptions ) {
            nodeMenuItems[i] = new JRadioButtonMenuItem( actionMgr.getAction( nodeOpt ) );
            nodeSubMenu.add( nodeMenuItems[i] );
            nodeBtnGrp.add( nodeMenuItems[i] );
            i++;
        }
        menu.add( nodeSubMenu );

        menu.addSeparator();

        // Option Language Sub Menu
        JMenu langSubMenu = new JMenu( "Language " );
        ButtonGroup langBtnGrp = new ButtonGroup(  );
        EnumSet<Command> langOptions = Command.langOptions();
        langMenuItems = new JRadioButtonMenuItem[langOptions.size()];
        i = 0;
        for ( Command lang : langOptions ) {
        	langMenuItems[i] = new JRadioButtonMenuItem( actionMgr.getAction( lang) );
            langSubMenu.add( langMenuItems[i] );
            langBtnGrp.add( langMenuItems[i] );
            i++;
        }
        menu.add( langSubMenu );

        // Option Chart Theme Sub Menu
        JMenu themeSubMenu = new JMenu( "Chart Theme " );
        ButtonGroup themeBtnGrp = new ButtonGroup(  );
        EnumSet<Command> themeOptions = Command.themeOptions();
        themeMenuItems = new JRadioButtonMenuItem[themeOptions.size()];
        i = 0;
        for ( Command theme : themeOptions ) {
        	themeMenuItems[i] = new JRadioButtonMenuItem( actionMgr.getAction( theme ) );
            themeSubMenu.add( themeMenuItems[i] );
            themeBtnGrp.add( themeMenuItems[i] );
            i++;
        }
        menu.add( themeSubMenu );

        // Option Chart Style Sub Menu
        JMenu styleSubMenu = new JMenu( "Chart Style " );
        ButtonGroup styleBtnGrp = new ButtonGroup(  );
        EnumSet<Command> styleOptions = Command.styleOptions();
        styleMenuItems = new JRadioButtonMenuItem[styleOptions.size()];
        i = 0;
        for ( Command style : styleOptions ) {
            styleMenuItems[i] = new JRadioButtonMenuItem( actionMgr.getAction( style ) );
            styleSubMenu.add( styleMenuItems[i] );
            styleBtnGrp.add( styleMenuItems[i] );
            i++;
        }
        menu.add( styleSubMenu );

        // Option UI Scale Sub Menu
        JMenu uiScaleSubMenu = new JMenu( "UI Scale " );
        ButtonGroup uiScaleBtnGrp = new ButtonGroup();
        final int[] uiScalePresets = { 100, 115, 125, 140, 150, 175, 200 };
        final String[] uiScaleLabels = {
            "100% (Default)", "115%", "125% (Large Monitor)", "140%", "150%", "175%", "200%"
        };
        int savedUiScale = AstroSoft.getPreferences().getUIScale();
        for (int idx = 0; idx < uiScalePresets.length; idx++) {
            final int pct = uiScalePresets[idx];
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(uiScaleLabels[idx]);
            item.setSelected(savedUiScale == pct);
            item.addActionListener(e -> {
                int activeScale = app.astrosoft.ui.util.UIUtil.getUiScalePercent();
                AstroSoft.getPreferences().setUIScale(pct);
                if (pct == activeScale) {
                    return;
                }
                int choice = OptionDialog.showConfirmDialog(
                    AstrosoftMenuBar.this,
                    "UI Scale has been set to " + pct + "%.\n"
                    + "Astrosoft needs to restart to apply this change.\n\n"
                    + "Click OK to restart now and restore your session, or Cancel to restart later.",
                    "Restart Required",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE
                );
                if (choice == JOptionPane.OK_OPTION && AstroSoft.getInstance() != null) {
                    AstroSoft.getInstance().restartApplication();
                }
            });
            uiScaleSubMenu.add(item);
            uiScaleBtnGrp.add(item);
        }
        menu.add( uiScaleSubMenu );

        menu.addSeparator();
        
        //Rest of option menuitems
        EnumSet<Command> optionItems = Command.optionMenuItems();
        JMenuItem []optionMenuItems = new JMenuItem[optionItems.size()];
        i = 0;
        for(Command optionItem : optionItems){
        	optionMenuItems[i++] = new JMenuItem( actionMgr.getAction( optionItem ));
        }
        
        addMenuItems(menu, optionMenuItems);

        menus.add(menu);

        // Help Menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem diagnosticsMenuItem = new JMenuItem(actionMgr.getAction(Command.DIAGNOSTICS));
        diagnosticsMenuItem.setIcon(null);
        helpMenu.add(diagnosticsMenuItem);

        JMenuItem aboutMenuItem = new JMenuItem(actionMgr.getAction(Command.ABOUT));
        aboutMenuItem.setIcon(null);
        helpMenu.add(aboutMenuItem);
        menus.add(helpMenu);

        AstrosoftPref preferences = AstroSoft.getPreferences();
        ayaMenuItems[preferences.getAyanamsa().ordinal()].setSelected( true );
        if (preferences.getRahuNode() != null && preferences.getRahuNode().ordinal() < nodeMenuItems.length) {
            nodeMenuItems[preferences.getRahuNode().ordinal()].setSelected( true );
        }
        langMenuItems[preferences.getLanguage().ordinal()].setSelected( true );
        app.astrosoft.ui.util.UIConsts.ChartTheme currentTheme = preferences.getChartTheme();
        if (currentTheme != null && currentTheme.ordinal() < themeMenuItems.length) {
            themeMenuItems[currentTheme.ordinal()].setSelected( true );
        }
        app.astrosoft.ui.util.UIConsts.ChartStyle currentStyle = preferences.getChartStyle();
        if (currentStyle != null && currentStyle.ordinal() < styleMenuItems.length) {
            styleMenuItems[currentStyle.ordinal()].setSelected( true );
        }
        
        addAllMenus();
        
    }
    
	private void addMenuItems(JMenu menu, JMenuItem[] items){
    	for(JMenuItem item:items){
    		menu.add(item);
    		item.setIcon(null);
    	}
    }
    
    private void addMenuItems(JMenu menu, JMenuItem[] items, int startIndex, int endIndex){
    	for(int i = startIndex; i <= endIndex; i++){
    		menu.add(items[i]);
    		items[i].setIcon(null);
    	}
    }
    
    private void addSubMenus(JMenu menu, JMenu[] subMenus){
    	for(JMenuItem subMenu:subMenus){
    		menu.add(subMenu);
    	}
    }
    
    private void addAllMenus(){
    	for(JMenu menu:menus){
    		add(menu);
    	}
    }
    
    private void constructNumerologyMenu(){
    	
    	JMenu menu = new JMenu(" Numerology ");
    	
    	EnumSet<Command> numeroItems = Command.numeroMenuItems();
    	JMenuItem[] numeroMenuItems = new JMenuItem[numeroItems.size()];

    	int i = 0;
    	for(Command numeroItem : numeroItems){
    		numeroMenuItems[i++] = new JMenuItem( actionMgr.getAction( numeroItem ));
    	}
    	
    	addMenuItems(menu, numeroMenuItems);
    	
    	menus.add(menu);
    }
    
    private void constructExportMenu() {
    	
    	JMenu menu = new JMenu(" Export ");
    	
    	EnumSet<Command> exporItems = Command.exportMenuItems();
    	JMenuItem[] exportMenuItems = new JMenuItem[exporItems.size()];

    	int i = 0;
    	for(Command exporMenuItem : exporItems){
    		exportMenuItems[i++] = new JMenuItem( actionMgr.getAction( exporMenuItem ));
    	}
    	
    	addMenuItems(menu, exportMenuItems);
    	
    	menus.add(menu);
		
	}

    public void setNotesSelected(boolean selected) {
        if (notesMenuItem != null) {
            notesMenuItem.setSelected(selected);
        }
    }

    public boolean isNotesSelected() {
        return notesMenuItem != null && notesMenuItem.isSelected();
    }

}
