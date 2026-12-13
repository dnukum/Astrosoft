package app.astrosoft.test;

import java.io.File;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileFilter;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

/**
 * Unit tests for FileOps.SearchableFileFilter and live File Name filtering.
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
        File ashFile = new File(tempDir, "sample_chart_1.ash");
        Assert.assertTrue(ashFile.createNewFile());
        File pdfFile = new File(tempDir, "sample_chart_1.pdf");
        Assert.assertTrue(pdfFile.createNewFile());

        Assert.assertTrue("Directories accepted when query empty", filter.accept(subDir));
        Assert.assertTrue("Matching extension accepted when query empty", filter.accept(ashFile));
        Assert.assertFalse("Non-matching extension rejected", filter.accept(pdfFile));
        Assert.assertEquals(AstrosoftFileFilter.HOROSCOPE_EXTN.getDescription(), filter.getDescription());
    }

    @Test
    public void testCaseInsensitiveSubstringMatchFiltersFilesAndDirectories() throws Exception {
        FileOps.SearchableFileFilter filter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.HOROSCOPE_EXTN);
        filter.setQuery("  RAJA  ");

        File matchingDir = new File(tempDir, "Raja_Family_Folder");
        File nonMatchingDir = new File(tempDir, "SubFolderWithoutMatch");
        Assert.assertTrue(matchingDir.mkdir());
        Assert.assertTrue(nonMatchingDir.mkdir());

        File raja1 = new File(tempDir, "Raja_Baby.ash");
        File raja2 = new File(tempDir, "Chart_Raja_Boy.ash");
        File other = new File(tempDir, "March8.ash");
        File rajaPdf = new File(tempDir, "Raja_Baby.pdf");
        Assert.assertTrue(raja1.createNewFile());
        Assert.assertTrue(raja2.createNewFile());
        Assert.assertTrue(other.createNewFile());
        Assert.assertTrue(rajaPdf.createNewFile());

        Assert.assertTrue("Matching directory accepted", filter.accept(matchingDir));
        Assert.assertFalse("Non-matching directory rejected", filter.accept(nonMatchingDir));
        Assert.assertTrue("Prefix match accepted", filter.accept(raja1));
        Assert.assertTrue("Middle substring match accepted", filter.accept(raja2));
        Assert.assertFalse("Non-matching filename rejected", filter.accept(other));
        Assert.assertFalse("Matching name with wrong extension rejected", filter.accept(rajaPdf));

        filter.setQuery("");
        Assert.assertTrue("Non-matching directory accepted once query cleared", filter.accept(nonMatchingDir));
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
    public void testFindFileNameFieldAndLiveFilterLifecycle() throws Exception {
        File subDir = new File(tempDir, "SubFolder");
        Assert.assertTrue(subDir.mkdir());

        SwingUtilities.invokeAndWait(() -> {
            JFileChooser chooser = new JFileChooser(tempDir);
            FileOps.SearchableFileFilter filter = new FileOps.SearchableFileFilter(AstrosoftFileFilter.HOROSCOPE_EXTN);
            chooser.setAcceptAllFileFilterUsed(false);
            chooser.addChoosableFileFilter(filter);
            chooser.setFileFilter(filter);

            JTextField directField = FileOps.findFileNameField(chooser);
            Assert.assertNotNull("JFileChooser should expose a File Name JTextField", directField);

            JTextField fileNameField = FileOps.installLiveFileNameFilter(chooser);
            Assert.assertSame(directField, fileNameField);
            Assert.assertNull("No EAST accessory should be installed", chooser.getAccessory());

            FileOps.applyFilterQuery(chooser, "raja");
            Assert.assertEquals("raja", filter.getQuery());

            Timer timer = (Timer) chooser.getClientProperty(FileOps.CLIENT_PROP_FILTER_TIMER);
            Assert.assertNotNull("Debounce timer should be stored on chooser", timer);

            Assert.assertFalse("Unfocused field simulates list selection", fileNameField.isFocusOwner());
            fileNameField.setText("Raja_Baby.ash");
            Assert.assertFalse("Programmatic setText must not start debounce timer", timer.isRunning());
            Assert.assertEquals("List selection must not overwrite active filter query", "raja", filter.getQuery());

            chooser.setCurrentDirectory(subDir);
            Assert.assertEquals("", fileNameField.getText());
            Assert.assertEquals("", filter.getQuery());
        });
    }

    @Test
    public void testOpenFileDialogReturnsNullInUnattendedMode() {
        String prev = System.getProperty("astrosoft.test.unattended");
        try {
            System.setProperty("astrosoft.test.unattended", "true");
            String result = FileOps.openFileDialog(null, FileOps.FileDialogMode.OPEN, AstrosoftFileFilter.HOROSCOPE_EXTN);
            Assert.assertNull("Unattended mode must return null without blocking", result);
        } finally {
            if (prev == null) {
                System.clearProperty("astrosoft.test.unattended");
            } else {
                System.setProperty("astrosoft.test.unattended", prev);
            }
        }
    }
}
