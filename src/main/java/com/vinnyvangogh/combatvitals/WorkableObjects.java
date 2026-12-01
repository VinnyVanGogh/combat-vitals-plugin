package com.vinnyvangogh.combatvitals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;

/**
 * The loaded trees and rocks the player can chop or mine, kept from spawn and
 * despawn events, and the choice of the next one to point the arrow at.
 *
 * A tree is more than one tile (a yew is 2x2) and the game names whichever of
 * its tiles was clicked, so every tile an object covers answers to the same
 * {@link Entry}, anchored at its south-west tile. Keyed by one tile only, a
 * click on any other tile of the same tree finds nothing and no arrow is set.
 *
 * Pure: object definitions come in as a function, so it needs no client.
 */
final class WorkableObjects
{
	/** What a tree or rock is: its skill and its name, so "Oak tree" is followed by another oak. */
	static final class Kind
	{
		private final Skill skill;
		private final String name;

		Kind(Skill skill, String name)
		{
			this.skill = skill;
			this.name = name;
		}

		Skill skill()
		{
			return skill;
		}

		String name()
		{
			return name;
		}

		boolean same(Kind other)
		{
			return other != null && skill == other.skill && name != null && name.equals(other.name);
		}
	}

	/** One tree or rock, however many tiles it covers, at its south-west tile. */
	static final class Entry
	{
		private final Kind kind;
		private final int x;
		private final int y;
		private final int plane;

		private Entry(Kind kind, int x, int y, int plane)
		{
			this.kind = kind;
			this.x = x;
			this.y = y;
			this.plane = plane;
		}

		Kind kind()
		{
			return kind;
		}

		int x()
		{
			return x;
		}

		int y()
		{
			return y;
		}

		int plane()
		{
			return plane;
		}

		boolean anchoredAt(int atX, int atY, int atPlane)
		{
			return x == atX && y == atY && plane == atPlane;
		}
	}

	/** An object's menu name and options by id: what the definition says; null for none. */
	interface Definitions
	{
		String name(int id);

		String[] actions(int id);
	}

	private final Map<Long, Entry> byTile = new HashMap<>();

	/**
	 * What chopping or mining the object with this id trains, or null for any
	 * other object (a stump, a door, a bank booth).
	 */
	static Kind kindOf(int id, Definitions definitions)
	{
		final String name = definitions.name(id);
		final String[] actions = definitions.actions(id);
		if (actions == null)
		{
			return null;
		}
		for (String action : actions)
		{
			final Skill skill = SkillingActions.forOption(action, name);
			if (skill == Skill.WOODCUTTING || skill == Skill.MINING)
			{
				return new Kind(skill, name);
			}
		}
		return null;
	}

	/** The skills whose badge offers "Point to next spot". */
	static boolean offersNextSpot(Skill skill)
	{
		return skill == Skill.FISHING || skill == Skill.WOODCUTTING || skill == Skill.MINING;
	}

	/** An object spawned, covering these tiles (inclusive). A kind of null is not workable and ignored. */
	void add(Kind kind, int minX, int minY, int maxX, int maxY, int plane)
	{
		if (kind == null)
		{
			return;
		}
		final Entry entry = new Entry(kind, minX, minY, plane);
		for (int x = minX; x <= maxX; x++)
		{
			for (int y = minY; y <= maxY; y++)
			{
				byTile.put(SpotPathing.tile(x, y, plane), entry);
			}
		}
	}

	/**
	 * An object despawned, from the tiles it covered.
	 *
	 * @return what was removed, or null when it was not a workable object
	 */
	Entry remove(int minX, int minY, int maxX, int maxY, int plane)
	{
		final Entry entry = byTile.get(SpotPathing.tile(minX, minY, plane));
		if (entry == null || !entry.anchoredAt(minX, minY, plane))
		{
			return null;
		}
		for (int x = minX; x <= maxX; x++)
		{
			for (int y = minY; y <= maxY; y++)
			{
				if (byTile.get(SpotPathing.tile(x, y, plane)) == entry)
				{
					byTile.remove(SpotPathing.tile(x, y, plane));
				}
			}
		}
		return entry;
	}

	/** The object covering this tile, or null. */
	Entry at(int x, int y, int plane)
	{
		return byTile.get(SpotPathing.tile(x, y, plane));
	}

	void clear()
	{
		byTile.clear();
	}

	/** Each loaded object of this kind once, as a candidate at its anchor tile. */
	List<NextObjectSpot.Candidate> candidates(Kind kind)
	{
		final List<NextObjectSpot.Candidate> out = new ArrayList<>();
		for (Entry entry : byTile.values())
		{
			// Every tile of an object maps to the one entry: only its anchor tile counts it.
			if (entry.kind.same(kind) && byTile.get(SpotPathing.tile(entry.x, entry.y, entry.plane)) == entry)
			{
				final NextObjectSpot.Candidate candidate = new NextObjectSpot.Candidate(entry.x, entry.y, entry.plane);
				boolean seen = false;
				for (NextObjectSpot.Candidate other : out)
				{
					seen |= other.x() == candidate.x() && other.y() == candidate.y() && other.plane() == candidate.plane();
				}
				if (!seen)
				{
					out.add(candidate);
				}
			}
		}
		return out;
	}

	/**
	 * Points the hint arrow at the nearest loaded object of the same kind as
	 * the one worked, never that one.
	 *
	 * @return whether the arrow is pointing at one now
	 */
	boolean pointAtNext(Entry worked, int playerX, int playerY, int playerPlane, NextSpotArrow arrow)
	{
		if (worked == null)
		{
			return false;
		}
		final NextObjectSpot.Candidate next = NextObjectSpot.nearest(candidates(worked.kind), playerX, playerY,
			playerPlane, worked.x, worked.y, worked.plane);
		return next != null && arrow.point(NextSpotArrow.Target.tile(next.x(), next.y(), next.plane()));
	}
}
