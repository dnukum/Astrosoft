/**
 * TablePanel.java
 * Created On 2006, Mar 2, 2006 3:55:32 PM
 * @author E. Rajasekar
 */

package app.astrosoft.ui.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;

import javax.swing.JLabel;
import javax.swing.JPanel;

import app.astrosoft.ui.comp.TitleLabel;

public abstract class AstrosoftView extends JPanel {
	
	protected Dimension viewSize;
	private int headerHeight = 50;
	private JPanel header;
	private static Point defaultLoc =  new Point(100, 20);
	
	public AstrosoftView(String title, Dimension viewSize) {
		this(title, viewSize, defaultLoc);
	}
	
	public AstrosoftView(String title, Dimension viewSize, Point loc){
		this(viewSize, loc);
		Dimension effectiveSize = app.astrosoft.ui.util.UIUtil.scaleDim(viewSize);
		header = new JPanel();
		JLabel label = new TitleLabel(title);
		label.setFont(app.astrosoft.ui.util.UIUtil.getFont("Verdana", Font.BOLD, 16));
		header.add(label);
		int headerW = effectiveSize.width;
		if (app.astrosoft.ui.util.UIUtil.getUiScalePercent() > 100) {
			int labelW = label.getPreferredSize().width + app.astrosoft.ui.util.UIUtil.scalePx(16);
			if (labelW > headerW) {
				headerW = labelW;
				Dimension panelSize = new Dimension(headerW, effectiveSize.height + app.astrosoft.ui.util.UIUtil.scalePx(40));
				setSize(panelSize);
				setPreferredSize(panelSize);
			}
		}
		header.setPreferredSize(new Dimension(headerW, app.astrosoft.ui.util.UIUtil.scalePx(headerHeight)));
		add(header, BorderLayout.PAGE_START);
	}
	
	public AstrosoftView(Dimension viewSize, Point loc) {
		this.viewSize = viewSize;
		Dimension effectiveSize = app.astrosoft.ui.util.UIUtil.scaleDim(viewSize);
		Dimension panelSize = new Dimension(effectiveSize.width, effectiveSize.height + app.astrosoft.ui.util.UIUtil.scalePx(40));
		setLayout(new BorderLayout());
		setLocation(loc);
		setSize(panelSize);
		setPreferredSize(panelSize);
	}

	/** Updates view and header dimensions from already-scaled content size without re-scaling. */
	protected void setRawContentSize(Dimension rawContentSize) {
		if (rawContentSize == null) {
			return;
		}
		int hdrH = header != null ? header.getPreferredSize().height : app.astrosoft.ui.util.UIUtil.scalePx(headerHeight);
		int hdrW = header != null ? header.getPreferredSize().width : 0;
		int w = Math.max(rawContentSize.width, hdrW);
		if (header != null) {
			header.setPreferredSize(new Dimension(w, hdrH));
		}
		Dimension panelSize = new Dimension(w, rawContentSize.height + hdrH);
		setSize(panelSize);
		setPreferredSize(panelSize);
	}
	
	/*public AstrosoftView(Dimension viewSize, Point loc) {
		this(viewSize, loc);
		JPanel header = new JPanel();
		header.add(table);
		header.setPreferredSize(new Dimension(viewSize.width, headerHeight));
		add(header, BorderLayout.PAGE_START);
	}*/
}
