package com.vinnyvangogh.combatvitals;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.api.Experience;

/**
 * How far through the current level a skill's experience is, for the XP
 * line on the skilling badge.
 *
 * Levels come from the game's XP table ({@link Experience}) and stop at 99:
 * past 99 there is no next level, so the target becomes the 200m cap.
 *
 * Pure: an XP total in, a level, a fraction and a line of text out.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
final class XpProgress
{
	private final int level;

	/** The level being worked toward, or -1 at 99, where the target is 200m XP. */
	private final int nextLevel;

	/** 0 at the start of the level, 1 only at 200m; never 1 short of a level. */
	private final double fraction;

	private final int xpLeft;

	static XpProgress of(int xp)
	{
		final int total = Math.max(0, Math.min(xp, Experience.MAX_SKILL_XP));
		final int level = Math.min(Experience.getLevelForXp(total), Experience.MAX_REAL_LEVEL);

		final boolean maxed = level >= Experience.MAX_REAL_LEVEL;
		final int from = Experience.getXpForLevel(level);
		final int to = maxed ? Experience.MAX_SKILL_XP : Experience.getXpForLevel(level + 1);

		return new XpProgress(level, maxed ? -1 : level + 1, (double) (total - from) / (to - from), to - total);
	}

	/** e.g. "Lv 12 -> 13: 64% (1,234 xp)", "Lv 99 -> 200m: 6%", "Lv 99: 200m xp". */
	String text()
	{
		return text(XpDisplay.BOTH);
	}

	/**
	 * The XP row in the chosen form: "Lv 12 -> 13: 64%", "Lv 12 -> 13: 1,234 xp"
	 * or both. Past 99 Both stays the percentage alone, as it always has.
	 */
	String text(XpDisplay display)
	{
		return text(display, null);
	}

	/**
	 * "~42 gold rings" or "~42 actions": how many more actions reach the target at
	 * {@code xpPerAction}, rounded up; null with nothing left or no per-action value.
	 * {@code item} is the made item's singular name, or null for the generic wording.
	 */
	static String actionsLeft(long xpLeft, double xpPerAction, String item)
	{
		final long n = GoalMath.actionsLeft(xpLeft, xpPerAction);
		if (n <= 0)
		{
			return null;
		}
		return "~" + GoalMath.number(n) + " "
			+ (item == null ? (n == 1 ? "action" : "actions") : MadeItems.plural(item, (int) Math.min(n, Integer.MAX_VALUE)));
	}

	/** As {@link #text(XpDisplay)}, with {@code actions} (from {@link #actionsLeft}) after the XP left; null leaves it as it was. */
	String text(XpDisplay display, String actions)
	{
		if (nextLevel < 0 && xpLeft <= 0)
		{
			return "Lv " + level + ": 200m xp";
		}

		// Rounded down, so 1 xp short of a level reads 99%, never 100%.
		final int percent = (int) Math.floor(fraction * 100);
		final String head = nextLevel > 0 ? "Lv " + level + " -> " + nextLevel : "Lv " + level + " -> 200m";
		final String left = String.format("%,d xp", xpLeft) + (actions == null ? "" : ", " + actions);
		switch (display)
		{
			case PERCENT:
				return head + ": " + percent + "%";
			case XP_LEFT:
				return head + ": " + left;
			case BOTH:
			default:
				return nextLevel > 0 ? head + ": " + percent + "% (" + left + ")" : head + ": " + percent + "%";
		}
	}
}
