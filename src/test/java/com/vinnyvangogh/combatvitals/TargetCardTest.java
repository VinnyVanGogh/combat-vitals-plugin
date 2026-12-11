package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.Test;

/**
 * The target readout in the combat card's style, and the bundled wiki stats
 * behind its NPC rows. Failure cases first: bad rows, an unknown NPC, an older
 * table without the defence level and aggressive columns.
 */
public class TargetCardTest
{
	private static final File OUT = new File("build/target-card");
	/** Animated Mithril Armour's NPC id, as the bundled wiki table lists it. */
	private static final int MITHRIL = 2454;

	private static String[] row(String line)
	{
		return line.split("\t", -1);
	}

	// npcId combat hp maxHit style speed stab slash crush magic ranged weakness poison venom name [defence aggressive]
	private static Map<Integer, NpcStats> table()
	{
		final List<String[]> rows = new ArrayList<>();
		rows.add(row("1\t45\t17\t3\tMelee\t4\t10\t12\t14\t0\t5\tFire 50%\t1\t0\tTest forester\t30\tYes"));
		rows.add(row("2\t-\t-\t-\t-\t-\t-\t-\t-\t-\t-\t-\t0\t0\tBlank"));
		rows.add(row("bad row"));
		rows.add(row("x\t1\t1\t1\tx\t1\t1\t1\t1\t1\t1\t-\t0\t0\tBad id"));
		return NpcStats.table(rows);
	}

	private static List<String> texts(List<SplashOverlay.Row> rows)
	{
		return rows.stream().map(r -> r.text + (r.tag == null ? "" : " = " + r.tag)).collect(Collectors.toList());
	}

	@Test
	public void tableSkipsBadRowsAndReadsNewColumns()
	{
		final Map<Integer, NpcStats> t = table();
		assertEquals(2, t.size());
		final NpcStats f = t.get(1);
		assertEquals(45, f.combatLevel);
		assertEquals("3", f.maxHit);
		assertEquals("2.4s", f.speedText());
		assertEquals(30, f.defence);
		assertEquals("Yes", f.aggressive);
		assertEquals("Poison", CombatVitalsPanelOverlay.immunity(f));
		assertEquals("Fire 50%, Magic", CombatVitalsPanelOverlay.weakness(f));
	}

	@Test
	public void olderTableWithoutNewColumnsDegrades()
	{
		final NpcStats blank = table().get(2);
		assertNull(blank.maxHit);
		assertNull(blank.speedText());
		assertEquals(-1, blank.stab);
		assertEquals(-1, blank.defence);
		assertNull(blank.aggressive);
		assertNull(CombatVitalsPanelOverlay.immunity(blank));
		assertNull(CombatVitalsPanelOverlay.weakness(blank));
	}

	@Test
	public void unknownNpcGetsHealthOnly()
	{
		final List<SplashOverlay.Row> plain = CombatVitalsPanelOverlay.rows("Cow", null, "5/8 (63%)", 0.63,
			SplashOverlay.SAFE, null);
		assertEquals(3, plain.size());
		final List<SplashOverlay.Row> noBar = CombatVitalsPanelOverlay.rows("Cow", null, "?", -1, SplashOverlay.SAFE,
			table().get(2));
		assertEquals("divider only, no empty stat rows", 3, noBar.size());
	}

	@Test
	public void animatedMithrilArmourShowsItsWikiStats()
	{
		final NpcStats s = NpcStats.load().get(MITHRIL);
		assertEquals("Animated Mithril Armour", s.name);
		final List<String> card = texts(CombatVitalsPanelOverlay.rows(s.name, "Level " + s.combatLevel, "57/80 (70%)",
			0.7, SplashOverlay.SAFE, s));
		assertTrue(card.toString(), card.contains("Animated Mithril Armour = Level 92"));
		assertTrue(card.toString(), card.contains("Max hit = 10"));
		assertTrue(card.toString(), card.contains("Attack = Stab, 2.4s"));
		assertTrue(card.toString(), card.contains("Defence = Stab 50  Slash 25  Crush 19"));
		assertTrue(card.toString(), card.contains(" = Magic 400  Ranged 400"));
		assertTrue(card.toString(), card.contains("Weakness = Earth 30%, Crush"));
		assertTrue(card.toString(), card.contains("Defence level = 80"));
		assertTrue(card.toString(), card.contains("Aggressive = Yes"));
	}

	/** The regenerated table carries no wiki markup ([[link|text]] or {{template}}). */
	@Test
	public void bundledTableHasNoWikiMarkup()
	{
		for (NpcStats s : NpcStats.load().values())
		{
			final String text = s.name + " " + s.aggressive + " " + s.maxHit + " " + s.style;
			assertFalse(text, text.contains("[[") || text.contains("{{"));
		}
	}

	@Test
	public void afterTheKillTheCardDimsAndKeepsTheStats()
	{
		final NpcStats s = NpcStats.load().get(MITHRIL);
		final List<SplashOverlay.Row> rows = CombatVitalsPanelOverlay.likelyRows(s);
		final List<String> card = texts(rows);
		assertEquals("Likely next = Level 92", card.get(0));
		assertEquals("Animated Mithril Armour", card.get(1));
		assertTrue(card.contains("Max hit = 10"));
		assertTrue(card.contains("Weakness = Earth 30%, Crush"));
		assertTrue(card.contains("Hover for all stats"));
		assertFalse("no health: it is not being fought", card.toString().contains("/"));
	}

	@Test
	public void hoverShowsEveryStat()
	{
		final String tip = CombatVitalsPanelOverlay.tooltip(NpcStats.load().get(MITHRIL));
		assertTrue(tip, tip.startsWith("Animated Mithril Armour (level 92)</br>Hitpoints: 80"));
		assertTrue(tip, tip.contains("</br>Max hit: 10"));
		assertTrue(tip, tip.contains("</br>Attack: Stab, 2.4s"));
		assertTrue(tip, tip.contains("</br>Defence: Stab 50  Slash 25  Crush 19"));
		assertTrue(tip, tip.contains("</br>Magic 400  Ranged 400"));
		assertTrue(tip, tip.contains("</br>Weakness: Earth 30%, Crush"));
		final String full = CombatVitalsPanelOverlay.tooltip(table().get(1));
		assertTrue(full, full.contains("</br>Aggressive: Yes") && full.contains("</br>Defence level: 30"));
	}

	/** The cards as drawn, written to build/target-card for the PR. */
	@Test
	public void rendersTheCards() throws IOException
	{
		final NpcStats s = NpcStats.load().get(MITHRIL);
		draw("target-card.png", CombatVitalsPanelOverlay.rows(s.name, "Level 92", "57/80 (70%)", 0.7,
			new Color(0, 200, 83), s), new Color(0, 200, 83));
		draw("likely-next.png", CombatVitalsPanelOverlay.likelyRows(s), CombatVitalsPanelOverlay.LIKELY);
	}

	private static void draw(String name, List<SplashOverlay.Row> rows, Color accent) throws IOException
	{
		final BufferedImage image = new BufferedImage(280, 240, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		g.setColor(new Color(40, 40, 40));
		g.fillRect(0, 0, 280, 240);
		final Dimension size = SplashOverlay.card(g, rows, accent);
		g.dispose();
		assertTrue(size.width > 100 && size.height > 60);
		assertTrue(OUT.isDirectory() || OUT.mkdirs());
		assertTrue(ImageIO.write(image, "png", new File(OUT, name)));
		assertTrue(image.getRGB(2, 2) != new Color(40, 40, 40).getRGB());
	}
}
