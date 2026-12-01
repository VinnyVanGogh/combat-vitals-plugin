package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** The special attack pillar wears the special attack orb's sprite, not the Ranged bow the ammo pillar keeps. */
public class PillarIconsTest
{
	@Test
	public void specUsesTheSpecialAttackOrbSprite()
	{
		assertEquals(PillarIcons.specialSprite(), PillarIcons.spriteFor(PillarSource.SPEC));
		assertTrue(PillarIcons.spriteFor(PillarSource.SPEC) >= 0);
	}

	@Test
	public void ammoKeepsItsSkillIcon()
	{
		assertEquals(-1, PillarIcons.spriteFor(PillarSource.AMMO));
	}

	@Test
	public void theSpecIconDiffersFromTheAmmoIcon()
	{
		assertNotEquals(PillarIcons.spriteFor(PillarSource.AMMO), PillarIcons.spriteFor(PillarSource.SPEC));
	}
}
