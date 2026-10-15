package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static com.matthewmariner.livelycities.Strollers.route;
import static com.matthewmariner.livelycities.Strollers.stroller;
import static com.matthewmariner.livelycities.Strollers.waypoint;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Strollers in a scene: judged, placed, heard and clicked where their route has them
 * rather than where they were authored, kept in step by the scene's clock, and never
 * copied into echoes.
 *
 * <p>The fixtures pair walkers whose authored tiles are identical, or nearly, and whose
 * live tiles are not — so any rule that still measured from the authored tile could not
 * tell the two apart and goes red. Each test names the mutation it was run against.
 *
 * <p>Region 12852 is Varrock's southern square, x 3200-3263 and y 3328-3391, as in
 * {@link EntitySceneTest}.
 */
public class StrollingSceneTest
{
	private static final int VARROCK_SOUTH = 12852;
	private static final WorldPoint PLAYER = new WorldPoint(3225, 3360, 0);
	private static final Point MOUSE = new Point(400, 300);

	private FakeClient client;
	private FakeRegions regions;
	private FakeConfig config;
	private EntityScene scene;
	private FakeWorldView view;

	@Before
	public void setUp()
	{
		client = new FakeClient();
		regions = new FakeRegions();
		config = new FakeConfig();
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(new WorldPoint(3225, 3350, 0), VARROCK_SOUTH);
	}

	/**
	 * Thirty tiles north from the anchor at 3225,3330 to 3225,3360, ten ticks standing
	 * there, and thirty tiles back: a 70-tick lap. Phase 0 starts a walker on the anchor;
	 * phase 30 starts it at the far end, where it pauses until tick 40.
	 */
	private static CitizenRoute line()
	{
		return route("line",
			waypoint(3225, 3330, 0),
			waypoint(3225, 3360, 0, 10));
	}

	/** A loop around the player that never stands still for long, for the clock tests. */
	private static CitizenRoute block()
	{
		return route("block",
			waypoint(3220, 3355, 0),
			waypoint(3230, 3355, 0),
			waypoint(3230, 3365, 0, 2),
			waypoint(3220, 3365, 0));
	}

	private LivelyEntity wrapper(EntityDefinition definition)
	{
		LivelyEntity wrapper = scene.wrapperFor(definition);
		assertNotNull("the scene should be holding a wrapper for this definition", wrapper);
		return wrapper;
	}

	private CitizenStroll strollOf(EntityDefinition definition)
	{
		CitizenStroll stroll = wrapper(definition).getStroll();
		assertNotNull(stroll);
		return stroll;
	}

	// --- live position, not anchor ------------------------------------------

	/**
	 * <b>A stroller is culled on the tile its route has it on, not on the tile it was
	 * authored on</b> — in both directions. Two walkers share an anchor; one is on it and
	 * the other is thirty tiles up the route. Standing at either end of the route, the
	 * player gets the walker at that end and not the other, though their anchors are the
	 * same tile and the cull radius is five.
	 *
	 * <p>Mutation: judging candidacy on {@code getDefinition().getWorldLocation()} again —
	 * red at both ends (the two walkers then always agree).
	 */
	@Test
	public void aStrollerIsCulledOnItsLiveTileAndNotOnItsAnchor()
	{
		config.setCullRadius(RenderPolicy.MIN_CULL_RADIUS);
		CitizenRoute route = line();
		EntityDefinition atTheAnchor = stroller(VARROCK_SOUTH, route, 3225, 3330, 0, 0);
		EntityDefinition upTheRoute = stroller(VARROCK_SOUTH, route, 3225, 3330, 30, 0);
		regions.file(VARROCK_SOUTH, atTheAnchor, upTheRoute);
		scene.syncRegions(view);

		WorldPoint farEnd = new WorldPoint(3227, 3360, 0);
		scene.updateVisibility(farEnd, view);
		assertTrue("its live tile is two tiles away, its anchor thirty",
			wrapper(upTheRoute).isActive());
		assertFalse("its live tile is its anchor, thirty tiles away",
			wrapper(atTheAnchor).isActive());

		WorldPoint anchorEnd = new WorldPoint(3227, 3330, 0);
		scene.updateVisibility(anchorEnd, view);
		assertFalse("its anchor is two tiles away, its live tile thirty",
			wrapper(upTheRoute).isActive());
		assertTrue(wrapper(atTheAnchor).isActive());
		assertEquals("neither was ever out of scope — only the cull decided", 2, scene.getInScopeCount());
	}

	/**
	 * <b>At the active-object cap, a stroller is ranked by where it is.</b> A crowd of
	 * one fewer than the cap stands twelve to seventeen tiles from the player, so
	 * exactly one slot is left for two contenders: a stroller whose route has it two
	 * tiles from the player, and a citizen standing still twenty tiles away. The
	 * stroller's anchor is thirty tiles away, further than either. Measured from where
	 * it is, the stroller is the nearest thing in the scene and takes the slot; measured
	 * from its anchor it would come last and the static citizen would take it instead.
	 *
	 * <p>Mutation: sorting the candidates in {@code EntityScene.updateVisibility} by
	 * {@code getDefinition().getWorldLocation()} again instead of {@code currentTile()} —
	 * red (the stroller is deferred and the far citizen is drawn).
	 */
	@Test
	public void atTheCapAStrollerIsRankedByItsLiveTileAndNotItsAnchor()
	{
		config.setCullRadius(RenderPolicy.DEFAULT_CULL_RADIUS);
		WorldPoint player = new WorldPoint(3227, 3360, 0);

		List<EntityDefinition> everyone = new ArrayList<>(
			regions.crowd(VARROCK_SOUTH, 3210, 3350, RenderPolicy.MAX_ACTIVE_OBJECTS - 1));
		for (EntityDefinition filler : everyone)
		{
			int distance = RenderPolicy.tileDistance(player, filler.getWorldLocation());
			assertTrue("the crowd has to sit between the two contenders: " + distance,
				distance > 2 && distance < 20);
		}

		EntityDefinition walker = stroller(VARROCK_SOUTH, line(), 3225, 3330, 30, 0);
		EntityDefinition standing = regions.citizen(VARROCK_SOUTH, 3227, 3340, 0);
		everyone.add(walker);
		everyone.add(standing);
		regions.file(VARROCK_SOUTH, everyone);
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, player, view);

		assertEquals("live tile two away", 2, RenderPolicy.tileDistance(player, strollOf(walker).currentTile()));
		assertEquals("anchor thirty away", 30, RenderPolicy.tileDistance(player, walker.getWorldLocation()));
		assertEquals(20, RenderPolicy.tileDistance(player, standing.getWorldLocation()));

		assertEquals("the cap has to bind, or this proves nothing",
			RenderPolicy.MAX_ACTIVE_OBJECTS, client.registeredCount());
		assertTrue("the stroller beside the player takes the last slot", wrapper(walker).isActive());
		assertFalse("so the citizen twenty tiles away waits", wrapper(standing).isActive());
	}

	/**
	 * <b>A stroller spawns on its live route tile, in its lane</b> — not on its anchor,
	 * which is thirty tiles away down the route.
	 *
	 * <p>Mutation: spawning a stroller at {@code LocalPoint.fromWorld} of its authored
	 * tile, as for a citizen that stands still — red.
	 */
	@Test
	public void aStrollerSpawnsOnItsLiveRouteTileInItsLane()
	{
		CitizenRoute route = line();
		EntityDefinition walker = stroller(VARROCK_SOUTH, route, 3225, 3330, 30, 1);
		regions.file(VARROCK_SOUTH, walker);
		scene.syncRegions(view);
		scene.updateVisibility(PLAYER, view);
		assertTrue(wrapper(walker).isActive());

		WorldPoint live = new WorldPoint(3225, 3360, 0);
		assertEquals(live, strollOf(walker).currentTile());

		// It arrived walking north, so its right hand — lane +1 — is east.
		LocalPoint centre = LocalPoint.fromWorld(view, live);
		LocalPoint placed = wrapper(walker).getRenderLocation();
		assertNotNull(centre);
		assertNotNull(placed);
		assertEquals(centre.getX() + CitizenStroll.LANE_OFFSET, placed.getX());
		assertEquals(centre.getY(), placed.getY());
	}

	/**
	 * <b>A culled stroller comes back when its route brings it back</b>, and an active
	 * one is stepped by the scene's clock. Three laps of a 70-tick line with the player
	 * near one end and a five-tile radius: after every game tick the walker is on screen
	 * exactly when the tile the visibility pass judged it on was in range, and an active
	 * walker stands on the tile the clock says.
	 *
	 * <p>Mutations: not seeking in-scope strollers in the visibility pass — red (it starts
	 * out of range and, never stepped while hidden, never comes back); not seeking in the
	 * step — red (an active walker lags the clock by a tick); culling on the anchor — red.
	 */
	@Test
	public void aCulledStrollerComesBackWhenItsRouteBringsItBack()
	{
		config.setCullRadius(RenderPolicy.MIN_CULL_RADIUS);
		CitizenRoute route = line();
		EntityDefinition walker = stroller(VARROCK_SOUTH, route, 3225, 3330, 0, 0);
		regions.file(VARROCK_SOUTH, walker);
		scene.syncRegions(view);

		WorldPoint player = new WorldPoint(3225, 3362, 0);
		int arrivals = 0;
		int departures = 0;
		boolean wasActive = false;
		for (int tick = 0; tick < 3 * route.length(); tick++)
		{
			long judgedAt = scene.getSceneTick();
			scene.onGameTick(player, view);

			boolean inRange = RenderPolicy.tileDistance(player, route.tileAt(judgedAt))
				<= RenderPolicy.MIN_CULL_RADIUS;
			boolean active = wrapper(walker).isActive();
			assertEquals("tick " + tick, inRange, active);
			if (active)
			{
				assertEquals("tick " + tick + ": an active walker is where the clock says",
					route.tileAt(scene.getSceneTick()), strollOf(walker).currentTile());
			}

			arrivals += active && !wasActive ? 1 : 0;
			departures += !active && wasActive ? 1 : 0;
			wasActive = active;
		}

		assertEquals("it comes into range once a lap", 3, arrivals);
		assertEquals("and leaves it once a lap", 3, departures);
	}

	/**
	 * <b>Partners never drift apart</b>, even when one of them is off the screen for a
	 * while. Two walkers share a route and a phase; one is hidden for seven game ticks
	 * while the other walks on, and when it is brought back it is on its partner's tile
	 * — where the clock says — not on the tile it was hidden on. It is placed there too,
	 * in its own lane, and the two then stay together tick for tick.
	 *
	 * <p>Mutation: not seeking in-scope strollers in the visibility pass — red (it comes
	 * back seven tiles behind, on the tile it was hidden on).
	 */
	@Test
	public void partnersStayInStepWhenOneOfThemIsOffTheScreen()
	{
		CitizenRoute route = block();
		EntityDefinition left = stroller(VARROCK_SOUTH, route, 3225, 3360, 4, -1);
		EntityDefinition right = stroller(VARROCK_SOUTH, route, 3225, 3360, 4, 1);
		regions.file(VARROCK_SOUTH, left, right);
		scene.syncRegions(view);
		for (int tick = 0; tick < 5; tick++)
		{
			scene.onGameTick(PLAYER, view);
		}
		assertTrue(wrapper(left).isActive() && wrapper(right).isActive());

		config.overrides().hide(right);
		scene.onSettingsChanged(PLAYER, view);
		assertFalse("hidden", wrapper(right).isActive());
		WorldPoint hiddenOn = strollOf(right).currentTile();

		for (int tick = 0; tick < 7; tick++)
		{
			scene.onGameTick(PLAYER, view);
		}
		assertNotEquals("the fixture has to have walked its partner on", hiddenOn, strollOf(left).currentTile());

		config.overrides().unhide(right.getUuid());
		scene.onSettingsChanged(PLAYER, view);
		assertTrue("back", wrapper(right).isActive());
		assertEquals("on its partner's tile, not the one it was hidden on",
			strollOf(left).currentTile(), strollOf(right).currentTile());

		LocalPoint placed = wrapper(right).getRenderLocation();
		LocalPoint expected = strollOf(right).localPoint(view, 1f);
		assertNotNull(placed);
		assertNotNull(expected);
		assertEquals("and placed there, in its lane", expected.getX(), placed.getX());
		assertEquals(expected.getY(), placed.getY());

		for (int tick = 0; tick < 2 * route.length(); tick++)
		{
			scene.onGameTick(PLAYER, view);
			assertEquals("tick " + tick, strollOf(left).currentTile(), strollOf(right).currentTile());
		}
	}

	/**
	 * <b>The scene draws, faces and animates a stroller the way it is going.</b> Over two
	 * laps, after every game tick: the object faces the walker's direction of travel, it
	 * plays the walk while stepping and the idle while pausing, and the frame pass slides
	 * it between tiles, in its lane, to exactly where the walker says it is at that
	 * fraction of the tick.
	 *
	 * <p>Mutations, each red: leaving strollers off the per-frame list; the frame pass
	 * skipping a stroller; not writing a stroller's orientation in {@code advanceTick};
	 * judging "is it moving?" by the wander walk alone (so a stroller only ever idles).
	 */
	@Test
	public void aStrollerIsDrawnFacedAndAnimatedTheWayItIsGoing()
	{
		CitizenRoute route = block();
		EntityDefinition walker = stroller(VARROCK_SOUTH, route, 3225, 3360, 0, 1);
		regions.file(VARROCK_SOUTH, walker);
		scene.syncRegions(view);
		scene.onGameTick(PLAYER, view);
		assertEquals("a stroller is on the per-frame list", 1, scene.getWalkerCount());

		int slid = 0;
		int idled = 0;
		for (int tick = 0; tick < 2 * route.length(); tick++)
		{
			scene.onGameTick(PLAYER, view);
			LivelyEntity wrapper = wrapper(walker);
			CitizenStroll stroll = strollOf(walker);

			assertEquals("tick " + tick, stroll.getOrientation(), wrapper.getRenderOrientation());
			LivelyAnimation expected = stroll.isMoving() ? LivelyAnimation.HumanWalk : LivelyAnimation.HumanIdle;
			assertNotNull(wrapper.getInstalledController());
			assertEquals("tick " + tick, expected.getId(), wrapper.getInstalledController().getAnimation().getId());
			idled += stroll.isMoving() ? 0 : 1;

			scene.onFrame(view, 0.25f);
			LocalPoint early = wrapper.getRenderLocation();
			assertEquals("tick " + tick, stroll.localPoint(view, 0.25f), early);
			scene.onFrame(view, 0.75f);
			LocalPoint late = wrapper.getRenderLocation();
			assertEquals("tick " + tick, stroll.localPoint(view, 0.75f), late);
			slid += early.equals(late) ? 0 : 1;
		}

		assertTrue("the fixture has to walk", slid > route.length());
		assertEquals("and to pause, twice a lap for two ticks", 4, idled);
	}

	/**
	 * <b>A settings change cannot move a stroller</b>, for the reason it cannot move a
	 * wanderer: it runs the visibility pass, and a setting is not a game tick. A stroller
	 * is re-seeked on every pass, so this is the guard on the clock that seek reads.
	 *
	 * <p>Mutation: advancing the scene's clock in {@code updateVisibility} rather than in
	 * {@code onGameTick} — red.
	 */
	@Test
	public void aSettingsChangeDoesNotMoveAStroller()
	{
		EntityDefinition walker = stroller(VARROCK_SOUTH, block(), 3225, 3360, 0, 0);
		regions.file(VARROCK_SOUTH, walker);
		scene.syncRegions(view);
		for (int tick = 0; tick < 9; tick++)
		{
			scene.onGameTick(PLAYER, view);
		}

		long clock = scene.getSceneTick();
		WorldPoint tile = strollOf(walker).currentTile();
		for (int change = 0; change < 24; change++)
		{
			scene.onSettingsChanged(PLAYER, view);
		}

		assertEquals("two dozen settings changes are not two dozen ticks", clock, scene.getSceneTick());
		assertEquals(tile, strollOf(walker).currentTile());
		assertEquals("one game tick is one tick", clock + 1, nextTick());
	}

	private long nextTick()
	{
		scene.onGameTick(PLAYER, view);
		return scene.getSceneTick();
	}

	/**
	 * <b>A stroller talks when its live tile is within the chatter radius</b>, whatever
	 * its anchor says. One walker paces a short beat beside the player from an anchor
	 * twenty-five tiles away; another paces twenty-one tiles away from an anchor next to
	 * the player. With a five-tile radius, the first talks and the second never does,
	 * though both are on screen the whole time.
	 *
	 * <p>Mutation: measuring the chatter radius from {@code getDefinition().getWorldLocation()}
	 * again — red (the first never talks and the second does).
	 */
	@Test
	public void aStrollerTalksByWhereItIsAndNotWhereItWasAuthored()
	{
		config.setChatterRadius(5).setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS);
		CitizenRoute beside = route("beside",
			waypoint(3224, 3361, 0, 50), waypoint(3226, 3361, 0, 50));
		CitizenRoute away = route("away",
			waypoint(3224, 3381, 0, 50), waypoint(3226, 3381, 0, 50));

		EntityRecord nearRecord = Strollers.record(3225, 3385, 0, "beside", 0, 0);
		nearRecord.remarks = new String[]{"Lovely day for it."};
		EntityRecord farRecord = Strollers.record(3226, 3361, 0, "away", 0, 0);
		farRecord.remarks = new String[]{"Can you hear me from there?"};
		EntityDefinition near = Strollers.define(VARROCK_SOUTH, nearRecord, beside, away);
		EntityDefinition far = Strollers.define(VARROCK_SOUTH, farRecord, beside, away);
		assertSame(beside, near.getRoute());
		assertSame(away, far.getRoute());

		regions.file(VARROCK_SOUTH, near, far);
		scene.syncRegions(view);

		boolean nearTalked = false;
		for (int tick = 0; tick < 1200; tick++)
		{
			scene.onGameTick(PLAYER, view);
			assertTrue("both are on screen throughout, so only the radius can be what decides",
				wrapper(near).isActive() && wrapper(far).isActive());
			nearTalked |= wrapper(near).getRemarks().isTalking();
			assertFalse("tick " + tick + ": a walker 21 tiles away must never talk",
				wrapper(far).getRemarks().isTalking());
		}
		assertTrue("the one beside the player has to talk, or the radius is not what silenced the other",
			nearTalked);
	}

	/**
	 * <b>A stroller is clickable by where it is, not where it was authored.</b> One walker
	 * stands beside the player from an anchor twenty tiles away, the other twenty tiles
	 * away from an anchor beside the player — both on screen, both outside or inside the
	 * menu's fifteen-tile clickbox radius only by their live tiles. With nothing under the
	 * mouse, so that every walker in reach is projected rather than only the nearest hit,
	 * only the first has its clickbox computed; with the mouse on it, it is the one the
	 * menu targets.
	 *
	 * <p>Mutations: measuring the menu's distance gate from
	 * {@code getDefinition().getWorldLocation()} again — red (the second is projected and
	 * the first is not); deleting the distance gate — red (both are projected).
	 */
	@Test
	public void aStrollerIsClickableByWhereItIsAndNotWhereItWasAuthored()
	{
		CitizenRoute beside = route("beside",
			waypoint(3224, 3361, 0, 50), waypoint(3226, 3361, 0, 50));
		CitizenRoute away = route("away",
			waypoint(3224, 3380, 0, 50), waypoint(3226, 3380, 0, 50));
		EntityDefinition near = Strollers.define(VARROCK_SOUTH,
			Strollers.record(3225, 3380, 0, "beside", 0, 0), beside, away);
		EntityDefinition far = Strollers.define(VARROCK_SOUTH,
			Strollers.record(3225, 3361, 0, "away", 0, 0), beside, away);

		regions.file(VARROCK_SOUTH, near, far);
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);
		assertTrue(wrapper(near).isActive() && wrapper(far).isActive());

		client.setLocalPlayer(new FakePlayer(PLAYER));
		client.setTopLevelWorldView(view);
		client.setMouseCanvasPosition(MOUSE);
		client.menu().seedWorldClick();

		RecordingMenu menu = new RecordingMenu();
		menu.hit = false;
		menu.onMenuOpened(client.menuOpened());
		assertEquals("only the walker whose live tile is in reach is projected",
			Arrays.asList(near), menu.projected);

		menu.hit = true;
		menu.onMenuOpened(client.menuOpened());
		assertSame("and it is the one a right-click on it finds", wrapper(near), menu.getTarget());
	}

	// --- echoes ---------------------------------------------------------------

	/**
	 * <b>A stroller never seeds echoes</b> — not one that walks, and not one degraded to
	 * standing still. The fixture is a body the derivation would otherwise copy twice: a
	 * three-pair palette on an ordinary standing figure, which the same record typed
	 * {@code StationaryCitizen} proves by seeding two.
	 *
	 * <p>Mutation: deleting the {@code StrollingCitizen} gate from
	 * {@code CitizenEcho.echoesOfSource} — red.
	 */
	@Test
	public void aStrollerNeverSeedsEchoes()
	{
		CitizenRoute route = block();

		EntityRecord walking = paletted(Strollers.record(3225, 3360, 0, "block", 0, 0));
		EntityRecord degraded = paletted(Strollers.record(3200, 3330, 0, "nowhere", 0, 0));
		EntityRecord standing = paletted(Strollers.record(3240, 3340, 0, null, null, null));
		standing.entityType = "StationaryCitizen";

		EntityDefinition walker = Strollers.define(VARROCK_SOUTH, walking, route);
		EntityDefinition stoodStill = Strollers.define(VARROCK_SOUTH, degraded, route);
		EntityDefinition control = Strollers.define(VARROCK_SOUTH, standing, route);
		assertNotNull(walker.getRoute());
		assertNull(stoodStill.getRoute());

		assertEquals("the control seeds the two a three-pair palette allows, so the body is "
			+ "one the derivation would copy", 2, CitizenEcho.echoesOfRegion(Arrays.asList(control)).size());
		assertTrue("a walking stroller seeds none",
			CitizenEcho.echoesOfRegion(Arrays.asList(walker)).isEmpty());
		assertTrue("nor does one whose route was refused",
			CitizenEcho.echoesOfRegion(Arrays.asList(stoodStill)).isEmpty());

		List<EntityDefinition> echoes = CitizenEcho.echoesOfRegion(Arrays.asList(walker, stoodStill, control));
		for (EntityDefinition echo : echoes)
		{
			assertEquals("in a mixed region only the control is copied",
				control.getUuid(), echo.getEchoSourceUuid());
		}
	}

	private static EntityRecord paletted(EntityRecord record)
	{
		record.modelRecolorFind = new int[]{1, 2, 3};
		record.modelRecolorReplace = new int[]{101, 102, 103};
		return record;
	}

	/** {@link CitizenMenu} with the camera taken out, recording whom it projected. */
	private final class RecordingMenu extends CitizenMenu
	{
		private final List<EntityDefinition> projected = new ArrayList<>();
		private boolean hit = true;

		private RecordingMenu()
		{
			super(client, scene, config.overrides());
		}

		@Override
		@Nullable
		Shape clickbox(LivelyEntity entity, WorldView worldView)
		{
			projected.add(entity.getDefinition());
			return hit
				? new Rectangle(MOUSE.getX() - 10, MOUSE.getY() - 10, 20, 20)
				: new Rectangle(-500, -500, 20, 20);
		}
	}
}
