/**
 * PlaceChooser.java
 * Created On 2006, Mar 11, 2006 3:35:00 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.comp;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;

import app.astrosoft.beans.Place;
import app.astrosoft.beans.Place.Direction;
import app.astrosoft.beans.Place.Location;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.util.SpringUtilities;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.util.AstrosoftTimeZone;
import app.astrosoft.util.PlaceFinder;
import app.astrosoft.util.Timer;

public class PlaceChooser extends JPanel {
    private java.util.List<PlaceListener> placeListeners = new java.util.ArrayList<PlaceListener>();
    public void addPlaceListener(PlaceListener l) { placeListeners.add(l); }
    private void notifyPlaceListeners() {
        Place p = getSelectedPlace();
        for (PlaceListener l : placeListeners) {
            if (l != null) l.placeChanged(p);
        }
    }

	private JLabel l_timezone = new JLabel("Time Zone");
	private JLabel l_place = new JLabel("Place");
	private JLabel l_latitude = new JLabel("Latitude");
	private JLabel l_longitude = new JLabel("Longitude");
    
    private void styleLabels() {
        java.awt.Font f = app.astrosoft.ui.util.UIUtil.getFont();
        for (JLabel l : new JLabel[]{l_place, l_latitude, l_longitude, l_timezone}) {
            l.setFont(f);
        }
    }
	private JButton searchButton = new JButton();

	private JTextField latitude_deg = new JTextField(4);
	private JTextField latitude_min = new JTextField(4);
	private JTextField longitude_deg = new JTextField(4);
	private JTextField longitude_min = new JTextField(4);
	private JComboBox placeCombo;
	private final JComboBox timeZoneCombo;
	private JComboBox dir_ns;
	private JComboBox dir_ew;
	private String city;
	private String state;
	private String country;
	private boolean showTitle;
	private Dimension size;
	Timer t;

	private java.util.Calendar currentDateForOffset;
    private java.util.Date timezoneLocalDate, timezoneLocalTime;
    /** Chooser wall-clock values, interpreted independently in every dropdown zone. */
    public void setLocalDateForTimezone(java.util.Date date, java.util.Date time) {
        timezoneLocalDate = new java.util.Date(date.getTime());
        timezoneLocalTime = new java.util.Date(time.getTime());
        timeZoneCombo.repaint();
    }


	public void setDateForTimezone(java.util.Calendar date) {
		this.currentDateForOffset = date;
		if (timeZoneCombo != null) timeZoneCombo.repaint();
	}

	public PlaceChooser(Dimension size, boolean showTitle) {

		this.showTitle = showTitle;
		timeZoneCombo = new JComboBox(AstrosoftTimeZone.availableTimeZones());
		timeZoneCombo.setRenderer(new javax.swing.DefaultListCellRenderer() {
			@Override
			public java.awt.Component getListCellRendererComponent(javax.swing.JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
				super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
				if (value instanceof AstrosoftTimeZone) {
					AstrosoftTimeZone tz = (AstrosoftTimeZone) value;
                    if (timezoneLocalDate != null && timezoneLocalTime != null) {
                        try {
                            setText(tz.toString(app.astrosoft.util.MuhurtaDateTime.fromChooserValues(
                                timezoneLocalDate, timezoneLocalTime, tz.getTimeZone())));
                        } catch (IllegalArgumentException invalidTime) {
                            setText(tz.id() + " (invalid local time)");
                        }
                    } else if (currentDateForOffset != null) {
						java.util.TimeZone jtz = java.util.TimeZone.getTimeZone(tz.id());
						double offset = jtz.getOffset(currentDateForOffset.getTimeInMillis()) / (double) app.astrosoft.consts.AstroConsts.MILLIS_IN_HR;
						String sign = offset < 0 ? "-" : "+";
						setText(tz.id() + " (GMT " + sign + app.astrosoft.util.AstroUtil.todegmin(offset, ":", true) + ")");
					} else {
						setText(tz.toString());
					}
				}
				return this;
			}
		});
		initComponents();
		addComponents();
		this.size = size;
		if (app.astrosoft.ui.util.UIUtil.getUiScalePercent() > 100) {
			Dimension scaled = app.astrosoft.ui.util.UIUtil.scaleDim(size);
			Dimension nat = getPreferredSize();
			setPreferredSize(new Dimension(
					Math.max(scaled.width, nat.width),
					Math.max(scaled.height, nat.height)));
		} else {
			setPreferredSize(size);
		}
	}

	private void addComponents() {
		JPanel placeCompInner = new JPanel(new java.awt.BorderLayout(5, 0));
		searchButton.setPreferredSize(app.astrosoft.ui.util.UIUtil.scaleDim(UIConsts.BUTTON_ICON_SIZE));
		placeCompInner.add(placeCombo, java.awt.BorderLayout.CENTER);
		placeCompInner.add(searchButton, java.awt.BorderLayout.EAST);

		JPanel placeComp = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
		placeComp.add(placeCompInner);

		JPanel latitudeComp = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));

		latitudeComp.add(latitude_deg);
		latitudeComp.add(new JLabel("°"));
		latitudeComp.add(latitude_min);
		latitudeComp.add(new JLabel("'"));
		latitudeComp.add(dir_ns);

		JPanel longitudeComp = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));

		longitudeComp.add(longitude_deg);
		longitudeComp.add(new JLabel("°"));
		longitudeComp.add(longitude_min);
		longitudeComp.add(new JLabel("'"));
		longitudeComp.add(dir_ew);

		add(l_place);
		add(placeComp);
		add(l_latitude);
		add(latitudeComp);
		add(l_longitude);
		add(longitudeComp);
		add(l_timezone);
		add(timeZoneCombo);
		
		SpringUtilities.makeCompactGrid(this, 4, 2, 5,5,10,10);

		
	}

	public PlaceChooser() {
		this(new Dimension(350, 200), true);
	}

	private void initComponents() {
        styleLabels();

		placeCombo = new JComboBox();
		placeCombo.setPreferredSize(app.astrosoft.ui.util.UIUtil.scaleDim(220, 24));
		//placeCombo.setSize(new Dimension(60,10));
		//placeCombo.setPreferredSize(new Dimension(100,10));
		placeCombo.setEditable(true);
		
		//t = new Timer();
		//t.print("AT 1");
		
		//t.print("AT 2");

		dir_ew = new JComboBox(Direction.EW().toArray());
		dir_ns = new JComboBox(Direction.NS().toArray());
		
		if (showTitle) {
			setBorder(UIConsts.getTitleBorder("Place"));
		}
		
		setLayout(new SpringLayout());
		//t.print("AT 2.1");
		Place defPlace = AstroSoft.getPreferences().getPlace();
		//t.print("AT 2.2");
		addPlaces(new Place[]{defPlace});
		//placeCombo.addItem("New City");
		
		//t.print("AT 3");
		
		searchButton.setEnabled(true);
		
		ActionListener searchListener = new ActionListener(){

			public void actionPerformed(ActionEvent e) {
				searchClicked();
			}
		};
		searchButton.addActionListener(searchListener);
		Icon searchIcon = UIUtil.createImageIcon("Loc_Search");
		searchButton.setIcon(searchIcon);
		
		//t.print("AT 4");
		
		placeCombo.addItemListener(new ItemListener(){

			public void itemStateChanged(ItemEvent e) {
				if (e.getStateChange() == ItemEvent.SELECTED) {
					Object item = e.getItem();
					if (item instanceof Place){
						setSelectedPlace((Place)item);
					}
				}
			}
		});
		
		placeCombo.getEditor().getEditorComponent().addKeyListener(new KeyAdapter(){
			
			@Override
			public void keyReleased(KeyEvent e) {
				String text = ((JTextField)placeCombo.getEditor().getEditorComponent()).getText();
				if (text.length() > 0){
					searchButton.setEnabled(true);
				}else{
					searchButton.setEnabled(true);
				}
			}
			
			@Override
			public void keyTyped(KeyEvent e) {
				
				if (e.getKeyChar() == KeyEvent.VK_ENTER){
					searchClicked();
				}
			}
		});
		
		//t.print("AT 5");
	}

	public Place getSelectedPlace(){
		Location latitude = new Location(latitude_deg.getText(), latitude_min.getText(), (Direction)dir_ns.getSelectedItem());
		Location longitude = new Location(longitude_deg.getText(), longitude_min.getText(), (Direction)dir_ew.getSelectedItem());
		String timeZoneId = timeZoneCombo.getSelectedItem() != null ? ((app.astrosoft.util.AstrosoftTimeZone)timeZoneCombo.getSelectedItem()).id() : "GMT";
		Place p;
		
		String[] placeText = placeCombo.getSelectedItem().toString().split(",");
		
		String st = "";
		String coun = "";
		if (placeText.length > 1){
			st = placeText[1];
			if (placeText.length > 2){
				coun = placeText[2];
			}
		}
		p = new Place(placeText[0], st, coun, latitude,longitude,timeZoneId);
	
		return p;
	}
	
	public void setSelectedPlace(final Place p){
		
		//t.print("AT 2.2.3.1");
		
		placeCombo.setSelectedItem(p);
		
		//t.print("AT 2.2.3.2");
		
		city = p.city();
		state = p.state();
		country = p.country();
		
		//t.print("AT 2.2.3.3");
		
		Location latitude = p.latitudeLocation();
		Location longitude = p.longitudeLocation();
		
		//t.print("AT 2.2.3.4");
		
		latitude_deg.setText(String.format("%02d", latitude.deg()));
		latitude_min.setText(String.format("%02d", latitude.min()));
		dir_ns.setSelectedItem(latitude.dir());
		
		//t.print("AT 2.2.3.5");
		
		longitude_deg.setText(String.format("%02d", longitude.deg()));
		longitude_min.setText(String.format("%02d", longitude.min()));
		dir_ew.setSelectedItem(longitude.dir());
		
		//t.print("AT 2.2.3.6");
		
		final AstrosoftTimeZone tz = p.astrosoftTimeZone();
		javax.swing.SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				timeZoneCombo.setSelectedItem(tz);
				notifyPlaceListeners();
			}
		});
		
		//t.print("AT 2.2.3.7");
	}
	
	private void addPlaces(Place[] places) {
		//t.print("AT 2.2.1");
		addPlaces(Arrays.asList(places));
		//t.print("AT 2.3");
	}

	public void addPlaces(List<Place> places){
		if (places == null || places.isEmpty()) {
			return;
		}
		placeCombo.removeAllItems();
		
		//t.print("AT 2.2.2");
		
		for(Place place : places){
			placeCombo.addItem(place);
		}
		//t.print("AT 2.2.3");
		if (places.size() > 0){
			setSelectedPlace(places.get(0));
		}
		//t.print("AT 2.2.4");
	}
	
	private void searchClicked() {
		String queryText = null;
		Object editorItem = placeCombo.getEditor().getItem();
		if (editorItem != null) {
			queryText = editorItem.toString().trim();
		}
		if (queryText == null || queryText.isEmpty()) {
			java.awt.Component editorComp = placeCombo.getEditor().getEditorComponent();
			if (editorComp instanceof JTextField) {
				queryText = ((JTextField) editorComp).getText().trim();
			}
		}
		if (queryText == null || queryText.isEmpty()) {
			Object sel = placeCombo.getSelectedItem();
			if (sel != null) {
				queryText = sel.toString().trim();
			}
		}

		if (queryText != null && !queryText.isEmpty()) {
			final String finalQuery = queryText;
			searchButton.setEnabled(false);
			new javax.swing.SwingWorker<List<Place>, Void>() {
				@Override
				protected List<Place> doInBackground() {
					return PlaceFinder.findPlace(finalQuery);
				}

				@Override
				protected void done() {
					searchButton.setEnabled(true);
					try {
						List<Place> result = get();
						if (result != null && !result.isEmpty()) {
							addPlaces(result);
							if (placeCombo.isShowing()) {
								placeCombo.showPopup();
							}
						}
					} catch (Exception e) {
						// ignore
					}
				}
			}.execute();
		}
	}
}

