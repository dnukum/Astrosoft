package app.astrosoft.test;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.filechooser.FileFilter;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Command;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Sex;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.view.ViewManager.View;
import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

/**
 * Permutation tests for FileOps extension normalization and AstroSoft view/save routing.
 */
public class SaveAndExtensionPermutationTest {

    private AstroSoft app;
    private File fileA;
    private File fileComp;
    private File fileMuhurta;
    private Place place;

    @Before
    public void setUp() throws Exception {
        place = new Place("Chennai", 13.08, 80.27, 5.5);

        BirthData bdA = new BirthData("SampleChartA", Sex.Male, 10, 5, 1985, 10, 0, 0, place);
        bdA.setNotes("Notes A");
        Horoscope hA = new Horoscope(bdA);
        fileA = File.createTempFile("sample_chart_a_", ".ash");
        fileA.deleteOnExit();
        hA.saveToFile(fileA.getAbsolutePath());

        BirthData bdB = new BirthData("SampleChartB", Sex.Female, 20, 8, 1990, 14, 30, 0, place);
        Horoscope hB = new Horoscope(bdB);
        Compatibility comp = new Compatibility(hA, hB);
        fileComp = File.createTempFile("sample_comp_", ".asc");
        fileComp.deleteOnExit();
        comp.saveToXML(fileComp.getAbsolutePath());

        MuhurtaDocument mDoc = new MuhurtaDocument("SampleMuhurta", new java.util.Date(), new java.util.Date(), place, null, null);
        fileMuhurta = File.createTempFile("sample_muhurta_", ".asm");
        fileMuhurta.deleteOnExit();
        mDoc.saveToFile(fileMuhurta.getAbsolutePath());

        app = new AstroSoft();
        AstroSoft.setSavePromptDelegate((title, parent) -> 1);
    }

    @After
    public void tearDown() {
        AstroSoft.setSavePromptDelegate(null);
        AstroSoft.setExitHandler(null);
    }

    @Test
    public void testFileOpsHoroscopeSaveExtensionPermutations() {
        FileFilter[] horoscopeOnly = new FileFilter[] { AstrosoftFileFilter.HOROSCOPE_EXTN };

        Assert.assertEquals("/tmp/chart.ash",
            FileOps.normalizeSelectedFile("/tmp/chart", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
        Assert.assertEquals("/tmp/chart.ash",
            FileOps.normalizeSelectedFile("/tmp/chart.ash", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
        Assert.assertEquals("/tmp/chart.ASH",
            FileOps.normalizeSelectedFile("/tmp/chart.ASH", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
        Assert.assertEquals("/tmp/chart.v2.ash",
            FileOps.normalizeSelectedFile("/tmp/chart.v2", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
        Assert.assertEquals("/tmp/chart.asc.ash",
            FileOps.normalizeSelectedFile("/tmp/chart.asc", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
        Assert.assertEquals("/tmp/chart.xml.ash",
            FileOps.normalizeSelectedFile("/tmp/chart.xml", AstrosoftFileFilter.HOROSCOPE_EXTN, horoscopeOnly));
    }

    @Test
    public void testFileOpsCompatibilityAndMuhurtaAndPrintAndAllFilesPermutations() {
        FileFilter[] compOnly = new FileFilter[] { AstrosoftFileFilter.COMPATIBILITY_EXTN };
        Assert.assertEquals("/tmp/match.asc",
            FileOps.normalizeSelectedFile("/tmp/match", AstrosoftFileFilter.COMPATIBILITY_EXTN, compOnly));
        Assert.assertEquals("/tmp/match.ASC",
            FileOps.normalizeSelectedFile("/tmp/match.ASC", AstrosoftFileFilter.COMPATIBILITY_EXTN, compOnly));

        FileFilter[] muhurtaOnly = new FileFilter[] { AstrosoftFileFilter.MUHURTA_EXTN };
        Assert.assertEquals("/tmp/muh.asm",
            FileOps.normalizeSelectedFile("/tmp/muh", AstrosoftFileFilter.MUHURTA_EXTN, muhurtaOnly));

        FileFilter[] printFilters = new FileFilter[] {
            AstrosoftFileFilter.PDF_EXTN, AstrosoftFileFilter.MD_EXTN, AstrosoftFileFilter.XML_EXTN
        };
        Assert.assertEquals("/tmp/out.pdf",
            FileOps.normalizeSelectedFile("/tmp/out", AstrosoftFileFilter.PDF_EXTN, printFilters));
        Assert.assertEquals("/tmp/out.md",
            FileOps.normalizeSelectedFile("/tmp/out.md", AstrosoftFileFilter.PDF_EXTN, printFilters));
        Assert.assertEquals("/tmp/out.xml",
            FileOps.normalizeSelectedFile("/tmp/out.xml", AstrosoftFileFilter.PDF_EXTN, printFilters));

        FileFilter[] allFiles = new FileFilter[] { AstrosoftFileFilter.ALL_FILES };
        Assert.assertEquals("/tmp/names.csv",
            FileOps.normalizeSelectedFile("/tmp/names.csv", AstrosoftFileFilter.ALL_FILES, allFiles));
        Assert.assertEquals("/tmp/names",
            FileOps.normalizeSelectedFile("/tmp/names", AstrosoftFileFilter.ALL_FILES, allFiles));
    }

    @Test
    public void testFileOpsOpenAllAstrosoftPermutations() {
        FileFilter[] openFilters = new FileFilter[] {
            AstrosoftFileFilter.ALL_ASTROSOFT,
            AstrosoftFileFilter.HOROSCOPE_EXTN,
            AstrosoftFileFilter.MUHURTA_EXTN,
            AstrosoftFileFilter.COMPATIBILITY_EXTN
        };
        Assert.assertEquals("/tmp/a.ash",
            FileOps.normalizeSelectedFile("/tmp/a.ash", AstrosoftFileFilter.ALL_ASTROSOFT, openFilters));
        Assert.assertEquals("/tmp/b.asm",
            FileOps.normalizeSelectedFile("/tmp/b.asm", AstrosoftFileFilter.ALL_ASTROSOFT, openFilters));
        Assert.assertEquals("/tmp/c.asc",
            FileOps.normalizeSelectedFile("/tmp/c.asc", AstrosoftFileFilter.ALL_ASTROSOFT, openFilters));
    }

    @Test
    public void testComputeHoroscopeResetsCurrentViewFromMarriageMatchAndCompatibilityAndMuhurta() throws Exception {
        BirthData newBd = new BirthData("NewPerson", Sex.Male, 15, 3, 1995, 8, 15, 0, place);

        // 1. From MARRIAGE_MATCH_VIEW -> computeHoroscope
        app.openCompatibility(fileComp.getAbsolutePath());
        Assert.assertEquals(View.MARRIAGE_MATCH_VIEW, app.getCurrentView());
        app.computeHoroscope(newBd, false);
        Assert.assertEquals("computeHoroscope must reset currentView to CHART_VIEW from MARRIAGE_MATCH_VIEW",
            View.CHART_VIEW, app.getCurrentView());
        Assert.assertTrue(app.getTitle().contains("NewPerson"));
        Assert.assertTrue(app.getTitle().contains("(Unsaved)"));

        // Verify saveHoroscope saves Horoscope (not Compatibility) when filePath is set on h
        File savedH = File.createTempFile("saved_new_chart_", ".ash");
        savedH.deleteOnExit();
        app.getHoroscope().setFilePath(savedH.getAbsolutePath());
        app.getHoroscope().setModified(true);
        app.getCompatibility().setModified(true);
        app.saveHoroscope();
        Assert.assertFalse("Horoscope should be saved and marked clean", app.getHoroscope().isModified());
        Assert.assertTrue("Compatibility must NOT have been saved by Horoscope Save", app.getCompatibility().isModified());

        // 2. From COMPATIBILITY_VIEW -> computeHoroscope
        app.displayCompatibility("Boy", "Girl",
            Rasi.Mesha, Rasi.Vrishabha,
            Nakshathra.Ashwini, Nakshathra.Rohini);
        Assert.assertEquals(View.COMPATIBILITY_VIEW, app.getCurrentView());
        app.computeHoroscope(newBd, false);
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());

        // 3. From MY_MUHURTA_VIEW -> computeHoroscope
        app.openMuhurta(fileMuhurta.getAbsolutePath());
        Assert.assertEquals(View.MY_MUHURTA_VIEW, app.getCurrentView());
        app.computeHoroscope(newBd, false);
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());

        // 4. Edit Chart from DASAS_VIEW -> computeHoroscope(..., true) preserves filePath and resets currentView
        app.openHoroscope(fileA.getAbsolutePath());
        app.viewChanged(View.DASAS_VIEW);
        Assert.assertEquals(View.DASAS_VIEW, app.getCurrentView());
        app.computeHoroscope(app.getHoroscope().getBirthData(), true);
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());
        Assert.assertEquals(fileA.getAbsolutePath(), app.getHoroscope().getFilePath());
    }

    @Test
    public void testCancelledCompatibilityViewSwitchPreservesChartViewAndNotes() {
        app.openHoroscope(fileA.getAbsolutePath());
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());
        String originalTitle = app.getTitle();

        // In unattended mode, CompatibilityInputDialog does not block and returns without calling displayCompatibility
        app.viewChanged(View.MARRIAGE_MATCH_VIEW);
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());
        Assert.assertEquals(originalTitle, app.getTitle());
        Assert.assertTrue(app.getActionManager().getAction(Command.NOTES).isEnabled());
        Assert.assertTrue(app.getChartNotesPanel().getEditor().getText().contains("Notes A"));

        app.viewChanged(View.COMPATIBILITY_VIEW);
        Assert.assertEquals(View.CHART_VIEW, app.getCurrentView());
        Assert.assertEquals(originalTitle, app.getTitle());
    }

    @Test
    public void testDirtyCompatibilityPromptsOnOpenHoroscopeAndNewHoroscope() {
        app.openCompatibility(fileComp.getAbsolutePath());
        app.getCompatibility().setModified(true);

        final AtomicBoolean prompted = new AtomicBoolean(false);
        AstroSoft.setSavePromptDelegate((title, parent) -> {
            prompted.set(true);
            return 2; // Cancel
        });

        app.openHoroscope(fileA.getAbsolutePath());
        Assert.assertTrue("openHoroscope must prompt when compatibility is dirty", prompted.get());
        Assert.assertEquals(View.MARRIAGE_MATCH_VIEW, app.getCurrentView());

        prompted.set(false);
        app.newHoroscope();
        Assert.assertTrue("newHoroscope must prompt when compatibility is dirty", prompted.get());
    }
}
