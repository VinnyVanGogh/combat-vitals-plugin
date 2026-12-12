package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * The Plugin Hub's own source checks, run here first so a flagged line never
 * reaches a Hub PR. Each rule is something the Hub's bot has refused.
 */
public class HubRulesTest
{
	private static final Path MAIN = Paths.get("src/main/java");
	/** Calibrated against Plugin Hub review bot (204k on #20149 vs 178,162 raw chars/4); matches tools/tokens.py. */
	private static final double CALIBRATION = 204_000.0 / 178_162.0;
	/** Stay under the Plugin Hub's 200k-token review limit (raised from 190k by the Board 2026-12-10; a split task follows). */
	private static final int MAX_ESTIMATED_TOKENS = 195_000;

	/** "Use of javax.sound, use net.runelite.client.audio.AudioPlayer instead" (plugin-hub #20795). */
	@Test
	public void noJavaxSoundInThePlugin() throws IOException
	{
		assertEquals("lines naming javax.sound", new ArrayList<String>(), linesContaining("javax.sound"));
	}

	/** Keep main Java source under 195k estimated tokens (Hub bot refuses at 200k; Board 2026-12-10). */
	@Test
	public void mainSourceUnderTokenLimit() throws IOException
	{
		assertTrue("run from the project root: " + MAIN.toAbsolutePath(), Files.isDirectory(MAIN));
		final List<Path> sources;
		try (Stream<Path> walk = Files.walk(MAIN))
		{
			sources = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
		}
		assertTrue("no sources found", sources.size() > 10);
		double raw = 0;
		for (Path source : sources)
		{
			final String text = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
			raw += strippedLength(text) / 4.0;
		}
		final long estimate = Math.round(raw * CALIBRATION);
		assertTrue(
			"estimated main source tokens " + estimate + " must stay under " + MAX_ESTIMATED_TOKENS
				+ " (run python3 tools/tokens.py --top 20)",
			estimate < MAX_ESTIMATED_TOKENS);
	}

	/** Mirrors {@code strip} in {@code tools/tokens.py}: drops comments, collapses whitespace outside literals. */
	static int strippedLength(String src)
	{
		int len = 0;
		boolean pendingSpace = false;
		final int n = src.length();
		int i = 0;
		while (i < n)
		{
			final char c = src.charAt(i);
			if (src.startsWith("//", i))
			{
				final int j = src.indexOf('\n', i);
				i = j < 0 ? n : j;
				pendingSpace = true;
				continue;
			}
			if (src.startsWith("/*", i))
			{
				final int j = src.indexOf("*/", i + 2);
				i = j < 0 ? n : j + 2;
				pendingSpace = true;
				continue;
			}
			if (Character.isWhitespace(c))
			{
				pendingSpace = true;
				i++;
				continue;
			}
			if (pendingSpace && len > 0)
			{
				len++;
			}
			pendingSpace = false;
			if (src.startsWith("\"\"\"", i))
			{
				final int j = src.indexOf("\"\"\"", i + 3);
				final int end = j < 0 ? n : j + 3;
				len += end - i;
				i = end;
				continue;
			}
			if (c == '"' || c == '\'')
			{
				int j = i + 1;
				while (j < n && src.charAt(j) != c)
				{
					j += src.charAt(j) == '\\' ? 2 : 1;
				}
				final int end = Math.min(j + 1, n);
				len += end - i;
				i = end;
				continue;
			}
			len++;
			i++;
		}
		return len;
	}

	private static List<String> linesContaining(String needle) throws IOException
	{
		assertTrue("run from the project root: " + MAIN.toAbsolutePath(), Files.isDirectory(MAIN));
		final List<Path> sources;
		try (Stream<Path> walk = Files.walk(MAIN))
		{
			sources = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
		}
		assertTrue("no sources found", sources.size() > 10);
		final List<String> hits = new ArrayList<>();
		for (Path source : sources)
		{
			final List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
			for (int i = 0; i < lines.size(); i++)
			{
				if (lines.get(i).contains(needle))
				{
					hits.add(MAIN.relativize(source) + ":" + (i + 1) + ": " + lines.get(i).trim());
				}
			}
		}
		return hits;
	}
}
