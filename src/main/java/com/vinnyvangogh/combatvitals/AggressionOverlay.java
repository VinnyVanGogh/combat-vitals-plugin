package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.*;

/**
 * The NPC aggression card in the corner, drawn like the combat card (never
 * RuneLite's stock panel): "Aggressive for 9:54" while the timer runs, then
 * "Not aggressive - cross the line to reset", each with the tiles to the
 * line. Text from {@link AggressionTimer}; nothing is drawn while it is idle
 * or the setting is off.
 */
class AggressionOverlay extends Overlay
{
	private static final Color RUNNING = new Color(255, 170, 40);

	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;

	@Inject
	AggressionOverlay(CombatVitalsPlugin plugin, CombatVitalsConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.aggressionTimer() || !VitalsHalves.combat(config))
		{
			return null;
		}
		final String text = plugin.aggressionText();
		return text == null ? null : SplashOverlay.card(graphics, rows(text, plugin.aggressionTilesText(),
			plugin.aggressionCalm()), plugin.aggressionCalm() ? SplashOverlay.SAFE : RUNNING);
	}

	/** The card: a header, the state line, then the tiles to the line when known. */
	static List<SplashOverlay.Row> rows(String text, String tiles, boolean calm)
	{
		final Color colour = calm ? SplashOverlay.SAFE : RUNNING;
		final List<SplashOverlay.Row> rows = new ArrayList<>();
		rows.add(SplashOverlay.Row.header("NPC aggression", null, colour));
		rows.add(SplashOverlay.Row.text(text, colour, true));
		if (tiles != null)
		{
			rows.add(SplashOverlay.Row.text(tiles, SplashOverlay.PLAIN, false));
		}
		return rows;
	}
}
