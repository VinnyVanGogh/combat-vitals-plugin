package com.vinnyvangogh.combatvitals;

import java.util.Locale;

/**
 * Stardust earned this session while mining a shooting star, and the text of
 * the star readout. The client exposes the star's tier through its object id
 * and the stardust through the inventory; neither the star's remaining health
 * nor its layer size is exposed, so neither is shown.
 *
 * Tier t needs Mining level 10 * t (tiers 1 to 9), per the OSRS wiki's
 * Shooting Stars page.
 *
 * Not thread safe; the plugin touches it from the client thread only.
 */
final class StarSession
{
	private int held = -1;
	private int earned;
	private long minedMillis;

	/**
	 * Tier 1 to 9 of a crashed star object, or 0 when the id is not a star.
	 * The ids are STAR_SIZE_NINE_STAR to STAR_SIZE_ONE_STAR in the client's
	 * gameval ObjectID1 class, which is package-private in runelite-api and
	 * cannot be imported, so the values are repeated here. Tier 9 is 41020,
	 * tier 8 is 41021, and tiers 7 down to 1 run 41223 up to 41229.
	 */
	static int tierOfObject(int id)
	{
		return id == 41020 ? 9 : id == 41021 ? 8 : id >= 41223 && id <= 41229 ? 41230 - id : 0;
	}

	/** Highest tier a player with this Mining level can mine, 0 below level 10. */
	static int maxTier(int miningLevel)
	{
		return Math.max(0, Math.min(9, miningLevel / 10));
	}

	/** Stardust carried changed. A rise is earned; a fall (banked, used) is not a loss. */
	void dustHeld(int count)
	{
		if (held >= 0 && count > held)
		{
			earned += count - held;
		}
		held = count;
	}

	/** One game tick; {@code mining} while the player is working a star. */
	void tick(boolean mining)
	{
		if (mining)
		{
			minedMillis += 600;
		}
	}

	int earned()
	{
		return earned;
	}

	/** Stardust per hour of time spent mining; 0 before any. */
	int perHour()
	{
		return minedMillis <= 0 ? 0 : (int) Math.round(earned * 3_600_000.0 / minedMillis);
	}

	/** "Star T7 | 1,240 dust (3,100/h) | carrying 310 | max T8". */
	String label(int tier, int miningLevel)
	{
		final int max = maxTier(miningLevel);
		final int rate = perHour();
		return "Star T" + tier + (tier > max ? " (needs " + tier * 10 + ")" : "")
			+ String.format(Locale.ROOT, " | %,d dust", earned)
			+ (rate > 0 ? String.format(Locale.ROOT, " (%,d/h)", rate) : "")
			+ " | carrying " + Math.max(0, held) + " | max T" + max;
	}
}
