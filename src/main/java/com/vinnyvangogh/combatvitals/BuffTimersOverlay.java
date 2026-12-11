package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.*;

/**
 * The running buff timers (stamina, antifire, divine potions, teleblock and
 * the rest of {@link BuffTimer}) as a card in the corner, drawn like the
 * combat card (never RuneLite's stock panel): one row per timer,
 * "Stamina   1:23", red in its last {@link BuffTimers#URGENT_SECONDS} seconds.
 *
 * Reads the plugin's per-tick snapshot, never the live {@link BuffTimers}, so
 * the render thread does not touch state the client thread is changing.
 * Nothing is drawn while the setting is off or no timer runs.
 */
class BuffTimersOverlay extends Overlay
{
	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;

	@Inject
	BuffTimersOverlay(CombatVitalsPlugin plugin, CombatVitalsConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.buffTimers())
		{
			return null;
		}
		final List<BuffTimers.Active> active = plugin.buffTimersSnapshot();
		return active.isEmpty() ? null : SplashOverlay.card(graphics, rows(active), SplashOverlay.SAFE);
	}

	static List<SplashOverlay.Row> rows(List<BuffTimers.Active> active)
	{
		final List<SplashOverlay.Row> rows = new ArrayList<>();
		rows.add(SplashOverlay.Row.header("Timers", null, SplashOverlay.SAFE));
		for (BuffTimers.Active timer : active)
		{
			rows.add(SplashOverlay.Row.pair(timer.timer().label(), timer.text(),
				timer.urgent() ? SplashOverlay.WARN : SplashOverlay.PLAIN));
		}
		return rows;
	}
}
