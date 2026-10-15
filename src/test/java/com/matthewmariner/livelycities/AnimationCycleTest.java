package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.AnimationController;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * {@code animationCycle}: a record's animations played in order, each once to its end,
 * then the next, looping back to the first — what turns the Falador multicannon through
 * a full circle on its eight 45-degree turn sequences.
 *
 * <p>The validation half reads the record; the playback half drives a real
 * {@code AnimationController} through {@link FakeRuneLiteObject#tick}, standing in for
 * the client's per-frame tick of every registered object, against {@link FakeAnimation}s
 * whose frame lengths differ from entry to entry. Equal lengths could not tell "advanced
 * when this one ended" from "advanced on a timer".
 *
 * <p>The arithmetic every expected tick below rests on is {@code AnimationController}'s
 * own, read from the 1.13.2 bytecode: {@code tick(n)} adds {@code n} to an elapsed count
 * and moves to the next frame only once that count <i>exceeds</i> the current frame's
 * length, and the controller calls {@code onFinished} when it moves past the last frame;
 * {@code setAnimation} zeroes both counts. So an entry whose frames last
 * {@code l0 .. lk} client ticks is on screen for {@code l0 + .. + lk + 1} client ticks
 * from the moment it is handed over — {@link #clientTicksOnScreen}.
 */
public class AnimationCycleTest
{
	private static final int REGION = 12852;
	private static final WorldPoint PLAYER = new WorldPoint(3225, 3360, 0);

	/** Three entries of three different lengths, all on the cannon's rig. */
	private static final int[] N_FRAMES = {2, 3, 4};
	private static final int[] NE_FRAMES = {5, 1};
	private static final int[] E_FRAMES = {1, 1, 1, 1};

	private FakeClient client;
	private FakeWorldView view;

	@Before
	public void setUp()
	{
		client = new FakeClient()
			.withAnimationFrames(LivelyAnimation.McannonNTurn.getId(), N_FRAMES)
			.withAnimationFrames(LivelyAnimation.McannonNeTurn.getId(), NE_FRAMES)
			.withAnimationFrames(LivelyAnimation.McannonETurn.getId(), E_FRAMES);
		view = FakeWorldView.around(PLAYER, REGION);
	}

	// --- validation ----------------------------------------------------------

	/**
	 * The cycle is kept in the order it was written, and it replaces the idle: a record
	 * carrying both plays the cycle, and says so.
	 *
	 * <p>Mutations: deleting {@code idle = null} in {@code EntityDefinition.fromRecord}
	 * left the idle in place and the {@code assertNull} went red; deleting the warning
	 * turned the {@code warned} assertion red; sorting the cycle by enum order before
	 * keeping it (NE was declared after N, E after NE, so the fixture is written NE, E, N
	 * to make that visible) turned the order assertion red.
	 */
	@Test
	public void aCycleIsKeptInItsWrittenOrderAndReplacesTheIdleWithAWarning()
	{
		EntityRecord record = cannonRecord("McannonNeTurn", "McannonETurn", "McannonNTurn");
		record.idleAnimation = "HumanIdle";

		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			EntityDefinition definition = EntityDefinition.fromRecord(record, REGION);
			assertNotNull(definition);

			assertEquals(Arrays.asList(LivelyAnimation.McannonNeTurn, LivelyAnimation.McannonETurn,
				LivelyAnimation.McannonNTurn), definition.getAnimationCycle());
			assertNull("the cycle replaces the idle", definition.getIdleAnimation());
			assertTrue(log.warnings().toString(),
				log.warned("carries both animationCycle and idleAnimation 'HumanIdle' — the cycle wins"));
			assertEquals("one warning, for the one authoring mistake", 1, log.warnings().size());
		}
	}

	/**
	 * One blank or unknown entry refuses the whole cycle — a cycle with a hole in it is a
	 * different motion — and the record falls back to its idle. An empty array is ignored
	 * with a warning too. None of it costs the record.
	 *
	 * <p>Mutation: keeping the entries that did resolve (a {@code continue} in place of the
	 * whole-cycle refusal) left a two-entry cycle and the first {@code isEmpty} assertion
	 * went red.
	 */
	@Test
	public void anEntryThatDoesNotResolveRefusesTheWholeCycle()
	{
		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			EntityRecord typo = cannonRecord("McannonNTurn", "McannonNorthEastTurn", "McannonETurn");
			typo.idleAnimation = "HumanIdle";
			EntityDefinition definition = EntityDefinition.fromRecord(typo, REGION);
			assertNotNull("a bad cycle must not cost the record", definition);
			assertTrue("no partial cycle", definition.getAnimationCycle().isEmpty());
			assertEquals("so the idle stays", LivelyAnimation.HumanIdle, definition.getIdleAnimation());
			assertTrue(log.warnings().toString(), log.warned("'McannonNorthEastTurn'"));
			assertFalse("and the cycle-wins warning is not given for a cycle that did not survive",
				log.warned("the cycle wins"));

			log.clear();
			EntityDefinition blank = EntityDefinition.fromRecord(cannonRecord("McannonNTurn", " ", null), REGION);
			assertNotNull(blank);
			assertTrue(blank.getAnimationCycle().isEmpty());
			assertTrue(log.warnings().toString(), log.warned("[' ', null]"));

			log.clear();
			EntityDefinition empty = EntityDefinition.fromRecord(cannonRecord(), REGION);
			assertNotNull(empty);
			assertTrue(empty.getAnimationCycle().isEmpty());
			assertTrue(log.warnings().toString(), log.warned("animationCycle is empty"));
		}
	}

	/**
	 * The field arrives through the real JSON path: a string array in the record, on a
	 * piece of scenery, which is what the multicannon is.
	 */
	@Test
	public void aCycleIsReadFromTheRegionFileOnScenery()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected(), "TestRegionData/");
		String json = "{\"version\": 0.8, \"sceneryRoster\": [{\"entityType\": \"Scenery\","
			+ " \"uuid\": \"aaaaaaaa-0000-4000-8000-000000016061\","
			+ " \"worldLocation\": {\"x\": 3225, \"y\": 3358, \"plane\": 0}, \"modelIds\": [2328],"
			+ " \"animationCycle\": [\"McannonNTurn\", \"McannonNeTurn\"]}]}";

		RegionDefinition region = loader.parse(new StringReader(json), REGION);
		assertNotNull(region);
		assertEquals(1, region.getEntityCount());
		assertEquals(Arrays.asList(LivelyAnimation.McannonNTurn, LivelyAnimation.McannonNeTurn),
			region.getEntities().get(0).getAnimationCycle());
	}

	// --- playback ------------------------------------------------------------

	/**
	 * Each entry plays once, to its real end, and hands over to the next in the order
	 * written; after the last comes the first again. One controller does all of it,
	 * installed once, and only the client's tick moves it.
	 *
	 * <p>Mutations, each red here:
	 * <ul>
	 *   <li><b>Wrong order</b> — stepping {@code cyclePosition} backwards: N was followed
	 *       by E.</li>
	 *   <li><b>A cycle that never advances</b> — {@code setOnFinished(AnimationController::loop)}
	 *       in {@code cycling}: N played forever.</li>
	 *   <li><b>Advancing early</b>, two ways. Starting each incoming entry one frame in
	 *       ({@code controller.setFrame(1)} after the {@code setAnimation} in
	 *       {@code advanceCycle}), which ends it a frame early: "from its first frame" went
	 *       red. And advancing once per game tick rather than when an entry ends, which is
	 *       {@link #gameTicksAloneNeverAdvanceTheCycle}'s, since only the scene calls
	 *       anything per game tick.</li>
	 *   <li>Handing the controller to the object again on every hand-over — the install
	 *       count went red.</li>
	 * </ul>
	 */
	@Test
	public void eachEntryPlaysOnceToItsRealEndThenTheNextInOrderLoopingBack()
	{
		LivelyEntity cannon = new LivelyEntity(client,
			definition(cannonRecord("McannonNTurn", "McannonNeTurn", "McannonETurn")));
		assertTrue(cannon.spawn(view));
		FakeRuneLiteObject object = client.lastObject();
		AnimationController controller = cannon.getInstalledController();
		assertNotNull("all three loaded, so the cycle is installed", controller);
		assertEquals(LivelyAnimation.McannonNTurn.getId(), controller.getAnimation().getId());

		int[][] lengths = {N_FRAMES, NE_FRAMES, E_FRAMES};
		LivelyAnimation[] order = {LivelyAnimation.McannonNTurn, LivelyAnimation.McannonNeTurn,
			LivelyAnimation.McannonETurn};

		// Two laps and a bit, one client tick at a time.
		int ticks = 0;
		for (int lap = 0; lap < 2; lap++)
		{
			for (int entry = 0; entry < order.length; entry++)
			{
				int onScreen = clientTicksOnScreen(lengths[entry]);
				List<Integer> framesShown = new ArrayList<>();
				for (int t = 0; t < onScreen - 1; t++)
				{
					object.tick(1);
					ticks++;
					assertSame("one controller for the whole cycle", controller, cannon.getInstalledController());
					assertEquals("tick " + ticks + ": still " + order[entry] + ", lap " + lap,
						order[entry].getId(), controller.getAnimation().getId());
					if (framesShown.isEmpty() || framesShown.get(framesShown.size() - 1) != controller.getFrame())
					{
						framesShown.add(controller.getFrame());
					}
				}
				assertEquals(order[entry] + " showed every one of its frames before handing over",
					lengths[entry].length, framesShown.size());
				assertEquals(order[entry] + " was on its last frame",
					(Integer) (lengths[entry].length - 1), framesShown.get(framesShown.size() - 1));

				// The tick that runs the last frame out is the tick that hands over.
				object.tick(1);
				ticks++;
				LivelyAnimation next = order[(entry + 1) % order.length];
				assertEquals("tick " + ticks + ": " + order[entry] + " ended, so " + next + " starts",
					next.getId(), controller.getAnimation().getId());
				assertEquals("from its first frame", 0, controller.getFrame());
			}
		}

		assertEquals("installed once, when it spawned", 1, object.animationControllerInstalls());
		assertEquals("every tick was the client's — the plugin never ticks an object itself",
			ticks, object.tickCalls());
		assertEquals("and each entry was loaded once, up front", 3, client.animationsLoaded().size());
	}

	/**
	 * Game ticks, visibility passes and the frame pass do not move a cycle on: only the
	 * client's tick of the object, through the controller's own sense of when an entry has
	 * ended. A cannon left for a game tick sits on the frame it was on.
	 *
	 * <p>Driven through {@link EntityScene}, because the scene is what would call the wrong
	 * thing. Each entry here outlasts a game tick (8 frames of 5 = 41 client ticks against
	 * 30), so a cycle advanced from the game clock would hand over too soon.
	 *
	 * <p>Mutation: advancing the cycle from {@code LivelyEntity.retryMissingAnimation} —
	 * which the visibility pass calls for every active entity every game tick — moved the
	 * cannon on with no client tick at all and turned the first assertion red.
	 */
	@Test
	public void gameTicksAloneNeverAdvanceTheCycle()
	{
		int[] long8 = {5, 5, 5, 5, 5, 5, 5, 5};
		client.withAnimationFrames(LivelyAnimation.McannonNTurn.getId(), long8)
			.withAnimationFrames(LivelyAnimation.McannonNeTurn.getId(), long8);
		FakeRegions regions = new FakeRegions();
		FakeConfig config = new FakeConfig();
		EntityScene scene = new EntityScene(client, regions, config, config.overrides());
		EntityDefinition cannon = definition(cannonRecord("McannonNTurn", "McannonNeTurn"));
		regions.file(REGION, cannon);
		scene.syncRegions(view);

		scene.onGameTick(PLAYER, view);
		LivelyEntity wrapper = scene.wrapperFor(cannon);
		assertTrue("the fixture has to spawn", wrapper.isActive());
		AnimationController controller = wrapper.getInstalledController();
		assertNotNull(controller);

		for (int gameTick = 0; gameTick < 10; gameTick++)
		{
			scene.onGameTick(PLAYER, view);
			scene.onFrame(view, 0.5f);
		}
		assertEquals("ten game ticks and no client tick: still the first entry",
			LivelyAnimation.McannonNTurn.getId(), controller.getAnimation().getId());
		assertEquals("on its first frame", 0, controller.getFrame());

		// Now the client ticks it, interleaved with game ticks the way the real client
		// does: thirty client ticks to a game tick.
		FakeRuneLiteObject object = client.lastObject();
		int handedOverAt = -1;
		for (int clientTick = 1; clientTick <= 60 && handedOverAt < 0; clientTick++)
		{
			object.tick(1);
			if (controller.getAnimation().getId() != LivelyAnimation.McannonNTurn.getId())
			{
				handedOverAt = clientTick;
			}
			if (clientTick % 30 == 0)
			{
				scene.onGameTick(PLAYER, view);
			}
		}
		assertEquals("the first entry ends when its frames run out, not on a game tick",
			clientTicksOnScreen(long8), handedOverAt);
		assertEquals(LivelyAnimation.McannonNeTurn.getId(), controller.getAnimation().getId());
	}

	/**
	 * All or nothing at load time as well: a cycle one entry of which the client will not
	 * give us spawns the cannon static, retried on the usual budget, and installs the whole
	 * cycle — from its first entry — once every entry loads.
	 *
	 * <p>Mutation: skipping an entry that came back null instead of giving up installed a
	 * two-entry cycle on the spawn and the first {@code assertNull} went red.
	 */
	@Test
	public void aCycleWithAnEntryThatWillNotLoadSpawnsStaticAndIsRetriedWhole()
	{
		client.setUnloadableAnimations(LivelyAnimation.McannonNeTurn.getId());
		LivelyEntity cannon = new LivelyEntity(client,
			definition(cannonRecord("McannonNTurn", "McannonNeTurn", "McannonETurn")));

		assertTrue("the cannon still belongs on its tile", cannon.spawn(view));
		assertNull("no partial cycle is installed", cannon.getInstalledController());
		assertEquals("it asked as far as the entry that missed", Arrays.asList(
			LivelyAnimation.McannonNTurn.getId(), LivelyAnimation.McannonNeTurn.getId()), client.animationsLoaded());

		client.clearUnloadableAnimations();
		for (int pass = 0; pass < LivelyEntity.RETRY_BACKOFF_PASSES; pass++)
		{
			cannon.retryMissingAnimation();
		}

		AnimationController controller = cannon.getInstalledController();
		assertNotNull("once every entry loads, the cycle is installed", controller);
		assertEquals("from its first entry", LivelyAnimation.McannonNTurn.getId(), controller.getAnimation().getId());
		assertEquals("2 on the spawn, 3 on the retry", 5, client.animationsLoaded().size());
	}

	// --- fixtures ------------------------------------------------------------

	/**
	 * How many client ticks an entry with these frame lengths is on screen for, from the
	 * tick it is handed over to the tick it hands over — see the class javadoc.
	 */
	private static int clientTicksOnScreen(int[] frameLengths)
	{
		int sum = 0;
		for (int length : frameLengths)
		{
			sum += length;
		}
		return sum + 1;
	}

	private static EntityRecord cannonRecord(String... cycle)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "Scenery";
		record.uuid = "66666666-6666-4666-8666-666666666666";
		PointRecord at = new PointRecord();
		at.x = 3225;
		at.y = 3358;
		at.plane = 0;
		record.worldLocation = at;
		record.modelIds = new int[]{2328};
		record.animationCycle = cycle;
		return record;
	}

	private static EntityDefinition definition(EntityRecord record)
	{
		EntityDefinition definition = EntityDefinition.fromRecord(record, REGION);
		assertNotNull(definition);
		return definition;
	}
}
