/**
 * FOPUtil.java
 * Created On 2007, Jun 7, 2007 2:39:42 PM
 * @author E. Rajasekar
 */

package app.astrosoft.export;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;


public class FOPTransformer {
	
	private static final Logger log = Logger.getLogger(FOPTransformer.class.getName());

	private static FopFactory fopFactory = FopFactory.newInstance();

	public static void exportToPDF(String xmlFile, String xslFile, String pdfFile){
		log.fine("Template File: " + xslFile);
		File outFile = new File(pdfFile);
		try (OutputStream out = new BufferedOutputStream(new FileOutputStream(outFile))) {
			Fop fop = fopFactory.newFop(MimeConstants.MIME_PDF, out);
			TransformerFactory factory = TransformerFactory.newInstance();
			Transformer transformer = factory.newTransformer(new StreamSource(xslFile));
			Source src = new StreamSource(new File(xmlFile));
			Result res = new SAXResult(fop.getDefaultHandler());
			transformer.transform(src, res);
		} catch (Exception e) {
			if (outFile.exists()) {
				outFile.delete();
			}
			log.log(Level.SEVERE, "Exception Generating PDF using FOP ", e);
			throw new RuntimeException("Failed to generate PDF " + pdfFile + ": " + e.getMessage(), e);
		}
	}
	
	public static void test(){
		exportToPDF("C:/AstroSoft/export/astrosoft.xml", "C:/AstroSoft/export/horoscope2pdf.xsl", "C:/AstroSoft/export/astrosoft.pdf");
	}
	
	public static void main(String[] args) {
		test();
	}
}
