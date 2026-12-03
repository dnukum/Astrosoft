package app.astrosoft.core.test;

import java.io.File;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import junit.framework.TestCase;

import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.beans.Place;
import app.astrosoft.consts.Nakshathra;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.BalamFilterMode;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.ui.view.MyMuhurtaView;

public class MuhurtaDocumentTest extends TestCase {

    private static Place chennai() {
        return new Place("Chennai", "Tamil Nadu", "India", 13.08, 80.27, "Asia/Kolkata");
    }

    private static Date sampleDate() {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"));
        cal.set(2026, Calendar.DECEMBER, 14, 9, 30, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    public void testAsmSaveAndReloadPreservesEventRule() {
        File outFile = new File("tests/charts/test_muhurta_event_rule.asm");
        outFile.getParentFile().mkdirs();
        try {
            Date dt = sampleDate();
            MuhurtaProfile p1 = new MuhurtaProfile("Sample Person", Rasi.Mesha, Nakshathra.Ashwini);
            MuhurtaDocument doc = new MuhurtaDocument("Muhurta", dt, dt, chennai(), p1, null);
            doc.setEventRule(BalamFilterMode.BUSINESS_DECISIONS);
            doc.saveToFile(outFile.getPath());

            MuhurtaDocument loaded = MuhurtaDocument.createFromFile(outFile.getPath());
            assertNotNull("Reloaded .asm document should not be null", loaded);
            assertEquals("Reloaded .asm document must preserve Event Rule",
                BalamFilterMode.BUSINESS_DECISIONS, loaded.getEventRule());
        } finally {
            outFile.delete();
        }
    }

    public void testLegacyAsmWithoutEventRuleDefaultsToNone() {
        File outFile = new File("tests/charts/test_muhurta_legacy_no_rule.asm");
        outFile.getParentFile().mkdirs();
        try {
            Date dt = sampleDate();
            MuhurtaProfile p1 = new MuhurtaProfile("Sample Person", Rasi.Mesha, Nakshathra.Ashwini);
            MuhurtaDocument doc = new MuhurtaDocument("Muhurta", dt, dt, chennai(), p1, null);
            doc.saveToFile(outFile.getPath());

            MuhurtaDocument loaded = MuhurtaDocument.createFromFile(outFile.getPath());
            assertNotNull(loaded);
            assertEquals(BalamFilterMode.NONE, loaded.getEventRule());
        } finally {
            outFile.delete();
        }
    }

    public void testMyMuhurtaViewLoadAndGetDocumentRoundTripsEventRule() {
        Date dt = sampleDate();
        MuhurtaProfile p1 = new MuhurtaProfile("Sample Person", Rasi.Mesha, Nakshathra.Ashwini);
        MyMuhurtaView view = new MyMuhurtaView(new java.awt.Point(0, 0), p1);

        MuhurtaDocument doc = new MuhurtaDocument("Muhurta", dt, dt, chennai(), p1, null);
        doc.setEventRule(BalamFilterMode.MARRIAGE);
        view.loadDocument(doc);

        assertEquals("MyMuhurtaView.getDocument() must retain loaded Event Rule",
            BalamFilterMode.MARRIAGE, view.getDocument().getEventRule());

        javax.swing.JButton showBalamBtn = findButton(view, "Show Balam Calendar");
        assertNotNull("Show Balam Calendar button must exist", showBalamBtn);
        showBalamBtn.doClick();

        assertNotNull(view.getBalamPanel());
        assertEquals("BalamCalendarPanel filterCombo must reflect loaded Event Rule",
            BalamFilterMode.MARRIAGE, view.getBalamPanel().getFilterCombo().getSelectedItem());

        view.getBalamPanel().getFilterCombo().setSelectedItem(BalamFilterMode.JOB_INTERVIEW);
        assertEquals("Changing Event Rule in UI must sync back to MuhurtaDocument",
            BalamFilterMode.JOB_INTERVIEW, view.getDocument().getEventRule());
    }

    public void testNewAndOldModeTogglePreservesEventRuleAndSwapsFlyout() {
        Date dt = sampleDate();
        MuhurtaProfile p1 = new MuhurtaProfile("Sample Person", Rasi.Mesha, Nakshathra.Ashwini);
        MyMuhurtaView view = new MyMuhurtaView(new java.awt.Point(0, 0), p1);

        MuhurtaDocument doc = new MuhurtaDocument("Muhurta", dt, dt, chennai(), p1, null);
        doc.setEventRule(BalamFilterMode.BUSINESS_DECISIONS);
        view.loadDocument(doc);

        javax.swing.JButton showBalamBtn = findButton(view, "Show Balam Calendar");
        assertNotNull(showBalamBtn);
        showBalamBtn.doClick();
        assertNotNull("New mode should use BalamCalendarPanel", view.getBalamPanel());

        javax.swing.JButton oldBtn = findButton(view, "Old");
        javax.swing.JButton newBtn = findButton(view, "New");
        assertNotNull("Old mode button must exist", oldBtn);
        assertNotNull("New mode button must exist", newBtn);

        oldBtn.doClick();
        assertNull("Old mode should swap out New BalamCalendarPanel", view.getBalamPanel());
        assertEquals("Event Rule must remain preserved on document while in Old mode",
            BalamFilterMode.BUSINESS_DECISIONS, view.getDocument().getEventRule());

        newBtn.doClick();
        assertNotNull("Switching back to New mode must restore BalamCalendarPanel", view.getBalamPanel());
        assertEquals("Restored New BalamCalendarPanel must keep Event Rule",
            BalamFilterMode.BUSINESS_DECISIONS, view.getBalamPanel().getFilterCombo().getSelectedItem());
    }

    private static javax.swing.JButton findButton(java.awt.Container root, String text) {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof javax.swing.JButton && text.equals(((javax.swing.JButton) c).getText())) {
                return (javax.swing.JButton) c;
            }
            if (c instanceof java.awt.Container) {
                javax.swing.JButton found = findButton((java.awt.Container) c, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
