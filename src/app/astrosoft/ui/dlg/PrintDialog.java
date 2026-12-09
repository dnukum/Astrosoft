/**
 * PrintDialog.java
 * Created On 2007, Sep 7, 2007 2:42:13 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.dlg;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.FutureTask;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.border.Border;
import javax.swing.border.EtchedBorder;

import app.astrosoft.beans.MuhurtaProfile;
import app.astrosoft.core.Horoscope;
import app.astrosoft.core.MuhurtaDocument;
import app.astrosoft.core.MyMuhurta;
import app.astrosoft.core.PanchangList;
import app.astrosoft.export.AstrosoftExporter;
import app.astrosoft.export.FOPTransformer;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.comp.CalendarSpinner;
import app.astrosoft.ui.comp.DateListener;
import app.astrosoft.ui.comp.ProgressBarPanel;
import app.astrosoft.ui.comp.ProgressListener;
import app.astrosoft.ui.comp.modern.ModernButton;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.MyMuhurtaView;
import app.astrosoft.ui.view.ViewManager.View;
import app.astrosoft.util.AstroUtil;
import app.astrosoft.util.AstrosoftFileFilter;
import app.astrosoft.util.FileOps;

public class PrintDialog extends AstrosoftDialog {

	private static final Logger log = Logger.getLogger(PrintDialog.class.getName());
	
	private static final Dimension dlgSize = new Dimension(480, 235);

	private static final Dimension extDlgSize = new Dimension(480, 290);

	private static final Dimension progressSize = new Dimension(dlgSize.width - 60, 25);

	private static final String defaultPath = AstroSoft.getPreferences().getAstrosoftFilesDir();

	private static SimpleDateFormat df = new SimpleDateFormat("MMM");

	private JTextField outputFileField;

	private JPanel progressContainer;

	private JPanel buttonPanel;

	private JComboBox printTypes;

	private JCheckBox chkPdf = new JCheckBox("PDF", true);
	private JCheckBox chkMd = new JCheckBox("Markdown (.md)", false);
	private JCheckBox chkXml = new JCheckBox("XML (.xml)", false);

	private JButton print;

	private JButton cancel;

	private Window panInputWindow;
	
	private boolean windowShown = false;

	private JCheckBox fullYear = new JCheckBox("Full Year", false);

	private CalendarSpinner spinner;

	private boolean isAnyFormatSelected() {
		return (chkPdf != null && chkPdf.isSelected()) ||
		       (chkMd != null && chkMd.isSelected()) ||
		       (chkXml != null && chkXml.isSelected());
	}

	private void updatePrintButtonState() {
		if (print != null) {
			print.setEnabled(isAnyFormatSelected());
		}
	}

	private String getPreferredExtension() {
		if (chkPdf != null && chkPdf.isSelected()) {
			return ".pdf";
		} else if (chkMd != null && chkMd.isSelected()) {
			return ".md";
		} else if (chkXml != null && chkXml.isSelected()) {
			return ".xml";
		}
		return ".pdf";
	}

	private JButton arrow = new JButton(UIUtil.createImageIcon("calendar"));
	
	public PrintDialog(AstroSoft parent){
		super(parent, "Print ", dlgSize);
		addComponents();
		setVisible(true);
	}

	@Override
	public void setVisible(boolean visible) {
		if (visible && (java.awt.GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended"))) {
			return;
		}
		super.setVisible(visible);
	}

	public AstrosoftExporter.Type getSelectedPrintType() {
		return (AstrosoftExporter.Type) printTypes.getSelectedItem();
	}

	public boolean isPanchangOptionsEnabled() {
		return arrow.isEnabled();
	}

	public String getOutputFilePath() {
		return outputFileField != null ? outputFileField.getText() : null;
	}

	@Override
	public void resetSize(Dimension size) {
		super.resetSize(size);
		getContentPane().revalidate();
	}

	private void addComponents() {
		Color bg = UIConsts.getChartBackground();
		dlgPanel.setLayout(new BorderLayout(0, 0));
		dlgPanel.setBackground(bg);

		JPanel bodyPanel = createPrintBodyPanel(bg);

		buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 10));
		buttonPanel.setBackground(bg);
		buttonPanel.setBorder(BorderFactory.createEmptyBorder(2, 16, 12, 16));

		print = ModernButton.createPrimary("Print", UIConsts.getPrimaryAccentColor());
		if (UIUtil.getUiScalePercent() <= 100) {
			print.setPreferredSize(new Dimension(95, 32));
		}
		print.addActionListener(e -> printClicked());

		cancel = ModernButton.createSecondary("Cancel");
		if (UIUtil.getUiScalePercent() <= 100) {
			cancel.setPreferredSize(new Dimension(95, 32));
		}
		cancel.addActionListener(closeListener);

		buttonPanel.add(print);
		buttonPanel.add(cancel);

		if (UIUtil.getUiScalePercent() > 100) {
			setScrollableBodyAndFooter(bodyPanel, buttonPanel);
		} else {
			dlgPanel.add(bodyPanel, BorderLayout.CENTER);
			dlgPanel.add(buttonPanel, BorderLayout.SOUTH);
			add(dlgPanel);
		}

		setBackground(bg);
		resetSize(dlgSize);
		updatePrintButtonState();
	}

	private JPanel createPrintBodyPanel(Color bg) {
		initPrintTypesCombo();

		Font labelFont = UIUtil.getFont();
		if (labelFont == null) {
			labelFont = UIUtil.getFont(Font.PLAIN, 12);
		}
		Font boldLabelFont = labelFont.deriveFont(Font.BOLD);

		JPanel bodyPanel = new JPanel(new GridBagLayout());
		bodyPanel.setBackground(bg);
		bodyPanel.setBorder(BorderFactory.createEmptyBorder(14, 18, 6, 18));

		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(6, 4, 6, 4);
		gbc.anchor = GridBagConstraints.WEST;

		// Row 0: Print type + calendar arrow
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.weightx = 0;
		gbc.fill = GridBagConstraints.NONE;
		JLabel printLbl = new JLabel("Print");
		printLbl.setFont(boldLabelFont);
		bodyPanel.add(printLbl, gbc);

		arrow.setEnabled(AstrosoftExporter.Type.Panchang.equals(printTypes.getSelectedItem()));
		arrow.addActionListener(e -> arrowClicked());

		JPanel comboPanel = new JPanel(new BorderLayout(6, 0));
		comboPanel.setOpaque(false);
		comboPanel.add(printTypes, BorderLayout.CENTER);
		comboPanel.add(arrow, BorderLayout.EAST);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		bodyPanel.add(comboPanel, gbc);

		// Row 1: Format checkboxes
		gbc.gridx = 0;
		gbc.gridy = 1;
		gbc.weightx = 0;
		gbc.fill = GridBagConstraints.NONE;
		JLabel formatLbl = new JLabel("Format");
		formatLbl.setFont(boldLabelFont);
		bodyPanel.add(formatLbl, gbc);

		chkPdf.setOpaque(false);
		chkMd.setOpaque(false);
		chkXml.setOpaque(false);
		ActionListener formatListener = e -> formatChanged();
		chkPdf.addActionListener(formatListener);
		chkMd.addActionListener(formatListener);
		chkXml.addActionListener(formatListener);

		JPanel formatPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
		formatPanel.setOpaque(false);
		formatPanel.add(chkPdf);
		formatPanel.add(chkMd);
		formatPanel.add(chkXml);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		bodyPanel.add(formatPanel, gbc);

		// Row 2: Output File field + Browse button
		gbc.gridx = 0;
		gbc.gridy = 2;
		gbc.weightx = 0;
		gbc.fill = GridBagConstraints.NONE;
		JLabel outputLbl = new JLabel("Output File");
		outputLbl.setFont(boldLabelFont);
		bodyPanel.add(outputLbl, gbc);

		outputFileField = new JTextField(24);
		String defaultFile = getDefaultFile();
		if (defaultFile != null) {
			outputFileField.setText(defaultFile);
		}
		Border fieldBorder = BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(190, 195, 200), 1),
				BorderFactory.createEmptyBorder(4, 8, 4, 8));
		outputFileField.setBorder(fieldBorder);

		JButton browseBtn = ModernButton.createSecondary("Browse");
		if (UIUtil.getUiScalePercent() <= 100) {
			browseBtn.setPreferredSize(new Dimension(82, 28));
		}
		browseBtn.addActionListener(e -> {
			String selectedFile = FileOps.openFileDialog(
					PrintDialog.this, FileOps.FileDialogMode.SAVE,
					AstrosoftFileFilter.PDF_EXTN, AstrosoftFileFilter.MD_EXTN, AstrosoftFileFilter.XML_EXTN);
			if (selectedFile != null) {
				outputFileField.setText(selectedFile);
			}
		});

		JPanel fileRow = new JPanel(new BorderLayout(8, 0));
		fileRow.setOpaque(false);
		fileRow.add(outputFileField, BorderLayout.CENTER);
		fileRow.add(browseBtn, BorderLayout.EAST);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		bodyPanel.add(fileRow, gbc);

		// Row 3: Progress bar slot (populated only while printing)
		progressContainer = new JPanel(new BorderLayout());
		progressContainer.setOpaque(false);
		gbc.gridx = 0;
		gbc.gridy = 3;
		gbc.gridwidth = 2;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		bodyPanel.add(progressContainer, gbc);

		return bodyPanel;
	}

	protected void printClicked() {
		if (!isAnyFormatSelected()) {
			return;
		}
		
		String outputFile = getOutputFilePath();
		
		if (outputFile == null || outputFile.isEmpty()){
			OptionDialog.showDialog("Please choose valid file " , JOptionPane.ERROR_MESSAGE);
			return;
		}

		String basePath = FileOps.sanitizeFilePath(outputFile).replaceAll("(?i)\\.(pdf|md|xml)$", "");
		String targetExt = getPreferredExtension();
		outputFile = basePath + targetExt;
		outputFileField.setText(outputFile);
		
		setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		print.setEnabled(false);
		cancel.setEnabled(false);
		
		AstrosoftExporter.Type type = (AstrosoftExporter.Type)printTypes.getSelectedItem();
		
		FutureTask<Object> printTask = null;
		
		if (type.equals(AstrosoftExporter.Type.Muhurta)){
			printTask = exportMuhurta(outputFile, chkPdf.isSelected(), chkMd.isSelected(), chkXml.isSelected());
		}else if (type.equals(AstrosoftExporter.Type.Horosocope)){
			printTask = AstrosoftExporter.export(AstrosoftExporter.Type.Horosocope, parent.getHoroscope(), outputFile, chkPdf.isSelected(), chkMd.isSelected(), chkXml.isSelected());
		}else if (type.equals(AstrosoftExporter.Type.MarriageMatch)){
			printTask = AstrosoftExporter.export(AstrosoftExporter.Type.MarriageMatch, parent.getCompatibility(), outputFile, chkPdf.isSelected(), chkMd.isSelected(), chkXml.isSelected());
		}else if (type.equals(AstrosoftExporter.Type.Compatibility) || type.equals(AstrosoftExporter.Type.Compactibility)){
			printTask = AstrosoftExporter.export(AstrosoftExporter.Type.Compatibility, parent.getCompatibility(), outputFile, chkPdf.isSelected(), chkMd.isSelected(), chkXml.isSelected());
		}else if (type.equals(AstrosoftExporter.Type.Panchang)){
			
			closePanInputWindow();
			PanchangList panchang = null;
			Calendar panCal = (spinner != null) ? AstroUtil.getCalendar(spinner.getSelectedDate()) : AstroUtil.getCalendar();
			
			if (fullYear.isSelected()){
				panchang = new PanchangList(panCal.get(Calendar.YEAR));
			}else{
				panchang = new PanchangList(panCal.get(Calendar.YEAR), panCal.get(Calendar.MONTH));
			}
			
			printTask = AstrosoftExporter.export(type, panchang, outputFile, chkPdf.isSelected(), chkMd.isSelected(), chkXml.isSelected());
		}
		
		ProgressListener listener = new ProgressListener(){

			public void completed() {
				printCompleted();	
			}
			
		};
		
		ProgressBarPanel pbarPanel = new ProgressBarPanel(progressSize, printTask, "Printing", listener);
		
		refresh(pbarPanel);
	}

	protected void printCompleted() {
		setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
		updatePrintButtonState();
		cancel.setEnabled(true);
		refresh();
	}

	private void initPrintTypesCombo() {
		printTypes = new JComboBox();
		printTypes.addItemListener(new ItemListener() {
			public void itemStateChanged(ItemEvent e) {
				if (AstrosoftExporter.Type.Panchang.equals(printTypes.getSelectedItem())) {
					arrow.setEnabled(true);
				} else {
					arrow.setEnabled(false);
				}
				if (outputFileField != null) {
					outputFileField.setText(getDefaultFile());
				}
			}
		});

		if (parent.getCurrentView() == View.MY_MUHURTA_VIEW || parent.hasMyMuhurtaView()) {
			printTypes.addItem(AstrosoftExporter.Type.Muhurta);
		}
		if (parent.getHoroscope() != null) {
			printTypes.addItem(AstrosoftExporter.Type.Horosocope);
		}
		if (parent.getCompatibility() != null) {
			if (parent.getCompatibility().hasHoroscope()) {
				printTypes.addItem(AstrosoftExporter.Type.MarriageMatch);
			} else {
				printTypes.addItem(AstrosoftExporter.Type.Compatibility);
			}
		}
		printTypes.addItem(AstrosoftExporter.Type.Panchang);

		View currentView = parent.getCurrentView();
		if (currentView == View.MY_MUHURTA_VIEW) {
			printTypes.setSelectedItem(AstrosoftExporter.Type.Muhurta);
		} else if ((currentView == View.MARRIAGE_MATCH_VIEW || currentView == View.COMPATIBILITY_VIEW)
				&& parent.getCompatibility() != null) {
			printTypes.setSelectedItem(parent.getCompatibility().hasHoroscope()
					? AstrosoftExporter.Type.MarriageMatch
					: AstrosoftExporter.Type.Compatibility);
		} else if (currentView == View.PANCHANG_VIEW) {
			printTypes.setSelectedItem(AstrosoftExporter.Type.Panchang);
		} else if (parent.getHoroscope() != null) {
			printTypes.setSelectedItem(AstrosoftExporter.Type.Horosocope);
		} else {
			printTypes.setSelectedItem(AstrosoftExporter.Type.Panchang);
		}
	}

	private void formatChanged() {
		updatePrintButtonState();
		if (outputFileField != null) {
			String currentPath = outputFileField.getText();
			if (currentPath != null && !currentPath.isEmpty()) {
				String targetExt = getPreferredExtension();
				currentPath = currentPath.replaceAll("(?i)\\.(pdf|md|xml)$", "") + targetExt;
				outputFileField.setText(currentPath);
			}
		}
	}
	
	protected void arrowClicked() {
		
		if (!windowShown) {
			panInputWindow = createPanchangInputWindow();
			UIUtil.setWindowLocation(panInputWindow, printTypes);
			panInputWindow.setVisible(true);
			windowShown = true;
		}else {
			closePanInputWindow();
		}
		
	}

	private void closePanInputWindow(){
		
		if (panInputWindow != null){
			panInputWindow.dispose();
			windowShown = false;
		}
		
	}
	
	private void refresh(JPanel panel) {
		if (progressContainer == null) {
			return;
		}
		progressContainer.removeAll();
		if (panel != null) {
			progressContainer.add(panel, BorderLayout.CENTER);
			resetSize(extDlgSize);
		} else {
			resetSize(dlgSize);
		}
		progressContainer.revalidate();
		progressContainer.repaint();
	}
	
	private void refresh(){
		refresh(null);
	}
	
	private String getDefaultFile(){
		
	    app.astrosoft.export.AstrosoftExporter.Type type = (app.astrosoft.export.AstrosoftExporter.Type)printTypes.getSelectedItem();
		String file = null;
		if (type != null) {
			if (type.equals(AstrosoftExporter.Type.Muhurta)){
				file = getMuhurtaOutputFile();
			}else if (type.equals(AstrosoftExporter.Type.Horosocope)){
				file = parent.getHoroscope().createDocumentName();
			}else if (type.equals(AstrosoftExporter.Type.MarriageMatch)){
				if (parent.getCompatibility() != null) {
					file = parent.getCompatibility().createDocumentName("MarriageMatch");
				}
			}else if (type.equals(AstrosoftExporter.Type.Compatibility) || type.equals(AstrosoftExporter.Type.Compactibility)){
				if (parent.getCompatibility() != null) {
					file = parent.getCompatibility().createDocumentName("MarriageCompatibility");
				}
			}else if (type.equals(AstrosoftExporter.Type.Panchang)) {
				file = getPanchangOutputFile(null);
			}
		}
		
		if (file != null) {
			file = file.replaceAll("(?i)\\.pdf$", getPreferredExtension());
		}
		
		return file;
	}

	private String getMuhurtaOutputFile() {
		String baseDir = AstroSoft.getPreferences().getAstrosoftFilesDir();
		if (parent.getMyMuhurtaView() != null) {
			MuhurtaDocument doc = parent.getMyMuhurtaView().getDocument();
			if (doc != null) {
				if (doc.getFilePath() != null) {
					String name = new File(doc.getFilePath()).getName().replaceAll("(?i)\\.(asm|ash|xml)$", "");
					return baseDir + FileOps.sanitizeFileName(name) + "_Muhurta.pdf";
				} else if (doc.getName() != null && !doc.getName().trim().isEmpty()) {
					return baseDir + FileOps.sanitizeFileName(doc.getName().trim().replaceAll("\\s+", "_")) + "_Muhurta.pdf";
				}
			}
		}
		return baseDir + "Muhurta.pdf";
	}

	private FutureTask<Object> exportMuhurta(final String outputFile, final boolean exportPdf, final boolean exportMd, final boolean exportXml) {
		Runnable r = new Runnable() {
			public void run() {
				try {
					MyMuhurtaView view = parent.getMyMuhurtaView();
					MuhurtaDocument doc = (view != null) ? view.getDocument() : null;
					MyMuhurta muhurta = (view != null) ? view.getOrCreateMuhurta() : null;

					String baseName = outputFile.replaceAll("(?i)\\.(pdf|md|xml)$", "");
					String pdfFile = baseName + ".pdf";
					String mdFile = baseName + ".md";
					String xmlFile = baseName + ".xml";

					if (exportXml && doc != null) {
						doc.saveToFile(xmlFile);
						log.info("Saved Muhurta XML to: " + xmlFile);
					}

					if (exportMd && muhurta != null) {
						StringBuilder sb = new StringBuilder();
						String titleName = (doc != null && doc.getName() != null) ? doc.getName() : "Muhurta";
						sb.append("# Muhurta Analysis: ").append(titleName).append("\n\n");
						MuhurtaProfile p1 = doc != null ? doc.getPerson1() : null;
						MuhurtaProfile p2 = doc != null ? doc.getPerson2() : null;
						sb.append(muhurta.getSummaryText(p1, p2));
						if (doc != null && doc.getNotes() != null && !doc.getNotes().trim().isEmpty()) {
							sb.append("\n\n## Notes\n\n");
							String cleanNotes = doc.getNotes().replaceAll("<[^>]*>", "\n").replaceAll("&nbsp;", " ").trim();
							sb.append(cleanNotes).append("\n");
						}
						try (java.io.Writer w = new java.io.BufferedWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(mdFile), java.nio.charset.StandardCharsets.UTF_8))) {
							w.write(sb.toString());
						}
						log.info("Saved Muhurta Markdown to: " + mdFile);
					}

					if (exportPdf && muhurta != null) {
						Horoscope eventH = muhurta.getEventHoroscope();
						if (doc != null && doc.getNotes() != null) {
							eventH.setNotes(doc.getNotes());
						}
						File tempXml = File.createTempFile("muhurta_export_", ".xml");
						tempXml.deleteOnExit();
						try {
							AstrosoftExporter.export2Xml(AstrosoftExporter.Type.Horosocope, eventH, tempXml.getAbsolutePath());
							FOPTransformer.exportToPDF(tempXml.getAbsolutePath(), AstrosoftExporter.Type.Horosocope.getTemplate(), pdfFile);
							log.info("Exported Muhurta PDF to: " + pdfFile);
						} finally {
							if (tempXml.exists()) tempXml.delete();
						}
					}
				} catch (Exception e) {
					log.log(java.util.logging.Level.SEVERE, "Muhurta export failed", e);
					throw new RuntimeException(e);
				}
			}
		};

		FutureTask<Object> task = new FutureTask<Object>(r, null);
		new Thread(task).start();
		return task;
	}
	
	private Window createPanchangInputWindow(){
		
		JWindow window = new JWindow(this);
		
		Container windowPane = window.getContentPane(  );
		
		windowPane.setLayout(new BorderLayout());
		
		spinner = new CalendarSpinner(CalendarSpinner.FMT_MONTH_YEAR);
		
		spinner.addDateListener( new DateListener () {

			public void dateChanged(Date date) {
				
				if (outputFileField != null) {
					outputFileField.setText(getPanchangOutputFile(date));
				}
			}
			
		});
		
		JPanel panChooser = spinner.getChooser();
		JPanel p = new JPanel();
		
		p.add(panChooser);
		p.add(fullYear);
		
		p.setBackground(UIConsts.CAL_COMBO_BACKGROUND);
		p.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED));
		
		windowPane.add(p, BorderLayout.CENTER);
		
		window.pack();
		
		fullYear.addActionListener(new ActionListener(){

			public void actionPerformed(ActionEvent e) {
				if (outputFileField != null) {
					outputFileField.setText(getPanchangOutputFile(spinner.getSelectedDate()));
				}
			}
		});
		return window;
	}
	
	private String getPanchangOutputFile(Date date){
		
		StringBuilder sb = new StringBuilder(defaultPath);
		sb.append("Panchang");
		
		Calendar cal = (date != null) ? AstroUtil.getCalendar(date) : AstroUtil.getCalendar();
			
		if (!fullYear.isSelected()){
			sb.append("_");
			sb.append(df.format(cal.getTime()));
		}
		
		sb.append("_");
		sb.append(cal.get(Calendar.YEAR));
		
		sb.append(getPreferredExtension());
		return sb.toString();
		
	}
}
