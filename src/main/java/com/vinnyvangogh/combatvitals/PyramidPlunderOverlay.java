package com.vinnyvangogh.combatvitals;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Shape;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Outlines the Pyramid Plunder tomb doors, spear traps, urns, golden chest
 * and sarcophagus in the game view, so the base RuneLite Pyramid Plunder
 * plugin's highlights are covered here. Observation only: it draws, it never
 * clicks. Which object is worth outlining, and when, is
 * {@link PyramidPlunderMarks}'.
 */
class PyramidPlunderOverlay extends Overlay
{
	/** Local units (128 per tile) beyond which an object is not drawn, as the stock plugin. */
	private static final int MAX_DISTANCE = 2350;

	private final Client client;
	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;

	@Inject
	PyramidPlunderOverlay(Client client, CombatVitalsPlugin plugin, CombatVitalsConfig config)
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
		if (!config.plunderHighlights() || client.getLocalPlayer() == null)
		{
			return null;
		}
		final int room = client.getVarbitValue(VarbitID.NTK_ROOM_NUMBER);
		if (room <= 0)
		{
			return null;
		}
		final LocalPoint here = client.getLocalPlayer().getLocalLocation();
		for (PyramidPlunderMarks.Mark mark : plugin.getPyramidPlunderMarks().marks())
		{
			if (!(mark.thing instanceof TileObject))
			{
				continue;
			}
			final TileObject object = (TileObject) mark.thing;
			if (object.getPlane() != client.getPlane() || object.getLocalLocation().distanceTo(here) >= MAX_DISTANCE
				|| !wanted(mark.kind, room))
			{
				continue;
			}
			if (mark.kind == PyramidPlunderMarks.Kind.SPEARTRAP)
			{
				// The game sets this on entering a room and clears it once you are past the traps.
				if (client.getVarbitValue(VarbitID.NTK_TRAP_ACTIVE) == 1)
				{
					box(graphics, object.getClickbox(), config.plunderSpeartrapColour());
				}
				continue;
			}
			if (!PyramidPlunderMarks.closed(mark.kind, impostorId(object)))
			{
				continue;
			}
			if (mark.kind == PyramidPlunderMarks.Kind.DOOR)
			{
				box(graphics, object.getClickbox(), config.plunderDoorColour());
			}
			else
			{
				final Shape hull = hull(object);
				if (hull != null)
				{
					OverlayUtil.renderPolygon(graphics, hull, config.plunderContainerColour());
				}
			}
		}
		return null;
	}

	/** Whether this kind is switched on, and for a container, for this room. */
	private boolean wanted(PyramidPlunderMarks.Kind kind, int room)
	{
		switch (kind)
		{
			case DOOR:
				return config.plunderDoors();
			case SPEARTRAP:
				return config.plunderSpeartraps();
			case URN:
				return PyramidPlunderMarks.fromRoom(config.plunderUrnsFromRoom(), room);
			case CHEST:
				return PyramidPlunderMarks.fromRoom(config.plunderChestFromRoom(), room);
			case SARCOPHAGUS:
				return PyramidPlunderMarks.fromRoom(config.plunderSarcophagusFromRoom(), room);
			default:
				return false;
		}
	}

	/** The id of the form the object currently shows, or -1 when it has none. */
	private int impostorId(TileObject object)
	{
		final ObjectComposition definition = client.getObjectDefinition(object.getId());
		final ObjectComposition impostor = definition == null ? null : definition.getImpostor();
		return impostor == null ? -1 : impostor.getId();
	}

	private static Shape hull(TileObject object)
	{
		return object instanceof GameObject ? ((GameObject) object).getConvexHull() : null;
	}

	private static void box(Graphics2D graphics, Shape box, Color colour)
	{
		if (box == null)
		{
			return;
		}
		graphics.setColor(colour);
		graphics.draw(box);
		graphics.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), colour.getAlpha() / 5));
		graphics.fill(box);
	}
}
