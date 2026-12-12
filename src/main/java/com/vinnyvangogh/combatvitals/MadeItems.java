package com.vinnyvangogh.combatvitals;

import java.util.*;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

/**
 * What a production skill made, from the inventory: the items that appear
 * after an action. An action is an XP drop; it counts only when something
 * was used up and something new appeared within {@link #WINDOW} ticks, so a
 * failed action, a withdrawal, a pickup or a deposit counts nothing. Each
 * item that rose counts by its rise, once per action.
 *
 * Pure: inventories as item id to quantity, and ticks, in; items out.
 */
final class MadeItems
{
	static final int WINDOW = 2;

	private static final Set<String> GEMS = new HashSet<>(Arrays.asList("opal", "jade", "red topaz", "sapphire",
		"emerald", "ruby", "diamond", "dragonstone", "onyx", "zenyte"));

	/** Only these make things: a potion sip in Agility or a High Alchemy is not a made item. */
	private static final Set<Skill> MAKING = EnumSet.of(Skill.HERBLORE, Skill.COOKING, Skill.FLETCHING,
		Skill.CRAFTING, Skill.SMITHING, Skill.MAGIC);
	private static final String[] MAGIC_MADE = {"plank", " bar", "amulet", "ring", "necklace", "bracelet", "bolts"};

	private Skill skill;
	private int armedUntil = -1;
	private boolean consumed;

	void action(Skill skill, int tick)
	{
		if (!MAKING.contains(skill))
		{
			this.skill = null;
			disarm();
			return;
		}
		this.skill = skill;
		armedUntil = tick + WINDOW;
		consumed = false;
	}

	/** Magic makes only planks, bars, jewellery and enchanted bolts; every other skill keeps what it made. */
	static boolean keeps(Skill skill, String item)
	{
		if (skill != Skill.MAGIC)
		{
			return true;
		}
		final String name = item.toLowerCase(Locale.ROOT);
		for (String made : MAGIC_MADE)
		{
			if (name.contains(made))
			{
				return true;
			}
		}
		return false;
	}

	Skill skill()
	{
		return skill;
	}

	/** The bank opened or the session ended: the pending action is dropped. */
	void disarm()
	{
		armedUntil = -1;
		consumed = false;
	}

	/** @return item id to how many appeared; empty unless an action's inputs went and its product landed */
	Map<Integer, Integer> observe(Map<Integer, Integer> before, Map<Integer, Integer> now, int tick)
	{
		if (before == null || now == null || tick > armedUntil)
		{
			return Collections.emptyMap();
		}
		final Map<Integer, Integer> rises = new TreeMap<>();
		for (Map.Entry<Integer, Integer> item : now.entrySet())
		{
			final int change = item.getValue() - before.getOrDefault(item.getKey(), 0);
			if (change > 0 && item.getKey() != ItemID.COINS)
			{
				rises.put(item.getKey(), change);
			}
		}
		for (Map.Entry<Integer, Integer> item : before.entrySet())
		{
			consumed |= item.getValue() > now.getOrDefault(item.getKey(), 0);
		}
		if (!consumed || rises.isEmpty())
		{
			return Collections.emptyMap();
		}
		disarm();
		return rises;
	}

	/** "104 sapphires cut", "27 ranarr potions made", "1 maple longbow (u) fletched". */
	static String label(Skill skill, String item, int count)
	{
		return count + " " + plural(item, count) + " " + verb(skill, item);
	}

	/** "sapphires", "maple longbows (u)": lower case, an "s" before any "(...)" unless it has one. */
	static String plural(String item, int count)
	{
		final String name = item.toLowerCase(Locale.ROOT);
		final int paren = name.indexOf(" (");
		final String base = paren < 0 ? name : name.substring(0, paren);
		if (count == 1 || base.endsWith("s"))
		{
			return name;
		}
		return base + "s" + (paren < 0 ? "" : name.substring(paren));
	}

	private static String verb(Skill skill, String item)
	{
		return skill == Skill.CRAFTING && GEMS.contains(item.toLowerCase(Locale.ROOT)) ? "cut" : SessionRow.done(skill);
	}
}
