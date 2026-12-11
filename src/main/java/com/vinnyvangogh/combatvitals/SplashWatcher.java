package com.vinnyvangogh.combatvitals;

import java.util.*;
import javax.inject.*;
import lombok.RequiredArgsConstructor;
import net.runelite.api.*;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.game.*;
import net.runelite.client.util.Text;

/**
 * Splashing mode and the casts-left read-out, the client side: reads the
 * player's own Magic attack bonus, Magic level and prayer, the runes they
 * carry, and the NPC the player is casting at, once a tick, and hands them to
 * {@link SplashTracker} and {@link SpellCasts}. Information only: it reads
 * state and shows text, and never casts, clicks or changes a menu.
 *
 * "Casting" is autocast on (varbit AUTOCAST_SET), or a spell the player
 * clicked on that NPC in the last {@link #MANUAL_TICKS} ticks, seen by
 * reading, never consuming, the {@code MenuOptionClicked} event.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
class SplashWatcher
{
	/** How long a hand-cast spell counts as casting at that NPC. */
	static final int MANUAL_TICKS = 8;

	private static final Prayer[] MAGIC_PRAYERS = {
		Prayer.AUGURY, Prayer.MYSTIC_VIGOUR, Prayer.MYSTIC_MIGHT, Prayer.MYSTIC_LORE, Prayer.MYSTIC_WILL};
	/** The wiki's prayer multipliers, in {@link #MAGIC_PRAYERS} order. */
	private static final double[] PRAYER_BONUS = {1.25, 1.18, 1.15, 1.10, 1.05};

	private static final int[] POUCH_TYPES = {VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2,
		VarbitID.RUNE_POUCH_TYPE_3, VarbitID.RUNE_POUCH_TYPE_4};
	private static final int[] POUCH_QUANTITIES = {VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2,
		VarbitID.RUNE_POUCH_QUANTITY_3, VarbitID.RUNE_POUCH_QUANTITY_4};

	/** The item shown for each rune in a spell's cost, by {@link SpellCasts.Rune} ordinal. */
	private static final int[] RUNE_ITEMS = {ItemID.AIRRUNE, ItemID.WATERRUNE, ItemID.EARTHRUNE, ItemID.FIRERUNE,
		ItemID.MINDRUNE, ItemID.CHAOSRUNE, ItemID.DEATHRUNE, ItemID.BLOODRUNE, ItemID.SOULRUNE, ItemID.WRATHRUNE};
	private static final int[] COMBO_ITEMS = {ItemID.DUSTRUNE, ItemID.MISTRUNE, ItemID.MUDRUNE,
		ItemID.SMOKERUNE, ItemID.STEAMRUNE, ItemID.LAVARUNE};

	private final Client client;
	private final ItemManager itemManager;
	private final CombatVitalsConfig config;
	private final SplashTracker tracker = new SplashTracker(MonsterMagic.load());
	private final SplashTimer timer = new SplashTimer();
	private final Map<Integer, String> names = new HashMap<>();

	private final SplashAuto auto = new SplashAuto();
	private int autoGearHash;
	private int autoBonus;
	private Boolean autoSwitch;

	private volatile SplashReadout readout;
	private volatile CastsReadout castsReadout;
	/** The last spell seen being cast, for Always show when none is picked in settings. */
	private String lastSpell;
	private int manualNpcIndex = -1;
	/** The NPC the player last clicked Attack on; autocast only counts as casting at that NPC. */
	private int attackNpcIndex = -1;
	private int manualSpell;
	private String manualSpellName;
	private int manualTicks;
	private String spellName;
	private boolean lowArmed = true;
	private String lowAlert;
	private String stopSoonAlert;
	private String stoppedAlert;

	/**
	 * Runs the first-cast work once at start-up (class loading, the spell tables, the regexes, String.format)
	 * so the first attack does it off the hot path instead of on the client thread. Touches no client state.
	 */
	void warm()
	{
		SplashTracker.Input in = new SplashTracker.Input(1, 1, 1, 1, "warm", 0, 1, 1.0);
		new SplashTracker(Collections.emptyMap()).step(in, 0);
		int[] cost = SpellCasts.cost("Fire Strike");
		if (cost != null)
		{
			SpellCasts.Supply supply = new SpellCasts.Supply();
			supply.item("staff of fire");
			SplashReadout.castsText(SpellCasts.casts(cost, supply));
		}
		SplashTracker.percent(0.5);
		SplashTimer.clock(1000);
	}

	/**
	 * The latest read-out for the one combat card. With Splashing mode on and an NPC being cast at it is
	 * the splash result with the casts line merged in; otherwise it is the casts alone, when
	 * {@link CastsVisibility} says they show (casting, or Always show). Null when there is nothing to draw.
	 */
	SplashReadout readout()
	{
		SplashReadout r = readout;
		if (on() && r != null)
		{
			boolean gone = r.isStopped() && !SplashTimer.lingers(System.currentTimeMillis() - r.stoppedAt,
				config.splashLingerSeconds(), config.splashLingerForever());
			return gone ? castsCard() : r;
		}
		return castsCard();
	}

	/** The casts-only card, or null when Casts left is off or {@link CastsVisibility} hides it. */
	private SplashReadout castsCard()
	{
		CastsReadout c = config.castsLeft() ? castsReadout : null;
		return c == null ? null : SplashReadout.castsOnly(c, System.currentTimeMillis());
	}

	private boolean on()
	{
		return config.splashMode() || config.castsLeft();
	}

	void reset()
	{
		readout = null;
		castsReadout = null;
		lastSpell = null;
		manualNpcIndex = -1;
		attackNpcIndex = -1;
		lowArmed = true;
		lowAlert = null;
		stopSoonAlert = null;
		stoppedAlert = null;
		tracker.reset();
		timer.reset();
	}

	/** Logout or shutdown: forget what auto-detect saw. */
	void resetAuto()
	{
		auto.reset();
		autoGearHash = 0;
		autoSwitch = null;
	}

	/** The low-casts alert text due this tick, once, or null. */
	String takeLowCastsAlert()
	{
		String text = lowAlert;
		lowAlert = null;
		return text;
	}

	void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!on())
		{
			return;
		}
		if (CombatVitalsPlugin.isNpcOption(event.getMenuAction()))
		{
			NPC clicked = event.getMenuEntry().getNpc();
			if (clicked != null)
			{
				attackNpcIndex = attackClick(event.getMenuOption(), clicked.getIndex(), attackNpcIndex);
			}
			return;
		}
		if (event.getMenuAction() != MenuAction.WIDGET_TARGET_ON_NPC)
		{
			return;
		}
		NPC npc = event.getMenuEntry().getNpc();
		if (npc == null)
		{
			return;
		}
		Widget spell = client.getSelectedWidget();
		manualNpcIndex = npc.getIndex();
		manualSpell = spell == null ? 0 : spell.getId();
		manualSpellName = spell == null || spell.getName() == null ? null : Text.removeTags(spell.getName());
		manualTicks = MANUAL_TICKS;
	}

	/**
	 * The attack target after a click on an NPC option: that NPC for Attack; none if it was the target and
	 * the click was Talk-to, Pickpocket, Trade or anything else; otherwise unchanged.
	 */
	static int attackClick(String option, int npcIndex, int current)
	{
		if ("Attack".equalsIgnoreCase(option))
		{
			return npcIndex;
		}
		return current == npcIndex ? -1 : current;
	}

	/**
	 * Reads this tick. Returns the setup-changed alert text, or null; the
	 * plugin sends it, so the sidebar mute and "Mute alert sounds" apply.
	 */
	String tick()
	{
		autoDetect();
		if (!on())
		{
			reset();
			return null;
		}
		if (manualTicks > 0)
		{
			manualTicks--;
		}
		boolean casting = CastsVisibility.casting(
			client.getVarbitValue(VarbitID.AUTOCAST_SET) == 1,
			client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), manualTicks);
		spellName = casting ? castingSpell() : null;
		if (spellName != null)
		{
			lastSpell = spellName;
		}

		String changed = null;
		boolean splashing = config.splashMode();
		if (!splashing)
		{
			readout = null;
		}
		SplashTracker.Input in = splashing ? read() : null;
		long now = System.currentTimeMillis();
		SplashReadout shown = readout;
		if (in != null || shown != null && !shown.isStopped())
		{
			afk(idleMillis());
		}
		if (in == null)
		{
			if (shown != null && !shown.isStopped())
			{
				readout = shown.stopped(now);
			}
			tracker.idle();
			timer.idle();
		}
		else
		{
			timer.cast(now);
			SplashTracker.Result splash = tracker.step(in, config.splashMaxChance());
			readout = buildSplash(splash, now);
			changed = splash.changed;
		}
		castsReadout = buildCasts(casting);
		return changed;
	}

	/** Reads the worn Magic bonus and queues a Splashing mode switch when auto-detect wants one. */
	private void autoDetect()
	{
		if (!config.autoSplash() || client.getLocalPlayer() == null || client.getItemContainer(InventoryID.WORN) == null)
		{
			return;
		}
		int[] gear = worn();
		int hash = Arrays.hashCode(gear);
		if (hash != autoGearHash)
		{
			autoGearHash = hash;
			autoBonus = magicBonus(gear);
		}
		autoSwitch = auto.step(autoBonus, config.autoSplashThreshold(), config.splashMode());
	}

	/** The Splashing mode auto-detect wants set now (once), or null. */
	Boolean takeAutoSwitch()
	{
		Boolean sw = autoSwitch;
		autoSwitch = null;
		return sw;
	}

	/** The player flipped Splashing mode by hand: auto-detect leaves it until the gear crosses the threshold. */
	void manualSwitch()
	{
		auto.manualSwitch();
	}

	/** The spell being cast: a hand-cast one when no autocast is on, else the autocast spell. */
	private String castingSpell()
	{
		boolean auto = client.getVarbitValue(VarbitID.AUTOCAST_SET) == 1
			&& CastsVisibility.casting(true, client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), 0);
		if (manualTicks > 0 && !auto)
		{
			return manualSpellName;
		}
		return SpellCasts.autocastName(client.getVarbitValue(VarbitID.AUTOCAST_SPELL));
	}

	/** The splashing card: the splash result, with the casts line while casts are merged into it. */
	private SplashReadout buildSplash(SplashTracker.Result splash, long now)
	{
		// Always counted, so the low-casts alert is paced; shown on the card only while castsMerge is on.
		CastsReadout counted = config.castsLeft() ? castsFor(spellName, true) : null;
		CastsReadout merged = config.castsMerge() ? counted : null;
		long idle = idleMillis();
		long logout = SplashTimer.STOP_MS;
		if (merged == null)
		{
			return new SplashReadout(splash, spellName, null, -2, false, new int[0], new int[0], idle, logout,
				timer.elapsed(now), now);
		}
		return new SplashReadout(splash, spellName, merged.castsText, merged.casts, merged.low, merged.runeItems,
			merged.runeCosts, idle, logout, timer.elapsed(now), now);
	}

	/**
	 * The standalone overlay's read-out, or null when {@link CastsVisibility}
	 * says it should not draw. The low-casts alert is paced here, from the
	 * casts of what is being cast, so it fires whichever overlay is shown.
	 */
	private CastsReadout buildCasts(boolean casting)
	{
		if (!config.castsLeft())
		{
			return null;
		}
		String spell = CastsVisibility.spell(casting, spellName, config.castsAlways(), config.castsSpell(),
			lastSpell);
		CastsReadout r = castsFor(spell, casting);
		if (r == null)
		{
			return null;
		}
		return CastsVisibility.visible(true, config.castsAlways(), casting, true, r.casts, config.castsOnlyBelow(),
			readout != null, true) ? r : null; // splash card up: it carries (or deliberately omits) the casts
	}

	/** Casts left for a spell; null when it is not in the table. Paces the low alert when {@code casting}. */
	private CastsReadout castsFor(String spell, boolean casting)
	{
		int[] cost = SpellCasts.cost(spell);
		if (cost == null)
		{
			return null;
		}
		SpellCasts.Result r = SpellCasts.casts(cost, supply());
		int warnAt = config.castsWarnAt();
		boolean low = warnAt > 0 && r.casts != SpellCasts.INFINITE && r.casts <= warnAt;
		if (casting && spell.equals(spellName))
		{
			pace(low, r.casts);
		}
		int[] items = new int[cost.length];
		int[] costs = new int[cost.length];
		int n = 0;
		for (int i = 0; i < cost.length; i++)
		{
			if (cost[i] > 0)
			{
				items[n] = RUNE_ITEMS[i];
				costs[n++] = cost[i];
			}
		}
		return new CastsReadout(spell, SplashReadout.castsText(r), r.casts, low, Arrays.copyOf(items, n),
			Arrays.copyOf(costs, n));
	}

	/** Milliseconds since the last mouse or keyboard input the client saw. */
	private long idleMillis()
	{
		return Math.min(client.getKeyboardIdleTicks(), client.getMouseIdleTicks())
			* (long) Constants.CLIENT_TICK_LENGTH;
	}

	private void afk(long idleMillis)
	{
		int due = timer.afk(idleMillis, config.splashWarnSeconds() * 1000L);
		if (due == SplashTimer.STOPS_SOON)
		{
			stopSoonAlert = "Splashing stops by itself in "
				+ SplashTimer.clock(SplashTimer.logoutLeft(idleMillis, SplashTimer.STOP_MS))
				+ ": click or press a key to keep it going.";
		}
		else if (due == SplashTimer.STOPPED)
		{
			stoppedAlert = "Splashing has stopped: no input for 20 minutes.";
		}
	}

	/** The stops-soon alert text due this tick, once, or null. */
	String takeStopSoonAlert()
	{
		String text = stopSoonAlert;
		stopSoonAlert = null;
		return text;
	}

	/** The stopped alert text due this tick, once, or null. */
	String takeStoppedAlert()
	{
		String text = stoppedAlert;
		stoppedAlert = null;
		return text;
	}

	/** Fires the low-casts alert once as the count drops to the warn level, and again after a refill. */
	private void pace(boolean low, int casts)
	{
		if (!low)
		{
			lowArmed = true;
			return;
		}
		if (lowArmed)
		{
			lowArmed = false;
			lowAlert = "Low on casts: " + spellName + " has " + casts + (casts == 1 ? " cast" : " casts")
				+ " left.";
		}
	}

	private SplashTracker.Input read()
	{
		if (client.getLocalPlayer() == null)
		{
			return null;
		}
		Actor target = client.getLocalPlayer().getInteracting();
		if (!(target instanceof NPC))
		{
			return null;
		}
		NPC npc = (NPC) target;
		// The autocast flag can stay set while a melee weapon is wielded: only a staff makes it a cast.
		// Talking to or pickpocketing an NPC also sets the interacting target: only an attacked one counts.
		boolean auto = CastsVisibility.casting(client.getVarbitValue(VarbitID.AUTOCAST_SET) == 1,
			client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), 0)
			&& attackNpcIndex == npc.getIndex();
		boolean manual = manualTicks > 0 && manualNpcIndex == npc.getIndex();
		if (!auto && !manual)
		{
			return null;
		}
		int autoSpell = client.getVarbitValue(VarbitID.AUTOCAST_SPELL);
		int spell = manual && !auto ? 100_000 + manualSpell : autoSpell;
		String name = npc.getName() == null ? "this NPC" : Text.removeTags(npc.getName());
		int[] gear = worn();
		return new SplashTracker.Input(spell, Arrays.hashCode(gear), npc.getIndex(), npc.getId(), name,
			magicBonus(gear), client.getBoostedSkillLevel(Skill.MAGIC), prayerBonus());
	}

	/** The item ids worn, in slot order, -1 for an empty slot. */
	private int[] worn()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn == null)
		{
			return new int[0];
		}
		Item[] items = worn.getItems();
		int[] ids = new int[items.length];
		for (int i = 0; i < items.length; i++)
		{
			ids[i] = items[i].getId();
		}
		return ids;
	}

	/** The Equipment stats window's Magic attack: the sum over everything worn. */
	private int magicBonus(int[] gear)
	{
		int total = 0;
		for (int id : gear)
		{
			if (id <= 0)
			{
				continue;
			}
			ItemStats stats = itemManager.getItemStats(id);
			ItemEquipmentStats equipment = stats == null ? null : stats.getEquipment();
			if (equipment != null)
			{
				total += equipment.getAmagic();
			}
		}
		return total;
	}

	private double prayerBonus()
	{
		for (int i = 0; i < MAGIC_PRAYERS.length; i++)
		{
			if (client.isPrayerActive(MAGIC_PRAYERS[i]))
			{
				return PRAYER_BONUS[i];
			}
		}
		return 1.0;
	}

	/**
	 * For the side pillar's Casts source: casts left of the spell being autocast, else the last spell
	 * cast; null when neither is known. Never paces the low-casts alert.
	 */
	CastsReadout castsForPillar()
	{
		String spell = castingSpell() != null ? castingSpell() : lastSpell;
		return spell == null ? null : castsFor(spell, false);
	}

	/** The runes carried now, for the side pillar's Runes source. */
	SpellCasts.Supply supplyNow()
	{
		return supply();
	}

	/** Runes in the inventory and rune pouch, and the staff and tome worn. */
	private SpellCasts.Supply supply()
	{
		SpellCasts.Supply supply = new SpellCasts.Supply();
		boolean pouch = false;
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory != null)
		{
			for (Item item : inventory.getItems())
			{
				if (item.getId() <= 0)
				{
					continue;
				}
				if (!addRune(supply, item.getId(), item.getQuantity()))
				{
					pouch |= name(item.getId()).contains("rune pouch");
				}
			}
		}
		if (pouch)
		{
			addPouch(supply);
		}
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn != null)
		{
			for (Item item : worn.getItems())
			{
				if (item.getId() > 0)
				{
					supply.item(name(item.getId()));
				}
			}
		}
		return supply;
	}

	private void addPouch(SpellCasts.Supply supply)
	{
		EnumComposition runes = client.getEnum(EnumID.RUNEPOUCH_RUNE);
		if (runes == null)
		{
			return;
		}
		for (int slot = 0; slot < POUCH_TYPES.length; slot++)
		{
			int type = client.getVarbitValue(POUCH_TYPES[slot]);
			int quantity = client.getVarbitValue(POUCH_QUANTITIES[slot]);
			if (type > 0 && quantity > 0)
			{
				addRune(supply, runes.getIntValue(type), quantity);
			}
		}
	}

	/** Adds a rune item to the supply; false when the item is not one the spells use. */
	private static boolean addRune(SpellCasts.Supply supply, int itemId, long count)
	{
		if (itemId == ItemID.SUNFIRERUNE)
		{
			supply.rune(SpellCasts.Rune.FIRE, count);
			return true;
		}
		for (int i = 0; i < RUNE_ITEMS.length; i++)
		{
			if (RUNE_ITEMS[i] == itemId)
			{
				supply.rune(SpellCasts.Rune.values()[i], count);
				return true;
			}
		}
		for (int i = 0; i < COMBO_ITEMS.length; i++)
		{
			if (COMBO_ITEMS[i] == itemId)
			{
				supply.combo(SpellCasts.Combo.values()[i], count);
				return true;
			}
		}
		return false;
	}

	private String name(int itemId)
	{
		return names.computeIfAbsent(itemId, id -> itemManager.getItemComposition(id).getName().toLowerCase(Locale.ROOT));
	}
}
