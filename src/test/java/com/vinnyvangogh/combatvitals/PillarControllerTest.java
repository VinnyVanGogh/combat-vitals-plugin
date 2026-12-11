package com.vinnyvangogh.combatvitals;

import java.awt.image.BufferedImage;
import net.runelite.api.Skill;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.SkillIconManager;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import org.junit.Test;

/** PillarController icon mapping: SPEC uses the special-attack orb icon (falling back to Attack), AMMO keeps Ranged. */
public class PillarControllerTest
{
	private static final SkillIconManager ICONS = new SkillIconManager();

	@Test
	public void specDoesNotUseRangedIconAndAmmoKeepsRanged()
	{
		final PillarController controller = new PillarController(null, null, null, ICONS, null, null, null, null, null, null);
		final PillarValues.Settings settings = controller.settings();
		final BufferedImage ranged = ICONS.getSkillImage(Skill.RANGED, true);
		final BufferedImage attack = ICONS.getSkillImage(Skill.ATTACK, true);

		assertNotNull(ranged);
		assertNotNull(attack);
		assertSame(ranged, settings.icon(PillarSource.AMMO));
		assertNotSame("SPEC pillar must not show the Ranged skill icon", ranged, settings.icon(PillarSource.SPEC));
		assertSame("SPEC pillar falls back to Attack before the orb sprite loads", attack, settings.icon(PillarSource.SPEC));
	}

	@Test
	public void specUsesLoadedOrbSpriteOnceAvailable()
	{
		assertEquals(SpriteID.OrbIcon.SPECIAL, PillarController.SPEC_SPRITE_ID);
		final PillarController controller = new PillarController(null, null, null, ICONS, null, null, null, null, null, null);
		final BufferedImage loaded = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		controller.specIcon = loaded;

		final PillarValues.Settings settings = controller.settings();
		assertSame(loaded, settings.icon(PillarSource.SPEC));
		assertSame(ICONS.getSkillImage(Skill.RANGED, true), settings.icon(PillarSource.AMMO));
	}
}
