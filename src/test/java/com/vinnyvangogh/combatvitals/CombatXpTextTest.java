package com.vinnyvangogh.combatvitals;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class CombatXpTextTest
{
	@Test
	public void ordersTheLatestCombatSkillFirstThenHitpointsWithAbbreviationsAndSeparators()
	{
		final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.STRENGTH, 1376);
		xp.put(Skill.HITPOINTS, 458);
		final List<CombatXpText.Part> parts = CombatXpText.parts(Skill.STRENGTH, s -> xp.getOrDefault(s, 0));
		assertEquals(2, parts.size());
		assertEquals(Skill.STRENGTH, parts.get(0).getSkill());
		assertEquals("+1,376 Str", parts.get(0).getText());
		assertEquals(Skill.HITPOINTS, parts.get(1).getSkill());
		assertEquals("+458 HP", parts.get(1).getText());
	}

	@Test
	public void everyCombatSkillHasAShortLabel()
	{
		assertEquals("Att", CombatXpText.label(Skill.ATTACK));
		assertEquals("Str", CombatXpText.label(Skill.STRENGTH));
		assertEquals("Def", CombatXpText.label(Skill.DEFENCE));
		assertEquals("Ran", CombatXpText.label(Skill.RANGED));
		assertEquals("Mag", CombatXpText.label(Skill.MAGIC));
		assertEquals("HP", CombatXpText.label(Skill.HITPOINTS));
	}

	@Test
	public void thousandsAreSeparatedAtEverySize()
	{
		assertEquals("+999 Mag", CombatXpText.parts(Skill.MAGIC, s -> s == Skill.MAGIC ? 999 : 0).get(0).getText());
		assertEquals("+1,000,000 Mag",
			CombatXpText.parts(Skill.MAGIC, s -> s == Skill.MAGIC ? 1_000_000 : 0).get(0).getText());
	}

	@Test
	public void omitsZeroSkillsAndReturnsNothingWhenNothingGained()
	{
		assertTrue(CombatXpText.parts(null, s -> 0).isEmpty());
		assertTrue(CombatXpText.parts(Skill.ATTACK, s -> 0).isEmpty());
		assertEquals("+50 HP", CombatXpText.parts(null, s -> s == Skill.HITPOINTS ? 50 : 0).get(0).getText());
		assertEquals("+320 Mag", CombatXpText.parts(Skill.MAGIC, s -> s == Skill.MAGIC ? 320 : 0).get(0).getText());
		assertTrue("negative gain is not drawn", CombatXpText.parts(Skill.MAGIC, s -> -5).isEmpty());
	}

	@Test
	public void aLatestSkillOfHitpointsIsNotDrawnTwice()
	{
		assertEquals(1, CombatXpText.parts(Skill.HITPOINTS, s -> 10).size());
	}

	@Test
	public void switchedOffOrOutOfCombatBuildsNothing()
	{
		assertNull(CombatXpText.build(false, true, Skill.STRENGTH, s -> 100));
		assertNull(CombatXpText.build(true, false, Skill.STRENGTH, s -> 100));
		assertNull(CombatXpText.build(true, true, Skill.STRENGTH, s -> 0));
		assertEquals(2, CombatXpText.build(true, true, Skill.STRENGTH, s -> 100).size());
	}

	@Test
	public void eachCombatSkillHasItsOwnColour()
	{
		final Skill[] skills = {Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC, Skill.HITPOINTS};
		for (int i = 0; i < skills.length; i++)
		{
			assertNotEquals(skills[i] + " has no colour", SkillColours.DEFAULT, CombatXpText.colour(skills[i]));
			for (int j = i + 1; j < skills.length; j++)
			{
				assertNotEquals(skills[i] + " and " + skills[j],
					CombatXpText.colour(skills[i]), CombatXpText.colour(skills[j]));
			}
		}
	}
}
