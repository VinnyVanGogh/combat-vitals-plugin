package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/** The tolerance timer and its two remembered areas, the base NPC Aggression Timer plugin's rule. */
public class AggressionTimerTest
{
	private static final int END = AggressionTimer.TIMER_TICKS;
	private AggressionTimer timer;

	@Before
	public void setUp()
	{
		timer = new AggressionTimer();
	}

	@Test
	public void idleUntilAnNpcAttacksYou()
	{
		timer.tick(3000, 3000, 0, 301, 0);
		assertEquals(AggressionTimer.State.IDLE, timer.state(5));
		assertNull(timer.text(5));
		assertTrue(timer.edges().isEmpty());
		assertEquals(0, timer.tilesToLine());
	}

	@Test
	public void attackStartsTenMinuteCountdown()
	{
		timer.aggressed(3000, 3000, 0, 301, 100);
		assertEquals(AggressionTimer.State.RUNNING, timer.state(100));
		assertEquals(END, timer.remainingTicks(100));
		assertEquals("Aggressive for 10:00", timer.text(100));
		assertEquals("Aggressive for 9:54", timer.text(110));
	}

	@Test
	public void aSecondAttackDoesNotRestartTheTimer()
	{
		timer.aggressed(3000, 3000, 0, 301, 100);
		timer.aggressed(3002, 3000, 0, 301, 400);
		assertEquals(END - 300, timer.remainingTicks(400));
	}

	@Test
	public void afterExpiryTheLinesStayAndTheCardSaysHowToReset()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3000, 3000, 0, 301, END);
		assertEquals(AggressionTimer.State.CALM, timer.state(END));
		assertEquals("Not aggressive - cross the line to reset", timer.text(END));
		assertEquals("21x21 outline, 21 segments a side", 84, timer.edges().size());
		assertEquals(11, timer.tilesToLine());
	}

	@Test
	public void tilesToLineFromNearTheEdge()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3008, 3000, 0, 301, 1);
		assertEquals(3, timer.tilesToLine());
	}

	@Test
	public void leavingBothAreasStartsANewOneAndKeepsTheOldAsSecond()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3011, 3000, 0, 301, END);
		assertEquals("left: a new area and a fresh timer", AggressionTimer.State.RUNNING, timer.state(END));
		assertEquals(END, timer.remainingTicks(END));
		assertTrue("the first area is still remembered", timer.inArea(2990, 3000));
		assertTrue(timer.inArea(3021, 3000));
		// Walking back into the first area is inside one of the two: no new reset.
		timer.tick(2995, 3000, 0, 301, END + 10);
		assertEquals(END - 10, timer.remainingTicks(END + 10));
	}

	@Test
	public void aThirdAreaDropsTheOldest()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3011, 3000, 0, 301, 1);
		timer.tick(3022, 3000, 0, 301, 2);
		assertFalse("oldest dropped", timer.inArea(2990, 3000));
		assertTrue(timer.inArea(3001, 3000));
		assertTrue(timer.inArea(3032, 3000));
	}

	@Test
	public void twoAreasDrawOneOutlineAroundBoth()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3011, 3000, 0, 301, 1);
		final List<int[]> edges = timer.edges();
		// Union of 2990..3010 and 3001..3021 on x, 2990..3010 on y: a 32x21 box.
		assertEquals(2 * 32 + 2 * 21, edges.size());
		for (int[] e : edges)
		{
			assertFalse("no line through the overlap", e[0] == 3001 && e[2] == 3001 && e[1] >= 2990);
		}
	}

	@Test
	public void worldHopOrTeleportForgetsIt()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3000, 3000, 0, 302, 1);
		assertEquals(AggressionTimer.State.IDLE, timer.state(1));
		timer.aggressed(3000, 3000, 0, 302, 2);
		timer.tick(3000, 3000 + AggressionTimer.JUMP + 1, 0, 302, 3);
		assertEquals(AggressionTimer.State.IDLE, timer.state(3));
	}

	@Test
	public void planeChangeKeepsItLikeTheBasePlugin()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.tick(3000, 3000, 1, 301, 1);
		assertEquals(AggressionTimer.State.RUNNING, timer.state(1));
		assertEquals(1, timer.plane());
	}

	@Test
	public void areaIs21By21AroundTheStart()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		assertTrue(timer.inArea(2990, 3010));
		assertFalse(timer.inArea(2989, 3000));
		assertFalse(timer.inArea(3000, 3011));
	}

	@Test
	public void clearGoesIdle()
	{
		timer.aggressed(3000, 3000, 0, 301, 0);
		timer.clear();
		assertEquals(AggressionTimer.State.IDLE, timer.state(1));
		assertTrue(timer.edges().isEmpty());
	}
}
