package com.vinnyvangogh.combatvitals;

import static com.vinnyvangogh.combatvitals.PanelStyle.*;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;

/**
 * A small rounded pill of text, "Run 64%" or "Pump stops in 97:30": a value
 * that sits beside the bars rather than under them as another line.
 */
final class Chip extends JLabel
{
	Chip()
	{
		setFont(body());
		setForeground(SOFT);
		setHorizontalAlignment(SwingConstants.CENTER);
		// The bottom inset is the gap to whatever is under the chip; the pill is drawn above it.
		setBorder(new EmptyBorder(1, M, 1 + S, M));
		setOpaque(false);
	}

	/** Shows the text; false when it is already showing, so nothing is redrawn. */
	boolean show(String text)
	{
		if (text.equals(getText()))
		{
			return false;
		}
		setText(text);
		return true;
	}

	@Override
	public Dimension getMaximumSize()
	{
		return fullWidth(this);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = smooth(g);
		try
		{
			int h = getHeight() - 1 - S;
			g2.setColor(INSET);
			g2.fillRoundRect(0, 0, getWidth() - 1, h, h, h);
			g2.setColor(ColorScheme.MEDIUM_GRAY_COLOR);
			g2.drawRoundRect(0, 0, getWidth() - 1, h, h, h);
		}
		finally
		{
			g2.dispose();
		}
		super.paintComponent(g);
	}
}
