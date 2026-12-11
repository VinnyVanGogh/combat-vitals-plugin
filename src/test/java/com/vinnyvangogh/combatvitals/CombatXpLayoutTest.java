package com.vinnyvangogh.combatvitals;

import java.awt.Rectangle;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class CombatXpLayoutTest
{
	private static final int ASCENT = 12;
	private static final int DESCENT = 4;

	@Test
	public void boxIsCentredAndPaddedAroundItsContent()
	{
		final Rectangle box = CombatXpLayout.box(100, 50, 60, ASCENT + DESCENT);
		assertEquals(60 + SkillingBadgeRenderer.PAD_X * 2, box.width);
		assertEquals(ASCENT + DESCENT + SkillingBadgeRenderer.PAD_Y * 2, box.height);
		assertEquals("centred on x", 100, box.x + box.width / 2);
		assertEquals("bottom sits on the given line", 50, box.y + box.height);
	}

	@Test
	public void aBarReadoutBelowIsClearedByTheGap()
	{
		// The readout's bar as drawBar makes it: text padded on every side.
		final Rectangle bar = new Rectangle(80, 200, 80, ASCENT + DESCENT + SkillingBadgeRenderer.PAD_Y * 2);
		final int bottom = CombatXpLayout.bottom(200 + SkillingBadgeRenderer.PAD_Y + ASCENT, DESCENT, bar, 0);
		final Rectangle box = CombatXpLayout.box(120, bottom, 70, ASCENT + DESCENT);
		assertFalse("does not overlap the readout", box.intersects(bar));
		assertEquals("sits the stack gap above it", bar.y - OverheadStack.GAP, box.y + box.height);
	}

	@Test
	public void aTextOnlyReadoutBelowIsNotOverlappedEither()
	{
		final int baseline = 300;
		final Rectangle text = new Rectangle(90, baseline - ASCENT, 60, ASCENT + DESCENT);
		final Rectangle box = CombatXpLayout.box(120, CombatXpLayout.bottom(baseline, DESCENT, text, 0), 70,
			ASCENT + DESCENT);
		assertFalse(box.intersects(text));
		assertTrue(box.y + box.height <= text.y);
	}

	@Test
	public void withNothingBelowItSitsAtTheReadoutsOwnPlace()
	{
		assertEquals(10 + DESCENT + SkillingBadgeRenderer.PAD_Y, CombatXpLayout.bottom(10, DESCENT, null, 0));
	}

	@Test
	public void theOffsetRaisesItAndNegativeLowersIt()
	{
		final int base = CombatXpLayout.bottom(10, DESCENT, null, 0);
		assertEquals(base - 20, CombatXpLayout.bottom(10, DESCENT, null, 20));
		assertEquals(base + 5, CombatXpLayout.bottom(10, DESCENT, null, -5));
	}

	@Test
	public void partsAreLaidOutLeftToRightWithAGapAndTheContentWidthSumsThem()
	{
		final int[] widths = {30, 20};
		assertEquals(30 + CombatXpLayout.PART_GAP + 20, CombatXpLayout.contentWidth(widths));
		assertEquals(0, CombatXpLayout.contentWidth(new int[0]));
		assertEquals(30, CombatXpLayout.contentWidth(new int[] {30}));
	}
}
