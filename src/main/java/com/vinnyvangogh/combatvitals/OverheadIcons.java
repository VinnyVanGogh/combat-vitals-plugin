package com.vinnyvangogh.combatvitals;

import java.awt.Rectangle;
import net.runelite.api.HeadIcon;

/**
 * Where a player's overhead prayer icon and skull go when this plugin's box
 * covers the game's own: side by side, centred, on the line just above the box.
 *
 * Pure: numbers in, rectangles out.
 */
final class OverheadIcons
{
	private OverheadIcons()
	{
	}

	/** The frame of the game's prayer sprite group for this icon, or -1 for none. */
	static int prayerIndex(HeadIcon icon)
	{
		// HeadIcon is declared in the order of the game's headicons_prayer frames.
		return icon == null ? -1 : icon.ordinal();
	}

	/** The frame of the game's skull sprite group for this skull value, or -1 for none. */
	static int skullIndex(int skullIcon)
	{
		return skullIcon < 0 ? -1 : skullIcon;
	}

	/**
	 * @param below the box drawn over the actor, or null when none is
	 * @return the icons' row, bottom a gap above {@code below}, or null when
	 *         there is nothing to draw
	 */
	static Rectangle row(Rectangle below, int[] widths, int[] heights)
	{
		if (below == null || widths.length == 0)
		{
			return null;
		}
		int width = (widths.length - 1) * OverheadStack.GAP;
		int height = 0;
		for (int i = 0; i < widths.length; i++)
		{
			width += widths[i];
			height = Math.max(height, heights[i]);
		}
		return new Rectangle(below.x + (below.width - width) / 2, below.y - OverheadStack.GAP - height, width, height);
	}
}
