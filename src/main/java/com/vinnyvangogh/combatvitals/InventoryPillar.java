package com.vinnyvangogh.combatvitals;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * The inventory side pillar: green to red as it fills, one mark per slot.
 *
 * With a log basket or fish barrel carried open and its contents known, the
 * bar fills one colour up to 28 and then the container's colour goes over it
 * from the bottom (Board, 2026-11-30; see {@link #fills}). The count counts
 * every used slot, a tool's included, so the bar matches the "27 of 28 free"
 * its hover text gives and each mark is one slot. A closed or unknown
 * container, a coal bag (coal only) or the setting off leaves today's
 * inventory-only bar exactly.
 *
 * Pure: a readout and the settings in, a {@link Pillar} out.
 */
final class InventoryPillar
{
	private InventoryPillar()
	{
	}

	/** @return null with the inventory line off or unread */
	static Pillar of(SkillingReadout skilling, CombatVitalsConfig config, BufferedImage icon)
	{
		final double inventoryFill = skilling.getInventoryFill();
		if (inventoryFill < 0)
		{
			return null;
		}
		final int empty = skilling.getInventoryFree();
		final InventoryCount count = config.skillingInventoryCount();
		final ContainerRow container = config.pillarContainers() ? joined(skilling) : null;
		final Pillar.PillarBuilder pillar = Pillar.builder()
			.icon(icon)
			.idle(skilling.isIdle())
			.tooltip(PillarText.inventoryTooltip(empty, count, skilling.getContainers(), container));
		if (container == null)
		{
			return pillar
				.fraction(inventoryFill)
				.colour(colour(inventoryFill, config))
				.number(PillarText.inventoryNumber(empty, count))
				.divisions(InventoryFill.SLOTS)
				.build();
		}

		final int slots = container.getCapacity() + InventoryFill.SLOTS;
		final int inside = Math.min(container.getContents(), container.getCapacity());
		final int inventoryUsed = InventoryFill.SLOTS - Math.max(0, empty);
		final int used = inside + inventoryUsed;
		final Fills fills = fills(inventoryUsed, inside, container.getCapacity());
		return pillar
			.fraction(fills.first)
			.colour(colour(fills.first, config))
			.baseFraction(fills.second)
			.baseColour(config.pillarContainerColour())
			.number(Integer.toString(count == InventoryCount.USED ? used : slots - used))
			.divisions(InventoryFill.SLOTS)
			.build();
	}

	/** The two colours' heights, each 0 to 1 of the whole pillar. */
	static final class Fills
	{
		/** The inventory colour: 0 to 28 items. */
		final double first;

		/** The container colour, over the first from the bottom: only past 28. */
		final double second;

		Fills(double first, double second)
		{
			this.first = first;
			this.second = second;
		}
	}

	/**
	 * One colour fills to 28, then the second goes over it (Board, 2026-11-30:
	 * "it shows both colors at once"). Items are counted in one run, inventory
	 * plus container, so the first colour reaches the top at 28 whichever of
	 * the two they sit in, and only the items past 28 fill the second colour,
	 * out of the container's capacity. The two are never both part-filled.
	 */
	static Fills fills(int inventoryUsed, int inContainer, int capacity)
	{
		final int total = Math.max(0, inventoryUsed) + Math.max(0, inContainer);
		final double first = Math.min(total, InventoryFill.SLOTS) / (double) InventoryFill.SLOTS;
		final int over = Math.max(0, total - InventoryFill.SLOTS);
		final double second = capacity > 0 ? Math.min(over, capacity) / (double) capacity : 0;
		return new Fills(first, second);
	}

	/** The first container that joins the inventory on the pillar; null for none. */
	private static ContainerRow joined(SkillingReadout skilling)
	{
		for (ContainerRow row : skilling.getContainers())
		{
			if (row.joinsInventory())
			{
				return row;
			}
		}
		return null;
	}

	private static Color colour(double fill, CombatVitalsConfig config)
	{
		return InventoryFill.colour(fill, config.healthFullColour(), config.healthMidColour(),
			config.healthLowColour());
	}
}
