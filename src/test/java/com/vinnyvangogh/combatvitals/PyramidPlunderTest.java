package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Map;
import org.junit.Test;

public class PyramidPlunderTest
{
	@Test
	public void outOfRangeRoomHasNoLevel()
	{
		assertEquals(-1, PyramidPlunder.levelForRoom(0));
		assertEquals(-1, PyramidPlunder.levelForRoom(9));
		assertEquals(21, PyramidPlunder.levelForRoom(1));
		assertEquals(91, PyramidPlunder.levelForRoom(8));
	}

	@Test
	public void inactiveShowsNothingAndIgnoresGains()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.addXp(100);
		p.addLoot(500, 1);
		p.setSecondsLeft(10);
		assertFalse(p.active());
		assertEquals(0, p.roomXp());
		assertEquals(0L, p.roomLoot());
		assertEquals("", p.timerText());
		assertEquals("", p.roomText());
		assertFalse(p.urgent());
	}

	@Test
	public void newRoomResetsTheTallySameRoomKeepsIt()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(2);
		p.addXp(50);
		p.addLoot(300, 2);
		p.setRoom(2);
		assertEquals(50, p.roomXp());
		assertEquals(300L, p.roomLoot());
		assertEquals(2, p.roomItems());
		p.setRoom(3);
		assertEquals(0, p.roomXp());
		assertEquals(0L, p.roomLoot());
		assertEquals(0, p.roomItems());
		assertEquals("Room 3/8", p.roomText());
	}

	@Test
	public void rejectsNegativeGains()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.addXp(-5);
		p.addLoot(-10, 1);
		p.addLoot(10, 0);
		assertEquals(0, p.roomXp());
		assertEquals(0L, p.roomLoot());
		// A negative-value item still counts as one item taken; its value clamps to 0.
		assertEquals(1, p.roomItems());
	}

	@Test
	public void inventoryRisesOutsideARunAreNotLoot()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.inventory(Map.of(1, 1), id -> 100);
		p.inventory(Map.of(1, 1, 2, 3), id -> 100);
		assertEquals(0L, p.roomLoot());
		assertEquals(0, p.roomItems());
	}

	@Test
	public void firstInventoryReportInARunIsABaselineNotLoot()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.inventory(Map.of(1, 5, 2, 9), id -> 100);
		assertEquals(0L, p.roomLoot());
		assertEquals(0, p.roomItems());
	}

	@Test
	public void inventoryFallsAndSteadyCountsAreNotLoot()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.inventory(Map.of(1, 5, 2, 9), id -> 100);
		p.inventory(Map.of(1, 4, 2, 9), id -> 100);
		assertEquals(0L, p.roomLoot());
		assertEquals(0, p.roomItems());
	}

	@Test
	public void inventoryRisesInARoomAreValuedAndCounted()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.inventory(Map.of(1, 1), id -> id == 7 ? 1_000 : 5);
		p.setRoom(3);
		p.inventory(Map.of(1, 1, 7, 2), id -> id == 7 ? 1_000 : 5);
		assertEquals(2_000L, p.roomLoot());
		assertEquals(2, p.roomItems());
		p.inventory(Map.of(1, 3, 7, 2), id -> id == 7 ? 1_000 : 5);
		assertEquals(2_010L, p.roomLoot());
		assertEquals(4, p.roomItems());
		assertEquals("Room 3/8 · " + PillarText.compact(2_010L) + " gp", p.label());
	}

	@Test
	public void unpricedLootShowsAsAnItemCountAndNewRoomResetsIt()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.inventory(Map.of(), id -> 0);
		p.setRoom(1);
		p.inventory(Map.of(9, 1), id -> -1);
		assertEquals(0L, p.roomLoot());
		assertEquals("Room 1/8 · 1 item", p.label());
		p.inventory(Map.of(9, 3), id -> -1);
		assertEquals("Room 1/8 · 3 items", p.label());
		p.setRoom(2);
		assertEquals("Room 2/8", p.label());
	}

	@Test
	public void baselineSurvivesLeavingSoFirstLootOfNextRunCounts()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.inventory(Map.of(), id -> 10);
		p.clear();
		p.setRoom(1);
		p.inventory(Map.of(4, 1), id -> 10);
		assertEquals(10L, p.roomLoot());
	}

	@Test
	public void timerFormatsAndGoesUrgent()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.setSecondsLeft(272);
		assertEquals("4:32", p.timerText());
		assertFalse(p.urgent());
		p.setSecondsLeft(65);
		assertEquals("1:05", p.timerText());
		p.setSecondsLeft(30);
		assertTrue(p.urgent());
		p.setSecondsLeft(-1);
		assertEquals("", p.timerText());
		assertFalse(p.urgent());
	}

	@Test
	public void nextRoomNeedsTheLevelAndStopsAtEight()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		assertFalse(p.nextRoomOpen(30));
		assertTrue(p.nextRoomOpen(31));
		p.setRoom(8);
		assertFalse(p.nextRoomOpen(99));
	}

	@Test
	public void thievingXpCountsRisesAfterTheBaselineIntoTheRoom()
	{
		final PyramidPlunder p = new PyramidPlunder();
		// Baseline outside the pyramid: nothing counted, and gains outside a run are ignored.
		p.thievingXp(1000);
		p.thievingXp(1100);
		assertEquals(0, p.roomXp());
		p.setRoom(1);
		p.thievingXp(1160);
		p.thievingXp(1160);
		assertEquals(60, p.roomXp());
		// A lower total (another account, a bad read) re-baselines instead of counting.
		p.thievingXp(500);
		p.thievingXp(520);
		assertEquals(80, p.roomXp());
	}

	@Test
	public void clearDropsTheXpBaseline()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.thievingXp(1000);
		p.clear();
		p.setRoom(1);
		// First report after clear is a new baseline, not a 5000 xp gain.
		p.thievingXp(6000);
		assertEquals(0, p.roomXp());
	}

	@Test
	public void labelAddsRoomXpOnceThereIsSome()
	{
		final PyramidPlunder p = new PyramidPlunder();
		assertEquals("", p.label());
		p.setRoom(2);
		assertEquals("Room 2/8", p.label());
		p.addXp(240);
		assertEquals("Room 2/8 · 240 xp", p.label());
		p.setRoom(3);
		assertEquals("Room 3/8", p.label());
	}

	@Test
	public void elapsedTicksCountDownFromFiveMinutes()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(1);
		p.setElapsedTicks(0);
		assertEquals("", p.timerText());
		p.setElapsedTicks(1);
		assertEquals("4:59", p.timerText());
		p.setElapsedTicks(100);
		assertEquals("4:00", p.timerText());
		assertFalse(p.urgent());
		p.setElapsedTicks(450);
		assertEquals("0:30", p.timerText());
		assertTrue(p.urgent());
		p.setElapsedTicks(600);
		assertEquals("0:00", p.timerText());
	}

	@Test
	public void timerFillRisesAndGoesFullWhenUrgent()
	{
		final PyramidPlunder p = new PyramidPlunder();
		assertEquals(-1, p.timerFill(), 0.0);
		p.setRoom(2);
		assertEquals(-1, p.timerFill(), 0.0);
		p.setElapsedTicks(1);
		assertEquals(0.0033, p.timerFill(), 0.001);
		p.setElapsedTicks(250);
		assertEquals(0.5, p.timerFill(), 0.001);
		p.setElapsedTicks(440);
		assertFalse(p.urgent());
		assertTrue(p.timerFill() < 1.0);
		p.setElapsedTicks(450);
		assertEquals(1.0, p.timerFill(), 0.0);
		p.setElapsedTicks(0);
		assertEquals(-1, p.timerFill(), 0.0);
	}

	@Test
	public void labelShowsTimerBetweenRoomAndXp()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(3);
		p.setElapsedTicks(100);
		assertEquals("Room 3/8 · 4:00", p.label());
		p.addXp(1240);
		assertEquals("Room 3/8 · 4:00 · 1,240 xp", p.label());
		p.setElapsedTicks(0);
		assertEquals("Room 3/8 · 1,240 xp", p.label());
	}

	@Test
	public void gamevalVarbitsAreTheOnesTheStockPluginReads()
	{
		assertEquals(net.runelite.api.Varbits.PYRAMID_PLUNDER_ROOM, net.runelite.api.gameval.VarbitID.NTK_ROOM_NUMBER);
		assertEquals(net.runelite.api.Varbits.PYRAMID_PLUNDER_TIMER, net.runelite.api.gameval.VarbitID.NTK_PLAYER_TIMER_COUNT);
	}

	@Test
	public void clearEndsTheRun()
	{
		final PyramidPlunder p = new PyramidPlunder();
		p.setRoom(4);
		p.addXp(10);
		p.clear();
		assertFalse(p.active());
		assertEquals(0, p.roomXp());
	}
}
