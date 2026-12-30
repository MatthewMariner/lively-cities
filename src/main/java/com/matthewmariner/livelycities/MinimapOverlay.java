package com.matthewmariner.livelycities;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;
import javax.annotation.Nullable;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * A dot on the minimap for every citizen on screen, in the player's chatter colour, while
 * {@link LivelyCitiesConfig#minimapDots()} is on. It is off by default: the game draws real
 * NPCs and players there, and a dot of ours is one more thing to tell apart from them.
 *
 * <p>Like {@link ChatterOverlay} it keeps no list of its own. Each frame it walks
 * {@link EntityScene#inScopeEntities()} and draws for the ones the client has registered, at
 * the position the model is drawn at, so a dot moves and goes away with its citizen. A
 * projection that fails (off the edge of the minimap, or no minimap on screen) draws nothing.
 */
class MinimapOverlay extends Overlay
{
	private final Client client;
	private final EntityScene scene;
	private final LivelyCitiesConfig config;

	@Inject
	MinimapOverlay(LivelyCitiesPlugin plugin, Client client, EntityScene scene, LivelyCitiesConfig config)
	{
		super(plugin);
		this.client = client;
		this.scene = scene;
		this.config = config;

		// The minimap is an interface, so anything under the interfaces would be behind it.
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(Overlay.PRIORITY_LOW);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.minimapDots())
		{
			return null;
		}

		final Color colour = config.chatterColour().getTextColour();
		final List<LivelyEntity> entities = scene.inScopeEntities();
		for (int i = 0; i < entities.size(); i++)
		{
			LivelyEntity entity = entities.get(i);
			if (!entity.isActive() || !entity.getDefinition().getType().isCitizen())
			{
				continue;
			}

			LocalPoint at = entity.getRenderLocation();
			Point on = at == null ? null : minimapLocation(at);
			if (on != null)
			{
				drawDot(graphics, on, colour);
			}
		}

		return null;
	}

	/**
	 * Package-private and non-final so a test can stand in for it: the real one reads the
	 * live camera and the minimap widget.
	 *
	 * @return where on the canvas the dot goes, or {@code null} if it is off the minimap
	 */
	@Nullable
	Point minimapLocation(LocalPoint at)
	{
		return Perspective.localToMinimap(client, at);
	}

	/** Draws one dot. A seam, like the one above. */
	void drawDot(Graphics2D graphics, Point on, Color colour)
	{
		OverlayUtil.renderMinimapLocation(graphics, on, colour);
	}
}
