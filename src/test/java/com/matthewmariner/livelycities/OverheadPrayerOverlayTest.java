package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.SpriteID;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The overhead prayer icon: drawn for exactly the active citizens that carry one, standing
 * on the projected point above the model's live position, and never drawn for a citizen the
 * client no longer has or a point the camera cannot project.
 *
 * <p>The sprite, the projection and the draw are seams, as {@link ChatterOverlayTest}'s are:
 * {@code SpriteManager} has a private constructor and {@code Perspective} reads the live
 * camera, and this repo has no mocking framework and no reflection. The one test that keeps
 * the real projection is {@link #aProjectionThatFailsDrawsNothingRatherThanThrowing}, and
 * the one that keeps the real {@code sprite()}, standing in only for the
 * {@code SpriteManager} lookup underneath it, is
 * {@link #eachPrayerIsDrawnFromItsOwnFrameOfTheHeadiconArchive}.
 */
public class OverheadPrayerOverlayTest
{
	private static final int VARROCK_NORTH = 12853;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	/** Where the recording overlay says every anchor projects to. */
	private static final Point ANCHOR = new Point(100, 200);

	private FakeClient client;
	private FakeRegions regions;
	private FakeConfig config;
	private EntityScene scene;
	private FakeWorldView view;
	private Graphics2D graphics;
	private int uuids;

	/** One distinct image per prayer, 25 x 25 like the real frames. */
	private final Map<OverheadPrayer, BufferedImage> sprites = new EnumMap<>(OverheadPrayer.class);

	@Before
	public void setUp()
	{
		client = new FakeClient();
		regions = new FakeRegions();
		config = new FakeConfig();
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(PLAYER, VARROCK_NORTH);
		graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		for (OverheadPrayer prayer : OverheadPrayer.values())
		{
			sprites.put(prayer, new BufferedImage(25, 25, BufferedImage.TYPE_INT_ARGB));
		}
	}

	/**
	 * Two carriers and a citizen without an icon: two icons, each the carrier's own, and the
	 * scene's list holds exactly the two.
	 *
	 * <p>Mutations: dropping the {@code getOverheadPrayer() != null} filter from
	 * {@code EntityScene.rebuildWalkers} put the plain citizen on the list and the list
	 * assertion went red (the overlay's own null check then hides it, which is why the list
	 * is asserted rather than only the draws); deleting {@code prayerCarriers.add} emptied
	 * the list and both went red.
	 */
	@Test
	public void anIconIsDrawnForExactlyTheCitizensThatCarryOne()
	{
		EntityDefinition redeemer = citizen(3220, 3421, "Redemption");
		EntityDefinition smiter = citizen(3221, 3421, "Smite");
		EntityDefinition plain = citizen(3222, 3421, null);
		spawn(redeemer, smiter, plain);

		List<LivelyEntity> carriers = scene.prayerCarriers();
		assertEquals("the list holds the carriers and nobody else", 2, carriers.size());
		assertTrue(carriers.contains(scene.wrapperFor(redeemer)));
		assertTrue(carriers.contains(scene.wrapperFor(smiter)));

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertEquals("one icon per carrier", 2, overlay.drawn.size());
		assertTrue(overlay.drawn.contains(sprites.get(OverheadPrayer.Redemption)));
		assertTrue(overlay.drawn.contains(sprites.get(OverheadPrayer.Smite)));
	}

	/**
	 * The icon stands on the point projected above the object's live position — not the
	 * authored tile — centred on it, with its bottom edge on it.
	 *
	 * <p>A wanderer is used so the two positions differ: projecting the authored tile would
	 * leave the icon behind while the citizen walked off.
	 *
	 * <p>Mutations: projecting
	 * {@code LocalPoint.fromWorld(client.getTopLevelWorldView(), worldLocation)} instead of
	 * {@code getRenderLocation()} turned the position assertion red; drawing at the anchor
	 * itself, uncentred, turned the corner assertions red.
	 */
	@Test
	public void theIconStandsAboveTheModelWhereverItHasWalked()
	{
		EntityRecord record = record(3220, 3421, "ProtectMelee");
		record.entityType = "WanderingCitizen";
		record.idleAnimation = "HumanIdle";
		record.moveAnimation = "HumanWalk";
		record.wanderBoxBL = point(3216, 3417);
		record.wanderBoxTR = point(3224, 3425);
		EntityDefinition walker = EntityDefinition.fromRecord(record, VARROCK_NORTH);
		assertNotNull(walker);
		spawn(walker);

		LivelyEntity wrapper = scene.wrapperFor(walker);
		LocalPoint authored = LocalPoint.fromWorld(view, walker.getWorldLocation());
		for (int tick = 0; tick < 200 && authored.equals(wrapper.getRenderLocation()); tick++)
		{
			scene.onGameTick(PLAYER, view);
			scene.onFrame(view, 0.5f);
		}
		assertNotEquals("the fixture has to walk off its tile", authored, wrapper.getRenderLocation());

		// So that projecting the authored tile is a mistake this test can see rather than a
		// null the overlay skips.
		client.setTopLevelWorldView(view);

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);

		assertEquals(1, overlay.projectedAt.size());
		assertEquals("projected from where the model is", wrapper.getRenderLocation(), overlay.projectedAt.get(0));
		assertEquals("centred on the anchor", ANCHOR.getX() - 25 / 2, (int) overlay.corners.get(0)[0]);
		assertEquals("bottom edge on the anchor, so the icon is above the point and the text above it",
			ANCHOR.getY() - 25, (int) overlay.corners.get(0)[1]);
	}

	/**
	 * A carrier the client no longer has draws nothing on the next frame, although the list
	 * the overlay walks is a game tick old and still holds it.
	 *
	 * <p>Mutation: deleting the overlay's {@code isActive()} check drew the icon over empty
	 * ground and this went red.
	 */
	@Test
	public void aCarrierTheClientNoLongerHasDrawsNothing()
	{
		EntityDefinition redeemer = citizen(3220, 3421, "Redemption");
		spawn(redeemer);

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.render(graphics);
		assertEquals("the fixture has to draw something first", 1, overlay.drawn.size());

		// Behind the scene's back, so only the overlay's own check stands in the way.
		assertTrue(scene.wrapperFor(redeemer).despawn());
		assertEquals("the list still holds it until the next pass", 1, scene.prayerCarriers().size());

		overlay.drawn.clear();
		overlay.render(graphics);
		assertTrue("no icon for a citizen the client is not rendering", overlay.drawn.isEmpty());
	}

	/**
	 * And the next visibility pass takes it off the list: a carrier switched off by its
	 * city's checkbox is gone from what the overlay walks.
	 *
	 * <p>Mutation: deleting the {@code prayerCarriers.clear()} at the top of
	 * {@code rebuildWalkers} kept the despawned carrier on the list and this went red.
	 */
	@Test
	public void theListForgetsACarrierThePassDespawned()
	{
		spawn(citizen(3220, 3421, "Redemption"));
		assertEquals(1, scene.prayerCarriers().size());

		config.disable(City.VARROCK);
		scene.updateVisibility(PLAYER, view);
		assertEquals("the fixture has to despawn it", 0, scene.countActive());
		assertTrue(scene.prayerCarriers().isEmpty());
	}

	/**
	 * A projection that fails draws nothing and does not throw — with the real projection,
	 * against a client whose world view has gone ({@link FakeClient#getWorldView} returns
	 * null, as the real one does for a view it no longer has).
	 *
	 * <p>Mutation: deleting the {@code view == null} check in {@code iconAnchor} threw a
	 * {@code NullPointerException} out of {@code render} and this went red.
	 */
	@Test
	public void aProjectionThatFailsDrawsNothingRatherThanThrowing()
	{
		EntityDefinition redeemer = citizen(3220, 3421, "Redemption");
		spawn(redeemer);

		DrawRecordingOverlay overlay = new DrawRecordingOverlay();
		assertNull("the real projection has to fail for this fixture, or the test proves nothing",
			overlay.iconAnchor(scene.wrapperFor(redeemer).getRenderLocation()));

		overlay.render(graphics);
		assertTrue("a failed projection draws nothing", overlay.drawn.isEmpty());
	}

	/**
	 * Before the client has loaded its sprites there is nothing to draw, and the next frame
	 * asks again; once an icon has loaded it is kept, so a frame costs no sprite lookup.
	 *
	 * <p>Mutations: keeping whatever the first ask returned, null included, left the icon
	 * undrawn after the sprites loaded and the draw assertion went red; not caching at all
	 * turned the call-count assertion red.
	 */
	@Test
	public void anIconIsAskedForUntilItLoadsAndThenKept()
	{
		spawn(citizen(3220, 3421, "Redemption"));

		RecordingOverlay overlay = new RecordingOverlay();
		overlay.spritesLoaded = false;
		overlay.render(graphics);
		overlay.render(graphics);
		assertTrue("nothing to draw yet", overlay.drawn.isEmpty());
		assertEquals("asked on each frame", 2, overlay.spriteRequests);

		overlay.spritesLoaded = true;
		overlay.render(graphics);
		overlay.render(graphics);
		overlay.render(graphics);
		assertEquals("drawn on every frame once it has loaded", 3, overlay.drawn.size());
		assertSame(sprites.get(OverheadPrayer.Redemption), overlay.drawn.get(0));
		assertEquals("and asked for once more, then kept", 3, overlay.spriteRequests);
	}

	/**
	 * Each prayer is drawn from its own frame of the headicon archive, through the real
	 * {@code sprite()}: only the {@code SpriteManager} lookup under it is stood in for, and
	 * it records what it was asked. Six carriers, one per prayer, and the Redemption one
	 * named outright, because that is the icon the shipped data uses.
	 *
	 * <p>Written after a review of the overlay's first pass (2026-10-15) found
	 * {@code sprite()} itself untested: every other test here overrides it, so making it
	 * ask for frame 0 whatever the prayer left the suite green. Mutations, each red here:
	 * asking for frame 0 every time (every carrier draws the sword, and frames 1 to 5 are
	 * never asked for); asking archive 0 instead of {@link OverheadPrayer#SPRITE_ARCHIVE};
	 * and passing the frame plus one.
	 */
	@Test
	public void eachPrayerIsDrawnFromItsOwnFrameOfTheHeadiconArchive()
	{
		Map<OverheadPrayer, EntityDefinition> carriers = new EnumMap<>(OverheadPrayer.class);
		int x = 3216;
		for (OverheadPrayer prayer : OverheadPrayer.values())
		{
			carriers.put(prayer, citizen(x++, 3421, prayer.name()));
		}
		spawn(carriers.values().toArray(new EntityDefinition[0]));

		// One distinct image per frame of the real archive, nothing for any other archive.
		Map<Integer, BufferedImage> frames = new HashMap<>();
		List<String> asked = new ArrayList<>();
		BiFunction<Integer, Integer, BufferedImage> lookup = (archive, frame) ->
		{
			asked.add(archive + "/" + frame);
			return archive == SpriteID.HEADICONS_PRAYER
				? frames.computeIfAbsent(frame, f -> new BufferedImage(25, 25, BufferedImage.TYPE_INT_ARGB))
				: null;
		};

		LookupOverlay overlay = new LookupOverlay(lookup);
		overlay.render(graphics);

		TreeSet<String> expected = new TreeSet<>();
		for (int frame = 0; frame <= 5; frame++)
		{
			expected.add(SpriteID.HEADICONS_PRAYER + "/" + frame);
		}
		assertEquals("one ask per prayer, each for its own frame of the headicon archive",
			expected, new TreeSet<>(asked));
		assertEquals("and each asked once", 6, asked.size());

		for (Map.Entry<OverheadPrayer, EntityDefinition> carrier : carriers.entrySet())
		{
			LocalPoint at = scene.wrapperFor(carrier.getValue()).getRenderLocation();
			assertSame(carrier.getKey() + " draws its own frame",
				frames.get(carrier.getKey().getSpriteFrame()), overlay.drawnAt.get(at));
		}
		LocalPoint redeemer = scene.wrapperFor(carriers.get(OverheadPrayer.Redemption)).getRenderLocation();
		assertNotNull("the heart has to have been asked for", frames.get(5));
		assertSame("Redemption is frame 5 of the headicon archive, the heart", frames.get(5),
			overlay.drawnAt.get(redeemer));
	}

	// --- helpers ------------------------------------------------------------

	private EntityDefinition citizen(int x, int y, @Nullable String prayer)
	{
		EntityDefinition definition = EntityDefinition.fromRecord(record(x, y, prayer), VARROCK_NORTH);
		assertNotNull(definition);
		return definition;
	}

	private EntityRecord record(int x, int y, @Nullable String prayer)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StationaryCitizen";
		record.name = "Pilgrim " + (++uuids);
		record.uuid = String.format("00000000-0000-4000-8000-%012d", 9000 + uuids);
		record.worldLocation = point(x, y);
		record.modelIds = new int[]{100};
		record.overheadPrayer = prayer;
		return record;
	}

	private static PointRecord point(int x, int y)
	{
		PointRecord p = new PointRecord();
		p.x = x;
		p.y = y;
		p.plane = 0;
		return p;
	}

	private void spawn(EntityDefinition... entities)
	{
		regions.file(VARROCK_NORTH, entities);
		scene.syncRegions(view);
		scene.updateVisibility(PLAYER, view);
		assertEquals("the fixture has to actually spawn", entities.length, scene.countActive());
	}

	/** All three seams replaced: a sprite per prayer, a fixed anchor, and a recorded draw. */
	private final class RecordingOverlay extends OverheadPrayerOverlay
	{
		private final List<BufferedImage> drawn = new ArrayList<>();
		private final List<int[]> corners = new ArrayList<>();
		private final List<LocalPoint> projectedAt = new ArrayList<>();
		private boolean spritesLoaded = true;
		private int spriteRequests;

		private RecordingOverlay()
		{
			super(null, client, scene, (archive, frame) -> null);
		}

		@Override
		@Nullable
		BufferedImage sprite(OverheadPrayer prayer)
		{
			spriteRequests++;
			return spritesLoaded ? sprites.get(prayer) : null;
		}

		@Override
		@Nullable
		Point iconAnchor(LocalPoint at)
		{
			projectedAt.add(at);
			return ANCHOR;
		}

		@Override
		void drawIcon(Graphics2D graphics, BufferedImage icon, int x, int y)
		{
			drawn.add(icon);
			corners.add(new int[]{x, y});
		}
	}

	/**
	 * The real {@code sprite()} over a stand-in lookup. The projection is the identity on
	 * the render location, so each draw can be traced back to the carrier it is for.
	 */
	private final class LookupOverlay extends OverheadPrayerOverlay
	{
		private final Map<LocalPoint, BufferedImage> drawnAt = new HashMap<>();
		private final Map<String, LocalPoint> anchors = new HashMap<>();

		private LookupOverlay(BiFunction<Integer, Integer, BufferedImage> lookup)
		{
			super(null, client, scene, lookup);
		}

		@Override
		@Nullable
		Point iconAnchor(LocalPoint at)
		{
			anchors.put(at.getX() + "," + at.getY(), at);
			return new Point(at.getX(), at.getY());
		}

		@Override
		void drawIcon(Graphics2D graphics, BufferedImage icon, int x, int y)
		{
			// Undo the centring and the lift to find the anchor this icon stood on.
			drawnAt.put(anchors.get((x + icon.getWidth() / 2) + "," + (y + icon.getHeight())), icon);
		}
	}

	/** The real projection; only the sprite and the draw are stood in for. */
	private final class DrawRecordingOverlay extends OverheadPrayerOverlay
	{
		private final List<BufferedImage> drawn = new ArrayList<>();

		private DrawRecordingOverlay()
		{
			super(null, client, scene, (archive, frame) -> null);
		}

		@Override
		BufferedImage sprite(OverheadPrayer prayer)
		{
			return sprites.get(prayer);
		}

		@Override
		void drawIcon(Graphics2D graphics, BufferedImage icon, int x, int y)
		{
			drawn.add(icon);
		}
	}
}
