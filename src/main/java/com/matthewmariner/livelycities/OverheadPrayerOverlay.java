package com.matthewmariner.livelycities;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws the game's own overhead prayer icon above every citizen whose record names one —
 * see {@link OverheadPrayer} for the sprite archive and the frame each icon is.
 *
 * <p><b>Where.</b> A {@code RuneLiteObject} is not an {@code Actor}, so it has no headicon
 * of its own and the icon is drawn in screen space, like {@link ChatterOverlay}'s text. Both
 * project the same point — {@link #ICON_HEIGHT} above the object's live position, which is
 * the height the text already uses because it clears a human head — and then stack upward in
 * pixels, the way the game stacks a player's headicons and overhead text: the icon's bottom
 * edge sits on that point, and {@link ChatterOverlay} lifts a carrier's text by
 * {@link #TEXT_LIFT} so it sits above the icon instead of on it. Stacking in pixels rather
 * than in local units is what keeps the two apart at every zoom: the sprite is 25 pixels tall
 * however far away the citizen is.
 *
 * <p><b>What it walks.</b> {@link EntityScene#prayerCarriers()}, which the visibility pass
 * rebuilds once a game tick from the entities it left active — never the scene. An entry is
 * still asked whether the client has it, so one despawned since that pass draws nothing on
 * the next frame, and a projection that fails (behind the camera, off the viewport, a world
 * view that has gone) draws nothing and does not throw, for the reasons
 * {@link ChatterOverlay} gives.
 *
 * <p><b>The sprite.</b> Fetched through RuneLite's {@link SpriteManager}, on the client
 * thread this overlay renders on, and kept per prayer once it has loaded; a null (sprites
 * not loaded yet) is not kept, so the next frame asks again.
 */
class OverheadPrayerOverlay extends Overlay
{
	/**
	 * The height, in local units above the object's tile, of the point the icon stands on —
	 * {@link ChatterOverlay#TEXT_HEIGHT}, on purpose: one anchor for both, stacked in
	 * pixels from there.
	 */
	static final int ICON_HEIGHT = ChatterOverlay.TEXT_HEIGHT;

	/**
	 * How far up, in pixels, {@link ChatterOverlay} moves a carrier's text: the headicon
	 * sprite's height (every frame of archive 440 is 25 x 25, read off the cache) and a
	 * two-pixel gap.
	 */
	static final int TEXT_LIFT = 25 + 2;

	private final Client client;
	private final EntityScene scene;
	private final SpriteManager spriteManager;

	/** Loaded icons, by prayer. Only ever holds a non-null image. */
	private final Map<OverheadPrayer, BufferedImage> icons = new EnumMap<>(OverheadPrayer.class);

	@Inject
	OverheadPrayerOverlay(LivelyCitiesPlugin plugin, Client client, EntityScene scene, SpriteManager spriteManager)
	{
		super(plugin);
		this.client = client;
		this.scene = scene;
		this.spriteManager = spriteManager;

		// The same placement as the text: over the world, under the interface, and below
		// anything that is actually telling the user something.
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		final List<LivelyEntity> carriers = scene.prayerCarriers();
		for (int i = 0; i < carriers.size(); i++)
		{
			LivelyEntity entity = carriers.get(i);

			// Asked of the client, as ChatterOverlay does: the list is a tick old.
			if (!entity.isActive())
			{
				continue;
			}

			// The prayer half of this check is a backstop: the scene only lists carriers, so
			// no test can tell it from nothing. It stays because the list's filter lives in
			// another class, and a null here would be a throw sixty times a second.
			OverheadPrayer prayer = entity.getDefinition().getOverheadPrayer();
			LocalPoint at = entity.getRenderLocation();
			if (prayer == null || at == null)
			{
				continue;
			}

			BufferedImage icon = icon(prayer);
			if (icon == null)
			{
				continue;
			}

			Point anchor = iconAnchor(at);
			if (anchor == null)
			{
				continue;
			}

			drawIcon(graphics, icon, anchor.getX() - icon.getWidth() / 2, anchor.getY() - icon.getHeight());
		}

		return null;
	}

	@Nullable
	private BufferedImage icon(OverheadPrayer prayer)
	{
		BufferedImage icon = icons.get(prayer);
		if (icon == null)
		{
			icon = sprite(prayer);
			if (icon != null)
			{
				icons.put(prayer, icon);
			}
		}
		return icon;
	}

	/**
	 * The headicon for one prayer. Package-private and non-final so a test can stand in
	 * for it: {@code SpriteManager}'s only constructor is private (1.13.2), and this repo
	 * has no mocking framework and does not use reflection.
	 *
	 * @return the image, or {@code null} if the client has not loaded its sprites yet
	 */
	@Nullable
	BufferedImage sprite(OverheadPrayer prayer)
	{
		return spriteManager.getSprite(OverheadPrayer.SPRITE_ARCHIVE, prayer.getSpriteFrame());
	}

	/**
	 * Projects the point the icon stands on: {@link #ICON_HEIGHT} above the object's live
	 * position, on its world view's plane — the projection
	 * {@code Perspective.getCanvasTextLocation} makes for the text, before it centres
	 * anything. Package-private and non-final for the same reason as {@link #sprite}.
	 *
	 * @return the canvas point, or {@code null} if it cannot be drawn
	 */
	@Nullable
	Point iconAnchor(LocalPoint at)
	{
		WorldView view = client.getWorldView(at.getWorldView());
		if (view == null)
		{
			return null;
		}
		return Perspective.localToCanvas(client, at, view.getPlane(), ICON_HEIGHT);
	}

	/** Draws one icon with its top-left corner at {@code x, y}. A seam, like the others. */
	void drawIcon(Graphics2D graphics, BufferedImage icon, int x, int y)
	{
		graphics.drawImage(icon, x, y, null);
	}
}
