package com.vinnyvangogh.combatvitals;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntToLongFunction;

/**
 * Pyramid Plunder run state for the skilling badge: which room you are in,
 * what it asks of you, how long is left, and what this room has paid so far.
 *
 * Replaces the stock Pyramid Plunder plugin's timer and room readout. The
 * stock plugin is BSD-2; nothing is copied, the thieving levels are the OSRS
 * wiki's table.
 *
 * Pure: values the client reported in, text and decisions out. Client thread
 * only; not thread safe.
 */
final class PyramidPlunder
{
	static final int ROOMS = 8;

	/** Thieving level each room asks for, room 1 first (OSRS wiki, Pyramid Plunder). */
	private static final int[] LEVEL_FOR_ROOM = {21, 31, 41, 51, 61, 71, 81, 91};

	/** Seconds left at or under which the timer is urgent. */
	static final int URGENT_SECONDS = 30;

	/** Length of a run in game ticks (5 minutes); a tick is 0.6 s. */
	static final int DURATION_TICKS = 500;

	private int room;
	private int secondsLeft = -1;
	private int roomXp;
	private long roomLoot;
	private int roomItems;
	/** Thieving experience last reported by the client, or -1 before the first report. */
	private int lastThievingXp = -1;
	/** The inventory last reported, item id to quantity, or null before the first report. */
	private Map<Integer, Integer> lastInventory;

	/** Thieving level room {@code room} (1..8) asks for, or -1 out of range. */
	static int levelForRoom(int room)
	{
		return room < 1 || room > ROOMS ? -1 : LEVEL_FOR_ROOM[room - 1];
	}

	/**
	 * The room number the game reports. A new room starts that room's tally
	 * from zero; the same room again changes nothing.
	 */
	void setRoom(int room)
	{
		if (room == this.room)
		{
			return;
		}
		this.room = room;
		roomXp = 0;
		roomLoot = 0;
		roomItems = 0;
	}

	/** Seconds the timer shows, or a negative number when it is not showing. */
	void setSecondsLeft(int seconds)
	{
		secondsLeft = seconds;
	}

	/**
	 * The run timer as the game counts it: game ticks elapsed since the run
	 * began (the varbit the stock plugin reads). Zero or less means no run is
	 * timing, so the timer hides.
	 */
	void setElapsedTicks(int ticks)
	{
		secondsLeft = ticks <= 0 ? -1 : Math.max(0, DURATION_TICKS - ticks) * 3 / 5;
	}

	void addXp(int xp)
	{
		if (room > 0 && xp > 0)
		{
			roomXp += xp;
		}
	}

	/**
	 * Total Thieving experience as the client reports it. The first report is
	 * a baseline; each rise after it counts toward the current room.
	 */
	void thievingXp(int total)
	{
		if (lastThievingXp >= 0 && total > lastThievingXp)
		{
			addXp(total - lastThievingXp);
		}
		lastThievingXp = total;
	}

	/** An item taken from an urn, chest or sarcophagus, worth {@code value} gp in total. */
	void addLoot(long value, int quantity)
	{
		if (room > 0 && quantity > 0)
		{
			roomLoot += Math.max(0, value);
			roomItems += quantity;
		}
	}

	/**
	 * The inventory after a change, item id to total quantity. The first
	 * report is a baseline; after it, every item whose count rose while in a
	 * room is loot from that room, valued at {@code unitPrice} each. Inside
	 * the pyramid the only things that land in the inventory are the urn,
	 * chest and sarcophagus rewards, so any rise is counted.
	 */
	void inventory(Map<Integer, Integer> now, IntToLongFunction unitPrice)
	{
		final Map<Integer, Integer> before = lastInventory;
		lastInventory = new HashMap<>(now);
		if (before == null || room <= 0)
		{
			return;
		}
		for (Map.Entry<Integer, Integer> entry : now.entrySet())
		{
			final int gained = entry.getValue() - before.getOrDefault(entry.getKey(), 0);
			if (gained > 0)
			{
				addLoot(Math.max(0L, unitPrice.applyAsLong(entry.getKey())) * gained, gained);
			}
		}
	}

	/** Leaving the pyramid, or logging out. */
	void clear()
	{
		room = 0;
		secondsLeft = -1;
		roomXp = 0;
		roomLoot = 0;
		roomItems = 0;
		lastThievingXp = -1;
	}

	boolean active()
	{
		return room > 0;
	}

	int room()
	{
		return room;
	}

	int roomXp()
	{
		return roomXp;
	}

	long roomLoot()
	{
		return roomLoot;
	}

	int roomItems()
	{
		return roomItems;
	}

	boolean urgent()
	{
		return active() && secondsLeft >= 0 && secondsLeft <= URGENT_SECONDS;
	}

	/**
	 * Share of the run used up, 0 at the start to 1 at time up, for the
	 * badge's bar (green to red as it fills); full once urgent, so the last
	 * 30 seconds read solid red. -1 while the timer is not showing.
	 */
	double timerFill()
	{
		if (!active() || secondsLeft < 0)
		{
			return -1;
		}
		if (urgent())
		{
			return 1.0;
		}
		return Math.max(0.0, 1.0 - secondsLeft / (DURATION_TICKS * 0.6));
	}

	/** Whether the player's Thieving level opens the next room. */
	boolean nextRoomOpen(int thievingLevel)
	{
		return room < ROOMS && thievingLevel >= levelForRoom(room + 1);
	}

	/** {@code 4:32}, or empty while the timer is not showing. */
	String timerText()
	{
		if (!active() || secondsLeft < 0)
		{
			return "";
		}
		return (secondsLeft / 60) + ":" + (secondsLeft % 60 < 10 ? "0" : "") + (secondsLeft % 60);
	}

	/** {@code Room 3/8}, or empty outside a run. */
	String roomText()
	{
		return active() ? "Room " + room + "/" + ROOMS : "";
	}

	/**
	 * {@code Room 3/8 · 4:32 · 1,240 xp · 12k gp} for the badge; the timer
	 * only while it is showing, the xp and loot only once this room has paid
	 * some (loot with no price shows as an item count).
	 */
	String label()
	{
		if (!active())
		{
			return "";
		}
		final StringBuilder sb = new StringBuilder(roomText());
		final String timer = timerText();
		if (!timer.isEmpty())
		{
			sb.append(" · ").append(timer);
		}
		if (roomXp > 0)
		{
			sb.append(" · ").append(String.format("%,d", roomXp)).append(" xp");
		}
		if (roomLoot > 0)
		{
			sb.append(" · ").append(PillarText.compact(roomLoot)).append(" gp");
		}
		else if (roomItems > 0)
		{
			sb.append(" · ").append(roomItems).append(roomItems == 1 ? " item" : " items");
		}
		return sb.toString();
	}
}
