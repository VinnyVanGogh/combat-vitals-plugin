package com.vinnyvangogh.combatvitals;

import java.util.*;

/**
 * One-click setups for the sidebar panel. A preset only writes existing
 * config keys, the ones it lists and no others, as the text
 * {@code ConfigManager} stores them; everything else stays as the player set
 * it. Applying returns an {@link Undo} holding what those keys were, unset
 * ones included, so Undo puts back exactly that.
 */
final class Presets
{
	private static final Map<String, Map<String, String>> VALUES = new HashMap<>();
	private static final Map<String, String> SUMMARIES = new HashMap<>();

	static
	{
		for (String[] r : Tsv.rows("presets.tsv"))
		{
			SUMMARIES.put(r[0], r[1]);
			Map<String, String> v = new LinkedHashMap<>();
			for (int i = 2; i < r.length; i++)
			{
				int eq = r[i].indexOf('=');
				v.put(r[i].substring(0, eq), r[i].substring(eq + 1));
			}
			VALUES.put(r[0], Collections.unmodifiableMap(v));
		}
	}

	enum Preset
	{
		SKILLER("Skiller"), PVM("PvM"), MINIMAL("Minimal"), EVERYTHING("Everything");

		final String label;
		final String summary;

		Preset(String label)
		{
			this.label = label;
			this.summary = SUMMARIES.get(name());
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	/** The keys a preset writes and the text it writes, in the order the preview lists them. */
	static Map<String, String> values(Preset preset)
	{
		return VALUES.getOrDefault(preset == null ? "EVERYTHING" : preset.name(), VALUES.get("EVERYTHING"));
	}

	/**
	 * What applying would change: each key whose stored text differs, with
	 * the text now (null: unset) and the text it would get. RuneLite stores
	 * every default when the plugin loads ({@code setDefaultConfiguration}),
	 * so an unset key is rare.
	 */
	static Map<String, String[]> changes(Preset preset, ConfigStore store)
	{
		Map<String, String[]> out = new LinkedHashMap<>();
		for (Map.Entry<String, String> e : values(preset).entrySet())
		{
			String now = store.raw(e.getKey());
			if (!Objects.equals(now, e.getValue()))
			{
				out.put(e.getKey(), new String[]{now, e.getValue()});
			}
		}
		return out;
	}

	/** Writes the preset's keys and returns how to put them back. */
	static Undo apply(Preset preset, ConfigStore store)
	{
		Map<String, String> before = new LinkedHashMap<>();
		Map<String, String> values = values(preset);
		for (String key : values.keySet())
		{
			before.put(key, store.raw(key));
		}
		for (Map.Entry<String, String> e : values.entrySet())
		{
			store.setRaw(e.getKey(), e.getValue());
		}
		return new Undo(preset, before);
	}

	/** What a preset's keys held before it was applied; null values were unset. */
	static final class Undo
	{
		final Preset preset;
		private final Map<String, String> before;

		private Undo(Preset preset, Map<String, String> before)
		{
			this.preset = preset;
			this.before = Collections.unmodifiableMap(before);
		}

		Map<String, String> before()
		{
			return before;
		}

		void restore(ConfigStore store)
		{
			for (Map.Entry<String, String> e : before.entrySet())
			{
				store.setRaw(e.getKey(), e.getValue());
			}
		}
	}
}
