package com.vinnyvangogh.combatvitals;

import java.awt.image.BufferedImage;
import net.runelite.client.util.ImageUtil;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class SidebarIconTest
{
	@Test
	public void iconResourceLoads()
	{
		final BufferedImage raw = ImageUtil.loadImageResource(VitalsSidePanel.class, "icon.png");
		assertNotNull(raw);
		assertEquals(48, raw.getWidth());
		assertEquals(48, raw.getHeight());
	}

	@Test
	public void sidebarIconIsSixteenBySixteen()
	{
		final BufferedImage icon = VitalsSidePanel.icon();
		assertNotNull(icon);
		assertEquals(16, icon.getWidth());
		assertEquals(16, icon.getHeight());
	}
}
