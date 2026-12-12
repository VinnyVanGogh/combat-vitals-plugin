package com.vinnyvangogh.combatvitals;

import java.util.*;

/**
 * One NPC's wiki stats for the target card: combat level, hitpoints, max
 * hit, attack style and speed, defence level and bonuses, weakness,
 * aggressiveness and poison immunity. From the OSRS Wiki's Monster infobox
 * (CC BY-NC-SA 3.0), bundled as {@code npc_stats.tsv} and built offline by
 * {@code tools/npcstats/fetch_npc_stats.py}. Nothing is fetched at runtime.
 * A value the wiki leaves blank, or a column an older table lacks, is null
 * (text) or -1 (number).
 */
final class NpcStats
{
	private static final int COLUMNS = 15;

	final int combatLevel;
	final int hitpoints;
	final String maxHit;
	final String style;
	/** Game ticks between attacks. */
	final int speed;
	final int stab;
	final int slash;
	final int crush;
	final int magic;
	final int ranged;
	final String weakness;
	final boolean poisonImmune;
	final boolean venomImmune;
	final String name;
	final int defence;
	/** The wiki's own words, "Yes", "No", "Yes (8)"; null when unknown. */
	final String aggressive;

	private NpcStats(String[] p)
	{
		combatLevel = number(p[1]);
		hitpoints = number(p[2]);
		maxHit = text(p[3]);
		style = text(p[4]);
		speed = number(p[5]);
		stab = number(p[6]);
		slash = number(p[7]);
		crush = number(p[8]);
		magic = number(p[9]);
		ranged = number(p[10]);
		weakness = text(p[11]);
		poisonImmune = "1".equals(p[12]);
		venomImmune = "1".equals(p[13]);
		name = p[14];
		defence = p.length > 15 ? number(p[15]) : -1;
		aggressive = p.length > 16 ? text(p[16]) : null;
	}

	private static int number(String s)
	{
		try
		{
			return Integer.parseInt(s.trim());
		}
		catch (NumberFormatException e)
		{
			return -1;
		}
	}

	private static String text(String s)
	{
		return s.isEmpty() || "-".equals(s) ? null : s;
	}

	/** An NPC id to its stats; empty (not null) if the table cannot be read. */
	static Map<Integer, NpcStats> load()
	{
		return table(Tsv.rows("npc_stats.tsv"));
	}

	/** Rows as {@link Tsv} reads them; a short or bad row is skipped, never fatal. */
	static Map<Integer, NpcStats> table(List<String[]> rows)
	{
		Map<Integer, NpcStats> table = new HashMap<>();
		for (String[] r : rows)
		{
			if (r.length >= COLUMNS && r[0].matches("\\d+"))
			{
				table.put(Integer.parseInt(r[0]), new NpcStats(r));
			}
		}
		return table;
	}

	/** The wiki's attack speed in ticks as seconds, "2.4s"; null when unknown. */
	String speedText()
	{
		return speed <= 0 ? null : String.format("%.1fs", speed * 0.6);
	}

	/** The style its defence is lowest against, "Crush"; null when the bonuses are unknown. */
	String weakStyle()
	{
		String[] names = {"Stab", "Slash", "Crush", "Magic", "Ranged"};
		int[] values = {stab, slash, crush, magic, ranged};
		int best = -1;
		for (int i = 0; i < values.length; i++)
		{
			if (values[i] != -1 && (best < 0 || values[i] < values[best]))
			{
				best = i;
			}
		}
		return best < 0 ? null : names[best];
	}
}
