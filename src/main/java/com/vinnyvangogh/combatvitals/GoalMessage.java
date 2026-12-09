package com.vinnyvangogh.combatvitals;

import java.util.Locale;
import java.util.Map;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * A skill-level goal another plugin (Quest Route) asks for: a PluginMessage in namespace "combat-vitals", name
 * "goal", data {"skill": a Skill name, "level": a whole number}. Only read, never sent.
 */
@Value
final class GoalMessage
{
	static final String NAMESPACE = "combat-vitals";
	static final String NAME = "goal";
	private static final int MAX_LEVEL = 126;

	Skill skill;
	int level;

	/** The goal the data asks for, or null when it is missing, unknown or out of range. */
	static GoalMessage parse(Map<String, Object> data)
	{
		if (data == null || !(data.get("skill") instanceof String) || !(data.get("level") instanceof Number))
		{
			return null;
		}
		final Skill skill;
		try
		{
			skill = Skill.valueOf(((String) data.get("skill")).trim().toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
		if (skill == Skill.OVERALL)
		{
			return null;
		}
		final double raw = ((Number) data.get("level")).doubleValue();
		if (raw != Math.rint(raw) || raw < 1 || raw > MAX_LEVEL)
		{
			return null;
		}
		return new GoalMessage(skill, (int) raw);
	}
}
