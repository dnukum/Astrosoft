/**
 * BirthData.java
 *
 * Created on December 14, 2002, 12:08 PM
 *
 * @author  E. Rajasekar
 */
package app.astrosoft.beans;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;
import app.astrosoft.consts.AstroConsts;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import app.astrosoft.consts.Sex;
import app.astrosoft.consts.WeekDay;
import app.astrosoft.consts.XmlConsts;
import app.astrosoft.export.XMLHelper;
import app.astrosoft.util.AstroUtil;
import swisseph.SweDate;

public class BirthData {

    private String personName;
    private Sex sex;
    private Place birthPlace;
    private int birthYear;
    private int birthMonth;
    private int birthDate;
    private int birthHour;
    private int birthMinutes;
    private int birthSeconds;
  
    private SweDate birthSD;
    
    private double birthTime;
	private double birthGMT;
	private Calendar birthDay;
	private WeekDay birthWeekDay;
	private String notes;
	private String chartId;
	private String chartType;
	private String externalUrl;
	private String sourceFile;
	private String isoDateTimeOverride;
	private java.util.List<String> chartTags;
	private java.util.List<ChartEvent> chartEvents;
	
	public boolean isDstActive() {
		try {
			app.astrosoft.util.AstrosoftTimeZone atz = birthPlace.astrosoftTimeZone();
			if (atz == null || atz.id() == null || atz.id().isEmpty()) return false;
			TimeZone tz = atz.getTimeZone();
			if (tz == null) return false;
			
			Calendar cal = Calendar.getInstance(tz);
			cal.set(Calendar.YEAR, birthYear);
			cal.set(Calendar.MONTH, birthMonth - 1);
			cal.set(Calendar.DAY_OF_MONTH, birthDate);
			cal.set(Calendar.HOUR_OF_DAY, birthHour);
			cal.set(Calendar.MINUTE, birthMinutes);
			cal.set(Calendar.SECOND, birthSeconds);
			
			boolean inDaylight = tz.inDaylightTime(cal.getTime());
			
			if (!inDaylight && tz.getDSTSavings() > 0) {
				int offsetAtDate = tz.getOffset(cal.getTimeInMillis());
				int rawOffset = tz.getRawOffset();
				if (offsetAtDate != rawOffset) {
					return true;
				}
			}
			return inDaylight;
		} catch (Exception e) {
			return false;
		}
	}

    /** Creates a new instance of BirthData */
    public BirthData( 
        String name, Sex sex, int date, int month, int year, int hr, int min, int secs,
        Place place) {

        personName = name;
        this.sex = sex;
        birthDate = date;
        birthMonth = month;
        birthYear = year;
        birthHour = hr;
        birthMinutes = min;
        birthSeconds = secs;
        birthPlace = place;
        
        birthTime = AstroUtil.decimal(hr, min, secs);
        
        TimeZone tz = birthPlace.astrosoftTimeZone().getTimeZone();
        Calendar cal = new GregorianCalendar(tz);
        cal.clear();
        cal.set(year, month - 1, date, hr, min, secs);
        double offsetHours = tz.getOffset(cal.getTimeInMillis()) / (double) AstroConsts.MILLIS_IN_HR;
        
        birthGMT = AstroUtil.decimal(hr, min, secs) - offsetHours;
        birthSD = new SweDate(year, month, date, birthGMT);
 		birthDay = cal;
 		birthWeekDay = WeekDay.ofDay(year, month, date);

    }
    
    public BirthData( 
            String name, int date, int month, int year, int hr, int min, int secs,
            Place place){
    	
    	this(name,null,date,month,year,hr,min,secs,place);
    }
    
    public BirthData(String name, Sex sex, Calendar birthDay, Place place) {
		this(name, sex, birthDay.get(Calendar.DATE), birthDay.get(Calendar.MONTH) + 1, birthDay.get(Calendar.YEAR), birthDay.get(Calendar.HOUR_OF_DAY), birthDay.get(Calendar.MINUTE),birthDay.get(Calendar.SECOND), place);
	}
    
    public BirthData(String name, Calendar birthDay, Place place){
    	this(name, null, birthDay, place);
    }

	public String name() {
		return personName;
	}

	public void setName(String name) {
		this.personName = name;
	}
    
    public int year() {
		return birthYear;
	}

	public int month() {
		return birthMonth;
	}

	public int date() {
		return birthDate;
	}
    
    public int hour() {
		return birthHour;
	}
    
    public int minutes() {
		return birthMinutes;
	}

    public int seconds() {
		return birthSeconds;
	}

	public double latitude() {
		return birthPlace.latitude();
	}
    
    public double longitude() {
		return birthPlace.longitude();
	}
    
    public String place() {
		return birthPlace.toString();
	}
    
    public double timeZone() {
		return birthPlace.timeZone();
	}

	public SweDate birthSD() {
		
		return birthSD;
	}
	
	public double birthTime() {
		return birthTime;
	}
	
	public double birthGMT() {
		return birthGMT;
	}
	
	public Calendar birthDay() {
		return birthDay;
	}
	
	public WeekDay weekDay() {
		return birthWeekDay;
	}
	
	public Place getBirthPlace() {
		return birthPlace;
	}
	public String birthDayString(){
		return AstroUtil.formatDate(birthYear, birthMonth, birthDate);
	}
	
	public Sex sex(){
		return sex;
	}

	public String notes() {
		return notes;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getChartId() {
		return chartId;
	}

	public void setChartId(String chartId) {
		this.chartId = chartId;
	}

	public String getChartType() {
		return chartType;
	}

	public void setChartType(String chartType) {
		this.chartType = chartType;
	}

	public String getExternalUrl() {
		return externalUrl;
	}

	public void setExternalUrl(String externalUrl) {
		this.externalUrl = externalUrl;
	}

	public String getSourceFile() {
		return sourceFile;
	}

	public void setSourceFile(String sourceFile) {
		this.sourceFile = sourceFile;
	}

	public String getIsoDateTimeOverride() {
		return isoDateTimeOverride;
	}

	public void setIsoDateTimeOverride(String isoDateTimeOverride) {
		this.isoDateTimeOverride = isoDateTimeOverride;
	}

	public java.util.List<String> getChartTags() {
		return chartTags;
	}

	public void setChartTags(java.util.List<String> chartTags) {
		this.chartTags = chartTags;
	}

	public java.util.List<ChartEvent> getChartEvents() {
		return chartEvents;
	}

	public void setChartEvents(java.util.List<ChartEvent> chartEvents) {
		this.chartEvents = chartEvents;
	}
	
	public Element toXMLElement(Document doc, String elementName){
		
		Element bdElement = doc.createElement(elementName);
		
		XMLHelper.addElement(doc, bdElement, XmlConsts.Name, this.personName);
		
		if (this.sex != null){
			XMLHelper.addElement(doc, bdElement, XmlConsts.Sex, this.sex.name());
		}
		
		XMLHelper.addElement(doc, bdElement, XmlConsts.DateTime, AstroUtil.formatDateTime(birthYear, birthMonth, birthDate, birthHour, birthMinutes, birthSeconds));
		
		bdElement.appendChild(birthPlace.toXMLElement(doc));

		if (this.notes != null && !this.notes.trim().isEmpty()) {
			XMLHelper.addCDATAElement(doc, bdElement, XmlConsts.Notes, this.notes);
		}
		
		return bdElement;
	}
	
	public Element toXMLElement(Document doc){
		return toXMLElement(doc, XmlConsts.BirthData);
	}
	
	
	public static BirthData valueOfXMLNode(Node bdNode){
		
		String name = null;
		Calendar birthDay = null;
		Place place = null;
		Sex sex = null;
		String notes = null;
		String chartId = null;

		if (bdNode instanceof Element) {
			String attrId = ((Element) bdNode).getAttribute(XmlConsts.ChartId);
			if (attrId != null && !attrId.trim().isEmpty()) {
				chartId = attrId.trim();
			}
		}
		
		NodeList children = bdNode.getChildNodes();
		
		for(int i = 0; i < children.getLength(); i++){
		
			Node child = children.item(i);
			
			if (child.getNodeName().equals(XmlConsts.Name)){
				name = child.getTextContent();
			}
			else if (child.getNodeName().equals(XmlConsts.Sex)){
				sex = Enum.valueOf(Sex.class, child.getTextContent());
			}
			else if (child.getNodeName().equals(XmlConsts.DateTime)){
				birthDay = AstroUtil.getCalendar(AstroUtil.parseDateTime(child.getTextContent()));
			}
			else if(child.getNodeName().equals(XmlConsts.Place)){
				place = Place.valueOfXMLNode(child);
			}
			else if (child.getNodeName().equals(XmlConsts.Notes)){
				notes = child.getTextContent();
			}
			else if (child.getNodeName().equals(XmlConsts.ChartId) && chartId == null) {
				String elemId = child.getTextContent();
				if (elemId != null && !elemId.trim().isEmpty()) {
					chartId = elemId.trim();
				}
			}
			
		}
		
		BirthData bd = new BirthData(name, sex, birthDay, place);
		bd.setNotes(notes);
		bd.setChartId(chartId);
		return bd;
	}
}
