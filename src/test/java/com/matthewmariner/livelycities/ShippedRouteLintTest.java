package com.matthewmariner.livelycities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The authoring rules for strolling routes, checked over the shipped region files.
 *
 * <ul>
 *   <li><b>A route has an id</b> — a route nothing can name is dropped.</li>
 *   <li><b>Every waypoint is a tile</b>: {@code x}, {@code y} and {@code plane} all
 *       present and in range. One that is not costs the loader the whole route, not
 *       just that waypoint.</li>
 *   <li><b>A route has at least two waypoints, all on one plane.</b></li>
 *   <li><b>Consecutive waypoints are distinct</b>, counting the last and the first,
 *       since the loop closes there. Standing still is what {@code pauseTicks} is
 *       for.</li>
 *   <li><b>One lap is at most {@link CitizenRoute#MAX_LOOP_TICKS} ticks</b>: every
 *       leg's Chebyshev length plus every pause.</li>
 *   <li><b>Every {@code StrollingCitizen}'s route resolves in its own file, and is
 *       on the walker's own plane.</b></li>
 *   <li><b>Every waypoint of a walker's route is within
 *       {@link CitizenRoute#ROUTE_REACH} tiles of that walker's
 *       {@code worldLocation}.</b></li>
 *   <li><b>No route id repeats within a file.</b></li>
 * </ul>
 *
 * <p>The loader enforces every one of these already, and that is exactly why this
 * test exists: it enforces them by degrading. A route that breaks one is dropped
 * with a warn nobody reads in a shipped client, and its walkers stand still on their
 * authored tiles — a couple that was meant to stroll round the square, standing in
 * one spot, with nothing in the build to say so. Read from the raw JSON rather than
 * through the loader for the same reason {@link ShippedConversationLintTest} is: the
 * loader is the thing that forgives the mistake.
 *
 * <p>It was written ahead of the content, and passed vacuously until the Falador set
 * pieces (NOTICE item 14) shipped the first {@code routes} array and the first
 * {@code StrollingCitizen}s; the first test now pins how many routes and walkers it
 * checks, so it cannot quietly go back to checking nothing.
 * {@link #theLintSeesEachRuleBrokenInTheFixture()} is what proves it is not vacuous by
 * construction — it runs the same check over {@code TestRegionData/1062.json}, which
 * breaks every rule once (the distinct-waypoints rule twice, once across the wrap;
 * the waypoint and id rules twice each, one way per way the loader refuses them)
 * beside a route and a walker that sit exactly on the reach and loop-length limits.
 *
 * <p><b>What the lint has to agree with is the loader, rule for rule.</b> Three of
 * these were added after an adversarial review found ways the loader degraded a
 * route that this lint did not see: a waypoint with no {@code y} was quietly left
 * out of the lint's list while {@link CitizenRoute#fromRecord} dropped the whole
 * route over it; a route with no id raised nothing here and was dropped there; and
 * the walker check compared {@code x} and {@code y} with its route while
 * {@link EntityDefinition} stands a walker still whose route is on another plane.
 */
public class ShippedRouteLintTest
{
	/**
	 * Every route and walker in every shipped region file obeys the rules.
	 *
	 * <p>Two routes and six walkers since the Falador set pieces, all in
	 * {@code 11828.json}; four and twelve since Varrock's, which add the palace road
	 * and the bank loop and their six walkers in {@code 12853.json}; six and eighteen since
	 * the Grand Exchange was re-staged (2026-10-15), which adds the ring outside its arches
	 * and the east road in from the Varrock gate, and six of its own townsfolk to walk them,
	 * in {@code 12598.json}; eight and twenty-two since Ardougne's market square
	 * (issue #8, 2026-12-05), which adds a ring round the open middle of the square and a
	 * round of the stall blocks, and a couple and two solo walkers, in {@code 10547.json};
	 * twelve and twenty-six since the nostalgia markets (NOTICE item 21, 2026-12-28), one buyer each
	 * on two loops in {@code 11828.json} and two in {@code 12597.json}.
	 * Mutation: moving Sabine's anchor 30 tiles east, out of reach of
	 * the west loop's first waypoint, turned this red on that data (2026-10-14); moving
	 * Deverell's anchor from 3160,3502 to 3130,3502, 47 tiles from the ring's east side, did
	 * the same on the Grand Exchange's (2026-10-15).
	 */
	@Test
	public void everyShippedRouteIsAWalkableLoopNearTheWalkersThatUseIt() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int[] checked = new int[2];
		for (int regionId : ShippedRegions.ids())
		{
			JsonObject root = read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json");
			int[] counts = check(root, regionId + ".json", violations);
			checked[0] += counts[0];
			checked[1] += counts[1];
		}

		assertTrue(checked[0] + " shipped route(s) and " + checked[1] + " walker(s) checked; broken: "
			+ violations, violations.isEmpty());
		// 12 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("shipped routes checked", 15, checked[0]);
		// 26 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("shipped walkers checked", 31, checked[1]);
	}

	/**
	 * The fixture breaks each rule, and the lint reports each break — and nothing else.
	 *
	 * <p>Mutations, one at a time in {@link #check}: dropping the not-a-tile report and
	 * the walker's plane test each left its count here at zero and this went red; so
	 * did checking a waypoint only for a missing coordinate and not for its range (the
	 * {@code x: 0} waypoint went unreported), treating a blank id as an id (one of two),
	 * letting a missing id through (it throws before anything is reported), and running
	 * the loop rules over what is left of a route after a bad waypoint (the one tile
	 * left of {@code off-the-map} is reported as too short a loop as well).
	 *
	 * <p>The older mutations, re-run against the fixture as it is now: deleting the
	 * two-waypoint test, the one-plane test, the distinct-consecutive test, the
	 * loop-length test, the route-resolves test, the reach test and the duplicate-id
	 * test each left its count here at zero and this went red. Checking consecutive
	 * waypoints without the last-to-first pair — red (one of two). Writing the
	 * loop-length test as {@code >=} — red ({@code exactly-600} is reported); writing
	 * the reach test as {@code >=} — red (the fine walker's waypoint exactly 32 tiles
	 * out is reported); leaving the pauses out of the loop length — red ({@code 601}
	 * counts as 600). Running the walker rules over every citizen rather than only
	 * strollers — red (the bystander's stray {@code route} is reported).
	 */
	@Test
	public void theLintSeesEachRuleBrokenInTheFixture() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int[] counts = check(read("TestRegionData/1062.json"), "1062.json", violations);
		assertEquals("every route entry is looked at, usable or not", 14, counts[0]);
		assertEquals("every stroller is looked at, and only strollers", 4, counts[1]);

		assertEquals("'holey' has no y on one waypoint, 'off-the-map' an x of 0: " + violations,
			2, countContaining(violations, "is not a tile"));
		assertEquals("one route with no id and one whose id is blank: " + violations,
			2, countContaining(violations, "has no id"));
		assertEquals("the walker upstairs of its route: " + violations,
			1, countContaining(violations, "but its walker stands on plane"));

		assertEquals("'lonely': " + violations, 1, countContaining(violations, "needs at least 2"));
		assertEquals("'stairs': " + violations, 1, countContaining(violations, "more than one plane"));
		assertEquals("'stutter' in the middle and 'doubled-back' across the wrap: " + violations,
			2, countContaining(violations, "are the same tile"));
		assertEquals("'601', and not 'exactly-600': " + violations, 1, countContaining(violations, "ticks a lap"));
		assertEquals("the lost walker: " + violations, 1, countContaining(violations, "does not resolve"));
		assertEquals("the far walker, and not the fine one at exactly the reach: " + violations,
			1, countContaining(violations, "tiles from its walker"));
		assertEquals("'twice': " + violations, 1, countContaining(violations, "is used twice"));
		assertEquals("and nothing else: " + violations, 13, violations.size());
	}

	/**
	 * The other half of agreeing with the loader: everything the lint reports in the
	 * fixture, the loader really does degrade, and everything it passes, the loader
	 * keeps. Of fourteen route entries the loader keeps exactly the three with no
	 * route-level report ({@code far} is a usable route; it is its walker that is too
	 * far away), and of four walkers only the one with no report walks.
	 *
	 * <p>Not a mutation guard on the lint, and not meant as one; it is what stops the
	 * fixture's breakages drifting into things the loader would actually accept, at
	 * which point the lint test above would be pinning a false alarm.
	 */
	@Test
	public void theLoaderDegradesExactlyWhatTheLintReportsInTheFixture()
	{
		RegionDefinition region = new RegionDataLoader(TestGson.injected(), "TestRegionData/").loadRegion(1062);
		assertNotNull(region);
		assertEquals(Arrays.asList("fine", "exactly-600", "far"), new ArrayList<>(region.getRoutes().keySet()));

		Set<String> walking = new HashSet<>();
		for (EntityDefinition entity : region.getEntities())
		{
			if (entity.getRoute() != null)
			{
				walking.add(entity.getName());
			}
		}
		assertEquals(Collections.singleton("Fine walker"), walking);
	}

	/**
	 * Checks one region file's routes and strollers.
	 *
	 * @return how many route entries and how many strollers the file has
	 */
	private static int[] check(JsonObject root, String file, List<String> violations)
	{
		Map<String, List<int[]>> routes = new LinkedHashMap<>();
		int routeEntries = 0;

		JsonElement routesElement = root.get("routes");
		if (routesElement != null && routesElement.isJsonArray())
		{
			JsonArray array = routesElement.getAsJsonArray();
			routeEntries = array.size();
			Set<String> ids = new HashSet<>();
			for (int index = 0; index < array.size(); index++)
			{
				JsonElement element = array.get(index);
				if (!element.isJsonObject())
				{
					continue;
				}
				JsonObject route = element.getAsJsonObject();
				String id = string(route.get("id"));
				if (id == null || id.trim().isEmpty())
				{
					violations.add(file + " route #" + index + ": has no id, so nothing can name it and "
						+ "the loader drops it");
					continue;
				}
				String label = file + " route '" + id + "'";

				if (!ids.add(id.trim()))
				{
					violations.add(label + ": the id is used twice");
				}

				List<int[]> waypoints = new ArrayList<>();
				boolean allTiles = waypoints(label, route.get("waypoints"), waypoints, violations);
				if (!routes.containsKey(id.trim()))
				{
					routes.put(id.trim(), waypoints);
				}
				if (allTiles)
				{
					// With a waypoint missing, the loop the rest describe is not the
					// route anybody authored, and the loader has dropped it already.
					checkLoop(label, waypoints, violations);
				}
			}
		}

		int strollers = 0;
		JsonElement roster = root.get("citizenRoster");
		if (roster != null && roster.isJsonArray())
		{
			for (JsonElement element : roster.getAsJsonArray())
			{
				if (!element.isJsonObject())
				{
					continue;
				}
				JsonObject record = element.getAsJsonObject();
				String type = string(record.get("entityType"));
				if (type == null || !EntityType.StrollingCitizen.name().equals(type.trim()))
				{
					continue;
				}
				strollers++;
				checkWalker(file, record, routes, violations);
			}
		}

		return new int[]{routeEntries, strollers};
	}

	private static void checkLoop(String label, List<int[]> waypoints, List<String> violations)
	{
		if (waypoints.size() < 2)
		{
			violations.add(label + ": has " + waypoints.size() + " waypoint(s), a loop needs at least 2");
			return;
		}

		int n = waypoints.size();
		long ticks = 0;
		boolean onePlane = true;
		for (int i = 0; i < n; i++)
		{
			int[] here = waypoints.get(i);
			int[] next = waypoints.get((i + 1) % n);
			if (here[2] != waypoints.get(0)[2])
			{
				onePlane = false;
			}
			if (here[0] == next[0] && here[1] == next[1] && here[2] == next[2])
			{
				violations.add(label + ": waypoints " + i + " and " + ((i + 1) % n) + " are the same tile");
			}
			ticks += Math.max(0, here[3])
				+ Math.max(Math.abs((long) next[0] - here[0]), Math.abs((long) next[1] - here[1]));
		}

		if (!onePlane)
		{
			violations.add(label + ": its waypoints are on more than one plane");
		}
		if (ticks > CitizenRoute.MAX_LOOP_TICKS)
		{
			violations.add(label + ": " + ticks + " ticks a lap, over " + CitizenRoute.MAX_LOOP_TICKS);
		}
	}

	private static void checkWalker(
		String file, JsonObject record, Map<String, List<int[]>> routes, List<String> violations)
	{
		String name = string(record.get("name"));
		String routeId = string(record.get("route"));
		String label = file + " walker '" + name + "'";

		List<int[]> waypoints = routeId == null ? null : routes.get(routeId.trim());
		if (waypoints == null)
		{
			violations.add(label + ": route '" + routeId + "' does not resolve in this file");
			return;
		}

		int[] anchor = tile(record.get("worldLocation"));
		if (anchor == null)
		{
			violations.add(label + ": has no worldLocation to measure its route's reach from");
			return;
		}

		if (!waypoints.isEmpty() && waypoints.get(0)[2] != anchor[2])
		{
			violations.add(label + ": route '" + routeId + "' is on plane " + waypoints.get(0)[2]
				+ " but its walker stands on plane " + anchor[2]);
		}

		for (int i = 0; i < waypoints.size(); i++)
		{
			int[] waypoint = waypoints.get(i);
			long reach = Math.max(
				Math.abs((long) waypoint[0] - anchor[0]), Math.abs((long) waypoint[1] - anchor[1]));
			if (reach > CitizenRoute.ROUTE_REACH)
			{
				violations.add(label + ": waypoint " + i + " of '" + routeId + "' is " + reach
					+ " tiles from its walker, over " + CitizenRoute.ROUTE_REACH);
			}
		}
	}

	/**
	 * Reads a route's waypoints into {@code out}, as {x, y, plane, pauseTicks}, and
	 * reports each one that is not a tile.
	 *
	 * @return true if every waypoint was a tile
	 */
	private static boolean waypoints(String label, JsonElement element, List<int[]> out, List<String> violations)
	{
		if (element == null || !element.isJsonArray())
		{
			return true;
		}
		boolean allTiles = true;
		JsonArray array = element.getAsJsonArray();
		for (int i = 0; i < array.size(); i++)
		{
			int[] tile = tile(array.get(i));
			if (tile == null)
			{
				violations.add(label + ": waypoint " + i + " is not a tile (x and y above 0, plane 0..3), "
					+ "and the loader drops the whole route over it");
				allTiles = false;
			}
			else
			{
				out.add(tile);
			}
		}
		return allTiles;
	}

	/**
	 * {x, y, plane, pauseTicks} of a point object, or null if it is not a tile — by the
	 * same standard as {@link EntityDefinition#toWorldPoint}, which is what the loader
	 * holds both a waypoint and a {@code worldLocation} to.
	 */
	private static int[] tile(JsonElement element)
	{
		if (element == null || !element.isJsonObject())
		{
			return null;
		}
		JsonObject point = element.getAsJsonObject();
		Integer x = integer(point.get("x"));
		Integer y = integer(point.get("y"));
		Integer plane = integer(point.get("plane"));
		Integer pause = integer(point.get("pauseTicks"));
		if (x == null || y == null || plane == null)
		{
			return null;
		}
		if (x <= 0 || y <= 0 || plane < 0 || plane > 3)
		{
			return null;
		}
		return new int[]{x, y, plane, pause == null ? 0 : pause};
	}

	private static Integer integer(JsonElement element)
	{
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber())
		{
			return null;
		}
		try
		{
			return element.getAsInt();
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	private static String string(JsonElement element)
	{
		return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
			? element.getAsString()
			: null;
	}

	private static int countContaining(List<String> violations, String fragment)
	{
		int n = 0;
		for (String violation : violations)
		{
			if (violation.contains(fragment))
			{
				n++;
			}
		}
		return n;
	}

	private static JsonObject read(String resource) throws IOException
	{
		InputStream in = ShippedRouteLintTest.class.getClassLoader().getResourceAsStream(resource);
		assertNotNull(resource + " is not on the test classpath", in);
		try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
		{
			return TestGson.injected().fromJson(reader, JsonObject.class);
		}
	}
}
