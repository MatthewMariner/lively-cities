package com.matthewmariner.livelycities;

import com.matthewmariner.livelycities.FigureChecklist.Figure;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@code docs/STRAY-CHECK.md} against the {@code add4} records it describes: the town
 * strays (NOTICE item 19), the dogs, cats and few local animals that wander or doze in
 * every city.
 *
 * <p>The reading is {@link FigureChecklist}, the parser {@link SetPieceCheckTest} uses
 * for the set pieces, so an entry here is checked for everything a set-piece entry is
 * (uuid, name, tile, facing, examine line, {@code Part:} and the tile of the
 * {@code Walk:} evidence) and, on top, for its {@code Box:} line: the record's wander
 * box corner to corner, or {@code none} for a stray that stays on its tile.
 *
 * <p>Mutations run on the shipped document when this was written (2026-12-06), each red
 * in {@link #theChecklistNamesEveryStrayExactlyOnce}: moving Cobble's box corner from
 * {@code 3175, 3435} to {@code 3175, 3436}; writing {@code Box: none} under Pickle, who
 * wanders; and deleting Marmalade's entry. The box comparison itself is proved on a
 * fixture in {@link #theBoxLineIsCheckedBothWays}.
 */
public class StrayCheckTest
{
	private static final String DOC = "docs/STRAY-CHECK.md";

	/** The uuid prefix the strays carry; {@link AuthoredRecordsTest} owns it. */
	private static final String MARKER = "add4";

	private static final FigureChecklist CHECK = new FigureChecklist(DOC, MARKER, true);

	/**
	 * How many {@code add4} records ship, and so how many entries the checklist holds.
	 * Moves with {@code AuthoredRecordsTest.STRAYS}. 50 since the town strays
	 * (2026-12-06).
	 */
	private static final int STRAYS = 50;

	@Test
	public void theChecklistNamesEveryStrayExactlyOnce() throws IOException
	{
		List<Figure> figures = CHECK.shippedFigures();
		assertEquals("add4 records in the data", STRAYS, figures.size());

		String doc = CHECK.read();
		List<String> problems = CHECK.problems(doc, figures);
		assertTrue("checklist problems: " + problems, problems.isEmpty());
		assertEquals("and the checklist holds one entry per record", STRAYS,
			FigureChecklist.entries(doc).size());
	}

	@Test
	public void theChecklistSaysHowItWasCheckedBeforeTheEntries() throws IOException
	{
		String doc = CHECK.read();
		assertTrue("the offline method has to be stated",
			doc.contains("## How the tiles were checked offline"));
		assertTrue("the format's example has to exist for the fence rule to mean anything",
			doc.contains("- [ ] **Name** — `x, y, plane` facing south"));
		assertTrue("and the method comes before the first entry",
			doc.indexOf("## How the tiles were checked offline") < doc.indexOf("- [ ] **Cobble**"));
	}

	/**
	 * <b>The box comparison is proved by breaking it.</b> Mutations run when this was
	 * written (2026-12-06), each red here: comparing only the bottom-left corner; and
	 * accepting {@code none} without asking whether the record has a box.
	 */
	@Test
	public void theBoxLineIsCheckedBothWays()
	{
		String uuid = "add40001-1a2b-4c3d-8e4f-0123456789ab";
		List<Figure> wanderer = Arrays.asList(new Figure(uuid, "Rex", 10, 20, 0, 0, "x.",
			"none", new int[] {9, 19, 12, 22}));
		List<Figure> sleeper = Arrays.asList(new Figure(uuid, "Rex", 10, 20, 0, 0, "x.",
			"none", null));

		assertEquals("a faithful box has no problems", new ArrayList<String>(),
			CHECK.problems(entry(uuid, "Box: `9, 19` to `12, 22`, 16 tiles"), wanderer));
		assertEquals("and a stationary stray says none", new ArrayList<String>(),
			CHECK.problems(entry(uuid, "Box: none, it stays on its tile"), sleeper));

		assertProblem("a wrong top-right corner",
			entry(uuid, "Box: `9, 19` to `12, 23`, 16 tiles"), wanderer);
		assertProblem("a wrong bottom-left corner",
			entry(uuid, "Box: `9, 18` to `12, 22`, 16 tiles"), wanderer);
		assertProblem("none for a wanderer", entry(uuid, "Box: none"), wanderer);
		assertProblem("a box for a stray that has none",
			entry(uuid, "Box: `9, 19` to `12, 22`"), sleeper);
		assertProblem("no Box: line at all", entry(uuid, "Look: a dog"), wanderer);
	}

	private static String entry(String uuid, String boxLine)
	{
		return "# Fixture\n\n- [ ] **Rex** — `10, 20, 0` facing south\n"
			+ "      uuid `" + uuid + "`\n"
			+ "      Examine: \"x.\"\n"
			+ "      Part: none\n"
			+ "      Walk: `ct walk 10,20,0` STANDABLE\n"
			+ "      " + boxLine + "\n\n";
	}

	private static void assertProblem(String what, String doc, List<Figure> figures)
	{
		List<String> problems = CHECK.problems(doc, figures);
		boolean found = false;
		for (String problem : problems)
		{
			found |= problem.contains("Box:");
		}
		assertTrue(what + " has to be reported as a Box: problem: " + problems, found);
	}
}
