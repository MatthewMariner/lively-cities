package com.matthewmariner.livelycities;

import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static com.matthewmariner.livelycities.Strollers.route;
import static com.matthewmariner.livelycities.Strollers.stroller;
import static com.matthewmariner.livelycities.Strollers.waypoint;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * One walker's place on its route, and where it is drawn: the clock-to-tile lookup,
 * the lanes, and the frame interpolation between tiles.
 *
 * <p>No scene and no client: {@link CitizenStroll} is client-thread-free, so a whole
 * lap can be checked tick by tick and frame by frame. Each test names the mutation of
 * {@link CitizenStroll} or {@link CitizenRoute} it was run against and watched fail.
 */
public class CitizenStrollTest
{
	private static final int VARROCK_SOUTH = 12852;
	private static final WorldPoint PLAYER = new WorldPoint(3225, 3360, 0);

	private static final float[] FRACTIONS = {0f, 0.33f, 0.5f, 0.7f, 1f};

	private final FakeWorldView view = FakeWorldView.around(PLAYER, VARROCK_SOUTH);

	/**
	 * A loop with every kind of turn in it: a straight leg east, a right-angle turn north
	 * onto a waypoint it pauses on, a pure diagonal north-west, and a leg home that is
	 * diagonal and then straight — so a turn happens both mid-stride and out of a pause.
	 */
	private static CitizenRoute block()
	{
		return route("block",
			waypoint(3220, 3355, 0),
			waypoint(3226, 3355, 0),
			waypoint(3226, 3361, 0, 3),
			waypoint(3222, 3365, 0));
	}

	private static CitizenStroll strollOf(EntityDefinition definition)
	{
		CitizenStroll stroll = CitizenStroll.forDefinition(definition);
		assertNotNull(stroll);
		return stroll;
	}

	/**
	 * <b>At scene tick {@code t} a walker with phase {@code p} is on
	 * {@code S[floorMod(t + p, |S|)]}, having come from the entry before it.</b> The
	 * whole of a stroller's movement, and the reason a culled one comes back in step.
	 *
	 * <p>Mutations: seeking without the phase — red; taking the step's start from the
	 * current entry instead of the one before (so it never moves) — red.
	 */
	@Test
	public void aWalkerStandsWhereTheSceneClockAndItsPhaseSay()
	{
		CitizenRoute route = block();
		int phase = 7;
		CitizenStroll stroll = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, phase, 0));

		int moving = 0;
		for (long t = -50; t < 3L * route.length(); t++)
		{
			stroll.seek(t);
			assertEquals("tick " + t, route.tileAt(t + phase), stroll.currentTile());
			assertEquals("tick " + t, route.tileAt(t + phase - 1), stroll.stepStartTile());
			assertEquals(!stroll.currentTile().equals(stroll.stepStartTile()), stroll.isMoving());
			assertEquals(t, stroll.getSceneTick());
			if (stroll.isMoving())
			{
				moving++;
			}
		}

		assertTrue("the fixture has to actually walk", moving > 0);
	}

	/**
	 * <b>Two walkers on the same route with the same phase are on the same tile every
	 * tick</b>, whatever their uuids — which is all a couple is. Their lanes differ, and
	 * nothing else about them may.
	 *
	 * <p>Mutation: offsetting each walker's start by its uuid's {@code stableHash()}, the
	 * way {@link CitizenWalk} seeds its random from it — red.
	 */
	@Test
	public void twoWalkersWithTheSameRouteAndPhaseShareATileEveryTick()
	{
		CitizenRoute route = block();
		EntityDefinition left = stroller(VARROCK_SOUTH, route, 3220, 3355, 11, -1);
		EntityDefinition right = stroller(VARROCK_SOUTH, route, 3220, 3355, 11, 1);
		assertNotEquals("two people, not one counted twice", left.getUuid(), right.getUuid());

		CitizenStroll a = strollOf(left);
		CitizenStroll b = strollOf(right);
		for (long t = 0; t < 2L * route.length(); t++)
		{
			a.seek(t);
			b.seek(t);
			assertEquals("tick " + t, a.currentTile(), b.currentTile());
			assertEquals("tick " + t, a.stepStartTile(), b.stepStartTile());
			assertEquals("tick " + t, a.getOrientation(), b.getOrientation());
		}
	}

	/**
	 * <b>Lane 0 is exactly the centre-of-tile path a wanderer is drawn on</b> — the
	 * same lerp between the centres of the tile left and the tile walked onto, rounded
	 * the same way, at every frame of a lap.
	 *
	 * <p>The expected point is computed here from {@code LocalPoint.fromWorld} and the
	 * fraction, which is {@link CitizenWalk#localPoint}'s arithmetic written out.
	 *
	 * <p>Mutation: truncating the interpolated step instead of rounding it — red (at a
	 * fraction of 0.7 a step west is 89.6 units, which rounds to 90 and truncates to
	 * 89).
	 */
	@Test
	public void laneZeroIsExactlyTheWanderersCentreOfTilePath()
	{
		CitizenRoute route = block();
		CitizenStroll stroll = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, 0, 0));

		for (long t = 0; t < route.length(); t++)
		{
			stroll.seek(t);
			LocalPoint to = LocalPoint.fromWorld(view, route.tileAt(t));
			LocalPoint from = LocalPoint.fromWorld(view, route.tileAt(t - 1));
			assertNotNull(to);
			assertNotNull(from);

			for (float f : FRACTIONS)
			{
				int x = from.getX() + Math.round((to.getX() - from.getX()) * f);
				int y = from.getY() + Math.round((to.getY() - from.getY()) * f);

				LocalPoint drawn = stroll.localPoint(view, f);
				assertNotNull(drawn);
				assertEquals("tick " + t + " at " + f, x, drawn.getX());
				assertEquals("tick " + t + " at " + f, y, drawn.getY());
			}
		}
	}

	/**
	 * <b>A lane is {@value CitizenStroll#LANE_OFFSET} local units to one side of the way
	 * the walker is going</b> — +1 to its right, -1 to its left, perpendicular to the step
	 * and the same distance for a diagonal as for a straight one.
	 *
	 * <p>Mutations: the left-hand perpendicular {@code (-dy, dx)} for lane +1 — red;
	 * dropping the normalisation, so a diagonal walker is 57 units out — red.
	 */
	@Test
	public void aLaneIsFortyUnitsToOneSideOfTheWayItIsWalking()
	{
		assertArrayEquals("walking north, the right hand is east",
			new double[]{40, 0}, CitizenStroll.laneOffset(1, 0, 1));
		assertArrayEquals("walking east, the right hand is south",
			new double[]{0, -40}, CitizenStroll.laneOffset(1, 1, 0));
		assertArrayEquals("and lane 0 is on the path",
			new double[]{0, 0}, CitizenStroll.laneOffset(0, 1, 1));

		for (int dx = -1; dx <= 1; dx++)
		{
			for (int dy = -1; dy <= 1; dy++)
			{
				if (dx == 0 && dy == 0)
				{
					continue;
				}

				double[] right = CitizenStroll.laneOffset(1, dx, dy);
				double[] left = CitizenStroll.laneOffset(-1, dx, dy);
				String step = "step " + dx + "," + dy;
				assertEquals(step, CitizenStroll.LANE_OFFSET, Math.hypot(right[0], right[1]), 1e-9);
				assertEquals(step + " is perpendicular", 0d, right[0] * dx + right[1] * dy, 1e-9);
				assertArrayEquals(step + ": the left lane mirrors the right",
					new double[]{-right[0], -right[1]}, left);
			}
		}

		// And on screen: mid-way along the straight leg east, a right-lane walker is
		// drawn 40 units south of where the lane-0 walker is, at every fraction.
		CitizenRoute route = block();
		CitizenStroll centre = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, 0, 0));
		CitizenStroll right = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, 0, 1));
		centre.seek(3);
		right.seek(3);
		assertEquals("the fixture tick is on the east leg", new WorldPoint(3223, 3355, 0), centre.currentTile());
		for (float f : FRACTIONS)
		{
			LocalPoint onPath = centre.localPoint(view, f);
			LocalPoint inLane = right.localPoint(view, f);
			assertNotNull(onPath);
			assertNotNull(inLane);
			assertEquals(onPath.getX(), inLane.getX());
			assertEquals(onPath.getY() - CitizenStroll.LANE_OFFSET, inLane.getY());
		}
	}

	/**
	 * <b>Where the route turns, the lane turns with it over the frames of the turning
	 * step</b>, so a walker in a lane rounds a corner instead of jumping sideways onto
	 * the new side. Stated as continuity: at every tick of two laps, where a walker is
	 * drawn at the end of a tick is where it is drawn at the start of the next — through
	 * right angles, diagonals and pauses alike.
	 *
	 * <p>Mutation: using only the new direction's offset for the whole turning step —
	 * red (the walker jumps 57 units at the first corner).
	 */
	@Test
	public void aLaneTurnsWithTheCornerInsteadOfSnapping()
	{
		CitizenRoute route = block();
		for (int lane = -1; lane <= 1; lane += 2)
		{
			CitizenStroll stroll = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, 0, lane));
			int corners = 0;
			for (long t = 0; t < 2L * route.length(); t++)
			{
				stroll.seek(t);
				LocalPoint endOfTick = stroll.localPoint(view, 1f);
				int heading = stroll.getOrientation();

				stroll.seek(t + 1);
				LocalPoint startOfNext = stroll.localPoint(view, 0f);
				assertNotNull(endOfTick);
				assertNotNull(startOfNext);
				assertEquals("lane " + lane + ", tick " + t, endOfTick.getX(), startOfNext.getX());
				assertEquals("lane " + lane + ", tick " + t, endOfTick.getY(), startOfNext.getY());

				if (stroll.isMoving() && stroll.getOrientation() != heading)
				{
					corners++;
				}
			}
			assertTrue("the fixture has to turn corners for this to mean anything", corners >= 4);
		}
	}

	/**
	 * <b>A couple stays a couple through every turn: lanes -1 and +1 are never closer
	 * than 78.5 units</b> at any frame of a lap — straight back the way they came, round
	 * a 135-degree hairpin, round right angles, and doubling back after a pause. They are
	 * 80 apart on a straight; the rest is each lane being drawn on whole local units,
	 * which at the worst angle round a turn costs 1.3 (measured over thirty frames a
	 * tick: 79.6 on both reversals, 79.1 on the hairpin and the square). The centre of
	 * the pair is the lane-0 path at every one of those frames, so the two sides turn as
	 * mirror images and neither gets ahead; and short of a reversal, a lane turns the
	 * short way round, never swinging out behind the walker.
	 *
	 * <p>Written because the lane used to slide in a straight line from the old side to
	 * the new one. Put back, that is red on all four routes, with the closest frames
	 * exactly the ones the adversarial review measured: 0.0 apart mid-step on the
	 * reversal and on the pause-then-reverse (both lanes through the centre of the path
	 * — the couple walked through one another), 30.5 round the hairpin, 56.6 round the
	 * square's corners.
	 *
	 * <p>Mutations, each watched red: the linear slide back — red as above; choosing a
	 * reversal's side per lane ({@code PI * lane} instead of {@code PI}) — red, the pair
	 * stop being mirror images and pass through each other; turning a left-hand bend the
	 * long way round ({@code turn - 2 * PI}) — red on the hairpin, still exactly 80 apart,
	 * which is why the short-way check is here at all.
	 */
	@Test
	public void aCoupleNeverWalksThroughEachOtherAtATurn()
	{
		CitizenRoute[] routes = {
			route("reversal", waypoint(3220, 3355, 0), waypoint(3226, 3355, 0)),
			route("hairpin", waypoint(3220, 3355, 0), waypoint(3226, 3355, 0), waypoint(3222, 3359, 0)),
			route("square", waypoint(3220, 3355, 0), waypoint(3224, 3355, 0),
				waypoint(3224, 3359, 0), waypoint(3220, 3359, 0)),
			route("pause-then-reverse", waypoint(3220, 3360, 0, 4), waypoint(3220, 3365, 0, 2)),
		};
		long[] sharpest = {180, 135, 90, 180};

		StringBuilder pinched = new StringBuilder();
		for (int i = 0; i < routes.length; i++)
		{
			CitizenRoute route = routes[i];
			WorldPoint home = route.tileAt(0);
			CitizenStroll left = strollOf(stroller(VARROCK_SOUTH, route, home.getX(), home.getY(), 3, -1));
			CitizenStroll right = strollOf(stroller(VARROCK_SOUTH, route, home.getX(), home.getY(), 3, 1));
			CitizenStroll centre = strollOf(stroller(VARROCK_SOUTH, route, home.getX(), home.getY(), 3, 0));

			long sharpestTurn = 0;
			double closest = Double.MAX_VALUE;
			String closestAt = null;
			for (long t = 0; t < route.length(); t++)
			{
				left.seek(t);
				right.seek(t);
				centre.seek(t);
				long turn = left.isMoving() ? turnOf(route, t + 3) : 0;
				sharpestTurn = Math.max(sharpestTurn, turn);
				int now = route.indexAt(t + 3);
				int then = route.indexAt(t + 2);
				double[] before = CitizenStroll.laneOffset(1, route.dxAt(then), route.dyAt(then));
				double[] after = CitizenStroll.laneOffset(1, route.dxAt(now), route.dyAt(now));

				for (int frame = 0; frame <= 30; frame++)
				{
					LocalPoint l = left.localPoint(view, frame / 30f);
					LocalPoint r = right.localPoint(view, frame / 30f);
					LocalPoint c = centre.localPoint(view, frame / 30f);
					assertNotNull(l);
					assertNotNull(r);
					assertNotNull(c);

					String where = route.getId() + ", tick " + t + ", frame " + frame + "/30";
					double apart = Math.hypot(l.getX() - r.getX(), l.getY() - r.getY());
					if (apart < closest)
					{
						closest = apart;
						closestAt = where;
					}
					// Two lane offsets of 40 make 80 apart, and each lane rounds its offset to
					// whole local units on its own, so each axis of the gap can be out by one:
					// 80 + sqrt(2) is the honest ceiling. It read 81, which only held because
					// this samples 31 frames a tick; sampled finer, the gap peaks at 81.04.
					// Mutation: LANE_OFFSET 41 (82 apart) is red here.
					assertTrue(where + ": the lanes stay on their tile, " + apart + " apart",
						apart <= 80 + Math.sqrt(2));
					assertEquals(where + ": mirrored through the path", 2 * c.getX(), l.getX() + r.getX(), 1);
					assertEquals(where + ": mirrored through the path", 2 * c.getY(), l.getY() + r.getY(), 1);

					if (turn < 180)
					{
						// The short way round: never further from both sides than they are
						// from each other. The long way passes behind both.
						double[] side = {r.getX() - c.getX(), r.getY() - c.getY()};
						double towards = dot(side, before) + dot(side, after);
						assertTrue(where + ": the right lane turned the long way round", towards >= -100);
					}
				}
			}

			assertEquals(route.getId() + ": the fixture has to turn as sharply as it says",
				sharpest[i], sharpestTurn);
			if (closest < 78.5)
			{
				pinched.append(String.format("%n  %s: %.1f apart", closestAt, closest));
			}
		}

		assertEquals("the couple came within 78.5 units of each other:" + pinched, "", pinched.toString());
	}

	private static double dot(double[] a, double[] b)
	{
		return a[0] * b[0] + a[1] * b[1];
	}

	/** The angle, in whole degrees, between the step arriving at {@code S[i - 1]} and the one arriving at {@code S[i]}. */
	private static long turnOf(CitizenRoute route, long i)
	{
		int n = route.length();
		int now = (int) Math.floorMod(i, (long) n);
		int before = (int) Math.floorMod(i - 1, (long) n);
		double a = Math.atan2(route.dyAt(before), route.dxAt(before));
		double b = Math.atan2(route.dyAt(now), route.dxAt(now));
		double turn = Math.abs(Math.toDegrees(b - a)) % 360;
		return Math.round(turn > 180 ? 360 - turn : turn);
	}

	/**
	 * <b>A walker faces the way it steps, and keeps facing that way through a pause</b>
	 * — it is on its way somewhere, and unlike a wanderer it does not turn back to its
	 * authored facing whenever it stands still.
	 *
	 * <p>Mutation: a pause carrying no direction at all instead of the one it arrived in
	 * — red (the facing becomes the table's "not moving" entry, -1).
	 */
	@Test
	public void itFacesTheWayItStepsAndKeepsThatFacingThroughAPause()
	{
		CitizenRoute route = block();
		CitizenStroll stroll = strollOf(stroller(VARROCK_SOUTH, route, 3220, 3355, 0, 0));

		int paused = 0;
		for (long t = 0; t < 2L * route.length(); t++)
		{
			stroll.seek(t);
			if (stroll.isMoving())
			{
				WorldPoint from = stroll.stepStartTile();
				WorldPoint to = stroll.currentTile();
				assertEquals("tick " + t, CitizenWalk.orientationOf(
						Integer.signum(to.getX() - from.getX()), Integer.signum(to.getY() - from.getY())),
					stroll.getOrientation());
			}
			else
			{
				paused++;
				assertEquals("tick " + t + ": the only pause is on 3226,3361, reached walking north",
					new WorldPoint(3226, 3361, 0), stroll.currentTile());
				assertEquals("tick " + t + ": and it still faces north while it waits",
					CitizenWalk.orientationOf(0, 1), stroll.getOrientation());
			}
		}

		assertEquals("two laps of a three-tick pause", 6, paused);
	}

	private static void assertArrayEquals(String message, double[] expected, double[] actual)
	{
		assertEquals(message, expected.length, actual.length);
		for (int i = 0; i < expected.length; i++)
		{
			assertEquals(message + " [" + i + "]", expected[i], actual[i], 1e-9);
		}
	}
}
