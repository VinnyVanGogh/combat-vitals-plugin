package com.vinnyvangogh.combatvitals;

import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import net.runelite.client.ui.NavigationButton;

/**
 * The plugin's sidebar button. The sidebar sorts buttons by priority, so a
 * new position means taking the button off and putting a rebuilt one on, with
 * the same panel and icon.
 */
final class SidebarButton
{
	/** Where the button sat before it was configurable. */
	static final int DEFAULT_PRIORITY = 7;

	private final Consumer<NavigationButton> add;
	private final Consumer<NavigationButton> remove;
	private final String tooltip;
	private final BufferedImage icon;
	private final net.runelite.client.ui.PluginPanel panel;
	private NavigationButton button;
	/** Set by remove(): a move queued before shutDown must not put the button back. */
	private boolean closed;

	SidebarButton(Consumer<NavigationButton> add, Consumer<NavigationButton> remove, String tooltip,
		BufferedImage icon, net.runelite.client.ui.PluginPanel panel)
	{
		this.add = add;
		this.remove = remove;
		this.tooltip = tooltip;
		this.icon = icon;
		this.panel = panel;
	}

	/**
	 * Puts the button on the sidebar at this priority, replacing the one already
	 * there. Does nothing once remove() has run.
	 */
	synchronized void place(int priority)
	{
		if (closed)
		{
			return;
		}
		detach();
		button = NavigationButton.builder()
			.tooltip(tooltip)
			.icon(icon)
			.priority(priority)
			.panel(panel)
			.build();
		add.accept(button);
	}

	/** Takes the button off the sidebar for good; later place() calls do nothing. */
	synchronized void remove()
	{
		closed = true;
		detach();
	}

	private void detach()
	{
		if (button != null)
		{
			remove.accept(button);
			button = null;
		}
	}

	synchronized NavigationButton button()
	{
		return button;
	}
}
