package com.matthewmariner.livelycities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The authoring rules for scripted dialogue, checked over the shipped region files.
 *
 * <ul>
 *   <li><b>A line is at most {@link #MAX_LINE_LENGTH} characters.</b> The overlay
 *       draws one unwrapped string over a citizen's head; past about sixty
 *       characters it is wider than the crowd it belongs to and runs into the
 *       next bubble.</li>
 *   <li><b>Every speaker is a citizen of the same file.</b> The loader drops a line
 *       whose speaker does not resolve, with a warn nobody reads in a shipped client,
 *       so the script would quietly lose a line and every line after it would shift
 *       one slot. Only this test can turn that into a red build.</li>
 *   <li><b>No conversation id repeats within a file.</b> The id is how a log line
 *       and a checklist name a script; two with one name are two scripts nobody can
 *       tell apart.</li>
 * </ul>
 *
 * <p>Read from the raw JSON rather than through the loader, because the loader is
 * exactly the thing that forgives these mistakes.
 *
 * <p>A fourth rule, {@link #noTwoCouplesInOneFileSpeakOnOneCadence}, is about when the
 * strolling couples speak rather than what they say, and is documented there.
 *
 * <p>It was written ahead of the content, and passed vacuously until the Falador set
 * pieces (NOTICE item 14) shipped the first {@code conversations} array; the first
 * test now pins how many it checks, so it cannot quietly go back to checking nothing.
 * {@link #theLintSeesEachRuleBrokenInTheFixture()} is what proves it is not vacuous by
 * construction — it runs the same check over {@code TestRegionData/1008.json}, which
 * breaks every rule.
 */
public class ShippedConversationLintTest
{
	/** The longest line a conversation may carry. */
	static final int MAX_LINE_LENGTH = 60;

	/**
	 * Every conversation in every shipped region file obeys the three rules.
	 *
	 * <p>The count is in the message so that a reader of a green run can see how much it
	 * checked, and pinned so that a red one says when that changed: five, all in
	 * {@code 11828.json} (the water queue, the protest and three couples), since the
	 * Falador set pieces, and nine since Varrock's, which add four to {@code 12853.json}
	 * (the fountain queue and three couples), and twelve since Draynor's, which add two
	 * to {@code 12338.json} and one to {@code 12340.json}; sixteen since the four other
	 * water queues (2026-10-15), one each in {@code 12850.json}, {@code 13105.json},
	 * {@code 12342.json} and {@code 10290.json}; twenty-one since the Grand Exchange was
	 * re-staged (same day), which adds five to {@code 12598.json} (the booth queue, the
	 * three by the south-east pillar, the two by the north-east one and two couples);
	 * twenty-five since Ardougne's market square (issue #8, 2026-12-05), which adds four
	 * in a new file, {@code 10547.json} (the silk stall, the gem stall, the gossip in the
	 * middle of the square and the couple on its ring); thirty-one since the nostalgia
	 * markets (NOTICE item 21, 2026-12-28), whose six haggles are one in {@code 11828.json}, two in
	 * {@code 12084.json} and three in {@code 12597.json}.
	 * Mutation: an over-long line in {@code fal-pump-queue} turned this red on that data
	 * (2026-10-14), and the same in {@code ge-booth-queue} did on the Grand Exchange's
	 * (2026-10-15).
	 */
	@Test
	public void everyShippedConversationIsShortSpokenByItsOwnCitizensAndUniquelyNamed() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int conversations = 0;
		for (int regionId : ShippedRegions.ids())
		{
			JsonObject root = read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json");
			conversations += check(root, regionId + ".json", violations);
		}

		assertTrue(conversations + " shipped conversation(s) checked; broken: " + violations,
			violations.isEmpty());
		// 31 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("shipped conversations checked", 39, conversations);
	}

	/**
	 * The fixture breaks each rule, and the lint reports each break.
	 *
	 * <p>Mutations, one at a time in {@link #check}: deleting the length test, the
	 * speaker test and the duplicate-id test each left its count here at zero and
	 * this went red. Changing the length test to {@code >= 0} reported every line and
	 * the exact count went red.
	 */
	@Test
	public void theLintSeesEachRuleBrokenInTheFixture() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int conversations = check(read("TestRegionData/1008.json"), "1008.json", violations);
		assertEquals("every conversation in the fixture is looked at, usable or not", 8, conversations);

		assertEquals("one line too long: " + violations, 1, countContaining(violations, "characters"));
		assertEquals("an unknown uuid, the scenery's uuid, a typo and a missing speaker in 'queue', "
				+ "and an unknown uuid in 'nothing-usable': " + violations,
			5, countContaining(violations, "is not a citizen"));
		assertEquals("'queue' twice: " + violations, 1, countContaining(violations, "used twice"));
		assertEquals("and nothing else: " + violations, 7, violations.size());
	}

	/**
	 * <b>No two couples in one region file speak on one cadence.</b> A conversation's slot
	 * is {@code tick % everyTicks} off one shared chatter tick, so two couples on the same
	 * {@code everyTicks} raise and drop their bubbles on the very same ticks: two pairs on
	 * one stretch of street look like one cue rather than two conversations (Falador's
	 * three couples and Varrock's three all shipped on 14). A couple here is a
	 * conversation whose every speaker is a {@code StrollingCitizen} of the same file.
	 *
	 * <p>Mutations (2026-10-15), each red: putting {@code fal-stroll-bank} back on 13 so
	 * that it shares a step with {@code fal-stroll-park} fails the shipped case on
	 * {@code 11828.json}; and returning the three Varrock couples to 14 fails it on
	 * {@code 12853.json}. Deleting the strollers-only test (every conversation is then a
	 * couple) fails the shipped case on Draynor's two standing conversations, which both
	 * run every 12 ticks and are not couples, and the fixture keeps a queue on a couple's
	 * step to prove the rule leaves it alone. The Grand Exchange's two couples (2026-10-15)
	 * speak every 17 and 19 ticks; putting {@code ge-stroll-road} on 17 fails the shipped
	 * case on {@code 12598.json}.
	 */
	@Test
	public void noTwoCouplesInOneFileSpeakOnOneCadence() throws IOException
	{
		List<String> violations = new ArrayList<>();
		int couples = 0;
		for (int regionId : ShippedRegions.ids())
		{
			JsonObject root = read(RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json");
			couples += coupleCadenceClashes(root, regionId + ".json", violations);
		}
		assertTrue("couples sharing a cadence: " + violations, violations.isEmpty());
		// 9 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("couple conversations checked: Falador's three, Varrock's three, the "
			+ "Grand Exchange's two and Ardougne's market's one", 10, couples);

		// The rule fires, and only on couples.
		List<String> fixture = new ArrayList<>();
		JsonObject root = TestGson.injected().fromJson(
			"{\"citizenRoster\":["
				+ "{\"entityType\":\"StrollingCitizen\",\"uuid\":\"add30000-0000-4000-8000-000000000001\"},"
				+ "{\"entityType\":\"StrollingCitizen\",\"uuid\":\"add30000-0000-4000-8000-000000000002\"},"
				+ "{\"entityType\":\"StationaryCitizen\",\"uuid\":\"add30000-0000-4000-8000-000000000003\"}],"
				+ "\"conversations\":["
				+ "{\"id\":\"couple-a\",\"everyTicks\":14,\"lines\":[{\"speaker\":\"add30000-0000-4000-8000-000000000001\",\"text\":\"a\"}]},"
				+ "{\"id\":\"couple-b\",\"everyTicks\":14,\"lines\":[{\"speaker\":\"add30000-0000-4000-8000-000000000002\",\"text\":\"b\"}]},"
				+ "{\"id\":\"couple-c\",\"everyTicks\":15,\"lines\":[{\"speaker\":\"add30000-0000-4000-8000-000000000002\",\"text\":\"c\"}]},"
				+ "{\"id\":\"queue\",\"everyTicks\":14,\"lines\":[{\"speaker\":\"add30000-0000-4000-8000-000000000003\",\"text\":\"d\"}]}]}",
			JsonObject.class);
		assertEquals("three couples", 3, coupleCadenceClashes(root, "fixture.json", fixture));
		assertEquals("couple-a and couple-b share 14 and the queue on 14 is not a couple: " + fixture,
			1, fixture.size());
		assertTrue(fixture.toString(), fixture.get(0).contains("couple-a")
			&& fixture.get(0).contains("couple-b"));
	}

	/**
	 * Reports each pair of couple conversations in one file that share an
	 * {@code everyTicks}.
	 *
	 * @return how many couple conversations the file has
	 */
	private static int coupleCadenceClashes(JsonObject root, String file, List<String> violations)
	{
		JsonElement conversations = root.get("conversations");
		if (conversations == null || !conversations.isJsonArray())
		{
			return 0;
		}

		Set<UUID> strollers = new HashSet<>();
		JsonElement roster = root.get("citizenRoster");
		if (roster != null && roster.isJsonArray())
		{
			for (JsonElement record : roster.getAsJsonArray())
			{
				if (!record.isJsonObject())
				{
					continue;
				}
				String type = string(record.getAsJsonObject().get("entityType"));
				UUID uuid = uuidOrNull(string(record.getAsJsonObject().get("uuid")));
				if (type != null && EntityType.StrollingCitizen.name().equals(type.trim()) && uuid != null)
				{
					strollers.add(uuid);
				}
			}
		}

		List<String> ids = new ArrayList<>();
		List<Integer> steps = new ArrayList<>();
		for (JsonElement element : conversations.getAsJsonArray())
		{
			if (!element.isJsonObject())
			{
				continue;
			}
			JsonObject conversation = element.getAsJsonObject();
			JsonElement lines = conversation.get("lines");
			if (lines == null || !lines.isJsonArray() || lines.getAsJsonArray().size() == 0)
			{
				continue;
			}
			boolean couple = true;
			for (JsonElement line : lines.getAsJsonArray())
			{
				UUID speaker = line.isJsonObject()
					? uuidOrNull(string(line.getAsJsonObject().get("speaker"))) : null;
				couple &= strollers.contains(speaker);
			}
			JsonElement every = conversation.get("everyTicks");
			if (couple && every != null && every.isJsonPrimitive() && every.getAsJsonPrimitive().isNumber())
			{
				ids.add(string(conversation.get("id")));
				steps.add(every.getAsInt());
			}
		}

		for (int i = 0; i < ids.size(); i++)
		{
			for (int j = i + 1; j < ids.size(); j++)
			{
				if (steps.get(i).equals(steps.get(j)))
				{
					violations.add(file + ": couples '" + ids.get(i) + "' and '" + ids.get(j)
						+ "' both speak every " + steps.get(i) + " ticks, so they speak on the same ticks");
				}
			}
		}
		return ids.size();
	}

	/**
	 * Checks one region file's conversations.
	 *
	 * @return how many conversation entries the file has
	 */
	private static int check(JsonObject root, String file, List<String> violations)
	{
		JsonElement conversations = root.get("conversations");
		if (conversations == null || !conversations.isJsonArray())
		{
			return 0;
		}

		Set<UUID> citizens = citizens(root);
		Set<String> ids = new HashSet<>();
		JsonArray array = conversations.getAsJsonArray();
		for (JsonElement element : array)
		{
			if (!element.isJsonObject())
			{
				continue;
			}
			JsonObject conversation = element.getAsJsonObject();
			String id = string(conversation.get("id"));

			if (id != null && !ids.add(id.trim()))
			{
				violations.add(file + ": conversation id '" + id + "' is used twice");
			}

			JsonElement lines = conversation.get("lines");
			if (lines == null || !lines.isJsonArray())
			{
				continue;
			}

			for (JsonElement lineElement : lines.getAsJsonArray())
			{
				if (!lineElement.isJsonObject())
				{
					continue;
				}
				JsonObject line = lineElement.getAsJsonObject();

				String text = string(line.get("text"));
				if (text != null && text.trim().length() > MAX_LINE_LENGTH)
				{
					violations.add(file + " '" + id + "': \"" + text.trim() + "\" is "
						+ text.trim().length() + " characters, over " + MAX_LINE_LENGTH);
				}

				String speaker = string(line.get("speaker"));
				if (!citizens.contains(uuidOrNull(speaker)))
				{
					violations.add(file + " '" + id + "': speaker '" + speaker + "' is not a citizen in this file");
				}
			}
		}
		return array.size();
	}

	/** The uuids of every citizen record in the file, from both rosters. */
	private static Set<UUID> citizens(JsonObject root)
	{
		Set<UUID> out = new HashSet<>();
		for (String roster : new String[]{"citizenRoster", "sceneryRoster"})
		{
			JsonElement records = root.get(roster);
			if (records == null || !records.isJsonArray())
			{
				continue;
			}
			for (JsonElement record : records.getAsJsonArray())
			{
				if (!record.isJsonObject())
				{
					continue;
				}
				String type = string(record.getAsJsonObject().get("entityType"));
				UUID uuid = uuidOrNull(string(record.getAsJsonObject().get("uuid")));
				if (type != null && !EntityType.Scenery.name().equals(type.trim()) && uuid != null)
				{
					out.add(uuid);
				}
			}
		}
		return out;
	}

	private static UUID uuidOrNull(String text)
	{
		if (text == null)
		{
			return null;
		}
		try
		{
			return UUID.fromString(text.trim());
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}

	private static String string(JsonElement element)
	{
		return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
			? element.getAsString()
			: null;
	}

	private static int countContaining(List<String> violations, String fragment)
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
		InputStream in = ShippedConversationLintTest.class.getClassLoader().getResourceAsStream(resource);
		assertNotNull(resource + " is not on the test classpath", in);
		try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
		{
			return TestGson.injected().fromJson(reader, JsonObject.class);
		}
	}
}
