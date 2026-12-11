package com.vinnyvangogh.combatvitals;

import static com.vinnyvangogh.combatvitals.BuffTimer.*;
import java.util.*;
import java.util.function.Predicate;

/**
 * The per-timer switches of the buff timers panel, one for each of the stock
 * RuneLite Timers &amp; Buffs plugin's {@code show...} settings that covers a
 * timer this plugin has (the stock keys and defaults were read from its
 * config, BSD-2; the key names here are this plugin's own).
 *
 * A timer with no switch (smelling salts) is always shown while
 * {@code buffTimers} is on. Pure: no client.
 */
enum BuffToggle
{
	TELEPORTS("buffShowTeleports", CombatVitalsConfig::buffShowTeleports, HOME_TELEPORT, MINIGAME_TELEPORT),
	ANTIPOISON("buffShowAntipoison", CombatVitalsConfig::buffShowAntipoison, BuffTimer.ANTIPOISON, ANTIVENOM),
	ANTIFIRE("buffShowAntifire", CombatVitalsConfig::buffShowAntifire, BuffTimer.ANTIFIRE, SUPER_ANTIFIRE),
	STAMINA("buffShowStamina", CombatVitalsConfig::buffShowStamina, BuffTimer.STAMINA),
	OVERLOAD("buffShowOverload", CombatVitalsConfig::buffShowOverload, BuffTimer.OVERLOAD),
	LIQUID_ADRENALINE("buffShowLiquidAdrenaline", CombatVitalsConfig::buffShowLiquidAdrenaline, BuffTimer.LIQUID_ADRENALINE),
	MENAPHITE_REMEDY("buffShowMenaphiteRemedy", CombatVitalsConfig::buffShowMenaphiteRemedy, BuffTimer.MENAPHITE_REMEDY),
	SILK_DRESSING("buffShowSilkDressing", CombatVitalsConfig::buffShowSilkDressing, BuffTimer.SILK_DRESSING),
	BLESSED_CRYSTAL_SCARAB("buffShowBlessedCrystalScarab", CombatVitalsConfig::buffShowBlessedCrystalScarab, BuffTimer.BLESSED_CRYSTAL_SCARAB),
	PRAYER_ENHANCE("buffShowPrayerEnhance", CombatVitalsConfig::buffShowPrayerEnhance, BuffTimer.PRAYER_ENHANCE),
	GOADING("buffShowGoading", CombatVitalsConfig::buffShowGoading, BuffTimer.GOADING),
	PRAYER_REGENERATION("buffShowPrayerRegeneration", CombatVitalsConfig::buffShowPrayerRegeneration, BuffTimer.PRAYER_REGENERATION),
	DIVINE("buffShowDivine", CombatVitalsConfig::buffShowDivine, DIVINE_SUPER_ATTACK, DIVINE_SUPER_STRENGTH,
		DIVINE_SUPER_DEFENCE, DIVINE_SUPER_COMBAT, DIVINE_RANGING,
		DIVINE_MAGIC, DIVINE_BASTION, DIVINE_BATTLEMAGE),
	CANNON("buffShowCannon", CombatVitalsConfig::buffShowCannon, BuffTimer.CANNON, CANNON_REPAIR),
	MAGIC_IMBUE("buffShowMagicImbue", CombatVitalsConfig::buffShowMagicImbue, BuffTimer.MAGIC_IMBUE),
	CHARGE("buffShowCharge", CombatVitalsConfig::buffShowCharge, BuffTimer.CHARGE),
	IMBUED_HEART("buffShowImbuedHeart", CombatVitalsConfig::buffShowImbuedHeart, BuffTimer.IMBUED_HEART),
	VENGEANCE("buffShowVengeance", CombatVitalsConfig::buffShowVengeance, BuffTimer.VENGEANCE),
	HEAL_GROUP("buffShowHealGroup", CombatVitalsConfig::buffShowHealGroup, BuffTimer.HEAL_GROUP),
	TELEBLOCK("buffShowTeleblock", CombatVitalsConfig::buffShowTeleblock, BuffTimer.TELEBLOCK),
	FREEZES("buffShowFreezes", CombatVitalsConfig::buffShowFreezes, BIND, SNARE, ENTANGLE,
		ICE_RUSH, ICE_BURST, ICE_BLITZ, ICE_BARRAGE),
	GOD_WARS_ALTAR("buffShowGodWarsAltar", CombatVitalsConfig::buffShowGodWarsAltar, BuffTimer.GOD_WARS_ALTAR),
	STAFF_OF_THE_DEAD("buffShowStaffOfTheDead", CombatVitalsConfig::buffShowStaffOfTheDead, BuffTimer.STAFF_OF_THE_DEAD),
	DFS_SPECIAL("buffShowDfsSpecial", CombatVitalsConfig::buffShowDfsSpecial, DRAGONFIRE_SHIELD),
	ARCEUUS("buffShowArceuus", CombatVitalsConfig::buffShowArceuus, SHADOW_VEIL, WARD_OF_ARCEUUS,
		DEATH_CHARGE, MARK_OF_DARKNESS, RESURRECT_THRALL),
	PICKPOCKET_STUN("buffShowPickpocketStun", CombatVitalsConfig::buffShowPickpocketStun, BuffTimer.PICKPOCKET_STUN),
	FARMERS_AFFINITY("buffShowFarmersAffinity", CombatVitalsConfig::buffShowFarmersAffinity, BuffTimer.FARMERS_AFFINITY),
	SPELLBOOK_SWAP("buffShowSpellbookSwap", CombatVitalsConfig::buffShowSpellbookSwap, BuffTimer.SPELLBOOK_SWAP),
	MOONLIGHT_POTION("buffShowMoonlightPotion", CombatVitalsConfig::buffShowMoonlightPotion, BuffTimer.MOONLIGHT_POTION),
	SURGE_POTION("buffShowSurgePotion", CombatVitalsConfig::buffShowSurgePotion, BuffTimer.SURGE_POTION);

	private static final Map<BuffTimer, BuffToggle> BY_TIMER = new EnumMap<>(BuffTimer.class);

	static
	{
		for (BuffToggle toggle : values())
		{
			for (BuffTimer timer : toggle.timers)
			{
				BY_TIMER.put(timer, toggle);
			}
		}
	}

	private final String key;
	private final Predicate<CombatVitalsConfig> check;
	private final BuffTimer[] timers;

	BuffToggle(String key, Predicate<CombatVitalsConfig> check, BuffTimer... timers)
	{
		this.key = key;
		this.check = check;
		this.timers = timers;
	}

	/** The config key of the switch. */
	String key()
	{
		return key;
	}

	/** The switch for a timer, or null when it has none. */
	static BuffToggle of(BuffTimer timer)
	{
		return BY_TIMER.get(timer);
	}

	/** Whether this switch is on in settings. */
	boolean on(CombatVitalsConfig config)
	{
		return check.test(config);
	}

	/** Whether a timer is shown: the master switch is on and its own switch, if it has one, is on. */
	static boolean shown(CombatVitalsConfig config, BuffTimer timer)
	{
		if (!config.buffTimers())
		{
			return false;
		}
		BuffToggle toggle = of(timer);
		return toggle == null || toggle.on(config);
	}
}
