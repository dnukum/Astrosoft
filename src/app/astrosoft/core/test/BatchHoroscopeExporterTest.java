package app.astrosoft.core.test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

import junit.framework.TestCase;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.RahuNode;
import app.astrosoft.export.BatchHoroscopeCli;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;

public class BatchHoroscopeExporterTest extends TestCase {

    private Path tempDir;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        tempDir = Files.createTempDirectory("astrosoft_batch_cli_test_");
    }

    @Override
    protected void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            try (Stream<Path> walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
        super.tearDown();
    }

    private static class CliResult {
        final int exitCode;
        final String stdout;
        final String stderr;

        CliResult(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }
    }

    private CliResult runCli(String stdinText, boolean interactive, String... args) {
        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(errBuf, true, StandardCharsets.UTF_8);
        BufferedReader in = new BufferedReader(new StringReader(stdinText != null ? stdinText : ""));
        int code = BatchHoroscopeCli.run(args, in, out, err, interactive);
        return new CliResult(code, outBuf.toString(StandardCharsets.UTF_8), errBuf.toString(StandardCharsets.UTF_8));
    }

    private Path copySampleChart(String sampleName, Path targetDir, String targetFilename) throws Exception {
        Path src = Path.of("tests/charts", sampleName);
        assertTrue("Fixture must exist: " + src, Files.exists(src));
        Files.createDirectories(targetDir);
        Path dst = targetDir.resolve(targetFilename);
        Files.copy(src, dst);
        return dst;
    }

    public void testHelpAndInvalidArguments() throws Exception {
        assertTrue(BatchHoroscopeCli.isCliInvocation(new String[] { "--batch" }));
        assertTrue(BatchHoroscopeCli.isCliInvocation(new String[] { "-h" }));
        assertFalse(BatchHoroscopeCli.isCliInvocation(new String[0]));

        CliResult help = runCli("", false, "--help");
        assertEquals(0, help.exitCode);
        assertTrue(help.stdout.contains("Usage:"));

        CliResult noInputs = runCli("", false, "--batch");
        assertEquals(2, noInputs.exitCode);

        CliResult unknownFlag = runCli("", false, "--batch", "--bogus", "tests/charts/sample_chart_1.ash");
        assertEquals(2, unknownFlag.exitCode);

        CliResult missingVal = runCli("", false, "--batch", "--format");
        assertEquals(2, missingVal.exitCode);

        CliResult conflictFlags = runCli("", false, "--batch", "--overwrite", "--skip-existing", "tests/charts/sample_chart_1.ash");
        assertEquals(2, conflictFlags.exitCode);

        CliResult missingInput = runCli("", false, "--batch", tempDir.resolve("does_not_exist.ash").toString());
        assertEquals(2, missingInput.exitCode);

        Path nonAsh = tempDir.resolve("not_a_chart.muh");
        Files.writeString(nonAsh, "<Muhurta/>", StandardCharsets.UTF_8);
        CliResult explicitNonAsh = runCli("", false, "--batch", nonAsh.toString());
        assertEquals(2, explicitNonAsh.exitCode);

        Path outAsFile = tempDir.resolve("out_is_file");
        Files.writeString(outAsFile, "x", StandardCharsets.UTF_8);
        CliResult badOut = runCli("", false, "--batch", "--out", outAsFile.toString(), "tests/charts/sample_chart_1.ash");
        assertEquals(2, badOut.exitCode);

        CliResult badLogLevel = runCli("", false, "--batch", "--log-level", "verbose", "tests/charts/sample_chart_1.ash");
        assertEquals(2, badLogLevel.exitCode);
    }

    public void testDiscoveryTopLevelVsRecursiveAndOutputLayout() throws Exception {
        Path root = tempDir.resolve("charts");
        Path sub = root.resolve("cohort_a");
        Path hidden = root.resolve(".hidden");
        copySampleChart("sample_chart_1.ash", root, "chart_top.ash");
        copySampleChart("sample_chart_2.ash", sub, "chart_nested.ash");
        copySampleChart("sample_chart_1.ash", hidden, "chart_hidden.ash");
        Files.writeString(root.resolve("readme.txt"), "ignore me", StandardCharsets.UTF_8);

        // Top-level default: side-by-side md only, ignores subdirs and non-.ash
        CliResult topRes = runCli("", false, "--batch", root.toString());
        assertEquals(0, topRes.exitCode);
        assertTrue(Files.exists(root.resolve("chart_top.md")));
        assertFalse(Files.exists(root.resolve("chart_top.xml")));
        assertFalse(Files.exists(sub.resolve("chart_nested.md")));
        assertFalse(Files.exists(hidden.resolve("chart_hidden.md")));

        // Recursive with --out mirrors relative subfolders and skips hidden dirs below root
        Path outDir = tempDir.resolve("out");
        CliResult recRes = runCli("", false, "--batch", "-r", "--format=md,xml", "--out", outDir.toString(), root.toString());
        assertEquals(0, recRes.exitCode);
        assertTrue(Files.exists(outDir.resolve("chart_top.md")));
        assertTrue(Files.exists(outDir.resolve("chart_top.xml")));
        assertTrue(Files.exists(outDir.resolve("cohort_a").resolve("chart_nested.md")));
        assertTrue(Files.exists(outDir.resolve("cohort_a").resolve("chart_nested.xml")));
        assertFalse(Files.exists(outDir.resolve(".hidden").resolve("chart_hidden.md")));

        // Empty directory returns exit 0
        Path emptyDir = tempDir.resolve("empty");
        Files.createDirectories(emptyDir);
        CliResult emptyRes = runCli("", false, "--batch", emptyDir.toString());
        assertEquals(0, emptyRes.exitCode);
        assertTrue(emptyRes.stdout.contains("No .ash files found."));
    }

    public void testOutputCollisionUnderOutFailsFast() throws Exception {
        Path dirA = tempDir.resolve("dirA");
        Path dirB = tempDir.resolve("dirB");
        Path outDir = tempDir.resolve("out");
        copySampleChart("sample_chart_1.ash", dirA, "same_name.ash");
        copySampleChart("sample_chart_2.ash", dirB, "same_name.ash");

        CliResult res = runCli("", false, "--batch", "--out", outDir.toString(), dirA.toString(), dirB.toString());
        assertEquals(2, res.exitCode);
        assertTrue(res.stderr.contains("collision"));
    }

    public void testInteractiveConflictResolutionPrompt() throws Exception {
        Path root = tempDir.resolve("conflicts");
        copySampleChart("sample_chart_1.ash", root, "a_chart.ash");
        copySampleChart("sample_chart_2.ash", root, "b_chart.ash");
        copySampleChart("sample_chart_1.ash", root, "c_chart.ash");

        // Pre-create sentinel .md files
        Files.writeString(root.resolve("a_chart.md"), "SENTINEL_A", StandardCharsets.UTF_8);
        Files.writeString(root.resolve("b_chart.md"), "SENTINEL_B", StandardCharsets.UTF_8);
        Files.writeString(root.resolve("c_chart.md"), "SENTINEL_C", StandardCharsets.UTF_8);

        // Invalid input -> re-prompt -> 'y' for a, 'n' for b, empty Enter (default na) for c
        CliResult res1 = runCli("bogus\ny\nn\n\n", true, "--batch", root.toString());
        assertEquals(0, res1.exitCode);
        assertTrue(res1.stdout.contains("Invalid choice."));
        assertFalse("a_chart.md should be overwritten", Files.readString(root.resolve("a_chart.md")).equals("SENTINEL_A"));
        assertEquals("SENTINEL_B", Files.readString(root.resolve("b_chart.md")));
        assertEquals("SENTINEL_C", Files.readString(root.resolve("c_chart.md")));

        // 'ya' overwrites all remaining without re-prompting
        Files.writeString(root.resolve("a_chart.md"), "SENTINEL_A2", StandardCharsets.UTF_8);
        CliResult res2 = runCli("ya\n", true, "--batch", root.toString());
        assertEquals(0, res2.exitCode);
        assertFalse(Files.readString(root.resolve("a_chart.md")).equals("SENTINEL_A2"));
        assertFalse(Files.readString(root.resolve("b_chart.md")).equals("SENTINEL_B"));
        assertFalse(Files.readString(root.resolve("c_chart.md")).equals("SENTINEL_C"));

        // Partial overlap (.md exists, .xml missing) with --skip-existing must NOT clobber .md
        Files.writeString(root.resolve("a_chart.md"), "KEEP_MD", StandardCharsets.UTF_8);
        CliResult res3 = runCli("", false, "--batch", "--format", "md,xml", "--skip-existing", root.resolve("a_chart.ash").toString());
        assertEquals(0, res3.exitCode);
        assertEquals("KEEP_MD", Files.readString(root.resolve("a_chart.md")));
        assertFalse(Files.exists(root.resolve("a_chart.xml")));
    }

    public void testPreferenceIsolation() throws Exception {
        AstrosoftPref pref = AstroSoft.getPreferences();
        Language origLang = pref.getLanguage();
        Ayanamsa origAya = pref.getAyanamsa();
        RahuNode origNode = pref.getRahuNode();

        try {
            pref.setLanguage(Language.TAMIL);
            pref.setAyanamsa(Ayanamsa.RAMAN);
            pref.setRahuNode(RahuNode.TRUE);

            Path outDir = tempDir.resolve("pref_out");
            CliResult res = runCli("", false, "--batch", "--format", "xml,md", "--out", outDir.toString(),
                    "tests/charts/sample_chart_1.ash");
            assertEquals(0, res.exitCode);

            String xml = Files.readString(outDir.resolve("sample_chart_1.xml"), StandardCharsets.UTF_8);
            assertTrue("CLI default must use Lahiri Ayanamsa", xml.contains(">Lahiri<"));
            assertTrue("CLI default must use Mean Node", xml.contains(">Mean Node<"));

            // Persisted desktop preferences must remain completely untouched
            assertEquals(Language.TAMIL, pref.getLanguage());
            assertEquals(Ayanamsa.RAMAN, pref.getAyanamsa());
            assertEquals(RahuNode.TRUE, pref.getRahuNode());
        } finally {
            pref.setLanguage(origLang);
            pref.setAyanamsa(origAya);
            pref.setRahuNode(origNode);
        }
    }

    public void testAdditiveEnrichmentsAndChartIdPrecedence() throws Exception {
        Path workDir = tempDir.resolve("enrich");
        Path outDir = tempDir.resolve("enrich_out");
        Path chart1 = copySampleChart("sample_chart_1.ash", workDir, "c1.ash");
        Path chart2 = copySampleChart("sample_chart_2.ash", workDir, "c2.ash");

        // Create a third chart with an explicit ChartId attribute and Notes
        String rawAsh = Files.readString(chart1, StandardCharsets.UTF_8);
        String withChartIdAndNotes = rawAsh
                .replace("<BirthData>", "<BirthData ChartId=\"custom-id-9999\">")
                .replace("</BirthData>", "<Notes><![CDATA[Research cohort: Physicians; notes & details]]></Notes></BirthData>");
        Path chart3 = workDir.resolve("c3_with_id.ash");
        Files.writeString(chart3, withChartIdAndNotes, StandardCharsets.UTF_8);

        byte[] origBytes = Files.readAllBytes(chart1);

        CliResult res = runCli("", false, "--batch", "--format", "md,xml,pdf", "--out", outDir.toString(), workDir.toString());
        assertEquals(res.stderr, 0, res.exitCode);

        // Source .ash must be unmodified
        assertEquals(origBytes.length, Files.readAllBytes(chart1).length);

        // Parse c1.xml and check enrichments
        Document doc1 = parseXml(outDir.resolve("c1.xml").toFile());
        Element horo1 = (Element) doc1.getElementsByTagName("Horoscope").item(0);
        String id1 = horo1.getAttribute("ChartId");
        assertNotNull(id1);
        assertTrue("Fallback ChartId must be a canonical 128-bit RFC 4122 UUID: " + id1,
                id1.matches("[0-9a-f]{8}-[0-9a-f]{4}-5[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"));

        // Re-export c1 and verify deterministic ChartId
        Path outDir2 = tempDir.resolve("enrich_out_2");
        assertEquals(0, runCli("", false, "--batch", "--format", "xml", "--out", outDir2.toString(), chart1.toString()).exitCode);
        Document doc1Again = parseXml(outDir2.resolve("c1.xml").toFile());
        String id1Again = ((Element) doc1Again.getElementsByTagName("Horoscope").item(0)).getAttribute("ChartId");
        assertEquals(id1, id1Again);

        // Distinct chart has distinct ChartId
        Document doc2 = parseXml(outDir.resolve("c2.xml").toFile());
        String id2 = ((Element) doc2.getElementsByTagName("Horoscope").item(0)).getAttribute("ChartId");
        assertFalse(id1.equals(id2));

        // Chart with explicit ChartId preserves it unchanged + emits Chart-Notes
        Document doc3 = parseXml(outDir.resolve("c3_with_id.xml").toFile());
        Element horo3 = (Element) doc3.getElementsByTagName("Horoscope").item(0);
        assertEquals("custom-id-9999", horo3.getAttribute("ChartId"));
        String xml3 = Files.readString(outDir.resolve("c3_with_id.xml"), StandardCharsets.UTF_8);
        assertTrue(xml3.contains("<Information Name=\"Chart ID\">custom-id-9999</Information>"));
        assertTrue(xml3.contains("<Information Name=\"Birth DateTime ISO\">1980-12-11T01:44:00+05:30</Information>"));
        assertTrue(xml3.contains("<Information Name=\"Source File\">" + chart3.toRealPath() + "</Information>"));
        assertTrue(xml3.contains("<Chart-Notes>Research cohort: Physicians; notes &amp; details</Chart-Notes>"));

        String md3 = Files.readString(outDir.resolve("c3_with_id.md"), StandardCharsets.UTF_8);
        assertTrue(md3.contains("| Chart ID | custom-id-9999 |"));
        assertTrue(md3.contains("| Birth DateTime ISO | 1980-12-11T01:44:00+05:30 |"));
        assertTrue(md3.contains("| Source File | " + chart3.toRealPath() + " |"));
        assertTrue(md3.contains("| House System | Whole Sign (Rasi) |"));
        assertTrue(md3.contains("| Chart Grid Convention | South Indian (12-Sign Clockwise) |"));
        assertTrue(xml3.contains("<Information Name=\"Chandra Lagna\">"));
        assertTrue(xml3.contains("<Information Name=\"Chandra Lagna Lord\">"));
        assertTrue(md3.contains("| Chandra Lagna |"));
        assertTrue(md3.contains("| Chandra Lagna Lord |"));
        assertTrue(md3.contains("| Planet | Longitude | Rasi | NakshathraPada | JaiminiKaraka | Retrograde | Combust | Dignity | Functional Status | Aspects | House | House From Moon | Vargottama | Navamsa Sign | Navamsa Dignity |"));
        assertTrue(md3.contains("## 3. Chart Properties"));
        assertTrue(md3.contains("## 4. House Analysis (PAC)"));
        assertTrue(md3.contains("| House | Sign | Lord | Lord Placed | Lord Dignity | Occupants | Aspects | Classifications | SAV |"));
        assertTrue(md3.contains("## 5. Chandra Lagna Reference"));
        assertTrue(md3.contains("| House from Moon | Rasi | Sign Lord | Occupants | Aspects Received | Corresponding Natal Lagna House |"));
        assertTrue(md3.contains("Chart Notes"));
        assertTrue(md3.contains("Research cohort: Physicians; notes & details"));
        // Verify Varga chart House (Whole Sign) row (sample_chart_1 has Kanya/6 Asc -> Mesha/1 is 8th, Simha/5 is 12th, Kanya/6 is 1st)
        assertTrue(md3.contains("| House (Whole Sign) | 8 | 9 | 10 | 11 | 12 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |"));

        // Verify 1-based House (1..12, Ascendant == 1, never 13)
        NodeList planetNodes = doc1.getElementsByTagName("Planet-Position");
        boolean foundAsc = false;
        for (int i = 0; i < planetNodes.getLength(); i++) {
            Element p = (Element) planetNodes.item(i);
            String planetName = p.getElementsByTagName("Planet").item(0).getTextContent().trim();
            String houseStr = p.getElementsByTagName("House").item(0).getTextContent().trim();
            int hNum = Integer.parseInt(houseStr);
            assertTrue("House must be 1..12, got " + hNum, hNum >= 1 && hNum <= 12);
            if ("As".equals(planetName) || "Asc".equals(planetName) || "Ascendant".equals(planetName)) {
                assertEquals(1, hNum);
                String navSign = p.getElementsByTagName("Navamsa-Sign").item(0).getTextContent().trim();
                String navDignity = p.getElementsByTagName("Navamsa-Dignity").item(0).getTextContent().trim();
                assertFalse("Ascendant Navamsa-Sign must be populated", navSign.isEmpty() || "—".equals(navSign));
                assertEquals("—", navDignity);
                foundAsc = true;
            }
        }
        assertTrue("Ascendant row must exist", foundAsc);

        // Verify 12 House-PAC nodes with SAV and 12 Chandra-House nodes with Natal-House
        NodeList housePacNodes = doc1.getElementsByTagName("House-PAC");
        assertEquals(12, housePacNodes.getLength());
        for (int i = 0; i < housePacNodes.getLength(); i++) {
            Element hp = (Element) housePacNodes.item(i);
            assertEquals(1, hp.getElementsByTagName("SAV").getLength());
        }
        NodeList chandraHouseNodes = doc1.getElementsByTagName("Chandra-House");
        assertEquals(12, chandraHouseNodes.getLength());
        for (int i = 0; i < chandraHouseNodes.getLength(); i++) {
            Element ch = (Element) chandraHouseNodes.item(i);
            assertEquals(1, ch.getElementsByTagName("Natal-House").getLength());
        }

        // Verify ISO dates on Major-Dasa and Sub-Dasa
        Element majorDasa = (Element) doc1.getElementsByTagName("Major-Dasa").item(0);
        assertTrue(majorDasa.getAttribute("startIso").matches("\\d{4}-\\d{2}-\\d{2}"));
        assertTrue(majorDasa.getAttribute("endIso").matches("\\d{4}-\\d{2}-\\d{2}"));
        Element subDasa = (Element) doc1.getElementsByTagName("Sub-Dasa").item(0);
        assertTrue(subDasa.getAttribute("startIso").matches("\\d{4}-\\d{2}-\\d{2}"));
        assertTrue(subDasa.getAttribute("endIso").matches("\\d{4}-\\d{2}-\\d{2}"));

        // Verify PDF was generated and non-empty
        assertTrue(Files.size(outDir.resolve("c1.pdf")) > 1000);
    }

    public void testErrorIsolationAndPartialFailureExitCode() throws Exception {
        Path dir = tempDir.resolve("mixed");
        Path outDir = tempDir.resolve("mixed_out");
        copySampleChart("sample_chart_1.ash", dir, "good.ash");
        Files.writeString(dir.resolve("corrupted.ash"), "NOT VALID XML OR LEGACY TEXT", StandardCharsets.UTF_8);

        CliResult res = runCli("", false, "--batch", "--format", "md,xml", "--out", outDir.toString(), dir.toString());
        assertEquals(1, res.exitCode);
        assertTrue(Files.exists(outDir.resolve("good.md")));
        assertTrue(Files.exists(outDir.resolve("good.xml")));
        assertFalse(Files.exists(outDir.resolve("corrupted.md")));
        assertFalse(Files.exists(outDir.resolve("corrupted.xml")));
        assertTrue(res.stderr.contains("FAILED: corrupted.ash"));
        assertTrue(res.stdout.contains("Succeeded: 1, Skipped: 0, Failed: 1"));
    }

    private static Document parseXml(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        return factory.newDocumentBuilder().parse(file);
    }
}
