package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.function.Predicate;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class BuffChatTest
{
	private final BuffTimers timers = new BuffTimers();
	private final BuffChat chat = new BuffChat(timers);
	private Predicate<BuffTimer> shown = t -> true;
	private int realMagic = 70;
	private int boostedMagic = 75;
	private boolean masterCa;
	private boolean purgingStaff;

	private void say(String message)
	{
		chat.chat(message, realMagic, boostedMagic, masterCa, purgingStaff, shown);
	}

	@Test
	public void aFailedPickpocketStunsForFiveSeconds()
	{
		say("You fail to pick the man's pocket.");
		assertEquals(BuffChat.STUN_TICKS, timers.remaining(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void aHeroOrElfStunsForSixSeconds()
	{
		say("You fail to pick the hero's pocket.");
		assertEquals(BuffChat.LONG_STUN_TICKS, timers.remaining(BuffTimer.PICKPOCKET_STUN));

		timers.clear();
		say("You fail to pick the elf's pocket.");
		assertEquals(BuffChat.LONG_STUN_TICKS, timers.remaining(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void aFailureThatIsNotAPocketDoesNotStun()
	{
		say("You fail to pick the lock.");
		assertFalse(timers.isActive(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void aNecklaceOrShadowVeilSaveEndsTheStun()
	{
		say("You fail to pick the man's pocket.");
		say("Your dodgy necklace protects you.");
		assertFalse(timers.isActive(BuffTimer.PICKPOCKET_STUN));

		say("You fail to pick the man's pocket.");
		say("Your attempt to steal goes unnoticed.");
		assertFalse(timers.isActive(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void theStunIsNotStartedWhenItsTimerIsOff()
	{
		shown = t -> t != BuffTimer.PICKPOCKET_STUN;
		say("You fail to pick the man's pocket.");
		assertFalse(timers.isActive(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void buildingTheCannonStartsItAndBreakingItSwapsToRepair()
	{
		say(BuffChat.CANNON_BASE);
		assertEquals(BuffTimer.CANNON.fixedTicks(), timers.remaining(BuffTimer.CANNON));

		say(BuffChat.CANNON_BROKEN);
		assertFalse(timers.isActive(BuffTimer.CANNON));
		assertTrue(timers.isActive(BuffTimer.CANNON_REPAIR));

		say(BuffChat.CANNON_REPAIR);
		assertTrue(timers.isActive(BuffTimer.CANNON));
		assertFalse(timers.isActive(BuffTimer.CANNON_REPAIR));
	}

	@Test
	public void pickingUpOrLosingTheCannonEndsBothTimers()
	{
		say(BuffChat.CANNON_BASE);
		say(BuffChat.CANNON_PICKUP);
		assertTrue(timers.isEmpty());

		say(BuffChat.CANNON_BASE);
		say(BuffChat.CANNON_BROKEN);
		say(BuffChat.CANNON_DESTROYED);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void prayerEnhanceStartsOnDrinkingAndEndsOnItsWornOffLine()
	{
		say("You drink some of your prayer enhance (3) potion.");
		assertTrue(timers.isActive(BuffTimer.PRAYER_ENHANCE));

		say(BuffChat.PRAYER_ENHANCE_EXPIRED);
		assertFalse(timers.isActive(BuffTimer.PRAYER_ENHANCE));
	}

	@Test
	public void aDifferentPotionDoesNotStartPrayerEnhance()
	{
		say("You drink some of your stamina potion.");
		assertFalse(timers.isActive(BuffTimer.PRAYER_ENHANCE));
	}

	@Test
	public void staffOfTheDeadStartsAndFades()
	{
		say("Spirits of deceased evildoers offer you their protection.");
		assertTrue(timers.isActive(BuffTimer.STAFF_OF_THE_DEAD));

		say("Your protection fades away.");
		assertFalse(timers.isActive(BuffTimer.STAFF_OF_THE_DEAD));
	}

	@Test
	public void keepingAStaffOfTheDeadKeepsTheProtection()
	{
		for (int staff : new int[]{ItemID.SOTD, ItemID.BR_SOTD, ItemID.TOXIC_SOTD, ItemID.TOXIC_SOTD_CHARGED,
			ItemID.TOXIC_SOTD_CHARGED_DEADMAN, ItemID.STAFF_OF_LIGHT, ItemID.STAFF_OF_BALANCE})
		{
			say("Spirits of deceased evildoers offer you their protection.");
			chat.weapon(staff);
			assertTrue("staff " + staff, timers.isActive(BuffTimer.STAFF_OF_THE_DEAD));
		}
	}

	@Test
	public void unwieldingTheStaffEndsTheProtection()
	{
		say("Spirits of deceased evildoers offer you their protection.");
		chat.weapon(ItemID.ABYSSAL_WHIP);
		assertFalse(timers.isActive(BuffTimer.STAFF_OF_THE_DEAD));

		say("Spirits of deceased evildoers offer you their protection.");
		chat.weapon(-1);
		assertFalse(timers.isActive(BuffTimer.STAFF_OF_THE_DEAD));
	}

	@Test
	public void aWeaponChangeLeavesOtherTimersAlone()
	{
		say("You fail to pick the man's pocket.");
		chat.weapon(-1);
		assertTrue(timers.isActive(BuffTimer.PICKPOCKET_STUN));
	}

	@Test
	public void shadowVeilAndWardLastARealMagicLevelInTicks()
	{
		say("Your thieving abilities have been enhanced.");
		assertEquals(70, timers.remaining(BuffTimer.SHADOW_VEIL));

		say("Your defence against Arceuus magic has been strengthened.");
		assertEquals(70, timers.remaining(BuffTimer.WARD_OF_ARCEUUS));
	}

	@Test
	public void markOfDarknessIsThreeTicksPerLevelAndFiveTimesThatWithAPurgingStaff()
	{
		say("You have placed a Mark of Darkness upon yourself.");
		assertEquals(210, timers.remaining(BuffTimer.MARK_OF_DARKNESS));

		purgingStaff = true;
		say("You have placed a Mark of Darkness upon yourself.");
		assertEquals(1050, timers.remaining(BuffTimer.MARK_OF_DARKNESS));
	}

	@Test
	public void aThrallLastsTheBoostedLevelAndDoublesWithTheMasterTier()
	{
		say("You resurrect a greater ghostly thrall.");
		assertEquals(75, timers.remaining(BuffTimer.RESURRECT_THRALL));

		masterCa = true;
		say("You resurrect a greater ghostly thrall.");
		assertEquals(150, timers.remaining(BuffTimer.RESURRECT_THRALL));
	}

	@Test
	public void theFixedLengthPotionsStartFromTheirLines()
	{
		say(BuffChat.SILK_DRESSING);
		say(BuffChat.BLESSED_CRYSTAL_SCARAB);
		say(BuffChat.LIQUID_ADRENALINE);
		assertEquals(BuffTimer.SILK_DRESSING.fixedTicks(), timers.remaining(BuffTimer.SILK_DRESSING));
		assertEquals(BuffTimer.BLESSED_CRYSTAL_SCARAB.fixedTicks(), timers.remaining(BuffTimer.BLESSED_CRYSTAL_SCARAB));
		assertEquals(BuffTimer.LIQUID_ADRENALINE.fixedTicks(), timers.remaining(BuffTimer.LIQUID_ADRENALINE));
	}

	@Test
	public void everyTimerStaysOffWhenSwitchedOff()
	{
		shown = t -> false;
		say(BuffChat.CANNON_BASE);
		say("Spirits of deceased evildoers offer you their protection.");
		say("Your thieving abilities have been enhanced.");
		say(BuffChat.SILK_DRESSING);
		assertTrue(timers.isEmpty());
	}

	@Test
	public void unrelatedAndEmptyLinesDoNothing()
	{
		say("");
		say("You catch some shrimps.");
		chat.chat(null, 1, 1, false, false, shown);
		assertTrue(timers.isEmpty());
	}
}
