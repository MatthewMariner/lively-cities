package com.matthewmariner.livelycities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Which records in the vendored dataset are ours, what they are made of, and the fact
 * that {@code NOTICE} says both correctly.
 *
 * <h2>Why this is a test and not a paragraph</h2>
 *
 * <p>{@code src/main/resources/RegionData/} is somebody else's work, redistributed
 * under BSD-2. Adding records to it is a modification, and the licence's whole point
 * is that a reader can tell what was changed. {@code NOTICE} item 8 makes claims a
 * reader has no way to check for themselves: that exactly thirty-three records were
 * authored by this project in the 2026-08-29 top-up, that they are the ones whose
 * {@code uuid} begins {@value #MARKER}, and that every one of them wears a
 * {@code modelIds} array copied whole out of a record already in the dataset with
 * that record's palette re-dealt.
 *
 * <p>All of those rot the moment somebody adds a thirty-fourth citizen, and none of
 * them would fail anything. So this reads the table out of {@code NOTICE} itself and
 * checks it against the shipped files: the region ids, the counts, the names, and —
 * record by record — the kit. A disclosure that has drifted from the data is a red
 * build rather than a quiet inaccuracy in a licence file.
 *
 * <h2>Why the uuid and not a field</h2>
 *
 * <p>The cameos are marked with {@code "cameo": true}, but that flag means "opt-in
 * content behind a checkbox" — {@code EntityScene} and {@link CitizenEcho} both read
 * it — so putting it on an ordinary townsperson who is on by default would be a lie
 * with behaviour attached. A new field would change the wire format for the sake of
 * bookkeeping. The uuid is already required, already unique, and is the one thing
 * about a record that never changes ({@code EntityDefinition.stableHash}), so a
 * reserved prefix costs nothing and is greppable from outside the build.
 *
 * <h2>Both rosters, not just the citizen one</h2>
 *
 * <p>This class reads the region files itself rather than going through
 * {@link ShippedCitizens}, which is deliberately citizens-only (see its javadoc).
 * Every count here is a claim about <i>records this project authored</i>, and a
 * marked record parked in {@code sceneryRoster} would be invisible to a
 * citizens-only reader — including to the "exactly thirty-three" count that is the
 * headline of the disclosure. It is read from both rosters and the scenery half is
 * then asserted empty, so "there are none" is a measured fact rather than a
 * consequence of not having looked.
 *
 * <h2>Requires a fresh test run</h2>
 *
 * <p>{@code NOTICE} is declared an input of the {@code test} task in
 * {@code build.gradle} for this class's sake. Without that declaration, editing
 * {@code NOTICE} and running {@code ./gradlew test} reports nothing and exits 0 —
 * the task is up to date, because none of its inputs appeared to change, and the
 * disclosure check never runs. If that declaration is ever removed, this class is
 * only honest under {@code ./gradlew clean test} or {@code --rerun-tasks}.
 */
public class AuthoredRecordsTest
{
	/** The uuid prefix every record this project authored in the top-up carries. */
	private static final String MARKER = "add1";

	/**
	 * What {@code NOTICE} item 8 claims, and what the region files have to show. 33 until
	 * 2026-12-30, when the six in Draynor village went home or became {@code add7} records.
	 */
	private static final int AUTHORED = 27;

	/**
	 * The uuid prefix every record this project authored in the <b>livery</b> pass
	 * carries, and what {@code NOTICE} item 12 claims about them.
	 *
	 * <p>A second marker rather than more of the first, because the two passes make
	 * different claims about the same kind of record. Item 8's thirty-three wear their
	 * donor's palette <i>rotated</i>; item 12's hundred and twenty-seven wear one that
	 * was <i>authored</i>, so that the colours land on the slots that make them read as
	 * a city's. A single marker would put both under whichever rule this class checked,
	 * and the rule that survived would be the one nothing contradicted.
	 */
	private static final String LIVERY_MARKER = "add2";

	/** 127 until 2026-12-30 took Draynor's fourteen, as {@link #AUTHORED} says of its six. */
	private static final int LIVERIED = 113;

	/**
	 * The uuid prefix every record the <b>set pieces</b> add carries ({@code NOTICE}
	 * item 14): water queues, the Falador protest, strolling couples and the Draynor
	 * quest-adjacent figures, 2026-10-14.
	 *
	 * <p>A third marker for the same reason the second was not the first: these make a
	 * different claim. Items 8 and 12 are about a kit being somebody else's; these are
	 * about what a record may be (see {@link #setPieceOffences}), and they may be
	 * scenery, which item 8's test refuses outright.
	 */
	private static final String SET_PIECE_MARKER = "add3";

	/**
	 * How many set-piece records ship in {@code citizenRoster} and in
	 * {@code sceneryRoster}. The scaffolding went in at zero and zero, before any record
	 * did; each content commit moves these two numbers and says why beside them. They
	 * are kept apart because the citizen total some other pins quote (269 before the set
	 * pieces) moves with the first and the scenery total (42) with the second.
	 *
	 * <p>Falador, 2026-10-14: 25 citizens (the water queue's eight, the protest's eleven
	 * and three strolling couples) and 2 props (a dwarf multicannon and the Asgarnia
	 * flagpole), all in {@code 11828.json}.
	 *
	 * <p>Varrock, 2026-10-14: 14 more citizens, all in {@code 12853.json} (the water
	 * queue at the square fountain's eight, and three strolling couples on two routes:
	 * one on the palace road, two on the bank loop). No props.
	 *
	 * <p>Draynor, 2026-10-14: 12 more citizens beside the village's quests rather than in
	 * them, eight in {@code 12338.json} (the garlic lane below Morgan's, Aggie's and Ned's
	 * doors, the bank and the market) and four in {@code 12340.json} (a ghost tour and a
	 * farmer at the manor gate). No props.
	 *
	 * <p>The other four water queues, 2026-10-15: 24 more citizens, six each (five adults
	 * with buckets and a child) at Lumbridge's south fountain in {@code 12850.json}, at
	 * Al Kharid's well in {@code 13105.json}, at Edgeville's well in {@code 12342.json}
	 * and at the well south of Ardougne's zoo in {@code 10290.json}. No props.
	 *
	 * <p>Ardougne's market square, 2026-12-05 (issue #8): 20 more citizens, all in a new
	 * file, {@code 10547.json}: shoppers at the stalls, two groups talking in the
	 * middle of the square, a couple on a loop round it and two walkers on a loop round
	 * the stall blocks. No props.
	 */
	private static final int SET_PIECE_CITIZENS = 95;

	/** @see #SET_PIECE_CITIZENS */
	private static final int SET_PIECE_SCENERY = 2;

	private static final int SET_PIECES = SET_PIECE_CITIZENS + SET_PIECE_SCENERY;

	/**
	 * The uuid prefix every <b>town stray</b> carries ({@code NOTICE} item 20): the dogs,
	 * cats and handful of local animals added to every town on 2026-12-06, listed with
	 * their tiles, boxes and coats in {@code docs/STRAY-CHECK.md}.
	 *
	 * <p>A fourth marker because they make a fourth claim. They are not a kit copied from
	 * a donor (items 8 and 12) and not a scene (item 14): each is an animal body with a
	 * coat of its own, and the rules they are held to are the set pieces' record rules
	 * (citizens only, never a cameo, {@code "noEcho": true}) plus a uuid shape of their
	 * own, so a stray can never be counted as a set piece or the other way round.
	 */
	private static final String STRAY_MARKER = "add4";

	/**
	 * How many strays ship, all in {@code citizenRoster}: 50 on 2026-12-06, across
	 * thirteen region files and all nine places. 40 wander a box and 10 lie or stand
	 * still. None is scenery.
	 */
	private static final int STRAYS = 50;

	/**
	 * The uuid prefix every <b>nostalgia</b> figure carries ({@code NOTICE} item 21,
	 * 2026-12-28 and 2026-12-30): everybody behind the "Nostalgia scenes" checkbox.
	 * {@link NostalgiaMarketTest} holds them to their own rules.
	 */
	private static final String MARKET_MARKER = "add5";

	/**
	 * 178 who stand and 7 who stroll, all in {@code citizenRoster}. 89 until 2026-12-30,
	 * when the two markets were joined by seven more scenes and 96 more figures.
	 */
	private static final int MARKET = 185;

	/**
	 * The uuid prefix the <b>everyday townsfolk of 2026-12-30</b> carry ({@code NOTICE} item
	 * 22): Ardougne's castle, church and banks, more people for Al Kharid and Catherby, and
	 * Seers' Village. A marker of their own because they are neither opt-in like "add5" nor
	 * a kit copied whole from a donor like "add1" and "add2".
	 */
	private static final String TOWNSFOLK_MARKER = "add6";

	/** 42 in Ardougne, 24 in Al Kharid, 21 in Catherby and 14 in Seers' Village. */
	private static final int TOWNSFOLK = 101;

	/**
	 * The uuid prefix {@code NOTICE} item 23's figures carry: the reworked half of Draynor,
	 * its penguins and Tree spirit, Edgeville's animals and Catherby's river troll. A marker
	 * of their own because the reworked ones stopped being what "add1" and "add2" say a
	 * record is: a donor's kit under a rotated palette, or a city's livery.
	 */
	private static final String REWORK_MARKER = "add7";

	/** 13 reworked townsfolk and 12 new figures, all in {@code citizenRoster}. */
	private static final int REWORKED = 25;

	/**
	 * The interactive characters of Draynor's quests, by name, with every NPC id the
	 * cache gives them (ground truth: {@code FACTS.md} section E, read from OpenRS2
	 * cache #2740, 2026-10-14). A set-piece record may be dressed from an NPC through
	 * {@code npcAppearanceId}, but never from one of these: the point of the Draynor
	 * figures is that they stand <i>near</i> the quest, and a copy of Morgan beside the
	 * real Morgan is a bug report. Several characters have more than one id because the
	 * game swaps between a "multi" NPC and its visible forms.
	 */
	private static final Map<String, int[]> QUEST_NPCS = questNpcs();

	/** @see #QUEST_NPCS */
	private static final Set<Integer> QUEST_NPC_IDS = questNpcIds(QUEST_NPCS);

	private static Map<String, int[]> questNpcs()
	{
		Map<String, int[]> npcs = new LinkedHashMap<>();
		npcs.put("Morgan", new int[]{3479, 16274, 16275});
		npcs.put("Count Draynor", new int[]{3481, 3482, 16278});
		npcs.put("Veronica", new int[]{3561});
		npcs.put("Professor Oddenstein", new int[]{3562});
		npcs.put("Ernest", new int[]{3563, 10556, 2831, 6142});
		npcs.put("Aggie", new int[]{4284, 120, 121});
		npcs.put("Ned", new int[]{4280, 5864});
		npcs.put("Leela", new int[]{4274});
		npcs.put("Joe", new int[]{11642, 11577});
		npcs.put("Lady Keli", new int[]{11643, 11578});
		npcs.put("Prince Ali", new int[]{11644, 11645});
		npcs.put("Wise Old Man", new int[]{2108});
		npcs.put("Spria", new int[]{10434});
		npcs.put("Dr Harlow", new int[]{3480, 16277});
		return npcs;
	}

	private static Set<Integer> questNpcIds(Map<String, int[]> npcs)
	{
		Set<Integer> ids = new TreeSet<>();
		for (int[] group : npcs.values())
		{
			for (int id : group)
			{
				ids.add(id);
			}
		}
		return ids;
	}

	/**
	 * The disclosure's own table, parsed back out of {@code NOTICE}.
	 *
	 * <p>Lines look like {@code 10290   2   Ardougne monastery      Anselm, Brother
	 * Edwy} — region id, count, a place label, then the names. The label is prose and
	 * is not checked; the other three are. Every row is one line, which is why the
	 * Draynor row runs long rather than wrapping: a continuation line is one more thing
	 * for this pattern to get subtly wrong, and getting it wrong here means silently
	 * checking twelve rows instead of thirteen.
	 */
	private static final Pattern ROW = Pattern.compile(
		"^ {7}(\\d{5}) {3}(\\d+) {3}\\S.*?(?: {2,})([A-Z][^\\n]*)$",
		Pattern.MULTILINE);

	@Test
	public void everyRecordThisProjectAuthoredIsIdentifiableFromTheDataAlone()
	{
		TreeMap<Integer, List<String>> ours = ourRecordsByRegion();

		int authored = 0;
		for (List<String> names : ours.values())
		{
			authored += names.size();
		}

		assertEquals("records carrying the '" + MARKER + "' uuid marker", AUTHORED, authored);
		assertEquals("region files they are in", 12, ours.size());

		int upstream = 0;
		int liveried = 0;
		int setPieces = 0;
		int strays = 0;
		int market = 0;
		int townsfolk = 0;
		int reworked = 0;
		for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
		{
			if (citizen.uuid.startsWith(MARKER))
			{
				continue;
			}
			if (citizen.uuid.startsWith(LIVERY_MARKER))
			{
				liveried++;
			}
			else if (citizen.uuid.startsWith(SET_PIECE_MARKER))
			{
				setPieces++;
			}
			else if (citizen.uuid.startsWith(STRAY_MARKER))
			{
				strays++;
			}
			else if (citizen.uuid.startsWith(MARKET_MARKER))
			{
				market++;
			}
			else if (citizen.uuid.startsWith(TOWNSFOLK_MARKER))
			{
				townsfolk++;
			}
			else if (citizen.uuid.startsWith(REWORK_MARKER))
			{
				reworked++;
			}
			else
			{
				upstream++;
			}
		}

		// The other half of the claim, and the half that would rot silently: a marker
		// is only a marker if nothing else wears it. 109 is the roster as it stood
		// before either pass, cameos included, and it must not move again — a later
		// pass that reached for "add1" or "add2" would show up here as this number
		// falling rather than as a marker quietly meaning two things. The set pieces
		// (2026-10-14) have a marker of their own and are counted apart for that reason,
		// and so do the town strays (2026-12-06, "add4").
		assertEquals("citizens that predate both passes and must carry neither marker",
			109, upstream);
		assertEquals("citizens carrying the '" + LIVERY_MARKER + "' marker", LIVERIED, liveried);
		assertEquals("citizens carrying the '" + SET_PIECE_MARKER + "' marker",
			SET_PIECE_CITIZENS, setPieces);
		assertEquals("citizens carrying the '" + STRAY_MARKER + "' marker", STRAYS, strays);
		assertEquals("citizens carrying the '" + MARKET_MARKER + "' marker", MARKET, market);
		assertEquals("citizens carrying the '" + TOWNSFOLK_MARKER + "' marker", TOWNSFOLK, townsfolk);
		assertEquals("citizens carrying the '" + REWORK_MARKER + "' marker", REWORKED, reworked);
		assertEquals("and the eight parts are the whole roster",
			ShippedCitizens.all().size(),
			authored + liveried + setPieces + strays + market + townsfolk + reworked + upstream);
	}

	/**
	 * Nothing this project authored hides in {@code sceneryRoster}.
	 *
	 * <p>Not a hypothetical tidiness rule. Every other assertion in this class, and
	 * the {@code grep} {@code NOTICE} hands the reader, is about citizens; a marked
	 * record in the other roster would be authored content this project ships and
	 * discloses nowhere, and it would leave "exactly thirty-three" true of the
	 * citizen roster while being false of the dataset. It would also be silent
	 * behaviourally — scenery has no name, no examine text and no remarks, and
	 * {@link CitizenEcho} refuses to derive from it — so nothing else would notice.
	 */
	@Test
	public void everyAuthoredRecordIsACitizenAndNotAPieceOfScenery()
	{
		List<String> inTheWrongRoster = new ArrayList<>();
		int marked = 0;

		for (Record record : shippedRecords())
		{
			if (!record.isOurs())
			{
				continue;
			}

			marked++;
			if (!"citizenRoster".equals(record.rosterKey))
			{
				inTheWrongRoster.add(record.describe());
			}
		}

		assertTrue("records this project authored that ship in sceneryRoster: "
			+ inTheWrongRoster, inTheWrongRoster.isEmpty());

		// Counted over both rosters, so a record moved from one to the other changes
		// this number even though it changes neither roster's own total by itself.
		assertEquals("marked records across the whole dataset, both rosters",
			AUTHORED, marked);
	}

	/**
	 * An authored townsperson must not be flagged as a cameo.
	 *
	 * <p>{@code "cameo": true} is a behavioural flag — it gates a record behind the
	 * {@code cameos} checkbox and stops {@link CitizenEcho} deriving from it — and
	 * {@code NOTICE} tells a reader it is what identifies the six likenesses. Putting
	 * it on one of these thirty-three would both hide an ordinary citizen behind a
	 * checkbox nobody expects and make that sentence in the licence file wrong.
	 */
	@Test
	public void noAuthoredTownspersonIsFlaggedAsACameoOrDressedFromAnNpc()
	{
		List<String> offenders = new ArrayList<>();

		for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
		{
			if (!citizen.uuid.startsWith(MARKER))
			{
				continue;
			}

			if (citizen.cameo)
			{
				offenders.add(citizen.name + " is flagged as a cameo");
			}

			// Not a rule about what is possible, but about what this pass did: every
			// one of the thirty-three wears raw modelIds copied from a shipped record,
			// which is what NOTICE item 8 claims and what keeps the distinct-model-id
			// figure at 324.
			if (citizen.npcAppearanceId != 0)
			{
				offenders.add(citizen.name + " is dressed from NPC "
					+ citizen.npcAppearanceId + " rather than from copied modelIds");
			}
		}

		assertTrue("authored townsfolk must be ordinary citizens: " + offenders,
			offenders.isEmpty());
	}

	/**
	 * <b>The rule the whole top-up rests on, enforced rather than trusted.</b>
	 *
	 * <p>{@code NOTICE} item 8 says it in one sentence: every one of the thirty-three
	 * reuses a {@code modelIds} array copied whole out of a record already in this
	 * dataset, with that record's own {@code modelRecolorFind} kept as-is and its
	 * {@code modelRecolorReplace} rotated so the copy is not simply its donor standing
	 * somewhere else. That is what kept the distinct-model-id figure at 324 (328 since the set pieces) — the
	 * number that decides how much of this plugin a cache renumbering can break — and
	 * it is what stops the dataset acquiring twins.
	 *
	 * <p>Until this test it was held by nothing but the discipline of whoever wrote
	 * the records. A review on 2026-08-29 made three edits to prove it, and <b>all
	 * three survived the whole suite</b>:
	 *
	 * <ol>
	 *   <li>setting one new record's {@code modelRecolorReplace} to its donor's exact
	 *       array, making it a pixel-for-pixel twin of a shipped citizen;</li>
	 *   <li>reversing one new record's {@code modelIds} order — a hand-assembled kit
	 *       that appears nowhere in the dataset, with the distinct-id count unmoved
	 *       because reversing an array changes no member of it;</li>
	 *   <li>swapping one model id for another already in the dataset, producing a
	 *       combination that exists in no record and is therefore a body nobody has
	 *       ever seen rendered.</li>
	 * </ol>
	 *
	 * <p>The three assertions below are one per mutation, in that order.
	 *
	 * <p><b>Why "a rotation" and not "some other palette".</b> The re-deal is not a
	 * loose "make it look different" — it is {@link CitizenEcho#redeal}, the exact
	 * operation the {@code Crowded} derivation uses on the same arrays, and the
	 * rotation has to be one {@link CitizenEcho#distinctDeals} would offer, which is
	 * how a rotation that comes out as the identity (a palette of one repeated colour)
	 * is excluded. Stating the rule in the code's own vocabulary rather than
	 * re-implementing it means this test cannot drift from what the plugin does, and
	 * it means the authored records and the derived ones are provably the same kind of
	 * thing: an existing citizen's wardrobe, dealt round.
	 */
	@Test
	public void everyAuthoredKitIsAWholeCopyOfAShippedKitWithThePaletteReDealt()
	{
		List<Record> all = shippedRecords();

		List<String> noDonor = new ArrayList<>();
		List<String> notReDealt = new ArrayList<>();
		List<String> donorIsNotACitizen = new ArrayList<>();
		TreeSet<String> repaletted = new TreeSet<>();
		TreeSet<String> legsLifted = new TreeSet<>();
		TreeSet<String> headLifted = new TreeSet<>();
		TreeSet<String> complexionLifted = new TreeSet<>();
		int checked = 0;

		for (Record ours : all)
		{
			if (!ours.isOurs())
			{
				continue;
			}

			checked++;

			List<Record> donors = new ArrayList<>();
			for (Record candidate : all)
			{
				if (candidate.isOurs() || candidate.isLiveried() || candidate.isSetPiece()
					|| candidate.isStray())
				{
					// A record this project authored is not evidence that a kit predates
					// it — and that is true of the later pass as well as this one. The
					// livery pass copies the same donor kits these records copy, so every
					// one of its 127 records would otherwise turn up here as a candidate
					// donor for a record that predates it by three days.
					continue;
				}

				if (Arrays.equals(candidate.modelIds, ours.modelIds)
					&& Arrays.equals(candidate.recolorFind, ours.recolorFind))
				{
					donors.add(candidate);
				}
			}

			if (donors.isEmpty())
			{
				noDonor.add(ours.describe() + " wears modelIds/modelRecolorFind that appear "
					+ "in no record predating the top-up: " + Arrays.toString(ours.modelIds));
				continue;
			}

			Record reDealtFrom = null;
			Lift lifted = null;
			for (Record donor : donors)
			{
				Lift slots = reDealOf(
					ours.recolorReplace, donor.recolorReplace, ours.recolorFind);
				if (slots != null)
				{
					reDealtFrom = donor;
					lifted = slots;
					if (slots.total() == 0)
					{
						break;
					}
				}
			}

			if (lifted != null && lifted.face > 0)
			{
				repaletted.add(ours.name);
			}
			if (lifted != null && lifted.legs > 0)
			{
				legsLifted.add(ours.name);
			}
			if (lifted != null && lifted.head > 0)
			{
				headLifted.add(ours.name);
			}
			if (lifted != null && lifted.complexion > 0)
			{
				complexionLifted.add(ours.name);
			}

			if (reDealtFrom == null)
			{
				List<String> tried = new ArrayList<>();
				for (Record donor : donors)
				{
					tried.add(donor.describe() + " "
						+ Arrays.toString(shorts(donor.recolorReplace)));
				}
				notReDealt.add(ours.describe() + " carries "
					+ Arrays.toString(shorts(ours.recolorReplace))
					+ ", which is not a distinct re-deal of any donor's palette: " + tried);
				continue;
			}

			// True of every donor this pass actually used, and worth pinning: scenery
			// carries no name, no examine text and no remarks, so a citizen wearing a
			// market stall's kit would be a body the dataset has no other example of.
			if (!"citizenRoster".equals(reDealtFrom.rosterKey))
			{
				donorIsNotACitizen.add(ours.describe() + " copies " + reDealtFrom.describe());
			}
		}

		assertTrue("authored kits that are not a whole copy of an existing kit — a "
			+ "hand-assembled modelIds array is a body nobody has seen rendered, and a "
			+ "new combination is new cache-breakage surface: " + noDonor, noDonor.isEmpty());
		assertTrue("authored kits whose palette is their donor's, not a re-deal of it — "
			+ "which is a pixel-for-pixel twin of a shipped citizen: " + notReDealt,
			notReDealt.isEmpty());
		assertTrue("authored kits copied from scenery: " + donorIsNotACitizen,
			donorIsNotACitizen.isEmpty());

		// The exception is bounded and named, because an unbounded one would let the
		// rule above be satisfied by any palette at all: "a re-deal with some slots
		// changed" is not a claim. These are the six the 2026-08-30 repalette lifted the
		// face colour off; every other authored record is a rotation and nothing else.
		assertEquals("authored records whose donor's palette had to be repaletted "
				+ "because no rotation of it could hold the face colour: " + repaletted,
			new TreeSet<>(Arrays.asList(
				"Aldous", "Brother Edwy", "Hesper", "Marta", "Sela", "Wynn")),
			repaletted);

		// The second exception, added 2026-08-31 and bounded the same way: one slot, the
		// legs slot, moved off a colour BodySlotLintTest now refuses there. See
		// everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse for its shape and for
		// why a whole-wardrobe re-rotation was not taken instead. "Marlow" left it on
		// 2026-10-15, when he was re-based off the gardener kit (three torso models
		// stacked) onto a whole copy of "Charlie"'s, rotated by four, which needs no lift.
		assertEquals("authored records whose legs slot had to be lifted off the flesh "
				+ "gamut the rotation dealt onto it: " + legsLifted,
			new TreeSet<>(Arrays.asList(
				"Brother Edwy", "Nessa", "Osric", "Tarik", "Tobias")),
			legsLifted);

		// The third exception, added 2026-10-14 and bounded the same way: one slot, the
		// single-colour head's, moved onto a complexion from the near-black the rotation
		// dealt it. See noRotationOfTheFarmDonorCouldHaveGivenTheHeadASkinTone.
		assertEquals("authored records whose head slot had to be lifted onto a skin tone "
				+ "because the rotation dealt it a garment colour: " + headLifted,
			new TreeSet<>(Arrays.asList("Hesper")),
			headLifted);

		// A further one, added 2026-10-14 in the follow-up to the head repair and bounded
		// the same way: one slot, the face's, moved onto a complexion from a colour the
		// rotation dealt it that is not one. See
		// everyComplexionLiftIsTheFaceSlotAndNothingElse. Berta is not here: she was
		// re-based on a kit with no skin slot, so her face is the game's own, and so is
		// "Marlow"'s since his re-base on 2026-10-15 (Charlie's kit has no skin slot).
		assertEquals("authored records whose face slot had to be lifted onto a complexion "
				+ "because the rotation dealt it a colour that is not one: " + complexionLifted,
			new TreeSet<>(Arrays.asList("Alwin", "Fahd", "Halima", "Idris", "Ilsa",
				"Nadir", "Osric", "Tarik", "Tobias", "Yusra")),
			complexionLifted);

		// The sample guard this file's siblings all carry: the rules above are
		// inside the loop, so a scan that found no marked records would pass having
		// asked nothing at all.
		assertEquals("every authored record has to have been put through the rule",
			AUTHORED, checked);
	}

	/**
	 * <b>The six records a rotation could not produce, and why no rotation could.</b>
	 *
	 * <p>The rule above allows one exception, and this test is the evidence for it: for
	 * each of the six, <i>every</i> rotation of the donor's palette lands
	 * {@link CitizenEcho#PLAYER_SKIN_BASE} — the colour the client paints a player's
	 * face — on a {@code find} slot the donor did not aim at skin. That is not a
	 * property of which rotation was picked; it is a property of the donor. Each of
	 * these six donors carries the face colour on a slot aimed at an arm, a hand or a
	 * head, and <b>none of them has a {@code find = 4550} slot at all</b>, so there is
	 * nowhere in the array for the face colour to stay. Rotating such a palette moves
	 * the face somewhere by construction.
	 *
	 * <p>Asserting this is what stops the exception being a licence to hand-author a
	 * palette: if somebody later repalettes a record whose donor <i>could</i> have been
	 * rotated safely, this goes red.
	 */
	@Test
	public void noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace()
	{
		List<Record> all = shippedRecords();
		int checked = 0;

		for (Record ours : all)
		{
			if (!ours.isOurs())
			{
				continue;
			}

			for (Record donor : all)
			{
				if (donor.isOurs()
					|| !Arrays.equals(donor.modelIds, ours.modelIds)
					|| !Arrays.equals(donor.recolorFind, ours.recolorFind))
				{
					continue;
				}

				Lift lift = reDealOf(ours.recolorReplace, donor.recolorReplace,
					ours.recolorFind);
				if (lift == null || lift.face == 0)
				{
					// A legs lift is a different exception with a different justification
					// — see everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse. It
					// is deliberately not claimed to be forced, so it must not be counted
					// here: doing so would make this test assert an impossibility that is
					// not true and quietly widen what "forced" means.
					continue;
				}

				checked++;
				short[] theirs = shorts(donor.recolorReplace);
				for (int deal = 1; deal < theirs.length; deal++)
				{
					short[] dealt = CitizenEcho.redeal(theirs, deal);
					if (Arrays.equals(dealt, theirs))
					{
						continue;
					}

					assertTrue(ours.describe() + " could have been rotation " + deal
							+ " of " + donor.describe() + " without touching a colour, so "
							+ "repaletting it was not forced: " + Arrays.toString(dealt),
						landsTheFaceColourOnANonSkinSlot(dealt, ours.recolorFind));
				}
			}
		}

		assertEquals("repaletted records the impossibility was proved for", 6, checked);
	}

	/**
	 * <b>The one head lift, and why no rotation could have avoided it.</b>
	 *
	 * <p>"Hesper" wears model {@code 405}, a head authored in the single colour
	 * {@link BodySlots#SINGLE_COLOUR_HEAD_BASE} ({@link BodySlots#SINGLE_COLOUR_HEAD}), so
	 * the only way to give her a complexion is to answer that one {@code find} slot with
	 * a flesh-gamut colour. Her donor "Thalindra" does exactly that and has exactly one
	 * such colour in her whole palette — {@code 4550}, on the head slot — and four
	 * copies of a near-black, {@code 10508}, everywhere else. Every distinct rotation
	 * therefore moves the complexion off the head and a garment colour onto it: that is
	 * what a black head <i>is</i>, and it is how "Hesper", "Cerise", "Thistle" and "Nimm"
	 * shipped with one. The only rotation that keeps the head a complexion is the
	 * identity, which {@link #isADistinctReDealOf} excludes because it is the donor
	 * standing somewhere else.
	 *
	 * <p>So the exception is not a licence: this asserts, for every authored record that
	 * took a head lift, that <b>every</b> distinct rotation of its donor's palette deals a
	 * colour outside the flesh gamut onto the head slot.
	 *
	 * <h2>Mutation, and what it caught (2026-10-14)</h2>
	 *
	 * <ul>
	 *   <li>Giving "Hesper"'s head slot back {@code 10508} makes her a plain rotation with
	 *       no head lift: this fails on its count, and so does the head-lift set in
	 *       {@link #everyAuthoredKitIsAWholeCopyOfAShippedKitWithThePaletteReDealt}.</li>
	 *   <li>Painting her head {@code 4550} instead, which the donor does and the lint in
	 *       {@link BodySlotLintTest} forbids on an authored slot, fails here too: a head
	 *       lift may not be the skin base.</li>
	 *   <li>Painting her <i>hat</i> slot a complexion — {@code modelRecolorReplace[2]}
	 *       from {@code 43420} to {@code 4558} — fails the re-deal rule, here and in
	 *       {@link #everyAuthoredKitIsAWholeCopyOfAShippedKitWithThePaletteReDealt} and
	 *       {@link #noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace}. It did
	 *       not until 2026-10-15. This bullet used to say it did, and the adversarial
	 *       review made exactly that edit and watched the suite stay green: the rotation
	 *       that deals her donor's {@code 4550} onto the hat made the slot a face lift,
	 *       and a face lift accepted anything but {@code 4550} itself. The face lift now
	 *       refuses a complexion on the {@link BodySlots#SINGLE_COLOUR_HEAD_HAT_BASE}
	 *       slot; take that clause back out of {@code reDealOf} and the edit goes green
	 *       here again. {@link BodySlotLintTest#theHatOnTheSingleColourHeadIsNeverAComplexion}
	 *       catches the same edit on its own, without reference to any donor.</li>
	 * </ul>
	 */
	@Test
	public void noRotationOfTheFarmDonorCouldHaveGivenTheHeadASkinTone()
	{
		List<Record> all = shippedRecords();
		int checked = 0;

		for (Record ours : all)
		{
			if (!ours.isOurs())
			{
				continue;
			}

			for (Record donor : all)
			{
				if (donor.isOurs()
					|| !Arrays.equals(donor.modelIds, ours.modelIds)
					|| !Arrays.equals(donor.recolorFind, ours.recolorFind))
				{
					continue;
				}

				Lift lift = reDealOf(ours.recolorReplace, donor.recolorReplace,
					ours.recolorFind);
				if (lift == null || lift.head == 0)
				{
					continue;
				}

				checked++;
				short[] theirs = shorts(donor.recolorReplace);
				for (int slot = 0; slot < theirs.length; slot++)
				{
					if ((ours.recolorFind[slot] & 0xFFFF) != BodySlots.SINGLE_COLOUR_HEAD_BASE)
					{
						continue;
					}

					for (int deal = 1; deal < theirs.length; deal++)
					{
						short[] dealt = CitizenEcho.redeal(theirs, deal);
						if (Arrays.equals(dealt, theirs))
						{
							continue;
						}

						assertFalse(ours.describe() + " could have kept a complexion on its "
								+ "head with rotation " + deal + " of " + donor.describe()
								+ ", so the head lift was not forced: " + Arrays.toString(dealt),
							CitizenEcho.isFlesh(dealt[slot]));
					}
				}
			}
		}

		assertEquals("authored records the head impossibility was proved for", 1, checked);
	}

	/**
	 * <b>The eleven complexion lifts: one slot, the face's, and nothing else.</b>
	 *
	 * <p>Twenty-four of this project's own records painted a head's face a colour that is
	 * not a complexion (see {@link BodySlotLintTest#noHeadIsPaintedAComplexionOutOfTheFleshGamut}):
	 * thirteen of the livery pass's, which author a palette outright and needed no
	 * exception, and eleven of the top-up's, which are a donor's palette rotated and did.
	 * A rotation deals whatever the donor wore on a trim, a robe or a sash onto the face
	 * slot, and the rule that an authored palette is a rotation leaves no way to say "and
	 * then give him a face". This is that way, and this test is what stops it being a
	 * licence.
	 *
	 * <h2>What a complexion lift is allowed to be</h2>
	 *
	 * <p>Exactly one slot, it has to be the one aimed at {@link BodySlots#SKIN_BASE}, the
	 * colour the rotation would have dealt there has to be one {@link BodySlots#isAFace}
	 * refuses, and the colour put there has to be one it accepts. Every other slot is
	 * held to the rotation, or to one of the three older exceptions. This asserts, for
	 * each of the eleven, that the lift is one slot, that the record has exactly one
	 * skin slot to lift, that the colour it was lifted to is a face, and that some
	 * rotation of its donor did deal a refused colour there (without which "lift" would
	 * be a word for a repaint).
	 *
	 * <h2>Forced, and not</h2>
	 *
	 * <p>{@link #noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace} makes the
	 * demand that an exception be forced, and it is the right demand. It is met for six
	 * of the eleven and not for five, and the split is pinned rather than argued:
	 *
	 * <ul>
	 *   <li><b>"Idris", "Ilsa", "Alwin", "Tarik", "Halima" and "Fahd" are forced.</b> Their
	 *       donors carry exactly one colour that is a face, and on the face slot, so every
	 *       rotation but the identity moves it off. Counting only rotations that also keep
	 *       the skin base off a garment and flesh off the legs
	 *       ({@link #cleanRotationsKeepingTheFaceOf}), none exists.</li>
	 *   <li><b>"Osric", "Tobias", "Marlow", "Nadir" and "Yusra" are not.</b> A rotation
	 *       exists that keeps a face on the face slot and breaks no other rule. It was
	 *       not taken, for the reason the legs lifts give for the same choice and with the
	 *       same candour: a rotation repaints every slot in the record to fix one, and
	 *       these five ship with tunics, hair and sashes somebody has looked at. For
	 *       "Tobias" and "Marlow" there is the further point that the gardener palette
	 *       admits exactly one such rotation and both are built from it, so taking it
	 *       would have made them twins. For "Yusra" the one rotation puts a flesh colour
	 *       on the torso, which moves a count pinned in {@link BodySlotLintTest}. That is
	 *       this pass's judgement and not a rule, and it is written down as one.</li>
	 * </ul>
	 *
	 * <p>"Marlow" is no longer one of them. On 2026-10-15 he was re-based off the
	 * gardener kit, which stacks three torso models, onto a whole copy of "Charlie"'s,
	 * which has no skin slot, so his face is the game's own and there is nothing left to
	 * lift. The six forced lifts are unchanged; the not-forced ones are four.
	 *
	 * <h2>Mutation, and what it caught (2026-10-14)</h2>
	 *
	 * <ul>
	 *   <li>Giving "Sancie" or any other livery record its crimson back is caught by
	 *       {@link BodySlotLintTest}, not here, since a livery palette is free; giving
	 *       "Idris" {@code 43030} back is caught by both, here as a drop in the set
	 *       below.</li>
	 *   <li>Painting a second slot of "Idris" a complexion, say his torso, fails the
	 *       re-deal rule, because the exception names the skin-base slot and only it.
	 *       Deleting the {@code find == SKIN_BASE} test from {@code reDealOf} makes that
	 *       same edit pass the re-deal rule, which is what shows that test is what bounds
	 *       the exception; it is then this test's one-lift and one-skin-slot assertions
	 *       that go red, so the bound is held twice.</li>
	 *   <li>Painting "Idris"'s face {@code 4485}, a black in the skin hue band, fails the
	 *       re-deal rule: the colour put there must be one {@code isAFace} accepts, and
	 *       with a bare {@code isFlesh} in its place it would have been lifted.</li>
	 *   <li>Taking the exception out of {@code reDealOf} altogether fails the main
	 *       re-deal test on the eleven names.</li>
	 * </ul>
	 */
	@Test
	public void everyComplexionLiftIsTheFaceSlotAndNothingElse()
	{
		List<Record> all = shippedRecords();
		TreeSet<String> lifted = new TreeSet<>();
		TreeSet<String> hadACleanRotationAvailable = new TreeSet<>();
		TreeSet<Integer> complexions = new TreeSet<>();

		for (Record ours : all)
		{
			if (!ours.isOurs())
			{
				continue;
			}

			for (Record donor : all)
			{
				if (donor.isOurs()
					|| !Arrays.equals(donor.modelIds, ours.modelIds)
					|| !Arrays.equals(donor.recolorFind, ours.recolorFind))
				{
					continue;
				}

				Lift lift = reDealOf(ours.recolorReplace, donor.recolorReplace, ours.recolorFind);
				if (lift == null || lift.complexion == 0)
				{
					continue;
				}

				lifted.add(ours.name);
				assertEquals(ours.describe() + " lifts more than the one face slot",
					1, lift.complexion);

				if (cleanRotationsKeepingTheFaceOf(donor.recolorReplace, ours.recolorFind) > 0)
				{
					hadACleanRotationAvailable.add(ours.name);
				}

				short[] mine = shorts(ours.recolorReplace);
				short[] theirs = shorts(donor.recolorReplace);
				int skinSlots = 0;
				int rotationsThatWouldHaveDealtANonFace = 0;
				for (int i = 0; i < mine.length; i++)
				{
					if ((ours.recolorFind[i] & 0xFFFF) != BodySlots.SKIN_BASE)
					{
						continue;
					}

					skinSlots++;
					assertTrue(ours.describe() + " lifts its face slot onto " + mine[i]
							+ ", which is not a colour a face may be",
						BodySlots.isAFace(mine[i]));
					complexions.add(mine[i] & 0xFFFF);

					for (int deal = 1; deal < theirs.length; deal++)
					{
						short[] dealt = CitizenEcho.redeal(theirs, deal);
						if (!Arrays.equals(dealt, theirs) && !BodySlots.isAFace(dealt[i]))
						{
							rotationsThatWouldHaveDealtANonFace++;
						}
					}
				}

				assertEquals(ours.describe() + " has to have exactly one skin slot to lift",
					1, skinSlots);
				assertTrue(ours.describe() + " is marked as a complexion lift but no rotation "
						+ "of " + donor.describe() + " deals a refused colour onto its face",
					rotationsThatWouldHaveDealtANonFace > 0);
			}
		}

		// Eleven until 2026-10-15, when "Marlow" was re-based onto a whole copy of
		// "Charlie"'s kit, which has no skin slot, so there is no face slot left to lift.
		assertEquals("authored records carrying a complexion lift", new TreeSet<>(Arrays.asList(
			"Alwin", "Fahd", "Halima", "Idris", "Ilsa", "Nadir", "Osric", "Tarik",
			"Tobias", "Yusra")), lifted);

		// The split that keeps the javadoc above honest: four had a rotation that kept the
		// face (five until Marlow's re-base), and the other six are forced.
		assertEquals("complexion lifts that had a rotation that kept the face available instead",
			new TreeSet<>(Arrays.asList("Nadir", "Osric", "Tobias", "Yusra")),
			hadACleanRotationAvailable);

		// Not everyone the same: the ten are eight different complexions, by value. Nine
		// across eleven until "Marlow" was re-based (2026-10-15); his 4556 was the only
		// lifted face in that tone.
		assertEquals("distinct complexions across the ten lifted faces: " + complexions,
			8, complexions.size());
	}

	/**
	 * How many distinct rotations of {@code donor} leave a colour {@link BodySlots#isAFace}
	 * accepts on every {@link BodySlots#SKIN_BASE} slot, put the skin base on nothing else,
	 * and put nothing inside {@link CitizenEcho#isFlesh}'s gamut on the
	 * {@link BodySlots#LEGS_BASE} slot.
	 *
	 * <p>The same question {@link #cleanRotationsOf} asks, with the face added, and kept
	 * apart from it on purpose: {@link #everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse}
	 * pins its answer for the legs lifts, and a face clause there would change what that
	 * test means.
	 */
	private static int cleanRotationsKeepingTheFaceOf(int[] donor, int[] find)
	{
		short[] theirs = shorts(donor);
		TreeSet<String> seen = new TreeSet<>();
		int clean = 0;

		for (int deal = 1; deal < theirs.length; deal++)
		{
			short[] dealt = CitizenEcho.redeal(theirs, deal);
			if (Arrays.equals(dealt, theirs) || !seen.add(Arrays.toString(dealt)))
			{
				continue;
			}

			boolean ok = true;
			for (int i = 0; i < dealt.length && ok; i++)
			{
				int base = find[i] & 0xFFFF;
				ok = !((dealt[i] & 0xFFFF) == BodySlots.SKIN_BASE && base != BodySlots.SKIN_BASE)
					&& !(base == BodySlots.LEGS_BASE && CitizenEcho.isFlesh(dealt[i]))
					&& !(base == BodySlots.SKIN_BASE && !BodySlots.isAFace(dealt[i]));
			}

			if (ok)
			{
				clean++;
			}
		}

		return clean;
	}

	/**
	 * <b>The six legs lifts, and the honest reason each one is a lift rather than a
	 * different rotation.</b>
	 *
	 * <p>{@link BodySlotLintTest#noLegsSlotIsPaintedAColourFromTheFleshGamut} refuses any
	 * legs slot painted a colour inside {@link CitizenEcho#isFlesh}'s gamut. Seven of the
	 * thirty-three authored records inherited such a colour from their donor's rotation,
	 * so seven had to move — and the question this test answers is <b>what "move" was
	 * allowed to mean</b>. It is six now: "Berta" was re-based on 2026-10-14, for a
	 * reason that had nothing to do with her legs (her kit wore two heads), onto a kit
	 * whose rotation needs no lift at all, and what follows is about the six that
	 * remain.
	 *
	 * <h2>What a lift is allowed to be</h2>
	 *
	 * <p>Exactly one slot, it has to be the {@link BodySlots#LEGS_BASE} slot, the colour
	 * the rotation would have dealt there has to be inside the gamut, and the colour put
	 * there has to be outside it. Nothing else about the palette may move. That is
	 * asserted below record by record, which is what stops "a re-deal with a slot lifted"
	 * becoming a licence to hand-author a wardrobe.
	 *
	 * <h2>Why not simply pick a rotation that needed no lift</h2>
	 *
	 * <p>{@link #noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace} makes
	 * exactly that demand of the face-colour exception, and it is a fair demand to make
	 * of this one too. The answer is that it was available five times out of six and was
	 * taken none of them, for two different reasons, both counted below rather than
	 * asserted away:
	 *
	 * <ul>
	 *   <li><b>"Brother Edwy" had no clean rotation at all.</b> His donor, the "Assistant
	 *       Apothecary", carries {@link CitizenEcho#PLAYER_SKIN_BASE} on its cuff slot and
	 *       has no {@code find = 4550} slot to hold it, so every rotation moves the face
	 *       somewhere it may not go — and four of the five also deal a tan onto the legs.
	 *       He is forced twice over, which is why he is the one record in both sets.</li>
	 *   <li><b>"Tobias", "Marlow" and "Tarik" had one clean rotation each and it was
	 *       already taken.</b> The gardener palette admits exactly one, and Tobias and
	 *       Marlow are both built from it, so giving it to both would make them
	 *       pixel-identical. The Ali palette likewise admits exactly one, and "Fahd" is
	 *       already wearing it — in Al Kharid, the same city as Tarik, which is a twin
	 *       standing where somebody can see both halves. Trading a bare leg for a
	 *       duplicate is not a repair.</li>
	 *   <li><b>"Osric" and "Nessa" had a clean rotation and it was not taken.</b>
	 *       No twin would have resulted. The reason is scope and nothing grander: a
	 *       rotation repaints every slot in the record — the face, the hair, the tunic —
	 *       to fix the trousers, and these two ship today with faces and hair somebody
	 *       looked at. A lift changes the one slot that is wrong. This is the pass's
	 *       judgement rather than a rule, so it is written down as one. ("Berta" was a
	 *       third until she was re-based; see above.)</li>
	 * </ul>
	 *
	 * <p>"Marlow" is no longer a lift at all: on 2026-10-15 he was re-based onto a whole
	 * copy of "Charlie"'s kit with that palette rotated by four, which keeps the legs
	 * slot a brown, so Tobias is the one gardener left carrying the lift.
	 */
	@Test
	public void everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse()
	{
		List<Record> all = shippedRecords();
		TreeSet<String> lifted = new TreeSet<>();
		TreeSet<String> hadACleanRotationAvailable = new TreeSet<>();

		for (Record ours : all)
		{
			if (!ours.isOurs())
			{
				continue;
			}

			for (Record donor : all)
			{
				if (donor.isOurs()
					|| !Arrays.equals(donor.modelIds, ours.modelIds)
					|| !Arrays.equals(donor.recolorFind, ours.recolorFind))
				{
					continue;
				}

				Lift lift = reDealOf(ours.recolorReplace, donor.recolorReplace, ours.recolorFind);
				if (lift == null || lift.legs == 0)
				{
					continue;
				}

				lifted.add(ours.name);
				assertEquals(ours.describe() + " lifts more than the one slot the legs rule "
					+ "forces, which is hand-authoring rather than a re-deal", 1, lift.legs);

				if (cleanRotationsOf(donor.recolorReplace, ours.recolorFind) > 0)
				{
					hadACleanRotationAvailable.add(ours.name);
				}

				// The shape of the lift itself: the slot has to be the legs slot, and the
				// move has to be out of the gamut rather than merely to a different colour.
				short[] mine = shorts(ours.recolorReplace);
				short[] theirs = shorts(donor.recolorReplace);
				int rotationsThatWouldHaveDealtFleshOntoTheLegs = 0;
				for (int deal = 1; deal < theirs.length; deal++)
				{
					short[] dealt = CitizenEcho.redeal(theirs, deal);
					for (int i = 0; i < dealt.length; i++)
					{
						if (dealt[i] == mine[i]
							|| (ours.recolorFind[i] & 0xFFFF) != BodySlots.LEGS_BASE
							|| !CitizenEcho.isFlesh(dealt[i]))
						{
							continue;
						}

						rotationsThatWouldHaveDealtFleshOntoTheLegs++;
						assertFalse(ours.describe() + " lifts its legs slot onto " + mine[i]
								+ ", which is inside the gamut it was lifted out of",
							CitizenEcho.isFlesh(mine[i]));
					}
				}
				assertTrue(ours.describe() + " is marked as a legs lift but no rotation of "
						+ donor.describe() + " deals a flesh colour onto its legs slot",
					rotationsThatWouldHaveDealtFleshOntoTheLegs > 0);
			}
		}

		// Six until 2026-10-15, when "Marlow" was re-based off the gardener kit onto a
		// whole copy of "Charlie"'s, rotated by four, whose legs slot is not a tan.
		assertEquals("authored records carrying a legs lift", new TreeSet<>(Arrays.asList(
			"Brother Edwy", "Nessa", "Osric", "Tarik", "Tobias")), lifted);

		// The count that keeps the javadoc above honest. Four of the five could have been
		// re-rotated instead; the one that could not is the one that is also a face lift.
		assertEquals("legs lifts that had an untouched rotation available instead",
			new TreeSet<>(Arrays.asList("Nessa", "Osric", "Tarik", "Tobias")),
			hadACleanRotationAvailable);
	}

	/**
	 * The licence file's table has to be the dataset's table.
	 *
	 * <p>Region by region, count by count, name by name. This is the assertion the
	 * whole class exists for: {@code NOTICE} is the document a licensee reads, and
	 * nothing else in this build would notice it going stale.
	 *
	 * <p><b>A row's count is checked against more than its own name list.</b> It used
	 * to be checked against that alone, which left a hole one duplicate wide: a row
	 * reading {@code 10290   3   Ardougne monastery   Anselm, Brother Edwy, Brother
	 * Edwy} has a count of three and three names, so it passed, and the name
	 * comparison below is between sets, so the duplicate collapsed and matched the two
	 * records that actually ship. The disclosure would have overstated what this
	 * project added and nothing would have said so. Names within a row are now
	 * asserted distinct, and the row counts are asserted to sum to the thirty-three
	 * the prose above the table claims.
	 */
	@Test
	public void theNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		String notice = new String(
			Files.readAllBytes(new File("NOTICE").toPath()), StandardCharsets.UTF_8);

		assertTrue("NOTICE has to state the marker, or a reader cannot find these records",
			notice.contains("beginning \"" + MARKER + "\""));

		TreeMap<Integer, List<String>> declared = new TreeMap<>();
		int declaredTotal = 0;
		Matcher matcher = ROW.matcher(noticeItem(notice, "\n  8. ", "\n  9. "));
		while (matcher.find())
		{
			int region = Integer.parseInt(matcher.group(1));
			int count = Integer.parseInt(matcher.group(2));
			List<String> names = new ArrayList<>();
			for (String name : matcher.group(3).split(","))
			{
				String trimmed = name.trim().replaceAll("\\s+", " ");
				if (!trimmed.isEmpty())
				{
					names.add(trimmed);
				}
			}

			assertEquals("NOTICE row for region " + region + " names " + names.size()
				+ " citizen(s) but claims " + count, count, names.size());
			assertEquals("NOTICE row for region " + region + " lists a name twice, which "
					+ "makes its count larger than the number of records it names: " + names,
				names.size(), new TreeSet<>(names).size());
			assertFalse("region " + region + " is listed twice in NOTICE",
				declared.containsKey(region));
			declared.put(region, names);
			declaredTotal += count;
		}

		assertEquals("the parser has to find the whole table — a regex that matched "
				+ "nothing would pass while checking nothing", 12, declared.size());
		assertEquals("the row counts have to sum to the total NOTICE claims in prose",
			AUTHORED, declaredTotal);

		TreeMap<Integer, List<String>> actual = ourRecordsByRegion();
		assertEquals("the regions NOTICE lists have to be the regions that changed",
			actual.keySet(), declared.keySet());

		for (Integer region : actual.keySet())
		{
			assertEquals("citizens NOTICE lists for " + region,
				new TreeSet<>(declared.get(region)), new TreeSet<>(actual.get(region)));
		}
	}

	/**
	 * {@code NOTICE} item 12's table, checked the same way item 8's is.
	 *
	 * <p>Parsed out of the item's own slice of the file rather than out of the whole
	 * file, because {@link #ROW} matches both tables and a whole-file parse would put
	 * 34 rows in one map and check neither disclosure against anything.
	 */
	@Test
	public void theLiveryNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		String notice = new String(
			Files.readAllBytes(new File("NOTICE").toPath()), StandardCharsets.UTF_8);

		assertTrue("NOTICE has to state the livery marker, or a reader cannot find "
			+ "these records", notice.contains("beginning \"" + LIVERY_MARKER + "\""));

		TreeMap<Integer, List<String>> declared = new TreeMap<>();
		int declaredTotal = 0;
		Matcher matcher = ROW.matcher(noticeItem(notice, "\n 12. ", "\n 13. "));
		while (matcher.find())
		{
			int region = Integer.parseInt(matcher.group(1));
			int count = Integer.parseInt(matcher.group(2));
			List<String> names = new ArrayList<>();
			for (String name : matcher.group(3).split(","))
			{
				String trimmed = name.trim().replaceAll("\\s+", " ");
				if (!trimmed.isEmpty())
				{
					names.add(trimmed);
				}
			}

			assertEquals("NOTICE row for region " + region + " names " + names.size()
				+ " citizen(s) but claims " + count, count, names.size());
			assertEquals("NOTICE row for region " + region + " lists a name twice",
				names.size(), new TreeSet<>(names).size());
			assertFalse("region " + region + " is listed twice in NOTICE item 12",
				declared.containsKey(region));
			declared.put(region, names);
			declaredTotal += count;
		}

		assertEquals("the parser has to find the whole table — a regex that matched "
			+ "nothing would pass while checking nothing", 19, declared.size());
		assertEquals("the row counts have to sum to the total NOTICE claims in prose",
			LIVERIED, declaredTotal);

		TreeMap<Integer, List<String>> actual = liveriedRecordsByRegion();
		assertEquals("the regions NOTICE lists have to be the regions that changed",
			actual.keySet(), declared.keySet());

		for (Integer region : actual.keySet())
		{
			assertEquals("citizens NOTICE lists for " + region,
				new TreeSet<>(declared.get(region)), new TreeSet<>(actual.get(region)));
		}
	}

	/**
	 * <b>The rule the livery pass rests on</b>, and it is not item 8's rule.
	 *
	 * <p>Each of the 127 wears a {@code modelIds} array and a {@code modelRecolorFind}
	 * array copied whole out of a record that predates it — that is what kept the
	 * distinct-model-id figure at 324 (328 since the set pieces), and it is shared with
	 * item 8. What is different
	 * is the third array: item 8 rotates the donor's, and these author one. So the
	 * check that {@code everyAuthoredKitIsAWholeCopyOfAShippedKitWithThePaletteReDealt}
	 * makes about the palette cannot be made here, and the two claims that can be are
	 * made instead:
	 *
	 * <ul>
	 *   <li>the kit is somebody else's, whole — no hand-assembled arrays, no new ids;
	 *   <li>the palette is <i>not</i> the donor's, so the figure is not its donor
	 *       standing somewhere else.
	 * </ul>
	 */
	@Test
	public void everyLiveriedRecordWearsAShippedKitAndAPaletteOfItsOwn()
	{
		List<Record> all = shippedRecords();
		List<String> noDonor = new ArrayList<>();
		List<String> notRepainted = new ArrayList<>();
		int checked = 0;

		for (Record ours : all)
		{
			if (!ours.isLiveried())
			{
				continue;
			}

			checked++;
			boolean donorFound = false;
			boolean repainted = true;

			for (Record candidate : all)
			{
				if (candidate.isLiveried()
					|| !Arrays.equals(candidate.modelIds, ours.modelIds)
					|| !Arrays.equals(candidate.recolorFind, ours.recolorFind))
				{
					continue;
				}

				donorFound = true;
				if (Arrays.equals(candidate.recolorReplace, ours.recolorReplace))
				{
					repainted = false;
				}
			}

			if (!donorFound)
			{
				noDonor.add(ours.describe() + " wears modelIds/modelRecolorFind that "
					+ "appear in no record predating the livery pass");
			}
			else if (!repainted)
			{
				notRepainted.add(ours.describe() + " wears its donor's palette unchanged, "
					+ "so it is its donor standing somewhere else");
			}
		}

		assertTrue("liveried record(s) with no donor: " + noDonor, noDonor.isEmpty());
		assertTrue("liveried record(s) that were never repainted: " + notRepainted,
			notRepainted.isEmpty());
		assertEquals("liveried records the rule was asked about", LIVERIED, checked);
	}

	/**
	 * Every liveried record refuses the derivation, and nothing else does.
	 *
	 * <p>The flag is the reason the {@code Crowded} density did not move when the
	 * roster nearly doubled — see {@code EntityRecord.noEcho}. It is asserted from both
	 * ends because either alone is satisfiable by accident: a record that forgot the
	 * flag would seed "Passer-by" figures wearing a city's colours dealt onto the wrong
	 * slots, and a record that acquired it by a stray paste would silently stop seeding
	 * ones a reviewer had already looked at.
	 */
	@Test
	public void theLiveriedRecordsAreExactlyTheOnesThatRefuseToSeedAnEcho()
	{
		TreeSet<String> refuse = new TreeSet<>();
		TreeSet<String> liveried = new TreeSet<>();
		TreeSet<String> setPieces = new TreeSet<>();
		TreeSet<String> strays = new TreeSet<>();
		TreeSet<String> market = new TreeSet<>();
		TreeSet<String> townsfolk = new TreeSet<>();
		TreeSet<String> reworked = new TreeSet<>();

		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<EntityDefinition> entities = new ArrayList<>();
		for (int regionId : ShippedRegions.ids())
		{
			entities.addAll(loader.loadRegion(regionId).getEntities());
		}
		// 311 until the Falador set pieces (NOTICE item 14) added 25 citizens and 2 props;
		// 338 until Varrock's added 14 more citizens; 352 until Draynor's added 12 more;
		// 364 until the four other water queues added 24 more; 388 until Ardougne's
		// market square added 20 more (issue #8); 408 until the town strays (NOTICE
		// item 20) added 50 more.
		// 458 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		// 547 until 2026-12-30 added 96 nostalgia figures and 101 townsfolk (items 21 and 22).
		// 744 until later that day Draynor was reworked (item 23): 20 records out, 25 in.
		assertEquals("the whole shipped roster", 749, entities.size());

		for (EntityDefinition entity : entities)
		{
			String label = entity.label() + " in " + entity.getRegionId() + ".json";
			if (entity.isNoEcho())
			{
				refuse.add(label);
			}
			if (entity.getUuid().toString().startsWith(LIVERY_MARKER))
			{
				liveried.add(label);
			}
			if (entity.getUuid().toString().startsWith(SET_PIECE_MARKER))
			{
				setPieces.add(label);
			}
			if (entity.getUuid().toString().startsWith(STRAY_MARKER))
			{
				strays.add(label);
			}
			if (entity.getUuid().toString().startsWith(MARKET_MARKER))
			{
				market.add(label);
			}
			if (entity.getUuid().toString().startsWith(TOWNSFOLK_MARKER))
			{
				townsfolk.add(label);
			}
			if (entity.getUuid().toString().startsWith(REWORK_MARKER))
			{
				reworked.add(label);
			}
		}

		// The set pieces carry the flag too (NOTICE item 14), so "exactly the liveried
		// ones" became "exactly the liveried ones and the set pieces". Each is held to
		// its own count first, so a flag moving from one group to the other still fails.
		assertEquals("liveried records", LIVERIED, liveried.size());
		assertEquals("set-piece records", SET_PIECES, setPieces.size());
		// And the strays (NOTICE item 20, 2026-12-06): an echo of a dog is a second dog
		// with a human's name, so they refuse to seed one too.
		assertEquals("stray records", STRAYS, strays.size());
		TreeSet<String> expected = new TreeSet<>(liveried);
		expected.addAll(setPieces);
		expected.addAll(strays);
		// And the markets (NOTICE item 21, 2026-12-28), which are opt-in like the cameos.
		assertEquals("market records", MARKET, market.size());
		expected.addAll(market);
		// And the everyday townsfolk (NOTICE item 22, 2026-12-30), whose streets were filled
		// by hand to the object cap's margin.
		assertEquals("townsfolk records", TOWNSFOLK, townsfolk.size());
		expected.addAll(townsfolk);
		// And item 23's, half of them animals and penguins, which are no source for an echo.
		assertEquals("reworked records", REWORKED, reworked.size());
		expected.addAll(reworked);
		assertEquals("records carrying \"noEcho\": true",
			LIVERIED + SET_PIECES + STRAYS + MARKET + TOWNSFOLK + REWORKED, refuse.size());
		assertEquals("and they are exactly the liveried ones, the set pieces, the strays, the "
				+ "nostalgia figures, the townsfolk and item 23's",
			expected, refuse);
	}

	/**
	 * @param startsWith the first characters of the NOTICE item wanted
	 * @param endsWith   the first characters of whatever follows it
	 * @return that item's own text, so a table parse cannot wander into a neighbour's
	 */
	private static String noticeItem(String notice, String startsWith, String endsWith)
	{
		int from = notice.indexOf(startsWith);
		assertTrue("NOTICE has no item starting " + startsWith.trim(), from >= 0);
		int to = notice.indexOf(endsWith, from + startsWith.length());
		assertTrue("NOTICE item starting " + startsWith.trim() + " is not followed by "
			+ endsWith.trim(), to > from);
		return notice.substring(from, to);
	}

	/**
	 * <b>No record this project authored is another record's exact twin.</b>
	 *
	 * <p>The re-deal rule above compares an authored record with its upstream donor and
	 * nothing else, so two authored records that copy the same donor can land on the
	 * same rotation and nothing notices. "Corliss" in Draynor did: until 2026-10-15 he
	 * wore Craftsman Jim's kit with exactly "Dunstan"'s palette in Falador, kit, find
	 * and replace all byte for byte, and a rotation of "Odell"'s three tiles from him.
	 * He now wears "Eugene"'s kit. This holds every kit-built citizen of {@code add1},
	 * {@code add2}, {@code add3} and {@code add4} to it, against every citizen in the dataset; the
	 * twins upstream shipped among its own records (the "Gardener" and "Mike", the three
	 * "Ali"s) are theirs and are not asked about.
	 *
	 * <p>Mutation (2026-10-15): giving "Corliss" Craftsman Jim's kit and "Dunstan"'s
	 * palette back turned this red, naming the pair. Mutation (2026-12-06), once the town
	 * strays ({@code add4}) were asked too: giving the cat "Dozy" (10548) the coat of the
	 * cat "Sooty" (10290) turned it red, naming them.
	 */
	@Test
	public void noRecordThisProjectAuthoredIsAnExactTwinOfAnother()
	{
		Map<String, String> byLook = new TreeMap<>();
		for (Record record : shippedRecords())
		{
			if ("citizenRoster".equals(record.rosterKey) && record.modelIds.length > 0)
			{
				String look = Arrays.toString(record.modelIds) + Arrays.toString(record.recolorFind)
					+ Arrays.toString(record.recolorReplace);
				byLook.merge(look, record.describe(), (a, b) -> a + " and " + b);
			}
		}

		TreeSet<String> twins = new TreeSet<>();
		int asked = 0;
		for (Record record : shippedRecords())
		{
			if (!"citizenRoster".equals(record.rosterKey) || record.modelIds.length == 0
				|| !(record.isOurs() || record.isLiveried() || record.isSetPiece()
					|| record.isStray() || record.uuid.startsWith(REWORK_MARKER)))
			{
				continue;
			}
			asked++;
			String look = Arrays.toString(record.modelIds) + Arrays.toString(record.recolorFind)
				+ Arrays.toString(record.recolorReplace);
			if (byLook.get(look).contains(" and "))
			{
				twins.add(byLook.get(look));
			}
		}

		assertTrue("authored records wearing exactly another record's kit and palette: "
			+ twins, twins.isEmpty());
		// 224 until Ardougne's market square added 20 kit-built citizens (issue #8); 244
		// until the town strays (NOTICE item 20) added 50 animals built from model ids.
		// 294 until 2026-12-30 took 20 out of Draynor and brought item 23's 25.
		assertEquals("kit-built citizens this project authored", 299, asked);
	}

	private static TreeMap<Integer, List<String>> liveriedRecordsByRegion()
	{
		TreeMap<Integer, List<String>> ours = new TreeMap<>();
		for (Record record : shippedRecords())
		{
			if (record.isLiveried())
			{
				ours.computeIfAbsent(record.fileRegionId, k -> new ArrayList<>())
					.add(record.name);
			}
		}
		return ours;
	}

	/** {@code add3NNNN-xxxx-4xxx-[89ab]xxx-xxxxxxxxxxxx}, as the add1 and add2 uuids are shaped. */
	private static final Pattern SET_PIECE_UUID = Pattern.compile(
		"add3\\d{4}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

	/**
	 * The set-piece batch is counted, and its uuids are well formed.
	 *
	 * <p>The scaffolding shipped this vacuous, with {@link #SET_PIECES} at zero; the
	 * Falador commit made the loop real, with 27 records in it. The two counts fail the
	 * moment a record is added without the pins being moved, the uuid-shape control at
	 * the end proves the pattern is not a pattern that matches anything, and
	 * {@link #aSetPieceRecordIsHeldToTheRules} proves the rules fire against a fixture.
	 * Each content commit moves {@link #SET_PIECE_CITIZENS} and
	 * {@link #SET_PIECE_SCENERY} and says why beside them.
	 *
	 * <p>The shape is {@code add3NNNN-xxxx-4xxx-yxxx-xxxxxxxxxxxx}: lowercase, a four
	 * decimal digit counter and a version-4 shape like the {@code add1} and {@code add2}
	 * uuids, with no two counters alike.
	 */
	@Test
	public void theSetPieceBatchIsCountedAndItsUuidsAreWellFormed()
	{
		int citizens = 0;
		int scenery = 0;
		TreeSet<String> uuids = new TreeSet<>();
		TreeSet<String> counters = new TreeSet<>();
		List<String> malformed = new ArrayList<>();

		for (Record record : shippedRecords())
		{
			if (!record.isSetPiece())
			{
				continue;
			}

			if ("citizenRoster".equals(record.rosterKey))
			{
				citizens++;
			}
			else
			{
				scenery++;
			}
			if (!SET_PIECE_UUID.matcher(record.uuid).matches())
			{
				malformed.add(record.describe() + " has uuid " + record.uuid);
			}
			assertTrue("uuid " + record.uuid + " appears twice", uuids.add(record.uuid));
			assertTrue("uuid counter " + record.uuid.substring(0, 8) + " appears twice",
				counters.add(record.uuid.substring(0, 8)));
		}

		assertTrue("set-piece uuids that are not add3NNNN-xxxx-4xxx-[89ab]xxx-xxxxxxxxxxxx: "
			+ malformed, malformed.isEmpty());
		assertEquals("set-piece records in citizenRoster", SET_PIECE_CITIZENS, citizens);
		assertEquals("set-piece records in sceneryRoster", SET_PIECE_SCENERY, scenery);

		// The shape check itself, against uuids it must accept and refuse, so a pattern
		// that matched everything (or nothing) cannot make the loop above pass.
		assertTrue(SET_PIECE_UUID.matcher("add30001-1a2b-4c3d-8e4f-0123456789ab").matches());
		assertFalse("not version 4", SET_PIECE_UUID.matcher(
			"add30001-1a2b-1c3d-8e4f-0123456789ab").matches());
		assertFalse("variant out of range", SET_PIECE_UUID.matcher(
			"add30001-1a2b-4c3d-ce4f-0123456789ab").matches());
		assertFalse("counter is not four digits", SET_PIECE_UUID.matcher(
			"add3001-1a2b-4c3d-8e4f-0123456789ab").matches());
		assertFalse("upper case", SET_PIECE_UUID.matcher(
			"add30001-1A2B-4c3d-8e4f-0123456789ab").matches());
		assertFalse("another pass's marker", SET_PIECE_UUID.matcher(
			"add20001-1a2b-4c3d-8e4f-0123456789ab").matches());
	}

	/**
	 * The rules a set-piece record is held to, applied to the shipped data.
	 *
	 * <p>Citizens or scenery and nothing else, never a cameo, never dressed from one of
	 * Draynor's interactive quest NPCs, and {@code "noEcho": true}. The rules are
	 * {@link #setPieceOffences}; {@link #aSetPieceRecordIsHeldToTheRules} proves they can
	 * fail. The sample guard at the end is the count and not "at least one", so a record
	 * that slipped past the loop (see
	 * {@link #theSetPieceBatchIsCountedAndItsUuidsAreWellFormed}) shows up as a number.
	 */
	@Test
	public void everySetPieceRecordObeysTheSetPieceRules()
	{
		List<Record> setPieces = new ArrayList<>();
		for (Record record : shippedRecords())
		{
			if (record.isSetPiece())
			{
				setPieces.add(record);
			}
		}

		List<String> offences = setPieceOffences(setPieces);
		assertTrue("set-piece records that break the rules: " + offences, offences.isEmpty());
		assertEquals("every set-piece record has to have been put through the rules",
			SET_PIECES, setPieces.size());
	}

	/**
	 * The rules, as a function over any records, so the code that judges the shipped
	 * data can also be pointed at a fixture.
	 *
	 * @return one sentence per offence; empty if every record is fine
	 */
	private static List<String> setPieceOffences(List<Record> records)
	{
		List<String> offences = new ArrayList<>();
		for (Record record : records)
		{
			EntityType type = EntityType.fromName(record.entityType);
			if (type == null)
			{
				offences.add(record.describe() + " has no recognised entityType: "
					+ record.entityType);
			}
			else if ("citizenRoster".equals(record.rosterKey) && !type.isCitizen())
			{
				offences.add(record.describe() + " is in citizenRoster and is " + type);
			}
			else if ("sceneryRoster".equals(record.rosterKey) && type != EntityType.Scenery)
			{
				offences.add(record.describe() + " is in sceneryRoster and is " + type);
			}

			if (record.cameo)
			{
				offences.add(record.describe() + " is flagged as a cameo");
			}
			if (QUEST_NPC_IDS.contains(record.npcAppearanceId))
			{
				offences.add(record.describe() + " is dressed from interactive quest NPC "
					+ record.npcAppearanceId);
			}
			if (!record.noEcho)
			{
				offences.add(record.describe() + " does not carry \"noEcho\": true");
			}
		}
		return offences;
	}

	/**
	 * <b>The rules are proved by breaking them.</b> A fixture that obeys every rule is
	 * clean; each rule is then broken on its own and has to produce exactly one offence;
	 * and every one of the 28 quest NPC ids has to be refused.
	 *
	 * <p>Mutations run against this test when it was written (2026-10-14), each red:
	 * emptying {@link #QUEST_NPC_IDS} fails the 28-id loop; dropping one id from a
	 * character's group fails the loop on that id and the pinned size; deleting the
	 * {@code cameo} check fails the cameo case; making the roster/type comparison accept
	 * anything fails both roster cases; deleting the {@code noEcho} check fails the
	 * noEcho case.
	 */
	@Test
	public void aSetPieceRecordIsHeldToTheRules()
	{
		assertTrue("records that obey the rules are clean",
			setPieceOffences(Arrays.asList(
				fixture("citizenRoster", "StrollingCitizen", false, true, 0),
				fixture("citizenRoster", "StationaryCitizen", false, true, 1234),
				fixture("sceneryRoster", "Scenery", false, true, 0))).isEmpty());

		assertEquals("a cameo", 1, setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "StationaryCitizen", true, true, 0))).size());
		assertEquals("no noEcho", 1, setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "StationaryCitizen", false, false, 0))).size());
		assertEquals("a citizen type in the scenery roster", 1, setPieceOffences(Arrays.asList(
			fixture("sceneryRoster", "StationaryCitizen", false, true, 0))).size());
		assertEquals("scenery in the citizen roster", 1, setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "Scenery", false, true, 0))).size());
		assertEquals("an entity type that does not exist", 1, setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "Bystander", false, true, 0))).size());

		int refused = 0;
		for (Map.Entry<String, int[]> npc : QUEST_NPCS.entrySet())
		{
			for (int id : npc.getValue())
			{
				List<String> offences = setPieceOffences(Arrays.asList(
					fixture("citizenRoster", "StationaryCitizen", false, true, id)));
				assertEquals(npc.getKey() + " (" + id
					+ ") is a real quest NPC and has to be refused", 1, offences.size());
				refused++;
			}
		}
		assertEquals("quest NPC ids on the deny list", 28, refused);
		assertEquals("and as a set, none listed twice", 28, QUEST_NPC_IDS.size());
		assertEquals("characters on it", 14, QUEST_NPCS.size());

		// The list is a set of ids, not a range: the neighbours of a denied id are fine.
		assertTrue(setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "StationaryCitizen", false, true, 3478))).isEmpty());
		assertTrue(setPieceOffences(Arrays.asList(
			fixture("citizenRoster", "StationaryCitizen", false, true, 3483))).isEmpty());
	}

	private static Record fixture(String roster, String entityType, boolean cameo,
		boolean noEcho, int npcAppearanceId)
	{
		return new Record(11828, roster, "add30001-1a2b-4c3d-8e4f-0123456789ab", "Fixture",
			new int[0], new int[0], new int[0], entityType, cameo, noEcho, npcAppearanceId);
	}

	/**
	 * {@code NOTICE} item 14's table, checked the way items 8 and 12 are: region, count
	 * and name against the shipped data. A scenery record has no name, so it is listed by
	 * its uuid counter ({@code add30012}). The scaffolding shipped the table empty, when
	 * this proved only that the item existed and agreed with zero; it has checked rows
	 * since the Falador commit filled the first one.
	 */
	@Test
	public void theSetPieceNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		String notice = new String(
			Files.readAllBytes(new File("NOTICE").toPath()), StandardCharsets.UTF_8);

		assertTrue("NOTICE has to state the set-piece marker, or a reader cannot find "
			+ "these records", notice.contains("beginning \"" + SET_PIECE_MARKER + "\""));
		assertTrue("and the grep line that finds them",
			notice.contains("grep '\"uuid\": \"" + SET_PIECE_MARKER + "'"));

		// Item 14 ran to the closing "BSD-2 permits" line until item 15 (Walt's rename)
		// was added after it; it ends where item 15 begins now, so a table row in item 15
		// could never be read as one of the set pieces'.
		TreeMap<Integer, List<String>> declared =
			noticeTable(noticeItem(notice, "\n 14. ", "\n 15. "), "14", SET_PIECES);

		TreeMap<Integer, List<String>> actual = new TreeMap<>();
		for (Record record : shippedRecords())
		{
			if (record.isSetPiece())
			{
				actual.computeIfAbsent(record.fileRegionId, k -> new ArrayList<>())
					.add(record.tableLabel());
			}
		}
		assertNoticeTableIs(declared, actual);
	}

	/**
	 * Reads one NOTICE item's "region count names" table, checking each row's count
	 * against the names on it and the rows' sum against {@code total}.
	 */
	private static TreeMap<Integer, List<String>> noticeTable(String item, String itemNumber,
		int total)
	{
		TreeMap<Integer, List<String>> declared = new TreeMap<>();
		int declaredTotal = 0;
		Matcher matcher = ROW.matcher(item);
		while (matcher.find())
		{
			int region = Integer.parseInt(matcher.group(1));
			int count = Integer.parseInt(matcher.group(2));
			List<String> names = new ArrayList<>();
			for (String name : matcher.group(3).split(","))
			{
				String trimmed = name.trim().replaceAll("\\s+", " ");
				if (!trimmed.isEmpty())
				{
					names.add(trimmed);
				}
			}

			assertEquals("NOTICE row for region " + region + " names " + names.size()
				+ " record(s) but claims " + count, count, names.size());
			assertEquals("NOTICE row for region " + region + " lists a name twice",
				names.size(), new TreeSet<>(names).size());
			assertFalse("region " + region + " is listed twice in NOTICE item " + itemNumber,
				declared.containsKey(region));
			declared.put(region, names);
			declaredTotal += count;
		}

		assertEquals("the row counts of NOTICE item " + itemNumber
			+ " have to sum to the total it claims", total, declaredTotal);
		return declared;
	}

	private static void assertNoticeTableIs(TreeMap<Integer, List<String>> declared,
		TreeMap<Integer, List<String>> actual)
	{
		assertEquals("the regions NOTICE lists have to be the regions that changed",
			actual.keySet(), declared.keySet());
		for (Integer region : actual.keySet())
		{
			assertEquals("records NOTICE lists for " + region,
				new TreeSet<>(declared.get(region)), new TreeSet<>(actual.get(region)));
		}
	}

	/** {@code NOTICE} item 21's table against the nostalgia records, and the shape of their uuids. */
	@Test
	public void theMarketNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		assertNoticeItemListsItsRecords("21", "\n 21. ", "\n 22. ", MARKET_MARKER, MARKET);
	}

	/**
	 * {@code NOTICE} item 22's table against the townsfolk of 2026-12-30, the same way.
	 *
	 * <p>Mutations (2026-12-30), each red here: "Aldith" cut from the table, and
	 * {@code "noEcho"} turned off on one figure in {@code 10291.json}.
	 */
	@Test
	public void theTownsfolkNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		assertNoticeItemListsItsRecords("22", "\n 22. ", "\n 23. ", TOWNSFOLK_MARKER, TOWNSFOLK);
	}

	/**
	 * And item 23's: Draynor reworked, and the twelve new figures of the same day.
	 *
	 * <p>Mutations (2026-12-30), each red here: "Tree spirit" misspelt in the table, and
	 * {@code "noEcho"} turned off on that figure.
	 */
	@Test
	public void theReworkNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		assertNoticeItemListsItsRecords("23", "\n 23. ", "\nBSD-2 permits", REWORK_MARKER, REWORKED);
	}

	private static void assertNoticeItemListsItsRecords(String item, String from, String to,
		String marker, int count) throws IOException
	{
		String notice = new String(
			Files.readAllBytes(new File("NOTICE").toPath()), StandardCharsets.UTF_8);
		TreeMap<Integer, List<String>> declared =
			noticeTable(noticeItem(notice, from, to), item, count);

		TreeMap<Integer, List<String>> actual = new TreeMap<>();
		TreeSet<String> counters = new TreeSet<>();
		for (Record record : shippedRecords())
		{
			if (!record.uuid.startsWith(marker))
			{
				continue;
			}
			assertTrue(record.describe() + " has a malformed uuid", record.uuid.matches(
				marker + "\\d{4}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"));
			assertTrue(record.describe() + " reuses a counter", counters.add(record.uuid.substring(0, 8)));
			assertEquals(record.describe(), new ArrayList<>(),
				setPieceOffences(Arrays.asList(record)));
			actual.computeIfAbsent(record.fileRegionId, k -> new ArrayList<>()).add(record.tableLabel());
		}
		assertNoticeTableIs(declared, actual);
	}

	/** {@code add4NNNN-xxxx-4xxx-[89ab]xxx-xxxxxxxxxxxx}, shaped as the other three passes'. */
	private static final Pattern STRAY_UUID = Pattern.compile(
		"add4\\d{4}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

	/**
	 * <b>The town strays are counted, well formed and held to the record rules.</b>
	 * Every {@code add4} record is in {@code citizenRoster}, its uuid is
	 * {@code add4NNNN-xxxx-4xxx-[89ab]xxx-xxxxxxxxxxxx} with no counter twice, and it obeys
	 * {@link #setPieceOffences}: a citizen type, never a cameo, never a Draynor quest NPC,
	 * and {@code "noEcho": true}. Those rules are proved to fire by
	 * {@link #aSetPieceRecordIsHeldToTheRules}; the shape is proved here against uuids it
	 * must accept and refuse.
	 *
	 * <p>Mutation (2026-12-06): dropping {@code "noEcho"} from "Gristle" (12342) turned
	 * this red, naming him.
	 */
	@Test
	public void theStraysAreCountedWellFormedAndHeldToTheRecordRules()
	{
		List<Record> strays = new ArrayList<>();
		TreeSet<String> counters = new TreeSet<>();
		List<String> malformed = new ArrayList<>();
		for (Record record : shippedRecords())
		{
			if (!record.isStray())
			{
				continue;
			}
			strays.add(record);
			assertEquals(record.describe() + " has to be a citizen", "citizenRoster",
				record.rosterKey);
			if (!STRAY_UUID.matcher(record.uuid).matches())
			{
				malformed.add(record.describe() + " has uuid " + record.uuid);
			}
			assertTrue("uuid counter " + record.uuid.substring(0, 8) + " appears twice",
				counters.add(record.uuid.substring(0, 8)));
		}

		assertTrue("stray uuids that are not add4NNNN-xxxx-4xxx-[89ab]xxx-xxxxxxxxxxxx: "
			+ malformed, malformed.isEmpty());
		List<String> offences = setPieceOffences(strays);
		assertTrue("strays that break the record rules: " + offences, offences.isEmpty());
		assertEquals("every stray has to have been put through the rules", STRAYS, strays.size());

		assertTrue(STRAY_UUID.matcher("add40001-1a2b-4c3d-8e4f-0123456789ab").matches());
		assertFalse("not version 4", STRAY_UUID.matcher(
			"add40001-1a2b-1c3d-8e4f-0123456789ab").matches());
		assertFalse("variant out of range", STRAY_UUID.matcher(
			"add40001-1a2b-4c3d-ce4f-0123456789ab").matches());
		assertFalse("counter is not four digits", STRAY_UUID.matcher(
			"add4001-1a2b-4c3d-8e4f-0123456789ab").matches());
		assertFalse("upper case", STRAY_UUID.matcher(
			"add40001-1A2B-4c3d-8e4f-0123456789ab").matches());
		assertFalse("the set pieces' marker", STRAY_UUID.matcher(
			"add30001-1a2b-4c3d-8e4f-0123456789ab").matches());
	}

	/**
	 * {@code NOTICE} item 20's table, checked as item 14's is: region, count and name
	 * against the shipped {@code add4} records. Item 20 is the last item, so it ends at
	 * the "BSD-2 permits" line that closes the list.
	 */
	@Test
	public void theStrayNoticeTableMatchesWhatWasActuallyAdded() throws IOException
	{
		String notice = new String(
			Files.readAllBytes(new File("NOTICE").toPath()), StandardCharsets.UTF_8);

		assertTrue("NOTICE has to state the strays' marker, or a reader cannot find them",
			notice.contains("beginning \"" + STRAY_MARKER + "\""));
		assertTrue("and the grep line that finds them",
			notice.contains("grep '\"uuid\": \"" + STRAY_MARKER + "'"));

		TreeMap<Integer, List<String>> declared =
			noticeTable(noticeItem(notice, "\n 20. ", "\n 21. "), "20", STRAYS);

		TreeMap<Integer, List<String>> actual = new TreeMap<>();
		for (Record record : shippedRecords())
		{
			if (record.isStray())
			{
				actual.computeIfAbsent(record.fileRegionId, k -> new ArrayList<>())
					.add(record.tableLabel());
			}
		}
		assertNoticeTableIs(declared, actual);
	}

	/**
	 * @return whether {@code candidate} is {@code donor}'s palette dealt round by a
	 * rotation that actually changes it — which excludes the identity, and excludes a
	 * rotation that lands back on the palette it started from because every colour in
	 * it is the same
	 *
	 * <p><b>This used to ask {@link CitizenEcho#distinctDeals} for the rotations, and
	 * it deliberately does not any more.</b> Sharing that method made the authoring
	 * rule and the derivation rule the same rule by construction, which read as a
	 * strength right up until the derivation acquired a rule the authoring does not
	 * have: {@code distinctDeals} now refuses any rotation that would move a colour
	 * across the flesh boundary (see
	 * {@link CitizenEcho#keepsEachColourOnItsOwnSideOfTheSkin}), and 33 of the
	 * authored top-up records were hand-rotated by exactly such a rotation, so every
	 * one of them failed this test the moment the flesh rule landed.
	 *
	 * <p>They are not twins of their donors, which is the only thing this test claims,
	 * so the answer is to state the claim in its own terms rather than to borrow one
	 * that has grown a second meaning. The rotation is still {@link CitizenEcho#redeal}
	 * — the same operation, on the same arrays — and "distinct" is still the same
	 * exclusion. What is dropped is the flesh rule, which is a rule about <b>what this
	 * plugin may derive</b> and not about what a human may author: a Demon Butler with
	 * a red face and a shrouded figure with a white one are content decisions, and no
	 * test gets a vote on them.
	 *
	 * <p><b>That said, this is a finding and not a formality.</b> The hand-rotated
	 * palettes cross the boundary for the same reason a derived one would, and some of
	 * them therefore land a garment colour on a face, or a skin tone on a garment, on a
	 * citizen who ships at every density rather than only at {@code CROWDED}.
	 * <b>24 of the 33</b> are rotations the flesh rule would refuse — not all 33, which
	 * is what this paragraph claimed until the 2026-08-30 pass. The other nine happen to
	 * be class-preserving rotations and would have passed the coupled form unchanged,
	 * which matters because <b>"Wynn" in Catherby was one of the nine</b> and was the
	 * worst record in the set: he wore {@link CitizenEcho#PLAYER_SKIN_BASE} on
	 * {@code find = 25238}, the legs base, so his trousers were painted the exact colour
	 * the game paints faces. Neither form of this assertion could ever have caught him,
	 * because both ask whether a palette <i>is</i> a rotation and he is one.
	 *
	 * <p>The photographs the top-up shipped are worth naming rather than summarising.
	 * The Varrock "Gardener" is authored {@code [3507, 16026, 37394, 5572]} against the
	 * {@code find} slots {@code [4550, 8741, 25238, 123]} — a tan face, a dark
	 * yellow-green tunic, dark blue legs. "Tobias" in Falador is that palette rotated by
	 * two: a <b>very dark blue face</b>, and mid tan on <i>both</i> the torso and the
	 * legs. "Marlow" in Draynor is rotated by one: a <b>dark yellow-green face</b>, a
	 * dark blue torso and mid tan legs. So it is not only that one wears the green on
	 * his face and the other the blue — each of them also wears a complexion where a
	 * garment goes, which is the half of the fault the reader is actually looking at in
	 * the photograph.
	 *
	 * <p>Six records were worse still and were repaletted on 2026-08-30 — see
	 * {@link BodySlotLintTest} for the rule that now holds them and
	 * {@link #noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace} for why a
	 * different rotation was not available.
	 *
	 * <p><b>Tobias and Marlow were left out of that pass and should not have been.</b>
	 * The reasoning written here was that they wear flesh-<i>class</i> tans rather than
	 * the face colour itself, so no categorical rule reached them and repaletting them
	 * would be a taste judgement. That was defensible in the abstract and was falsified
	 * by observation on 2026-08-31: the owner, playing at {@code FULL}, reported figures
	 * that still looked like they had no trousers. Marlow's {@code 5572} decodes to
	 * hue 5, saturation 3, lightness 68 against the skin base's hue 4, saturation 3,
	 * lightness 70 — one hue rung and two lightness rungs from the colour the client
	 * paints a face. It is not a tan near skin; on a pair of legs it is skin.
	 *
	 * <p>The categorical rule that does reach them exists and is
	 * {@link BodySlotLintTest#noLegsSlotIsPaintedAColourFromTheFleshGamut}: a legs slot
	 * may not be painted a flesh-gamut colour at all. Both are now legs lifts — see
	 * {@link #everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse} — and their
	 * faces, which this paragraph describes correctly and which nothing in this pass
	 * touched, are still what they were.
	 */
	private static boolean isADistinctReDealOf(int[] candidate, int[] donor)
	{
		if (candidate.length != donor.length || donor.length < 2)
		{
			return false;
		}

		short[] mine = shorts(candidate);
		short[] theirs = shorts(donor);
		for (int deal = 1; deal < theirs.length; deal++)
		{
			short[] dealt = CitizenEcho.redeal(theirs, deal);
			if (!Arrays.equals(dealt, theirs) && Arrays.equals(dealt, mine))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * How much of {@code candidate} is not simply {@code donor}'s palette dealt round.
	 *
	 * @return {@code null} if {@code candidate} is not a distinct rotation of
	 * {@code donor} at all; otherwise the rotation with the fewest lifted slots, counted
	 * by <i>which</i> of the four permitted exceptions each one is
	 *
	 * <p><b>Four exceptions, all deliberately narrow, and counted apart.</b> A slot may
	 * not differ from the rotation for any reason a reader has to take on trust — only
	 * for one of these, and only ever <i>away</i> from the thing that is refused:
	 *
	 * <ul>
	 *   <li><b>A face lift.</b> The rotation would land
	 *       {@link CitizenEcho#PLAYER_SKIN_BASE} on a {@code find} the donor did not aim
	 *       at skin, and the candidate paints something that is not the face colour —
	 *       and, on the {@link BodySlots#SINGLE_COLOUR_HEAD_HAT_BASE} slot, not any
	 *       other complexion either, because a hat in skin on that head is a second
	 *       face (2026-10-15). Six records, 2026-08-30, and
	 *       {@link #noRotationOfThoseSixDonorsCouldHaveHeldTheFaceColourInPlace} proves
	 *       each was forced.</li>
	 *   <li><b>A legs lift.</b> The rotation would land a colour inside
	 *       {@link CitizenEcho#isFlesh}'s gamut on the {@link BodySlots#LEGS_BASE} slot,
	 *       and the candidate paints something outside it. Seven records, 2026-08-31 (six since
	 *       "Berta" was re-based, 2026-10-14), and
	 *       {@link #everyLegsLiftIsOneSlotMovedOffTheFleshGamutAndNothingElse} pins its
	 *       shape.</li>
	 *   <li><b>A head lift.</b> The rotation would land a colour outside the flesh gamut
	 *       on the {@link BodySlots#SINGLE_COLOUR_HEAD_BASE} slot — the face of model
	 *       {@code 405}, which is authored in a single colour and so can only be given a
	 *       complexion through that one slot — and the candidate paints a colour
	 *       {@link BodySlots#isAFace} accepts: inside the flesh gamut <i>and</i> above the
	 *       lightness floor, which is the test the complexion lift below applies to the
	 *       face slot and which this branch applied only in part until 2026-10-14 (a bare
	 *       {@code isFlesh} here accepted a near-black head such as 4485). That colour
	 *       may not be {@link CitizenEcho#PLAYER_SKIN_BASE} itself, because
	 *       {@link BodySlotLintTest#theSkinBaseOnANonGarmentSlotIsUpstreamsAloneAndIsNamed}
	 *       refuses it on any authored slot not aimed at skin, and this keeps the two
	 *       from disagreeing. One record, 2026-10-14, and
	 *       {@link #noRotationOfTheFarmDonorCouldHaveGivenTheHeadASkinTone} proves it was
	 *       forced.</li>
	 *   <li><b>A complexion lift.</b> The rotation would land a colour that
	 *       {@link BodySlots#isAFace} refuses — outside the flesh gamut, or inside it and
	 *       black — on a {@code find = } {@link BodySlots#SKIN_BASE} slot, which is the
	 *       face of every kit-built head but the single-colour one, and the candidate
	 *       paints a colour it accepts. Exactly that slot: a record's other slots are
	 *       held to the rotation, so this cannot be used to repaint a tunic. It may be
	 *       the skin base itself, because on a slot aimed at skin that is the one
	 *       colour {@link BodySlotLintTest#theSkinBaseOnANonGarmentSlotIsUpstreamsAloneAndIsNamed}
	 *       is content with. Eleven records, 2026-10-14, and
	 *       {@link #everyComplexionLiftIsTheFaceSlotAndNothingElse} pins its shape and
	 *       says which of the eleven were forced and which were not.</li>
	 * </ul>
	 *
	 * <p>Counted apart because the claims are not the same strength. A face lift is
	 * <i>forced</i> — no rotation of those donors could have avoided it. A legs lift is
	 * forced only once in its six cases, and saying so is the whole point of keeping
	 * the numbers separate rather than adding them up. A head lift is forced in its one
	 * case, for the same reason a face lift is: the donor's only skin tone is on the
	 * head slot, and any rotation moves it off. A complexion lift is forced in six of
	 * its eleven cases, for the same reason once more — the donor has one skin tone and
	 * it is on the face, so every other rotation moves it off — and in the other five a
	 * rotation that kept a face existed and was not taken, which is the legs lifts'
	 * position and is argued the same way.
	 */
	private static Lift reDealOf(int[] candidate, int[] donor, int[] find)
	{
		if (candidate.length != donor.length || donor.length < 2 || find.length != donor.length)
		{
			return null;
		}

		short[] mine = shorts(candidate);
		short[] theirs = shorts(donor);
		Lift best = null;

		for (int deal = 1; deal < theirs.length; deal++)
		{
			short[] dealt = CitizenEcho.redeal(theirs, deal);
			if (Arrays.equals(dealt, theirs) || Arrays.equals(mine, theirs))
			{
				// The identity rotation, or a candidate that is its donor's twin.
				continue;
			}

			int face = 0;
			int legs = 0;
			int head = 0;
			int complexion = 0;
			boolean usable = true;
			for (int i = 0; i < dealt.length; i++)
			{
				if (dealt[i] == mine[i])
				{
					continue;
				}

				if ((dealt[i] & 0xFFFF) == CitizenEcho.PLAYER_SKIN_BASE
					&& (find[i] & 0xFFFF) != CitizenEcho.PLAYER_SKIN_BASE
					&& (mine[i] & 0xFFFF) != CitizenEcho.PLAYER_SKIN_BASE
					&& !((find[i] & 0xFFFF) == BodySlots.SINGLE_COLOUR_HEAD_HAT_BASE && BodySlots.isAFace(mine[i])))
				{
					// Not onto the single-colour head's hat as another complexion: that
					// is the face colour moved one shade, onto a slot that sits on a face.
					face++;
				}
				else if ((find[i] & 0xFFFF) == BodySlots.LEGS_BASE
					&& CitizenEcho.isFlesh(dealt[i])
					&& !CitizenEcho.isFlesh(mine[i]))
				{
					legs++;
				}
				else if ((find[i] & 0xFFFF) == BodySlots.SINGLE_COLOUR_HEAD_BASE
					&& !CitizenEcho.isFlesh(dealt[i])
					&& BodySlots.isAFace(mine[i])
					&& (mine[i] & 0xFFFF) != CitizenEcho.PLAYER_SKIN_BASE)
				{
					head++;
				}
				else if ((find[i] & 0xFFFF) == BodySlots.SKIN_BASE
					&& !BodySlots.isAFace(dealt[i])
					&& BodySlots.isAFace(mine[i]))
				{
					complexion++;
				}
				else
				{
					usable = false;
					break;
				}
			}

			if (usable && (best == null || face + legs + head + complexion < best.total()))
			{
				best = new Lift(face, legs, head, complexion);
			}
		}

		return best;
	}

	/**
	 * How many distinct rotations of {@code donor} land nothing where it may not go —
	 * no {@link CitizenEcho#PLAYER_SKIN_BASE} on a {@code find} aimed at anything but
	 * skin, and nothing inside {@link CitizenEcho#isFlesh}'s gamut on the
	 * {@link BodySlots#LEGS_BASE} slot.
	 *
	 * <p>Used only to record, rather than to require, whether a record that took a legs
	 * lift had an untouched rotation available to it instead.
	 */
	private static int cleanRotationsOf(int[] donor, int[] find)
	{
		short[] theirs = shorts(donor);
		TreeSet<String> seen = new TreeSet<>();
		int clean = 0;

		for (int deal = 1; deal < theirs.length; deal++)
		{
			short[] dealt = CitizenEcho.redeal(theirs, deal);
			if (Arrays.equals(dealt, theirs) || !seen.add(Arrays.toString(dealt)))
			{
				continue;
			}

			boolean ok = true;
			for (int i = 0; i < dealt.length && ok; i++)
			{
				ok = !((dealt[i] & 0xFFFF) == CitizenEcho.PLAYER_SKIN_BASE
						&& (find[i] & 0xFFFF) != CitizenEcho.PLAYER_SKIN_BASE)
					&& !((find[i] & 0xFFFF) == BodySlots.LEGS_BASE && CitizenEcho.isFlesh(dealt[i]));
			}

			if (ok)
			{
				clean++;
			}
		}

		return clean;
	}

	/** The four kinds of lifted slot a re-deal may carry, counted apart. @see #reDealOf */
	private static final class Lift
	{
		private final int face;
		private final int legs;
		private final int head;
		private final int complexion;

		Lift(int face, int legs, int head, int complexion)
		{
			this.face = face;
			this.legs = legs;
			this.head = head;
			this.complexion = complexion;
		}

		int total()
		{
			return face + legs + head + complexion;
		}
	}

	/**
	 * @return whether this dealt palette puts the game's own face colour on a
	 * {@code find} slot the author did not aim at skin
	 */
	private static boolean landsTheFaceColourOnANonSkinSlot(short[] dealt, int[] find)
	{
		for (int i = 0; i < dealt.length; i++)
		{
			if ((dealt[i] & 0xFFFF) == CitizenEcho.PLAYER_SKIN_BASE
				&& (find[i] & 0xFFFF) != CitizenEcho.PLAYER_SKIN_BASE)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * The recolour values as the render path sees them.
	 *
	 * <p>{@code EntityDefinition} narrows these to {@code short} because that is what
	 * {@code ModelData#recolor} takes, and several shipped palettes hold values above
	 * {@code Short.MAX_VALUE}. The narrowing is one-to-one over the range the dataset
	 * uses (every value is below 65536), so comparing after it neither merges two
	 * distinct colours nor splits one — and it is the comparison that matches what
	 * actually renders.
	 */
	private static short[] shorts(int[] values)
	{
		short[] out = new short[values.length];
		for (int i = 0; i < values.length; i++)
		{
			out[i] = (short) values[i];
		}
		return out;
	}

	/**
	 * @return every marked record, grouped by the file it ships in, read straight
	 * from the JSON rather than from a validated {@link EntityDefinition} — the
	 * disclosure is about what is written in the files, not about what survived
	 * validation
	 */
	private static TreeMap<Integer, List<String>> ourRecordsByRegion()
	{
		TreeMap<Integer, List<String>> ours = new TreeMap<>();
		for (Record record : shippedRecords())
		{
			if (record.isOurs())
			{
				ours.computeIfAbsent(record.fileRegionId, k -> new ArrayList<>())
					.add(record.name);
			}
		}
		return ours;
	}

	/**
	 * Every record in every shipped region file, both rosters, exactly as authored.
	 *
	 * <p>Read here rather than through {@link ShippedCitizens} or
	 * {@link ShippedModelIds} because this class needs three things neither of them
	 * carries together: the uuid (which roster a record is in is decided by the
	 * marker), the raw {@code modelIds}, and both recolour arrays.
	 */
	private static List<Record> shippedRecords()
	{
		List<Record> out = new ArrayList<>();

		for (int regionId : ShippedRegions.ids())
		{
			String resource = RegionDataLoader.DEFAULT_RESOURCE_PREFIX + regionId + ".json";
			InputStream in = AuthoredRecordsTest.class.getClassLoader()
				.getResourceAsStream(resource);
			if (in == null)
			{
				throw new IllegalStateException("missing " + resource);
			}

			try (Reader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
			{
				JsonObject root = TestGson.injected().fromJson(reader, JsonObject.class);
				collect(root, "citizenRoster", regionId, out);
				collect(root, "sceneryRoster", regionId, out);
			}
			catch (IOException e)
			{
				throw new IllegalStateException("could not read " + resource, e);
			}
		}

		if (out.isEmpty())
		{
			throw new IllegalStateException("no records found in the shipped dataset");
		}

		return out;
	}

	private static void collect(JsonObject root, String rosterKey, int regionId, List<Record> into)
	{
		JsonElement roster = root.get(rosterKey);
		if (roster == null || !roster.isJsonArray())
		{
			return;
		}

		for (JsonElement element : roster.getAsJsonArray())
		{
			if (!element.isJsonObject())
			{
				continue;
			}

			JsonObject record = element.getAsJsonObject();
			into.add(new Record(
				regionId,
				rosterKey,
				string(record, "uuid"),
				string(record, "name"),
				ints(record, "modelIds"),
				ints(record, "modelRecolorFind"),
				ints(record, "modelRecolorReplace"),
				string(record, "entityType"),
				bool(record, "cameo"),
				bool(record, "noEcho"),
				integer(record, "npcAppearanceId")));
		}
	}

	private static String string(JsonObject record, String key)
	{
		JsonElement value = record.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
	}

	private static boolean bool(JsonObject record, String key)
	{
		JsonElement value = record.get(key);
		return value != null && value.isJsonPrimitive() && value.getAsBoolean();
	}

	private static int integer(JsonObject record, String key)
	{
		JsonElement value = record.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsInt() : 0;
	}

	private static int[] ints(JsonObject record, String key)
	{
		JsonElement value = record.get(key);
		if (value == null || !value.isJsonArray())
		{
			return new int[0];
		}

		JsonArray array = value.getAsJsonArray();
		int[] out = new int[array.size()];
		for (int i = 0; i < array.size(); i++)
		{
			out[i] = array.get(i).getAsInt();
		}
		return out;
	}

	/** One roster record, from either roster, exactly as it is written in the file. */
	private static final class Record
	{
		final int fileRegionId;
		final String rosterKey;
		final String uuid;
		final String name;
		final int[] modelIds;
		final int[] recolorFind;
		final int[] recolorReplace;
		final String entityType;
		final boolean cameo;
		final boolean noEcho;
		final int npcAppearanceId;

		Record(
			int fileRegionId,
			String rosterKey,
			String uuid,
			String name,
			int[] modelIds,
			int[] recolorFind,
			int[] recolorReplace,
			String entityType,
			boolean cameo,
			boolean noEcho,
			int npcAppearanceId)
		{
			this.fileRegionId = fileRegionId;
			this.rosterKey = rosterKey;
			this.uuid = uuid;
			this.name = name;
			this.modelIds = modelIds;
			this.recolorFind = recolorFind;
			this.recolorReplace = recolorReplace;
			this.entityType = entityType;
			this.cameo = cameo;
			this.noEcho = noEcho;
			this.npcAppearanceId = npcAppearanceId;
		}

		boolean isOurs()
		{
			return uuid != null && uuid.startsWith(MARKER);
		}

		boolean isLiveried()
		{
			return uuid != null && uuid.startsWith(LIVERY_MARKER);
		}

		boolean isSetPiece()
		{
			return uuid != null && uuid.startsWith(SET_PIECE_MARKER);
		}

		boolean isStray()
		{
			return uuid != null && uuid.startsWith(STRAY_MARKER);
		}

		/** What the NOTICE table calls this record: its name, or for scenery its uuid counter. */
		String tableLabel()
		{
			return name != null && !name.trim().isEmpty() ? name : uuid.substring(0, 8);
		}

		String describe()
		{
			return "'" + (name == null ? rosterKey : name) + "' in " + fileRegionId + ".json";
		}
	}
}
