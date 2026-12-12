package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

/**
 * The Motherlode Mine sack: capacity (108, 189 upgraded: base Motherlode Mine plugin SACK_SIZE /
 * SACK_LARGE_SIZE, OSRS wiki), the varbits it is read from, deposits, and the warning levels.
 */
public class MotherlodeSackTest
{
	@Test
	public void readsTheSameVarbitsAsTheBaseMotherlodePlugin()
	{
		// Legacy names Varbits.SACK_NUMBER and Varbits.SACK_UPGRADED.
		assertEquals(5558, VarbitID.MOTHERLODE_SACK_TRANSMIT);
		assertEquals(5556, VarbitID.MOTHERLODE_BIGGERSACK);
	}

	@Test
	public void upgradeSwitchesTheCapacity()
	{
		assertEquals(108, MotherlodeSack.capacity(false));
		assertEquals(189, MotherlodeSack.capacity(true));
	}

	@Test
	public void regionsAreTheBasePluginsMapRegions()
	{
		assertEquals(9, MotherlodeSack.REGIONS.size());
		assertTrue(MotherlodeSack.REGIONS.contains(14936));
		assertFalse("Varrock", MotherlodeSack.REGIONS.contains(12853));
	}

	@Test
	public void warningLevels()
	{
		assertEquals(MotherlodeSack.WONT_FIT, MotherlodeSack.warning(81, 28, 108));
		assertEquals(MotherlodeSack.ONE_MORE_FILLS, MotherlodeSack.warning(80, 28, 108));
		assertEquals(MotherlodeSack.OK, MotherlodeSack.warning(0, 0, 108));
		assertEquals(MotherlodeSack.OK, MotherlodeSack.warning(81, 28, 189));
	}

	@Test
	public void tooltipCountsRoomAndInventoriesAfterWhatIsCarried()
	{
		assertEquals("Pay-dirt sack 60/108: room for 48, 0 more full inventories after the 26 carried",
			MotherlodeSack.tooltip(60, 26, 108));
		assertEquals("Pay-dirt sack 50/108: room for 58, 1 more full inventory after the 3 carried",
			MotherlodeSack.tooltip(50, 3, 108));
		assertEquals("Pay-dirt sack 107/108: room for 1, 0 more full inventories after the 28 carried",
			MotherlodeSack.tooltip(107, 28, 108));
	}

	/**
	 * Scenario: the sack filling to full, as MOTHERLODE_SACK_TRANSMIT reports it after each hopper
	 * deposit of a full inventory (28 pay-dirt; the varbit rises once the pay-dirt is washed).
	 */
	@Test
	public void sackFillingToFull()
	{
		final MotherlodeSack sack = new MotherlodeSack();
		final int[] steps = {0, 28, 56, 84, 108};
		final int[] warnings = {MotherlodeSack.OK, MotherlodeSack.OK, MotherlodeSack.ONE_MORE_FILLS,
			MotherlodeSack.WONT_FIT, MotherlodeSack.WONT_FIT};
		for (int i = 0; i < steps.length; i++)
		{
			sack.sackChanged(steps[i]);
			assertEquals("step " + i, warnings[i], MotherlodeSack.warning(sack.sack(), 28, 108));
		}
		assertEquals(4, sack.deposits());
		assertTrue(sack.label(28, false, 0).startsWith("Sack 108/108 (full)"));
		sack.sackChanged(0);
		assertEquals("collecting is not a deposit", 4, sack.deposits());
	}
}
