/*
 * Copyright (c) 2026, Matthew Mariner
 * All rights reserved.
 *
 * The animation name -> id table below is derived from the "Citizens" RuneLite
 * plugin (BSD 2-Clause, see NOTICE), because the region dataset this plugin
 * loads stores animations by those exact names.
 *
 * Thirty-four constants are not theirs: HumanLeanReady, ArmsCrossedReady, MageReady,
 * HumanSmugIdle, DrunkPlayerReady, VarrockTrampReady, NervousIdle,
 * GnomeChildReady and GnomeChildWalk, added here for records this project
 * authored, re-posed or moved onto the skeleton their models are rigged to,
 * ProtestReady, ProtesterReady, ProtesterWalk, CheerLoop, AngryLoop, WaveLoop and
 * HumanPumpSink, added for the set pieces, the eight McannonTurn constants, added
 * for a turning multicannon, TwoHandedReady, added for the cameo crew, and
 * SmallDogIdle, SmallDogWalk, RatWalk, SeagullIdle, DuckIdle, DuckWalk, LizardIdle,
 * LizardWalk and CrowPerch, added for the town strays. See their javadoc.
 */
package com.matthewmariner.livelycities;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.gameval.AnimationID;

/**
 * Symbolic animation names as they appear in {@code RegionData/*.json}.
 *
 * <p>The dataset stores {@code "idleAnimation": "Fletching"} — a name, not a
 * number — so the mapping has to live in code. {@link #fromName(String)} is
 * deliberately fail-soft: an unknown name yields {@code null} rather than an
 * exception, so a record with a typo still spawns, just without animation.
 */
public enum LivelyAnimation
{
	// Poses / emotes
	Flex(8917),
	Think(857),
	Yawn(2111),
	SlapHead(4275),
	HumanIdle(808),
	HumanWalk(819),
	Woodcutting(2117),
	HalfLayingDown(1147),
	Sitting(4114),
	ChurchSitting(3281),
	CurledUp(4712),

	HumanWithStickIdle(813),
	HumanWithStickWalk(1146),

	/**
	 * A human leaning, as a loopable ready pose.
	 *
	 * <p><b>Not from the predecessor plugin's table</b> — the only addition to it,
	 * and it is here because that table has no human lean and 1.12.36 does:
	 * {@code javap -p -constants net.runelite.api.gameval.AnimationID} declares
	 * {@code HUMAN_LEAN = 915} and {@code HUMAN_LEAN_READY = 916}. The {@code _READY}
	 * one is the pose rather than the transition into it, which is what makes it safe
	 * to loop — every other idle in this table that a human plays is a {@code _READY}
	 * too ({@code HumanIdle} is {@code HUMAN_READY = 808}). Added for the MrCream cameo,
	 * whose first brief was "leaning casually"; he has since been made a king and stands
	 * on {@link #ArmsCrossedReady}, and the lean stays for the townsfolk who use it.
	 */
	HumanLeanReady(916),

	// --- Poses added by this project ---------------------------------------
	//
	// None of the six below is from the predecessor plugin's table. Each is a
	// standing hold on the human framemap (0), and each is here because the
	// table had nothing that said what the record needed to say. The rule they
	// exist to satisfy is stated on ArmsCrossedReady.

	/**
	 * A human standing with arms folded.
	 *
	 * <p>{@code AnimationID.RD_KNIGHT_CROSSED_ARMS = 2256}, 12 frames, human framemap.
	 *
	 * <p><b>The rule this constant establishes.</b> A figure that only ever stands
	 * there gets a <i>pose</i>, never an <i>action</i>. An action animation assumes the
	 * item it was authored around — {@code Alching} assumes a staff, {@code Fishing}
	 * assumes a rod — and a figure with no such model in its composition plays it as a
	 * mime: bent at the waist, hands working at nothing. The test for "is this a pose"
	 * is one of two things, and both are checkable: the gameval name ends in
	 * {@code _READY}/{@code _IDLE}, or the game itself installs the id as some NPC's
	 * standing animation. This one passes the second test five times over — it is the
	 * {@code stand} of {@code NpcID.CORSCURS_LORD_MARSHAL} (7987, "Lord Marshal
	 * Brogan"), {@code Captain Kalt} (7377), {@code Lady Table} (4680), {@code Miss
	 * Cheevers} (4685) and {@code Savant} (4931). Used by the Peter and MrCream cameos.
	 */
	ArmsCrossedReady(2256),

	/**
	 * A robed caster's standing ready pose.
	 *
	 * <p>{@code AnimationID.TOL_MAGE_READY01 = 5823}, 45 frames, human framemap, and the
	 * {@code stand} of {@code 'Transmute' The Alchemist} (3592) and {@code 'Currency'
	 * The Alchemist} (3594) — two robed human NPCs that hold no staff. Used by the Cazh
	 * cameo in place of {@link #Alching}, which is a cast and needs one.
	 */
	MageReady(5823),

	/**
	 * A human standing pleased with himself.
	 *
	 * <p>{@code AnimationID.HUMAN_SMUG_IDLE = 14000}, 12 frames, human framemap. An
	 * {@code _IDLE} by its own name and self-contained — no held item anywhere in it.
	 * Used by the Gunnar cameo in place of {@link #Fishing}, which needs a rod, and since
	 * the crew re-pose by Sludgellama in place of {@link #NervousIdle}.
	 */
	HumanSmugIdle(14000),

	/**
	 * A drunk human standing and swaying.
	 *
	 * <p>{@code AnimationID.DRUNK_PLAYER_READY = 2770}, 12 frames, human framemap, and
	 * the {@code stand} of {@code NpcID.FALADOR_MAN1} (3263, "Drunken man"). Used by the
	 * "Drunken peasant" in Varrock, who was authored lying in the road on
	 * {@link #HalfLayingDown} and now stays on his feet.
	 */
	DrunkPlayerReady(2770),

	/**
	 * A tramp standing, hunched but upright.
	 *
	 * <p>{@code AnimationID.VARROCK_TRAMP_READY = 6480}, 8 frames, human framemap — the
	 * {@code _READY} half of the pair whose other half is {@code VARROCK_TRAMP_WALK =
	 * 6479}, i.e. the game's own idea of how a Varrock tramp stands. Used by "Joe the
	 * tramp", who was authored curled up on the ground.
	 */
	VarrockTrampReady(6480),

	/**
	 * A human standing on edge, glancing about.
	 *
	 * <p>{@code AnimationID.NERVOUS_IDLE = 10680}, 12 frames, human framemap, and the
	 * {@code stand} of {@code Bandit} (12667). Used by "Damien" outside Edgeville, who
	 * was authored face-down on {@link #FallenManIdle}.
	 */
	NervousIdle(10680),

	// --- Set-piece poses and gaits, framemap 0 ------------------------------
	//
	// Not from the predecessor plugin's table either. Each is named for the gameval
	// AnimationID constant it is built from, and each was read off the cache with
	// `seq` rather than assumed: all seven drive framemap 0, the player skeleton, and
	// none is on RuneLite's Animation Smoothing denylist.

	/**
	 * A human standing with a placard held up, the protest's pose.
	 *
	 * <p>{@code AnimationID.HUMAN_PROTEST_READY = 2797}, 26 frames over 332 client ticks,
	 * framemap 0, and it holds neither hand item: it leaves both as the model has them,
	 * so a protester's banner model is not stripped off by playing it.
	 */
	ProtestReady(2797),

	/**
	 * A standing ready pose with some movement in it, for a protester who is not holding
	 * perfectly still.
	 *
	 * <p>{@code AnimationID.DH_VEX_READY = 9018}, 49 frames over 147 client ticks,
	 * framemap 0, hand items left as the model has them. Paired with
	 * {@link #ProtesterWalk} as a stationary and a moving gait for a sign carrier.
	 */
	ProtesterReady(9018),

	/**
	 * The matching walk, for a protester who marches rather than strolls.
	 *
	 * <p>{@code AnimationID.DH_VEX_WALK = 9017}, 16 frames over 48 client ticks, framemap 0,
	 * hand items left as the model has them. See {@link #ProtesterReady}.
	 */
	ProtesterWalk(9017),

	/**
	 * A human cheering, looped.
	 *
	 * <p>{@code AnimationID.EMOTE_CHEER_LOOP = 196}, 17 frames over 104 client ticks,
	 * framemap 0. The game hides both hand items while it plays (left and right item
	 * {@code 0}, as every {@code EMOTE_*_LOOP} does), but this plugin draws raw models and
	 * has no hand items to hide, so a prop in a figure's model stays and moves with
	 * whichever bones it is labelled to. The placards of the Falador protesters who play
	 * this are part of the model they are dressed from, not a hand item; whether the
	 * placard follows a raised arm convincingly is something only a walk in game shows.
	 */
	CheerLoop(196),

	/**
	 * A human shaking a fist, looped.
	 *
	 * <p>{@code AnimationID.EMOTE_ANGRY_LOOP = 193}, 11 frames over 72 client ticks,
	 * framemap 0, hand items hidden by the game and not by this plugin. See
	 * {@link #CheerLoop}.
	 */
	AngryLoop(193),

	/**
	 * A human waving, looped.
	 *
	 * <p>{@code AnimationID.EMOTE_WAVE_LOOP = 197}, 11 frames over 72 client ticks,
	 * framemap 0, hand items hidden by the game and not by this plugin. See
	 * {@link #CheerLoop}.
	 */
	WaveLoop(197),

	/**
	 * A human working the handle of a pump, for the person at the front of a water queue.
	 *
	 * <p>{@code AnimationID.HUMAN_PUMP_SINK = 3624}, 20 frames over 100 client ticks,
	 * framemap 0, read off the cache with {@code seq}. Its hand items are {@code 0}, so the
	 * game hides whatever the player holds while it plays; this plugin draws raw models and
	 * has no hand items to hide, so a held prop would stay. The Falador queue's pumper holds
	 * nothing because the real pumper does, not because the animation would strip a bucket.
	 */
	HumanPumpSink(3624),

	// --- The dwarf multicannon's eight turns, framemap 759 ------------------
	//
	// Not from the predecessor plugin's table. Each is the gameval AnimationID constant
	// of the same name, read off OpenRS2 cache #2740 with `ct seq 514-521`: framemap 759
	// (the skeleton model 2328, the multicannon, is labelled for), frame step 1, no hand
	// items, 11 or 12 frames over 23 or 25 client ticks. None is on RuneLite's Animation
	// Smoothing denylist.
	//
	// They are meant to be played as an animationCycle, in this order. Decoding their
	// frames shows why that order and no other: each turn rotates the barrel through one
	// eighth of a circle and *ends* facing the octant it is named for, starting where the
	// previous one in compass order ended. In the frame files' yaw units (256 to a full
	// turn) N runs 224 -> 256, NE 0 -> 32, E 32 -> 64, SE 64 -> 96, S 96 -> 128,
	// SW 128 -> 160, W 160 -> 191 and NW 192 -> 223, and 256 is 0. So N, NE, ... NW, N is
	// one continuous turn with no snap: each junction lands on the same pose or one unit
	// (1.4 degrees) apart. What it does have is a short dwell at each octant, because a
	// turn's first frame repeats the previous turn's last pose — the game's own cannon
	// pauses there too, which is where it fires.

	/** {@code AnimationID.MCANNON_N_TURN}: from north-west round to north. */
	McannonNTurn(AnimationID.MCANNON_N_TURN),

	/** {@code AnimationID.MCANNON_NE_TURN}: from north round to north-east. */
	McannonNeTurn(AnimationID.MCANNON_NE_TURN),

	/** {@code AnimationID.MCANNON_E_TURN}: from north-east round to east. */
	McannonETurn(AnimationID.MCANNON_E_TURN),

	/** {@code AnimationID.MCANNON_SE_TURN}: from east round to south-east. */
	McannonSeTurn(AnimationID.MCANNON_SE_TURN),

	/** {@code AnimationID.MCANNON_S_TURN}: from south-east round to south. */
	McannonSTurn(AnimationID.MCANNON_S_TURN),

	/** {@code AnimationID.MCANNON_SW_TURN}: from south round to south-west. */
	McannonSwTurn(AnimationID.MCANNON_SW_TURN),

	/** {@code AnimationID.MCANNON_W_TURN}: from south-west round to west. */
	McannonWTurn(AnimationID.MCANNON_W_TURN),

	/** {@code AnimationID.MCANNON_NW_TURN}: from west round to north-west. */
	McannonNwTurn(AnimationID.MCANNON_NW_TURN),

	/**
	 * A human holding a two-handed sword up against the shoulder, at rest but ready.
	 *
	 * <p>{@code AnimationID.HUMAN_DH_WEAPON_READY = 2561}, 12 frames over 252 client ticks,
	 * framemap 0, both hand items left as the model has them, read off the cache with
	 * {@code seq}. It is the {@code stand} of {@code NpcID.WHITE_KNIGHT} (1798) and of 50
	 * other NPCs in the build 241 cache, which is the rule on {@link #ArmsCrossedReady}
	 * passed on the second test. Used by the Rob cameo, who wears the White Knight and
	 * now stands the way the White Knight does; the sister plugin Entourage's
	 * {@code WHITE_KNIGHT} figure declares the same stand.
	 */
	TwoHandedReady(2561),

	// Actions
	Grabbing(551),
	Eat(829),
	RangeCook(896),
	Alching(713),
	FireCook(897),
	FurnaceSmelt(899),
	HerbloreMix(363),
	Fletching(1248),
	AnvilBang(898),
	Crying(860),
	Mining(1728),
	BuryOrPickingUp(827),
	LayingDown(838),
	HumanLook(2713),
	WateringCanPour(2293),
	Fishing(622),

	ChildStarJump(218),
	ChildPlay1(6484),
	ChildPlay2(6485),

	/**
	 * A human emote, despite the name.
	 *
	 * <p>{@code AnimationID.EMOTE_YES_LOOP = 189}, framemap 0. The predecessor's name for
	 * it says "child" and its framemap says "player", and those disagree: every child
	 * model in this dataset is rigged to framemap 2402, the small-humanoid rig the game
	 * calls {@code GNOME_*}. Nothing uses this constant any more — see
	 * {@link #GnomeChildWalk}, which is what the two records that did now carry. It is
	 * kept because the name is part of the vendored data format, not an implementation
	 * choice, and a future record on a genuinely player-shaped body may want it.
	 */
	ChildWalk(189),

	/**
	 * The other half of the same mistake.
	 *
	 * <p>{@code AnimationID.EMOTE_LAUGH_LOOP = 195}, framemap 0. See {@link #ChildWalk}.
	 */
	ChildIdle(195),

	// --- The child rig, framemap 2402 ---------------------------------------
	//
	// Not from the predecessor plugin's table. Their "ChildIdle"/"ChildWalk" name two
	// human emotes on framemap 0, and every child model in the dataset is rigged to
	// 2402 instead — the rig the cache's gameval names call GNOME_*, shared by gnomes,
	// children and the game's other small humanoids. The two below are that rig's own
	// stand and walk, so a child-modelled record can be given the pair the game itself
	// gives every NPC built out of those models.

	/**
	 * The standing pose of every small-humanoid body in the game.
	 *
	 * <p>{@code AnimationID.GNOME_READY = 2331}, framemap 2402. It is the {@code stand}
	 * of {@code Street urchin} (3539), {@code Henja} (3306) and {@code Boy} (3994) —
	 * the three NPCs whose model lists the "Child" and "Liam" records copy exactly — and
	 * of some two thousand other NPCs on the same rig. Used by both of those records in
	 * place of {@link #ChildIdle}.
	 */
	GnomeChildReady(2331),

	/**
	 * The matching walk.
	 *
	 * <p>{@code AnimationID.GNOME_WALK = 12042}, framemap 2402, and the {@code walk} of
	 * the same three NPCs. Used by "Child" in the Grand Exchange, who wanders, in place
	 * of {@link #ChildWalk}.
	 */
	GnomeChildWalk(12042),

	SuzieIdle(10060),
	LectorIdle(5875),
	LectorWalk(5876),

	FallenManDead(6280),
	FallenManIdle(6282),

	// Non-human
	FireIdle(475),
	CatLunge(319),
	CatSit(2134),
	CatSleep(2159),
	RatIdle(2704),
	RatBanging(2706),
	BeeIdle(0),
	PuffinIdle(5873),
	PuffinWalk(5872),

	RiftGuardianIdle(7307),
	RiftGuardianWalk(7306),
	RiftGuardianSit(9397),

	CowIdle(180),
	CowWalk(229),

	TanglerootIdle(7312),
	TanglerootWalk(7313),

	TrollIdle(286),
	TrollWalk(283),

	DwarfLean(6206),
	DwarfWalk(98),
	DwarfMining(99),
	DwarfMining2(4021),
	DwarfIdle(101),
	DwarfSmith(4021),
	DwarfSit(2337),
	DwarfHandsBehindBack(2151),
	DrunkenDwarfIdle(900),
	DrunkenDwarfWalk(104),

	ChickenIdle(5386),
	ChickenWalk(5385),

	GoblinPull(3387),
	GoblinChill(6837),
	GoblinIdle(6203),
	GoblinIdl2(6835),
	GoblinIdle3(6834),
	GoblinWalk(6202),
	GoblinExcitedWalk(6193),

	PigeonIdle(4133),

	MagicBoxIdle(5221),
	StandingWithBook(1350),
	WalkingWithBook(10170),

	KittenSit(2694),

	/**
	 * The cat walk — despite the name, which is the predecessor's and is part of the
	 * data format.
	 *
	 * <p>{@code AnimationID.CAT_WALK = 314}, and the whole "Kitten" block below it is
	 * the same: {@code KittenIdle} is {@code CAT_READY}, {@code KittenLunge} is
	 * {@code CAT_ATTACK}. There is one cat rig and one set of cat animations; a kitten
	 * is a smaller model on it. So this is the correct move animation for a full-grown
	 * cat too, which is why "Nightfire" — {@code Hellcat}, models 13409 and 13405, whose
	 * own NPC definition pairs {@code stand = CAT_READY} with {@code walk = CAT_WALK} —
	 * uses it rather than being made stationary for want of a "CatWalk" name.
	 */
	KittenWalk(314),
	KittenLunge(315),
	KittenDip(316),
	KittenIdle(317),
	KittenSleep(2159),

	SheepDogIdle(2268),

	DogIdle(4777),
	DogWalk(4773),

	SquirrelIdle(3211),
	SquirrelWalk(3210),

	SwanIdle(3242),
	SwanWalk(3241),

	PigletWalk(2165),
	PigletIdle(2166),

	CrabIdle(3424),
	CrabWalk(3426),

	GoatIdle(5339),
	GoatWalk(5334),

	RaccoonIdle(3213),
	RaccoonWalk(3214),

	CrowIdle(6784),
	CrowWalk(6784),

	// The town strays (NOTICE item 20) brought the constants below: each is the stand
	// or walk the game itself gives the NPC whose models the stray wears, read off
	// OpenRS2 cache #2740 on 2026-12-06 with the framemap of its frames, and each name
	// in the comments is the runelite-api 1.13.2 gameval constant for that id.

	/**
	 * A crow standing on the ground between hops.
	 *
	 * <p>{@code AnimationID.CROW_UPDATE_READY_2 = 6786}, framemap 1534 (the crow rig
	 * {@link #CrowWalk} is already on). The {@code stand} of {@code Crow} (2070), whose
	 * model 26851 the Edgeville crow wears.
	 */
	CrowPerch(6786),

	/**
	 * The standing pose of the game's 2018 dog rig.
	 *
	 * <p>{@code AnimationID.DOG_UPDATE_SMALL_DOG_READY = 6561}, framemap 1491. The
	 * {@code stand} of {@code Dog} (111), {@code Jackal} (4185) and every house and
	 * follower Corgi, Pug, Chihuahua and Border Collie (16364-16381, 16543-16560), the
	 * models the small strays wear. Not {@link #DogIdle}, which is the older stray-dog
	 * rig (1105) and does not move these bodies.
	 */
	SmallDogIdle(6561),

	/**
	 * The matching walk.
	 *
	 * <p>{@code AnimationID.DOG_UPDATE_WALK = 6560}, framemap 1491, and the {@code walk}
	 * of the same NPCs.
	 */
	SmallDogWalk(6560),

	/**
	 * A rat on the move.
	 *
	 * <p>{@code AnimationID.MOUSE_WALK = 2703}, framemap 326 (the rig {@link #RatIdle}
	 * is on). The {@code walk} of {@code Rat} (2492, 2854), model 9610.
	 */
	RatWalk(2703),

	/**
	 * A seagull standing on land.
	 *
	 * <p>{@code AnimationID.DUCK_REWORK_LAND_READY_AND_EXTRA = 6815}, framemap 1539. The
	 * {@code stand} of {@code Seagull} (1338, 1339), model 26874. The swimming stand of
	 * the same rig, 6818, is on RuneLite's smoothing denylist and is not used.
	 */
	SeagullIdle(6815),

	/**
	 * A duck standing on land.
	 *
	 * <p>{@code AnimationID.DUCK_REWORK_LAND_READY_EXTRA = 6813}, framemap 1539. The
	 * {@code stand} of {@code Duck} (2003) and {@code Drake} (2004), models 26870 and
	 * 26873.
	 */
	DuckIdle(6813),

	/**
	 * The waddle the seagulls and ducks share.
	 *
	 * <p>{@code AnimationID.DUCK_REWORK_WALK = 6819}, framemap 1539, the {@code walk} of
	 * every seagull, duck and drake above.
	 */
	DuckWalk(6819),

	/**
	 * A small lizard at rest.
	 *
	 * <p>{@code AnimationID.SLAYER_LIZARD_READY = 2774}, framemap 814. The {@code stand}
	 * of {@code Small Lizard} (462, 463), model 9831.
	 */
	LizardIdle(2774),

	/**
	 * The matching walk.
	 *
	 * <p>{@code AnimationID.SLAYER_LIZARD_WALK = 2775}, framemap 814.
	 */
	LizardWalk(2775),

	/**
	 * Two penguins under one fleece, standing.
	 *
	 * <p>{@code AnimationID.THE_THING_READY = 3569}, the {@code stand} of NPC 731, models
	 * 14084 and 14085.
	 */
	ThingIdle(3569),

	/** The matching walk, {@code AnimationID.THE_THING_WALK = 3568}. */
	ThingWalk(3568),

	/**
	 * A tree spirit swaying on its stump.
	 *
	 * <p>{@code AnimationID.DRYHAD_READY = 96}, the {@code stand} of {@code Tree spirit}
	 * (1861), model 2856.
	 */
	TreeSpiritIdle(96),

	/** A rabbit sitting up, {@code AnimationID.RABBIT_UPDATE_READY = 6089}, model 23901. */
	RabbitIdle(6089),

	/** The matching hop, {@code AnimationID.RABBIT_UPDATE_WALK = 6088}. */
	RabbitWalk(6088),

	/** A frog at rest, {@code AnimationID.GIANT_FROG_READY = 1796}, model 6947. */
	FrogIdle(1796),

	/** The matching hop, {@code AnimationID.GIANT_FROG_WALK = 1797}. */
	FrogWalk(1797),

	GoblinFishIdle(6061),
	GoblinFishWalk(6062),

	MonkeyIdle(222),
	MonkeyWalk(219),

	GhostIdle(5538),
	GhostWalk(5539),

	PenguinIdle(5668),
	PenguinWalk(5666),

	WerewolfIdle(6539),
	WerewolfWalk(6541),

	MoleIdle(3309),
	MoleWalk(3313),

	WheatFieldIdle(6627),

	FrontalGrab(897),
	ChestRub(190),
	Swinging(3475);

	private static final Map<String, LivelyAnimation> BY_NAME = new HashMap<>();

	static
	{
		for (LivelyAnimation a : values())
		{
			BY_NAME.put(a.name(), a);
		}
	}

	private final int id;

	LivelyAnimation(int id)
	{
		this.id = id;
	}

	/**
	 * Resolves a dataset animation name to an enum constant.
	 *
	 * @param name the name as stored in the region JSON, may be null
	 * @return the matching constant, or {@code null} if the name is missing,
	 * blank or unknown. Never throws.
	 */
	@Nullable
	public static LivelyAnimation fromName(@Nullable String name)
	{
		if (name == null)
		{
			return null;
		}

		String trimmed = name.trim();
		if (trimmed.isEmpty())
		{
			return null;
		}

		return BY_NAME.get(trimmed);
	}

	public int getId()
	{
		return id;
	}
}
