package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.Test;

public class BuffTeleportsTest
{
	/** Some minute since the epoch; the tests only care about offsets from it. */
	private static final int USED_MINUTE = 29_000_000;
	private static final long USED_SECONDS = USED_MINUTE * 60L;

	private final BuffTimers timers = new BuffTimers();
	private final BuffTeleports teleports = new BuffTeleports(timers);
	private Predicate<BuffTimer> shown = t -> true;

	private void home(int minute, long now)
	{
		teleports.changed(-1, BuffTeleports.HOME_VARP, minute, now, shown);
	}

	private void minigame(int minute, long now)
	{
		teleports.changed(-1, BuffTeleports.MINIGAME_VARP, minute, now, shown);
	}

	@Test
	public void homeTeleportJustUsedHasTheFullThirtyMinutes()
	{
		home(USED_MINUTE, USED_SECONDS);
		assertTrue(timers.isActive(BuffTimer.HOME_TELEPORT));
		assertEquals(3000, timers.remaining(BuffTimer.HOME_TELEPORT));
	}

	@Test
	public void minigameTeleportJustUsedHasTheFullTwentyMinutes()
	{
		minigame(USED_MINUTE, USED_SECONDS);
		assertEquals(2000, timers.remaining(BuffTimer.MINIGAME_TELEPORT));
	}

	@Test
	public void timeAlreadyPassedIsTakenOff()
	{
		// Ten minutes later: 20 minutes of the home cooldown remain.
		home(USED_MINUTE, USED_SECONDS + 600);
		assertEquals(2000, timers.remaining(BuffTimer.HOME_TELEPORT));
	}

	@Test
	public void partSecondsRoundUpToWholeTicks()
	{
		// 1 s left is 1.67 ticks: shown as 2, never ending early.
		home(USED_MINUTE, USED_SECONDS + 1799);
		assertEquals(2, timers.remaining(BuffTimer.HOME_TELEPORT));
	}

	@Test
	public void anExpiredCooldownEndsTheTimer()
	{
		home(USED_MINUTE, USED_SECONDS);
		assertTrue(timers.isActive(BuffTimer.HOME_TELEPORT));

		home(USED_MINUTE, USED_SECONDS + 1800);
		assertFalse(timers.isActive(BuffTimer.HOME_TELEPORT));
	}

	@Test
	public void aTeleportNeverUsedShowsNothing()
	{
		home(0, USED_SECONDS);
		minigame(0, USED_SECONDS);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void aVarbitInsideTheVarpIsIgnored()
	{
		teleports.changed(123, BuffTeleports.HOME_VARP, USED_MINUTE, USED_SECONDS, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void otherVarpsAreIgnored()
	{
		teleports.changed(-1, 999_999, USED_MINUTE, USED_SECONDS, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void theTwoCooldownsAreIndependent()
	{
		home(USED_MINUTE, USED_SECONDS);
		minigame(USED_MINUTE, USED_SECONDS);
		minigame(0, USED_SECONDS);
		assertTrue(timers.isActive(BuffTimer.HOME_TELEPORT));
		assertFalse(timers.isActive(BuffTimer.MINIGAME_TELEPORT));
	}

	@Test
	public void aSwitchedOffTimerIsNotStartedAndIsRemoved()
	{
		home(USED_MINUTE, USED_SECONDS);
		shown = t -> false;
		home(USED_MINUTE, USED_SECONDS);
		assertFalse(timers.isActive(BuffTimer.HOME_TELEPORT));
	}

	@Test
	public void syncReadsBothVarpsAsTheyStand()
	{
		final Map<Integer, Integer> varps = new HashMap<>();
		varps.put(BuffTeleports.HOME_VARP, USED_MINUTE);
		varps.put(BuffTeleports.MINIGAME_VARP, USED_MINUTE);

		teleports.sync(v -> varps.getOrDefault(v, 0), USED_SECONDS + 300, shown);
		assertEquals(2500, timers.remaining(BuffTimer.HOME_TELEPORT));
		assertEquals(1500, timers.remaining(BuffTimer.MINIGAME_TELEPORT));
	}

	@Test
	public void stopEndsBothTimers()
	{
		home(USED_MINUTE, USED_SECONDS);
		minigame(USED_MINUTE, USED_SECONDS);
		teleports.stop();
		assertTrue(timers.isEmpty());
	}

	@Test
	public void deathDoesNotEndATeleportCooldown()
	{
		home(USED_MINUTE, USED_SECONDS);
		timers.died();
		assertTrue(timers.isActive(BuffTimer.HOME_TELEPORT));
	}
}
