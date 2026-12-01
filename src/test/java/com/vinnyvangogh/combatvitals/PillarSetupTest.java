package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** Default on a side with no pillar of its own falls back to the player's hitpoints. */
public class PillarSetupTest
{
	private static final PillarSetup TARGET = new PillarSetup(PillarSplit.OFF, PillarSource.TARGET_HP, PillarSource.NONE);

	@Test
	public void targetHealthRightLeavesLeftDefaultShowingPlayerHp()
	{
		final PillarSetup left = PillarSetup.DEFAULT;
		assertTrue(TARGET.showsTargetHealth());
		assertEquals(PillarSource.HITPOINTS, left.resolve(0, false, TARGET.showsTargetHealth()));
	}

	@Test
	public void targetHealthLeftLeavesRightDefaultShowingPlayerHp()
	{
		assertEquals(PillarSource.HITPOINTS, PillarSetup.DEFAULT.resolve(0, false, true));
	}

	@Test
	public void defaultKeepsItsOwnPillarWhenItHasOne()
	{
		assertEquals(PillarSource.DEFAULT, PillarSetup.DEFAULT.resolve(0, true, true));
	}

	@Test
	public void defaultStaysDefaultWhenNoSideShowsTarget()
	{
		assertEquals(PillarSource.DEFAULT, PillarSetup.DEFAULT.resolve(0, false, false));
		assertFalse(PillarSetup.DEFAULT.showsTargetHealth());
	}

	@Test
	public void hardSetSourcesAreNeverRewritten()
	{
		final PillarSetup prayer = new PillarSetup(PillarSplit.OFF, PillarSource.PRAYER, PillarSource.NONE);
		assertEquals(PillarSource.PRAYER, prayer.resolve(0, false, true));
	}
}
