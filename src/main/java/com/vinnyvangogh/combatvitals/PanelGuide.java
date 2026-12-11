package com.vinnyvangogh.combatvitals;

import java.util.*;

/**
 * The short guide at the top of each tab of the sidebar panel: what the tab
 * does, how to use it, and a walkthrough. SETUP.md's "Settings tabs
 * walkthroughs" section carries the same steps word for word.
 */
final class PanelGuide
{
	/** One guide page. */
	static final class Page
	{
		final String what;
		final String how;
		final List<String> walkthrough;

		Page(String what, String how, String... walkthrough)
		{
			this.what = what;
			this.how = how;
			this.walkthrough = Collections.unmodifiableList(Arrays.asList(walkthrough));
		}
	}

	private static final Map<String, Page> PAGES = new HashMap<>();

	static
	{
		for (String[] r : Tsv.rows("panel_guide.tsv"))
		{
			PAGES.put(r[0], new Page(r[1], r[2], Arrays.copyOfRange(r, 3, r.length)));
		}
	}

	static final Page PRESETS = PAGES.get("PRESETS");

	static Page of(PanelLayout.Tab tab)
	{
		return PAGES.getOrDefault(tab.name(), PAGES.get("LOOK"));
	}
}
