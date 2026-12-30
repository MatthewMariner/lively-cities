package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * The minimap dots: off until asked for, then one for each citizen the client has on screen,
 * where it is, in the chatter colour. The projection and the draw are seams, as they are in
 * {@link OverheadPrayerOverlayTest}.
 */
public class MinimapOverlayTest
{
	private static final int VARROCK_NORTH = 12853;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	private final FakeClient client = new FakeClient();
	private final FakeRegions regions = new FakeRegions();
	private final FakeConfig config = new FakeConfig();
	private final Graphics2D graphics =
		new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();

	private EntityScene scene;
	private FakeWorldView view;
	private LivelyEntity citizen;

	@Before
	public void aCitizenAndAProp()
	{
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(PLAYER, VARROCK_NORTH);

		EntityDefinition person = definition("StationaryCitizen", 3221, 1);
		regions.file(VARROCK_NORTH, person, definition("Scenery", 3222, 2));
		scene.syncRegions(view);
		scene.updateVisibility(PLAYER, view);
		assertEquals("the fixture has to spawn both", 2, scene.countActive());
		citizen = scene.wrapperFor(person);
	}

	@Test
	public void aFreshInstallDrawsNoDots()
	{
		assertFalse(config.minimapDots());
		assertEquals(Collections.emptyList(), render(false).colours);
	}

	@Test
	public void eachCitizenGetsADotWhereItIsAndSceneryGetsNone()
	{
		config.setMinimapDots(true);
		assertEquals(Collections.singletonList(citizen.getRenderLocation()), render(false).projected);
		assertEquals(1, render(false).colours.size());
	}

	@Test
	public void theDotsAreTheChatterColour()
	{
		config.setMinimapDots(true);
		for (ChatterColour colour : ChatterColour.values())
		{
			config.setChatterColour(colour);
			assertEquals(Collections.singletonList(colour.getTextColour()), render(false).colours);
		}
	}

	@Test
	public void aDotGoesWithItsCitizenAndNoneIsDrawnOffTheMinimap()
	{
		config.setMinimapDots(true);
		assertEquals("off the edge of the minimap", Collections.emptyList(), render(true).colours);

		citizen.despawn();
		assertEquals("no longer on screen", Collections.emptyList(), render(false).projected);
	}

	private RecordingOverlay render(boolean offTheMinimap)
	{
		RecordingOverlay overlay = new RecordingOverlay(offTheMinimap);
		overlay.render(graphics);
		return overlay;
	}

	private static EntityDefinition definition(String type, int x, int id)
	{
		EntityRecord record = new EntityRecord();
		record.uuid = "33333333-0000-4000-8000-00000000000" + id;
		record.entityType = type;
		record.name = "Somebody";
		record.examineText = "Somebody.";
		record.modelIds = new int[]{217};
		record.worldLocation = new PointRecord();
		record.worldLocation.x = x;
		record.worldLocation.y = 3421;
		record.worldLocation.plane = 0;
		EntityDefinition definition = EntityDefinition.fromRecord(record, VARROCK_NORTH);
		assertNotNull(definition);
		return definition;
	}

	private final class RecordingOverlay extends MinimapOverlay
	{
		private final List<LocalPoint> projected = new ArrayList<>();
		private final List<Color> colours = new ArrayList<>();
		private final boolean offTheMinimap;

		private RecordingOverlay(boolean offTheMinimap)
		{
			super(null, client, scene, config);
			this.offTheMinimap = offTheMinimap;
		}

		@Override
		@Nullable
		Point minimapLocation(LocalPoint at)
		{
			projected.add(at);
			return offTheMinimap ? null : new Point(10, 10);
		}

		@Override
		void drawDot(Graphics2D graphics, Point on, Color colour)
		{
			colours.add(colour);
		}
	}
}
