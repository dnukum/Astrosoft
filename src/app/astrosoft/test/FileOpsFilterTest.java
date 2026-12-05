package app.astrosoft.test;

import java.io.File;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.JTextField;
import javax.swing.filechooser.FileFilter;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

/**
 * Unit tests for FileOps.SearchableFileFilter live partial-filename filtering.
 */
public class FileOpsFilterTest {

    private File tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("fileops_filter_test_").toFile();
    }

    @After
    public void tearDown() {
        deleteRecursively(tempDir);
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        File[] children = f.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        f.delete();
    }

    @Test
    public void testEmptyQueryDelegatesToUnderlyingFilter() throws Exception {
        FileOps.SearchableFileFilter filter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.HOROSCOPE_EXTN);

        File subDir = new File(tempDir, "Research");
        Assert.assertTrue(subDir.mkdir());
        File ashFile = new File(tempDir, "Suren_Malaysia.ash");
        Assert.assertTrue(ashFile.createNewFile());
        File pdfFile = new File(tempDir, "Suren_Malaysia.pdf");
        Assert.assertTrue(pdfFile.createNewFile());

        Assert.assertTrue("Directories must always be accepted", filter.accept(subDir));
        Assert.assertTrue("Matching extension accepted when query empty", filter.accept(ashFile));
        Assert.assertFalse("Non-matching extension rejected", filter.accept(pdfFile));
        Assert.assertEquals(AstrosoftFileFilter.HOROSCOPE_EXTN.getDescription(), filter.getDescription());
    }

    @Test
    public void testCaseInsensitiveSubstringMatchAndDirectoryPassThrough() throws Exception {
        FileOps.SearchableFileFilter filter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.HOROSCOPE_EXTN);
        filter.setQuery("  RAJA  ");

        File subDir = new File(tempDir, "SubFolderWithoutMatch");
        Assert.assertTrue(subDir.mkdir());
        File raja1 = new File(tempDir, "Raja_Baby.ash");
        File raja2 = new File(tempDir, "Chart_Raja_Boy.ash");
        File other = new File(tempDir, "March8.ash");
        File rajaPdf = new File(tempDir, "Raja_Baby.pdf");
        Assert.assertTrue(raja1.createNewFile());
        Assert.assertTrue(raja2.createNewFile());
        Assert.assertTrue(other.createNewFile());
        Assert.assertTrue(rajaPdf.createNewFile());

        Assert.assertTrue("Directories stay visible regardless of filter query", filter.accept(subDir));
        Assert.assertTrue("Prefix match accepted", filter.accept(raja1));
        Assert.assertTrue("Middle substring match accepted", filter.accept(raja2));
        Assert.assertFalse("Non-matching filename rejected", filter.accept(other));
        Assert.assertFalse("Matching name with wrong extension rejected", filter.accept(rajaPdf));
    }

    @Test
    public void testAllFilesAndNormalizeSelectedFileUnwrapping() throws Exception {
        FileOps.SearchableFileFilter allFilter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.ALL_FILES);
        allFilter.setQuery("notes");

        File notes = new File(tempDir, "My_Notes.txt");
        File other = new File(tempDir, "Chart.ash");
        Assert.assertTrue(notes.createNewFile());
        Assert.assertTrue(other.createNewFile());

        Assert.assertTrue(allFilter.accept(notes));
        Assert.assertFalse(allFilter.accept(other));

        FileOps.SearchableFileFilter ashFilter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.HOROSCOPE_EXTN);
        FileFilter[] choosable = new FileFilter[] { ashFilter };
        Assert.assertEquals("/tmp/sample.ash",
                FileOps.normalizeSelectedFile("/tmp/sample", ashFilter, choosable));
        Assert.assertEquals("/tmp/sample.ash",
                FileOps.normalizeSelectedFile("/tmp/sample.ash", ashFilter, choosable));
    }

    @Test
    public void testFindFileNameFieldOnJFileChooser() throws Exception {
        JFileChooser chooser = new JFileChooser(tempDir);
        JTextField fileNameField = FileOps.findFileNameField(chooser);
        Assert.assertNotNull("JFileChooser should expose a File Name JTextField", fileNameField);
    }
}
