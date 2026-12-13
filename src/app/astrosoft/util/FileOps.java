/**
 * FileOps.java
 *
 * Created on December 28, 2002, 10:44 AM
 *
 * @author  E. Rajasekar
 */
package app.astrosoft.util;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.io.*;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileFilter;

import app.astrosoft.exception.AstrosoftException;
import app.astrosoft.pref.AstrosoftPref;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.dlg.OptionDialog;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;


public class FileOps {
	
	private static final Logger log = Logger.getLogger(FileOps.class.getName());

	private static final String CLIENT_PROP_FILTER_FIELD = "astrosoft.filterField";
	public static final String CLIENT_PROP_FILTER_TIMER = "astrosoft.filterTimer";

	public static enum FileDialogMode {OPEN, SAVE};

	/**
	 * FileFilter wrapper that filters both files and directories by case-insensitive
	 * partial filename while preserving delegate extension filtering on files.
	 */
	public static class SearchableFileFilter extends FileFilter {
		private final FileFilter delegate;
		private String query = "";

		public SearchableFileFilter(FileFilter delegate) {
			this.delegate = delegate;
		}

		public FileFilter getDelegate() {
			return delegate;
		}

		public void setQuery(String query) {
			this.query = (query == null) ? "" : query.trim().toLowerCase(Locale.ROOT);
		}

		public String getQuery() {
			return query;
		}

		@Override
		public boolean accept(File f) {
			if (f == null) {
				return false;
			}
			if (f.isDirectory()) {
				return query.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(query);
			}
			if (delegate != null && !delegate.accept(f)) {
				return false;
			}
			if (query.isEmpty()) {
				return true;
			}
			return f.getName().toLowerCase(Locale.ROOT).contains(query);
		}

		@Override
		public String getDescription() {
			return (delegate != null) ? delegate.getDescription() : "All Files (*.*)";
		}
	}
    
	
	/** Open's file dialog and returns selected file.
     * 
     * @param as parent
     * @param mode FileDialogMode - open, save
     * @return Selected file as String
     */
    public static String openFileDialog( Component parent, FileDialogMode mode, AstrosoftFileFilter... astrosoftFileFilters ) {

        if (GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")) {
            log.fine("openFileDialog skipped in headless/unattended mode: mode=" + mode);
            return null;
        }

    	AstrosoftPref pref = AstroSoft.getPreferences();
    	
    	String initialFile = pref.getAstrosoftFilesDir();
        log.fine("openFileDialog invoked: mode=" + mode + ", initialDir=" + initialFile);
    	
        JFileChooser fd = new JFileChooser( initialFile ) {
            @Override
            protected javax.swing.JDialog createDialog(Component parent) throws java.awt.HeadlessException {
                javax.swing.JDialog dlg = super.createDialog(parent);
                dlg.setAlwaysOnTop(true);
                final JTextField filterField = (JTextField) getClientProperty(CLIENT_PROP_FILTER_FIELD);
                final Timer filterTimer = (Timer) getClientProperty(CLIENT_PROP_FILTER_TIMER);
                dlg.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowOpened(java.awt.event.WindowEvent e) {
                        dlg.toFront();
                        if (filterField != null) {
                            SwingUtilities.invokeLater(() -> filterField.requestFocusInWindow());
                        } else {
                            dlg.requestFocus();
                        }
                    }

                    @Override
                    public void windowClosed(java.awt.event.WindowEvent e) {
                        if (filterTimer != null) {
                            filterTimer.stop();
                        }
                    }
                });
                return dlg;
            }
        };
        if (mode == FileDialogMode.OPEN) {
            installLiveFileNameFilter(fd);
        }
        UIUtil.setPanelBackground(fd, UIConsts.THEME_CLR);
        fd.setOpaque(true);
        
        if (astrosoftFileFilters != null && astrosoftFileFilters.length > 0) {
            boolean hasAllFiles = false;
            FileFilter firstFilter = null;
            for (AstrosoftFileFilter filter : astrosoftFileFilters) {
                FileFilter toAdd = (mode == FileDialogMode.OPEN) ? new SearchableFileFilter(filter) : filter;
                fd.addChoosableFileFilter(toAdd);
                if (firstFilter == null) {
                    firstFilter = toAdd;
                }
                if ("*".equals(filter.getExtension())) {
                    hasAllFiles = true;
                }
            }
            if (!hasAllFiles) {
                if (mode == FileDialogMode.SAVE) {
                    fd.setAcceptAllFileFilterUsed(false);
                } else {
                    fd.setAcceptAllFileFilterUsed(false);
                    fd.addChoosableFileFilter(new SearchableFileFilter(AstrosoftFileFilter.ALL_FILES));
                }
            }
            if (firstFilter != null) {
                fd.setFileFilter(firstFilter);
            }
        } else if (mode == FileDialogMode.OPEN) {
            fd.setAcceptAllFileFilterUsed(false);
            SearchableFileFilter all = new SearchableFileFilter(AstrosoftFileFilter.ALL_FILES);
            fd.addChoosableFileFilter(all);
            fd.setFileFilter(all);
        }
        
        String selectedFile = null;
        if (mode == FileDialogMode.OPEN){
        	selectedFile = showFileOpenDialog(parent, fd);
        }else if (mode == FileDialogMode.SAVE) {
        	selectedFile = showFileSaveDialog(parent, fd);
        }

        if (selectedFile != null) {
        	File parentDir = new File(selectedFile).getParentFile();
        	if (parentDir != null) {
        		pref.setAstrosoftFilesDir(parentDir.getAbsolutePath() + File.separator);
        	}
        }
        log.fine("openFileDialog completed: mode=" + mode + ", selectedFile=" + selectedFile);
        
        return selectedFile;
    }
    
    private static String showFileSaveDialog(Component parent, JFileChooser fd){
    	
    	while (true) {
    		
    		int returnVal = fd.showSaveDialog(parent);
        	
        	if (returnVal == JFileChooser.APPROVE_OPTION){
        		
        		String rawSelected = getSelectedFile(fd);
                if (rawSelected == null) {
                    continue;
                }
        		String selectedFile = sanitizeFilePath(rawSelected);

                if (new File(selectedFile).exists()){
                	int option = OptionDialog.showDialog(selectedFile + " already exists. \n Do you want to overwrite it ? " , JOptionPane.QUESTION_MESSAGE);
                	if (option == JOptionPane.YES_OPTION){
                		return selectedFile;
                	}
                }else{
                	return selectedFile;
                }
        	//Cancel clicked break out	
        	}else{
        		break;
        	}
    	}
    	
    	return null;
    	
    }
    
    private static String showFileOpenDialog(Component parent, JFileChooser fd){
    	
    	while(true){
    		
    		int returnVal = fd.showOpenDialog(parent);
        	
        	if (returnVal == JFileChooser.APPROVE_OPTION){
        		
        		String selectedFile = getSelectedFile(fd);
                if (selectedFile == null) {
                    continue;
                }
        		
        		if ( !(new File(selectedFile).exists()) ){
        			OptionDialog.showDialog(selectedFile + " does not exists. \n Please choose valid file. " , JOptionPane.ERROR_MESSAGE);
        		}
        		else {
        			return selectedFile;
        		}
        	}
        	//Cancel clicked break out
	    	else{
	    		break;
	    	}
    	}
    	return null;
    }

    /**
     * Replaces macOS/Windows reserved filename characters (including ':' which macOS Finder
     * displays as '/') with '-'.
     */
    public static String sanitizeFileName(String name) {
        if (name == null) {
            return "chart";
        }
        String sanitized = name.trim().replaceAll("[:/\\\\*?\"<>|]", "-").trim();
        return sanitized.isEmpty() ? "chart" : sanitized;
    }

    /**
     * Sanitizes only the file's basename while preserving its parent directory path.
     */
    public static String sanitizeFilePath(String path) {
        if (path == null || path.trim().isEmpty()) {
            return path;
        }
        File f = new File(path);
        String sanitizedName = sanitizeFileName(f.getName());
        File parentDir = f.getParentFile();
        return (parentDir != null) ? new File(parentDir, sanitizedName).getPath() : sanitizedName;
    }

    private static String getSelectedFile(JFileChooser fd){
        File selected = fd.getSelectedFile();
        if (selected == null) {
            return null;
        }
    	String selectedFile = selected.getAbsolutePath();
        return normalizeSelectedFile(selectedFile, fd.getFileFilter(), fd.getChoosableFileFilters());
    }

    /**
     * Attaches a live partial-name filter to JFileChooser's File Name field in OPEN mode,
     * filtering both files and folders while ignoring programmatic list-selection updates.
     */
    public static JTextField installLiveFileNameFilter(JFileChooser fd) {
        JTextField fileNameField = findFileNameField(fd);
        if (fileNameField == null) {
            log.fine("findFileNameField returned null; skipping live File Name filter");
            return null;
        }
        fileNameField.setToolTipText("Type partial file or folder name to filter; click a match to open");

        Timer debounceTimer = new Timer(150, e -> applyFilterQuery(fd, fileNameField.getText()));
        debounceTimer.setRepeats(false);
        fd.putClientProperty(CLIENT_PROP_FILTER_FIELD, fileNameField);
        fd.putClientProperty(CLIENT_PROP_FILTER_TIMER, debounceTimer);

        fileNameField.getDocument().addDocumentListener(new DocumentListener() {
            private void onUserEdit() {
                if (fileNameField.isFocusOwner()) {
                    debounceTimer.restart();
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                onUserEdit();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onUserEdit();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onUserEdit();
            }
        });

        fd.addPropertyChangeListener(JFileChooser.DIRECTORY_CHANGED_PROPERTY, evt -> {
            fileNameField.setText("");
            debounceTimer.stop();
            applyFilterQuery(fd, "");
        });

        return fileNameField;
    }

    public static JTextField findFileNameField(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextField && !(root instanceof JComboBox)) {
                return (JTextField) c;
            }
            if (c instanceof Container) {
                JTextField found = findFileNameField((Container) c);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    public static void applyFilterQuery(JFileChooser fd, String query) {
        String normalized = (query == null) ? "" : query.trim().toLowerCase(Locale.ROOT);
        boolean changed = false;
        for (FileFilter f : fd.getChoosableFileFilters()) {
            if (f instanceof SearchableFileFilter) {
                SearchableFileFilter sf = (SearchableFileFilter) f;
                if (!normalized.equals(sf.getQuery())) {
                    sf.setQuery(normalized);
                    changed = true;
                }
            }
        }
        if (changed) {
            log.fine("Applying file chooser filter query: \"" + normalized + "\"");
            fd.rescanCurrentDirectory();
        }
    }

    /**
     * Normalizes a chosen file path by appending the active filter's extension when
     * the path does not already end with an extension accepted by the active filter
     * or any sibling AstrosoftFileFilter in the dialog.
     */
    public static String normalizeSelectedFile(String selectedFile, FileFilter currentFilter, FileFilter[] choosableFilters) {
        if (selectedFile == null) {
            return null;
        }
        FileFilter unwrappedCurrent = unwrapFilter(currentFilter);
        if (unwrappedCurrent instanceof AstrosoftFileFilter) {
            AstrosoftFileFilter active = (AstrosoftFileFilter) unwrappedCurrent;
            String fileExtn = active.getExtension();
            if (!"*".equals(fileExtn)) {
                if (active.matchesExtension(selectedFile)) {
                    return selectedFile;
                }
                if (choosableFilters != null) {
                    for (FileFilter f : choosableFilters) {
                        FileFilter unwrapped = unwrapFilter(f);
                        if (unwrapped instanceof AstrosoftFileFilter && ((AstrosoftFileFilter) unwrapped).matchesExtension(selectedFile)) {
                            return selectedFile;
                        }
                    }
                }
                selectedFile = selectedFile + fileExtn;
            }
        }
        return selectedFile;
    }

    private static FileFilter unwrapFilter(FileFilter filter) {
        return (filter instanceof SearchableFileFilter) ? ((SearchableFileFilter) filter).getDelegate() : filter;
    }
    public static int getFromFile( String filename, int row, int col ) {

        int value = 0;

        try {
            java.io.InputStream is = FileOps.class.getResourceAsStream("/resources/" + filename);
            if (is == null) {
                is = FileOps.class.getResourceAsStream("/" + filename);
            }
            if (is == null && FileOps.class.getClassLoader() != null) {
                is = FileOps.class.getClassLoader().getResourceAsStream("resources/" + filename);
            }
            if (is == null) {
                java.io.File f = new java.io.File("resources/" + filename);
                if (f.exists()) {
                    is = new java.io.FileInputStream(f);
                }
            }
            if (is == null) {
                java.io.File f = new java.io.File("deploy/resources/" + filename);
                if (f.exists()) {
                    is = new java.io.FileInputStream(f);
                }
            }
            if (is == null) {
                return 0;
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            int lineno = 1;

            while ( lineno++ < row )
                br.readLine(  );

            String[] values = new String[30];
            java.util.StringTokenizer st =
                new java.util.StringTokenizer( br.readLine(  ), "," );
            int i = 0;

            while ( st.hasMoreTokens(  ) ) {
                values[i++] = st.nextToken(  );
            }

            value = Integer.parseInt( values[col - 1] );
            br.close();

        } catch ( IOException | NumberFormatException e ) {

            e.printStackTrace(  );

        } 
        return value;

    }
    
    public static void openDocument(String file) {
    	
    	String acrobatExecutable = AstroSoft.getPreferences().getAcrobatExecutable();
    	
    	if (acrobatExecutable == AstrosoftPref.defaultAcrobatExecutable){
    		throw new AstrosoftException("Acrobat Executable not initialized");
    	}
    	
    	String cmd[] = {acrobatExecutable ,file };
    	
		try {
		     Runtime.getRuntime().exec(cmd);
		} catch (Exception e) {
			 log.log(Level.SEVERE, "Error executing command " + cmd[0] , e);
		     throw new AstrosoftException("Could not run acrobat, reason : " + e.getMessage());
		}
    }
    
}


