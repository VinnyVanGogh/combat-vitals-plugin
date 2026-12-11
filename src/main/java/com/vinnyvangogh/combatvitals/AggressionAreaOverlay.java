package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.*;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.*;

/**
 * The outline of the remembered aggression areas on the ground, as the base
 * NPC Aggression Timer plugin draws it: one line around both 21x21 areas
 * together, amber while NPCs are still aggressive, green once they are not.
 * The lines stay after the timer runs out, because crossing them is what
 * resets it. On by default ("Aggression area lines"). Draws segments the
 * plugin worked out on the last tick; nothing is computed per frame beyond
 * projecting them.
 */
class AggressionAreaOverlay extends Overlay
{
	private static final Color RUNNING = new Color(255, 170, 40, 170);
	private static final Color CALM = new Color(0, 200, 83, 220);
	/** Only lines this near the player, as the base plugin clips to 20 tiles. */
	private static final int NEAR = 20;

	private final Client client;
	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;

	@Inject
	AggressionAreaOverlay(Client client, CombatVitalsPlugin plugin, CombatVitalsConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		final List<int[]> edges = plugin.aggressionEdges();
		final Player self = client.getLocalPlayer();
		if (edges.isEmpty() || self == null || !config.aggressionTimer() || !config.aggressionAreaLines()
			|| !VitalsHalves.combat(config))
		{
			return null;
		}
		final WorldView view = client.getTopLevelWorldView();
		final int px = self.getWorldLocation().getX();
		final int py = self.getWorldLocation().getY();
		final int plane = plugin.aggressionPlane();
		graphics.setColor(plugin.aggressionCalm() ? CALM : RUNNING);
		graphics.setStroke(new BasicStroke(2));
		for (int[] e : edges)
		{
			if (Math.abs(e[0] - px) > NEAR || Math.abs(e[1] - py) > NEAR)
			{
				continue;
			}
			final Point a = corner(view, e[0], e[1], plane);
			final Point b = corner(view, e[2], e[3], plane);
			if (a != null && b != null)
			{
				graphics.drawLine(a.getX(), a.getY(), b.getX(), b.getY());
			}
		}
		return null;
	}

	/** A tile corner on screen: the south-west corner of tile (x, y). */
	private Point corner(WorldView view, int x, int y, int plane)
	{
		final LocalPoint tile = LocalPoint.fromWorld(view, x, y);
		if (tile == null)
		{
			return null;
		}
		final int half = Perspective.LOCAL_TILE_SIZE / 2;
		return Perspective.localToCanvas(client, new LocalPoint(tile.getX() - half, tile.getY() - half, view),
			plane);
	}
}
