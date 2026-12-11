package com.vinnyvangogh.combatvitals;

import java.awt.Rectangle;

/**
 * Where the combat XP row sits over your head: on the same backing as the
 * readout and badge, centred, and clear of whatever is stacked below it.
 *
 * Pure: numbers in, rectangles out.
 */
final class CombatXpLayout
{
	/** Space between one skill's gain and the next. */
	static final int PART_GAP = 8;

	private CombatXpLayout()
	{
	}

	/**
	 * The line the row's bottom edge sits on: where the badge's own bottom
	 * sits over your head, lifted clear of {@code below}.
	 *
	 * @param headY the baseline the client gives for text over your head
	 * @param below what is already stacked there, or null
	 * @param offset pixels to raise the row (negative lowers it)
	 */
	static int bottom(int headY, int descent, Rectangle below, int offset)
	{
		return headY + descent + SkillingBadgeRenderer.PAD_Y - OverheadStack.liftAbove(below) - offset;
	}

	/** The padded backing for content {@code contentWidth} by {@code contentHeight}, centred on {@code centreX}, its bottom on {@code bottom}. */
	static Rectangle box(int centreX, int bottom, int contentWidth, int contentHeight)
	{
		final int width = contentWidth + SkillingBadgeRenderer.PAD_X * 2;
		final int height = contentHeight + SkillingBadgeRenderer.PAD_Y * 2;
		return new Rectangle(centreX - width / 2, bottom - height, width, height);
	}

	/** The parts side by side with {@link #PART_GAP} between. */
	static int contentWidth(int[] partWidths)
	{
		int total = Math.max(0, partWidths.length - 1) * PART_GAP;
		for (int width : partWidths)
		{
			total += width;
		}
		return total;
	}
}
