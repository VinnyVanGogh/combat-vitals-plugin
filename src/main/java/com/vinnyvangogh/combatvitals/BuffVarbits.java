package com.vinnyvangogh.combatvitals;

import static com.vinnyvangogh.combatvitals.BuffTimer.*;
import static net.runelite.api.gameval.VarbitID.*;
import java.util.function.*;
import net.runelite.api.gameval.VarPlayerID;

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
		nextPoisonTick = nextOverloadTick = nextAntifireTick = nextSuperAntifireTick = lastDeathCharge = 0;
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
		if (varbitId == -1)
		{
			if (varpId == VarPlayerID.POISON && (shown.test(ANTIPOISON) || shown.test(ANTIVENOM)))
			{
				nextPoisonTick = phase(nextPoisonTick, value == 0, tick, POISON_TICK_LENGTH);
				set(ANTIPOISON, value, i -> i >= 0 || i < VENOM_VALUE_CUTOFF,
					i -> nextPoisonTick - tick + Math.abs((i + 1) * POISON_TICK_LENGTH));
				set(ANTIVENOM, value, i -> i >= VENOM_VALUE_CUTOFF,
					i -> nextPoisonTick - tick + Math.abs((i + 1 - VENOM_VALUE_CUTOFF) * POISON_TICK_LENGTH));
			}
			else if (varpId == VarPlayerID.MAGEARENA_CHARGE && shown.test(CHARGE))
			{
				set(CHARGE, value, i -> i * 2);
			}
			return;
		}
		switch (varbitId)
		{
			case RAIDS_CLIENT_INDUNGEON:
				timers.remove(PRAYER_ENHANCE);
				return;
			case VENGEANCE_TIMELIMIT:
				onOff(value, VENGEANCE, shown);
				return;
			case LUNAR_SPELLBOOK_CHANGE:
				onOff(value, SPELLBOOK_SWAP, shown);
				return;
			case HEAL_GROUP_TIMELIMIT:
				onOff(value, HEAL_GROUP, shown);
				return;
			case ARCEUUS_DEATH_CHARGE_ACTIVE:
				if (shown.test(DEATH_CHARGE))
				{
					if (value == 2 || (value == 1 && lastDeathCharge == 0))
					{
						timers.start(DEATH_CHARGE);
					}
					else if (value == 0)
					{
						timers.remove(DEATH_CHARGE);
					}
					lastDeathCharge = value;
				}
				return;
			case ARCEUUS_RESURRECTION_ACTIVE:
				endsAtZero(value, RESURRECT_THRALL);
				return;
			case ARCEUUS_SHADOW_VEIL_ACTIVE:
				endsAtZero(value, SHADOW_VEIL);
				return;
			case TOA_MIDRAIDLOOT_ENERGY_ACTIVE:
				endsAtZero(value, LIQUID_ADRENALINE);
				return;
			case NZONE_OVERLOAD_POTION_EFFECTS:
			case RAIDS_OVERLOAD_TIMER:
			case DEADMAN_OVERLOAD_POTION_EFFECTS:
				if (shown.test(OVERLOAD))
				{
					nextOverloadTick = phase(nextOverloadTick, value <= 0, tick, OVERLOAD_TICK_LENGTH);
					set(OVERLOAD, value, i -> i <= 0,
						i -> nextOverloadTick - tick + (i - 1) * OVERLOAD_TICK_LENGTH);
				}
				return;
			case TELEBLOCK_CYCLES:
				if (shown.test(TELEBLOCK))
				{
					set(TELEBLOCK, value - 100, i -> i <= 0, i -> i);
				}
				return;
			case IMBUED_HEART_TIMER:
				scaled(value, IMBUED_HEART, 10, shown);
				return;
			case DRAGONFIRE_SHIELD_RECHARGE:
				scaled(value, DRAGONFIRE_SHIELD, 8, shown);
				return;
			case STAMINA_ACTIVE:
			case STAMINA_DURATION:
				if (varbit.applyAsInt(STAMINA_ACTIVE) == 1 && shown.test(STAMINA))
				{
					set(STAMINA, varbit.applyAsInt(STAMINA_DURATION), i -> i * 10);
				}
				return;
			case ANTIFIRE_POTION:
				if (shown.test(ANTIFIRE))
				{
					nextAntifireTick = phase(nextAntifireTick, value == 0, tick, ANTIFIRE_TICK_LENGTH);
					set(ANTIFIRE, value, i -> nextAntifireTick - tick + (i - 1) * ANTIFIRE_TICK_LENGTH);
				}
				return;
			case SUPER_ANTIFIRE_POTION:
				if (shown.test(SUPER_ANTIFIRE))
				{
					nextSuperAntifireTick = phase(nextSuperAntifireTick, value == 0, tick, SUPER_ANTIFIRE_TICK_LENGTH);
					set(SUPER_ANTIFIRE, value,
						i -> nextSuperAntifireTick - tick + (i - 1) * SUPER_ANTIFIRE_TICK_LENGTH);
				}
				return;
			case MAGIC_IMBUE_ACTIVE:
				scaled(value, MAGIC_IMBUE, 10, shown);
				return;
			case TOA_MIDRAIDLOOT_STATS_TIMER:
				scaled(value, SMELLING_SALTS, 25, shown);
				return;
			case STATRENEWAL_POTION_TIMER:
				scaled(value, MENAPHITE_REMEDY, 25, shown);
				return;
			case II_AFFINITY_TIME_LEFT:
				scaled(value, FARMERS_AFFINITY, 20, shown);
				return;
			case GODWARS_ALTAR_DELAY:
				scaled(value, GOD_WARS_ALTAR, 100, shown);
				return;
			case GOADING_POTION_TIMER:
				scaled(value, GOADING, 6, shown);
				return;
			case PRAYER_REGENERATION_POTION_TIMER:
				scaled(value, PRAYER_REGENERATION, 12, shown);
				return;
			case SURGE_POTION_TIMER:
				scaled(value, SURGE_POTION, 10, shown);
				return;
			case MOONLIGHT_POTION_TIME:
				if (shown.test(MOONLIGHT_POTION))
				{
					// Drinking a dose while already under the effect can leave divine
					// defence one tick ahead; the stock plugin adds the tick back.
					int m = varbit.applyAsInt(DIVINEDEFENCE_POTION_TIME) == value + 1 ? value + 1 : value;
					set(MOONLIGHT_POTION, m, i -> i);
				}
				return;
			default:
				divine(varbitId, value, varbit, shown);
		}
	}

	private static int phase(int next, boolean ended, int tick, int length)
	{
		return ended ? -1 : (next - tick <= 0 ? tick + length : next);
	}

	/**
	 * The divine potions. A combined potion (super combat, bastion, battlemage,
	 * moonlight) hides the single ones it covers while it lasts at least as long.
	 */
	private void divine(int varbitId, int value, IntUnaryOperator varbit, Predicate<BuffTimer> shown)
	{
		switch (varbitId)
		{
			case DIVINEATTACK_POTION_TIME:
				divineSingle(DIVINE_SUPER_ATTACK, value, varbit.applyAsInt(DIVINECOMBAT_POTION_TIME) <= value, shown);
				return;
			case DIVINESTRENGTH_POTION_TIME:
				divineSingle(DIVINE_SUPER_STRENGTH, value, varbit.applyAsInt(DIVINECOMBAT_POTION_TIME) <= value, shown);
				return;
			case DIVINEDEFENCE_POTION_TIME:
				if (shown.test(DIVINE_SUPER_DEFENCE)
					&& varbit.applyAsInt(DIVINECOMBAT_POTION_TIME) <= value
					&& varbit.applyAsInt(DIVINEBASTION_POTION_TIME) <= value
					&& varbit.applyAsInt(DIVINEBATTLEMAGE_POTION_TIME) <= value
					&& varbit.applyAsInt(MOONLIGHT_POTION_TIME) < value)
				{
					timers.remove(MOONLIGHT_POTION);
					set(DIVINE_SUPER_DEFENCE, value, i -> i);
				}
				return;
			case DIVINERANGE_POTION_TIME:
				divineSingle(DIVINE_RANGING, value, varbit.applyAsInt(DIVINEBASTION_POTION_TIME) <= value, shown);
				return;
			case DIVINEMAGIC_POTION_TIME:
				divineSingle(DIVINE_MAGIC, value, varbit.applyAsInt(DIVINEBATTLEMAGE_POTION_TIME) <= value, shown);
				return;
			case DIVINECOMBAT_POTION_TIME:
				divineCombo(DIVINE_SUPER_COMBAT, value, varbit, shown,
					new int[]{DIVINEATTACK_POTION_TIME, DIVINESTRENGTH_POTION_TIME, DIVINEDEFENCE_POTION_TIME},
					DIVINE_SUPER_ATTACK, DIVINE_SUPER_STRENGTH, DIVINE_SUPER_DEFENCE);
				return;
			case DIVINEBASTION_POTION_TIME:
				divineCombo(DIVINE_BASTION, value, varbit, shown,
					new int[]{DIVINERANGE_POTION_TIME, DIVINEDEFENCE_POTION_TIME},
					DIVINE_RANGING, DIVINE_SUPER_DEFENCE);
				return;
			case DIVINEBATTLEMAGE_POTION_TIME:
				divineCombo(DIVINE_BATTLEMAGE, value, varbit, shown,
					new int[]{DIVINEMAGIC_POTION_TIME, DIVINEDEFENCE_POTION_TIME},
					DIVINE_MAGIC, DIVINE_SUPER_DEFENCE);
				return;
			default:
		}
	}

	private void divineSingle(BuffTimer timer, int value, boolean show, Predicate<BuffTimer> shown)
	{
		if (show && shown.test(timer))
		{
			set(timer, value, i -> i);
		}
	}

	private void divineCombo(BuffTimer combo, int value, IntUnaryOperator varbit, Predicate<BuffTimer> shown,
		int[] others, BuffTimer... covered)
	{
		if (!shown.test(combo))
		{
			return;
		}
		for (int i = 0; i < others.length; i++)
		{
			if (varbit.applyAsInt(others[i]) == value)
			{
				timers.remove(covered[i]);
			}
		}
		set(combo, value, i -> i);
	}

	/** A 1-while-running varbit: 1 starts the fixed-length timer, anything else ends it. */
	private void onOff(int value, BuffTimer timer, Predicate<BuffTimer> shown)
	{
		if (!shown.test(timer))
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

	private void endsAtZero(int value, BuffTimer timer)
	{
		if (value == 0)
		{
			timers.remove(timer);
		}
	}

	/** A varbit counting down in steps of {@code ticksPerStep} game ticks. */
	private void scaled(int value, BuffTimer timer, int ticksPerStep, Predicate<BuffTimer> shown)
	{
		if (shown.test(timer))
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
