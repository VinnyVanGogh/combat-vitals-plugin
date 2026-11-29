package com.vinnyvangogh.combatvitals;

import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Turns the game's varbit and varp changes into {@link BuffTimers} starts and
 * stops, for the timers whose time left the game reports.
 *
 * The rules (which variable feeds which timer, how a value becomes game
 * ticks, and which potions hide which) follow the stock RuneLite Timers &amp;
 * Buffs plugin's {@code onVarbitChanged} (BSD-2); this plugin's code is its
 * own. Three of the stock plugin's overload timers (normal, raids, Deadman)
 * share our one {@link BuffTimer#OVERLOAD}.
 *
 * Pure: the plugin passes the changed id and value, the game tick, a lookup
 * for other varbits and which timers are switched on. Client thread only.
 */
final class BuffVarbits
{
	/** Antivenom &lt; -38 &lt;= antipoison &lt; 0, in the poison varp. */
	static final int VENOM_VALUE_CUTOFF = -38;
	static final int POISON_TICK_LENGTH = 30;
	static final int OVERLOAD_TICK_LENGTH = 25;
	static final int ANTIFIRE_TICK_LENGTH = 30;
	static final int SUPER_ANTIFIRE_TICK_LENGTH = 20;

	private final BuffTimers timers;

	private int nextPoisonTick;
	private int nextOverloadTick;
	private int nextAntifireTick;
	private int nextSuperAntifireTick;
	private int lastDeathCharge;

	BuffVarbits(BuffTimers timers)
	{
		this.timers = timers;
	}

	/** Forgets the countdown phases, as on logout or plugin shutdown. */
	void reset()
	{
		nextPoisonTick = 0;
		nextOverloadTick = 0;
		nextAntifireTick = 0;
		nextSuperAntifireTick = 0;
		lastDeathCharge = 0;
	}

	/**
	 * One variable changed.
	 *
	 * @param varbitId the changed varbit, or -1 when a varp changed
	 * @param varpId   the changed varp (the varbit's own varp for a varbit change)
	 * @param value    the new value
	 * @param tick     {@code client.getTickCount()}
	 * @param varbit   reads another varbit's current value
	 * @param shown    whether a timer is switched on in settings
	 */
	void changed(int varbitId, int varpId, int value, int tick, IntUnaryOperator varbit, Predicate<BuffTimer> shown)
	{
		if (varbitId == VarbitID.RAIDS_CLIENT_INDUNGEON)
		{
			timers.remove(BuffTimer.PRAYER_ENHANCE);
		}

		onOff(varbitId, VarbitID.VENGEANCE_TIMELIMIT, value, BuffTimer.VENGEANCE, shown);
		onOff(varbitId, VarbitID.LUNAR_SPELLBOOK_CHANGE, value, BuffTimer.SPELLBOOK_SWAP, shown);
		onOff(varbitId, VarbitID.HEAL_GROUP_TIMELIMIT, value, BuffTimer.HEAL_GROUP, shown);

		if (varbitId == VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE && shown.test(BuffTimer.DEATH_CHARGE))
		{
			if (value == 2 || (value == 1 && lastDeathCharge == 0))
			{
				timers.start(BuffTimer.DEATH_CHARGE);
			}
			else if (value == 0)
			{
				timers.remove(BuffTimer.DEATH_CHARGE);
			}
			lastDeathCharge = value;
		}

		endsAtZero(varbitId, VarbitID.ARCEUUS_RESURRECTION_ACTIVE, value, BuffTimer.RESURRECT_THRALL);
		endsAtZero(varbitId, VarbitID.ARCEUUS_SHADOW_VEIL_ACTIVE, value, BuffTimer.SHADOW_VEIL);
		endsAtZero(varbitId, VarbitID.TOA_MIDRAIDLOOT_ENERGY_ACTIVE, value, BuffTimer.LIQUID_ADRENALINE);

		if (varbitId == -1 && varpId == VarPlayerID.POISON
			&& (shown.test(BuffTimer.ANTIPOISON) || shown.test(BuffTimer.ANTIVENOM)))
		{
			poison(value, tick);
		}

		if ((varbitId == VarbitID.NZONE_OVERLOAD_POTION_EFFECTS
			|| varbitId == VarbitID.RAIDS_OVERLOAD_TIMER
			|| varbitId == VarbitID.DEADMAN_OVERLOAD_POTION_EFFECTS) && shown.test(BuffTimer.OVERLOAD))
		{
			if (value <= 0)
			{
				nextOverloadTick = -1;
			}
			else if (nextOverloadTick - tick <= 0)
			{
				nextOverloadTick = tick + OVERLOAD_TICK_LENGTH;
			}
			set(BuffTimer.OVERLOAD, value, i -> i <= 0, i -> nextOverloadTick - tick + (i - 1) * OVERLOAD_TICK_LENGTH);
		}

		if (varbitId == VarbitID.TELEBLOCK_CYCLES && shown.test(BuffTimer.TELEBLOCK))
		{
			set(BuffTimer.TELEBLOCK, value - 100, i -> i <= 0, i -> i);
		}

		if (varbitId == -1 && varpId == VarPlayerID.MAGEARENA_CHARGE && shown.test(BuffTimer.CHARGE))
		{
			set(BuffTimer.CHARGE, value, i -> i * 2);
		}

		scaled(varbitId, VarbitID.IMBUED_HEART_TIMER, value, BuffTimer.IMBUED_HEART, 10, shown);
		scaled(varbitId, VarbitID.DRAGONFIRE_SHIELD_RECHARGE, value, BuffTimer.DRAGONFIRE_SHIELD, 8, shown);

		if ((varbitId == VarbitID.STAMINA_ACTIVE || varbitId == VarbitID.STAMINA_DURATION)
			&& varbit.applyAsInt(VarbitID.STAMINA_ACTIVE) == 1 && shown.test(BuffTimer.STAMINA))
		{
			set(BuffTimer.STAMINA, varbit.applyAsInt(VarbitID.STAMINA_DURATION), i -> i * 10);
		}

		if (varbitId == VarbitID.ANTIFIRE_POTION && shown.test(BuffTimer.ANTIFIRE))
		{
			nextAntifireTick = value == 0 ? -1 : (nextAntifireTick - tick <= 0 ? tick + ANTIFIRE_TICK_LENGTH : nextAntifireTick);
			set(BuffTimer.ANTIFIRE, value, i -> nextAntifireTick - tick + (i - 1) * ANTIFIRE_TICK_LENGTH);
		}

		if (varbitId == VarbitID.SUPER_ANTIFIRE_POTION && shown.test(BuffTimer.SUPER_ANTIFIRE))
		{
			nextSuperAntifireTick = value == 0 ? -1
				: (nextSuperAntifireTick - tick <= 0 ? tick + SUPER_ANTIFIRE_TICK_LENGTH : nextSuperAntifireTick);
			set(BuffTimer.SUPER_ANTIFIRE, value, i -> nextSuperAntifireTick - tick + (i - 1) * SUPER_ANTIFIRE_TICK_LENGTH);
		}

		scaled(varbitId, VarbitID.MAGIC_IMBUE_ACTIVE, value, BuffTimer.MAGIC_IMBUE, 10, shown);

		divine(varbitId, value, varbit, shown);

		scaled(varbitId, VarbitID.TOA_MIDRAIDLOOT_STATS_TIMER, value, BuffTimer.SMELLING_SALTS, 25, shown);
		scaled(varbitId, VarbitID.STATRENEWAL_POTION_TIMER, value, BuffTimer.MENAPHITE_REMEDY, 25, shown);
		scaled(varbitId, VarbitID.II_AFFINITY_TIME_LEFT, value, BuffTimer.FARMERS_AFFINITY, 20, shown);
		scaled(varbitId, VarbitID.GODWARS_ALTAR_DELAY, value, BuffTimer.GOD_WARS_ALTAR, 100, shown);
		scaled(varbitId, VarbitID.GOADING_POTION_TIMER, value, BuffTimer.GOADING, 6, shown);
		scaled(varbitId, VarbitID.PRAYER_REGENERATION_POTION_TIMER, value, BuffTimer.PRAYER_REGENERATION, 12, shown);
		scaled(varbitId, VarbitID.SURGE_POTION_TIMER, value, BuffTimer.SURGE_POTION, 10, shown);

		if (varbitId == VarbitID.MOONLIGHT_POTION_TIME && shown.test(BuffTimer.MOONLIGHT_POTION))
		{
			// Drinking a dose while already under the effect can leave divine
			// defence one tick ahead; the stock plugin adds the tick back.
			final int moonlight = varbit.applyAsInt(VarbitID.DIVINEDEFENCE_POTION_TIME) == value + 1 ? value + 1 : value;
			set(BuffTimer.MOONLIGHT_POTION, moonlight, i -> i);
		}
	}

	private void poison(int value, int tick)
	{
		if (value == 0)
		{
			nextPoisonTick = -1;
		}
		else if (nextPoisonTick - tick <= 0)
		{
			nextPoisonTick = tick + POISON_TICK_LENGTH;
		}

		set(BuffTimer.ANTIPOISON, value, i -> i >= 0 || i < VENOM_VALUE_CUTOFF,
			i -> nextPoisonTick - tick + Math.abs((i + 1) * POISON_TICK_LENGTH));
		set(BuffTimer.ANTIVENOM, value, i -> i >= VENOM_VALUE_CUTOFF,
			i -> nextPoisonTick - tick + Math.abs((i + 1 - VENOM_VALUE_CUTOFF) * POISON_TICK_LENGTH));
	}

	/**
	 * The divine potions. A combined potion (super combat, bastion, battlemage,
	 * moonlight) hides the single ones it covers while it lasts at least as long.
	 */
	private void divine(int varbitId, int value, IntUnaryOperator varbit, Predicate<BuffTimer> shown)
	{
		final int combat = varbit.applyAsInt(VarbitID.DIVINECOMBAT_POTION_TIME);
		final int bastion = varbit.applyAsInt(VarbitID.DIVINEBASTION_POTION_TIME);
		final int battlemage = varbit.applyAsInt(VarbitID.DIVINEBATTLEMAGE_POTION_TIME);

		if (varbitId == VarbitID.DIVINEATTACK_POTION_TIME && shown.test(BuffTimer.DIVINE_SUPER_ATTACK) && combat <= value)
		{
			set(BuffTimer.DIVINE_SUPER_ATTACK, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINESTRENGTH_POTION_TIME && shown.test(BuffTimer.DIVINE_SUPER_STRENGTH) && combat <= value)
		{
			set(BuffTimer.DIVINE_SUPER_STRENGTH, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINEDEFENCE_POTION_TIME && shown.test(BuffTimer.DIVINE_SUPER_DEFENCE))
		{
			final int moonlight = varbit.applyAsInt(VarbitID.MOONLIGHT_POTION_TIME);
			if (combat <= value && bastion <= value && battlemage <= value && moonlight < value)
			{
				timers.remove(BuffTimer.MOONLIGHT_POTION);
				set(BuffTimer.DIVINE_SUPER_DEFENCE, value, i -> i);
			}
		}

		if (varbitId == VarbitID.DIVINERANGE_POTION_TIME && shown.test(BuffTimer.DIVINE_RANGING) && bastion <= value)
		{
			set(BuffTimer.DIVINE_RANGING, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINEMAGIC_POTION_TIME && shown.test(BuffTimer.DIVINE_MAGIC) && battlemage <= value)
		{
			set(BuffTimer.DIVINE_MAGIC, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINECOMBAT_POTION_TIME && shown.test(BuffTimer.DIVINE_SUPER_COMBAT))
		{
			removeIfSame(VarbitID.DIVINEATTACK_POTION_TIME, value, varbit, BuffTimer.DIVINE_SUPER_ATTACK);
			removeIfSame(VarbitID.DIVINESTRENGTH_POTION_TIME, value, varbit, BuffTimer.DIVINE_SUPER_STRENGTH);
			removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, varbit, BuffTimer.DIVINE_SUPER_DEFENCE);
			set(BuffTimer.DIVINE_SUPER_COMBAT, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINEBASTION_POTION_TIME && shown.test(BuffTimer.DIVINE_BASTION))
		{
			removeIfSame(VarbitID.DIVINERANGE_POTION_TIME, value, varbit, BuffTimer.DIVINE_RANGING);
			removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, varbit, BuffTimer.DIVINE_SUPER_DEFENCE);
			set(BuffTimer.DIVINE_BASTION, value, i -> i);
		}

		if (varbitId == VarbitID.DIVINEBATTLEMAGE_POTION_TIME && shown.test(BuffTimer.DIVINE_BATTLEMAGE))
		{
			removeIfSame(VarbitID.DIVINEMAGIC_POTION_TIME, value, varbit, BuffTimer.DIVINE_MAGIC);
			removeIfSame(VarbitID.DIVINEDEFENCE_POTION_TIME, value, varbit, BuffTimer.DIVINE_SUPER_DEFENCE);
			set(BuffTimer.DIVINE_BATTLEMAGE, value, i -> i);
		}
	}

	private void removeIfSame(int otherVarbit, int value, IntUnaryOperator varbit, BuffTimer timer)
	{
		if (varbit.applyAsInt(otherVarbit) == value)
		{
			timers.remove(timer);
		}
	}

	/** A 1-while-running varbit: 1 starts the fixed-length timer, anything else ends it. */
	private void onOff(int varbitId, int watched, int value, BuffTimer timer, Predicate<BuffTimer> shown)
	{
		if (varbitId != watched || !shown.test(timer))
		{
			return;
		}
		if (value == 1)
		{
			timers.start(timer);
		}
		else
		{
			timers.remove(timer);
		}
	}

	private void endsAtZero(int varbitId, int watched, int value, BuffTimer timer)
	{
		if (varbitId == watched && value == 0)
		{
			timers.remove(timer);
		}
	}

	/** A varbit counting down in steps of {@code ticksPerStep} game ticks. */
	private void scaled(int varbitId, int watched, int value, BuffTimer timer, int ticksPerStep, Predicate<BuffTimer> shown)
	{
		if (varbitId == watched && shown.test(timer))
		{
			set(timer, value, i -> i * ticksPerStep);
		}
	}

	private void set(BuffTimer timer, int value, IntUnaryOperator ticks)
	{
		set(timer, value, i -> i == 0, ticks);
	}

	private void set(BuffTimer timer, int value, IntPredicate ends, IntUnaryOperator ticks)
	{
		if (ends.test(value))
		{
			timers.remove(timer);
		}
		else
		{
			timers.start(timer, ticks.applyAsInt(value));
		}
	}
}
