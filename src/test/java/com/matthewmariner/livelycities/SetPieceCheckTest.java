package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@code docs/SET-PIECE-CHECK.md} against the {@code add3} records it describes, the
 * way {@link CityTopUpCheckTest} reads the top-up's walk.
 *
 * <h2>Vacuous today, and this says so</h2>
 *
 * <p>No {@code add3} record ships yet, so {@link #FIGURES} is zero, the document lists no
 * entry and {@link #theChecklistNamesEveryAuthoredFigureExactlyOnce} compares an empty
 * set with an empty set. What it does check today is that the document still opens the
 * way it must (how the tiles were checked offline, and what that cannot tell you) and
 * that its worked example is not mistaken for an entry. The checking itself is proved
 * against a fixture instead, in {@link #theCheckCatchesEachWayAChecklistCanBeWrong}: it
 * builds a small document and a small set of figures, shows the clean pair produces no
 * problems, and then breaks the document one way at a time. Without that, a check
 * that always returned "no problems" would sit green over an empty list for ever and
 * the first real figure would be the first time anything noticed.
 *
 * <p>The first content commit moves {@link #FIGURES}, and the same commit adds that
 * many entries. Both are needed: the count is how an entry that failed to parse (and so
 * was checked by nothing) shows up as a number that does not match.
 *
 * <h2>What an entry is checked for</h2>
 *
 * <p>Everything a walker acts on: which record it is (by uuid, since a scenery record
 * has no name and two citizens may one day share one), the tile, the way it faces,
 * the examine line, the name when the record has one, and that the offline {@code Walk:}
 * evidence is present at all. The prose around the entries is not checked, for the reason
 * {@link CityTopUpCheckTest} gives.
 */
public class SetPieceCheckTest
{
	private static final String DOC = "docs/SET-PIECE-CHECK.md";

	/** The uuid prefix the set pieces carry; {@link AuthoredRecordsTest} owns it. */
	private static final String MARKER = "add3";

	/**
	 * How many {@code add3} records ship, and so how many entries the checklist holds.
	 * Zero: see the class comment. Moves with {@code AuthoredRecordsTest.SET_PIECES}.
	 */
	private static final int FIGURES = 0;

	/** A fenced block, which is where the format's worked example lives. */
	private static final Pattern FENCE = Pattern.compile("```.*?```", Pattern.DOTALL);

	/**
	 * One entry: from {@code - [ ] **Name** — } to the next entry, heading or rule.
	 * Identical to the top-up check's, so the two files read the same to a person.
	 */
	private static final Pattern ENTRY = Pattern.compile(
		"^- \\[[ x]\\] \\*\\*(.+?)\\*\\* — (.*?)(?=^- \\[[ x]\\]|^#|^---|\\z)",
		Pattern.MULTILINE | Pattern.DOTALL);

	private static final Pattern TILE = Pattern.compile("^`(\\d+), (\\d+), (\\d+)`");
	private static final Pattern FACING = Pattern.compile("facing (north|south|east|west)");
	private static final Pattern UUID = Pattern.compile(
		"uuid `(add3\\d{4}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})`");
	private static final Pattern EXAMINE = Pattern.compile(
		"Examine: \"(.*?)\"", Pattern.DOTALL);
	private static final Pattern WALK = Pattern.compile("(?m)^\\s*Walk: `ct walk [^`]+`");

	@Test
	public void theChecklistOpensWithHowTheTilesWereCheckedAndWhatThatCannotTellYou()
		throws IOException
	{
		String doc = read();
		assertTrue("the offline method has to be stated first",
			doc.contains("## How the tiles were checked offline"));
		assertTrue("and what it cannot tell you, which is the half that sends a human out",
			doc.contains("## What the offline check cannot tell you"));
		assertTrue("the map has to be named", doc.contains("Skretzo"));
		assertTrue("and dated", doc.contains("2026-10-14"));
		assertTrue("the method section comes before the limits section",
			doc.indexOf("## How the tiles were checked offline")
				< doc.indexOf("## What the offline check cannot tell you"));

		// The worked example in the format section is an entry-shaped line inside a code
		// fence; counting it would make a real figure's missing entry invisible.
		assertTrue("the format section's example has to exist for this to mean anything",
			doc.contains("- [ ] **Name** — `x, y, plane` facing south"));
		assertEquals("and it is not an entry", FIGURES, entries(doc).size());
	}

	@Test
	public void theChecklistNamesEveryAuthoredFigureExactlyOnce() throws IOException
	{
		List<Figure> figures = shippedFigures();
		assertEquals("add3 records in the data", FIGURES, figures.size());

		List<String> problems = problems(read(), figures);
		assertTrue("checklist problems: " + problems, problems.isEmpty());
		assertEquals("and the checklist holds one entry per record", FIGURES,
			entries(read()).size());
	}

	/**
	 * <b>The check is proved by breaking the document.</b> A clean pair first; then each
	 * way a checklist goes wrong, one at a time, each of which has to be reported.
	 *
	 * <p>Mutations run against {@link #problems} when this was written (2026-10-14), each
	 * red here: deleting the "record has no entry" loop fails the missing-entry case;
	 * deleting the duplicate test fails the duplicate case; comparing any one of x, y or
	 * the plane to itself fails the case for that coordinate; ignoring the facing word fails the facing case; not
	 * stripping fenced blocks fails {@link #anExampleInACodeFenceIsNotAnEntry}.
	 */
	@Test
	public void theCheckCatchesEachWayAChecklistCanBeWrong()
	{
		List<Figure> figures = Arrays.asList(
			new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Alwin", 2965, 3376, 0, 0,
				"Waiting for a bucket he has been told is coming."),
			new Figure("add30002-1a2b-4c3d-8e4f-0123456789ac", null, 2966, 3376, 0, 1536,
				"A bucket, set down."));
		String alwin = entry("Alwin", "2965, 3376, 0", "south",
			"add30001-1a2b-4c3d-8e4f-0123456789ab",
			"Waiting for a bucket he has been told is coming.");
		String bucket = entry("A bucket", "2966, 3376, 0", "east",
			"add30002-1a2b-4c3d-8e4f-0123456789ac", "A bucket, set down.");
		String clean = HEADER + alwin + bucket;

		assertEquals("a faithful checklist has no problems", new ArrayList<String>(),
			problems(clean, figures));

		assertProblem("a record with no entry", HEADER + alwin, figures, "has no entry");
		assertProblem("an entry twice", clean + alwin, figures, "twice");
		assertProblem("a wrong x", HEADER + alwin.replace("2965, 3376, 0", "2964, 3376, 0")
			+ bucket, figures, "tile");
		assertProblem("a wrong y", HEADER + alwin.replace("2965, 3376, 0", "2965, 3377, 0")
			+ bucket, figures, "tile");
		assertProblem("a wrong plane", HEADER + alwin.replace("2965, 3376, 0", "2965, 3376, 1")
			+ bucket, figures, "tile");
		assertProblem("a wrong facing", HEADER + alwin.replace("south", "north") + bucket,
			figures, "facing");
		assertProblem("a wrong name", HEADER + alwin.replace("**Alwin**", "**Alwyn**") + bucket,
			figures, "name");
		assertProblem("a wrong examine line", HEADER
			+ alwin.replace("is coming", "has come") + bucket, figures, "Examine");
		assertProblem("no walk evidence", HEADER + alwin.replace("Walk: `ct walk", "Walk: `ls")
			+ bucket, figures, "Walk:");
		assertProblem("an entry for a uuid that is not a record", clean + entry("Ghost",
			"1, 2, 0", "south", "add39999-1a2b-4c3d-8e4f-0123456789ad", "Boo."),
			figures, "no add3 record");
		assertProblem("an entry with no uuid", HEADER + alwin.replace(
			"add30001-1a2b-4c3d-8e4f-0123456789ab", "unknown") + bucket, figures, "uuid");
	}

	/** A fenced example is the format's documentation, not a figure to walk to. */
	@Test
	public void anExampleInACodeFenceIsNotAnEntry()
	{
		String doc = HEADER + "```\n" + entry("Name", "1, 2, 0", "south",
			"add30001-1a2b-4c3d-8e4f-0123456789ab", "x.") + "```\n";
		assertEquals("a fenced entry is not counted", 0, entries(doc).size());
		assertEquals("and an unfenced one is", 1, entries(HEADER + entry("Name", "1, 2, 0",
			"south", "add30001-1a2b-4c3d-8e4f-0123456789ab", "x.")).size());
		assertFalse("so a fenced example does not satisfy a record's entry", problems(doc,
			Arrays.asList(new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Name", 1, 2, 0, 0,
				"x."))).isEmpty());
	}

	private static final String HEADER = "# Fixture\n\n## The figures\n\n";

	private static String entry(String name, String tile, String facing, String uuid,
		String examine)
	{
		return "- [ ] **" + name + "** — `" + tile + "` facing " + facing + "\n"
			+ "      uuid `" + uuid + "`\n"
			+ "      Examine: \"" + examine + "\"\n"
			+ "      Part: none\n"
			+ "      Walk: `ct walk " + tile.replace(" ", "") + "` STANDABLE\n\n";
	}

	private static void assertProblem(String what, String doc, List<Figure> figures,
		String mentions)
	{
		List<String> problems = problems(doc, figures);
		boolean found = false;
		for (String problem : problems)
		{
			found |= problem.contains(mentions);
		}
		assertTrue(what + " has to be reported, mentioning '" + mentions + "': " + problems,
			found);
	}

	/**
	 * Every way {@code doc} disagrees with {@code figures}, one sentence each.
	 *
	 * <p>Both directions: a figure with no entry is a tile nobody is sent to, and an
	 * entry whose uuid is no record's is a walk to an empty square.
	 */
	static List<String> problems(String doc, List<Figure> figures)
	{
		List<String> problems = new ArrayList<>();
		TreeMap<String, Figure> byUuid = new TreeMap<>();
		for (Figure figure : figures)
		{
			byUuid.put(figure.uuid, figure);
		}

		TreeMap<String, Integer> seen = new TreeMap<>();
		for (Entry entry : entries(doc))
		{
			Matcher uuid = UUID.matcher(entry.body);
			if (!uuid.find())
			{
				problems.add("'" + entry.name + "' carries no uuid `add3...` line");
				continue;
			}

			Figure figure = byUuid.get(uuid.group(1));
			if (figure == null)
			{
				problems.add("'" + entry.name + "' names " + uuid.group(1)
					+ ", which is no add3 record");
				continue;
			}

			Integer before = seen.put(figure.uuid, 1);
			if (before != null)
			{
				problems.add("the checklist names " + figure.uuid + " twice");
				continue;
			}

			if (figure.name != null && !figure.name.equals(entry.name))
			{
				problems.add(figure.uuid + " has name '" + figure.name + "' and is listed as '"
					+ entry.name + "'");
			}

			Matcher tile = TILE.matcher(entry.body);
			if (!tile.find())
			{
				problems.add(figure.uuid + " has no `x, y, plane` tile");
			}
			else if (Integer.parseInt(tile.group(1)) != figure.x
				|| Integer.parseInt(tile.group(2)) != figure.y
				|| Integer.parseInt(tile.group(3)) != figure.plane)
			{
				problems.add(figure.uuid + " is listed at tile " + tile.group(1) + ","
					+ tile.group(2) + "," + tile.group(3) + " and stands at " + figure.x + ","
					+ figure.y + "," + figure.plane);
			}

			Matcher facing = FACING.matcher(entry.body);
			if (!facing.find())
			{
				problems.add(figure.uuid + " does not say which way it faces");
			}
			else if (!facing.group(1).equals(compass(figure.orientation)))
			{
				problems.add(figure.uuid + " is listed facing " + facing.group(1)
					+ " and is oriented " + figure.orientation + " ("
					+ compass(figure.orientation) + ")");
			}

			Matcher examine = EXAMINE.matcher(entry.body);
			if (!examine.find())
			{
				problems.add(figure.uuid + " has no Examine line");
			}
			else if (!examine.group(1).replaceAll("\\s+", " ").trim().equals(figure.examine))
			{
				problems.add(figure.uuid + " Examine is quoted as \"" + examine.group(1)
					+ "\" and reads \"" + figure.examine + "\"");
			}

			if (!WALK.matcher(entry.body).find())
			{
				problems.add(figure.uuid + " carries no Walk: `ct walk ...` evidence line");
			}
		}

		for (Figure figure : figures)
		{
			if (!seen.containsKey(figure.uuid))
			{
				problems.add(figure.uuid + " ('" + figure.name + "') has no entry");
			}
		}

		return problems;
	}

	/** @return the compass word the checklist uses for a JAU orientation */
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

	/** @return the entries of {@code doc}, ignoring anything inside a fenced block */
	static List<Entry> entries(String doc)
	{
		String unfenced = FENCE.matcher(doc).replaceAll("");
		List<Entry> out = new ArrayList<>();
		Matcher matcher = ENTRY.matcher(unfenced);
		while (matcher.find())
		{
			out.add(new Entry(matcher.group(1), matcher.group(2)));
		}
		return out;
	}

	private static List<Figure> shippedFigures()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<Figure> figures = new ArrayList<>();

		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			if (region == null)
			{
				continue;
			}

			for (EntityDefinition entity : region.getEntities())
			{
				if (!entity.getUuid().toString().startsWith(MARKER))
				{
					continue;
				}

				String name = entity.getName();
				figures.add(new Figure(entity.getUuid().toString(),
					name == null || name.trim().isEmpty() ? null : name,
					entity.getWorldLocation().getX(),
					entity.getWorldLocation().getY(),
					entity.getWorldLocation().getPlane(),
					entity.getOrientation(),
					entity.getExamineText()));
			}
		}

		return figures;
	}

	private static String read() throws IOException
	{
		File file = new File(DOC);
		assertTrue(file.getAbsolutePath() + " is missing, and it is the walk the set pieces "
			+ "are waiting on", file.isFile());
		return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
	}

	/** One shipped {@code add3} record, reduced to what the checklist states about it. */
	static final class Figure
	{
		final String uuid;
		final String name;
		final int x;
		final int y;
		final int plane;
		final int orientation;
		final String examine;

		Figure(String uuid, String name, int x, int y, int plane, int orientation,
			String examine)
		{
			this.uuid = uuid;
			this.name = name;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.orientation = orientation;
			this.examine = examine;
		}
	}

	static final class Entry
	{
		final String name;
		final String body;

		Entry(String name, String body)
		{
			this.name = name;
			this.body = body;
		}
	}
}
