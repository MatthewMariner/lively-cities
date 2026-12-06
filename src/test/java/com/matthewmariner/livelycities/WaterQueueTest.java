package com.matthewmariner.livelycities;

import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A water queue's footprint — where a fill counts — and what the loader keeps of a
 * {@code waterQueue} block and what it refuses.
 */
public class WaterQueueTest
{
	private static final String CITIZEN = "{\"name\":\"Cy\",\"uuid\":\"a0000000-0000-4000-8000-000000000009\","
		+ "\"entityType\":\"StationaryCitizen\",\"worldLocation\":{\"x\":3210,\"y\":3425,\"plane\":0},"
		+ "\"modelIds\":[235]}";
	private static final String LINES =
		"\"lines\":[{\"speaker\":\"a0000000-0000-4000-8000-000000000009\",\"text\":\"Fine.\"}]";
	private static final String BL = "\"footprintBL\":{\"x\":3210,\"y\":3426,\"plane\":0}";
	private static final String TR = "\"footprintTR\":{\"x\":3211,\"y\":3427,\"plane\":0}";
	private static final String SAY = "\"complaints\":[\"Oi!\",\"  Queue!  \"],\"repeatComplaints\":[\"Again?!\"]";

	private RegionDataLoader loader;

	@Before
	public void setUp()
	{
		loader = new RegionDataLoader(TestGson.injected(), "TestRegionData/");
	}

	private static WaterQueue footprint(int minX, int minY, int maxX, int maxY)
	{
		return new WaterQueue(1, new WorldPoint(minX, minY, 0), new WorldPoint(maxX, maxY, 0),
			Collections.singletonList("a"), Collections.singletonList("b"));
	}

	/**
	 * On the water, on its edge and on its corner diagonal count; two tiles out, or
	 * one tile out on another plane, do not.
	 *
	 * <p>Mutations: {@code GATE_TILES} at 2 made the two-tile cases count and this went
	 * red; deleting the plane test in {@code reaches} made the upstairs case count and
	 * this went red; measuring from the bottom-left corner only (no {@code maxX}/
	 * {@code maxY}) made the east and north edges two tiles away and this went red.
	 */
	@Test
	public void aFillCountsOnTheWatersEdgeAndNotATileFurther()
	{
		WaterQueue pump = footprint(2947, 3382, 2948, 3383);

		assertTrue("on it", pump.reaches(new WorldPoint(2948, 3383, 0)));
		assertTrue("west edge", pump.reaches(new WorldPoint(2946, 3382, 0)));
		assertTrue("east edge", pump.reaches(new WorldPoint(2949, 3382, 0)));
		assertTrue("north edge", pump.reaches(new WorldPoint(2948, 3384, 0)));
		assertTrue("north-east diagonal", pump.reaches(new WorldPoint(2949, 3384, 0)));
		assertTrue("south-west diagonal", pump.reaches(new WorldPoint(2946, 3381, 0)));

		assertFalse("two east", pump.reaches(new WorldPoint(2950, 3382, 0)));
		assertFalse("two south", pump.reaches(new WorldPoint(2947, 3380, 0)));
		assertFalse("two out on a diagonal", pump.reaches(new WorldPoint(2950, 3385, 0)));
		assertFalse("on the edge, a floor up", pump.reaches(new WorldPoint(2949, 3382, 1)));

		assertEquals(0, pump.distanceTo(new WorldPoint(2947, 3382, 0)));
		assertEquals(3, pump.distanceTo(new WorldPoint(2951, 3381, 0)));
		assertEquals(1, WaterQueue.GATE_TILES);
	}

	/**
	 * Varrock's fountain is four 2x2 pieces round a plus-shaped walkway and the queue
	 * stands at the south-west one. A player filling from any other piece is never at
	 * the south-west one's water; a player on the walkway corner that touches only
	 * the south-west piece is.
	 *
	 * <p>The tiles are the ones the research pass worked through (queue.verify.md,
	 * correction 3): a two-tile gate set this queue off for a fill at the north-west
	 * piece from {@code 3210, 3429}.
	 *
	 * <p>Mutation: {@code GATE_TILES} at 2 — red on the north-west and south-east
	 * walkway tiles.
	 */
	@Test
	public void varrocksOtherFountainPiecesAreNotTheQueuesWater()
	{
		WaterQueue southWest = footprint(3210, 3426, 3211, 3427);

		// Standing at the north-west piece (3210..3211, 3430..3431), on its south edge.
		for (int x = 3209; x <= 3212; x++)
		{
			assertFalse("filling at the north-west piece from " + x + ", 3429",
				southWest.reaches(new WorldPoint(x, 3429, 0)));
		}
		// At the south-east piece (3214..3215, 3426..3427), on its west edge and south of it.
		for (int y = 3425; y <= 3428; y++)
		{
			assertFalse("filling at the south-east piece from 3213, " + y,
				southWest.reaches(new WorldPoint(3213, y, 0)));
		}
		assertFalse("south of the south-east piece", southWest.reaches(new WorldPoint(3214, 3425, 0)));

		assertTrue("the walkway corner touching the south-west piece only",
			southWest.reaches(new WorldPoint(3212, 3428, 0)));
		assertTrue("the queue's own front tile", southWest.reaches(new WorldPoint(3210, 3425, 0)));
	}

	/**
	 * A well-formed block is read whole: the object id, both corners, and the lines,
	 * trimmed, in order, with blank ones dropped and warned about.
	 *
	 * <p>Mutations: deleting the {@code WaterQueue.read} call from
	 * {@code ConversationDefinition.read} left every conversation without a block and
	 * this went red; dropping the {@code trim()} kept the spaces and this went red.
	 */
	@Test
	public void aWellFormedBlockIsReadWhole()
	{
		String block = "{\"objectId\":7143," + BL + "," + TR + ","
			+ "\"complaints\":[\"Oi!\",\"   \",\"  Queue!  \",7],\"repeatComplaints\":[\"Again?!\"]}";
		try (CapturedLog log = CapturedLog.of(WaterQueue.class, ConversationDefinition.class))
		{
			WaterQueue water = load(block);
			assertNotNull(water);
			assertEquals(7143, water.getObjectId());
			assertEquals(new WorldPoint(3210, 3426, 0), water.getBottomLeft());
			assertEquals(new WorldPoint(3211, 3427, 0), water.getTopRight());
			assertEquals(Arrays.asList("Oi!", "Queue!"), water.getComplaints());
			assertEquals(Collections.singletonList("Again?!"), water.getRepeatComplaints());
			assertEquals("the blank line and the number: " + log.warnings(), 2, log.warnings().size());
			assertTrue(log.warnings().toString(), log.warned("waterQueue complaints line 1 has no text, dropped"));
		}

		try (CapturedLog log = CapturedLog.of(WaterQueue.class, ConversationDefinition.class))
		{
			String json = "{\"version\":0.8,\"regionId\":12853,\"citizenRoster\":[" + CITIZEN + "],"
				+ "\"conversations\":[{\"id\":\"q\",\"everyTicks\":10," + LINES + "}]}";
			RegionDefinition region = loader.parse(new StringReader(json), 12853);
			assertNotNull(region);
			assertNull("no block, no queue", region.getConversations().get(0).getWaterQueue());
			assertTrue("and nothing to say about it: " + log.warnings(), log.warnings().isEmpty());
		}
	}

	/**
	 * Every malformed block is dropped with one warning, and the conversation it was
	 * on keeps running without it.
	 *
	 * <p>Mutations, each red on its own case: deleting the {@code objectId <= 0} test;
	 * the {@code whole()} fraction test (3.5 read as 3); the plane-match test; the
	 * plane-range test; the {@code width < 1} test; the {@link WaterQueue#MAX_FOOTPRINT_SPAN}
	 * test; and the empty-list test.
	 */
	@Test
	public void aMalformedBlockIsDroppedAndTheConversationKeepsRunning()
	{
		String[][] cases = {
			{"\"waterQueue\"", "is not an object"},
			{"[1,2]", "is not an object"},
			{"{" + BL + "," + TR + "," + SAY + "}", "objectId"},
			{"{\"objectId\":0," + BL + "," + TR + "," + SAY + "}", "objectId"},
			{"{\"objectId\":-884," + BL + "," + TR + "," + SAY + "}", "objectId"},
			{"{\"objectId\":3.5," + BL + "," + TR + "," + SAY + "}", "objectId"},
			{"{\"objectId\":\"884\"," + BL + "," + TR + "," + SAY + "}", "objectId"},
			{"{\"objectId\":884," + TR + "," + SAY + "}", "footprintBL and footprintTR"},
			{"{\"objectId\":884,\"footprintBL\":{\"x\":3210,\"y\":3426}," + TR + "," + SAY + "}",
				"footprintBL and footprintTR"},
			{"{\"objectId\":884,\"footprintBL\":{\"x\":3210.5,\"y\":3426,\"plane\":0}," + TR + "," + SAY + "}",
				"footprintBL and footprintTR"},
			{"{\"objectId\":884," + BL + ",\"footprintTR\":{\"x\":3211,\"y\":3427,\"plane\":1}," + SAY + "}",
				"planes 0 and 1"},
			{"{\"objectId\":884,\"footprintBL\":{\"x\":3210,\"y\":3426,\"plane\":4},"
				+ "\"footprintTR\":{\"x\":3211,\"y\":3427,\"plane\":4}," + SAY + "}", "planes 4 and 4"},
			{"{\"objectId\":884,\"footprintBL\":{\"x\":3211,\"y\":3427,\"plane\":0},"
				+ "\"footprintTR\":{\"x\":3210,\"y\":3426,\"plane\":0}," + SAY + "}", "south or west"},
			{"{\"objectId\":884," + BL + ",\"footprintTR\":{\"x\":3214,\"y\":3426,\"plane\":0}," + SAY + "}",
				"5x1 footprint"},
			{"{\"objectId\":884," + BL + "," + TR + ",\"repeatComplaints\":[\"Again?!\"]}", "at least one usable line"},
			{"{\"objectId\":884," + BL + "," + TR + ",\"complaints\":[\"Oi!\"],\"repeatComplaints\":[]}",
				"at least one usable line"},
			{"{\"objectId\":884," + BL + "," + TR + ",\"complaints\":[\" \",\"\"],\"repeatComplaints\":[\"Again?!\"]}",
				"at least one usable line"},
		};

		for (String[] c : cases)
		{
			try (CapturedLog log = CapturedLog.of(WaterQueue.class))
			{
				String json = "{\"version\":0.8,\"regionId\":12853,\"citizenRoster\":[" + CITIZEN + "],"
					+ "\"conversations\":[{\"id\":\"q\",\"everyTicks\":10," + LINES + ",\"waterQueue\":" + c[0] + "}]}";
				RegionDefinition region = loader.parse(new StringReader(json), 12853);
				assertNotNull(c[0], region);
				assertEquals(c[0] + ": the conversation stays", 1, region.getConversations().size());
				assertEquals(c[0], "Fine.", region.getConversations().get(0).getLines().get(0).getText());
				assertNull(c[0] + ": but without the block", region.getConversations().get(0).getWaterQueue());

				String rejection = null;
				for (String warning : log.warnings())
				{
					if (warning.contains("waterQueue") && warning.contains("dropped; the conversation keeps running"))
					{
						assertNull(c[0] + ": one rejection, not two: " + log.warnings(), rejection);
						rejection = warning;
					}
				}
				assertNotNull(c[0] + " was dropped without a word: " + log.warnings(), rejection);
				assertTrue(c[0] + " should say '" + c[1] + "': " + rejection, rejection.contains(c[1]));
			}
		}
	}

	private WaterQueue load(String block)
	{
		String json = "{\"version\":0.8,\"regionId\":12853,\"citizenRoster\":[" + CITIZEN + "],"
			+ "\"conversations\":[{\"id\":\"q\",\"everyTicks\":10," + LINES + ",\"waterQueue\":" + block + "}]}";
		RegionDefinition region = loader.parse(new StringReader(json), 12853);
		assertNotNull(region);
		assertEquals(1, region.getConversations().size());
		return region.getConversations().get(0).getWaterQueue();
	}
}
