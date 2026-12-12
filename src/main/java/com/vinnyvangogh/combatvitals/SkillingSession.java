package com.vinnyvangogh.combatvitals;

import java.util.*;
import net.runelite.api.Skill;

/**
 * This session's count and rates per skill, for the badge's session row:
 * how many fish were caught, logs chopped or ores mined, and the XP and
 * actions per hour.
 *
 * Every experience gain is one action: a catch, a log, an ore, a
 * pickpocket. The first reading of a skill after login is its baseline,
 * never a gain. Rates run from the first gain, and that gain's own XP is
 * not counted toward them because it was earned before the clock started.
 *
 * Pure: XP totals and wall-clock milliseconds in, counts and rates out.
 */
final class SkillingSession
{
	/** Rates are not shown until the first gain is this old: two quick catches are not an hourly rate. */
	static final long MIN_RATE_MILLIS = 60_000;

	private static final long HOUR = 3_600_000;

	private final int[] lastXp = new int[Skill.values().length];
	private final int[] actions = new int[lastXp.length];
	private final long[] firstGain = new long[lastXp.length];
	private final long[] xpSinceFirst = new long[lastXp.length];
	/** The XP the session's gains are counted from: the first reading, or the total at a reset. */
	private final int[] baseXp = new int[lastXp.length];
	private final long[] lastGain = new long[lastXp.length];
	/** Idle time already left out, from gaps between gains longer than {@link #idleMillis}. */
	private final long[] pausedMillis = new long[lastXp.length];
	/** How long without a gain pauses the clock; 0 or less never pauses. */
	private long idleMillis = 60_000;

	SkillingSession()
	{
		clear();
	}

	void xp(Skill skill, int xp, long nowMillis)
	{
		int i = skill.ordinal();
		int previous = lastXp[i];
		lastXp[i] = xp;
		if (previous < 0)
		{
			baseXp[i] = xp;
			return;
		}
		if (xp <= previous)
		{
			return;
		}

		if (actions[i] == 0)
		{
			firstGain[i] = nowMillis;
		}
		else
		{
			xpSinceFirst[i] += xp - previous;
			// A gap longer than the idle limit was paused from the limit on; it is not part of the session's time.
			if (idleMillis > 0 && nowMillis - lastGain[i] > idleMillis)
			{
				pausedMillis[i] += nowMillis - lastGain[i] - idleMillis;
			}
		}
		actions[i]++;
		lastGain[i] = nowMillis;
	}

	/** XP gained this session, the first gain included; 0 before it. */
	int xpGained(Skill skill)
	{
		int i = skill.ordinal();
		return actions[i] == 0 ? 0 : lastXp[i] - baseXp[i];
	}

	/** Levels gained this session, from the XP table (past 99 counts nothing). */
	int levelsGained(Skill skill)
	{
		int i = skill.ordinal();
		return actions[i] == 0 ? 0
			: XpProgress.of(lastXp[i]).getLevel() - XpProgress.of(baseXp[i]).getLevel();
	}

	/** The skill of {@code skills} gained in most recently this session, or null for none. */
	Skill latest(Skill[] skills)
	{
		Skill latest = null;
		long when = 0;
		for (Skill s : skills)
		{
			int i = s.ordinal();
			if (actions[i] > 0 && (latest == null || lastGain[i] > when))
			{
				latest = s;
				when = lastGain[i];
			}
		}
		return latest;
	}

	/** The average experience of one action this session (the badge's actions), or 0 before the first. */
	double xpPerAction(Skill skill)
	{
		int i = skill.ordinal();
		return actions[i] == 0 ? 0 : (double) (lastXp[i] - baseXp[i]) / actions[i];
	}

	/** Items made this session per skill, in the order they first appeared ({@link MadeItems}). */
	private final Map<Skill, Map<String, Integer>> made = new EnumMap<>(Skill.class);
	private final Map<Skill, String> madeNow = new EnumMap<>(Skill.class);

	void made(Skill skill, String item, int count)
	{
		made.computeIfAbsent(skill, s -> new LinkedHashMap<>()).merge(item, count, Integer::sum);
		madeNow.put(skill, item);
	}

	/** The item made last, with its count, as "104 sapphires cut"; null before the first. */
	String madeLabel(Skill skill)
	{
		final String item = madeNow.get(skill);
		return item == null ? null : MadeItems.label(skill, item, made.get(skill).get(item));
	}

	/** The item made last, or null before the first. */
	String madeItem(Skill skill)
	{
		return madeNow.get(skill);
	}

	/** The last item's count, or -1 before the first. */
	int madeCount(Skill skill)
	{
		final String item = madeNow.get(skill);
		return item == null ? -1 : made.get(skill).get(item);
	}

	/** Every item made, in order: "104 sapphires", "30 emeralds". */
	List<String> madeAll(Skill skill)
	{
		final List<String> all = new ArrayList<>();
		made.getOrDefault(skill, Collections.emptyMap())
			.forEach((item, n) -> all.add(n + " " + MadeItems.plural(item, n)));
		return all;
	}

	int actions(Skill skill)
	{
		return actions[skill.ordinal()];
	}

	/** Sets how long without a gain pauses the clock; takes effect for the open gap too. */
	void setIdleMillis(long idleMillis)
	{
		this.idleMillis = idleMillis;
	}

	/** True while the skill's clock is paused: its last gain is older than the idle limit. */
	boolean paused(Skill skill, long nowMillis)
	{
		int i = skill.ordinal();
		return actions[i] > 0 && idleMillis > 0 && nowMillis - lastGain[i] > idleMillis;
	}

	/** How long without a gain pauses the clock; 0 or less never pauses. */
	long idleMillis()
	{
		return idleMillis;
	}

	/** Milliseconds since the skill's last gain this session; -1 before the first. */
	long sinceLastGain(Skill skill, long nowMillis)
	{
		int i = skill.ordinal();
		return actions[i] == 0 ? -1 : Math.max(0, nowMillis - lastGain[i]);
	}

	/** Milliseconds of active time since this session's first gain in the skill, paused time left out; -1 before it. */
	long elapsed(Skill skill, long nowMillis)
	{
		int i = skill.ordinal();
		if (actions[i] == 0)
		{
			return -1;
		}
		long open = idleMillis > 0 ? Math.max(0, nowMillis - lastGain[i] - idleMillis) : 0;
		return Math.max(0, nowMillis - firstGain[i] - pausedMillis[i] - open);
	}

	/** XP per hour since the first gain, or -1 until {@link #MIN_RATE_MILLIS} has passed. */
	int xpPerHour(Skill skill, long nowMillis)
	{
		int i = skill.ordinal();
		return perHour(xpSinceFirst[i], i, nowMillis);
	}

	/** Actions per hour since the first gain, or -1 until {@link #MIN_RATE_MILLIS} has passed. */
	int actionsPerHour(Skill skill, long nowMillis)
	{
		int i = skill.ordinal();
		return perHour(actions[i] - 1, i, nowMillis);
	}

	private int perHour(long amount, int i, long nowMillis)
	{
		long elapsed = elapsed(Skill.values()[i], nowMillis);
		if (actions[i] == 0 || elapsed < MIN_RATE_MILLIS)
		{
			return -1;
		}
		return (int) (amount * HOUR / elapsed);
	}

	/** The reset option: counts start again, the XP baselines stay so no gain is invented. */
	void reset()
	{
		Arrays.fill(actions, 0);
		Arrays.fill(firstGain, 0);
		Arrays.fill(xpSinceFirst, 0);
		Arrays.fill(lastGain, 0);
		Arrays.fill(pausedMillis, 0);
		made.clear();
		madeNow.clear();
		System.arraycopy(lastXp, 0, baseXp, 0, lastXp.length);
	}

	/** Logout: everything goes, baselines included. */
	void clear()
	{
		Arrays.fill(lastXp, -1);
		reset();
	}
}
