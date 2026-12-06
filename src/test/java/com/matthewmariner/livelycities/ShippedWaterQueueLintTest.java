package com.matthewmariner.livelycities;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The six water queues' complaint blocks, checked over the shipped region files.
 *
 * <ul>
 *   <li><b>Every queue has one, on the water it stands at.</b> Exactly the six queue
 *       conversations carry a {@code waterQueue}, each naming the object and the
 *       footprint the cache gives for the piece its line stands at (Varrock's
 *       south-west fountain piece, Lumbridge's south fountain).</li>
 *   <li><b>Enough to say, said briefly.</b> At least {@link #MIN_COMPLAINTS}
 *       complaints and {@link #MIN_REPEATS} repeats, so a regular visitor does not
 *       hear the same two lines on a loop; every line trimmed, not blank, no longer
 *       than {@link ShippedConversationLintTest#MAX_LINE_LENGTH} (the rule the
 *       queue's own script lines obey, for the same overhead), and none said twice
 *       in one block.</li>
 *   <li><b>The checklist says what shipped.</b> {@code docs/SET-PIECE-CHECK.md}
 *       names each block once, with its object, its footprint and its counts.</li>
 *   <li><b>The loader keeps every one</b>, because a block it drops is a queue that
 *       silently stops reacting, and the warn that says so is in a log nobody reads.</li>
 * </ul>
 *
 * <p>Read from the raw JSON, as {@link ShippedConversationLintTest} is, because the
 * loader is what forgives. {@link #theLintSeesEachRuleBrokenInTheFixture} proves the
 * line rules can fail.
 */
public class ShippedWaterQueueLintTest
{
	static final int MIN_COMPLAINTS = 6;
	static final int MIN_REPEATS = 3;

	private static final String DOC = "docs/SET-PIECE-CHECK.md";

	/** One queue's water, as the cache (#2740, {@code ct locs}) gives it. */
	private static final class Water
	{
		final int regionId;
		final int objectId;
		final WorldPoint bottomLeft;
		final WorldPoint topRight;

		Water(int regionId, int objectId, int minX, int minY, int maxX, int maxY)
		{
			this.regionId = regionId;
			this.objectId = objectId;
			this.bottomLeft = new WorldPoint(minX, minY, 0);
			this.topRight = new WorldPoint(maxX, maxY, 0);
		}
	}

	private static final Map<String, Water> EXPECTED = new LinkedHashMap<>();

	static
	{
		EXPECTED.put("fal-pump-queue", new Water(11828, ObjectID.FAI_FALADOR_WATERPUMP, 2947, 3382, 2948, 3383));
		EXPECTED.put("var-fountain-queue", new Water(12853, ObjectID.FAI_VARROCK_CENTRAL_SQUARE01, 3210, 3426, 3211, 3427));
		EXPECTED.put("lum-fountain-queue", new Water(12850, ObjectID.FOUNTAIN, 3221, 3210, 3222, 3211));
		EXPECTED.put("alk-well-queue", new Water(13105, ObjectID.DESERTWELL, 3293, 3183, 3293, 3183));
		EXPECTED.put("edge-well-queue", new Water(12342, ObjectID.WELL, 3084, 3502, 3085, 3503));
		EXPECTED.put("ard-well-queue", new Water(10290, ObjectID.WELL, 2612, 3254, 2613, 3255));
	}

	/**
	 * Exactly the six queues carry a block, each on its own water, each with enough
	 * short, distinct lines.
	 *
	 * <p>Mutations (2026-12-06), each red: moving Varrock's footprint to the
	 * south-east piece; deleting Edgeville's block; putting a block on a stroll
	 * conversation; and cutting Ardougne's repeats to two.
	 */
	@Test
	public void everyQueueAndOnlyTheQueuesCarryAValidBlockOnItsOwnWater() throws IOException
	{
		List<String> violations = new ArrayList<>();
		Map<String, Integer> found = new HashMap<>();
		for (int regionId : ShippedRegions.ids())
		{
			JsonObject root = read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json");
			for (Map.Entry<String, JsonObject> block : blocks(root).entrySet())
			{
				found.put(block.getKey(), regionId);
				Water water = EXPECTED.get(block.getKey());
				if (water == null)
				{
					violations.add(regionId + ".json '" + block.getKey() + "' is not a water queue but carries a block");
					continue;
				}
				if (water.regionId != regionId)
				{
					violations.add("'" + block.getKey() + "' is in " + regionId + ".json, not " + water.regionId);
				}
				JsonObject object = block.getValue();
				if (whole(object.get("objectId")) != water.objectId)
				{
					violations.add("'" + block.getKey() + "' names object " + object.get("objectId")
						+ ", not " + water.objectId);
				}
				if (!water.bottomLeft.equals(tile(object.get("footprintBL")))
					|| !water.topRight.equals(tile(object.get("footprintTR"))))
				{
					violations.add("'" + block.getKey() + "' footprint " + object.get("footprintBL") + " .. "
						+ object.get("footprintTR") + " is not " + water.bottomLeft + " .. " + water.topRight);
				}
				checkLines(object, block.getKey(), violations);
			}
		}

		assertTrue("broken: " + violations, violations.isEmpty());
		assertEquals("the six queues: " + found.keySet(), EXPECTED.keySet(), found.keySet());
	}

	/**
	 * The loader keeps all six blocks as written, so none is a queue that quietly
	 * stopped reacting.
	 *
	 * <p>Mutation: a {@code MAX_FOOTPRINT_SPAN} of 1 dropped every 2x2 block and this
	 * went red on five of the six.
	 */
	@Test
	public void theLoaderKeepsEveryShippedBlock()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		for (Map.Entry<String, Water> expected : EXPECTED.entrySet())
		{
			RegionDefinition region = loader.loadRegion(expected.getValue().regionId);
			assertNotNull(expected.getKey(), region);
			WaterQueue water = null;
			for (ConversationDefinition conversation : region.getConversations())
			{
				if (conversation.getId().equals(expected.getKey()))
				{
					water = conversation.getWaterQueue();
				}
			}
			assertNotNull(expected.getKey() + " lost its block in the loader", water);
			assertEquals(expected.getKey(), expected.getValue().objectId, water.getObjectId());
			assertEquals(expected.getKey(), expected.getValue().bottomLeft, water.getBottomLeft());
			assertEquals(expected.getKey(), expected.getValue().topRight, water.getTopRight());
			assertTrue(expected.getKey(), water.getComplaints().size() >= MIN_COMPLAINTS);
			assertTrue(expected.getKey(), water.getRepeatComplaints().size() >= MIN_REPEATS);
		}
	}

	/**
	 * Each queue's front-most speaker stands one tile from the block's footprint: the
	 * footprint is the water the queue faces, not a tile near it.
	 *
	 * <p>Mutation: shifting Al Kharid's footprint one tile east (3294) made Jabir two
	 * tiles away and this went red, as did the first test.
	 */
	@Test
	public void eachQueueStandsAtItsWater() throws IOException
	{
		for (Map.Entry<String, Water> expected : EXPECTED.entrySet())
		{
			Water water = expected.getValue();
			JsonObject root = read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + water.regionId + ".json");
			WaterQueue footprint = new WaterQueue(water.objectId, water.bottomLeft, water.topRight,
				Collections.singletonList("a"), Collections.singletonList("b"));

			Map<String, WorldPoint> tiles = new HashMap<>();
			for (JsonElement record : root.getAsJsonArray("citizenRoster"))
			{
				JsonObject object = record.getAsJsonObject();
				tiles.put(object.get("uuid").getAsString(), tile(object.get("worldLocation")));
			}

			int nearest = Integer.MAX_VALUE;
			for (JsonElement conversation : root.getAsJsonArray("conversations"))
			{
				if (!expected.getKey().equals(conversation.getAsJsonObject().get("id").getAsString()))
				{
					continue;
				}
				for (JsonElement line : conversation.getAsJsonObject().getAsJsonArray("lines"))
				{
					WorldPoint tile = tiles.get(line.getAsJsonObject().get("speaker").getAsString());
					nearest = Math.min(nearest, footprint.distanceTo(tile));
				}
			}
			assertEquals(expected.getKey() + ": the front of the queue touches the water", 1, nearest);
		}
	}

	/**
	 * {@code docs/SET-PIECE-CHECK.md} has one {@code Complaints:} line per queue, and
	 * it says what the data says.
	 *
	 * <p>Mutations: a wrong corner in the Falador line and a count of 5 in the
	 * Ardougne line, each red.
	 */
	@Test
	public void theChecklistNamesEachBlockAsShipped() throws IOException
	{
		String doc = new String(Files.readAllBytes(new File(DOC).toPath()), StandardCharsets.UTF_8)
			.replaceAll("\\s+", " ");
		Matcher line = Pattern.compile("Complaints: `waterQueue` on `([a-z-]+)`, object (\\d+), footprint "
			+ "`(\\d+), (\\d+), (\\d+)` to `(\\d+), (\\d+), (\\d+)`, (\\d+) complaints and (\\d+) repeats\\.")
			.matcher(doc);

		Set<String> named = new HashSet<>();
		while (line.find())
		{
			String id = line.group(1);
			assertTrue(id + " is named twice", named.add(id));
			Water water = EXPECTED.get(id);
			assertNotNull(id + " is not a water queue", water);

			JsonObject block = blocks(read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + water.regionId + ".json")).get(id);
			assertNotNull(id, block);
			assertEquals(id, whole(block.get("objectId")), Integer.parseInt(line.group(2)));
			assertEquals(id, tile(block.get("footprintBL")), new WorldPoint(
				Integer.parseInt(line.group(3)), Integer.parseInt(line.group(4)), Integer.parseInt(line.group(5))));
			assertEquals(id, tile(block.get("footprintTR")), new WorldPoint(
				Integer.parseInt(line.group(6)), Integer.parseInt(line.group(7)), Integer.parseInt(line.group(8))));
			assertEquals(id + " complaints", block.getAsJsonArray("complaints").size(), Integer.parseInt(line.group(9)));
			assertEquals(id + " repeats", block.getAsJsonArray("repeatComplaints").size(),
				Integer.parseInt(line.group(10)));
		}
		assertEquals("every queue is in the checklist", EXPECTED.keySet(), named);
	}

	/**
	 * The fixture breaks each line rule once, and the lint reports each break.
	 *
	 * <p>Mutations, one at a time in {@link #checkLines}: deleting the length test, the
	 * blank test, the trim test, the duplicate test, and either count test each left
	 * its count here at zero and this went red.
	 */
	@Test
	public void theLintSeesEachRuleBrokenInTheFixture()
	{
		JsonObject block = TestGson.injected().fromJson("{"
			+ "\"complaints\":[\"One.\",\"Two.\",\" Three. \",\"\","
			+ "\"" + repeat('x', ShippedConversationLintTest.MAX_LINE_LENGTH + 1) + "\"],"
			+ "\"repeatComplaints\":[\"One.\",\"Again.\"]}", JsonObject.class);
		List<String> violations = new ArrayList<>();
		checkLines(block, "fixture", violations);

		assertEquals(violations.toString(), 1, count(violations, "characters"));
		assertEquals(violations.toString(), 1, count(violations, "blank"));
		assertEquals(violations.toString(), 1, count(violations, "not trimmed"));
		assertEquals(violations.toString(), 1, count(violations, "said twice"));
		assertEquals(violations.toString(), 1, count(violations, "complaints, fewer than"));
		assertEquals(violations.toString(), 1, count(violations, "repeatComplaints, fewer than"));
		assertEquals("and nothing else: " + violations, 6, violations.size());
	}

	private static void checkLines(JsonObject block, String id, List<String> violations)
	{
		Set<String> seen = new HashSet<>();
		String[][] lists = {{"complaints", String.valueOf(MIN_COMPLAINTS)},
			{"repeatComplaints", String.valueOf(MIN_REPEATS)}};
		for (String[] list : lists)
		{
			JsonElement element = block.get(list[0]);
			int usable = 0;
			if (element != null && element.isJsonArray())
			{
				for (JsonElement entry : element.getAsJsonArray())
				{
					String text = entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()
						? entry.getAsString() : null;
					if (text == null || text.trim().isEmpty())
					{
						violations.add("'" + id + "' " + list[0] + " has a blank line");
						continue;
					}
					usable++;
					if (!text.equals(text.trim()))
					{
						violations.add("'" + id + "' \"" + text + "\" is not trimmed");
					}
					if (text.trim().length() > ShippedConversationLintTest.MAX_LINE_LENGTH)
					{
						violations.add("'" + id + "' \"" + text.trim() + "\" is " + text.trim().length()
							+ " characters, over " + ShippedConversationLintTest.MAX_LINE_LENGTH);
					}
					if (!seen.add(text.trim()))
					{
						violations.add("'" + id + "' \"" + text.trim() + "\" is said twice");
					}
				}
			}
			int min = Integer.parseInt(list[1]);
			if (usable < min)
			{
				violations.add("'" + id + "' has " + usable + " " + list[0] + ", fewer than " + min);
			}
		}
	}

	/** The {@code waterQueue} blocks in one region file, by conversation id. */
	private static Map<String, JsonObject> blocks(JsonObject root)
	{
		Map<String, JsonObject> out = new LinkedHashMap<>();
		JsonElement conversations = root.get("conversations");
		if (conversations == null || !conversations.isJsonArray())
		{
			return out;
		}
		for (JsonElement element : conversations.getAsJsonArray())
		{
			if (!element.isJsonObject())
			{
				continue;
			}
			JsonElement water = element.getAsJsonObject().get("waterQueue");
			JsonElement id = element.getAsJsonObject().get("id");
			if (water != null && id != null)
			{
				out.put(id.getAsString(), water.isJsonObject() ? water.getAsJsonObject() : new JsonObject());
			}
		}
		return out;
	}

	private static int whole(JsonElement element)
	{
		return element == null || !element.isJsonPrimitive() ? -1 : element.getAsInt();
	}

	private static WorldPoint tile(JsonElement element)
	{
		if (element == null || !element.isJsonObject())
		{
			return null;
		}
		JsonObject object = element.getAsJsonObject();
		return new WorldPoint(whole(object.get("x")), whole(object.get("y")), whole(object.get("plane")));
	}

	private static String repeat(char c, int n)
	{
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < n; i++)
		{
			out.append(c);
		}
		return out.toString();
	}

	private static int count(List<String> violations, String fragment)
	{
		int n = 0;
		for (String violation : violations)
		{
			if (violation.contains(fragment))
			{
				n++;
			}
		}
		return n;
	}

	private static JsonObject read(String resource) throws IOException
	{
		InputStream in = ShippedWaterQueueLintTest.class.getClassLoader().getResourceAsStream(resource);
		assertNotNull(resource + " is not on the test classpath", in);
		try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
		{
			return TestGson.injected().fromJson(reader, JsonObject.class);
		}
	}
}
