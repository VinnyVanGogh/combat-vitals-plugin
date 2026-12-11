package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.*;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.client.hiscore.*;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.tooltip.*;

import static net.runelite.api.MenuAction.RUNELITE_OVERLAY_CONFIG;
import static net.runelite.client.ui.overlay.OverlayManager.OPTION_CONFIGURE;

/**
 * The target card in the corner: the same rounded card with an accent bar as
 * the combat card, replacing the stock-style box. The target's name and
 * combat level, its health as text and a bar, then for an NPC its wiki stats
 * (when the bundled table has them) and for a player the stat comparison. It
 * reads the tick snapshot and does no work of its own beyond laying out rows.
 * After the fight the last NPC's stats stay as a dimmed purple "Likely next"
 * card (you usually fight the same again), with every stat on hover. Wiki
 * stats are for NPCs only, never players.
 */
class CombatVitalsPanelOverlay extends Overlay
{
	/** The same seven the base client compares, in the same order. */
	private static final HiscoreSkill[] COMBAT_SKILLS = {
		HiscoreSkill.ATTACK,
		HiscoreSkill.STRENGTH,
		HiscoreSkill.DEFENCE,
		HiscoreSkill.HITPOINTS,
		HiscoreSkill.RANGED,
		HiscoreSkill.MAGIC,
		HiscoreSkill.PRAYER,
	};

	private static final Skill[] OWN_SKILLS = {
		Skill.ATTACK,
		Skill.STRENGTH,
		Skill.DEFENCE,
		Skill.HITPOINTS,
		Skill.RANGED,
		Skill.MAGIC,
		Skill.PRAYER,
	};

	private static final Color AHEAD = new Color(0, 200, 83);
	private static final Color BEHIND = new Color(220, 60, 60);
	/** The "Likely next" card's accent: purple, drawn dimmed. */
	static final Color LIKELY = new Color(170, 120, 230);
	private static final Color MUTED = new Color(160, 160, 160);

	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;
	private final Client client;
	private final TooltipManager tooltips;
	private Map<Integer, NpcStats> stats;
	/** The last NPC fought that the table knows; render thread only. */
	private NpcStats last;

	@Inject
	CombatVitalsPanelOverlay(CombatVitalsPlugin plugin, CombatVitalsConfig config, Client client,
		TooltipManager tooltips)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		this.client = client;
		this.tooltips = tooltips;

		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(PRIORITY_HIGH);
		addMenuEntry(RUNELITE_OVERLAY_CONFIG, OPTION_CONFIGURE, PluginName.NAME + " overlay");
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showPanel())
		{
			return null;
		}

		// Two panels stacked in the same corner reads as a broken plugin, so
		// stand down rather than draw over the stock one.
		if (config.hideWhenStockEnabled() && plugin.stockPluginEnabled())
		{
			return null;
		}

		if (client.getGameState() != GameState.LOGGED_IN)
		{
			last = null;
			return null;
		}
		final CombatVitalsPlugin.Readout readout = plugin.getReadout();
		final String text = readout == null ? null : readout.text(config.percentageDecimals());
		if (text == null)
		{
			return likelyNext(graphics);
		}

		final double fraction = HealthReadout.fraction(readout.getRatio(), readout.getScale(),
			readout.getExactHealth(), readout.getMaxHealth());
		final Color colour = config.colourGradient()
			? HealthReadout.colour(fraction, config.healthFullColour(), config.healthMidColour(), config.healthLowColour())
			: SplashOverlay.SAFE;

		final List<SplashOverlay.Row> rows = new ArrayList<>();
		final NpcStats npc = config.showNpcStats() ? statsFor(readout.getActor()) : null;
		if (npc != null)
		{
			last = npc;
		}
		rows.addAll(rows(readout.getName(), npc != null && npc.combatLevel > 0 ? "Level " + npc.combatLevel : null,
			text, fraction, colour, npc));
		addStatComparison(rows, readout);

		return SplashOverlay.card(graphics, rows, colour);
	}

	/** After the fight: the last NPC's card, dimmed, with every stat in a tooltip on hover. */
	private Dimension likelyNext(Graphics2D graphics)
	{
		if (last == null || !config.showNpcStats())
		{
			return null;
		}
		final Composite before = graphics.getComposite();
		graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75f));
		final Dimension size = SplashOverlay.card(graphics, likelyRows(last), LIKELY);
		graphics.setComposite(before);
		final Point mouse = client.getMouseCanvasPosition();
		if (mouse != null && getBounds().contains(mouse.getX(), mouse.getY()))
		{
			tooltips.add(new Tooltip(tooltip(last)));
		}
		return size;
	}

	/** The dimmed card: "Likely next", the name and level, its max hit and weakness. */
	static List<SplashOverlay.Row> likelyRows(NpcStats s)
	{
		final List<SplashOverlay.Row> rows = new ArrayList<>();
		rows.add(SplashOverlay.Row.header("Likely next", s.combatLevel > 0 ? "Level " + s.combatLevel : null, LIKELY));
		rows.add(SplashOverlay.Row.text(s.name, LIKELY, true));
		if (s.maxHit != null)
		{
			rows.add(SplashOverlay.Row.pair("Max hit", s.maxHit, SplashOverlay.PLAIN));
		}
		final String weak = weakness(s);
		if (weak != null)
		{
			rows.add(SplashOverlay.Row.pair("Weakness", weak, SplashOverlay.PLAIN));
		}
		rows.add(SplashOverlay.Row.text("Hover for all stats", MUTED, false));
		return rows;
	}

	/** Every stat row as tooltip lines, "Max hit: 10", for the dimmed card's hover. */
	static String tooltip(NpcStats s)
	{
		final List<SplashOverlay.Row> rows = new ArrayList<>();
		addNpcRows(rows, s);
		final StringBuilder out = new StringBuilder(s.name);
		if (s.combatLevel > 0)
		{
			out.append(" (level ").append(s.combatLevel).append(')');
		}
		if (s.hitpoints > 0)
		{
			out.append("</br>Hitpoints: ").append(s.hitpoints);
		}
		for (SplashOverlay.Row r : rows)
		{
			out.append("</br>").append(r.text.isEmpty() ? "" : r.text + ": ").append(r.tag);
		}
		return out.toString();
	}

	/** "Earth 30%, Crush": the wiki's elemental weakness and the style its defence is lowest against. */
	static String weakness(NpcStats s)
	{
		final String style = s.weakStyle();
		if (s.weakness == null)
		{
			return style;
		}
		return style == null ? s.weakness : s.weakness + ", " + style;
	}

	/**
	 * The card's rows, top to bottom. Pure: everything it needs is passed in,
	 * so the layout is tested without a client.
	 *
	 * @param tag      the mode label at the header's right (the combat level), or null
	 * @param fraction health from 0 to 1, or negative when unknown (no bar)
	 * @param npc      the target's wiki stats, or null
	 */
	static List<SplashOverlay.Row> rows(String name, String tag, String text, double fraction, Color colour,
		NpcStats npc)
	{
		final List<SplashOverlay.Row> rows = new ArrayList<>();
		rows.add(SplashOverlay.Row.header(name, tag, colour));
		rows.add(SplashOverlay.Row.text(text, colour, true));
		if (fraction >= 0)
		{
			rows.add(SplashOverlay.Row.bar(Math.min(1, fraction), colour));
		}
		if (npc != null)
		{
			rows.add(SplashOverlay.Row.divider());
			addNpcRows(rows, npc);
		}
		return rows;
	}

	private static void addNpcRows(List<SplashOverlay.Row> rows, NpcStats s)
	{
		if (s.maxHit != null)
		{
			rows.add(SplashOverlay.Row.pair("Max hit", s.maxHit, SplashOverlay.PLAIN));
		}
		final String attack = s.style == null ? s.speedText()
			: s.speedText() == null ? s.style : s.style + ", " + s.speedText();
		if (attack != null)
		{
			rows.add(SplashOverlay.Row.pair("Attack", attack, SplashOverlay.PLAIN));
		}
		if (s.aggressive != null)
		{
			rows.add(SplashOverlay.Row.pair("Aggressive", s.aggressive, SplashOverlay.PLAIN));
		}
		if (s.defence != -1)
		{
			rows.add(SplashOverlay.Row.pair("Defence level", String.valueOf(s.defence), SplashOverlay.PLAIN));
		}
		if (s.stab != -1 || s.slash != -1 || s.crush != -1)
		{
			rows.add(SplashOverlay.Row.pair("Defence", "Stab " + bonus(s.stab) + "  Slash " + bonus(s.slash)
				+ "  Crush " + bonus(s.crush), SplashOverlay.PLAIN));
		}
		if (s.magic != -1 || s.ranged != -1)
		{
			rows.add(SplashOverlay.Row.pair("", "Magic " + bonus(s.magic) + "  Ranged " + bonus(s.ranged),
				SplashOverlay.PLAIN));
		}
		final String weak = weakness(s);
		if (weak != null)
		{
			rows.add(SplashOverlay.Row.pair("Weakness", weak, SplashOverlay.SAFE));
		}
		final String immune = immunity(s);
		if (immune != null)
		{
			rows.add(SplashOverlay.Row.pair("Immune to", immune, SplashOverlay.WARN));
		}
	}

	private static String bonus(int value)
	{
		return value == -1 ? "?" : String.valueOf(value);
	}

	/** "Poison, venom", "Poison" or "Venom", or null when it is neither. */
	static String immunity(NpcStats s)
	{
		if (s.poisonImmune && s.venomImmune)
		{
			return "Poison, venom";
		}
		return s.poisonImmune ? "Poison" : s.venomImmune ? "Venom" : null;
	}

	private NpcStats statsFor(Actor actor)
	{
		if (!(actor instanceof NPC))
		{
			return null;
		}
		if (stats == null)
		{
			stats = NpcStats.load();
		}
		return stats.get(((NPC) actor).getId());
	}

	/**
	 * Your combat stats against theirs, from the hiscores result already fetched
	 * for the hitpoints lookup. No second request: the same cache entry answers
	 * both, which is why this costs nothing beyond the panel space.
	 */
	private void addStatComparison(List<SplashOverlay.Row> rows, CombatVitalsPlugin.Readout readout)
	{
		if (!config.showStatComparison())
		{
			return;
		}

		final HiscoreResult hiscore = readout.getHiscore();
		if (hiscore == null)
		{
			return;
		}

		rows.add(SplashOverlay.Row.divider());
		rows.add(SplashOverlay.Row.pair("Skill", "You / Them", SplashOverlay.PLAIN));

		for (int i = 0; i < COMBAT_SKILLS.length; i++)
		{
			final net.runelite.client.hiscore.Skill theirs = hiscore.getSkill(COMBAT_SKILLS[i]);

			// Unranked in a skill comes back non-positive. Skipping the row is
			// honest; showing a zero would read as a level.
			if (theirs == null || theirs.getLevel() <= 0)
			{
				continue;
			}

			final int mine = client.getRealSkillLevel(OWN_SKILLS[i]);
			final int level = theirs.getLevel();

			rows.add(SplashOverlay.Row.pair(COMBAT_SKILLS[i].getName(), mine + " / " + level,
				mine == level ? SplashOverlay.PLAIN : (mine > level ? AHEAD : BEHIND)));
		}
	}
}
