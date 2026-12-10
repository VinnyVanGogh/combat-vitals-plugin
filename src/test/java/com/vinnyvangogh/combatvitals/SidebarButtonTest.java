package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

	@Test
	public void configChangeThenShutdownLeavesNoNavButton()
	{
		final Set<NavigationButton> toolbar = new HashSet<>();
		final SidebarButton nav = new SidebarButton(toolbar::add, toolbar::remove, "Tip",
			new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), panel);
		nav.place(7);
		assertEquals(1, toolbar.size());

		// onConfigChanged queues the move; shutDown removes the button before it runs.
		final Runnable queuedMove = () -> nav.place(-3);
		nav.remove();
		queuedMove.run();

		assertTrue(toolbar.isEmpty());
		assertNull(nav.button());
	}
}
