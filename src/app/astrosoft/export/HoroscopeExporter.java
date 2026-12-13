/**
 * HoroscopeExporter.java
 * Created On 2007, Jun 12, 2007 12:51:36 PM
 * @author E. Rajasekar
 */

package app.astrosoft.export;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.events.Attribute;

import app.astrosoft.beans.AshtaVargaChartData;
import app.astrosoft.beans.BirthData;
import app.astrosoft.beans.ChartEvent;
import app.astrosoft.beans.HousePACData;
import app.astrosoft.beans.HousePosition;
import app.astrosoft.beans.Place;
import app.astrosoft.beans.PlanetCharacter;
import app.astrosoft.beans.PlanetChartData;
import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.AshtavargaName;
import app.astrosoft.consts.AstroConsts;
import app.astrosoft.consts.AstrosoftTableColumn;
import app.astrosoft.consts.Ayanamsa;
import app.astrosoft.consts.Dignity;
import app.astrosoft.consts.FunctionalRole;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.consts.SignRelationship;
import app.astrosoft.consts.Varga;
import app.astrosoft.consts.XmlConsts;
import app.astrosoft.core.Ashtavarga;
import app.astrosoft.core.Dasa;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.HousePACCalculator;
import app.astrosoft.core.PlanetStatusCalculator;
import app.astrosoft.core.ShadBala;
import app.astrosoft.core.Vimshottari;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.table.ColumnMetaData;
import app.astrosoft.ui.table.TableData;
import app.astrosoft.ui.table.TableDataFactory;
import app.astrosoft.ui.table.TableRowData;
import app.astrosoft.util.AstroUtil;


/**
 * HoroscopeExporter exports Horoscope as XML data. 
 * This class is designed based on visitor pattern.
 * This class implements Exporter ( Visitor ) interface.
 * Each class that needs to be exported implements Exportable interface. 
 * 
 * This class implements Exporter interface and visit() method
 * writes passed object to xml.
 * 
 * @author Raja
 *
 */
public class HoroscopeExporter extends AbstractExporter {
	
	private static final Logger log = Logger.getLogger(HoroscopeExporter.class.getName());
	
	public HoroscopeExporter(String file) {
		
		super(file);
	}
	
	public void export(AshtaVargaChartData ashtavargaChart) {
		
		try {
			
			xmlWriter.add(xmlef.createStartElement(XmlConsts.ASHTVARGA_CHART_TAG, null,null));
			
			xmlWriter.add(xmlef.createAttribute(XmlConsts.Name, ashtavargaChart.getChartName()));
			
			EnumMap<Rasi, Integer> varga = ashtavargaChart.getVarga();
			
			for(Rasi rasi : varga.keySet()){
				
				xmlWriter.add(xmlef.createStartElement(XmlConsts.ASHTVARGA_HOUSE_TAG, null,null));
				
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Number, String.valueOf(rasi.ordinal()+1)));
				
				xmlWriter.add(xmlef.createCharacters(varga.get(rasi).toString()));
				
				xmlWriter.add(xmlef.createEndElement(XmlConsts.ASHTVARGA_HOUSE_TAG, null));
				
			}
			
			xmlWriter.add(xmlef.createEndElement(XmlConsts.ASHTVARGA_CHART_TAG, null));
			
		}catch(Exception e){
			log.log(Level.SEVERE, "Exception in writing chart xml ", e);
		}
		
	}
	
	public void export(PlanetaryInfo planetaryInfo) {
		
		exportTableData(planetaryInfo.getPlanateryInfoTableData(), planetaryInfo.getPlanateryInfoColumnMetaData(), XmlConsts.PLANETARY_POS_TAG, XmlConsts.PLANET_POS_TAG);
	}

	private void exportHoroscopeInfo(Horoscope horoscope, String chartId) {
		try {
			xmlWriter.add(xmlef.createStartElement(XmlConsts.HOROSCOPE_INFO_TAG, null, null));

			TableData<? extends TableRowData> data = horoscope.getInfoTableData();
			for (int i = 0; i < data.getRowCount(); i++) {
				TableRowData row = data.getRow(i);
				writeInfoRow(
						row.getColumnData(AstrosoftTableColumn.Key).toString(),
						row.getColumnData(AstrosoftTableColumn.Value).toString()
				);
			}

			BirthData bd = horoscope.getBirthData();
			Place place = (bd != null) ? bd.getBirthPlace() : null;

			writeInfoRow("Chart ID", chartId);
			String birthIso = (bd != null && bd.getIsoDateTimeOverride() != null && !bd.getIsoDateTimeOverride().trim().isEmpty())
					? bd.getIsoDateTimeOverride().trim() : formatBirthDateTimeIso(bd);
			writeInfoRow("Birth DateTime ISO", birthIso);
			String ayanamsaName = AstroSoft.getPreferences().getAyanamsa().ayaName();
			if ("Lahari".equalsIgnoreCase(ayanamsaName)) {
				ayanamsaName = "Lahiri";
			}
			writeInfoRow("Ayanamsa Name", ayanamsaName);
			writeInfoRow("Rahu Node", AstroSoft.getPreferences().getRahuNode().nodeName());
			writeInfoRow("Sex", (bd != null && bd.sex() != null) ? bd.sex().toString() : "—");
			if (place != null && place.country() != null && !place.country().trim().isEmpty()) {
				writeInfoRow("Country", place.country().trim());
			}
			writeInfoRow("Latitude", (place != null) ? String.format(Locale.US, "%.6f", place.latitude()) : "—");
			writeInfoRow("Longitude", (place != null) ? String.format(Locale.US, "%.6f", place.longitude()) : "—");
			writeInfoRow("TimeZone", (place != null && place.astrosoftTimeZone() != null && place.astrosoftTimeZone().id() != null)
					? place.astrosoftTimeZone().id() : "—");
			String chartType = (bd != null && bd.getChartType() != null && !bd.getChartType().trim().isEmpty())
					? bd.getChartType().trim() : "Natal";
			writeInfoRow("Chart Type", chartType);
			if (bd != null && bd.getExternalUrl() != null && !bd.getExternalUrl().trim().isEmpty()) {
				writeInfoRow("External URL", bd.getExternalUrl().trim());
			}
			String sourceFile = (bd != null && bd.getSourceFile() != null && !bd.getSourceFile().trim().isEmpty())
					? bd.getSourceFile().trim() : horoscope.getFilePath();
			if (sourceFile != null && !sourceFile.trim().isEmpty()) {
				writeInfoRow("Source File", sourceFile.trim());
			}
			writeInfoRow("House System", "Whole Sign (Rasi)");
			writeInfoRow("Chart Grid Convention", "South Indian (12-Sign Clockwise)");
			Rasi moonRasi = resolveMoonRasi(horoscope);
			writeInfoRow("Chandra Lagna", moonRasi != null ? moonRasi.toString() : "—");
			writeInfoRow("Chandra Lagna Lord", (moonRasi != null && moonRasi.lord() != null) ? moonRasi.lord().toString() : "—");

			xmlWriter.add(xmlef.createEndElement(XmlConsts.HOROSCOPE_INFO_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing horoscope information xml", e);
			throw new RuntimeException("Failed to write horoscope information XML: " + e.getMessage(), e);
		}
	}

	private static String formatBirthDateTimeIso(BirthData bd) {
		if (bd == null) {
			return "—";
		}
		int offsetMillis = 0;
		Place place = bd.getBirthPlace();
		if (place != null && place.astrosoftTimeZone() != null && place.astrosoftTimeZone().getTimeZone() != null
				&& bd.birthDay() != null) {
			offsetMillis = place.astrosoftTimeZone().getTimeZone().getOffset(bd.birthDay().getTimeInMillis());
		}
		int totalMinutes = offsetMillis / 60_000;
		String sign = (totalMinutes >= 0) ? "+" : "-";
		int absMinutes = Math.abs(totalMinutes);
		int offHours = absMinutes / 60;
		int offMins = absMinutes % 60;
		return String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d:%02d%s%02d:%02d",
				bd.year(), bd.month(), bd.date(), bd.hour(), bd.minutes(), bd.seconds(),
				sign, offHours, offMins);
	}

	private void writeInfoRow(String name, String value) throws XMLStreamException {
		xmlWriter.add(xmlef.createStartElement(XmlConsts.INFO_TAG, null, null));
		xmlWriter.add(xmlef.createAttribute(XmlConsts.Name, name));
		xmlWriter.add(xmlef.createCharacters(value != null ? value : "—"));
		xmlWriter.add(xmlef.createEndElement(XmlConsts.INFO_TAG, null));
	}

	private void exportPlanetaryInfoWithProperties(PlanetaryInfo planetaryInfo, Rasi ascRasi) {
		try {
			TableData<? extends TableRowData> data = planetaryInfo.getPlanateryInfoTableData();
			ColumnMetaData colMetaData = planetaryInfo.getPlanateryInfoColumnMetaData();
			EnumMap<Planet, Rasi> planetRasi = planetaryInfo.getPlanetRasi();
			EnumMap<Planet, Boolean> planetDir = planetaryInfo.getPlanetDirection();
			EnumMap<Planet, Boolean> planetCombust = planetaryInfo.getPlanetCombustion();
			Rasi moonRasi = (planetRasi != null) ? planetRasi.get(Planet.Moon) : null;
			EnumMap<Planet, Integer> navChart = planetaryInfo.getDivChart(Varga.Navamsa);

			xmlWriter.add(xmlef.createStartElement(XmlConsts.PLANETARY_POS_TAG, null, null));

			for (int i = 0; i < data.getRowCount(); i++) {
				TableRowData row = data.getRow(i);
				xmlWriter.add(xmlef.createStartElement(XmlConsts.PLANET_POS_TAG, null, null));

				for (AstrosoftTableColumn col : colMetaData.getVisibleColumns()) {
					QName colTag = new QName(XmlConsts.XML_NS, col.name());
					Object value = row.getColumnData(col);
					writeElement(colTag, value != null ? value.toString() : null);
				}

				Object planetObj = row.getColumnData(AstrosoftTableColumn.Planet);
				Planet p = (planetObj instanceof Planet) ? (Planet) planetObj : null;
				Rasi rasi = (p != null && planetRasi != null) ? planetRasi.get(p) : null;

				writeElement(XmlConsts.RETROGRADE_TAG, formatRetrograde(p, planetDir));
				writeElement(XmlConsts.COMBUST_TAG, formatCombust(p, planetCombust));
				writeElement(XmlConsts.DIGNITY_TAG, formatDignity(p, rasi));
				writeElement(XmlConsts.FUNCTIONAL_STATUS_TAG, formatFunctionalStatus(p, ascRasi));
				writeElement(XmlConsts.ASPECTS_TAG, formatAspects(p, rasi, ascRasi));
				writeElement(XmlConsts.HOUSE_TAG, (p == null || rasi == null || ascRasi == null) ? "—" : String.valueOf(rasi.bhava(ascRasi)));
				writeElement(XmlConsts.HOUSE_FROM_MOON_TAG, (p == null || rasi == null || moonRasi == null) ? "—" : String.valueOf(rasi.bhava(moonRasi)));
				writeElement(XmlConsts.VARGOTTAMA_TAG, formatVargottama(p, rasi, navChart));
				Rasi navRasi = resolveNavamsaRasi(p, navChart);
				writeElement(XmlConsts.NAVAMSA_SIGN_TAG, navRasi != null ? navRasi.toString() : "—");
				writeElement(XmlConsts.NAVAMSA_DIGNITY_TAG, (p == null || p.isAsc()) ? "—" : formatDignity(p, navRasi));

				xmlWriter.add(xmlef.createEndElement(XmlConsts.PLANET_POS_TAG, null));
			}

			xmlWriter.add(xmlef.createEndElement(XmlConsts.PLANETARY_POS_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing planetary position xml", e);
			throw new RuntimeException("Failed to write planetary position XML: " + e.getMessage(), e);
		}
	}

	private static Rasi resolveMoonRasi(Horoscope horoscope) {
		if (horoscope == null || horoscope.getPlanetaryInfo() == null) {
			return null;
		}
		EnumMap<Planet, Rasi> planetRasi = horoscope.getPlanetaryInfo().getPlanetRasi();
		return (planetRasi != null) ? planetRasi.get(Planet.Moon) : null;
	}

	private static Rasi resolveNavamsaRasi(Planet p, EnumMap<Planet, Integer> navChart) {
		if (p == null || navChart == null) {
			return null;
		}
		Integer navSign = navChart.get(p);
		if (navSign == null || navSign < 1 || navSign > 12) {
			return null;
		}
		return Rasi.ofIndex(navSign - 1);
	}

	private static String formatVargottama(Planet p, Rasi rasi, EnumMap<Planet, Integer> navChart) {
		if (p == null || p.isAsc() || rasi == null) {
			return "—";
		}
		Rasi navRasi = resolveNavamsaRasi(p, navChart);
		if (navRasi == null) {
			return "—";
		}
		return (rasi == navRasi) ? "Yes" : "No";
	}

	private void writeCommonHousePacFields(HousePACData pac) throws XMLStreamException {
		writeElement(XmlConsts.SIGN_TAG, pac.getRasi() != null ? pac.getRasi().toString() : "—");
		writeElement(XmlConsts.LORD_TAG, pac.getLord() != null ? pac.getLord().toString() : "—");
		writeElement(XmlConsts.OCCUPANTS_TAG, formatOccupants(pac.getOccupants()));
		writeElement(XmlConsts.ASPECTS_TAG, formatAspectInfos(pac.getAspects()));
	}

	private void exportHouseAnalysis(Horoscope horoscope) {
		try {
			List<HousePACData> pacList = HousePACCalculator.calculateAll(horoscope);
			if (pacList == null || pacList.isEmpty()) {
				return;
			}
			EnumMap<Rasi, Integer> savMap = (horoscope.getAshtaVarga() != null)
					? horoscope.getAshtaVarga().getAshtavarga(AshtavargaName.SarvaAshtavarga)
					: null;
			xmlWriter.add(xmlef.createStartElement(XmlConsts.HOUSE_ANALYSIS_TAG, null, null));
			for (HousePACData pac : pacList) {
				if (pac == null) {
					continue;
				}
				xmlWriter.add(xmlef.createStartElement(XmlConsts.HOUSE_PAC_TAG, null, null));
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Number, String.valueOf(pac.getHouseNum())));

				writeCommonHousePacFields(pac);

				HousePACData.LordPlacement lp = pac.getLordPlacement();
				writeElement(XmlConsts.LORD_HOUSE_TAG, lp != null ? String.valueOf(lp.getHouse()) : "—");
				writeElement(XmlConsts.LORD_SIGN_TAG, (lp != null && lp.getRasi() != null) ? lp.getRasi().toString() : "—");
				writeElement(XmlConsts.LORD_DIGNITY_TAG, (lp != null) ? formatDignity(lp.getLord(), lp.getRasi()) : "—");
				writeElement(XmlConsts.CLASSIFICATIONS_TAG, formatStringList(pac.getClassifications()));
				Integer savVal = (savMap != null && pac.getRasi() != null) ? savMap.get(pac.getRasi()) : null;
				writeElement(XmlConsts.SAV_TAG, savVal != null ? String.valueOf(savVal) : "—");

				xmlWriter.add(xmlef.createEndElement(XmlConsts.HOUSE_PAC_TAG, null));
			}
			xmlWriter.add(xmlef.createEndElement(XmlConsts.HOUSE_ANALYSIS_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing house analysis xml", e);
			throw new RuntimeException("Failed to write house analysis XML: " + e.getMessage(), e);
		}
	}

	private void exportChandraHouseAnalysis(Horoscope horoscope, Rasi moonRasi) {
		try {
			if (horoscope == null || horoscope.getPlanetaryInfo() == null || moonRasi == null) {
				return;
			}
			List<HousePACData> chandraList = HousePACCalculator.calculateAll(horoscope.getPlanetaryInfo(), moonRasi);
			if (chandraList == null || chandraList.isEmpty()) {
				return;
			}
			Rasi natalAscRasi = horoscope.getAscendant();
			xmlWriter.add(xmlef.createStartElement(XmlConsts.CHANDRA_HOUSE_ANALYSIS_TAG, null, null));
			for (HousePACData pac : chandraList) {
				if (pac == null) {
					continue;
				}
				xmlWriter.add(xmlef.createStartElement(XmlConsts.CHANDRA_HOUSE_TAG, null, null));
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Number, String.valueOf(pac.getHouseNum())));

				writeCommonHousePacFields(pac);
				String natalHouse = (pac.getRasi() != null && natalAscRasi != null)
						? String.valueOf(pac.getRasi().bhava(natalAscRasi))
						: "—";
				writeElement(XmlConsts.NATAL_HOUSE_TAG, natalHouse);

				xmlWriter.add(xmlef.createEndElement(XmlConsts.CHANDRA_HOUSE_TAG, null));
			}
			xmlWriter.add(xmlef.createEndElement(XmlConsts.CHANDRA_HOUSE_ANALYSIS_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing chandra house analysis xml", e);
			throw new RuntimeException("Failed to write chandra house analysis XML: " + e.getMessage(), e);
		}
	}

	private static String formatOccupants(List<HousePACData.OccupantInfo> occupants) {
		if (occupants == null || occupants.isEmpty()) {
			return "None";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < occupants.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(occupants.get(i).getPlanet().toString());
		}
		return sb.toString();
	}

	private static String formatAspectInfos(List<HousePACData.AspectInfo> aspects) {
		if (aspects == null || aspects.isEmpty()) {
			return "None";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < aspects.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(aspects.get(i).getPlanet().toString());
		}
		return sb.toString();
	}

	private static String formatStringList(List<String> items) {
		if (items == null || items.isEmpty()) {
			return "None";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(items.get(i));
		}
		return sb.toString();
	}

	private void exportChartNotes(Horoscope horoscope) {
		String notes = horoscope.getNotes();
		if (notes == null || notes.trim().isEmpty()) {
			return;
		}
		String sanitized = notes.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
		if (sanitized.trim().isEmpty()) {
			return;
		}
		try {
			writeElement(XmlConsts.CHART_NOTES_TAG, sanitized);
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing chart notes xml", e);
			throw new RuntimeException("Failed to write chart notes XML: " + e.getMessage(), e);
		}
	}

	private void exportChartTags(List<String> tags) {
		if (tags == null || tags.isEmpty()) {
			return;
		}
		try {
			xmlWriter.add(xmlef.createStartElement(XmlConsts.CHART_TAGS_TAG, null, null));
			for (String tag : tags) {
				if (tag != null && !tag.trim().isEmpty()) {
					writeElement(XmlConsts.TAG_TAG, tag.trim());
				}
			}
			xmlWriter.add(xmlef.createEndElement(XmlConsts.CHART_TAGS_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing chart tags xml", e);
		}
	}

	private void exportChartEvents(List<ChartEvent> events) {
		if (events == null || events.isEmpty()) {
			return;
		}
		try {
			xmlWriter.add(xmlef.createStartElement(XmlConsts.CHART_EVENTS_TAG, null, null));
			for (ChartEvent ev : events) {
				xmlWriter.add(xmlef.createStartElement(XmlConsts.EVENT_TAG, null, null));
				xmlWriter.add(xmlef.createAttribute("type", ev.type()));
				xmlWriter.add(xmlef.createAttribute("date", ev.date()));
				xmlWriter.add(xmlef.createAttribute("precision", ev.precision()));
				if (ev.description() != null && !ev.description().trim().isEmpty()) {
					xmlWriter.add(xmlef.createCharacters(ev.description().trim()));
				}
				xmlWriter.add(xmlef.createEndElement(XmlConsts.EVENT_TAG, null));
			}
			xmlWriter.add(xmlef.createEndElement(XmlConsts.CHART_EVENTS_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing chart events xml", e);
		}
	}

	private void exportChartProperties(Rasi ascRasi) {
		try {
			xmlWriter.add(xmlef.createStartElement(XmlConsts.CHART_PROPERTIES_TAG, null, null));

			writeNamedProperty("Kendra Lords (1,4,7,10)", formatPlanetList(PlanetCharacter.getKendraLords(ascRasi)));
			writeNamedProperty("Trikona Lords (1,5,9)", formatPlanetList(PlanetCharacter.getTrikonaLords(ascRasi)));

			Planet yogakaraka = PlanetCharacter.getYogakaraka(ascRasi);
			writeNamedProperty("Yogakaraka", yogakaraka != null ? yogakaraka.toString() : "None");

			writeNamedProperty("Functional Benefics", formatPlanetList(PlanetCharacter.getFunctionalBenefics(ascRasi)));
			writeNamedProperty("Functional Neutrals", formatPlanetList(PlanetCharacter.getFunctionalNeutrals(ascRasi)));
			writeNamedProperty("Functional Malefics", formatPlanetList(PlanetCharacter.getFunctionalMalefics(ascRasi)));

			xmlWriter.add(xmlef.createEndElement(XmlConsts.CHART_PROPERTIES_TAG, null));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing chart properties xml", e);
		}
	}

	private void writeElement(QName tag, String text) throws XMLStreamException {
		xmlWriter.add(xmlef.createStartElement(tag, null, null));
		if (text != null) {
			xmlWriter.add(xmlef.createCharacters(text));
		}
		xmlWriter.add(xmlef.createEndElement(tag, null));
	}

	private void writeNamedProperty(String name, String value) throws XMLStreamException {
		xmlWriter.add(xmlef.createStartElement(XmlConsts.PROPERTY_TAG, null, null));
		xmlWriter.add(xmlef.createAttribute(XmlConsts.Name, name));
		xmlWriter.add(xmlef.createCharacters(value != null ? value : "None"));
		xmlWriter.add(xmlef.createEndElement(XmlConsts.PROPERTY_TAG, null));
	}

	private static String formatRetrograde(Planet p, EnumMap<Planet, Boolean> planetDir) {
		if (p == null || p.isAsc()) {
			return "—";
		}
		return (planetDir != null && Boolean.TRUE.equals(planetDir.get(p))) ? "Yes" : "No";
	}

	private static String formatCombust(Planet p, EnumMap<Planet, Boolean> planetCombust) {
		if (p == null || p.isAsc() || p == Planet.Sun || p.isNode()) {
			return "—";
		}
		return (planetCombust != null && Boolean.TRUE.equals(planetCombust.get(p))) ? "Yes" : "No";
	}

	private static String formatDignity(Planet p, Rasi rasi) {
		if (p == null || p.isAsc() || p.isNode() || rasi == null) {
			return "—";
		}
		if (PlanetStatusCalculator.dignity(p, rasi) == Dignity.MOOLATRIKONA) {
			return "Moolatrikona";
		}
		SignRelationship rel = PlanetStatusCalculator.signRelationship(p, rasi);
		return rel != null ? rel.label() : "—";
	}

	private static String formatFunctionalStatus(Planet p, Rasi ascRasi) {
		if (p == null || p.isAsc() || p.isNode() || ascRasi == null) {
			return "—";
		}
		FunctionalRole role = PlanetCharacter.getFunctionalRole(ascRasi, p);
		StringBuilder sb = new StringBuilder();
		if (role.isBenefic()) {
			sb.append("Benefic");
		} else if (role.isMalefic()) {
			sb.append("Malefic");
		} else {
			sb.append("Neutral");
		}
		if (PlanetCharacter.isYogakaraka(ascRasi, p)) {
			sb.append(", Yogakaraka");
		}
		if (PlanetCharacter.isMaraka(ascRasi, p)) {
			sb.append(", Maraka");
		}
		return sb.toString();
	}

	private static String formatAspects(Planet p, Rasi rasi, Rasi ascRasi) {
		if (p == null || p.isAsc() || p.ordinal() >= 9 || rasi == null || ascRasi == null) {
			return "—";
		}
		int fromHouse = rasi.bhava(ascRasi);
		int[] targets = AstroConsts.PLANET_ASPECT_TARGETS[p.ordinal()][fromHouse];
		if (targets == null || targets.length == 0) {
			return "—";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < targets.length; i++) {
			if (i > 0) sb.append(", ");
			sb.append("H").append(targets[i]);
		}
		return sb.toString();
	}

	private static String formatPlanetList(Collection<Planet> planets) {
		if (planets == null || planets.isEmpty()) {
			return "None";
		}
		List<Planet> list = new ArrayList<Planet>(planets);
		Collections.sort(list);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(list.get(i).toString());
		}
		return sb.toString();
	}
	
	public void export(HousePosition housePosition) {
		
		exportTableData(housePosition.getBhavaTableData(), housePosition.getBhavaTableColumnData(), XmlConsts.BHAVA_POSITIONS_TAG, XmlConsts.BHAVA_POS_TAG);
	}
	
	public void export(Ashtavarga ashtavarga){
		
		try {
			
			xmlWriter.add(xmlef.createStartElement(XmlConsts.ASHTAVARGAS_TAG, null,null));
			
			for(AshtavargaName name : AshtavargaName.ashtavargas()){
				
				xmlWriter.add(xmlef.createStartElement(XmlConsts.ASHTAVARGA_TAG, null,null));
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Name, name.name()));
				
				new AshtaVargaChartData(name, ashtavarga.getAshtavarga(name)).doExport(this);
				new AshtaVargaChartData(AshtavargaName.Trikona, ashtavarga.getTrikona(name)).doExport(this);
				new AshtaVargaChartData(AshtavargaName.Ekathipathya, ashtavarga.getEkathipathiya(name)).doExport(this);
				
				if(name != AshtavargaName.SarvaAshtavarga) {
					exportTableData(ashtavarga.getGunaTable(name).getTableData(), XmlConsts.GUNAHARAS_TAG, XmlConsts.GUNAHARA_TAG);
				}
				
				xmlWriter.add(xmlef.createEndElement(XmlConsts.ASHTAVARGA_TAG, null));
			}
			
			xmlWriter.add(xmlef.createEndElement(XmlConsts.ASHTAVARGAS_TAG, null));
			
		}catch(Exception e){
			log.log(Level.SEVERE, "Exception in writing ashtavarga xml ", e);
		}
		
	}
	
	public void export(ShadBala shadBala){
		
		try {
			
			xmlWriter.add(xmlef.createStartElement(XmlConsts.SHADBALAS_TAG, null,null));
			
			exportTableData(TableDataFactory.getReversedTable(shadBala.getPlanetBalaTableData(), shadBala.getPlanetBalaColumnMetaData(), AstrosoftTableColumn.Planet, AstrosoftTableColumn.Name), XmlConsts.SHADBALA, XmlConsts.BALA_TAG);
			
			exportTableData(TableDataFactory.getReversedTable(shadBala.getPlanetBalaTableData(), shadBala.getSthanaBalaColumnMetaData(), AstrosoftTableColumn.Planet, AstrosoftTableColumn.Name), XmlConsts.STHANABALA_TAG, XmlConsts.BALA_TAG);
			exportTableData(TableDataFactory.getReversedTable(shadBala.getPlanetBalaTableData(), shadBala.getKalaBalaColumnMetaData(), AstrosoftTableColumn.Planet, AstrosoftTableColumn.Name), XmlConsts.KALABALA_TAG, XmlConsts.BALA_TAG);
			
			exportTableData(shadBala.getBhavaBalaTableData(), shadBala.getBhavaBalaColumnMetaData(), XmlConsts.BHAVABALA_TAG, XmlConsts.BALA_TAG);
			
			xmlWriter.add(xmlef.createEndElement(XmlConsts.SHADBALAS_TAG, null));
			
			
		}catch(Exception e){
			log.log(Level.SEVERE, "Exception in writing shadbala xml ", e);
		}
		
	}
	
	private void exportVargaCharts(PlanetaryInfo planetaryInfo) {
		
		try {
			
			xmlWriter.add(xmlef.createStartElement(XmlConsts.VARGA_CHART_TAG, null,null));
			
			for(Varga varga : Varga.values()) {
				
				new PlanetChartData(varga,planetaryInfo).doExport(this);
				
			}
			xmlWriter.add(xmlef.createEndElement(XmlConsts.VARGA_CHART_TAG, null));
			
		}catch(Exception e){
			log.log(Level.SEVERE, "Exception in writing varga charts", e);
		}
		
		
	}

	private static String formatIsoDate(double decimalYear) {
		Date d = AstroUtil.decimalYearToDate(decimalYear);
		return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
	}

	public void export(Vimshottari v) {
		
		try {
			
			xmlWriter.add(xmlef.createStartElement(XmlConsts.VIM_DASA_TAG, null,null));
			
			EnumMap<Planet, Dasa> dasa = v.getDasa();
			
			StringBuilder attrVal = null;
			
			for(Planet p : Planet.dasaLords(v.getStartLord())){
				
				Dasa d = dasa.get(p);
				
				String startIso = formatIsoDate(d.getStart());
				String endIso = formatIsoDate(d.getEnd());
				if (startIso.equals(endIso)) {
					continue;
				}

				xmlWriter.add(xmlef.createStartElement(XmlConsts.MAJOR_DASA_TAG, null,null));
				
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Dasa, p.name() + " " + XmlConsts.Dasa));
				
				attrVal = new StringBuilder(" ( ");
				attrVal.append(d.getStartDate());
				attrVal.append(" ~ ");
				attrVal.append(d.getEndDate());
				attrVal.append(" )");
				
				xmlWriter.add(xmlef.createAttribute(XmlConsts.Period, attrVal.toString()));
				xmlWriter.add(xmlef.createAttribute(XmlConsts.StartIso, startIso));
				xmlWriter.add(xmlef.createAttribute(XmlConsts.EndIso, endIso));
				
				for(Dasa sd : d.subDasas()) {
					String subStartIso = formatIsoDate(sd.getStart());
					String subEndIso = formatIsoDate(sd.getEnd());
					if (subStartIso.equals(subEndIso)) {
						continue;
					}
					
					attrVal = new StringBuilder(sd.fullDasa());
					attrVal.append(" ( ");
					attrVal.append(sd.getStartDate());
					attrVal.append(" ~ ");
					attrVal.append(sd.getEndDate());
					attrVal.append(" )");
					
					List<Attribute> subAttrs = Arrays.asList(
							xmlef.createAttribute(XmlConsts.Dasa, attrVal.toString()),
							xmlef.createAttribute(XmlConsts.StartIso, subStartIso),
							xmlef.createAttribute(XmlConsts.EndIso, subEndIso)
					);
					
					exportTableData(v.getVimDasaTableData(sd), Vimshottari.getVimDasaTableColumnMetaData(), XmlConsts.SUB_DASA_TAG, subAttrs, XmlConsts.ANTHARA_DASA_TAG);
					
				}
				xmlWriter.add(xmlef.createEndElement(XmlConsts.MAJOR_DASA_TAG, null));
			}
			
			xmlWriter.add(xmlef.createEndElement(XmlConsts.VIM_DASA_TAG, null));
			
		}catch(Exception e){
			log.log(Level.SEVERE, "Exception in writing vimshottari dasa", e);
			throw new RuntimeException("Failed to write Vimshottari Dasa XML: " + e.getMessage(), e);
		}
	}
	
	public void export(Horoscope horoscope) {
		
		try {
			String chartId = ChartIdGenerator.resolve(horoscope.getBirthData());
			
			//Create document and write horoscope tag
			xmlWriter.add(xmlef.createStartDocument());
			xmlWriter.add(xmlef.createStartElement(XmlConsts.ASTROSOFT_TAG, null,null));
			xmlWriter.add(xmlef.createNamespace("xsi",XmlConsts.XML_NS));
			xmlWriter.add(xmlef.createNamespace("av", XmlConsts.ASHTAVARGA_XML_NS));
			xmlWriter.add(xmlef.createStartElement(XmlConsts.HOROSCOPE_TAG, null,null));
			xmlWriter.add(xmlef.createAttribute(XmlConsts.Title, horoscope.getTitle()));
			xmlWriter.add(xmlef.createAttribute(XmlConsts.ChartId, chartId));
			
			
			exportHoroscopeInfo(horoscope, chartId);
			exportPlanetaryInfoWithProperties(horoscope.getPlanetaryInfo(), horoscope.getAscendant());
			exportChartProperties(horoscope.getAscendant());
			exportHouseAnalysis(horoscope);
			exportChandraHouseAnalysis(horoscope, resolveMoonRasi(horoscope));
			exportChartNotes(horoscope);

			BirthData bd = horoscope.getBirthData();
			if (bd != null && bd.getChartTags() != null && !bd.getChartTags().isEmpty()) {
				exportChartTags(bd.getChartTags());
			}
			if (bd != null && bd.getChartEvents() != null && !bd.getChartEvents().isEmpty()) {
				exportChartEvents(bd.getChartEvents());
			}

			exportVargaCharts(horoscope.getPlanetaryInfo());
			
			horoscope.getAshtaVarga().doExport(this);
			if (horoscope.getShadBala() != null) {
				horoscope.getShadBala().doExport(this);
			}
			horoscope.getVimshottariDasa().doExport(this);
			
			//End horoscope tag and document
			xmlWriter.add(xmlef.createEndElement(XmlConsts.HOROSCOPE_TAG, null));
			xmlWriter.add(xmlef.createEndDocument());
			
		} catch (Exception e) {
			log.log(Level.SEVERE, "Exception in writing horosocope xml document", e);
			if (e instanceof RuntimeException) {
				throw (RuntimeException) e;
			}
			throw new RuntimeException("Failed to write Horoscope XML: " + e.getMessage(), e);
		} finally {
			closeWriter();
		}
	}
	
	

	
	public static void main(String[] args) {
		
		AstroSoft.getPreferences().setAyanamsa(Ayanamsa.KRISHNAMURTHI);
		AstroSoft.getPreferences().setLanguage(Language.TAMIL);
		
		Horoscope h = new Horoscope("Raja", 11, 12, 1980, 1, 44,
				77 + (44.00 / 60.00), 11 + (22.00 / 60.00), 5.5, "Erode");
		
		/*Horoscope h = new Horoscope("Mani", 10, 8, 1960, 5, 30,
				77 + (44.00 / 60.00), 11 + (22.00 / 60.00), 5.5, "Erode");*/
		
		/*Horoscope h = new Horoscope("Elango", 17, 4, 1957, 7, 10,
				77 + (44.00 / 60.00), 11 + (22.00 / 60.00), 5.5, "Erode");*/
		
		String file = "c:/astrosoft/resources/export/astrosoft.xml";
		
		HoroscopeExporter horoscopeExporter = new HoroscopeExporter(file);
		
		horoscopeExporter.export2Xml(h);
		
		
		FOPTransformer.exportToPDF(file, "C:/AstroSoft/resources/export/horoscope2pdf.xsl", "C:/AstroSoft/resources/export/astrosoft.pdf");
	}

	
}