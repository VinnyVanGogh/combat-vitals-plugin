package com.vinnyvangogh.combatvitals;

import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import net.runelite.api.gameval.VarPlayerID;

/**
 * The home teleport and minigame teleport cooldowns.
 *
 * The game keeps, in one varp for each, the minute (counted from the Unix
 * epoch) the teleport was last used. The cooldown ends a fixed time after
 * that, so the time left is worked out against the clock rather than counted
 * down from an announcement. This follows the stock Timers &amp; Buffs plugin
 * (BSD-2): {@code AIDE_TELE_TIMER} is the home teleport and
 * {@code SLUG2_REGIONUID} the minigame teleport.
 *
 * Pure: no client and no clock of its own; the caller passes the time.
 */
final class BuffTeleports
{
	/** The varp that holds when the home teleport was last used. */
	static final int HOME_VARP = VarPlayerID.AIDE_TELE_TIMER;

	/** The varp that holds when the minigame teleport was last used. */
	static final int MINIGAME_VARP = VarPlayerID.SLUG2_REGIONUID;

	private static final int SECONDS_PER_MINUTE = 60;

	private final BuffTimers timers;

	BuffTeleports(BuffTimers timers)
	{
		this.timers = timers;
	}

	/**
	 * One variable changed. Only the two teleport varps matter; a varbit that
	 * lives in one of them is ignored, since its value is not the varp's.
	 *
	 * @param nowSeconds the wall clock, in seconds since the Unix epoch
	 */
	void changed(int varbitId, int varpId, int value, long nowSeconds, Predicate<BuffTimer> shown)
	{
		if (varbitId != -1)
		{
			return;
		}

		if (varpId == HOME_VARP)
		{
			check(BuffTimer.HOME_TELEPORT, value, nowSeconds, shown);
		}
		else if (varpId == MINIGAME_VARP)
		{
			check(BuffTimer.MINIGAME_TELEPORT, value, nowSeconds, shown);
		}
	}

	/**
	 * Reads both cooldowns from the varps as they stand, for when the plugin
	 * starts or the setting is turned on while logged in.
	 */
	void sync(IntUnaryOperator varp, long nowSeconds, Predicate<BuffTimer> shown)
	{
		check(BuffTimer.HOME_TELEPORT, varp.applyAsInt(HOME_VARP), nowSeconds, shown);
		check(BuffTimer.MINIGAME_TELEPORT, varp.applyAsInt(MINIGAME_VARP), nowSeconds, shown);
	}

	/** Ends the teleport timers, as when their setting is turned off. */
	void stop()
	{
		timers.remove(BuffTimer.HOME_TELEPORT);
		timers.remove(BuffTimer.MINIGAME_TELEPORT);
	}

	private void check(BuffTimer timer, int lastUsedMinute, long nowSeconds, Predicate<BuffTimer> shown)
	{
		if (!shown.test(timer))
		{
			timers.remove(timer);
			return;
		}

		final long secondsLeft = lastUsedMinute * (long) SECONDS_PER_MINUTE + secondsLong(timer) - nowSeconds;
		if (secondsLeft <= 0)
		{
			timers.remove(timer);
			return;
		}

		// A game tick is 0.6 s, so ticks = seconds * 5 / 3, rounded up so the
		// timer does not end a moment early.
		final int ticks = (int) Math.min(Integer.MAX_VALUE, (secondsLeft * 5 + 2) / 3);
		timers.start(timer, ticks);
	}

	/** The cooldown's whole length in seconds, from the catalogue's tick length. */
	private static long secondsLong(BuffTimer timer)
	{
		return timer.fixedTicks() * 3L / 5;
	}
}
