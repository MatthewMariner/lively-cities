package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.EntityRecord;
import com.matthewmariner.livelycities.data.PointRecord;
import com.matthewmariner.livelycities.data.RouteRecord;
import com.matthewmariner.livelycities.data.WaypointRecord;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import static org.junit.Assert.assertNotNull;

/**
 * Fixture builders for routes and the {@code StrollingCitizen}s that walk them.
 *
 * <p>A file of their own rather than more methods on {@link FakeRegions}: a stroller
 * is resolved against its file's routes while it is validated, so building one needs
 * the routes in hand, and every builder here goes through the real
 * {@link CitizenRoute#fromRecord} and {@link EntityDefinition#fromRecord} — only the
 * JSON bytes are skipped, as in {@link FakeRegions}.
 */
final class Strollers
{
	/** Distinct from {@link FakeRegions}' {@code 00000000-} uuids, so the two can share a scene. */
	private static final String UUID_FORMAT = "5a000000-0000-4000-8000-%012d";

	private static int uuids;

	private Strollers()
	{
	}

	static WaypointRecord waypoint(int x, int y, int plane)
	{
		return waypoint(x, y, plane, null);
	}

	static WaypointRecord waypoint(int x, int y, int plane, @Nullable Integer pauseTicks)
	{
		WaypointRecord waypoint = new WaypointRecord();
		waypoint.x = x;
		waypoint.y = y;
		waypoint.plane = plane;
		waypoint.pauseTicks = pauseTicks;
		return waypoint;
	}

	static RouteRecord routeRecord(String id, WaypointRecord... waypoints)
	{
		RouteRecord record = new RouteRecord();
		record.id = id;
		record.waypoints = new ArrayList<>(Arrays.asList(waypoints));
		return record;
	}

	/** A route that has to validate; the fixture is meaningless otherwise. */
	static CitizenRoute route(String id, WaypointRecord... waypoints)
	{
		CitizenRoute route = CitizenRoute.fromRecord(routeRecord(id, waypoints), 0);
		assertNotNull("the fixture route '" + id + "' did not validate", route);
		return route;
	}

	static Map<String, CitizenRoute> routes(CitizenRoute... routes)
	{
		Map<String, CitizenRoute> byId = new LinkedHashMap<>();
		for (CitizenRoute route : routes)
		{
			byId.put(route.getId(), route);
		}
		return byId;
	}

	/**
	 * A {@code StrollingCitizen} record: an ordinary walking body (a single model,
	 * {@code HumanIdle} and {@code HumanWalk}) on {@code worldLocation}, naming
	 * {@code route}.
	 */
	static EntityRecord record(int x, int y, int plane, @Nullable String route,
		@Nullable Integer phase, @Nullable Integer lane)
	{
		EntityRecord record = new EntityRecord();
		record.entityType = "StrollingCitizen";
		record.name = "Stroller " + (++uuids);
		record.uuid = String.format(UUID_FORMAT, uuids);
		record.examineText = "Out for a walk.";
		record.worldLocation = point(x, y, plane);
		record.modelIds = new int[]{100};
		record.idleAnimation = "HumanIdle";
		record.moveAnimation = "HumanWalk";
		record.route = route;
		record.routePhaseTicks = phase;
		record.routeLane = lane;
		return record;
	}

	/** Validates {@code record} against {@code routes}, as the loader would. */
	static EntityDefinition define(int fileRegionId, EntityRecord record, CitizenRoute... routes)
	{
		EntityDefinition definition = EntityDefinition.fromRecord(record, fileRegionId, routes(routes));
		assertNotNull("the fixture stroller did not validate at all", definition);
		return definition;
	}

	/** A stroller that has to end up walking {@code route}. */
	static EntityDefinition stroller(int fileRegionId, CitizenRoute route, int x, int y, int phase, int lane)
	{
		EntityDefinition definition = define(fileRegionId,
			record(x, y, route.getPlane(), route.getId(), phase, lane), route);
		assertNotNull("the fixture stroller was degraded to standing still", definition.getRoute());
		return definition;
	}

	static PointRecord point(int x, int y, int plane)
	{
		PointRecord point = new PointRecord();
		point.x = x;
		point.y = y;
		point.plane = plane;
		return point;
	}
}
