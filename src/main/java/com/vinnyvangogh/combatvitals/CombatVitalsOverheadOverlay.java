package com.vinnyvangogh.combatvitals;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.Point;
import net.runelite.api.coords.*;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.*;

/**
 * Draws the readout over the target itself, which is the thing the stock
 * plugin cannot do, and the skilling badge over your head or the spot.
 */
@Slf4j
class CombatVitalsOverheadOverlay extends Overlay
{
	/** Space between the text and the edge of the bar behind it. */
	private static final int PAD_X = SkillingBadgeRenderer.PAD_X;
	private static final int PAD_Y = SkillingBadgeRenderer.PAD_Y;

	/** The game's default overhead chat colour. */
	private static final Color CHAT_COLOUR = Color.YELLOW;

	/**
	 * Height cleared when lifting the text above the game's own health bar.
	 * The bar's position is not exposed by the API, so this is a fixed clearance
	 * that puts the text above it; the offset setting fine-tunes from there.
	 */
	private static final int BAR_CLEARANCE = 34;

	/** Height above a tree, rock or stall's base the badge sits at with "Over the spot". */
	private static final int OBJECT_HEIGHT = 200;

	/** Local units from a tile's centre to the next tile's: an object's centre is half its extra size on. */
	private static final int HALF_TILE = Perspective.LOCAL_TILE_SIZE / 2;

	private final Client client;
	private final CombatVitalsPlugin plugin;
	private final CombatVitalsConfig config;
	private final SkillingBadgeRenderer badge;
	private final SkillIconManager skillIconManager;
	private final SpriteManager spriteManager;
	/** The badge's box this frame when it was drawn over the spot, else null. */
	private Rectangle spotBadgeBox;

	@Inject
	CombatVitalsOverheadOverlay(Client client, CombatVitalsPlugin plugin, CombatVitalsConfig config,
		SkillingBadgeRenderer badge, SkillIconManager skillIconManager, SpriteManager spriteManager)
	{
		this.spriteManager = spriteManager;
		this.skillIconManager = skillIconManager;
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		this.badge = badge;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// Rebuilt every frame and handed over whole: an actor missing from it
		// gets its chat line back from the plugin on the next client tick.
		Set<Actor> covered = new HashSet<>();
		spotBadgeBox = null;
		Rectangle overHead = null;
		try
		{
			if (!config.showOverhead())
			{
				return null;
			}

			CombatVitalsPlugin.Readout opponent = gated(plugin.getReadout());
			if (opponent != null && (opponent.isNpc() || config.overheadForPlayers()))
			{
				Rectangle box = draw(graphics, opponent);
				liftChat(graphics, opponent.getActor(), withIcons(graphics, opponent.getActor(), box), covered);
			}

			// Both sides in one visual language. Getting your own health from some
			// other plugin would render it in a different style beside your
			// opponent's, which is the main reason this belongs here.
			CombatVitalsPlugin.Readout self = gated(plugin.getSelfReadout());
			SkillingReadout skilling = plugin.getSkillingReadout();
			Rectangle selfBar;
			if (skilling != null && skilling.isHealthAbove())
			{
				// Pickpocketing: the badge keeps its place and your health sits
				// on top of it (Board, 2026-11-06), or in its own place when the
				// badge is not over your head.
				overHead = drawSkilling(graphics, skilling, null);
				selfBar = overHead != null ? drawAbove(graphics, self, overHead) : draw(graphics, self);
			}
			else
			{
				selfBar = draw(graphics, self);

				// Over your head the badge shares the anchor with your own bar and
				// stacks above it when both are up (hit while fishing). Over the
				// spot it covers nothing of yours.
				overHead = drawSkilling(graphics, skilling, selfBar);
			}

			// Your own overhead chat goes above whichever of the two is topmost,
			// once: the bar and the badge are one stack over one actor, so one
			// copy of the line, lifted clear of both, is all that is wanted.
			Rectangle stack = OverheadStack.union(selfBar, overHead);
			stack = withIcons(graphics, client.getLocalPlayer(), stack);
			stack =OverheadStack.union(stack, drawCombatXp(graphics, stack));
			liftChat(graphics, client.getLocalPlayer(), stack, covered);
			return null;
		}
		finally
		{
			plugin.setChatCovered(covered);
			// Where the badge is, over your head or over the spot, for its
			// right-click "Path to next spot". Fixed on screen is
			// SkillingBadgeOverlay's own bounds (CombatVitalsPlugin#onMenuOpened).
			plugin.setBadgeBounds(overHead != null ? overHead : spotBadgeBox);
		}
	}

	/**
	 * With "Only after damage" on, the readout of an actor that has not been
	 * hit in the game's health-bar window; otherwise the readout unchanged.
	 *
	 * @return the readout to draw, or null for nothing
	 */
	private CombatVitalsPlugin.Readout gated(CombatVitalsPlugin.Readout readout)
	{
		if (readout == null || !config.overheadOnlyAfterDamage() || plugin.tookDamageRecently(readout.getActor()))
		{
			return readout;
		}
		return null;
	}

	/**
	 * Records the actor as covered, chat or not, so a message posted next is
	 * taken off the game the moment it arrives, and draws the line the plugin
	 * is holding for it above the box.
	 *
	 * @param box what this overlay drew over the actor this frame, or null
	 *            when nothing was
	 */
	private void liftChat(Graphics2D graphics, Actor actor, Rectangle box, Set<Actor> covered)
	{
		if (actor != null && box != null)
		{
			covered.add(actor);
			drawHeldChat(graphics, actor, box);
		}
	}

	/**
	 * The skilling badge ({@link SkillingBadgeRenderer}) over the spot when
	 * that is asked for and the spot is on screen, otherwise over your head
	 * at the same anchor as your health bar, growing upward so its bottom
	 * stays clear of the bar. Fixed on screen is {@link SkillingBadgeOverlay}'s.
	 *
	 * @param below your own health bar's box when it is drawn this frame
	 * @return the badge's box when it was drawn over your head, else null
	 */
	private Rectangle drawSkilling(Graphics2D graphics, SkillingReadout readout, Rectangle below)
	{
		if (readout == null || !VitalsHalves.skillingBadge(config) || config.skillingPosition() == BadgePosition.FIXED)
		{
			return null;
		}

		Point spot = config.skillingPosition() == BadgePosition.OVER_SPOT ? spotAnchor(graphics, readout) : null;
		if (spot != null)
		{
			spotBadgeBox = badge.drawAt(graphics, readout, spot.getX(), spot.getY() - config.skillingOffset());
			return null;
		}

		Player self = client.getLocalPlayer();
		Point head = self == null ? null : onScreen(() -> self.getCanvasTextLocation(graphics, "", zOffset(self)));
		if (head == null)
		{
			return null;
		}

		// The bottom sits where the badge's own bottom always sat, clear of
		// the health bar below; the rows stack upward from there.
		int bottom = head.getY() + graphics.getFontMetrics().getDescent() + PAD_Y
			- OverheadStack.liftAbove(below) - config.skillingOffset();
		return badge.drawAt(graphics, readout, head.getX(), bottom);
	}

	/**
	 * The player's overhead prayer icon and skull, in the game's own sprites,
	 * drawn just above {@code box} (which hides the game's copy). Players only:
	 * the API exposes no overhead icon for an NPC.
	 *
	 * @return {@code box} grown to take in the icons, or {@code box} itself when
	 *         there is nothing to draw
	 */
	private Rectangle withIcons(Graphics2D graphics, Actor actor, Rectangle box)
	{
		if (box == null || !config.showOverheadPrayer() || !(actor instanceof Player))
		{
			return box;
		}
		final Player player = (Player) actor;
		final BufferedImage[] images = new BufferedImage[2];
		int count = 0;
		final int skull = OverheadIcons.skullIndex(player.getSkullIcon());
		if (skull >= 0)
		{
			images[count] = spriteManager.getSprite(SpriteID.HEADICONS_PK, skull);
			count += images[count] == null ? 0 : 1;
		}
		final int prayer = OverheadIcons.prayerIndex(player.getOverheadIcon());
		if (prayer >= 0)
		{
			images[count] = spriteManager.getSprite(SpriteID.HEADICONS_PRAYER, prayer);
			count += images[count] == null ? 0 : 1;
		}
		if (count == 0)
		{
			return box;
		}

		final int[] widths = new int[count];
		final int[] heights = new int[count];
		for (int i = 0; i < count; i++)
		{
			widths[i] = images[i].getWidth();
			heights[i] = images[i].getHeight();
		}
		final Rectangle row = OverheadIcons.row(box, widths, heights);
		int x = row.x;
		for (int i = 0; i < count; i++)
		{
			graphics.drawImage(images[i], x, row.y + row.height - heights[i], null);
			x += widths[i] + OverheadStack.GAP;
		}
		return OverheadStack.union(box, row);
	}

	/** The fight's experience as a line over your head, above whatever is already stacked there. */
	private Rectangle drawCombatXp(Graphics2D graphics, Rectangle below)
	{
		final List<CombatXpText.Part> parts = config.showCombatXp() ? plugin.getCombatXpParts() : null;
		final Player self = client.getLocalPlayer();
		if (parts == null || parts.isEmpty() || self == null)
		{
			return null;
		}
		final Point head = onScreen(() -> self.getCanvasTextLocation(graphics, "", zOffset(self)));
		if (head == null)
		{
			return null;
		}

		// Each gain is its skill's icon then the amount in the skill's colour,
		// on the backing the readout and badge rows use.
		final FontMetrics metrics = graphics.getFontMetrics();
		final BufferedImage[] icons = new BufferedImage[parts.size()];
		final int[] widths = new int[parts.size()];
		for (int i = 0; i < widths.length; i++)
		{
			icons[i] = skillIconManager.getSkillImage(parts.get(i).getSkill(), true);
			widths[i] = SkillingBadgeRenderer.sessionIconWidth(icons[i]) + metrics.stringWidth(parts.get(i).getText());
		}
		final int bottom = CombatXpLayout.bottom(head.getY(), metrics.getDescent(), below, config.skillingOffset());
		final Rectangle box = CombatXpLayout.box(head.getX(), bottom, CombatXpLayout.contentWidth(widths),
			metrics.getAscent() + metrics.getDescent());
		Bars.across(graphics, box, 0, SkillColours.DEFAULT, config.barBackground());

		int x = box.x + PAD_X;
		for (int i = 0; i < widths.length; i++)
		{
			final int icon = SkillingBadgeRenderer.sessionIconWidth(icons[i]);
			if (icon > 0)
			{
				SkillingBadgeRenderer.drawSessionIcon(graphics, icons[i], x,
					box.y + (box.height - SkillingBadgeRenderer.SESSION_ICON) / 2, icon - SkillingBadgeRenderer.ICON_GAP);
			}
			OverlayUtil.renderTextLocation(graphics, new Point(x + icon, box.y + PAD_Y + metrics.getAscent()),
				parts.get(i).getText(), CombatXpText.colour(parts.get(i).getSkill()));
			x += widths[i] + CombatXpLayout.PART_GAP;
		}
		return box;
	}

	/** Above the fishing spot, or the middle of the tree or rock; null when neither is known or on screen. */
	private Point spotAnchor(Graphics2D graphics, SkillingReadout readout)
	{
		NPC npc = readout.getSpotNpc();
		if (npc != null)
		{
			return onScreen(() -> npc.getCanvasTextLocation(graphics, "", zOffset(npc)));
		}

		WorldPoint tile = readout.getSpotTile();
		WorldView view = client.getTopLevelWorldView();
		LocalPoint corner = tile == null || view == null ? null : LocalPoint.fromWorld(view, tile);
		if (corner == null)
		{
			return null;
		}

		int extra = (Math.max(1, readout.getSpotSize()) - 1) * HALF_TILE;
		return Perspective.getCanvasTextLocation(client, graphics, corner.plus(extra, extra), "", OBJECT_HEIGHT);
	}

	/**
	 * @return the readout's box on screen (the bar's padding included for the
	 *         Bar style), or null when nothing was drawn
	 */
	private Rectangle draw(Graphics2D graphics, CombatVitalsPlugin.Readout readout)
	{
		if (readout == null)
		{
			return null;
		}

		String text = readout.text(config.percentageDecimals());
		if (text == null)
		{
			return null;
		}

		Actor actor = readout.getActor();
		Point location = onScreen(() -> actor.getCanvasTextLocation(graphics, text, zOffset(actor)));
		return location == null ? null : drawText(graphics, readout, text, location);
	}

	/**
	 * The readout centred just above {@code below}, the badge it sits on.
	 *
	 * @return the readout's box, or null when nothing was drawn
	 */
	private Rectangle drawAbove(Graphics2D graphics, CombatVitalsPlugin.Readout readout, Rectangle below)
	{
		String text = readout == null ? null : readout.text(config.percentageDecimals());
		if (text == null)
		{
			return null;
		}

		FontMetrics metrics = graphics.getFontMetrics();
		int padding = config.overheadStyle() == OverheadStyle.BAR ? PAD_Y : 0;
		Point location = new Point(below.x + (below.width - metrics.stringWidth(text)) / 2,
			below.y - OverheadStack.GAP - padding - metrics.getDescent());
		return drawText(graphics, readout, text, location);
	}

	/** The readout with its text's baseline starting at {@code location}. */
	private Rectangle drawText(Graphics2D graphics, CombatVitalsPlugin.Readout readout, String text, Point location)
	{
		double fraction = HealthReadout.fraction(readout.getRatio(), readout.getScale(),
			readout.getExactHealth(), readout.getMaxHealth());

		if (config.overheadStyle() == OverheadStyle.BAR)
		{
			Rectangle bounds = drawBar(graphics, location, text, fraction);

			// White on a filled bar. Colouring the text as well as the bar makes
			// the two fight each other — red text on a green bar is the worst
			// case and the reason this style exists.
			OverlayUtil.renderTextLocation(graphics, location, text, Color.WHITE);
			return bounds;
		}

		Color colour = config.colourGradient() ? gradient(fraction) : Color.WHITE;
		OverlayUtil.renderTextLocation(graphics, location, text, colour);

		FontMetrics metrics = graphics.getFontMetrics();
		return new Rectangle(location.getX(), location.getY() - metrics.getAscent(),
			metrics.stringWidth(text), metrics.getAscent() + metrics.getDescent());
	}

	/**
	 * A bar exactly as wide as the text it sits behind. The game's own bar is a
	 * fixed handful of pixels and the readout is always wider, so sizing to the
	 * text is what makes the two legible together instead of overlapping.
	 *
	 * @return the bar's box
	 */
	private Rectangle drawBar(Graphics2D graphics, Point location, String text, double fraction)
	{
		FontMetrics metrics = graphics.getFontMetrics();
		Rectangle box = new Rectangle(location.getX() - PAD_X, location.getY() - metrics.getAscent() - PAD_Y,
			metrics.stringWidth(text) + PAD_X * 2, metrics.getAscent() + metrics.getDescent() + PAD_Y * 2);

		// Opaque background by default: a translucent one lets the game's own
		// health bar show through and the two read as one smeared bar.
		Bars.across(graphics, box, fraction,
			config.colourGradient() ? gradient(fraction) : config.healthFullColour(), config.barBackground());
		return box;
	}

	/**
	 * Draws the chat line the plugin has taken off the game for this actor
	 * ("Hide game chat under readout"): just above the box this overlay drew
	 * over it (the readout, or your own bar-and-badge stack) when that box
	 * covers where the game would draw it, otherwise in the game's own place.
	 * The game draws chat at the actor's logical height, right where the
	 * readout sits; its text cannot be moved, so the readout keeps its place
	 * and the chat is drawn here instead.
	 *
	 * Only a held line is drawn. With the option off nothing is held, the
	 * game draws its own line and no copy is added, so a message never shows
	 * twice (Board, 2026-11-04).
	 *
	 * Measured in screen space, so it holds at any zoom, position and model
	 * height.
	 *
	 * @param readout the box this overlay drew over the actor
	 */
	private void drawHeldChat(Graphics2D graphics, Actor actor, Rectangle readout)
	{
		String chat = plugin.heldChat(actor);
		if (chat == null)
		{
			return;
		}

		// The game's overhead chat font. Set before measuring: the canvas text
		// location centres on the width of the current font.
		Font previous = graphics.getFont();
		graphics.setFont(FontManager.getRunescapeBoldFont());
		try
		{
			Point chatAt = onScreen(() -> actor.getCanvasTextLocation(graphics, chat,
				Math.max(0, actor.getLogicalHeight())));
			if (chatAt == null)
			{
				return;
			}

			FontMetrics metrics = graphics.getFontMetrics();
			Rectangle line = new Rectangle(chatAt.getX(), chatAt.getY() - metrics.getAscent(),
				metrics.stringWidth(chat), metrics.getAscent() + metrics.getDescent());
			int baseline = OverheadChat.baseline(readout, line, metrics.getDescent());

			// Centred on the actor like the game's line, in its default yellow
			// with the black shadow renderTextLocation adds. The API does not
			// expose the chat's colour or effect, so those are not reproduced.
			OverlayUtil.renderTextLocation(graphics, new Point(chatAt.getX(), baseline), chat, CHAT_COLOUR);
		}
		finally
		{
			graphics.setFont(previous);
		}
	}

	/**
	 * Where the client puts an actor's text this frame, or null. An actor the
	 * client is removing (an NPC just killed) can throw from its model or
	 * scene lookups mid-frame; that frame skips it rather than failing the
	 * whole overlay, and the plugin drops a despawned opponent before the
	 * next tick.
	 */
	static Point onScreen(Supplier<Point> location)
	{
		try
		{
			return location.get();
		}
		catch (RuntimeException e)
		{
			log.debug("Actor not drawable this frame", e);
			return null;
		}
	}

	private Color gradient(double fraction)
	{
		return HealthReadout.colour(fraction,
			config.healthFullColour(), config.healthMidColour(), config.healthLowColour());
	}

	/**
	 * Height above the actor's base. A large NPC's own name plate and the
	 * top-screen boss bar both crowd the top, which is why this is adjustable
	 * rather than fixed.
	 */
	private int zOffset(Actor actor)
	{
		int logicalHeight = Math.max(0, actor.getLogicalHeight());

		int base;
		switch (config.overheadPosition())
		{
			case MIDDLE:
				base = logicalHeight / 2;
				break;
			case BOTTOM:
				base = 0;
				break;
			case TOP:
			default:
				base = logicalHeight;
				break;
		}

		// ABOVE_BAR has to clear the game's bar; the other styles either cover it
		// or deliberately sit where it falls.
		int clearance = config.overheadStyle() == OverheadStyle.ABOVE_BAR ? BAR_CLEARANCE : 0;

		return base + clearance + config.overheadOffset();
	}
}
