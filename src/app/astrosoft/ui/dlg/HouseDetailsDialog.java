/**
 * HouseDetailsDialog.java
 *
 * Floating, modeless, resizable dialog for comprehensive House PAC
 * (Placement, Aspect, Conjunction) analysis.
 */
package app.astrosoft.ui.dlg;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

import app.astrosoft.beans.PlanetaryInfo;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.Horoscope;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.HousePACView;

public class HouseDetailsDialog extends JDialog {

	private static final Dimension BASE_DEFAULT_SIZE = new Dimension(880, 520);
	private static final Dimension BASE_MIN_SIZE = new Dimension(620, 380);

	private static HouseDetailsDialog activeDialog;
	private static java.awt.Point lastLocation;

	private final HousePACView pacView;
	private Runnable onCloseCallback;

	public static HouseDetailsDialog getActiveDialog() {
		return activeDialog;
	}

	public static void closeActiveDialog() {
		if (activeDialog != null) {
			HouseDetailsDialog dlg = activeDialog;
			activeDialog = null;
			dlg.dispose();
		}
	}

	public static HouseDetailsDialog showDialog(Window owner, Horoscope horoscope, Runnable onClose) {
		HouseDetailsDialog dlg = new HouseDetailsDialog(owner, horoscope, onClose);
		dlg.setVisible(true);
		return dlg;
	}

	public HouseDetailsDialog(Window owner, Horoscope horoscope, Runnable onClose) {
		this(owner, horoscope != null ? horoscope.getPlanetaryInfo() : null,
				horoscope != null ? horoscope.getAscendant() : null, onClose);
	}

	public HouseDetailsDialog(Window owner, PlanetaryInfo planetaryInfo, Rasi ascendant, Runnable onClose) {
		super(owner != null ? owner : AstroSoft.getInstance(),
				AstroSoft.getPreferences().getLanguage() == Language.TAMIL ? "பாவ விவரங்கள் - PAC ஆய்வு" : "House Details - PAC Analysis",
				ModalityType.MODELESS);
		this.onCloseCallback = onClose;

		if (activeDialog != null && activeDialog != this) {
			activeDialog.dispose();
		}
		activeDialog = this;

		setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		setResizable(true);

		pacView = new HousePACView(planetaryInfo, ascendant);
		pacView.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(10), UIUtil.scalePx(12), UIUtil.scalePx(10), UIUtil.scalePx(12)));

		JScrollPane scroll = new JScrollPane(pacView,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setBorder(null);
		scroll.setOpaque(false);
		scroll.getViewport().setOpaque(false);

		getContentPane().setLayout(new BorderLayout());
		getContentPane().setBackground(UIConsts.getChartBackground());
		getContentPane().add(scroll, BorderLayout.CENTER);

		Dimension desiredSize = UIUtil.scaleDim(BASE_DEFAULT_SIZE);
		Dimension minSize = UIUtil.scaleDim(BASE_MIN_SIZE);
		setPreferredSize(desiredSize);
		setMinimumSize(minSize);
		pack();

		UIUtil.clampDialogBounds(this, desiredSize, lastLocation);

		addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override
			public void componentMoved(java.awt.event.ComponentEvent e) {
				if (isShowing()) {
					lastLocation = getLocation();
				}
			}
		});

		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (activeDialog == HouseDetailsDialog.this) {
					activeDialog = null;
				}
				if (onCloseCallback != null) {
					onCloseCallback.run();
				}
			}

			@Override
			public void windowClosed(WindowEvent e) {
				if (activeDialog == HouseDetailsDialog.this) {
					activeDialog = null;
				}
				if (onCloseCallback != null) {
					onCloseCallback.run();
				}
			}
		});
	}

	@Override
	public void dispose() {
		if (activeDialog == this) {
			activeDialog = null;
		}
		super.dispose();
	}

	public void setOnCloseCallback(Runnable onCloseCallback) {
		this.onCloseCallback = onCloseCallback;
	}

	public HousePACView getPACView() {
		return pacView;
	}

	public int getSelectedHouse() {
		return (pacView != null) ? pacView.getSelectedHouse() : 1;
	}

	public void setSelectedHouse(int houseNum) {
		if (pacView != null) {
			pacView.selectHouse(houseNum);
		}
	}
}
