package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.matthewmariner.livelycities.FigureChecklist.Figure;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@code docs/SET-PIECE-CHECK.md} against the {@code add3} records it describes, the
 * way {@link CityTopUpCheckTest} reads the top-up's walk.
 *
 * <h2>No longer vacuous</h2>
 *
 * <p>The scaffolding shipped this with {@link #FIGURES} at zero, comparing an empty
 * document with an empty dataset; the Falador set pieces (NOTICE item 14) made it real,
 * with 27 entries. The checking is also proved against a fixture, in
 * {@link #theCheckCatchesEachWayAChecklistCanBeWrong}: it builds a small document and a
 * small set of figures, shows the clean pair produces no problems, and then breaks the
 * document one way at a time. Each content commit moves {@link #FIGURES} and adds that
 * many entries. Both are needed: the count is how an entry that failed to parse (and so
 * was checked by nothing) shows up as a number that does not match.
 *
 * <h2>What an entry is checked for</h2>
 *
 * <p>Everything a walker acts on: which record it is (by uuid, since a scenery record
 * has no name and two citizens may one day share one), the tile, the way it faces,
 * the examine line, the name when the record has one, that the offline {@code Walk:}
 * evidence is for <b>that record's own tile</b>, and that the {@code Part:} line names
 * exactly the conversation lines the record speaks (or says {@code none} when it speaks
 * in none). The last two were added with the Falador set pieces, after the scaffold
 * review found the document could paste one figure's walk under another's entry, or
 * promise a walker a line the figure never says, and stay green. The prose around the
 * entries is not checked, for the reason {@link CityTopUpCheckTest} gives.
 *
 * <p>Mutations run on the shipped document when those two were added (2026-10-14), each
 * red in {@link #theChecklistNamesEveryAuthoredFigureExactlyOnce}: pasting Hodge's walk
 * evidence as {@code ct walk 2950,3382,0} (Margery's tile) under his own entry; changing
 * Ivo's part from lines 1, 12 and 23 of 31 to 1, 12 and 24; and writing {@code Part: none}
 * on Gilbert, who speaks three lines of {@code fal-stroll-park}.
 */
public class SetPieceCheckTest
{
	private static final String DOC = "docs/SET-PIECE-CHECK.md";

	/** The uuid prefix the set pieces carry; {@link AuthoredRecordsTest} owns it. */
	private static final String MARKER = "add3";

	/** The parser, shared with {@link StrayCheckTest}; the set pieces state no boxes. */
	private static final FigureChecklist CHECK = new FigureChecklist(DOC, MARKER, false);

	/**
	 * How many {@code add3} records ship, and so how many entries the checklist holds.
	 * Moves with {@code AuthoredRecordsTest.SET_PIECES}. Zero in the scaffolding; 27 since
	 * the Falador set pieces (NOTICE item 14): the water queue's eight, the protest's
	 * eleven and its two props, and the six who walk the two loops. 41 since Varrock's
	 * (same day): the square fountain queue's eight and the six who walk the palace road
	 * and the bank loop. 53 since Draynor's (same day): eight beside the village's quest
	 * doors, the bank and the market, and four at the manor gate. 77 since the four other
	 * water queues (2026-10-15): six each at Lumbridge, Al Kharid, Edgeville and Ardougne.
	 * 97 since Ardougne's market square (issue #8, 2026-12-05): twenty in {@code 10547.json}.
	 */
	private static final int FIGURES = 97;

	@Test
	public void theChecklistOpensWithHowTheTilesWereCheckedAndWhatThatCannotTellYou()
		throws IOException
	{
		String doc = CHECK.read();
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
		assertEquals("and it is not an entry", FIGURES, FigureChecklist.entries(doc).size());
	}

	@Test
	public void theChecklistNamesEveryAuthoredFigureExactlyOnce() throws IOException
	{
		List<Figure> figures = CHECK.shippedFigures();
		assertEquals("add3 records in the data", FIGURES, figures.size());

		List<String> problems = CHECK.problems(CHECK.read(), figures);
		assertTrue("checklist problems: " + problems, problems.isEmpty());
		assertEquals("and the checklist holds one entry per record", FIGURES,
			FigureChecklist.entries(CHECK.read()).size());
	}

	/**
	 * <b>The check is proved by breaking the document.</b> A clean pair first; then each
	 * way a checklist goes wrong, one at a time, each of which has to be reported.
	 *
	 * <p>Mutations run against {@link FigureChecklist#problems} when this was written (2026-10-14), each
	 * red here: deleting the "record has no entry" loop fails the missing-entry case;
	 * deleting the duplicate test fails the duplicate case; comparing any one of x, y or
	 * the plane to itself fails the case for that coordinate; ignoring the facing word fails the facing case; not
	 * stripping fenced blocks fails {@link #anExampleInACodeFenceIsNotAnEntry}.
	 * Added with the Falador set pieces, the same day: accepting any {@code Walk:} line
	 * without comparing its tile fails the "walk for another tile" case; deleting the
	 * {@code Part:} comparison fails all three part cases; and formatting a two-line part
	 * as "lines 2, 12" rather than "lines 2 and 12" fails
	 * {@link #aPartIsWrittenTheWayTheChecklistWritesIt}.
	 *
	 * <p>The four diagonal facings were added on 2026-10-15, when the Falador protest moved
	 * into a ring round the statue and every protester turned to face it. Mutations run
	 * then, each red here and in {@link #theChecklistNamesEveryAuthoredFigureExactlyOnce}:
	 * taking the four two-part words out of {@link FigureChecklist} {@code FACING} (so "facing north-east" reads
	 * as "north"); putting {@code north} before {@code north-east} in the alternation,
	 * which reads the same way; and returning "north" for 1280 in {@link FigureChecklist#compass}.
	 */
	@Test
	public void theCheckCatchesEachWayAChecklistCanBeWrong()
	{
		List<Figure> figures = Arrays.asList(
			new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Alwin", 2965, 3376, 0, 0,
				"Waiting for a bucket he has been told is coming.", "none"),
			new Figure("add30002-1a2b-4c3d-8e4f-0123456789ac", null, 2966, 3376, 0, 1536,
				"A bucket, set down.", "none"));
		String alwin = entry("Alwin", "2965, 3376, 0", "south",
			"add30001-1a2b-4c3d-8e4f-0123456789ab",
			"Waiting for a bucket he has been told is coming.");
		String bucket = entry("A bucket", "2966, 3376, 0", "east",
			"add30002-1a2b-4c3d-8e4f-0123456789ac", "A bucket, set down.");
		String clean = HEADER + alwin + bucket;

		assertEquals("a faithful checklist has no problems", new ArrayList<String>(),
			CHECK.problems(clean, figures));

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

		// The diagonals, which the protest's ring round the Falador statue needs: a
		// figure north-east of something faces it south-west.
		List<Figure> diagonal = Arrays.asList(
			new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Alwin", 2965, 3376, 0, 1280,
				"Waiting for a bucket he has been told is coming.", "none"),
			figures.get(1));
		assertEquals("a figure oriented 1280 and listed facing north-east has no problems",
			new ArrayList<String>(), CHECK.problems(HEADER
				+ alwin.replace("facing south", "facing north-east") + bucket, diagonal));
		assertProblem("a north-east figure listed as plain north", HEADER
			+ alwin.replace("facing south", "facing north") + bucket, diagonal, "facing");
		assertProblem("a north-east figure listed as north-west", HEADER
			+ alwin.replace("facing south", "facing north-west") + bucket, diagonal, "facing");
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

		// The two checks the scaffold review asked for.
		assertProblem("walk evidence for another tile", HEADER
			+ alwin.replace("ct walk 2965,3376,0", "ct walk 2965,3377,0") + bucket, figures,
			"Walk:");
		assertProblem("a part for a figure that speaks in no conversation", HEADER
			+ alwin.replace("Part: none", "Part: conversation `fal-pump-queue`, line 1 of 14")
			+ bucket, figures, "Part:");

		String speaks = "conversation `fal-pump-queue`, lines 2 and 12 of 14";
		List<Figure> speaking = Arrays.asList(
			new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Alwin", 2965, 3376, 0, 0,
				"Waiting for a bucket he has been told is coming.", speaks),
			figures.get(1));
		String alwinSpeaks = alwin.replace("Part: none", "Part: " + speaks);
		assertEquals("a speaking figure listed with its lines has no problems",
			new ArrayList<String>(), CHECK.problems(HEADER + alwinSpeaks + bucket, speaking));
		assertProblem("a speaking figure listed as speaking none", clean, speaking, "Part:");
		assertProblem("a speaking figure listed with the wrong line", HEADER
			+ alwinSpeaks.replace("lines 2 and 12", "lines 2 and 11") + bucket, speaking,
			"Part:");
	}

	/**
	 * The {@code Part:} text a record is held to, built from the conversations it speaks
	 * in: 1-based line numbers, in file order, and the conversation's length.
	 */
	@Test
	public void aPartIsWrittenTheWayTheChecklistWritesIt()
	{
		Map<String, List<String>> script = new LinkedHashMap<>();
		script.put("fal-pump-queue", Arrays.asList("a", "b", "c", "a", "b", "a"));
		script.put("fal-protest", Arrays.asList("x", "b"));

		assertEquals("conversation `fal-pump-queue`, lines 1, 4 and 6 of 6", FigureChecklist.part("a", script));
		assertEquals("conversation `fal-pump-queue`, line 3 of 6", FigureChecklist.part("c", script));
		assertEquals("conversation `fal-pump-queue`, lines 2 and 5 of 6; "
			+ "conversation `fal-protest`, line 2 of 2", FigureChecklist.part("b", script));
		assertEquals("none", FigureChecklist.part("z", script));
	}

	/** A fenced example is the format's documentation, not a figure to walk to. */
	@Test
	public void anExampleInACodeFenceIsNotAnEntry()
	{
		String doc = HEADER + "```\n" + entry("Name", "1, 2, 0", "south",
			"add30001-1a2b-4c3d-8e4f-0123456789ab", "x.") + "```\n";
		assertEquals("a fenced entry is not counted", 0, FigureChecklist.entries(doc).size());
		assertEquals("and an unfenced one is", 1, FigureChecklist.entries(HEADER + entry("Name", "1, 2, 0",
			"south", "add30001-1a2b-4c3d-8e4f-0123456789ab", "x.")).size());
		assertFalse("so a fenced example does not satisfy a record's entry", CHECK.problems(doc,
			Arrays.asList(new Figure("add30001-1a2b-4c3d-8e4f-0123456789ab", "Name", 1, 2, 0, 0,
				"x.", "none"))).isEmpty());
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
		List<String> problems = CHECK.problems(doc, figures);
		boolean found = false;
		for (String problem : problems)
		{
			found |= problem.contains(mentions);
		}
		assertTrue(what + " has to be reported, mentioning '" + mentions + "': " + problems,
			found);
	}


}
