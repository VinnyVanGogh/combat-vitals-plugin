package com.vinnyvangogh.combatvitals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.gameval.ObjectID;

/**
 * The Pyramid Plunder doors, spear traps, urns, golden chest and sarcophagus
 * on the scene, kept so the highlight overlay can outline them. Covers the
 * stock RuneLite Pyramid Plunder plugin's highlights (BSD 2-Clause): the same
 * object ids, and the same rules for when each one is worth outlining.
 *
 * <ul>
 * <li>Doors: the four tomb doors in a room; only the one still closed (its
 * impostor is {@link ObjectID#NTK_TOMB_DOOR_NOANIM}) is outlined.</li>
 * <li>Spear traps: only while the game's trap varbit is on, which it sets
 * when you enter a room and clears once you are past the traps.</li>
 * <li>Urns, chest, sarcophagus: only while still closed, and from the room
 * number the player picked and up.</li>
 * </ul>
 *
 * Pure: whatever the client spawned in, whatever is wanted out. Client thread
 * only; not thread safe.
 */
final class PyramidPlunderMarks
{
	enum Kind
	{
		DOOR, SPEARTRAP, URN, CHEST, SARCOPHAGUS
	}

	/** An object to consider outlining. {@code thing} is the client's object, kept opaque. */
	static final class Mark
	{
		final Object thing;
		final Kind kind;

		Mark(Object thing, Kind kind)
		{
			this.thing = thing;
			this.kind = kind;
		}
	}

	private static final int[] DOOR_IDS = {
		ObjectID.NTK_TOMB_DOOR1, ObjectID.NTK_TOMB_DOOR2, ObjectID.NTK_TOMB_DOOR3, ObjectID.NTK_TOMB_DOOR4};

	private static final int[] URN_IDS = {
		ObjectID.NTK_URN_TYPE1_MULTI_1, ObjectID.NTK_URN_TYPE1_MULTI_2, ObjectID.NTK_URN_TYPE1_MULTI_3,
		ObjectID.NTK_URN_TYPE1_MULTI_4, ObjectID.NTK_URN_TYPE1_MULTI_5, ObjectID.NTK_URN_TYPE2_MULTI_6,
		ObjectID.NTK_URN_TYPE2_MULTI_7, ObjectID.NTK_URN_TYPE2_MULTI_8, ObjectID.NTK_URN_TYPE2_MULTI_9,
		ObjectID.NTK_URN_TYPE2_MULTI_10, ObjectID.NTK_URN_TYPE3_MULTI_11, ObjectID.NTK_URN_TYPE3_MULTI_12,
		ObjectID.NTK_URN_TYPE3_MULTI_13, ObjectID.NTK_URN_TYPE3_MULTI_14, ObjectID.NTK_URN_TYPE3_MULTI_15};

	private static final int[] URN_CLOSED_IDS = {
		ObjectID.NTK_URN1_CLOSED, ObjectID.NTK_URN2_CLOSED, ObjectID.NTK_URN3_CLOSED};

	/** The room number after which the "from room" settings mean never: there are only 8. */
	static final int NEVER = 9;

	private final List<Mark> marks = new ArrayList<>();

	/** The kind of Pyramid Plunder object this id is, or null for anything else. */
	static Kind kindOf(int objectId)
	{
		if (contains(DOOR_IDS, objectId))
		{
			return Kind.DOOR;
		}
		if (objectId == ObjectID.NTK_SPEARTRAP_INMOTION)
		{
			return Kind.SPEARTRAP;
		}
		if (contains(URN_IDS, objectId))
		{
			return Kind.URN;
		}
		if (objectId == ObjectID.NTK_GOLDEN_CHEST_MULTI)
		{
			return Kind.CHEST;
		}
		return objectId == ObjectID.NTK_SARCOPHAGUS_MULTI ? Kind.SARCOPHAGUS : null;
	}

	/**
	 * Whether the object's current form (its impostor's id, -1 if it has none)
	 * is the unopened one: a closed door, urn, chest or sarcophagus. Spear
	 * traps have no such form; the trap varbit decides them.
	 */
	static boolean closed(Kind kind, int impostorId)
	{
		switch (kind)
		{
			case DOOR:
				return impostorId == ObjectID.NTK_TOMB_DOOR_NOANIM;
			case URN:
				return contains(URN_CLOSED_IDS, impostorId);
			case CHEST:
				return impostorId == ObjectID.NTK_GOLDEN_CHEST_CLOSED;
			case SARCOPHAGUS:
				return impostorId == ObjectID.NTK_SARCOPHAGUS;
			default:
				return false;
		}
	}

	/** Whether a container (urn, chest, sarcophagus) is outlined in room {@code room} when the player chose {@code fromRoom} and up. */
	static boolean fromRoom(int fromRoom, int room)
	{
		return fromRoom <= room;
	}

	void objectSpawned(Object thing, int id)
	{
		final Kind kind = kindOf(id);
		if (kind != null)
		{
			marks.add(new Mark(thing, kind));
		}
	}

	void despawned(Object thing)
	{
		marks.removeIf(m -> m.thing == thing);
	}

	void clear()
	{
		marks.clear();
	}

	List<Mark> marks()
	{
		return Collections.unmodifiableList(marks);
	}

	private static boolean contains(int[] ids, int id)
	{
		for (int candidate : ids)
		{
			if (candidate == id)
			{
				return true;
			}
		}
		return false;
	}
}
