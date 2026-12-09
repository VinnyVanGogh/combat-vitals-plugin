package com.vinnyvangogh.combatvitals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * The Gemstone Crab has the game's boss health bar. "Hide behind boss HP bar" is on by default and used to empty the
 * whole readout, so the pillar's Target health said "nothing to show yet" (Board, 2026-12-09). The pillars now read
 * a target that ignores that setting; only the overlay and panel stand down.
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
}
