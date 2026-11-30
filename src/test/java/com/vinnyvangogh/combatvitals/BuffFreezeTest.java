package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.function.Predicate;
import org.junit.Test;

public class BuffFreezeTest
{
	private final BuffTimers timers = new BuffTimers();
	private final BuffFreeze freeze = new BuffFreeze(timers);
	private Predicate<BuffTimer> shown = t -> true;

	private void frozenAt(int tick)
	{
		freeze.chat("You have been frozen!", tick, shown);
	}

	@Test
	public void graphicIdsMatchTheSpellsDurations()
	{
		assertEquals(181, BuffFreeze.BIND_GRAPHIC);
		assertEquals(180, BuffFreeze.SNARE_GRAPHIC);
		assertEquals(179, BuffFreeze.ENTANGLE_GRAPHIC);
		assertEquals(361, BuffFreeze.ICE_RUSH_GRAPHIC);
		assertEquals(363, BuffFreeze.ICE_BURST_GRAPHIC);
		assertEquals(367, BuffFreeze.ICE_BLITZ_GRAPHIC);
	}

	@Test
	public void nothingStartsWhenSwitchedOff()
	{
		shown = t -> false;
		frozenAt(10);
		freeze.graphic(BuffFreeze.BIND_GRAPHIC, 10, shown);
		freeze.graphic(BuffFreeze.ICE_RUSH_GRAPHIC, 10, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void aSpotAnimationOnALaterTickDoesNotDowngradeTheFreeze()
	{
		frozenAt(10);
		freeze.graphic(BuffFreeze.ICE_RUSH_GRAPHIC, 11, shown);
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
		assertFalse(timers.isActive(BuffTimer.ICE_RUSH));
	}

	@Test
	public void anIceSpotAnimationWithoutAFreezeLineDoesNothing()
	{
		freeze.graphic(BuffFreeze.ICE_BLITZ_GRAPHIC, 10, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void anUnrelatedSpotAnimationDoesNothing()
	{
		frozenAt(10);
		freeze.graphic(1, 10, shown);
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
		assertEquals(1, timers.active().size());
	}

	@Test
	public void aLineThatOnlyContainsTheTextOrIsNullDoesNothing()
	{
		freeze.chat("You have been frozen! Or not.", 10, shown);
		freeze.chat(null, 10, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void theFreezeLineStartsTheLongestFreeze()
	{
		frozenAt(10);
		assertEquals(BuffTimer.ICE_BARRAGE.fixedTicks(), timers.remaining(BuffTimer.ICE_BARRAGE));
	}

	@Test
	public void aSameTickSpotAnimationDowngradesToTheSpellCast()
	{
		frozenAt(10);
		freeze.graphic(BuffFreeze.ICE_BURST_GRAPHIC, 10, shown);
		assertFalse(timers.isActive(BuffTimer.ICE_BARRAGE));
		assertEquals(BuffTimer.ICE_BURST.fixedTicks(), timers.remaining(BuffTimer.ICE_BURST));

		timers.clear();
		frozenAt(20);
		freeze.graphic(BuffFreeze.ICE_RUSH_GRAPHIC, 20, shown);
		assertEquals(BuffTimer.ICE_RUSH.fixedTicks(), timers.remaining(BuffTimer.ICE_RUSH));

		timers.clear();
		frozenAt(30);
		freeze.graphic(BuffFreeze.ICE_BLITZ_GRAPHIC, 30, shown);
		assertEquals(BuffTimer.ICE_BLITZ.fixedTicks(), timers.remaining(BuffTimer.ICE_BLITZ));
	}

	@Test
	public void anIceSpotAnimationBeforeTheLineOnTheSameTickIsNotUsed()
	{
		freeze.graphic(BuffFreeze.ICE_RUSH_GRAPHIC, 10, shown);
		frozenAt(10);
		// Order matters in the stock plugin too: the line is the later event, so it wins.
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
	}

	@Test
	public void bindSnareAndEntangleStartTheirOwnTimersAndReplaceEachOther()
	{
		freeze.graphic(BuffFreeze.BIND_GRAPHIC, 10, shown);
		assertEquals(BuffTimer.BIND.fixedTicks(), timers.remaining(BuffTimer.BIND));
		freeze.graphic(BuffFreeze.SNARE_GRAPHIC, 12, shown);
		assertFalse(timers.isActive(BuffTimer.BIND));
		assertEquals(BuffTimer.SNARE.fixedTicks(), timers.remaining(BuffTimer.SNARE));
		freeze.graphic(BuffFreeze.ENTANGLE_GRAPHIC, 14, shown);
		assertFalse(timers.isActive(BuffTimer.SNARE));
		assertTrue(timers.isActive(BuffTimer.ENTANGLE));
	}

	@Test
	public void movingEndsTheFreezeButNotOnTheTickItBegan()
	{
		freeze.tick(9, "a");
		frozenAt(10);
		freeze.tick(10, "b");
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
		freeze.tick(11, "b");
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
		freeze.tick(12, "c");
		assertFalse(timers.isActive(BuffTimer.ICE_BARRAGE));
	}

	@Test
	public void movingEndsTheDowngradedTimerNotTheBarrage()
	{
		freeze.tick(9, "a");
		frozenAt(10);
		freeze.graphic(BuffFreeze.ICE_RUSH_GRAPHIC, 10, shown);
		freeze.tick(11, "b");
		assertTrue(timers.isEmpty());
	}

	@Test
	public void standingStillKeepsTheFreezeAndAnOtherTimerSurvivesAMove()
	{
		timers.start(BuffTimer.STAMINA, 100);
		freeze.tick(9, "a");
		frozenAt(10);
		freeze.tick(11, "a");
		freeze.tick(12, "a");
		assertTrue(timers.isActive(BuffTimer.ICE_BARRAGE));
		freeze.tick(13, "z");
		assertFalse(timers.isActive(BuffTimer.ICE_BARRAGE));
		assertTrue(timers.isActive(BuffTimer.STAMINA));
	}

	@Test
	public void aFreezeThatRanOutIsForgottenSoALaterMoveDoesNotTouchANewOne()
	{
		freeze.tick(9, "a");
		frozenAt(10);
		for (int i = 0; i < BuffTimer.ICE_BARRAGE.fixedTicks(); i++)
		{
			timers.tick();
		}
		assertFalse(timers.isActive(BuffTimer.ICE_BARRAGE));
		freeze.tick(60, "a");
		// Something else (a potion) started the same family; moving must not end it.
		timers.start(BuffTimer.BIND);
		freeze.tick(61, "b");
		assertTrue(timers.isActive(BuffTimer.BIND));
	}

	@Test
	public void vorkathGoneEndsTheBarrageOnly()
	{
		timers.start(BuffTimer.STAMINA, 100);
		frozenAt(10);
		freeze.vorkathGone();
		assertFalse(timers.isActive(BuffTimer.ICE_BARRAGE));
		assertTrue(timers.isActive(BuffTimer.STAMINA));
		freeze.tick(11, "x");
		freeze.tick(12, "y");
		assertTrue(timers.isActive(BuffTimer.STAMINA));
	}

	@Test
	public void stopEndsEveryFreezeTimerAndForgetsTheTile()
	{
		timers.start(BuffTimer.STAMINA, 100);
		freeze.graphic(BuffFreeze.ENTANGLE_GRAPHIC, 10, shown);
		freeze.stop();
		assertFalse(timers.isActive(BuffTimer.ENTANGLE));
		assertTrue(timers.isActive(BuffTimer.STAMINA));
	}
}
