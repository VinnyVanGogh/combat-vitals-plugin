package com.vinnyvangogh.combatvitals;

import java.util.Locale;
import java.util.function.ToIntFunction;
import net.runelite.api.Skill;

/** The experience a fight is giving, as one short line over your head: "Strength +1,234  Hitpoints +411". */
final class CombatXpText
{
	private CombatXpText()
	{
	}

	/**
	 * @param latest the combat skill gained in last, or null
	 * @param gained experience gained this session in a skill
	 * @return the line, or null when neither the skill nor Hitpoints has gained
	 */
	static String of(Skill latest, ToIntFunction<Skill> gained)
	{
		final StringBuilder out = new StringBuilder();
		append(out, latest, gained);
		append(out, Skill.HITPOINTS, gained);
		return out.length() == 0 ? null : out.toString();
	}

	private static void append(StringBuilder out, Skill skill, ToIntFunction<Skill> gained)
	{
		if (skill == null)
		{
			return;
		}
		final int xp = gained.applyAsInt(skill);
		if (xp <= 0)
		{
			return;
		}
		if (out.length() > 0)
		{
			out.append("  ");
		}
		out.append(skill.getName()).append(" +").append(String.format(Locale.US, "%,d", xp));
	}
}
