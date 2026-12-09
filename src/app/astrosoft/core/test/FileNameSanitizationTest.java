package app.astrosoft.core.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Calendar;

import org.junit.Test;

import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Sex;
import app.astrosoft.core.Compatibility;
import app.astrosoft.core.Horoscope;
import app.astrosoft.util.FileOps;

public class FileNameSanitizationTest {

	@Test
	public void testSanitizeFileNameReplacesColonAndReservedChars() {
		assertEquals("CS-Vehicle-Dec20-2026", FileOps.sanitizeFileName("CS:Vehicle-Dec20-2026"));
		assertEquals("CaseStudy-101-Chart", FileOps.sanitizeFileName("CaseStudy:101/Chart"));
		assertEquals("A-B-C-D-E-F-G", FileOps.sanitizeFileName("A\\B*C?D\"E<F>G"));
		assertEquals("A-B", FileOps.sanitizeFileName("A|B"));
	}

	@Test
	public void testSanitizeFilePathPreservesDirectoryAndSanitizesBasename() {
		String input = "/tmp/00-CaseStudies/CS:Vehicle-Dec20-2026.ash";
		String expected = new File("/tmp/00-CaseStudies", "CS-Vehicle-Dec20-2026.ash").getPath();
		assertEquals(expected, FileOps.sanitizeFilePath(input));
	}

	@Test
	public void testHoroscopeCreateDocumentNameSanitizesColon() {
		BirthData bd = new BirthData("CS:Sample_Chart_1", Sex.Male, Calendar.getInstance(), Place.getDefault());
		Horoscope h = new Horoscope(bd);
		String docPath = h.createDocumentName();
		String fileName = new File(docPath).getName();
		assertFalse("Filename must not contain colon: " + fileName, fileName.contains(":"));
		assertTrue("Expected sanitized filename, got: " + fileName,
				fileName.equals("CS-Sample_Chart_1_Horoscope.pdf"));
	}

	@Test
	public void testCompatibilityCreateDocumentNameSanitizesColon() {
		BirthData boy = new BirthData("CS:Boy_1", Sex.Male, Calendar.getInstance(), Place.getDefault());
		BirthData girl = new BirthData("CS:Girl_1", Sex.Female, Calendar.getInstance(), Place.getDefault());
		Compatibility c = new Compatibility(new Horoscope(boy), new Horoscope(girl));
		String fileName = new File(c.createDocumentName("MarriageMatch")).getName();
		assertFalse("Filename must not contain colon: " + fileName, fileName.contains(":"));
		assertEquals("CS-Boy_1_CS-Girl_1__MarriageMatch.pdf", fileName);
	}
}
