package com.vinnyvangogh.combatvitals;

import java.util.*;
import lombok.AllArgsConstructor;

/**
 * The first-run tour of the sidebar: seven short steps, one per place a new
 * user needs to know about, from {@code walkthrough.tsv}. It shows once after
 * install, and again only when {@link #REVISION} is raised because the tour
 * itself changed; Skip and Done both count as seen. "Show guides" and the "?"
 * link on Live and Overlays replay it. Pure: what is said and when it is due.
 */
final class Walkthrough
{
	private Walkthrough()
	{
	}

	/** Hidden setting: the revision of the tour the user has been through or skipped. */
	static final String SEEN_KEY = "sidebarTourSeen";

	/** Raise when the tour changes enough that everyone should see it again. */
	static final int REVISION = 1;

	/** One step: the tab it points at (null to stay where it is), a title and a short text. */
	@AllArgsConstructor
	static final class Step
	{
		final VitalsSidePanel.Main tab;
		final String title;
		final String text;
	}

	static final List<Step> STEPS;

	static
	{
		List<Step> steps = new ArrayList<>();
		for (String[] r : Tsv.rows("walkthrough.tsv"))
		{
			steps.add(new Step("-".equals(r[0]) ? null : VitalsSidePanel.Main.valueOf(r[0]), r[1], r[2]));
		}
		STEPS = Collections.unmodifiableList(steps);
	}

	/** Whether the tour has not yet been seen at this revision; {@code seen} is null while unset. */
	static boolean due(Integer seen)
	{
		return seen == null || seen < REVISION;
	}

	/** The index of the step for a tab, or 0 when no step points at it. */
	static int stepFor(VitalsSidePanel.Main tab)
	{
		for (int i = 0; i < STEPS.size(); i++)
		{
			if (STEPS.get(i).tab == tab)
			{
				return i;
			}
		}
		return 0;
	}
}
