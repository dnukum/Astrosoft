package app.astrosoft.core.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import junit.framework.TestCase;
import app.astrosoft.export.AdbBatchExporter;
import app.astrosoft.export.AdbBatchExporter.AdbExportConfig;
import app.astrosoft.export.AdbBatchExporter.ExportSummary;

public class AdbBatchExporterTest extends TestCase {

    private Path tempDir;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        tempDir = Files.createTempDirectory("adb_export_test");
    }

    @Override
    protected void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {}
                    });
        }
        super.tearDown();
    }

    public void testUuidV5Deterministic() {
        UUID ns = AdbBatchExporter.NAMESPACE_DNS;
        UUID id1 = AdbBatchExporter.generateUuidV5(ns, "adb:33");
        UUID id2 = AdbBatchExporter.generateUuidV5(ns, "adb:33");
        UUID idDifferent = AdbBatchExporter.generateUuidV5(ns, "adb:34");

        assertNotNull(id1);
        assertEquals("UUIDv5 must be 100% deterministic", id1, id2);
        assertFalse("Different ADB IDs must have distinct UUIDs", id1.equals(idDifferent));
        assertEquals("Version must be 5", 5, id1.version());
        assertEquals("Variant must be 2 (RFC 4122)", 2, id1.variant());
    }

    public void testCoordinatesParsing() {
        // Standard 2-digit minutes
        assertEquals(48.8666666, AdbBatchExporter.parseLatitude("48n52"), 0.0001);
        assertEquals(-33.8666666, AdbBatchExporter.parseLatitude("33s52"), 0.0001);
        assertEquals(2.3333333, AdbBatchExporter.parseLongitude("2e20"), 0.0001);
        assertEquals(-90.2000000, AdbBatchExporter.parseLongitude("90w12"), 0.0001);

        // 4-digit minutes and seconds (mmss)
        assertEquals(48.8411111, AdbBatchExporter.parseLatitude("48n5028"), 0.0001);
        assertEquals(2.3880555, AdbBatchExporter.parseLongitude("2e2317"), 0.0001);
        assertEquals(-9.6658333, AdbBatchExporter.parseLatitude("9s3957"), 0.0001);
        assertEquals(-118.3808333, AdbBatchExporter.parseLongitude("118w2251"), 0.0001);

        // 1-digit zero
        assertEquals(50.0, AdbBatchExporter.parseLatitude("50n0"), 0.0001);
        assertEquals(0.0, AdbBatchExporter.parseLongitude("0e0"), 0.0001);

        // Out-of-bounds or invalid
        assertNull(AdbBatchExporter.parseLatitude("invalid"));
        assertNull(AdbBatchExporter.parseLongitude(""));
        assertNull(AdbBatchExporter.parseLatitude("95n00"));
        assertNull(AdbBatchExporter.parseLongitude("185e00"));
    }

    public void testTagNormalization() {
        assertEquals("Vocation/Medical/Physician", AdbBatchExporter.normalizeTag("Vocation : Medical : Physician"));
        assertEquals("Notable/Awards/Nobel_Prize", AdbBatchExporter.normalizeTag("Notable : Awards : Nobel_Prize"));
        assertEquals("Diagnoses/Major Diseases/Cancer", AdbBatchExporter.normalizeTag("Diagnoses : Major Diseases : Cancer"));
        assertEquals("Family/Childhood/Family traumatic event", AdbBatchExporter.normalizeTag("Family : Childhood : Family traumatic event"));
    }

    public void testBatchExportWithMockAdbXml() throws Exception {
        String mockAdbXml = """
                <?xml version="1.0" encoding="utf-8"?>
                <astrodatabank>
                  <!-- Record 1: Valid AA Natal chart -->
                  <adb_entry adb_id="33">
                    <public_data>
                      <name>Charcot, Jean-Martin</name>
                      <sflname>Jean-Martin Charcot</sflname>
                      <gender csex="m">M</gender>
                      <roddenrating rrc="1">AA</roddenrating>
                      <datatype sdatatype="Public Figure" dtc="1" />
                      <bdata>
                        <sbdate ccalendar="g" iyear="1825" imonth="11" iday="29">1825/11/29</sbdate>
                        <sbtime sbtime_ampm="7:00 PM" ctimetype="l" jd_ut="2387960.285185" sznabbr="LMT">19:00</sbtime>
                        <place slati="48n52" slong="2e20">Paris</place>
                        <country sctr="FR">France</country>
                      </bdata>
                    </public_data>
                    <text_data>
                      <shortbiography>Pioneer neurologist.</shortbiography>
                      <adb_link>https://www.astro.com/astro-databank/Charcot,_Jean-Martin</adb_link>
                      <sourcenotes>BC in hand.</sourcenotes>
                    </text_data>
                    <research_data>
                      <categories count="1">
                        <category cat_id="469" adb_id="33">Vocation : Medical : Physician</category>
                      </categories>
                      <events count="1">
                        <event sevcode="Death, Cause unspecified" evnotes="Age 67">
                          <event_data>
                            <sbdate ccalendar="g" iyear="1893" imonth="08" iday="16">1893/08/16</sbdate>
                          </event_data>
                        </event>
                      </events>
                    </research_data>
                  </adb_entry>

                  <!-- Record 2: Non-AA rating (should be filtered out) -->
                  <adb_entry adb_id="999">
                    <public_data>
                      <name>Filtered, Non-AA</name>
                      <roddenrating rrc="2">A</roddenrating>
                      <bdata>
                        <sbdate ccalendar="g" iyear="1950" imonth="5" iday="10">1950/05/10</sbdate>
                        <sbtime jd_ut="2433411.5">12:00</sbtime>
                        <place slati="40n00" slong="70w00">Place</place>
                      </bdata>
                    </public_data>
                  </adb_entry>

                  <!-- Record 3: Pre-1800 (should be filtered out) -->
                  <adb_entry adb_id="888">
                    <public_data>
                      <name>Historical, Pre-1800</name>
                      <roddenrating rrc="1">AA</roddenrating>
                      <bdata>
                        <sbdate ccalendar="g" iyear="1750" imonth="5" iday="10">1750/05/10</sbdate>
                        <sbtime jd_ut="2360392.5">12:00</sbtime>
                        <place slati="40n00" slong="70w00">Place</place>
                      </bdata>
                    </public_data>
                  </adb_entry>
                </astrodatabank>
                """;

        Path inputXml = tempDir.resolve("mock_adb.xml");
        Files.writeString(inputXml, mockAdbXml);

        Path outputDir = tempDir.resolve("output");
        AdbExportConfig config = new AdbExportConfig(inputXml, outputDir, false, 1800, 2200, 1000, 0);

        AdbBatchExporter exporter = new AdbBatchExporter();
        ExportSummary summary = exporter.runExport(config, null);

        assertEquals(3, summary.totalScanned());
        assertEquals(1, summary.filteredNonAa());
        assertEquals(1, summary.filteredPre1800());
        assertEquals(1, summary.eligibleCount());
        assertEquals(1, summary.succeeded());
        assertEquals(0, summary.failed());

        // Verify sharding subfolder "00" was created
        Path shard00 = outputDir.resolve("00");
        assertTrue(Files.exists(shard00));

        Path exportedXml = shard00.resolve("ADB_33_Jean-Martin_Charcot.xml");
        assertTrue("Exported file must exist", Files.exists(exportedXml));

        String content = Files.readString(exportedXml);
        assertTrue("Must contain Astrosoft root tag", content.contains("<Astrosoft"));
        assertTrue("Must contain Horoscope tag with ChartId", content.contains("<Horoscope"));
        assertTrue("Must contain Name", content.contains("<Information Name=\"Name\">Jean-Martin Charcot</Information>"));
        assertTrue("Must contain Lahiri ayanamsa", content.contains("<Information Name=\"Ayanamsa Name\">Lahiri</Information>"));
        assertTrue("Must contain Chart Type Natal", content.contains("<Information Name=\"Chart Type\">Natal</Information>"));
        assertTrue("Must contain Country France", content.contains("<Information Name=\"Country\">France</Information>"));
        assertTrue("Must contain External URL", content.contains("<Information Name=\"External URL\">https://www.astro.com/astro-databank/Charcot,_Jean-Martin</Information>"));
        assertTrue("Must contain Source File adb:33", content.contains("<Information Name=\"Source File\">adb:33</Information>"));
        assertTrue("Must contain Planetary-Position", content.contains("<Planetary-Position>"));
        assertTrue("Must contain House-Analysis", content.contains("<House-Analysis>"));
        assertTrue("Must contain Varga-Chart", content.contains("<Varga-Chart>"));
        assertTrue("Must contain Ashtavargas", content.contains("<Ashtavargas>"));
        assertTrue("Must contain Vimshottari-Dasas", content.contains("<Vimshottari-Dasas>"));
        assertTrue("Must contain Chart-Notes", content.contains("<Chart-Notes>"));
        assertTrue("Must contain Chart-Tags", content.contains("<Chart-Tags>"));
        assertTrue("Must contain Tag", content.contains("<Tag>Vocation/Medical/Physician</Tag>"));
        assertTrue("Must contain Chart-Events", content.contains("<Chart-Events>"));
        assertTrue("Must contain Event", content.contains("<Event type=\"Death\" date=\"1893-08-16\" precision=\"day\">Age 67</Event>"));

        // Verify export_summary.txt was created
        Path summaryFile = outputDir.resolve("export_summary.txt");
        assertTrue("export_summary.txt must exist", Files.exists(summaryFile));
        String summaryText = Files.readString(summaryFile);
        assertTrue(summaryText.contains("Total ADB records scanned:         3"));
        assertTrue(summaryText.contains("Successfully exported (XML):       1"));
    }
}
