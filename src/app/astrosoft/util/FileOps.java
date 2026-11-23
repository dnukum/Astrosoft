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
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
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
                dlg.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowOpened(java.awt.event.WindowEvent e) {
                        dlg.toFront();
                        dlg.requestFocus();
                    }
                });
                javax.swing.SwingUtilities.invokeLater(() -> {
                    dlg.toFront();
                    dlg.requestFocus();
                });
                return dlg;
            }
        };
        UIUtil.setPanelBackground(fd, UIConsts.THEME_CLR);
        fd.setOpaque(true);
        
        if (astrosoftFileFilters != null && astrosoftFileFilters.length > 0) {
            boolean hasAllFiles = false;
            for (AstrosoftFileFilter filter : astrosoftFileFilters) {
                fd.addChoosableFileFilter(filter);
                if ("*".equals(filter.getExtension())) {
                    hasAllFiles = true;
                }
            }
            if (mode == FileDialogMode.SAVE && !hasAllFiles) {
                fd.setAcceptAllFileFilterUsed(false);
            }
            fd.setFileFilter(astrosoftFileFilters[0]);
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
        		
        		String selectedFile = getSelectedFile(fd);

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

    private static String getSelectedFile(JFileChooser fd){
    	
    	String selectedFile = ( fd.getSelectedFile(  ) ).getAbsolutePath(  );
        return normalizeSelectedFile(selectedFile, fd.getFileFilter(), fd.getChoosableFileFilters());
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
        if (currentFilter instanceof AstrosoftFileFilter) {
            AstrosoftFileFilter active = (AstrosoftFileFilter) currentFilter;
            String fileExtn = active.getExtension();
            if (!"*".equals(fileExtn)) {
                if (active.matchesExtension(selectedFile)) {
                    return selectedFile;
                }
                if (choosableFilters != null) {
                    for (FileFilter f : choosableFilters) {
                        if (f instanceof AstrosoftFileFilter && ((AstrosoftFileFilter) f).matchesExtension(selectedFile)) {
                            return selectedFile;
                        }
                    }
                }
                selectedFile = selectedFile + fileExtn;
            }
        }
        return selectedFile;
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


