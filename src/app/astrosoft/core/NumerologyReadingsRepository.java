package app.astrosoft.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import app.astrosoft.beans.NumerologyReading;
import app.astrosoft.consts.NumerologyVerdict;
import app.astrosoft.consts.Planet;
import app.astrosoft.export.XMLHelper;

/**
 * Singleton repository loading bilingual (English and Tamil) numerology readings
 * from {@code /resources/NumerologyReadings.xml}.
 * <p>
 * The XML corpus is derived from the <i>எழுத்து</i> (Name Number) sections of all 9 chapters
 * of Pandit Sethuraman's <i>Athirsta Vignanam</i> (<i>அதிர்ஷ்ட விஞ்ஞானம்</i>) and contains:
 * <ul>
 *   <li><b>9 Planetary Ruler readings</b> ({@code 1..9}: Sun, Moon, Jupiter, Rahu, Mercury,
 *       Venus, Ketu, Saturn, Mars).</li>
 *   <li><b>106 Compound Number readings</b> ({@code 3..108}; Chapters 1 and 2 begin their
 *       compound tables at {@code 10} and {@code 11}, whereas Chapters 3–9 begin at {@code 3..9}).</li>
 * </ul>
 */
public final class NumerologyReadingsRepository {

	private static final Logger log = Logger.getLogger(NumerologyReadingsRepository.class.getName());
	private static final String RESOURCE_PATH = "/resources/NumerologyReadings.xml";
	private static final String FALLBACK_FILE_PATH = "resources/NumerologyReadings.xml";

	private static final NumerologyReadingsRepository INSTANCE = new NumerologyReadingsRepository();

	private final Map<Integer, NumerologyReading> rulerReadings;
	private final Map<Integer, NumerologyReading> compoundReadings;

	private NumerologyReadingsRepository() {
		Map<Integer, NumerologyReading> rulers = new LinkedHashMap<>();
		Map<Integer, NumerologyReading> compounds = new LinkedHashMap<>();
		loadReadings(rulers, compounds);
		this.rulerReadings = Collections.unmodifiableMap(rulers);
		this.compoundReadings = Collections.unmodifiableMap(compounds);
	}

	public static NumerologyReadingsRepository getInstance() {
		return INSTANCE;
	}

	public NumerologyReading getRulerReading(int rootNumber) {
		return rulerReadings.get(rootNumber);
	}

	public NumerologyReading getCompoundReading(int compoundNumber) {
		return compoundReadings.get(compoundNumber);
	}

	public Map<Integer, NumerologyReading> getAllRulerReadings() {
		return rulerReadings;
	}

	public Map<Integer, NumerologyReading> getAllCompoundReadings() {
		return compoundReadings;
	}

	private static void loadReadings(
			Map<Integer, NumerologyReading> rulers,
			Map<Integer, NumerologyReading> compounds) {
		Document doc = null;
		try (InputStream is = openResourceStream()) {
			if (is != null) {
				doc = XMLHelper.parseXML(is);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Failed to load NumerologyReadings.xml stream", e);
		}
		if (doc == null) {
			log.warning("NumerologyReadings.xml could not be parsed.");
			return;
		}

		NodeList rulerNodes = doc.getElementsByTagName("Ruler");
		for (int i = 0; i < rulerNodes.getLength(); i++) {
			Node node = rulerNodes.item(i);
			if (node instanceof Element el) {
				int number = Integer.parseInt(el.getAttribute("number").trim());
				Planet planet = Planet.ofNumeroNumber(number);
				String en = extractSummary(el, "en");
				String ta = extractSummary(el, "ta");
				rulers.put(number, new NumerologyReading(number, number, planet, null, en, ta));
			}
		}

		NodeList compoundNodes = doc.getElementsByTagName("Compound");
		for (int i = 0; i < compoundNodes.getLength(); i++) {
			Node node = compoundNodes.item(i);
			if (node instanceof Element el) {
				int number = Integer.parseInt(el.getAttribute("number").trim());
				int root = Integer.parseInt(el.getAttribute("root").trim());
				Planet planet = Planet.ofNumeroNumber(root);
				NumerologyVerdict verdict = parseVerdict(el.getAttribute("verdict"));
				String en = extractSummary(el, "en");
				String ta = extractSummary(el, "ta");
				compounds.put(number, new NumerologyReading(number, root, planet, verdict, en, ta));
			}
		}
		log.fine(() -> "Loaded " + rulers.size() + " ruler readings and " + compounds.size() + " compound readings.");
	}

	private static InputStream openResourceStream() {
		InputStream is = NumerologyReadingsRepository.class.getResourceAsStream(RESOURCE_PATH);
		if (is != null) {
			return is;
		}
		is = NumerologyReadingsRepository.class.getResourceAsStream("/NumerologyReadings.xml");
		if (is != null) {
			return is;
		}
		try {
			File f = new File(FALLBACK_FILE_PATH);
			if (f.exists()) {
				return new FileInputStream(f);
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	private static NumerologyVerdict parseVerdict(String raw) {
		if (raw == null || raw.isBlank()) {
			return NumerologyVerdict.MIXED;
		}
		try {
			return NumerologyVerdict.valueOf(raw.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			return NumerologyVerdict.MIXED;
		}
	}

	private static String extractSummary(Element parent, String langAttr) {
		NodeList summaries = parent.getElementsByTagName("Summary");
		for (int i = 0; i < summaries.getLength(); i++) {
			Node n = summaries.item(i);
			if (n instanceof Element sumEl && langAttr.equalsIgnoreCase(sumEl.getAttribute("lang"))) {
				return sumEl.getTextContent() != null ? sumEl.getTextContent().trim() : "";
			}
		}
		return "";
	}
}
