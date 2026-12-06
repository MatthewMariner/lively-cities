package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A water queue grumbling when the player fills something at its water: who says
 * what, when, how often, and every case in which nobody says anything.
 *
 * <p>Driven through the real {@link EntityScene}, the way the plugin drives it:
 * {@link EntityScene#onWaterFill} for the fill and {@link EntityScene#onGameTick} for
 * the clock. The queue is three citizens in a line south of a 2x2 footprint, at
 * Varrock's south-west fountain piece, and the script names them back to front, so
 * "front-most" can only come from the footprint and never from the script's order.
 * The script runs one line every 100 ticks, so its own lines stay out of the way.
 */
public class QueueComplaintsTest
{
	private static final int VARROCK = 12853;

	/** On the east edge of the south-west piece, 3210..3211 x 3426..3427. */
	private static final WorldPoint AT_WATER = new WorldPoint(3212, 3427, 0);

	private static final List<String> COMPLAINTS = Arrays.asList("C1", "C2", "C3", "C4", "C5", "C6");
	private static final List<String> REPEATS = Arrays.asList("R1", "R2", "R3");

	private FakeClient client;
	private FakeRegions regions;
	private FakeConfig config;
	private EntityScene scene;
	private FakeWorldView view;
	private WorldPoint player;

	private EntityDefinition front;
	private EntityDefinition middle;
	private EntityDefinition back;

	@Before
	public void setUp()
	{
		client = new FakeClient();
		regions = new FakeRegions();
		config = new FakeConfig();
		scene = new EntityScene(client, regions, config, config.overrides());
		player = AT_WATER;
		view = FakeWorldView.around(player, VARROCK);

		front = regions.citizen(VARROCK, 3210, 3425, 0);
		middle = regions.citizen(VARROCK, 3210, 3424, 0);
		back = regions.citizen(VARROCK, 3210, 3423, 0);
	}

	/**
	 * The front of the queue complains at once, the next one along three ticks later
	 * with a different line, and nobody else says anything.
	 *
	 * <p>Mutations: deleting the sort in {@code QueueComplaints.speakers} put the
	 * script's first speaker (the back) at the front and this went red; deleting the
	 * {@code pending.add} said no second line and this went red; a delay of 2 said it
	 * a tick early and this went red; dropping {@code first} from the second line's
	 * avoid list let the two match, which the 200-round loop here catches.
	 */
	@Test
	public void theFrontOfTheQueueComplainsAtOnceAndTheNextOneThreeTicksLater()
	{
		for (int round = 0; round < 200; round++)
		{
			setUp();
			spawn(water(COMPLAINTS, REPEATS));

			scene.onWaterFill(player);
			String first = says(front);
			assertTrue("the front-most complains at once: " + first, COMPLAINTS.contains(first));
			assertNull("and only the front", says(middle));
			assertNull(says(back));

			ticks(2);
			assertNull("not yet", says(middle));
			ticks(1);
			String second = says(middle);
			assertTrue("the next one along, three ticks later: " + second, COMPLAINTS.contains(second));
			assertNotEquals("with a line of their own", first, second);
			assertEquals("while the first is still up", first, says(front));
			assertNull("and nobody else", says(back));

			ticks(20);
			assertNull("then it goes quiet", says(back));
		}
	}

	/**
	 * Two tiles from the water, or on its edge a floor up, is not using it; the same
	 * fill on its edge is.
	 *
	 * <p>Mutation: {@code onFill} ignoring {@code reaches} (every in-scope queue
	 * complains) and this went red.
	 */
	@Test
	public void aFillAwayFromTheWaterOrUpstairsIsIgnored()
	{
		spawn(water(COMPLAINTS, REPEATS));

		scene.onWaterFill(new WorldPoint(3213, 3427, 0));
		assertEquals("two tiles east", 0, scene.countTalking());
		scene.onWaterFill(new WorldPoint(3212, 3427, 1));
		assertEquals("on the edge, a floor up", 0, scene.countTalking());
		ticks(5);
		assertEquals(0, scene.countTalking());

		scene.onWaterFill(player);
		assertTrue("and on the edge, the fixture complains", COMPLAINTS.contains(says(front)));
	}

	/**
	 * After a complaint the queue ignores fills for 50 ticks; the first after that
	 * opens with a repeat complaint.
	 *
	 * <p>Mutations: deleting the cooldown return complained at tick 12 and this went
	 * red; {@code COOLDOWN_TICKS} measured from the last fill instead of the last
	 * complaint (refreshing {@code complainedAt} on an ignored fill) kept tick 50
	 * quiet and this went red.
	 */
	@Test
	public void fillsInsideTheCooldownAreIgnored()
	{
		spawn(water(COMPLAINTS, REPEATS));

		scene.onWaterFill(player);
		assertTrue(COMPLAINTS.contains(says(front)));
		ticks(12);
		assertEquals("both lines have come down", 0, scene.countTalking());

		scene.onWaterFill(player);
		assertEquals("tick 12: ignored", 0, scene.countTalking());
		ticks(37);
		scene.onWaterFill(player);
		assertEquals("tick 49: ignored", 0, scene.countTalking());

		ticks(1);
		assertEquals(50, clock());
		scene.onWaterFill(player);
		assertTrue("tick 50: a repeat, " + says(front), REPEATS.contains(says(front)));
		assertEquals(50, QueueComplaints.COOLDOWN_TICKS);
	}

	/**
	 * A fill less than 500 ticks after the last complaint opens with a repeat; at 500
	 * it is a first offence again. The second line is a plain complaint either way.
	 *
	 * <p>Mutations: {@code <} to {@code <=} in the repeat test made tick 500 a repeat
	 * and this went red; the repeat test removed (never a repeat) made tick 999 a plain
	 * complaint and this went red.
	 */
	@Test
	public void aFillSoonAfterTheLastComplaintOpensWithARepeat()
	{
		spawn(water(COMPLAINTS, REPEATS));

		scene.onWaterFill(player);
		assertTrue(COMPLAINTS.contains(says(front)));

		ticks(500);
		scene.onWaterFill(player);
		assertTrue("500 ticks on: a first offence again, " + says(front), COMPLAINTS.contains(says(front)));

		ticks(499);
		assertEquals(999, clock());
		scene.onWaterFill(player);
		assertTrue("499 ticks after that: again, " + says(front), REPEATS.contains(says(front)));
		ticks(3);
		assertTrue("and the second line is a complaint, " + says(middle), COMPLAINTS.contains(says(middle)));
		assertEquals(500, QueueComplaints.REPEAT_WINDOW_TICKS);
	}

	/**
	 * No line said in one round opens the next, and the second line is never the
	 * first's twin. With two repeats they must alternate.
	 *
	 * <p>Mutation: an empty avoid list in {@code QueueComplaints.complain} — red within
	 * a few rounds (two in a row from a pool of two is a coin flip).
	 */
	@Test
	public void noRoundRepeatsTheLinesOfTheRoundBefore()
	{
		List<String> complaints = Arrays.asList("A", "B", "C");
		List<String> repeats = Arrays.asList("X", "Y");
		spawn(water(complaints, repeats));

		List<String> previous = new ArrayList<>();
		for (int round = 0; round < 40; round++)
		{
			scene.onWaterFill(player);
			String first = says(front);
			ticks(QueueComplaints.SECOND_LINE_DELAY_TICKS);
			String second = says(middle);

			assertNotNull("round " + round, first);
			assertTrue("round " + round + ": " + (round == 0 ? "a complaint" : "a repeat") + ", " + first,
				(round == 0 ? complaints : repeats).contains(first));
			assertTrue("round " + round + ": " + second, complaints.contains(second));
			assertFalse("round " + round + " opened with " + first + " after " + previous, previous.contains(first));
			assertFalse("round " + round + " followed with " + second + " after " + first + " and " + previous,
				previous.contains(second) || second.equals(first));

			previous = Arrays.asList(first, second);
			ticks(QueueComplaints.COOLDOWN_TICKS - QueueComplaints.SECOND_LINE_DELAY_TICKS);
		}
	}

	/**
	 * With overhead text off nobody complains, and a fill nobody noticed is not held
	 * against the player: switched back on, the next fill is a first offence at once,
	 * not ignored by a cooldown and not a repeat.
	 *
	 * <p>Mutations: deleting the off-switch test from {@code CitizenChatter.maySpeak}
	 * put a line up with the switch off and this went red; recording the complaint as
	 * soon as a fill reached the queue, before anybody was found to say it, made the next
	 * fill land in a cooldown and this went red.
	 */
	@Test
	public void theOffSwitchSilencesItAndASilentFillIsNotHeldAgainstThePlayer()
	{
		spawn(water(COMPLAINTS, REPEATS));
		config.setOverheadText(false);

		scene.onWaterFill(player);
		assertEquals(0, scene.countTalking());
		ticks(3);
		assertEquals(0, scene.countTalking());

		config.setOverheadText(true);
		scene.onWaterFill(player);
		assertTrue("a first offence: " + says(front), COMPLAINTS.contains(says(front)));
	}

	/**
	 * A muted member is passed over for the next one along, and a queue that is all
	 * muted says nothing.
	 *
	 * <p>Mutation: deleting the mute test from {@code CitizenChatter.eligible} gave
	 * the muted front its line and this went red.
	 */
	@Test
	public void mutedMembersArePassedOverAndAnAllMutedQueueIsSilent()
	{
		spawn(water(COMPLAINTS, REPEATS));
		config.overrides().mute(front);

		scene.onWaterFill(player);
		assertNull("muted", says(front));
		assertTrue("the next one along goes first", COMPLAINTS.contains(says(middle)));
		ticks(3);
		assertTrue("and the one after second", COMPLAINTS.contains(says(back)));
		assertNull(says(front));

		waitItOut();
		config.overrides().mute(middle);
		config.overrides().mute(back);
		scene.onWaterFill(player);
		ticks(3);
		assertEquals("all muted", 0, scene.countTalking());
	}

	/**
	 * A hidden member is despawned and passed over; an unticked city has nobody to
	 * complain.
	 *
	 * <p>Mutation: deleting {@code speaker.isActive()} from
	 * {@code CitizenChatter.eligible} gave the hidden front a line over an empty tile
	 * and this went red.
	 */
	@Test
	public void hiddenMembersAndAnUntickedCityAreSilent()
	{
		spawn(water(COMPLAINTS, REPEATS));
		config.overrides().hide(front);
		scene.updateVisibility(player, view);
		assertFalse(scene.wrapperFor(front).isActive());

		scene.onWaterFill(player);
		assertNull(says(front));
		assertTrue("the next one along", COMPLAINTS.contains(says(middle)));

		waitItOut();
		config.disable(City.VARROCK);
		scene.updateVisibility(player, view);
		scene.onWaterFill(player);
		ticks(3);
		assertEquals("Varrock unticked", 0, scene.countTalking());
	}

	/**
	 * A member beyond the chatter distance is passed over, and with everyone beyond it
	 * nothing is said.
	 *
	 * <p>Mutation: deleting the radius test from {@code CitizenChatter.eligible} gave
	 * the back of the queue the second line at a radius of 2 and this went red.
	 */
	@Test
	public void membersBeyondTheChatterDistanceAreSilent()
	{
		spawn(water(COMPLAINTS, REPEATS));
		// From the east edge: the front is 2 tiles away, the middle 3, the back 4.
		config.setChatterRadius(2);

		scene.onWaterFill(player);
		assertTrue(COMPLAINTS.contains(says(front)));
		ticks(3);
		assertNull("the only other member in range is nobody", says(middle));
		assertNull(says(back));

		waitItOut();
		config.setChatterRadius(1);
		scene.onWaterFill(player);
		ticks(3);
		assertEquals("all out of range", 0, scene.countTalking());
	}

	/**
	 * A queue with one member who may speak says one line. And if every other member
	 * has become silent by the time the second line is due, it is not said.
	 *
	 * <p>Mutation: scheduling the second line whatever {@code members.size()} is, with
	 * no re-check when it falls due, put it over a muted head and this went red.
	 */
	@Test
	public void aLoneMemberSaysOneLineAndASecondLineWithNobodyToSayItIsDropped()
	{
		spawn(water(COMPLAINTS, REPEATS));
		config.overrides().mute(middle);
		config.overrides().mute(back);

		scene.onWaterFill(player);
		assertTrue(COMPLAINTS.contains(says(front)));
		ticks(3);
		assertEquals("one line, from the front", 1, scene.countTalking());

		waitItOut();
		config.overrides().unmuteAll();
		scene.onWaterFill(player);
		config.overrides().mute(middle);
		config.overrides().mute(back);
		ticks(3);
		assertEquals("the two who could have said it were muted in the meantime", 1, scene.countTalking());
	}

	/**
	 * A loading screen drops a second line not yet said, but not what the queue
	 * remembers: a player who comes straight back is a repeat offender.
	 *
	 * <p>Mutations: an empty {@code dropPending} said the second line on the new
	 * scene and this went red; clearing the memories there too made the next fill a
	 * first offence and this went red.
	 */
	@Test
	public void aLoadingScreenDropsTheSecondLineButNotTheGrudge()
	{
		spawn(water(COMPLAINTS, REPEATS));
		scene.onWaterFill(player);
		assertNotNull(says(front));

		scene.invalidate("LOADING");
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, player, view);
		ticks(5);
		assertEquals("no second line on the new scene", 0, scene.countTalking());

		ticks(QueueComplaints.COOLDOWN_TICKS);
		scene.onWaterFill(player);
		assertTrue("still a repeat: " + says(front), REPEATS.contains(says(front)));

		scene.shutdown();
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, player, view);
		scene.onWaterFill(player);
		assertTrue("a shutdown forgets it: " + says(front), COMPLAINTS.contains(says(front)));
	}

	/**
	 * Past the repeat window, with nobody talking: the script's own line on the slot
	 * at tick 500 is down by tick 510.
	 */
	private void waitItOut()
	{
		ticks(QueueComplaints.REPEAT_WINDOW_TICKS + 10);
		assertEquals("a quiet street to start the next part from", 0, scene.countTalking());
	}

	private static WaterQueue water(List<String> complaints, List<String> repeats)
	{
		return new WaterQueue(7143, new WorldPoint(3210, 3426, 0), new WorldPoint(3211, 3427, 0),
			complaints, repeats);
	}

	private void spawn(WaterQueue water)
	{
		ConversationDefinition queue = new ConversationDefinition("queue", 100, Arrays.asList(
			FakeRegions.line(back, "S1"),
			FakeRegions.line(middle, "S2"),
			FakeRegions.line(front, "S3")), water);
		regions.file(VARROCK, new ArrayList<>(Arrays.asList(front, middle, back)), Arrays.asList(queue));
		scene.syncRegions(view);
		VisibilityPasses.settle(scene, player, view);
		assertEquals("the fixture has to actually spawn", 3, scene.countActive());
	}

	private String says(EntityDefinition who)
	{
		CitizenRemarks remarks = scene.wrapperFor(who).getRemarks();
		return remarks == null ? null : remarks.text();
	}

	private void ticks(int n)
	{
		for (int i = 0; i < n; i++)
		{
			scene.onGameTick(player, view);
		}
	}

	/** The complaints clock, which is the scene's ticks since it was built. */
	private int clock()
	{
		return scene.getComplaintsClock();
	}
}
