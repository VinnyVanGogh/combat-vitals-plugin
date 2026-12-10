package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BuffTimersTest
{
	@Test
	public void zeroOrNegativeTicksNeverStartsATimer()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 0);
		t.start(BuffTimer.ANTIFIRE, -5);
		assertTrue(t.isEmpty());
	}

	@Test
	public void zeroTicksEndsARunningTimer()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 100);
		t.start(BuffTimer.STAMINA, 0);
		assertFalse(t.isActive(BuffTimer.STAMINA));
	}

	@Test
	public void startingWithNoFixedLengthDoesNothing()
	{
		final BuffTimers t = new BuffTimers();
		assertEquals(0, BuffTimer.STAMINA.fixedTicks());
		t.start(BuffTimer.STAMINA);
		assertTrue(t.isEmpty());
	}

	@Test
	public void fixedLengthTimerRunsDownAndEnds()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.BIND);
		assertEquals(8, t.remaining(BuffTimer.BIND));
		for (int i = 0; i < 7; i++)
		{
			t.tick();
		}
		assertTrue(t.isActive(BuffTimer.BIND));
		assertEquals(1, t.remaining(BuffTimer.BIND));
		t.tick();
		assertFalse(t.isActive(BuffTimer.BIND));
	}

	@Test
	public void restartingTakesTheNewTimeLeft()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.OVERLOAD, 500);
		t.tick();
		t.start(BuffTimer.OVERLOAD, 480);
		assertEquals(480, t.remaining(BuffTimer.OVERLOAD));
	}

	@Test
	public void barDrainsAgainstTheLongestTimeGivenNotTheLatestReport()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 200);
		t.start(BuffTimer.STAMINA, 100);
		assertEquals(0.5, t.active().get(0).fraction(), 1e-9);
	}

	@Test
	public void barRestartsFullAfterTheTimerStopped()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 200);
		t.remove(BuffTimer.STAMINA);
		t.start(BuffTimer.STAMINA, 100);
		assertEquals(1.0, t.active().get(0).fraction(), 1e-9);
	}

	@Test
	public void startingAFreezeReplacesTheOtherFreeze()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.ICE_BARRAGE);
		t.start(BuffTimer.BIND);
		assertFalse(t.isActive(BuffTimer.ICE_BARRAGE));
		assertTrue(t.isActive(BuffTimer.BIND));
	}

	@Test
	public void antipoisonAndAntivenomReplaceEachOther()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.ANTIPOISON, 300);
		t.start(BuffTimer.ANTIVENOM, 300);
		assertFalse(t.isActive(BuffTimer.ANTIPOISON));
		t.start(BuffTimer.ANTIPOISON, 300);
		assertFalse(t.isActive(BuffTimer.ANTIVENOM));
	}

	@Test
	public void unrelatedTimersDoNotReplaceEachOther()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 100);
		t.start(BuffTimer.ANTIFIRE, 100);
		t.start(BuffTimer.SUPER_ANTIFIRE, 100);
		assertEquals(3, t.active().size());
	}

	@Test
	public void cannonAndBrokenCannonReplaceEachOther()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.CANNON);
		t.start(BuffTimer.CANNON_REPAIR);
		assertFalse(t.isActive(BuffTimer.CANNON));
		assertTrue(t.isActive(BuffTimer.CANNON_REPAIR));
	}

	@Test
	public void deathEndsOnlyTheTimersThatEndOnDeath()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 100);
		t.start(BuffTimer.BIND);
		t.start(BuffTimer.PRAYER_ENHANCE);
		t.died();
		assertTrue(t.isActive(BuffTimer.STAMINA));
		assertFalse(t.isActive(BuffTimer.BIND));
		assertFalse(t.isActive(BuffTimer.PRAYER_ENHANCE));
	}

	@Test
	public void activeListsTimersInCatalogueOrderWhateverTheStartOrder()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.CANNON);
		t.start(BuffTimer.STAMINA, 100);
		assertEquals(BuffTimer.STAMINA, t.active().get(0).timer());
		assertEquals(BuffTimer.CANNON, t.active().get(1).timer());
	}

	@Test
	public void clearEndsEverything()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 100);
		t.clear();
		assertTrue(t.isEmpty());
	}

	@Test
	public void ticksBecomeSecondsRoundedUp()
	{
		assertEquals(0, BuffTimers.seconds(0));
		assertEquals(0, BuffTimers.seconds(-3));
		assertEquals(1, BuffTimers.seconds(1));
		assertEquals(3, BuffTimers.seconds(5));
		assertEquals(60, BuffTimers.seconds(100));
		assertEquals(61, BuffTimers.seconds(101));
	}

	@Test
	public void textIsMinutesAndSecondsThenHours()
	{
		assertEquals("0:00", BuffTimers.format(0));
		assertEquals("0:03", BuffTimers.format(5));
		assertEquals("1:00", BuffTimers.format(100));
		assertEquals("25:00", BuffTimers.format(2500));
		assertEquals("1:00:00", BuffTimers.format(6000));
		assertEquals("1:02:03", BuffTimers.format(6205));
	}

	@Test
	public void urgentInTheLastTenSeconds()
	{
		final BuffTimers t = new BuffTimers();
		t.start(BuffTimer.STAMINA, 16);
		assertTrue(t.active().get(0).urgent());
		t.start(BuffTimer.STAMINA, 17);
		assertFalse(t.active().get(0).urgent());
	}

	@Test
	public void everyTimerIsEitherFixedLengthOrDrivenByTheGame()
	{
		for (BuffTimer timer : BuffTimer.values())
		{
			assertTrue(timer.name(), timer.fixedTicks() >= 0);
			assertFalse(timer.name(), timer.label().isEmpty());
		}
	}
}
