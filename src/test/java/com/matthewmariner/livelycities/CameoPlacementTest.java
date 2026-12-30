package com.matthewmariner.livelycities;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.NpcID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The six cameos as authored content: who they are, where they stand, what they
 * wear, which way they face, and the promises the record text makes.
 *
 * <h2>Why any of this is a test rather than a comment</h2>
 *
 * <p>These six are the only player-shaped named humans in the dataset, they stand
 * in the most player-dense location in the game, and the predecessor plugin's own
 * content rule — adopted verbatim into this project's — is <i>"we do not add 'fake
 * players'"</i>. Every property this file pins is one that, if it drifted, would
 * turn six affectionate in-jokes into exactly the thing that rule forbids: the
 * opt-in default, the theme that confines them to one city, the honesty of the
 * examine text, and the fact that nothing derives more of them.
 *
 * <h2>The tiles, and how confident this is about them</h2>
 *
 * <p><b>More than they were, and the code is still arranged so that it does not have
 * to be.</b> The six first stood in a loose arc chosen off the Grand Exchange's wiki
 * map (centre {@code (3165, 3490)}), north-west of that centre and out of the trade
 * lane. On 2026-10-15 the plugin author asked for them to "post up together", and they
 * now stand as one crew: a wedge on six adjacent tiles in the same north-west quarter,
 * the king at its point, every tile checked offline with {@code ct walk} against the
 * collision map (all six STANDABLE, open on all four sides, no wall edge). Nobody has
 * stood on them in game. Authored entities get no collision validation in this
 * plugin — only echoes do — so the mitigation is twofold and both halves are
 * deliberate:
 *
 * <ol>
 *   <li>{@code EntityScene.groundIsUsable} makes a cameo's tile pass
 *       {@link StandableGround} before it may spawn, on stricter terms than an echo:
 *       {@code UNKNOWN} is refused, because unlike an echo a cameo has no authored
 *       wander box to fall back to. A cameo on a bank booth therefore does not
 *       render at all, rather than rendering inside the booth.</li>
 *   <li>The crew sits in the same region and within a handful of tiles of the three
 *       vendored entities that were placed by hand and are known to work —
 *       "Walt" (upstream's "Richard", renamed at the author's request; see NOTICE) at
 *       {@code (3169, 3489)} and the brazier at {@code (3169, 3488)} — so it is at
 *       least inside the same courtyard rather than somewhere derived from arithmetic
 *       alone.</li>
 * </ol>
 *
 * <p><b>They still need an in-game eyeball.</b> If any of the six turns out to be
 * standing in a wall, the collision gate will have hidden it and the fix is a tile
 * edit in {@code 12598.json} plus the matching constant in this file. That is the
 * honest state of it: this test pins what was intended, not that the intention was
 * right about the floor.
 */
public class CameoPlacementTest
{
	/** The Grand Exchange, per {@code City.GRAND_EXCHANGE}. */
	private static final int GRAND_EXCHANGE_REGION = 12598;

	/** The GE's wiki map centre — what "north-west side" is measured from. */
	private static final WorldPoint GE_CENTRE = new WorldPoint(3165, 3490, 0);

	/**
	 * The closest a cameo may stand to a figure that is <i>not</i> in the crew: two tiles,
	 * Chebyshev — the same figure {@link CitizenEcho#MIN_SEPARATION_TILES} uses, and for
	 * the same reason. Citizen models are roughly a tile wide, so a townsperson on a tile
	 * next to the crew would read as a seventh member of it, or as one clipped body.
	 *
	 * <p>This used to hold the six apart from <i>each other</i> as well, and that half is
	 * gone on purpose: the plugin author asked for them to "post up together", and a crew
	 * is people shoulder to shoulder. What replaced it is {@link #WEDGE}, which says
	 * exactly which adjacent tile each of the five stands on rather than only how far
	 * apart they are.
	 */
	private static final int MIN_SEPARATION_TILES = 2;

	/** The cameo who stands at the point of the wedge: the king. */
	private static final String KING = "MrCream";

	/**
	 * Where the other five stand, relative to the king and to the way he faces — after
	 * the five-figure "Wedge behind" of the sister plugin Entourage
	 * ({@code EntourageFormation.WEDGE}), written in that plugin's own terms: a compass
	 * turn clockwise from the heading, in eighths, and a rank out from the king.
	 *
	 * <p>Behind-left and behind-right at one tile, the same again at two, and the fifth
	 * straight behind at one, inside the V. With the crew facing south-east that puts the
	 * arms along the king's north and west sides and the fifth on the diagonal directly
	 * behind him, so all six stand on one solid triangle of tiles. Rank and turn rather
	 * than raw offsets, so that turning the whole crew to face another way is a change to
	 * one orientation and not to five hand-rotated tiles — and so the test, not the
	 * author, does the rotating.
	 *
	 * <p>The fifth stood straight behind at <i>two</i> until 2026-10-15, Entourage's own
	 * station, in the mouth of the V. On these tiles that is two tiles from every other
	 * member of the crew, so he read as a man standing near them rather than one of them,
	 * and the review of the crew's first pass said so; he moved in to rank one.
	 */
	private static final Map<String, Station> WEDGE = wedge();

	private static Map<String, Station> wedge()
	{
		Map<String, Station> stations = new TreeMap<>();
		stations.put("Peter", new Station(5, 1));       // behind-left, the king's shoulder
		stations.put("Rob", new Station(3, 1));         // behind-right, the other shoulder
		stations.put("Cazh", new Station(5, 2));        // behind-left, end of that arm
		stations.put("Gunnar", new Station(3, 2));      // behind-right, end of that arm
		stations.put("Sludgellama", new Station(4, 1)); // straight behind, inside the V
		return Collections.unmodifiableMap(stations);
	}

	/**
	 * The eight unit steps, indexed by compass point clockwise from north — the same
	 * table as Entourage's {@code FormationSlot.UNIT}. {@code dy} grows to the north.
	 */
	private static final int[][] COMPASS = {
		{0, 1}, {1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1},
	};

	/**
	 * The six, exactly as they should appear in {@code 12598.json}.
	 *
	 * <p>Written out here rather than read from the file and compared to itself: a
	 * test that derived its expectations from the data would pass for any data. The
	 * NPC ids are the load-bearing half — every one was confirmed against
	 * {@code javap -p -constants net.runelite.api.gameval.NpcID} on the 1.12.36 jar,
	 * and the name in the comment is the constant's own.
	 *
	 * <h2>The pose rule, learned the hard way</h2>
	 *
	 * <p>These figures never move, so every one of them gets a <b>pose</b> and never an
	 * <b>action</b>. An action animation was authored around the item it uses:
	 * {@code Alching} assumes a staff, {@code Fishing} assumes a rod. Give it to a
	 * figure whose composition has no such model and it plays as a mime — bent double
	 * at the waist with the hands working at nothing, which is exactly how two of these
	 * six read on video. The test for "is this a pose" is either of two checkable
	 * things: the gameval name ends in {@code _READY} or {@code _IDLE}, or the game
	 * itself installs the id as some NPC's standing animation. The rule was stated in
	 * this file before it was broken in this file — the note on Rob rejects
	 * {@code HUMAN_UNARMEDBLOCK} for being a combat-cycle frame rather than a
	 * {@code _READY} — and then Cazh and Gunnar were given actions anyway. It is
	 * executed rather than recited now: see {@link #POSE_EVIDENCE}.
	 *
	 * <h2>The half of it that was missing</h2>
	 *
	 * <p>"Is this a pose" was never the whole question. It is "is this a pose <b>on this
	 * body's skeleton</b>", and by the letter of the rule above {@code DwarfIdle}
	 * qualifies — {@code DWARF_READY}, the standing animation of 288 NPCs — while being
	 * frame data for a rig no cameo has. That is not hypothetical: Sludgellama stood
	 * here on a Braindeath Island pose for as long as the rule said only the first half.
	 * {@link #everyCameoPoseDrivesTheSkeletonOfTheBodyItIsWornOn()} is the second half.
	 */
	private static final Cameo[] EXPECTED = {
		// Every tile below is the crew's wedge facing south-east (1792) with the king at
		// 3161,3494; see WEDGE. Moved 2026-10-15 from a loose arc on 3158..3164 x
		// 3493..3496, each new tile STANDABLE open=NESW walls=---- by `ct walk`.
		// Sludgellama moved again the same day, from 3159,3496 to 3160,3495, the tile
		// straight behind the king (`ct walk 3160,3495,0` STANDABLE open=NESW walls=----).

		// 1798 = NpcID.WHITE_KNIGHT. Full plate and a two-handed sword. He stood on
		// HumanIdle because no loopable human block pose exists — HUMAN_UNARMEDBLOCK (424)
		// is a combat-cycle frame, not a _READY one — and that left the sword hanging at
		// his side. TwoHandedReady is HUMAN_DH_WEAPON_READY (2561), the White Knight's
		// own stand, and the stand the sister plugin Entourage's WHITE_KNIGHT figure
		// declares: the sword up on the shoulder.
		new Cameo("Rob", "0ca20006-8c47-4e29-9b05-7d16a4f9302e", 3160, 3494, 1798, 1792, "TwoHandedReady"),

		// 512 = NpcID.YOUNG_DARK_WIZARD. MageReady is TOL_MAGE_READY01 (5823), the
		// standing animation the game gives 'Transmute' The Alchemist (3592) and
		// 'Currency' The Alchemist (3594) — two robed humans holding nothing. It
		// replaces Alching (HUMAN_CASTHIGHLVLALCHEMY, 713), which is a cast: a wizard
		// with no staff performing one is the mime described above.
		new Cameo("Cazh", "0ca20001-9f4e-4b17-8d63-1e5a7c2b40d1", 3161, 3496, 512, 1792, "MageReady"),

		// 526 = NpcID.ROGUE, whose own stand/walk are HUMAN_READY (808) and HUMAN_WALK_F
		// (819) — both framemap 0. The Rogue is also the sister plugin Entourage's
		// default figure. HumanSmugIdle is HUMAN_SMUG_IDLE (14000), framemap 0, the
		// "Smug" pose Entourage offers: a rogue who is up to something and pleased about
		// it, which is the crew's brief. He stood on NervousIdle (NERVOUS_IDLE, 10680, the
		// stand of NpcID 12667 "Bandit") until 2026-10-15; glancing about on edge is not
		// how somebody in a crew stands.
		//
		// NervousIdle itself replaced LectorIdle (5875 = BRAIN_BROTHER_TRANQUILITY_SHIFTY_READY), which
		// is on framemap 1304 and was kept there on a justification that turned out to
		// be false. 1304 is not "a human framemap": all 83 NPCs whose own stand and walk
		// are on it are the Braindeath Island / Rum Deal family, their models sit in a
		// 21391-21482 band plus one outlier at 32942, and not one of those models is
		// shared with the Rogue. Brother Tranquility (550) is human in fiction and his
		// models — 21412 to 21468 — are on the Braindeath rig like the rest of them. The
		// two rigs are not interchangeable either: framemap 0 has 245 transform groups
		// and a highest label of 217, framemap 1304 has 81 and 90.
		//
		// No crouch was adopted: GoblinIdle (6203) really is a squat but is goblin-
		// skeleton frame data, and HUMAN_CRATE_SQUAT (9406) is prop-specific and not a
		// _READY pose. HumanLook (2713 = READY_PLAYING_CARDS) is framemap 0 but "holding
		// cards" is not the brief.
		new Cameo("Sludgellama", "0ca20004-5e2f-4c81-9d38-4a7b0916e5c2", 3160, 3495, 526, 1792, "HumanSmugIdle"),

		// 7987 = NpcID.CORSCURS_LORD_MARSHAL, "Lord Marshal Brogan" — full Shayzien
		// plate (models 34272-34284), so imposing without any bare skin, and sharing
		// no model at all with Rob's White Knight. He replaces NpcID.BARBARIAN (3256),
		// which is bare-chested in red shorts and read as naked on video.
		// ArmsCrossedReady is RD_KNIGHT_CROSSED_ARMS (2256) and is this same NPC's own
		// standing animation, so the pose and the body were authored for each other.
		new Cameo("Peter", "0ca20003-7d16-4a9c-8b45-2f80e6c31a97", 3161, 3495, 7987, 1792, "ArmsCrossedReady"),

		// 3680 = NpcID.MISC_SAILOR. HumanSmugIdle is HUMAN_SMUG_IDLE (14000) — an
		// _IDLE by its own name, with nothing held in it. It replaces Fishing
		// (HUMAN_FISHING_CASTING, 622), a rod cast this sailor has no rod for: on
		// video he was bent at the waist working an invisible line at crotch height.
		new Cameo("Gunnar", "0ca20002-3b8d-4f52-9a71-6c0e4d19b8f3", 3159, 3494, 3680, 1792, "HumanSmugIdle"),

		// 9005 = NpcID.KINGLATHAS_VIS, "King Lathas": the royal crown (model 1808, the
		// same one the Royal crown item and King Roald wear), a knight's platebody and a
		// cape, recoloured crimson and white. Stand 808, framemap 0, no held item — so
		// WaveLoop (EMOTE_WAVE_LOOP, 197, framemap 0) waves a free hand, which King
		// Arthur's sword and shield would not have left him. He folded his arms until
		// 2026-12-30, when the owner asked for a wave and a thank-you. The friend asked to be "a regal king badass" in place of
		// NpcID.HOBBES_THE_BUTLER (4214) on HumanLeanReady (916), whose lean read in game
		// as a man bending over; mrCreamIsTheKing pins both halves of that.
		new Cameo("MrCream", "0ca20005-1a6b-4d73-8f92-b30c58e2417d", 3161, 3494, 9005, 1792, "WaveLoop"),
	};

	// --- Identity ------------------------------------------------------------

	/**
	 * The dataset holds exactly these six cameos, with exactly these bodies, poses
	 * and facings.
	 */
	@Test
	public void theSixCameosAreAuthoredExactlyAsIntended()
	{
		List<EntityDefinition> cameos = shippedCameos();
		assertEquals("the number of cameos in the dataset", EXPECTED.length, cameos.size());

		for (Cameo expected : EXPECTED)
		{
			EntityDefinition actual = byName(cameos, expected.name);
			assertNotNull("no cameo named " + expected.name, actual);

			assertEquals(expected.name + " uuid", expected.uuid, actual.getUuid().toString());
			assertEquals(expected.name + " x", expected.x, actual.getWorldLocation().getX());
			assertEquals(expected.name + " y", expected.y, actual.getWorldLocation().getY());
			assertEquals(expected.name + " plane", 0, actual.getWorldLocation().getPlane());
			assertEquals(expected.name + " npcAppearanceId", expected.npcId, actual.getNpcAppearanceId());
			assertEquals(expected.name + " orientation", expected.orientation, actual.getOrientation());
			assertNotNull(expected.name + " idle animation", actual.getIdleAnimation());
			assertEquals(expected.name + " idle animation",
				expected.animation, actual.getIdleAnimation().name());

			assertEquals(expected.name + " is a StationaryCitizen",
				EntityType.StationaryCitizen, actual.getType());
			assertNull(expected.name + " must have no wander box — they are posing, not pacing",
				actual.getWanderBox());
			assertNull(expected.name + " must not have a move animation", actual.getMoveAnimation());
			assertEquals(expected.name + " is dressed from an NPC, so it carries no raw model ids",
				0, actual.getModelIds().length);
			assertTrue(expected.name + " must be flagged as a cameo", actual.isCameo());
			assertFalse(expected.name + " is authored, not derived", actual.isEcho());
		}
	}

	/**
	 * Six distinct people wearing six distinct bodies.
	 *
	 * <p>A copy-paste that gave two cameos the same NPC id would produce visual twins
	 * standing two tiles apart — the single most recognisable "this is a plugin, and a
	 * lazy one" tell, and the thing {@link CitizenEcho}'s whole palette re-deal exists
	 * to avoid for derived citizens.
	 *
	 * <p>This also used to demand six different facings ("a posed group is not a rank").
	 * The crew now faces one way on purpose, and
	 * {@link #theCrewFacesTheCourtyardAsOne()} says so instead.
	 */
	@Test
	public void everyCameoHasItsOwnNameUuidAndBody()
	{
		Set<String> names = new HashSet<>();
		Set<String> uuids = new HashSet<>();
		Set<Integer> npcIds = new HashSet<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			assertTrue("duplicate cameo name: " + cameo.getName(), names.add(cameo.getName()));
			assertTrue("duplicate cameo uuid: " + cameo.getUuid(), uuids.add(cameo.getUuid().toString()));
			assertTrue("two cameos share NPC body " + cameo.getNpcAppearanceId()
				+ " — they would be visual twins", npcIds.add(cameo.getNpcAppearanceId()));
		}

		assertEquals(EXPECTED.length, names.size());
	}

	/**
	 * Every pose these six may stand in, and nothing else.
	 *
	 * <p>An allowlist rather than a denylist of actions, because the failure being
	 * guarded against is somebody reaching for whichever animation sounds most like
	 * the character — which is how Cazh got a high-alchemy cast and Gunnar got a rod
	 * cast. Adding a row here means adding the matching row to {@link #POSE_EVIDENCE},
	 * which is where the checking now has to be written down rather than asserted.
	 *
	 * <p><b>Narrowed on 2026-10-15 to the stances a crew stands in</b>: arms folded,
	 * smug, a caster's ready and a two-hander on the shoulder. Three came off, each a
	 * real pose that is wrong for this group rather than wrong in itself:
	 * {@code HumanLeanReady} read in game as MrCream bending over, {@code NervousIdle} is
	 * a man glancing about on edge, and {@code HumanIdle} is a figure standing there,
	 * which is what Rob did with his sword hanging at his side. Mutation: put MrCream
	 * back on {@code HumanLeanReady}, or Rob back on {@code HumanIdle}, and
	 * {@link #everyCameoIsPosedRatherThanMidAction()} goes red.
	 */
	private static final Set<LivelyAnimation> VERIFIED_POSES = EnumSet.of(
		LivelyAnimation.MageReady,
		LivelyAnimation.ArmsCrossedReady,
		LivelyAnimation.HumanSmugIdle,
		LivelyAnimation.TwoHandedReady,
		LivelyAnimation.WaveLoop
	);

	/**
	 * Why each row above was admitted, transcribed from the 1.12.36 cache.
	 *
	 * <p>The project's admission rule is "the gameval name ends in {@code _READY} or
	 * {@code _IDLE}, <b>or</b> the game itself installs the id as some NPC's standing
	 * animation". Both halves are cache facts, so the rule can be executed rather than
	 * recited — and it is, below. That turns "adding a row means having checked it" from
	 * an instruction in a comment into a row somebody has to write and a build that goes
	 * red if the row does not carry the property.
	 *
	 * <p>Only the two halves of the rule are recorded, not a general opinion: the count
	 * is how many NPC definitions in the cache name this id as their {@code stand}, and
	 * the name is the {@code gameval.AnimationID} constant.
	 */
	private static final Map<LivelyAnimation, PoseEvidence> POSE_EVIDENCE = poseEvidence();

	private static Map<LivelyAnimation, PoseEvidence> poseEvidence()
	{
		Map<LivelyAnimation, PoseEvidence> evidence = new EnumMap<>(LivelyAnimation.class);

		// NpcID 3592 "'Transmute' The Alchemist", 3594 "'Currency' The Alchemist", 6157,
		// 6158. The name is the reason this row needs the second half of the rule: it
		// ends in "01", not in "_READY".
		evidence.put(LivelyAnimation.MageReady, new PoseEvidence(5823, "TOL_MAGE_READY01", 4));

		// NpcID 4680 "Lady Table", 4685 "Miss Cheevers", 4931 "Savant", 7377 "Captain
		// Kalt" and 7987 "Lord Marshal Brogan" — which is Peter's own body.
		evidence.put(LivelyAnimation.ArmsCrossedReady,
			new PoseEvidence(2256, "RD_KNIGHT_CROSSED_ARMS", 5));

		// No NPC stands on this one; it is admitted on its name alone.
		evidence.put(LivelyAnimation.HumanSmugIdle, new PoseEvidence(14000, "HUMAN_SMUG_IDLE", 0));

		// NpcID 1798 "White Knight" — Rob's own body — and 50 others, from Vannaka (403)
		// to the Head Guard (1209); counted with `ct npcfind --anim 2561` against the
		// build 241 cache (OpenRS2 #2740) rather than the 1.12.36 one the rows above
		// were read from.
		evidence.put(LivelyAnimation.TwoHandedReady,
			new PoseEvidence(2561, "HUMAN_DH_WEAPON_READY", 51));

		// The looping half of the Wave emote, which a player does with empty hands. No NPC
		// stands on it (counted over the same cache); it is admitted on its name.
		evidence.put(LivelyAnimation.WaveLoop, new PoseEvidence(197, "EMOTE_WAVE_LOOP", 0));

		return Collections.unmodifiableMap(evidence);
	}

	/**
	 * A posed figure gets a pose, never an action.
	 *
	 * <p>Three things, and they are different mistakes. First, every cameo's animation
	 * is on the verified list. Second, every entry on that list carries its evidence and
	 * that evidence satisfies the admission rule — so the list cannot be widened by
	 * adding a name, only by writing down a claim about the cache that is checkable.
	 * Third, the rule itself still rejects the animation that started all this.
	 *
	 * <p><b>And one thing it honestly does not do.</b> The second half of the admission
	 * rule would let {@code Fishing} back in: {@code HUMAN_FISHING_CASTING} really is the
	 * {@code stand} of NpcID 11225 "D3ad1i F15her", a joke NPC posed permanently
	 * mid-cast — with a rod in its composition. That is the whole point and the whole
	 * limit at once: the animation was never the defect, the missing rod was, and no
	 * offline check can ask a composition whether it holds one. What keeps it out is the
	 * allowlist, which is why the allowlist is the primary rule and not a formality.
	 */
	@Test
	public void everyCameoIsPosedRatherThanMidAction()
	{
		for (EntityDefinition cameo : shippedCameos())
		{
			LivelyAnimation pose = cameo.getIdleAnimation();
			assertNotNull(cameo.getName() + " has no animation at all", pose);
			assertTrue(cameo.getName() + " is posed with " + pose + ", which is not on the verified "
					+ "pose list — an action animation without the item it was authored around "
					+ "plays as a mime",
				VERIFIED_POSES.contains(pose));
		}

		assertEquals("every verified pose needs its evidence row and nothing else may have one",
			VERIFIED_POSES, POSE_EVIDENCE.keySet());

		for (LivelyAnimation pose : VERIFIED_POSES)
		{
			PoseEvidence evidence = POSE_EVIDENCE.get(pose);
			assertEquals(pose + "'s recorded id has to be the id the enum actually carries",
				pose.getId(), evidence.animationId);
			assertTrue(pose + " is on the verified list but its evidence does not admit it: "
					+ evidence, evidence.isAPose());
		}

		assertFalse("the rule has to still reject the animation it was written after: Alching is "
				+ "HUMAN_CASTHIGHLVLALCHEMY, it is a cast that assumes a staff, and no NPC in the "
				+ "cache stands on it",
			new PoseEvidence(713, "HUMAN_CASTHIGHLVLALCHEMY", 0).isAPose());

		assertTrue("and the rule's known limit, stated rather than papered over: Fishing is "
				+ "admissible by the letter of it, and only the allowlist keeps it out",
			new PoseEvidence(622, "HUMAN_FISHING_CASTING", 1).isAPose());
	}

	/**
	 * A pose has to drive the skeleton of the body it is worn on.
	 *
	 * <p>This is the assertion that was missing, and its absence is not theoretical:
	 * "Sludgellama" stood at the Grand Exchange on {@code LectorIdle}, framemap 1304,
	 * wearing NpcID 526 "Rogue", framemap 0. It survived because {@code AnimationSkeletonTest}
	 * compares a citizen's idle against its move, and all six cameos have no move —
	 * they are posed statues, asserted as such a few methods up. Giving Rob the dwarf's
	 * standing pose used to leave the whole suite green; now it fails here and in
	 * {@code AnimationSkeletonTest}, twice over.
	 *
	 * <p>Both directions are checked, because they fail differently. Every animation on
	 * the verified list has to be on the human framemap — that is the rule for the
	 * <i>list</i>, and it is what stops a dwarf or goblin pose being admitted at all.
	 * And each cameo's own pose has to match the framemap of the NPC body <i>it</i>
	 * wears — that is the rule for the <i>record</i>, and it would still catch a
	 * non-human cameo body being paired with a human pose.
	 */
	@Test
	public void everyCameoPoseDrivesTheSkeletonOfTheBodyItIsWornOn()
	{
		for (LivelyAnimation pose : VERIFIED_POSES)
		{
			assertEquals(pose + " is on the cameo pose list, so it has to be on the human "
					+ "skeleton — every cameo body in the dataset is",
				(Integer) AnimationSkeletons.HUMAN, AnimationSkeletons.framemapOf(pose));
		}

		List<String> violations = new ArrayList<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			assertEquals(cameo.getName() + " is dressed from an NPC, so its rig is that NPC's",
				0, cameo.getModelIds().length);

			Integer body = ModelSkeletons.framemapOfBody(cameo.getNpcAppearanceId());
			assertNotNull(cameo.getName() + " wears NpcID " + cameo.getNpcAppearanceId()
				+ ", which has no framemap recorded — look it up and add a row to "
				+ "ModelSkeletons", body);

			Integer pose = AnimationSkeletons.framemapOf(cameo.getIdleAnimation());
			assertNotNull(cameo.getIdleAnimation() + " has no framemap in the table", pose);

			if (!body.equals(pose))
			{
				violations.add(cameo.getName() + " wears NpcID " + cameo.getNpcAppearanceId()
					+ " (framemap " + body + ") and is posed " + cameo.getIdleAnimation()
					+ " (framemap " + pose + ")");
			}
		}

		assertTrue("cameo(s) posed on a skeleton their body does not have: " + violations,
			violations.isEmpty());
	}

	/**
	 * Nobody at the Grand Exchange is wearing skin as a costume.
	 *
	 * <p>{@code NpcID.BARBARIAN} is bare-chested in red shorts. It was chosen for
	 * being the most muscular human body in the named constants, which it may well be,
	 * and on video it reads as a naked man standing in the busiest bank in the game.
	 * There is no offline way to ask a composition whether it is dressed — models are
	 * raw geometry — so what is checkable is the narrower thing: the id that was wrong
	 * is not back, and the id that replaced it is the armoured one it was replaced
	 * with, compared against gameval rather than against a copy of itself.
	 */
	@Test
	public void peterIsDressed()
	{
		EntityDefinition peter = byName(shippedCameos(), "Peter");
		assertNotNull("the cameo this test is about is no longer in the dataset", peter);

		assertEquals("Peter wears Lord Marshal Brogan's Shayzien plate",
			NpcID.CORSCURS_LORD_MARSHAL, peter.getNpcAppearanceId());
		assertNotEquals("NpcID.BARBARIAN is bare-chested and cannot come back",
			NpcID.BARBARIAN, peter.getNpcAppearanceId());
	}

	/**
	 * MrCream is the king, and stands like one.
	 *
	 * <p>The friend this cameo is a likeness of saw it in game on 2026-10-15 as a butler
	 * leaning on {@code HumanLeanReady}, which read as a man bending over, and asked for
	 * "a regal king badass" instead. The same shape of check as {@link #peterIsDressed()}:
	 * the body is the crowned one, named through gameval rather than a copy of the
	 * number, the retired body and the retired pose cannot come back, and the examine
	 * says what a player is looking at. Mutation: put {@code "npcAppearanceId": 4214} or
	 * {@code "idleAnimation": "HumanLeanReady"} back on his record and this goes red
	 * (along with {@link #theSixCameosAreAuthoredExactlyAsIntended()}); take "king" out
	 * of his examine and only this does.
	 */
	@Test
	public void mrCreamIsTheKing()
	{
		EntityDefinition king = byName(shippedCameos(), KING);
		assertNotNull("the cameo this test is about is no longer in the dataset", king);

		assertEquals("MrCream wears King Lathas: the royal crown, plate and a cape",
			NpcID.KINGLATHAS_VIS, king.getNpcAppearanceId());
		assertNotEquals("the butler is retired",
			NpcID.HOBBES_THE_BUTLER, king.getNpcAppearanceId());
		assertNotEquals("and so is the lean, which read as bending over",
			LivelyAnimation.HumanLeanReady, king.getIdleAnimation());
		assertEquals("a king who waves", LivelyAnimation.WaveLoop, king.getIdleAnimation());
		assertEquals(Collections.singletonList("Thank you for using my plugin!"),
			Arrays.asList(king.getRemarks()));
		assertTrue("his examine has to say what he is drawn as: " + king.getExamineText(),
			king.getExamineText().toLowerCase().contains("king"));
	}

	// --- Placement -----------------------------------------------------------

	/**
	 * All six stand in the Grand Exchange's own region, north-west of its centre, and
	 * close enough to it to be inside the compound rather than out on the Varrock
	 * road.
	 */
	@Test
	public void everyCameoStandsNorthWestOfTheGrandExchangeCentre()
	{
		List<String> violations = new ArrayList<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			WorldPoint tile = cameo.getWorldLocation();

			if (cameo.getTileRegionId() != GRAND_EXCHANGE_REGION)
			{
				violations.add(cameo.getName() + " stands in region " + cameo.getTileRegionId());
			}

			if (tile.getX() > GE_CENTRE.getX() || tile.getY() < GE_CENTRE.getY())
			{
				violations.add(cameo.getName() + " at " + tile.getX() + "," + tile.getY()
					+ " is not north-west of the GE centre");
			}

			int distance = RenderPolicy.tileDistance(GE_CENTRE, tile);
			if (distance > 10)
			{
				violations.add(cameo.getName() + " is " + distance
					+ " tiles from the GE centre, which is outside the compound");
			}
		}

		assertTrue("cameo placement violation(s): " + violations, violations.isEmpty());
	}

	/**
	 * The GE checkbox really is the one that governs them.
	 *
	 * <p>Not a restatement of the region assertion above: {@code City} owns the
	 * region-to-checkbox mapping and fails <i>open</i> for a region no city claims, so
	 * "they are in 12598" and "unticking Grand Exchange switches them off" are two
	 * different facts and only the second one matters to a user.
	 */
	@Test
	public void theGrandExchangeCheckboxIsTheOneThatGovernsThem()
	{
		FakeConfig config = new FakeConfig();

		for (EntityDefinition cameo : shippedCameos())
		{
			assertEquals("the city claiming " + cameo.getName() + "'s tile",
				City.GRAND_EXCHANGE, City.of(cameo.getCityRegionId()));

			config.enable(City.GRAND_EXCHANGE);
			assertTrue(City.isEnabled(cameo.getCityRegionId(), config));

			config.disableOnly(City.GRAND_EXCHANGE);
			assertFalse(cameo.getName() + " must go away with the Grand Exchange checkbox",
				City.isEnabled(cameo.getCityRegionId(), config));
		}
	}

	/**
	 * The six stand as one crew: the king at the point of a wedge and the five on the
	 * adjacent tiles behind him that {@link #WEDGE} names, nobody sharing a tile.
	 *
	 * <p>This replaced a rule that held the six at least two tiles apart, which was the
	 * right rule for a loose group nobody had looked at and the wrong one for a crew
	 * posted up together. What it asserts instead is the shape itself, computed: the
	 * crew's heading is read off the king's orientation (one of the eight compass points,
	 * by Entourage's own relation {@code orientation == ((point + 4) % 8) * 256}), each
	 * station is turned by that heading and stepped out from the king's tile, and every
	 * friend has to be standing on his. So "front and centre" is not a claim about
	 * spacing, it is a tile.
	 *
	 * <p>Mutations, each of which goes red here: move Gunnar one tile west (3158,3494);
	 * swap MrCream's and Peter's tiles, so the point of the wedge is a soldier; put Cazh
	 * on Peter's tile; turn the king alone to face south (0), which re-aims every station.
	 * Added when Sludgellama moved in (2026-10-15), each red: putting him back on his old
	 * tile, 3159,3496, two from everybody; and leaving his station at rank two while the
	 * data moved, which is the guard describing the old formation.
	 */
	@Test
	public void theCrewStandsInAWedgeWithTheKingAtItsPoint()
	{
		List<EntityDefinition> cameos = shippedCameos();
		EntityDefinition king = byName(cameos, KING);
		assertNotNull("the crew has no king", king);

		int heading = compassPointOf(king.getOrientation());
		assertTrue(KING + " faces " + king.getOrientation() + ", which is between two compass "
			+ "points, so the wedge behind him has no tiles", heading >= 0);

		assertEquals("the king and one station for each of the other five",
			cameos.size() - 1, WEDGE.size());

		List<String> violations = new ArrayList<>();
		Set<WorldPoint> taken = new HashSet<>();
		WorldPoint point = king.getWorldLocation();

		for (EntityDefinition cameo : cameos)
		{
			WorldPoint at = cameo.getWorldLocation();
			if (!taken.add(at))
			{
				violations.add(cameo.getName() + " shares " + at + " with another of the crew");
			}
			if (cameo == king)
			{
				continue;
			}

			Station station = WEDGE.get(cameo.getName());
			if (station == null)
			{
				violations.add(cameo.getName() + " has no station in the wedge");
				continue;
			}

			int[] step = COMPASS[(heading + station.turn) % COMPASS.length];
			WorldPoint expected = new WorldPoint(point.getX() + step[0] * station.rank,
				point.getY() + step[1] * station.rank, point.getPlane());
			if (!expected.equals(at))
			{
				violations.add(cameo.getName() + " stands on " + at.getX() + "," + at.getY()
					+ " but his station behind the king is " + expected.getX() + ","
					+ expected.getY());
			}
		}

		assertTrue("crew formation violation(s): " + violations, violations.isEmpty());
	}

	/**
	 * Nobody outside the crew stands close enough to be read as part of it — or on top of
	 * it.
	 *
	 * <p>The half of the old spacing rule that survived the crew, unchanged in substance:
	 * every cameo is at least {@link #MIN_SEPARATION_TILES} from every other record in the
	 * Grand Exchange's file, upstream or ours. Mutation: move "Crispin" from 3168,3492, his
	 * place in the booth queue's row, to 3162,3495, one tile from Peter, Cazh and MrCream,
	 * and this goes red while the wedge stays green (re-run 2026-10-15). The note used to
	 * start from 3156,3497, which was Crispin's tile before the Exchange was re-staged and
	 * then before the queue was moved off the way in from the north arch; a mutation has to
	 * start from a tile the record is on, so re-choose it whenever he moves.
	 */
	@Test
	public void theCrewKeepsItsDistanceFromEverybodyElse()
	{
		List<String> violations = new ArrayList<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			for (EntityDefinition other : shippedRegion())
			{
				if (other.isCameo())
				{
					continue;
				}
				int distance = RenderPolicy.tileDistance(
					cameo.getWorldLocation(), other.getWorldLocation());
				if (distance < MIN_SEPARATION_TILES)
				{
					violations.add(cameo.getName() + " is " + distance + " tile(s) from "
						+ other.label());
				}
			}
		}

		assertTrue("cameo spacing violation(s): " + violations, violations.isEmpty());
	}

	/**
	 * They face one way, and that way is the courtyard.
	 *
	 * <p>Measured rather than eyeballed. The client's orientation convention is
	 * {@code 0 = south, 512 = west, 1024 = north, 1536 = east} (read off
	 * {@code CitizenWalk.STEP_ORIENTATION}, which maps a step of {@code dx=0, dy=-1}
	 * to 0 and {@code dx=+1, dy=0} to 1536), so an orientation's facing vector is
	 * {@code (-sin θ, -cos θ)} with {@code θ = 2π · o / 2048}. The dot product of
	 * that with the unit vector towards the GE centre has to be strongly positive:
	 * 0.9 is a cone of about 26 degrees, so a cameo that faced north — which is what
	 * an unset {@code baseOrientation} would mean — comes out at roughly -1 and fails
	 * hard.
	 *
	 * <p>It used to demand six <i>different</i> facings as well, each aimed at the centre
	 * from its own tile. A crew posted up together faces the same way, so now all six
	 * share one orientation, and each of them still has to be looking at the courtyard
	 * along it. Mutations: turn Rob alone to 1664 and the shared-facing assertion goes red;
	 * turn all six to 1536 (east) and the courtyard one does, at 0.71 from the king.
	 */
	@Test
	public void theCrewFacesTheCourtyardAsOne()
	{
		List<String> violations = new ArrayList<>();
		Set<Integer> facings = new TreeSet<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			facings.add(cameo.getOrientation());
		}
		assertEquals("the crew faces one way, and these are the ways it faces: " + facings,
			1, facings.size());

		for (EntityDefinition cameo : shippedCameos())
		{
			WorldPoint tile = cameo.getWorldLocation();
			double toCentreX = GE_CENTRE.getX() - tile.getX();
			double toCentreY = GE_CENTRE.getY() - tile.getY();
			double length = Math.hypot(toCentreX, toCentreY);
			assertTrue("a cameo standing on the GE centre has no direction to face", length > 0);

			double theta = 2 * Math.PI * cameo.getOrientation() / 2048.0;
			double facingX = -Math.sin(theta);
			double facingY = -Math.cos(theta);

			double alignment = (facingX * toCentreX + facingY * toCentreY) / length;
			if (alignment < 0.9)
			{
				violations.add(String.format("%s faces %d, which is %.2f aligned with the courtyard "
						+ "(needs 0.90)", cameo.getName(), cameo.getOrientation(), alignment));
			}
		}

		assertTrue("cameo facing violation(s): " + violations, violations.isEmpty());
	}

	// --- Honesty -------------------------------------------------------------

	/**
	 * The record text has to be affectionate without claiming to be the person.
	 *
	 * <p>Three requirements, and each has a failure mode with a name. Every cameo
	 * needs an {@code examineText}, or {@code CitizenLabel.examineMessage} prints the
	 * plugin's disclaimer and nothing else and the player learns nothing. That text
	 * has to say outright that it is a likeness and not a player, because "Rob" over
	 * a White Knight model at the Grand Exchange is otherwise indistinguishable from
	 * an account name. And nothing may claim the person is <i>present</i> — the
	 * difference between a tribute and an impersonation.
	 */
	@Test
	public void everyCameoExamineTextSaysItIsALikenessAndNotAPlayer()
	{
		List<String> violations = new ArrayList<>();

		// Phrasings that would turn a tribute into a claim about a real account.
		List<String> forbidden = Arrays.asList(
			"is here", "is online", "logged in", "my account", "his account", "her account",
			"real player", "an actual player");

		for (EntityDefinition cameo : shippedCameos())
		{
			String examine = cameo.getExamineText();
			if (examine == null || examine.trim().isEmpty())
			{
				violations.add(cameo.getName() + " has no examine text");
				continue;
			}

			String lower = examine.toLowerCase();

			if (!lower.contains("likeness") && !lower.contains("cameo"))
			{
				violations.add(cameo.getName() + " does not say what it is: '" + examine + "'");
			}

			if (!lower.contains("not a player"))
			{
				violations.add(cameo.getName() + " does not disclaim being a player: '" + examine + "'");
			}

			for (String phrase : forbidden)
			{
				if (lower.contains(phrase))
				{
					violations.add(cameo.getName() + " implies the person is present ('" + phrase
						+ "'): '" + examine + "'");
				}
			}

			// The plugin's own disclaimer still has to be the last word, whatever the
			// authored text says.
			String message = CitizenLabel.examineMessage(cameo);
			if (!message.contains("not a real NPC"))
			{
				violations.add(cameo.getName() + " loses the plugin disclaimer: " + message);
			}
			if (!message.contains(cameo.getName()))
			{
				violations.add(cameo.getName() + " is not named in its own examine line: " + message);
			}
		}

		assertTrue("cameo text violation(s): " + violations, violations.isEmpty());
	}

	/**
	 * Each has one short line, in character.
	 *
	 * <p>Cameos are the one part of the dataset where every citizen talks, so the cap
	 * matters: six characters shouting at once in the busiest room in the game is the
	 * overhead-text spam that was the predecessor's loudest complaint. One line each
	 * keeps them inside the same cadence and the same
	 * {@code maxConcurrentRemarks} cap as everybody else.
	 */
	@Test
	public void everyCameoHasExactlyOneShortRemark()
	{
		List<String> violations = new ArrayList<>();

		for (EntityDefinition cameo : shippedCameos())
		{
			String[] remarks = cameo.getRemarks();
			if (remarks.length != 1)
			{
				violations.add(cameo.getName() + " has " + remarks.length + " remark(s), expected 1");
				continue;
			}

			if (remarks[0].length() > 40)
			{
				violations.add(cameo.getName() + "'s remark is " + remarks[0].length()
					+ " characters — overhead text, not dialogue: '" + remarks[0] + "'");
			}

			assertNotNull("a cameo with a remark must have something to mute",
				CitizenRemarks.forDefinition(cameo));
		}

		assertTrue("cameo remark violation(s): " + violations, violations.isEmpty());
	}

	// --- The opt-in ----------------------------------------------------------

	/**
	 * The default, and it is the whole reason the feature is allowed to exist.
	 *
	 * <p>Asserted on the interface's own {@code default} method rather than on a
	 * fake, because that method <i>is</i> the shipped default: a fresh install and a
	 * hub reviewer both read exactly this value.
	 */
	@Test
	public void theCameosSettingIsOffByDefault()
	{
		LivelyCitiesConfig shipped = new LivelyCitiesConfig()
		{
		};

		assertFalse("cameos must be opt-in — player-shaped content at the Grand Exchange is "
				+ "exactly what got the predecessor plugin disabled",
			shipped.cameos());

		assertFalse("and the test fake must inherit that default rather than opting in for "
				+ "convenience", new FakeConfig().cameos());
	}

	/**
	 * The setting has to say, where the user reads it, what a user or a hub reviewer must
	 * know before ticking it. It used to be a paragraph, held to over 300 characters; the
	 * owner asked for short tooltips on 2026-12-30, so the essentials stay here and the rest
	 * is held to the details page by the test below.
	 */
	@Test
	public void theCameosSettingDescriptionSaysWhatItAddsAndWhyItIsOff()
	{
		String lower = LivelyCitiesConfig.CAMEOS_DESCRIPTION.toLowerCase();

		assertTrue("it must say where they are", lower.contains("grand exchange"));
		assertTrue("it must say how many", lower.contains("six"));
		assertTrue("it must say what they look like", lower.contains("player-shaped"));
		assertTrue("it must say they are not players", lower.contains("not real players"));
		assertTrue("it must say being off is the default", lower.contains("switched off by default"));
		assertTrue("it must say whose likenesses they are", lower.contains("friend"));

		assertTrue("the label itself must not bury it — it is one row in a list of checkboxes",
			LivelyCitiesConfig.CAMEOS_NAME.toLowerCase().contains("cameo"));
		assertTrue("and the label should say it is off, because a reviewer reads labels first",
			LivelyCitiesConfig.CAMEOS_NAME.toLowerCase().contains("off by default"));
	}

	/**
	 * What the details page says they are dressed as has to be what they are dressed as.
	 *
	 * <p>The check above pins the phrases that make the text honest about the
	 * <i>feature</i>, and it went on passing for a description that said "a barbarian"
	 * after Peter had stopped being one — because it never looked at the costume list.
	 * That list is the concrete half of the promise: the abstract half ("player-shaped",
	 * "off by default") is what a reviewer skims, and the costume list is what a user
	 * checks against what they can see standing at the bank.
	 *
	 * <p>Derived from the roster rather than restated. {@link #COSTUMES} maps an NPC
	 * body to the word the description uses for it, including bodies that are no longer
	 * worn — so a retired costume is asserted <i>absent</i> by the same table that
	 * asserts the current ones present, and "barbarian" cannot come back into the string
	 * any more than {@code NpcID.BARBARIAN} can come back into the data.
	 */
	@Test
	public void theDetailsPageNamesTheCostumesTheCameosActuallyWear() throws IOException
	{
		String details = new String(
			Files.readAllBytes(new File("docs/DETAILS.md").toPath()), StandardCharsets.UTF_8);
		int from = details.indexOf("**Friend cameos**");
		assertTrue("no cameos paragraph", from >= 0);
		String lower = details.substring(from, details.indexOf("\n\n", from))
			.toLowerCase().replaceAll("\\s+", " ");
		assertTrue("it must say the city checkbox applies too",
			lower.contains("grand exchange checkbox"));

		Set<Integer> worn = new HashSet<>();
		for (EntityDefinition cameo : shippedCameos())
		{
			worn.add(cameo.getNpcAppearanceId());
		}
		assertEquals("one body per cameo", EXPECTED.length, worn.size());

		List<String> violations = new ArrayList<>();

		for (Map.Entry<Integer, String> costume : COSTUMES.entrySet())
		{
			boolean mentioned = lower.contains(costume.getValue());
			if (worn.contains(costume.getKey()) && !mentioned)
			{
				violations.add("a cameo wears NpcID " + costume.getKey()
					+ " but the description never says \"" + costume.getValue() + "\"");
			}
			if (!worn.contains(costume.getKey()) && mentioned)
			{
				violations.add("the description still says \"" + costume.getValue()
					+ "\", but no cameo wears NpcID " + costume.getKey() + " any more");
			}
		}

		for (int body : worn)
		{
			if (!COSTUMES.containsKey(body))
			{
				violations.add("NpcID " + body + " is worn by a cameo and has no word in the "
					+ "costume table — add one, and put it in the description");
			}
		}

		assertTrue("cameo costume violation(s): " + violations, violations.isEmpty());
	}

	/**
	 * The word the settings description uses for each cameo body, and for the one it
	 * used to use.
	 *
	 * <p>Retired entries stay. {@code NpcID.BARBARIAN} is here precisely because it is
	 * not worn: the assertion above reads this table in both directions, so leaving a
	 * dead costume in the string fails as loudly as leaving a live one out.
	 */
	private static final Map<Integer, String> COSTUMES = costumes();

	private static Map<Integer, String> costumes()
	{
		Map<Integer, String> words = new TreeMap<>();
		words.put(NpcID.YOUNG_DARK_WIZARD, "wizard");        // Cazh
		words.put(NpcID.MISC_SAILOR, "sailor");              // Gunnar
		words.put(NpcID.CORSCURS_LORD_MARSHAL, "soldier");   // Peter
		words.put(NpcID.ROGUE, "rogue");                     // Sludgellama
		words.put(NpcID.KINGLATHAS_VIS, "a king");           // MrCream; "king" is in "looking"
		words.put(NpcID.WHITE_KNIGHT, "white knight");       // Rob
		words.put(NpcID.BARBARIAN, "barbarian");             // retired — see the javadoc
		words.put(NpcID.HOBBES_THE_BUTLER, "butler");        // retired, MrCream's until 2026-10-15
		return Collections.unmodifiableMap(words);
	}

	// --- The lint ------------------------------------------------------------

	/**
	 * Every cameo in the data is tagged {@link Theme#CAMEO} in {@link EntityTheme},
	 * and nothing else is.
	 *
	 * <p>This is the join between the dataset and the placement lint, and without it
	 * the lint would be honest about six citizens and blind to a seventh. Both
	 * directions are checked: an untagged cameo would be {@link Theme#GENERIC}, which
	 * is compatible with every region, so it could be copied into Varrock square
	 * unnoticed — and a tagged non-cameo would be a citizen that mysteriously may only
	 * stand at the Grand Exchange.
	 */
	@Test
	public void theCameoThemeTableAndTheDatasetsOwnFlagAgreeExactly()
	{
		Set<String> flaggedInData = new TreeSet<>();
		Set<String> taggedAsCameo = new TreeSet<>();

		for (ShippedCitizens.Entry citizen : ShippedCitizens.all())
		{
			if (citizen.cameo)
			{
				flaggedInData.add(citizen.uuid);
			}
			if (EntityTheme.themeOf(citizen.uuid) == Theme.CAMEO)
			{
				taggedAsCameo.add(citizen.uuid);
			}
		}

		assertEquals("the dataset's cameo count", EXPECTED.length, flaggedInData.size());
		assertEquals("every cameo has to be themed CAMEO and nothing else may be",
			flaggedInData, taggedAsCameo);
	}

	/**
	 * The poison property {@link Theme#CAMEO} depends on: it is mapped to exactly one
	 * city.
	 *
	 * <p>Mapped to none and it would behave like {@link Theme#UNIQUE_BOSS} — flagged
	 * everywhere, including at home, and the shipped dataset would fail its own lint.
	 * Mapped to two or more and a cameo becomes copy-pasteable into a second city,
	 * which is how six in-jokes become the "fake players" the content rules forbid.
	 * The mirror of {@code PlacementLintTest.noCityIsEverMappedToTheUniqueBossTheme}.
	 */
	@Test
	public void theCameoThemeMapsToExactlyOneCityAndItIsTheGrandExchange()
	{
		List<String> cities = new ArrayList<>();
		for (City city : City.values())
		{
			if (CityTheme.of(city) == Theme.CAMEO)
			{
				cities.add(city.getLabel());
			}
		}

		assertEquals("Theme.CAMEO must be compatible with exactly one city: " + cities,
			1, cities.size());
		assertEquals(City.GRAND_EXCHANGE.getLabel(), cities.get(0));

		// And the rule it buys, stated directly rather than left to the lint.
		assertTrue("a cameo belongs at the Grand Exchange",
			PlacementCompatibility.isCompatible(Theme.CAMEO, CityTheme.of(City.GRAND_EXCHANGE)));
		assertFalse("a cameo does not belong in Varrock square",
			PlacementCompatibility.isCompatible(Theme.CAMEO, CityTheme.of(City.VARROCK)));
		assertTrue("and an ordinary townsperson is still welcome at the Grand Exchange — "
				+ "Walt the cook is GENERIC and lives in the same file",
			PlacementCompatibility.isCompatible(Theme.GENERIC, CityTheme.of(City.GRAND_EXCHANGE)));
	}

	/**
	 * A human-readable roll call, printed for review, backed by an assertion so it
	 * cannot drift from what the tests above checked.
	 */
	@Test
	public void printsTheCameoRosterForHumanReview()
	{
		TreeMap<String, String> rows = new TreeMap<>();

		System.out.println("Lively Cities cameos — region " + GRAND_EXCHANGE_REGION
			+ " (Grand Exchange), behind the `cameos` setting, default off");
		System.out.println("name          tile          npc    facing  animation        remark");

		for (EntityDefinition cameo : shippedCameos())
		{
			String row = String.format("%-13s %d,%-8d %-6d %-7d %-16s %s",
				cameo.getName(),
				cameo.getWorldLocation().getX(),
				cameo.getWorldLocation().getY(),
				cameo.getNpcAppearanceId(),
				cameo.getOrientation(),
				cameo.getIdleAnimation() == null ? "-" : cameo.getIdleAnimation().name(),
				cameo.getRemarks().length == 0 ? "-" : cameo.getRemarks()[0]);
			rows.put(cameo.getName(), row);
		}

		for (String row : rows.values())
		{
			System.out.println(row);
		}

		assertEquals("every cameo needs a row", EXPECTED.length, rows.size());
	}

	// --- fixtures ------------------------------------------------------------

	private static List<EntityDefinition> shippedRegion()
	{
		RegionDefinition region = new RegionDataLoader(TestGson.injected())
			.loadRegion(GRAND_EXCHANGE_REGION);
		assertNotNull("region " + GRAND_EXCHANGE_REGION + " failed to load", region);
		return region.getEntities();
	}

	/**
	 * The cameos, read out of the whole shipped dataset rather than out of the one
	 * file they are expected to be in — so a cameo that got copied into another region
	 * turns up here and fails the placement assertions, instead of being invisible to
	 * this file.
	 */
	private static List<EntityDefinition> shippedCameos()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<EntityDefinition> out = new ArrayList<>();

		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertNotNull("region " + regionId + " failed to load", region);
			for (EntityDefinition entity : region.getEntities())
			{
				if (entity.isCameo())
				{
					out.add(entity);
				}
			}
		}

		return out;
	}

	private static EntityDefinition byName(List<EntityDefinition> entities, String name)
	{
		for (EntityDefinition entity : entities)
		{
			if (name.equals(entity.getName()))
			{
				return entity;
			}
		}
		return null;
	}

	/**
	 * The two cache facts the pose admission rule is written in terms of.
	 *
	 * <p>{@link #standOfNpcCount} is how many NPC definitions in the 1.12.36 cache name
	 * {@link #animationId} as their {@code stand}. Zero is a legitimate value and is not
	 * a failure on its own — {@code HUMAN_SMUG_IDLE} is admitted on its name.
	 */
	private static final class PoseEvidence
	{
		final int animationId;
		final String gamevalName;
		final int standOfNpcCount;

		PoseEvidence(int animationId, String gamevalName, int standOfNpcCount)
		{
			this.animationId = animationId;
			this.gamevalName = gamevalName;
			this.standOfNpcCount = standOfNpcCount;
		}

		/** The admission rule itself, executable. */
		boolean isAPose()
		{
			return gamevalName.endsWith("_READY")
				|| gamevalName.endsWith("_IDLE")
				|| gamevalName.startsWith("EMOTE_") && gamevalName.endsWith("_LOOP")
				|| standOfNpcCount > 0;
		}

		@Override
		public String toString()
		{
			return gamevalName + " (" + animationId + "), stand of " + standOfNpcCount + " NPC(s)";
		}
	}

	/**
	 * Which of the eight compass points (0 north, clockwise) an orientation faces, or
	 * {@code -1} if it faces between two of them. Entourage's
	 * {@code FormationSlotTest} pins the relation {@code orientation == ((point + 4) %
	 * 8) * 256}; this is its inverse.
	 */
	private static int compassPointOf(int orientation)
	{
		if (orientation < 0 || orientation >= 2048 || orientation % 256 != 0)
		{
			return -1;
		}
		return (orientation / 256 + 4) % 8;
	}

	/** One friend's place in the wedge: eighths clockwise of the heading, and tiles out. */
	private static final class Station
	{
		final int turn;
		final int rank;

		Station(int turn, int rank)
		{
			this.turn = turn;
			this.rank = rank;
		}
	}

	/** One expected cameo, written out by hand. */
	private static final class Cameo
	{
		final String name;
		final String uuid;
		final int x;
		final int y;
		final int npcId;
		final int orientation;
		final String animation;

		Cameo(String name, String uuid, int x, int y, int npcId, int orientation, String animation)
		{
			this.name = name;
			this.uuid = uuid;
			this.x = x;
			this.y = y;
			this.npcId = npcId;
			this.orientation = orientation;
			this.animation = animation;
		}
	}
}
