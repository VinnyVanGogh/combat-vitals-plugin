package com.vinnyvangogh.combatvitals;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemVariationMapping;

/**
 * Turns game chat lines into {@link BuffTimers} starts and stops, for the
 * timers the game only announces in chat: cannon, pickpocket stun, the
 * Arceuus spells, prayer enhance, Staff of the Dead and a few potions. The
 * freeze line is handled by {@link BuffFreeze}, which needs the game tick.
 *
 * The message texts and rules follow the stock RuneLite Timers &amp; Buffs
 * plugin's {@code onChatMessage} (BSD-2); this plugin's code is its own. The
 * plugin passes lines with their colour tags already removed, so the texts
 * here have none.
 *
 * Pure: the plugin passes the line, the player's Magic levels, two flags read
 * from the client, and which timers are switched on. Client thread only.
 */
final class BuffChat
{
	static final String CANNON_BASE = "You place the cannon base on the ground.";
	static final String CANNON_STAND = "You add the stand.";
	static final String CANNON_BARRELS = "You add the barrels.";
	static final String CANNON_FURNACE = "You add the furnace.";
	static final String CANNON_PICKUP = "You pick up the cannon. It's really heavy.";
	static final String CANNON_REPAIR = "You repair your cannon, restoring it to working order.";
	static final String CANNON_DESTROYED = "Your cannon has been destroyed!";
	static final String CANNON_BROKEN = "Your cannon has broken!";
	static final String FROZEN = "You have been frozen!";
	static final String STAFF_OF_THE_DEAD_EXPIRED = "Your protection fades away";
	static final String STAFF_OF_THE_DEAD_SPEC = "Spirits of deceased evildoers offer you their protection";
	static final String PRAYER_ENHANCE_EXPIRED = "Your prayer enhance effect has worn off.";
	static final String SHADOW_VEIL = "Your thieving abilities have been enhanced.";
	static final String RESURRECT_THRALL_START = "You resurrect a ";
	static final String RESURRECT_THRALL_END = " thrall.";
	static final String WARD_OF_ARCEUUS = "Your defence against Arceuus magic has been strengthened.";
	static final String MARK_OF_DARKNESS = "You have placed a Mark of Darkness upon yourself.";
	static final String PICKPOCKET_FAILURE = "You fail to pick ";
	static final String DODGY_NECKLACE_PROTECTION = "Your dodgy necklace protects you.";
	static final String SHADOW_VEIL_PROTECTION = "Your attempt to steal goes unnoticed.";
	static final String SILK_DRESSING = "You quickly apply the dressing to your wounds.";
	static final String BLESSED_CRYSTAL_SCARAB = "You crack the crystal in your hand.";
	static final String LIQUID_ADRENALINE = "You drink some of the potion, reducing the energy cost of your special attacks.";

	/** Pickpocket stun: 5 s (8 ticks), or 6 s (10 ticks) for heroes and elves. */
	static final int STUN_TICKS = 8;
	static final int LONG_STUN_TICKS = 10;

	/** The Purging staff makes Mark of Darkness last five times as long. */
	static final int PURGING_STAFF_MARK_MULTIPLIER = 5;

	/**
	 * Weapons that keep the Staff of the Dead protection: every variant of the
	 * Staff of the Dead and the toxic staff, plus the Staff of Light and Staff
	 * of Balance. Same set as the stock plugin.
	 */
	static final Set<Integer> STAVES_OF_THE_DEAD = stavesOfTheDead();

	private static Set<Integer> stavesOfTheDead()
	{
		final Set<Integer> staves = new HashSet<>();
		staves.addAll(ItemVariationMapping.getVariations(ItemID.SOTD));
		staves.addAll(ItemVariationMapping.getVariations(ItemID.TOXIC_SOTD));
		staves.add(ItemID.STAFF_OF_LIGHT);
		staves.add(ItemID.STAFF_OF_BALANCE);
		return Collections.unmodifiableSet(staves);
	}

	private final BuffTimers timers;

	BuffChat(BuffTimers timers)
	{
		this.timers = timers;
	}

	/**
	 * One game or spam chat line.
	 *
	 * @param message       the line, colour tags removed
	 * @param realMagic     the player's unboosted Magic level
	 * @param boostedMagic  the player's current Magic level
	 * @param masterCaDone  the Master combat achievement tier is complete (doubles thralls)
	 * @param purgingStaff  a Purging staff is wielded
	 * @param shown         whether a timer is switched on in settings
	 */
	void chat(String message, int realMagic, int boostedMagic, boolean masterCaDone, boolean purgingStaff,
		Predicate<BuffTimer> shown)
	{
		if (message == null || message.isEmpty())
		{
			return;
		}

		if (message.contains(DODGY_NECKLACE_PROTECTION) || message.contains(SHADOW_VEIL_PROTECTION))
		{
			timers.remove(BuffTimer.PICKPOCKET_STUN);
		}

		if (message.contains(PICKPOCKET_FAILURE) && message.contains("pocket") && shown.test(BuffTimer.PICKPOCKET_STUN))
		{
			final boolean longer = message.contains("hero") || message.contains("elf");
			timers.start(BuffTimer.PICKPOCKET_STUN, longer ? LONG_STUN_TICKS : STUN_TICKS);
		}

		cannon(message, shown);

		if (message.startsWith("You drink some of your") && message.contains("prayer enhance")
			&& shown.test(BuffTimer.PRAYER_ENHANCE))
		{
			timers.start(BuffTimer.PRAYER_ENHANCE);
		}
		if (message.equals(PRAYER_ENHANCE_EXPIRED))
		{
			timers.remove(BuffTimer.PRAYER_ENHANCE);
		}

		if (message.contains(STAFF_OF_THE_DEAD_SPEC) && shown.test(BuffTimer.STAFF_OF_THE_DEAD))
		{
			timers.start(BuffTimer.STAFF_OF_THE_DEAD);
		}
		if (message.contains(STAFF_OF_THE_DEAD_EXPIRED))
		{
			timers.remove(BuffTimer.STAFF_OF_THE_DEAD);
		}

		arceuus(message, realMagic, boostedMagic, masterCaDone, purgingStaff, shown);

		fixed(message, SILK_DRESSING, BuffTimer.SILK_DRESSING, shown);
		fixed(message, BLESSED_CRYSTAL_SCARAB, BuffTimer.BLESSED_CRYSTAL_SCARAB, shown);
		fixed(message, LIQUID_ADRENALINE, BuffTimer.LIQUID_ADRENALINE, shown);
	}

	/**
	 * The worn equipment changed: unwielding the staff ends the Staff of the
	 * Dead protection, as in the stock plugin's {@code onItemContainerChanged}.
	 *
	 * @param weaponId the wielded weapon's item id, or -1 for none
	 */
	void weapon(int weaponId)
	{
		if (!STAVES_OF_THE_DEAD.contains(weaponId))
		{
			timers.remove(BuffTimer.STAFF_OF_THE_DEAD);
		}
	}

	private void cannon(String message, Predicate<BuffTimer> shown)
	{
		if (message.equals(CANNON_BASE) || message.equals(CANNON_STAND) || message.equals(CANNON_BARRELS)
			|| message.equals(CANNON_FURNACE) || message.contains(CANNON_REPAIR))
		{
			timers.remove(BuffTimer.CANNON_REPAIR);
			if (shown.test(BuffTimer.CANNON))
			{
				timers.start(BuffTimer.CANNON);
			}
		}
		else if (message.equals(CANNON_BROKEN))
		{
			timers.remove(BuffTimer.CANNON);
			if (shown.test(BuffTimer.CANNON_REPAIR))
			{
				timers.start(BuffTimer.CANNON_REPAIR);
			}
		}
		else if (message.equals(CANNON_PICKUP) || message.equals(CANNON_DESTROYED))
		{
			timers.remove(BuffTimer.CANNON);
			timers.remove(BuffTimer.CANNON_REPAIR);
		}
	}

	private void arceuus(String message, int realMagic, int boostedMagic, boolean masterCaDone, boolean purgingStaff,
		Predicate<BuffTimer> shown)
	{
		if (message.endsWith(SHADOW_VEIL) && shown.test(BuffTimer.SHADOW_VEIL))
		{
			timers.start(BuffTimer.SHADOW_VEIL, realMagic);
		}
		else if (message.endsWith(WARD_OF_ARCEUUS) && shown.test(BuffTimer.WARD_OF_ARCEUUS))
		{
			timers.start(BuffTimer.WARD_OF_ARCEUUS, realMagic);
		}
		else if (message.endsWith(MARK_OF_DARKNESS) && shown.test(BuffTimer.MARK_OF_DARKNESS))
		{
			final int ticks = realMagic * 3;
			timers.start(BuffTimer.MARK_OF_DARKNESS, purgingStaff ? ticks * PURGING_STAFF_MARK_MULTIPLIER : ticks);
		}
		else if (message.contains(RESURRECT_THRALL_START) && message.endsWith(RESURRECT_THRALL_END)
			&& shown.test(BuffTimer.RESURRECT_THRALL))
		{
			// A thrall lasts a tick per Magic level, doubled by the Master tier.
			timers.start(BuffTimer.RESURRECT_THRALL, masterCaDone ? boostedMagic * 2 : boostedMagic);
		}
	}

	private void fixed(String message, String text, BuffTimer timer, Predicate<BuffTimer> shown)
	{
		if (message.equals(text) && shown.test(timer))
		{
			timers.start(timer);
		}
	}
}
