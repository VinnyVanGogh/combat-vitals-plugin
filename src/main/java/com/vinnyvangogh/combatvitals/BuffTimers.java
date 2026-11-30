package com.vinnyvangogh.combatvitals;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The timers running now: which {@link BuffTimer}s are active and how many
 * game ticks each has left.
 *
 * The plugin starts a timer when the game says an effect began (a varbit, a
 * chat line, a spot animation) and calls {@link #tick()} once a game tick.
 * Starting a timer again restarts it, as the stock Timers &amp; Buffs plugin
 * does, so a varbit that reports the time left can simply be re-fed.
 *
 * Pure: no client. Client thread only; not thread safe.
 */
final class BuffTimers
{
	/** Seconds left at or under which a timer is urgent. */
	static final int URGENT_SECONDS = 10;

	/** One running timer. */
	static final class Active
	{
		private final BuffTimer timer;
		private final int remaining;
		private final int total;

		Active(BuffTimer timer, int remaining, int total)
		{
			this.timer = timer;
			this.remaining = remaining;
			this.total = total;
		}

		BuffTimer timer()
		{
			return timer;
		}

		/** Game ticks left. */
		int remaining()
		{
			return remaining;
		}

		/** Share left, 1 just after it starts down to 0 at the end, for a bar that drains. */
		double fraction()
		{
			return total <= 0 ? 0 : Math.min(1.0, remaining / (double) total);
		}

		boolean urgent()
		{
			return seconds(remaining) <= URGENT_SECONDS;
		}

		String text()
		{
			return format(remaining);
		}
	}

	private final Map<BuffTimer, int[]> running = new EnumMap<>(BuffTimer.class);

	/**
	 * Starts, or restarts, a timer with {@code ticks} left.
	 *
	 * @param ticks game ticks left; a timer with a fixed length may pass its own
	 *              {@link BuffTimer#fixedTicks()}. Zero or less ends the timer.
	 */
	void start(BuffTimer timer, int ticks)
	{
		if (ticks <= 0)
		{
			remove(timer);
			return;
		}

		if (timer.family() != BuffTimer.Family.NONE)
		{
			for (BuffTimer other : BuffTimer.values())
			{
				if (other != timer && other.family() == timer.family())
				{
					running.remove(other);
				}
			}
		}

		final int[] now = running.get(timer);
		// The bar drains against the longest the timer has been given since it
		// last stopped, so a varbit that re-reports a shorter time does not
		// make the bar jump back to full.
		final int total = now == null ? ticks : Math.max(now[1], ticks);
		running.put(timer, new int[] {ticks, total});
	}

	/** Starts a timer for its own fixed length. */
	void start(BuffTimer timer)
	{
		start(timer, timer.fixedTicks());
	}

	void remove(BuffTimer timer)
	{
		running.remove(timer);
	}

	boolean isActive(BuffTimer timer)
	{
		return running.containsKey(timer);
	}

	/** Ticks left on a timer, or 0 when it is not running. */
	int remaining(BuffTimer timer)
	{
		final int[] now = running.get(timer);
		return now == null ? 0 : now[0];
	}

	/** One game tick has passed. */
	void tick()
	{
		running.values().removeIf(t -> --t[0] <= 0);
	}

	/** The player died: ends the timers the stock plugin ends on death. */
	void died()
	{
		running.keySet().removeIf(BuffTimer::removedOnDeath);
	}

	void clear()
	{
		running.clear();
	}

	boolean isEmpty()
	{
		return running.isEmpty();
	}

	/** The running timers, in catalogue order, for drawing. */
	List<Active> active()
	{
		final List<Active> out = new ArrayList<>(running.size());
		for (Map.Entry<BuffTimer, int[]> e : running.entrySet())
		{
			out.add(new Active(e.getKey(), e.getValue()[0], e.getValue()[1]));
		}
		return out;
	}

	/** Whole seconds in {@code ticks} game ticks (0.6 s each), rounded up. */
	static int seconds(int ticks)
	{
		return ticks <= 0 ? 0 : (ticks * 3 + 4) / 5;
	}

	/** {@code 4:32}, or {@code 1:02:03} from an hour up. */
	static String format(int ticks)
	{
		final int s = seconds(ticks);
		final int h = s / 3600;
		final int m = s / 60 % 60;
		final int sec = s % 60;
		if (h > 0)
		{
			return h + ":" + (m < 10 ? "0" : "") + m + ":" + (sec < 10 ? "0" : "") + sec;
		}
		return (s / 60) + ":" + (sec < 10 ? "0" : "") + sec;
	}
}
