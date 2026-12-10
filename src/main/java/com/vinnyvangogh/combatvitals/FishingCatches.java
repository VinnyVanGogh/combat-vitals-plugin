package com.vinnyvangogh.combatvitals;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.FishingSpot;

/**
 * What a fishing spot gives for each of its menu options, and from what
 * level.
 *
 * The spot type comes from the base client's {@link FishingSpot}, which
 * maps spot NPC ids to the wiki's spot names ("Shrimp, Anchovies, Sardine,
 * Herring", "Lobster, Swordfish, Tuna", ...). The same option means
 * different fish on different spots: Net is shrimps on one and monkfish on
 * another, Harpoon is tuna on one and shark on another, so the table is
 * keyed on both.
 *
 * Levels and methods are from the OSRS wiki, "Fishing" (skill table) and
 * "Fishing spot" (options per spot type), read 2026-11-02. Spots the wiki
 * lists but this table does not (aerial fishing, quest spots, Civitas illa
 * Fortis park, squid) fall back to the skill and level alone.
 *
 * Pure and stateless.
 */
final class FishingCatches
{
	/** One catch: the name as the wiki and the catch message spell it, its level, and its raw item for the icon. */
	@Getter
	@AllArgsConstructor
	static final class Fish
	{
		private final String name;
		private final int level;
		private final int itemId;

		@Override
		public String toString()
		{
			return name + " (" + level + ")";
		}
	}

	/** The menu options, lower case, that one method on a spot can be named by. */
	private enum Method
	{
		NET("net", "small net"),
		BIG_NET("big net"),
		BAIT("bait"),
		LURE("lure"),
		CAGE("cage"),
		HARPOON("harpoon"),
		ROD("use-rod"),
		FISH("fish");

		private final String[] options;

		Method(String... options)
		{
			this.options = options;
		}

		static Method of(String option)
		{
			if (option == null)
			{
				return null;
			}
			String lower = option.toLowerCase(Locale.ROOT).trim();
			for (Method method : values())
			{
				for (String name : method.options)
				{
					if (name.equals(lower))
					{
						return method;
					}
				}
			}
			return null;
		}
	}

	private static final Map<FishingSpot, Map<Method, List<Fish>>> TABLE = new EnumMap<>(FishingSpot.class);
	private static final Map<Integer, Fish> BY_ITEM = new HashMap<>();
	private static final Map<String, Fish> BY_NAME = new HashMap<>();

	/** "You catch some shrimps." / "You catch a sardine." / "You catch an anglerfish." */
	private static final Pattern CATCH = Pattern.compile("^You catch (?:a|an|some) ([a-z ]+?)[.!]?$", Pattern.CASE_INSENSITIVE);

	static
	{
		Map<String, Fish> byKey = new HashMap<>();
		add(byKey, "SHRIMPS", "Shrimps", 1, ItemID.RAW_SHRIMP);
		add(byKey, "KARAMBWANJI", "Karambwanji", 5, ItemID.TBWT_RAW_KARAMBWANJI);
		add(byKey, "SARDINE", "Sardine", 5, ItemID.RAW_SARDINE);
		add(byKey, "GUPPY", "Guppy", 7, ItemID.RAW_GUPPY);
		add(byKey, "HERRING", "Herring", 10, ItemID.RAW_HERRING);
		add(byKey, "ANCHOVIES", "Anchovies", 15, ItemID.RAW_ANCHOVIES);
		add(byKey, "MACKEREL", "Mackerel", 16, ItemID.RAW_MACKEREL);
		add(byKey, "TROUT", "Trout", 20, ItemID.RAW_TROUT);
		add(byKey, "CAVEFISH", "Cavefish", 20, ItemID.RAW_CAVEFISH);
		add(byKey, "COD", "Cod", 23, ItemID.RAW_COD);
		add(byKey, "PIKE", "Pike", 25, ItemID.RAW_PIKE);
		add(byKey, "SLIMY_EEL", "Slimy eel", 28, ItemID.MORT_SLIMEY_EEL);
		add(byKey, "SALMON", "Salmon", 30, ItemID.RAW_SALMON);
		add(byKey, "TETRA", "Tetra", 33, ItemID.RAW_TETRA);
		add(byKey, "FROG_SPAWN", "Frog spawn", 33, ItemID.GIANT_FROGSPAWN);
		add(byKey, "TUNA", "Tuna", 35, ItemID.RAW_TUNA);
		add(byKey, "HARPOONFISH", "Harpoonfish", 35, ItemID.TEMPOROSS_RAW_HARPOONFISH);
		add(byKey, "CAVE_EEL", "Cave eel", 38, ItemID.RAW_CAVE_EEL);
		add(byKey, "RAINBOW_FISH", "Rainbow fish", 38, ItemID.HUNTING_RAW_FISH_SPECIAL);
		add(byKey, "LOBSTER", "Lobster", 40, ItemID.RAW_LOBSTER);
		add(byKey, "BASS", "Bass", 46, ItemID.RAW_BASS);
		add(byKey, "CATFISH", "Catfish", 46, ItemID.RAW_CATFISH);
		add(byKey, "LEAPING_TROUT", "Leaping trout", 48, ItemID.BRUT_SPAWNING_TROUT);
		add(byKey, "SWORDFISH", "Swordfish", 50, ItemID.RAW_SWORDFISH);
		add(byKey, "LAVA_EEL", "Lava eel", 53, ItemID.RAW_LAVA_EEL);
		add(byKey, "LEAPING_SALMON", "Leaping salmon", 58, ItemID.BRUT_SPAWNING_SALMON);
		add(byKey, "MONKFISH", "Monkfish", 62, ItemID.RAW_MONKFISH);
		add(byKey, "KARAMBWAN", "Karambwan", 65, ItemID.TBWT_RAW_KARAMBWAN);
		add(byKey, "LEAPING_STURGEON", "Leaping sturgeon", 70, ItemID.BRUT_STURGEON);
		add(byKey, "SHARK", "Shark", 76, ItemID.RAW_SHARK);
		add(byKey, "INFERNAL_EEL", "Infernal eel", 80, ItemID.INFERNAL_EEL);
		add(byKey, "ANGLERFISH", "Anglerfish", 82, ItemID.RAW_ANGLERFISH);
		add(byKey, "MINNOW", "Minnow", 82, ItemID.MINNOW);
		add(byKey, "DARK_CRAB", "Dark crab", 85, ItemID.RAW_DARK_CRAB);
		add(byKey, "SACRED_EEL", "Sacred eel", 87, ItemID.SNAKEBOSS_EEL);

		// Wiki "Fishing spot", land and boat tables, in level order per option.
		for (String[] r : Tsv.rows("fishing_catches.tsv"))
		{
			List<Fish> list = new ArrayList<>();
			for (String k : r[2].split(","))
			{
				Fish f = byKey.get(k);
				list.add(f);
				BY_ITEM.putIfAbsent(f.itemId, f);
				BY_NAME.putIfAbsent(f.name.toLowerCase(Locale.ROOT), f);
			}
			TABLE.computeIfAbsent(FishingSpot.valueOf(r[0]), s -> new EnumMap<>(Method.class))
				.put(Method.valueOf(r[1]), Collections.unmodifiableList(list));
		}
	}

	private static void add(Map<String, Fish> map, String key, String name, int level, int itemId)
	{
		map.put(key, new Fish(name, level, itemId));
	}

	/**
	 * @param spot   the spot type, or null when {@link FishingSpot#findSpot} did not know the NPC
	 * @param option the menu option clicked on it, e.g. "Net"; case-insensitive
	 * @return every fish that option can land, lowest level first; empty when
	 *         either is unknown, so the badge falls back to the skill and level
	 */
	static List<Fish> forOption(FishingSpot spot, String option)
	{
		Method method = Method.of(option);
		if (spot == null || method == null)
		{
			return Collections.emptyList();
		}
		Map<Method, List<Fish>> rows = TABLE.get(spot);
		List<Fish> fish = rows == null ? null : rows.get(method);
		return fish == null ? Collections.emptyList() : fish;
	}

	/** The fish whose level the player has, in the order given. */
	static List<Fish> catchable(List<Fish> fish, int level)
	{
		List<Fish> out = new ArrayList<>(fish.size());
		for (Fish f : fish)
		{
			if (f.level <= level)
			{
				out.add(f);
			}
		}
		return out;
	}

	/** One fish the spot can give, and whether the player's level lands it now. */
	@Getter
	@AllArgsConstructor
	static final class Catch
	{
		private final Fish fish;
		private final boolean catchable;
	}

	/**
	 * Every fish the method can give, for the badge's catch icons: the ones
	 * the level lands first, the last catch leading
	 * ({@link #highlightFirst}), then the ones still above the level, lowest
	 * level first.
	 */
	static List<Catch> options(List<Fish> fish, int level, int lastCaughtItemId)
	{
		List<Catch> out = new ArrayList<>(fish.size());
		for (Fish f : highlightFirst(catchable(fish, level), lastCaughtItemId))
		{
			out.add(new Catch(f, true));
		}
		for (Fish f : fish)
		{
			if (f.level > level)
			{
				out.add(new Catch(f, false));
			}
		}
		return out;
	}

	/**
	 * The last catch first, so the icon the player is actually filling the
	 * inventory with leads. A catch that is not in the list (another method,
	 * or nothing caught yet) leaves the level order alone.
	 */
	static List<Fish> highlightFirst(List<Fish> fish, int lastCaughtItemId)
	{
		Fish last = null;
		for (Fish f : fish)
		{
			if (f.itemId == lastCaughtItemId)
			{
				last = f;
				break;
			}
		}
		if (last == null)
		{
			return fish;
		}
		List<Fish> out = new ArrayList<>(fish.size());
		out.add(last);
		for (Fish f : fish)
		{
			if (f != last)
			{
				out.add(f);
			}
		}
		return out;
	}

	/** The fish whose raw item this is, or null for anything that is not a fish in the table. */
	static Fish byItem(int itemId)
	{
		return BY_ITEM.get(itemId);
	}

	/**
	 * @param message a game message
	 * @return the fish a "You catch ..." message names, or null for any other message
	 */
	static Fish fromCatchMessage(String message)
	{
		if (message == null)
		{
			return null;
		}
		Matcher matcher = CATCH.matcher(message.trim());
		if (!matcher.matches())
		{
			return null;
		}
		// "shrimps" and "minnows" are plural in the message; "Minnow" is
		// singular in the table and "Shrimps" plural, so try both ways.
		String caught = matcher.group(1).toLowerCase(Locale.ROOT).trim();
		Fish fish = BY_NAME.get(caught);
		if (fish == null && caught.endsWith("s"))
		{
			fish = BY_NAME.get(caught.substring(0, caught.length() - 1));
		}
		return fish != null ? fish : BY_NAME.get(caught + "s");
	}
}
