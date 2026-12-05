package com.matthewmariner.livelycities;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Issue #3: the placement lint only catches a boss impersonator if someone
 * remembers to tag its uuid in {@link EntityTheme}. This test does not rely on
 * that. It reads every shipped citizen's {@code name} and {@code examineText}
 * and fails if either names a known boss, unless {@link #ALLOWED} covers that
 * citizen and boss with a written reason.
 *
 * <p><b>Boss list.</b> {@code boss-names.txt} (test resources) is the raw
 * OSRS wiki Category:Bosses, with source URL and fetch date in its header. No
 * network at test time. Re-fetch by replacing the file body verbatim.
 *
 * <p><b>Matching.</b> Case-sensitive, whole word (a letter or digit on either
 * side blocks a match, so "Nex" does not hit "Next"; a possessive "Zulrah's"
 * still hits). Case-sensitive because the list is proper names and a lowercase
 * "dawn" or "mother" in an examine line is prose.
 *
 * <p><b>Filter.</b> {@link #DROPPED} removes list entries that would hit
 * ordinary English or are not a name at all. The naive list matches "Dawn",
 * "Dusk", "Me" and "Dad" in everyday sentences. Everything else stays, so the
 * check errs toward a false positive that an allowlist entry can answer.
 */
public class BossNameLintTest
{
	private static final String LIST_RESOURCE = "boss-names.txt";

	/** Wiki titles removed from the match set, each with the reason. */
	private static final Map<String, String> DROPPED = new LinkedHashMap<>();

	static
	{
		DROPPED.put("Me", "pronoun-shaped common word");
		DROPPED.put("Dad", "common English word");
		DROPPED.put("Dawn", "common English word (the boss is a Phosani-era moon)");
		DROPPED.put("Dusk", "common English word");
		DROPPED.put("Tarn", "common English word (a mountain lake)");
		DROPPED.put("Vanguard", "common English word, also a generic military term");
		DROPPED.put("Bouncer", "common English word (a doorman); the ghost variant stays covered by its own title");
		DROPPED.put("Boss", "wiki index page, not a name");
		DROPPED.put("Boss kill count", "wiki index page, not a name");
		DROPPED.put("Barrows", "location/minigame page; the Barrows brothers pages stay");
		DROPPED.put("Moons of Peril", "minigame page, not a name");
		DROPPED.put("Royal Titans", "group page; the individual titles are not in this category");
		DROPPED.put("Dagannoth Kings", "group page; Prime, Rex and Supreme stay");
	}

	/** One reasoned exception: a citizen uuid, the boss it trips, and why that is fine. */
	private static final class Allowed
	{
		final String uuid;
		final String boss;
		final String reason;

		Allowed(String uuid, String boss, String reason)
		{
			this.uuid = uuid;
			this.boss = boss;
			this.reason = reason;
		}
	}

	private static final List<Allowed> ALLOWED = new ArrayList<>();

	static
	{
		ALLOWED.add(new Allowed("07a425ac-28f8-41aa-b07e-9fe3af508139", "Count Draynor",
			"Ghost in 12340.json: 'A victim of Count Draynor.' references the villain, "
				+ "the citizen is an unnamed ghost and does not impersonate him"));
	}

	@Test
	public void noShippedCitizenNamesABossWithoutAReason()
	{
		List<String> violations = new ArrayList<>();
		for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
		{
			for (String hit : hits(citizen))
			{
				if (!isAllowed(citizen.uuid, hit))
				{
					violations.add(citizen + " names boss '" + hit + "'");
				}
			}
		}
		assertTrue("Citizens naming a boss (rename them, or add an ALLOWED entry with a reason):\n"
			+ String.join("\n", violations), violations.isEmpty());
	}

	@Test
	public void everyAllowlistEntryHasAReasonAndStillHits()
	{
		for (Allowed allowed : ALLOWED)
		{
			assertFalse("allowlist entry for " + allowed.uuid + " needs a reason",
				allowed.reason == null || allowed.reason.trim().length() < 10);

			boolean stillHits = false;
			for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
			{
				if (citizen.uuid.equals(allowed.uuid) && hits(citizen).contains(allowed.boss))
				{
					stillHits = true;
				}
			}
			assertTrue("stale allowlist entry (no shipped citizen " + allowed.uuid
				+ " names '" + allowed.boss + "'): remove it", stillHits);
		}
	}

	@Test
	public void aCitizenNamedAfterABossFails()
	{
		ShippedCitizens.Entry citizen = synthetic("Vorkath", "A tired old man.");
		assertEquals(setOf("Vorkath"), hits(citizen));
		assertFalse(isAllowed(citizen.uuid, "Vorkath"));
	}

	@Test
	public void aCitizenWhoseExamineTextNamesABossFails()
	{
		ShippedCitizens.Entry citizen = synthetic("Old sailor", "He swears he once outran Zulrah's snakes.");
		assertEquals(setOf("Zulrah"), hits(citizen));
		assertFalse(isAllowed(citizen.uuid, "Zulrah"));
	}

	@Test
	public void matchingIsWholeWordAndCaseSensitive()
	{
		assertTrue(hits(synthetic("Next door neighbour", "Lives by the Nexus of roads.")).isEmpty());
		assertTrue(hits(synthetic("Early riser", "Up before dawn, home by dusk, calls me dad.")).isEmpty());
		assertTrue(hits(synthetic("Quiet man", "Once saw a zulrah in a book.")).isEmpty());
	}

	@Test
	public void filteredEntriesAreActuallyOnTheRawList()
	{
		Set<String> raw = new LinkedHashSet<>(rawList());
		for (String dropped : DROPPED.keySet())
		{
			assertTrue("DROPPED names '" + dropped + "' which is not in " + LIST_RESOURCE, raw.contains(dropped));
		}
		assertTrue("the boss list looks truncated", raw.size() > 150);
	}

	private static boolean isAllowed(String uuid, String boss)
	{
		for (Allowed allowed : ALLOWED)
		{
			if (allowed.uuid.equals(uuid) && allowed.boss.equals(boss))
			{
				return true;
			}
		}
		return false;
	}

	private static ShippedCitizens.Entry synthetic(String name, String examine)
	{
		return new ShippedCitizens.Entry(0, "synthetic-uuid", name, examine, "citizen", false, 0, null);
	}

	private static Set<String> setOf(String... values)
	{
		Set<String> out = new LinkedHashSet<>();
		for (String value : values)
		{
			out.add(value);
		}
		return out;
	}

	/** Boss names found as whole words in the citizen's name or examine text. */
	private static Set<String> hits(ShippedCitizens.Entry citizen)
	{
		Set<String> found = new LinkedHashSet<>();
		for (String boss : matchSet())
		{
			Pattern pattern = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(boss) + "(?![\\p{L}\\p{N}])");
			for (String text : new String[] {citizen.name, citizen.examineText})
			{
				if (text != null)
				{
					Matcher matcher = pattern.matcher(text);
					if (matcher.find())
					{
						found.add(boss);
					}
				}
			}
		}
		return found;
	}

	private static List<String> matchSet()
	{
		List<String> out = new ArrayList<>();
		for (String title : rawList())
		{
			if (!DROPPED.containsKey(title))
			{
				out.add(title);
			}
		}
		return out;
	}

	private static List<String> rawList()
	{
		InputStream in = BossNameLintTest.class.getClassLoader().getResourceAsStream(
			"com/matthewmariner/livelycities/" + LIST_RESOURCE);
		if (in == null)
		{
			throw new IllegalStateException("missing " + LIST_RESOURCE);
		}
		List<String> out = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = reader.readLine()) != null)
			{
				if (!line.isEmpty() && !line.startsWith("#"))
				{
					out.add(line.trim());
				}
			}
		}
		catch (IOException e)
		{
			throw new IllegalStateException("could not read " + LIST_RESOURCE, e);
		}
		return out;
	}
}
