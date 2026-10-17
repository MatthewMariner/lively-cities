package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The Grand Exchange's own townsfolk stand in groups or walk routes, and
 * {@code docs/SET-PIECE-CHECK.md} says where.
 *
 * <p><b>Why this exists.</b> The fifteen {@code add2} records in {@code 12598.json} were
 * placed on 2026-09-01 one to a tile across the compound, and in game the plugin author
 * found them "standing there awkwardly". On 2026-10-15 they were re-staged: nine stand in
 * three groups on the Exchange's floor and six walk two loops. Nothing else in the build
 * knows that, so nothing would notice one of them drifting back to standing alone: the
 * placement and route tests ask whether a tile is shared or on a path, not whether the
 * person on it is with anybody. This holds the staging to its five rules.
 *
 * <ul>
 *   <li><b>Nobody stands alone.</b> Every standing townsperson speaks in a conversation,
 *       every one of whose speakers is also standing, and stands within
 *       {@link #GROUP_REACH} tiles of another of them. A group that talks together and
 *       stands together is a group; a conversation between two people at opposite ends
 *       of the floor is not.</li>
 *   <li><b>Every walker is on a route, and every couple is a couple.</b> A walker on a
 *       lane has exactly one partner, on the same route and phase in the other lane, and
 *       the two of them talk together and with nobody else; a walker on lane 0 walks
 *       alone, with nobody else on its phase.</li>
 *   <li><b>Every group faces itself.</b> A group standing in one line with one facing,
 *       along that line, is a queue, and the tile in front of its front member has to be
 *       a player's tile at an Exchange booth. Any other group faces its own centre: every
 *       member's facing is within 45 degrees of the direction to it.</li>
 *   <li><b>No route crowds the crew or crosses the desk.</b> Every tile a lap passes
 *       through (the engine's own {@link CitizenRoute#tileAt}) is at least
 *       {@link #ROUTE_CLEARANCE_FROM_CREW} tiles from every cameo, and off the desk.</li>
 *   <li><b>Nobody stands where players walk to the booth.</b> The north booth's player
 *       tiles are reached from the arch's gap by stepping diagonally and then straight,
 *       the way the plugin's own walkers and the game's both do ({@link #approachTiles}).
 *       No standing townsperson is on any tile of any of those walks. The queue used to
 *       stand in a column on the last stretch of them, {@code x = 3165}, and it was a
 *       queue in everybody's way.</li>
 * </ul>
 *
 * <p>The checklist half reads the table at the end of the Grand Exchange section of
 * {@code docs/SET-PIECE-CHECK.md}, which {@link SetPieceCheckTest} does not (it reads
 * {@code add3} entries): a row per townsperson with its tile, facing, conversation, route
 * and {@code ct walk} evidence, each of which has to be the record's own.
 *
 * <p><b>Proved by breaking the shipped data</b>, in
 * {@link #eachRuleCatchesItsBreakInTheShippedData}: the clean data first, then one break at
 * a time, each of which has to be reported. Mutations run against {@link #problems} and
 * {@link #checklistProblems} when this was written (2026-10-15), each red there: deleting
 * the group-reach comparison fails the "Merribold walks off" case (it survived the first
 * run, because that case looked only for his name and the facing rule says it too, so
 * every case now looks for its own rule's sentence); skipping the
 * all-speakers-stand test fails "Prudence joins the queue"; deleting the queue's booth
 * test fails "the queue faces east"; dropping the 45-degree comparison fails "Tallow
 * turns his back"; deleting the partner-lane comparison fails "Ottoline swaps lanes"; the
 * solo check, "Fitch falls in with the couple" (which survived the first run the same way,
 * Prudence's lane check naming him too); the crew and desk comparisons, their two
 * route cases; and comparing a row's tile, facing or conversation to itself fails that
 * row's case. On the shipped file itself (same day), each red in
 * {@link #theGrandExchangeTownsfolkStandInGroupsOrWalkRoutes}: Pettigrew back on his old
 * tile {@code 3175, 3463}; Tallow turned to face west, away from the group; and the ring's
 * north-west waypoint pulled in from {@code 3152, 3496} to {@code 3157, 3498}, which walks
 * its west side up {@code x = 3157}, two tiles from Gunnar. The in-memory probe in
 * {@link #eachRuleCatchesItsBreakInTheShippedData} puts a ring tile on {@code 3158, 3497},
 * two tiles from Sludgellama now that he stands straight behind the king at
 * {@code 3160, 3495}; it used {@code 3157, 3497}, two from his old tile, until he moved.
 *
 * <p>The queue was moved off the way in from the north arch later that day (a column up
 * {@code x = 3165} became a row along {@code y = 3492}), and the checks were re-broken
 * against it, each red. The queue case used to face the queue north and look for the word
 * "booth"; a row facing north is not a queue by that rule at all, so it fell through to the
 * facing-the-centre rule, whose message names the conversation {@code ge-booth-queue}, and
 * the word matched there: the case would have passed with the booth test deleted. It now
 * faces the row east and looks for the booth rule's own sentence, and deleting the booth
 * test (making its condition {@code false && ...}) turns it red. Deleting the approach
 * rule turns red the case that puts all four back in the old column (which the facing rule
 * alone passes, asserted in the same place) and the one that puts Crispin on the
 * diagonal; and on the shipped file, Crispin back on {@code 3165, 3495} turns all three
 * tests red.
 *
 * <p>The neighbouring guards were re-broken against the new tiles the same day, each red:
 * {@link SetPiecePlacementTest#noSetPieceSharesATileAndNothingStandsOnARoute} with
 * Marchant moved onto the east road at {@code 3180, 3489};
 * {@link CameoPlacementTest#theCrewKeepsItsDistanceFromEverybodyElse} with Crispin moved to
 * {@code 3158, 3497}, the mutation its own javadoc named then (it names
 * {@code 3162, 3495} now that the queue has moved, and that was re-run red); and
 * {@link SetPiecePlacementTest#twoCouplesOnOneRouteNeverShareATileOrTradeTiles} with the
 * east road walked out and back along one row, {@code y = 3490}, which puts Fitch on
 * Prudence and Quill's tile.
 */
public class GrandExchangeStagingTest
{
	private static final int GRAND_EXCHANGE = 12598;

	/** Item 12's uuid prefix; {@link AuthoredRecordsTest} owns it. */
	private static final String LIVERY_MARKER = "add2";

	private static final String DOC = "docs/SET-PIECE-CHECK.md";
	private static final String SECTION = "### The Grand Exchange: groups and routes";

	/**
	 * The furthest a standing townsperson may be from the nearest other member of the group
	 * it talks with: two tiles, Chebyshev, which is one empty tile between two people
	 * facing each other, the widest gap that still reads as one conversation.
	 */
	private static final int GROUP_REACH = 2;

	/**
	 * The nearest a route may come to a cameo. Three tiles, so that a walker's lane (a
	 * third of a tile off its path) never brushes the crew's shoulder and a couple passing
	 * the crew does not read as two more of it.
	 */
	private static final int ROUTE_CLEARANCE_FROM_CREW = 3;

	/** The central desk, booth tiles included: {@code x 3162..3167, y 3487..3492}. */
	private static final int DESK_MIN_X = 3162;
	private static final int DESK_MAX_X = 3167;
	private static final int DESK_MIN_Y = 3487;
	private static final int DESK_MAX_Y = 3492;

	/**
	 * The four tiles a player stands on to use an Exchange clerk (the {@code Exchange} op),
	 * two at the north booth and two at the south, read off {@code ct locs}: object 10061 on
	 * {@code 3164..3165, 3492} with its wall on the south edge, and on
	 * {@code 3164..3165, 3487} with its wall on the north edge.
	 */
	private static final List<WorldPoint> EXCHANGE_BOOTHS = Arrays.asList(
		new WorldPoint(3164, 3492, 0), new WorldPoint(3165, 3492, 0),
		new WorldPoint(3164, 3487, 0), new WorldPoint(3165, 3487, 0));

	/**
	 * The north arch's gap, {@code x 3162..3167, y 3499..3500}: the tiles between the two
	 * pillars, which is where a player enters the compound from the north.
	 */
	private static final int GAP_MIN_X = 3162;
	private static final int GAP_MAX_X = 3167;
	private static final int GAP_MIN_Y = 3499;
	private static final int GAP_MAX_Y = 3500;

	/** The row of the north booth's two player tiles. */
	private static final int NORTH_BOOTH_Y = 3492;

	/** cos 45 degrees, rounded down: how squarely a ring member has to face its centre. */
	private static final double FACING_CONE = 0.70;

	private static final Pattern ROW = Pattern.compile(
		"^\\| \\*\\*(\\w+)\\*\\* \\| `(\\d+), (\\d+), (\\d+)` \\| (north|south|east|west) \\| "
			+ "(?:`([\\w-]+)`|none) \\| (?:`([\\w-]+)`, phase (\\d+), lane (-?\\d+)|stands) \\| "
			+ "`ct walk (\\d+),(\\d+),(\\d+)` STANDABLE [^|]*\\|$",
		Pattern.MULTILINE);

	@Test
	public void theGrandExchangeTownsfolkStandInGroupsOrWalkRoutes()
	{
		Staging staging = shipped();
		assertEquals("the Grand Exchange's own townsfolk are the clean control",
			new ArrayList<String>(), problems(staging));

		// The sample guards: every rule is a loop looking for a counterexample, so a staging
		// that had stopped reaching them would pass having asked nothing.
		int standing = 0;
		int walking = 0;
		int couples = 0;
		for (Figure figure : staging.figures)
		{
			if (figure.route == null)
			{
				standing++;
			}
			else
			{
				walking++;
				couples += figure.lane == 1 ? 1 : 0;
			}
		}
		assertEquals("item 12's townsfolk in 12598.json", 15, staging.figures.size());
		assertEquals("standing in groups", 9, standing);
		assertEquals("walking", 6, walking);
		assertEquals("couples among the walkers", 2, couples);
		assertEquals("conversations: the queue, the three, the two, and one per couple", 5,
			staging.conversations.size());
		assertEquals("routes: the ring and the east road", 2, staging.routeTiles.size());
		assertEquals("cameos the routes keep clear of", 6, staging.crew.size());
	}

	@Test
	public void theChecklistHasARowForEveryTownspersonAndItIsTheirs() throws IOException
	{
		Staging staging = shipped();
		String doc = read();
		assertTrue("the Grand Exchange section has to exist", doc.contains(SECTION));
		assertEquals("checklist problems", new ArrayList<String>(),
			checklistProblems(section(doc), staging));
	}

	/**
	 * <b>Each rule is proved by breaking the shipped staging</b>, one change at a time, on
	 * copies; see the class javadoc for the mutations run against the checks themselves.
	 */
	@Test
	public void eachRuleCatchesItsBreakInTheShippedData() throws IOException
	{
		Staging clean = shipped();
		assertEquals(new ArrayList<String>(), problems(clean));

		// Each case names its own rule's sentence, not just the figure: Merribold walking off
		// also turns the group's centre away from where the other two face, and a case that
		// only looked for his name passed with the reach comparison deleted.
		assertProblem("Merribold walks off to the far side of the compound",
			clean.with("Merribold", f -> f.at(3150, 3470)), "Merribold talks in ge-market-talk and no one");
		assertProblem("Prudence, a walker, joins the queue's conversation",
			clean.speaking("ge-booth-queue", "Prudence"), "ge-booth-queue");

		Staging east = clean;
		for (String name : Arrays.asList("Winnifred", "Havelock", "Crispin", "Rowe"))
		{
			east = east.with(name, f -> f.facing(1536));
		}
		assertProblem("the queue faces east, away from the booth", east,
			"is not a player's tile at an Exchange booth");
		// The queue as it stood until it was moved off the way in: the column up x = 3165, which
		// is itself a valid queue by the facing rule, so only the approach rule can object.
		Staging column = clean;
		int row = 3493;
		for (String name : Arrays.asList("Winnifred", "Havelock", "Crispin", "Rowe"))
		{
			int y = row++;
			column = column.with(name, f -> f.at(3165, y).facing(0));
		}
		assertEquals("the old column is a queue facing a booth, so the facing rule is satisfied",
			new ArrayList<String>(), facingOnly(problems(column)));
		assertProblem("the queue stands in the column up x = 3165, in the players' way", column,
			"walk from the north arch to the north booth");
		assertProblem("Crispin steps back into the way in on the diagonal",
			clean.with("Crispin", f -> f.at(3164, 3497)), "Crispin stands on 3164,3497");
		assertProblem("Tallow turns his back on the group", clean.with("Tallow", f -> f.facing(512)),
			"Tallow faces 512");
		assertProblem("Ottoline swaps lanes, so the couple walks in one",
			clean.with("Ottoline", f -> f.walking(f.route, f.phase, -1)), "Ottoline walks lane -1");
		assertProblem("Fitch falls in with the road couple",
			clean.with("Fitch", f -> f.walking(f.route, 0, 0)), "Fitch walks alone on lane 0");

		assertProblem("the ring pulled in beside the crew",
			clean.withRouteTile("ge-ring", new WorldPoint(3158, 3497, 0)), "cameo");
		assertProblem("the east road walked over the desk",
			clean.withRouteTile("ge-east-road", new WorldPoint(3166, 3489, 0)), "desk");

		// The checklist, against the same clean staging.
		String section = section(read());
		assertEquals(new ArrayList<String>(), checklistProblems(section, clean));
		assertChecklistProblem("a wrong tile",
			section.replace("**Tallow** | `3170, 3484, 0`", "**Tallow** | `3170, 3483, 0`"), clean,
			"Tallow");
		assertChecklistProblem("a wrong facing",
			section.replace("**Tallow** | `3170, 3484, 0` | east", "**Tallow** | `3170, 3484, 0` | west"),
			clean, "Tallow");
		assertChecklistProblem("a wrong conversation",
			section.replace("**Tallow** | `3170, 3484, 0` | east | `ge-market-talk`",
				"**Tallow** | `3170, 3484, 0` | east | `ge-pillar-pair`"), clean, "Tallow");
		assertChecklistProblem("a wrong phase",
			section.replace("`ge-east-road`, phase 24", "`ge-east-road`, phase 25"), clean, "Fitch");
		assertChecklistProblem("walk evidence for another tile",
			section.replace("`ct walk 3170,3484,0`", "`ct walk 3170,3485,0`"), clean, "Tallow");
		assertChecklistProblem("a missing row", withoutRow(section, "Rowe"), clean, "Rowe");
	}

	/** Every way {@code staging} breaks the four rules, one sentence each. */
	static List<String> problems(Staging staging)
	{
		List<String> problems = new ArrayList<>();
		Map<String, Figure> byName = new HashMap<>();
		for (Figure figure : staging.figures)
		{
			byName.put(figure.name, figure);
		}

		Set<WorldPoint> approach = approachTiles();
		for (Figure figure : staging.figures)
		{
			if (figure.route == null
				&& approach.contains(new WorldPoint(figure.x, figure.y, figure.plane)))
			{
				problems.add(figure.name + " stands on " + figure.x + "," + figure.y + ", a tile "
					+ "on the walk from the north arch to the north booth");
			}
		}

		for (Figure figure : staging.figures)
		{
			List<String> talksIn = new ArrayList<>();
			for (Map.Entry<String, List<String>> conversation : staging.conversations.entrySet())
			{
				if (conversation.getValue().contains(figure.name))
				{
					talksIn.add(conversation.getKey());
				}
			}

			if (figure.route == null)
			{
				if (talksIn.isEmpty())
				{
					problems.add(figure.name + " stands and talks with nobody");
				}
				for (String id : talksIn)
				{
					boolean near = false;
					for (String other : staging.conversations.get(id))
					{
						Figure them = byName.get(other);
						if (them == null || them.route != null)
						{
							problems.add(figure.name + " stands and talks in " + id + " with "
								+ other + ", who is not standing with the group");
							continue;
						}
						near |= them != figure && distance(figure, them) <= GROUP_REACH;
					}
					if (!near)
					{
						problems.add(figure.name + " talks in " + id + " and no one of it stands "
							+ "within " + GROUP_REACH + " tiles of " + figure.x + "," + figure.y);
					}
				}
				continue;
			}

			if (!staging.routeTiles.containsKey(figure.route))
			{
				problems.add(figure.name + " walks route " + figure.route + ", which is not in the file");
			}
			List<Figure> samePhase = new ArrayList<>();
			for (Figure other : staging.figures)
			{
				if (other != figure && figure.route.equals(other.route) && other.phase == figure.phase)
				{
					samePhase.add(other);
				}
			}
			if (figure.lane == 0)
			{
				if (!samePhase.isEmpty())
				{
					problems.add(figure.name + " walks alone on lane 0 but shares phase " + figure.phase
						+ " of " + figure.route + " with " + names(samePhase));
				}
				continue;
			}
			if (samePhase.size() != 1 || samePhase.get(0).lane != -figure.lane)
			{
				problems.add(figure.name + " walks lane " + figure.lane + " of " + figure.route
					+ " and its phase holds " + names(samePhase) + ", not one partner in the other lane");
				continue;
			}
			Set<String> couple = new TreeSet<>(Arrays.asList(figure.name, samePhase.get(0).name));
			boolean talkTogether = false;
			for (String id : talksIn)
			{
				talkTogether |= couple.equals(new TreeSet<>(staging.conversations.get(id)));
			}
			if (!talkTogether)
			{
				problems.add(figure.name + " and " + samePhase.get(0).name + " walk as a couple and "
					+ "have no conversation of their own");
			}
		}

		for (Map.Entry<String, List<String>> conversation : staging.conversations.entrySet())
		{
			List<Figure> group = new ArrayList<>();
			for (String name : new LinkedHashSet<>(conversation.getValue()))
			{
				Figure figure = byName.get(name);
				if (figure != null && figure.route == null)
				{
					group.add(figure);
				}
			}
			if (group.size() < 2 || group.size() != new LinkedHashSet<>(conversation.getValue()).size())
			{
				continue;
			}
			problems.addAll(facingProblems(conversation.getKey(), group));
		}

		for (Map.Entry<String, List<WorldPoint>> route : staging.routeTiles.entrySet())
		{
			for (WorldPoint tile : route.getValue())
			{
				for (WorldPoint cameo : staging.crew)
				{
					if (Math.max(Math.abs(tile.getX() - cameo.getX()), Math.abs(tile.getY() - cameo.getY()))
						< ROUTE_CLEARANCE_FROM_CREW)
					{
						problems.add("route " + route.getKey() + " passes " + tile.getX() + ","
							+ tile.getY() + ", within " + (ROUTE_CLEARANCE_FROM_CREW - 1)
							+ " tiles of the cameo at " + cameo.getX() + "," + cameo.getY());
					}
				}
				if (tile.getX() >= DESK_MIN_X && tile.getX() <= DESK_MAX_X
					&& tile.getY() >= DESK_MIN_Y && tile.getY() <= DESK_MAX_Y)
				{
					problems.add("route " + route.getKey() + " passes " + tile.getX() + ","
						+ tile.getY() + ", on the desk");
				}
			}
		}
		return problems;
	}

	/**
	 * Every tile on a walk from the north arch's gap to a player's tile at the north booth,
	 * the booth tiles themselves included: from each gap tile, one step a tick by the
	 * signum of the distance left on each axis (diagonal until one axis is level, then
	 * straight), which is how {@code ct walk --path} steps and how a player's own walk
	 * runs when nothing is in the way.
	 */
	static Set<WorldPoint> approachTiles()
	{
		Set<WorldPoint> tiles = new LinkedHashSet<>();
		for (WorldPoint booth : EXCHANGE_BOOTHS)
		{
			if (booth.getY() != NORTH_BOOTH_Y)
			{
				continue;
			}
			for (int y = GAP_MIN_Y; y <= GAP_MAX_Y; y++)
			{
				for (int x = GAP_MIN_X; x <= GAP_MAX_X; x++)
				{
					int atX = x;
					int atY = y;
					tiles.add(new WorldPoint(atX, atY, booth.getPlane()));
					while (atX != booth.getX() || atY != booth.getY())
					{
						atX += Integer.signum(booth.getX() - atX);
						atY += Integer.signum(booth.getY() - atY);
						tiles.add(new WorldPoint(atX, atY, booth.getPlane()));
					}
				}
			}
		}
		return tiles;
	}

	/** A queue faces the booth it waits for; any other group faces its own centre. */
	private static List<String> facingProblems(String id, List<Figure> group)
	{
		List<String> problems = new ArrayList<>();
		Figure first = group.get(0);
		int[] step = step(first.orientation);
		boolean queue = step != null;
		for (Figure figure : group)
		{
			queue &= figure.orientation == first.orientation
				&& (step == null || (step[0] == 0 ? figure.x == first.x : figure.y == first.y));
		}

		if (queue)
		{
			Figure front = first;
			for (Figure figure : group)
			{
				if (figure.x * step[0] + figure.y * step[1] > front.x * step[0] + front.y * step[1])
				{
					front = figure;
				}
			}
			WorldPoint ahead = new WorldPoint(front.x + step[0], front.y + step[1], front.plane);
			if (!EXCHANGE_BOOTHS.contains(ahead))
			{
				problems.add(id + " stands in a line facing " + first.orientation + ", and the tile "
					+ "in front of " + front.name + " (" + ahead.getX() + "," + ahead.getY()
					+ ") is not a player's tile at an Exchange booth");
			}
			return problems;
		}

		double cx = 0;
		double cy = 0;
		for (Figure figure : group)
		{
			cx += figure.x;
			cy += figure.y;
		}
		cx /= group.size();
		cy /= group.size();
		for (Figure figure : group)
		{
			double dx = cx - figure.x;
			double dy = cy - figure.y;
			double length = Math.hypot(dx, dy);
			if (length == 0)
			{
				problems.add(figure.name + " stands on the centre of " + id + " and has nothing to face");
				continue;
			}
			double theta = 2 * Math.PI * figure.orientation / 2048.0;
			double alignment = (-Math.sin(theta) * dx - Math.cos(theta) * dy) / length;
			if (alignment < FACING_CONE)
			{
				problems.add(String.format("%s faces %d, %.2f aligned with the centre of %s at %.1f,%.1f "
					+ "(needs %.2f)", figure.name, figure.orientation, alignment, id, cx, cy, FACING_CONE));
			}
		}
		return problems;
	}

	/** Every way the checklist's table disagrees with {@code staging}, one sentence each. */
	static List<String> checklistProblems(String section, Staging staging)
	{
		List<String> problems = new ArrayList<>();
		Map<String, Figure> byName = new LinkedHashMap<>();
		for (Figure figure : staging.figures)
		{
			byName.put(figure.name, figure);
		}

		Set<String> seen = new TreeSet<>();
		Matcher row = ROW.matcher(section);
		while (row.find())
		{
			String name = row.group(1);
			Figure figure = byName.get(name);
			if (figure == null)
			{
				problems.add("the checklist has a row for " + name + ", who is not one of the townsfolk");
				continue;
			}
			if (!seen.add(name))
			{
				problems.add("the checklist lists " + name + " twice");
				continue;
			}
			int x = Integer.parseInt(row.group(2));
			int y = Integer.parseInt(row.group(3));
			int plane = Integer.parseInt(row.group(4));
			if (x != figure.x || y != figure.y || plane != figure.plane)
			{
				problems.add(name + " is listed at " + x + "," + y + "," + plane + " and stands at "
					+ figure.x + "," + figure.y + "," + figure.plane);
			}
			if (!row.group(5).equals(compass(figure.orientation)))
			{
				problems.add(name + " is listed facing " + row.group(5) + " and faces "
					+ compass(figure.orientation));
			}
			String talks = talksIn(figure, staging);
			if (!String.valueOf(row.group(6)).equals(String.valueOf(talks)))
			{
				problems.add(name + " is listed talking in " + row.group(6) + " and talks in " + talks);
			}
			String walks = row.group(7) == null ? null
				: row.group(7) + " " + row.group(8) + " " + row.group(9);
			String actual = figure.route == null ? null
				: figure.route + " " + figure.phase + " " + figure.lane;
			if (!String.valueOf(walks).equals(String.valueOf(actual)))
			{
				problems.add(name + " is listed walking " + walks + " and walks " + actual);
			}
			if (Integer.parseInt(row.group(10)) != figure.x || Integer.parseInt(row.group(11)) != figure.y
				|| Integer.parseInt(row.group(12)) != figure.plane)
			{
				problems.add(name + "'s walk evidence is for " + row.group(10) + "," + row.group(11)
					+ "," + row.group(12) + ", not its own tile");
			}
		}
		for (String name : byName.keySet())
		{
			if (!seen.contains(name))
			{
				problems.add(name + " has no row in the checklist");
			}
		}
		return problems;
	}

	/** The problems that are about facing, which is every one that is not about the way in. */
	private static List<String> facingOnly(List<String> problems)
	{
		List<String> out = new ArrayList<>();
		for (String problem : problems)
		{
			if (!problem.contains("walk from the north arch to the north booth"))
			{
				out.add(problem);
			}
		}
		return out;
	}

	private static void assertProblem(String what, Staging staging, String mentions)
	{
		List<String> problems = problems(staging);
		assertTrue(what + " has to be reported, mentioning '" + mentions + "': " + problems,
			problems.stream().anyMatch(p -> p.contains(mentions)));
	}

	private static void assertChecklistProblem(String what, String section, Staging staging,
		String mentions)
	{
		List<String> problems = checklistProblems(section, staging);
		assertTrue(what + " has to be reported, mentioning '" + mentions + "': " + problems,
			problems.stream().anyMatch(p -> p.contains(mentions)));
	}

	private static String withoutRow(String section, String name)
	{
		StringBuilder out = new StringBuilder();
		for (String line : section.split("\n", -1))
		{
			if (!line.startsWith("| **" + name + "** |"))
			{
				out.append(line).append('\n');
			}
		}
		return out.toString();
	}

	/** The first conversation {@code figure} speaks in, in file order, or null. */
	private static String talksIn(Figure figure, Staging staging)
	{
		for (Map.Entry<String, List<String>> conversation : staging.conversations.entrySet())
		{
			if (conversation.getValue().contains(figure.name))
			{
				return conversation.getKey();
			}
		}
		return null;
	}

	private static String names(List<Figure> figures)
	{
		List<String> out = new ArrayList<>();
		for (Figure figure : figures)
		{
			out.add(figure.name);
		}
		return out.toString();
	}

	private static int distance(Figure a, Figure b)
	{
		return Math.max(Math.abs(a.x - b.x), Math.abs(a.y - b.y));
	}

	/** The unit step a cardinal orientation faces, or null between two. */
	private static int[] step(int orientation)
	{
		switch (orientation)
		{
			case 0:
				return new int[]{0, -1};
			case 512:
				return new int[]{-1, 0};
			case 1024:
				return new int[]{0, 1};
			case 1536:
				return new int[]{1, 0};
			default:
				return null;
		}
	}

	private static String compass(int orientation)
	{
		switch (orientation)
		{
			case 0:
				return "south";
			case 512:
				return "west";
			case 1024:
				return "north";
			case 1536:
				return "east";
			default:
				return "orientation " + orientation;
		}
	}

	private static String read() throws IOException
	{
		File file = new File(DOC);
		assertTrue(file.getAbsolutePath() + " is missing", file.isFile());
		return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
	}

	/** From the section's heading to the next heading at its level or above, or the end. */
	private static String section(String doc)
	{
		int from = doc.indexOf(SECTION);
		assertTrue("no Grand Exchange section in " + DOC, from >= 0);
		Matcher next = Pattern.compile("^#{1,3} ", Pattern.MULTILINE).matcher(doc);
		int to = doc.length();
		if (next.find(from + SECTION.length()))
		{
			to = next.start();
		}
		return doc.substring(from, to);
	}

	private static Staging shipped()
	{
		RegionDefinition region = new RegionDataLoader(TestGson.injected()).loadRegion(GRAND_EXCHANGE);
		assertTrue("region " + GRAND_EXCHANGE + " failed to load", region != null);

		Staging staging = new Staging();
		Map<UUID, String> names = new HashMap<>();
		for (EntityDefinition entity : region.getEntities())
		{
			if (entity.isCameo())
			{
				staging.crew.add(entity.getWorldLocation());
			}
			if (!entity.getUuid().toString().startsWith(LIVERY_MARKER))
			{
				continue;
			}
			names.put(entity.getUuid(), entity.getName());
			WorldPoint at = entity.getWorldLocation();
			CitizenRoute route = entity.getRoute();
			staging.figures.add(new Figure(entity.getName(), at.getX(), at.getY(), at.getPlane(),
				entity.getOrientation(), route == null ? null : route.getId(),
				entity.getRoutePhaseTicks(), entity.getRouteLane()));
		}
		for (ConversationDefinition conversation : region.getConversations())
		{
			List<String> speakers = new ArrayList<>();
			for (ConversationDefinition.Line line : conversation.getLines())
			{
				String name = names.get(line.getSpeaker());
				speakers.add(name == null ? line.getSpeaker().toString() : name);
			}
			staging.conversations.put(conversation.getId(), speakers);
		}
		for (CitizenRoute route : region.getRoutes().values())
		{
			List<WorldPoint> tiles = new ArrayList<>();
			for (int t = 0; t < route.length(); t++)
			{
				tiles.add(route.tileAt(t));
			}
			staging.routeTiles.put(route.getId(), tiles);
		}
		return staging;
	}

	/** The townsfolk, what they say, where the routes go and where the crew stands. */
	static final class Staging
	{
		final List<Figure> figures = new ArrayList<>();
		final Map<String, List<String>> conversations = new LinkedHashMap<>();
		final Map<String, List<WorldPoint>> routeTiles = new LinkedHashMap<>();
		final List<WorldPoint> crew = new ArrayList<>();

		private Staging copy()
		{
			Staging out = new Staging();
			out.figures.addAll(figures);
			for (Map.Entry<String, List<String>> entry : conversations.entrySet())
			{
				out.conversations.put(entry.getKey(), new ArrayList<>(entry.getValue()));
			}
			for (Map.Entry<String, List<WorldPoint>> entry : routeTiles.entrySet())
			{
				out.routeTiles.put(entry.getKey(), new ArrayList<>(entry.getValue()));
			}
			out.crew.addAll(crew);
			return out;
		}

		Staging with(String name, UnaryOperator<Figure> change)
		{
			Staging out = copy();
			boolean found = false;
			for (int i = 0; i < out.figures.size(); i++)
			{
				if (out.figures.get(i).name.equals(name))
				{
					out.figures.set(i, change.apply(out.figures.get(i)));
					found = true;
				}
			}
			assertTrue("no townsperson " + name + " to change", found);
			return out;
		}

		Staging speaking(String conversation, String name)
		{
			Staging out = copy();
			assertTrue("no conversation " + conversation, out.conversations.containsKey(conversation));
			out.conversations.get(conversation).add(name);
			return out;
		}

		Staging withRouteTile(String route, WorldPoint tile)
		{
			Staging out = copy();
			assertTrue("no route " + route, out.routeTiles.containsKey(route));
			out.routeTiles.get(route).add(tile);
			return out;
		}
	}

	/** One townsperson, reduced to where it is, which way it faces and what it walks. */
	static final class Figure
	{
		final String name;
		final int x;
		final int y;
		final int plane;
		final int orientation;
		/** null for a figure that stands. */
		final String route;
		final int phase;
		final int lane;

		Figure(String name, int x, int y, int plane, int orientation, String route, int phase, int lane)
		{
			this.name = name;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.orientation = orientation;
			this.route = route;
			this.phase = phase;
			this.lane = lane;
		}

		Figure at(int x, int y)
		{
			return new Figure(name, x, y, plane, orientation, route, phase, lane);
		}

		Figure facing(int orientation)
		{
			return new Figure(name, x, y, plane, orientation, route, phase, lane);
		}

		Figure walking(String route, int phase, int lane)
		{
			return new Figure(name, x, y, plane, orientation, route, phase, lane);
		}
	}
}
