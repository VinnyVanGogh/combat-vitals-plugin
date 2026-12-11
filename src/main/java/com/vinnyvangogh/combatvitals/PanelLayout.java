package com.vinnyvangogh.combatvitals;

import java.util.*;
import lombok.AllArgsConstructor;

/**
 * Where every setting lives: which tab of the sidebar panel, under which
 * heading, in what order (the panel moves a {@link Group#more} group to the
 * bottom of its tab, behind "More settings"). RuneLite's settings list follows the same table:
 * each tab is one config section with the same settings in the same order
 * (PanelLayoutTest), so the panel and the list never disagree about where
 * something is. Only keyNames appear here; names, descriptions, types and
 * ranges come from the config interface itself, through RuneLite's
 * {@code ConfigDescriptor}.
 */
final class PanelLayout
{
	/** The panel's tabs, each the twin of one config section. */
	@AllArgsConstructor
	enum Tab
	{
		COMBAT("Combat", CombatVitalsConfig.displaySection, "combatVitals"),
		TARGETS("Targets", CombatVitalsConfig.targetSection, null),
		SKILLING("Skilling", CombatVitalsConfig.skillingSection, "skillingVitals"),
		ALERTS("Alerts", CombatVitalsConfig.alertsSection, null),
		LOOK("Look", CombatVitalsConfig.pillarsSection, null);

		final String label;
		final String section;
		/** The half's master switch shown at the top of the tab, or null. */
		final String master;
	}

	/** A heading in a tab and the settings under it. */
	static final class Group
	{
		final String title;
		final List<String> keys;
		/** Seldom changed: the panel keeps it behind its tab's "More settings". */
		final boolean more;

		Group(boolean more, String title, String... keys)
		{
			this.title = title;
			this.keys = Collections.unmodifiableList(Arrays.asList(keys));
			this.more = more;
		}
	}

	/** One activity alert's settings: a row in the Alerts tab. */
	@AllArgsConstructor
	static final class AlertRow
	{
		final ActivityAlerts.Type type;
		final String label;
		final String toggle;
		final String sound;
		final String volume;
		final String repeat;
		/** A setting only this alert has (its delay, cap or threshold), or null. */
		final String extra;
	}

	static final String SOUND_SHARED = "alertSoundShared";

	/** The one sound for every alert, shown while {@link #SOUND_SHARED} is on. */
	static final Group SHARED_SOUND = new Group(false, "Sound for every alert", SOUND_SHARED, "alertSoundAll",
		"alertVolumeAll", "alertRepeatAll");

	/** Silencing every alert, at the top of the Alerts tab; last in RuneLite's list. */
	static final Group MUTING = new Group(false, "Muting", "alertMuteSounds", "alertFollowNotificationVolume");

	static final Group REPEATS = new Group(false, "Repeats", "repeatEverySeconds", "repeatMaxMinutes");

	static final List<AlertRow> ALERTS;
	private static final Map<Tab, List<Group>> GROUPS = new EnumMap<>(Tab.class);

	/** In the settings list only: the panel says where to find them. */
	static final List<String> ADVANCED = Collections.unmodifiableList(Arrays.asList(
		"opponentTimeout", "hideWhenHpHud", "hideWhenStockEnabled", "showUpdateNotes", "replayUpdateNotes",
		"sidebarPosition"));

	static
	{
		List<AlertRow> alerts = new ArrayList<>();
		for (String[] r : Tsv.rows("panel_layout.tsv"))
		{
			if ("ALERT".equals(r[0]))
			{
				String s = r[3];
				alerts.add(new AlertRow(ActivityAlerts.Type.valueOf(r[1]), r[2], r[4],
					"sound" + s, "volume" + s, "repeat" + s, r[5].isEmpty() ? null : r[5]));
			}
			else if ("GROUP".equals(r[0]))
			{
				GROUPS.computeIfAbsent(Tab.valueOf(r[1]), k -> new ArrayList<>())
					.add(new Group("1".equals(r[2]), r[3], r[4].split(",")));
			}
		}
		ALERTS = Collections.unmodifiableList(alerts);
	}

	/** The headings and settings of a tab other than Alerts, which is drawn from {@link #ALERTS}. */
	static List<Group> groups(Tab tab)
	{
		return GROUPS.getOrDefault(tab, Collections.emptyList());
	}

	/**
	 * A tab's settings in the order RuneLite's list shows them in its section.
	 * Alerts: each alert's switch (and its own delay, cap or threshold), then
	 * the shared sound, the repeat timing, then each alert's own sound.
	 */
	static List<String> listOrder(Tab tab)
	{
		List<String> out = new ArrayList<>();
		if (tab != Tab.ALERTS)
		{
			for (Group g : groups(tab))
			{
				out.addAll(g.keys);
			}
			return out;
		}
		for (AlertRow r : ALERTS)
		{
			out.add(r.toggle);
			if (r.extra != null)
			{
				out.add(r.extra);
			}
		}
		out.addAll(SHARED_SOUND.keys);
		out.addAll(REPEATS.keys);
		for (AlertRow r : ALERTS)
		{
			out.addAll(Arrays.asList(r.sound, r.volume, r.repeat));
		}
		out.addAll(MUTING.keys);
		return out;
	}
}
