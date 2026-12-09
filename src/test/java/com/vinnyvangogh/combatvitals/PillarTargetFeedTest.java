package com.vinnyvangogh.combatvitals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * The Gemstone Crab has the game's boss health bar. "Hide behind boss HP bar" is on by default and used to empty the
 * whole readout, so the pillar's Target health said "nothing to show yet" (Board, 2026-12-09). The pillars now read
 * a target that ignores that setting, and bosses on the HP HUD also fall back to the HUD varbits when the NPC's own
 * health ratio/scale is missing; only the overlay and panel stand down behind the HUD.
 */
public class PillarTargetFeedTest
{
	private static String plugin() throws IOException
	{
		return new String(Files.readAllBytes(
			Paths.get("src/main/java/com/vinnyvangogh/combatvitals/CombatVitalsPlugin.java")), StandardCharsets.UTF_8);
	}

	@Test
	public void pillarsReadATargetThatIgnoresTheHudHide() throws IOException
	{
		final String code = plugin();
		assertTrue(code.contains("pillarTarget = VitalsHalves.combat(config) ? buildReadout(false) : null;"));
		assertTrue(code.contains("pillarController.tick(pillarTarget,"));
		assertTrue(code.contains("honourHudHide && config.hideWhenHpHud() && onHud"));
	}

	@Test
	public void overlayAndPanelStillStandDownBehindTheHud() throws IOException
	{
		assertTrue(plugin().contains("readout = VitalsHalves.combat(config) ? buildReadout() : null;"));
		assertTrue(plugin().contains("return buildReadout(true);"));
	}

	@Test
	public void bossHudVarbitsFillInWhenNpcRatioIsMissing()
	{
		// Normal NPC with ratio/scale keeps its own bar.
		assertArrayEquals(new int[] {25, 30, -1, -1}, CombatVitalsPlugin.targetBar(25, 30, true, 4000, 5000));
		// Boss on the HP HUD with missing overhead ratio/scale falls back to HUD varbits.
		assertArrayEquals(new int[] {3200, 5000, 3200, 5000}, CombatVitalsPlugin.targetBar(-1, -1, true, 3200, 5000));
		assertArrayEquals(new int[] {0, 5000, 0, 5000}, CombatVitalsPlugin.targetBar(-1, 30, true, 0, 5000));
		// Despawned/non-HUD actors or empty HUD varbits still return null (never PvP fallback).
		assertNull(CombatVitalsPlugin.targetBar(-1, 30, false, 3200, 5000));
		assertNull(CombatVitalsPlugin.targetBar(-1, -1, true, 0, 0));
	}
}
