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
	 * {@code 12342.json} and {@code 10290.json}. Mutation: an over-long line in
	 * {@code fal-pump-queue} turned this red on that data (2026-10-14).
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
		assertEquals("shipped conversations checked", 16, conversations);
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
