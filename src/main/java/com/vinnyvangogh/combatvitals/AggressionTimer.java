package com.vinnyvangogh.combatvitals;

import java.util.*;

/**
 * When nearby NPCs stop being aggressive, after the game's tolerance rule:
 * about ten minutes in an area of 21x21 tiles, then they ignore you until you
 * leave it. Like the base client's "NPC Aggression Timer" plugin (our own
 * reimplementation of its rule, no dependency on it), the last two areas are
 * remembered: walking out of both starts a new area centred where you stand,
 * the older one is dropped and the timer starts again. Crossing the outline of
 * the two areas together is what resets it, so the lines stay after the timer
 * runs out.
 *
 * Unverified in game: tracking starts when an NPC first targets you. A world
 * hop or a jump of more than {@link #JUMP} tiles in one tick (a teleport)
 * forgets both areas.
 *
 * Pure: tiles, world and game ticks in; a state, text and edges out.
 */
final class AggressionTimer
{
	enum State
	{
		IDLE, RUNNING, CALM
	}

	/** Ten minutes of 0.6 s ticks. */
	static final int TIMER_TICKS = 1000;
	/** Tiles from the centre to the edge: 21x21. */
	static final int RADIUS = 10;
	/** The base plugin's teleport distance, four radii. */
	static final int JUMP = RADIUS * 4;

	private boolean started;
	/** The two areas' centres, x then y; {@code older} is null until a second area is known. */
	private int[] older;
	private int[] newer;
	private int plane;
	private int world = -1;
	private int startTick;
	private int lastX;
	private int lastY;
	private List<int[]> edges;

	/** An NPC targeted the player; starts tracking if it is not already. */
	void aggressed(int x, int y, int plane, int world, int tick)
	{
		if (started)
		{
			return;
		}
		started = true;
		older = null;
		this.world = world;
		this.plane = plane;
		recentre(x, y, tick);
	}

	/** Once per game tick, with where the player stands. */
	void tick(int x, int y, int plane, int world, int tick)
	{
		if (!started)
		{
			return;
		}
		if (this.world != world || Math.max(Math.abs(x - lastX), Math.abs(y - lastY)) > JUMP)
		{
			clear();
			return;
		}
		this.plane = plane;
		if (!inArea(x, y))
		{
			older = newer;
			recentre(x, y, tick);
		}
		lastX = x;
		lastY = y;
	}

	private void recentre(int x, int y, int tick)
	{
		newer = new int[]{x, y};
		startTick = tick;
		lastX = x;
		lastY = y;
		edges = null;
	}

	void clear()
	{
		started = false;
		world = -1;
		older = null;
		newer = null;
		edges = null;
	}

	State state(int tick)
	{
		if (!started)
		{
			return State.IDLE;
		}
		return remainingTicks(tick) > 0 ? State.RUNNING : State.CALM;
	}

	int remainingTicks(int tick)
	{
		return started ? Math.max(0, TIMER_TICKS - (tick - startTick)) : 0;
	}

	private static boolean inside(int[] centre, int x, int y)
	{
		return centre != null && Math.max(Math.abs(x - centre[0]), Math.abs(y - centre[1])) <= RADIUS;
	}

	/** Inside either remembered area. */
	boolean inArea(int x, int y)
	{
		return started && (inside(newer, x, y) || inside(older, x, y));
	}

	int plane()
	{
		return plane;
	}

	/** Tiles from where the player last stood to the nearest tile outside both areas; 0 while idle. */
	int tilesToLine()
	{
		for (int r = 1; started && r <= 4 * RADIUS + 2; r++)
		{
			for (int d = -r; d <= r; d++)
			{
				if (!inArea(lastX + d, lastY - r) || !inArea(lastX + d, lastY + r)
					|| !inArea(lastX - r, lastY + d) || !inArea(lastX + r, lastY + d))
				{
					return r;
				}
			}
		}
		return 0;
	}

	/**
	 * The outline of both areas together, as one-tile segments between tile
	 * corners {x1, y1, x2, y2} (a tile x spans corners x to x+1). Worked out
	 * once per new area, not per frame.
	 */
	List<int[]> edges()
	{
		if (!started)
		{
			return Collections.emptyList();
		}
		if (edges == null)
		{
			List<int[]> out = new ArrayList<>();
			int minX = newer[0] - RADIUS - (older == null ? 0 : Math.max(0, newer[0] - older[0]));
			int minY = newer[1] - RADIUS - (older == null ? 0 : Math.max(0, newer[1] - older[1]));
			int maxX = newer[0] + RADIUS + (older == null ? 0 : Math.max(0, older[0] - newer[0]));
			int maxY = newer[1] + RADIUS + (older == null ? 0 : Math.max(0, older[1] - newer[1]));
			for (int x = minX; x <= maxX; x++)
			{
				for (int y = minY; y <= maxY; y++)
				{
					if (!inArea(x, y))
					{
						continue;
					}
					if (!inArea(x - 1, y))
					{
						out.add(new int[]{x, y, x, y + 1});
					}
					if (!inArea(x + 1, y))
					{
						out.add(new int[]{x + 1, y, x + 1, y + 1});
					}
					if (!inArea(x, y - 1))
					{
						out.add(new int[]{x, y, x + 1, y});
					}
					if (!inArea(x, y + 1))
					{
						out.add(new int[]{x, y + 1, x + 1, y + 1});
					}
				}
			}
			edges = out;
		}
		return edges;
	}

	/** "Aggressive for 9:54", "Not aggressive - cross the line to reset", or null while idle. */
	String text(int tick)
	{
		final State state = state(tick);
		if (state == State.RUNNING)
		{
			final int seconds = (int) Math.ceil(remainingTicks(tick) * 0.6);
			return String.format("Aggressive for %d:%02d", seconds / 60, seconds % 60);
		}
		return state == State.CALM ? "Not aggressive - cross the line to reset" : null;
	}
}
