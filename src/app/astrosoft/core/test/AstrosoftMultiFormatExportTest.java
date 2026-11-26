package app.astrosoft.core.test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.FutureTask;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.stream.StreamSource;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import junit.framework.TestCase;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.PanchangList;
import app.astrosoft.export.AstrosoftExporter;
import app.astrosoft.export.AstrosoftExporter.Type;

public class AstrosoftMultiFormatExportTest extends TestCase {

    private File tempDir;
    private Horoscope horoscope;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        tempDir = new File(System.getProperty("java.io.tmpdir"), "astrosoft_multi_test_" + System.currentTimeMillis());
        tempDir.mkdirs();
        horoscope = Horoscope.createFromFile("tests/charts/sample_chart_2.ash");
        assertNotNull("Horoscope should be loaded from sample", horoscope);
    }

    @Override
    protected void tearDown() throws Exception {
        if (tempDir != null && tempDir.exists()) {
            for (File f : tempDir.listFiles()) {
                f.delete();
            }
            tempDir.delete();
        }
        super.tearDown();
    }

    public void testExportPdfOnly() throws Exception {
        String base = new File(tempDir, "test_pdf_only").getAbsolutePath();
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, horoscope, base, true, false, false);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("PDF file should exist", pdf.exists() && pdf.length() > 0);
        assertFalse("MD file should not exist when not selected", md.exists());
        assertFalse("XML file should not exist when not selected", xml.exists());
    }

    public void testExportMarkdownOnly() throws Exception {
        String base = new File(tempDir, "test_md_only").getAbsolutePath();
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, horoscope, base, false, true, false);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertFalse("PDF file should not exist when not selected", pdf.exists());
        assertFalse("XML file should not exist when not selected", xml.exists());
    }

    public void testExportXmlOnly() throws Exception {
        String base = new File(tempDir, "test_xml_only").getAbsolutePath();
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, horoscope, base, false, false, true);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("XML file should exist", xml.exists() && xml.length() > 0);
        assertFalse("PDF file should not exist when not selected", pdf.exists());
        assertFalse("MD file should not exist when not selected", md.exists());
    }

    public void testExportPdfAndMarkdown() throws Exception {
        String base = new File(tempDir, "test_pdf_md").getAbsolutePath();
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, horoscope, base, true, true, false);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("PDF file should exist", pdf.exists() && pdf.length() > 0);
        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertFalse("XML file should not exist when not selected", xml.exists());
    }

    public void testExportAllThreeFormats() throws Exception {
        String base = new File(tempDir, "test_all_three").getAbsolutePath();
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, horoscope, base, true, true, true);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("PDF file should exist", pdf.exists() && pdf.length() > 0);
        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertTrue("XML file should exist", xml.exists() && xml.length() > 0);
    }

    public void testPanchangMultiFormatExport() throws Exception {
        String base = new File(tempDir, "test_panchang_md_xml").getAbsolutePath();
        PanchangList panchang = new PanchangList(2026, 9);
        FutureTask<Object> task = AstrosoftExporter.export(Type.Panchang, panchang, base, false, true, true);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertFalse("PDF file should not exist when not selected", pdf.exists());
        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertTrue("XML file should exist", xml.exists() && xml.length() > 0);
    }

    public void testCompatibilityMultiFormatExport() throws Exception {
        String base = new File(tempDir, "test_compatibility_export").getAbsolutePath();
        Compatibility comp = new Compatibility(horoscope, horoscope);
        FutureTask<Object> task = AstrosoftExporter.export(Type.Compatibility, comp, base, true, true, true);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");

        assertTrue("XML file should exist", xml.exists() && xml.length() > 0);
        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertTrue("PDF file should exist", pdf.exists());
        // Verify PDF is a full document, not a damaged 15-byte file!
        assertTrue("PDF must be a complete generated document (> 1000 bytes), was " + pdf.length(), pdf.length() > 1000);
    }

    private static final String EXPECTED_SIGN_HEADER =
            "| Sign | 1 (Mesha) | 2 (Vrishabha) | 3 (Mithuna) | 4 (Kataka) | 5 (Simha) | 6 (Kanya) | 7 (Thula) | 8 (Vrichika) | 9 (Dhanus) | 10 (Makara) | 11 (Kumbha) | 12 (Meena) |";

    /**
     * Verifies that ALL data rendered into PDF (via horoscope2pdf.xsl -> XSL-FO)
     * matches the generated Markdown report cell-by-cell and header-by-header across
     * every section and across multiple charts (including non-Mesha Lagna charts),
     * excluding Sripati Bhava ("Bhava Position") which is omitted from Markdown by design.
     */
    public void testPdfContentMatchesMarkdown() throws Exception {
        String[] sampleCharts = {
                "tests/charts/sample_chart_1.ash",
                "tests/charts/sample_chart_2.ash",
                "tests/charts/sample_chart_3.ash",
                "tests/charts/sample_chart_4.ash"
        };
        for (String chartPath : sampleCharts) {
            Horoscope h = Horoscope.createFromFile(chartPath);
            assertNotNull("Horoscope should load: " + chartPath, h);
            String base = new File(tempDir, new File(chartPath).getName().replace(".ash", "_pdf_vs_md")).getAbsolutePath();
            verifyHoroscopePdfMatchesMarkdown(h, base);
        }
    }

    private void verifyHoroscopePdfMatchesMarkdown(Horoscope h, String base) throws Exception {
        FutureTask<Object> task = AstrosoftExporter.export(Type.Horosocope, h, base, true, true, true);
        task.get();

        File pdf = new File(base + ".pdf");
        File md = new File(base + ".md");
        File xml = new File(base + ".xml");
        assertTrue("PDF file should exist", pdf.exists() && pdf.length() > 1000);
        assertTrue("MD file should exist", md.exists() && md.length() > 0);
        assertTrue("XML file should exist", xml.exists() && xml.length() > 0);

        String rawMd = readFile(md);
        assertFalse("MD must omit Sripati Bhava Positions by design", rawMd.contains("Bhava Position"));

        // Transform the exported XML using the exact XSLT used for PDF generation
        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer transformer = tf.newTransformer(new StreamSource(new File("resources/export/horoscope2pdf.xsl")));
        DOMResult foResult = new DOMResult(DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument());
        transformer.transform(new StreamSource(xml), foResult);
        Document foDoc = (Document) foResult.getNode();

        NodeList flows = foDoc.getElementsByTagName("fo:flow");
        assertEquals("Expected 6 page-sequence flows in horoscope2pdf.xsl", 6, flows.getLength());

        // 1. Horoscope Information (flow 0): exact key-value pairs match MD Section 1
        verifyHoroscopeInfoMatches((Element) flows.item(0), rawMd);

        // 2. Planetary Positions (flow 1, excluding Bhava Position): headers + row-by-row match with MD Section 2
        verifyPlanetaryPositionsMatch((Element) flows.item(1), rawMd);

        // 3. Varga Charts (flow 2): Sign 1..12 header + planet sets match MD Section 4 for every chart
        verifyVargaChartsMatch((Element) flows.item(2), rawMd);

        // 4. Ashtavargas + Gunaharas (flow 3): Sign 1..12 header + all 24 grids + 7 Gunahara tables match MD Section 5
        verifyAshtavargasAndGunaharasMatch((Element) flows.item(3), rawMd);

        // 5. Shadbalas & Bhavabala (flow 4): headers + every row & cell matches MD Section 6
        verifyShadbalasMatch((Element) flows.item(4), rawMd);

        // 6. Vimshottari Dasas (flow 5): exact list of (Dasa, Start, End) rows matches MD Section 7
        verifyVimshottariDasasMatch((Element) flows.item(5), rawMd);
    }

    private static void verifyHoroscopeInfoMatches(Element flow0, String rawMd) {
        Map<String, String> mdInfo = parseMarkdownTwoColumnTable(rawMd, "## 1. Horoscope Information");
        assertFalse("MD Horoscope Information table must not be empty", mdInfo.isEmpty());

        Element infoBlock = getDirectChildElements(flow0, "fo:block").get(0);
        Map<String, String> foInfo = new LinkedHashMap<>();
        for (Element row : getDescendantElements(infoBlock, "fo:table-row")) {
            List<Element> cells = getDirectChildElements(row, "fo:table-cell");
            if (cells.size() == 2) {
                String key = stripTrailingColon(normalizeWhitespace(cells.get(0).getTextContent()));
                String val = normalizeWhitespace(cells.get(1).getTextContent());
                if (!key.isEmpty() && !"Property".equals(key)) {
                    foInfo.put(key, val);
                }
            }
        }
        assertEquals("Horoscope Info row count mismatch between PDF and MD", foInfo.size(), mdInfo.size());
        for (Map.Entry<String, String> entry : foInfo.entrySet()) {
            assertEquals("Horoscope Info mismatch for '" + entry.getKey() + "'",
                    entry.getValue(), mdInfo.get(entry.getKey()));
        }
    }

    private static void verifyPlanetaryPositionsMatch(Element flow1, String rawMd) {
        List<String> mdHeaders = parseMarkdownTableHeaders(rawMd, "## 2. Planetary Positions");
        Map<String, List<String>> mdRows = parseMarkdownTableByFirstColumn(rawMd, "## 2. Planetary Positions");
        assertEquals("MD Planetary Positions should have 10 rows (Sun..As)", 10, mdRows.size());

        List<Element> tables = getDescendantElements(flow1, "fo:table");
        Element planetTable = null;
        for (int i = 0; i < tables.size(); i++) {
            String txt = normalizeWhitespace(tables.get(i).getTextContent());
            if ("Planetary Position".equals(txt) && i + 1 < tables.size()) {
                planetTable = tables.get(i + 1);
                break;
            }
        }
        assertNotNull("Could not locate Planetary Position table in XSL-FO", planetTable);

        List<String> foHeaders = extractFoTableHeaders(planetTable);
        assertFalse("Planetary Position XSL-FO table must have headers", foHeaders.isEmpty());
        for (int c = 0; c < foHeaders.size(); c++) {
            assertEquals("Planetary Position header mismatch at col " + c,
                    foHeaders.get(c).replace('-', ' '), mdHeaders.get(c));
        }

        NodeList bodies = planetTable.getElementsByTagName("fo:table-body");
        assertTrue("Planetary Position table must have fo:table-body", bodies.getLength() > 0);
        int matched = 0;
        for (Element row : getDirectChildElements((Element) bodies.item(0), "fo:table-row")) {
            List<Element> cells = getDirectChildElements(row, "fo:table-cell");
            if (cells.isEmpty()) continue;
            String planet = normalizeWhitespace(cells.get(0).getTextContent());
            List<String> mdRow = mdRows.get(planet);
            assertNotNull("Planet missing from MD Section 2: " + planet, mdRow);
            for (int c = 1; c < cells.size(); c++) {
                String pdfVal = normalizeWhitespace(cells.get(c).getTextContent());
                assertEquals("Planetary Position mismatch for " + planet + " col " + c,
                        pdfVal, mdRow.get(c));
            }
            matched++;
        }
        assertEquals("Expected all 10 planetary rows matched", 10, matched);
    }

    private static void verifyVargaChartsMatch(Element flow2, String rawMd) {
        Map<String, List<Set<String>>> mdVargas = parseMarkdownVargaCharts(rawMd);
        assertFalse("MD Varga charts must not be empty", mdVargas.isEmpty());

        List<Element> foVargaTables = new ArrayList<>();
        for (Element tbl : getDescendantElements(flow2, "fo:table")) {
            if ("180pt".equals(tbl.getAttribute("width"))) {
                foVargaTables.add(tbl);
            }
        }
        assertEquals("Number of Varga charts in PDF and MD must match", mdVargas.size(), foVargaTables.size());

        int[] domOrderToSignIndex = { 11, 0, 1, 2, 10, 3, 9, 4, 8, 7, 6, 5 };
        for (Element foChart : foVargaTables) {
            String chartName = null;
            List<Set<String>> domCells = new ArrayList<>();

            Element tbody = getDirectChildElements(foChart, "fo:table-body").get(0);
            for (Element row : getDirectChildElements(tbody, "fo:table-row")) {
                for (Element cell : getDirectChildElements(row, "fo:table-cell")) {
                    if ("2".equals(cell.getAttribute("number-columns-spanned"))) {
                        chartName = normalizeWhitespace(cell.getTextContent());
                    } else {
                        Set<String> planets = new HashSet<>();
                        for (Element b : getDescendantElements(cell, "fo:block")) {
                            if (!hasElementChild(b)) {
                                String p = normalizeWhitespace(b.getTextContent());
                                if (!p.isEmpty()) {
                                    planets.add(p);
                                }
                            }
                        }
                        domCells.add(planets);
                    }
                }
            }
            assertNotNull("Varga chart name missing in XSL-FO", chartName);
            assertEquals("Varga chart " + chartName + " must have 12 sign cells in XSL-FO", 12, domCells.size());

            List<Set<String>> mdSigns = mdVargas.get(chartName);
            assertNotNull("Varga chart missing from MD: " + chartName, mdSigns);
            for (int i = 0; i < 12; i++) {
                int signIdx = domOrderToSignIndex[i];
                assertEquals("Varga " + chartName + " Sign " + (signIdx + 1) + " planets mismatch",
                        domCells.get(i), mdSigns.get(signIdx));
            }
        }
    }

    private static void verifyAshtavargasAndGunaharasMatch(Element avFlow, String rawMd) {
        List<Element> avTables = getAshtavargaGridTables(avFlow);
        assertEquals("Expected 24 Ashtavarga grids (8 vargas x 3 charts)", 24, avTables.size());

        List<String[]> mdAvRows = extractMarkdownAshtavargaValueRows(rawMd);
        assertEquals("MD must have 24 Ashtavarga tables with explicit Sign headers", 24, mdAvRows.size());

        for (int p = 0; p < 8; p++) {
            for (int c = 0; c < 3; c++) {
                // ashtavarga-template.xsl lays out 4 planets per 4-column page (Main, Trikona, Ekathipathya, Gunaharas)
                int foIdx = (p / 4) * 12 + c * 4 + (p % 4);
                int mdIdx = p * 3 + c;
                String[] pdfSignScores = extractSignScoresFromSouthIndianFoGrid(avTables.get(foIdx));
                String[] mdSignScores = mdAvRows.get(mdIdx);
                for (int sign = 0; sign < 12; sign++) {
                    assertEquals("Mismatch at Ashtavarga planet #" + p + " chart #" + c + " Sign " + (sign + 1),
                            pdfSignScores[sign], mdSignScores[sign]);
                }
            }
        }

        // Verify all 7 Gunahara tables (Sun..Saturn)
        List<Element> foGunaharas = new ArrayList<>();
        for (Element tbl : getDescendantElements(avFlow, "fo:table")) {
            if ("135pt".equals(tbl.getAttribute("width"))) {
                foGunaharas.add(tbl);
            }
        }
        assertEquals("Expected 7 Gunahara tables in XSL-FO", 7, foGunaharas.size());

        List<Map<String, String>> mdGunaharas = extractMarkdownGunaharas(rawMd);
        assertEquals("Expected 7 Gunahara tables in MD", 7, mdGunaharas.size());

        // ashtavarga-template.xsl outputs Gunaharas in order: Sun(0), Moon(1), Mars(2), Mercury(3), Jupiter(4), Venus(5), Saturn(6)
        for (int p = 0; p < 7; p++) {
            Map<String, String> mdGuna = mdGunaharas.get(p);
            List<Element> foRows = getDescendantElements(foGunaharas.get(p), "fo:table-row");
            assertEquals("Gunahara row count mismatch for planet #" + p, foRows.size(), mdGuna.size());
            for (Element row : foRows) {
                List<Element> cells = getDirectChildElements(row, "fo:table-cell");
                String name = stripTrailingColon(normalizeWhitespace(cells.get(0).getTextContent()));
                String val = normalizeWhitespace(cells.get(1).getTextContent());
                assertEquals("Gunahara mismatch for planet #" + p + " " + name, val, mdGuna.get(name));
            }
        }
    }

    private static void verifyShadbalasMatch(Element flow4, String rawMd) {
        // In shadbala-template.xsl, tables alternate: title table, then data table for Shadbala, Sthanabala, Kalabala, Bhavabala.
        List<String> sectionNames = Arrays.asList("Shadbala", "Sthanabala", "Kalabala", "Bhavabala");
        List<Element> allTables = getDescendantElements(flow4, "fo:table");

        int matchedTables = 0;
        for (int i = 0; i < allTables.size() - 1; i++) {
            String title = normalizeWhitespace(allTables.get(i).getTextContent());
            if (!sectionNames.contains(title)) {
                continue;
            }
            Element dataTable = allTables.get(i + 1);
            List<String> foHeaders = extractFoTableHeaders(dataTable);
            List<String> mdHeaders = parseMarkdownTableHeaders(rawMd, "### " + title);
            assertEquals(title + " header count mismatch", foHeaders.size(), mdHeaders.size());
            for (int c = 0; c < foHeaders.size(); c++) {
                assertEquals(title + " header mismatch at col " + c,
                        foHeaders.get(c).replace('-', ' '), mdHeaders.get(c));
            }

            Map<String, List<String>> mdTable = parseMarkdownTableByFirstColumn(rawMd, "### " + title);
            assertFalse("MD table missing for ### " + title, mdTable.isEmpty());

            NodeList bodies = dataTable.getElementsByTagName("fo:table-body");
            assertTrue("Data table for " + title + " must have fo:table-body", bodies.getLength() > 0);
            List<Element> foRows = getDirectChildElements((Element) bodies.item(0), "fo:table-row");
            assertEquals(title + " row count mismatch between PDF and MD", foRows.size(), mdTable.size());

            for (Element row : foRows) {
                List<Element> cells = getDirectChildElements(row, "fo:table-cell");
                if (cells.isEmpty()) continue;
                String rowKey = normalizeWhitespace(cells.get(0).getTextContent());
                List<String> mdRow = mdTable.get(rowKey);
                assertNotNull("Row '" + rowKey + "' missing in MD ### " + title, mdRow);
                assertEquals("Column count mismatch in " + title + " row " + rowKey, cells.size(), mdRow.size());
                for (int c = 1; c < cells.size(); c++) {
                    String pdfVal = normalizeWhitespace(cells.get(c).getTextContent());
                    assertEquals(title + " mismatch at row '" + rowKey + "' col " + c, pdfVal, mdRow.get(c));
                }
            }
            matchedTables++;
        }
        assertEquals("Expected all 4 Bala tables matched", 4, matchedTables);
    }

    private static void verifyVimshottariDasasMatch(Element flow5, String rawMd) {
        List<String> foRows = new ArrayList<>();
        for (Element tbl : getDescendantElements(flow5, "fo:table")) {
            if (!"160pt".equals(tbl.getAttribute("width"))) {
                continue;
            }
            NodeList bodies = tbl.getElementsByTagName("fo:table-body");
            if (bodies.getLength() == 0) continue;
            for (Element row : getDirectChildElements((Element) bodies.item(0), "fo:table-row")) {
                List<Element> cells = getDirectChildElements(row, "fo:table-cell");
                if (cells.size() == 3) {
                    String d = normalizeWhitespace(cells.get(0).getTextContent());
                    String s = normalizeWhitespace(cells.get(1).getTextContent());
                    String e = normalizeWhitespace(cells.get(2).getTextContent());
                    foRows.add("| " + d + " | " + s + " | " + e + " |");
                }
            }
        }
        List<String> mdRows = extractMarkdownVimshottariRows(rawMd);
        assertTrue("Expected at least 700 Anthara Dasa rows in XSL-FO, got " + foRows.size(), foRows.size() >= 700);
        // vimdasa-template.xsl lays out Sub-Dasas in 3-column order (1,4,7 / 2,5,8 / 3,6,9) per Major Dasa,
        // while Markdown lists them sequentially (1..9). Compare exact count and full row set.
        assertEquals("Vimshottari Dasa row count mismatch between PDF and MD", foRows.size(), mdRows.size());
        assertEquals("Vimshottari Dasa row set mismatch between PDF and MD",
                new HashSet<>(foRows), new HashSet<>(mdRows));
    }

    private static List<String> extractFoTableHeaders(Element foTable) {
        List<String> headers = new ArrayList<>();
        NodeList headerNodes = foTable.getElementsByTagName("fo:table-header");
        if (headerNodes.getLength() == 0) {
            return headers;
        }
        for (Element cell : getDescendantElements((Element) headerNodes.item(0), "fo:table-cell")) {
            headers.add(normalizeWhitespace(cell.getTextContent()));
        }
        return headers;
    }

    private static List<String> parseMarkdownTableHeaders(String rawMd, String sectionHeading) {
        String[] lines = rawMd.split("\n");
        boolean inSection = false;
        for (String line : lines) {
            if (line.trim().equals(sectionHeading)) {
                inSection = true;
                continue;
            }
            if (inSection && line.startsWith("|")) {
                String[] parts = line.split("\\|", -1);
                List<String> headers = new ArrayList<>();
                for (int i = 1; i < parts.length - 1; i++) {
                    headers.add(normalizeWhitespace(parts[i]));
                }
                return headers;
            }
        }
        return new ArrayList<>();
    }

    private static List<String> extractMarkdownVimshottariRows(String rawMd) {
        List<String> rows = new ArrayList<>();
        String[] lines = rawMd.split("\n");
        boolean inDasa = false;
        for (String line : lines) {
            if (line.startsWith("## ") && line.contains("Vimshottari Dasas")) {
                inDasa = true;
                continue;
            }
            if (inDasa && line.startsWith("## ") && !line.contains("Vimshottari Dasas")) {
                break;
            }
            if (inDasa && line.startsWith("| ") && !line.startsWith("| Anthara Dasa |") && !line.startsWith("|---")) {
                rows.add(line.trim());
            }
        }
        return rows;
    }

    private static Map<String, String> parseMarkdownTwoColumnTable(String rawMd, String sectionHeading) {
        Map<String, String> map = new LinkedHashMap<>();
        String[] lines = rawMd.split("\n");
        boolean inSection = false;
        boolean pastHeader = false;
        for (String line : lines) {
            if (line.trim().equals(sectionHeading)) {
                inSection = true;
                continue;
            }
            if (inSection && line.startsWith("## ")) {
                break;
            }
            if (inSection && line.startsWith("|---|")) {
                pastHeader = true;
                continue;
            }
            if (inSection && pastHeader && line.startsWith("|")) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 4) {
                    map.put(parts[1].trim(), normalizeWhitespace(parts[2]));
                }
            }
        }
        return map;
    }

    private static Map<String, List<String>> parseMarkdownTableByFirstColumn(String rawMd, String sectionHeading) {
        Map<String, List<String>> rows = new LinkedHashMap<>();
        String[] lines = rawMd.split("\n");
        boolean inSection = false;
        boolean pastHeader = false;
        for (String line : lines) {
            if (line.trim().equals(sectionHeading)) {
                inSection = true;
                continue;
            }
            if (inSection && (line.startsWith("## ") || line.startsWith("### "))) {
                break;
            }
            if (inSection && line.startsWith("|---|")) {
                pastHeader = true;
                continue;
            }
            if (inSection && pastHeader && line.startsWith("|")) {
                String[] parts = line.split("\\|", -1);
                List<String> cols = new ArrayList<>();
                for (int i = 1; i < parts.length - 1; i++) {
                    cols.add(normalizeWhitespace(parts[i]));
                }
                if (!cols.isEmpty()) {
                    rows.put(cols.get(0), cols);
                }
            }
        }
        return rows;
    }

    private static Map<String, List<Set<String>>> parseMarkdownVargaCharts(String rawMd) {
        Map<String, List<Set<String>>> vargas = new LinkedHashMap<>();
        String[] lines = rawMd.split("\n");
        boolean inVargas = false;
        String currentChart = null;
        for (String line : lines) {
            if (line.startsWith("## ") && line.contains("Varga Charts")) {
                inVargas = true;
                continue;
            }
            if (inVargas && line.startsWith("## ")) {
                break;
            }
            if (inVargas && line.startsWith("### ") && line.endsWith(" Chart")) {
                currentChart = line.substring(4, line.length() - " Chart".length()).trim();
                continue;
            }
            if (inVargas && currentChart != null && line.startsWith("| Sign |")) {
                assertEquals("Varga chart " + currentChart + " must have explicit Sign (Rasi) headers",
                        EXPECTED_SIGN_HEADER, line.trim());
                continue;
            }
            if (inVargas && currentChart != null && line.startsWith("| Planets |")) {
                String[] parts = line.split("\\|", -1);
                List<Set<String>> signs = new ArrayList<>();
                for (int i = 2; i < 14; i++) {
                    String cell = parts[i].trim();
                    Set<String> set = new HashSet<>();
                    if (!"-".equals(cell) && !cell.isEmpty()) {
                        for (String p : cell.split(",")) {
                            String trimmed = p.trim();
                            if (!trimmed.isEmpty()) set.add(trimmed);
                        }
                    }
                    signs.add(set);
                }
                vargas.put(currentChart, signs);
                currentChart = null;
            }
        }
        return vargas;
    }

    private static List<Map<String, String>> extractMarkdownGunaharas(String rawMd) {
        List<Map<String, String>> list = new ArrayList<>();
        String[] lines = rawMd.split("\n");
        boolean inGuna = false;
        boolean pastHeader = false;
        Map<String, String> current = null;
        for (String line : lines) {
            if (line.trim().equals("#### Gunaharas")) {
                inGuna = true;
                pastHeader = false;
                current = new LinkedHashMap<>();
                continue;
            }
            if (inGuna && line.startsWith("|---|")) {
                pastHeader = true;
                continue;
            }
            if (inGuna && pastHeader && line.startsWith("|")) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 4) {
                    current.put(parts[1].trim(), parts[2].trim());
                }
            } else if (inGuna && pastHeader && line.trim().isEmpty()) {
                list.add(current);
                inGuna = false;
                pastHeader = false;
            }
        }
        if (inGuna && current != null && !current.isEmpty()) {
            list.add(current);
        }
        return list;
    }

    private static List<Element> getDirectChildElements(Element parent, String tagName) {
        List<Element> list = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && tagName.equals(n.getNodeName())) {
                list.add((Element) n);
            }
        }
        return list;
    }

    private static String stripTrailingColon(String s) {
        return s.endsWith(":") ? s.substring(0, s.length() - 1).trim() : s;
    }

    private static List<Element> getAshtavargaGridTables(Element avFlow) {
        List<Element> grids = new ArrayList<>();
        NodeList tables = avFlow.getElementsByTagName("fo:table");
        for (int i = 0; i < tables.getLength(); i++) {
            Element tbl = (Element) tables.item(i);
            if ("120pt".equals(tbl.getAttribute("width"))) {
                grids.add(tbl);
            }
        }
        return grids;
    }

    /**
     * In ashtavarga-template.xsl, the 4x4 South Indian grid cells appear in DOM order:
     * Row 0: Sign 12, Sign 1, Sign 2, Sign 3
     * Row 1: Sign 11, ChartName (2x2 span), Sign 4
     * Row 2: Sign 10, Sign 5
     * Row 3: Sign 9, Sign 8, Sign 7, Sign 6
     */
    private static String[] extractSignScoresFromSouthIndianFoGrid(Element foGridTable) {
        List<String> cellTexts = new ArrayList<>();
        NodeList cells = foGridTable.getElementsByTagName("fo:table-cell");
        for (int i = 0; i < cells.getLength(); i++) {
            Element cell = (Element) cells.item(i);
            if ("2".equals(cell.getAttribute("number-columns-spanned"))) {
                continue; // center title cell
            }
            cellTexts.add(normalizeWhitespace(cell.getTextContent()));
        }
        assertEquals("South Indian grid must have 12 sign cells", 12, cellTexts.size());
        int[] domOrderToSignIndex = { 11, 0, 1, 2, 10, 3, 9, 4, 8, 7, 6, 5 };
        String[] bySign = new String[12];
        for (int i = 0; i < 12; i++) {
            bySign[domOrderToSignIndex[i]] = cellTexts.get(i);
        }
        return bySign;
    }

    private static List<String[]> extractMarkdownAshtavargaValueRows(String mdContent) {
        List<String[]> rows = new ArrayList<>();
        String[] lines = mdContent.split("\n");
        boolean inAshtavarga = false;
        boolean sawExpectedSignHeader = false;
        for (String line : lines) {
            if (line.startsWith("## ") && line.contains("Ashtavargas")) {
                inAshtavarga = true;
                continue;
            }
            if (inAshtavarga && line.startsWith("## ") && !line.contains("Ashtavargas")) {
                break;
            }
            if (inAshtavarga && line.startsWith("| Sign |")) {
                assertEquals("Ashtavarga table must have explicit Sign (Rasi) headers",
                        EXPECTED_SIGN_HEADER, line.trim());
                sawExpectedSignHeader = true;
                continue;
            }
            if (inAshtavarga && line.startsWith("| Value |")) {
                assertTrue("Each Ashtavarga | Value | row must be preceded by | Sign | header", sawExpectedSignHeader);
                sawExpectedSignHeader = false;
                String[] parts = line.split("\\|");
                // parts[0] is empty before first '|', parts[1] is " Value ", parts[2..13] are 12 values
                String[] vals = new String[12];
                for (int i = 0; i < 12; i++) {
                    vals[i] = parts[i + 2].trim();
                }
                rows.add(vals);
            }
        }
        return rows;
    }

    private static List<Element> getDescendantElements(Element root, String tagName) {
        List<Element> list = new ArrayList<>();
        NodeList nodes = root.getElementsByTagName(tagName);
        for (int i = 0; i < nodes.getLength(); i++) {
            list.add((Element) nodes.item(i));
        }
        return list;
    }

    private static boolean hasElementChild(Element el) {
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i).getNodeType() == Node.ELEMENT_NODE) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeWhitespace(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private static String readFile(File file) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
}
