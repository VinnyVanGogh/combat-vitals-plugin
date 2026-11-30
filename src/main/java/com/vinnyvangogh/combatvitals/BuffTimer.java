package com.vinnyvangogh.combatvitals;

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
enum BuffTimer
{
	STAMINA("Stamina", Group.POTIONS, 0, false, Family.NONE),
	ANTIFIRE("Antifire", Group.POTIONS, 0, false, Family.NONE),
	SUPER_ANTIFIRE("Super antifire", Group.POTIONS, 0, false, Family.NONE),
	OVERLOAD("Overload", Group.POTIONS, 0, false, Family.NONE),
	ANTIPOISON("Antipoison", Group.POTIONS, 0, false, Family.POISON),
	ANTIVENOM("Anti-venom", Group.POTIONS, 0, false, Family.POISON),
	DIVINE_SUPER_ATTACK("Divine super attack", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_SUPER_STRENGTH("Divine super strength", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_SUPER_DEFENCE("Divine super defence", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_SUPER_COMBAT("Divine super combat", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_RANGING("Divine ranging", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_MAGIC("Divine magic", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_BASTION("Divine bastion", Group.POTIONS, 0, false, Family.NONE),
	DIVINE_BATTLEMAGE("Divine battlemage", Group.POTIONS, 0, false, Family.NONE),
	MOONLIGHT_POTION("Moonlight potion", Group.POTIONS, 0, false, Family.NONE),
	IMBUED_HEART("Imbued heart", Group.POTIONS, 0, false, Family.NONE),
	PRAYER_ENHANCE("Prayer enhance", Group.POTIONS, 290 * 5 / 3, true, Family.NONE),
	LIQUID_ADRENALINE("Liquid adrenaline", Group.POTIONS, 150 * 5 / 3, false, Family.NONE),
	MENAPHITE_REMEDY("Menaphite remedy", Group.POTIONS, 0, false, Family.NONE),
	SMELLING_SALTS("Smelling salts", Group.POTIONS, 0, false, Family.NONE),
	SILK_DRESSING("Silk dressing", Group.POTIONS, 100, true, Family.NONE),
	BLESSED_CRYSTAL_SCARAB("Blessed crystal scarab", Group.POTIONS, 40, true, Family.NONE),
	GOADING("Goading potion", Group.POTIONS, 0, false, Family.NONE),
	PRAYER_REGENERATION("Prayer regeneration", Group.POTIONS, 0, false, Family.NONE),
	SURGE_POTION("Surge potion", Group.POTIONS, 0, false, Family.NONE),
	FARMERS_AFFINITY("Farmer's affinity", Group.MISC, 0, false, Family.NONE),

	MAGIC_IMBUE("Magic imbue", Group.SPELLS, 0, false, Family.NONE),
	CHARGE("Charge", Group.SPELLS, 0, false, Family.NONE),
	VENGEANCE("Vengeance", Group.SPELLS, 30 * 5 / 3, false, Family.NONE),
	HEAL_GROUP("Heal group", Group.SPELLS, 150, false, Family.NONE),
	SPELLBOOK_SWAP("Spellbook reset", Group.SPELLS, 120 * 5 / 3, false, Family.NONE),
	SHADOW_VEIL("Shadow veil", Group.SPELLS, 0, true, Family.NONE),
	RESURRECT_THRALL("Resurrect thrall", Group.SPELLS, 0, false, Family.NONE),
	WARD_OF_ARCEUUS("Ward of Arceuus", Group.SPELLS, 0, true, Family.NONE),
	DEATH_CHARGE("Death charge", Group.SPELLS, 60 * 5 / 3, false, Family.NONE),
	MARK_OF_DARKNESS("Mark of Darkness", Group.SPELLS, 0, true, Family.NONE),

	TELEBLOCK("Teleblock", Group.MISC, 0, false, Family.NONE),
	BIND("Bind", Group.MISC, 8, true, Family.FREEZE),
	SNARE("Snare", Group.MISC, 16, true, Family.FREEZE),
	ENTANGLE("Entangle", Group.MISC, 24, true, Family.FREEZE),
	ICE_RUSH("Ice rush", Group.MISC, 8, true, Family.FREEZE),
	ICE_BURST("Ice burst", Group.MISC, 16, true, Family.FREEZE),
	ICE_BLITZ("Ice blitz", Group.MISC, 24, true, Family.FREEZE),
	ICE_BARRAGE("Ice barrage", Group.MISC, 32, true, Family.FREEZE),
	CANNON("Cannon", Group.MISC, 25 * 100, false, Family.CANNON),
	CANNON_REPAIR("Broken cannon", Group.MISC, 10 * 100, false, Family.CANNON),
	HOME_TELEPORT("Home teleport", Group.MISC, 30 * 100, false, Family.NONE),
	MINIGAME_TELEPORT("Minigame teleport", Group.MISC, 20 * 100, false, Family.NONE),
	DRAGONFIRE_SHIELD("Dragonfire shield special", Group.MISC, 0, false, Family.NONE),
	STAFF_OF_THE_DEAD("Staff of the Dead", Group.MISC, 100, false, Family.NONE),
	PICKPOCKET_STUN("Stunned", Group.MISC, 0, true, Family.NONE),
	GOD_WARS_ALTAR("God wars altar", Group.MISC, 0, false, Family.NONE);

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

	BuffTimer(String label, Group group, int fixedTicks, boolean removedOnDeath, Family family)
	{
		this.label = label;
		this.group = group;
		this.fixedTicks = fixedTicks;
		this.removedOnDeath = removedOnDeath;
		this.family = family;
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
