package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Before;
import org.junit.Test;

public class MadeItemsTest
{
	private static final int UNCUT = 1, SAPPHIRE = 2, EMERALD = 3, UNCUT_EM = 4, CRUSHED = 5, KNIFE = 6;

	private MadeItems made;
	private SkillingSession session;

	@Before
	public void setUp()
	{
		made = new MadeItems();
		session = new SkillingSession();
	}

	private static Map<Integer, Integer> inv(int... idAndQuantity)
	{
		final Map<Integer, Integer> map = new HashMap<>();
		for (int i = 0; i < idAndQuantity.length; i += 2)
		{
			map.put(idAndQuantity[i], idAndQuantity[i + 1]);
		}
		return map;
	}

	@Test
	public void aCutGemCountsOnce()
	{
		made.action(Skill.CRAFTING, 10);
		assertEquals(Collections.singletonMap(SAPPHIRE, 1),
			made.observe(inv(UNCUT, 5, KNIFE, 1), inv(UNCUT, 4, SAPPHIRE, 1, KNIFE, 1), 10));
		// The same change seen again counts nothing: the action is spent.
		assertTrue(made.observe(inv(UNCUT, 4, SAPPHIRE, 1), inv(UNCUT, 4, SAPPHIRE, 1), 11).isEmpty());
	}

	@Test
	public void aFailedActionWithNoProductCountsNothing()
	{
		made.action(Skill.MAGIC, 10);
		assertTrue(made.observe(inv(UNCUT, 5), inv(UNCUT, 5), 10).isEmpty());
		assertTrue(made.observe(inv(UNCUT, 5), inv(UNCUT, 5), 11).isEmpty());
	}

	@Test
	public void aProductOneTickAfterTheExperienceStillCounts()
	{
		made.action(Skill.HERBLORE, 10);
		assertTrue(made.observe(inv(UNCUT, 5, KNIFE, 1), inv(UNCUT, 4, KNIFE, 1), 10).isEmpty());
		assertEquals(Collections.singletonMap(SAPPHIRE, 1),
			made.observe(inv(UNCUT, 4, KNIFE, 1), inv(UNCUT, 4, SAPPHIRE, 1, KNIFE, 1), 11));
	}

	@Test
	public void aProductTooLateCountsNothing()
	{
		made.action(Skill.HERBLORE, 10);
		made.observe(inv(UNCUT, 5), inv(UNCUT, 4), 10);
		assertTrue(made.observe(inv(UNCUT, 4), inv(UNCUT, 4, SAPPHIRE, 1), 13).isEmpty());
	}

	@Test
	public void withdrawingPickingUpOrDepositingCountsNothing()
	{
		// No experience action at all: a bank withdrawal, a pickup, a group-storage withdrawal.
		assertTrue(made.observe(inv(KNIFE, 1), inv(KNIFE, 1, SAPPHIRE, 14), 10).isEmpty());
		// An action's window open, but the only change is items arriving: nothing was used up.
		made.action(Skill.CRAFTING, 20);
		assertTrue(made.observe(inv(KNIFE, 1), inv(KNIFE, 1, SAPPHIRE, 14), 20).isEmpty());
		// A deposit shows only a loss.
		assertTrue(made.observe(inv(SAPPHIRE, 14), inv(), 21).isEmpty());
	}

	@Test
	public void theBankOpeningDropsTheWaitingAction()
	{
		made.action(Skill.CRAFTING, 10);
		made.disarm();
		assertTrue(made.observe(inv(UNCUT, 1), inv(SAPPHIRE, 1), 10).isEmpty());
	}

	@Test
	public void everyProductOfOneActionCountsOnceByItsRise()
	{
		made.action(Skill.CRAFTING, 10);
		final Map<Integer, Integer> products = made.observe(inv(UNCUT, 3), inv(SAPPHIRE, 1, CRUSHED, 2), 10);
		assertEquals(2, products.size());
		assertEquals(Integer.valueOf(1), products.get(SAPPHIRE));
		assertEquals(Integer.valueOf(2), products.get(CRUSHED));
	}

	@Test
	public void switchingItemKeepsSeparateCountsAndTheLabelFollowsTheCurrentOne()
	{
		session.made(Skill.CRAFTING, "Sapphire", 104);
		session.made(Skill.CRAFTING, "Emerald", 1);
		assertEquals("1 emerald cut", session.madeLabel(Skill.CRAFTING));
		assertEquals(Arrays.asList("104 sapphires", "1 emerald"), session.madeAll(Skill.CRAFTING));
		session.made(Skill.CRAFTING, "Sapphire", 1);
		assertEquals("105 sapphires cut", session.madeLabel(Skill.CRAFTING));
		assertEquals(105, session.madeCount(Skill.CRAFTING));
		assertEquals(Arrays.asList("105 sapphires", "1 emerald"), session.madeAll(Skill.CRAFTING));
	}

	@Test
	public void resetAndLogoutClearTheCounts()
	{
		session.made(Skill.FLETCHING, "Maple longbow (u)", 45);
		session.reset();
		assertNull(session.madeLabel(Skill.FLETCHING));
		assertEquals(-1, session.madeCount(Skill.FLETCHING));
		session.made(Skill.FLETCHING, "Maple longbow (u)", 2);
		session.clear();
		assertNull(session.madeLabel(Skill.FLETCHING));
		assertTrue(session.madeAll(Skill.FLETCHING).isEmpty());
	}

	@Test
	public void highAlchemyCountsNoCoins()
	{
		final int coins = net.runelite.api.gameval.ItemID.COINS, nature = 7, staff = 8;
		made.action(Skill.MAGIC, 10);
		assertTrue(made.observe(inv(nature, 5, staff, 1), inv(nature, 4, coins, 54_000), 10).isEmpty());
		assertTrue(made.observe(inv(nature, 4, coins, 54_000), inv(nature, 4, coins, 54_000), 11).isEmpty());
	}

	@Test
	public void aPotionSipDuringAgilityCountsNothing()
	{
		made.action(Skill.AGILITY, 10);
		assertNull(made.skill());
		assertTrue(made.observe(inv(UNCUT, 1), inv(UNCUT, 1, SAPPHIRE, 1), 10).isEmpty());
		made.action(Skill.HERBLORE, 20);
		made.action(Skill.AGILITY, 21);
		assertNull(made.skill());
		assertTrue(made.observe(inv(UNCUT, 1), inv(SAPPHIRE, 1), 21).isEmpty());
	}

	@Test
	public void magicKeepsOnlyPlanksBarsAndJewellery()
	{
		assertTrue(MadeItems.keeps(Skill.MAGIC, "Oak plank"));
		assertTrue(MadeItems.keeps(Skill.MAGIC, "Gold bar"));
		assertTrue(MadeItems.keeps(Skill.MAGIC, "Amulet of strength"));
		assertTrue(MadeItems.keeps(Skill.MAGIC, "Ruby bolts (e)"));
		assertTrue(!MadeItems.keeps(Skill.MAGIC, "Rune scimitar"));
		assertTrue(MadeItems.keeps(Skill.HERBLORE, "Prayer potion(3)"));
	}

	@Test
	public void labelsReadLikeTheBoardsExamples()
	{
		assertEquals("104 sapphires cut", MadeItems.label(Skill.CRAFTING, "Sapphire", 104));
		assertEquals("45 maple longbows (u) fletched", MadeItems.label(Skill.FLETCHING, "Maple longbow (u)", 45));
		assertEquals("1 maple longbow (u) fletched", MadeItems.label(Skill.FLETCHING, "Maple longbow (u)", 1));
		assertEquals("30 shrimps cooked", MadeItems.label(Skill.COOKING, "Shrimps", 30));
		assertEquals("5 gold rings crafted", MadeItems.label(Skill.CRAFTING, "Gold ring", 5));
	}

	@Test
	public void theBadgeNamesTheItemAndKeepsTheTime()
	{
		final XpProgress xp = XpProgress.of(1_000_000);
		assertEquals("104 sapphires cut in 3m", SessionRow.cells(Skill.CRAFTING, 104, 180_000, 5_000, 600, xp,
			true, true, false, "104 sapphires cut").get(0).getText());
		assertEquals("104 crafted in 3m", SessionRow.cells(Skill.CRAFTING, 104, 180_000, 5_000, 600, xp,
			true, true, false).get(0).getText());
		assertEquals("104 sapphires cut", SessionRow.compactCells(Skill.CRAFTING, 104, 5_000, true, true,
			"104 sapphires cut").get(0).getText());
	}

	private static SkillingReadout readout(String number, String tooltip)
	{
		return SkillingReadout.builder().inventoryFill(0.5).inventoryFree(14).containerCount(InventoryCount.FREE)
			.madeNumber(number).madeTooltip(tooltip).build();
	}

	private static CombatVitalsConfig mode(PillarTextMode mode)
	{
		return new CombatVitalsConfig()
		{
			@Override
			public PillarTextMode pillarText()
			{
				return mode;
			}

			@Override
			public Color pillarContainerColour()
			{
				return Color.GRAY;
			}
		};
	}

	@Test
	public void theMadeCountReplacesTheInventoryTextWhileMaking()
	{
		final Pillar p = InventoryPillar.of(readout("104", "Made this session</br>104 sapphires"),
			mode(PillarTextMode.MADE), null);
		assertEquals("104", p.getNumber());
		assertEquals("Made this session</br>104 sapphires", p.getTooltip());
		assertEquals(0.5, p.getFraction(), 1e-9);
	}

	@Test
	public void inventoryFreeAndNothingMadeRenderTodaysText()
	{
		final String today = PillarText.inventoryTooltip(14, InventoryCount.FREE, Collections.emptyList(), null);
		final Pillar optedOut = InventoryPillar.of(readout("104", "x"), mode(PillarTextMode.INVENTORY), null);
		assertEquals("14", optedOut.getNumber());
		assertEquals(today, optedOut.getTooltip());
		final Pillar idle = InventoryPillar.of(readout(null, null), mode(PillarTextMode.MADE), null);
		assertEquals("14", idle.getNumber());
		assertEquals(today, idle.getTooltip());
		assertEquals(PillarTextMode.MADE, new CombatVitalsConfig() { }.pillarText());
	}
}
