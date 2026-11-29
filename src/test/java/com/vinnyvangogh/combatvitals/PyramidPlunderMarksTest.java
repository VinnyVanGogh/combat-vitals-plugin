package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

public class PyramidPlunderMarksTest
{
	@Test
	public void unrelatedObjectsAreNotMarked()
	{
		assertNull(PyramidPlunderMarks.kindOf(-1));
		assertNull(PyramidPlunderMarks.kindOf(0));
		final PyramidPlunderMarks marks = new PyramidPlunderMarks();
		marks.objectSpawned(new Object(), 1);
		assertTrue(marks.marks().isEmpty());
	}

	@Test
	public void eachKindIsRecognisedById()
	{
		assertEquals(PyramidPlunderMarks.Kind.DOOR, PyramidPlunderMarks.kindOf(ObjectID.NTK_TOMB_DOOR1));
		assertEquals(PyramidPlunderMarks.Kind.DOOR, PyramidPlunderMarks.kindOf(ObjectID.NTK_TOMB_DOOR4));
		assertEquals(PyramidPlunderMarks.Kind.SPEARTRAP, PyramidPlunderMarks.kindOf(ObjectID.NTK_SPEARTRAP_INMOTION));
		assertEquals(PyramidPlunderMarks.Kind.URN, PyramidPlunderMarks.kindOf(ObjectID.NTK_URN_TYPE1_MULTI_1));
		assertEquals(PyramidPlunderMarks.Kind.URN, PyramidPlunderMarks.kindOf(ObjectID.NTK_URN_TYPE3_MULTI_15));
		assertEquals(PyramidPlunderMarks.Kind.CHEST, PyramidPlunderMarks.kindOf(ObjectID.NTK_GOLDEN_CHEST_MULTI));
		assertEquals(PyramidPlunderMarks.Kind.SARCOPHAGUS, PyramidPlunderMarks.kindOf(ObjectID.NTK_SARCOPHAGUS_MULTI));
	}

	@Test
	public void onlyTheUnopenedFormIsClosed()
	{
		assertTrue(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.DOOR, ObjectID.NTK_TOMB_DOOR_NOANIM));
		assertTrue(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.URN, ObjectID.NTK_URN2_CLOSED));
		assertTrue(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.CHEST, ObjectID.NTK_GOLDEN_CHEST_CLOSED));
		assertTrue(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.SARCOPHAGUS, ObjectID.NTK_SARCOPHAGUS));
	}

	@Test
	public void noImpostorOrAnotherFormIsNotClosed()
	{
		for (PyramidPlunderMarks.Kind kind : PyramidPlunderMarks.Kind.values())
		{
			assertFalse(kind + " with no impostor", PyramidPlunderMarks.closed(kind, -1));
		}
		assertFalse(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.URN, ObjectID.NTK_GOLDEN_CHEST_CLOSED));
		assertFalse(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.DOOR, ObjectID.NTK_URN1_CLOSED));
		assertFalse(PyramidPlunderMarks.closed(PyramidPlunderMarks.Kind.SPEARTRAP, ObjectID.NTK_TOMB_DOOR_NOANIM));
	}

	@Test
	public void aContainerIsWantedFromTheChosenRoomAndUp()
	{
		assertTrue(PyramidPlunderMarks.fromRoom(1, 1));
		assertTrue(PyramidPlunderMarks.fromRoom(3, 3));
		assertTrue(PyramidPlunderMarks.fromRoom(3, 8));
		assertFalse(PyramidPlunderMarks.fromRoom(3, 2));
	}

	@Test
	public void neverMeansNeverInAnyRoom()
	{
		for (int room = 1; room <= PyramidPlunder.ROOMS; room++)
		{
			assertFalse("room " + room, PyramidPlunderMarks.fromRoom(PyramidPlunderMarks.NEVER, room));
		}
	}

	@Test
	public void aSpawnIsKeptAndItsDespawnDropsOnlyThatOne()
	{
		final PyramidPlunderMarks marks = new PyramidPlunderMarks();
		final Object door = new Object();
		final Object urn = new Object();
		marks.objectSpawned(door, ObjectID.NTK_TOMB_DOOR2);
		marks.objectSpawned(urn, ObjectID.NTK_URN_TYPE2_MULTI_7);
		assertEquals(2, marks.marks().size());
		assertSame(door, marks.marks().get(0).thing);
		assertEquals(PyramidPlunderMarks.Kind.URN, marks.marks().get(1).kind);

		marks.despawned(door);
		assertEquals(1, marks.marks().size());
		assertSame(urn, marks.marks().get(0).thing);
	}

	@Test
	public void despawnMatchesTheObjectItselfNotAnEqualOne()
	{
		final PyramidPlunderMarks marks = new PyramidPlunderMarks();
		final String a = new String("door");
		final String b = new String("door");
		marks.objectSpawned(a, ObjectID.NTK_TOMB_DOOR1);
		marks.despawned(b);
		assertEquals(1, marks.marks().size());
	}

	@Test
	public void clearForgetsEverything()
	{
		final PyramidPlunderMarks marks = new PyramidPlunderMarks();
		marks.objectSpawned(new Object(), ObjectID.NTK_SPEARTRAP_INMOTION);
		marks.clear();
		assertTrue(marks.marks().isEmpty());
	}

	@Test(expected = UnsupportedOperationException.class)
	public void theListHandedOutCannotBeChanged()
	{
		new PyramidPlunderMarks().marks().add(null);
	}
}
