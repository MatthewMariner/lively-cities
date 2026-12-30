package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class LivelyAnimationTest
{
	@Test
	public void resolvesNamesToTheirGameIds()
	{
		// Deliberately spread across the table rather than three neighbours, so
		// a truncated or reordered enum shows up.
		assertEquals(1248, LivelyAnimation.fromName("Fletching").getId());
		assertEquals(808, LivelyAnimation.fromName("HumanIdle").getId());
		assertEquals(10060, LivelyAnimation.fromName("SuzieIdle").getId());
		assertEquals(99, LivelyAnimation.fromName("DwarfMining").getId());
		assertEquals(6539, LivelyAnimation.fromName("WerewolfIdle").getId());
	}

	/**
	 * The one constant this project added rather than inheriting.
	 *
	 * <p>{@code HumanLeanReady} is 916, which
	 * {@code javap -p -constants net.runelite.api.gameval.AnimationID} on the 1.12.36
	 * jar names {@code HUMAN_LEAN_READY} — the pose rather than
	 * {@code HUMAN_LEAN = 915}, which is the transition into it. Pinned here because
	 * it is the only entry in the table with no upstream provenance (see
	 * {@code NOTICE}) and because a {@code _READY} id is the difference between a
	 * loopable idle and an animation that plays once and stops.
	 */
	@Test
	public void theOneLocallyAddedAnimationIsTheHumanLeanReadyPose()
	{
		assertNotNull(LivelyAnimation.fromName("HumanLeanReady"));
		assertEquals("gameval AnimationID.HUMAN_LEAN_READY",
			916, LivelyAnimation.fromName("HumanLeanReady").getId());
		assertNull("HUMAN_LEAN (915) is the transition, and is deliberately not in the table",
			byId(915));
	}

	/**
	 * The seven constants the set pieces added, each pinned to the gameval constant it was
	 * built from and to the framemap {@code ct seq} read off the cache (0 for all seven).
	 * {@code HumanPumpSink} is the seventh, added with the Falador water queue's pumper.
	 *
	 * <p>The id is what makes a name mean something, so it is asserted per name; the
	 * framemap is asserted here as well as swept by {@code AnimationSkeletonTest}
	 * because that sweep only complains about a mismatch between a citizen's two
	 * animations, and a figure playing one of these as its idle still pairs it with
	 * {@code HumanWalk}, so the sweep alone would not notice one of them moving off framemap
	 * 0. Mutation: change {@code CheerLoop}
	 * to 195 and the first assertion goes red; delete its {@code AnimationSkeletons} row
	 * and {@code everyAnimationConstantHasAFramemap} and the third assertion both do;
	 * set it to 244 (on the denylist) and
	 * {@link #noShippedAnimationIsOnTheSmoothingDenylist} does.
	 */
	@Test
	public void theSetPieceAnimationsAreTheirGamevalIdsOnThePlayerSkeleton()
	{
		Object[][] expected = {
			{"ProtestReady", 2797}, // HUMAN_PROTEST_READY
			{"ProtesterReady", 9018}, // DH_VEX_READY
			{"ProtesterWalk", 9017}, // DH_VEX_WALK
			{"CheerLoop", 196}, // EMOTE_CHEER_LOOP
			{"AngryLoop", 193}, // EMOTE_ANGRY_LOOP
			{"WaveLoop", 197}, // EMOTE_WAVE_LOOP
			{"HumanPumpSink", 3624}, // HUMAN_PUMP_SINK
		};

		for (Object[] row : expected)
		{
			LivelyAnimation animation = LivelyAnimation.fromName((String) row[0]);
			assertNotNull(row[0] + " is not in the enum", animation);
			assertEquals(row[0] + " id", (int) (Integer) row[1], animation.getId());
			assertEquals(row[0] + " framemap", (Integer) AnimationSkeletons.HUMAN,
				AnimationSkeletons.framemapOf(animation));
		}
		assertEquals("seven constants, none of them a duplicate of an older id", 7, expected.length);
		for (Object[] row : expected)
		{
			int count = 0;
			for (LivelyAnimation animation : LivelyAnimation.values())
			{
				if (animation.getId() == (Integer) row[1])
				{
					count++;
				}
			}
			// ChildWalk and ChildIdle already hold 189 and 195, the neighbouring emote
			// loops; an id two names share is ambiguous to anything looking one up by id.
			assertEquals(row[0] + " shares its id with another constant", 1, count);
		}
	}

	/**
	 * The eight multicannon turns, each pinned to its gameval {@code AnimationID} constant,
	 * to the id {@code ct seq} read off the cache, and to framemap 759, listed in compass
	 * order — the order an {@code animationCycle} has to name them in for the barrel to
	 * turn continuously (see the comment above them in {@link LivelyAnimation} for the
	 * frame decode behind that).
	 *
	 * <p>Mutation: setting {@code McannonETurn} to 517 turned the id assertions red;
	 * deleting its {@code AnimationSkeletons} row turned the framemap assertion and
	 * {@code everyAnimationConstantHasAFramemap} red; giving it 244, which is on the
	 * denylist, turned {@link #noShippedAnimationIsOnTheSmoothingDenylist} red.
	 */
	@Test
	public void theCannonTurnsAreTheirGamevalIdsOnTheCannonSkeleton()
	{
		Object[][] expected = {
			{"McannonNTurn", net.runelite.api.gameval.AnimationID.MCANNON_N_TURN, 514},
			{"McannonNeTurn", net.runelite.api.gameval.AnimationID.MCANNON_NE_TURN, 515},
			{"McannonETurn", net.runelite.api.gameval.AnimationID.MCANNON_E_TURN, 516},
			{"McannonSeTurn", net.runelite.api.gameval.AnimationID.MCANNON_SE_TURN, 517},
			{"McannonSTurn", net.runelite.api.gameval.AnimationID.MCANNON_S_TURN, 518},
			{"McannonSwTurn", net.runelite.api.gameval.AnimationID.MCANNON_SW_TURN, 519},
			{"McannonWTurn", net.runelite.api.gameval.AnimationID.MCANNON_W_TURN, 520},
			{"McannonNwTurn", net.runelite.api.gameval.AnimationID.MCANNON_NW_TURN, 521},
		};

		for (Object[] row : expected)
		{
			LivelyAnimation animation = LivelyAnimation.fromName((String) row[0]);
			assertNotNull(row[0] + " is not in the enum", animation);
			assertEquals(row[0] + " is its gameval constant", (int) (Integer) row[1], animation.getId());
			assertEquals(row[0] + " is the id `ct seq` read", (int) (Integer) row[2], animation.getId());
			assertEquals(row[0] + " framemap", (Integer) AnimationSkeletons.MULTICANNON,
				AnimationSkeletons.framemapOf(animation));
			assertEquals(row[0] + " shares its id with another constant", animation, byId(animation.getId()));
		}
	}

	/**
	 * The constant the cameo crew added: Rob's White Knight's own stand.
	 *
	 * <p>{@code AnimationID.HUMAN_DH_WEAPON_READY} is 2561 by {@code javap -constants} on
	 * the 1.13.2 jar, and {@code ct seq 2561} reads framemap 0. The framemap is asserted
	 * here for the same reason as the set pieces' above: Rob has no move animation, so
	 * {@code AnimationSkeletonTest}'s idle-against-move sweep has nothing to compare it
	 * with. Mutation: change it to 2562 ({@code HUMAN_DH_WEAPON_WALK}, the walk) and the
	 * first assertion goes red; delete its {@code AnimationSkeletons} row and the second
	 * does, with {@code everyAnimationConstantHasAFramemap}.
	 */
	@Test
	public void theCrewsTwoHandedStandIsTheWhiteKnightsOwn()
	{
		assertEquals("gameval AnimationID.HUMAN_DH_WEAPON_READY",
			2561, LivelyAnimation.fromName("TwoHandedReady").getId());
		assertEquals("TwoHandedReady framemap", (Integer) AnimationSkeletons.HUMAN,
			AnimationSkeletons.framemapOf(LivelyAnimation.TwoHandedReady));
		assertEquals("one name for the id", LivelyAnimation.TwoHandedReady, byId(2561));
	}

	private static LivelyAnimation byId(int id)
	{
		for (LivelyAnimation animation : LivelyAnimation.values())
		{
			if (animation.getId() == id)
			{
				return animation;
			}
		}
		return null;
	}

	@Test
	public void unknownAndEmptyNamesResolveToNullInsteadOfThrowing()
	{
		assertNull(LivelyAnimation.fromName(null));
		assertNull(LivelyAnimation.fromName(""));
		assertNull(LivelyAnimation.fromName("   "));
		assertNull(LivelyAnimation.fromName("PolishingTheBrasswork"));
		// Case matters: the dataset uses the exact constant names.
		assertNull(LivelyAnimation.fromName("fletching"));
	}

	@Test
	public void tolerateSurroundingWhitespace()
	{
		assertEquals(LivelyAnimation.Fletching, LivelyAnimation.fromName("  Fletching  "));
	}

	/**
	 * The load-bearing one. The dataset stores animations by name, so a name it
	 * uses that the enum does not carry means a citizen renders frozen — and
	 * nothing else in the build would notice.
	 */
	@Test
	public void everyAnimationNameInTheShippedDatasetResolves()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());

		List<String> missing = new ArrayList<>();
		TreeSet<String> seen = new TreeSet<>();

		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertNotNull("region " + regionId + " failed to load", region);

			for (EntityDefinition entity : region.getEntities())
			{
				// A definition only carries a resolved animation, so an
				// unresolved name would have shown up as null here. Cross-check
				// against the raw name via the enum directly.
				if (entity.getIdleAnimation() != null)
				{
					seen.add(entity.getIdleAnimation().name());
				}
				if (entity.getMoveAnimation() != null)
				{
					seen.add(entity.getMoveAnimation().name());
				}
				for (LivelyAnimation entry : entity.getAnimationCycle())
				{
					seen.add(entry.name());
				}
			}
		}

		for (String name : ShippedAnimationNames.all())
		{
			if (LivelyAnimation.fromName(name) == null)
			{
				missing.add(name);
			}
		}

		assertTrue("animation names used by the dataset but absent from the enum: " + missing,
			missing.isEmpty());

		// Sanity: 62 distinct idleAnimation names, 19 distinct moveAnimation names and 8
		// animationCycle entries across the 27 files, overlapping on BeeIdle alone -> 88
		// distinct (54 idles and 72 before the set pieces, 60 and 78 before Draynor's, 61
		// and 79 before the cameo crew, 62 and 80 before the cannon turned, below).
		// A drop here means definitions stopped resolving names.
		//
		// The history, because a number that only ever moves without explanation is
		// not evidence of anything. It was 81 before the six cameos, which brought in
		// Alching, Flex and HumanLeanReady as idle poses; the other three (Fishing,
		// Think, HumanIdle — and LectorIdle) were already in use elsewhere in the
		// dataset. It went 84 -> 89 when the video pass corrected the wrong gaits and
		// re-posed seven figures: the moves gained GoblinWalk, PenguinWalk and
		// KittenWalk (+3), the idles gained DrunkPlayerReady, VarrockTrampReady,
		// NervousIdle, SlapHead, MageReady, ArmsCrossedReady and HumanSmugIdle (+7)
		// and lost HalfLayingDown, CurledUp, Crying, Alching and Flex, which nothing
		// else used (-5). It stayed at 89 through the skeleton pass, which was
		// arithmetic rather than luck: the idles lost ChildIdle and gained
		// GnomeChildReady (0), the moves lost ChildWalk and gained GnomeChildWalk (0).
		//
		// 89 -> 72 is the nine-city cut on 2026-08-24, and it is the first move that
		// is subtraction rather than editing: seventeen names left because every
		// record using them left. They were the animal and monster vocabulary of the
		// fifteen removed places — DwarfMining, GoblinFishIdle/Walk, MoleIdle/Walk,
		// MonkeyIdle/Walk, PuffinIdle/Walk, SwanIdle/Walk, TanglerootIdle/Walk,
		// TrollIdle/Walk and WerewolfIdle/Walk. HumanIdle stopped being an overlap
		// because the one record that carried it as a *move* — "Ol' Tony" in 9273,
		// Piscatoris — went with them; it is still a widely-used idle.
		//
		// 72 -> 78 is the Falador set pieces (NOTICE item 14) on 2026-10-14, six idles new
		// to the data and all on the constants added for them or already in the enum:
		// HumanPumpSink at the pump, ProtesterReady, ProtestReady, CheerLoop and AngryLoop
		// at the protest, and ChildStarJump beside the queue. Their walkers use HumanWalk
		// and HumanIdle, which were already counted.
		//
		// 78 -> 79 is Draynor's set pieces (same day): the tour guide at the manor gate
		// waves her group on with WaveLoop, which the scaffolding added for exactly this
		// and nothing had used yet. Everything else there plays an idle already counted.
		//
		// 79 -> 80 is the Grand Exchange cameo crew (2026-10-15): Rob stands on his White
		// Knight's own TwoHandedReady, added to the enum for him. The crew's other moves
		// change nothing here — MrCream left HumanLeanReady and Sludgellama NervousIdle,
		// and both are still the idle of townsfolk elsewhere.
		//
		// 80 -> 88 is the Falador protest's multicannon (2026-10-15), the first record to
		// carry an animationCycle: the eight McannonTurn names, in compass order, which
		// nothing had used. Both counts read the cycle, the raw JSON one through
		// ShippedAnimationNames and the resolved one through getAnimationCycle; mutation,
		// red when it was written: dropping the cycle from either left that count at 80.
		// Both were 88 until the town strays (NOTICE item 20) brought 13 new animation names.
		// 101 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 102 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("distinct animation names in the dataset", 111, ShippedAnimationNames.all().size());
		// 101 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 102 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("distinct animations resolved onto definitions", 111, seen.size());
	}

	/**
	 * The 23 animation ids RuneLite's core <b>Animation Smoothing</b> plugin
	 * refuses to interpolate, copied out of the 1.12.36 bytecode.
	 *
	 * <p>{@code AnimationSmoothingPlugin.isAnimationInterpolatable(int)} is a
	 * {@code lookupswitch} over exactly these, returning {@code false} for them and
	 * {@code true} for everything else — i.e. a <b>denylist</b>. That matters
	 * because it is the opposite of a whitelist, and the difference decides whether
	 * this plugin's citizens can be smoothed at all.
	 */
	private static final int[] SMOOTHING_DENYLIST = {
		244, 367, 1051, 3558, 4519, 4652, 5530, 5531, 5583, 5857, 6495, 6566,
		6818, 7898, 8266, 8267, 8270, 8271, 8499, 8977, 9450, 9493, 11291,
	};

	/**
	 * Whether the citizens can be smoothed at all — and the answer is yes, subject
	 * to the user having the plugin on.
	 *
	 * <p>The mechanism, disassembled from 1.12.36 rather than assumed:
	 * {@code AnimationController.getPackedFrame()} asks
	 * {@code client.getAnimationInterpolationFilter()}, and only packs the
	 * interpolation bits when that filter is non-null <i>and</i> returns true for
	 * the animation's id. The only thing in RuneLite that installs such a filter is
	 * the core Animation Smoothing plugin, which is {@code enabledByDefault =
	 * false}; the filter it installs is the denylist above. So:
	 *
	 * <ul>
	 *   <li>Animation Smoothing off — the filter is null, and nothing at all is
	 *       interpolated, ours included. Not something this plugin can change, and
	 *       not something it should: it is the same for every real NPC.</li>
	 *   <li>Animation Smoothing on — every id is interpolated unless it is on the
	 *       denylist, and this test is what says none of ours is.</li>
	 * </ul>
	 *
	 * <p>It is pinned as a test rather than written in a comment because the
	 * denylist is somebody else's file: an id added to it upstream that collides
	 * with one of ours would silently stop that citizen being smoothed, and this is
	 * the only place that would notice.
	 */
	@Test
	public void noShippedAnimationIsOnTheSmoothingDenylist()
	{
		List<String> clashes = new ArrayList<>();

		for (LivelyAnimation animation : LivelyAnimation.values())
		{
			for (int denied : SMOOTHING_DENYLIST)
			{
				if (animation.getId() == denied)
				{
					clashes.add(animation.name() + " (id " + denied + ")");
				}
			}
		}

		assertTrue("animation(s) RuneLite's Animation Smoothing plugin will not interpolate: "
			+ clashes, clashes.isEmpty());

		// The denylist itself, so a copy that lost entries cannot make this pass
		// by being empty.
		assertEquals("the 1.12.36 denylist has 23 entries", 23, SMOOTHING_DENYLIST.length);
	}
}
