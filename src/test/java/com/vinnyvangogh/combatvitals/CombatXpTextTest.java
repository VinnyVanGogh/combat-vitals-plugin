package com.vinnyvangogh.combatvitals;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class CombatXpTextTest
{
	@Test
	public void formatsLatestCombatSkillAndHitpoints()
	{
		final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.STRENGTH, 1234);
		xp.put(Skill.HITPOINTS, 411);
		assertEquals("Strength +1,234  Hitpoints +411", CombatXpText.of(Skill.STRENGTH, s -> xp.getOrDefault(s, 0)));
	}

	@Test
	public void omitsZeroSkillsAndReturnsNullWhenNothingGained()
	{
		assertNull(CombatXpText.of(null, s -> 0));
		assertNull(CombatXpText.of(Skill.ATTACK, s -> 0));
		assertEquals("Hitpoints +50", CombatXpText.of(null, s -> s == Skill.HITPOINTS ? 50 : 0));
		assertEquals("Magic +320", CombatXpText.of(Skill.MAGIC, s -> s == Skill.MAGIC ? 320 : 0));
	}
}
