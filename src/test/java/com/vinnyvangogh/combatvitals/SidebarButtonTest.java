package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.PluginPanel;
import org.junit.Test;

public class SidebarButtonTest
{
	private final List<NavigationButton> added = new ArrayList<>();
	private final List<NavigationButton> removed = new ArrayList<>();
	private final PluginPanel panel = new PluginPanel(false)
	{
	};
	private final SidebarButton button = new SidebarButton(added::add, removed::add, "Tip",
		new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), panel);

	@Test
	public void sidebarPositionDefaultsToWhereTheIconSat()
	{
		final CombatVitalsConfig config = new CombatVitalsConfig()
		{
		};
		assertEquals(7, config.sidebarPosition());
		assertEquals(SidebarButton.DEFAULT_PRIORITY, config.sidebarPosition());
	}

	@Test
	public void changingThePositionSwapsTheButtonKeepingThePanel()
	{
		button.place(7);
		final NavigationButton first = button.button();
		assertEquals(7, first.getPriority());
		assertTrue(removed.isEmpty());

		button.place(-3);
		assertEquals(1, removed.size());
		assertSame(first, removed.get(0));
		assertEquals(2, added.size());
		final NavigationButton second = button.button();
		assertNotSame(first, second);
		assertEquals(-3, second.getPriority());
		assertSame(panel, second.getPanel());
		assertEquals("Tip", second.getTooltip());
	}

	@Test
	public void removeTakesTheButtonOffOnce()
	{
		button.place(7);
		button.remove();
		button.remove();
		assertEquals(1, removed.size());
	}
}
