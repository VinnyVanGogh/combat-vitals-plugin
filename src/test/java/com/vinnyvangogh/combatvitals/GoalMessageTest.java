package com.vinnyvangogh.combatvitals;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class GoalMessageTest
{
	private static Map<String, Object> data(Object skill, Object level)
	{
		final Map<String, Object> m = new HashMap<>();
		m.put("skill", skill);
		m.put("level", level);
		return m;
	}

	@Test
	public void badDataIsIgnored()
	{
		assertNull(GoalMessage.parse(null));
		assertNull(GoalMessage.parse(new HashMap<>()));
		assertNull(GoalMessage.parse(data(null, 50)));
		assertNull(GoalMessage.parse(data("ATTACK", null)));
		assertNull(GoalMessage.parse(data("ATTACK", "50")));
		assertNull(GoalMessage.parse(data(42, 50)));
		assertNull(GoalMessage.parse(data("NOTASKILL", 50)));
		assertNull(GoalMessage.parse(data("OVERALL", 50)));
		assertNull(GoalMessage.parse(data("ATTACK", 0)));
		assertNull(GoalMessage.parse(data("ATTACK", 127)));
		assertNull(GoalMessage.parse(data("ATTACK", 50.5)));
		assertNull(GoalMessage.parse(data("ATTACK", Double.NaN)));
	}

	@Test
	public void goodDataParses()
	{
		final GoalMessage g = GoalMessage.parse(data("strength", 70.0));
		assertEquals(Skill.STRENGTH, g.getSkill());
		assertEquals(70, g.getLevel());
		assertEquals(Skill.HITPOINTS, GoalMessage.parse(data(" HITPOINTS ", 99)).getSkill());
	}
}
