package com.vinnyvangogh.combatvitals;

import java.util.function.Predicate;
import net.runelite.api.gameval.SpotanimID;

/**
 * The freeze timer: starts on the "You have been frozen!" line, corrects the
 * length from the spot animation the spell leaves on the player, and ends when
 * the player moves.
 *
 * The rules follow the stock RuneLite Timers &amp; Buffs plugin's freeze code
 * (BSD-2); this plugin's code is its own. The game only says "frozen", so the
 * line starts the longest freeze (ice barrage) and a spot animation on the
 * same game tick downgrades it to the spell actually cast. Bind, snare and
 * entangle only show as a spot animation.
 *
 * Pure: the plugin passes the tick, the spot animation and the player's tile.
 * Client thread only.
 */
final class BuffFreeze
{
	/** Spot animation ids of each spell's impact, as the stock plugin pairs them with its timers. */
	static final int BIND_GRAPHIC = SpotanimID.BIND_IMPACT;
	static final int SNARE_GRAPHIC = SpotanimID.SNARE_IMPACT;
	static final int ENTANGLE_GRAPHIC = SpotanimID.ENTANGLE_IMPACT;
	static final int ICE_RUSH_GRAPHIC = SpotanimID.ICE_RUSH_IMPACT;
	// The API's names for these two are the other way round from the spells
	// they belong to (burst is the 16 tick freeze, blitz the 24 tick one).
	static final int ICE_BURST_GRAPHIC = SpotanimID.ICE_BLITZ_IMPACT;
	static final int ICE_BLITZ_GRAPHIC = SpotanimID.ICE_BURST_IMPACT;

	private final BuffTimers timers;
	private BuffTimer current;
	private int freezeTick = -1;
	private Object lastPosition;

	BuffFreeze(BuffTimers timers)
	{
		this.timers = timers;
	}

	/** A chat line (colour tags removed) at game tick {@code tick}. */
	void chat(String message, int tick, Predicate<BuffTimer> shown)
	{
		if (message != null && message.endsWith(BuffChat.FROZEN) && shown.test(BuffTimer.ICE_BARRAGE))
		{
			begin(BuffTimer.ICE_BARRAGE, tick);
		}
	}

	/** The local player's spot animation changed to {@code graphic} at game tick {@code tick}. */
	void graphic(int graphic, int tick, Predicate<BuffTimer> shown)
	{
		final BuffTimer direct = direct(graphic);
		if (direct != null && shown.test(direct))
		{
			begin(direct, tick);
		}

		// The line and the spot animation arrive on the same tick; only then is
		// the animation the spell that froze the player.
		if (freezeTick == tick)
		{
			final BuffTimer ice = ice(graphic);
			if (ice != null && shown.test(ice))
			{
				timers.remove(BuffTimer.ICE_BARRAGE);
				begin(ice, tick);
			}
		}
	}

	/**
	 * One game tick. Moving ends the freeze, except on the tick it began.
	 *
	 * @param position the player's tile; anything with a working {@code equals}
	 */
	void tick(int tick, Object position)
	{
		if (current != null)
		{
			if (!timers.isActive(current))
			{
				current = null;
			}
			else if (freezeTick != tick && lastPosition != null && !lastPosition.equals(position))
			{
				timers.remove(current);
				current = null;
			}
		}
		lastPosition = position;
	}

	/** Vorkath's freeze spawn is gone: the barrage timer ends with it. */
	void vorkathGone()
	{
		timers.remove(BuffTimer.ICE_BARRAGE);
		if (current == BuffTimer.ICE_BARRAGE)
		{
			current = null;
		}
	}

	/** Ends every freeze timer, for when they are switched off. */
	void stop()
	{
		timers.remove(BuffTimer.BIND);
		timers.remove(BuffTimer.SNARE);
		timers.remove(BuffTimer.ENTANGLE);
		timers.remove(BuffTimer.ICE_RUSH);
		timers.remove(BuffTimer.ICE_BURST);
		timers.remove(BuffTimer.ICE_BLITZ);
		timers.remove(BuffTimer.ICE_BARRAGE);
		reset();
	}

	/** Forgets what was tracked, for a login or the plugin starting. */
	void reset()
	{
		current = null;
		freezeTick = -1;
		lastPosition = null;
	}

	private void begin(BuffTimer timer, int tick)
	{
		timers.start(timer);
		current = timer;
		freezeTick = tick;
	}

	private static BuffTimer direct(int graphic)
	{
		if (graphic == BIND_GRAPHIC)
		{
			return BuffTimer.BIND;
		}
		if (graphic == SNARE_GRAPHIC)
		{
			return BuffTimer.SNARE;
		}
		if (graphic == ENTANGLE_GRAPHIC)
		{
			return BuffTimer.ENTANGLE;
		}
		return null;
	}

	private static BuffTimer ice(int graphic)
	{
		if (graphic == ICE_RUSH_GRAPHIC)
		{
			return BuffTimer.ICE_RUSH;
		}
		if (graphic == ICE_BURST_GRAPHIC)
		{
			return BuffTimer.ICE_BURST;
		}
		if (graphic == ICE_BLITZ_GRAPHIC)
		{
			return BuffTimer.ICE_BLITZ;
		}
		return null;
	}
}
