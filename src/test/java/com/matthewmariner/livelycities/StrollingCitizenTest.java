package com.matthewmariner.livelycities;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * A {@code StrollingCitizen} as the loader reads it: the file's {@code routes}, the
 * three record fields that name and place a walker on one, and every way a walker is
 * degraded to standing still rather than dropped.
 *
 * <p>The fixture is {@code TestRegionData/1061.json}: one usable loop, one usable loop
 * with a pause too long to keep, a route id declared twice, a route that changes
 * storey, two entries that are not routes at all, and a walker for each rule.
 */
public class StrollingCitizenTest
{
	private static final int FIXTURE = 1061;

	private static RegionDefinition loadFixture()
	{
		RegionDefinition region = new RegionDataLoader(TestGson.injected(), "TestRegionData/")
			.loadRegion(FIXTURE);
		assertNotNull(region);
		return region;
	}

	private static Map<String, EntityDefinition> byName(RegionDefinition region)
	{
		Map<String, EntityDefinition> map = new HashMap<>();
		for (EntityDefinition entity : region.getEntities())
		{
			map.put(entity.getName(), entity);
		}
		return map;
	}

	/**
	 * <b>Routes parse from the region file, and walkers resolve them.</b> Two walkers
	 * sharing a loop share the one parsed route rather than a copy each; their phases
	 * are wrapped into a lap, so {@code -1} and {@code 45} on a 46-tick loop are the
	 * same phase; their lanes are kept.
	 *
	 * <p>Mutations: not reading {@code routes} at all — red; resolving walkers against an
	 * empty map instead of the file's routes — red; keeping a negative phase unwrapped —
	 * red.
	 */
	@Test
	public void routesParseFromTheRegionFileAndWalkersResolveThem()
	{
		RegionDefinition region = loadFixture();

		assertEquals("a walker degraded to standing still is still a citizen, not a skipped record",
			0, region.getSkippedRecords());
		assertEquals(11, region.getEntityCount());
		assertEquals("only the two routes that are usable survive, in file order",
			new ArrayList<>(Arrays.asList("square", "dawdle")), new ArrayList<>(region.getRoutes().keySet()));

		CitizenRoute square = region.getRoutes().get("square");
		assertEquals("4 legs of 10 and 4 + 2 ticks of pause", 46, square.length());
		assertEquals(Arrays.asList(
				new WorldPoint(3000, 3000, 0), new WorldPoint(3010, 3000, 0),
				new WorldPoint(3010, 3010, 0), new WorldPoint(3000, 3010, 0)),
			square.getWaypoints());
		assertEquals(4, square.getPauseTicks(0));
		assertEquals(0, square.getPauseTicks(1));
		assertEquals(2, square.getPauseTicks(2));

		Map<String, EntityDefinition> entities = byName(region);

		EntityDefinition left = entities.get("Walker left");
		assertEquals(EntityType.StrollingCitizen, left.getType());
		assertTrue(left.getType().isCitizen());
		assertSame("the walker holds the file's route, not a copy", square, left.getRoute());
		assertEquals(45, left.getRoutePhaseTicks());
		assertEquals(-1, left.getRouteLane());
		assertNull("a stroller has no wander box", left.getWanderBox());

		EntityDefinition right = entities.get("Walker right");
		assertSame(square, right.getRoute());
		assertEquals("-1 on a 46-tick loop is 45 — the same phase as its partner",
			45, right.getRoutePhaseTicks());
		assertEquals(1, right.getRouteLane());

		assertSame("exactly 32 tiles from its anchor is inside the reach", square,
			entities.get("Edge").getRoute());
	}

	/**
	 * <b>Every route-level degrade drops that route, with a warning, and walkers that
	 * name it stand still.</b> A pause outside 0..50 is the one exception: the route is
	 * kept and the pause clamped.
	 *
	 * <p>Mutations: keeping the first of two routes with one id instead of dropping both
	 * — red; deleting the one-plane check — red; deleting the pause clamp — red; letting
	 * an unparseable entry through ({@code 42}, or a waypoint that is a string) — red,
	 * because it throws out of the loader.
	 */
	@Test
	public void anUnusableRouteIsDroppedWithAWarningAndItsWalkersStandStill()
	{
		try (CapturedLog log = CapturedLog.of(RegionDataLoader.class, CitizenRoute.class, EntityDefinition.class))
		{
			RegionDefinition region = loadFixture();
			Map<String, EntityDefinition> entities = byName(region);

			assertEquals("the over-long pause is clamped, not a reason to drop the route",
				CitizenRoute.MAX_PAUSE_TICKS, region.getRoutes().get("dawdle").getPauseTicks(0));
			assertTrue(log.warned("route 'dawdle': waypoint 0 pauseTicks 80 is outside 0..50 — clamped to 50"));

			assertNull("an id declared twice", entities.get("Twice").getRoute());
			assertTrue(log.warned("route id 'twice' is declared more than once"));
			assertTrue(log.warned("'Twice': no usable route 'twice' in this file — spawning it stationary"));

			assertNull("a route on two storeys", entities.get("Stairs").getRoute());
			assertTrue(log.warned("route 'stairs': waypoint 1 is on plane 1 but the route starts on plane 0"));
			assertTrue(log.warned("'Stairs': no usable route 'stairs' in this file"));

			assertTrue("an entry that is not an object", log.warned("unparseable routes entry dropped"));
			assertNull(region.getRoutes().get("bad-waypoint"));

			for (String name : Arrays.asList("Twice", "Stairs"))
			{
				EntityDefinition stood = entities.get(name);
				assertEquals(name + " keeps its type", EntityType.StrollingCitizen, stood.getType());
				assertEquals(name + " keeps a lane of 0", 0, stood.getRouteLane());
				assertEquals(name + " keeps a phase of 0", 0, stood.getRoutePhaseTicks());
				assertNull(name + " gets no walk of either kind", CitizenStroll.forDefinition(stood));
			}
		}
	}

	/**
	 * <b>Every walker-level degrade warns and stands the walker on its authored tile</b>
	 * — an unknown route, a route on another plane, a route reaching further than
	 * {@link CitizenRoute#ROUTE_REACH}, and no route at all — except a bad lane, which
	 * warns and walks it down the middle. A route field on anything but a stroller is
	 * warned about and ignored.
	 *
	 * <p>Mutations, each red on its own: resolving an unknown id to the file's first
	 * route; deleting the plane check; deleting the reach check, and making it {@code >=}
	 * (which stands "Edge", exactly 32 tiles out, still); deleting the lane check;
	 * deleting the type check, which hands the {@code StationaryCitizen} a walk.
	 */
	@Test
	public void aWalkerWhoseRouteCannotBeUsedWarnsAndStandsStill()
	{
		try (CapturedLog log = CapturedLog.of(EntityDefinition.class))
		{
			Map<String, EntityDefinition> entities = byName(loadFixture());

			assertNull("an id the file does not declare", entities.get("Lost").getRoute());
			assertTrue(log.warned("'Lost': no usable route 'nowhere' in this file — spawning it stationary"));

			assertNull("a walker upstairs of its route", entities.get("Upstairs").getRoute());
			assertTrue(log.warned("'Upstairs': route 'square' is on plane 0 but the citizen stands on 1"));

			assertNull("a route 33 tiles from its anchor", entities.get("Far").getRoute());
			assertTrue(log.warned("'Far': route 'square' reaches 33 tiles from the citizen's own tile, "
				+ "more than the 32 a route may"));

			assertNull("no route field at all", entities.get("No route").getRoute());
			assertTrue(log.warned("'No route': StrollingCitizen with no route — spawning it stationary"));

			EntityDefinition wide = entities.get("Wide");
			assertNotNull("a bad lane is not a reason to stand a walker still", wide.getRoute());
			assertEquals("it walks down the middle instead", 0, wide.getRouteLane());
			assertTrue(log.warned("'Wide': routeLane 3 is not -1, 0 or 1 — walking it down the middle"));

			EntityDefinition stander = entities.get("Stander");
			assertEquals(EntityType.StationaryCitizen, stander.getType());
			assertNull("only a StrollingCitizen walks a route", stander.getRoute());
			assertEquals(0, stander.getRouteLane());
			assertTrue(log.warned("'Stander': is a StationaryCitizen but carries route fields"));

			for (String name : Arrays.asList("Lost", "Upstairs", "Far", "No route"))
			{
				EntityDefinition stood = entities.get(name);
				assertEquals(name + " is still a stroller", EntityType.StrollingCitizen, stood.getType());
				assertNull(name + " gets no walk", CitizenStroll.forDefinition(stood));
				assertNull(name + " and no wander box either", CitizenWalk.forDefinition(stood));
			}
		}
	}

	/**
	 * <b>A {@code routes} value of the wrong shape costs the routes, never the file.</b>
	 * The loader's per-record promise, extended to the new array: not an array, a null
	 * entry, a waypoint list that is an object and a coordinate that is a word each warn
	 * and are dropped, and the roster beside them still loads.
	 *
	 * <p>Mutation: removing the {@code JsonParseException} catch around a route entry —
	 * red (the parse throws).
	 */
	@Test
	public void routesOfTheWrongShapeNeverCostTheFile()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected(), "TestRegionData/");
		String citizen = "\"citizenRoster\": [{\"name\": \"Bystander\", \"entityType\": \"StationaryCitizen\","
			+ " \"uuid\": \"aaaaaaaa-0000-4000-8000-000000012061\","
			+ " \"worldLocation\": {\"x\": 3000, \"y\": 3000, \"plane\": 0}, \"modelIds\": [100]}]";

		for (String routes : Arrays.asList(
			"\"routes\": \"north then south\"",
			"\"routes\": [null]",
			"\"routes\": [{\"id\": \"wrong\", \"waypoints\": {\"x\": 1}}]",
			"\"routes\": [{\"id\": \"wordy\", \"waypoints\": [{\"x\": \"east\", \"y\": 3000, \"plane\": 0}]}]"))
		{
			try (CapturedLog log = CapturedLog.of(RegionDataLoader.class, CitizenRoute.class))
			{
				RegionDefinition region = loader.parse(
					new StringReader("{\"version\": 0.8, " + routes + ", " + citizen + "}"), FIXTURE);
				assertNotNull(routes, region);
				assertTrue(routes, region.getRoutes().isEmpty());
				assertEquals(routes + ": the roster beside it still loads", 1, region.getEntityCount());
				assertEquals(routes, 0, region.getSkippedRecords());
				assertTrue(routes + " was dropped without a word", !log.warnings().isEmpty());
			}
		}
	}
}
