package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

public class BuffVarbitsTest
{
	/** A varbit id no rule watches. */
	private static final int UNWATCHED_VARBIT = 999_999;

	private final BuffTimers timers = new BuffTimers();
	private final BuffVarbits varbits = new BuffVarbits(timers);
	private final Map<Integer, Integer> values = new HashMap<>();
	private Predicate<BuffTimer> shown = t -> true;

	private void varbit(int id, int value, int tick)
	{
		values.put(id, value);
		varbits.changed(id, 0, value, tick, v -> values.getOrDefault(v, 0), shown);
	}

	private void varp(int id, int value, int tick)
	{
		varbits.changed(-1, id, value, tick, v -> values.getOrDefault(v, 0), shown);
	}

	@Test
	public void staminaStartsFromTheDurationOnlyWhileTheActiveFlagIsOn()
	{
		varbit(VarbitID.STAMINA_DURATION, 6, 0);
		assertFalse(timers.isActive(BuffTimer.STAMINA));

		varbit(VarbitID.STAMINA_ACTIVE, 1, 0);
		assertEquals(60, timers.remaining(BuffTimer.STAMINA));
	}

	@Test
	public void staminaEndsWhenTheDurationReachesZero()
	{
		varbit(VarbitID.STAMINA_ACTIVE, 1, 0);
		varbit(VarbitID.STAMINA_DURATION, 6, 0);
		varbit(VarbitID.STAMINA_DURATION, 0, 0);
		assertFalse(timers.isActive(BuffTimer.STAMINA));
	}

	@Test
	public void teleblockTakesOffTheHundredOffset()
	{
		varbit(VarbitID.TELEBLOCK_CYCLES, 150, 0);
		assertEquals(50, timers.remaining(BuffTimer.TELEBLOCK));

		varbit(VarbitID.TELEBLOCK_CYCLES, 100, 0);
		assertFalse(timers.isActive(BuffTimer.TELEBLOCK));
	}

	@Test
	public void antifireCountsFromItsOwnThirtyTickPhase()
	{
		varbit(VarbitID.ANTIFIRE_POTION, 3, 1000);
		assertEquals(30 + 2 * 30, timers.remaining(BuffTimer.ANTIFIRE));

		// Same phase ten ticks later: the next step is now 20 ticks away.
		varbit(VarbitID.ANTIFIRE_POTION, 3, 1010);
		assertEquals(20 + 2 * 30, timers.remaining(BuffTimer.ANTIFIRE));

		varbit(VarbitID.ANTIFIRE_POTION, 0, 1020);
		assertFalse(timers.isActive(BuffTimer.ANTIFIRE));
	}

	@Test
	public void resetForgetsTheCountdownPhase()
	{
		varbit(VarbitID.ANTIFIRE_POTION, 3, 1000);
		varbits.reset();
		varbit(VarbitID.ANTIFIRE_POTION, 3, 1010);
		assertEquals(30 + 2 * 30, timers.remaining(BuffTimer.ANTIFIRE));
	}

	@Test
	public void negativePoisonAboveTheCutoffIsAntipoison()
	{
		varp(VarPlayerID.POISON, -5, 0);
		assertEquals(30 + 4 * 30, timers.remaining(BuffTimer.ANTIPOISON));
		assertFalse(timers.isActive(BuffTimer.ANTIVENOM));
	}

	@Test
	public void poisonBelowTheCutoffIsAntivenom()
	{
		varp(VarPlayerID.POISON, -40, 0);
		assertEquals(30 + 30, timers.remaining(BuffTimer.ANTIVENOM));
		assertFalse(timers.isActive(BuffTimer.ANTIPOISON));
	}

	@Test
	public void beingPoisonedEndsBothProtectionTimers()
	{
		varp(VarPlayerID.POISON, -5, 0);
		varp(VarPlayerID.POISON, 6, 1);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void aVarbitChangeOnThePoisonVarpIsNotAPoisonChange()
	{
		varbits.changed(UNWATCHED_VARBIT, VarPlayerID.POISON, -5, 0, v -> 0, shown);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void chargeReadsTheVarpInDoubleTicks()
	{
		varp(VarPlayerID.MAGEARENA_CHARGE, 30, 0);
		assertEquals(60, timers.remaining(BuffTimer.CHARGE));
	}

	@Test
	public void scaledTimersMultiplyByTheirStep()
	{
		varbit(VarbitID.IMBUED_HEART_TIMER, 5, 0);
		varbit(VarbitID.GODWARS_ALTAR_DELAY, 2, 0);
		assertEquals(50, timers.remaining(BuffTimer.IMBUED_HEART));
		assertEquals(200, timers.remaining(BuffTimer.GOD_WARS_ALTAR));
	}

	@Test
	public void overloadEndsAtZero()
	{
		varbit(VarbitID.NZONE_OVERLOAD_POTION_EFFECTS, 20, 0);
		assertEquals(25 + 19 * 25, timers.remaining(BuffTimer.OVERLOAD));

		varbit(VarbitID.NZONE_OVERLOAD_POTION_EFFECTS, 0, 1);
		assertFalse(timers.isActive(BuffTimer.OVERLOAD));
	}

	@Test
	public void raidsAndDeadmanOverloadsFeedTheSameTimer()
	{
		varbit(VarbitID.RAIDS_OVERLOAD_TIMER, 2, 0);
		assertTrue(timers.isActive(BuffTimer.OVERLOAD));
		varbit(VarbitID.DEADMAN_OVERLOAD_POTION_EFFECTS, 0, 1);
		assertFalse(timers.isActive(BuffTimer.OVERLOAD));
	}

	@Test
	public void vengeanceIsOnWhileTheVarbitIsOne()
	{
		varbit(VarbitID.VENGEANCE_TIMELIMIT, 1, 0);
		assertEquals(BuffTimer.VENGEANCE.fixedTicks(), timers.remaining(BuffTimer.VENGEANCE));

		varbit(VarbitID.VENGEANCE_TIMELIMIT, 0, 1);
		assertFalse(timers.isActive(BuffTimer.VENGEANCE));
	}

	@Test
	public void deathChargeDoesNotRestartWhileStillOne()
	{
		varbit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 1, 0);
		timers.tick();
		varbit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 1, 1);
		assertEquals(BuffTimer.DEATH_CHARGE.fixedTicks() - 1, timers.remaining(BuffTimer.DEATH_CHARGE));

		varbit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 0, 2);
		assertFalse(timers.isActive(BuffTimer.DEATH_CHARGE));
	}

	@Test
	public void superCombatHidesTheSingleDivinePotionsItCovers()
	{
		varbit(VarbitID.DIVINEATTACK_POTION_TIME, 500, 0);
		assertTrue(timers.isActive(BuffTimer.DIVINE_SUPER_ATTACK));

		varbit(VarbitID.DIVINECOMBAT_POTION_TIME, 500, 0);
		assertFalse(timers.isActive(BuffTimer.DIVINE_SUPER_ATTACK));
		assertEquals(500, timers.remaining(BuffTimer.DIVINE_SUPER_COMBAT));
	}

	@Test
	public void singleDivinePotionStaysHiddenWhileTheCombinedOneLastsLonger()
	{
		values.put(VarbitID.DIVINECOMBAT_POTION_TIME, 600);
		varbit(VarbitID.DIVINEATTACK_POTION_TIME, 500, 0);
		assertFalse(timers.isActive(BuffTimer.DIVINE_SUPER_ATTACK));
	}

	@Test
	public void moonlightTakesBackTheTickDivineDefenceIsAhead()
	{
		values.put(VarbitID.DIVINEDEFENCE_POTION_TIME, 101);
		varbit(VarbitID.MOONLIGHT_POTION_TIME, 100, 0);
		assertEquals(101, timers.remaining(BuffTimer.MOONLIGHT_POTION));
	}

	@Test
	public void timersSwitchedOffInSettingsNeverStart()
	{
		shown = t -> false;
		varbit(VarbitID.STAMINA_ACTIVE, 1, 0);
		varbit(VarbitID.STAMINA_DURATION, 6, 0);
		varbit(VarbitID.TELEBLOCK_CYCLES, 150, 0);
		varbit(VarbitID.VENGEANCE_TIMELIMIT, 1, 0);
		varp(VarPlayerID.POISON, -5, 0);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void enteringOrLeavingRaidsEndsPrayerEnhance()
	{
		timers.start(BuffTimer.PRAYER_ENHANCE);
		varbit(VarbitID.RAIDS_CLIENT_INDUNGEON, 1, 0);
		assertFalse(timers.isActive(BuffTimer.PRAYER_ENHANCE));
	}
}
