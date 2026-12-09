package app.astrosoft.export.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.fop.events.Event;
import org.apache.fop.events.EventFormatter;
import org.apache.fop.events.EventListener;
import org.apache.fop.events.model.EventSeverity;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.Language;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.PanchangList;
import app.astrosoft.export.CompatibilityExporter;
import app.astrosoft.export.FOPTransformer;
import app.astrosoft.export.HoroscopeExporter;
import app.astrosoft.export.PanchangExporter;
import app.astrosoft.ui.AstroSoft;

/**
 * Unattended FOP 2.10 PDF + Area Tree regression tests across Horoscope,
 * Muhurta, Panchang, Compatibility, and crowded 10-planet chart houses.
 */
public class PdfExportRegressionTest {

    private static final String[] HOROSCOPE_FIXTURES = {
        "tests/charts/sample_chart_1.ash",
        "tests/charts/sample_chart_2.ash",
        "tests/charts/sample_chart_3.ash",
        "tests/charts/sample_chart_4.ash",
        "tests/options/rahu_cusp_aries_taurus.ash"
    };

    private static class RecordingEventListener implements EventListener {
        final List<String> problems = new ArrayList<>();

        @Override
        public void processEvent(Event event) {
            EventSeverity severity = event.getSeverity();
            if (severity == EventSeverity.WARN
                    || severity == EventSeverity.ERROR
                    || severity == EventSeverity.FATAL) {
                String formatted = EventFormatter.format(event);
                problems.add(severity.getName() + ": " + formatted + " params=" + event.getParams());
            }
        }
    }

    @Test
    public void testHoroscopeAndMuhurtaPdfExportsHaveZeroFopWarnings() throws Exception {
        AstroSoft.getPreferences().setLanguage(Language.ENGLISH);
        File tempDir = Files.createTempDirectory("astrosoft-pdf-test").toFile();
        tempDir.deleteOnExit();

        for (String fixture : HOROSCOPE_FIXTURES) {
            Horoscope horoscope = Horoscope.createFromFile(fixture);
            File xmlFile = new File(tempDir, new File(fixture).getName() + ".xml");
            File pdfFile = new File(tempDir, new File(fixture).getName() + ".pdf");

            HoroscopeExporter exporter = new HoroscopeExporter(xmlFile.getAbsolutePath());
            exporter.export2Xml(horoscope);

            Document areaTree = renderAndAssertZeroWarnings(
                    xmlFile.getAbsolutePath(),
                    "resources/export/horoscope2pdf.xsl",
                    pdfFile.getAbsolutePath(),
                    fixture);

            assertAreaTreePagesAndText(areaTree, fixture,
                    "Horoscope Information", "Planetary Position", "Varga Charts",
                    "Ashtavarga", "SarvaAshtavarga", "Shadbala", "Bhavabala",
                    "Sthanabala", "Kalabala");
            assertTitleNotOrphanedOnPageEnd(areaTree, fixture, "Sthanabala");
            assertTitleNotOrphanedOnPageEnd(areaTree, fixture, "Ashtavarga");
        }
    }

    @Test
    public void testCrowdedTenPlanetHousePdfExport() throws Exception {
        File tempDir = Files.createTempDirectory("astrosoft-crowded-pdf").toFile();
        tempDir.deleteOnExit();

        Horoscope horoscope = Horoscope.createFromFile("tests/charts/sample_chart_1.ash");
        File xmlFile = new File(tempDir, "crowded_hora.xml");
        File pdfFile = new File(tempDir, "crowded_hora.pdf");

        HoroscopeExporter exporter = new HoroscopeExporter(xmlFile.getAbsolutePath());
        exporter.export2Xml(horoscope);

        // Replace Hora chart's first house with 10 planets to exercise compact 3-col grid
        String xml = Files.readString(xmlFile.toPath(), StandardCharsets.UTF_8);
        String tenPlanets = "<House No=\"1\">"
                + "<Planet>Asc</Planet><Planet>Su</Planet><Planet>Mo</Planet>"
                + "<Planet>Ma</Planet><Planet>Me</Planet><Planet>Ju</Planet>"
                + "<Planet>Ve</Planet><Planet>Sa</Planet><Planet>Ra</Planet>"
                + "<Planet>Ke</Planet></House>";
        String updated = xml.replaceFirst(
                "(<Chart Name=\"Hora\">.*?)(<House No=\"1\">.*?</House>)",
                "$1" + tenPlanets);
        assertFalse("Expected Hora House 1 replacement in XML", xml.equals(updated));
        Files.writeString(xmlFile.toPath(), updated, StandardCharsets.UTF_8);

        Document areaTree = renderAndAssertZeroWarnings(
                xmlFile.getAbsolutePath(),
                "resources/export/horoscope2pdf.xsl",
                pdfFile.getAbsolutePath(),
                "crowded_hora");
        assertAreaTreePagesAndText(areaTree, "crowded_hora", "Hora", "Asc", "Ke");
    }

    @Test
    public void testPanchangPdfExportHasZeroFopWarnings() throws Exception {
        AstroSoft.getPreferences().setLanguage(Language.ENGLISH);
        File tempDir = Files.createTempDirectory("astrosoft-panchang-pdf").toFile();
        tempDir.deleteOnExit();

        PanchangList panchangList = new PanchangList(2026, 0);
        File xmlFile = new File(tempDir, "panchang_2026_01.xml");
        File pdfFile = new File(tempDir, "panchang_2026_01.pdf");

        PanchangExporter exporter = new PanchangExporter(xmlFile.getAbsolutePath());
        exporter.export2Xml(panchangList);

        Document areaTree = renderAndAssertZeroWarnings(
                xmlFile.getAbsolutePath(),
                "resources/export/panchang2pdf.xsl",
                pdfFile.getAbsolutePath(),
                "panchang_2026_01");
        assertAreaTreePagesAndText(areaTree, "panchang_2026_01",
                AstrosoftTableColumn.Date.toString(), "Sunrise", "Sunset");
    }

    @Test
    public void testCompatibilityPdfExportHasZeroFopWarnings() throws Exception {
        AstroSoft.getPreferences().setLanguage(Language.ENGLISH);
        File tempDir = Files.createTempDirectory("astrosoft-compat-pdf").toFile();
        tempDir.deleteOnExit();

        Horoscope boy = Horoscope.createFromFile("tests/charts/sample_chart_1.ash");
        Horoscope girl = Horoscope.createFromFile("tests/charts/sample_chart_2.ash");
        Compatibility compatibility = new Compatibility(boy, girl);

        File xmlFile = new File(tempDir, "compatibility.xml");
        File pdfFile = new File(tempDir, "compatibility.pdf");

        CompatibilityExporter exporter = new CompatibilityExporter(xmlFile.getAbsolutePath());
        exporter.export2Xml(compatibility);

        Document areaTree = renderAndAssertZeroWarnings(
                xmlFile.getAbsolutePath(),
                "resources/export/compactibility2pdf.xsl",
                pdfFile.getAbsolutePath(),
                "compatibility");
        assertAreaTreePagesAndText(areaTree, "compatibility",
                "Boy Information", "Girl Information", "Kuta Analysis", "Dosha Analysis");
    }

    private static Document renderAndAssertZeroWarnings(
            String xmlPath, String xslPath, String pdfPath, String label) throws Exception {
        RecordingEventListener pdfListener = new RecordingEventListener();
        FOPTransformer.exportToPDF(xmlPath, xslPath, pdfPath, pdfListener);
        assertEquals("FOP PDF warnings/errors for " + label + ": " + pdfListener.problems,
                0, pdfListener.problems.size());

        File pdfFile = new File(pdfPath);
        assertTrue("PDF file must exist for " + label, pdfFile.exists() && pdfFile.length() > 100);
        byte[] header = new byte[5];
        try (FileInputStream fis = new FileInputStream(pdfFile)) {
            assertEquals(5, fis.read(header));
        }
        assertEquals("%PDF-", new String(header, StandardCharsets.US_ASCII));

        RecordingEventListener atListener = new RecordingEventListener();
        ByteArrayOutputStream atOut = new ByteArrayOutputStream();
        FOPTransformer.exportToAreaTree(xmlPath, xslPath, atOut, atListener);
        assertEquals("FOP AreaTree warnings/errors for " + label + ": " + atListener.problems,
                0, atListener.problems.size());

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(atOut.toByteArray()));
    }

    private static void assertAreaTreePagesAndText(Document areaTree, String label, String... requiredTokens) {
        NodeList pages = areaTree.getElementsByTagName("page");
        assertTrue("Expected at least 1 page for " + label, pages.getLength() > 0);
        String fullText = areaTree.getDocumentElement().getTextContent();
        for (String token : requiredTokens) {
            assertTrue("Missing expected text '" + token + "' in " + label, fullText.contains(token));
        }
    }

    private static void assertTitleNotOrphanedOnPageEnd(Document areaTree, String label, String title) {
        NodeList pages = areaTree.getElementsByTagName("page");
        for (int i = 0; i < pages.getLength(); i++) {
            String pageText = pages.item(i).getTextContent().trim();
            assertFalse("Title '" + title + "' appears orphaned at end of page " + (i + 1) + " in " + label,
                    pageText.endsWith(title));
        }
    }
}
