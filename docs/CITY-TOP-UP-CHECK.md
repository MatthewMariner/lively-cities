# City top-up check

**Status: not yet walked. Every tile on this list is unverified, and none of them
should be moved until somebody has stood on it.**

On 2026-08-29 the five thin cities were brought up to ten citizens each — 33 new
figures across 13 region files. Al Kharid, Catherby, Falador and Ardougne went
from three or four figures to ten; Draynor went from two citizens (plus one
scenery prop) to ten.

**Revised the same day, after review.** Two records in the Ardougne monastery
were re-authored — "Brother Alfric" became "Anselm" on a kit that can actually be
re-dealt, and "Brother Edwy" moved off a Zamorakian monk's robes — and several
examine lines and remarks were rewritten. **No tile moved and no wander box
changed**, so every marker in the import block below is still the marker it was;
only two names and a good deal of text are different. The rest of this file has
been brought back into line with the data, including four numbers that were
wrong: see the notes marked *2026-08-29* below.

*Since 2026-10-15 the first sentence below is out of date.* Every tile in this file
has now been checked offline against Skretzo's collision map through the cache
toolkit, which says whether a tile can be stood on and nothing about whether a figure
looks right there. Four of the 33 have moved since: Bram off a crate and Hollis out
of Ned's front room in the Draynor pass, then Aldous out of a yew and Tarik out of a
rockslide; Bram, Aldous and Tarik were on ground the map calls blocked, and Hollis
was indoors where nobody could see him. Their entries say so, and Odell's box was
narrowed. Seven of the
twelve wander boxes, Peri's, Wynn's, Ilsa's, Marta's, Nadir's, Fahd's and Reza's,
still hold blocked tiles around a standable start and were not re-drawn, so walking
the rectangle still matters. The walk itself is still needed: the map cannot see a
figure facing a wall, crowding a doorway, or reading wrong.

**Nothing offline can tell you whether a tile is walkable.** The dataset stores a
tile; the game stores what is on it. So every one of the 33 placements below was
chosen by the only rule that is honest from outside the game:

1. **Stand near a tile that already works.** Each new figure is placed within a
   few tiles of a shipped citizen whose own tile is proven — somebody stood on it
   in game when the predecessor's dataset was authored. The "placed near" column
   names that figure and the distance.
2. **Or stand inside a wander box a human drew.** **Twenty** of the 33 sit inside
   an existing `WanderingCitizen`'s authored box, which is ground somebody
   already decided a citizen could pace across.

   This said "fourteen" until 2026-08-29, and fourteen is what you get by
   subtracting the six whose box was drawn for something that is not a walking
   human: Hesper (Plopper, a pig), Peri (Bees), Marta (a squirrel), Tobias (the
   Brassican Mage), and Marlow and Cuthbert (the Ghost). That is a defensible
   refinement — a pig's pen is weaker evidence for a farmhand than a knight's
   patrol is for a townsman — but it is a different claim from the one the
   sentence was making, and it was never stated. Both numbers are here now: **20
   stand inside somebody's box, 14 inside a box drawn for a walking human.**

Both are inferences, not facts. A figure standing inside a wall is exactly the
defect this list exists to find.

### The thirteen with no box under them at all

These stand on ground whose only evidence is a nearby figure — no
`WanderingCitizen`'s authored rectangle covers them, so "somebody decided a
citizen could walk here" is not available for any of them, only "somebody stood
three tiles away". **This is the set to walk first**, and it is derivable from
the table below but was never stated:

**Anselm · Brother Edwy · Aldous · Ilsa · Bram · Odell · Corliss · Maud ·
Perrin · Hollis · Tarik · Nadir · Halima**

Two notes on reading that list. Odell, Nadir and Ilsa carry a box of *their own*
— invented for this pass, not inherited — so they have a rectangle to walk but no
prior human judgement behind it, which is why they are here rather than with the
twenty. And Aldous is the one whose **pose** needs scenery as well as ground: he
swings a `Woodcutting` axe and wants a tree.

The other twenty stand inside a box somebody drew, which is the stronger of the
two inferences this pass had available. Fourteen of those twenty are inside a box
drawn for a walking human; the other six borrow a pig's, a bee swarm's, a
squirrel's, a ghost's (twice) and the Brassican Mage's.

**Twelve of the 33 are wanderers, and their boxes are unverified too.** A box is
a rectangle of tiles, and the walk visits all of it — so a box with a tree in the
middle produces a citizen who walks through the tree. The Ground Markers block at
the bottom therefore carries **57** markers, not 33: one yellow marker per figure,
plus a cyan marker on the south-west and north-east corner of each of the twelve
new boxes. Walk the rectangle, not just the middle of it.

## How to find them

Every tile below is given as `x, y, plane`. Copy the JSON block at the bottom of
this file, then right-click the **Ground Markers** plugin in the sidebar and
choose **Import**.

- **Yellow** squares are the 33 figures, labelled with the citizen's name.
- **Cyan** squares are the 24 wander-box corners, labelled `<name> box SW` and
  `<name> box NE`.

Turn **Lively Cities** on, set **Crowd density** to `Full` (not `Crowded` — see
below), and set **Render distance** high enough that a figure is drawn before you
arrive.

**Do the first pass at `Full`, then repeat at `Crowded`.** Nine of these 33 citizens
seed **16 of the 44** derived "Passer-by" figures the `Crowded` setting adds (it
added 184 until the 2026-08-29 quality pass tightened who may seed one), and a
derived figure stands either inside its source's wander box or on a ring two
tiles out from it. Those tiles are checked against the live collision map before
anything spawns, so a `Crowded` extra on bad ground simply never appears — which
means `Crowded` cannot show you a new fault, but it *can* show you an authored
tile that turns out to be surrounded by nothing standable.

## What a tick means

A ticked box means **all** of:

- the figure is standing on the ground, not inside a wall, counter, hedge, fence
  or water, and not floating;
- it is not inside a doorway or on a staircase;
- it is not standing inside a real NPC or a shop table;
- its pose reads as deliberate from a few tiles away;
- and for a wanderer, the same is true everywhere inside its cyan rectangle.

An unticked box with a note is a work item: move the tile a few squares, or trim
the box. Both are one-line edits to the record in
`src/main/resources/RegionData/<region>.json`.

**Do not "fix" a figure by deleting it.** Each of the five cities is pinned at
ten citizens by
`RegionDataLoaderTest.everyCityHoldsTheNumberOfCitizensItIsSupposedTo`, and a
deletion also moves the echo, remark and skeleton counts. Move it instead.

(That sentence named a test that did not exist until the review pass on
2026-08-29. Nothing was checking any per-city count: deleting a Draynor figure
and adding one to Varrock left the 142 total intact and the whole suite green.
The assertion is real now, and it covers all nine cities rather than the five
that moved.)

---

## Al Kharid — 6

*Getting there: Al Kharid lodestone. 13105 is the goat pen and the road south to
the Shantay Pass; 13106 is the road north of the toll gate; 13361 is the open
desert east of the city.*

### Region 13105 — the goat pen, south of the city

- [ ] **Tarik** — `3310, 3144, 0`, stationary, facing east
      Examine: "Twice a day, every goat."
      Kit: "Ali the wanderer" (13106), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the goat herder, 4 tiles
      **Face repainted 2026-10-14.** The skin slot was `10351`, a near-white grey,
      so the face and hands rendered that colour. Now `6705`, a deep bronze. **What
      to look for:** a face and hands that are not white.
      **Moved 2026-10-15.** He stood on `3310, 3143`, the rockslide at
      `3309..3310, 3142..3143`. Now one tile north, clear of it. Checked offline with
      the collision map: `ct walk 3310,3144,0` STANDABLE open=NE-W walls=----.

- [ ] **Nadir** — `3309, 3139, 0`, **wanders** `3306,3137 .. 3311,3142`, facing east
      Examine: "He walks the road to the pass and back."
      Kit: "Ali the goat herder" (13105), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the goat herder, 4 tiles
      Says: "Water is a long way off." / "Mind the goats." / "Two hours to the pass,
      if you keep moving."
      **Box note:** Ali's own box is `3311,3138 .. 3313,3140`. Nadir's reaches
      **five tiles west, one south and two north** of it, and stops two short of
      its eastern edge — so most of his rectangle is ground nobody has vouched
      for, not an overlap with ground somebody has. If the pen is fenced, this is
      the most likely of the three to cross it. (This note said "two tiles west
      and two south" until 2026-08-29, which understated the west reach by three
      tiles on the one entry the doc singles out as most likely to cross a
      fence.)
      **Face repainted 2026-10-14.** The skin slot was `10353`, a near-white grey,
      so the face and hands rendered that colour. Now `4525`, a brown. **What to
      look for:** a face and hands that are not white.

- [ ] **Halima** — `3316, 3143, 0`, stationary, facing west
      Examine: "Waiting for the shade."
      Kit: "Afrah" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the goat herder, 3 tiles (and Abex the goat, 3 tiles)
      **Face repainted 2026-10-14.** The skin slot was `127`, white, so the face and
      hands rendered that colour. Now `6709`, a bronze. **What to look for:** a face
      and hands that are not white.

### Region 13106 — the road north of the toll gate

Both of these sit inside "Ali the wanderer"'s own 14x9 box, which is the largest
piece of vouched-for ground in Al Kharid.

- [ ] **Fahd** — `3284, 3244, 0`, **wanders** `3281,3242 .. 3287,3246`, facing north
      Examine: "On this road since dawn."
      Kit: "Ali the spy" (13361), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the wanderer, 8 tiles
      **Face repainted 2026-10-14.** The skin slot was `10351`, a near-white grey,
      so the face and hands rendered that colour. Now `4645`, a dark brown. **What
      to look for:** a face and hands that are not white.

- [ ] **Reza** — `3287, 3241, 0`, **wanders** `3283,3240 .. 3290,3245`, facing south
      Examine: "Heading north, if the gate is open."
      Kit: "Toren" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the wanderer, 7 tiles

### Region 13361 — the desert east of the city

- [ ] **Yusra** — `3339, 3151, 0`, stationary, facing east
      Examine: "The caravan left without her, and she has decided to take that
      personally."
      Kit: "Ava" (12595), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ali the spy, 4 tiles — inside his authored box
      **Face repainted 2026-10-14.** The skin slot was `8472`, a dark olive, so the
      face and hands rendered that colour. Now `5555`, a weathered tan. **What to
      look for:** a face and hands that are not olive.

---

## Catherby — 6

*Getting there: Camelot teleport, then east. 11317 is the eastern half of the
town and the beach; 11061 is the woods and the western half.*

### Region 11317 — the town

Merryn, Osric and Wynn are all inside Charlie the dog's authored box, which is
the town-centre ground the predecessor vouched for.

- [ ] **Merryn** — `2827, 3444, 0`, stationary, facing south
      Examine: "Waiting on the charter ship."
      Kit: "Joanne" (11317), palette re-dealt · `Think` / `HumanWalk`
      Placed near: Charlie, 3 tiles
      Says: "It was due at noon." / "The wind is wrong for it."

- [ ] **Osric** — `2826, 3441, 0`, stationary, facing west
      Examine: "Mending the same net he mended yesterday."
      Kit: "Fisherman" (12850), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Charlie, 6 tiles
      **Note:** this is the south-west corner of Charlie's box, so it is the tile
      in this group most likely to be against a wall.
      **Face repainted 2026-10-14.** The skin slot was `8472`, a dark olive, so the
      face and hands rendered that colour. Now `5555`, a weathered tan. **What to
      look for:** a face and hands that are not olive.

- [ ] **Wynn** — `2829, 3442, 0`, **wanders** `2826,3441 .. 2829,3446`, facing north
      Examine: "She is looking for someone who was here a moment ago."
      Kit: "Mary" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Charlie, 5 tiles — her whole box is inside his
      **Repaletted 2026-08-30.** Her legs slot was painted `4550`, the colour the
      client puts on a face, so her trousers rendered as bare skin — the worst
      instance of that fault in this pass. Now `37394`, a dark blue. **What to look
      for:** dark trousers under the red-brown top, and no bare leg.

- [ ] **Ilsa** — `2851, 3435, 0`, **wanders** `2849,3433 .. 2853,3437`, facing east
      Examine: "Out for the view, she says."
      Kit: "Grace" (12850), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Joanne, 3 tiles
      Says: "You can see Entrana on a clear day." / "Not today, mind."
      **Box note:** Joanne is the only proven tile out here on the eastern shore,
      and her box is invented rather than inherited. Walk all four corners.
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4562`, a fair complexion. **What to
      look for:** arms and face the same believable colour.

### Region 11061 — the woods west of the town

- [ ] **Aldous** — `2760, 3434, 0`, stationary, facing west
      Examine: "The yews are further in, apparently."
      Kit: "Forester" (11061), palette re-dealt · `Woodcutting` / `HumanWalk`
      Placed near: Forester, 3 tiles
      **Pose note:** `Woodcutting` swings an axe. If there is no tree on or beside
      his tile it will read the way a `Sitting` figure with no chair reads — the
      same class of defect `SEATING-CHECK.md` is about. The collision map shows he
      was standing inside the tree rather than beside it until 2026-10-15 (see
      below); he now has a yew directly west of him, the way he faces. Still the one
      to look at first in Catherby.
      **Repaletted 2026-08-30.** His torso slot was painted `4550` (a face colour).
      Now `12700`, a dark olive. **What to look for:** whether an olive tunic sits
      well against his near-black legs and hood.
      **Moved 2026-10-15.** He stood on `2755, 3431`, the middle of the yew at
      `2755..2757, 3430..3432`, so the axe swung inside the tree. Now on the east side
      of the yew at `2757..2759, 3433..3435`, facing it, with a real trunk in front of
      the axe, and still three tiles from the Forester, who works the yew south of it.
      Checked offline with the collision map: `ct walk 2760,3434,0` STANDABLE
      open=NE-- walls=----.

- [ ] **Peri** — `2757, 3443, 0`, **wanders** `2755,3441 .. 2758,3445`, facing south
      Examine: "Well clear of the bees, and staying that way."
      Kit: "Elara" (12853), palette re-dealt · `SuzieIdle` / `HumanWalk`
      Placed near: Bees, 3 tiles — her box overlaps the swarm's
      Says: "They only sting if you flap."

---

## Falador — 6

*Getting there: Falador lodestone. 11828 is the city and the park; 11829 is north
of the wall; 12083 is the cabbage field to the south-east; 11571 is the Crafting
Guild.*

### Region 11828 — the park

**Three of these stand inside Sir Wendes' authored box, and Berta one row south of
it.** (All four did until 2026-10-15, when the box lost its two southern rows to make room
for the Falador protest's ring round the statue; NOTICE item 16.) That box is the only
vouched-for ground anywhere in region 11828, which is why Falador's top-up is a
park scene rather than a street scene. If the park turns out to hold trees or
benches on these tiles, the fix is to shuffle within the box rather than to leave
the city thin.

- [ ] **Alwin** — `2965, 3386, 0`, stationary, facing north
      Examine: "In armour, off duty, and adamant that this is not a contradiction."
      Kit: "Sir Wendes" (11828), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sir Wendes, 5 tiles
      Says: "It is easier to wear than to carry." / "The park is quieter than the courtyard."
      **Face repainted 2026-10-14.** The skin slot was `82`, a flat grey, so the
      face and hands rendered that colour. Now `4564`, a pale complexion. **What to
      look for:** a face above the armour rather than a grey one.

- [ ] **Berta** — `2962, 3383, 0`, stationary, facing west
      Examine: "She comes to the park to get away from the forge."
      Kit: "Jofridr" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sir Wendes, 8 tiles — just south of the south-west corner of his box
      **Re-based 2026-10-14.** She used to wear a whole copy of the Lily kit, which
      carries two heads (a hooded one and a second of its own) in one space. Now a
      one-headed villager kit: pale grey trousers, a dark grey top and grey hair by
      the palette, with three accent slots (tan, a vivid yellow and brown) whose parts
      are not identified here. The yellow is `11187`, which decodes to hue 10,
      saturation 7, lightness 51 on the game's scale, i.e. a saturated yellow and
      not the orange-brown this entry called it until the heads review. She has no
      skin slot of her own any more, so her face and hands are the game's standard
      skin tone. **What to look for:** one face, and whether the palette reads as a
      person at all (and whether that yellow is loud on a grey figure); it was dealt
      for the kit, not chosen for her.

- [ ] **Dunstan** — `2967, 3384, 0`, **wanders** `2963,3384 .. 2970,3387`, facing south
      Examine: "Pacing out a measurement, and losing count."
      Kit: "Craftsman Jim" (11571), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sir Wendes, 6 tiles — his box is inside Sir Wendes' box
      **Moved 2026-10-15, for the protest.** He started on `2967, 3383` and paced
      `2963,3382 .. 2970,3387`. The Falador protest now stands in a ring round the
      statue (`docs/SET-PIECE-CHECK.md`), on rows 3382 and 3383, so his box lost those
      two rows and he starts one tile north, inside what is left. Checked offline with
      the collision map: `ct walk 2967,3384,0` STANDABLE open=NESW walls=----, and every
      tile of `2963,3384 .. 2970,3387` STANDABLE, open on all four sides (32 tiles).
      **What to look for:** his pacing stopping a row short of the protest's back rank.

- [ ] **Nessa** — `2968, 3388, 0`, stationary, facing east
      Examine: "She has read the same page four times."
      Kit: "Jofridr" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sir Wendes, 2 tiles

### Region 12083 — the cabbage field

- [ ] **Tobias** — `3059, 3292, 0`, stationary, facing west
      Examine: "Somebody has to count the cabbages."
      Kit: "Mike" (12850), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Brassican Mage, 4 tiles — inside his 17x8 box
      Says: "Two hundred and six." / "It was two hundred and eight yesterday."
      **Face repainted 2026-10-14.** The skin slot was `37394`, a dark blue, so the
      face and hands rendered that colour. Now `5565`, a golden tan. **What to look
      for:** a face and hands that are not blue.

### Region 11829 — north of the wall

- [ ] **Marta** — `2960, 3433, 0`, **wanders** `2958,3432 .. 2962,3435`, facing south
      Examine: "Walks this way whatever the weather."
      Kit: "Nicholson" (12342), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Squirrel, 3 tiles — her box is inside the squirrel's
      **Repaletted 2026-08-30.** Her hair slot was painted `4550`, so her hair was
      the same colour as her face and she read as bald. Now `39`, a dark grey.
      **What to look for:** hair that is visibly hair.

---

## Ardougne — 7

*Getting there: Ardougne cloak or teleport. 10290 is the monastery south-west of
the city; 10548 is the farm north of it; 10804 is the Legends' Guild path.*

**Read this before walking Ardougne.** None of the three regions this plugin
ships for "Ardougne" is East Ardougne's market square — that is region 10547, and
there is no region file for it. So the seven figures below make the monastery, the
farm and the guild path feel inhabited, and the market square is exactly as empty
as it was. Fixing that means a new region file, which is a bigger decision than a
top-up pass.

*That new region file landed on 2026-12-05 (issue #8):* `10547.json` puts twenty
set-piece figures in the market square, and their tiles are listed in
`docs/SET-PIECE-CHECK.md`. The castle and the zoo (10291) are still uncovered.

### Region 10290 — the monastery

- [ ] **Anselm** — `2594, 3216, 0`, stationary, facing north
      Examine: "Not a monk. He is here about the roof, and has been since Tuesday."
      Kit: "Morten" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Brother Keptic, 3 tiles
      **Re-authored 2026-08-29.** This tile shipped as "Brother Alfric" wearing the
      "Saradomin priest"'s kit, which carries no recolour arrays at all — so there
      was nothing to rotate and the figure was a pixel-for-pixel copy of a citizen
      who walks Varrock's church, 661 tiles east. The name was also one letter from
      **Brother Althric**, a real NPC standing in this same monastery. Same uuid,
      new name, new kit, palette actually re-dealt.
      He is deliberately **not** a monk. Every robed donor this dataset holds is
      either un-re-dealable or the wrong god: the Saradomin priest carries no
      recolour at all, and the Saradomin wizard and Zethrus each carry two colours
      spread across their slots, so no rotation moves either of them anywhere. Both
      figures in this room being un-re-dealt was the defect; making him a layman is
      how the room gets two different bodies. **What to look for:** a
      plainly-dressed man among monks should read as a visitor, which is what the
      examine text says he is. If he reads as a trespasser instead, write that down.

- [ ] **Brother Edwy** — `2597, 3213, 0`, stationary, facing east
      Examine: "The abbot asked for one clean copy by Friday."
      Kit: "Assistant Apothecary" (12597), palette re-dealt · `Think` / `HumanWalk`
      Placed near: Brother Keptic, 3 tiles
      Says: "The ink is running thin." / "Do not lean on the desk."
      **Re-kitted 2026-08-29.** He shipped wearing "Zethrus", whose own examine text
      is "A zamorakian monk" — the wrong god for a Saradominist monastery — and
      whose palette holds two colours across three slots, so no rotation could move
      him far from what he was. The Assistant Apothecary's is six distinct colours
      across six slots, which is a re-deal that can actually be seen. **What to look
      for:** whether he still reads as somebody who belongs in a monastery. His
      donor is an apothecary's apprentice from Varrock, chosen for having a palette
      worth rotating rather than for the look, and nothing offline can say what a
      rotated version of it looks like. He and Anselm are the two figures in this
      pass most likely to need a different kit after the walk.
      **Repaletted 2026-08-30.** The slot that paints his boots (`6587`, the only
      colour on boot model 4218) was set to `4550`, so he was barefoot in a
      monastery. Now `7187`, near-black. **What to look for:** dark boots, and
      whether they read as boots rather than as shadow under the robe.

### Region 10548 — the farm

- [ ] **Hesper** — `2662, 3373, 0`, **wanders** `2662,3373 .. 2665,3376`, facing south
      Examine: "Pigs, barley, and a strong opinion about which belongs where."
      Kit: "Thalindra" (12850), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Plopper, 3 tiles — her box **is** Plopper's box, exactly
      **Box note:** if that box is a fenced pen, a farmhand inside it is fine and
      a farmhand *stuck* in it is not. Watch her for a minute.
      **Repaletted 2026-08-30.** Her torso slot was painted `4550` (a face colour),
      so her chest rendered as bare skin. Now `43420`, a dark slate blue — the one
      accent on an otherwise near-black figure. **What to look for:** whether she
      still reads as a farmhand rather than as a silhouette. (Since 2026-10-14 that
      accent is on her headscarf, not her chest; see below.)
      **Head repainted 2026-10-14.** Her head (model `405`, which is the whole head
      and is authored in one colour, `27548`) had been answered with `10508`, a
      near-black brown, so from the front she had a black blob where a face goes.
      Now `4529`, a tanned complexion. **What to look for:** a face under the
      headscarf, and the same on Cerise (fair) beside her. The same repair was made
      away from this farm, to Thistle (golden, Draynor, region 12338) and to Nimm
      (brown, Edgeville, region 12342), who are walked with their own cities.
      **Headscarf recoloured 2026-10-14, later the same day.** The scarf was still
      `10508`, a near-black, over the new face. Now `43420`, the slate blue her chest
      used to carry, and her chest is the near-black `10508` of the farm kit. Her
      palette is her donor's rotated by one rather than two, which is what moves the
      slate blue from the chest to the scarf. **What to look for:** a tanned face
      under a slate-blue scarf on a dark dress. Nimm, in Edgeville and not on this
      farm, wears the same blue on her hat.

### Region 10804 — the Legends' Guild path

The Legends' Guard paces a 2x15 strip that is the path up to the guild gate.
These four stand along it, which reads as a queue.

- [ ] **Coren** — `2728, 3362, 0`, stationary, facing south
      Examine: "The other guard. He has the gate at night."
      Kit: "Legends' Guard" (10804), palette re-dealt · `HumanWithStickIdle` /
      `HumanWithStickWalk`
      Placed near: Legends' Guard, 3 tiles

- [ ] **Idris** — `2729, 3358, 0`, stationary, facing west
      Examine: "He has been told to come back with a better letter."
      Kit: "Ak-Haranu" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Legends' Guard, 7 tiles
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `5565`, a golden tan. **What to look
      for:** a face and hands that are not grey.

- [ ] **Wilhelm** — `2728, 3354, 0`, stationary, facing south
      Examine: "Somebody's luggage came up this hill on his back, and he is still
      getting his breath."
      Kit: "Strongman" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Legends' Guard, 11 tiles
      Says: "It was heavier than it looked."

- [ ] **Sela** — `2729, 3352, 0`, **wanders** `2728,3351 .. 2729,3356`, facing north
      Examine: "Silver, mostly. She says the guild pays better than the market."
      Kit: "Silver merchant" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Legends' Guard, 13 tiles — her box is the southern third of his
      **Note:** 13 tiles is the longest reach in this pass. The guard's box is
      2 tiles wide and 15 long, so the far end of it is much less certain than
      the end he actually starts on. Walk the strip.
      **Repaletted 2026-08-30.** The slot that paints model 281 — a small piece at
      collar height — was set to `4550`. Now `107`, a light grey, which is what her
      donor paints it. **What to look for:** whether that piece reads as part of the
      costume rather than as a patch of skin.

---

## Draynor — 8

*Getting there: Draynor Village lodestone or an Amulet of glory. 12338 is the
village; 12340 is Draynor Manor's grounds.*

### Region 12338 — the village, north end

**The thinnest evidence in the whole pass.** Region 12338 shipped exactly two
entities before this — the Sailor at `3099,3260` and a scenery prop at
`3101,3259` — so six new figures are hung off two proven tiles. They are spread
between `x 3093..3106` and `y 3256..3261`, which is the ground north of Ned's
house and the road east toward the manor gate. Every one of the six is a genuine
guess about a building edge. **Expect to move one or two.**

Nothing here is placed above `y 3261`, deliberately: `y 3264` leaves region 12338
for region 12339, which ships no file and no city claims, and a `Crowded` extra
derived from a citizen at `y 3262` can land there. **That fix has zero margin.**
`Bram` and `Odell` sit at `y 3261`, which is the last value that keeps every ring
candidate a `Crowded` extra could use inside 12338. Do not move either of them
north, and if the walk says one of them has to move, move it west, east or south.

**Walk them in this order**, which is nearest-proven-tile distance, furthest
first — the ranking the walk should follow, and not the same as the order they
are listed in:

| | Figure | Nearest proven tile | Box? |
|---|---|---|---|
| 1 | Maud | 6 (Sailor) | no |
| 2 | Bram | 6 (Sailor) | no |
| 3 | Corliss | 5 (prop) | no |
| 4 | Perrin | 3 (prop) | no |
| 5 | Odell | 2 (prop) | his own, unverified |
| 6 | Hollis | 2 (Sailor) | no |

Distances are Chebyshev (the number of steps a player takes), measured from the
two proven tiles named above.

- [ ] **Bram** — `3093, 3261, 0`, stationary, facing west
      Examine: "Minding somebody else's cart, and taking it seriously."
      Kit: "Charlie" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sailor, 6 tiles
      **Moved 2026-10-15.** He stood on `3096, 3261`, which is a crate in the
      north-west corner of Ned's house, inside its wall. Now on the open ground two
      tiles east of the cart he is minding (`3090..3092, 3261..3262`), facing it, and
      still at `y 3261`. Checked offline with the collision map: `ct walk 3093,3261,0`
      STANDABLE open=NES- walls=----.

- [ ] **Odell** — `3103, 3261, 0`, **wanders** `3103,3260 .. 3105,3262`, facing south
      Examine: "He starts up the manor path and thinks better of it."
      Kit: "Craftsman Jim" (11571), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: the scenery prop at 3101,3259, 2 tiles
      Says: "Not today."
      **Re-based 2026-10-14.** He used to wear the Krazok dark-wizard kit, which
      carries two heads (a hooded one and the Elder Chaos hood, which is a head with a
      hood on it), under a palette dealt for somebody else. Now a plain villager kit
      with one head: grey hair, an olive tunic and pale trousers. **What to look for:**
      one face, and whether he reads as a Draynor local who is wandering the lane.
      **Box narrowed 2026-10-15.** It ran from `x 3101`, which put two of its tiles
      inside Ned's east wall: the anchor at `3101, 3261` and a crate at `3102, 3261`,
      both blocked, and `3101, 3260`, which is indoors. It now starts at `x 3103`, all
      nine tiles outside the wall. His own tile did not move. Checked offline with the
      collision map: `ct walk 3103,3261,0` STANDABLE open=NES- walls=----, and every
      tile of `3103,3260 .. 3105,3262` STANDABLE.

- [ ] **Corliss** — `3106, 3259, 0`, stationary, facing west
      Examine: "Somebody gave him directions and he is still working through them."
      Kit: "Eugene" (12342), palette re-dealt · `HumanIdle` / `HumanWalk`
      **Re-based 2026-10-15.** He wore Sefton's kit, which is a man's body under the
      female hair-and-head kit `391`. Now Craftsman Jim's, the one-headed male kit
      Odell wears, dealt the other way round: a light grey tunic and trousers and
      brown hair. **What to look for:** a man's face, and that he does not read as
      Odell's twin three tiles away. Checked offline with the collision map:
      `ct walk 3106,3259,0` STANDABLE open=NES- walls=---W.
      **Re-based again the same day.** Craftsman Jim's palette has three colours and so
      two rotations, and Dunstan in Falador and Odell here had taken them both: he was
      Dunstan's exact twin and a rotation of Odell three tiles away. Now a whole copy of
      Eugene's kit (one head, `12137`), Eugene's palette rotated by one: a dark olive
      tunic and sleeves with a dark red-brown trim on the sleeves, blue cuffs (`39574`,
      on the hands model `179`), khaki trousers and brown hair. **What to look for:**
      that he reads as nobody else in the lane, and in particular not as Lark, two
      tiles east at `3108, 3258`, who wears the same Eugene kit in Draynor's green
      livery (`docs/CITY-LIVERY-CHECK.md`). Look at the two of them in one frame.
      Placed near: the scenery prop at 3101,3259, 5 tiles
      **Note:** the furthest east of the six, and **the second-weakest placement in
      the group** — five tiles from the nearest proven tile, with no box under him.
      Walk him before Perrin. (Until 2026-08-29 this entry carried no note at all
      while Perrin, three tiles out, carried one; the ranking was by how alarming
      the neighbour sounded rather than by how far the evidence reached.)

- [ ] **Maud** — `3093, 3258, 0`, stationary, facing east
      Examine: "Out at the west end, where it is quiet."
      Kit: "Jofridr" (12853), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Sailor, 6 tiles
      **Note:** the furthest west of the six, the closest to Aggie's house, and
      **the weakest placement in the group** — six tiles from the Sailor and eight
      from the prop, with no box under her. The likeliest of the six to be inside a
      wall. Walk her first.
      (Her examine text used to read "Keeping an eye on the market from a safe
      distance", which was fiction invented to justify a tile chosen for lack of
      vouched-for ground. She is at the west end because that is where the evidence
      ran out, and the note above is where that belongs.)
      **Re-based 2026-10-14.** She used to wear the Jo kit, which carries the Elder
      Chaos hood beside two heads of its own (three faces in one space). Now a plain
      one-headed villager kit: a yellow-tan tunic, olive sleeves and trousers, dark
      brown hair. **What to look for:** one face, and that she is not standing in a
      wall (the placement note above still stands).
      **Re-based again 2026-10-15.** The Eugene kit is the Student look: a man's head
      (`12137`), jaw and torso, so she read as a man under a woman's name. Now a whole
      copy of Jofridr's, a woman's kit with one head (`378`), Jofridr's palette rotated
      by five: a grey bodice and sleeves, a dark grey skirt, pale grey shoes and light
      brown hair. **What to look for:** a woman, with one face.

- [ ] **Perrin** — `3103, 3256, 0`, stationary, facing south
      Examine: "Counting windows. He says he likes the architecture."
      Kit: "Master Thief" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: the scenery prop at 3101,3259, 3 tiles
      **Note:** the furthest south of the six, and the closest to Ned's house — but
      three tiles from a proven tile, so **fourth of six by evidence**, not second.
      (His examine used to read "He has not moved for an hour and is not resting",
      which is a description of what a `StationaryCitizen` *is* rather than of who
      he is. Every figure in this pass has not moved for an hour.)

- [ ] **Hollis** — `3103, 3254, 0`, stationary, facing north
      Examine: "He is here about the willow trees."
      Kit: "Charlie" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: the scenery prop at 3101,3259, 5 tiles
      Says: "They are not all mine."
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Charlie's is the same body with a man's head and the same
      palette, so his colours did not move. **What to look for:** a man's face.
      **Moved 2026-10-15.** He stood indoors, on the rug in Ned's front room
      (`3099, 3258`), where nobody outside could see him. Now outdoors, four tiles
      south of the doorstep Tibby and Simkin queue at (`3102, 3258` stays clear), facing
      north up the lane towards it: in sight of the queue, and two tiles clear of Perrin,
      Hessa and Orrick on three sides (the two-tile separation the echoes
      keep). Checked offline with the collision map: `ct walk 3103,3254,0` STANDABLE
      open=NE-W walls=--S-.

### Region 12340 — Draynor Manor grounds

Both stand inside the Ghost's authored box or one tile off it.

- [ ] **Marlow** — `3116, 3377, 0`, **wanders** `3116,3376 .. 3119,3377`, facing west
      Examine: "Keeps the grounds. Never after dark."
      Kit: "Charlie" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ghost, 4 tiles — his box is the western part of the Ghost's
      **Face repainted 2026-10-14.** The skin slot was `16026`, a dark green-brown,
      so the face and hands rendered that colour. Now `4556`, a light complexion.
      **What to look for:** a face that is not the hedge.
      **Re-based 2026-10-15.** The gardener kit stacks three torso models (`28515`,
      `4391` and `11812`) on one body. Now a whole copy of Charlie's, one torso and no
      skin slot, so the face is the game's own; Charlie's palette rotated by four: a
      brown shirt whose sleeves alone are grey (`35908`, on the two arm models), with
      near-black cuffs and dark brown trousers. He no longer carries the watering can,
      which came with the gardener kit. **What to look for:** one shirt, brown in the
      body and grey only in the sleeves, and a face.

- [ ] **Cuthbert** — `3118, 3376, 0`, stationary, facing east
      Examine: "He came to value the manor, and now cannot get the smell of it out
      of his coat."
      Kit: "Nick" (12852), palette re-dealt · `HumanIdle` / `HumanWalk`
      Placed near: Ghost, 2 tiles

---

## What this pass deliberately did not do

- **No new model ids.** Every one of the 33 wears a `modelIds` array copied whole
  from a shipped citizen, so the dataset still contains exactly **324** distinct
  model ids — the same number it had before. That is the figure that decides how
  much of this plugin an OSRS cache renumbering can break, and it did not move.
  (`ModelIdAuditTest.theDistinctModelIdFigureIsPinned` is where it is held. It is 328
  since the Falador set pieces of 2026-10-14; NOTICE item 14 holds the current figure.)
- **No new animations.** The dataset still uses exactly **72** distinct animation
  names (79 since the set pieces of 2026-10-14; NOTICE item 14 holds the current figure).
  Each figure plays either its donor's own pair or another animation on the
  same framemap as the body it is wearing, which is what
  `AnimationSkeletonTest` checks record by record.
- **No new scenery.** Scenery was still 42 records after this pass, untouched (44
  since the Falador set pieces' two props).
- **No new region files, and no changes to the `City` enum.** Ardougne's market
  square, Falador's streets and Draynor's market are still unpopulated because
  this plugin ships no data for the regions they are in — see the Ardougne note
  above.
- **Nothing sits down, or leans.** Not one of the 33 is posed `Sitting`, `DwarfSit`,
  `CatSit`, `ChurchSitting` or `HumanLeanReady` — `SEATING-CHECK.md` is a list of 46
  figures (after the livery pass added fifteen leaning ones of its own) whose seats
  and leans nobody has verified, and there was no reason to lengthen it further. The one
  pose here that needs scenery under it is Aldous' `Woodcutting`, and it is
  flagged on his entry.

## Ground markers

Copy this whole line, then Ground Markers → Import. **57 tiles**: the 33 figures
in yellow, and the south-west and north-east corners of the twelve new wander
boxes in cyan.

```json
[{"regionId":13105,"regionX":46,"regionY":8,"z":0,"color":"#FFFFFF00","label":"Tarik"},{"regionId":13105,"regionX":45,"regionY":3,"z":0,"color":"#FFFFFF00","label":"Nadir"},{"regionId":13105,"regionX":52,"regionY":7,"z":0,"color":"#FFFFFF00","label":"Halima"},{"regionId":13106,"regionX":20,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Fahd"},{"regionId":13106,"regionX":23,"regionY":41,"z":0,"color":"#FFFFFF00","label":"Reza"},{"regionId":13361,"regionX":11,"regionY":15,"z":0,"color":"#FFFFFF00","label":"Yusra"},{"regionId":11317,"regionX":11,"regionY":52,"z":0,"color":"#FFFFFF00","label":"Merryn"},{"regionId":11317,"regionX":10,"regionY":49,"z":0,"color":"#FFFFFF00","label":"Osric"},{"regionId":11317,"regionX":13,"regionY":50,"z":0,"color":"#FFFFFF00","label":"Wynn"},{"regionId":11317,"regionX":35,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Ilsa"},{"regionId":11061,"regionX":8,"regionY":42,"z":0,"color":"#FFFFFF00","label":"Aldous"},{"regionId":11061,"regionX":5,"regionY":51,"z":0,"color":"#FFFFFF00","label":"Peri"},{"regionId":11828,"regionX":21,"regionY":58,"z":0,"color":"#FFFFFF00","label":"Alwin"},{"regionId":11828,"regionX":18,"regionY":55,"z":0,"color":"#FFFFFF00","label":"Berta"},{"regionId":11828,"regionX":23,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Dunstan"},{"regionId":11828,"regionX":24,"regionY":60,"z":0,"color":"#FFFFFF00","label":"Nessa"},{"regionId":12083,"regionX":51,"regionY":28,"z":0,"color":"#FFFFFF00","label":"Tobias"},{"regionId":11829,"regionX":16,"regionY":41,"z":0,"color":"#FFFFFF00","label":"Marta"},{"regionId":10290,"regionX":34,"regionY":16,"z":0,"color":"#FFFFFF00","label":"Anselm"},{"regionId":10290,"regionX":37,"regionY":13,"z":0,"color":"#FFFFFF00","label":"Brother Edwy"},{"regionId":10548,"regionX":38,"regionY":45,"z":0,"color":"#FFFFFF00","label":"Hesper"},{"regionId":10804,"regionX":40,"regionY":34,"z":0,"color":"#FFFFFF00","label":"Coren"},{"regionId":10804,"regionX":41,"regionY":30,"z":0,"color":"#FFFFFF00","label":"Idris"},{"regionId":10804,"regionX":40,"regionY":26,"z":0,"color":"#FFFFFF00","label":"Wilhelm"},{"regionId":10804,"regionX":41,"regionY":24,"z":0,"color":"#FFFFFF00","label":"Sela"},{"regionId":12338,"regionX":21,"regionY":61,"z":0,"color":"#FFFFFF00","label":"Bram"},{"regionId":12338,"regionX":31,"regionY":61,"z":0,"color":"#FFFFFF00","label":"Odell"},{"regionId":12338,"regionX":34,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Corliss"},{"regionId":12338,"regionX":21,"regionY":58,"z":0,"color":"#FFFFFF00","label":"Maud"},{"regionId":12338,"regionX":31,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Perrin"},{"regionId":12338,"regionX":31,"regionY":54,"z":0,"color":"#FFFFFF00","label":"Hollis"},{"regionId":12340,"regionX":44,"regionY":49,"z":0,"color":"#FFFFFF00","label":"Marlow"},{"regionId":12340,"regionX":46,"regionY":48,"z":0,"color":"#FFFFFF00","label":"Cuthbert"},{"regionId":13105,"regionX":42,"regionY":1,"z":0,"color":"#FF00FFFF","label":"Nadir box SW"},{"regionId":13105,"regionX":47,"regionY":6,"z":0,"color":"#FF00FFFF","label":"Nadir box NE"},{"regionId":13106,"regionX":17,"regionY":42,"z":0,"color":"#FF00FFFF","label":"Fahd box SW"},{"regionId":13106,"regionX":23,"regionY":46,"z":0,"color":"#FF00FFFF","label":"Fahd box NE"},{"regionId":13106,"regionX":19,"regionY":40,"z":0,"color":"#FF00FFFF","label":"Reza box SW"},{"regionId":13106,"regionX":26,"regionY":45,"z":0,"color":"#FF00FFFF","label":"Reza box NE"},{"regionId":11317,"regionX":10,"regionY":49,"z":0,"color":"#FF00FFFF","label":"Wynn box SW"},{"regionId":11317,"regionX":13,"regionY":54,"z":0,"color":"#FF00FFFF","label":"Wynn box NE"},{"regionId":11317,"regionX":33,"regionY":41,"z":0,"color":"#FF00FFFF","label":"Ilsa box SW"},{"regionId":11317,"regionX":37,"regionY":45,"z":0,"color":"#FF00FFFF","label":"Ilsa box NE"},{"regionId":11061,"regionX":3,"regionY":49,"z":0,"color":"#FF00FFFF","label":"Peri box SW"},{"regionId":11061,"regionX":6,"regionY":53,"z":0,"color":"#FF00FFFF","label":"Peri box NE"},{"regionId":11828,"regionX":19,"regionY":56,"z":0,"color":"#FF00FFFF","label":"Dunstan box SW"},{"regionId":11828,"regionX":26,"regionY":59,"z":0,"color":"#FF00FFFF","label":"Dunstan box NE"},{"regionId":11829,"regionX":14,"regionY":40,"z":0,"color":"#FF00FFFF","label":"Marta box SW"},{"regionId":11829,"regionX":18,"regionY":43,"z":0,"color":"#FF00FFFF","label":"Marta box NE"},{"regionId":10548,"regionX":38,"regionY":45,"z":0,"color":"#FF00FFFF","label":"Hesper box SW"},{"regionId":10548,"regionX":41,"regionY":48,"z":0,"color":"#FF00FFFF","label":"Hesper box NE"},{"regionId":10804,"regionX":40,"regionY":23,"z":0,"color":"#FF00FFFF","label":"Sela box SW"},{"regionId":10804,"regionX":41,"regionY":28,"z":0,"color":"#FF00FFFF","label":"Sela box NE"},{"regionId":12338,"regionX":31,"regionY":60,"z":0,"color":"#FF00FFFF","label":"Odell box SW"},{"regionId":12338,"regionX":33,"regionY":62,"z":0,"color":"#FF00FFFF","label":"Odell box NE"},{"regionId":12340,"regionX":44,"regionY":48,"z":0,"color":"#FF00FFFF","label":"Marlow box SW"},{"regionId":12340,"regionX":47,"regionY":49,"z":0,"color":"#FF00FFFF","label":"Marlow box NE"}]
```

## Suggested route

One circuit, west to east, five stops:

1. **Ardougne** — cloak to the monastery (Anselm, Edwy), north to the farm
   (Hesper), east to the Legends' Guild path (Coren, Idris, Wilhelm, Sela). 7.
2. **Catherby** — Camelot teleport, west into the woods first (Aldous, Peri),
   then east into the town (Osric, Merryn, Wynn) and out along the shore (Ilsa). 6.
3. **Falador** — lodestone, north wall first (Marta), then the park
   (Berta, Dunstan, Alwin, Nessa). 5 here, plus Tobias in the cabbage field on
   the way out south-east. 6.
4. **Draynor** — lodestone. The village six (Maud, Bram, Hollis, Perrin, Odell,
   Corliss) are all within ten tiles of each other; then north to the manor
   grounds for Marlow and Cuthbert. 8.
5. **Al Kharid** — lodestone, north of the toll gate first (Fahd, Reza), then
   south to the goat pen (Nadir, Tarik, Halima), then east into the desert for
   Yusra. 6.
