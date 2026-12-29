package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The Falador protest as the owner asked for it after walking it on 2026-10-15: round the
 * Statue of Saradomin, chanting at it, with the spot the Falador teleport lands on left
 * clear so that a player arrives at the edge of the crowd and not inside it.
 *
 * <p>The tiles themselves are in {@code docs/SET-PIECE-CHECK.md}, checked offline with
 * {@code ct walk}; {@link SetPiecePlacementTest} holds the protest, like every set piece,
 * off other records' tiles and off the routes. What this adds is the two things the owner
 * chose, as rules over the shipped data, so that a later tidy-up cannot quietly turn the
 * crowd round or stand somebody on the arrival tile.
 */
public class ProtestPlacementTest
{
	private static final int FALADOR = 11828;

	/** The Statue of Saradomin, a blocked tile ({@code ct walk 2965,3381,0}). */
	private static final WorldPoint STATUE = new WorldPoint(2965, 3381, 0);

	/**
	 * Where the Falador teleport puts a player, about {@code 2965, 3378}, and a tile round
	 * it: x {@code 2964..2966}, y {@code 3377..3379}, plane 0.
	 */
	private static final int GAP_MIN_X = 2964;
	private static final int GAP_MAX_X = 2966;
	private static final int GAP_MIN_Y = 3377;
	private static final int GAP_MAX_Y = 3379;

	/** The dwarf multicannon's model, drawn 3x3 round its tile. */
	private static final int MULTICANNON_MODEL = 2328;

	/**
	 * How far a protester may face from the true bearing of the statue: half an eighth of
	 * a turn, so the nearest of the eight compass points always passes and anything
	 * nearer still (the format allows any orientation) does too.
	 */
	private static final int FACING_TOLERANCE = 128;

	/**
	 * <b>Nothing stands on the teleport spot, and nothing wanders across it.</b> No
	 * record's tile in the dataset is in the gap, the multicannon's whole 3x3 is out of
	 * it, and no wander box takes in any tile of it.
	 *
	 * <p>Mutations (2026-10-15), each red: Rohese moved from {@code 2963, 3378} to
	 * {@code 2964, 3378}; the cannon moved from {@code 2967, 3375} to {@code 2967, 3376},
	 * whose 3x3 reaches row 3377 while its own tile stays out of the gap; and Amice's box
	 * widened east from {@code 2961..2962} to {@code 2961..2964}, back over the column it
	 * paced before the protest moved. The control is the shipped data, green, and the
	 * sample guard below.
	 */
	@Test
	public void theTeleportSpotIsLeftClear()
	{
		List<String> problems = new ArrayList<>();
		int cannons = 0;
		int falador = 0;

		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertTrue("region " + regionId + " failed to load", region != null);

			for (EntityDefinition entity : region.getEntities())
			{
				WorldPoint at = entity.getWorldLocation();
				if (regionId == FALADOR)
				{
					falador++;
				}
				if (inGap(at.getX(), at.getY(), at.getPlane()))
				{
					problems.add(entity.label() + " (" + regionId + ".json) stands on "
						+ at.getX() + "," + at.getY());
				}

				if (isMulticannon(entity))
				{
					cannons++;
					for (int dx = -1; dx <= 1; dx++)
					{
						for (int dy = -1; dy <= 1; dy++)
						{
							if (inGap(at.getX() + dx, at.getY() + dy, at.getPlane()))
							{
								problems.add("the multicannon at " + at.getX() + "," + at.getY()
									+ " covers " + (at.getX() + dx) + "," + (at.getY() + dy));
							}
						}
					}
				}

				EntityDefinition.WanderBox box = entity.getWanderBox();
				if (box != null && box.getPlane() == 0
					&& box.getMinX() <= GAP_MAX_X && box.getMaxX() >= GAP_MIN_X
					&& box.getMinY() <= GAP_MAX_Y && box.getMaxY() >= GAP_MIN_Y)
				{
					problems.add(entity.label() + " (" + regionId + ".json) wanders " + box);
				}
			}
		}

		assertTrue("the Falador teleport spot is not clear: " + problems, problems.isEmpty());
		// The sample: a loop that met no cannon and no Falador record would pass having
		// looked at nothing. One cannon ships, the protest's, among Falador's 49 records
		// (43 until the town strays, NOTICE item 20, added six in 11828.json, and 49
		// until the nostalgia market, NOTICE item 21, added 34).
		assertEquals("multicannons checked", 1, cannons);
		assertEquals("Falador records checked", 83, falador);
	}

	/**
	 * <b>Every protester faces the statue.</b> A protester is a record that speaks in
	 * {@code fal-protest}; each one's orientation has to be within
	 * {@link #FACING_TOLERANCE} of the bearing from its tile to the statue's. The bearing
	 * uses the client's convention ({@code 0} south, {@code 512} west, {@code 1024} north,
	 * {@code 1536} east), the one {@link CameoPlacementTest} reads off
	 * {@code CitizenWalk}.
	 *
	 * <p>Mutations (2026-10-15), each red: Osmund, west of the statue, turned from east
	 * (1536) to north (1024); Rohese, south-west of it, turned from north-east (1280) to
	 * north (1024), 192 units off a bearing of 1216; and the bearing computed with the sign
	 * of {@code dx} flipped, which mirrors east and west and fails all ten figures not on
	 * the statue's own column (and {@link #theBearingUsesTheClientsCompass}).
	 */
	@Test
	public void everyProtesterFacesTheStatue()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		RegionDefinition falador = loader.loadRegion(FALADOR);
		assertTrue("Falador failed to load", falador != null);

		Set<UUID> speakers = new LinkedHashSet<>();
		for (ConversationDefinition conversation : falador.getConversations())
		{
			if (conversation.getId().equals("fal-protest"))
			{
				for (ConversationDefinition.Line line : conversation.getLines())
				{
					speakers.add(line.getSpeaker());
				}
			}
		}

		List<String> problems = new ArrayList<>();
		int protesters = 0;
		for (EntityDefinition entity : falador.getEntities())
		{
			if (!speakers.contains(entity.getUuid()))
			{
				continue;
			}
			protesters++;
			WorldPoint at = entity.getWorldLocation();
			int bearing = bearing(STATUE.getX() - at.getX(), STATUE.getY() - at.getY());
			int off = Math.floorMod(entity.getOrientation() - bearing + 1024, 2048) - 1024;
			if (Math.abs(off) > FACING_TOLERANCE)
			{
				problems.add(entity.getName() + " at " + at.getX() + "," + at.getY() + " faces "
					+ entity.getOrientation() + " and the statue is at " + bearing);
			}
		}

		assertTrue("protester(s) not facing the statue: " + problems, problems.isEmpty());
		// Ten Protesters and the ghost, every one of whom has lines.
		assertEquals("protesters checked", 11, protesters);
	}

	/** The bearing tests itself: the four sides of the statue and two diagonals. */
	@Test
	public void theBearingUsesTheClientsCompass()
	{
		assertEquals("north of the statue faces south", 0, bearing(0, -1));
		assertEquals("east of it faces west", 512, bearing(-1, 0));
		assertEquals("south of it faces north", 1024, bearing(0, 1));
		assertEquals("west of it faces east", 1536, bearing(1, 0));
		assertEquals("south-west of it faces north-east", 1280, bearing(1, 1));
		assertEquals("north-east of it faces south-west", 256, bearing(-1, -1));
	}

	/**
	 * @return the orientation, {@code 0..2047}, that faces along {@code (dx, dy)}, with
	 * {@code dy} growing to the north
	 */
	static int bearing(int dx, int dy)
	{
		double theta = Math.atan2(-dx, -dy);
		return Math.floorMod((int) Math.round(theta * 1024 / Math.PI), 2048);
	}

	private static boolean inGap(int x, int y, int plane)
	{
		return plane == 0 && x >= GAP_MIN_X && x <= GAP_MAX_X && y >= GAP_MIN_Y && y <= GAP_MAX_Y;
	}

	private static boolean isMulticannon(EntityDefinition entity)
	{
		int[] models = entity.getModelIds();
		if (entity.getType() != EntityType.Scenery || models == null)
		{
			return false;
		}
		for (int model : models)
		{
			if (model == MULTICANNON_MODEL)
			{
				return true;
			}
		}
		return false;
	}
}
