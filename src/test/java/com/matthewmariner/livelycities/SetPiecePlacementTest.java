package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Two placement rules {@code docs/SET-PIECE-CHECK.md} states for the set pieces, held
 * against the shipped data rather than left to the offline check that wrote them.
 *
 * <ul>
 *   <li><b>No set-piece record shares a tile with any other record in the dataset.</b>
 *       Every {@code add3} record's {@code worldLocation} (a citizen's tile, a prop's
 *       tile, a stroller's anchor) is compared with every other record's, across all
 *       the shipped files and on the same plane. Upstream's own data has eight pairs on
 *       one tile, a stall and its owner, two guards on a gate; they were a person's
 *       choice and are not this test's business, so only a pair with an {@code add3}
 *       record in it is reported.</li>
 *   <li><b>Nothing stands on a route.</b> Every tile a walker passes through, which is
 *       {@link CitizenRoute#tileAt} over one whole lap (the engine's own expansion,
 *       closing leg and pauses included, not a re-implementation of it), is compared
 *       with every record in the dataset that is not itself a
 *       {@code StrollingCitizen}. A stroller's {@code worldLocation} is an anchor on its
 *       own loop by design (see {@link ShippedRouteLintTest}), so strollers are the one
 *       exception. The check is dataset-wide rather than per file, because a loop can
 *       leave the region its file is named for: Falador's west loop runs through region
 *       11572.</li>
 * </ul>
 *
 * <p>Both rules are proved by breaking the shipped data, in
 * {@link #eachRuleCatchesItsBreakInTheShippedData}: the clean data first, then one
 * record moved at a time. Mutations run against {@link #problems} when this was written
 * (2026-10-14), each of them red there: deleting the shared-tile check fails the "Hodge
 * onto Margery" case; comparing tiles without the plane fails the "a storey up" control
 * the other way round, by reporting it; expanding a route to its waypoints only, instead
 * of {@code tileAt} over a lap, fails the "flagpole on the west loop" case (2961,3376 is
 * a step between two waypoints, not one of them); checking only {@code add3} records
 * against the routes fails the "upstream record on the park loop" case; and dropping the
 * stroller exception fails {@link #noSetPieceSharesATileAndNothingStandsOnARoute} itself,
 * because every shipped stroller is anchored on its own loop.
 */
public class SetPiecePlacementTest
{
	/** The set pieces' uuid prefix; {@link AuthoredRecordsTest} owns it. */
	private static final String MARKER = "add3";

	@Test
	public void noSetPieceSharesATileAndNothingStandsOnARoute()
	{
		Shipped shipped = shipped();
		List<String> problems = problems(shipped.records, shipped.routes);
		assertTrue("set-piece placement problem(s): " + problems, problems.isEmpty());

		// The sample guards: both checks are loops looking for a counterexample, so data
		// that had stopped reaching them would pass having asked nothing. 27 is the Falador
		// set pieces (NOTICE item 14); the two routes are its two loops, 103 and 89 steps
		// a lap, each of which walks some of its tiles twice (in and out of the park
		// through one gap, up and back down the west street), so 81 distinct tiles apiece;
		// and 338 is the whole shipped roster. Varrock's (same day) moved them: 41 set
		// pieces and 352 records; four routes, adding the palace road (97 steps a lap, 86
		// distinct tiles, since the approach is walked up one column and down the next but
		// the main road is walked out and back) and the bank loop (93 steps, 52 distinct,
		// most of it a street walked out and back along the same row). Draynor's (same
		// day) added twelve standing figures and no route: 53 set pieces, 364 records. The
		// four other water queues (2026-10-15) added twenty-four more standing figures and
		// no route: 77 set pieces, 388 records.
		int setPieces = 0;
		for (Placed record : shipped.records)
		{
			if (record.uuid.startsWith(MARKER))
			{
				setPieces++;
			}
		}
		assertEquals("set-piece records checked for a shared tile", 77, setPieces);
		assertEquals("records checked against the routes", 388, shipped.records.size());
		assertEquals("routes walked", 4, shipped.routes.size());
		int tiles = 0;
		for (TreeSet<String> path : shipped.routes.values())
		{
			tiles += path.size();
		}
		assertEquals("distinct tiles across all four loops", 81 + 81 + 86 + 52, tiles);
	}

	@Test
	public void eachRuleCatchesItsBreakInTheShippedData()
	{
		Shipped shipped = shipped();
		assertEquals("the shipped data is the clean control", new ArrayList<String>(),
			problems(shipped.records, shipped.routes));

		Placed margery = find(shipped, "Margery");
		assertProblem("Hodge moved onto Margery's tile",
			moved(shipped, "Hodge", margery.x, margery.y, margery.plane), shipped, "shares");

		List<Placed> upstairs = moved(shipped, "Hodge", margery.x, margery.y, margery.plane + 1);
		assertEquals("a storey up is not the same tile", new ArrayList<String>(),
			problems(upstairs, shipped.routes));

		// 2961,3376 is on the west loop's leg from 2963,3374 to 2956,3380, between the
		// two waypoints rather than on either of them.
		Placed flagpole = find(shipped, "add30021");
		assertProblem("the flagpole moved onto a step of the west loop",
			moved(shipped, flagpole.label, 2961, 3376, 0), shipped, "fal-square-west");

		// An upstream figure, not a set piece: the route rule is about every record.
		Placed upstream = null;
		for (Placed record : shipped.records)
		{
			if (!record.uuid.startsWith(MARKER) && record.regionFile == 11828
				&& record.type != EntityType.StrollingCitizen)
			{
				upstream = record;
				break;
			}
		}
		assertTrue("there has to be an upstream Falador record to move", upstream != null);
		assertProblem("an upstream record moved onto a step of the park loop",
			moved(shipped, upstream.label, 2985, 3371, 0), shipped, "fal-square-park");
	}

	/**
	 * Every way {@code records} breaks the two rules against {@code routes}, one
	 * sentence each.
	 *
	 * @param routes each route's id (with its file) mapped to the tiles one lap passes
	 *     through, as {@code "x,y,plane"}
	 */
	static List<String> problems(List<Placed> records, Map<String, TreeSet<String>> routes)
	{
		List<String> problems = new ArrayList<>();

		for (int i = 0; i < records.size(); i++)
		{
			Placed a = records.get(i);
			for (int j = i + 1; j < records.size(); j++)
			{
				Placed b = records.get(j);
				if ((a.uuid.startsWith(MARKER) || b.uuid.startsWith(MARKER))
					&& a.tile().equals(b.tile()))
				{
					problems.add(a.label + " shares " + a.tile() + " with " + b.label);
				}
			}
		}

		for (Placed record : records)
		{
			if (record.type == EntityType.StrollingCitizen)
			{
				continue;
			}
			for (Map.Entry<String, TreeSet<String>> route : routes.entrySet())
			{
				if (route.getValue().contains(record.tile()))
				{
					problems.add(record.label + " stands at " + record.tile() + ", on route "
						+ route.getKey());
				}
			}
		}

		return problems;
	}

	private static void assertProblem(String what, List<Placed> records, Shipped shipped,
		String mentions)
	{
		List<String> problems = problems(records, shipped.routes);
		boolean found = false;
		for (String problem : problems)
		{
			found |= problem.contains(mentions);
		}
		assertTrue(what + " has to be reported, mentioning '" + mentions + "': " + problems,
			found);
	}

	private static Placed find(Shipped shipped, String label)
	{
		for (Placed record : shipped.records)
		{
			if (record.label.equals(label) || record.uuid.startsWith(label))
			{
				return record;
			}
		}
		throw new AssertionError("no shipped record " + label);
	}

	/** @return a copy of the shipped records with the one labelled {@code label} moved */
	private static List<Placed> moved(Shipped shipped, String label, int x, int y, int plane)
	{
		List<Placed> out = new ArrayList<>();
		boolean found = false;
		for (Placed record : shipped.records)
		{
			if (record.label.equals(label))
			{
				out.add(new Placed(record.uuid, record.label, record.type, record.regionFile,
					x, y, plane));
				found = true;
			}
			else
			{
				out.add(record);
			}
		}
		assertTrue("no shipped record " + label + " to move", found);
		return out;
	}

	private static Shipped shipped()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		Shipped out = new Shipped();
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertTrue("region " + regionId + " failed to load", region != null);

			for (EntityDefinition entity : region.getEntities())
			{
				WorldPoint at = entity.getWorldLocation();
				String uuid = entity.getUuid().toString();
				String name = entity.getName();
				out.records.add(new Placed(uuid,
					name == null || name.trim().isEmpty() ? uuid.substring(0, 8) : name,
					entity.getType(), regionId, at.getX(), at.getY(), at.getPlane()));
			}

			for (CitizenRoute route : region.getRoutes().values())
			{
				TreeSet<String> tiles = new TreeSet<>();
				for (int t = 0; t < route.length(); t++)
				{
					WorldPoint step = route.tileAt(t);
					tiles.add(step.getX() + "," + step.getY() + "," + step.getPlane());
				}
				out.routes.put(route.getId() + " (" + regionId + ".json)", tiles);
			}
		}
		return out;
	}

	private static final class Shipped
	{
		final List<Placed> records = new ArrayList<>();
		final Map<String, TreeSet<String>> routes = new LinkedHashMap<>();
	}

	/** One shipped record, reduced to where it stands. */
	static final class Placed
	{
		final String uuid;
		final String label;
		final EntityType type;
		final int regionFile;
		final int x;
		final int y;
		final int plane;

		Placed(String uuid, String label, EntityType type, int regionFile, int x, int y,
			int plane)
		{
			this.uuid = uuid;
			this.label = label;
			this.type = type;
			this.regionFile = regionFile;
			this.x = x;
			this.y = y;
			this.plane = plane;
		}

		String tile()
		{
			return x + "," + y + "," + plane;
		}
	}
}
