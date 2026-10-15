package com.matthewmariner.livelycities;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * No citizen holds something in the right hand while standing in a pose that brings
 * the right hand up to the head.
 *
 * <p>Written because the set pieces did exactly that. Cecily and Ketil carry the
 * right-hand bucket 543 and idle on NervousIdle, whose right hand goes to the mouth,
 * so the bucket sits in front of the face in every frame; Petra, Godfrey, Daoud and
 * Berenger carry it on Think, whose right hand scratches the head, so it swings up
 * beside and over the crown for most of the loop. The game would hide the item for
 * Think (its sequence sets {@code rightHandItem=0}); this plugin draws one merged raw
 * model and cannot, and for NervousIdle the game does not even try. Nothing paired an
 * idle animation with a held item until this.
 *
 * <p><b>Which poses, and the evidence.</b> Every shipped human-rig animation was played
 * offline on two kits (Ketil's male one and Cecily's female one) holding the bucket
 * 543, against OpenRS2 cache #2740 on 2026-10-15, counting the client ticks of the loop
 * in which the bucket is across the head's width and above its chin. Five spend at
 * least a quarter of the loop there, and they are {@link #RIGHT_HAND_AT_HEAD}. The next
 * highest is a tool swing (AnvilBang 15%, MageReady 13-15%, FurnaceSmelt 12%, Fishing
 * 8%, Mining 5%), where a tool briefly rising past the head is the motion; every other
 * shipped human animation, every idle and walk among them, is at 0%. The child and
 * dwarf rigs have no right-hand label 50 to measure.
 *
 * <p><b>{@link #KNOWN} is temporary and can only shrink.</b> It is the six figures
 * above, compared exactly, so the data fix (a left-hand bucket 17371, or an idle that
 * leaves the right hand down) has to delete its entry here, and a seventh offender
 * fails rather than joining them. The follow-up that re-dresses the six empties it.
 *
 * <p>Mutations, each red here:
 * <ul>
 *   <li>Walter in 11828 (Think, left-hand bucket 17371) given the right-hand 543:
 *       {@link #noRightHandPropOnAPoseThatLiftsTheRightHandToTheHead}, a seventh
 *       offender.</li>
 *   <li>Margery in 11828 (right-hand bucket, HumanIdle) given Think as her walk: the
 *       same test, which reads the move animation too.</li>
 *   <li>Think dropped from {@link #RIGHT_HAND_AT_HEAD}: the same test, four fewer than
 *       {@link #KNOWN}.</li>
 *   <li>543 dropped from {@code BodySlots.RIGHT_HAND_PROP}:
 *       {@link #everyHeldPropIsOnOneSideOrTheOther} and the offender test.</li>
 * </ul>
 */
public class HandToHeadPoseTest
{
	/**
	 * The shipped poses that hold the right hand at or above the head for at least a
	 * quarter of their loop, with the measured share (bucket 543, male kit / female kit).
	 */
	private static final Map<LivelyAnimation, String> RIGHT_HAND_AT_HEAD = evidence();

	private static Map<LivelyAnimation, String> evidence()
	{
		Map<LivelyAnimation, String> out = new LinkedHashMap<>();
		out.put(LivelyAnimation.NervousIdle, "hand to mouth: 132 of 132 ticks on both kits, rightHandItem -1");
		out.put(LivelyAnimation.AngryLoop, "fist over the head: 56 of 72 ticks on both kits, rightHandItem 0");
		out.put(LivelyAnimation.SlapHead, "palm to the head: 29 of 43 ticks on both kits, rightHandItem 0");
		out.put(LivelyAnimation.Think, "scratching the head: 56 (male) and 62 (female) of 90 ticks, rightHandItem 0");
		out.put(LivelyAnimation.CheerLoop, "arms up: 40 of 104 ticks on both kits, rightHandItem 0");
		return Collections.unmodifiableMap(out);
	}

	/**
	 * Offenders the follow-up re-dresses. Uuid to name, so a failure names the figure.
	 */
	private static final Map<String, String> KNOWN = known();

	private static Map<String, String> known()
	{
		Map<String, String> out = new TreeMap<>();
		out.put("add30004-4e6d-49ec-9470-7eee907b224e", "Cecily (11828, NervousIdle)");
		out.put("add30068-d091-4a6e-b006-b9c20ba36864", "Ketil (12342, NervousIdle)");
		out.put("add30074-0984-4215-8894-16c630c77ba8", "Petra (10290, Think)");
		out.put("add30056-9c2b-4de1-87a6-15de0a514e83", "Godfrey (12850, Think)");
		out.put("add30062-da3e-4b41-afc7-25d37f66a51a", "Daoud (13105, Think)");
		out.put("add30030-0900-482b-b3b0-803f06056a7b", "Berenger (12853, Think)");
		return Collections.unmodifiableMap(out);
	}

	@Test
	public void noRightHandPropOnAPoseThatLiftsTheRightHandToTheHead()
	{
		Map<String, String> offenders = new TreeMap<>();
		int checked = 0;
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		for (int regionId : ShippedRegions.ids())
		{
			RegionDefinition region = loader.loadRegion(regionId);
			assertNotNull("region " + regionId + " failed to load", region);
			for (EntityDefinition entity : region.getEntities())
			{
				Integer prop = rightHandProp(entity.getModelIds());
				if (prop == null)
				{
					continue;
				}
				checked++;
				for (LivelyAnimation pose : new LivelyAnimation[]{entity.getIdleAnimation(), entity.getMoveAnimation()})
				{
					if (pose != null && RIGHT_HAND_AT_HEAD.containsKey(pose))
					{
						offenders.put(entity.getUuid().toString(), entity.label() + " holds " + prop + " on " + pose);
					}
				}
			}
		}

		assertTrue("the shipped data has right-hand props to check: " + checked, checked >= 20);
		assertEquals("right-hand props on a hand-to-head pose (the figures in KNOWN are the "
				+ "set pieces awaiting their re-dress; nothing may join them)",
			KNOWN.keySet(), offenders.keySet());
	}

	/**
	 * The two sides of {@code BodySlots.HELD_PROP} cover it exactly, so a new held prop
	 * cannot reach the check above unclassified and slip through as "not the right hand".
	 */
	@Test
	public void everyHeldPropIsOnOneSideOrTheOther()
	{
		Set<Integer> both = new TreeSet<>(BodySlots.RIGHT_HAND_PROP);
		both.retainAll(BodySlots.OTHER_HELD_PROP);
		assertEquals("a prop is in one hand or not", Collections.emptySet(), both);

		Set<Integer> union = new TreeSet<>(BodySlots.RIGHT_HAND_PROP);
		union.addAll(BodySlots.OTHER_HELD_PROP);
		assertEquals(BodySlots.HELD_PROP, union);
		assertTrue("the bucket the set pieces carry is the right-hand one",
			BodySlots.RIGHT_HAND_PROP.contains(543));
		assertTrue("and its mirror is not", BodySlots.OTHER_HELD_PROP.contains(17371));
	}

	/** The evidence is about the sequences this enum actually plays. */
	@Test
	public void thePosesAreTheSequencesThatWereMeasured()
	{
		Map<LivelyAnimation, Integer> measured = new LinkedHashMap<>();
		measured.put(LivelyAnimation.NervousIdle, 10680);
		measured.put(LivelyAnimation.AngryLoop, 193);
		measured.put(LivelyAnimation.SlapHead, 4275);
		measured.put(LivelyAnimation.Think, 857);
		measured.put(LivelyAnimation.CheerLoop, 196);
		assertEquals(measured.keySet(), RIGHT_HAND_AT_HEAD.keySet());
		for (Map.Entry<LivelyAnimation, Integer> pose : measured.entrySet())
		{
			assertEquals(pose.getKey().name(), (int) pose.getValue(), pose.getKey().getId());
		}
		assertTrue("KNOWN only ever shrinks from the six it started with", KNOWN.size() <= 6);
	}

	private static Integer rightHandProp(int[] modelIds)
	{
		if (modelIds == null)
		{
			return null;
		}
		for (int id : modelIds)
		{
			if (BodySlots.RIGHT_HAND_PROP.contains(id))
			{
				return id;
			}
		}
		return null;
	}
}
