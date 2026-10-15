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
 *   <li><b>A route has at least two waypoints, all on one plane.</b></li>
 *   <li><b>Consecutive waypoints are distinct</b>, counting the last and the first,
 *       since the loop closes there. Standing still is what {@code pauseTicks} is
 *       for.</li>
 *   <li><b>One lap is at most {@link CitizenRoute#MAX_LOOP_TICKS} ticks</b>: every
 *       leg's Chebyshev length plus every pause.</li>
 *   <li><b>Every {@code StrollingCitizen}'s route resolves in its own file.</b></li>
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
 * breaks every rule once (the distinct-waypoints rule twice, once across the wrap)
 * beside a route and a walker that sit exactly on the reach and loop-length limits.
 */
public class ShippedRouteLintTest
{
	/**
	 * Every route and walker in every shipped region file obeys the rules.
	 *
	 * <p>Two routes and six walkers since the Falador set pieces, all in
	 * {@code 11828.json}; four and twelve since Varrock's, which add the palace road
	 * and the bank loop and their six walkers in {@code 12853.json}. Mutation: moving Sabine's anchor 30 tiles east, out of reach of
	 * the west loop's first waypoint, turned this red on that data (2026-10-14).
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
		assertEquals("shipped routes checked", 4, checked[0]);
		assertEquals("shipped walkers checked", 12, checked[1]);
	}

	/**
	 * The fixture breaks each rule, and the lint reports each break — and nothing else.
	 *
	 * <p>Mutations, one at a time in {@link #check}: deleting the two-waypoint test,
	 * the one-plane test, the distinct-consecutive test, the loop-length test, the
	 * route-resolves test, the reach test and the duplicate-id test each left its count
	 * here at zero and this went red. Checking consecutive waypoints without the
	 * last-to-first pair — red (one of two). Writing the loop-length test as
	 * {@code >=} — red ({@code exactly-600} is reported); writing the reach test as
	 * {@code >=} — red (the fine walker's waypoint exactly 32 tiles out is reported);
	 * leaving the pauses out of the loop length — red ({@code 601} counts as 600).
	 * Running the walker rules over every citizen rather than only strollers — red (the
	 * bystander's stray {@code route} is reported).
	 */
	@Test
	public void theLintSeesEachRuleBrokenInTheFixture() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int[] counts = check(read("TestRegionData/1062.json"), "1062.json", violations);
		assertEquals("every route entry is looked at, usable or not", 10, counts[0]);
		assertEquals("every stroller is looked at, and only strollers", 3, counts[1]);

		assertEquals("'lonely': " + violations, 1, countContaining(violations, "needs at least 2"));
		assertEquals("'stairs': " + violations, 1, countContaining(violations, "more than one plane"));
		assertEquals("'stutter' in the middle and 'doubled-back' across the wrap: " + violations,
			2, countContaining(violations, "are the same tile"));
		assertEquals("'601', and not 'exactly-600': " + violations, 1, countContaining(violations, "ticks a lap"));
		assertEquals("the lost walker: " + violations, 1, countContaining(violations, "does not resolve"));
		assertEquals("the far walker, and not the fine one at exactly the reach: " + violations,
			1, countContaining(violations, "tiles from its walker"));
		assertEquals("'twice': " + violations, 1, countContaining(violations, "is used twice"));
		assertEquals("and nothing else: " + violations, 8, violations.size());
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
			for (JsonElement element : array)
			{
				if (!element.isJsonObject())
				{
					continue;
				}
				JsonObject route = element.getAsJsonObject();
				String id = string(route.get("id"));
				String label = file + " route '" + id + "'";

				if (id != null && !ids.add(id.trim()))
				{
					violations.add(label + ": the id is used twice");
				}

				List<int[]> waypoints = waypoints(route.get("waypoints"));
				if (id != null && !routes.containsKey(id.trim()))
				{
					routes.put(id.trim(), waypoints);
				}
				checkLoop(label, waypoints, violations);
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

	/** The waypoints that are tiles, as {x, y, plane, pauseTicks}; anything else is skipped. */
	private static List<int[]> waypoints(JsonElement element)
	{
		List<int[]> out = new ArrayList<>();
		if (element == null || !element.isJsonArray())
		{
			return out;
		}
		for (JsonElement waypoint : element.getAsJsonArray())
		{
			int[] tile = tile(waypoint);
			if (tile != null)
			{
				out.add(tile);
			}
		}
		return out;
	}

	/** {x, y, plane, pauseTicks} of a point object, or null if it is not one. */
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
