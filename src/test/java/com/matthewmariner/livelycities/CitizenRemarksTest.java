package com.matthewmariner.livelycities;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * One citizen's remarks: the four ways of having nothing to say, the dwell, and
 * the seeded randomness.
 *
 * <p>{@link CitizenChatter} is the class that decides <i>who</i> talks; this is
 * the state it drives. They are tested apart because the interesting failures are
 * different: here it is "silence is silence however it was spelled in the JSON",
 * there it is the cadence and the cap.
 */
public class CitizenRemarksTest
{
	private final FakeRegions regions = new FakeRegions();

	/**
	 * All four spellings of silence, side by side.
	 *
	 * <p>All four are in the shipped data — 93 citizens carry remarks, 289 carry
	 * {@code "remarks": []}, 32 carry no field at all, and all 44 scenery records
	 * omit it — so this is a fixture matching reality rather than an invented edge
	 * case. Flattening them at the validation gate is what lets every later reader
	 * ask one question. {@link #theShippedRemarksPartitionAddsUpToTheRoster()} is
	 * what keeps those four numbers honest.
	 */
	@Test
	public void everyKindOfSilenceProducesNoRemarksAtAll()
	{
		assertNull("a citizen with no remarks field",
			CitizenRemarks.forDefinition(regions.citizen(12853, 3220, 3420, 0)));
		assertNull("a citizen with an empty remarks array",
			CitizenRemarks.forDefinition(regions.talker(12853, 3220, 3421)));
		assertNull("a citizen whose only remark is blank",
			CitizenRemarks.forDefinition(regions.talker(12853, 3220, 3422, "   ")));
		assertNull("scenery, which must never talk however the record is authored",
			CitizenRemarks.forDefinition(regions.scenery(12853, 3220, 3423, "I am a crate.")));

		assertNotNull("and a citizen with something to say does get one",
			CitizenRemarks.forDefinition(regions.talker(12853, 3220, 3424, "Busy today.")));
	}

	@Test
	public void blankRemarksAreDroppedAndTheRestKept()
	{
		EntityDefinition mixed = regions.talker(12853, 3220, 3420, "First.", "  ", null, "Second.");

		assertEquals(2, mixed.getRemarks().length);
		assertEquals("First.", mixed.getRemarks()[0]);
		assertEquals("Second.", mixed.getRemarks()[1]);
	}

	@Test
	public void aRemarkStaysUpForItsDwellAndThenGoesAway()
	{
		CitizenRemarks remarks = remarksFor("Busy today.");

		assertFalse("silent to start with", remarks.isTalking());

		remarks.say(100, 20);
		assertTrue(remarks.isTalking());
		assertEquals("Busy today.", remarks.text());

		assertFalse("one tick before the dwell is up, it is still there", remarks.expire(119));
		assertTrue(remarks.isTalking());

		assertTrue("and on the tick the dwell expires, it goes", remarks.expire(120));
		assertFalse(remarks.isTalking());
		assertNull(remarks.text());

		assertFalse("expiring nothing is not an event", remarks.expire(200));
	}

	@Test
	public void clearingStopsARemarkMidDwell()
	{
		CitizenRemarks remarks = remarksFor("Busy today.");
		remarks.say(100, 500);
		assertTrue(remarks.isTalking());

		remarks.clear();
		assertFalse("this is the path despawn() and the hard off switch take",
			remarks.isTalking());
	}

	/**
	 * The same citizen says the same things in the same order every session.
	 *
	 * <p>Seeded from the entity's identity, not the clock — the same rule
	 * {@link CitizenWalk} follows, and for the same reason: a street should read as
	 * a place rather than as a random generator, and a test cannot assert anything
	 * about a thousand ticks otherwise.
	 */
	@Test
	public void theRemarkOrderIsTheSameEverySession()
	{
		EntityDefinition definition = regions.talker(12853, 3220, 3420, "A", "B", "C", "D");

		StringBuilder first = new StringBuilder();
		StringBuilder second = new StringBuilder();
		transcribe(definition, first);
		transcribe(definition, second);

		assertEquals("two sessions, same citizen, same lines", first.toString(), second.toString());
		assertTrue("and it does use more than one of them: " + first,
			first.toString().chars().distinct().count() > 1);
	}

	/**
	 * Two citizens do not share a sequence, and neither shares the walk's.
	 *
	 * <p>The second half is why the seed is salted: {@link CitizenWalk} already
	 * seeds a {@link java.util.Random} from the bare {@code stableHash()}, so
	 * without the salt a citizen's remark rolls would line up with its destination
	 * rolls forever — a correlation nobody asked for and nobody could debug.
	 */
	@Test
	public void differentCitizensRollDifferently()
	{
		Set<String> transcripts = new HashSet<>();
		for (int i = 0; i < 8; i++)
		{
			StringBuilder out = new StringBuilder();
			transcribe(regions.talker(12853, 3220 + i, 3420, "A", "B", "C", "D"), out);
			transcripts.add(out.toString());
		}

		assertTrue("eight citizens should not all say the same sequence, got " + transcripts,
			transcripts.size() > 1);
	}

	/**
	 * The rolls are staggered per citizen, so a crowd does not produce a chorus
	 * every interval and then silence.
	 */
	@Test
	public void theDueTickIsStaggeredAcrossCitizens()
	{
		Set<Integer> dueTicks = new HashSet<>();
		for (int i = 0; i < 30; i++)
		{
			CitizenRemarks remarks = remarksFor(regions.talker(12853, 3220 + i, 3420, "A"));
			for (int tick = 1; tick <= 60; tick++)
			{
				if (remarks.dueAt(tick, 60))
				{
					dueTicks.add(tick);
					break;
				}
			}
		}

		assertTrue("thirty citizens on a 60-tick interval should not all be due on the same tick, got "
			+ dueTicks, dueTicks.size() > 1);
	}

	/**
	 * Whatever the interval, a citizen is due exactly once per interval — never
	 * never, and never twice.
	 */
	@Test
	public void aCitizenIsDueExactlyOncePerInterval()
	{
		CitizenRemarks remarks = remarksFor("Busy today.");

		for (int interval : new int[]{1, 7, 60, 120, 600})
		{
			int due = 0;
			for (int tick = 1; tick <= interval * 4; tick++)
			{
				if (remarks.dueAt(tick, interval))
				{
					due++;
				}
			}
			assertEquals("interval " + interval, 4, due);
		}
	}

	private CitizenRemarks remarksFor(String... remarks)
	{
		return remarksFor(regions.talker(12853, 3220, 3420, remarks));
	}

	/**
	 * The four-way split above, recomputed from the shipped files — and made to add
	 * up.
	 *
	 * <p><b>Why a test and not a javadoc sentence.</b> The split was written down in
	 * two places and drifted in both, and the drift was invisible because nothing
	 * added the parts together: one version of it claimed 39 + 54 + 24 remark
	 * spellings across the 109-citizen roster of the day, which is 117 citizens and
	 * therefore could not have been true of any dataset. (The roster was 142 when this was written and is 344 now. The
	 * example is left in the numbers it happened in, because what it demonstrates is a
	 * split that does not sum, and rescaling it to today's roster would turn a real
	 * defect into an invented one.) A partition is the cheapest kind of
	 * claim to guard — the parts have to be the whole — so this asserts both the
	 * parts and the sum, and the totals it checks them against are counted rather
	 * than typed.
	 *
	 * <p>Read through {@link ShippedCitizens} rather than {@link EntityDefinition},
	 * because the four spellings are exactly what the validation gate flattens: ask
	 * a definition and all four look identical.
	 */
	@Test
	public void theShippedRemarksPartitionAddsUpToTheRoster()
	{
		int carryRemarks = 0;
		int carryAnEmptyArray = 0;
		int carryNoField = 0;

		for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
		{
			if (citizen.authoredRemarks == null)
			{
				carryNoField++;
			}
			else if (citizen.authoredRemarks == 0)
			{
				carryAnEmptyArray++;
			}
			else
			{
				carryRemarks++;
			}
		}

		int citizens = 0;
		int scenery = 0;
		int sceneryWithARemarksField = 0;
		int silent = 0;
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<EntityDefinition> entities = new ArrayList<>();
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertNotNull("region " + regionId + " failed to load", region);
			entities.addAll(region.getEntities());
		}

		for (EntityDefinition entity : entities)
		{
			if (entity.getType().isCitizen())
			{
				citizens++;
			}
			else
			{
				scenery++;
			}

			if (CitizenRemarks.forDefinition(entity) == null)
			{
				silent++;
			}
		}

		for (int regionId : ShippedRegions.ids())
		{
			sceneryWithARemarksField += sceneryRecordsCarryingRemarks(regionId);
		}

		// 54 until the town strays (NOTICE item 20) added 39 animals with a remark of
		// their own.
		// 93 until the nostalgia markets (NOTICE item 21), whose 89 figures all have lines.
		// 182 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 235 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("citizens carrying at least one remark", 251, carryRemarks);
		// 183 and 42 until the Falador set pieces (NOTICE item 14): their 25 citizens
		// carry "remarks": [] and speak only in their conversations, and their two props
		// carry no field. 208 until Varrock's (same day): its 14 citizens do the same. 222
		// until Draynor's (same day): its 12 do the same. 234 until the four other water
		// queues (2026-10-15): their 24 do the same. 258 until Ardougne's market square
		// (issue #8, 2026-12-05): its 20 do the same. 278 until the town strays (NOTICE
		// item 20): the 11 of its 50 animals that have nothing to say carry it too.
		// 289 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 433 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("citizens carrying \"remarks\": []", 427, carryAnEmptyArray);
		// 32 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("citizens carrying no remarks field at all", 27, carryNoField);
		assertEquals("scenery records, none of which carry the field", 44, scenery);
		assertEquals("and none of them carry it", 0, sceneryWithARemarksField);

		assertEquals("the three citizen spellings have to be the whole roster and nothing "
				+ "more — a split that does not add up is the failure this test exists for",
			citizens, carryRemarks + carryAnEmptyArray + carryNoField);
		// 364 until the town strays (NOTICE item 20) added 50 more.
		// 414 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		// 503 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 700 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("and the roster is the shipped one", 705, citizens);

		assertEquals("every spelling of silence ends up as one empty array, which is what "
				+ "EntityDefinition.NO_REMARKS is shared across",
			carryAnEmptyArray + carryNoField + scenery, silent);
		// 354 of 408 until the town strays (NOTICE item 20) added 50 entities, 11 of them
		// with nothing to say.
		// 365 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 509 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("and that shared array covers this many of the shipped entities — the "
				+ "figure EntityDefinition.NO_REMARKS and LivelyEntity.remarks both quote",
			498, silent);
		// 458 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		// 547 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("749 shipped entities, and the ones with nothing to say",
			749, silent + carryRemarks);
	}

	/**
	 * @return how many {@code sceneryRoster} records in one region file carry a
	 * {@code remarks} field — the fourth spelling of silence, which
	 * {@link ShippedCitizens} does not cover because it reads the citizen roster
	 */
	private static int sceneryRecordsCarryingRemarks(int regionId)
	{
		String resource = RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json";
		InputStream in = CitizenRemarksTest.class.getClassLoader().getResourceAsStream(resource);
		assertNotNull("missing " + resource, in);

		JsonObject root;
		try (Reader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			root = TestGson.injected().fromJson(reader, JsonObject.class);
		}
		catch (IOException e)
		{
			throw new IllegalStateException("could not read " + resource, e);
		}

		JsonElement roster = root.get("sceneryRoster");
		if (roster == null || !roster.isJsonArray())
		{
			return 0;
		}

		int carrying = 0;
		for (JsonElement element : roster.getAsJsonArray())
		{
			if (element.isJsonObject() && element.getAsJsonObject().has("remarks"))
			{
				carrying++;
			}
		}
		return carrying;
	}

	private CitizenRemarks remarksFor(EntityDefinition definition)
	{
		CitizenRemarks remarks = CitizenRemarks.forDefinition(definition);
		assertNotNull("the fixture has to have something to say", remarks);
		return remarks;
	}

	/**
	 * Drives a fresh holder for the same definition through twenty remarks and
	 * writes down what it said. A fresh holder each time is the point: it is what a
	 * new session is.
	 */
	private void transcribe(EntityDefinition definition, StringBuilder out)
	{
		CitizenRemarks remarks = remarksFor(definition);
		int tick = 0;
		while (out.length() < 20)
		{
			tick += 10;
			if (!remarks.rolls(100))
			{
				continue;
			}
			remarks.say(tick, 1);
			out.append(remarks.text());
			remarks.expire(tick + 1);
		}
	}
}
