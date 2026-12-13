/**
 * AstroSoft.java
 *
 * Created on December 13, 2002, 5:16 PM
 *
 * @author  E. Rajasekar
 */
package app.astrosoft.ui;

import java.io.File;
import java.util.logging.Logger;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumSet;
import java.util.GregorianCalendar;
import java.util.Map;
import java.util.concurrent.FutureTask;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.UIManager;
import app.astrosoft.ui.comp.ChartNotesPanel;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.beans.AshtaVargaChartData;
import app.astrosoft.consts.AshtavargaName;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.consts.Command;
import app.astrosoft.consts.DisplayStrings;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Varga;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Ephemeris;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.Muhurtha;
import app.astrosoft.core.Panchang;
import app.astrosoft.core.Ephemeris.Mode;
import app.astrosoft.export.AstrosoftExporter;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.pref.AstrosoftPref.Preference;
import app.astrosoft.ui.comp.AstrosoftMenuBar;
import app.astrosoft.ui.comp.AstrosoftToolBar;
import app.astrosoft.ui.comp.Chart;
import app.astrosoft.ui.comp.DateListener;
import app.astrosoft.ui.dlg.AboutDialog;
import app.astrosoft.ui.dlg.DiagnosticsDialog;
import app.astrosoft.ui.dlg.BirthInputDialog;
import app.astrosoft.ui.dlg.ModernBirthInputDialog;
import app.astrosoft.util.Version;
import app.astrosoft.ui.dlg.CompatibilityInputDialog;
import app.astrosoft.ui.dlg.ExportDialog;
import app.astrosoft.ui.dlg.MuhurthaInput;
import app.astrosoft.ui.dlg.ComputeNumberDialog;
import app.astrosoft.ui.dlg.OptionDialog;
import app.astrosoft.ui.dlg.PlaceOptionDialog;
import app.astrosoft.ui.dlg.PrintDialog;
import app.astrosoft.ui.dlg.TimeInputDialog;
import app.astrosoft.ui.dlg.TransitChartDialog;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.AshtavargaView;
import app.astrosoft.ui.view.BhavaView;
import app.astrosoft.ui.view.CompatibilityView;
import app.astrosoft.ui.view.EphemerisView;
import app.astrosoft.ui.view.FindNameView;
import app.astrosoft.ui.view.InfoView;
import app.astrosoft.ui.view.MuhurthaPanel;
import app.astrosoft.ui.view.PanchangView;
import app.astrosoft.ui.view.PlanetView;
import app.astrosoft.ui.view.ShadBalaView;
import app.astrosoft.ui.view.VargaChartView;
import app.astrosoft.ui.view.ViewContainer;
import app.astrosoft.ui.view.ViewManager;
import app.astrosoft.ui.view.VimDasaView;
import app.astrosoft.ui.view.YogaCombinationsView;
import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.export.XMLHelper;
import app.astrosoft.ui.view.ViewManager.View;
import app.astrosoft.util.AstroUtil;
import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

public class AstroSoft extends javax.swing.JFrame implements
		AstrosoftActionHandler {

	private static final Logger log = Logger.getLogger(AstroSoft.class.getName());

	private static AstroSoft instance;

	private View currentView = View.CHART_VIEW;

	private app.astrosoft.ui.view.MyMuhurtaView myMuhurtaView;

	private Horoscope h;

	private Ephemeris eph;	

	private Panchang pan;

	private AstrosoftMenuBar mbar;

	private AstrosoftToolBar toolbar;

	private JPanel home;

	private ChartNotesPanel chartNotesPanel;

	private JSplitPane mainSplitPane;

	private JDialog floatingNotesDialog;
	private TransitChartDialog transitChartDialog;

	private boolean isNotesFolded = true;

	private int lastNotesDividerLocation = -1;

	private AstrosoftActionManager actionMgr;

	private ViewManager viewManager;

	private Compatibility compatibility;

	private Muhurtha muhurtha;

	private static AstrosoftPref preferences = new AstrosoftPref();

	//public static Calendar today = new GregorianCalendar(); //AstroSoft.getPreferences().getPlace().astrosoftTimeZone().getTimeZone());

	public static Calendar today = new GregorianCalendar(AstroSoft.getPreferences().getPlace().astrosoftTimeZone().getTimeZone());

	//Until Abslayout is completely removed:

	private static Rectangle bounds;

	private static Rectangle getScreenBounds() {
		if (bounds == null) {
			Dimension d = getScreenSize();
			bounds = new Rectangle(0, 0, d.width, d.height);
		}
		return bounds;
	}

	public static AstroSoft getInstance() {
		return instance;
	}

	public interface SavePromptDelegate {
		int askSave(String title, java.awt.Component parent);
	}

	public interface ExitHandler {
		void exit(int status);
	}

	private static SavePromptDelegate savePromptDelegate = (title, parent) -> {
		Object[] options = new Object[] { "Save", "Don't Save", "Cancel" };
		return OptionDialog.showOptionDialog(
				parent,
				"Do you want to save changes to \"" + title + "\"?",
				"Astrosoft 2.0",
				JOptionPane.YES_NO_CANCEL_OPTION,
				JOptionPane.WARNING_MESSAGE,
				null,
				options,
				options[0]
		);
	};

	public interface RestartLauncher {
		void launch(java.util.List<String> command) throws java.io.IOException;
	}

	private static ExitHandler exitHandler = status -> System.exit(status);
	private static RestartLauncher restartLauncher = cmd -> new ProcessBuilder(cmd).inheritIO().start();

	public static void setSavePromptDelegate(SavePromptDelegate delegate) {
		savePromptDelegate = delegate;
	}

	public static void setExitHandler(ExitHandler handler) {
		exitHandler = handler;
	}

	public static void setRestartLauncher(RestartLauncher launcher) {
		restartLauncher = (launcher != null) ? launcher : cmd -> new ProcessBuilder(cmd).inheritIO().start();
	}

	public AstroSoft() {

		instance = this;
		UIConsts.setChartTheme(preferences.getChartTheme());
		UIConsts.setChartStyle(preferences.getChartStyle());
		Chart.setChartZoomPercent(preferences.getChartZoom());
		initComponents();

        // WindowPlacement controls outer startup bounds, not the display dimensions.
		//this.setPreferredSize(new Dimension(800, 600));

		// show();
		getContentPane().setLayout(new BorderLayout());
		formMenuAndToolBar();
		home = new JPanel();
		home.setLayout(null);
		home.setBorder(javax.swing.BorderFactory.createEmptyBorder());
		home.setBounds(getScreenBounds());

		initNotes();
		getContentPane().add(mainSplitPane, BorderLayout.CENTER);

		this.addComponentListener(new java.awt.event.ComponentAdapter() {
			public void componentResized(java.awt.event.ComponentEvent e) {
				getContentPane().validate();
				layoutHomeChild();
			}
		});

        enableActions(false);
        pack();
        WindowPlacement.install(this);
        setVisible(true);
		viewManager = new ViewManager(new AstrosoftViewContainer());

	}

	private void initNotes() {
		chartNotesPanel = new ChartNotesPanel(new ChartNotesPanel.NotesListener() {
			@Override
			public void onFold() {
				foldNotes();
			}

			@Override
			public void onTogglePopOut(boolean isPopOut) {
				if (isPopOut) {
					undockNotes();
				} else {
					dockNotes();
				}
			}

			@Override
			public void onNotesModified() {
				actionMgr.enableAction(Command.SAVE, true);
				actionMgr.enableAction(Command.SAVE_AS, true);
			}
		});

		mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, home, new JPanel());
		mainSplitPane.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
			@Override
			protected java.awt.Component createDefaultNonContinuousLayoutDivider() {
				JPanel p = new JPanel();
				p.setOpaque(false);
				return p;
			}
			@Override
			public void finishedPaintingChildren(JSplitPane jc, java.awt.Graphics g) {
			}
		});
		mainSplitPane.getRightComponent().setVisible(false);
		mainSplitPane.setResizeWeight(1.0);
		mainSplitPane.setContinuousLayout(true);
		mainSplitPane.setOneTouchExpandable(false);
		mainSplitPane.setBorder(javax.swing.BorderFactory.createEmptyBorder());

		// Start folded
		mainSplitPane.setDividerSize(0);

		home.addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override
			public void componentResized(java.awt.event.ComponentEvent e) {
				layoutHomeChild();
			}
		});
	}

	public void toggleNotes() {
		if (floatingNotesDialog != null && floatingNotesDialog.isVisible()) {
			floatingNotesDialog.toFront();
			floatingNotesDialog.requestFocus();
			return;
		}

		if (isNotesFolded) {
			unfoldNotes();
		} else {
			foldNotes();
		}
	}

	public boolean isNotesFolded() {
		return isNotesFolded;
	}

	public void foldNotes() {
		if (chartNotesPanel.isVisible() && mainSplitPane.getDividerLocation() > 0) {
			lastNotesDividerLocation = mainSplitPane.getDividerLocation();
		}
		isNotesFolded = true;
		if (mbar != null) {
			mbar.setNotesSelected(false);
		}
		mainSplitPane.setDividerSize(0);
		mainSplitPane.setRightComponent(new JPanel());
		mainSplitPane.getRightComponent().setVisible(false);
		mainSplitPane.setDividerLocation(1.0);
		mainSplitPane.revalidate();
		mainSplitPane.repaint();
		layoutHomeChild();
	}

	public void unfoldNotes() {
		isNotesFolded = false;
		if (mbar != null) {
			mbar.setNotesSelected(true);
		}

		java.awt.Dimension screen = AstroSoft.getScreenSize();
		int currentW = getWidth();
		int notesDefaultW = UIUtil.scalePx(340);
		int minExpandedW = UIUtil.scalePx(1360);
		int desiredW = Math.min(screen.width - 40, currentW + notesDefaultW);
		if (currentW < minExpandedW && desiredW > currentW) {
			setSize(desiredW, getHeight());
		}

		mainSplitPane.setRightComponent(chartNotesPanel);
		chartNotesPanel.setVisible(true);
		mainSplitPane.setDividerSize(6);
		javax.swing.SwingUtilities.invokeLater(() -> {
			int w = mainSplitPane.getWidth();
			if (w <= 0) {
				w = getContentPane().getWidth();
			}
			int homeMinW = Math.max(UIUtil.scalePx(200), home.getMinimumSize().width);
			int notesMinW = Math.max(50, chartNotesPanel.getMinimumSize().width);
			int maxDiv = Math.max(homeMinW, w - notesMinW);
			int rawDiv = (lastNotesDividerLocation > 0 && lastNotesDividerLocation < w - 50)
					? lastNotesDividerLocation
					: (w - notesDefaultW);
			int divLoc = Math.max(homeMinW, Math.min(rawDiv, maxDiv));
			mainSplitPane.setDividerLocation(divLoc);
			mainSplitPane.revalidate();
			mainSplitPane.repaint();
			layoutHomeChild();
			chartNotesPanel.getEditor().requestFocusInWindow();
		});
	}

	public void undockNotes() {
		if (chartNotesPanel.isVisible()) {
			lastNotesDividerLocation = mainSplitPane.getDividerLocation();
		}
		isNotesFolded = true;
		if (mbar != null) {
			mbar.setNotesSelected(true);
		}
		chartNotesPanel.setVisible(true);
		chartNotesPanel.setDocked(false);
		mainSplitPane.setRightComponent(new JPanel());
		mainSplitPane.getRightComponent().setVisible(false);
		mainSplitPane.setDividerSize(0);
		mainSplitPane.setDividerLocation(1.0);

		if (floatingNotesDialog == null) {
			floatingNotesDialog = new JDialog(this, "Chart Notes", false);
			UIUtil.clampDialogBounds(floatingNotesDialog, UIUtil.scaleDim(380, 520), null);
			floatingNotesDialog.addWindowListener(new java.awt.event.WindowAdapter() {
				@Override
				public void windowClosing(java.awt.event.WindowEvent e) {
					dockNotes();
				}
			});
		} else {
			UIUtil.clampDialogBounds(floatingNotesDialog, floatingNotesDialog.getSize(), floatingNotesDialog.getLocation());
		}
		floatingNotesDialog.getContentPane().removeAll();
		floatingNotesDialog.getContentPane().add(chartNotesPanel);
		floatingNotesDialog.setVisible(true);
		mainSplitPane.revalidate();
	}

	public void dockNotes() {
		if (floatingNotesDialog != null) {
			floatingNotesDialog.setVisible(false);
			floatingNotesDialog.getContentPane().removeAll();
		}
		chartNotesPanel.setDocked(true);
		mainSplitPane.setRightComponent(chartNotesPanel);
		unfoldNotes();
	}

	public JDialog getFloatingNotesDialog() {
		return floatingNotesDialog;
	}

	private AstroSoft(String[] args){
		

		this();
		
		System.out.println("Logging properties: " + System.getProperty("java.util.logging.config.file"));
		
		if(args.length > 0 && args[0] != null && !args[0].trim().isEmpty()){
			openDocument(args[0]);
		}
	}

	public void formMenuAndToolBar() {

		actionMgr = new AstrosoftActionManager(this);

		mbar = new AstrosoftMenuBar(actionMgr);
		setJMenuBar(mbar);

		toolbar = new AstrosoftToolBar(actionMgr);

		this.add(toolbar, BorderLayout.PAGE_START);

	}

	/**
	 * This method is called from within the constructor to initialize the form.
	 * WARNING: Do NOT modify this code. The content of this method is always
	 * regenerated by the Form Editor.
	 */
	private void initComponents() { // GEN-BEGIN:initComponents
		setTitle("Astrosoft 2.0");
		setName("AstroSoft");
		setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
		addWindowListener(new java.awt.event.WindowAdapter() {

			public void windowClosing(java.awt.event.WindowEvent evt) {

				exitForm(evt);

			}

		});

		try {
			if (java.awt.Desktop.isDesktopSupported()) {
				java.awt.Desktop desktop = java.awt.Desktop.getDesktop();
				if (desktop.isSupported(java.awt.Desktop.Action.APP_QUIT_HANDLER)) {
					desktop.setQuitHandler((e, response) -> {
						log.fine("Desktop.setQuitHandler triggered by macOS!");
						if (canExit()) {
							WindowPlacement.saveNow(AstroSoft.this);
							response.performQuit();
						} else {
							response.cancelQuit();
						}
					});
				}
			}
		} catch (Exception ignored) {}

	} // GEN-END:initComponents

	public boolean canExit() {
		log.fine("canExit() invoked!");
		if (compatibility != null && !promptSaveIfModified(compatibility)) {
			return false;
		}
		if (currentView == View.MY_MUHURTA_VIEW) {
			if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
				return false;
			}
			if (h != null && !promptSaveIfModified(h)) {
				return false;
			}
		} else {
			if (h != null && !promptSaveIfModified(h)) {
				return false;
			}
			if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
				return false;
			}
		}
		return true;
	}

	public void exitApplication() {
		log.fine("exitApplication() invoked!");
		exitForm(null);
	}

	/**
	 * Returns the file path of the currently active document (.ash, .asm, or .asc),
	 * or null if the active session is unsaved/in-memory.
	 */
	public String getActiveDocumentFilePath() {
		if (currentView == View.MY_MUHURTA_VIEW && myMuhurtaView != null && myMuhurtaView.getDocument() != null) {
			return myMuhurtaView.getDocument().getFilePath();
		}
		if ((currentView == View.COMPATIBILITY_VIEW || currentView == View.MARRIAGE_MATCH_VIEW) && compatibility != null) {
			return compatibility.getFilePath();
		}
		return (h != null) ? h.getFilePath() : null;
	}

	/**
	 * Builds the command-line arguments to relaunch Astrosoft with the current JVM,
	 * module flags, classpath, and an optional document path to restore.
	 */
	public static java.util.List<String> buildRestartCommand(String activeFilePath) {
		String javaBin = ProcessHandle.current().info().command()
				.orElse(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java");
		java.util.List<String> cmd = new java.util.ArrayList<String>();
		cmd.add(javaBin);
		for (String jvmArg : java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments()) {
			if (!jvmArg.startsWith("-agentlib") && !jvmArg.startsWith("-Xrunjdwp")
					&& !"-Djava.awt.headless=true".equals(jvmArg)) {
				cmd.add(jvmArg);
			}
		}
		String cp = System.getProperty("java.class.path");
		if (cp != null && !cp.trim().isEmpty()) {
			cmd.add("-cp");
			cmd.add(cp);
		}
		cmd.add(AstroSoft.class.getName());
		if (activeFilePath != null && !activeFilePath.trim().isEmpty()) {
			cmd.add(activeFilePath);
		}
		return cmd;
	}

	/**
	 * Prompts to save unsaved changes, saves window placement, spawns a fresh
	 * Astrosoft process restoring the active document if any, and exits.
	 */
	public boolean restartApplication() {
		log.fine("restartApplication() invoked!");
		if (!canExit()) {
			log.fine("restartApplication() cancelled by canExit()");
			return false;
		}
		String activeFile = getActiveDocumentFilePath();
		cleanupChartFloatingDialogs();
		WindowPlacement.saveNow(this);

		java.util.List<String> cmd = buildRestartCommand(activeFile);
		try {
			restartLauncher.launch(cmd);
		} catch (java.io.IOException ex) {
			log.log(java.util.logging.Level.WARNING, "Failed to restart Astrosoft", ex);
			OptionDialog.showMessageDialog(
					this,
					"Unable to restart automatically. Please close and reopen Astrosoft to apply the new UI Scale.",
					"Restart Required",
					JOptionPane.WARNING_MESSAGE);
			return false;
		}

		if (exitHandler != null) {
			exitHandler.exit(0);
		} else {
			System.exit(0);
		}
		return true;
	}

	/** Exit the Application */
	private void exitForm(java.awt.event.WindowEvent evt) { // GEN-FIRST:event_exitForm
		log.fine("exitForm invoked with evt=" + evt);
		if (!canExit()) {
			log.fine("exitForm cancelled by canExit()");
			return;
		}
		log.fine("exitForm proceeding to exit!");
		cleanupChartFloatingDialogs();
        WindowPlacement.saveNow(this);
        if (exitHandler != null) {
            exitHandler.exit(0);
        } else {
            System.exit(0);
        }

	} // GEN-LAST:event_exitForm

	static {
		if (System.getProperty("awt.useSystemAAFontSettings") == null) {
			System.setProperty("awt.useSystemAAFontSettings", "lcd");
		}
		if (System.getProperty("swing.aatext") == null) {
			System.setProperty("swing.aatext", "true");
		}
	}

	/**
	 * @param args
	 *            the command line arguments
	 */
	public static void main(String[] args) {
		if (app.astrosoft.export.BatchHoroscopeCli.isCliInvocation(args)) {
			System.setProperty("java.awt.headless", "true");
			int exitCode = app.astrosoft.export.BatchHoroscopeCli.run(args);
			System.exit(exitCode);
			return;
		}

		try {

			//FIXME:
			 //UIManager.setLookAndFeel(
			 //"com.sun.java.swing.plaf.windows.WindowsLookAndFeel");

			// UIManager.setLookAndFeel(new
			// com.incors.plaf.kunststoff.KunststoffLookAndFeel());
			// UIManager.setLookAndFeel(new
			// net.sourceforge.mlf.metouia.MetouiaLookAndFeel());
			//UIManager
				//.setLookAndFeel("com.digitprop.tonic.TonicLookAndFeel");

			// Skin theSkinToUse = SkinLookAndFeel.loadThemePack(args[0] +
			// "/lib/" + "themepack.zip");
			// SkinLookAndFeel.setSkin(theSkinToUse);

			// finally set the Skin Look And Feel
			// UIManager.setLookAndFeel(new SkinLookAndFeel());

			 //UIManager.setLookAndFeel("com.jgoodies.looks.plastic.PlasticLookAndFeel");
			 //com.jgoodies.looks.plastic.PlasticLookAndFeel.setMyCurrentTheme(new
			 //ExperienceGreen());

			//Plastic3DLookAndFeel.setMyCurrentTheme(new ExperienceGreen());
   		    //UIManager.setLookAndFeel(new Plastic3DLookAndFeel());

			/*
			 * Skin theSkinToUse =
			 * SkinLookAndFeel.loadThemePack("C:\\Data\\AstroSoft\\lib\\toxicthemepack.zip");
			 * SkinLookAndFeel.setSkin(theSkinToUse);
			 *
			 * UIManager.setLookAndFeel(new SkinLookAndFeel());
			 */


		} catch (Exception e) {

			e.printStackTrace();
		}

		setUIDefaults();
		AstroSoft as = new AstroSoft(args);
		//as.setVisible(true);
	}

	private static void setUIDefaults() {

		UIUtil.registerCustomFonts();

		try {
			UIManager.setLookAndFeel(UIConsts.getLookAndFeel());
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		if (System.getProperty("os.name").toLowerCase().startsWith("mac")) {
			String[] components = {"TextField", "TextArea", "TextPane", "EditorPane", "PasswordField", "ComboBox", "FormattedTextField"};
			for (String comp : components) {
				javax.swing.InputMap im = (javax.swing.InputMap) UIManager.get(comp + ".focusInputMap");
				if (im != null) {
					im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_C, java.awt.event.InputEvent.META_DOWN_MASK), javax.swing.text.DefaultEditorKit.copyAction);
					im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, java.awt.event.InputEvent.META_DOWN_MASK), javax.swing.text.DefaultEditorKit.pasteAction);
					im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_X, java.awt.event.InputEvent.META_DOWN_MASK), javax.swing.text.DefaultEditorKit.cutAction);
					im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_A, java.awt.event.InputEvent.META_DOWN_MASK), javax.swing.text.DefaultEditorKit.selectAllAction);
				}
			}
		}
		
		//JFrame.setDefaultLookAndFeelDecorated(true);
		Map defaults = UIConsts.getUIDefaults();

		for(Object key : defaults.keySet()){
			UIManager.put(key, defaults.get(key));
		}
		UIUtil.syncHtmlDefaultStyleSheet();
	}

	private app.astrosoft.ui.view.HoroscopeDashboard currentDashboard;

	public app.astrosoft.ui.view.HoroscopeDashboard getCurrentDashboard() {
		return currentDashboard;
	}

	public static boolean isHoroscopeView(View view) {
		if (view == null) return false;
		switch (view) {
			case CHART_VIEW:
			case DASAS_VIEW:
			case PLANET_POS_VIEW:
			case BHAVA_POS_VIEW:
			case DIV_CHART_VIEW:
			case ASHTAVARGA_VIEW:
			case SHADBALA_VIEW:
			case YOGA_COMBINATIONS_VIEW:
				return true;
			default:
				return false;
		}
	}

	public void hideChartFloatingDialogs() {
		app.astrosoft.ui.dlg.PlanetDetailsDialog pd = app.astrosoft.ui.dlg.PlanetDetailsDialog.getActiveDialog();
		if (pd != null && pd.isDisplayable()) {
			pd.setVisible(false);
		}
		app.astrosoft.ui.dlg.HouseDetailsDialog hd = app.astrosoft.ui.dlg.HouseDetailsDialog.getActiveDialog();
		if (hd != null && hd.isDisplayable()) {
			hd.setVisible(false);
		}
		app.astrosoft.ui.dlg.AshtavargaDialog ad = app.astrosoft.ui.dlg.AshtavargaDialog.getActiveDialog();
		if (ad != null && ad.isDisplayable()) {
			ad.setVisible(false);
		}
		app.astrosoft.ui.dlg.DasaTimelineDialog dd = app.astrosoft.ui.dlg.DasaTimelineDialog.getActiveDialog();
		if (dd != null && dd.isDisplayable()) {
			dd.setVisible(false);
		}
	}

	public void restoreChartFloatingDialogs(View targetHoroscopeView) {
		app.astrosoft.ui.dlg.PlanetDetailsDialog pd = app.astrosoft.ui.dlg.PlanetDetailsDialog.getActiveDialog();
		if (pd != null && pd.isDisplayable()) {
			pd.setVisible(true);
		}
		app.astrosoft.ui.dlg.HouseDetailsDialog hd = app.astrosoft.ui.dlg.HouseDetailsDialog.getActiveDialog();
		if (hd != null && hd.isDisplayable()) {
			hd.setVisible(true);
		}
		app.astrosoft.ui.dlg.AshtavargaDialog ad = app.astrosoft.ui.dlg.AshtavargaDialog.getActiveDialog();
		if (ad != null && ad.isDisplayable()) {
			// Smart duplicate suppression on ASHTAVARGA_VIEW
			ad.setVisible(targetHoroscopeView != View.ASHTAVARGA_VIEW);
		}
		app.astrosoft.ui.dlg.DasaTimelineDialog dd = app.astrosoft.ui.dlg.DasaTimelineDialog.getActiveDialog();
		if (dd != null && dd.isDisplayable()) {
			dd.setVisible(true);
		}
		if (currentDashboard != null) {
			if (pd != null && pd.isDisplayable()) {
				currentDashboard.getPositionsCheck().setSelected(pd.isVisible());
			}
			if (hd != null && hd.isDisplayable()) {
				currentDashboard.getHouseDetailsCheck().setSelected(hd.isVisible());
			}
			if (ad != null && ad.isDisplayable()) {
				currentDashboard.getAshtavargaCheck().setSelected(ad.isVisible());
			}
			if (dd != null && dd.isDisplayable()) {
				currentDashboard.getDasaCheck().setSelected(dd.isVisible());
			}
		}
	}

	public void cleanupChartFloatingDialogs() {
		if (currentDashboard != null) {
			currentDashboard.disposeFloatingDialogs();
			currentDashboard = null;
		}
		app.astrosoft.ui.dlg.PlanetDetailsDialog.closeActiveDialog();
		app.astrosoft.ui.dlg.HouseDetailsDialog.closeActiveDialog();
		app.astrosoft.ui.dlg.AshtavargaDialog.closeActiveDialog();
		app.astrosoft.ui.dlg.DasaTimelineDialog.closeActiveDialog();
	}

	public void computeHoroscope(BirthData birthData){
		computeHoroscope(birthData, false);
	}

	public void computeHoroscope(BirthData birthData, boolean isEdit){
		cleanupChartFloatingDialogs();
		String prevFilePath = (isEdit && h != null) ? h.getFilePath() : null;
		if (isEdit && birthData.getNotes() == null && h != null && h.getNotes() != null) {
			birthData.setNotes(h.getNotes());
		}
		h = new Horoscope(birthData);
		if (prevFilePath != null) {
			h.setFilePath(prevFilePath);
			setTitle("Astrosoft 2.0 - " + new File(prevFilePath).getName());
		} else {
			setTitle("Astrosoft 2.0 - " + birthData.name() + " (Unsaved)");
		}
		if (chartNotesPanel != null) {
			chartNotesPanel.setHoroscope(h);
		}
		h.setModified(true);
		enableActions(true);
		currentView = View.CHART_VIEW;
		viewManager.showView(View.CHART_VIEW);
	}

	private Chart currentRasiChart;
	private Chart currentNavamsaChart;

	private void refreshActiveModernScreenCharts() {
		int totalRebuilt = 0;
		if (home.getComponentCount() > 0) {
			java.awt.Component view = home.getComponent(0);
			int count = rebuildChartsInComponent(view);
			refreshViewsInComponent(view);
			totalRebuilt += count;
			log.fine("refreshActiveModernScreenCharts: rebuilt " + count + " Chart instances in active view " + (view != null ? view.getClass().getSimpleName() : "null") + " (fontOffset=" + Chart.getFontOffset() + ")");
			home.repaint();
		} else {
			log.fine("refreshActiveModernScreenCharts: home has no components");
		}
		for (java.awt.Window win : java.awt.Window.getWindows()) {
			if (win != this && win.isDisplayable()) {
				int winCount = rebuildChartsInComponent(win);
				if (winCount > 0) {
					refreshViewsInComponent(win);
					win.revalidate();
					win.repaint();
					totalRebuilt += winCount;
				}
			}
		}
		log.fine("refreshActiveModernScreenCharts: total rebuilt=" + totalRebuilt);
	}

	private void refreshViewsInComponent(java.awt.Component comp) {
		if (comp instanceof InfoView) {
			((InfoView) comp).updateTheme();
		} else if (comp instanceof javax.swing.JCheckBox) {
			((javax.swing.JCheckBox) comp).setForeground(UIConsts.getChartPlanetForeground());
		} else if (comp instanceof java.awt.Container) {
			for (java.awt.Component child : ((java.awt.Container) comp).getComponents()) {
				refreshViewsInComponent(child);
			}
		}
	}

	private int rebuildChartsInComponent(java.awt.Component comp) {
		int count = 0;
		if (comp instanceof Chart) {
			((Chart) comp).rebuild();
			count++;
		} else if (comp instanceof java.awt.Container) {
			for (java.awt.Component child : ((java.awt.Container) comp).getComponents()) {
				count += rebuildChartsInComponent(child);
			}
		}
		return count;
	}

	public JPanel createChartView() {
		JPanel infoView = new InfoView(h.getHoroscopeInfo(), new Point(20,20));
		
		Dimension chartDim = UIUtil.scaleDim(418, 365);
		Dimension effectiveChartDim = chartDim;
		if (UIUtil.getUiScalePercent() > 100) {
			int maxW = Math.min(UIUtil.scalePx(chartDim.width), 520);
			int maxH = Math.min(UIUtil.scalePx(chartDim.height), 520);
			int side = Math.min(maxW, maxH);
			int unscaledSide = Math.max(260, (int) Math.round(side * 100.0 / UIUtil.getUiScalePercent()));
			effectiveChartDim = new Dimension(unscaledSide, unscaledSide);
		}
		final Chart rasi = new Chart(new PlanetChartData(Varga.Rasi, h.getPlanetaryInfo()), effectiveChartDim);
		final Chart navamsa = new Chart(new PlanetChartData(Varga.Navamsa, h.getPlanetaryInfo()), effectiveChartDim);
		if (UIUtil.getUiScalePercent() > 100) {
			rasi.setClampFontToChartBounds(true);
			navamsa.setClampFontToChartBounds(true);
		}
		this.currentRasiChart = rasi;
		this.currentNavamsaChart = navamsa;
		rasi.setTitleBadge(UIConsts.NAVY_BADGE_BG, UIConsts.NAVY_BADGE_BG, Color.WHITE);
		navamsa.setTitleBadge(UIConsts.NAVY_BADGE_BG, UIConsts.NAVY_BADGE_BG, Color.WHITE);

		final JPanel rasiNavamsaPanel = Chart.createDualChartsCard(rasi, navamsa);

		final javax.swing.JComponent ashtavargaPane = app.astrosoft.ui.view.AshtavargaView.createAshtavargaGridPanel(h.getAshtaVarga(), h.getAscendant(), h.getRasi(), h.getPlanetRasis());

		int ashtavargaGap = UIUtil.scalePx(18);
		final JPanel ashtavargaWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		ashtavargaWrapper.setOpaque(false);
		ashtavargaWrapper.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
		ashtavargaWrapper.setBorder(javax.swing.BorderFactory.createEmptyBorder(ashtavargaGap, 0, 0, 0));
		ashtavargaWrapper.setPreferredSize(new Dimension(ashtavargaPane.getPreferredSize().width, ashtavargaPane.getPreferredSize().height + ashtavargaGap));
		ashtavargaWrapper.setMaximumSize(new Dimension(ashtavargaPane.getPreferredSize().width, ashtavargaPane.getPreferredSize().height + ashtavargaGap));
		ashtavargaWrapper.add(ashtavargaPane);

		final JPanel planetOffsetsView = new app.astrosoft.ui.view.RelativePlanetView(h.getPlanetaryInfo(), h.getAscendant(), h.getShadBala());
		final JPanel shadbalaBarView = new app.astrosoft.ui.view.ShadBalaBarView(h.getShadBala());

		final app.astrosoft.ui.view.HoroscopeDashboard contentPanel = new app.astrosoft.ui.view.HoroscopeDashboard(
				infoView, planetOffsetsView, shadbalaBarView, rasiNavamsaPanel, ashtavargaWrapper,
				getPreferences().isLeftColumnCollapsed(),
				collapsed -> getPreferences().setLeftColumnCollapsed(collapsed),
				h.getPlanetaryInfo(), h.getAscendant(), h.getShadBala(),
				h.getAshtaVarga(), h.getRasi(), h.getPlanetRasis(), h);
		this.currentDashboard = contentPanel;

		final JPanel contentWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, UIUtil.scalePx(20), UIUtil.scalePx(15)));
		contentWrapper.setOpaque(true);
		contentWrapper.setBackground(UIConsts.CANVAS_BACKGROUND);
		contentWrapper.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, UIUtil.scalePx(25)));
		contentWrapper.add(contentPanel);

		final javax.swing.JScrollPane mainScrollPane = new javax.swing.JScrollPane(contentWrapper,
				javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		mainScrollPane.setBorder(javax.swing.BorderFactory.createEmptyBorder());
		mainScrollPane.getViewport().setOpaque(true);
		mainScrollPane.getViewport().setBackground(UIConsts.CANVAS_BACKGROUND);
		mainScrollPane.setOpaque(true);
		mainScrollPane.setBackground(UIConsts.CANVAS_BACKGROUND);
		mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
		mainScrollPane.getHorizontalScrollBar().setUnitIncrement(16);

		JPanel view = new JPanel(new BorderLayout());
		view.setName("ChartView");
		view.setOpaque(true);
		view.setBackground(UIConsts.CANVAS_BACKGROUND);
		view.add(mainScrollPane, BorderLayout.CENTER);
		view.setBounds(getScreenBounds());

		return view;

	}

	public void printHoroscope() {
		new PrintDialog(this);
	}

	public JPanel createShadbalaView(){
		if(h.getShadBala() != null){
			return new ShadBalaView(h.getTitle(), h.getShadBala(), new Point(30,20));
		}else{
			OptionDialog.showDialog("ShadBala calculation is not available for this horoscope", JOptionPane.ERROR_MESSAGE);
			return createChartView();
		}
	}

	public void showPanchang(Calendar date) {
		onSwitchToUtilityView();
		setTitle("Astrosoft 2.0 - Panchang");
		currentView = View.PANCHANG_VIEW;
		pan = new Panchang(date);
		viewManager.showView(View.PANCHANG_VIEW);
	}

	public void onSwitchToMarriageMatchView() {
		currentView = View.MARRIAGE_MATCH_VIEW;
		hideChartFloatingDialogs();
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
			chartNotesPanel.bindNotesOwner(compatibility);
		}
		actionMgr.enableAction(Command.NOTES, true);
		actionMgr.enableAction(Command.SAVE, true);
		actionMgr.enableAction(Command.SAVE_AS, true);
		actionMgr.enableAction(Command.PRINT, true);
		updateMarriageMatchTitle();
	}

	public void onSwitchToCompatibilityView() {
		currentView = View.COMPATIBILITY_VIEW;
		hideChartFloatingDialogs();
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
			chartNotesPanel.bindNotesOwner(compatibility);
		}
		actionMgr.enableAction(Command.NOTES, true);
		actionMgr.enableAction(Command.SAVE, true);
		actionMgr.enableAction(Command.SAVE_AS, true);
		actionMgr.enableAction(Command.PRINT, true);
		updateCompatibilityTitle();
	}

	public void updateMarriageMatchTitle() {
		if (compatibility != null) {
			String bName = (compatibility.getBoyName() != null && !compatibility.getBoyName().trim().isEmpty()) ? compatibility.getBoyName() : "Boy";
			String gName = (compatibility.getGirlName() != null && !compatibility.getGirlName().trim().isEmpty()) ? compatibility.getGirlName() : "Girl";
			if (compatibility.getFilePath() != null) {
				setTitle("Astrosoft 2.0 - " + new File(compatibility.getFilePath()).getName() + " [Marriage Match]");
			} else {
				setTitle("Astrosoft 2.0 - Marriage Match (" + bName + " & " + gName + ")");
			}
		}
	}

	public void updateCompatibilityTitle() {
		if (compatibility != null) {
			String bName = (compatibility.getBoyName() != null && !compatibility.getBoyName().trim().isEmpty()) ? compatibility.getBoyName() : "Boy";
			String gName = (compatibility.getGirlName() != null && !compatibility.getGirlName().trim().isEmpty()) ? compatibility.getGirlName() : "Girl";
			if (compatibility.getFilePath() != null) {
				setTitle("Astrosoft 2.0 - " + new File(compatibility.getFilePath()).getName() + " [Compatibility]");
			} else {
				setTitle("Astrosoft 2.0 - Marriage Compatibility (" + bName + " & " + gName + ")");
			}
		}
	}

	public void displayCompatibility(Horoscope boy, Horoscope girl) {
		if (h != null && !promptSaveIfModified(h)) return;
		if (compatibility != null && !promptSaveIfModified(compatibility)) return;
		if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) return;

		compatibility = new Compatibility(boy, girl);
		compatibility.setModified(false);
		onSwitchToCompatibilityView();
		viewManager.showView(View.COMPATIBILITY_VIEW);
	}

	public void displayCompatibility(String bName, String gName, Rasi bRasi,
			Rasi gRasi, Nakshathra bNak, Nakshathra gNak) {
		if (h != null && !promptSaveIfModified(h)) return;
		if (compatibility != null && !promptSaveIfModified(compatibility)) return;
		if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) return;

		compatibility = new Compatibility(bName, gName, bNak, gNak, bRasi, gRasi);
		compatibility.setModified(false);
		onSwitchToCompatibilityView();
		viewManager.showView(View.COMPATIBILITY_VIEW);
	}

	public void displayMarriageMatch(Horoscope boy, Horoscope girl) {
		if (h != null && !promptSaveIfModified(h)) return;
		if (compatibility != null && !promptSaveIfModified(compatibility)) return;
		if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) return;

		compatibility = new Compatibility(boy, girl);
		compatibility.setModified(false);
		onSwitchToMarriageMatchView();
		viewManager.showView(View.MARRIAGE_MATCH_VIEW);
	}

	public void displayMarriageMatch(String bName, String gName, Rasi bRasi,
			Rasi gRasi, Nakshathra bNak, Nakshathra gNak) {
		if (h != null && !promptSaveIfModified(h)) return;
		if (compatibility != null && !promptSaveIfModified(compatibility)) return;
		if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) return;

		compatibility = new Compatibility(bName, gName, bNak, gNak, bRasi, gRasi);
		compatibility.setModified(false);
		onSwitchToMarriageMatchView();
		viewManager.showView(View.MARRIAGE_MATCH_VIEW);
	}

	public void displayCompactibility(Horoscope boy, Horoscope girl) {
		displayCompatibility(boy, girl);
	}

	public void displayCompactibility(String bName, String gName, Rasi bRasi,
			Rasi gRasi, Nakshathra bNak, Nakshathra gNak) {
		displayCompatibility(bName, gName, bRasi, gRasi, bNak, gNak);
	}

	public void displayMuhurtha(Muhurtha m) {
		currentView = View.MUHURTHA_VIEW;
		onSwitchToUtilityView();
		muhurtha = m;
		setTitle("Astrosoft 2.0 - Muhurtha");
		viewManager.showView(View.MUHURTHA_VIEW);
		// Muhurtha m = new Muhurtha(today, Rasi.Mesha, Nakshathra.Mrigasira,
		// false, false, 1);
	}


	public void newHoroscope() {
		if (currentView == View.MY_MUHURTA_VIEW && myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
			return;
		}
		if (compatibility != null && !promptSaveIfModified(compatibility)) {
			return;
		}
		if (!promptSaveIfModified(h)) {
			return;
		}
		cleanupChartFloatingDialogs();
		new ModernBirthInputDialog(this);
	}

	public void openHoroscope() {
		log.fine("openHoroscope() invoked - launching open file dialog");
		String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.OPEN,
				AstrosoftFileFilter.ALL_ASTROSOFT,
				AstrosoftFileFilter.HOROSCOPE_EXTN,
				AstrosoftFileFilter.MUHURTA_EXTN,
				AstrosoftFileFilter.COMPACTIBILITY_EXTN);
		
		log.fine("File selected from open dialog: " + selectedFile);
		if (selectedFile != null) {
			openDocument(selectedFile);
		}
	}

	public void openDocument(String file) {
		log.fine("openDocument() invoked for: " + file);
		if (file == null) return;
		String lower = file.toLowerCase();
		if (lower.endsWith(".asm")) {
			openMuhurta(file);
		} else if (lower.endsWith(".asc")) {
			openCompatibility(file);
		} else {
			// Inspect root XML tag for .ash or any file format
			try {
				org.w3c.dom.Document doc = XMLHelper.parseXML(file);
				if (doc != null && doc.getDocumentElement() != null) {
					String rootName = doc.getDocumentElement().getNodeName();
					if ("Muhurta".equalsIgnoreCase(rootName)) {
						openMuhurta(file);
						return;
					} else if ("Compatibility".equalsIgnoreCase(rootName) || "Compactibility".equalsIgnoreCase(rootName)) {
						openCompatibility(file);
						return;
					}
				}
			} catch (Exception ignored) {}
			openHoroscope(file);
		}
	}

	public void openMuhurta(String file) {
		log.fine("openMuhurta() invoked for: " + file);
		if (currentView != View.MY_MUHURTA_VIEW && h != null && !promptSaveIfModified(h)) {
			log.fine("openMuhurta() cancelled by promptSaveIfModified on Horoscope document");
			return;
		}
		if (myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
			log.fine("openMuhurta() cancelled by promptSaveIfModified on Muhurta document");
			return;
		}
		cleanupChartFloatingDialogs();
		MuhurtaDocument doc = MuhurtaDocument.createFromFile(file);
		if (doc != null) {
			doc.setFilePath(file);
			try {
				getPreferences().setAstrosoftFilesDir(new File(file).getParent() + File.separator);
			} catch (Exception e) {}
			getMyMuhurtaView().loadDocument(doc);
			onSwitchToMuhurtaView();
			viewManager.showView(View.MY_MUHURTA_VIEW);
			if (chartNotesPanel != null) {
				chartNotesPanel.bindNotesOwner(doc);
			}
		} else {
			OptionDialog.showDialog(" Invalid Muhurta File ", JOptionPane.ERROR_MESSAGE);
			this.repaint();
			this.setVisible(true);
		}
	}

	public void openHoroscope(String horoscopeFile) {
		log.fine("openHoroscope(file) invoked for: " + horoscopeFile);
		if (currentView == View.MY_MUHURTA_VIEW && myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
			log.fine("openHoroscope(file) cancelled by promptSaveIfModified on Muhurta document");
			return;
		}
		if (compatibility != null && !promptSaveIfModified(compatibility)) {
			log.fine("openHoroscope(file) cancelled by promptSaveIfModified on Compatibility");
			return;
		}
		if (!promptSaveIfModified(h)) {
			log.fine("openHoroscope(file) cancelled by promptSaveIfModified on Horoscope");
			return;
		}

		cleanupChartFloatingDialogs();

		h = Horoscope.createFromFile(horoscopeFile);

		if (h != null) {
			h.setFilePath(horoscopeFile);
			h.setModified(false);
			setTitle("Astrosoft 2.0 - " + new File(horoscopeFile).getName());
			try {
				getPreferences().setAstrosoftFilesDir(new File(horoscopeFile).getParent() + File.separator);
			} catch (Exception e) {}
			if (chartNotesPanel != null) {
				chartNotesPanel.bindNotesOwner(h);
			}
			enableActions(true);

		} else {
			OptionDialog.showDialog(" Invalid File ", JOptionPane.ERROR_MESSAGE);
			this.repaint();
			this.setVisible(true);
			return;
		}
		currentView = View.CHART_VIEW;
		viewManager.showView(View.CHART_VIEW);
	}

	public boolean promptSaveIfModified(app.astrosoft.beans.NotesOwner owner) {
		if (owner == null) {
			return true;
		}

		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
		}

		log.fine("promptSaveIfModified for " + owner.getNotesOwnerTitle() + ", isModified=" + owner.isModified());

		if (!owner.isModified()) {
			return true;
		}

		String title = owner.getNotesOwnerTitle();
		if (title == null || title.trim().isEmpty()) {
			title = (owner instanceof Horoscope) ? "Horoscope" : "Muhurta";
		}

		int choice = (savePromptDelegate != null) ?
				savePromptDelegate.askSave(title, this) :
				OptionDialog.showOptionDialog(
						this,
						"Do you want to save changes to \"" + title + "\"?",
						"Astrosoft 2.0",
						JOptionPane.YES_NO_CANCEL_OPTION,
						JOptionPane.WARNING_MESSAGE,
						null,
						new Object[] { "Save", "Don't Save", "Cancel" },
						"Save"
				);

		if (choice == 0) { // Save
			if (owner instanceof Horoscope) {
				return saveHoroscopeDirect();
			} else if (owner instanceof MuhurtaDocument) {
				return saveMuhurtaDirect();
			} else if (owner instanceof Compatibility) {
				saveCompatibility();
				return !owner.isModified();
			}
			return true;
		} else if (choice == 1) { // Don't Save
			owner.setModified(false);
			return true;
		} else { // Cancel or Closed (-1)
			return false;
		}
	}

	public void saveHoroscope() {
		if (currentView == View.MY_MUHURTA_VIEW) {
			saveMuhurtaDirect();
		} else if (currentView == View.MARRIAGE_MATCH_VIEW || currentView == View.COMPATIBILITY_VIEW) {
			saveCompatibility();
		} else if (h != null){
			saveHoroscopeDirect();
		}
	}

	public void saveAsHoroscope() {
		if (currentView == View.MY_MUHURTA_VIEW) {
			saveAsMuhurtaDirect();
		} else if (currentView == View.MARRIAGE_MATCH_VIEW || currentView == View.COMPATIBILITY_VIEW) {
			saveAsCompatibility();
		} else if (h != null){
			saveAsHoroscopeDirect();
		}
	}

	public void saveMuhurta() {
		saveMuhurtaDirect();
	}

	public void saveAsMuhurta() {
		saveAsMuhurtaDirect();
	}

	public boolean saveHoroscopeDirect() {
		if (h == null) return true;
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
		}

		String currentFile = h.getFilePath();
		if (currentFile != null && !currentFile.trim().isEmpty()) {
			h.saveToFile(currentFile);
			setTitle("Astrosoft 2.0 - " + new File(currentFile).getName());
			log.fine("Saved horoscope directly to: " + currentFile);
			return true;
		} else {
			return saveAsHoroscopeDirect();
		}
	}

	public boolean saveAsHoroscopeDirect() {
		if (h == null) return true;
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
		}

		String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.SAVE, AstrosoftFileFilter.HOROSCOPE_EXTN);
		if (selectedFile != null) {
			h.saveToFile(selectedFile);
			setTitle("Astrosoft 2.0 - " + new File(selectedFile).getName());
			return true;
		}
		return false;
	}

	public boolean saveMuhurtaDirect() {
		if (myMuhurtaView == null) return true;
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
		}
		myMuhurtaView.commitPendingPreview();
		MuhurtaDocument doc = myMuhurtaView.getDocument();
		if (doc == null) return true;

		String currentFile = doc.getFilePath();
		if (currentFile != null && !currentFile.trim().isEmpty()) {
			doc.saveToFile(currentFile);
			updateMuhurtaTitle();
			log.fine("Saved Muhurta directly to: " + currentFile);
			return true;
		} else {
			return saveAsMuhurtaDirect();
		}
	}

	public boolean saveAsMuhurtaDirect() {
		if (myMuhurtaView == null) return true;
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
		}
		myMuhurtaView.commitPendingPreview();
		MuhurtaDocument doc = myMuhurtaView.getDocument();
		if (doc == null) return true;

		String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.SAVE, AstrosoftFileFilter.MUHURTA_EXTN);
		if (selectedFile != null) {
			doc.saveToFile(selectedFile);
			updateMuhurtaTitle();
			return true;
		}
		return false;
	}

	public void openCompatibility(){
		String fileName = FileOps.openFileDialog(this, FileOps.FileDialogMode.OPEN, AstrosoftFileFilter.COMPATIBILITY_EXTN);
		if (fileName != null) {
			openCompatibility(fileName);
		}
	}

	public void openCompactibility(){
		openCompatibility();
	}

	public void openCompatibility(String fileName){
		if (fileName != null) {
			if (currentView == View.MY_MUHURTA_VIEW && myMuhurtaView != null && !promptSaveIfModified(myMuhurtaView.getDocument())) {
				return;
			}
			if (h != null && !promptSaveIfModified(h)) {
				return;
			}
			if (compatibility != null && !promptSaveIfModified(compatibility)) {
				return;
			}
			cleanupChartFloatingDialogs();
			compatibility = Compatibility.createFromXML(fileName);
		
			if (compatibility != null){
				compatibility.setFilePath(fileName);
				try {
					getPreferences().setAstrosoftFilesDir(new File(fileName).getParent() + File.separator);
				} catch (Exception e) {}
				if (compatibility.hasHoroscope()) {
					onSwitchToMarriageMatchView();
					viewManager.showView(View.MARRIAGE_MATCH_VIEW);
				} else {
					onSwitchToCompatibilityView();
					viewManager.showView(View.COMPATIBILITY_VIEW);
				}
			}
		}
	}

	public void openCompactibility(String fileName){
		openCompatibility(fileName);
	}

	public void editCompatibility(){
		if (compatibility != null){
			if (compatibility.hasHoroscope()){
				new CompatibilityInputDialog(this, compatibility.getBoyBirthData(), compatibility.getGirlBirthData());
			}else{
				new CompatibilityInputDialog(this,
						compatibility.getBoyName(),
						compatibility.getGirlName(),
						compatibility.getBoyRasi(),
						compatibility.getGirlRasi(),
						compatibility.getBoyNak(),
						compatibility.getGirlNak());
			}
		}
	}

	public void editCompactibility(){
		editCompatibility();
	}

	public void saveCompatibility(){
		if (compatibility != null){
			if (chartNotesPanel != null) {
				chartNotesPanel.flushToOwner();
			}
			String currentFile = compatibility.getFilePath();
			if (currentFile != null && !currentFile.trim().isEmpty()) {
				compatibility.saveToXML(currentFile);
				log.fine("Saved compatibility directly to: " + currentFile);
				if (currentView == View.MARRIAGE_MATCH_VIEW) {
					updateMarriageMatchTitle();
				} else {
					updateCompatibilityTitle();
				}
			} else {
				saveAsCompatibility();
			}
		}
	}

	public void saveCompactibility(){
		saveCompatibility();
	}

	public app.astrosoft.ui.comp.ChartNotesPanel getChartNotesPanel() {
		return chartNotesPanel;
	}

	public void saveAsCompatibility(){
		if (compatibility != null){
			if (chartNotesPanel != null) {
				chartNotesPanel.flushToOwner();
			}
			String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.SAVE, AstrosoftFileFilter.COMPATIBILITY_EXTN);
			
			if (selectedFile != null) {
				compatibility.saveToXML(selectedFile);
				if (currentView == View.MARRIAGE_MATCH_VIEW) {
					updateMarriageMatchTitle();
				} else {
					updateCompatibilityTitle();
				}
			}
		}
	}

	public void saveAsCompactibility(){
		saveAsCompatibility();
	}

	public void editHoroscope() {

		new ModernBirthInputDialog(this, h.getBirthData());

	}

	public void exportHoroscope2Pdf(){

		if (h != null){

			String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.SAVE, AstrosoftFileFilter.PDF_EXTN);
			FutureTask<Object> task = AstrosoftExporter.export2Pdf(AstrosoftExporter.Type.Horosocope, h, selectedFile);
			
			ExportDialog exportDlg = new ExportDialog(this,"Export Horosocope ", task,selectedFile);
		}
	}

	public void exportCompatibility2Pdf(){

		if (compatibility != null){

			String selectedFile = FileOps.openFileDialog(this, FileOps.FileDialogMode.SAVE, AstrosoftFileFilter.PDF_EXTN);
			AstrosoftExporter.export2Pdf(AstrosoftExporter.Type.Compatibility, compatibility, selectedFile);
		}
	}

	public void exportCompactibility2Pdf(){
		exportCompatibility2Pdf();
	}

	public void setWaitCursor(){
		setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
	}
	
	public void setDefaultCursor(){
		setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
	}
	
	public void computeNumeroNumber(){
		new ComputeNumberDialog(this);
	}
	
	public void showAbout(){
		new AboutDialog(this).setVisible(true);
	}

	@Override
	public void showDiagnostics(){
		DiagnosticsDialog dlg = new DiagnosticsDialog(this);
		if (!GraphicsEnvironment.isHeadless() && !Boolean.getBoolean("astrosoft.test.unattended")) {
			dlg.setVisible(true);
		}
	}

	@Override
	public void showTransitChart() {
		if (transitChartDialog == null || !transitChartDialog.isDisplayable()) {
			transitChartDialog = new TransitChartDialog(this, new Date(), getPreferences().getPlace());
			transitChartDialog.addWindowListener(new java.awt.event.WindowAdapter() {
				@Override
				public void windowClosed(java.awt.event.WindowEvent e) {
					transitChartDialog = null;
				}
			});
		}
		transitChartDialog.setVisible(true);
		transitChartDialog.toFront();
		transitChartDialog.requestFocus();
	}

	public TransitChartDialog getTransitChartDialog() {
		return transitChartDialog;
	}
	
	private void refreshActiveView() {
		if (currentView != null) {
			if (isHoroscopeView(currentView)) {
				if (h != null) {
					viewManager.showView(currentView);
				}
			} else if (currentView == View.EPHEMERIS_VIEW) {
				if (eph != null) {
					EphemerisView.UiMode savedUiMode = null;
					Calendar savedDateTime = null;
					Place savedPlace = null;
					Mode savedEphMode = null;
					int savedMonthRow = 0;
					java.awt.Component currentHomeView = unwrapHomeView();
					if (currentHomeView instanceof EphemerisView) {
						EphemerisView ev = (EphemerisView) currentHomeView;
						savedUiMode = ev.getUiMode();
						savedDateTime = ev.getActiveDateTime();
						savedPlace = ev.getSessionPlace();
						savedEphMode = ev.getEphMode();
						savedMonthRow = ev.getSelectedMonthRow();
					}
					viewManager.showView(currentView);
					currentHomeView = unwrapHomeView();
					if (savedUiMode != null && currentHomeView instanceof EphemerisView) {
						((EphemerisView) currentHomeView).restoreSessionState(
								savedUiMode, savedDateTime, savedPlace, savedEphMode, savedMonthRow);
					}
				}
			} else if (currentView == View.PANCHANG_VIEW) {
				if (pan != null) {
					Panchang activePan = pan;
					Date activeInstant = null;
					Place activePlace = null;
					boolean activeLive = true;
					boolean activeLocalPlaceOverride = false;
					boolean hasSnapshot = false;
					java.awt.Component currentHomeView = unwrapHomeView();
					if (currentHomeView instanceof PanchangView) {
						PanchangView pv = (PanchangView) currentHomeView;
						activePan = pv.getPanchang();
						activeInstant = activePan.getDate().getTime();
						activePlace = pv.getActivePlace();
						activeLive = pv.isLive();
						activeLocalPlaceOverride = pv.hasLocalPlaceOverride();
						hasSnapshot = true;
					}
					pan = activePan;
					viewManager.showView(currentView);
					currentHomeView = unwrapHomeView();
					if (hasSnapshot && currentHomeView instanceof PanchangView) {
						PanchangView rebuilt = (PanchangView) currentHomeView;
						rebuilt.restoreSessionState(activeInstant, activePlace, activeLive, activeLocalPlaceOverride);
						pan = rebuilt.getPanchang();
					}
				}
			} else if (currentView == View.FIND_NAME_VIEW) {
				viewManager.showView(currentView);
			} else if (currentView == View.MY_MUHURTA_VIEW) {
				if (myMuhurtaView != null) {
					viewManager.showView(currentView);
				}
			} else if (currentView == View.MARRIAGE_MATCH_VIEW || currentView == View.COMPATIBILITY_VIEW) {
				if (compatibility != null) {
					if (currentView == View.MARRIAGE_MATCH_VIEW) {
						updateMarriageMatchTitle();
					} else {
						updateCompatibilityTitle();
					}
					viewManager.showView(currentView);
				}
			} else if (currentView == View.MUHURTHA_VIEW) {
				if (muhurtha != null) {
					viewManager.showView(currentView);
				}
			}
		}
	}

	private void recalculateActivePanchang() {
		java.awt.Component currentHomeView = unwrapHomeView();
		if (currentHomeView instanceof PanchangView) {
			pan = ((PanchangView) currentHomeView).getPanchang();
		}
		if (pan != null) {
			pan.recalculate();
		}
	}

	public void onDefaultPlaceOrPanTimeChanged() {
		java.awt.Component currentHomeView = unwrapHomeView();
		if (currentView == View.PANCHANG_VIEW && currentHomeView instanceof PanchangView) {
			PanchangView pv = (PanchangView) currentHomeView;
			pv.reloadDefaultPlace();
			pan = pv.getPanchang();
		}
	}

	private void optionAyanamsaChanged(Ayanamsa ayanamsa) {

		if (eph != null) {
			eph.setAyanamsa(ayanamsa);
		}

		recalculateActivePanchang();

		if (h != null) {
			h.setAyanamsa(ayanamsa);
		}

		if (compatibility != null) {
			compatibility.setAyanamsa(ayanamsa);
		}

		refreshActiveView();
		refreshAllChartsAndCachedViews();
		refreshChartFloatingDialogs();
	}

	private void optionRahuNodeChanged(RahuNode rahuNode) {

		if (eph != null) {
			eph.setRahuNode(rahuNode);
		}

		recalculateActivePanchang();

		if (h != null) {
			h.setRahuNode(rahuNode);
		}

		if (compatibility != null) {
			compatibility.setRahuNode(rahuNode);
		}

		refreshActiveView();
		refreshAllChartsAndCachedViews();
		refreshChartFloatingDialogs();
	}

	/**
	 * Rebuilds any currently open floating chart inspection dialogs with the
	 * recalculated Horoscope or updated settings while preserving their screen bounds.
	 */
	private void refreshChartFloatingDialogs() {
		if (h != null && isHoroscopeView(currentView)) {
			app.astrosoft.ui.dlg.PlanetDetailsDialog pd = app.astrosoft.ui.dlg.PlanetDetailsDialog.getActiveDialog();
			java.awt.Rectangle pdBounds = (pd != null && pd.isDisplayable() && pd.isVisible()) ? pd.getBounds() : null;
			int pdTab = (pd != null && pd.isDisplayable()) ? pd.getSelectedTab() : 0;

			app.astrosoft.ui.dlg.HouseDetailsDialog hd = app.astrosoft.ui.dlg.HouseDetailsDialog.getActiveDialog();
			java.awt.Rectangle hdBounds = (hd != null && hd.isDisplayable() && hd.isVisible()) ? hd.getBounds() : null;
			int hdHouse = (hd != null && hd.isDisplayable()) ? hd.getSelectedHouse() : 1;

			app.astrosoft.ui.dlg.AshtavargaDialog ad = app.astrosoft.ui.dlg.AshtavargaDialog.getActiveDialog();
			java.awt.Rectangle adBounds = (ad != null && ad.isDisplayable() && ad.isVisible()) ? ad.getBounds() : null;
			int adTab = (ad != null && ad.isDisplayable()) ? ad.getSelectedTab() : 0;
			AshtavargaName adTarget = (ad != null && ad.isDisplayable()) ? ad.getSelectedTarget() : null;

			app.astrosoft.ui.dlg.DasaTimelineDialog dd = app.astrosoft.ui.dlg.DasaTimelineDialog.getActiveDialog();
			java.awt.Rectangle ddBounds = (dd != null && dd.isDisplayable() && dd.isVisible()) ? dd.getBounds() : null;
			app.astrosoft.core.DasaTimelineEngine.WindowFilter ddWindow = (dd != null && dd.isDisplayable()) ? dd.getWindowFilter() : null;

			if (pdBounds != null) {
				app.astrosoft.ui.dlg.PlanetDetailsDialog.closeActiveDialog();
				Runnable onClose = () -> {
					if (currentDashboard != null) {
						currentDashboard.getPositionsCheck().setSelected(false);
					}
				};
				app.astrosoft.ui.dlg.PlanetDetailsDialog reopened = app.astrosoft.ui.dlg.PlanetDetailsDialog.showDialog(this, h, onClose);
				UIUtil.clampDialogBounds(reopened, pdBounds.getSize(), pdBounds.getLocation());
				reopened.setSelectedTab(pdTab);
				if (currentDashboard != null) {
					currentDashboard.getPositionsCheck().setSelected(true);
				}
			}
			if (hdBounds != null) {
				app.astrosoft.ui.dlg.HouseDetailsDialog.closeActiveDialog();
				Runnable onClose = () -> {
					if (currentDashboard != null) {
						currentDashboard.getHouseDetailsCheck().setSelected(false);
					}
				};
				app.astrosoft.ui.dlg.HouseDetailsDialog reopened = app.astrosoft.ui.dlg.HouseDetailsDialog.showDialog(this, h, onClose);
				UIUtil.clampDialogBounds(reopened, hdBounds.getSize(), hdBounds.getLocation());
				reopened.setSelectedHouse(hdHouse);
				if (currentDashboard != null) {
					currentDashboard.getHouseDetailsCheck().setSelected(true);
				}
			}
			if (adBounds != null) {
				app.astrosoft.ui.dlg.AshtavargaDialog.closeActiveDialog();
				Runnable onClose = () -> {
					if (currentDashboard != null) {
						currentDashboard.getAshtavargaCheck().setSelected(false);
					}
				};
				app.astrosoft.ui.dlg.AshtavargaDialog reopened = app.astrosoft.ui.dlg.AshtavargaDialog.showDialog(this, h, onClose);
				UIUtil.clampDialogBounds(reopened, adBounds.getSize(), adBounds.getLocation());
				reopened.setSelectedTab(adTab);
				if (adTarget != null) {
					reopened.setSelectedTarget(adTarget);
				}
				if (currentDashboard != null) {
					currentDashboard.getAshtavargaCheck().setSelected(true);
				}
			}
			if (ddBounds != null) {
				app.astrosoft.ui.dlg.DasaTimelineDialog.closeActiveDialog();
				Runnable onClose = () -> {
					if (currentDashboard != null) {
						currentDashboard.getDasaCheck().setSelected(false);
					}
				};
				app.astrosoft.ui.dlg.DasaTimelineDialog reopened = app.astrosoft.ui.dlg.DasaTimelineDialog.showDialog(this, h, onClose);
				if (ddWindow != null) {
					reopened.setWindowFilter(ddWindow);
				}
				UIUtil.clampDialogBounds(reopened, ddBounds.getSize(), ddBounds.getLocation());
				if (currentDashboard != null) {
					currentDashboard.getDasaCheck().setSelected(true);
				}
			}
			if (currentView != null) {
				restoreChartFloatingDialogs(currentView);
			}
		} else if (!isHoroscopeView(currentView)) {
			hideChartFloatingDialogs();
		}

		if (transitChartDialog != null && transitChartDialog.isDisplayable() && transitChartDialog.isVisible()) {
			java.awt.Rectangle tdBounds = transitChartDialog.getBounds();
			Date instant = transitChartDialog.getSelectedInstant();
			Place place = transitChartDialog.getCurrentPlace();
			boolean expanded = transitChartDialog.isExpanded();

			transitChartDialog.dispose();
			TransitChartDialog newTransitDlg = new TransitChartDialog(this, instant, place);
			newTransitDlg.addWindowListener(new java.awt.event.WindowAdapter() {
				@Override
				public void windowClosed(java.awt.event.WindowEvent e) {
					transitChartDialog = null;
				}
			});
			if (expanded) {
				newTransitDlg.setExpanded(true);
			}
			UIUtil.clampDialogBounds(newTransitDlg, tdBounds.getSize(), tdBounds.getLocation());
			newTransitDlg.setVisible(true);
			this.transitChartDialog = newTransitDlg;
		}
	}

	private void optionLangChanged(String lang) {
		UIUtil.syncHtmlDefaultStyleSheet();

		recalculateActivePanchang();

		if (h != null) {
			h.languageChanged();
		}

		if (compatibility != null) {
			compatibility.languageChanged();
		}

		refreshActiveView();
		refreshAllChartsAndCachedViews();
		refreshChartFloatingDialogs();

	}

	public void optionChanged(final Preference preference){

		DateListener listener = new DateListener(){
			public void dateChanged(Date date) {
				preferences.preferenceChanged(preference, date);
				if (preference == Preference.PanCalcTime) {
					onDefaultPlaceOrPanTimeChanged();
				}
			}
		};

		switch(preference){
			case Place: new PlaceOptionDialog(this);
						break;
			case EphCalcTime:
							  new TimeInputDialog(DisplayStrings.EPH_TIME_STR, this, AstroUtil.doubleTimeToDate(preferences.getEphCalcTime()), listener);
							  break;
			case PanCalcTime: new TimeInputDialog(DisplayStrings.PAN_TIME_STR, this, AstroUtil.doubleTimeToDate(preferences.getPanCalcTime()), listener);
							  break;

		}
	}
	public void enableActions(boolean enable) {

		EnumSet<Command> actions = EnumSet.of(Command.SAVE, Command.SAVE_AS, Command.SAVE_COMPATIBILITY,
				Command.EDIT_COMPATIBILITY,
				Command.EDIT_CHART,
				Command.CHART_VIEW, Command.PLANET_POS_VIEW,
				Command.BHAVA_POS_VIEW, Command.DIV_CHART_VIEW,
				Command.ASHTAVARGA_VIEW, Command.SHADBALA_VIEW,
				Command.YOGA_COMBINATIONS_VIEW, Command.DASAS_VIEW,
				Command.NOTES);

		actionMgr.enableActions(actions, enable);
		if (!enable && mbar != null) {
			mbar.setNotesSelected(false);
		}
	}


	public boolean hasMyMuhurtaView() {
		return myMuhurtaView != null;
	}

	public app.astrosoft.ui.view.MyMuhurtaView getMyMuhurtaView() {
		if (myMuhurtaView == null) {
			myMuhurtaView = new app.astrosoft.ui.view.MyMuhurtaView(new Point(30, 20), h);
		}
		return myMuhurtaView;
	}

	public void updateMuhurtaTitle() {
		MuhurtaDocument doc = (myMuhurtaView != null) ? myMuhurtaView.getDocument() : null;
		if (doc != null) {
			if (doc.getFilePath() != null) {
				setTitle("Astrosoft 2.0 - " + new File(doc.getFilePath()).getName() + " [My Muhurta]");
			} else {
				String p1Name = (doc.getPerson1() != null && doc.getPerson1().getName() != null && !doc.getPerson1().getName().trim().isEmpty())
						? doc.getPerson1().getName() : null;
				String p2Name = (doc.getPerson2() != null && doc.getPerson2().getName() != null && !doc.getPerson2().getName().trim().isEmpty())
						? doc.getPerson2().getName() : null;
				if (p1Name != null && p2Name != null) {
					setTitle("Astrosoft 2.0 - My Muhurta (" + p1Name + " & " + p2Name + ")");
				} else if (p1Name != null) {
					setTitle("Astrosoft 2.0 - My Muhurta (" + p1Name + ")");
				} else if (doc.getName() != null && !doc.getName().trim().isEmpty() && !doc.getName().equalsIgnoreCase("Muhurta")) {
					setTitle("Astrosoft 2.0 - My Muhurta (" + doc.getName() + ")");
				} else {
					setTitle("Astrosoft 2.0 - My Muhurta");
				}
			}
		} else {
			setTitle("Astrosoft 2.0 - My Muhurta");
		}
	}

	public void onSwitchToMuhurtaView() {
		currentView = View.MY_MUHURTA_VIEW;
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
			chartNotesPanel.bindNotesOwner(getMyMuhurtaView().getDocument());
		}
		actionMgr.enableAction(Command.NOTES, true);
		actionMgr.enableAction(Command.SAVE, true);
		actionMgr.enableAction(Command.SAVE_AS, true);
		actionMgr.enableAction(Command.PRINT, true);
		updateMuhurtaTitle();
	}

	public void onSwitchToHoroscopeView() {
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
			if (h != null) {
				chartNotesPanel.bindNotesOwner(h);
			}
		}
		if (h != null) {
			enableActions(true);
			if (h.getFilePath() != null) {
				setTitle("Astrosoft 2.0 - " + new File(h.getFilePath()).getName());
			} else {
				setTitle("Astrosoft 2.0 - " + (h.getPersonName() != null ? h.getPersonName() : "Horoscope") + " (Unsaved)");
			}
		} else {
			enableActions(false);
			setTitle("Astrosoft 2.0");
		}
	}

	public void onSwitchToUtilityView() {
		if (chartNotesPanel != null) {
			chartNotesPanel.flushToOwner();
			chartNotesPanel.bindNotesOwner(null);
		}
		foldNotes();
		if (floatingNotesDialog != null && floatingNotesDialog.isVisible()) {
			floatingNotesDialog.setVisible(false);
		}
		actionMgr.enableAction(Command.NOTES, false);
	}

	public void onDocumentModified() {
		if (currentView == View.MARRIAGE_MATCH_VIEW || currentView == View.COMPATIBILITY_VIEW) {
			if (compatibility != null) {
				compatibility.setModified(true);
			}
		} else if (currentView == View.MY_MUHURTA_VIEW) {
			updateMuhurtaTitle();
		}
		actionMgr.enableAction(Command.SAVE, true);
		actionMgr.enableAction(Command.SAVE_AS, true);
	}

	public void viewChanged(View view) {
		if (view == View.COMPATIBILITY_VIEW) {
			new CompatibilityInputDialog(this);
			return;
		}
		if (view == View.MARRIAGE_MATCH_VIEW) {
			new CompatibilityInputDialog(this, true);
			return;
		}

		currentView = view;
		if (isHoroscopeView(view)) {
			restoreChartFloatingDialogs(view);
		} else {
			hideChartFloatingDialogs();
		}
		switch(view){

			case EPHEMERIS_VIEW:
				onSwitchToUtilityView();
				setTitle("Astrosoft 2.0 - Ephemeris");
				eph = new Ephemeris(AstroUtil.getCalendar(), Mode.Daily);
				viewManager.showView(view);
				break;

			case PANCHANG_VIEW:
				onSwitchToUtilityView();
				setTitle("Astrosoft 2.0 - Panchang");
				pan = new Panchang(new Date(), preferences.getPlace(), true);
				viewManager.showView(view);
				break;
			case MY_MUHURTA_VIEW:
				onSwitchToMuhurtaView();
				viewManager.showView(view);
				break;

			case MUHURTHA_VIEW:
				onSwitchToUtilityView();
				setTitle("Astrosoft 2.0 - Muhurtha");
				new MuhurthaInput(this);
				break;
			case FIND_NAME_VIEW:
				onSwitchToUtilityView();
				setTitle("Astrosoft 2.0 - Find Name");
				viewManager.showView(view);
				break;

			default:
				onSwitchToHoroscopeView();
				viewManager.showView(view);
		}
	}

	public void refreshUI() {

		getContentPane( ).removeAll( );

		getContentPane().add(toolbar, BorderLayout.PAGE_START);

		if (mainSplitPane != null) {
			getContentPane().add(mainSplitPane, BorderLayout.CENTER);
		} else {
			getContentPane().add(home, BorderLayout.CENTER);
		}
		this.repaint();

		this.setVisible(true);

	}

	public void optionChanged(Preference preference, Object value) {

		preferences.preferenceChanged(preference, value);

		switch (preference) {
		case Ayanamsa:
			optionAyanamsaChanged((Ayanamsa) value);
			break;
		case RahuNode:
			optionRahuNodeChanged((RahuNode) value);
			break;
		case Language:
			optionLangChanged(((Language) value).name());
			break;
		case ChartTheme:
			optionThemeChanged((app.astrosoft.ui.util.UIConsts.ChartTheme) value);
			break;
		case ChartStyle:
			optionStyleChanged((app.astrosoft.ui.util.UIConsts.ChartStyle) value);
			break;
		}
		if (myMuhurtaView != null) {
			boolean recomputeTransitions = preference == Preference.Ayanamsa || preference == Preference.RahuNode;
			myMuhurtaView.onPreferencesChanged(recomputeTransitions);
		}


	}

	private void optionThemeChanged(app.astrosoft.ui.util.UIConsts.ChartTheme theme) {
		log.fine("Chart Theme changed to: " + theme);
		UIConsts.setChartTheme(theme);
		if (currentView == View.PANCHANG_VIEW || currentView == View.EPHEMERIS_VIEW) {
			refreshActiveView();
		}
		refreshAllChartsAndCachedViews();
		refreshChartFloatingDialogs();
	}

	private void optionStyleChanged(app.astrosoft.ui.util.UIConsts.ChartStyle style) {
		log.fine("Chart Style changed to: " + style);
		UIConsts.setChartStyle(style);
		refreshAllChartsAndCachedViews();
		refreshChartFloatingDialogs();
	}

	public void refreshAllChartsAndCachedViews() {
		refreshActiveModernScreenCharts();
		if (myMuhurtaView != null && unwrapHomeView() != myMuhurtaView) {
			rebuildChartsInComponent(myMuhurtaView);
		}
	}

	public static AstrosoftPref getPreferences(){
		return preferences;
	}

	public View getCurrentView() {
		return currentView;
	}

	public JPanel getHome() {
		return home;
	}

   /**
	 * @return Returns the horoscope.
	 */
	public Horoscope getHoroscope() {
		if (currentView == View.MY_MUHURTA_VIEW && myMuhurtaView != null) {
			MuhurtaProfile p1 = myMuhurtaView.getDocument().getPerson1();
			if (p1 != null && p1.hasHoroscope()) {
				return p1.getHoroscope();
			}
			MuhurtaProfile p2 = myMuhurtaView.getDocument().getPerson2();
			if (p2 != null && p2.hasHoroscope()) {
				return p2.getHoroscope();
			}
			if (myMuhurtaView.getOrCreateMuhurta() != null) {
				return myMuhurtaView.getOrCreateMuhurta().getEventHoroscope();
			}
		}
		return h;
	}
	
	public AstrosoftActionManager getActionManager() {
		return actionMgr;
	}

	public Compatibility getCompatibility() {
		return compatibility;
	}

	public Compatibility getCompactibility() {
		return compatibility;
	}

	public static Dimension getScreenSize(){
		if (java.awt.GraphicsEnvironment.isHeadless()) {
			return new Dimension(1280, 800);
		}
		return java.awt.Toolkit.getDefaultToolkit().getScreenSize();
		//return new Dimension(800,600);
	}


	private boolean isChartView(java.awt.Component view) {
		return view != null && "ChartView".equals(view.getName());
	}

	private boolean isModernScreen(java.awt.Component view) {
		if (view == null) return false;
		String name = view.getClass().getName();
		return isChartView(view)
				|| name.contains("MarriageMatchView")
				|| name.contains("MyMuhurtaView")
				|| name.contains("PanchangView")
				|| name.contains("EphemerisView");
	}

	private java.awt.Component unwrapHomeView() {
		if (home == null || home.getComponentCount() == 0) {
			return null;
		}
		java.awt.Component c = home.getComponent(0);
		if (c instanceof javax.swing.JScrollPane) {
			java.awt.Component view = ((javax.swing.JScrollPane) c).getViewport().getView();
			if (view != null) {
				return view;
			}
		}
		return c;
	}

	private int[] resolveHomeViewportSize() {
		int viewW = home.getWidth();
		int viewH = home.getHeight();
		if (viewW <= 0 || viewH <= 0) {
			java.awt.Dimension size = getContentPane().getSize();
			if (size.width == 0) size = getScreenBounds().getSize();
			int tbHeight = (toolbar != null && toolbar.isVisible()) ? toolbar.getHeight() : 0;
			viewW = size.width;
			viewH = Math.max(0, size.height - tbHeight);
		}
		return new int[] { viewW, viewH };
	}

	private void layoutHomeChild() {
		if (home == null || home.getComponentCount() == 0) {
			return;
		}
		java.awt.Component child = home.getComponent(0);
		int[] dims = resolveHomeViewportSize();
		int viewW = dims[0];
		int viewH = dims[1];

		if (child instanceof javax.swing.JScrollPane) {
			child.setBounds(0, 0, viewW, viewH);
			child.revalidate();
			child.validate();
			return;
		}

		if (isModernScreen(child)) {
			child.setBounds(0, 0, viewW, viewH);
			child.revalidate();
			child.validate();
			return;
		}

		if (UIUtil.getUiScalePercent() > 100) {
			java.awt.Dimension pref = child.getPreferredSize();
			if (pref != null && (child.getX() + pref.width > viewW || child.getY() + pref.height > viewH)) {
				child.setLocation(0, 0);
				home.removeAll();
				javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(
						child,
						javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
						javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
				scroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());
				scroll.getVerticalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
				scroll.getHorizontalScrollBar().setUnitIncrement(UIUtil.scalePx(16));
				scroll.setBounds(0, 0, viewW, viewH);
				home.add(scroll);
				scroll.revalidate();
				scroll.validate();
			}
		}
	}

	private class AstrosoftViewContainer implements ViewContainer{
		public void addView(JPanel view){
			home.removeAll();
			home.add(view);
			
			refreshUI();
			getContentPane().validate();
			
			layoutHomeChild();
			home.repaint();
		}

		public JPanel createView(View view) {

			switch(view){
				case CHART_VIEW:
					return createChartView();
				case DASAS_VIEW:
					return new VimDasaView(h.getTitle(), h.getVimshottariDasa());
				case BHAVA_POS_VIEW:
					return new BhavaView(h.getTitle(), h.getHousePosition());
				case PLANET_POS_VIEW:
					return new PlanetView(h.getTitle(), h.getPlanetaryInfo());
				case SHADBALA_VIEW:
					return createShadbalaView();
				case DIV_CHART_VIEW:
					return new VargaChartView(h.getTitle(), h.getPlanetaryInfo());
				case ASHTAVARGA_VIEW:
					return new AshtavargaView(h.getTitle(), h.getAshtaVarga(), h.getAscendant(), h.getRasi(), h.getPlanetRasis(), new Point(30,20));
				case PANCHANG_VIEW:
					return new PanchangView(pan, new Point(30,20));
				case MY_MUHURTA_VIEW:
					return getMyMuhurtaView();
				case EPHEMERIS_VIEW:
					return new EphemerisView(eph, new Point(10,2));

				case COMPATIBILITY_VIEW:
					actionMgr.enableActions(EnumSet.of(Command.SAVE_COMPATIBILITY), true);
					return new CompatibilityView(DisplayStrings.MRAG_COMP_STR.toString(Language.ENGLISH), compatibility, new Point(30,20));

				case MARRIAGE_MATCH_VIEW:
					actionMgr.enableActions(EnumSet.of(Command.SAVE_COMPATIBILITY), true);
					return new app.astrosoft.ui.view.MarriageMatchView(compatibility, new Point(10, 10));

				case MUHURTHA_VIEW:
					return new MuhurthaPanel(muhurtha, AstroSoft.this);

				case FIND_NAME_VIEW:
					return new FindNameView();
					
				case YOGA_COMBINATIONS_VIEW: 
					try {
						return new YogaCombinationsView(h.getTitle(),h.getYogaCombinations(),h.getPlanetaryInfo());
					} catch (Throwable t) {
						log.log(java.util.logging.Level.WARNING, "Unable to compute Yoga combinations", t);
						return new JPanel();
					}
				 
			}
			return null;
		}
	}


}
