package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import java.awt.Rectangle;
import net.runelite.api.HeadIcon;
import org.junit.Test;

/** The prayer icon and skull redrawn above the readout so it never hides them. */
public class OverheadIconsTest
{
	private static final Rectangle READOUT = new Rectangle(100, 200, 60, 16);

	@Test
	public void noOverheadMeansNothingDrawn()
	{
		assertEquals(-1, OverheadIcons.prayerIndex(null));
		assertEquals(-1, OverheadIcons.skullIndex(-1));
		assertNull(OverheadIcons.row(READOUT, new int[0], new int[0]));
	}

	@Test
	public void noReadoutMeansNothingDrawn()
	{
		assertNull(OverheadIcons.row(null, new int[]{13}, new int[]{13}));
	}

	@Test
	public void prayerIndexFollowsTheGamesSpriteOrder()
	{
		assertEquals(0, OverheadIcons.prayerIndex(HeadIcon.MELEE));
		assertEquals(1, OverheadIcons.prayerIndex(HeadIcon.RANGED));
		assertEquals(2, OverheadIcons.prayerIndex(HeadIcon.MAGIC));
	}

	@Test
	public void skullIndexIsTheSkullValue()
	{
		assertEquals(0, OverheadIcons.skullIndex(0));
		assertEquals(1, OverheadIcons.skullIndex(1));
	}

	@Test
	public void rowSitsAboveTheReadoutAndClearsIt()
	{
		final Rectangle row = OverheadIcons.row(READOUT, new int[]{13}, new int[]{13});

		assertEquals(READOUT.y - OverheadStack.GAP, row.y + row.height);
		assertFalse(row.intersects(READOUT));
		assertEquals("centred on the readout", READOUT.x + READOUT.width / 2, row.x + row.width / 2, 1);
	}

	@Test
	public void skullAndPrayerSitSideBySideWithAGap()
	{
		final Rectangle row = OverheadIcons.row(READOUT, new int[]{13, 20}, new int[]{13, 20});

		assertEquals(13 + OverheadStack.GAP + 20, row.width);
		assertEquals("as tall as the tallest", 20, row.height);
		assertEquals(READOUT.y - OverheadStack.GAP, row.y + row.height);
	}

	@Test
	public void chatAndXpStackAboveTheIcons()
	{
		final Rectangle row = OverheadIcons.row(READOUT, new int[]{13}, new int[]{13});
		final Rectangle stack = OverheadStack.union(READOUT, row);
		final int lift = OverheadStack.liftAbove(stack);

		final Rectangle chat = new Rectangle(100, stack.y - lift, 60, 12);
		assertFalse(chat.intersects(row));
		assertFalse(chat.intersects(READOUT));
	}
}
