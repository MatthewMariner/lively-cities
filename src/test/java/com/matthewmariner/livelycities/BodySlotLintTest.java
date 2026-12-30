package com.matthewmariner.livelycities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * <b>Nobody in this plugin is missing their trousers.</b>
 *
 * <h2>Why this is a rule</h2>
 *
 * <p>A human played the shipped plugin and photographed passers-by with no trousers in
 * Falador and Lumbridge, a gardener whose legs were not there, and figures in Draynor
 * he could not tell apart. Two separate faults produced that, and this test is about
 * the worse of them.
 *
 * <p>The palette fault ({@link CitizenEcho#isFlesh}) only reaches a user who moved the
 * crowd dial to {@code Crowded}, which {@code LivelyCitiesConfig} does not default to.
 * <b>This one renders for every user at every density</b>, because it is in the
 * authored records themselves: 47 of the 98 kit-built human citizens were shipped
 * without legs, without hands, or without anything on their feet. And "no legs" is not
 * an abstract quality problem — it is the exact sentence in the Reddit thread that got
 * the predecessor plugin disabled by the hub, quoted in {@link CitizenLabel}'s own
 * javadoc.
 *
 * <h2>What the repair was</h2>
 *
 * <p><b>One rule with its evidence, and then a tail.</b>
 *
 * <p>The rule is {@link BodySlots#ELDER_CHAOS_HOOD}, model {@code 54275}. It is a hood
 * — {@code -198..-156} in model space, head height — and two NPCs in the whole game
 * wear it. 26 of the 142 shipped citizens carried it, and in 20 of them it sat at the
 * array index where the kit it was copied from carries a trouser or a boot. The
 * clearest case is "Mike", the Lumbridge gardener: his kit is NPC 10758 "Gardener Jay
 * Jr." with <b>exactly one id changed</b> — index 6, {@code 28285} (legs) replaced by
 * {@code 54275}. "Sefton" and "Corliss" carry it twice, at the two positions where legs
 * and boots belong. So the rule is: where the hood is standing in for a body part, put
 * the body part back — {@code 54275 -> 28285} for a missing leg, {@code 54275 -> 185}
 * for a missing boot. That repaired 11 records outright and 9 more with one addition.
 *
 * <p>The tail is 27 records repaired one at a time by adding the part that is missing.
 * 26 of them have no hood in them at all; the twenty-seventh is "Alexander" in Draynor,
 * who carries one and still does — his was not standing in for anything, and what he
 * was short of was a hand. 24 of the 27 had lost only their footwear, and the shape of
 * the loss is consistent: the donor NPC kit carries a boot ({@code 181}, {@code 358},
 * {@code 361}) at an index where the record carries an arm model instead.
 *
 * <p><b>Every repair is additive and uses a part the dataset already shipped</b> —
 * {@link BodySlots#KIT_LEGS}, {@link BodySlots#KIT_HANDS}, {@link BodySlots#KIT_BOOT},
 * {@link BodySlots#KIT_TALL_BOOT} — so the distinct-model-id figure did not move.
 * {@code ModelIdAuditTest} and {@code CacheIdAuditTest} both pinned it at 324 through
 * that repair (328 since the Falador set pieces brought four new ids, and 329 since the
 * women's chin {@code 437}), which
 * is the check that matters: that figure is how much of this plugin one cache
 * renumbering can break.
 *
 * <p><b>The {@code npcAppearanceId} route was available and was not taken.</b> Dressing
 * a legless citizen from an NPC composition fixes the legs in one field — it is what
 * was done for "Rufus" when GitHub issue #1 reported him barefoot — but it costs the
 * citizen its ability to seed an echo ({@link CitizenEcho#echoesOfSource} refuses a
 * source whose colours come from a composition) and it moves the model-id count, since
 * the record's own {@code modelIds} stop being read. Additive repair reached all 47
 * without either cost.
 *
 * <h2>Green, not green-with-a-list</h2>
 *
 * <p>There is no accepted-fault list here, deliberately. {@link PlacementExceptions}
 * refuses that shape in as many words — <i>"not a place to quietly launder a confirmed
 * bug back to green"</i> — and the worked example in its javadoc is the Barrows
 * citizens, which were fixed in the data rather than excused. The same choice is made
 * here. The only records this test does not check are the ones the question does not
 * apply to, and each of those is counted below rather than skipped quietly.
 */
public class BodySlotLintTest
{
	/**
	 * <b>The rule.</b> Every citizen built out of a human kit is wearing legs, hands
	 * and something on its feet.
	 */
	@Test
	public void everyKitBuiltHumanCitizenHasLegsHandsAndFeet()
	{
		List<String> naked = new ArrayList<>();
		int checked = 0;

		for (EntityDefinition entity : shipped())
		{
			if (!isKitBuiltHuman(entity))
			{
				continue;
			}

			checked++;

			List<String> missing = missingSlots(entity);
			if (!missing.isEmpty())
			{
				naked.add(entity.label() + " in " + entity.getRegionId() + ".json has no "
					+ String.join(" and no ", missing) + " — " + Arrays.toString(entity.getModelIds()));
			}
		}

		assertTrue("citizen(s) shipped without part of a body: " + naked, naked.isEmpty());

		// The sample guard: the rule is inside the loop, so a predicate that had
		// stopped matching anything would pass this test having asked nothing at all.
		// 225 until the Falador set pieces (NOTICE item 14) added twelve kit-built humans:
		// six at the water queue and six walking the two loops. 237 until Varrock's (same
		// day) added twelve more: the fountain queue's six adults and the six who walk the
		// palace road and the bank loop. 249 until Draynor's (same day) added twelve more,
		// every one of them a whole copy of a shipped one-headed kit. 281 until the four
		// other water queues (2026-10-15) added twenty more, the adults on five whole
		// copies of shipped kits each; their four children are on the small-humanoid rig.
		// 301 since Ardougne's market square (issue #8, 2026-12-05) added twenty more, all
		// adults on whole copies of shipped kits.
		// 301 until the nostalgia markets (NOTICE item 21): seven kits in dragon, four in trimmed rune.
		// 312 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 445 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("kit-built human citizens the rule was asked about", 438, checked);
	}

	/**
	 * <b>And nobody's trousers are painted the colour the game paints faces.</b>
	 *
	 * <h2>Why this is a second rule and not a clause of the first</h2>
	 *
	 * <p>The rule above proves every kit-built human has leg <i>geometry</i>. It says
	 * nothing about what colour that geometry is, and the two failures look identical in
	 * a screenshot: a citizen with no trouser model and a citizen whose trouser model is
	 * painted skin are both "a man with no trousers". The dataset shipped both, and only
	 * the first was being checked.
	 *
	 * <p>The worked example is <b>"Wynn" in Catherby</b>, authored in the 2026-08-29
	 * top-up. His record is {@code find [8741, 25238, 6798, 43072]} against
	 * {@code replace [8099, 4550, 322, 5532]}: slot 1 aims at {@link BodySlots#LEGS_BASE},
	 * the colour his two {@code 14395} leg models are authored in, and paints it
	 * {@link BodySlots#SKIN_BASE} — <b>the exact value the client substitutes for a
	 * player's face</b>. Not a tan near it; it. And unlike the palette fault in
	 * {@link CitizenEcho}, which only reaches somebody who moved the crowd dial to
	 * {@code Crowded}, this shipped at the default density to every user.
	 *
	 * <h2>Why the rule is about the {@code find} slot and not about geometry</h2>
	 *
	 * <p>A recolour pair is a statement of intent: {@code find = 25238} means "repaint
	 * whatever in this kit is trousers", because {@code 25238} is the colour the game's
	 * own leg models are authored in and nothing else is. So the record answers "what
	 * colour are this citizen's trousers" by itself, with no cache lookup and no
	 * threshold — which is the same property that makes {@link BodySlots} a table of
	 * measured facts rather than a heuristic.
	 *
	 * <p>The rule therefore reads: <b>a slot aimed at one of the four non-skin kit bases
	 * may not be painted the skin base.</b> It is categorical in both directions — there
	 * is no "how close to skin is too close" to argue about.
	 *
	 * <p><b>It used to be silent about every colour that was merely skin-<i>like</i>, and
	 * that silence was wrong.</b> This javadoc argued the silence was deliberate: that the
	 * seventeen shipped records painting the legs base a flesh-gamut colour were mostly
	 * dark leather browns, and that a rule catching them would be "a taste judgement
	 * wearing a lint's clothes". The owner, playing the shipped plugin at {@code FULL} on
	 * 2026-08-31, reported figures that still looked like they had no trousers. The base
	 * is one value in a gamut, and a colour one hue rung and two lightness rungs from it
	 * is functionally the same colour on a leg.
	 *
	 * <p>So this rule keeps its scope — four slots, one exact value — and a second one
	 * next to it takes the legs slot to the whole gamut. See
	 * {@link #noLegsSlotIsPaintedAColourFromTheFleshGamut}, which also says why the legs
	 * slot and not the other three.
	 */
	@Test
	public void noKitGarmentSlotIsPaintedTheColourTheGamePaintsFaces()
	{
		List<String> offenders = new ArrayList<>();
		int slotsAsked = 0;

		for (EntityDefinition entity : shipped())
		{
			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();

			for (int i = 0; i < find.length; i++)
			{
				if (!BodySlots.NON_SKIN_KIT_BASES.contains(find[i] & 0xFFFF))
				{
					continue;
				}

				slotsAsked++;
				if ((replace[i] & 0xFFFF) == BodySlots.SKIN_BASE)
				{
					offenders.add(entity.label() + " in " + entity.getRegionId()
						+ ".json paints its " + baseName(find[i] & 0xFFFF)
						+ " the player skin base");
				}
			}
		}

		assertTrue("citizen(s) wearing the game's own face colour where a garment goes: "
			+ offenders, offenders.isEmpty());

		// The sample guard: the rule is inside a loop over slots, so a dataset whose
		// records had stopped using the kit bases would pass this having asked nothing.
		// 533 until "Maud" was re-based on the "Eugene" kit, which aims three kit-base
		// slots where her old one aimed two (the hood-wearing "Jo" kit had only legs and
		// torso); "Odell"'s new kit aims the same three his old one did. 534 until the
		// Falador set pieces (NOTICE item 14): their twelve kit-built humans aim 30 more.
		// 564 until Varrock's (same day): its twelve aim 29 more. 593 until Draynor's (same
		// day): its twelve aim 34 garment slots, and three male villagers moved off the
		// female head kit onto kits that aim one more slot apiece than "Sefton"'s and
		// "Andre"'s did ("Corliss" onto Craftsman Jim's, "Bertram" and "Alard" onto
		// Nicholson's). 630 until the four other water queues (2026-10-15): their twenty
		// kit-built adults aim 51 more. 681 until the re-bases of 2026-10-15: nine men
		// moved off the female head kit (seven liveried, and "Elias" and "Odo") onto
		// "Nicholson"'s, which aims the hair base where "Sefton"'s did not, one more slot
		// apiece. "Maud", "Corliss", "Marlow", "Rushen" and "Sowerby" changed kits and
		// aim as many kit-base slots as before. 690 until Ardougne's market square (issue #8,
		// 2026-12-05): its twenty kit-built adults aim 53 more. 743 until the town strays
		// (NOTICE item 20, 2026-12-06): "Squeak", Ardougne's rat, wears model 9610, whose
		// fur is authored in the colour 8741, the same number as the kit torso base, so his
		// one coat slot is asked about too. He paints it 6312, not the skin base.
		// 744 until the nostalgia markets (NOTICE item 21): their eleven kits aim 17 more.
		// 761 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 1114 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("kit-base recolour slots the rule was asked about", 1089, slotsAsked);
	}

	/**
	 * <b>And no pair of trousers is painted any colour out of the flesh gamut, not just
	 * the one exact value.</b>
	 *
	 * <h2>Why the rule above was not enough</h2>
	 *
	 * <p>The rule above is about {@link BodySlots#SKIN_BASE}, one value. The owner played
	 * the shipped plugin at {@code FULL} on 2026-08-31 — no echoes, only authored records
	 * — and reported figures in Falador and Lumbridge that still looked like they had no
	 * trousers. He was right about the fault, and Falador holds three of the records that
	 * caused it. <b>Lumbridge holds none</b>, and neither do its other three region files:
	 * the nearest is "Marlow" in Draynor. That half of the report is unexplained by this
	 * rule and is written down here rather than rounded off, because "we fixed what he
	 * saw" and "we fixed everything of this kind" are different claims and only the
	 * second one is true.
	 *
	 * <p><b>It stopped being unexplained on 2026-08-30, and the answer is a blind spot in
	 * the shape of this rule rather than a record it missed.</b> Every rule in this class
	 * reads a recolour <i>pair</i>. A record that carries a leg model and aims no slot at
	 * it has no pair, renders that model in whatever colours it was authored in, and this
	 * rule has no opinion about it at all. <b>56 of the 364 citizens are in that
	 * position, eight of them in Lumbridge.</b> All eight were decoded and none renders a
	 * leg in anything a player would read as skin —
	 * {@link #theRecordsWithLegsAndNoLegsSlotAreCountedAndNoneOfThemIsBare} carries the
	 * decode and the count. Two earlier narrowings of the Lumbridge half were also wrong
	 * and are corrected there: <b>six</b> pre-existing Lumbridge records recolour a legs
	 * slot rather than four.
	 *
	 * <p><b>Seventeen records painted the legs base a colour inside
	 * {@link CitizenEcho#isFlesh}'s gamut</b>, and the nearest of them is not a near miss:
	 * "Marlow" wore {@code 5572}, which decodes to hue 5, saturation 3, lightness 68,
	 * against the skin base's hue 4, saturation 3, lightness 70. One hue rung and two
	 * lightness rungs. On a leg that is not a tan resembling skin, it is skin.
	 *
	 * <p>So the rule for this one slot is the gamut rather than the value: <b>a
	 * {@code find} slot aimed at {@link BodySlots#LEGS_BASE} may not be painted a colour
	 * {@link CitizenEcho#isFlesh} calls flesh.</b> All seventeen were repainted on
	 * 2026-08-31 — ten of them upstream's, because an upstream record renders bare legs to
	 * every user at the default density exactly as one of ours does, and {@code NOTICE}
	 * discloses the repaint rather than the plugin shipping a defect it could name.
	 *
	 * <h2>The predicate is the plugin's own, not a second one</h2>
	 *
	 * <p>{@link CitizenEcho#isFlesh} is package-private and this test is in its package,
	 * so the lint and the {@code Crowded} derivation ask the same question of the same
	 * bits. That matters more here than it usually would: the derivation's re-deal rule
	 * ({@link CitizenEcho#keepsEachColourOnItsOwnSideOfTheSkin}) only guarantees that a
	 * deal keeps each colour on its own side of that boundary, so "no echo wears flesh on
	 * its legs" is true <i>because</i> no authored record does. A second copy of the gamut
	 * here could drift from the one the derivation uses and the two guarantees would come
	 * apart in silence. {@code CitizenEchoTest} asserts the derived half.
	 *
	 * <h2>Why the legs slot and not the other three garment slots</h2>
	 *
	 * <p>The same widening was considered for hair, torso and footwear and refused, and
	 * two of the three refusals are not a judgement at all:
	 *
	 * <ul>
	 *   <li><b>Hair and footwear are excluded by the game's own kit.</b> The hair base
	 *       {@code 6798} and the boots base {@code 4626} are <i>themselves</i> inside the
	 *       gamut — {@code CitizenEchoTest} asserts both, and {@link CitizenEcho#isFlesh}
	 *       explains why a dark leather boot really is the hue of a dark complexion. A
	 *       gamut rule on those slots would refuse the colour the game paints those parts
	 *       by default, along with every blond, auburn and tan-leather record in the
	 *       dataset. It would not be a strict rule, it would be an incoherent one.</li>
	 *   <li><b>The torso is coherent and is still refused.</b> The torso base {@code 8741}
	 *       is outside the gamut, so the rule would mean something there. It is not
	 *       adopted because a flesh-toned tunic is not the failure being guarded against:
	 *       the complaint that got this plugin's predecessor pulled is "why does he not
	 *       have any trousers", the legs are the part a missing garment reads as
	 *       nakedness on, and widening to the torso would force fourteen more repaints of
	 *       tan and leather jerkins nobody has photographed. That is a taste judgement,
	 *       and this rule is not one. (It was seventeen when this pass began. Three of
	 *       them moved anyway, as the side effect of keeping an authored record a rotation
	 *       of its donor — see {@code AuthoredRecordsTest}. That is a consequence of the
	 *       legs repaint rather than a decision about torsos, and it is the reason the
	 *       number below is 14.)</li>
	 * </ul>
	 *
	 * <p>The torso, hair and footwear counts are pinned in
	 * {@link #theOtherGarmentSlotsStillCarryTansAndTheCountIsPinned} so that the decision
	 * not to widen cannot quietly become a growing pile of them.
	 */
	@Test
	public void noLegsSlotIsPaintedAColourFromTheFleshGamut()
	{
		List<String> offenders = new ArrayList<>();
		int slotsAsked = 0;

		for (EntityDefinition entity : shipped())
		{
			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();

			for (int i = 0; i < find.length; i++)
			{
				if ((find[i] & 0xFFFF) != BodySlots.LEGS_BASE)
				{
					continue;
				}

				slotsAsked++;
				if (CitizenEcho.isFlesh(replace[i]))
				{
					int packed = replace[i] & 0xFFFF;
					offenders.add(entity.label() + " in " + entity.getRegionId()
						+ ".json paints its legs " + packed + " — hue " + (packed >>> 10)
						+ ", saturation " + ((packed >>> 7) & 0x07)
						+ ", lightness " + (packed & 0x7F));
				}
			}
		}

		assertTrue("citizen(s) whose trousers are painted a complexion: " + offenders,
			offenders.isEmpty());

		// The sample guard, same as the rule above carries: the check is inside a loop
		// over slots, so a dataset that had stopped aiming at the legs base would pass
		// this having asked nothing at all. 196 until the Falador set pieces (NOTICE item
		// 14): each of their twelve kit-built humans aims one legs-base slot. 208 until
		// Varrock's twelve (same day), which aim one apiece too, and 220 until Draynor's
		// twelve (same day), which do the same. 232 until the four other water queues
		// (2026-10-15): their twenty kit-built adults aim one apiece too. 252 until
		// Ardougne's market square (issue #8, 2026-12-05): its twenty aim one apiece too.
		// 272 until the nostalgia markets (NOTICE item 21): three of their kits wear plain trousers.
		// 275 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 394 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("legs-base recolour slots the rule was asked about", 385, slotsAsked);
	}

	/**
	 * <b>The records the two rules above cannot see, counted — and the answer to the
	 * Lumbridge half of the owner's report.</b>
	 *
	 * <h2>The blind spot</h2>
	 *
	 * <p>{@link #noKitGarmentSlotIsPaintedTheColourTheGamePaintsFaces} and
	 * {@link #noLegsSlotIsPaintedAColourFromTheFleshGamut} both read a recolour
	 * <b>pair</b>. A record that carries a model in {@link BodySlots#LEGS} and aims no
	 * {@code find} slot at {@link BodySlots#LEGS_BASE} has no pair for either to inspect:
	 * those legs render in whatever colours the model file itself is authored in, and
	 * both rules pass it in silence having asked nothing. <b>56 of the 364 citizens are
	 * in that position.</b>
	 *
	 * <p>That is the most plausible remaining explanation for the half of the 2026-08-31
	 * report that the gamut rule could not account for — the owner named Falador and
	 * Lumbridge, Falador held three offenders and Lumbridge held none — because eight of
	 * the 56 are in Lumbridge.
	 *
	 * <h2>What those eight actually render, and why the question is closed</h2>
	 *
	 * <p>Measured the same way {@link BodySlots} was: a read-only decode of {@code idx7}
	 * in the 1.12.36 cache, taking every face colour on every {@link BodySlots#LEGS}
	 * model each record carries whose vertices span mid-shin ({@code y = -55}), after
	 * applying whatever pairs the record does carry.
	 *
	 * <ul>
	 *   <li><b>"Sue"</b> — greys {@code #574D4C}, {@code #817372}, {@code #796B6A}, a
	 *       near-black {@code #260301}, and {@link BodySlots#LEGS_BASE} itself
	 *       unrepainted, which renders dark green.</li>
	 *   <li><b>"Prisoner"</b> — greys {@code #706363}, {@code #332D2D}.</li>
	 *   <li><b>"Grimefang"</b> and <b>"Sludgenose"</b> — {@code #8C7A5F},
	 *       {@code #5D3103}, {@code #747C17}. Both are goblins, on the goblin rig, which
	 *       is why {@link #everyRecordTheRuleSkipsIsSkippedForAStatedReason} already
	 *       excludes them from the slot rules.</li>
	 *   <li><b>"Rick"</b> — {@code #3A2A06}, {@code #260301} and the legs base again.</li>
	 *   <li><b>"Scruffy"</b> — greys {@code #463E3D}, {@code #685C5B}.</li>
	 *   <li><b>"Drunken dwarf"</b> — {@code #7E120D}. A dwarf, on the dwarf rig.</li>
	 *   <li><b>"Limping Locke"</b> — {@code #171600}, {@code #C9D0DA}.</li>
	 * </ul>
	 *
	 * <p><b>None of it is flesh-toned, and that is a finding rather than a hedge.</b>
	 * Three of the colours are inside {@link CitizenEcho#isFlesh}'s gamut — the goblins'
	 * {@code #8C7A5F} at hue 6, saturation 1, lightness 59, and Rick's {@code #3A2A06} at
	 * hue 7, saturation 6, lightness 16 — but the first two are on goblin legs, and
	 * lightness 16 against the skin base's lightness 70 is black. There is no bare leg
	 * among the eight, so the Lumbridge half of the report is closed as not reproducible
	 * from the data rather than left open.
	 *
	 * <p>Two earlier narrowings of it were wrong and are corrected here. <b>Six</b>
	 * pre-existing Lumbridge records recolour a legs slot, not four: "Ava" ({@code 8472}),
	 * "Mike" ({@code 37394}), "Fisherman" ({@code 8472}), "Thalindra" ({@code 10508}),
	 * "Dark wizard" ({@code 10508}) and "Grace" ({@code 34213} — hue 33, saturation 3,
	 * lightness 37, a mid teal, which had been described as near-black). None is inside
	 * the gamut.
	 *
	 * <h2>What this test can and cannot assert</h2>
	 *
	 * <p>It cannot re-derive the decode: a test that read a cache would pass or fail
	 * depending on whose machine it ran on, which is the argument {@link BodySlots}'s own
	 * javadoc makes. So it pins the <b>population</b> the decode was performed over — the
	 * count, the per-city split and the eight Lumbridge names. A 57th record, or a
	 * different eight in Lumbridge, fails here and is a decode somebody has to do rather
	 * than a number to bump.
	 *
	 * <h2>The 53rd, decoded</h2>
	 *
	 * <p>It was 52 until the Falador set pieces (NOTICE item 14). The 53rd is
	 * <b>"Emmot"</b>, the child jumping beside the water queue, a whole copy of the
	 * model ids of the shipped child "Liam" (already one of the 52) with a palette of his
	 * own. It is not Liam's palette re-dealt, and the difference is worth saying: Emmot adds
	 * a pair on {@code 22426} (to {@code 1704}) that Liam lacks, a colour on 34 faces of
	 * {@code 56138} and 36 of {@code 56164} (counted with {@code CT_FACES=1 ct model}
	 * against OpenRS2 cache #2740 on 2026-10-15), which Liam leaves as authored. Neither is a
	 * legs model ({@code 56164} is the hands), so the decode below is unaffected. His legs
	 * model {@code 56179} was decoded with {@code ct model} against OpenRS2 cache #2740
	 * on 2026-10-14: 148 faces in {@code 11162} (68), {@code 22424} (62), {@code 908}
	 * (10) and {@code 4550} (8). His pairs repaint the first two to {@code 39326} (hue
	 * 38, saturation 3, lightness 30, a dark blue) and {@code 30} (lightness 30, a dark
	 * grey); {@code 908} is a near-black red at lightness 12. The eight {@code 4550}
	 * faces are the skin base, unrepainted, and they are the model's own: the same eight
	 * render on "Liam", whose kit this is and whose pairs do not touch {@code 4550}
	 * either. No leg on him is painted a complexion by anything this project wrote.
	 *
	 * <h2>The 54th, decoded</h2>
	 *
	 * <p>Varrock's set pieces (same day) added <b>"Tamsin"</b>, the child beside the
	 * fountain queue: the same kit as "Emmot" and "Liam", so the same {@code 56179} legs
	 * model, the same four colours and the same eight unrepainted {@code 4550} faces, and
	 * the same pairs as Emmot's, four by slot ({@code 22426}, {@code 22424}, {@code 11162}
	 * and {@code 6550}), with the two that reach the legs landing on the same two colours
	 * ({@code 11162} to {@code 39326}, {@code 22424} to {@code 30}).
	 * Nothing about the decode differs, which is why she is counted here and not argued.
	 *
	 * <h2>The 55th and 56th, decoded</h2>
	 *
	 * <p>The four other water queues (2026-10-15) added <b>"Samir"</b> at Al Kharid's well
	 * and <b>"Perkin"</b> at Ardougne's, on the same kit as "Emmot", "Liam" and "Tamsin":
	 * the same {@code 56179} legs model, the same four colours and the same eight
	 * unrepainted {@code 4550} faces, and the same four pairs by slot as Emmot and Tamsin, with palettes of their
	 * own. The two that reach the legs are {@code 11162} and {@code 22424}. "Samir" repaints them to {@code 54818}
	 * (hue 53, saturation 4, lightness 34) and {@code 28} (a grey at lightness 28);
	 * "Perkin" to {@code 27044} (hue 26, saturation 3, lightness 36) and {@code 32} (a
	 * grey at lightness 32). None is inside {@link CitizenEcho#isFlesh}'s gamut (hue 2 to
	 * 7), so nothing on either of them is painted a complexion by this project.
	 *
	 * <h2>The 57th to 91st, decoded</h2>
	 *
	 * <p>The town strays (NOTICE item 20, 2026-12-06) added 35 animals whose body model is
	 * in {@link BodySlots#LEGS}, because the model's own vertices reach the ground, and
	 * none of them aims a slot at {@link BodySlots#LEGS_BASE}, because an animal's legs
	 * are not a separate garment: they are part of one mesh and take the coat colour the
	 * rest of the body takes. By body:
	 * <ul>
	 *   <li>18 cats on {@code 3010} (the world cat's body; {@code 3006} is its head),
	 *       recoloured on the cat's three slots {@code 61}, {@code 16} and {@code 127}.</li>
	 *   <li>9 stray dogs on {@code 18168} with {@code 18169} or {@code 18170} (the game's
	 *       Stray dog 2902/2922/3829/3830 bodies; {@code 18167} is the head), recoloured on
	 *       {@code 33}, {@code 49} and {@code 24}.</li>
	 *   <li>5 house dogs, one body each: Corgi {@code 55847} and {@code 61978}, Chihuahua
	 *       {@code 61972} and {@code 61974}, Border Collie {@code 61976}. The two pugs
	 *       ({@code 55851}, {@code 61984}, {@code 61985}) are measured feet-only and are
	 *       not here.</li>
	 *   <li>Al Kharid's jackal {@code 26260}, the small lizard {@code 9831} and
	 *       Lumbridge's hen {@code 23905}.</li>
	 * </ul>
	 * Several coats are browns, gingers and tans, and those sit inside
	 * {@link CitizenEcho#isFlesh}'s hue band, which is right for fur and is not a
	 * complexion: there is no human skin on any of these bodies for a colour to be
	 * mistaken for. By city the 35 are Al Kharid 5, Lumbridge 5, Catherby 4, Draynor 4,
	 * Grand Exchange 4, Varrock 4, Ardougne 3, Edgeville 3 and Falador 3; Lumbridge's
	 * five are "Tatters", "Nutmeg", "Pudding", "Old Tom" and "Mrs Pecks" (the hen).
	 */
	@Test
	public void theRecordsWithLegsAndNoLegsSlotAreCountedAndNoneOfThemIsBare()
	{
		TreeSet<String> inLumbridge = new TreeSet<>();
		TreeMap<String, Integer> byCity = new TreeMap<>();
		int blind = 0;

		for (EntityDefinition entity : shipped())
		{
			if (!entity.getType().isCitizen()
				|| !fills(entity, BodySlots.LEGS)
				|| paints(entity, BodySlots.LEGS_BASE))
			{
				continue;
			}

			blind++;
			City city = City.of(entity.getCityRegionId());
			assertNotNull(entity.label() + " stands in a region no city claims, so this "
				+ "count cannot be read city by city", city);
			byCity.merge(city.getLabel(), 1, Integer::sum);
			if (city == City.LUMBRIDGE)
			{
				inLumbridge.add(entity.getName());
			}
		}

		TreeMap<String, Integer> expected = new TreeMap<>();
		// Every city moved again with the town strays (NOTICE item 20, 2026-12-06), by the
		// figures in the javadoc's last section: until then Al Kharid 5, Ardougne 5,
		// Catherby 4, Draynor 2, Edgeville 1, Falador 4, Grand Exchange 1, Lumbridge 8 and
		// Varrock 26.
		// 4 and 4 until the four other water queues (2026-10-15) put "Samir" and "Perkin",
		// each a whole copy of the same child kit as "Emmot", at Al Kharid's well and
		// Ardougne's. Their kit has no legs-base slot, and a child of the other child kit
		// ("Jankin", "Jory") aims it, so Lumbridge and Edgeville do not move.
		expected.put("Al Kharid", 10);
		expected.put("Ardougne", 8);
		expected.put("Catherby", 8);
		// 6, 4, 13 and 13 for the four below that moved on 2026-12-30: the woodcutters' kit
		// (six in Draynor, three in Seers' Village) and dragon or trimmed rune platelegs.
		// Those two were 12 and 6 until later that day (NOTICE item 23).
		expected.put("Draynor", 17);
		expected.put("Edgeville", 8);
		expected.put("Falador", 14);
		expected.put("Grand Exchange", 5);
		expected.put("Lumbridge", 14);
		expected.put("Seers' Village", 4);
		// 25 until Varrock's set pieces (same day) added "Tamsin", a whole copy of the same
		// child kit as "Emmot" and "Liam".
		expected.put("Varrock", 32);

		// 52 until the Falador set pieces (NOTICE item 14) added "Emmot", decoded above;
		// 53 until Varrock's added "Tamsin", who wears the same kit; 54 until the four other
		// water queues added "Samir" and "Perkin" on it too; 56 until the town strays
		// (NOTICE item 20) added the 35 animals decoded in the javadoc's last section; 91
		// until the markets (NOTICE item 21) added eight in dragon or rune platelegs, which
		// are coloured on the armour's own bases.
		// 99 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 113 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("citizens carrying a leg model that no recolour pair aims at, so "
			+ "neither rule above has an opinion about their colour", 120, blind);
		assertEquals("and the city they are in, because Lumbridge's eight are the ones "
			+ "the 2026-08-31 report was about", expected, byCity);
		// The eight, and since the town strays (2026-12-06) Lumbridge's five strays too.
		assertEquals("the Lumbridge fourteen, each of them decoded in this test's javadoc",
			new TreeSet<>(Arrays.asList("Drunken dwarf", "Grimefang", "Limping Locke",
				"Prisoner", "Rick", "Scruffy", "Sludgenose", "Sue",
				"Tatters", "Nutmeg", "Pudding", "Old Tom", "Mrs Pecks",
				// In trimmed rune, by the cow field (NOTICE item 21).
				"Generous stranger")), inLumbridge);

		// The other half of the correction: six pre-existing Lumbridge records DO aim a
		// slot at the legs base, and the figure had been given as four.
		TreeSet<String> withALegsSlot = new TreeSet<>();
		for (EntityDefinition entity : shipped())
		{
			if (entity.getType().isCitizen()
				&& City.of(entity.getCityRegionId()) == City.LUMBRIDGE
				&& !entity.getUuid().toString().startsWith("add2")
				&& !entity.getUuid().toString().startsWith("add3")
				&& !entity.getUuid().toString().startsWith("add4")
				&& !entity.isNostalgia()
				&& paints(entity, BodySlots.LEGS_BASE))
			{
				withALegsSlot.add(entity.getName());
			}
		}
		assertEquals("pre-existing Lumbridge records that recolour a legs slot",
			new TreeSet<>(Arrays.asList("Ava", "Dark wizard", "Fisherman", "Grace",
				"Mike", "Thalindra")), withALegsSlot);
	}

	/** @return whether this record aims a {@code find} slot at {@code base} */
	private static boolean paints(EntityDefinition entity, int base)
	{
		for (short find : entity.getRecolorFind())
		{
			if ((find & 0xFFFF) == base)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * The three garment slots the gamut rule is <b>not</b> applied to, counted rather
	 * than left implicit.
	 *
	 * <p>{@link #noLegsSlotIsPaintedAColourFromTheFleshGamut} says why each is excluded.
	 * This is the guard that stops the exclusion drifting: hair and footwear cannot be
	 * widened to without refusing the game's own base colours, but the torso could be,
	 * and the only thing standing between "seventeen tan jerkins nobody has complained
	 * about" and "the same fault as the trousers, one garment up" is somebody looking. A
	 * new one fails here and a human decides, which is the same shape as
	 * {@link #theSkinBaseOnANonGarmentSlotIsUpstreamsAloneAndIsNamed}.
	 */
	@Test
	public void theOtherGarmentSlotsStillCarryTansAndTheCountIsPinned()
	{
		int torso = 0;
		int hair = 0;
		int footwear = 0;

		for (EntityDefinition entity : shipped())
		{
			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();

			for (int i = 0; i < find.length; i++)
			{
				if (!CitizenEcho.isFlesh(replace[i]))
				{
					continue;
				}

				int base = find[i] & 0xFFFF;
				if (base == BodySlots.TORSO_BASE)
				{
					torso++;
				}
				else if (base == BodySlots.HAIR_BASE)
				{
					hair++;
				}
				else if (base == BodySlots.BOOT_BASE)
				{
					footwear++;
				}
			}
		}

		// 14 until the town strays (NOTICE item 20): "Squeak", Ardougne's rat, paints his
		// model's fur colour 8741 (which is the kit torso base's number, not a torso) a rat
		// brown, 6312 (hue 6, saturation 1, lightness 40).
		// 15 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("torso slots painted a flesh-gamut colour — tan and leather jerkins, "
			+ "left alone deliberately", 16, torso);
		// 27 until "Maud" was re-based: her old kit had no hair slot, her new one paints
		// the hair 5904, a dark brown, which is what hair is. Nobody was repainted.
		// 28 until "Corliss" was re-based on 2026-10-15 onto "Eugene"'s kit, rotated so
		// his hair is 5532, a mid brown; "Maud" moved too and her hair stays a brown
		// (5421 for 5904), and the nine men moved onto "Nicholson"'s kit paint the hair
		// 39, 61 or 8481, none of them in the gamut. 29 until Ardougne's market square
		// (issue #8, 2026-12-05): "Emeline" wears "Odile"'s kit and her brown hair, 6817.
		// 30 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("hair slots — blond, auburn and brown, which is what the gamut is "
			+ "made of and why the rule cannot reach here", 43, hair);
		assertEquals("footwear slots — the boots base is itself inside the gamut", 1, footwear);

		// And the legs column of the same table, which is the rule.
		assertTrue("the hair base is inside the gamut, so a gamut rule on the hair slot "
			+ "would refuse the game's own hair colour", CitizenEcho.isFlesh((short) BodySlots.HAIR_BASE));
		assertTrue("and so is the boots base", CitizenEcho.isFlesh((short) BodySlots.BOOT_BASE));
		assertFalse("the torso base is outside it, so the rule would at least be coherent "
			+ "there — it is refused on evidence rather than on incoherence",
			CitizenEcho.isFlesh((short) BodySlots.TORSO_BASE));
		assertFalse("and the legs base is outside it, which is what makes the rule above "
			+ "a statement about the game's kit rather than about taste",
			CitizenEcho.isFlesh((short) BodySlots.LEGS_BASE));
	}

	/**
	 * The skin base <b>does</b> still land on six non-kit-base slots, and every one of
	 * them is upstream's and is right.
	 *
	 * <p>This is the counted-rather-than-skipped companion to the rule above, and it
	 * exists because "we fixed ours" is only an honest sentence if somebody has looked
	 * at the rest. Twelve shipped records paint {@link BodySlots#SKIN_BASE} onto a slot
	 * aimed at something other than skin. Six were this project's and were repaletted on
	 * 2026-08-30. <b>The other six were left alone, and not out of deference:</b> a
	 * read-only decode of the models each of those slots actually repaints shows they
	 * are painting skin onto skin.
	 *
	 * <ul>
	 *   <li>{@code 43072} is the base colour the kit's <b>arm and hand</b> models carry
	 *       on their cuffs — models {@code 176} and {@code 353} are a hand in
	 *       {@code 4550} below and a cuff in {@code 43072} above, and {@code 159} and
	 *       {@code 27139} are the same arrangement on a forearm. Painting it the skin
	 *       base extends the skin up the wrist, which is a rolled sleeve, not a fault.
	 *       Five of the six do this: "Forester" and "Nicholson", "Assistant Apothecary",
	 *       "Mary" and "Silver merchant".</li>
	 *   <li>{@code 27548} is the only colour on model {@code 405}, and {@code 405} is the
	 *       <b>head itself</b> ({@link BodySlots#SINGLE_COLOUR_HEAD}), not a covering for
	 *       one. "Thalindra" paints the face colour onto the face colour, which is the
	 *       one correct way to dress that model. This javadoc used to call it "a
	 *       close-fitting head covering" that "reads as a bald head", and that
	 *       misreading is what let four records ship with a black head: nothing in this
	 *       class knew {@code 405} was a face, so nothing asked what colour it was.
	 *       {@link #everyKitBuiltHumanCitizenWearsExactlyOneHead} and
	 *       {@link #noHeadIsPaintedAComplexionOutOfTheFleshGamut} ask it now.</li>
	 * </ul>
	 *
	 * <p>The point of the count is that it cannot grow in silence. A seventh, or one of
	 * these six moving onto a garment base, fails here or in the rule above.
	 */
	@Test
	public void theSkinBaseOnANonGarmentSlotIsUpstreamsAloneAndIsNamed()
	{
		List<String> ours = new ArrayList<>();
		TreeSet<String> upstream = new TreeSet<>();

		for (EntityDefinition entity : shipped())
		{
			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();

			for (int i = 0; i < find.length; i++)
			{
				if ((replace[i] & 0xFFFF) != BodySlots.SKIN_BASE
					|| (find[i] & 0xFFFF) == BodySlots.SKIN_BASE)
				{
					continue;
				}

				// Every marker, or the livery pass's 127 records (or the set pieces', or
				// the strays')
				// would be filed as upstream's and an offender among them would fail this
				// test by growing a list of *their* names — which is the one report that
				// could not be acted on. See AuthoredRecordsTest for what each prefix means.
				String uuid = entity.getUuid().toString();
				if (uuid.startsWith("add1") || uuid.startsWith("add2") || uuid.startsWith("add3")
					|| uuid.startsWith("add4") || uuid.startsWith("add5")
					|| uuid.startsWith("add6"))
				{
					ours.add(entity.label() + " slot " + i + " find=" + (find[i] & 0xFFFF));
				}
				else
				{
					upstream.add(entity.getName());
				}
			}
		}

		assertTrue("records this project authored still painting the skin base onto a "
			+ "slot aimed at something else: " + ours, ours.isEmpty());
		assertEquals("upstream records that do, each of them painting an arm, a hand or "
				+ "a head — see this test's javadoc",
			new TreeSet<>(Arrays.asList("Assistant Apothecary", "Forester", "Mary",
				"Nicholson", "Silver merchant", "Thalindra")),
			upstream);
	}

	/**
	 * <b>The repair made two citizens identical, and that is the answer rather than an
	 * oversight.</b>
	 *
	 * <p>"Mike" in Lumbridge and the "Gardener" in Varrock now carry the same
	 * {@code modelIds}, the same {@code modelRecolorFind} and the same
	 * {@code modelRecolorReplace}. They did not before: Mike's index 6 held
	 * {@link BodySlots#ELDER_CHAOS_HOOD} where the Gardener's holds
	 * {@link BodySlots#KIT_LEGS}, and putting the legs back is what closed the gap.
	 *
	 * <p>Three reasons it is left:
	 *
	 * <ul>
	 *   <li><b>The difference was the bug.</b> Both are upstream's, both are gardeners,
	 *       both carry the watering can {@code 7368} and a {@code gardenerScript}. Mike
	 *       was authored as the same figure with one id mis-pasted. Restoring the leg
	 *       restored him to the gardener he was written as; keeping him different would
	 *       have meant preserving the paste.</li>
	 *   <li><b>Nobody can see both.</b> A twin is a problem because two identical people
	 *       standing near each other read as a rendering fault — which is what
	 *       {@link CitizenEcho#MIN_SEPARATION_TILES} is for, and what the "figures in
	 *       Draynor he could not tell apart" photograph was. These two are in different
	 *       cities, governed by different checkboxes, hundreds of tiles apart.</li>
	 *   <li><b>Choosing them a different trouser would be authoring.</b> The repair's
	 *       whole discipline is that it puts back the part the donor kit carries, and
	 *       the donor kit carries {@code 28285}. Picking a different leg to avoid a
	 *       resemblance nobody can observe would be the first hand-authored appearance
	 *       decision in the pass.</li>
	 * </ul>
	 *
	 * <p>What this test pins is that the resemblance stays where it is harmless. It does
	 * <b>not</b> claim the dataset has no other identical pairs — it has several,
	 * upstream's, including two in one region file — only that this one, which this
	 * project created, is two cities apart.
	 */
	@Test
	public void theOneTwinTheRepairCreatedIsTwoCitiesApart()
	{
		EntityDefinition mike = null;
		EntityDefinition gardener = null;
		for (EntityDefinition entity : shipped())
		{
			if ("Mike".equals(entity.getName()))
			{
				mike = entity;
			}
			else if ("Gardener".equals(entity.getName()))
			{
				gardener = entity;
			}
		}

		assertTrue("both gardeners have to still be in the dataset",
			mike != null && gardener != null);
		assertTrue("the repair made them pixel-identical, which is the fact being pinned",
			Arrays.equals(mike.getModelIds(), gardener.getModelIds())
				&& Arrays.equals(mike.getRecolorFind(), gardener.getRecolorFind())
				&& Arrays.equals(mike.getRecolorReplace(), gardener.getRecolorReplace()));
		assertTrue("and the leg that closed the gap is the donor kit's own",
			contains(mike.getModelIds(), BodySlots.KIT_LEGS));

		City mikeCity = City.of(mike.getCityRegionId());
		City gardenerCity = City.of(gardener.getCityRegionId());
		assertFalse("a twin only matters where both halves can be seen at once, so these "
				+ "two have to stay in different cities: " + mikeCity + " and " + gardenerCity,
			mikeCity == null || mikeCity == gardenerCity);
	}

	/**
	 * The kit bases this table names are the ones the plugin itself recolours against.
	 *
	 * <p>{@link BodySlots#SKIN_BASE} and {@link CitizenEcho#PLAYER_SKIN_BASE} are the
	 * same fact written down in two places — a test table and shipped code — and the
	 * two would otherwise be free to drift. The rule above and the derivation's re-deal
	 * rule would then be about different colours while reading as though they were about
	 * the same one, which is the worst kind of disagreement: silent and plausible.
	 */
	@Test
	public void theKitBaseColoursAreTheOnesThePluginItselfUses()
	{
		assertEquals("the lint and the derivation have to mean the same colour",
			CitizenEcho.PLAYER_SKIN_BASE, BodySlots.SKIN_BASE);
		assertFalse("the skin base is not a garment base",
			BodySlots.NON_SKIN_KIT_BASES.contains(BodySlots.SKIN_BASE));
		assertEquals("hair, torso, legs and boots", 4, BodySlots.NON_SKIN_KIT_BASES.size());
	}

	private static String baseName(int base)
	{
		if (base == BodySlots.HAIR_BASE)
		{
			return "hair";
		}
		if (base == BodySlots.TORSO_BASE)
		{
			return "torso";
		}
		if (base == BodySlots.LEGS_BASE)
		{
			return "legs";
		}
		return "footwear";
	}

	/**
	 * Who the rule is <b>not</b> asked about, counted rather than skipped quietly.
	 *
	 * <p>Every exclusion below is a case where "which of your models is the boot" has
	 * no answer, rather than a case where the answer is inconvenient. The five numbers
	 * have to add up to the whole shipped roster, which is what stops an exclusion
	 * quietly widening to cover a real fault.
	 */
	@Test
	public void everyRecordTheRuleSkipsIsSkippedForAStatedReason()
	{
		int scenery = 0;
		int dressedFromAnNpc = 0;
		int notOnTheHumanRig = 0;
		int wholeFigure = 0;
		int checked = 0;

		for (EntityDefinition entity : shipped())
		{
			if (!entity.getType().isCitizen())
			{
				// A market stall has no legs and is not missing any.
				scenery++;
			}
			else if (entity.getNpcAppearanceId() != 0)
			{
				// Its body comes from a composition at spawn time, so its modelIds are
				// not what renders — LivelyEntity.loadParts sources the parts from the
				// NPC instead. There is no kit here to be missing a part of.
				dressedFromAnNpc++;
			}
			else if (!ModelSkeletons.impliedRig(entity).contains(0))
			{
				// A cat, a rat, a penguin, a swan, a dwarf, a goblin, a gnome child.
				// The three slots are measured off the human skeleton and mean nothing
				// on any other one.
				notOnTheHumanRig++;
			}
			else if (isWholeFigure(entity))
			{
				// One mesh from crown to floor — an entire NPC rather than a kit. See
				// BodySlots.WHOLE_FIGURE.
				wholeFigure++;
			}
			else
			{
				checked++;
			}
		}

		// 42, 7, 32 and 225 of 311 until the Falador set pieces (NOTICE item 14): two
		// props, eleven protesters in a Protester's (or the ghost's) composition, two
		// children on the small-humanoid rig and twelve kit-built humans.
		// 18 and 301 until the nostalgia markets (NOTICE item 21): 78 figures in an NPC's composition
		// and eleven kits.
		assertEquals("scenery", 44, scenery);
		// 96 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("citizens dressed from an NPC composition", 160, dressedFromAnNpc);
		// ... and then Varrock's (same day): the queue's two children are two more on the
		// small-humanoid rig (36), and its twelve adults and strollers are twelve more
		// kit-built humans the rule is asked about (249 of the 352). Draynor's (same day)
		// are twelve kit-built humans and nothing else (261 of the 364). The four other
		// water queues (2026-10-15) add four children on the small-humanoid rig (40) and
		// twenty kit-built adults (281 of the 388). Ardougne's market square (issue #8,
		// 2026-12-05) adds twenty kit-built adults and nothing else (301 of the 408). The
		// town strays (NOTICE item 20, 2026-12-06) add fifty animals, none of them on the
		// human skeleton (90), and no kit-built human (still 301, now of the 458).
		// 90 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("citizens that are not on the human skeleton", 102, notOnTheHumanRig);
		assertEquals("citizens that are one whole-body mesh rather than a kit", 5, wholeFigure);
		// 312 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 445 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("leaving the citizens the rule is asked about", 438, checked);
		// 408 until the town strays (NOTICE item 20) added 50 animals.
		// 458 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		// 547 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("and the five have to be the whole shipped dataset",
			749, scenery + dressedFromAnNpc + notOnTheHumanRig + wholeFigure + checked);
	}

	/**
	 * <b>The one rule that did most of the repair, and the evidence for it.</b>
	 *
	 * <p>Model {@code 54275} is not a leg and never was. What this pins is that it is
	 * no longer <i>doing a leg's job</i> anywhere: the four citizens that still carry it
	 * all have real legs, hands and boots of their own, so it is not the only thing
	 * between a citizen and a missing slot.
	 *
	 * <p>It is deliberately <b>not</b> removed from those four, and they are all
	 * upstream's. Every occurrence in the dataset is the same paste, so deleting them
	 * all would be the tidier change — and it would take {@code 54275} out of the
	 * dataset altogether and drop the distinct-model-id figure from 324 to 323, which is
	 * pinned twice and is not this pass's to move. <b>It was six until the head rules
	 * landed</b>: "Odell" and "Maud" were the two this project authored, and wearing the
	 * hood beside a head of their own put two faces in the same space — see
	 * {@link #everyKitBuiltHumanCitizenWearsExactlyOneHead}, which still names the four
	 * that remain rather than letting them pass in silence.
	 */
	@Test
	public void theElderChaosHoodIsNoLongerStandingInForALegOrABoot()
	{
		assertFalse("the hood is head geometry, not a body slot",
			BodySlots.LEGS.contains(BodySlots.ELDER_CHAOS_HOOD)
				|| BodySlots.FEET.contains(BodySlots.ELDER_CHAOS_HOOD)
				|| BodySlots.HANDS.contains(BodySlots.ELDER_CHAOS_HOOD));
		assertTrue(BodySlots.NO_SLOT.contains(BodySlots.ELDER_CHAOS_HOOD));

		List<String> carriers = new ArrayList<>();
		for (EntityDefinition entity : shipped())
		{
			if (!contains(entity.getModelIds(), BodySlots.ELDER_CHAOS_HOOD))
			{
				continue;
			}

			carriers.add(entity.label());
			assertTrue(entity.label() + " still needs the hood to look dressed",
				missingSlots(entity).isEmpty());
		}

		assertEquals("records still carrying the hood, down from 26 and then 6: " + carriers,
			4, carriers.size());
	}

	/**
	 * The table covers the dataset exactly, and the six sets partition it.
	 *
	 * <p>This is the guard that makes the rule above unable to go green by accident. A
	 * model id with no row in {@link BodySlots} would otherwise count as "not legs" in
	 * silence, so a new record could ship a leg the table has never heard of and the
	 * lint would report it as legless — or, worse, an id could be quietly moved into
	 * {@link BodySlots#LEGS} to make a fault go away and nothing would notice.
	 */
	@Test
	public void everyShippedModelIdIsClassifiedAndTheSetsPartitionTheDataset()
	{
		Set<Integer> shippedIds = new TreeSet<>();
		for (EntityDefinition entity : shipped())
		{
			for (int modelId : entity.getModelIds())
			{
				shippedIds.add(modelId);
			}
		}

		// 324 until the Falador set pieces (NOTICE item 14) brought the buckets 543 and
		// 17371 (held props) and the multicannon 2328 and flagpole 2281 (whole meshes);
		// 329 since the women's chin 437 (GitHub issue #9), which is body geometry; 342
		// since the town strays (NOTICE item 20) brought thirteen animal bodies, each with a
		// measured row in BodySlots (seven LEGS and FEET, six FEET only).
		// 342 until the markets (NOTICE item 21) brought eleven armour and weapon models.
		// 353 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("the distinct-model-id figure this table is written against",
			362, shippedIds.size());
		assertEquals("every shipped model id has a row and the table has no row for "
				+ "anything else", shippedIds, BodySlots.classified());

		// The four kinds are mutually exclusive: a prop is not a body part, a whole
		// figure is not a kit part, and a body part either fills a slot or does not.
		Set<Integer> fillsASlot = new LinkedHashSet<>(BodySlots.LEGS);
		fillsASlot.addAll(BodySlots.FEET);
		fillsASlot.addAll(BodySlots.HANDS);

		// 143 until the town strays' thirteen animal bodies (NOTICE item 20), every one of
		// which reaches the ground.
		// 156, 144 and 29 until the nostalgia markets (NOTICE item 21): legs and boots; six pieces of
		// armour and headgear; a whip and two shields.
		// 158 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("model ids that fill at least one slot", 164, fillsASlot.size());
		assertEquals("body geometry that fills none of the three", 150, BodySlots.NO_SLOT.size());
		assertEquals("held props", 32, BodySlots.HELD_PROP.size());
		// 13 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("whole-body meshes", 16, BodySlots.WHOLE_FIGURE.size());
		// 342 until the markets (NOTICE item 21) brought eleven armour and weapon models.
		// 353 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("and the four kinds have to be the 362",
			362, fillsASlot.size() + BodySlots.NO_SLOT.size()
				+ BodySlots.HELD_PROP.size() + BodySlots.WHOLE_FIGURE.size());

		assertTrue("a model cannot both fill a slot and fill none",
			disjoint(fillsASlot, BodySlots.NO_SLOT));
		assertTrue("a held prop is not body geometry",
			disjoint(BodySlots.HELD_PROP, fillsASlot) && disjoint(BodySlots.HELD_PROP, BodySlots.NO_SLOT));
		assertTrue("a whole figure is not a kit part",
			disjoint(BodySlots.WHOLE_FIGURE, fillsASlot)
				&& disjoint(BodySlots.WHOLE_FIGURE, BodySlots.NO_SLOT)
				&& disjoint(BodySlots.WHOLE_FIGURE, BodySlots.HELD_PROP));
	}

	/**
	 * <b>Held props are not body geometry</b>, stated as its own rule because getting
	 * it wrong is what made the first attempt at this repair measure the wrong thing.
	 *
	 * <p>"Mike" carries a watering can that sits in the leg band. If it counted, he
	 * would have a small tidy gap instead of no legs, and the fix would have been
	 * argued about in units rather than in slots.
	 */
	@Test
	public void aHeldPropNeverCountsAsABodyPart()
	{
		int wateringCan = 7368;
		assertTrue("the watering can is a prop", BodySlots.HELD_PROP.contains(wateringCan));

		EntityDefinition mike = null;
		for (EntityDefinition entity : shipped())
		{
			if ("Mike".equals(entity.getName()))
			{
				mike = entity;
			}
		}

		assertTrue("Mike has to still be in Lumbridge carrying his can",
			mike != null && contains(mike.getModelIds(), wateringCan));
		assertTrue("and he has to have legs now", missingSlots(mike).isEmpty());
		assertTrue("which came from the hood he was wearing on his shin",
			contains(mike.getModelIds(), BodySlots.KIT_LEGS));
		assertFalse("the hood is gone from his kit",
			contains(mike.getModelIds(), BodySlots.ELDER_CHAOS_HOOD));
	}

	// --- heads ----------------------------------------------------------------

	/**
	 * <b>Nobody wears two faces.</b> Every kit-built human has exactly one head model,
	 * and the one exception is a full helm, which stands in for the head and has none.
	 *
	 * <h2>What went wrong</h2>
	 *
	 * <p>The owner looked at Draynor and said "Odell doesn't look good". Odell wore
	 * model {@code 208}, a hooded head, <i>and</i> model {@code 54275}, a head with a
	 * brown-red hood on it ({@link BodySlots#HEAD} says how both were measured): two
	 * sets of 38 skin faces and two hoods in one space, in the palette of a different
	 * figure, so the result was a white torso under a red-brown hood on a doubled
	 * head. "Maud" wore the same hood over {@code 391}, and over {@code 228} as well,
	 * which is a head of its own: three faces.
	 *
	 * <p>Nothing was looking. {@link BodySlots} had a row for every shipped model and
	 * no row that said which of them is a head, and
	 * {@link #everyKitBuiltHumanCitizenHasLegsHandsAndFeet} is about the other end of
	 * the body. Both were re-based on whole kits that wear one head
	 * ({@code AuthoredRecordsTest} still requires an authored kit to be a whole copy of
	 * a shipped one, so the spare hood could not simply be deleted).
	 *
	 * <h2>The records this does not fix, and why they are named instead</h2>
	 *
	 * <p>Five shipped kits still wear two or more heads, and all five are upstream's:
	 * "Lily" in Falador, and four that wear {@code 54275} beside a head of their own:
	 * "Jo", "Krazok", "Alexander" and the Varrock "Dark wizard". They are copies of the
	 * NPC definitions the dataset was built from, so they may well render the same in
	 * the game's own client; what is measured here is that two models carrying a full
	 * face share one space. They are <b>named and counted rather than excused</b>, and
	 * the comparison is exact: a sixth fails here, and
	 * so does one that has been fixed and is still on the list, so the list can only get
	 * shorter.
	 *
	 * <h2>Mutation, and what it caught</h2>
	 *
	 * <ul>
	 *   <li>Putting "Odell"'s old kit back ({@code 208} with {@code 54275}) turns this red:
	 *       the label is not on the list.</li>
	 *   <li>Putting "Maud"'s old kit back ({@code 391}, {@code 228} and {@code 54275})
	 *       turns it red the same way.</li>
	 *   <li>"Berta" wore a whole copy of "Lily"'s kit ({@code 217} with {@code 390}) until
	 *       the follow-up pass re-based her on "Jofridr"'s, which has one head
	 *       ({@code 378}). Putting her old {@code modelIds} back turns this red, because
	 *       she is no longer on the list, and so does leaving her on the list now that
	 *       she wears one head.</li>
	 *   <li>Deleting the {@code 229} exemption turns it red on the eight helmed citizens,
	 *       which is what proves the exemption is exercised rather than decorative.</li>
	 * </ul>
	 */
	@Test
	public void everyKitBuiltHumanCitizenWearsExactlyOneHead()
	{
		List<String> offenders = new ArrayList<>();
		TreeSet<String> multiHeaded = new TreeSet<>();
		TreeSet<String> helmed = new TreeSet<>();
		int checked = 0;

		for (EntityDefinition entity : shipped())
		{
			if (!isKitBuiltHuman(entity))
			{
				continue;
			}

			checked++;
			List<Integer> heads = headsOf(entity);
			boolean helm = BodySlots.FULL_HELMS.stream().anyMatch(id -> contains(entity.getModelIds(), id));
			if (helm)
			{
				helmed.add(entity.getName());
			}

			int expected = helm ? 0 : 1;
			if (heads.size() == expected)
			{
				continue;
			}

			String label = entity.getName() + " in " + entity.getRegionId();
			if (heads.size() > 1)
			{
				multiHeaded.add(label);
				if (KNOWN_MULTI_HEADED.contains(label))
				{
					continue;
				}
			}

			offenders.add(label + ".json wears " + heads.size() + " head model(s) " + heads
				+ " where a " + (helm ? "helmed" : "bareheaded") + " kit wears " + expected
				+ " — " + Arrays.toString(entity.getModelIds()));
		}

		assertTrue("citizen(s) wearing the wrong number of heads: " + offenders,
			offenders.isEmpty());
		assertEquals("kits that wear more than one head, which are all named above and "
			+ "can only be removed from that list", KNOWN_MULTI_HEADED, multiHeaded);
		assertEquals("citizens in a full helm, which has no face", new TreeSet<>(Arrays.asList(
			"Aymer", "Demon Butler", "Gaultier", "Gorm", "Rowe", "Sergeant Damien", "Symon",
			"Thackeray",
			// The markets' trimmed rune (NOTICE item 21), in model 218 rather than 229.
			"Dragon med helm seller", "Godsword buyer", "Saradomin armour seller",
			"Trimmed rune seller",
			// And the three in it at Edgeville and the cow field (2026-12-30).
			"Generous stranger", "Team captain", "Trimmed pker")), helmed);

		// The sample guard: the rule is inside a loop, so a predicate that stopped matching
		// would pass this having asked nothing. 225 until the Falador set pieces (NOTICE
		// item 14) added twelve kit-built humans, each with one head; 237 until Varrock's
		// twelve (same day), each with one head too; 249 until Draynor's twelve (same day),
		// the same; 301 since Ardougne's market square's twenty (issue #8), the same.
		// 301 until the nostalgia markets (NOTICE item 21): seven kits in dragon, four in trimmed rune;
		// 312 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 445 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("kit-built human citizens the rule was asked about", 438, checked);
	}

	/**
	 * The kits that wear two or more heads, label by label.
	 *
	 * @see #everyKitBuiltHumanCitizenWearsExactlyOneHead
	 */
	private static final TreeSet<String> KNOWN_MULTI_HEADED = new TreeSet<>(Arrays.asList(
		"Alexander in 12853", "Dark wizard in 12853", "Jo in 12852", "Krazok in 12852",
		"Lily in 12854"));

	/**
	 * The female hair-and-head kit: identity kit 51, body part 7, whose one model is
	 * {@code 391} (read from the identity kit table of OpenRS2 cache #2740, build 241,
	 * on 2026-10-15).
	 */
	private static final int FEMALE_HEAD_KIT = 391;

	/**
	 * The male jaw kits: identity kits 10 to 17, body part 1, whose models are
	 * {@code 246} to {@code 253} (same table, same day). A beard or a bare chin.
	 */
	private static final Set<Integer> MALE_JAWS = new TreeSet<>(Arrays.asList(
		246, 247, 248, 249, 250, 251, 252, 253));

	/**
	 * <b>No man wears the female head kit.</b> A kit that carries {@code 391} and a male
	 * jaw is a man's body and chin under a woman's head and hair, which is what the
	 * owner's "Draynor NPCs aren't showing up properly" was partly about: one head, so
	 * {@link #everyKitBuiltHumanCitizenWearsExactlyOneHead} is satisfied, and the wrong
	 * one.
	 *
	 * <p>On 2026-10-15 "Corliss", "Hollis", "Bertram" and "Orrick" in Draynor and "Alard"
	 * on the Ardougne farm were re-based onto shipped male kits with one head. Seventeen
	 * more were named here until a second pass the same day re-based them too: fourteen
	 * of the livery pass's, in eight cities, and three set pieces ("Elias" in Falador,
	 * "Odo" and "Berenger" in Varrock), all copies of "Sefton"'s or "Andre"'s kit. Those
	 * on "Andre"'s now wear "Charlie"'s, the same body under head {@code 217} and jaw
	 * {@code 246}, palette kept; those on "Sefton"'s wear "Nicholson"'s, the same body
	 * under head {@code 217}, jaw {@code 246} and his hat, with the torso and legs colours
	 * kept and a cuff and hair colour added. What is left is upstream's own five ("Andre",
	 * "Sefton", "Jo", "Alexander" and the "Smithing apprentice"), the kits the others were
	 * copied from. The comparison is exact, so a new one fails here, and so does one that
	 * has been fixed and is still on the list.
	 *
	 * <p>Mutation (2026-10-15): putting "Hollis" back on "Andre"'s kit ({@code 391} for
	 * {@code 217}, {@code 249} for {@code 246}) turned this red, with his label not on
	 * the list; so did emptying {@link #MALE_JAWS}, with all twenty-two missing. Putting
	 * "Maud"'s old kit back ({@code 391}, {@code 228} and {@code 54275}) turns this red
	 * and still turns {@link #everyKitBuiltHumanCitizenWearsExactlyOneHead} red as well,
	 * so the older guard was not made redundant by this one. After the second pass:
	 * putting "Odo" back on head {@code 391} turned it red, naming him, and emptying
	 * {@link #MALE_JAWS} turned it red with the five upstream names missing.
	 */
	@Test
	public void noManWearsTheFemaleHeadKit()
	{
		TreeSet<String> found = new TreeSet<>();
		int checked = 0;
		for (EntityDefinition entity : shipped())
		{
			if (!isKitBuiltHuman(entity))
			{
				continue;
			}

			checked++;
			if (!contains(entity.getModelIds(), FEMALE_HEAD_KIT))
			{
				continue;
			}
			for (int modelId : entity.getModelIds())
			{
				if (MALE_JAWS.contains(modelId))
				{
					found.add(entity.getName() + " in " + entity.getRegionId());
					break;
				}
			}
		}

		assertEquals("men under the female head kit, which can only be removed from this "
			+ "list", KNOWN_MEN_UNDER_THE_FEMALE_HEAD, found);
		// 301 until the nostalgia markets (NOTICE item 21): seven kits in dragon, four in trimmed rune.
		// 312 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 445 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("kit-built human citizens the rule was asked about", 438, checked);
	}

	/**
	 * Upstream's own five, which are the kits the others were copied from and are left
	 * as upstream shipped them. Nothing this project authored is on it.
	 *
	 * @see #noManWearsTheFemaleHeadKit
	 */
	private static final TreeSet<String> KNOWN_MEN_UNDER_THE_FEMALE_HEAD = new TreeSet<>(Arrays.asList(
		"Alexander in 12853", "Andre in 12342", "Jo in 12852", "Sefton in 12853",
		"Smithing apprentice in 12853"));

	/**
	 * Every head the game builds a woman on: the female hair-and-head models. {@code 391}
	 * is the identity kit's ({@link #FEMALE_HEAD_KIT}); {@code 378}, {@code 390},
	 * {@code 393} and {@code 398} are the other female heads that NPC definitions use.
	 */
	private static final Set<Integer> FEMALE_HEADS = new TreeSet<>(Arrays.asList(
		378, 390, 391, 393, 398));

	/**
	 * Every female jaw piece, as listed in GitHub issue #9's investigation: the chin and
	 * lower face that sits under a female head. {@code 437} is the one the 2024 game
	 * update split out of the head; every game NPC with a female head carries it today,
	 * usually as the last model in its list (checked on 2026-12-05 against the 1.12.36
	 * NPC definitions for Jennifer, Katrine, Anne Isaakson, Alexandra and the Wounded
	 * soldiers, all of them with {@code 437} and none with a male jaw).
	 */
	private static final Set<Integer> FEMALE_JAWS = new TreeSet<>(Arrays.asList(
		346, 348, 351, 419, 421, 428, 431, 437, 438, 456, 460, 469, 470, 471, 474));

	/**
	 * Citizens under a female head: 89 as of the issue #9 repair, 98 since the nine women
	 * of Ardougne's market square (issue #8, 2026-12-05), 143 and then
	 * 141 since 2026-12-30. See the test below.
	 */
	private static final int WOMEN_CHECKED = 141;

	/**
	 * <b>No shipped woman is missing her chin.</b> A kit-built citizen that wears a female
	 * head ({@link #FEMALE_HEADS}) has to wear a jaw piece too, a female one
	 * ({@link #FEMALE_JAWS}) or a male one ({@link #MALE_JAWS}, the bearded and bare
	 * chins of identity kits 10 to 17, which {@link #noManWearsTheFemaleHeadKit} already
	 * knows about).
	 *
	 * <h2>What went wrong</h2>
	 *
	 * <p>GitHub issue #9: "female citizens missing their jaws". A 2024 game update split
	 * the women's chins out of their head models into a separate model, {@code 437}, and
	 * every game NPC with a female head now carries it, usually last in its model list.
	 * Every record here was copied before that and never gained it, so 79 of the 344
	 * citizens rendered a woman whose face stopped at the mouth. Nothing in the plugin
	 * was broken: the records rendered exactly as authored. The fix appended {@code 437}
	 * to those 79 records; this is what stops the next woman being added without it.
	 *
	 * <p>The five women wearing {@code 431} (Afrah, Halima, Layla, Soraya, Samira) pass
	 * because {@code 431} is a jaw piece. Whether it looks right under their head is a
	 * pending in-game look, not something a model-id test can answer.
	 *
	 * <h2>Mutation, 2026-12-05</h2>
	 *
	 * <ul>
	 *   <li>Taking {@code 437} back off one of the 79 ("Gisele" in 10290) turns this red,
	 *       naming her.</li>
	 *   <li>Emptying {@link #FEMALE_JAWS} turns it red on every woman, which proves the
	 *       jaw set is what is being asked and not a check that cannot fail.</li>
	 *   <li>Emptying {@link #FEMALE_HEADS} turns the checked-count pin red, because a
	 *       guard that stops finding women has stopped guarding.</li>
	 * </ul>
	 */
	@Test
	public void everyShippedWomanWearsAJawPiece()
	{
		TreeSet<String> missing = new TreeSet<>();
		int women = 0;
		int wearing437 = 0;
		for (EntityDefinition entity : shipped())
		{
			if (!entity.getType().isCitizen() || entity.getNpcAppearanceId() != 0)
			{
				continue;
			}

			boolean femaleHead = false;
			boolean jaw = false;
			for (int modelId : entity.getModelIds())
			{
				femaleHead |= FEMALE_HEADS.contains(modelId);
				jaw |= FEMALE_JAWS.contains(modelId) || MALE_JAWS.contains(modelId);
			}
			if (!femaleHead)
			{
				continue;
			}

			women++;
			if (contains(entity.getModelIds(), 437))
			{
				wearing437++;
			}
			if (!jaw)
			{
				missing.add(entity.getName() + " in " + entity.getRegionId());
			}
		}

		assertEquals("women under a female head with no jaw piece at all, who would "
			+ "render without a chin", new TreeSet<String>(), missing);
		assertEquals("citizens wearing a female head, so the rule is asked of someone",
			WOMEN_CHECKED, women);
		// 79 given it in the issue #9 repair, and the nine women of Ardougne's market
		// square (issue #8), who were authored with it, as were the 45 of 2026-12-30.
		// 133 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("of them, the ones wearing the chin piece 437",
			131, wearing437);
	}

	/**
	 * <b>Nobody's face is painted a colour that is not skin.</b> Where a record aims a
	 * {@code find} slot at the colour its head is authored in, it has to answer with a
	 * colour inside {@link CitizenEcho#isFlesh}'s gamut.
	 *
	 * <h2>What went wrong</h2>
	 *
	 * <p>The owner looked at the farm outside Ardougne and said the people had no heads.
	 * They had them. "Hesper" and "Cerise" wear model {@code 405}, which is a head
	 * authored in one colour, {@code 27548}, a dark green; both repainted it
	 * {@code 10508}, a near-black brown (hue 10, saturation 2, lightness 12), and so did
	 * "Thistle" in Draynor and "Nimm" in Edgeville, so the whole head rendered as a black
	 * blob under a black hat. The donor, "Thalindra", paints the same slot {@code 4550}
	 * and looks right. The clones had been re-dealt <i>away</i> from {@code 4550}, because
	 * a rule in this class refuses the face colour on a slot aimed at anything but skin,
	 * and nobody here knew {@code 27548} on {@code 405} <i>was</i> skin, so the rule was
	 * satisfied and the face went black. {@link BodySlots#SINGLE_COLOUR_HEAD} says why.
	 * "Pell" was the same fault by another route: his face slot was {@code 43030}, a
	 * flat grey (hue 42, saturation 0), and "Nettie"'s was {@code 916}, a dark crimson.
	 *
	 * <p>The new tones are {@code 4529}, {@code 4558}, {@code 5572} and {@code 4645} for
	 * "Hesper", "Cerise", "Thistle" and "Nimm", {@code 5565} for "Pell" and {@code 4541}
	 * for "Nettie": hues 4 and 5, saturation 3 or 4, so a tanned, a fair, a golden and a
	 * brown complexion. {@code 4645} is the one "Gisele" already wears.
	 *
	 * <h2>What the rule is, and is not</h2>
	 *
	 * <p>For each head model a kit carries, the slot aimed at its face colour
	 * ({@link BodySlots#faceColourOf}) is either not there, so the face is as the game
	 * draws it, or painted a colour {@link BodySlots#isAFace} accepts: inside
	 * {@link CitizenEcho#isFlesh}'s gamut, for the reason
	 * {@link #noLegsSlotIsPaintedAColourFromTheFleshGamut} gives, <b>and at least
	 * {@link BodySlots#FACE_MIN_LIGHTNESS} light</b>.
	 *
	 * <h2>The lightness floor, and why it is here and not in the gamut</h2>
	 *
	 * <p>This rule first reused {@code isFlesh} alone, and so inherited the gamut's own
	 * blindness: it looks at hue and saturation and not at lightness, so a face of hue 4,
	 * saturation 3 and lightness 5 passed. That was shown on 2026-10-14 rather than
	 * supposed: "Hesper"'s face painted {@code 4485}, a near-black in the skin hue band,
	 * left every test in the suite green. The gamut's silence about lightness is its
	 * stated choice, and {@code CitizenEcho} stays as it is; a rule about <i>faces</i> is
	 * entitled to a stricter question than a rule about where skin-coloured paint may go,
	 * and the floor lives in {@link BodySlots#FACE_MIN_LIGHTNESS}, next to the head
	 * table, not in the plugin.
	 *
	 * <p>The measurement, over the 80 face slots now in the dataset, and the reasoning
	 * for the number are in {@link BodySlots#FACE_MIN_LIGHTNESS}'s javadoc. In one line:
	 * the darkest face the gamut accepts and upstream ships on purpose is lightness 22
	 * ("Ambatu", {@code 6806}), the lightest black face that ever shipped is lightness 12
	 * ({@code 10508}), and the floor is 17. This test measures the 22 itself, below, so
	 * the floor cannot drift out of the gap in silence.
	 *
	 * <h2>The records this does not fix</h2>
	 *
	 * <p><b>None.</b> {@link #KNOWN_OFF_GAMUT_FACES} held 24 records when this rule was
	 * written, and every one of them was this project's own: eleven of the thirty-three
	 * top-up records and thirteen of the livery pass's. They painted the face slot a dark
	 * crimson ({@code 916}), a flat grey ({@code 43030}), a shroud white, an olive or
	 * Marlow's dark green-brown ({@code 16026}), because a rotation of a donor's palette
	 * deals whatever the donor wore on the trim onto the face. All 24 were repainted on
	 * 2026-10-14 to a complexion this dataset already carried, each a different tone
	 * from its neighbours' where it could be, and the list is now empty: it stays in this
	 * class as an empty set, so that the comparison below still fails on any record that
	 * paints a face badly, and so that a name added to it is a visible decision.
	 * {@code AuthoredRecordsTest} gained a further bounded exception, the complexion
	 * lift, for the eleven that are rotations of a donor's palette;
	 * {@code everyComplexionLiftIsTheFaceSlotAndNothingElse} says what it is and what it
	 * is not.
	 *
	 * <h2>Mutation, and what it caught</h2>
	 *
	 * <ul>
	 *   <li>Putting {@code 10508} back on "Hesper"'s {@code 27548} slot turns this red,
	 *       and so does the same edit to "Cerise", "Thistle" and "Nimm".</li>
	 *   <li>Putting {@code 43030} back on "Pell"'s {@code 4550} slot turns it red, and
	 *       {@code 916} on "Nettie"'s the same.</li>
	 *   <li>Putting {@code 916} back on "Sancie"'s {@code 4550} slot (a livery record) or
	 *       {@code 43030} on "Idris"'s (a top-up one) turns it red, and so does the same
	 *       on any of the other 22.</li>
	 *   <li>Replacing the {@link BodySlots#isAFace} test in {@code refusedFacesOf} with
	 *       {@code true} does <b>not</b> turn this test red, and that is the point of
	 *       the list being empty: it used to, because every name on it stopped being an
	 *       offender, and a lint with nothing left to find cannot notice that it has
	 *       stopped looking. {@link
	 *       #theFaceRuleRefusesABlackOrGreyHeadAndAcceptsADarkComplexion} is what
	 *       notices now.</li>
	 *   <li><b>The floor.</b> Painting "Hesper"'s head {@code 4485} (hue 4, saturation 3,
	 *       lightness 5) goes red here and is green in {@code AuthoredRecordsTest}, which
	 *       cannot see lightness; that is the case the floor was written for, and before
	 *       it existed this edit left the whole suite green. Painting it {@code 4645},
	 *       the dark-skinned complexion at lightness 37 that "Nimm" already wears, stays
	 *       green. Raising {@link BodySlots#FACE_MIN_LIGHTNESS} to 23 turns the test red
	 *       on "Ambatu", which is the upper edge of the gap; lowering it to 5 lets
	 *       {@code 4485} through and turns {@link
	 *       #theFaceLightnessFloorSitsInTheGapBetweenTheBlackHeadAndTheDarkestComplexion}
	 *       red, which is the lower edge.</li>
	 * </ul>
	 *
	 * <h2>The neighbouring guards, re-broken after this one went in</h2>
	 *
	 * <p>This project has had four cases where a new check made an older test vacuous,
	 * so these were each run on 2026-10-14 and each went red:
	 *
	 * <ul>
	 *   <li><b>The skin-base ban.</b> {@code 4550} on "Hesper"'s head slot, the one value
	 *       this rule would accept: {@link #theSkinBaseOnANonGarmentSlotIsUpstreamsAloneAndIsNamed}
	 *       goes red, and so does {@code AuthoredRecordsTest}. {@code 4550} on "Odell"'s
	 *       torso: {@link #noKitGarmentSlotIsPaintedTheColourTheGamePaintsFaces} goes
	 *       red. That is why the four farm women wear a tone near the skin base and
	 *       not the skin base: the ban is intact, and the head rules sit beside it.</li>
	 *   <li><b>The legs and flesh rule.</b> A complexion on "Odell"'s trousers turns
	 *       {@link #noLegsSlotIsPaintedAColourFromTheFleshGamut} red.</li>
	 *   <li><b>Body slots.</b> Taking "Odell"'s trousers or "Maud"'s boots out of their
	 *       new kits turns {@link #everyKitBuiltHumanCitizenHasLegsHandsAndFeet} red.</li>
	 *   <li><b>The kit-donor rule in {@code AuthoredRecordsTest}.</b> Reversing "Odell"'s
	 *       {@code modelIds}, giving him his donor's palette unchanged, and giving "Maud"
	 *       a palette that is not a rotation each turn
	 *       {@code everyAuthoredKitIsAWholeCopyOfAShippedKitWithThePaletteReDealt} red.</li>
	 * </ul>
	 */
	@Test
	public void noHeadIsPaintedAComplexionOutOfTheFleshGamut()
	{
		List<String> offenders = new ArrayList<>();
		TreeSet<String> offGamut = new TreeSet<>();
		int slotsAsked = 0;
		int darkestInGamut = Integer.MAX_VALUE;
		String darkestInGamutOwner = null;

		for (EntityDefinition entity : shipped())
		{
			if (!isKitBuiltHuman(entity))
			{
				continue;
			}

			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();
			String label = entity.getName() + " in " + entity.getRegionId();

			for (int i : faceSlotsOf(entity.getModelIds(), find))
			{
				slotsAsked++;
				if (CitizenEcho.isFlesh(replace[i]) && (replace[i] & 0x7F) < darkestInGamut)
				{
					darkestInGamut = replace[i] & 0x7F;
					darkestInGamutOwner = label;
				}
			}

			// The rule itself, in one method, so that the control below asks the very same
			// question of a record this file builds rather than of a copy of its logic.
			for (int packed : refusedFacesOf(entity.getModelIds(), find, replace))
			{
				offGamut.add(label);
				if (!KNOWN_OFF_GAMUT_FACES.contains(label))
				{
					offenders.add(label + ".json paints its face " + packed + " — hue "
						+ (packed >>> 10) + ", saturation " + ((packed >>> 7) & 0x07)
						+ ", lightness " + (packed & 0x7F));
				}
			}
		}

		assertTrue("citizen(s) whose face is painted a colour that is not skin, or is skin "
				+ "and black: " + offenders,
			offenders.isEmpty());
		assertEquals("every name on KNOWN_OFF_GAMUT_FACES must still be an offender, so "
			+ "that the list can only shrink", KNOWN_OFF_GAMUT_FACES, offGamut);

		// The sample guard: the rule is inside a loop over slots. 75 until "Berta" was
		// re-based on a kit that has no skin slot at all, so her face is the game's own.
		// 74 until the Falador set pieces (NOTICE item 14): six of their twelve kit-built
		// humans re-deal the face, each inside the gamut and above the floor. 80 until
		// Varrock's (same day): four of its twelve do the same (84), and four of Draynor's
		// twelve (same day) as well (88), and seven of the four other water queues' twenty
		// adults (2026-10-15) re-deal the face, each inside the gamut and above the floor.
		// 95 until "Marlow" was re-based the same day onto "Charlie"'s kit, which has no
		// skin slot, so his face is the game's own. 94 until Ardougne's market square
		// (issue #8, 2026-12-05): eight of its twenty re-deal the face, each inside the
		// gamut and above the floor.
		// 102 until the townsfolk and nostalgia scenes of 2026-12-30.
		// 144 until Draynor was reworked on 2026-12-30 (NOTICE item 23).
		assertEquals("face slots the rule was asked about", 146, slotsAsked);

		// The measurement the floor rests on, taken from the data on every run so that it
		// cannot be a number in a javadoc that stopped being true. See
		// BodySlots.FACE_MIN_LIGHTNESS.
		assertEquals("the darkest face the gamut accepts: " + darkestInGamutOwner,
			22, darkestInGamut);
		assertTrue("the floor is above the darkest face the gamut accepts, so it would "
				+ "refuse " + darkestInGamutOwner + ", which upstream ships on purpose",
			BodySlots.FACE_MIN_LIGHTNESS <= darkestInGamut);
	}

	/**
	 * <b>The lightness floor sits in a measured gap, and both edges of the gap are held
	 * here.</b> See {@link BodySlots#FACE_MIN_LIGHTNESS} for the measurement.
	 *
	 * <ul>
	 *   <li>Above it: the darkest complexion the dataset ships on purpose, {@code 6806}
	 *       (hue 6, saturation 5, lightness 22), and the dark-skinned {@code 4645} at 37,
	 *       are faces.</li>
	 *   <li>Below it: {@code 4485}, hue 4, saturation 3, lightness 5 and the probe that
	 *       stayed green before the floor existed, is in the gamut and is not a face;
	 *       and {@code 10508}, the lightest black that shipped, is neither.</li>
	 *   <li>The floor is strictly between 12 and 22, so it does not sit on either edge.</li>
	 * </ul>
	 *
	 * <p>Mutation: setting {@code FACE_MIN_LIGHTNESS} to 5 turns this red on
	 * {@code 4485}; to 23, on {@code 6806}; deleting the lightness clause from
	 * {@code isAFace} turns it red on {@code 4485} the same way.
	 */
	@Test
	public void theFaceLightnessFloorSitsInTheGapBetweenTheBlackHeadAndTheDarkestComplexion()
	{
		assertTrue("4485 is inside the flesh gamut, which is the whole problem",
			CitizenEcho.isFlesh((short) 4485));
		assertEquals("and it is lightness 5", 5, 4485 & 0x7F);
		assertFalse("so a black head in the skin hue band is not a face",
			BodySlots.isAFace((short) 4485));
		assertFalse("and neither is the black that four records shipped",
			BodySlots.isAFace((short) 10508));
		assertEquals("10508 is lightness 12", 12, 10508 & 0x7F);

		assertTrue("the darkest complexion upstream ships is a face",
			BodySlots.isAFace((short) 6806));
		assertEquals("and it is lightness 22", 22, 6806 & 0x7F);
		assertTrue("a dark brown complexion is a face", BodySlots.isAFace((short) 4645));
		assertTrue("the skin base is a face", BodySlots.isAFace((short) 4550));

		assertTrue("the floor is above the lightest black ever shipped",
			BodySlots.FACE_MIN_LIGHTNESS > 12);
		assertTrue("and below the darkest complexion upstream ships",
			BodySlots.FACE_MIN_LIGHTNESS < 22);
	}

	/**
	 * Records that paint a head's face colour somewhere {@link BodySlots#isAFace} refuses
	 * and are not part of this pass. <b>Empty since 2026-10-14</b>: it held 24 names, every
	 * one of them a record this project authored, and all 24 were repainted. It is kept
	 * rather than deleted so that the comparison in
	 * {@link #noHeadIsPaintedAComplexionOutOfTheFleshGamut} still has a list to be exact
	 * about, and a name added here is a decision somebody has to write down.
	 */
	private static final TreeSet<String> KNOWN_OFF_GAMUT_FACES = new TreeSet<>();

	/**
	 * <b>A head and the hat on it are never the same colour.</b> On {@code 405} the
	 * face is slot {@code 27548} and the hat is slot {@code 38814}; a record that
	 * answers both with one value has a hat that cannot be told from the head under it.
	 *
	 * <p>That is what the four farm records did, in {@code 10508}. This rule is narrower
	 * than {@link #noHeadIsPaintedAComplexionOutOfTheFleshGamut} on purpose, and it is
	 * the one that would have caught the hat even if the face had been right: the hat is
	 * a garment and may be any colour, so the only thing worth asserting about it is that
	 * it is not the face.
	 *
	 * <p>Mutation: setting "Hesper"'s hat slot back to her head's colour turns this red.
	 */
	@Test
	public void theSingleColourHeadAndItsHatAreNeverOneColour()
	{
		int asked = 0;
		for (EntityDefinition entity : shipped())
		{
			if (!contains(entity.getModelIds(), BodySlots.SINGLE_COLOUR_HEAD))
			{
				continue;
			}

			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();
			int head = -1;
			int hat = -1;
			for (int i = 0; i < find.length; i++)
			{
				if ((find[i] & 0xFFFF) == BodySlots.SINGLE_COLOUR_HEAD_BASE && head < 0)
				{
					head = replace[i] & 0xFFFF;
				}
				else if ((find[i] & 0xFFFF) == BodySlots.SINGLE_COLOUR_HEAD_HAT_BASE && hat < 0)
				{
					hat = replace[i] & 0xFFFF;
				}
			}

			asked++;
			assertTrue(entity.label() + " in " + entity.getRegionId() + ".json aims a slot "
				+ "at both the head and its hat", head >= 0 && hat >= 0);
			assertTrue(entity.label() + " in " + entity.getRegionId() + ".json paints the "
				+ "hat the colour of the head under it (" + head + ")", head != hat);
		}

		// 5 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("citizens that wear the single-colour head", 10, asked);
	}

	/**
	 * <b>The hat on the single-colour head is never a complexion.</b> Model {@code 377}
	 * sits directly on {@code 405}'s face and is about the same size, so a hat painted a
	 * colour {@link BodySlots#isAFace} would accept reads as a second face stacked on the
	 * first — the doubled head the head rules exist to stop, arrived at through a
	 * garment slot instead of a second head model.
	 *
	 * <p>{@link #theSingleColourHeadAndItsHatAreNeverOneColour} does not reach this: a hat
	 * in {@code 4558} under a face in {@code 4529} is two colours, and both of them skin.
	 * Neither did the re-deal rule in {@code AuthoredRecordsTest}, until its face lift
	 * was narrowed by the same review that wrote this.
	 *
	 * <p>Mutation (2026-10-15, the one the adversarial review ran): "Hesper"'s
	 * {@code modelRecolorReplace[2]}, her hat, from {@code 43420} to {@code 4558} — red
	 * here. Before this test existed that edit left the whole suite green.
	 */
	@Test
	public void theHatOnTheSingleColourHeadIsNeverAComplexion()
	{
		int asked = 0;
		for (EntityDefinition entity : shipped())
		{
			if (!contains(entity.getModelIds(), BodySlots.SINGLE_COLOUR_HEAD))
			{
				continue;
			}

			short[] find = entity.getRecolorFind();
			short[] replace = entity.getRecolorReplace();
			for (int i = 0; i < find.length; i++)
			{
				if ((find[i] & 0xFFFF) != BodySlots.SINGLE_COLOUR_HEAD_HAT_BASE)
				{
					continue;
				}

				asked++;
				assertFalse(entity.label() + " in " + entity.getRegionId() + ".json paints the hat on "
						+ "the single-colour head a complexion (" + (replace[i] & 0xFFFF) + "), so it reads "
						+ "as a second face",
					BodySlots.isAFace(replace[i]));
			}
		}

		// 5 until the townsfolk and nostalgia scenes of 2026-12-30.
		assertEquals("hat slots on the single-colour head", 10, asked);
	}

	/**
	 * The head table is a subset of the rows already in {@link BodySlots}, its size is
	 * pinned, and a handful of its members and its two face colours are named.
	 *
	 * <p><b>What this checks, and what it does not.</b> It checks that every model in
	 * {@link BodySlots#HEAD} is also in {@link BodySlots#NO_SLOT}, so a head cannot be
	 * filed as a leg, a hand or a boot as well; that the table has exactly 29 members, so
	 * a model added to or removed from it without this number moving fails; and that
	 * the single-colour head, the hood and the helm are classified as the head rules
	 * assume.
	 *
	 * <p><b>It does not check that every head is in the table.</b> A head model that sits
	 * in {@code NO_SLOT} and was never added to {@code HEAD} passes this test, and is
	 * invisible to the head rules above, which is exactly the way four black heads
	 * shipped. Nothing in the suite measures the shipped model ids against the three
	 * criteria in {@link BodySlots#HEAD}'s javadoc; those were applied once, offline, to
	 * the 1.12.36 cache, and a model id added to the dataset later has to be measured
	 * by hand against them. That is a gap and it is written here rather than implied
	 * closed.
	 */
	@Test
	public void theHeadTableIsASubsetOfNoSlotAndItsCountIsPinned()
	{
		assertTrue("a head fills none of the three body slots",
			BodySlots.NO_SLOT.containsAll(BodySlots.HEAD));
		assertEquals("measured heads in the shipped dataset", 29, BodySlots.HEAD.size());
		assertTrue("the single-colour head is a head",
			BodySlots.HEAD.contains(BodySlots.SINGLE_COLOUR_HEAD));
		assertEquals("and its face colour is not the skin base",
			BodySlots.SINGLE_COLOUR_HEAD_BASE, BodySlots.faceColourOf(BodySlots.SINGLE_COLOUR_HEAD));
		assertEquals("every other head's is",
			BodySlots.SKIN_BASE, BodySlots.faceColourOf(391));
		assertFalse("a helm is not a head: it has no face to find",
			BodySlots.FULL_HELMS.stream().anyMatch(BodySlots.HEAD::contains));
		assertTrue("the hood carries a face, so it counts as a head beside another",
			BodySlots.HEAD.contains(BodySlots.ELDER_CHAOS_HOOD));
	}

	/**
	 * <b>The face rule bites, asked of records this test builds.</b> Since 2026-10-14
	 * {@link #KNOWN_OFF_GAMUT_FACES} is empty and no shipped record is an offender, which
	 * means {@link #noHeadIsPaintedAComplexionOutOfTheFleshGamut} would stay green if the
	 * check inside {@link #refusedFacesOf} were deleted: a lint with nothing left to find
	 * cannot notice that it has stopped looking. This is the control for that. It takes
	 * the shipped arrays of a record with the single-colour head ("Hesper") and one with
	 * an ordinary head ("Pell"), paints the face slot a handful of colours, and asks the
	 * same method the real test asks.
	 *
	 * <p>Mutation: deleting the {@code isAFace} test from {@code refusedFacesOf}, or
	 * replacing it with {@code isFlesh}, turns this red on {@code 916}, {@code 10508} or
	 * {@code 4485}.
	 */
	@Test
	public void theFaceRuleRefusesABlackOrGreyHeadAndAcceptsADarkComplexion()
	{
		EntityDefinition hesper = null;
		EntityDefinition pell = null;
		for (EntityDefinition entity : shipped())
		{
			if ("Hesper".equals(entity.getName()))
			{
				hesper = entity;
			}
			else if ("Pell".equals(entity.getName()))
			{
				pell = entity;
			}
		}
		assertNotNull("the single-colour head's worked example", hesper);
		assertNotNull("an ordinary head's worked example", pell);

		for (EntityDefinition entity : Arrays.asList(hesper, pell))
		{
			int[] models = entity.getModelIds();
			short[] find = entity.getRecolorFind();
			List<Integer> slots = faceSlotsOf(models, find);
			assertEquals(entity.getName() + " has exactly one face slot", 1, slots.size());
			int slot = slots.get(0);

			for (int refused : new int[]{4485, 10508, 916, 43030, 127})
			{
				short[] replace = entity.getRecolorReplace().clone();
				replace[slot] = (short) refused;
				assertEquals(entity.getName() + " painted " + refused + " must be refused",
					Arrays.asList(refused), refusedFacesOf(models, find, replace));
			}

			for (int accepted : new int[]{4645, 6806, 4550, 2524})
			{
				short[] replace = entity.getRecolorReplace().clone();
				replace[slot] = (short) accepted;
				assertTrue(entity.getName() + " painted " + accepted + " must be accepted",
					refusedFacesOf(models, find, replace).isEmpty());
			}
		}
	}

	/**
	 * @return the indexes of the {@code find} slots aimed at the face colour of a head
	 * this kit wears, see {@link BodySlots#faceColourOf}
	 */
	private static List<Integer> faceSlotsOf(int[] modelIds, short[] find)
	{
		TreeSet<Integer> faceColours = new TreeSet<>();
		for (int head : headsOf(modelIds))
		{
			faceColours.add(BodySlots.faceColourOf(head));
		}

		List<Integer> slots = new ArrayList<>();
		for (int i = 0; i < find.length; i++)
		{
			if (faceColours.contains(find[i] & 0xFFFF))
			{
				slots.add(i);
			}
		}
		return slots;
	}

	/**
	 * The face rule: every face slot has to be painted a colour {@link BodySlots#isAFace}
	 * accepts.
	 *
	 * @return the colours, as unsigned 16-bit values, painted on a face slot that it
	 * refuses
	 */
	private static List<Integer> refusedFacesOf(int[] modelIds, short[] find, short[] replace)
	{
		List<Integer> refused = new ArrayList<>();
		for (int i : faceSlotsOf(modelIds, find))
		{
			if (!BodySlots.isAFace(replace[i]))
			{
				refused.add(replace[i] & 0xFFFF);
			}
		}
		return refused;
	}

	/** @return the {@link BodySlots#HEAD} models in this kit, in kit order */
	private static List<Integer> headsOf(int[] modelIds)
	{
		List<Integer> heads = new ArrayList<>();
		for (int modelId : modelIds)
		{
			if (BodySlots.HEAD.contains(modelId))
			{
				heads.add(modelId);
			}
		}
		return heads;
	}

	/** @return the {@link BodySlots#HEAD} models this record wears, in kit order */
	private static List<Integer> headsOf(EntityDefinition entity)
	{
		return headsOf(entity.getModelIds());
	}

	// --- the rule, in one place -----------------------------------------------

	/**
	 * @return the slots this record's kit does not fill, in head-to-toe order. Empty
	 * for a citizen the rule has nothing against.
	 */
	private static List<String> missingSlots(EntityDefinition entity)
	{
		List<String> missing = new ArrayList<>();
		if (!fills(entity, BodySlots.LEGS))
		{
			missing.add("legs");
		}
		if (!fills(entity, BodySlots.HANDS))
		{
			missing.add("hands");
		}
		if (!fills(entity, BodySlots.FEET))
		{
			missing.add("footwear");
		}
		return missing;
	}

	private static boolean fills(EntityDefinition entity, Set<Integer> slot)
	{
		for (int modelId : entity.getModelIds())
		{
			if (slot.contains(modelId))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean isKitBuiltHuman(EntityDefinition entity)
	{
		return entity.getType().isCitizen()
			&& entity.getNpcAppearanceId() == 0
			&& ModelSkeletons.impliedRig(entity).contains(0)
			&& !isWholeFigure(entity);
	}

	private static boolean isWholeFigure(EntityDefinition entity)
	{
		for (int modelId : entity.getModelIds())
		{
			if (BodySlots.WHOLE_FIGURE.contains(modelId))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean contains(int[] modelIds, int wanted)
	{
		for (int modelId : modelIds)
		{
			if (modelId == wanted)
			{
				return true;
			}
		}
		return false;
	}

	private static boolean disjoint(Set<Integer> a, Set<Integer> b)
	{
		for (Integer value : a)
		{
			if (b.contains(value))
			{
				return false;
			}
		}
		return true;
	}

	/** Every shipped entity, through the real validation gate. */
	private static List<EntityDefinition> shipped()
	{
		RegionDataLoader loader = new RegionDataLoader(TestGson.injected());
		List<EntityDefinition> out = new ArrayList<>();
		for (int regionId : ShippedRegions.ids())
		{
			out.addAll(loader.loadRegion(regionId).getEntities());
		}

		// 311 until the Falador set pieces (NOTICE item 14) added 25 citizens and 2 props;
		// 338 until Varrock's added 14 more citizens; 352 until Draynor's added 12 more;
		// 364 until the four other water queues added 24 more; 388 until Ardougne's
		// market square added 20 more (issue #8).
		// 408 until the town strays (NOTICE item 20) added 50 citizens.
		// 458 until the nostalgia markets (NOTICE item 21) added 85 sellers and 4 buyers.
		assertEquals("the whole shipped roster", 749, out.size());
		return out;
	}
}
