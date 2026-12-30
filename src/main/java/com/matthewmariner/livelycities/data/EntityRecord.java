package com.matthewmariner.livelycities.data;

import java.util.List;

/**
 * Wire shape of one entry in {@code citizenRoster} or {@code sceneryRoster}.
 *
 * <p>One class covers both rosters: a scenery record is simply a citizen record
 * with the name/examine/remarks/animation fields absent, so a second DTO would
 * only duplicate the validation. Every field is nullable — validation happens
 * once, in {@code EntityDefinition.fromRecord}, so there is a single place that
 * decides what "unusable" means.
 *
 * <p>Fields for later milestones ({@code wanderBox*}, {@code moveAnimation},
 * {@code startScript}, {@code remarks}) are parsed but unused by the render
 * core, so enabling L2/L3 does not mean revisiting the schema.
 */
public class EntityRecord
{
	// Identity
	public String uuid;
	public Integer regionId;
	public String entityType;

	// Presentation (citizens only)
	public String name;
	public String examineText;
	public String[] remarks;

	// Placement
	public PointRecord worldLocation;
	public Integer baseOrientation;

	// Model
	public int[] modelIds;
	public int[] modelRecolorFind;
	public int[] modelRecolorReplace;

	/**
	 * Clone an existing NPC's appearance instead of listing raw {@code modelIds}.
	 *
	 * <p>Optional, and <b>it wins when it is present</b>: the models and the
	 * recolour arrays both come from {@code Client.getNpcDefinition(id)}, and this
	 * record's own {@code modelIds} / {@code modelRecolor*} are ignored (with a warn
	 * at validation time, because carrying both is an authoring mistake rather than
	 * a fallback — a recolour pair list authored against one model's palette means
	 * nothing against another's). See {@code NpcAppearance}.
	 *
	 * <p><b>Why it exists.</b> A raw model id is the fragility that killed the
	 * predecessor plugin: an August 2024 update renumbered player-model ids and its
	 * citizens broke visually. An NPC id is a named, generated constant in
	 * {@code net.runelite.api.gameval.NpcID}, is what a game update renumbers last,
	 * and — unlike a model id — can be looked up by anyone with the jar. The vendored
	 * entities keep their {@code modelIds} except where the authored array was itself
	 * the bug ("Rufus", GitHub issue #1, whose twelve ids contained no footwear);
	 * anything authored here should prefer this.
	 */
	public Integer npcAppearanceId;
	public float[] scale;
	public float[] translate;
	public List<MergedObjectRecord> mergedObjects;

	// Animation, by symbolic name
	public String idleAnimation;
	public String moveAnimation;

	/**
	 * Animations played in order, each once to its end, then the next, looping back to
	 * the first — in place of {@link #idleAnimation} for this record, which is ignored
	 * with a warning when both are present. Allowed on scenery: a turning multicannon is
	 * the reason it exists. Validated in {@code EntityDefinition.fromRecord}.
	 */
	public String[] animationCycle;

	/**
	 * One of the game's overhead prayer icons, by name ({@code "Redemption"},
	 * {@code "ProtectMelee"} ...), drawn above the figure where the game draws a
	 * player's. Citizens only; see {@code OverheadPrayer}.
	 */
	public String overheadPrayer;

	// L3 — wandering
	public PointRecord wanderBoxBL;
	public PointRecord wanderBoxTR;

	// L3 — scripted
	public String startScript;

	// Strolling — read for a StrollingCitizen only. {@code route} names an entry in
	// the same file's top-level {@code routes}; {@code routePhaseTicks} is how many
	// ticks into that loop this walker is (default 0); {@code routeLane} is -1, 0 or
	// +1, which side of the path it walks on (default 0, the centre of the tile).
	public String route;
	public Integer routePhaseTicks;
	public Integer routeLane;

	/**
	 * Whether this record is a <b>cameo</b>: a named, player-shaped likeness of a
	 * real person, which the {@code cameos} config item switches on and which is
	 * <b>off by default</b>.
	 *
	 * <p>A separate field rather than "anything with an {@link #npcAppearanceId}",
	 * deliberately. The two are unrelated questions — the appearance mechanism is
	 * meant to be the preferred way to dress <i>any</i> future entity, and a market
	 * stall owner sourced from an NPC id must not silently become opt-in content —
	 * so the gate is stated rather than inferred. {@code EntityScene} refuses a
	 * cameo unless both {@code cameos} and its city's checkbox are on, and
	 * {@code CitizenEcho} refuses to derive anything from one.
	 *
	 * <p>Absent (or false) for all 305 other entities — the 145 vendored ones, the 33
	 * ordinary townsfolk authored for the five thin cities on 2026-08-29 and the 127
	 * liveried townsfolk authored on 2026-09-01.
	 */
	public Boolean cameo;

	/**
	 * Whether {@code CitizenEcho} may derive a "Passer-by" from this record.
	 * Absent (or false) means it may, which is what every record predating
	 * 2026-09-01 relies on.
	 *
	 * <p><b>Why it exists, and why it did not before.</b> {@code CitizenEcho}'s
	 * javadoc proposed exactly this field, refused it — "it should be added when
	 * there is a record that needs it, not before" — and named the condition: a
	 * record no derivable rule can refuse, whose palette an echo must not re-deal.
	 * The 127 liveried townsfolk added on 2026-09-01 are that record, 127 times.
	 *
	 * <p>An echo's whole mechanism is <i>the source's own palette, re-dealt</i> —
	 * the tunic colour is deliberately moved to where the hair colour was. That is
	 * a sound way to vary a citizen whose colours are arbitrary, and it is precisely
	 * wrong for one whose colours are not: a liveried citizen wears Varrock's gold
	 * on the torso slot and Varrock's near-black on the legs slot <i>because those
	 * are the slots that make the colours read as a city's</i>. Re-deal it and the
	 * gold lands on the boots, a donor's own colour lands on the chest, and the
	 * figure stops saying the one thing it was authored to say.
	 *
	 * <p>No rule already in {@code CitizenEcho} can see that. The body rules ask what
	 * the figure is doing, the palette rules ask whether a colour would cross the
	 * flesh boundary, and a liveried record passes both — it is a person standing
	 * still in colours that are nowhere near skin. The fact the derivation needs is
	 * about <i>authorial intent</i>, and intent is not derivable from the numbers.
	 * So it is stated.
	 *
	 * <p>Defaulting to {@code false} matters and is the shape {@link #cameo} already
	 * has: a record that says nothing keeps the behaviour it had, so this field can
	 * never silently switch off a derivation somebody was relying on.
	 */
	public Boolean noEcho;

	/**
	 * The lowest crowd density this <b>nostalgia</b> figure appears at:
	 * {@code "Sparse"}, {@code "Normal"}, {@code "Full"} or {@code "Crowded"}.
	 *
	 * <p><b>Its presence is what makes a record a nostalgia figure</b>, one field rather
	 * than a flag and a level that could disagree. A nostalgia figure is shown only while
	 * {@code nostalgiaScenes} is on, which it is not by default, and is thinned by this
	 * level instead of by its hash: a market has to keep its famous goods when it
	 * shrinks, and a hash would keep whichever sellers it happened to land on. An
	 * unknown name is read as {@code "Crowded"}, the rarest, and never as "not a nostalgia
	 * figure", which would put the record on screen for people who never asked for it.
	 */
	public String nostalgiaDensity;

	/**
	 * How a nostalgia figure's own lines move, by {@code ChatterEffect} name
	 * ({@code "wave"}, {@code "scroll"} ...). Absent means they stand still. Lines
	 * spoken in a scripted conversation never move.
	 */
	public String chatEffect;

	/**
	 * The colour of a nostalgia figure's own lines, by {@code MarketColour} name
	 * ({@code "cyan"}, {@code "flash1"} ...), honoured only while the player has
	 * {@code marketColours} on.
	 */
	public String chatColour;

	// Authoring metadata, not used at render time
	public Integer baseNpcId;
	public Integer removedObject;
}
