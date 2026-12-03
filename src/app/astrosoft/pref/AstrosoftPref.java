/**
 * AstrosoftPref.java
 * Created On 2005, Nov 18, 2005 7:06:42 PM
 * @author E. Rajasekar
 */
package app.astrosoft.pref;


import java.io.File;
import java.io.IOException;
import java.util.Calendar;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.PreferenceChangeListener;
import java.util.prefs.Preferences;

import app.astrosoft.beans.Place;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.util.AstroUtil;

public class AstrosoftPref {

	private static final Logger log = Logger.getLogger(AstrosoftPref.class.getName());

	public static enum Preference {

		Language, PanCalcTime, EphCalcTime, Ayanamsa, RahuNode, Place, City, State, Country, Longitude, Latitude, TimeZone, IsInitialized,
		AcrobatExe, AstrosoftFilesDir, ChartTheme, ChartStyle, LeftColumnCollapsed,
		ChartZoom, UIScale;
	}

	private static double defaultEphCalcTime = 0.0; // 12.00 AM

	private static double defaultPanCalcTime = 6.00; // 12.00 AM

	private static boolean defaultIsInitialized = false;
	
	public static String defaultAcrobatExecutable = "";
	
	private static String defaultAstrosoftFilesDir = System.getProperty("user.home") + File.separator;

	Preferences root = resolveRootNode();

	/** Returns a writable Preferences root node (user node on macOS/Linux so flush() never fails). */
	public static Preferences resolveRootNode() {
		String os = System.getProperty("os.name", "").toLowerCase();
		if (os.contains("windows")) {
			return Preferences.systemNodeForPackage(AstrosoftPref.class);
		}
		return Preferences.userNodeForPackage(AstrosoftPref.class);
	}

	/** Reads saved UI scale percent without initializing Swing/AWT or writing defaults. */
	public static int readSavedUIScalePercent() {
		int val = resolveRootNode().getInt(Preference.UIScale.name(), 100);
		return Math.max(100, Math.min(200, val));
	}

	private Language overrideLanguage;
	private Ayanamsa overrideAyanamsa;
	private RahuNode overrideRahuNode;

	public void setTemporaryOverrides(Language language, Ayanamsa ayanamsa, RahuNode rahuNode) {
		this.overrideLanguage = language;
		this.overrideAyanamsa = ayanamsa;
		this.overrideRahuNode = rahuNode;
	}

	public void clearTemporaryOverrides() {
		this.overrideLanguage = null;
		this.overrideAyanamsa = null;
		this.overrideRahuNode = null;
	}

	public Language setTemporaryLanguage(Language language) {
		Language prev = this.overrideLanguage;
		this.overrideLanguage = language;
		return prev;
	}

	public AstrosoftPref() {

		String os = System.getProperty("os.name").toLowerCase();
		File homeDir = new File(System.getProperty("user.home"));
		File docsDir = new File(homeDir, "Documents");

		if (os.contains("windows")) {
			File myDocs = new File(homeDir, "My Documents");
			if (docsDir.exists() && docsDir.isDirectory()) {
				defaultAstrosoftFilesDir = docsDir.getAbsolutePath() + File.separator;
			} else if (myDocs.exists() && myDocs.isDirectory()) {
				defaultAstrosoftFilesDir = myDocs.getAbsolutePath() + File.separator;
			} else {
				defaultAstrosoftFilesDir = homeDir.getAbsolutePath() + File.separator;
			}
		} else if (docsDir.exists() && docsDir.isDirectory()) {
			defaultAstrosoftFilesDir = docsDir.getAbsolutePath() + File.separator;
		}

		if (root.getBoolean(Preference.IsInitialized.name(),
				defaultIsInitialized) == false) {
			log.fine("Initializing Astrosoft Preferences ");
			setDefaults();
		}
	}

	public void setLanguage(Language language) {
		root.put(Preference.Language.name(), language.name());
		flush();
	}

	public void setIsInitialized(boolean initialized) {
		root.putBoolean(Preference.IsInitialized.name(), initialized);
		flush();
	}

	public void setPanCalcTime(double time) {
		root.putDouble(Preference.PanCalcTime.name(), time);
		flush();
	}

	public void setEphCalcTime(double time) {
		root.putDouble(Preference.EphCalcTime.name(), time);
		flush();
	}

	public void setAyanamsa(Ayanamsa ayanamsa) {
		root.put(Preference.Ayanamsa.name(), ayanamsa.name());
		flush();
	}

	public void setRahuNode(RahuNode rahuNode) {
		root.put(Preference.RahuNode.name(), rahuNode.name());
		flush();
	}

	public void setPlace(Place place) {
		root.node(Preference.Place.name()).put(Preference.City.name(),
				place.city());
		root.node(Preference.Place.name()).put(Preference.State.name(),
				place.state());
		root.node(Preference.Place.name()).put(Preference.Country.name(),
				place.country());
		root.node(Preference.Place.name()).putDouble(
				Preference.Longitude.name(), place.longitude());
		root.node(Preference.Place.name()).putDouble(
				Preference.Latitude.name(), place.latitude());
		root.node(Preference.Place.name()).put(
				Preference.TimeZone.name(), place.astrosoftTimeZone().id());
		flush();

	}

	public void setAcrobatExecutable(String acrobatExecutable){
		root.put(Preference.AcrobatExe.name(),acrobatExecutable);
		flush();
	}
	
	public void setAstrosoftFilesDir(String dir){
		root.put(Preference.AstrosoftFilesDir.name(),dir);
		flush();
	}
	
	private void setDefaults() {

		setLanguage(Language.getDefault());
		setIsInitialized(true);
		setPanCalcTime(defaultPanCalcTime);
		setEphCalcTime(defaultEphCalcTime);
		setAyanamsa(Ayanamsa.getDefault());
		setRahuNode(RahuNode.getDefault());
		setPlace(Place.getDefault());
		setAcrobatExecutable(defaultAcrobatExecutable);
		setAstrosoftFilesDir(defaultAstrosoftFilesDir);
		setChartTheme(app.astrosoft.ui.util.UIConsts.ChartTheme.WARM_IVORY);
		setChartStyle(app.astrosoft.ui.util.UIConsts.ChartStyle.SOUTH_INDIAN);
		setChartZoom(100);
		setUIScale(100);
		
	}

	public  void flush(){
		try {
			root.flush();
		} catch (BackingStoreException e) {
			log.log(Level.SEVERE, "Exception in flusing preferences " ,e);
		}
	}

	public app.astrosoft.ui.util.UIConsts.ChartTheme getChartTheme() {
		String themeStr = root.get(Preference.ChartTheme.name(), app.astrosoft.ui.util.UIConsts.ChartTheme.WARM_IVORY.name());
		try {
			return app.astrosoft.ui.util.UIConsts.ChartTheme.valueOf(themeStr);
		} catch (Exception e) {
			return app.astrosoft.ui.util.UIConsts.ChartTheme.WARM_IVORY;
		}
	}

	public void setChartTheme(app.astrosoft.ui.util.UIConsts.ChartTheme theme) {
		if (theme != null) {
			root.put(Preference.ChartTheme.name(), theme.name());
			flush();
		}
	}

	public app.astrosoft.ui.util.UIConsts.ChartStyle getChartStyle() {
		String styleStr = root.get(Preference.ChartStyle.name(), app.astrosoft.ui.util.UIConsts.ChartStyle.SOUTH_INDIAN.name());
		try {
			return app.astrosoft.ui.util.UIConsts.ChartStyle.valueOf(styleStr);
		} catch (Exception e) {
			return app.astrosoft.ui.util.UIConsts.ChartStyle.SOUTH_INDIAN;
		}
	}

	public void setChartStyle(app.astrosoft.ui.util.UIConsts.ChartStyle style) {
		if (style != null) {
			root.put(Preference.ChartStyle.name(), style.name());
			flush();
		}
	}

	public int getChartZoom() {
		return getZoomPref(Preference.ChartZoom, 70, 160);
	}

	public void setChartZoom(int percent) {
		setZoomPref(Preference.ChartZoom, percent, 70, 160);
	}

	public int getUIScale() {
		return getZoomPref(Preference.UIScale, 100, 200);
	}

	public void setUIScale(int percent) {
		setZoomPref(Preference.UIScale, percent, 100, 200);
	}

	private int getZoomPref(Preference pref, int min, int max) {
		int val = root.getInt(pref.name(), 100);
		return Math.max(min, Math.min(max, val));
	}

	private void setZoomPref(Preference pref, int percent, int min, int max) {
		int clamped = Math.max(min, Math.min(max, percent));
		root.putInt(pref.name(), clamped);
		flush();
	}
	
	/** Whether the Horoscope screen's left column (Profile, Planetary Positions) is collapsed. */
	public boolean isLeftColumnCollapsed() {
		return root.getBoolean(Preference.LeftColumnCollapsed.name(), false);
	}

	public void setLeftColumnCollapsed(boolean collapsed) {
		root.putBoolean(Preference.LeftColumnCollapsed.name(), collapsed);
		flush();
	}

	public Ayanamsa getAyanamsa(){
		if (overrideAyanamsa != null) {
			return overrideAyanamsa;
		}
		return Enum.valueOf(Ayanamsa.class,root.get(Preference.Ayanamsa.name(), Ayanamsa.getDefault().name()));
	}

	public RahuNode getRahuNode() {
		if (overrideRahuNode != null) {
			return overrideRahuNode;
		}
		return Enum.valueOf(RahuNode.class, root.get(Preference.RahuNode.name(), RahuNode.getDefault().name()));
	}

	public Language getLanguage() {
		if (overrideLanguage != null) {
			return overrideLanguage;
		}
		return Enum.valueOf(Language.class,root.get(Preference.Language.name(), Language.getDefault().name()));
	}

	public double getEphCalcTime(){
		return root.getDouble(Preference.EphCalcTime.name(), defaultEphCalcTime);
	}

	public double getPanCalcTime(){
		return root.getDouble(Preference.PanCalcTime.name(), defaultPanCalcTime);
	}

	public Place getPlace() {

		Place defaultPlace = Place.getDefault();

		Preferences placeNode = root.node("Place");

		String city = placeNode.get(Preference.City.name(),defaultPlace.city());
		String state = placeNode.get(Preference.State.name(),defaultPlace.state());
		String country = placeNode.get(Preference.Country.name(),defaultPlace.country());
		double latitude = placeNode.getDouble(Preference.Latitude.name(),defaultPlace.latitude());
		double longitude = placeNode.getDouble(Preference.Longitude.name(),defaultPlace.longitude());
		String timeZone = placeNode.get(Preference.TimeZone.name(),defaultPlace.astrosoftTimeZone().id());

		return new Place(city,state,country, latitude, longitude, timeZone);
	}
	
	public String getAcrobatExecutable(){
		return root.get(Preference.AcrobatExe.name(), defaultAcrobatExecutable);
	}
	
	public String getAstrosoftFilesDir(){
		return root.get(Preference.AstrosoftFilesDir.name(), defaultAstrosoftFilesDir);
	}

	private void clearAll() {
		try {
			root.clear();

			for (String child : root.childrenNames()) {
				root.node(child).removeNode();
			}

		} catch (BackingStoreException e) {
			e.printStackTrace();
		}

	}

	public static void main(String[] args) throws Exception {

		AstrosoftPref pref = new AstrosoftPref();
		//pref.clearAll();
		pref.root.exportSubtree(System.out);
	}

	public void preferenceChanged(Preference preference, Object value) {

		//System.out.println(preference + " changed to " + value);

		switch (preference) {

		case Language:
			setLanguage((Language) value);
			break;
		case Ayanamsa:
			setAyanamsa((Ayanamsa) value);
			break;
		case RahuNode:
			setRahuNode((RahuNode) value);
			break;
		case ChartTheme:
			setChartTheme((app.astrosoft.ui.util.UIConsts.ChartTheme) value);
			break;
		case ChartStyle:
			setChartStyle((app.astrosoft.ui.util.UIConsts.ChartStyle) value);
			break;

		case PanCalcTime:

			setPanCalcTime(AstroUtil.dateToTimeDouble((Date)value));
			break;
		case EphCalcTime:

			setEphCalcTime(AstroUtil.dateToTimeDouble((Date)value));
			break;
		case Place:
			setPlace((Place) value);
			break;

		}
		//FIXME Remove
		/*try {
			root.exportSubtree(System.out);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (BackingStoreException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}*/
		
		try {
			root.flush();
		} catch (BackingStoreException e) {
			log.log(Level.SEVERE, "Exception in flusing preferences " ,e);
		}

	}

	public void addPreferenceChangeListener(PreferenceChangeListener prefChangeListener){
		root.addPreferenceChangeListener(prefChangeListener);
	}

	public void removePreferenceChangeListener(PreferenceChangeListener prefChangeListener) {
		if (prefChangeListener != null) {
			root.removePreferenceChangeListener(prefChangeListener);
		}
	}



}
