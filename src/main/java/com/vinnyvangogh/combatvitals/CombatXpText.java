package com.vinnyvangogh.combatvitals;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;
import lombok.Value;
import net.runelite.api.Skill;

/** The experience a fight is giving, as short parts over your head: "+1,234 Str  +411 HP". */
final class CombatXpText
{
	private static final Map<Skill, Color> COLOURS = new EnumMap<>(Skill.class);

	static
	{
		// Bright, since they are drawn on the dark backing the readout uses.
		COLOURS.put(Skill.ATTACK, new Color(0xE8604F));
		COLOURS.put(Skill.STRENGTH, new Color(0x4CC35A));
		COLOURS.put(Skill.DEFENCE, new Color(0x5AA0F0));
		COLOURS.put(Skill.RANGED, new Color(0xD9A85A));
		COLOURS.put(Skill.MAGIC, new Color(0xA58AF0));
		COLOURS.put(Skill.HITPOINTS, new Color(0xFF8FA3));
	}

	private CombatXpText()
	{
	}

	/** One skill's gain: its icon is drawn from {@code skill}, the text in {@link #colour}. */
	@Value
	static class Part
	{
		Skill skill;
		String text;
	}

	/**
	 * @param enabled "Combat XP over you"
	 * @param inCombat a fight is on
	 * @return the parts to draw, or null for nothing
	 */
	static List<Part> build(boolean enabled, boolean inCombat, Skill latest, ToIntFunction<Skill> gained)
	{
		if (!enabled || !inCombat)
		{
			return null;
		}
		final List<Part> parts = parts(latest, gained);
		return parts.isEmpty() ? null : parts;
	}

	/**
	 * @param latest the combat skill gained in last, or null
	 * @param gained experience gained this session in a skill
	 * @return that skill's gain, then Hitpoints'; empty when neither has gained
	 */
	static List<Part> parts(Skill latest, ToIntFunction<Skill> gained)
	{
		final List<Part> parts = new ArrayList<>(2);
		add(parts, latest, gained);
		if (latest != Skill.HITPOINTS)
		{
			add(parts, Skill.HITPOINTS, gained);
		}
		return parts;
	}

	/** The skill's name cut to three letters ("Str"), HP for Hitpoints. */
	static String label(Skill skill)
	{
		return skill == Skill.HITPOINTS ? "HP" : skill.getName().substring(0, 3);
	}

	/** The skill's colour on the row, or the badge's default for a skill without one. */
	static Color colour(Skill skill)
	{
		return COLOURS.getOrDefault(skill, SkillColours.DEFAULT);
	}

	private static void add(List<Part> parts, Skill skill, ToIntFunction<Skill> gained)
	{
		if (skill == null)
		{
			return;
		}
		final int xp = gained.applyAsInt(skill);
		if (xp > 0)
		{
			parts.add(new Part(skill, "+" + String.format(Locale.US, "%,d", xp) + " " + label(skill)));
		}
	}
}
