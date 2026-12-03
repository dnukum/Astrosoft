package app.astrosoft.ui.test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;

import junit.framework.TestCase;

import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.AstrosoftActionManager;
import app.astrosoft.ui.comp.AstrosoftMenuBar;

public class UiScaleMenuTest extends TestCase {

    private int origUiScale;

    @Override
    protected void setUp() {
        origUiScale = AstroSoft.getPreferences().getUIScale();
    }

    @Override
    protected void tearDown() {
        AstroSoft.getPreferences().setUIScale(origUiScale);
    }

    public void testUiScalePreferenceClampsAndPersists() {
        AstrosoftPref pref = new AstrosoftPref();
        pref.setUIScale(125);
        assertEquals(125, new AstrosoftPref().getUIScale());
        assertEquals(125, AstrosoftPref.readSavedUIScalePercent());

        pref.setUIScale(50);
        assertEquals(100, new AstrosoftPref().getUIScale());

        pref.setUIScale(300);
        assertEquals(200, new AstrosoftPref().getUIScale());
    }

    public void testUiScaleScalesUIUtilFontsAndPixels() {
        AstroSoft.getPreferences().setUIScale(100);
        assertEquals(11, app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.PLAIN, 11).getSize());
        assertEquals(20, app.astrosoft.ui.util.UIUtil.scalePx(20));

        AstroSoft.getPreferences().setUIScale(150);
        assertEquals(17, app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.PLAIN, 11).getSize());
        assertEquals(30, app.astrosoft.ui.util.UIUtil.scalePx(20));
    }

    public void testOptionsMenuContainsUiScalePresetsAndUpdatesPreference() {
        AstroSoft.getPreferences().setUIScale(100);
        AstrosoftMenuBar menuBar = new AstrosoftMenuBar(new AstrosoftActionManager(null));

        JMenu optionsMenu = null;
        for (int i = 0; i < menuBar.getMenuCount(); i++) {
            JMenu m = menuBar.getMenu(i);
            if (m != null && "Options".equals(m.getText())) {
                optionsMenu = m;
                break;
            }
        }
        assertNotNull("Options menu must exist", optionsMenu);

        JMenu uiScaleMenu = null;
        for (int i = 0; i < optionsMenu.getItemCount(); i++) {
            JMenuItem item = optionsMenu.getItem(i);
            if (item instanceof JMenu && "UI Scale ".equals(item.getText())) {
                uiScaleMenu = (JMenu) item;
                break;
            }
        }
        assertNotNull("UI Scale submenu must exist under Options", uiScaleMenu);
        assertEquals("UI Scale submenu must have 7 presets", 7, uiScaleMenu.getItemCount());

        JRadioButtonMenuItem item125 = (JRadioButtonMenuItem) uiScaleMenu.getItem(2);
        assertTrue(item125.getText().startsWith("125%"));
        item125.doClick();
        assertEquals(125, AstroSoft.getPreferences().getUIScale());
    }
}
