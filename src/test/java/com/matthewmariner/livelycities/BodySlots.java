package com.matthewmariner.livelycities;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Which part of a body a shipped model id actually <i>is</i> — the table
 * {@link BodySlotLintTest} needs in order to say "this citizen has no legs".
 *
 * <h2>Why this exists</h2>
 *
 * <p>A human played the shipped plugin and photographed townsfolk with bare legs.
 * Nothing in the plugin was broken: the records render exactly as authored, and what
 * they authorise is a figure with no trousers in it. 47 of the 98 kit-built human
 * citizens were missing a body slot — legs, hands or footwear — and that renders for
 * <b>every</b> user at <b>every</b> density, unlike the palette fault
 * ({@link CitizenEcho#isFlesh}) which only reaches somebody who moved the crowd dial
 * to {@code Crowded}. It is also, word for word, the complaint that got the
 * predecessor plugin pulled: <i>"Who is this man? Why does he not have any legs?"</i>
 *
 * <p>The dataset cannot answer "does this record have legs" by itself. A record is a
 * bare list of model ids, and whether one of them is a trouser or a hat is a fact
 * about the game cache. So the fact is measured once and written down here, exactly
 * like {@link ModelSkeletons} writes down which framemap a model is rigged to, and
 * for the same reason: a test that read the player's own cache would pass or fail
 * depending on whose machine it ran on.
 *
 * <h2>How each row was measured</h2>
 *
 * <p>By a read-only decode of {@code idx7} in the 1.12.36 cache — the model files
 * themselves — taking each model's vertex bounding box. The game's model space puts
 * {@code y = 0} at the tile plane and counts <b>negative upwards</b>, so a standing
 * human runs from about {@code y = -205} at the crown to {@code y = 0} at the floor,
 * and {@code x} is the left-right axis with the spine at {@code x = 0}.
 *
 * <p>Three reference heights decide the three slots. Each is chosen so that only one
 * kind of geometry can possibly be there — they are not thresholds on how wrong
 * something looks, they are places on the body:
 *
 * <p><b>Every one of the three is a bounding-box test</b> — the model's overall vertex
 * extents, not a question about a particular part of the mesh. That is stated up front
 * because it is the one thing about this table a reader could otherwise get wrong, and
 * the {@link #HANDS} bullet below used to.
 *
 * <ul>
 *   <li><b>{@link #FEET}: the model reaches {@code y >= 0}</b>, i.e. it touches or
 *       crosses the tile plane. Nothing but footwear does. Every foot model in the
 *       game is modelled slightly <i>below</i> the floor — the shipped boots
 *       {@code 183}, {@code 185} and {@code 4218} all bottom out at {@code +6}, and so
 *       do the boots the donor NPC kits carry ({@code 181}, {@code 358} and
 *       {@code 361}, all of them {@code -20..+6} give or take a unit) — because a
 *       sole sits on the ground rather than hovering over it.
 *
 *       <p><b>The margin here is one unit, not six.</b> The lowest-reaching body model
 *       that is not footwear stops at {@code -1}, and two of them do: {@code 16519}
 *       ({@code -10..-1}) and {@code 1239} ({@code -23..-1}), both of them hems. So the
 *       test separates the two kinds by a single unit of model space. It still
 *       separates them — a hem that stops at {@code -1} is a hem that is off the floor,
 *       and every sole crosses it — but a reader deciding how much slack this rule has
 *       should know the answer is "none to speak of" rather than the {@code -6} this
 *       javadoc claimed until 2026-08-30.</li>
 *   <li><b>{@link #LEGS}: the model covers {@code y = -55}</b>, mid-shin, so the only
 *       thing that can be there is a leg, a trouser, a skirt or a long robe. The kit
 *       legs model {@code 28285} spans {@code -114..-18} and passes straight through
 *       it.
 *
 *       <p><b>Both margins here are two units.</b> Above it, the lowest-hanging model
 *       that fills {@link #HANDS} and neither of the other two slots is {@code 9386},
 *       which stops at {@code -57}; the next pair, {@code 56139} and {@code 56164},
 *       stop at {@code -61}. Below it, the tallest model that fills {@link #FEET} and
 *       neither of the other two is {@code 11723} and {@code 25858}, both of which
 *       reach {@code -53}. The javadoc used to name {@code -64} above and {@code 4218}
 *       at {@code -38} below, which would have been margins of nine and seventeen;
 *       {@code 4218} is simply not the tallest footwear in the set. Two units either
 *       side is still a gap that no measured model crosses, and mid-shin is still the
 *       one height on a human where only one kind of geometry can be — but it is a
 *       narrow gap and it is now written down as one.</li>
 *   <li><b>{@link #HANDS}: the model covers {@code y = -95} and its bounding box
 *       reaches {@code |x| >= 25}</b> — hand height, and wider than a hip. The lateral
 *       half of that test is what separates a hand from a trouser: the kit hands
 *       {@code 176}, {@code 179} and the game's own {@code 10218} all span
 *       {@code -114..-91} at {@code x = ±35}, two blobs with a gap in the middle,
 *       while {@code 28285} reaches the same height but only to {@code x = ±17}.
 *
 *       <p><b>The two halves are measured independently, and that is the rule rather
 *       than a shortcut.</b> This javadoc used to argue the lateral half <i>at hand
 *       height</i> — "{@code ±35} at {@code y = -95} against {@code ±17}" — which is a
 *       different and stricter test, and the table below is not it: <b>16 of the 58
 *       {@link #HANDS} ids have no face spanning {@code y = -95} whose vertices reach
 *       {@code |x| >= 25}</b>, among them the kit sleeve {@code 256} and the dwarf
 *       sleeves {@code 2977}–{@code 2979}. They are wide at the shoulder and narrow at
 *       the wrist, which is what a sleeve is.
 *
 *       <p>The looser reading is the one kept, because the stricter one would fail
 *       {@link BodySlotLintTest}: several shipped citizens have no hand model that
 *       survives it, and reclassifying a sleeve as "not hands" would report them as
 *       shipping without hands when they are wearing sleeves. Widening a rule to keep
 *       a lint green is exactly the move this file's siblings refuse, so the honest
 *       version is that the rule was always the loose one and only the argument for it
 *       was strict. What the loose rule actually claims is weaker and still true: a
 *       model that reaches hand height <i>and</i> is wider than a hip somewhere is
 *       carrying an arm or a sleeve, and a trouser is neither.</li>
 * </ul>
 *
 * <h2>The two things that are not body geometry, and the trap in the second</h2>
 *
 * <ul>
 *   <li><b>{@link #HELD_PROP}</b> — a model whose x-extent does not straddle the
 *       centre line, i.e. {@code min_x > 0 || max_x < 0}. A held item hangs off one
 *       hand; a body part is built about the spine.
 *
 *       <p><b>This is the measurement trap, and the first attempt at this repair fell
 *       into it.</b> "Mike" the Lumbridge gardener carries a watering can ({@code 7368},
 *       {@code x -49..-13}) which sits squarely in the leg band at {@code y -97..-45}.
 *       Counted as geometry it makes his missing legs look like a tidy 26-unit gap
 *       between a can and a boot, which invites a taxonomy of gap sizes and a
 *       threshold for how big a gap is too big. He does not have a 26-unit gap. He has
 *       no legs, partly hidden behind a watering can. Excluding props first is what
 *       turns that back into the categorical fact it is.</li>
 *   <li><b>{@link #WHOLE_FIGURE}</b> — one mesh from crown to floor
 *       ({@code min_y <= -160} and {@code max_y >= -10}). These are entire NPC bodies
 *       rather than kit parts, and a record built from one has no slots to be missing.
 *       "Stranger" in Varrock is model {@code 35119} and nothing else, which is exactly
 *       what the game's own "Mysterious Stranger" is — seven NPC definitions, 8208
 *       among them, each of them that one model, {@code -205..-1}, hem on the floor. Asking which of its models is the
 *       boot is a category error, and bolting a boot onto it would push a shoe through
 *       the bottom of a robe.</li>
 * </ul>
 *
 * <p><b>{@link #NO_SLOT}</b> is everything else — heads, jaws, hair, hats, torsos,
 * arms, capes. It is listed rather than left implicit so that the four sets partition
 * the dataset and a model id with no row fails loudly instead of silently counting as
 * "not legs". {@code 54275} is in it, and that is the whole of the biggest single bug
 * this table found: see {@link BodySlotLintTest}.
 *
 * <p><b>The town strays (NOTICE item 20)</b> brought thirteen animal bodies, decoded
 * from {@code idx7} of OpenRS2 cache #2740 on 2026-12-06 with the same bounding-box
 * method. The decoder was first run over rows already in this table and reproduced
 * them: {@code 28285} {@code -114..-18}, {@code 9386} {@code -109..-57},
 * {@code 11723} {@code -53..0}, {@code 437} {@code -175..-167}, {@code 3010} all three
 * slots and {@code 3006} none. The new rows, as {@code y} ranges: the lizard
 * {@code 9831} {@code -57..1}; the jackal {@code 26260} {@code -62..0}; the corgis
 * {@code 55847} and {@code 61978} {@code -58..0}; the chihuahuas {@code 61972} and
 * {@code 61974} {@code -67..0}; the collie {@code 61976} {@code -109..0}, at
 * {@code |x| <= 19}, so not hands. All of those cover the shin height and reach the
 * floor, so they are {@link #LEGS} and {@link #FEET}: an animal's legs are its body,
 * which is what the lint means by a leg model. The pugs {@code 55851}, {@code 61984}
 * and {@code 61985} ({@code -54..0}), the crow {@code 26851} ({@code -22..8}), the
 * drake {@code 26873} ({@code -31..8}) and the seagull {@code 26874}
 * ({@code -36..8}) stop above {@code -55}, so they are {@link #FEET} only.
 *
 * <p><b>NOTICE item 23's nine</b> were decoded the same way on 2026-12-30, as {@code y}
 * ranges: the crate {@code 2141} {@code -80..0}, the barrel {@code 8232} {@code -99..0}, the
 * frog {@code 6947} {@code -63..0}, the sheep's halves {@code 14084} {@code -73..0} and
 * {@code 14085} {@code -106..-30}, the rabbit {@code 23901} {@code -52..2}, and the whole
 * figures {@code 2856} {@code -203..0}, {@code 3752} {@code -211..1} and {@code 21547}
 * {@code -161..0}.
 *
 * <p>The three slot sets deliberately <b>overlap</b> — 143 model ids fill at least one
 * slot and several fill two or three. A long robe like {@code 12144} covers the shin
 * and reaches the floor and has sleeves at hand height; a full-length garment is
 * legitimately all three. The lint asks "is any model in this record's kit in the
 * {@code LEGS} set", never "which model is the legs".
 */
final class BodySlots
{
	/** Fills the shin at {@code y = -55}: a leg, a trouser, a skirt, a long robe. */
	static final Set<Integer> LEGS = set(
		256, 259, 260, 262, 265, 268, 279, 317, 323, 432, 433, 479, 1079, 1680,
		2138, 2361, 2830, 2950, 2980, 2981, 3010, 4226, 4390, 5217, 5218, 5221, 5233, 6090,
		7045, 7363, 8925, 9388, 9622, 9761, 10742, 11357, 12138, 12144, 12147, 12752, 13405, 13409,
		13446, 13925, 14380, 14395, 14397, 14421, 18131, 18168, 18169, 18170, 18958, 19995, 20040, 20273,
		21812, 23905, 24472, 24476, 24840, 25668, 25669, 26125, 27628, 27639, 28285, 28346, 28512, 31783,
		32204, 36939, 54165, 56179, 56184, 56218,
		// The town strays (NOTICE item 20), measured below.
		9831, 26260, 55847, 61972, 61974, 61976, 61978,
		// The markets' dragon platelegs (NOTICE item 21), y -114..-18 like 28285.
		5024,
		// NOTICE item 23: the crate, the barrel, the frog and the two halves of the sheep.
		2141, 6947, 8232, 14084, 14085);

	/** Reaches the tile plane: a boot, a shoe, a sandal, a hem that is on the floor. */
	static final Set<Integer> FEET = set(
		182, 183, 184, 185, 256, 259, 1079, 1569, 1680, 2138, 2361, 2384, 2408, 2468,
		2491, 2676, 2815, 2830, 2985, 3010, 4218, 5218, 7121, 7363, 7366, 9610, 10326, 11723,
		11724, 12144, 12147, 13409, 13446, 14186, 18128, 18129, 18169, 18170, 19268, 19891, 19945, 19947,
		19950, 19995, 20040, 20273, 23905, 24441, 24443, 24840, 25650, 25651, 25858, 26119, 27628, 31783,
		32204, 32751, 36939, 41886, 56179, 56184,
		// The town strays (NOTICE item 20), measured below.
		9831, 26260, 26851, 26873, 26874, 55847, 55851, 61972, 61974, 61976, 61978, 61984, 61985,
		// The markets' boots (NOTICE item 21), y -19..6.
		4954,
		// NOTICE item 23: the crate, the barrel, the frog, the sheep's lower half, the rabbit.
		2141, 6947, 8232, 14084, 23901);

	/** Fills {@code y = -95} out at {@code |x| >= 25}: a hand, a gauntlet, a long sleeve. */
	static final Set<Integer> HANDS = set(
		150, 176, 177, 179, 180, 256, 260, 265, 302, 305, 317, 323, 353, 356,
		479, 1079, 1680, 2138, 2950, 2977, 2978, 2979, 3010, 3660, 3779, 4924, 5217, 5221,
		5233, 9386, 9388, 10301, 10743, 11732, 11812, 12144, 12147, 13409, 13446, 14652, 15106, 18958,
		21812, 23905, 24431, 24433, 24448, 24450, 24840, 25652, 26114, 26125, 27632, 31783, 31797, 32204,
		56139, 56164,
		// NOTICE item 23: the barrel and the sheep's upper half, both wide at that height.
		8232, 14085);

	/**
	 * One mesh, crown to floor — an entire NPC rather than a kit part. A record built
	 * from one of these is exempt from the slot rules; it has no slots.
	 */
	static final Set<Integer> WHOLE_FIGURE = set(
		2260, 3818, 14651, 21154, 21552, 25671, 32942, 35119, 36449, 37996, 47706,
		// The Falador protest's props (2026-10-14, `ct model` against OpenRS2 cache
		// #2740), which meet the rule as measured rather than as figures: the dwarf
		// multicannon 2328 runs Y -199..0 and the Asgarnia flagpole 2281 Y -332..0, both
		// straddling the spine. Scenery, like 2260 and 3818 above it.
		2281, 2328,
		// NOTICE item 23: the Tree spirit, the river troll and the plain penguin.
		2856, 3752, 21547);

	/**
	 * Hangs off one hand and never crosses the spine. Not body geometry, and counting
	 * it as such is what made a legless gardener look like a small gap — see the class
	 * javadoc.
	 */
	static final Set<Integer> HELD_PROP = set(
		238, 491, 509, 510, 539, 540, 546, 562, 563, 2990, 2992, 2993, 4045, 4591,
		7368, 7723, 18541, 23178, 23179, 24884, 25684, 25685, 27650, 31889, 31911, 46747, 56217,
		// The set pieces' buckets (2026-10-14, `ct model` against OpenRS2 cache #2740): 543
		// is the bucket in the right hand, X -58..-21, and 17371 its mirror in the left,
		// X 21..58. Neither crosses the spine.
		543, 17371,
		// The markets (NOTICE item 21, 2026-12-28): the abyssal whip 5409, X -38..-22, and
		// two shields on the left arm, 565 X 24..51 and 486 X 23..48.
		486, 565, 5409);

	/**
	 * The {@link #HELD_PROP}s that ride the <b>right hand</b>, so a pose that lifts the
	 * right hand to the head lifts these with it. {@code HandToHeadPoseTest} is what
	 * reads it.
	 *
	 * <p>Measured, not guessed from the sign of x (2026-10-15, {@code ct model} against
	 * OpenRS2 cache #2740, then each one merged onto Ketil's kit and played through
	 * NervousIdle 10680 and Think 857 offline): every model here carries human-rig
	 * vertex label 50, the right-hand held-item group, or 27, the right hand itself
	 * (491, 510, 539, 540, 563), and every one reaches the head in all 12 frames of
	 * NervousIdle and in 7 to 17 of Think's 21. The bucket 543 is label 50 throughout.
	 */
	static final Set<Integer> RIGHT_HAND_PROP = set(
		491, 509, 510, 539, 540, 543, 546, 562, 563, 4045, 4591, 7368, 18541, 23178,
		25685, 31889, 46747,
		// The whip is label 50 to 64: the hand and the lash hanging off it.
		5409);

	/**
	 * The rest of {@link #HELD_PROP}, listed so that a new held prop has to be put on one
	 * side or the other rather than defaulting to "not the right hand". Measured the same
	 * way: label 28, the left-hand held item (17371, 23179, 25684, 27650, 31911, none of
	 * which comes up to the head on Think); 238 is labelled as part of the head; 7723 the
	 * torso; 2990, 2992 and 2993 sit on the dwarf rig, 56217 on the child rig; and the
	 * scenery model 24884 has no labels at all.
	 */
	static final Set<Integer> OTHER_HELD_PROP = set(
		238, 2990, 2992, 2993, 7723, 17371, 23179, 24884, 25684, 27650, 31911, 56217,
		// Both shields are label 28 throughout.
		486, 565);

	/**
	 * Body geometry that fills none of the three slots: heads, hair, hats, torsos, arms, capes.
	 *
	 * <p>{@code 437}, the women's chin the 2024 game update split out of the female head
	 * (GitHub issue #9), is here. Decoded from {@code idx7} in the live cache on 2026-12-05
	 * with the same bounding-box method as the rows above: {@code x -8..8},
	 * {@code y -175..-167}, {@code z -13..-2}. It straddles the spine, so it is not a held
	 * prop; it stays above {@code -55}, so it fills no slot; and it does not reach the
	 * crown ({@code -185}), which is why it is not in {@link #HEAD}. The same decoder
	 * reproduces the documented {@code 391} bounds ({@code -192..-161}).
	 */
	static final Set<Integer> NO_SLOT = set(
		159, 164, 194, 196, 201, 206, 207, 208, 211, 214, 217, 219, 220, 223,
		228, 229, 230, 231, 235, 236, 241, 244, 246, 247, 248, 249, 251, 252,
		253, 281, 283, 295, 296, 299, 306, 308, 315, 324, 337, 364, 376, 377,
		378, 390, 391, 393, 398, 405, 417, 418, 431, 437, 468, 483, 1239, 2578, 2970,
		2972, 2973, 2974, 2983, 2984, 2986, 3006, 3476, 3848, 4123, 4391, 4392, 4843, 5215,
		5430, 5433, 5434, 6085, 6086, 6364, 6755, 6848, 7050, 7059, 7061, 7063, 7072, 7611,
		8798, 8915, 9452, 9619, 9620, 9762, 9763, 10304, 10692, 10723, 10741, 10980, 11115, 11352,
		11766, 11809, 11811, 12137, 12735, 14373, 15007, 15103, 15939, 16519, 18086, 18167, 18546, 18554,
		18914, 20276, 20281, 21886, 23957, 24456, 24458, 24482, 24484, 25643, 25675, 25676, 26120, 26130,
		26619, 26630, 26632, 26634, 27139, 27154, 27619, 28515, 31794, 31805, 34283, 41801, 41802, 54275,
		56095, 56138, 56187,
		// The markets' armour (NOTICE item 21): platebody 3379 and its trim 3330, chainbody
		// 3820, arms 156, the med helm's horns 239 (y -204..-190, no skin) and the full helm
		// 218 (y -210..-164, no skin), which is one of FULL_HELMS.
		156, 218, 239, 3330, 3379, 3820);

	/**
	 * A head: the model that carries a citizen's face. A <b>subset of {@link #NO_SLOT}</b>
	 * rather than a fifth set beside it — a head fills none of the three body slots, and
	 * the six sets above still partition the dataset exactly as before.
	 *
	 * <h2>How it was measured</h2>
	 *
	 * <p>By the same read-only decode of {@code idx7} in the 1.12.36 cache as the sets
	 * above: every shipped model id's vertex bounding box and its face-colour histogram.
	 * A model is a head when <b>all three</b> of these hold, and they are measurements
	 * rather than a judgement of how head-like something looks:
	 *
	 * <ul>
	 *   <li><b>It reaches the crown:</b> {@code min y <= -185}. The shallowest of the 29
	 *       below tops out at {@code -192} ({@code 390}, {@code 391}, {@code 393}); the
	 *       highest model that carries any skin and is not a head tops out at
	 *       {@code -178} (the hair bands {@code 246}–{@code 253}, {@code 5215},
	 *       {@code 9620}, each with ten or sixteen skin faces at most).</li>
	 *   <li><b>It ends at the chin or neck, not below it:</b> {@code -175 <= max y <= -130}.
	 *       The heads end between {@code -164} and {@code -155}, bar {@code 207}
	 *       ({@code -133}) and {@code 214} ({@code -150}) which carry a neck. A whole
	 *       body reaches {@code y >= -1}, so {@code 25671}, the one whole figure that
	 *       carries skin and reaches the crown, fails this by more than a hundred units.
	 *       The hats and hair pieces that reach the crown ({@code 377}, {@code 8798},
	 *       {@code 11352}) stop above {@code -175}.</li>
	 *   <li><b>It carries the face:</b> at least 30 faces in {@link #SKIN_BASE} — or, for
	 *       the one head that is authored in a single colour, at least 100 in
	 *       {@link #SINGLE_COLOUR_HEAD_BASE}. Every head below has 32 or more; no model
	 *       that reaches the crown and is not a head has any. This is the criterion that
	 *       keeps a hood or a hat out: {@code 229}, the full helm, has the right bounds
	 *       ({@code -199..-164}) and no skin at all, which is the point of a helm.</li>
	 * </ul>
	 *
	 * <p>Measured rows, {@code id  crown..chin  faces in the face colour}:
	 *
	 * <pre>
	 *   206  -201..-163   88     207  -198..-133   38     208  -198..-161   38
	 *   211  -196..-164   92     214  -196..-150   50     217  -196..-164   56
	 *   219  -196..-164   32     220  -195..-164   74     223  -196..-164  102
	 *   228  -196..-164   80     230  -196..-164  121     231  -196..-164  121
	 *   235  -197..-164  112     378  -198..-161  108     390  -192..-158   52
	 *   391  -192..-161   80     393  -192..-161   54     398  -194..-155   46
	 *   405  -193..-161  136*   5430  -198..-161   38    6085  -208..-164   84
	 *  6086  -200..-164   84    6848  -196..-164  105    9452  -200..-164   86
	 * 12137  -196..-164  104   18086  -196..-164  106   26120  -201..-164  102
	 * 27619  -203..-163  108   54275  -198..-156   38
	 *   * 136 faces of 27548, not 4550 — see {@link #SINGLE_COLOUR_HEAD}
	 * </pre>
	 *
	 * <p>{@code 54275} is in the list and that is deliberate: the "Elder Chaos druid
	 * hood" is not a hood laid over a head, it is a head with a hood on it — 38 skin
	 * faces, the same as {@code 208}, plus 88 of a brown-red hood. Worn beside any other
	 * head it is a second face in the same space, which is what the two-heads rule in
	 * {@link BodySlotLintTest} is about. The decoder is approximate on absolute bounds
	 * (it is off by a few units on {@code 185} and {@code 16519}). The first-pass table
	 * those bounds were read from, {@code bounds.json}, has no usable entry for 38
	 * shipped ids, mostly legs, boots and dwarf parts: 37 are absent from it and
	 * {@code 32204} is recorded in it as a decode that did not fit. That is a statement
	 * about the table and not about the decoder. The later decoder, {@code mb4.bounds},
	 * returns a result for 323 of the 324 ids shipped when it was compared (328 now) and fails only on {@code 32204},
	 * but several of the 37 results it adds are visibly rough (a bound of several
	 * thousand units on a part that is a few dozen across), so the third criterion
	 * carries the argument for them rather than the first two: for all 37 the colours
	 * decode exactly and none has a single face in either face colour, which rules them
	 * out regardless of where their vertices fall. {@code 32204} does not decode at
	 * all; it is the Rift guardian's whole body, already in {@link #LEGS},
	 * {@link #FEET} and {@link #HANDS}.
	 */
	static final Set<Integer> HEAD = set(
		206, 207, 208, 211, 214, 217, 219, 220, 223, 228, 230, 231, 235, 378,
		390, 391, 393, 398, 405, 5430, 6085, 6086, 6848, 9452, 12137, 18086, 26120, 27619,
		54275);

	/**
	 * The one shipped head that is authored in a single colour.
	 *
	 * <p>Every other head carries the face in {@link #SKIN_BASE}, the colour the client
	 * substitutes per player. {@code 405} has no {@code 4550} at all: 136 of its 140
	 * faces are {@code 27548} (hue 26, saturation 7, lightness 28, a dark green) and the
	 * other four are the colour-0 filler every model carries. The head, face and all, is
	 * that one colour, so the slot a record must aim at to give it a complexion is
	 * {@code find = 27548}, not {@code find = 4550}.
	 *
	 * <p><b>This is the head and not "a close-fitting head covering".</b> The javadoc in
	 * {@link BodySlotLintTest} used to call it that, and that reading is why four
	 * records shipped with black heads: a covering is a garment, a garment may be any
	 * colour, and {@code 10508} (hue 10, saturation 2, lightness 12, a near-black brown)
	 * is a perfectly good garment colour. Its bounds are {@code -193..-161} at
	 * {@code x = +-10} — the same box as {@code 391} and {@code 393} — and it is the
	 * only head model in the kit that record wears. The hat above it is {@code 377}
	 * ({@code -218..-180}).
	 */
	static final int SINGLE_COLOUR_HEAD = 405;

	/** @see #SINGLE_COLOUR_HEAD */
	static final int SINGLE_COLOUR_HEAD_BASE = 27548;

	/**
	 * The colour of the hat that sits on {@link #SINGLE_COLOUR_HEAD}: model {@code 377},
	 * {@code -218..-180}, all of it {@code 38814} (hue 37, saturation 7, a saturated
	 * blue). The farm kit's other slot a record may aim at to dress that head.
	 */
	static final int SINGLE_COLOUR_HEAD_HAT_BASE = 38814;

	/**
	 * The full helm. {@code -199..-164} like a head and with no skin in it at all — 220
	 * faces of dark steel greys — so it replaces a head rather than joining one. A kit
	 * that wears it has no head model and no face to colour, and the head rules treat
	 * that as the one legitimate zero.
	 */
	static final int FULL_HELM = 229;

	/**
	 * {@link #FULL_HELM}, and the rune full helm the markets' trimmed-armour sellers wear
	 * (NOTICE item 21): {@code -210..-164}, no skin in it, so it replaces a head too.
	 */
	static final Set<Integer> FULL_HELMS = set(218, FULL_HELM);

	/**
	 * @return the colour a record must aim a {@code modelRecolorFind} slot at to repaint
	 * this head's face: {@link #SKIN_BASE}, except on the one single-colour head
	 */
	static int faceColourOf(int headModelId)
	{
		return headModelId == SINGLE_COLOUR_HEAD ? SINGLE_COLOUR_HEAD_BASE : SKIN_BASE;
	}

	/**
	 * The lightness floor of a face: a colour painted onto a head's face slot has to be
	 * inside {@link CitizenEcho#isFlesh}'s gamut <b>and</b> have a lightness of at least
	 * this, on the game's 7-bit scale ({@code colour & 0x7F}).
	 *
	 * <h2>Why a floor, when the gamut deliberately has none</h2>
	 *
	 * <p>{@link CitizenEcho#isFlesh} is a test of hue and saturation, and says so: it is a
	 * rule about where skin-coloured paint may go, not about how dark a complexion may be,
	 * and the {@code Crowded} derivation relies on it staying that way. A rule about a
	 * <i>face</i> is a different question. A face that is hue 4, saturation 3 and
	 * lightness 5 passes the gamut and renders as a black head, which is the fault this
	 * table's head rules exist to catch. It was demonstrated, not guessed: "Hesper"'s
	 * face painted {@code 4485} (hue 4, saturation 3, lightness 5) kept every head test
	 * green before the floor existed.
	 *
	 * <h2>How it was measured, 2026-10-14</h2>
	 *
	 * <p>Over the 74 face slots in the shipped dataset (every {@code find} slot aimed at
	 * a head's face colour, see {@link #faceColourOf}):
	 *
	 * <ul>
	 *   <li><b>The darkest face the gamut accepts is {@code 6806}: hue 6, saturation 5,
	 *       lightness 22.</b> It is upstream's "Ambatu" in Al Kharid, a dark-skinned
	 *       character and not a fault; the next darkest is this project's own "Merryn" at
	 *       {@code 2714}, lightness 26, and every face added since is lightness 37 or
	 *       more. A floor above 22 would refuse a face upstream ships on purpose.</li>
	 *   <li><b>The lightest black face that ever shipped is {@code 10508}: hue 10,
	 *       saturation 2, lightness 12.</b> It is the colour four farm and village records
	 *       painted their head, under a hat of the same colour, and it is what a player
	 *       called "no head". It is outside the gamut by hue, so the gamut caught it; the
	 *       floor exists for the same colour moved one hue band to the left, where
	 *       {@code 4485} (lightness 5) is the probe. No shipped face is in the hue band
	 *       and black, so the floor has nothing to refuse today and is there for the next
	 *       record that tries it.</li>
	 *   <li>The other off-gamut faces that shipped were a dark crimson ({@code 916},
	 *       lightness 20), a flat grey ({@code 43030}, lightness 22) and a dark blue
	 *       ({@code 37394}, lightness 18). They are wrong by hue or saturation and are no
	 *       evidence about lightness: a face is not refused for being dark, only for being
	 *       black.</li>
	 * </ul>
	 *
	 * <p>The floor is the midpoint of the gap between the two: 12 is the lightest black
	 * ever shipped, 22 is the darkest complexion upstream ships, and 17 is five from each.
	 * It is a judgement inside a measured gap and not a measurement, and the gap is
	 * asserted by {@link BodySlotLintTest#theFaceLightnessFloorSitsInTheGapBetweenTheBlackHeadAndTheDarkestComplexion}
	 * so that moving it out of the gap fails a test rather than a reviewer's memory.
	 */
	static final int FACE_MIN_LIGHTNESS = 17;

	/**
	 * @return whether {@code colour} is acceptable on a head's face slot: inside the flesh
	 * gamut, and at least {@link #FACE_MIN_LIGHTNESS} light
	 */
	static boolean isAFace(short colour)
	{
		return CitizenEcho.isFlesh(colour) && (colour & 0x7F) >= FACE_MIN_LIGHTNESS;
	}

	/**
	 * The four repair parts, and the only model ids the 2026-08-29 body-slot repair
	 * added to any record.
	 *
	 * <p>All four were already among the shipped model ids before the repair, which is
	 * the constraint that kept the distinct-model-id figure at 324 — see
	 * {@code ModelIdAuditTest.theDistinctModelIdFigureIsPinned}. A repair that reached
	 * for a part the dataset did not already carry would have widened the surface a
	 * cache renumbering can break, for no gain: the game has more than one trouser.
	 */
	static final int KIT_LEGS = 28285;
	static final int KIT_HANDS = 176;
	static final int KIT_BOOT = 185;
	static final int KIT_TALL_BOOT = 4218;

	/**
	 * The five colours every humanoid kit model is authored in, which the client
	 * substitutes per player: skin, hair, torso, legs, boots.
	 *
	 * <p>These are the game's own names for the five parts, not this project's — the
	 * measurement is in {@link CitizenEcho#isFlesh}'s javadoc, and {@link #SKIN_BASE} is
	 * {@link CitizenEcho#PLAYER_SKIN_BASE}, asserted equal in
	 * {@link BodySlotLintTest#theKitBaseColoursAreTheOnesThePluginItselfUses}. They are
	 * here because a record's {@code modelRecolorFind} slot is the <b>author's statement
	 * of which part they were aiming at</b>: a slot with {@code find = 25238} repaints
	 * the trousers and nothing else, whatever the kit is. That makes "what colour are
	 * this citizen's trousers" answerable from the record alone, which is what
	 * {@link BodySlotLintTest} needs and what the geometry table above cannot give.
	 */
	static final int SKIN_BASE = 4550;

	/** @see #SKIN_BASE */
	static final int HAIR_BASE = 6798;

	/** @see #SKIN_BASE */
	static final int TORSO_BASE = 8741;

	/** @see #SKIN_BASE */
	static final int LEGS_BASE = 25238;

	/** @see #SKIN_BASE */
	static final int BOOT_BASE = 4626;

	/**
	 * The four kit bases that are not skin — the slots a citizen's clothes live on.
	 *
	 * <p>Hair is in here with the garments. It is not cloth, but it is not skin either,
	 * and a head painted the face colour where the hair goes is the same category of
	 * mistake as a leg painted it: the author aimed the slot at something that is not a
	 * complexion.
	 */
	static final Set<Integer> NON_SKIN_KIT_BASES = set(HAIR_BASE, TORSO_BASE, LEGS_BASE, BOOT_BASE);

	/**
	 * The Elder Chaos druid hood.
	 *
	 * <p>{@code -198..-156} — head height, overlapping whatever head the record already
	 * carries. Two NPCs in the entire game wear it: 6607 "Elder Chaos druid" and 7560
	 * "Deathly mage". It is in {@link #NO_SLOT} because a hood is not a body part, and
	 * it is named here because 26 of the 142 shipped citizens were carrying it, 20 of
	 * them in the array position where their donor kit carries a trouser or a boot.
	 */
	static final int ELDER_CHAOS_HOOD = 54275;

	private BodySlots()
	{
	}

	private static Set<Integer> set(int... ids)
	{
		TreeSet<Integer> out = new TreeSet<>();
		for (int id : ids)
		{
			if (!out.add(id))
			{
				throw new IllegalStateException("duplicate model id " + id);
			}
		}
		return Collections.unmodifiableSet(out);
	}

	/** @return every model id this table has a row for, in ascending order */
	static Set<Integer> classified()
	{
		TreeSet<Integer> out = new TreeSet<>();
		for (Set<Integer> slot : Arrays.asList(LEGS, FEET, HANDS, WHOLE_FIGURE, HELD_PROP, NO_SLOT))
		{
			out.addAll(slot);
		}
		return Collections.unmodifiableSet(out);
	}
}
