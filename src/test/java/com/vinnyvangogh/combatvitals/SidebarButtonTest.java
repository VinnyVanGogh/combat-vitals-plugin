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
	public void placeAddsTheButtonAtTheDefaultPriorityKeepingThePanel()
	{
		button.place();
		final NavigationButton first = button.button();
		assertEquals(SidebarButton.DEFAULT_PRIORITY, first.getPriority());
		assertSame(panel, first.getPanel());
		assertEquals("Tip", first.getTooltip());
		assertTrue(removed.isEmpty());

		button.place();
		assertEquals(1, removed.size());
		assertSame(first, removed.get(0));
		assertEquals(2, added.size());
		assertNotSame(first, button.button());
	}

	@Test
	public void noSidebarPositionSettingOrNavRebuildOnConfigChange() throws java.io.IOException
	{
		try (java.util.stream.Stream<java.nio.file.Path> walk = java.nio.file.Files.walk(java.nio.file.Paths.get("src/main/java")))
		{
			for (java.nio.file.Path file : walk.filter(p -> p.toString().endsWith(".java")).collect(java.util.stream.Collectors.toList()))
			{
				final String code = new String(java.nio.file.Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
				assertTrue(file + " brings back sidebarPosition", !code.contains("sidebarPosition"));
			}
		}
	}

	@Test
	public void removeTakesTheButtonOffOnce()
	{
		button.place();
		button.remove();
		button.remove();
		assertEquals(1, removed.size());
	}

	@Test
	public void placeAfterRemoveLeavesNoNavButton()
	{
		final Set<NavigationButton> toolbar = new HashSet<>();
		final SidebarButton nav = new SidebarButton(toolbar::add, toolbar::remove, "Tip",
			new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), panel);
		nav.place();
		assertEquals(1, toolbar.size());

		nav.remove();
		nav.place();

		assertTrue(toolbar.isEmpty());
		assertNull(nav.button());
	}
}
