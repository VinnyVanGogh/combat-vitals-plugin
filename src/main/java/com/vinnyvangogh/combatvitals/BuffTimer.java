package com.vinnyvangogh.combatvitals;

import static com.vinnyvangogh.combatvitals.BuffTimer.Family.*;
import static com.vinnyvangogh.combatvitals.BuffTimer.Group.*;
import lombok.AllArgsConstructor;

/**
 * The timers the stock RuneLite Timers &amp; Buffs plugin shows for skilling and
 * general play, so this plugin can stand in for it.
 *
 * The catalogue of timers, their lengths and the families that replace one
 * another follows the stock plugin's {@code GameTimer} (BSD-2); this
 * plugin's code is its own. A length of {@code 0} means the game reports the
 * time left (a varbit), so the plugin supplies it; any other length is fixed.
 *
 * Pure: no client.
 */
@AllArgsConstructor
enum BuffTimer
{
	STAMINA("Stamina", POTIONS),
	ANTIFIRE("Antifire", POTIONS),
	SUPER_ANTIFIRE("Super antifire", POTIONS),
	OVERLOAD("Overload", POTIONS),
	ANTIPOISON("Antipoison", POTIONS, 0, false, POISON),
	ANTIVENOM("Anti-venom", POTIONS, 0, false, POISON),
	DIVINE_SUPER_ATTACK("Divine super attack", POTIONS),
	DIVINE_SUPER_STRENGTH("Divine super strength", POTIONS),
	DIVINE_SUPER_DEFENCE("Divine super defence", POTIONS),
	DIVINE_SUPER_COMBAT("Divine super combat", POTIONS),
	DIVINE_RANGING("Divine ranging", POTIONS),
	DIVINE_MAGIC("Divine magic", POTIONS),
	DIVINE_BASTION("Divine bastion", POTIONS),
	DIVINE_BATTLEMAGE("Divine battlemage", POTIONS),
	MOONLIGHT_POTION("Moonlight potion", POTIONS),
	IMBUED_HEART("Imbued heart", POTIONS),
	PRAYER_ENHANCE("Prayer enhance", POTIONS, 290 * 5 / 3, true),
	LIQUID_ADRENALINE("Liquid adrenaline", POTIONS, 150 * 5 / 3, false),
	MENAPHITE_REMEDY("Menaphite remedy", POTIONS),
	SMELLING_SALTS("Smelling salts", POTIONS),
	SILK_DRESSING("Silk dressing", POTIONS, 100, true),
	BLESSED_CRYSTAL_SCARAB("Blessed crystal scarab", POTIONS, 40, true),
	GOADING("Goading potion", POTIONS),
	PRAYER_REGENERATION("Prayer regeneration", POTIONS),
	SURGE_POTION("Surge potion", POTIONS),
	FARMERS_AFFINITY("Farmer's affinity", MISC),

	MAGIC_IMBUE("Magic imbue", SPELLS),
	CHARGE("Charge", SPELLS),
	VENGEANCE("Vengeance", SPELLS, 30 * 5 / 3, false),
	HEAL_GROUP("Heal group", SPELLS, 150, false),
	SPELLBOOK_SWAP("Spellbook reset", SPELLS, 120 * 5 / 3, false),
	SHADOW_VEIL("Shadow veil", SPELLS, 0, true),
	RESURRECT_THRALL("Resurrect thrall", SPELLS),
	WARD_OF_ARCEUUS("Ward of Arceuus", SPELLS, 0, true),
	DEATH_CHARGE("Death charge", SPELLS, 60 * 5 / 3, false),
	MARK_OF_DARKNESS("Mark of Darkness", SPELLS, 0, true),

	TELEBLOCK("Teleblock", MISC),
	BIND("Bind", MISC, 8, true, FREEZE),
	SNARE("Snare", MISC, 16, true, FREEZE),
	ENTANGLE("Entangle", MISC, 24, true, FREEZE),
	ICE_RUSH("Ice rush", MISC, 8, true, FREEZE),
	ICE_BURST("Ice burst", MISC, 16, true, FREEZE),
	ICE_BLITZ("Ice blitz", MISC, 24, true, FREEZE),
	ICE_BARRAGE("Ice barrage", MISC, 32, true, FREEZE),
	CANNON("Cannon", MISC, 2500, false, Family.CANNON),
	CANNON_REPAIR("Broken cannon", MISC, 1000, false, Family.CANNON),
	HOME_TELEPORT("Home teleport", MISC, 3000, false),
	MINIGAME_TELEPORT("Minigame teleport", MISC, 2000, false),
	DRAGONFIRE_SHIELD("Dragonfire shield special", MISC),
	STAFF_OF_THE_DEAD("Staff of the Dead", MISC, 100, false),
	PICKPOCKET_STUN("Stunned", MISC, 0, true),
	GOD_WARS_ALTAR("God wars altar", MISC);

	/** The stock plugin's settings sections. */
	enum Group
	{
		POTIONS, SPELLS, MISC
	}

	/** Timers in one family replace one another: starting one ends the rest. */
	enum Family
	{
		NONE, FREEZE, POISON, CANNON
	}

	private final String label;
	private final Group group;
	private final int fixedTicks;
	private final boolean removedOnDeath;
	private final Family family;

	BuffTimer(String label, Group group)
	{
		this(label, group, 0, false, Family.NONE);
	}

	BuffTimer(String label, Group group, int fixedTicks, boolean removedOnDeath)
	{
		this(label, group, fixedTicks, removedOnDeath, Family.NONE);
	}

	String label()
	{
		return label;
	}

	Group group()
	{
		return group;
	}

	/** Length in game ticks, or 0 when the game reports how long is left. */
	int fixedTicks()
	{
		return fixedTicks;
	}

	boolean removedOnDeath()
	{
		return removedOnDeath;
	}

	Family family()
	{
		return family;
	}
}
