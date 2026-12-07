/**
 * AshtavargaDialog.java
 *
 * Floating, modeless, resizable dialog for the 8-Chart Ashtavarga Grid
 * (Sarva Ashtakavarga + 7 planetary Bhinnashtakavargas).
 */
package app.astrosoft.ui.dlg;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;

import app.astrosoft.consts.AshtavargaName;
import app.astrosoft.consts.Language;
import app.astrosoft.consts.Planet;
import app.astrosoft.consts.Rasi;
import app.astrosoft.core.Ashtavarga;
import app.astrosoft.core.Horoscope;
import app.astrosoft.ui.AstroSoft;
import app.astrosoft.ui.util.UIConsts;
import app.astrosoft.ui.util.UIUtil;
import app.astrosoft.ui.view.AshtavargaView;

public class AshtavargaDialog extends JDialog {

	private static final Dimension BASE_DEFAULT_SIZE = new Dimension(924, 468);
	private static final Dimension BASE_MIN_SIZE = new Dimension(900, 448);

	private static AshtavargaDialog activeDialog;
	private static java.awt.Point lastLocation;

	private final JPanel ashtavargaPanel;
	private Runnable onCloseCallback;

	public static AshtavargaDialog getActiveDialog() {
		return activeDialog;
	}

	public static void closeActiveDialog() {
		if (activeDialog != null) {
			AshtavargaDialog dlg = activeDialog;
			activeDialog = null;
			dlg.dispose();
		}
	}

	public static AshtavargaDialog showDialog(Window owner, Horoscope horoscope, Runnable onClose) {
		AshtavargaDialog dlg = new AshtavargaDialog(owner, horoscope, onClose);
		dlg.setVisible(true);
		return dlg;
	}

	public static AshtavargaDialog showDialog(Window owner, Ashtavarga ashtavarga, Rasi ascendant, Rasi moonRasi,
			EnumMap<Planet, Rasi> planetRasis, Runnable onClose) {
		AshtavargaDialog dlg = new AshtavargaDialog(owner, ashtavarga, ascendant, moonRasi, planetRasis, onClose);
		dlg.setVisible(true);
		return dlg;
	}

	public AshtavargaDialog(Window owner, Horoscope horoscope, Runnable onClose) {
		this(owner, horoscope != null ? horoscope.getAshtaVarga() : null,
				horoscope != null ? horoscope.getAscendant() : null,
				horoscope != null ? horoscope.getRasi() : null,
				horoscope != null ? horoscope.getPlanetRasis() : null, onClose);
	}

	public AshtavargaDialog(Window owner, Ashtavarga ashtavarga, Rasi ascendant, Rasi moonRasi,
			EnumMap<Planet, Rasi> planetRasis, Runnable onClose) {
		super(owner != null ? owner : AstroSoft.getInstance(),
				AstroSoft.getPreferences().getLanguage() == Language.TAMIL ? "அஷ்டவர்க்கம்" : "Ashtavarga",
				ModalityType.MODELESS);
		this.onCloseCallback = onClose;

		if (activeDialog != null && activeDialog != this) {
			activeDialog.dispose();
		}
		activeDialog = this;

		setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		setResizable(true);

		ashtavargaPanel = AshtavargaView.createAshtavargaGridPanel(ashtavarga, ascendant, moonRasi, planetRasis);

		JScrollPane scroll = new JScrollPane(ashtavargaPanel,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setBorder(null);
		scroll.setOpaque(false);
		scroll.getViewport().setOpaque(false);

		JPanel content = (JPanel) getContentPane();
		content.setLayout(new BorderLayout());
		content.setBackground(UIConsts.getChartBackground());
		content.setBorder(BorderFactory.createEmptyBorder(
				UIUtil.scalePx(10), UIUtil.scalePx(14), UIUtil.scalePx(14), UIUtil.scalePx(14)));
		content.add(scroll, BorderLayout.CENTER);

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
				if (activeDialog == AshtavargaDialog.this) {
					activeDialog = null;
				}
				if (onCloseCallback != null) {
					onCloseCallback.run();
				}
			}

			@Override
			public void windowClosed(WindowEvent e) {
				if (activeDialog == AshtavargaDialog.this) {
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

	public JPanel getAshtavargaPanel() {
		return ashtavargaPanel;
	}

	public int getSelectedTab() {
		AshtavargaView.PillTabBar pillBar = AshtavargaView.getPillTabBar(ashtavargaPanel);
		return (pillBar != null) ? pillBar.getSelectedTab() : 0;
	}

	public void setSelectedTab(int tabIndex) {
		AshtavargaView.PillTabBar pillBar = AshtavargaView.getPillTabBar(ashtavargaPanel);
		if (pillBar != null) {
			pillBar.selectTab(tabIndex);
		}
	}

	public AshtavargaName getSelectedTarget() {
		AshtavargaView.PrastharaCardPanel prasthara = AshtavargaView.getPrastharaCardPanel(ashtavargaPanel);
		return (prasthara != null) ? prasthara.getSelectedTarget() : null;
	}

	public void setSelectedTarget(AshtavargaName target) {
		if (target == null) return;
		AshtavargaView.PrastharaCardPanel prasthara = AshtavargaView.getPrastharaCardPanel(ashtavargaPanel);
		if (prasthara != null) {
			prasthara.selectTarget(target);
		}
	}
}
