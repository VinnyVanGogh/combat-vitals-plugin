package com.vinnyvangogh.combatvitals;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * The running buff timers (stamina, antifire, divine potions, teleblock and
 * the rest of {@link BuffTimer}) as a small corner panel: one line per timer,
 * "Stamina   1:23", red in its last {@link BuffTimers#URGENT_SECONDS} seconds.
 *
 * Reads the plugin's per-tick snapshot, never the live {@link BuffTimers}, so
 * the render thread does not touch state the client thread is changing.
 * Nothing is drawn while the setting is off or no timer runs.
 */
class BuffTimersOverlay extends OverlayPanel
{
	private static final Color URGENT = new Color(255, 70, 70);

	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;

	@Inject
	BuffTimersOverlay(CombatVitalsPlugin plugin, CombatVitalsConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		panelComponent.setBorder(new Rectangle(2, 2, 2, 2));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.buffTimers())
		{
			return null;
		}
		final List<BuffTimers.Active> active = plugin.buffTimersSnapshot();
		if (active.isEmpty())
		{
			return null;
		}
		panelComponent.getChildren().add(TitleComponent.builder().text("Timers").build());
		for (BuffTimers.Active timer : active)
		{
			final Color colour = timer.urgent() ? URGENT : Color.WHITE;
			panelComponent.getChildren().add(LineComponent.builder()
				.left(timer.timer().label())
				.right(timer.text())
				.rightColor(colour)
				.build());
		}
		return super.render(graphics);
	}
}
