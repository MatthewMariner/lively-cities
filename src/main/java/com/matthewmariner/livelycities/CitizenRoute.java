package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.data.RouteRecord;
import com.matthewmariner.livelycities.data.WaypointRecord;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.coords.WorldPoint;

/**
 * One named closed loop from a region file's {@code routes}, validated and expanded
 * into the tile a walker stands on at every tick of the loop.
 *
 * <p><b>The expansion is the whole design.</b> A {@link CitizenStroll} does not walk
 * a route the way a {@link CitizenWalk} walks a box, accumulating a position one step
 * at a time. It looks its position up: at scene tick {@code t} a walker with phase
 * {@code p} stands on {@code S[floorMod(t + p, |S|)]}, having come from the entry
 * before it. Three consequences are the point, and none of them would hold for an
 * accumulated walk:
 * <ul>
 *   <li>two walkers with the same route and phase are on the same tile every tick,
 *       so a couple cannot drift apart;</li>
 *   <li>a walker that was culled comes back where the clock says it is, not where it
 *       froze, so it is still in step with whoever it was walking beside;</li>
 *   <li>a test can say exactly where a walker is on any tick without running the
 *       ticks before it.</li>
 * </ul>
 *
 * <p><b>The stepping rule is {@link CitizenWalk}'s, unchanged.</b> Each tick moves
 * {@code signum(dx), signum(dy)} towards the next waypoint — diagonal first, then
 * straight, one tile per tick, the speed the game walks at. A waypoint's
 * {@code pauseTicks} repeat its tile in the sequence, so a pause costs nothing at
 * run time either. After the last waypoint the walker heads back to the first, so
 * every route is a loop.
 *
 * <p><b>What is not checked here is walkability.</b> Like a wander box, a route is
 * stepped in straight lines with no collision lookup, so a leg that cuts a corner
 * cuts it through whatever is there. That is an authoring-time fact, settled off the
 * cache rather than per step — per-step region or collision lookups are exactly the
 * per-tick work this plugin does not do.
 *
 * <p>Client-free, like {@link EntityDefinition}: the whole dataset can be validated
 * and expanded without a game running.
 */
@Slf4j
public final class CitizenRoute
{
	/**
	 * The longest a waypoint may hold a walker: 50 ticks, thirty seconds. A longer
	 * pause is clamped to it, with a warning — a walker that stops for minutes is a
	 * stationary citizen authored the long way round.
	 */
	static final int MAX_PAUSE_TICKS = 50;

	/**
	 * How far, in tiles (Chebyshev), any waypoint of a walker's route may be from that
	 * walker's own {@code worldLocation}: 32.
	 *
	 * <p>A choice rather than a derivation, and the reason it has to exist at all is
	 * that a walker answers two different questions from two different tiles. Which
	 * region file it belongs to — and so whether the client has it in scope at all —
	 * is keyed on its authored tile, exactly as for every other entity. Whether it is
	 * close enough to draw, to talk and to click is asked of its live route tile. The
	 * further the loop reaches from the anchor, the more often the player can be beside
	 * the walker while the anchor's region is not part of the scene, and the walker then
	 * simply is not there. Half a region keeps a loop around its anchor's neighbourhood.
	 * The path between two waypoints never strays further from the anchor than the
	 * further of the two (each axis moves monotonically along a leg), so checking the
	 * waypoints checks the whole loop.
	 */
	public static final int ROUTE_REACH = 32;

	/**
	 * The longest a lap may be: 600 ticks, six minutes. A route whose loop is longer
	 * is dropped, with a warning; exactly 600 is kept.
	 *
	 * <p>Not a taste limit so much as a bound that has to exist before anything is
	 * allocated. The loop is expanded into one array entry per tick, so its length is
	 * a function of nothing but the authored coordinates and pauses — and a waypoint
	 * typed as {@code 2000000000} instead of {@code 2000} made that length overflow an
	 * {@code int} and the expansion throw out of the loader. The length is now summed
	 * in {@code long} and checked against this before a single array is built. Six
	 * minutes is also more than twice a lap round the edge of the whole 64-tile square
	 * {@link #ROUTE_REACH} allows around an anchor (256 ticks before pauses), so no
	 * stroll anybody means to author comes near it.
	 */
	public static final int MAX_LOOP_TICKS = 600;

	private final String id;
	private final int plane;
	private final List<WorldPoint> waypoints;
	private final int[] pauses;

	/** The expanded loop: the tile at each tick, {@code S} in the class javadoc. */
	private final int[] xs;
	private final int[] ys;

	/**
	 * The direction of the last step taken on arriving at each entry of {@code S} —
	 * the step itself when the entry was reached by one, and the previous entry's
	 * when it is a pause. A pausing walker therefore keeps facing, and keeps its
	 * lane, the way it was going.
	 */
	private final int[] dxs;
	private final int[] dys;

	private CitizenRoute(String id, List<WorldPoint> waypoints, int[] pauses)
	{
		this.id = id;
		this.plane = waypoints.get(0).getPlane();
		this.waypoints = Collections.unmodifiableList(waypoints);
		this.pauses = pauses;

		final int n = waypoints.size();
		int length = 0;
		for (int i = 0; i < n; i++)
		{
			length += pauses[i] + RenderPolicy.tileDistance(waypoints.get(i), waypoints.get((i + 1) % n));
		}

		xs = new int[length];
		ys = new int[length];
		int k = 0;
		for (int i = 0; i < n; i++)
		{
			WorldPoint here = waypoints.get(i);
			WorldPoint next = waypoints.get((i + 1) % n);

			// Arriving on the waypoint, then standing on it for its pause.
			for (int r = 0; r <= pauses[i]; r++)
			{
				xs[k] = here.getX();
				ys[k] = here.getY();
				k++;
			}

			// The leg to the next one, without its last tile: that tile is the next
			// waypoint's arrival, written by the next iteration — or, for the leg that
			// closes the loop, it is S[0].
			int x = here.getX();
			int y = here.getY();
			while (true)
			{
				x += Integer.signum(next.getX() - x);
				y += Integer.signum(next.getY() - y);
				if (x == next.getX() && y == next.getY())
				{
					break;
				}
				xs[k] = x;
				ys[k] = y;
				k++;
			}
		}

		dxs = new int[length];
		dys = new int[length];
		for (int i = 0; i < length; i++)
		{
			int before = i == 0 ? length - 1 : i - 1;
			int dx = xs[i] - xs[before];
			int dy = ys[i] - ys[before];
			if (dx != 0 || dy != 0)
			{
				dxs[i] = dx;
				dys[i] = dy;
			}
			else
			{
				// A pause. Never at i == 0: S[0] is the first waypoint, and it is always
				// arrived at by the last step of the leg that closes the loop, because
				// fromRecord refuses a route whose last waypoint is its first.
				dxs[i] = dxs[i - 1];
				dys[i] = dys[i - 1];
			}
		}
	}

	/**
	 * Validates one parsed {@code routes} entry.
	 *
	 * <p>Drops the whole route, with a warning, for anything that would make the
	 * loop meaningless: no id, fewer than two waypoints, a waypoint that is not a
	 * tile, waypoints on more than one plane, or two consecutive waypoints on the same
	 * tile (counting the last and the first, since the loop closes there). A walker
	 * that names a dropped route then stands still on its authored tile, which is the
	 * same "a citizen in the right place beats no citizen" degrade an unusable wander
	 * box gets. A {@code pauseTicks} outside 0..{@value #MAX_PAUSE_TICKS} is clamped
	 * rather than dropping the route. A loop longer than {@value #MAX_LOOP_TICKS}
	 * ticks is dropped, and that is decided from the summed leg lengths and pauses
	 * before anything is expanded — see {@link #MAX_LOOP_TICKS}.
	 *
	 * @return the route, or {@code null} if it is unusable. Never throws.
	 */
	@Nullable
	static CitizenRoute fromRecord(@Nullable RouteRecord record, int regionId)
	{
		if (record == null)
		{
			log.warn("region {}: null routes entry dropped", regionId);
			return null;
		}

		if (record.id == null || record.id.trim().isEmpty())
		{
			log.warn("region {}: a route with no id dropped — nothing could ever name it", regionId);
			return null;
		}

		final String id = record.id.trim();
		final String label = "region " + regionId + " route '" + id + "'";

		final List<WaypointRecord> raw = record.waypoints;
		if (raw == null || raw.size() < 2)
		{
			log.warn("{}: has {} waypoint(s), a loop needs at least 2 — dropped",
				label, raw == null ? 0 : raw.size());
			return null;
		}

		List<WorldPoint> waypoints = new ArrayList<>(raw.size());
		int[] pauses = new int[raw.size()];
		for (int i = 0; i < raw.size(); i++)
		{
			WaypointRecord entry = raw.get(i);
			WorldPoint tile = EntityDefinition.toWorldPoint(entry);
			if (tile == null)
			{
				log.warn("{}: waypoint {} is missing or is not a tile — dropped", label, i);
				return null;
			}

			if (!waypoints.isEmpty() && tile.getPlane() != waypoints.get(0).getPlane())
			{
				log.warn("{}: waypoint {} is on plane {} but the route starts on plane {} — "
						+ "a route on more than one storey is not a walk — dropped",
					label, i, tile.getPlane(), waypoints.get(0).getPlane());
				return null;
			}

			waypoints.add(tile);
			pauses[i] = pause(entry.pauseTicks, i, label);
		}

		for (int i = 0; i < waypoints.size(); i++)
		{
			int next = (i + 1) % waypoints.size();
			if (waypoints.get(i).equals(waypoints.get(next)))
			{
				log.warn("{}: waypoints {} and {} are the same tile {} — use pauseTicks to stand "
						+ "still — dropped", label, i, next, waypoints.get(i));
				return null;
			}
		}

		final long loopTicks = loopTicks(waypoints, pauses);
		if (loopTicks > MAX_LOOP_TICKS)
		{
			log.warn("{}: one lap of the loop is {} ticks, over the {} a route may take — dropped",
				label, loopTicks, MAX_LOOP_TICKS);
			return null;
		}

		return new CitizenRoute(id, waypoints, pauses);
	}

	/**
	 * How many ticks one lap takes — every leg's Chebyshev length plus every pause —
	 * summed in {@code long}, so that no coordinate an author can type makes it wrap.
	 * Each coordinate is a positive {@code int} (see {@link EntityDefinition#toWorldPoint}),
	 * so a single axis difference cannot overflow, and the sum of a list's worth of them
	 * cannot overflow a {@code long}.
	 */
	private static long loopTicks(List<WorldPoint> waypoints, int[] pauses)
	{
		final int n = waypoints.size();
		long ticks = 0;
		for (int i = 0; i < n; i++)
		{
			WorldPoint here = waypoints.get(i);
			WorldPoint next = waypoints.get((i + 1) % n);
			long dx = Math.abs((long) next.getX() - here.getX());
			long dy = Math.abs((long) next.getY() - here.getY());
			ticks += pauses[i] + Math.max(dx, dy);
		}
		return ticks;
	}

	private static int pause(@Nullable Integer raw, int index, String label)
	{
		if (raw == null)
		{
			return 0;
		}

		int clamped = Math.max(0, Math.min(MAX_PAUSE_TICKS, raw));
		if (clamped != raw)
		{
			log.warn("{}: waypoint {} pauseTicks {} is outside 0..{} — clamped to {}",
				label, index, raw, MAX_PAUSE_TICKS, clamped);
		}
		return clamped;
	}

	public String getId()
	{
		return id;
	}

	public int getPlane()
	{
		return plane;
	}

	/** @return the authored waypoints, in order, on {@link #getPlane()} */
	public List<WorldPoint> getWaypoints()
	{
		return waypoints;
	}

	/** @return the (clamped) pause at waypoint {@code index} */
	public int getPauseTicks(int index)
	{
		return pauses[index];
	}

	/** @return the number of ticks one lap of the loop takes, {@code |S|} */
	public int length()
	{
		return xs.length;
	}

	/** @return the index into {@code S} for a tick count, wrapping either way */
	int indexAt(long tick)
	{
		return (int) Math.floorMod(tick, (long) xs.length);
	}

	/** @return the tile a phase-0 walker stands on at {@code tick} */
	public WorldPoint tileAt(long tick)
	{
		int i = indexAt(tick);
		return new WorldPoint(xs[i], ys[i], plane);
	}

	int xAt(int index)
	{
		return xs[index];
	}

	int yAt(int index)
	{
		return ys[index];
	}

	/** @return the x component, -1..1, of the direction last travelled at {@code index} */
	int dxAt(int index)
	{
		return dxs[index];
	}

	/** @return the y component, -1..1, of the direction last travelled at {@code index} */
	int dyAt(int index)
	{
		return dys[index];
	}

	/**
	 * @return the furthest any waypoint is from {@code anchor}, in tiles (Chebyshev) —
	 * which is also the furthest any tile of the loop is, see {@link #ROUTE_REACH}
	 */
	int reachFrom(WorldPoint anchor)
	{
		int reach = 0;
		for (WorldPoint waypoint : waypoints)
		{
			reach = Math.max(reach, RenderPolicy.tileDistance(anchor, waypoint));
		}
		return reach;
	}

	@Override
	public String toString()
	{
		return "CitizenRoute{'" + id + "', " + waypoints.size() + " waypoints, " + xs.length
			+ " ticks, plane " + plane + '}';
	}
}
