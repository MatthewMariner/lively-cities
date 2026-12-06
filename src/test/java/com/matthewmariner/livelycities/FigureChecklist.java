package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.Assert.assertTrue;

/**
 * The parser and checker behind the walk checklists whose entries describe one
 * authored record each: {@code docs/SET-PIECE-CHECK.md} ({@code add3},
 * {@link SetPieceCheckTest}) and {@code docs/STRAY-CHECK.md} ({@code add4},
 * {@link StrayCheckTest}). It was {@link SetPieceCheckTest}'s own code until the town
 * strays (NOTICE item 19) needed the same reading, and it was moved here rather than
 * copied so that the two documents cannot drift into two formats.
 *
 * <p>An instance is one document and one uuid marker. With {@code boxes} on, every
 * entry also carries a {@code Box:} line, which has to be the record's wander box or
 * {@code none} for a record that has none; the set pieces do not state boxes, so their
 * checklist leaves it off.
 */
final class FigureChecklist
{
	private final String doc;
	private final String marker;
	private final boolean boxes;
	private final Pattern uuid;

	FigureChecklist(String doc, String marker, boolean boxes)
	{
		this.doc = doc;
		this.marker = marker;
		this.boxes = boxes;
		this.uuid = Pattern.compile("uuid `(" + Pattern.quote(marker)
			+ "\\d{4}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})`");
	}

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
	/**
	 * The eight compass words. The two-part ones come first so that "facing north-east"
	 * is read whole and not as "north" with a tail the rest of the line ignores.
	 */
	private static final Pattern FACING = Pattern.compile(
		"facing (north-east|north-west|south-east|south-west|north|south|east|west)");
	private static final Pattern EXAMINE = Pattern.compile(
		"Examine: \"(.*?)\"", Pattern.DOTALL);
	private static final Pattern WALK = Pattern.compile("(?m)^\\s*Walk: `ct walk ([^`]+)`");
	private static final Pattern WALK_TILE = Pattern.compile("^(\\d+),(\\d+),(\\d+)$");
	/** {@code Box: `x, y` to `x, y`}, or {@code Box: none}; read only when boxes are checked. */
	private static final Pattern BOX = Pattern.compile(
		"(?m)^\\s*Box: (?:`(\\d+), (\\d+)` to `(\\d+), (\\d+)`|(none))");
	private static final Pattern PART = Pattern.compile("Part: (.*?)\\s*\\n\\s*Walk:",
		Pattern.DOTALL);

	/**
	 * @param script each conversation's id, in file order, mapped to the uuid of the
	 *     speaker of each of its lines, in order
	 * @return the {@code Part:} text for {@code uuid}: "none", or one clause per
	 *     conversation it speaks in, joined by "; "
	 */
	static String part(String uuid, Map<String, List<String>> script)
	{
		List<String> clauses = new ArrayList<>();
		for (Map.Entry<String, List<String>> conversation : script.entrySet())
		{
			List<Integer> lines = new ArrayList<>();
			List<String> speakers = conversation.getValue();
			for (int i = 0; i < speakers.size(); i++)
			{
				if (uuid.equals(speakers.get(i)))
				{
					lines.add(i + 1);
				}
			}
			if (lines.isEmpty())
			{
				continue;
			}

			StringBuilder numbers = new StringBuilder();
			for (int i = 0; i < lines.size(); i++)
			{
				if (i > 0)
				{
					numbers.append(i == lines.size() - 1 ? " and " : ", ");
				}
				numbers.append(lines.get(i));
			}
			clauses.add("conversation `" + conversation.getKey() + "`, "
				+ (lines.size() == 1 ? "line " : "lines ") + numbers + " of " + speakers.size());
		}
		return clauses.isEmpty() ? "none" : String.join("; ", clauses);
	}

	/**
	 * Every way {@code doc} disagrees with {@code figures}, one sentence each.
	 *
	 * <p>Both directions: a figure with no entry is a tile nobody is sent to, and an
	 * entry whose uuid is no record's is a walk to an empty square.
	 */
	List<String> problems(String doc, List<Figure> figures)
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
			Matcher uuid = this.uuid.matcher(entry.body);
			if (!uuid.find())
			{
				problems.add("'" + entry.name + "' carries no uuid `" + marker + "...` line");
				continue;
			}

			Figure figure = byUuid.get(uuid.group(1));
			if (figure == null)
			{
				problems.add("'" + entry.name + "' names " + uuid.group(1)
					+ ", which is no " + marker + " record");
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

			Matcher walk = WALK.matcher(entry.body);
			if (!walk.find())
			{
				problems.add(figure.uuid + " carries no Walk: `ct walk ...` evidence line");
			}
			else
			{
				// The evidence has to be for this record's tile, not a neighbour's pasted
				// under the wrong name.
				Matcher walked = WALK_TILE.matcher(walk.group(1).trim());
				if (!walked.matches()
					|| Integer.parseInt(walked.group(1)) != figure.x
					|| Integer.parseInt(walked.group(2)) != figure.y
					|| Integer.parseInt(walked.group(3)) != figure.plane)
				{
					problems.add(figure.uuid + " Walk: evidence is `ct walk " + walk.group(1)
						+ "` and the record stands at " + figure.x + "," + figure.y + ","
						+ figure.plane);
				}
			}

			Matcher part = PART.matcher(entry.body);
			if (!part.find())
			{
				problems.add(figure.uuid + " has no Part: line before its Walk: line");
			}
			else if (!part.group(1).replaceAll("\\s+", " ").trim().equals(figure.part))
			{
				problems.add(figure.uuid + " Part: says \"" + part.group(1).trim()
					+ "\" and the record speaks " + figure.part);
			}

			if (boxes)
			{
				Matcher box = BOX.matcher(entry.body);
				if (!box.find())
				{
					problems.add(figure.uuid + " has no Box: line");
				}
				else if (figure.box == null ? box.group(5) == null
					: box.group(5) != null
						|| Integer.parseInt(box.group(1)) != figure.box[0]
						|| Integer.parseInt(box.group(2)) != figure.box[1]
						|| Integer.parseInt(box.group(3)) != figure.box[2]
						|| Integer.parseInt(box.group(4)) != figure.box[3])
				{
					problems.add(figure.uuid + " Box: says \"" + box.group().trim()
						+ "\" and the record's wander box is " + (figure.box == null ? "none"
						: figure.box[0] + "," + figure.box[1] + " to " + figure.box[2] + ","
							+ figure.box[3]));
				}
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
	static String compass(int orientation)
	{
		switch (orientation)
		{
			case 0:
				return "south";
			case 256:
				return "south-west";
			case 512:
				return "west";
			case 768:
				return "north-west";
			case 1024:
				return "north";
			case 1280:
				return "north-east";
			case 1536:
				return "east";
			case 1792:
				return "south-east";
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

	List<Figure> shippedFigures()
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

			Map<String, List<String>> script = new LinkedHashMap<>();
			for (ConversationDefinition conversation : region.getConversations())
			{
				List<String> speakers = new ArrayList<>();
				for (ConversationDefinition.Line line : conversation.getLines())
				{
					speakers.add(line.getSpeaker().toString());
				}
				script.put(conversation.getId(), speakers);
			}

			for (EntityDefinition entity : region.getEntities())
			{
				if (!entity.getUuid().toString().startsWith(marker))
				{
					continue;
				}

				String name = entity.getName();
				EntityDefinition.WanderBox box = entity.getWanderBox();
				figures.add(new Figure(entity.getUuid().toString(),
					name == null || name.trim().isEmpty() ? null : name,
					entity.getWorldLocation().getX(),
					entity.getWorldLocation().getY(),
					entity.getWorldLocation().getPlane(),
					entity.getOrientation(),
					entity.getExamineText(),
					part(entity.getUuid().toString(), script),
					!boxes || box == null ? null : new int[] {box.getMinX(), box.getMinY(),
						box.getMaxX(), box.getMaxY()}));
			}
		}

		return figures;
	}

	String read() throws IOException
	{
		File file = new File(doc);
		assertTrue(file.getAbsolutePath() + " is missing, and it is the walk its records "
			+ "are waiting on", file.isFile());
		return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
	}

	/** One shipped record of the checklist's marker, reduced to what the checklist states about it. */
	static final class Figure
	{
		final String uuid;
		final String name;
		final int x;
		final int y;
		final int plane;
		final int orientation;
		final String examine;
		/** What its {@code Part:} line has to say; see {@link FigureChecklist#part}. */
		final String part;
		/** Its wander box as {@code {blX, blY, trX, trY}}, or null when it has none. */
		final int[] box;

		Figure(String uuid, String name, int x, int y, int plane, int orientation,
			String examine, String part)
		{
			this.uuid = uuid;
			this.name = name;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.orientation = orientation;
			this.examine = examine;
			this.part = part;
			this.box = null;
		}

		Figure(String uuid, String name, int x, int y, int plane, int orientation,
			String examine, String part, int[] box)
		{
			this.uuid = uuid;
			this.name = name;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.orientation = orientation;
			this.examine = examine;
			this.part = part;
			this.box = box;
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
