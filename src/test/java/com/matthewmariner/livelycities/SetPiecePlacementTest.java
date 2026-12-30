package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static com.matthewmariner.livelycities.Strollers.route;
import static com.matthewmariner.livelycities.Strollers.waypoint;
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
 *       one tile: seven pairs of scenery props on five tiles in Varrock (12852 and
 *       12853, one of the five holding three props), and two citizens, Elara and Rufus,
 *       on one tile in 12853. They were a person's choice and are not this test's
 *       business, so only a pair with an {@code add3} record in it is reported.</li>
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
 * <p>A third rule, {@link #twoCouplesOnOneRouteNeverShareATileOrTradeTiles}, is about the
 * walkers rather than the standing figures and is documented there, and a fourth,
 * {@link #noWanderBoxTakesInASetPieceTile}, keeps the wanderers' boxes off them.
 *
 * <p>The first two rules are proved by breaking the shipped data, in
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

	/**
	 * Set-piece props that are drawn bigger than the one tile they are placed on, by uuid,
	 * with how many tiles they reach on each side of it. The Falador multicannon
	 * ({@code add30020-...}, model 2328, placed on {@code 2967, 3375}) is a 3x3 visual
	 * centred on its tile, and {@code docs/SET-PIECE-CHECK.md} gives its footprint as
	 * {@code 2966..2968, 3374..3376}: radius 1. The flagpole (model 2281) is one tile.
	 */
	private static final Map<String, Integer> PROP_RADIUS = Collections.singletonMap(
		"add30020-af63-42d0-8657-9be149b21828", 1);

	/**
	 * The Statue of Saradomin, a 1x1 game object (gameval {@code falador_statue_saradomin},
	 * read with {@code ct locs 11828 --near 2965,3381,1}). It is not in the dataset, the
	 * protest ring is built round it, and a wanderer walking through it walks through stone.
	 */
	private static final WorldPoint FALADOR_STATUE = new WorldPoint(2965, 3381, 0);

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
		// no route: 77 set pieces, 388 records. The last pass over the routes (2026-10-15)
		// moved the distinct-tile pins and nothing else here: the park loop now goes round
		// the flowerbeds by a rectangle and not out and back along one row (88 distinct
		// tiles, 102 steps), the palace road lost the hairpin into the corner pocket at its
		// seam (85, 96 steps) and the bank loop's return leg moved to its own row (83, since
		// it is no longer the outward leg's tiles walked backwards). The west loop is as it was.
		// The Grand Exchange's re-staging (2026-10-15) added two routes and no set piece: the
		// ring outside the arches (76 steps, all distinct) and the east road in from the
		// Varrock gate, out along one row and back along the next (44 distinct tiles, a lap
		// of 48 with its pause). Ardougne's market square (issue #8, 2026-12-05) added
		// twenty set pieces and two routes: the ring round the open middle of the square
		// (34 steps, all distinct) and the round of the stall blocks (68 steps, all
		// distinct): 97 set pieces, 408 records, eight routes.
		int setPieces = 0;
		for (Placed record : shipped.records)
		{
			if (record.uuid.startsWith(MARKER))
			{
				setPieces++;
			}
		}
		assertEquals("set-piece records checked for a shared tile", 97, setPieces);
		// 408 until the town strays (NOTICE item 20) added 50 citizens.
		// 458 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		// 547 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("records checked against the routes", 749, shipped.records.size());
		// Eight until the nostalgia markets' four buyers (NOTICE item 21): 52 and 47 tiles in
		// Falador, 52 and 73 in Varrock.
		// 12 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("routes walked", 15, shipped.routes.size());
		int tiles = 0;
		for (TreeSet<String> path : shipped.routes.values())
		{
			tiles += path.size();
		}
		assertEquals("distinct tiles across all fifteen loops",
			88 + 81 + 85 + 83 + 76 + 44 + 34 + 68 + 52 + 47 + 52 + 73 + 123, tiles);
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
	 * <b>No wanderer's box takes in a set piece's tile.</b> A wandering citizen walks
	 * anywhere in its box, through the fake figures as well as round the real ones, so a
	 * box with a set piece in it is a townsperson walking through a protester or a queue
	 * every so often. Checked dataset-wide, against the box the engine walks (the one
	 * {@link EntityDefinition#getWanderBox} returns), on the same plane.
	 *
	 * <p>Added 2026-10-15, when the Falador protest moved into a ring round the statue and
	 * the boxes of Amice, Dunstan and Sir Wendes had to give up the tiles it took. The rule
	 * held before that move as well. Mutations, each red when it was written: Amice's box
	 * and tile put back to {@code 2963..2964, 3379..3383} and {@code 2964, 3381}, what she
	 * had before the move (four protesters' tiles in the box); Dunstan's put back to {@code 2963..2970, 3382..3387} (the ring's
	 * north side and the flagpole); and the {@code add3} filter dropped, which reports the
	 * ordinary citizens who stand inside wanderers' boxes all over the dataset.
	 *
	 * <p>The same day the check grew from each set piece's own tile to every tile of the
	 * Falador cannon's 3x3 and the statue's tile. Mutations, each red, and each green
	 * under the anchor-only version of this test: Amice and her box moved to
	 * {@code 2968..2970, 3372..3374}, which takes in the cannon's corner {@code 2968, 3374}
	 * and none of its other tiles; and a box over {@code 2965, 3380..3381}, which takes in
	 * the statue and no figure.
	 */
	@Test
	public void noWanderBoxTakesInASetPieceTile()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<EntityDefinition> wanderers = new ArrayList<>();
		List<EntityDefinition> setPieces = new ArrayList<>();
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertTrue("region " + regionId + " failed to load", region != null);
			for (EntityDefinition entity : region.getEntities())
			{
				if (entity.getWanderBox() != null)
				{
					wanderers.add(entity);
				}
				if (entity.getUuid().toString().startsWith(MARKER))
				{
					setPieces.add(entity);
				}
			}
		}

		// Every tile a set piece takes, not only its anchor: a prop that is bigger than the
		// tile it is placed on covers more, and so does the game's own scenery the set pieces
		// are built round. Both are listed above, with where each number comes from.
		Map<String, List<WorldPoint>> taken = new LinkedHashMap<>();
		int multiTileProps = 0;
		for (EntityDefinition piece : setPieces)
		{
			WorldPoint at = piece.getWorldLocation();
			Integer radius = PROP_RADIUS.get(piece.getUuid().toString());
			multiTileProps += radius == null ? 0 : 1;
			int reach = radius == null ? 0 : radius;
			List<WorldPoint> tiles = new ArrayList<>();
			for (int dx = -reach; dx <= reach; dx++)
			{
				for (int dy = -reach; dy <= reach; dy++)
				{
					tiles.add(new WorldPoint(at.getX() + dx, at.getY() + dy, at.getPlane()));
				}
			}
			taken.put(piece.label() + " at " + at.getX() + "," + at.getY(), tiles);
		}
		assertEquals("multi-tile props found among the set pieces: if the cannon's uuid changed "
			+ "its footprint has silently stopped being checked", PROP_RADIUS.size(), multiTileProps);
		taken.put("the Statue of Saradomin at " + FALADOR_STATUE.getX() + "," + FALADOR_STATUE.getY(),
			Collections.singletonList(FALADOR_STATUE));

		List<String> problems = new ArrayList<>();
		int tilesChecked = 0;
		for (List<WorldPoint> tiles : taken.values())
		{
			tilesChecked += tiles.size();
		}
		for (EntityDefinition wanderer : wanderers)
		{
			EntityDefinition.WanderBox box = wanderer.getWanderBox();
			for (Map.Entry<String, List<WorldPoint>> entry : taken.entrySet())
			{
				for (WorldPoint at : entry.getValue())
				{
					if (at.getPlane() == box.getPlane() && box.contains(at.getX(), at.getY()))
					{
						problems.add(wanderer.label() + " wanders " + box + ", which takes in "
							+ entry.getKey() + " (tile " + at.getX() + "," + at.getY() + ")");
					}
				}
			}
		}

		assertTrue("wander boxes over a set piece: " + problems, problems.isEmpty());
		// The sample, as in the test above: every box and every set piece was looked at.
		// 62 since the Grand Exchange re-staging made Deverell a StrollingCitizen and took
		// his box away (63 before).
		// 62 until the town strays (NOTICE item 20) added 40 wanderers.
		// 102 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 111 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("wander boxes checked", 119, wanderers.size());
		// 77 until Ardougne's market square added twenty (issue #8).
		assertEquals("set pieces checked against them", 97, setPieces.size());
		// 97 anchors, eight more tiles for the cannon's 3x3, and the statue.
		assertEquals("tiles checked against them", 97 + 8 + 1, tilesChecked);
	}

	/**
	 * <b>Two couples on one route are never on the same tile on the same tick, and never
	 * trade tiles between two ticks.</b>
	 *
	 * <p>A couple is two records with one route and one phase and opposite lanes, so a pair
	 * on one tile every tick is the point of it. The rule is about two <i>couples</i> (two
	 * phases) on one loop, which is how Falador's park loop and Varrock's bank loop ship.
	 * A walker stands on {@code S[floorMod(t + phase, |S|)]}, the engine's own expansion,
	 * so the whole lap is simulated tick by tick rather than reasoned about. A lane is only
	 * 40 units either side of the tile centre, so two couples that meet head-on on one row
	 * render on top of each other whichever lanes they are in: the bank loop's return leg
	 * ran back along {@code y = 3429}, the row its outward leg ran east along, and Hamo met
	 * Cicely there twice a lap. Passing on the next row is fine, and is what the fix did.
	 *
	 * <p>The swap half exists because two walkers going opposite ways along one row with
	 * an odd gap between them are never on one tile at a tick and still pass through each
	 * other between two of them.
	 *
	 * <p>Mutations (2026-10-15), each red when it was written: reverting the shipped
	 * {@code 12853.json} bank loop to its return leg on {@code y = 3429}, the data as it
	 * was before the fix, fails this test itself (Hamo and Beatrix's tile at lap tick 47,
	 * and a swap), and fails the distinct-tile pin in
	 * {@link #noSetPieceSharesATileAndNothingStandsOnARoute} as well; skipping the loop over
	 * the shipped pairs leaves {@code pairs} at zero and fails the count below; dropping the
	 * same-tile comparison, dropping the swap comparison, and comparing a phase with itself
	 * each fail a case of {@link #theCollisionRuleSeesTheOldBankLoopAndNothingElse}.
	 *
	 * <p>The neighbouring guard, the route rule above, was re-broken against the new tiles:
	 * a stationary record put on the park loop's new stop ({@code 3004,3379}) and another on
	 * the bank loop's new return row ({@code 3240,3430}) each turn
	 * {@link #noSetPieceSharesATileAndNothingStandsOnARoute} red.
	 *
	 * <p>The Grand Exchange's two routes (2026-10-15) were broken the same way: walking its
	 * east road out and back along one row, {@code y = 3490}, puts Fitch (phase 24) on the
	 * road couple's tile twice a lap and fails this test; and Marchant moved onto the road
	 * at {@code 3180,3489} fails {@link #noSetPieceSharesATileAndNothingStandsOnARoute}.
	 */
	@Test
	public void twoCouplesOnOneRouteNeverShareATileOrTradeTiles()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<String> problems = new ArrayList<>();
		int pairs = 0;
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertTrue("region " + regionId + " failed to load", region != null);

			Map<String, TreeSet<Integer>> phases = new TreeMap<>();
			for (EntityDefinition entity : region.getEntities())
			{
				if (entity.getRoute() != null)
				{
					phases.computeIfAbsent(entity.getRoute().getId(), id -> new TreeSet<>())
						.add(entity.getRoutePhaseTicks());
				}
			}

			for (Map.Entry<String, TreeSet<Integer>> entry : phases.entrySet())
			{
				CitizenRoute route = region.getRoutes().get(entry.getKey());
				List<Integer> list = new ArrayList<>(entry.getValue());
				for (int i = 0; i < list.size(); i++)
				{
					for (int j = i + 1; j < list.size(); j++)
					{
						pairs++;
						for (String problem : collisions(route, list.get(i), list.get(j)))
						{
							problems.add(regionId + ".json " + problem);
						}
					}
				}
			}
		}

		assertTrue("couples that meet on one tile: " + problems, problems.isEmpty());
		// Falador's park loop (phases 0 and 53) and Varrock's bank loop (0 and 48) were the
		// only two routes with two couples on them: the west loop and the palace road carry
		// one each, and walkers in one phase are a couple, not a collision. The Grand
		// Exchange's two (2026-10-15) each carry a couple and a solo walker half a lap behind
		// it, the ring at phases 0 and 38 and the east road at 0 and 24, which the rule
		// treats the same way: two phases on one loop. Ardougne's market square (issue #8,
		// 2026-12-05) puts two solo walkers half a lap apart on its round of the stall
		// blocks, phases 0 and 34 of a 68-tick lap, which is a fifth pair; its plaza ring
		// carries one couple.
		// 5 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("pairs of phases checked on a shared route", 6, pairs);
	}

	/**
	 * The rule is not vacuous: it reports the bank loop as it shipped before its return
	 * leg moved a row, and nothing about the loop as it ships, and each of its two halves
	 * (the shared tile, the swap) has a case of its own.
	 */
	@Test
	public void theCollisionRuleSeesTheOldBankLoopAndNothingElse()
	{
		// The loop as first shipped: the leg that closes it runs from 3253,3426 straight to
		// 3233,3429 and then west along y = 3429, the row the outward leg runs east along.
		CitizenRoute before = route("var-square-bank",
			waypoint(3233, 3429, 0), waypoint(3220, 3429, 0), waypoint(3216, 3433, 0),
			waypoint(3218, 3423, 0), waypoint(3218, 3426, 0), waypoint(3250, 3429, 0),
			waypoint(3253, 3422, 0, 4), waypoint(3253, 3426, 0));
		List<String> reported = collisions(before, 0, 48);
		assertTrue("the old loop puts the couples on one tile on one tick: " + reported,
			reported.stream().anyMatch(p -> p.contains("on the same tile")));

		// The loop as it ships: the return leg a row north, on y = 3430.
		CitizenRoute after = route("var-square-bank",
			waypoint(3233, 3430, 0), waypoint(3220, 3430, 0), waypoint(3216, 3433, 0),
			waypoint(3218, 3423, 0), waypoint(3218, 3426, 0), waypoint(3250, 3429, 0),
			waypoint(3253, 3422, 0, 4), waypoint(3253, 3426, 0), waypoint(3249, 3430, 0));
		assertEquals("the loop as it ships", new ArrayList<String>(), collisions(after, 0, 48));

		// A line walked there and back (a 20-tick loop). Nine ticks apart the walkers are
		// never on one tile and trade two between ticks 5 and 6; ten apart they meet on one.
		CitizenRoute line = route("line", waypoint(3200, 3200, 0), waypoint(3210, 3200, 0));
		List<String> swaps = collisions(line, 0, 9);
		assertTrue("an odd gap is a swap and never a shared tile: " + swaps,
			!swaps.isEmpty() && swaps.stream().allMatch(p -> p.contains("trade tiles")));
		List<String> meets = collisions(line, 0, 10);
		assertTrue("an even gap meets on a tile: " + meets,
			meets.stream().anyMatch(p -> p.contains("on the same tile")));

		// One phase is one couple, however it is spelled.
		assertEquals("a couple is not a collision", new ArrayList<String>(),
			collisions(line, 7, 7));
	}

	/**
	 * Every tick of one lap on which two couples of a route, {@code phaseA} and
	 * {@code phaseB} ticks into it, stand on one tile or trade tiles, one sentence each.
	 * Walkers in one phase are one couple and are not compared with themselves.
	 */
	static List<String> collisions(CitizenRoute route, int phaseA, int phaseB)
	{
		List<String> out = new ArrayList<>();
		if (phaseA == phaseB)
		{
			return out;
		}
		for (int t = 0; t < route.length(); t++)
		{
			WorldPoint a = route.tileAt((long) t + phaseA);
			WorldPoint b = route.tileAt((long) t + phaseB);
			WorldPoint nextA = route.tileAt((long) t + 1 + phaseA);
			WorldPoint nextB = route.tileAt((long) t + 1 + phaseB);
			if (a.equals(b))
			{
				out.add("route '" + route.getId() + "': phases " + phaseA + " and " + phaseB
					+ " are on the same tile " + a.getX() + "," + a.getY() + " at lap tick " + t);
			}
			else if (a.equals(nextB) && b.equals(nextA))
			{
				out.add("route '" + route.getId() + "': phases " + phaseA + " and " + phaseB
					+ " trade tiles " + a.getX() + "," + a.getY() + " and " + b.getX() + ","
					+ b.getY() + " between lap ticks " + t + " and " + (t + 1));
			}
		}
		return out;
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
