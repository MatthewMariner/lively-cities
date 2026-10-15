package com.matthewmariner.livelycities;

import java.io.StringReader;
import java.util.List;
import java.util.UUID;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * What the loader keeps of a region file's {@code conversations}, and what it
 * drops.
 *
 * <p>The fixture is {@code TestRegionData/1008.json}: two citizens, one piece of
 * scenery, and a {@code conversations} array that gets every rule wrong at least
 * once next to lines that get it right. {@link ShippedConversationLintTest} reads
 * the same file for the opposite reason — to prove the shipped-data lint can see
 * what this loader would quietly forgive.
 */
public class ConversationDefinitionTest
{
	private static final UUID ADA = UUID.fromString("a0000000-0000-4000-8000-000000000001");
	private static final UUID BO = UUID.fromString("a0000000-0000-4000-8000-000000000002");

	private RegionDataLoader loader;

	@Before
	public void setUp()
	{
		loader = new RegionDataLoader(TestGson.injected(), "TestRegionData/");
	}

	/**
	 * Lines whose speaker is not a citizen of the same file — an unknown uuid, the
	 * scenery's uuid, a typo, no speaker at all — are dropped, and so are blank
	 * lines; the usable lines survive in order, trimmed, with their speakers.
	 *
	 * <p>Mutations: deleting the {@code citizens.contains(speaker)} test in
	 * {@code ConversationDefinition.line} kept the unknown speaker's and the
	 * scenery's lines and this went red; deleting the blank-text test kept the
	 * blank line and this went red; dropping the {@code isCitizen()} filter where the
	 * speaker set is built kept the scenery's line and this went red.
	 */
	@Test
	public void linesWithAnUnknownSpeakerOrNoTextAreDroppedAndTheRestKeepTheirOrder()
	{
		RegionDefinition region = loader.loadRegion(1008);
		assertNotNull(region);

		ConversationDefinition queue = region.getConversations().get(0);
		assertEquals("queue", queue.getId());
		assertEquals(6, queue.getEveryTicks());

		List<ConversationDefinition.Line> lines = queue.getLines();
		assertEquals("three of the nine survive", 3, lines.size());
		assertEquals(ADA, lines.get(0).getSpeaker());
		assertEquals("trimmed", "Is it moving?", lines.get(0).getText());
		assertEquals(BO, lines.get(1).getSpeaker());
		assertEquals("Not since Tuesday.", lines.get(1).getText());
		assertEquals(BO, lines.get(2).getSpeaker());
		assertTrue("the loader does not police length — the shipped-data lint does",
			lines.get(2).getText().length() > ShippedConversationLintTest.MAX_LINE_LENGTH);
	}

	/**
	 * {@code everyTicks} is clamped into 3..100, a missing one is the default, and a
	 * conversation left with no usable line — or with no lines array, or not an
	 * object at all — is dropped. The citizens are untouched by any of it.
	 *
	 * <p>Mutations: removing the clamp in {@code ConversationDefinition.everyTicks}
	 * kept 1 and 500 and this went red; deleting the {@code lines.isEmpty()} drop
	 * kept "nothing-usable" as a conversation that could never say anything and this
	 * went red.
	 */
	@Test
	public void everyTicksIsClampedAndAConversationWithNothingUsableIsDropped()
	{
		RegionDefinition region = loader.loadRegion(1008);
		assertNotNull(region);

		assertEquals("the citizens load whatever the conversations get wrong", 3, region.getEntityCount());
		assertEquals(0, region.getSkippedRecords());

		List<ConversationDefinition> conversations = region.getConversations();
		assertEquals("queue, its namesake, slow and default-pace: " + conversations,
			4, conversations.size());

		assertEquals("queue", conversations.get(1).getId());
		assertEquals("1 is clamped up to 3", ConversationDefinition.MIN_EVERY_TICKS,
			conversations.get(1).getEveryTicks());
		assertEquals("slow", conversations.get(2).getId());
		assertEquals("500 is clamped down to 100", ConversationDefinition.MAX_EVERY_TICKS,
			conversations.get(2).getEveryTicks());
		assertEquals("default-pace", conversations.get(3).getId());
		assertEquals(ConversationDefinition.DEFAULT_EVERY_TICKS, conversations.get(3).getEveryTicks());
		assertEquals(3, ConversationDefinition.MIN_EVERY_TICKS);
		assertEquals(100, ConversationDefinition.MAX_EVERY_TICKS);
	}

	/**
	 * An {@code everyTicks} that is not a whole number is rounded to the nearest tick
	 * and said so; a whole number, written either way, passes without a word.
	 *
	 * <p>{@code 6.5} used to become 6 silently — {@code getAsInt} truncates a JSON
	 * fraction — so an author who typed it got a script a sixth faster than the half
	 * tick they asked for and nothing in the log to say why.
	 *
	 * <p>Mutations: deleting the warning — red; going back to {@code getAsInt}'s
	 * truncation — red (6.5 reads as 6 and 2.9 as 2, which the clamp then raises to 3
	 * with a different warning); warning on every value instead of only on fractions —
	 * red ({@code 6} and {@code 6.0} warn).
	 */
	@Test
	public void aFractionalEveryTicksIsRoundedWithAWarning()
	{
		String citizen = "{\"name\":\"Cy\",\"uuid\":\"a0000000-0000-4000-8000-000000000009\","
			+ "\"entityType\":\"StationaryCitizen\",\"worldLocation\":{\"x\":3210,\"y\":3430,\"plane\":0},"
			+ "\"modelIds\":[235]}";
		String line = "\"lines\":[{\"speaker\":\"a0000000-0000-4000-8000-000000000009\",\"text\":\"Fine.\"}]";

		String[][] cases = {
			{"6.5", "7", "warns"},
			{"2.9", "3", "warns"},
			{"6.4", "6", "warns"},
			{"6", "6", ""},
			{"6.0", "6", ""},
		};
		for (String[] c : cases)
		{
			String json = "{\"version\":0.8,\"regionId\":1009,\"citizenRoster\":[" + citizen + "],"
				+ "\"conversations\":[{\"id\":\"pace\",\"everyTicks\":" + c[0] + "," + line + "}]}";
			try (CapturedLog log = CapturedLog.of(ConversationDefinition.class))
			{
				RegionDefinition region = loader.parse(new StringReader(json), 1009);
				assertNotNull(c[0], region);
				assertEquals(c[0], Integer.parseInt(c[1]), region.getConversations().get(0).getEveryTicks());
				if (c[2].isEmpty())
				{
					assertTrue(c[0] + " is a whole number: " + log.warnings(), log.warnings().isEmpty());
				}
				else
				{
					assertTrue(c[0] + ": " + log.warnings(), log.warned(
						"conversation 'pace' everyTicks " + c[0] + " is not a whole number of ticks, rounded to "
							+ c[1]));
					assertEquals(c[0] + ": one warning, and no clamp", 1, log.warnings().size());
				}
			}
		}
	}

	/**
	 * Nothing a {@code conversations} value can be makes the region fail to load:
	 * not an array, an array of junk, wrong types in every field.
	 *
	 * <p>Mutation: removing the {@code isJsonArray()} guard in
	 * {@code ConversationDefinition.readAll} threw out of {@code parse} on the object
	 * case and this went red.
	 */
	@Test
	public void noShapeOfConversationsCanCostTheRegion()
	{
		String citizen = "{\"name\":\"Cy\",\"uuid\":\"a0000000-0000-4000-8000-000000000009\","
			+ "\"entityType\":\"StationaryCitizen\",\"worldLocation\":{\"x\":3210,\"y\":3430,\"plane\":0},"
			+ "\"modelIds\":[235]}";
		String[] shapes = {
			"{\"id\":\"x\"}",
			"\"conversations\"",
			"[null, true, \"text\", [], {\"lines\":null}, {\"lines\":[{\"speaker\":7,\"text\":[\"a\"]}]}]",
			"[{\"id\":7,\"everyTicks\":{\"n\":1},\"lines\":[{\"speaker\":\"a0000000-0000-4000-8000-000000000009\","
				+ "\"text\":\"Fine.\"}]}]",
		};

		for (String shape : shapes)
		{
			String json = "{\"version\":0.8,\"regionId\":1009,\"citizenRoster\":[" + citizen + "],"
				+ "\"conversations\":" + shape + "}";
			RegionDefinition region = loader.parse(new StringReader(json), 1009);
			assertNotNull(shape, region);
			assertEquals(shape, 1, region.getCitizenCount());
		}

		RegionDefinition lenient = loader.parse(new StringReader("{\"version\":0.8,\"regionId\":1009,"
			+ "\"citizenRoster\":[" + citizen + "],\"conversations\":" + shapes[3] + "}"), 1009);
		assertNotNull(lenient);
		assertEquals("an id that is not a string, and an everyTicks that is not a number, cost the "
			+ "conversation nothing but those fields", 1, lenient.getConversations().size());
		assertEquals("#0", lenient.getConversations().get(0).getId());
		assertEquals(ConversationDefinition.DEFAULT_EVERY_TICKS, lenient.getConversations().get(0).getEveryTicks());
	}

	/**
	 * A file with no {@code conversations} key — every shipped file today — loads
	 * with an empty list rather than a null.
	 */
	@Test
	public void aFileWithoutConversationsHasAnEmptyList()
	{
		RegionDefinition region = loader.loadRegion(1001);
		assertNotNull(region);
		assertTrue(region.getConversations().isEmpty());
	}
}
