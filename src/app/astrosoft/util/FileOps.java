/**
 * FileOps.java
 *
 * Created on December 28, 2002, 10:44 AM
 *
 * @author  E. Rajasekar
 */
package app.astrosoft.util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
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

	public static enum FileDialogMode {OPEN, SAVE};

	/**
	 * FileFilter wrapper that filters files by case-insensitive partial filename
	 * while always keeping directories visible for navigation.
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
				return true;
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

    	AstrosoftPref pref = AstroSoft.getPreferences();
    	
    	String initialFile = pref.getAstrosoftFilesDir();
    	
        JFileChooser fd = new JFileChooser( initialFile ) {
            @Override
            protected javax.swing.JDialog createDialog(Component parent) throws java.awt.HeadlessException {
                javax.swing.JDialog dlg = super.createDialog(parent);
                dlg.setAlwaysOnTop(true);
                final JTextField filterField;
                if (mode == FileDialogMode.OPEN) {
                    filterField = installLiveFileNameFilter(this);
                } else {
                    filterField = null;
                }
                dlg.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowOpened(java.awt.event.WindowEvent e) {
                        dlg.toFront();
                        if (filterField != null) {
                            filterField.requestFocusInWindow();
                        } else {
                            dlg.requestFocus();
                        }
                    }
                });
                javax.swing.SwingUtilities.invokeLater(() -> {
                    dlg.toFront();
                    if (filterField != null) {
                        filterField.requestFocusInWindow();
                    } else {
                        dlg.requestFocus();
                    }
                });
                return dlg;
            }
        };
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
        	pref.setAstrosoftFilesDir(fd.getSelectedFile().getParentFile().getAbsolutePath() + File.separator);
        }
        
        return selectedFile;
    }
    
    private static String showFileSaveDialog(Component parent, JFileChooser fd){
    	
    	while (true) {
    		
    		int returnVal = fd.showSaveDialog(parent);
        	
        	if (returnVal == JFileChooser.APPROVE_OPTION){
        		
        		String selectedFile = sanitizeFilePath(getSelectedFile(fd));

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
    	
    	String selectedFile = ( fd.getSelectedFile(  ) ).getAbsolutePath(  );
        return normalizeSelectedFile(selectedFile, fd.getFileFilter(), fd.getChoosableFileFilters());
    }

    private static JTextField installLiveFileNameFilter(JFileChooser fd) {
        JTextField fileNameField = findFileNameField(fd);
        if (fileNameField == null) {
            return null;
        }
        fileNameField.setToolTipText("Type partial file name to filter; clear to show all");

        Timer debounceTimer = new Timer(150, e -> applyFilterQuery(fd, fileNameField.getText()));
        debounceTimer.setRepeats(false);

        fileNameField.getDocument().addDocumentListener(new DocumentListener() {
            private void onUserEdit() {
                if (fileNameField.isFocusOwner() || fileNameField.getText().isEmpty()) {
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
            debounceTimer.stop();
            applyFilterQuery(fd, "");
        });

        return fileNameField;
    }

    private static void applyFilterQuery(JFileChooser fd, String query) {
        for (FileFilter f : fd.getChoosableFileFilters()) {
            if (f instanceof SearchableFileFilter) {
                ((SearchableFileFilter) f).setQuery(query);
            }
        }
        fd.rescanCurrentDirectory();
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
    	
    	Process p = null;
    	
    	String acrobatExecutable = AstroSoft.getPreferences().getAcrobatExecutable();
    	
    	if (acrobatExecutable == AstrosoftPref.defaultAcrobatExecutable){
    		throw new AstrosoftException("Acrobat Executable not initialized");
    	}
    	
    	String cmd[] = {acrobatExecutable ,file };
    	
    	//String cmd[] = { "open" ,file };
		try {
		     p = Runtime.getRuntime().exec(cmd);
		} catch (Exception e) {
			 log.log(Level.SEVERE, "Error executing command " + cmd[0] , e);
		     throw new AstrosoftException("Could not run acrobat, reason : " + e.getMessage());
		}
    	  
    	/*StringBuilder sb = new StringBuilder();  
    	BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
    	
    	try {
	    	String line = br.readLine();
	    	while(line != null){
	    		sb.append(line);
	    		line = br.readLine();
	    	}
    	}catch(IOException e){
    		log.log(Level.SEVERE, "Error in reading command  " + cmd[0] + " output ", e);
    	}finally{
    		
    		try {
    			br.close();
    		}catch(IOException ie){
    			log.log(Level.SEVERE, "Exception in closing command output " , ie);
    		}
    	}*/
    	
   
    }
    
    public static void main(String[] args) {
		/*String url = "RasiKuta.txt";
		
		System.out.println(FileOps.getFromFile(url,1,1));
		*/
    	
    	//System.out.println(openDocument("C:/Astrosoft/samples/astrosoft.pdf"));
    	
	}

    
}


