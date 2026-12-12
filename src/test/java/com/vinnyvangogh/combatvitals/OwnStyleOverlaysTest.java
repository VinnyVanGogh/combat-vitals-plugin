package com.vinnyvangogh.combatvitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * Board rule (2026-12-10): no overlay uses RuneLite's stock panel look. Every
 * corner card is drawn by {@link SplashOverlay#card}, like the combat card.
 */
public class OwnStyleOverlaysTest
{
	private static final Path SOURCES = Paths.get("src/main/java");

	@Test
	public void noMainClassUsesTheStockPanelComponents() throws IOException
	{
		final List<String> offenders;
		try (Stream<Path> files = Files.walk(SOURCES))
		{
			offenders = files.filter(p -> p.toString().endsWith(".java"))
				.filter(p ->
				{
					final String code = read(p);
					return code.contains("overlay.components") || code.contains("OverlayPanel")
						|| code.matches("(?s).*\\b(PanelComponent|TitleComponent|LineComponent)\\b.*");
				})
				.map(p -> p.getFileName().toString())
				.collect(Collectors.toList());
		}
		assertTrue("stock panel look in " + offenders, offenders.isEmpty());
	}

	private static String read(Path p)
	{
		try
		{
			return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
		}
		catch (IOException e)
		{
			throw new IllegalStateException(e);
		}
	}

	@Test
	public void aggressionCardSaysHowToResetAfterExpiry()
	{
		final List<SplashOverlay.Row> rows = AggressionOverlay.rows("Not aggressive - cross the line to reset",
			"11 tiles to the line", true);
		assertEquals(3, rows.size());
		assertEquals("NPC aggression", rows.get(0).text);
		assertEquals("Not aggressive - cross the line to reset", rows.get(1).text);
		assertEquals("11 tiles to the line", rows.get(2).text);
	}

	@Test
	public void aggressionCardCountsDownWhileRunning()
	{
		final List<SplashOverlay.Row> rows = AggressionOverlay.rows("Aggressive for 9:54", null, false);
		assertEquals(2, rows.size());
		assertEquals("Aggressive for 9:54", rows.get(1).text);
	}
}
