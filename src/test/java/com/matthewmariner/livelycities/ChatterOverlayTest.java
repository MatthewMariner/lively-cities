package com.matthewmariner.livelycities;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The one overlay that draws overhead text, and the two bug classes it is shaped
 * to make impossible.
 *
 * <p>The predecessor's text bugs were orphaned bubbles and text drifting off its
 * NPC. Both came from a renderer with its own list of what to draw and its own
 * idea of where, so both are tested here as claims about the loop: it walks the
 * live entity set, it asks the client whether each entity is still registered, and
 * it re-projects the object's own position every frame.
 *
 * <p><b>The projection is a seam, and it has to be.</b>
 * {@code Perspective.getCanvasTextLocation} reads the live camera —
 * {@code get3dZoom}, {@code getCameraX/Y/Z}, the rasteriser clip fields — and this
 * repo has no mocking framework and does not use reflection. So
 * {@link RecordingOverlay} overrides it. The one test that does <i>not</i> override
 * it is {@link #aProjectionThatFailsDrawsNothingRatherThanThrowing()}, which runs
 * the real {@code Perspective} call against {@link FakeClient} — whose
 * {@code getWorldView(int)} returns null, exactly as the real client's does for a
 * view that has gone — and so exercises the real null path rather than a
 * simulation of it.
 */
public class ChatterOverlayTest
{
	private static final int VARROCK_NORTH = 12853;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	private FakeClient client;
	private FakeRegions regions;
	private FakeConfig config;
	private EntityScene scene;
	private FakeWorldView view;
	private Graphics2D graphics;

	@Before
	public void setUp()
	{
		client = new FakeClient();
		regions = new FakeRegions();
		config = new FakeConfig();
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(PLAYER, VARROCK_NORTH);

		// A real Graphics2D, off a 1x1 image: getFontMetrics() has to work for the
		// real Perspective call in the projection test, and a stub Graphics2D would
		// be four hundred throwing methods for no gain.
		graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
	}

	@Test
	public void oneLineIsDrawnForEachTalkingCitizenAndNoneForTheSilentOnes()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		EntityDefinition alsoTalker = regions.talker(VARROCK_NORTH, 3221, 3421, "Lovely weather.");
		EntityDefinition silent = regions.citizen(VARROCK_NORTH, 3222, 3421, 0);
		spawn(talker, alsoTalker, silent);

		RecordingOverlay overlay = new RecordingOverlay();

		// Nobody is talking yet: the overlay must draw nothing rather than draw a
		// blank line per citizen.
		overlay.render(graphics);
		assertTrue("a scene where nobody is talking draws nothing", overlay.drawn.isEmpty());

		say(talker, "Busy today.");
		say(alsoTalker, "Lovely weather.");
		overlay.render(graphics);

		assertEquals("one line per talking citizen and no more", 2, overlay.drawn.size());
		assertTrue(overlay.drawn.contains("Busy today."));
		assertTrue(overlay.drawn.contains("Lovely weather."));
	}

	/**
	 * A citizen with no remarks of its own, whose only lines are a conversation's, is
	 * drawn by this same overlay when its line comes round — the overlay knows nothing
	 * about conversations and does not need to.
	 *
	 * <p>Mutation: deleting the {@code CitizenRemarks.forSpeaker} call from
	 * {@code LivelyEntity.joinConversation} left the speaker with no holder for the
	 * line to go in, nothing was drawn, and this went red.
	 */
	@Test
	public void aConversationLineIsDrawnOverASpeakerWithNoRemarksOfItsOwn()
	{
		EntityDefinition speaker = regions.citizen(VARROCK_NORTH, 3220, 3421, 0);
		EntityDefinition partner = regions.citizen(VARROCK_NORTH, 3221, 3421, 0);
		regions.file(VARROCK_NORTH, new ArrayList<>(java.util.Arrays.asList(speaker, partner)),
			java.util.Arrays.asList(FakeRegions.conversation("pair", 3,
				FakeRegions.line(speaker, "After you."),
				FakeRegions.line(partner, "No, after you."))));
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);

		// Tick 3 is slot 1, the partner's; tick 6 is slot 2, which wraps to line 0.
		for (int tick = 0; tick < 6; tick++)
		{
			scene.onGameTick(PLAYER, view);
		}

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertTrue("the speaker's line is drawn: " + overlay.drawn, overlay.drawn.contains("After you."));
	}

	/**
	 * The hard off switch, upstream issue #35, on the frame path.
	 *
	 * <p>Checked here as well as in {@link CitizenChatter} so that unticking the box
	 * empties the screen on the same frame rather than on the next game tick.
	 */
	@Test
	public void theHardOffSwitchStopsTheOverlayDrawingAnything()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		spawn(talker);
		say(talker, "Busy today.");

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);
		assertEquals("the fixture has to draw something first", 1, overlay.drawn.size());

		config.setOverheadText(false);
		overlay.drawn.clear();
		overlay.projections = 0;
		overlay.render(graphics);

		assertTrue("nothing may be drawn with overhead chatter off", overlay.drawn.isEmpty());
		assertEquals("and nothing may even be projected — the check is the first line",
			0, overlay.projections);
	}

	/**
	 * A citizen the client no longer has registered contributes nothing, on the very
	 * next frame.
	 *
	 * <p>The remark is deliberately left set on the wrapper here. In the running
	 * plugin {@code despawn()} clears it, and {@code CitizenChatterTest} pins that;
	 * this test unregisters the object <i>behind</i> the wrapper's back so that the
	 * only thing standing between a stale remark and a bubble drawn over empty
	 * ground is the overlay's own {@code isActive()} check. Without it, "the text
	 * vanishes" would be true only because something else remembered to clear it.
	 */
	@Test
	public void aDespawnedCitizensTextVanishesOnTheNextFrame()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		spawn(talker);
		say(talker, "Busy today.");

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);
		assertEquals(1, overlay.drawn.size());

		// The visibility pass takes it off the screen — through the config, which is
		// the real path — and then the remark is put back by hand.
		config.disable(City.VARROCK);
		scene.updateVisibility(PLAYER, view);
		assertEquals("the fixture has to actually despawn it", 0, scene.countActive());
		say(talker, "Busy today.");

		overlay.drawn.clear();
		overlay.render(graphics);

		assertTrue("text must never be drawn for a citizen the client is not rendering",
			overlay.drawn.isEmpty());
	}

	/**
	 * The position comes from the object, per frame, not from the authored tile.
	 *
	 * <p>This is the drifting-text half. A wandering citizen's authored tile is
	 * where it started, not where it is; projecting from the definition would leave
	 * the text standing still while its citizen walked away from it.
	 */
	@Test
	public void theTextFollowsTheObjectRatherThanTheAuthoredTile()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		spawn(talker);
		say(talker, "Busy today.");

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertEquals(1, overlay.projectedAt.size());
		LocalPoint expected = scene.wrapperFor(talker).getRenderLocation();
		assertNotNull("the fixture has to be placed", expected);
		assertEquals("the overlay must project the object's own live position",
			expected.getX(), overlay.projectedAt.get(0).getX());
		assertEquals(expected.getY(), overlay.projectedAt.get(0).getY());
	}

	/**
	 * A projection that fails draws nothing and does not throw — using the real
	 * {@code Perspective} call, not a stand-in for it.
	 *
	 * <p>Behind the camera, off the edge of the viewport, or on a world view the
	 * client no longer has: all three happen constantly and none is an error. This
	 * runs sixty times a second per talking citizen, so a throw here would be sixty
	 * stack traces a second <i>and</i> would abandon every citizen after the
	 * offender on every one of them.
	 */
	@Test
	public void aProjectionThatFailsDrawsNothingRatherThanThrowing()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		spawn(talker);
		say(talker, "Busy today.");

		// No override of textLocation: this really does call
		// Perspective.getCanvasTextLocation, which asks the client for the world
		// view by id and returns null when there is none.
		DrawRecordingOverlay overlay = new DrawRecordingOverlay();

		assertNull("the real projection has to fail for this fixture, or the test proves nothing",
			overlay.textLocation(graphics, scene.wrapperFor(talker).getRenderLocation(), "Busy today."));

		overlay.render(graphics);

		assertTrue("a failed projection draws nothing", overlay.drawn.isEmpty());
	}

	/**
	 * A citizen with no model yet — a cold model cache — has no position to project,
	 * and that must not be a null dereference on the frame path.
	 */
	@Test
	public void aCitizenWithNoObjectYetIsSkipped()
	{
		client.setCacheCold(true);
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		regions.file(VARROCK_NORTH, talker);
		scene.syncRegions(view);
		scene.updateVisibility(PLAYER, view);
		assertEquals("a cold cache must not have spawned anything", 0, scene.countActive());

		say(talker, "Busy today.");

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertTrue(overlay.drawn.isEmpty());
	}

	/**
	 * A citizen with an overhead prayer icon has its text lifted clear of the icon, which
	 * stands on the very point the text is projected to; everyone else's text is where it
	 * always was.
	 *
	 * <p>Mutation: deleting the lift drew the carrier's line across its icon and the
	 * second assertion went red; applying it to every talker turned the first red.
	 */
	@Test
	public void aCarriersTextIsLiftedAboveItsPrayerIcon()
	{
		EntityDefinition plain = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		com.matthewmariner.livelycities.data.EntityRecord record = new com.matthewmariner.livelycities.data.EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Pilgrim";
		record.uuid = "00000000-0000-4000-8000-000000000999";
		record.remarks = new String[]{"Pray with me."};
		record.overheadPrayer = "Redemption";
		com.matthewmariner.livelycities.data.PointRecord at = new com.matthewmariner.livelycities.data.PointRecord();
		at.x = 3221;
		at.y = 3421;
		at.plane = 0;
		record.worldLocation = at;
		record.modelIds = new int[]{100};
		EntityDefinition pilgrim = EntityDefinition.fromRecord(record, VARROCK_NORTH);
		assertNotNull(pilgrim);
		spawn(plain, pilgrim);
		say(plain, "Busy today.");
		say(pilgrim, "Pray with me.");

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertEquals("a citizen with no icon is drawn where it was projected",
			new Point(100, 200), overlay.drawnAt.get(overlay.drawn.indexOf("Busy today.")));
		assertEquals("a carrier's text goes up by the icon's height and a gap",
			new Point(100, 200 - OverheadPrayerOverlay.TEXT_LIFT),
			overlay.drawnAt.get(overlay.drawn.indexOf("Pray with me.")));
	}

	// --- helpers ------------------------------------------------------------

	private void spawn(EntityDefinition... entities)
	{
		regions.file(VARROCK_NORTH, entities);
		scene.syncRegions(view);
		scene.updateVisibility(PLAYER, view);
		assertTrue("the fixture has to actually spawn", scene.countActive() > 0);
	}

	/**
	 * Puts a specific remark on a specific citizen.
	 *
	 * <p>Set directly rather than by running the chatter until it happens: these
	 * tests are about the frame path, and driving them through the cadence would make
	 * every one of them also a test of the cadence.
	 */
	private void say(EntityDefinition definition, String expected)
	{
		CitizenRemarks remarks = scene.wrapperFor(definition).getRemarks();
		assertNotNull(remarks);
		remarks.say(0, Integer.MAX_VALUE);
		assertEquals("the fixture's citizen has exactly one thing to say, so this is deterministic",
			expected, remarks.text());
	}

	/**
	 * The default is the plugin's own magenta and nothing else: one line, no marker. A
	 * player who never opens the setting sees exactly what shipped before it existed.
	 *
	 * <p>Mutation: returning YELLOW from the config default turned this red.
	 */
	@Test
	public void theDefaultIsMagentaWithNoMarker()
	{
		assertEquals(ChatterColour.MAGENTA, new FakeConfig().chatterColour());
		assertEquals(ChatterColour.MAGENTA, new LivelyCitiesConfig() {}.chatterColour());

		TextOverlay overlay = talkingOverlay();
		overlay.render(graphics);

		assertEquals("magenta draws the line and nothing else: " + overlay.texts, 1, overlay.texts.size());
		assertEquals("Busy today.", overlay.texts.get(0));
		assertEquals(CitizenLabel.FAKE_COLOUR, overlay.colours.get(0));
	}

	/**
	 * Yellow mode: the line is the game's overhead yellow, and a magenta marker is
	 * drawn before it, to its left and on the same baseline.
	 *
	 * <p>Mutation: dropping the {@code hasMarker()} branch in {@code drawRemark} left a
	 * bare yellow line, indistinguishable from a real NPC, and this went red.
	 */
	@Test
	public void yellowDrawsTheGamesYellowWithAMagentaMarkerBeforeTheLine()
	{
		config.setChatterColour(ChatterColour.YELLOW);
		TextOverlay overlay = talkingOverlay();
		overlay.render(graphics);

		assertEquals("a line and its marker: " + overlay.texts, 2, overlay.texts.size());

		int line = overlay.texts.indexOf("Busy today.");
		int marker = overlay.texts.indexOf(ChatterOverlay.MARKER);
		assertTrue("the line is drawn: " + overlay.texts, line >= 0);
		assertTrue("the marker is drawn: " + overlay.texts, marker >= 0);

		assertEquals("the game's overhead yellow", new Color(0xFFFF00), overlay.colours.get(line));
		assertEquals("the marker is the plugin's magenta, never yellow",
			CitizenLabel.FAKE_COLOUR, overlay.colours.get(marker));
		assertEquals("same baseline", overlay.points.get(line).getY(), overlay.points.get(marker).getY());
		assertTrue("the marker sits before the line, not on it",
			overlay.points.get(marker).getX() < overlay.points.get(line).getX());
		assertEquals("the line itself does not move when the colour changes",
			100, overlay.points.get(line).getX());
	}

	/**
	 * The setting is read on every frame, so changing it applies on the next one: same
	 * overlay instance, same citizen, no restart and no re-enable.
	 *
	 * <p>Mutation: caching {@code config.chatterColour()} in the overlay's constructor
	 * left the second render magenta and this went red.
	 */
	@Test
	public void switchingTheSettingTakesEffectOnTheNextFrame()
	{
		TextOverlay overlay = talkingOverlay();

		overlay.render(graphics);
		assertEquals(CitizenLabel.FAKE_COLOUR, overlay.colours.get(0));
		assertEquals(1, overlay.texts.size());

		overlay.clear();
		config.setChatterColour(ChatterColour.YELLOW);
		overlay.render(graphics);
		assertEquals(2, overlay.texts.size());
		assertTrue(overlay.colours.contains(new Color(0xFFFF00)));

		overlay.clear();
		config.setChatterColour(ChatterColour.MAGENTA);
		overlay.render(graphics);
		assertEquals("and back again", 1, overlay.texts.size());
		assertEquals(CitizenLabel.FAKE_COLOUR, overlay.colours.get(0));
		assertFalse(overlay.colours.contains(new Color(0xFFFF00)));
	}

	/**
	 * The choice never reaches the menu: its label and the examine line carry magenta
	 * and the plugin's name whatever the overhead colour is.
	 */
	@Test
	public void theMenuLabelStaysMagentaInEveryMode()
	{
		EntityDefinition definition = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		for (ChatterColour colour : ChatterColour.values())
		{
			config.setChatterColour(colour);
			String target = CitizenLabel.menuTarget(definition);
			assertTrue(colour + ": " + target, target.startsWith("<col=ff66ff>"));
			assertFalse(colour + ": " + target, target.toLowerCase().contains("ffff00"));
		}
	}

	private TextOverlay talkingOverlay()
	{
		EntityDefinition talker = regions.talker(VARROCK_NORTH, 3220, 3421, "Busy today.");
		spawn(talker);
		say(talker, "Busy today.");
		return new TextOverlay();
	}

	/**
	 * Projection replaced by a fixed point, and the real {@code drawRemark}, so what is
	 * recorded is what would have gone to the screen: text, colour and position.
	 */
	private final class TextOverlay extends ChatterOverlay
	{
		private final List<String> texts = new ArrayList<>();
		private final List<Color> colours = new ArrayList<>();
		private final List<Point> points = new ArrayList<>();

		private TextOverlay()
		{
			super(null, client, scene, config);
		}

		private void clear()
		{
			texts.clear();
			colours.clear();
			points.clear();
		}

		@Override
		@Nullable
		Point textLocation(Graphics2D graphics, LocalPoint at, String text)
		{
			return new Point(100, 200);
		}

		@Override
		void drawText(Graphics2D graphics, Point at, String text, Color colour)
		{
			texts.add(text);
			colours.add(colour);
			points.add(at);
		}
	}

	/**
	 * The overlay with both seams recorded and the projection replaced by a fixed
	 * point, so the loop's decisions are observable without a camera.
	 */
	private final class RecordingOverlay extends ChatterOverlay
	{
		private final List<String> drawn = new ArrayList<>();
		private final List<Point> drawnAt = new ArrayList<>();
		private final List<LocalPoint> projectedAt = new ArrayList<>();
		private int projections;

		private RecordingOverlay()
		{
			super(null, client, scene, config);
		}

		@Override
		@Nullable
		Point textLocation(Graphics2D graphics, LocalPoint at, String text)
		{
			projections++;
			projectedAt.add(at);
			return new Point(100, 200);
		}

		@Override
		void drawRemark(Graphics2D graphics, Point at, String text)
		{
			drawn.add(text);
			drawnAt.add(at);
		}
	}

	/**
	 * Only the draw is recorded; the projection is the real one. Used by the single
	 * test that wants {@code Perspective} to actually run.
	 */
	private final class DrawRecordingOverlay extends ChatterOverlay
	{
		private final List<String> drawn = new ArrayList<>();

		private DrawRecordingOverlay()
		{
			super(null, client, scene, config);
		}

		@Override
		void drawRemark(Graphics2D graphics, Point at, String text)
		{
			drawn.add(text);
		}
	}
}
