package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Scripted dialogue: a region's {@code conversations}, said in order, one line a
 * slot, by named citizens, under every switch the random remarks answer to.
 *
 * <p><b>The script is a pure function of the chatter tick</b>, so most of these
 * tests record a transcript — which line started on which tick — and compare it
 * with {@code floorMod(tick / step - 1, n)} worked out by hand: the first slot after
 * a reset begins on tick {@code step} and says line 0. That is the property
 * the set pieces lean on: a mute, a despawn or the off switch can cost a line, but
 * none of them can put the script out of step, because there is nothing stored that
 * could drift. A full concurrent cap cannot cost one at all — scripted lines are exempt
 * from it, though they count towards it.
 *
 * <p>The speakers here carry no {@code remarks} of their own unless a test says
 * otherwise. That is the shape a queue or a protest is authored in, and it means
 * every bubble a speaker shows was put there by the conversation pass and by nothing
 * else.
 */
public class ConversationChatterTest
{
	private static final int VARROCK_NORTH = 12853;
	private static final WorldPoint PLAYER = new WorldPoint(3220, 3420, 0);

	private static final String MORNING = "Morning.";
	private static final String MOVING = "Is it moving?";
	private static final String TUESDAY = "Not since Tuesday.";

	private FakeClient client;
	private FakeRegions regions;
	private FakeConfig config;
	private EntityScene scene;
	private FakeWorldView view;

	private EntityDefinition first;
	private EntityDefinition second;
	private EntityDefinition third;

	@Before
	public void setUp()
	{
		client = new FakeClient();
		regions = new FakeRegions();
		config = new FakeConfig();
		scene = new EntityScene(client, regions, config, config.overrides());
		view = FakeWorldView.around(PLAYER, VARROCK_NORTH);

		first = regions.citizen(VARROCK_NORTH, 3221, 3420, 0);
		second = regions.citizen(VARROCK_NORTH, 3222, 3420, 0);
		third = regions.citizen(VARROCK_NORTH, 3223, 3420, 0);
	}

	/**
	 * The script, said in order, one line on the first tick of each slot, by the
	 * citizen the line names — and the line is the one the formula picks for that
	 * tick, not merely the next one.
	 *
	 * <p>Mutation: {@code CitizenChatter.lineIndexAt} returning 0 put "Morning." on
	 * every slot and this went red; so did replacing the slot test
	 * {@code floorMod(tick, step) != 0} with {@code false}, which said a line every
	 * tick; so did deleting the {@code Conversation.wire} call from
	 * {@code EntityScene.ensureBuilt}, which left the script with no speakers.
	 */
	@Test
	public void aScriptSaysOneLinePerSlotInOrderByTheCitizenItNames()
	{
		spawnQueue(6);

		assertNotNull("a speaker with no remarks still gets a holder, or nothing could draw its line",
			scene.wrapperFor(first).getRemarks());
		assertEquals("and it has nothing to say at random", 0, scene.wrapperFor(first).getRemarks().size());

		List<Said> transcript = record(60);

		assertEquals(Arrays.asList(
			new Said(6, first, MORNING),
			new Said(12, second, MOVING),
			new Said(18, third, TUESDAY),
			new Said(24, first, MORNING),
			new Said(30, second, MOVING),
			new Said(36, third, TUESDAY),
			new Said(42, first, MORNING),
			new Said(48, second, MOVING),
			new Said(54, third, TUESDAY),
			new Said(60, first, MORNING)), transcript);
	}

	/**
	 * <b>A script starts at its beginning</b>: the first line said after the chatter
	 * clock is reset is line 0, on the first scene and on every one after it — a
	 * login, a world hop, a teleport's loading screen.
	 *
	 * <p>Written because it did not. The clock is advanced before anything else in a
	 * tick, so the first slot to begin after a reset is the one on tick {@code step},
	 * and the line formula gave that slot line 1: every conversation opened on its
	 * reply, and the Falador protest on its second chant. The transcript in
	 * {@link #aScriptSaysOneLinePerSlotInOrderByTheCitizenItNames} had that pinned as
	 * correct.
	 *
	 * <p>Mutation: taking the {@code - 1} back out of {@code CitizenChatter.lineIndexAt}
	 * — red here (both scenes open on "Is it moving?") and in every transcript in this
	 * class.
	 */
	@Test
	public void theFirstLineSaidAfterAResetIsTheFirstLineOfTheScript()
	{
		spawnQueue(6);
		assertEquals("on the first scene", Arrays.asList(new Said(6, first, MORNING)), record(6));

		// Somewhere in the middle of the script, then a loading screen.
		runTicks(10);
		assertEquals(16, scene.getChatterTick());
		scene.invalidate("LOADING");
		assertEquals("the fixture has to reset the clock", 0, scene.getChatterTick());

		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);
		assertEquals("and on the scene after it", Arrays.asList(
			new Said(6, first, MORNING),
			new Said(12, second, MOVING)), record(12));
	}

	/**
	 * The hard off switch silences a conversation as it does a remark — and while it
	 * is off the script keeps time, so switching it back on picks up wherever the
	 * clock has got to rather than where the talking stopped.
	 *
	 * <p>Mutations: deleting the {@code return 0} after {@code silence(entities)} in
	 * {@code CitizenChatter.onGameTick} let the lines through with the switch off and
	 * this went red. Replacing {@link CitizenChatter#lineIndexAt} with a cursor that
	 * advanced only when a line was shown resumed on "Not since Tuesday." (the line
	 * after the last one said, at tick 12) instead of "Morning." (the line tick 42
	 * owns), and this went red.
	 */
	@Test
	public void theHardOffSwitchSilencesAConversationAndTheScriptKeepsTime()
	{
		spawnQueue(6);

		runTicks(13);
		assertTrue("the fixture has to be talking before the switch", scene.countTalking() > 0);

		config.setOverheadText(false);
		scene.onSettingsChanged(PLAYER, view);
		assertEquals("off is silence on the click", 0, scene.countTalking());

		for (int i = 0; i < 25; i++)
		{
			scene.onGameTick(PLAYER, view);
			assertEquals("no line may start with overhead text off (tick " + scene.getChatterTick() + ")",
				0, scene.countTalking());
		}
		assertEquals(38, scene.getChatterTick());

		config.setOverheadText(true);
		List<Said> transcript = record(6);

		assertEquals("the first line back is the one tick 42 owns", Arrays.asList(
			new Said(42, first, MORNING)), transcript);
	}

	/**
	 * A muted speaker's line is not shown, and the line after it is still said on
	 * its own slot rather than moving up to fill the gap.
	 *
	 * <p>Mutations: deleting the {@code muted.contains} check from
	 * {@code CitizenChatter.placeLine} (in {@code CitizenChatter.eligible} since
	 * 2026-12-06, shared with the water queues' complaints; re-run there, still red) put
	 * the muted citizen's line on screen and this went red; the advance-only-when-shown cursor described on
	 * {@link #theHardOffSwitchSilencesAConversationAndTheScriptKeepsTime} retried the
	 * muted line on every slot and this went red.
	 */
	@Test
	public void aMutedSpeakersLineIsSkippedWithoutShiftingTheLinesAfterIt()
	{
		spawnQueue(6);
		config.overrides().mute(second);

		List<Said> transcript = record(36);

		assertEquals(Arrays.asList(
			new Said(6, first, MORNING),
			new Said(18, third, TUESDAY),
			new Said(24, first, MORNING),
			new Said(36, third, TUESDAY)), transcript);
	}

	/**
	 * A speaker out of chatter range, or not on screen at all, is skipped the same
	 * way — the slot passes and the next line is on time.
	 *
	 * <p>Mutations: deleting the radius check from {@code CitizenChatter.placeLine}
	 * gave the far speaker its line and this went red. Deleting
	 * {@code !speaker.isActive()} there gave the hidden speaker a bubble over an
	 * empty tile and this went red too. Both checks moved into
	 * {@code CitizenChatter.eligible} on 2026-12-06, shared with the water queues'
	 * complaints, and both mutations were re-run there: still red.
	 */
	@Test
	public void aSpeakerOutOfRangeOrOffScreenIsSkippedAndTheScriptKeepsTime()
	{
		EntityDefinition far = regions.citizen(VARROCK_NORTH, 3232, 3420, 0);
		spawn(Arrays.asList(first, second, far), FakeRegions.conversation("far", 6,
			FakeRegions.line(first, MORNING),
			FakeRegions.line(second, MOVING),
			FakeRegions.line(far, TUESDAY)));
		config.setChatterRadius(5);

		assertTrue("the far one has to be on screen, or range is not what stops it",
			scene.wrapperFor(far).isActive());

		assertEquals(Arrays.asList(
			new Said(6, first, MORNING),
			new Said(12, second, MOVING),
			new Said(24, first, MORNING)), record(24));

		// Now off the screen rather than out of range: hidden, and despawned by the
		// visibility pass, which is the path a menu Hide takes.
		config.overrides().hide(second);
		scene.updateVisibility(PLAYER, view);
		assertFalse(scene.wrapperFor(second).isActive());

		assertEquals(Arrays.asList(
			new Said(42, first, MORNING)), record(24));
	}

	/**
	 * The chatter-interval dial paces the script: a script authored at one line every
	 * 6 ticks runs at one every 12 for a user who asked for half as much chatter.
	 *
	 * <p>Mutation: {@code CitizenChatter.conversationStepTicks} returning
	 * {@code everyTicks} unscaled said a line every 6 ticks at a 200-tick interval and
	 * this went red, in the transcript and in the arithmetic.
	 */
	@Test
	public void theChatterIntervalDialStretchesTheScript()
	{
		assertEquals("at the default interval a script runs as authored",
			6, CitizenChatter.conversationStepTicks(6, CitizenChatter.DEFAULT_ROLL_INTERVAL_TICKS));
		assertEquals("half the chatter, half the pace", 12, CitizenChatter.conversationStepTicks(6, 200));
		assertEquals("rounded, not truncated: 7 * 150 / 100 = 10.5", 11, CitizenChatter.conversationStepTicks(7, 150));
		assertEquals("never faster than a line every 3 ticks, however chatty the dial",
			3, CitizenChatter.conversationStepTicks(6, CitizenChatter.MIN_ROLL_INTERVAL_TICKS));
		assertEquals("and an impossible interval is clamped before it is used",
			3, CitizenChatter.conversationStepTicks(6, 0));
		assertEquals("the slowest script on the slowest dial",
			600, CitizenChatter.conversationStepTicks(100, CitizenChatter.MAX_ROLL_INTERVAL_TICKS));

		spawnQueue(6);
		config.setRemarkIntervalTicks(200);

		assertEquals(Arrays.asList(
			new Said(12, first, MORNING),
			new Said(24, second, MOVING),
			new Said(36, third, TUESDAY),
			new Said(48, first, MORNING)), record(48));
	}

	/**
	 * A conversation line is up for the user's dwell, but never more than two slots,
	 * so a fast script shows the line just said and at most the one before it.
	 *
	 * <p>Mutations: {@code CitizenChatter.conversationDwellTicks} returning the dwell
	 * alone left a 30-tick dwell on a 3-tick script up until the speaker's next turn
	 * and this went red; returning {@code 2 * step} alone held an 8-tick dwell for 40
	 * ticks on a 20-tick script and this went red.
	 */
	@Test
	public void aLineStaysUpForTheDwellButNeverLongerThanTwoSlots()
	{
		spawnQueue(3);
		config.setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS);
		assertEquals("two 3-tick slots, not the 30 ticks the dial asked for", 6, ticksUp(first));

		config.setRemarkDwellTicks(CitizenChatter.DEFAULT_DWELL_TICKS);
		ConversationChatterTest slow = new ConversationChatterTest();
		slow.setUp();
		slow.spawnQueue(20);
		assertEquals("a slow script is up for the dwell the user chose",
			CitizenChatter.DEFAULT_DWELL_TICKS, slow.ticksUp(slow.first));
	}

	/**
	 * A full cap never costs the script a line, and a scripted line still counts as
	 * somebody talking, so a random remark only starts into a total under the cap.
	 *
	 * <p>A cap of one and a street of twelve talkers on the chattiest cadence, so a
	 * random remark takes the two quiet ticks between lines whenever it can and is still
	 * up when the next slot comes round. Every slot tick must start its line regardless. And every random remark
	 * that starts must start onto an otherwise empty screen: with a cap of one, a random
	 * remark that leaves two bubbles up was admitted against a count that left a
	 * scripted line out.
	 *
	 * <p>Mutations: putting the cap check back on conversation lines in
	 * {@code CitizenChatter.placeLine} (refusing a line when {@code talking >= cap}) —
	 * red, slot ticks with a random bubble up said nothing. Dropping the
	 * {@code talking++} that follows a placed line — red, a random remark started beside
	 * the line on its own slot tick.
	 */
	@Test
	public void aFullCapNeverCostsTheScriptALineButTheLineStillCountsAsTalking()
	{
		List<EntityDefinition> crowd = regions.talkingCrowd(VARROCK_NORTH, 3218, 3418, 12);
		List<EntityDefinition> everyone = new ArrayList<>(crowd);
		everyone.add(first);
		everyone.add(second);
		everyone.add(third);
		spawn(everyone, queue(70));
		// The shortest dwell, so each line comes down two ticks before the next slot.
		// Those two ticks are the street's only way in: a line counts as talking, and
		// with a longer dwell than a slot the script would hold the one place forever
		// and there would be no contest to watch.
		config.setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS)
			.setRemarkDwellTicks(CitizenChatter.MIN_DWELL_TICKS)
			.setMaxConcurrentRemarks(1);

		// 7, not 10: the random rolls fall on fixed residues of the 10-tick interval,
		// and a slot length that was a multiple of it would only ever meet the few
		// talkers whose stagger happened to be 0. That version of this test passed
		// with the ordering reversed.
		int step = CitizenChatter.conversationStepTicks(70, CitizenChatter.MIN_ROLL_INTERVAL_TICKS);
		assertEquals(7, step);
		assertEquals("a line is up for five of the slot's seven ticks", 5, CitizenChatter.conversationDwellTicks(
			CitizenChatter.effectiveDwellTicks(CitizenChatter.MIN_DWELL_TICKS, CitizenChatter.MIN_ROLL_INTERVAL_TICKS),
			step));

		boolean[] crowdWasTalking = new boolean[crowd.size()];
		String[] speakerWas = new String[3];
		int linesStarted = 0;
		int randomStarted = 0;
		int slotsWithTheCapFull = 0;
		for (int t = 0; t < 4000; t++)
		{
			scene.onGameTick(PLAYER, view);
			int tick = scene.getChatterTick();

			boolean lineStarted = false;
			EntityDefinition[] speakers = {first, second, third};
			for (int s = 0; s < speakers.length; s++)
			{
				String now = scene.wrapperFor(speakers[s]).getRemarks().text();
				if (now != null && !now.equals(speakerWas[s]))
				{
					lineStarted = true;
				}
				speakerWas[s] = now;
			}

			boolean remarkStarted = false;
			int streetTalking = 0;
			for (int c = 0; c < crowd.size(); c++)
			{
				boolean now = scene.wrapperFor(crowd.get(c)).getRemarks().isTalking();
				remarkStarted |= now && !crowdWasTalking[c];
				crowdWasTalking[c] = now;
				streetTalking += now ? 1 : 0;
			}

			assertTrue("tick " + tick + ": the street never has more than the cap of one up",
				streetTalking <= 1);
			if (remarkStarted)
			{
				assertEquals("tick " + tick + ": a random remark started beside another bubble",
					1, scene.countTalking());
			}
			if (tick % step == 0)
			{
				assertTrue("tick " + tick + ": the slot's line was not said"
					+ (streetTalking > 0 ? " while the street held the cap" : ""), lineStarted);
				slotsWithTheCapFull += streetTalking > 0 && !remarkStarted ? 1 : 0;
			}
			linesStarted += lineStarted ? 1 : 0;
			randomStarted += remarkStarted ? 1 : 0;
		}

		assertTrue("the script has to get on screen, or this proves nothing: " + linesStarted, linesStarted > 50);
		assertTrue("and so does the street, or there was no contest: " + randomStarted, randomStarted > 50);
		assertTrue("slots have to come round with the cap already full, or the exemption was never needed: "
			+ slotsWithTheCapFull, slotsWithTheCapFull > 50);
	}

	/**
	 * Conversation lines count toward the concurrent cap, so the random remarks
	 * still stop at it when a set piece is talking — while the script itself, exempt
	 * from the cap, can take the total past it.
	 *
	 * <p>A cap of three, a street of twenty-four talkers and a three-tick script, so a
	 * line is up on most ticks. On every tick a random remark starts, the total it was
	 * admitted into, script included, has to end at or under the cap; the street alone
	 * never holds more than the cap; and the cap has to be seen binding with a scripted
	 * line in the total.
	 *
	 * <p>Mutation: dropping the {@code talking++} that follows a placed line in
	 * {@code CitizenChatter.onGameTick} let the street fill all three slots on top of
	 * the script's bubbles, and this went red. Putting the cap check back on
	 * conversation lines — red, the script never takes the total past three. Deleting
	 * the {@code remarks.size() == 0} skip from the random pass rolled for speakers
	 * with nothing of their own to say, and the pass threw on the empty array; this and
	 * three other tests here went red.
	 */
	@Test
	public void theCapStillBindsRandomRemarksAfterConversationLines()
	{
		List<EntityDefinition> crowd = regions.talkingCrowd(VARROCK_NORTH, 3218, 3418, 24);
		List<EntityDefinition> everyone = new ArrayList<>(crowd);
		everyone.add(first);
		everyone.add(second);
		everyone.add(third);
		spawn(everyone, queue(30));
		config.setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS)
			.setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS)
			.setMaxConcurrentRemarks(3);

		boolean[] crowdWasTalking = new boolean[crowd.size()];
		int boundWithTheScriptUp = 0;
		int scriptPastTheCap = 0;
		int scriptOnScreen = 0;
		for (int t = 0; t < 1000; t++)
		{
			scene.onGameTick(PLAYER, view);
			int tick = scene.getChatterTick();

			boolean remarkStarted = false;
			int streetTalking = 0;
			for (int c = 0; c < crowd.size(); c++)
			{
				boolean now = scene.wrapperFor(crowd.get(c)).getRemarks().isTalking();
				remarkStarted |= now && !crowdWasTalking[c];
				crowdWasTalking[c] = now;
				streetTalking += now ? 1 : 0;
			}

			int scriptTalking = 0;
			for (EntityDefinition speaker : new EntityDefinition[]{first, second, third})
			{
				scriptTalking += scene.wrapperFor(speaker).getRemarks().isTalking() ? 1 : 0;
			}
			scriptOnScreen += scriptTalking;

			int talking = scene.countTalking();
			assertEquals(streetTalking + scriptTalking, talking);
			assertTrue("tick " + tick + ": the street alone had " + streetTalking + " up against a cap of 3",
				streetTalking <= 3);
			if (remarkStarted)
			{
				assertTrue("tick " + tick + ": a random remark started into a total of " + talking
					+ ", script included, against a cap of 3", talking <= 3);
				boundWithTheScriptUp += talking == 3 && scriptTalking > 0 ? 1 : 0;
			}
			scriptPastTheCap += talking > 3 ? 1 : 0;
		}

		assertTrue("the cap has to bind with a scripted line in the total, or this proves nothing: "
			+ boundWithTheScriptUp, boundWithTheScriptUp > 10);
		assertTrue("and the script, which the cap does not refuse, has to have taken the total past it: "
			+ scriptPastTheCap, scriptPastTheCap > 0);
		assertTrue("and the script has to have been on screen throughout", scriptOnScreen > 500);
	}

	/**
	 * <b>A speaker who is still talking when its next line comes due is one bubble,
	 * not two.</b> The new line replaces the old one over the same head, so it adds
	 * nothing to the count the random remarks are admitted against.
	 *
	 * <p>A monologue — one citizen saying every line — on a 7-tick slot with a 9-tick
	 * dwell, so its bubble is always still up when the next line arrives, beside a
	 * street of twelve talkers and a cap of two. The screen then holds the speaker
	 * plus at most one random remark, and on a slot tick with the street quiet that
	 * one place is open: a remark rolled for that tick has to be able to take it.
	 *
	 * <p>Mutation: {@code placeLine} returning {@code true} instead of
	 * {@code !already}, which counted the speaker a second time on every slot tick
	 * and so refused every remark due on one, against a screen showing one bubble
	 * under a cap of two — red. No other test noticed: everywhere else the speakers
	 * take turns, and a line's dwell never outlasts its speaker's turn coming round.
	 */
	@Test
	public void aSpeakerStillTalkingWhenItsNextLineComesIsCountedOnce()
	{
		List<EntityDefinition> crowd = regions.talkingCrowd(VARROCK_NORTH, 3218, 3418, 12);
		List<EntityDefinition> everyone = new ArrayList<>(crowd);
		everyone.add(first);
		spawn(everyone, FakeRegions.conversation("monologue", 70,
			FakeRegions.line(first, MORNING),
			FakeRegions.line(first, MOVING),
			FakeRegions.line(first, TUESDAY)));
		config.setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS)
			.setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS)
			.setMaxConcurrentRemarks(2);

		int step = CitizenChatter.conversationStepTicks(70, CitizenChatter.MIN_ROLL_INTERVAL_TICKS);
		int dwell = CitizenChatter.conversationDwellTicks(CitizenChatter.effectiveDwellTicks(
			CitizenChatter.MAX_DWELL_TICKS, CitizenChatter.MIN_ROLL_INTERVAL_TICKS), step);
		assertTrue("the line has to outlast the slot, or the speaker is never talking when it comes due: "
			+ dwell + " against " + step, dwell > step);

		CitizenRemarks speaker = scene.wrapperFor(first).getRemarks();
		boolean[] crowdWasTalking = new boolean[crowd.size()];
		int slotsStillTalking = 0;
		int startedOnSuchASlot = 0;
		for (int t = 0; t < 4000; t++)
		{
			boolean wasTalking = speaker.isTalking();
			scene.onGameTick(PLAYER, view);
			int tick = scene.getChatterTick();

			boolean remarkStarted = false;
			int streetTalking = 0;
			for (int c = 0; c < crowd.size(); c++)
			{
				boolean now = scene.wrapperFor(crowd.get(c)).getRemarks().isTalking();
				remarkStarted |= now && !crowdWasTalking[c];
				crowdWasTalking[c] = now;
				streetTalking += now ? 1 : 0;
			}

			assertTrue("tick " + tick + ": the speaker is one bubble, so the street holds at most one",
				streetTalking <= 1);
			if (tick % step == 0 && wasTalking)
			{
				slotsStillTalking++;
				startedOnSuchASlot += remarkStarted ? 1 : 0;
			}
		}

		assertTrue("the speaker has to be mid-line when its slots come round, or this proves nothing: "
			+ slotsStillTalking, slotsStillTalking > 400);
		assertTrue("a remark due on a slot tick could not take the open place beside a speaker who was "
			+ "already talking — the speaker was counted twice", startedOnSuchASlot > 20);
	}

	/**
	 * A speaker that also has random remarks of its own never has a scripted line
	 * cut short by one: the random pass skips anybody already talking, and on a
	 * speaker that is what keeps the script on screen for its dwell.
	 *
	 * <p>The chattiest cadence, so the speaker's own roll comes due while its line is
	 * up on most cycles. With plain remarks that skip is unobservable — the dwell is
	 * always shorter than the interval, so nobody is ever due while talking — which is
	 * why it needed a test of its own once conversations existed.
	 *
	 * <p>Mutation: deleting the {@code remarks.isTalking()} skip from the random pass
	 * in {@code CitizenChatter.onGameTick} let the speaker's roll replace its line
	 * mid-dwell, and this went red.
	 */
	@Test
	public void aRandomRemarkNeverCutsAScriptedLineShort()
	{
		EntityDefinition chatty = regions.talker(VARROCK_NORTH, 3221, 3421, "Something else entirely.");
		spawn(Arrays.asList(chatty, second, third), FakeRegions.conversation("interrupted", 30,
			FakeRegions.line(chatty, MORNING),
			FakeRegions.line(second, MOVING),
			FakeRegions.line(third, TUESDAY)));
		config.setRemarkIntervalTicks(CitizenChatter.MIN_ROLL_INTERVAL_TICKS)
			.setRemarkDwellTicks(CitizenChatter.MAX_DWELL_TICKS)
			.setMaxConcurrentRemarks(CitizenChatter.MAX_MAX_CONCURRENT);

		int step = CitizenChatter.conversationStepTicks(30, CitizenChatter.MIN_ROLL_INTERVAL_TICKS);
		int dwell = CitizenChatter.conversationDwellTicks(CitizenChatter.effectiveDwellTicks(
			CitizenChatter.MAX_DWELL_TICKS, CitizenChatter.MIN_ROLL_INTERVAL_TICKS), step);
		assertEquals("a 3-tick slot, so the line is up for two of them", 6, dwell);

		CitizenRemarks remarks = scene.wrapperFor(chatty).getRemarks();
		String was = null;
		int lineStartedAt = Integer.MIN_VALUE;
		int scripted = 0;
		int random = 0;
		for (int t = 0; t < 3000; t++)
		{
			scene.onGameTick(PLAYER, view);
			int tick = scene.getChatterTick();
			String now = remarks.text();
			if (MORNING.equals(now) && !MORNING.equals(was))
			{
				lineStartedAt = tick;
				scripted++;
			}
			if ("Something else entirely.".equals(now) && !now.equals(was))
			{
				// On the tick the line comes down a remark may start; before it, never.
				assertTrue("tick " + tick + ": a random remark replaced the line said on tick " + lineStartedAt,
					tick - lineStartedAt >= dwell);
				random++;
			}
			was = now;
		}

		assertTrue("the speaker has to say its line: " + scripted, scripted > 50);
		assertTrue("and its own remark, or there was nothing to interrupt with: " + random, random > 10);
	}

	// --- helpers ------------------------------------------------------------

	/** The three-line queue, at {@code everyTicks}, said by first, second and third. */
	private ConversationDefinition queue(int everyTicks)
	{
		return FakeRegions.conversation("queue", everyTicks,
			FakeRegions.line(first, MORNING),
			FakeRegions.line(second, MOVING),
			FakeRegions.line(third, TUESDAY));
	}

	private void spawnQueue(int everyTicks)
	{
		spawn(Arrays.asList(first, second, third), queue(everyTicks));
	}

	private void spawn(List<EntityDefinition> entities, ConversationDefinition conversation)
	{
		regions.file(VARROCK_NORTH, new ArrayList<>(entities), Arrays.asList(conversation));
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, PLAYER, view);
		assertEquals("the fixture has to actually spawn", entities.size(), scene.countActive());
	}

	private void runTicks(int ticks)
	{
		for (int i = 0; i < ticks; i++)
		{
			scene.onGameTick(PLAYER, view);
		}
	}

	/**
	 * Runs {@code ticks} game ticks and writes down every line that started, with the
	 * chatter tick it started on. A line "starts" when a speaker's text changes to
	 * something non-null; every fixture script has three distinct lines, so a speaker
	 * never starts the same text twice in a row.
	 */
	private List<Said> record(int ticks)
	{
		List<EntityDefinition> speakers = new ArrayList<>();
		for (LivelyEntity entity : scene.inScopeEntities())
		{
			if (!entity.getConversations().isEmpty())
			{
				speakers.add(entity.getDefinition());
			}
		}

		String[] was = new String[speakers.size()];
		for (int s = 0; s < was.length; s++)
		{
			was[s] = scene.wrapperFor(speakers.get(s)).getRemarks().text();
		}

		List<Said> out = new ArrayList<>();
		for (int i = 0; i < ticks; i++)
		{
			scene.onGameTick(PLAYER, view);
			for (int s = 0; s < was.length; s++)
			{
				String now = scene.wrapperFor(speakers.get(s)).getRemarks().text();
				if (now != null && !now.equals(was[s]))
				{
					out.add(new Said(scene.getChatterTick(), speakers.get(s), now));
				}
				was[s] = now;
			}
		}
		return out;
	}

	/** Runs until the speaker starts a line, then counts the ticks it stays up. */
	private int ticksUp(EntityDefinition speaker)
	{
		CitizenRemarks remarks = scene.wrapperFor(speaker).getRemarks();
		for (int i = 0; i < 1000 && !remarks.isTalking(); i++)
		{
			scene.onGameTick(PLAYER, view);
		}
		assertTrue("the speaker never got its line", remarks.isTalking());

		int up = 0;
		while (remarks.isTalking() && up < 1000)
		{
			scene.onGameTick(PLAYER, view);
			up++;
		}
		return up;
	}

	/** One line of a transcript. */
	private static final class Said
	{
		private final int tick;
		private final String speaker;
		private final String text;

		Said(int tick, EntityDefinition speaker, String text)
		{
			this.tick = tick;
			this.speaker = speaker.getName();
			this.text = text;
		}

		@Override
		public boolean equals(Object o)
		{
			if (!(o instanceof Said))
			{
				return false;
			}
			Said other = (Said) o;
			return tick == other.tick && speaker.equals(other.speaker) && text.equals(other.text);
		}

		@Override
		public int hashCode()
		{
			return tick * 31 + text.hashCode();
		}

		@Override
		public String toString()
		{
			return tick + " " + speaker + ": " + text;
		}
	}
}
