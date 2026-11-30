package com.vinnyvangogh.combatvitals;

import java.util.EnumMap;
import java.util.Map;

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
	TELEPORTS("buffShowTeleports", BuffTimer.HOME_TELEPORT, BuffTimer.MINIGAME_TELEPORT),
	ANTIPOISON("buffShowAntipoison", BuffTimer.ANTIPOISON, BuffTimer.ANTIVENOM),
	ANTIFIRE("buffShowAntifire", BuffTimer.ANTIFIRE, BuffTimer.SUPER_ANTIFIRE),
	STAMINA("buffShowStamina", BuffTimer.STAMINA),
	OVERLOAD("buffShowOverload", BuffTimer.OVERLOAD),
	LIQUID_ADRENALINE("buffShowLiquidAdrenaline", BuffTimer.LIQUID_ADRENALINE),
	MENAPHITE_REMEDY("buffShowMenaphiteRemedy", BuffTimer.MENAPHITE_REMEDY),
	SILK_DRESSING("buffShowSilkDressing", BuffTimer.SILK_DRESSING),
	BLESSED_CRYSTAL_SCARAB("buffShowBlessedCrystalScarab", BuffTimer.BLESSED_CRYSTAL_SCARAB),
	PRAYER_ENHANCE("buffShowPrayerEnhance", BuffTimer.PRAYER_ENHANCE),
	GOADING("buffShowGoading", BuffTimer.GOADING),
	PRAYER_REGENERATION("buffShowPrayerRegeneration", BuffTimer.PRAYER_REGENERATION),
	DIVINE("buffShowDivine", BuffTimer.DIVINE_SUPER_ATTACK, BuffTimer.DIVINE_SUPER_STRENGTH,
		BuffTimer.DIVINE_SUPER_DEFENCE, BuffTimer.DIVINE_SUPER_COMBAT, BuffTimer.DIVINE_RANGING,
		BuffTimer.DIVINE_MAGIC, BuffTimer.DIVINE_BASTION, BuffTimer.DIVINE_BATTLEMAGE),
	CANNON("buffShowCannon", BuffTimer.CANNON, BuffTimer.CANNON_REPAIR),
	MAGIC_IMBUE("buffShowMagicImbue", BuffTimer.MAGIC_IMBUE),
	CHARGE("buffShowCharge", BuffTimer.CHARGE),
	IMBUED_HEART("buffShowImbuedHeart", BuffTimer.IMBUED_HEART),
	VENGEANCE("buffShowVengeance", BuffTimer.VENGEANCE),
	HEAL_GROUP("buffShowHealGroup", BuffTimer.HEAL_GROUP),
	TELEBLOCK("buffShowTeleblock", BuffTimer.TELEBLOCK),
	FREEZES("buffShowFreezes", BuffTimer.BIND, BuffTimer.SNARE, BuffTimer.ENTANGLE, BuffTimer.ICE_RUSH,
		BuffTimer.ICE_BURST, BuffTimer.ICE_BLITZ, BuffTimer.ICE_BARRAGE),
	GOD_WARS_ALTAR("buffShowGodWarsAltar", BuffTimer.GOD_WARS_ALTAR),
	STAFF_OF_THE_DEAD("buffShowStaffOfTheDead", BuffTimer.STAFF_OF_THE_DEAD),
	DFS_SPECIAL("buffShowDfsSpecial", BuffTimer.DRAGONFIRE_SHIELD),
	ARCEUUS("buffShowArceuus", BuffTimer.SHADOW_VEIL, BuffTimer.WARD_OF_ARCEUUS, BuffTimer.DEATH_CHARGE,
		BuffTimer.MARK_OF_DARKNESS, BuffTimer.RESURRECT_THRALL),
	PICKPOCKET_STUN("buffShowPickpocketStun", BuffTimer.PICKPOCKET_STUN),
	FARMERS_AFFINITY("buffShowFarmersAffinity", BuffTimer.FARMERS_AFFINITY),
	SPELLBOOK_SWAP("buffShowSpellbookSwap", BuffTimer.SPELLBOOK_SWAP),
	MOONLIGHT_POTION("buffShowMoonlightPotion", BuffTimer.MOONLIGHT_POTION),
	SURGE_POTION("buffShowSurgePotion", BuffTimer.SURGE_POTION);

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
	private final BuffTimer[] timers;

	BuffToggle(String key, BuffTimer... timers)
	{
		this.key = key;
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
		switch (this)
		{
			case TELEPORTS:
				return config.buffShowTeleports();
			case ANTIPOISON:
				return config.buffShowAntipoison();
			case ANTIFIRE:
				return config.buffShowAntifire();
			case STAMINA:
				return config.buffShowStamina();
			case OVERLOAD:
				return config.buffShowOverload();
			case LIQUID_ADRENALINE:
				return config.buffShowLiquidAdrenaline();
			case MENAPHITE_REMEDY:
				return config.buffShowMenaphiteRemedy();
			case SILK_DRESSING:
				return config.buffShowSilkDressing();
			case BLESSED_CRYSTAL_SCARAB:
				return config.buffShowBlessedCrystalScarab();
			case PRAYER_ENHANCE:
				return config.buffShowPrayerEnhance();
			case GOADING:
				return config.buffShowGoading();
			case PRAYER_REGENERATION:
				return config.buffShowPrayerRegeneration();
			case DIVINE:
				return config.buffShowDivine();
			case CANNON:
				return config.buffShowCannon();
			case MAGIC_IMBUE:
				return config.buffShowMagicImbue();
			case CHARGE:
				return config.buffShowCharge();
			case IMBUED_HEART:
				return config.buffShowImbuedHeart();
			case VENGEANCE:
				return config.buffShowVengeance();
			case HEAL_GROUP:
				return config.buffShowHealGroup();
			case TELEBLOCK:
				return config.buffShowTeleblock();
			case FREEZES:
				return config.buffShowFreezes();
			case GOD_WARS_ALTAR:
				return config.buffShowGodWarsAltar();
			case STAFF_OF_THE_DEAD:
				return config.buffShowStaffOfTheDead();
			case DFS_SPECIAL:
				return config.buffShowDfsSpecial();
			case ARCEUUS:
				return config.buffShowArceuus();
			case PICKPOCKET_STUN:
				return config.buffShowPickpocketStun();
			case FARMERS_AFFINITY:
				return config.buffShowFarmersAffinity();
			case SPELLBOOK_SWAP:
				return config.buffShowSpellbookSwap();
			case MOONLIGHT_POTION:
				return config.buffShowMoonlightPotion();
			case SURGE_POTION:
				return config.buffShowSurgePotion();
			default:
				throw new IllegalStateException(name());
		}
	}

	/** Whether a timer is shown: the master switch is on and its own switch, if it has one, is on. */
	static boolean shown(CombatVitalsConfig config, BuffTimer timer)
	{
		if (!config.buffTimers())
		{
			return false;
		}
		final BuffToggle toggle = of(timer);
		return toggle == null || toggle.on(config);
	}
}
