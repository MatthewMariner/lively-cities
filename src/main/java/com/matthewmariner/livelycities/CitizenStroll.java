package com.matthewmariner.livelycities;

import javax.annotation.Nullable;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * One {@code StrollingCitizen}'s place on its {@link CitizenRoute}: which tile the
 * scene's clock puts it on, which tile it came from, which way it faces, and where to
 * draw it part-way between the two.
 *
 * <p><b>A position, not a walk.</b> {@link CitizenWalk} owns state that each tick
 * advances; this owns nothing that is not a function of the last scene tick it was
 * shown. {@link #seek(long)} is the only thing that moves it, and seeking to the same
 * tick twice is a no-op — which is what lets the scene re-seek every in-scope walker
 * on every visibility pass, including the passes a settings change runs, without a
 * setting ever being able to move anybody. The class javadoc of {@link CitizenRoute}
 * has the three consequences this buys.
 *
 * <p><b>The per-frame half is {@link CitizenWalk#localPoint}'s, plus a lane.</b> The
 * drawn position slides from the centre of the tile it left to the centre of the tile
 * it is on, by the frame's fraction of the game tick, in exactly the same arithmetic —
 * a lane-0 walker is drawn on exactly the path a wanderer would be. A walker in lane
 * -1 or +1 is drawn {@link #LANE_OFFSET} local units to the left or right of that
 * path, measured perpendicular to the way it is walking, so two walkers sharing a
 * route and a phase in lanes -1 and +1 walk side by side down one tile's corridor.
 * Where the route turns, the offset rotates with it over the frames of the turning
 * step rather than snapping, by the same fraction and at the same length — see
 * {@link #turningOffset}.
 *
 * <p><b>Client-thread-free</b>, like {@link CitizenWalk}: nothing here touches the
 * client, and {@link #localPoint} only reads the world view's scene rectangle.
 */
final class CitizenStroll
{
	/**
	 * How far a lane is from the centre of the path, in local units: 40, about a third
	 * of a 128-unit tile. Less than half a tile, so a walker in a lane is always drawn
	 * inside the tile it is on, and two walkers in opposite lanes are 80 units apart —
	 * close enough to read as a couple, far enough apart not to stand inside one another.
	 * That holds at every frame, corners and reversals included, because a turning lane
	 * rotates at this length instead of sliding across ({@link #turningOffset}); the
	 * drawn positions are whole local units, so part-way round a turn it can read as
	 * little as 78.7.
	 */
	static final int LANE_OFFSET = 40;

	private final CitizenRoute route;
	private final int phase;
	private final int lane;

	/** The scene tick this walker was last moved to. */
	private long sceneTick;

	/** Index into the route of the tile it is on, and of the one it came from. */
	private int index;
	private int previous;

	private CitizenStroll(CitizenRoute route, int phase, int lane)
	{
		this.route = route;
		this.phase = phase;
		this.lane = lane;
		seek(0);
	}

	/**
	 * @return the walker's place on its route, or {@code null} if it does not stroll —
	 * which is everything but a {@code StrollingCitizen} whose route validated
	 */
	@Nullable
	static CitizenStroll forDefinition(EntityDefinition definition)
	{
		CitizenRoute route = definition.getRoute();
		return route == null
			? null
			: new CitizenStroll(route, definition.getRoutePhaseTicks(), definition.getRouteLane());
	}

	/**
	 * Puts the walker where the scene's clock says it is: on
	 * {@code S[floorMod(sceneTick + phase, |S|)]}, having come from the entry before.
	 */
	void seek(long sceneTick)
	{
		this.sceneTick = sceneTick;
		this.index = route.indexAt(sceneTick + phase);
		this.previous = route.indexAt(sceneTick + phase - 1);
	}

	/** @return the scene tick this walker was last moved to */
	long getSceneTick()
	{
		return sceneTick;
	}

	/** @return the tile the walker is on, or walking onto */
	WorldPoint currentTile()
	{
		return new WorldPoint(route.xAt(index), route.yAt(index), route.getPlane());
	}

	/** @return the tile the current step started from; the current tile while pausing */
	WorldPoint stepStartTile()
	{
		return new WorldPoint(route.xAt(previous), route.yAt(previous), route.getPlane());
	}

	/** @return true while a step is in progress, false while it pauses on a waypoint */
	boolean isMoving()
	{
		return route.xAt(index) != route.xAt(previous) || route.yAt(index) != route.yAt(previous);
	}

	/**
	 * @return the direction of travel, in 0..2047 — also while pausing, when it is the
	 * direction it arrived in. Unlike a wanderer it never turns back to its authored
	 * {@code baseOrientation}: it is on its way somewhere, and a pause is not a stop.
	 */
	int getOrientation()
	{
		return CitizenWalk.orientationOf(route.dxAt(index), route.dyAt(index));
	}

	int getLane()
	{
		return lane;
	}

	CitizenRoute getRoute()
	{
		return route;
	}

	/**
	 * Where to draw the walker right now.
	 *
	 * @param worldView the view the entity is being placed in
	 * @param fraction  how far through the current game tick this frame is, 0..1
	 * @return the interpolated local position, lane included, or {@code null} if the tile
	 * it is on is outside the loaded scene — the caller then leaves the object where it
	 * was, as for a wanderer
	 */
	@Nullable
	LocalPoint localPoint(WorldView worldView, float fraction)
	{
		LocalPoint to = LocalPoint.fromWorld(worldView, currentTile());
		if (to == null)
		{
			return null;
		}

		double[] toOffset = laneOffset(lane, route.dxAt(index), route.dyAt(index));

		LocalPoint from = isMoving() ? LocalPoint.fromWorld(worldView, stepStartTile()) : null;
		if (from == null)
		{
			// Pausing, or stepping in from outside the scene (the same one tile of pop at
			// the edge of the render distance a wanderer accepts). A pause never changes
			// the direction it holds, so its lane is the one it arrived in.
			return lane == 0 ? to : shifted(to, toOffset, worldView);
		}

		float clamped = fraction < 0f ? 0f : (fraction > 1f ? 1f : fraction);

		// The centre-of-tile path, in exactly CitizenWalk.localPoint's arithmetic.
		int lx = from.getX() + Math.round((to.getX() - from.getX()) * clamped);
		int ly = from.getY() + Math.round((to.getY() - from.getY()) * clamped);

		if (lane != 0)
		{
			// The lane turns over the frames of the step that turns, from the side of the
			// direction it arrived at its last tile in to the side of the one it is
			// leaving in. At fraction 0 this is exactly where the previous tick's fraction
			// 1 left it, so a corner is a curve and not a sideways jump.
			double[] offset = turningOffset(lane,
				route.dxAt(previous), route.dyAt(previous), route.dxAt(index), route.dyAt(index), clamped);
			lx += (int) Math.round(offset[0]);
			ly += (int) Math.round(offset[1]);
		}

		// Same constructor as CitizenWalk.localPoint, for the same reason: a point whose
		// world view differs from the object's churns the client's registered-object list.
		return new LocalPoint(lx, ly, worldView);
	}

	/**
	 * The lane offset for one direction of travel, in local units.
	 *
	 * <p>Lane +1 is the walker's right hand and -1 its left: for a step {@code (dx, dy)}
	 * the right-hand perpendicular is {@code (dy, -dx)} (walking north, +y, the right
	 * hand is east, +x). Scaled to {@link #LANE_OFFSET} whatever the direction, so a
	 * diagonal walker is no further from the path than a straight one.
	 *
	 * @return {@code {x, y}}; both zero for lane 0
	 */
	static double[] laneOffset(int lane, int dx, int dy)
	{
		if (lane == 0 || (dx == 0 && dy == 0))
		{
			return new double[]{0d, 0d};
		}

		double scale = lane * LANE_OFFSET / Math.sqrt(dx * dx + dy * dy);
		return new double[]{dy * scale, -dx * scale};
	}

	/**
	 * The lane offset part-way through a step that may turn: the offset for the
	 * direction it arrived in, {@code (fromDx, fromDy)}, rotated towards the one for the
	 * direction it is leaving in, {@code (toDx, toDy)}, by {@code fraction} of the angle
	 * between them.
	 *
	 * <p><b>Rotated, never slid.</b> The offset stays {@link #LANE_OFFSET} long at every
	 * frame of the turn, and turns the short way round. Sliding it in a straight line
	 * from the old side to the new one instead cuts the corner: at a 90-degree turn the
	 * two lanes of a couple come within 56 units of each other, at 135 degrees about 30,
	 * and where the route doubles back on itself both lanes pass through the centre of
	 * the path at mid-step and the couple walk through one another.
	 *
	 * <p>A reversal has no short way round, so it always turns anticlockwise. That is
	 * the same rule for every walker, and it is applied to the right-hand side before the
	 * lane's sign is: lanes -1 and +1 are mirror images through the path at every frame,
	 * {@code 2 * LANE_OFFSET} apart, and change sides by swinging round each other.
	 *
	 * @return {@code {x, y}}; both zero for lane 0, which stays exactly on the path
	 */
	static double[] turningOffset(int lane, int fromDx, int fromDy, int toDx, int toDy, float fraction)
	{
		if (lane == 0)
		{
			return new double[]{0d, 0d};
		}

		boolean fromStill = fromDx == 0 && fromDy == 0;
		boolean toStill = toDx == 0 && toDy == 0;
		if (fromStill || toStill || (fromDx == toDx && fromDy == toDy) || fraction >= 1f)
		{
			// Not a turn, or the end of one — or a direction is missing, which a
			// validated route never has (every entry carries the step it was arrived by).
			// Whichever side is known, exactly, so the end of a step and the start of the
			// next agree to the unit.
			return toStill ? laneOffset(lane, fromDx, fromDy) : laneOffset(lane, toDx, toDy);
		}
		if (fraction <= 0f)
		{
			return laneOffset(lane, fromDx, fromDy);
		}

		// The right-hand side (dy, -dx) turns through the same angle as the direction
		// of travel does.
		double from = Math.atan2(-fromDx, fromDy);
		int cross = fromDx * toDy - fromDy * toDx;
		int dot = fromDx * toDx + fromDy * toDy;
		// Exactly back the way it came: atan2 would pick the side from the sign of a zero.
		double turn = cross == 0 ? Math.PI : Math.atan2(cross, dot);
		double angle = from + turn * fraction;
		double length = lane * LANE_OFFSET;
		return new double[]{Math.cos(angle) * length, Math.sin(angle) * length};
	}

	private static LocalPoint shifted(LocalPoint point, double[] offset, WorldView worldView)
	{
		return new LocalPoint(
			point.getX() + (int) Math.round(offset[0]),
			point.getY() + (int) Math.round(offset[1]),
			worldView);
	}
}
