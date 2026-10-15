package com.matthewmariner.livelycities.data;

/**
 * Wire shape of one waypoint of a {@link RouteRecord}:
 * {@code {"x":2965,"y":3376,"plane":0,"pauseTicks":6}}.
 *
 * <p>A {@link PointRecord} plus how many game ticks a walker stands on the tile
 * once it gets there, so one boxed-coordinate validation covers both. Absent
 * {@code pauseTicks} means 0.
 */
public class WaypointRecord extends PointRecord
{
	public Integer pauseTicks;
}
