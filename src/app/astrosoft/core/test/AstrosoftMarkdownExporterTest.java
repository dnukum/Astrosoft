package app.astrosoft.core.test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import junit.framework.TestCase;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import app.astrosoft.core.Horoscope;
import app.astrosoft.export.AstrosoftExporter;
import app.astrosoft.export.AstrosoftExporter.Type;
import app.astrosoft.export.AstrosoftMarkdownExporter;

public class AstrosoftMarkdownExporterTest extends TestCase {

    private File tempDir;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        tempDir = new File(System.getProperty("java.io.tmpdir"), "astrosoft_md_test_" + System.currentTimeMillis());
        tempDir.mkdirs();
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

    public void testHoroscopeExportAndXmlEquivalence() throws Exception {
        File xmlFile = new File("tests/charts/sample_chart_1_horoscope.xml");
        assertTrue("Sample XML must exist", xmlFile.exists());

        File mdFile = new File(tempDir, "sample_chart_1_horoscope.md");
        AstrosoftMarkdownExporter.exportToMarkdown(xmlFile.getAbsolutePath(), mdFile.getAbsolutePath());
        assertTrue("Markdown file must be generated", mdFile.exists() && mdFile.length() > 0);

        String mdContent = readEntireFile(mdFile);

        assertTrue("MD must label Varga/Ashtavarga tables by Sign with Rasi names",
                mdContent.contains("| Sign | 1 (Mesha) | 2 (Vrishabha) |"));
        assertTrue("MD must include 12 (Meena) Sign header",
                mdContent.contains("| 12 (Meena) |"));
        assertFalse("MD must not label Varga/Ashtavarga tables as House 1..12",
                mdContent.contains("| House | 1 |"));
        assertFalse("Legacy MD must not emit Navamsa Sign column",
                mdContent.contains("| Navamsa Sign |"));
        assertFalse("Legacy MD must not emit SAV column",
                mdContent.contains("| SAV |"));
        assertFalse("Legacy MD must not emit Chandra Lagna Reference",
                mdContent.contains("Chandra Lagna Reference"));

        // Verify XML to Markdown equivalence
        verifyXmlEquivalence(xmlFile, mdContent);
    }

    public void testAllSampleHoroscopesBatch() throws Exception {
        File chartsDir = new File("tests/charts");
        File[] ashFiles = chartsDir.listFiles((dir, name) -> name.endsWith(".ash"));
        assertNotNull("Test chart files array must not be null", ashFiles);
        assertTrue("Should have multiple test charts", ashFiles.length >= 5);

        for (File ash : ashFiles) {
            String base = new File(tempDir, ash.getName().replace(".ash", "")).getAbsolutePath();
            File xml = new File(base + ".xml");
            File md = new File(base + ".md");
            try {
                Horoscope h = Horoscope.createFromFile(ash.getAbsolutePath());
                AstrosoftExporter.export(Type.Horosocope, h, base, false, false, true).get();
                assertTrue("Generated XML must exist for " + ash.getName(), xml.exists() && xml.length() > 0);

                AstrosoftMarkdownExporter.exportToMarkdown(xml.getAbsolutePath(), md.getAbsolutePath());
                assertTrue("Generated MD must exist and not be empty for " + ash.getName(), md.exists() && md.length() > 0);

                String xmlContent = readEntireFile(xml);
                assertFalse("Newly exported XML must not contain Bhava-Positions", xmlContent.contains("<Bhava-Positions>"));
                assertTrue("Newly exported XML must contain Chart-Properties", xmlContent.contains("<Chart-Properties>"));
                assertTrue("Newly exported XML must contain Dignity", xmlContent.contains("<Dignity>"));
                assertTrue("Newly exported XML must contain Functional-Status", xmlContent.contains("<Functional-Status>"));
                assertTrue("Newly exported XML must contain Aspects", xmlContent.contains("<Aspects>"));
                assertTrue("Newly exported XML must contain Retrograde", xmlContent.contains("<Retrograde>"));
                assertTrue("Newly exported XML must contain Combust", xmlContent.contains("<Combust>"));
                assertTrue("Newly exported XML must contain Navamsa-Sign", xmlContent.contains("<Navamsa-Sign>"));
                assertTrue("Newly exported XML must contain Navamsa-Dignity", xmlContent.contains("<Navamsa-Dignity>"));
                assertTrue("Newly exported XML must contain SAV", xmlContent.contains("<SAV>"));
                assertTrue("Newly exported XML must contain Chandra-House-Analysis", xmlContent.contains("<Chandra-House-Analysis>"));
                assertTrue("Newly exported XML must contain Chandra-House", xmlContent.contains("<Chandra-House "));

                String mdContent = readEntireFile(md);
                assertFalse("Newly exported MD must not contain Bhava Positions", mdContent.contains("Bhava Positions"));
                assertTrue("Newly exported MD must contain Navamsa Sign column", mdContent.contains("| Navamsa Sign | Navamsa Dignity |"));
                assertTrue("Newly exported MD must contain Chart Properties", mdContent.contains("## 3. Chart Properties"));
                assertTrue("Newly exported MD must contain SAV column", mdContent.contains("| SAV |"));
                assertTrue("Newly exported MD must contain Chandra Lagna Reference", mdContent.contains("## 5. Chandra Lagna Reference"));
                assertTrue("Newly exported MD must contain Kendra Lords (1,4,7,10)", mdContent.contains("Kendra Lords (1,4,7,10)"));
                assertTrue("Newly exported MD must contain Trikona Lords (1,5,9)", mdContent.contains("Trikona Lords (1,5,9)"));
                assertTrue("Newly exported MD must contain Yogakaraka", mdContent.contains("Yogakaraka"));
                assertTrue("Newly exported MD must contain Functional Benefics", mdContent.contains("Functional Benefics"));
                assertTrue("Newly exported MD must contain Functional Neutrals", mdContent.contains("Functional Neutrals"));
                assertTrue("Newly exported MD must contain Functional Malefics", mdContent.contains("Functional Malefics"));
                assertTrue("Newly exported MD must label Varga/Ashtavarga tables by Sign",
                        mdContent.contains("| Sign | 1 (Mesha) | 2 (Vrishabha) |"));
                assertFalse("Newly exported MD must not label Varga/Ashtavarga tables as House 1..12",
                        mdContent.contains("| House | 1 |"));
                verifyXmlEquivalence(xml, mdContent);
            } catch (Exception e) {
                fail("Failed to export and verify " + ash.getName() + ": " + e.getMessage());
            }
        }
    }

    public void testCompactibilityExportAndXmlEquivalence() throws Exception {
        File xmlFile = new File("resources/export/compactibility.xml");
        assertTrue("Compactibility XML must exist", xmlFile.exists());

        File mdFile = new File(tempDir, "compactibility.md");
        AstrosoftMarkdownExporter.exportToMarkdown(xmlFile.getAbsolutePath(), mdFile.getAbsolutePath());
        assertTrue("Markdown file must be generated", mdFile.exists() && mdFile.length() > 0);

        String mdContent = readEntireFile(mdFile);

        assertTrue("Must contain Title", mdContent.contains("# Compactibility Report"));
        assertTrue("Must contain Boy Information", mdContent.contains("## Boy Information"));
        assertTrue("Must contain Girl Information", mdContent.contains("## Girl Information"));
        assertTrue("Must contain Kuta Analysis", mdContent.contains("## Kuta Analysis"));
        assertTrue("Must contain Dosha Analysis", mdContent.contains("## Dosha Analysis"));

        verifyXmlEquivalence(xmlFile, mdContent);
    }

    public void testPanchangExportAndXmlEquivalence() throws Exception {
        File xmlFile = new File("resources/export/panchang.xml");
        assertTrue("Panchang XML must exist", xmlFile.exists());

        File mdFile = new File(tempDir, "panchang.md");
        AstrosoftMarkdownExporter.exportToMarkdown(xmlFile.getAbsolutePath(), mdFile.getAbsolutePath());
        assertTrue("Markdown file must be generated", mdFile.exists() && mdFile.length() > 0);

        String mdContent = readEntireFile(mdFile);

        assertTrue("Must contain Title", mdContent.contains("# Panchang"));
        assertTrue("Must contain Month section", mdContent.contains("## Panchang for"));
        assertTrue("Must contain Date column", mdContent.contains("| Date |"));

        verifyXmlEquivalence(xmlFile, mdContent);
    }

    private void verifyXmlEquivalence(File xmlFile, String mdContent) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(xmlFile);

        int leafValuesChecked = 0;
        NodeList allNodes = doc.getElementsByTagName("*");
        for (int i = 0; i < allNodes.getLength(); i++) {
            Element elem = (Element) allNodes.item(i);

            // Check non-empty Title attribute
            if (elem.hasAttribute("Title") && !elem.getAttribute("Title").trim().isEmpty()) {
                String title = elem.getAttribute("Title").trim();
                assertTrue("MD must contain Title attribute: " + title, mdContent.contains(title));
                leafValuesChecked++;
            }

            // Check non-empty Name attribute (e.g. Information, Chart, Gunahara)
            if (elem.hasAttribute("Name") && !elem.getAttribute("Name").trim().isEmpty()) {
                String name = elem.getAttribute("Name").trim();
                if (name.endsWith(":")) name = name.substring(0, name.length() - 1).trim();
                assertTrue("MD must contain Name: " + name, mdContent.contains(name));
                leafValuesChecked++;
            }

            // If it's a leaf node with text content
            if (isLeafElement(elem)) {
                String text = elem.getTextContent().trim();
                if (!text.isEmpty()) {
                    assertTrue("MD must contain leaf XML value '" + text + "' from tag <" + elem.getTagName() + ">",
                            mdContent.contains(text));
                    leafValuesChecked++;
                }
            }
        }

        assertTrue("At least 50 leaf values must have been verified", leafValuesChecked > 50);
    }

    private boolean isLeafElement(Element elem) {
        NodeList children = elem.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i).getNodeType() == Node.ELEMENT_NODE) {
                return false;
            }
        }
        return true;
    }

    private String readEntireFile(File file) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
}
