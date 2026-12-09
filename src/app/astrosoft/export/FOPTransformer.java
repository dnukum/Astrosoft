/**
 * FOPUtil.java
 * Created On 2007, Jun 7, 2007 2:39:42 PM
 * @author E. Rajasekar
 */

package app.astrosoft.export;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.nio.file.Paths;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.events.EventListener;


public class FOPTransformer {

	private static final Logger log = Logger.getLogger(FOPTransformer.class.getName());

	private static final FopFactory fopFactory = FopFactory.newInstance(resolveBaseUri());

	private static URI resolveBaseUri() {
		try {
			URL root = FOPTransformer.class.getResource("/");
			if (root != null && "file".equals(root.getProtocol())) {
				return root.toURI();
			}
		} catch (Exception e) {
			log.fine("Falling back to working directory base URI for FopFactory: " + e.getMessage());
		}
		return Paths.get(".").toAbsolutePath().normalize().toUri();
	}

	public static void exportToPDF(String xmlFile, String xslFile, String pdfFile) {
		exportToPDF(xmlFile, xslFile, pdfFile, null);
	}

	public static void exportToPDF(String xmlFile, String xslFile, String pdfFile, EventListener listener) {
		log.fine("Template File: " + xslFile);
		File outFile = new File(pdfFile);
		try (OutputStream out = new BufferedOutputStream(new FileOutputStream(outFile))) {
			render(xmlFile, xslFile, MimeConstants.MIME_PDF, out, listener);
		} catch (Exception e) {
			if (outFile.exists()) {
				outFile.delete();
			}
			log.log(Level.SEVERE, "Exception Generating PDF using FOP ", e);
			throw new RuntimeException("Failed to generate PDF " + pdfFile + ": " + e.getMessage(), e);
		}
	}

	public static void exportToAreaTree(String xmlFile, String xslFile, OutputStream out, EventListener listener) {
		try {
			render(xmlFile, xslFile, MimeConstants.MIME_FOP_AREA_TREE, out, listener);
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception Generating Area Tree using FOP ", e);
			throw new RuntimeException("Failed to generate Area Tree: " + e.getMessage(), e);
		}
	}

	private static void render(String xmlFile, String xslFile, String mimeType, OutputStream out,
			EventListener listener) throws Exception {
		FOUserAgent userAgent = fopFactory.newFOUserAgent();
		if (listener != null) {
			userAgent.getEventBroadcaster().addEventListener(listener);
		}
		Fop fop = fopFactory.newFop(mimeType, userAgent, out);
		TransformerFactory factory = TransformerFactory.newInstance();
		Transformer transformer = (xslFile != null)
				? factory.newTransformer(new StreamSource(xslFile))
				: factory.newTransformer();
		Source src = new StreamSource(new File(xmlFile));
		Result res = new SAXResult(fop.getDefaultHandler());
		transformer.transform(src, res);
	}
}
