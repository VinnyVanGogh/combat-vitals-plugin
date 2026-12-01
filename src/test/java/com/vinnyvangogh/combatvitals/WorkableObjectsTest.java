package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;

/** Trees (yews included, redwoods too) and rocks: found by any tile, pointed at the nearest like it. */
public class WorkableObjectsTest
{
	private static final int YEW = 10822;
	private static final int REDWOOD = 29668;
	private static final int ROCK = 11364;
	private static final int STUMP = 9471;
	private static final int BANK = 10355;

	private static final Map<Integer, String> NAMES = new HashMap<>();
	private static final Map<Integer, String[]> ACTIONS = new HashMap<>();

	static
	{
		NAMES.put(YEW, "Yew tree");
		ACTIONS.put(YEW, new String[] {"Chop down", null, null, null, "Examine"});
		NAMES.put(REDWOOD, "Redwood tree");
		ACTIONS.put(REDWOOD, new String[] {"Cut", null, null, null, "Examine"});
		NAMES.put(ROCK, "Iron rocks");
		ACTIONS.put(ROCK, new String[] {"Mine", null, null, null, "Examine"});
		NAMES.put(STUMP, "Tree stump");
		ACTIONS.put(STUMP, new String[] {null, null, null, null, "Examine"});
		NAMES.put(BANK, "Bank booth");
		ACTIONS.put(BANK, new String[] {"Bank", "Collect", null, null, "Examine"});
	}

	private static final WorkableObjects.Definitions DEFINITIONS = new WorkableObjects.Definitions()
	{
		@Override
		public String name(int id)
		{
			return NAMES.get(id);
		}

		@Override
		public String[] actions(int id)
		{
			return ACTIONS.get(id);
		}
	};

	private static WorkableObjects.Kind kind(int id)
	{
		return WorkableObjects.kindOf(id, DEFINITIONS);
	}

	@Test
	public void aYewTreeIsWorkableWoodcutting()
	{
		final WorkableObjects.Kind yew = kind(YEW);
		assertNotNull(yew);
		assertEquals(Skill.WOODCUTTING, yew.skill());
		assertEquals("Yew tree", yew.name());
		assertTrue("its badge offers the entry", WorkableObjects.offersNextSpot(yew.skill()));
	}

	@Test
	public void aRedwoodSaysCutAndIsWorkableToo()
	{
		assertEquals(Skill.WOODCUTTING, kind(REDWOOD).skill());
	}

	@Test
	public void aRockIsMining()
	{
		assertEquals(Skill.MINING, kind(ROCK).skill());
		assertTrue(WorkableObjects.offersNextSpot(Skill.MINING));
	}

	@Test
	public void stumpsAndBoothsAreNot()
	{
		assertNull(kind(STUMP));
		assertNull(kind(BANK));
		assertNull(kind(99999));
	}

	@Test
	public void onlyFishingWoodcuttingAndMiningOfferTheEntry()
	{
		assertTrue(WorkableObjects.offersNextSpot(Skill.FISHING));
		assertTrue(WorkableObjects.offersNextSpot(Skill.WOODCUTTING));
		assertFalse(WorkableObjects.offersNextSpot(Skill.THIEVING));
		assertFalse(WorkableObjects.offersNextSpot(null));
	}

	@Test
	public void anyTileOfATwoByTwoYewFindsTheTree()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		final WorkableObjects.Entry sw = objects.at(3200, 3200, 0);
		assertNotNull(sw);
		assertSame(sw, objects.at(3201, 3201, 0));
		assertSame(sw, objects.at(3200, 3201, 0));
		assertNull(objects.at(3202, 3200, 0));
		assertNull("another plane", objects.at(3200, 3200, 1));
		assertEquals(3200, sw.x());
		assertEquals(3200, sw.y());
	}

	@Test
	public void despawnRemovesEveryTileAndReturnsTheTree()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		final WorkableObjects.Entry entry = objects.at(3201, 3200, 0);

		assertSame(entry, objects.remove(3200, 3200, 3201, 3201, 0));
		assertNull(objects.at(3200, 3200, 0));
		assertNull(objects.at(3201, 3201, 0));
		assertNull("a second despawn is not a tree", objects.remove(3200, 3200, 3201, 3201, 0));
	}

	@Test
	public void aStumpSpawningOnTheTilesDoesNotRemoveTheTreeAnotherOverlaps()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		assertNull(objects.remove(3201, 3201, 3202, 3202, 0));
		assertNotNull(objects.at(3200, 3200, 0));
	}

	@Test
	public void theArrowGoesToTheNearestYewNotTheOneWorked()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		objects.add(kind(YEW), 3210, 3200, 3211, 3201, 0);
		objects.add(kind(YEW), 3205, 3200, 3206, 3201, 0);
		objects.add(kind(ROCK), 3203, 3200, 3203, 3200, 0);
		objects.add(kind(REDWOOD), 3202, 3200, 3203, 3201, 0);
		final WorkableObjects.Entry worked = objects.at(3201, 3201, 0);

		final FakeHintArrow game = new FakeHintArrow();
		final NextSpotArrow arrow = new NextSpotArrow(game, () -> true, () -> 5);

		assertTrue(objects.pointAtNext(worked, 3200, 3200, 0, arrow));
		assertNotNull(game.shown);
		assertEquals(3205, game.shown.x());
		assertEquals(3200, game.shown.y());
		assertNull("a tile, not an NPC", game.shown.npc());
	}

	@Test
	public void noOtherYewLeavesNoArrow()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		objects.add(kind(ROCK), 3203, 3200, 3203, 3200, 0);
		final FakeHintArrow game = new FakeHintArrow();
		final NextSpotArrow arrow = new NextSpotArrow(game, () -> true, () -> 5);

		assertFalse(objects.pointAtNext(objects.at(3200, 3200, 0), 3200, 3200, 0, arrow));
		assertNull(game.shown);
		assertFalse(objects.pointAtNext(null, 3200, 3200, 0, arrow));
	}

	@Test
	public void aQuestArrowIsNeverOverwritten()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		objects.add(kind(YEW), 3210, 3200, 3211, 3201, 0);
		final FakeHintArrow game = new FakeHintArrow();
		game.foreign = true;
		final NextSpotArrow arrow = new NextSpotArrow(game, () -> true, () -> 5);

		assertFalse(objects.pointAtNext(objects.at(3200, 3200, 0), 3200, 3200, 0, arrow));
		assertTrue(game.foreign);
	}

	@Test
	public void theSettingOffSetsNoArrow()
	{
		final WorkableObjects objects = new WorkableObjects();
		objects.add(kind(YEW), 3200, 3200, 3201, 3201, 0);
		objects.add(kind(YEW), 3210, 3200, 3211, 3201, 0);
		final FakeHintArrow game = new FakeHintArrow();
		final NextSpotArrow arrow = new NextSpotArrow(game, () -> false, () -> 5);

		assertFalse(objects.pointAtNext(objects.at(3200, 3200, 0), 3200, 3200, 0, arrow));
		assertNull(game.shown);
	}
}
