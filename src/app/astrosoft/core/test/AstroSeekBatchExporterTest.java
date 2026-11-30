package app.astrosoft.core.test;

import junit.framework.TestCase;
import app.astrosoft.consts.Sex;
import app.astrosoft.export.AstroSeekBatchExporter;
import app.astrosoft.export.AstroSeekBatchExporter.ExistingChart;
import app.astrosoft.export.AstroSeekBatchExporter.MatchKind;
import app.astrosoft.export.AstroSeekBatchExporter.SeekRecord;

public class AstroSeekBatchExporterTest extends TestCase {

    private static final String JSON_CRLF = "{_x000D_\n  \"StdTime\": \"19:55 26/06/1954 +01:00\",_x000D_\n"
            + "  \"Location\": {_x000D_\n    \"Name\": \"Sample Town, Sample Region, Italia\",_x000D_\n"
            + "    \"Longitude\": -3.188,_x000D_\n    \"Latitude\": 55.95_x000D_\n  }_x000D_\n}";

    public void testParseRowWithOoxmlEscapesAndLmtOffset() {
        SeekRecord r = AstroSeekBatchExporter.parseRow("SamplePerson1954", JSON_CRLF, "Male", "Sample Person", "{'rodden': 'AA'}");
        assertEquals("Sample Person", r.name());
        assertEquals(Sex.Male, r.sex());
        assertEquals("AA", r.rodden());
        assertEquals(1954, r.year());
        assertEquals(6, r.month());
        assertEquals(26, r.day());
        assertEquals(19, r.hour());
        assertEquals(55, r.minute());
        assertEquals(3_600_000, r.offsetMillis());
        assertEquals("Sample Town, Sample Region", r.placeName());
        assertEquals("Italy", r.countryName());
        assertEquals(55.95, r.latitude(), 1e-9);
        assertEquals(-3.188, r.longitude(), 1e-9);

        String lmt = "{\"StdTime\": \"06:00 06/02/1880 -04:56\", \"Location\": {\"Name\": \"Sample City, United States\", \"Longitude\": -74.0, \"Latitude\": 40.7}}";
        SeekRecord r2 = AstroSeekBatchExporter.parseRow("SampleChart2", lmt, "Female", "Sample Two", "{'rodden': 'AA'}");
        assertEquals(-(4 * 60 + 56) * 60_000, r2.offsetMillis());
        assertEquals(Sex.Female, r2.sex());
    }

    public void testPlaceholderAndInvalidRowsRejected() {
        String placeholder = "{\"StdTime\": \"00:00 01/01/2000 +08:00\", \"Location\": {\"Name\": \"Empty\", \"Longitude\": 101.0, \"Latitude\": 4.59}}";
        assertRejected(placeholder, "placeholder location");
        String badDate = "{\"StdTime\": \"10:00 31/02/1950 +00:00\", \"Location\": {\"Name\": \"Sample, France\", \"Longitude\": 2.0, \"Latitude\": 48.0}}";
        assertRejected(badDate, "invalid birth date");
        String noCoords = "{\"StdTime\": \"10:00 01/02/1950 +00:00\", \"Location\": {\"Name\": \"Sample, France\"}}";
        assertRejected(noCoords, "missing/invalid coordinates");
    }

    private static void assertRejected(String json, String reasonPrefix) {
        try {
            AstroSeekBatchExporter.parseRow("SampleKey", json, "Male", "Sample Name", "{'rodden': 'AA'}");
            fail("Expected rejection: " + reasonPrefix);
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith(reasonPrefix));
        }
    }

    public void testMacRomanMojibakeRepair() {
        assertEquals("Fran\u00e7ois Sample", AstroSeekBatchExporter.fixMacRomanMojibake("Fran\u221a\u00dfois Sample"));
        assertEquals("Plain Name", AstroSeekBatchExporter.fixMacRomanMojibake("Plain Name"));
        assertEquals("Ren\u00e9", AstroSeekBatchExporter.fixMacRomanMojibake("Ren\u00e9"));
    }

    public void testDedupeMatchKinds() {
        SeekRecord r = AstroSeekBatchExporter.parseRow("SamplePerson1954", JSON_CRLF, "Male", "Sample A. Person", "{'rodden': 'AA'}");
        long minute = java.time.OffsetDateTime.parse("1954-06-26T19:55:00+01:00").toEpochSecond() / 60;
        java.time.LocalDate date = java.time.LocalDate.of(1954, 6, 26);

        assertEquals(MatchKind.EXACT, AstroSeekBatchExporter.matchKind(r,
                new ExistingChart("adb:1", "Sample Person", date, minute + 2, 55.9, -3.2)));
        assertEquals("same person, sources disagree on zone offset", MatchKind.DATA_DIFFERS, AstroSeekBatchExporter.matchKind(r,
                new ExistingChart("adb:2", "Sample Person", date, minute + 60, 55.95, -3.188)));
        assertEquals("same person, different place", MatchKind.DATA_DIFFERS, AstroSeekBatchExporter.matchKind(r,
                new ExistingChart("adb:3", "Sample Person", date, minute, 48.0, 2.0)));
        assertEquals("different person, same moment", MatchKind.NONE, AstroSeekBatchExporter.matchKind(r,
                new ExistingChart("adb:4", "Other Twin Person", date, minute, 55.95, -3.188)));
        assertEquals("same name, different date", MatchKind.NONE, AstroSeekBatchExporter.matchKind(r,
                new ExistingChart("adb:5", "Sample Person", date.plusDays(1), minute + 1440, 55.95, -3.188)));
    }

    public void testChartIdDeterministicAndNamespaced() {
        String a = AstroSeekBatchExporter.chartIdFor("SamplePerson1954");
        assertEquals(a, AstroSeekBatchExporter.chartIdFor("SamplePerson1954"));
        assertFalse(a.equals(AstroSeekBatchExporter.chartIdFor("SamplePerson1955")));
        assertEquals(5, java.util.UUID.fromString(a).version());
    }
}
