package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import org.junit.Test;

/**
 * Paints each pillar state headless and checks the pixels: labels on and
 * off, the idle dim, the Status Bars shine and the slot ticks. The images
 * go to build/pillar-renders for the PR and a look by eye.
 */
public class PillarRenderTest
{
	private static final File OUT = new File("build/pillar-renders");
	private static final Rectangle BOX = new Rectangle(4, 4, SidePillars.WIDTH, SidePillars.HEIGHT);
	private static final Color FISHING = SkillColours.of(Skill.FISHING);
	private static final SkillIconManager ICONS = new SkillIconManager();

	static Pillar xp(double fraction, boolean idle)
	{
		final XpProgress p = XpProgress.of(Experience.getXpForLevel(16)
			+ (int) ((Experience.getXpForLevel(17) - Experience.getXpForLevel(16)) * fraction));
		return Pillar.builder()
			.fraction(p.getFraction())
			.colour(FISHING)
			.icon(ICONS.getSkillImage(Skill.FISHING, true))
			.number(PillarText.xpNumber(p, XpDisplay.PERCENT))
			.bottom(PillarText.xpBottom(p))
			.divisions(4)
			.idle(idle)
			.build();
	}

	static Pillar inventory(int empty, boolean idle)
	{
		final double fill = InventoryFill.fraction(InventoryFill.SLOTS - empty, empty);
		return Pillar.builder()
			.fraction(fill)
			.colour(InventoryFill.colour(fill, Color.GREEN, Color.YELLOW, Color.RED))
			.icon(PillarIcons.backpack())
			.number(PillarText.inventoryNumber(empty, InventoryCount.FREE))
			.divisions(InventoryFill.SLOTS)
			.idle(idle)
			.build();
	}

	/** The inventory pillar with an open log basket holding {@code inBasket}, at the default colours. */
	private static Pillar withBasket(int inBasket, int empty)
	{
		final SkillingReadout readout = SkillingReadout.builder()
			.inventoryFill(InventoryFill.fraction(InventoryFill.SLOTS - empty, empty))
			.inventoryFree(empty)
			.containers(java.util.Collections.singletonList(new ContainerRow(SkillingContainer.LOG_BASKET,
				inBasket, SkillingContainer.BASKET_CAPACITY, true)))
			.build();
		return InventoryPillar.of(readout, DEFAULTS, PillarIcons.backpack());
	}

	private static final CombatVitalsConfig DEFAULTS = new CombatVitalsConfig()
	{
	};

	static Pillar target(int hp, int max)
	{
		final double f = (double) hp / max;
		return Pillar.builder()
			.fraction(f)
			.colour(HealthReadout.colour(f, Color.GREEN, Color.YELLOW, Color.RED))
			.icon(ICONS.getSkillImage(Skill.HITPOINTS, true))
			.number(PillarText.targetNumber(hp, f))
			.divisions(1)
			.build();
	}

	private static Pillar percent(String number)
	{
		return xp(0.63, false).toBuilder().number(number).build();
	}

	static BufferedImage render(Pillar pillar, PillarStyle style, PillarLabels labels)
	{
		final BufferedImage image = new BufferedImage(BOX.width + 8, BOX.height + 8, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try
		{
			PillarPainter.paint(g, BOX, pillar, style, labels, new Color(0, 0, 0, 150));
		}
		finally
		{
			g.dispose();
		}
		return image;
	}

	@Test
	public void writesEveryStateForThePr() throws IOException
	{
		assertTrue(OUT.isDirectory() || OUT.mkdirs());
		final Object[][] states = {
			{"xp-82", xp(0.82, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"xp-63", percent("63%"), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"xp-3", percent("3%"), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"xp-100", percent("100%"), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"target-41-percent", target(12, 50).toBuilder().number("41%").build(), PillarStyle.STATUS_BARS,
				PillarLabels.ICON_AND_NUMBER},
			{"xp-idle", xp(0.82, true), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"xp-icon-only", xp(0.40, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_ONLY},
			{"xp-no-labels", xp(0.40, false), PillarStyle.STATUS_BARS, PillarLabels.NONE},
			{"xp-flat", xp(0.82, false), PillarStyle.FLAT, PillarLabels.ICON_AND_NUMBER},
			{"inv-18-free", inventory(18, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"inv-3-free", inventory(3, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"inv-idle", inventory(18, true), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"target-12-of-50", target(12, 50), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
		};
		sheet(states, new Color(62, 53, 41), "pillars-sheet.png");
	}

	/** The open basket under the inventory, on a dark and a light game background, both styles. */
	@Test
	public void writesTheBasketStatesForThePr() throws IOException
	{
		assertTrue(OUT.isDirectory() || OUT.mkdirs());
		final Object[][] states = {
			{"basket-0-inv-27", withBasket(0, 27), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"basket-14-inv-27", withBasket(14, 27), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"basket-14-inv-10", withBasket(14, 10), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"basket-28-inv-10", withBasket(28, 10), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"basket-28-inv-1", withBasket(28, 1), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
			{"basket-14-inv-10-flat", withBasket(14, 10), PillarStyle.FLAT, PillarLabels.ICON_AND_NUMBER},
			{"inv-27-today", inventory(27, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER},
		};
		sheet(states, new Color(62, 53, 41), "basket-sheet-dark.png");
		sheet(states, new Color(200, 190, 160), "basket-sheet-light.png");
		assertTrue(new File(OUT, "basket-sheet-light.png").isFile());
	}

	private static void sheet(Object[][] states, Color background, String name) throws IOException
	{
		final BufferedImage sheet = new BufferedImage(states.length * 40 + 8, BOX.height + 16,
			BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = sheet.createGraphics();
		g.setColor(background);
		g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
		for (int i = 0; i < states.length; i++)
		{
			final BufferedImage one = render((Pillar) states[i][1], (PillarStyle) states[i][2],
				(PillarLabels) states[i][3]);
			ImageIO.write(one, "png", new File(OUT, states[i][0] + ".png"));
			g.drawImage(one, 8 + i * 40, 4, null);
		}
		g.dispose();
		ImageIO.write(scaled(sheet, 2), "png", new File(OUT, name));
		assertTrue(new File(OUT, name).isFile());
	}

	/**
	 * Basket 14 and 18 slots used is 4 past 28: the inventory's colour fills the whole bar and the basket's
	 * violet goes over its bottom seventh, never both part-filled.
	 */
	@Test
	public void theBasketColourGoesOverTheFullInventoryColour()
	{
		for (PillarStyle style : PillarStyle.values())
		{
			final Pillar pillar = withBasket(14, 10);
			final BufferedImage image = render(pillar, style, PillarLabels.NONE);
			final int x = BOX.x + BOX.width / 2;
			final int bottom = BOX.y + BOX.height - 2;
			final int violetTop = bottom - (int) (BOX.height * 4 / 28.0);
			final Color low = new Color(image.getRGB(x, bottom - 4), true);
			final Color high = new Color(image.getRGB(x, (violetTop + BOX.y) / 2 + 4), true);
			assertTrue(style + ": basket violet at the bottom, was " + low, low.getBlue() > low.getGreen() + 40);
			assertTrue(style + ": inventory colour above it, was " + high, high.getBlue() < high.getGreen() + 40);
			assertTrue(style + ": and not violet, was " + high, high.getBlue() <= low.getBlue());
		}
	}

	/** Under 28 only the inventory's colour fills: no violet anywhere. */
	@Test
	public void underTwentyEightTheBasketColourIsNotDrawn()
	{
		for (PillarStyle style : PillarStyle.values())
		{
			final BufferedImage image = render(withBasket(6, 14), style, PillarLabels.NONE);
			final int x = BOX.x + BOX.width / 2;
			final int bottom = BOX.y + BOX.height - 2;
			final Color low = new Color(image.getRGB(x, bottom - 4), true);
			assertTrue(style + ": inventory colour at the bottom, was " + low, low.getBlue() < low.getGreen() + 40);
		}
	}

	@Test
	public void noBasketDrawsExactlyTodaysPillar()
	{
		final Pillar today = inventory(18, false);
		final Pillar withNothingUnder = today.toBuilder().baseFraction(0.3).build();
		for (PillarStyle style : PillarStyle.values())
		{
			assertTrue(style.toString(), same(render(today, style, PillarLabels.ICON_AND_NUMBER),
				render(withNothingUnder, style, PillarLabels.ICON_AND_NUMBER)));
		}
	}

	@Test
	public void labelsDrawTheIconAndTheNumberAtTheTop()
	{
		final BufferedImage on = render(xp(0, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER);
		assertTrue("white number under the icon", bright(on, BOX.y + 22, BOX.y + 40));
		assertTrue("icon at the top", drawn(on, BOX.y + 2, BOX.y + 20));
		assertTrue("level at the foot", bright(on, BOX.y + BOX.height - 14, BOX.y + BOX.height - 2));
	}

	@Test
	public void numbersStayInsideThePillar()
	{
		final Pillar[] widest = {
			xp(0.82, false).toBuilder().number("Max").build(),
			xp(0.82, false).toBuilder().number("999k").build(),
			target(12, 50).toBuilder().number("255").build(),
		};
		for (Pillar pillar : widest)
		{
			assertPaintsWithin(pillar, BOX);
		}
	}

	/** A percent may reach into the gap each side, never past it onto the next bar. */
	@Test
	public void percentsStayInsideTheBarAndItsGap()
	{
		assertEquals(SidePillars.GAP, PillarPainter.OVERHANG);
		final Rectangle bounds = PillarPainter.labelBounds(BOX);
		for (String number : new String[] {"3%", "63%", "82%", "99%", "100%"})
		{
			assertPaintsWithin(percent(number), bounds);
			assertPaintsWithin(target(12, 50).toBuilder().number(number).build(), bounds);
		}
	}

	/** One and two digit percents keep full-size digits; condensing is for "100%" only. */
	@Test
	public void percentDigitsAreNeverCondensed()
	{
		final Graphics2D g = smallFont();
		try
		{
			final int room = PillarPainter.percentRoom(SidePillars.WIDTH);
			for (int n = 0; n <= 99; n++)
			{
				final String number = n + "%";
				final int width = PillarPainter.percentWidth(g, number, room);
				assertEquals(number + " is " + width + " px for " + room, 1.0,
					PillarPainter.labelScale(width, room), 0);
			}
			final int hundred = PillarPainter.percentWidth(g, "100%", room);
			assertTrue("100% condensed no more than needed",
				hundred * PillarPainter.labelScale(hundred, room) <= room);
		}
		finally
		{
			g.dispose();
		}
	}

	/** The small sign is what saves the room: the old full-size "63%" did not fit 18 px. */
	@Test
	public void theSignIsSmallerThanTheDigits()
	{
		final Graphics2D g = smallFont();
		try
		{
			final int full = g.getFontMetrics().stringWidth("63%");
			final int split = PillarPainter.percentWidth(g, "63%", PillarPainter.percentRoom(SidePillars.WIDTH));
			assertTrue(split + " < " + full, split < full);
			assertTrue("old 63% was condensed", full > SidePillars.WIDTH - 2);
			assertTrue(PillarPainter.isPercent("63%"));
			assertFalse(PillarPainter.isPercent("%"));
			assertFalse(PillarPainter.isPercent("1.2k"));
		}
		finally
		{
			g.dispose();
		}
	}

	/**
	 * The digits of "63%" are pixel for pixel a bare, never condensed "63":
	 * the old painter narrowed all three glyphs and this compared unequal.
	 */
	@Test
	public void sixtyThreeHasFullWidthDigits()
	{
		final boolean[][] withSign = face(render(percent("63%"), PillarStyle.STATUS_BARS,
			PillarLabels.ICON_AND_NUMBER));
		final boolean[][] bare = face(render(percent("63"), PillarStyle.STATUS_BARS,
			PillarLabels.ICON_AND_NUMBER));
		final int digitsWidth = width(bare);
		assertTrue(digitsWidth > 0);
		for (int y = 0; y < bare.length; y++)
		{
			for (int x = 0; x < digitsWidth; x++)
			{
				assertEquals("63 at " + x + "," + y, bare[y][x], withSign[y][x]);
			}
		}
	}

	private static void assertPaintsWithin(Pillar pillar, Rectangle bounds)
	{
		final BufferedImage image = render(pillar, PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER);
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				final boolean outside = x < bounds.x || x >= bounds.x + bounds.width;
				assertFalse(pillar.getNumber() + " spills out at " + x + "," + y,
					outside && new Color(image.getRGB(x, y), true).getAlpha() > 0);
			}
		}
	}

	private static Graphics2D smallFont()
	{
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		g.setFont(net.runelite.client.ui.FontManager.getRunescapeSmallFont());
		return g;
	}

	/** The number's pure white face pixels under the icon, shifted so its leftmost column is 0. */
	private static boolean[][] face(BufferedImage image)
	{
		final int top = BOX.y + 24;
		final int bottom = BOX.y + 38;
		int left = image.getWidth();
		for (int y = top; y < bottom; y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if (image.getRGB(x, y) == 0xFFFFFFFF)
				{
					left = Math.min(left, x);
				}
			}
		}
		final boolean[][] face = new boolean[bottom - top][image.getWidth()];
		for (int y = top; y < bottom; y++)
		{
			for (int x = left; x < image.getWidth(); x++)
			{
				face[y - top][x - left] = image.getRGB(x, y) == 0xFFFFFFFF;
			}
		}
		return face;
	}

	private static int width(boolean[][] face)
	{
		int width = 0;
		for (boolean[] row : face)
		{
			for (int x = 0; x < row.length; x++)
			{
				if (row[x])
				{
					width = Math.max(width, x + 1);
				}
			}
		}
		return width;
	}

	/** Dropping the sign of a percent too wide for the bar made "82%" paint exactly as "82". */
	@Test
	public void aWidePercentKeepsItsSignWhenDrawn()
	{
		final Pillar withSign = xp(0, false).toBuilder().number("82%").build();
		final Pillar withoutSign = xp(0, false).toBuilder().number("82").build();
		assertFalse(same(render(withSign, PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER),
			render(withoutSign, PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER)));
	}

	@Test
	public void onlyALabelTooWideForTheBarIsCondensed()
	{
		assertEquals(1.0, PillarPainter.labelScale(15, 18), 0);
		assertEquals(1.0, PillarPainter.labelScale(18, 18), 0);
		assertEquals(0.75, PillarPainter.labelScale(24, 18), 1e-9);
	}

	@Test
	public void theTargetCarriesTheHeart()
	{
		final BufferedImage on = render(target(12, 50), PillarStyle.STATUS_BARS, PillarLabels.ICON_AND_NUMBER);
		assertTrue("red heart at the top", coloured(on, BOX.y + 2, BOX.y + 20));
		assertTrue("hitpoints under it", bright(on, BOX.y + 22, BOX.y + 40));
	}

	@Test
	public void iconOnlyHasNoNumber()
	{
		final BufferedImage icon = render(xp(0, false), PillarStyle.STATUS_BARS, PillarLabels.ICON_ONLY);
		assertTrue(drawn(icon, BOX.y + 2, BOX.y + 20));
		assertFalse(bright(icon, BOX.y + 24, BOX.y + BOX.height - 2));
	}

	@Test
	public void labelsOffDrawsNothingButTheBar()
	{
		final BufferedImage off = render(xp(0, false), PillarStyle.STATUS_BARS, PillarLabels.NONE);
		assertFalse(bright(off, BOX.y + 2, BOX.y + BOX.height - 2));
		assertFalse(drawn(off, BOX.y + 2, BOX.y + BOX.height - 2));
	}

	@Test
	public void idleDimsThePillar()
	{
		final int y = BOX.y + BOX.height - 20;
		final int x = BOX.x + BOX.width / 2;
		final int active = new Color(render(xp(0.82, false), PillarStyle.STATUS_BARS, PillarLabels.NONE)
			.getRGB(x, y), true).getAlpha();
		final int idle = new Color(render(xp(0.82, true), PillarStyle.STATUS_BARS, PillarLabels.NONE)
			.getRGB(x, y), true).getAlpha();
		assertTrue("idle " + idle + " < active " + active, idle < active * 0.7);
	}

	@Test
	public void statusBarsStyleShinesOnTheLeft()
	{
		final BufferedImage image = render(xp(0.82, false), PillarStyle.STATUS_BARS, PillarLabels.NONE);
		final int y = BOX.y + BOX.height - 30;
		assertTrue(luma(image.getRGB(BOX.x + 3, y)) > luma(image.getRGB(BOX.x + BOX.width - 3, y)));
	}

	@Test
	public void flatStyleIsOneColour()
	{
		final BufferedImage image = render(xp(0.82, false), PillarStyle.FLAT, PillarLabels.NONE);
		final int y = BOX.y + BOX.height - 30;
		assertTrue(image.getRGB(BOX.x + 3, y) == image.getRGB(BOX.x + BOX.width - 3, y));
	}

	@Test
	public void inventoryShowsSlotTicks()
	{
		final BufferedImage image = render(inventory(0, false), PillarStyle.STATUS_BARS, PillarLabels.NONE);
		final int[] ticks = PillarText.ticks(BOX.y + 1, BOX.height - 2, InventoryFill.SLOTS);
		final int x = BOX.x + BOX.width / 2;
		final int tick = luma(image.getRGB(x, ticks[20]));
		final int between = luma(image.getRGB(x, ticks[20] + 4));
		assertTrue("tick " + tick + " darker than slot " + between, tick < between);
	}

	@Test
	public void theBackpackIconIsDrawn()
	{
		final BufferedImage bag = PillarIcons.backpack();
		assertNotNull(bag);
		assertTrue(bag.getWidth() <= SidePillars.WIDTH);
		assertTrue(coloured(bag, 0, bag.getHeight()));
	}

	private static boolean same(BufferedImage a, BufferedImage b)
	{
		for (int y = 0; y < a.getHeight(); y++)
		{
			for (int x = 0; x < a.getWidth(); x++)
			{
				if (a.getRGB(x, y) != b.getRGB(x, y))
				{
					return false;
				}
			}
		}
		return true;
	}

	/** Any near-white pixel in these rows. */
	private static boolean bright(BufferedImage image, int fromY, int toY)
	{
		return any(image, fromY, toY, c -> c.getAlpha() > 100 && c.getRed() > 200 && c.getGreen() > 200
			&& c.getBlue() > 200);
	}

	/**
	 * Any opaque pixel lighter than the black frame: an icon. The small
	 * fishing icon is grey, so colour alone would miss it.
	 */
	private static boolean drawn(BufferedImage image, int fromY, int toY)
	{
		return any(image, fromY, toY, c -> c.getAlpha() > 200
			&& Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue())) > 60);
	}

	/** Any opaque pixel that is neither grey nor black. */
	private static boolean coloured(BufferedImage image, int fromY, int toY)
	{
		return any(image, fromY, toY, c -> c.getAlpha() > 150
			&& Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()))
			- Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue())) > 60);
	}

	private static boolean any(BufferedImage image, int fromY, int toY, java.util.function.Predicate<Color> test)
	{
		for (int y = Math.max(0, fromY); y < Math.min(image.getHeight(), toY); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if (test.test(new Color(image.getRGB(x, y), true)))
				{
					return true;
				}
			}
		}
		return false;
	}

	private static int luma(int argb)
	{
		final Color c = new Color(argb, true);
		return c.getRed() * 3 + c.getGreen() * 6 + c.getBlue();
	}

	static BufferedImage scaled(BufferedImage image, int factor)
	{
		final BufferedImage out = new BufferedImage(image.getWidth() * factor, image.getHeight() * factor,
			BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.drawImage(image, 0, 0, out.getWidth(), out.getHeight(), null);
		g.dispose();
		return out;
	}
}
