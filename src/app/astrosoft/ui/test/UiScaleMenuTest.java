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

    public void testUiScaleScalesUIUtilFontsAndPixels() throws Exception {
        try (AutoCloseable g100 = app.astrosoft.ui.util.UIUtil.withUiScaleOverrideForTest(100)) {
            assertEquals(11, app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.PLAIN, 11).getSize());
            assertEquals(20, app.astrosoft.ui.util.UIUtil.scalePx(20));
        }

        try (AutoCloseable g150 = app.astrosoft.ui.util.UIUtil.withUiScaleOverrideForTest(150)) {
            assertEquals(17, app.astrosoft.ui.util.UIUtil.getFont(java.awt.Font.PLAIN, 11).getSize());
            assertEquals(30, app.astrosoft.ui.util.UIUtil.scalePx(20));
        }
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

    public void testBuildRestartCommandIncludesActiveDocument() {
        java.util.List<String> withoutFile = AstroSoft.buildRestartCommand(null);
        assertTrue("Restart command must include AstroSoft main class",
                withoutFile.contains(AstroSoft.class.getName()));
        assertFalse("Headless flag must not be forwarded to GUI restart",
                withoutFile.contains("-Djava.awt.headless=true"));

        String samplePath = "tests/charts/sample_chart_1.ash";
        java.util.List<String> withFile = AstroSoft.buildRestartCommand(samplePath);
        assertEquals("Active document path must be passed as last arg to restore session",
                samplePath, withFile.get(withFile.size() - 1));
    }

    public void testRestartApplicationRestoresActiveChartAndHonorsCancel() throws Exception {
        AstroSoft app = new AstroSoft();
        final java.util.List<java.util.List<String>> launched = new java.util.ArrayList<java.util.List<String>>();
        final int[] exitCode = { -1 };
        try {
            app.openHoroscope("tests/charts/sample_chart_1.ash");
            AstroSoft.setRestartLauncher(cmd -> launched.add(cmd));
            AstroSoft.setExitHandler(code -> exitCode[0] = code);

            // Clean session restarts and passes active chart path
            assertTrue("restartApplication should succeed on clean chart", app.restartApplication());
            assertEquals("Restart launcher should be invoked once", 1, launched.size());
            assertEquals(0, exitCode[0]);
            String lastArg = launched.get(0).get(launched.get(0).size() - 1);
            assertTrue("Restart command must restore sample_chart_1.ash",
                    lastArg.endsWith("sample_chart_1.ash"));

            // Dirty session cancelled by user aborts restart
            launched.clear();
            exitCode[0] = -1;
            app.getHoroscope().setNotes("<p>Unsaved note</p>");
            app.getHoroscope().setModified(true);
            AstroSoft.setSavePromptDelegate((title, parent) -> javax.swing.JOptionPane.CANCEL_OPTION);
            assertFalse("restartApplication must abort when user cancels save prompt", app.restartApplication());
            assertEquals("Restart launcher must not run when cancelled", 0, launched.size());
            assertEquals(-1, exitCode[0]);
        } finally {
            AstroSoft.setRestartLauncher(null);
            AstroSoft.setExitHandler(status -> System.exit(status));
            AstroSoft.setSavePromptDelegate(null);
            app.dispose();
        }
    }
}
