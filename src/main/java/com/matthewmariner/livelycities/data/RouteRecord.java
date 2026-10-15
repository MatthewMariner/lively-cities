package com.matthewmariner.livelycities.data;

import java.util.List;

/**
 * Wire shape of one entry in a region file's top-level {@code routes} array: a
 * named closed loop that the {@code StrollingCitizen} records in the same file walk.
 *
 * <p>Every field is nullable, for the reason {@link EntityRecord} gives: validation
 * happens once, in {@code CitizenRoute.fromRecord}, so there is a single place that
 * decides what an unusable route is.
 */
public class RouteRecord
{
	public String id;
	public List<WaypointRecord> waypoints;
}
