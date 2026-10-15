package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.RouteRecord;
import com.matthewmariner.livelycities.data.WaypointRecord;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static com.matthewmariner.livelycities.Strollers.route;
import static com.matthewmariner.livelycities.Strollers.routeRecord;
import static com.matthewmariner.livelycities.Strollers.waypoint;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A route's loop, expanded: the tile a walker is on at every tick of it.
 *
 * <p>Everything a {@link CitizenStroll} does is a lookup into this expansion, so the
 * expansion is where "a stroller walks the way a wanderer walks" has to be true. Each
 * test below names the mutation of {@link CitizenRoute} it was run against and watched
 * fail.
 */
public class CitizenRouteTest
{
	/**
	 * Three waypoints, no two legs alike: east-north-east, north-north-west and the
	 * long south-south-west leg home, with a pause on the second waypoint. Every leg
	 * has a diagonal part and a straight part, which is what "diagonal first" is about.
	 */
	private static CitizenRoute triangle()
	{
		return route("triangle",
			waypoint(3200, 3200, 0),
			waypoint(3210, 3203, 0, 2),
			waypoint(3205, 3215, 0));
	}

	/**
	 * <b>The loop is stepped by the wanderer's own rule</b>: each tick moves
	 * {@code signum(dx), signum(dy)} towards the next waypoint, so a leg runs diagonally
	 * until one axis lines up and then straight.
	 *
	 * <p>The expected tiles are not produced by the same loop the class runs. They come
	 * from the closed form of that rule — {@code k} ticks into a leg from {@code A} to
	 * {@code B}, each axis has moved {@code min(k, |d|)} towards {@code B} — so a change to
	 * the stepping that the class's own loop would happily agree with still disagrees
	 * here.
	 *
	 * <p>Mutation: stepping x until it lines up and only then y (straight first) — red.
	 */
	@Test
	public void theLoopIsSteppedByTheWanderersOwnRuleDiagonalFirst()
	{
		CitizenRoute route = triangle();
		List<WorldPoint> waypoints = route.getWaypoints();

		List<WorldPoint> expected = new ArrayList<>();
		for (int i = 0; i < waypoints.size(); i++)
		{
			WorldPoint a = waypoints.get(i);
			WorldPoint b = waypoints.get((i + 1) % waypoints.size());
			int dx = b.getX() - a.getX();
			int dy = b.getY() - a.getY();
			int legLength = Math.max(Math.abs(dx), Math.abs(dy));

			for (int r = 0; r <= route.getPauseTicks(i); r++)
			{
				expected.add(a);
			}
			for (int k = 1; k < legLength; k++)
			{
				expected.add(new WorldPoint(
					a.getX() + Integer.signum(dx) * Math.min(k, Math.abs(dx)),
					a.getY() + Integer.signum(dy) * Math.min(k, Math.abs(dy)),
					a.getPlane()));
			}
		}

		assertEquals("10 + 12 + 15 tiles of legs and 2 ticks of pause", 39, route.length());
		assertEquals(expected.size(), route.length());
		for (int t = 0; t < expected.size(); t++)
		{
			assertEquals("tick " + t, expected.get(t), route.tileAt(t));
		}
	}

	/**
	 * <b>One tile per tick, and standing still only where a pause says so.</b> The game
	 * walks a tile a tick; a sequence with a gap in it would teleport the walker, and one
	 * with an unasked-for repeat would stall it.
	 *
	 * <p>Checked across the wrap from the last entry to the first as well, which is the
	 * step a lap ends on.
	 *
	 * <p>Mutation: writing each leg's last tile as well as the next waypoint's arrival,
	 * so every waypoint holds the walker an extra tick — red.
	 */
	@Test
	public void everyTickMovesExactlyOneTileExceptWhereAPauseHoldsIt()
	{
		CitizenRoute route = triangle();
		int standing = 0;
		for (int t = 0; t < route.length(); t++)
		{
			int step = RenderPolicy.tileDistance(route.tileAt(t - 1), route.tileAt(t));
			assertTrue("tick " + t + " moved " + step + " tiles", step <= 1);
			if (step == 0)
			{
				standing++;
			}
		}

		assertEquals("the only ticks spent standing are the authored pause", 2, standing);
	}

	/**
	 * <b>A pause repeats its waypoint's tile for exactly its ticks, and only there.</b>
	 *
	 * <p>Mutation: arriving on a waypoint without its pause ({@code r <= pauses[i]} as
	 * {@code r < 1}) — red.
	 */
	@Test
	public void aPauseHoldsTheWalkerOnItsWaypointForExactlyItsTicks()
	{
		CitizenRoute route = route("pauses",
			waypoint(3200, 3200, 0, 3),
			waypoint(3204, 3200, 0),
			waypoint(3204, 3204, 0, 5));

		assertEquals("4 + 4 + 4 tiles of legs and 3 + 5 ticks of pause", 20, route.length());

		// The first waypoint: arrival plus three.
		for (int t = 0; t <= 3; t++)
		{
			assertEquals("tick " + t, new WorldPoint(3200, 3200, 0), route.tileAt(t));
		}
		assertEquals("and away on the fourth", new WorldPoint(3201, 3200, 0), route.tileAt(4));

		// The second has none: it is arrived at and left on consecutive ticks.
		assertEquals(new WorldPoint(3204, 3200, 0), route.tileAt(7));
		assertEquals(new WorldPoint(3204, 3201, 0), route.tileAt(8));

		// The third: arrival plus five.
		for (int t = 11; t <= 16; t++)
		{
			assertEquals("tick " + t, new WorldPoint(3204, 3204, 0), route.tileAt(t));
		}
		assertEquals(new WorldPoint(3203, 3203, 0), route.tileAt(17));
	}

	/**
	 * <b>Every route is a loop</b>: after the last waypoint the walker heads back to the
	 * first, by the same stepping rule, and arrives there on the tick the next lap begins.
	 *
	 * <p>Mutation: expanding only the legs between consecutive waypoints, with no leg from
	 * the last back to the first — red (the lap ends on the last waypoint and the next
	 * begins three tiles away).
	 */
	@Test
	public void theLoopClosesBackToTheFirstWaypoint()
	{
		CitizenRoute route = route("closing",
			waypoint(3200, 3200, 0),
			waypoint(3203, 3200, 0),
			waypoint(3203, 3203, 0));

		assertEquals("three legs of three", 9, route.length());
		assertEquals("a lap starts on the first waypoint",
			new WorldPoint(3200, 3200, 0), route.tileAt(0));
		assertEquals("the closing leg runs diagonally home",
			new WorldPoint(3202, 3202, 0), route.tileAt(7));
		assertEquals(new WorldPoint(3201, 3201, 0), route.tileAt(8));
		assertEquals("and the lap after it starts on the first waypoint again",
			new WorldPoint(3200, 3200, 0), route.tileAt(9));
	}

	/**
	 * <b>The tile at any tick, before zero or many laps on, is
	 * {@code S[floorMod(t, |S|)]}.</b> The scene's clock starts at zero and a phase can
	 * be anything an author typed, so both directions occur.
	 *
	 * <p>Mutation: {@code tick % length} in place of {@code floorMod} — red (a negative
	 * index on the first negative tick).
	 */
	@Test
	public void theTileAtATickWrapsInBothDirections()
	{
		CitizenRoute route = triangle();
		int n = route.length();
		for (int t = 0; t < n; t++)
		{
			WorldPoint tile = route.tileAt(t);
			assertEquals("one lap on", tile, route.tileAt(t + n));
			assertEquals("a hundred laps on", tile, route.tileAt(t + 100L * n));
			assertEquals("one lap before zero", tile, route.tileAt(t - n));
			assertEquals("a hundred laps before zero", tile, route.tileAt(t - 100L * n));
		}
	}

	/**
	 * <b>A route that cannot be a loop is dropped, with a warning, and nothing
	 * throws.</b> Seven ways, each its own case so a failure names one rule.
	 *
	 * <p>Mutations, each red on its own line: deleting the blank-id check; deleting the
	 * two-waypoint minimum (an empty list then throws building the route); deleting the
	 * not-a-tile check (a waypoint with no plane then throws); deleting the one-plane
	 * check; deleting the consecutive-duplicate check, and checking it without the
	 * last-to-first pair.
	 */
	@Test
	public void aRouteThatCannotBeALoopIsDroppedWithAWarning()
	{
		try (CapturedLog log = CapturedLog.of(CitizenRoute.class))
		{
			assertNull(CitizenRoute.fromRecord(null, 1));
			assertTrue(log.warned("null routes entry dropped"));

			assertNull("no id", CitizenRoute.fromRecord(routeRecord("  ",
				waypoint(3200, 3200, 0), waypoint(3201, 3200, 0)), 1));
			assertTrue(log.warned("a route with no id dropped"));

			RouteRecord empty = routeRecord("empty");
			empty.waypoints = Collections.emptyList();
			assertNull("no waypoints", CitizenRoute.fromRecord(empty, 1));
			assertNull("one waypoint", CitizenRoute.fromRecord(routeRecord("one",
				waypoint(3200, 3200, 0)), 1));
			assertTrue(log.warned("route 'empty': has 0 waypoint(s)"));

			WaypointRecord noPlane = waypoint(3201, 3200, 0);
			noPlane.plane = null;
			assertNull("a waypoint that is not a tile", CitizenRoute.fromRecord(routeRecord("holey",
				waypoint(3200, 3200, 0), noPlane), 1));
			assertTrue(log.warned("route 'holey': waypoint 1 is missing or is not a tile"));

			assertNull("two storeys", CitizenRoute.fromRecord(routeRecord("stairs",
				waypoint(3200, 3200, 0), waypoint(3205, 3200, 0), waypoint(3205, 3205, 1)), 1));
			assertTrue(log.warned("route 'stairs': waypoint 2 is on plane 1 but the route starts on plane 0"));

			assertNull("a waypoint repeated", CitizenRoute.fromRecord(routeRecord("stutter",
				waypoint(3200, 3200, 0), waypoint(3205, 3200, 0), waypoint(3205, 3200, 0)), 1));
			assertTrue(log.warned("route 'stutter': waypoints 1 and 2 are the same tile"));

			assertNull("the last waypoint is the first, so the closing leg goes nowhere",
				CitizenRoute.fromRecord(routeRecord("doubled-back",
					waypoint(3200, 3200, 0), waypoint(3205, 3200, 0), waypoint(3200, 3200, 0)), 1));
			assertTrue(log.warned("route 'doubled-back': waypoints 2 and 0 are the same tile"));
		}
	}

	/**
	 * <b>A lap of exactly 600 ticks is kept; 601 is dropped, with a warning.</b> Two
	 * waypoints 300 tiles apart are 300 ticks out and 300 back; one tick of pause on
	 * top is one too many.
	 *
	 * <p>The bound is decided before the loop is expanded, so the absurd case — a
	 * coordinate that overflows the length — cannot reach the allocation either; that
	 * half is {@code StrollingCitizenTest.aCoordinateThatWouldOverflowTheLoopCostsOnlyItsRoute}.
	 *
	 * <p>Mutations: deleting the {@code MAX_LOOP_TICKS} check in {@code fromRecord} —
	 * red (601 is kept); writing it as {@code >=} — red (600 is dropped); summing the
	 * legs without the pauses — red (601 counts as 600 and is kept).
	 */
	@Test
	public void aLapOfSixHundredTicksIsKeptAndSixHundredAndOneIsDropped()
	{
		try (CapturedLog log = CapturedLog.of(CitizenRoute.class))
		{
			CitizenRoute longest = CitizenRoute.fromRecord(routeRecord("longest",
				waypoint(3200, 3200, 0), waypoint(3500, 3200, 0)), 1);
			assertNotNull("exactly the cap is a legal loop", longest);
			assertEquals(CitizenRoute.MAX_LOOP_TICKS, longest.length());
			assertEquals(600, CitizenRoute.MAX_LOOP_TICKS);
			assertTrue("and nothing about it: " + log.warnings(), log.warnings().isEmpty());

			assertNull("one tick over", CitizenRoute.fromRecord(routeRecord("one-over",
				waypoint(3200, 3200, 0, 1), waypoint(3500, 3200, 0)), 1));
			assertTrue(log.warnings().toString(),
				log.warned("route 'one-over': one lap of the loop is 601 ticks, over the 600"));
		}
	}

	/**
	 * <b>A pause outside 0..50 is clamped, with a warning, and the route survives.</b>
	 * A long or negative pause is a typo, not a reason to stand two walkers still.
	 *
	 * <p>Mutation: deleting the clamp — red (the 80-tick pause is kept).
	 */
	@Test
	public void aPauseOutsideItsRangeIsClampedWithAWarning()
	{
		try (CapturedLog log = CapturedLog.of(CitizenRoute.class))
		{
			CitizenRoute route = CitizenRoute.fromRecord(routeRecord("dawdle",
				waypoint(3200, 3200, 0, 80),
				waypoint(3204, 3200, 0, -3),
				waypoint(3204, 3204, 0, 50)), 1);

			assertNotNull("a bad pause is not a reason to drop the route", route);
			assertEquals(CitizenRoute.MAX_PAUSE_TICKS, route.getPauseTicks(0));
			assertEquals(0, route.getPauseTicks(1));
			assertEquals("the boundary itself is legal", 50, route.getPauseTicks(2));
			assertEquals("4 + 4 + 4 tiles of legs and 50 + 0 + 50 of pause", 112, route.length());

			assertTrue(log.warned("waypoint 0 pauseTicks 80 is outside 0..50 — clamped to 50"));
			assertTrue(log.warned("waypoint 1 pauseTicks -3 is outside 0..50 — clamped to 0"));
			assertEquals("and nothing about the legal one", 2, log.warnings().size());
		}
	}
}
