package com.vinnyvangogh.combatvitals;

import java.util.*;

/**
 * Motherlode Mine sack numbers: capacity, what is waiting and deposits this
 * session, for the Mining badge and the pay-dirt sack pillar.
 *
 * Read as the base client's Motherlode Mine plugin reads them: the sack count
 * from VarbitID.MOTHERLODE_SACK_TRANSMIT, the bigger-sack upgrade from
 * VarbitID.MOTHERLODE_BIGGERSACK == 1, and the same map regions. Capacity is
 * 108 pay-dirt, 189 upgraded (base plugin SACK_SIZE / SACK_LARGE_SIZE; OSRS
 * wiki, Motherlode Mine). A rise in the sack count is a deposit.
 *
 * Not thread safe; the plugin touches it from the client thread only.
 */
final class MotherlodeSack
{
	/** The base Motherlode Mine plugin's MOTHERLODE_MAP_REGIONS. */
	static final Set<Integer> REGIONS = new HashSet<>(
		Arrays.asList(14679, 14680, 14681, 14935, 14936, 14937, 15191, 15192, 15193));

	/** {@link #warning} results. */
	static final int OK = 0;
	static final int ONE_MORE_FILLS = 1;
	static final int WONT_FIT = 2;

	private int sack = -1;
	private int deposits;

	static int capacity(boolean upgraded)
	{
		return upgraded ? 189 : 108;
	}

	/** WONT_FIT when the pay-dirt carried overflows the sack; ONE_MORE_FILLS when one more inventory would fill it. */
	static int warning(int sack, int carried, int capacity)
	{
		final int after = sack + carried;
		return after > capacity ? WONT_FIT : after + InventoryFill.SLOTS >= capacity ? ONE_MORE_FILLS : OK;
	}

	/** "Pay-dirt sack 60/108: room for 48, 1 more full inventory after the 12 carried". */
	static String tooltip(int sack, int carried, int capacity)
	{
		final int left = Math.max(0, capacity - sack - carried) / InventoryFill.SLOTS;
		return "Pay-dirt sack " + sack + "/" + capacity + ": room for " + Math.max(0, capacity - sack) + ", " + left
			+ " more full " + (left == 1 ? "inventory" : "inventories") + " after the " + carried + " carried";
	}

	/** The sack count changed. The first reading only sets the baseline. */
	void sackChanged(int count)
	{
		if (sack >= 0 && count > sack)
		{
			deposits++;
		}
		sack = count;
	}

	int sack()
	{
		return Math.max(0, sack);
	}

	int deposits()
	{
		return deposits;
	}

	/** "Sack 45/108 | carrying 12 pay-dirt | 3 deposits | 2 nuggets", with a warning when a deposit would overflow. */
	String label(int inventoryPaydirt, boolean upgraded, int nuggets)
	{
		final int cap = capacity(upgraded);
		return "Sack " + sack() + "/" + cap + (warning(sack(), inventoryPaydirt, cap) == WONT_FIT ? " (full)" : "")
			+ " | carrying " + inventoryPaydirt + " pay-dirt | " + deposits + (deposits == 1 ? " deposit" : " deposits")
			+ " | " + nuggets + (nuggets == 1 ? " nugget" : " nuggets");
	}
}
