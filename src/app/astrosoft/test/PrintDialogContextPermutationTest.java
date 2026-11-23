package app.astrosoft.test;

import java.io.File;
import java.util.Date;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.Sex;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.export.AstrosoftExporter;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.dlg.PrintDialog;
import app.astrosoft.ui.view.ViewManager.View;

/**
 * Permutation tests verifying PrintDialog context-based print type selection
 * and lazy MyMuhurtaView isolation.
 */
public class PrintDialogContextPermutationTest {

    private AstroSoft app;
    private File fileA;
    private File fileCompHoroscope;
    private File fileMuhurta;
    private Place place;

    @Before
    public void setUp() throws Exception {
        place = new Place("Chennai", 13.08, 80.27, 5.5);

        BirthData bdA = new BirthData("SampleChartA", Sex.Male, 10, 5, 1985, 10, 0, 0, place);
        Horoscope hA = new Horoscope(bdA);
        fileA = File.createTempFile("print_ctx_chart_", ".ash");
        fileA.deleteOnExit();
        hA.saveToFile(fileA.getAbsolutePath());

        BirthData bdB = new BirthData("SampleChartB", Sex.Female, 20, 8, 1990, 14, 30, 0, place);
        Horoscope hB = new Horoscope(bdB);
        Compatibility comp = new Compatibility(hA, hB);
        fileCompHoroscope = File.createTempFile("print_ctx_comp_", ".asc");
        fileCompHoroscope.deleteOnExit();
        comp.saveToXML(fileCompHoroscope.getAbsolutePath());

        MuhurtaDocument mDoc = new MuhurtaDocument("SampleMuhurta", new Date(), new Date(), place, null, null);
        fileMuhurta = File.createTempFile("print_ctx_muh_", ".asm");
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
    public void testChartAndSubViewsSelectHoroscopeWithoutCreatingMuhurtaView() {
        app.openHoroscope(fileA.getAbsolutePath());
        Assert.assertFalse(app.hasMyMuhurtaView());

        PrintDialog dlgChart = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Horosocope, dlgChart.getSelectedPrintType());
        Assert.assertFalse(dlgChart.isPanchangOptionsEnabled());
        Assert.assertFalse("Opening PrintDialog from CHART_VIEW must not instantiate MyMuhurtaView",
            app.hasMyMuhurtaView());
        Assert.assertTrue(dlgChart.getOutputFilePath().endsWith(".pdf"));
        dlgChart.dispose();

        app.viewChanged(View.DASAS_VIEW);
        PrintDialog dlgDasas = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Horosocope, dlgDasas.getSelectedPrintType());
        Assert.assertFalse(dlgDasas.isPanchangOptionsEnabled());
        dlgDasas.dispose();
    }

    @Test
    public void testPanchangViewSelectsPanchangWithAndWithoutHoroscope() {
        // Without horoscope loaded
        app.viewChanged(View.PANCHANG_VIEW);
        PrintDialog dlgNoH = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Panchang, dlgNoH.getSelectedPrintType());
        Assert.assertTrue(dlgNoH.isPanchangOptionsEnabled());
        Assert.assertTrue(dlgNoH.getOutputFilePath().contains("Panchang_"));
        Assert.assertFalse(app.hasMyMuhurtaView());
        dlgNoH.dispose();

        // With horoscope loaded
        app.openHoroscope(fileA.getAbsolutePath());
        app.viewChanged(View.PANCHANG_VIEW);
        PrintDialog dlgWithH = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Panchang, dlgWithH.getSelectedPrintType());
        Assert.assertTrue(dlgWithH.isPanchangOptionsEnabled());
        dlgWithH.dispose();
    }

    @Test
    public void testEphemerisAndFindNameViewsFallbackToHoroscopeOrPanchang() {
        // Without horoscope -> Panchang
        app.viewChanged(View.EPHEMERIS_VIEW);
        PrintDialog dlgEphNoH = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Panchang, dlgEphNoH.getSelectedPrintType());
        Assert.assertTrue(dlgEphNoH.isPanchangOptionsEnabled());
        dlgEphNoH.dispose();

        // With horoscope -> Horosocope
        app.openHoroscope(fileA.getAbsolutePath());
        app.viewChanged(View.FIND_NAME_VIEW);
        PrintDialog dlgFindWithH = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Horosocope, dlgFindWithH.getSelectedPrintType());
        Assert.assertFalse(dlgFindWithH.isPanchangOptionsEnabled());
        dlgFindWithH.dispose();
    }

    @Test
    public void testMuhurtaAndCompatibilityAndMarriageMatchViews() {
        app.openMuhurta(fileMuhurta.getAbsolutePath());
        PrintDialog dlgMuh = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Muhurta, dlgMuh.getSelectedPrintType());
        Assert.assertFalse(dlgMuh.isPanchangOptionsEnabled());
        dlgMuh.dispose();

        app.openCompatibility(fileCompHoroscope.getAbsolutePath());
        PrintDialog dlgMm = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.MarriageMatch, dlgMm.getSelectedPrintType());
        Assert.assertFalse(dlgMm.isPanchangOptionsEnabled());
        dlgMm.dispose();

        app.displayCompatibility("Boy", "Girl",
            Rasi.Mesha, Rasi.Vrishabha,
            Nakshathra.Ashwini, Nakshathra.Rohini);
        PrintDialog dlgComp = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Compatibility, dlgComp.getSelectedPrintType());
        Assert.assertFalse(dlgComp.isPanchangOptionsEnabled());
        dlgComp.dispose();

        // Even after MyMuhurtaView was created earlier, switching to Horoscope must still select Horosocope
        app.openHoroscope(fileA.getAbsolutePath());
        Assert.assertTrue(app.hasMyMuhurtaView());
        PrintDialog dlgBackToChart = new PrintDialog(app);
        Assert.assertEquals(AstrosoftExporter.Type.Horosocope, dlgBackToChart.getSelectedPrintType());
        dlgBackToChart.dispose();
    }
}
