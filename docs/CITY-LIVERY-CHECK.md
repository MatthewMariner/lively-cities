# City livery check

**Status: not yet walked. Every tile on this list is unverified, and none of them
should be moved until somebody has stood on it.**

On 2026-09-01 the dataset gained **127 citizens** across **21 of the 27 region
files**, taking the roster from 142 to 269 and the whole dataset from 184 records
to 311. They are generic, reusable townsfolk: nobody here is a character. What
tells one from the next is the kit, the pose, the palette, the name and the way it
is facing; what tells one *city* from the next is a livery.

This is a companion to `docs/CITY-TOP-UP-CHECK.md`, not a replacement for it. That
file's 33 figures are still unwalked and still need walking.

## The livery

Each colour is the game's own 16-bit HSL word — six bits of hue, three of
saturation, seven of lightness — and each was measured off a real game asset
rather than chosen. `NOTICE` item 12 says which asset, city by city.

| City | Torso | Legs | Trim |
|---|---|---|---|
| Varrock | `10034` h9/s6/l50 | `39` h0/s0/l39 | `10050` h9/s6/l66 † |
| Falador | `107` h0/s0/l107 | `90` h0/s0/l90 | `43818` h42/s6/l42 |
| Lumbridge | `40500` h39/s4/l52 | `40484` h39/s4/l36 | `99` h0/s0/l99 |
| Ardougne | `1965` h1/s7/l45 | `1950` h1/s7/l30 | `99` h0/s0/l99 |
| Al Kharid | `55085` h53/s6/l45 | `55072` h53/s6/l32 | `99` h0/s0/l99 |
| Draynor | `23351` h22/s6/l55 | `23334` h22/s6/l38 | `54049` h52/s6/l33 |
| Catherby | `34490` h33/s5/l58 | `34472` h33/s5/l40 | `12845` h12/s4/l45 |
| Grand Exchange | `47415` h46/s2/l55 | `45` h0/s0/l45 | `1945` h1/s7/l25 |
| Edgeville | — | — | — |

**† Varrock's trim is measured and is worn by nobody.** Varrock's eight figures use
three cuts, and the trim only ever appears on the fourth, so `10050` is a colour this
table publishes and no record carries. It is left in the table because it is the
measurement — the Varrock guard's own kiteshield highlight — and deleting it would
lose the fact rather than correct the claim. Every other value above is worn by at
least one shipped record, and
`CityLiveryCheckTest.everyPublishedLiveryColourIsWornExceptTheOneNamedHere` is what
stops that list of exceptions growing quietly. If Varrock ever gains a fourth cut,
that test goes red and this footnote comes out.

**The Grand Exchange is dressed by a calmer rule (issue #13, 2026-12-05).** Its first
livery was `48695` h47/s4 on the torso and a darker cut of the same violet on the
legs, so fifteen of the eighteen figures a stock install shows there wore one
saturated violet from collar to ankle. Its torso is now the hue and saturation the
game's own Grand Exchange clerks wear (NPCs 2148 to 2151 paint `47382`, h46/s2) at
three lightnesses, and its legs are plain trousers that ordinary NPCs in the cache
wear: `45` mid grey (Banker, Bank guard), `24` charcoal (Barman), `3980` dark brown
(Man, Woman, Child), `8472` olive brown (Beggar, Fisherman) and `43420` dark blue (the
sailing captains). Its legs column above is the first of those. Nobody there wears
one colour on torso and legs, no shirt or trouser colour covers more than five of
the fifteen, and the trim stays on the two pairs of boots.
`CityLiveryCheckTest.aCalmCityWearsAQuietShirtOverPlainTrousers` holds it to that,
with a saturation ceiling of 3, and every other city to the rule below, unchanged.

**Each city keeps its own colour on the torso in every cut.** That is the invariant
the walk should judge, and it is the one the data actually holds: Falador's torso is
white in all four of its cuts and Lumbridge's is blue in all four of its.

**What is *not* true is that the trim stays trim.** Cut 3 promotes the trim to the
whole legs slot, so a cut-3 figure is a 50/50 split rather than a dominant colour
with an accent — and for Falador and Lumbridge the two cut-3 outfits are mirror
images of each other:

| | torso | legs |
|---|---|---|
| Falador cut 3 (Berengar, Editha) | `107` white | `43818` royal blue |
| Lumbridge cut 3 (Lisbeth, Peveril) | `40500` blue | `99` white |

Four records, and until 2026-08-30 this section claimed the white-first/blue-first
split was "enforced by construction", which those four are the counterexample to.
They are kept rather than repainted, because each still wears its own city's colour
on the torso and cut 3 does the same thing in every other city that has one, the
Grand Exchange excepted since 2026-12-05 — but the
safety argument is now the measurement rather than the construction. **The two blues
are three hue rungs of sixty-four apart — 16.9°, not the nineteen degrees this
document used to claim** — which is a real but narrow separation, so *whether a
white-over-blue Falador figure and a blue-over-white Lumbridge figure read as two
cities is a question for the walk*, and it is the first thing to look at in each.
The separation is pinned by
`CityLiveryCheckTest.theFaladorAndLumbridgeBluesStayApartAndTheMirrorIsExactlyFourRecords`.

**Edgeville deliberately has none.** See its section.

Within a city, four "cuts" vary the lightness of the torso and legs, and cut 3
swaps the darker leg shade for the city's trim. (The Grand Exchange has six: three
shirt lightnesses, each over two of the plain trousers.) **They do not vary the boots.** Only
**8 of the 127** carry a boot slot at all, because a record repaints a slot only
where its donor kit already aimed at one, and 22 of the 24 donor kits never aim at
the boots base `4626`. The eight come from two donor kits — "Butler Jarvis" (6) and
"Mysterious Old Man" (2) — and their boot colour is written on their `Livery:` line
alongside the torso and the legs. (It was 24 of 26, and five and three, until
2026-10-15, when Sowerby moved from the second kit to the first and the fourteen men
on Sefton's and Andre's kits moved to Nicholson's and Charlie's.) Everybody else's footwear is whatever their donor
kit's boot model is authored in, untouched by this pass.

`noEcho` is set on all 127, so the `Crowded` density derives nothing from them — a
derived figure wears its source's palette *dealt onto different slots*, which is
precisely what a livery cannot survive.

## How each tile was chosen, and what that is worth

*Since 2026-10-15 the first sentence below is out of date.* Every one of the 127
tiles has now been checked offline against Skretzo's collision map through the cache
toolkit, which says whether a tile can be stood on and nothing about whether a figure
looks right there. Thirty-two stood on ground the map calls blocked. Four were in
Draynor and moved first (that section says how); the other twenty-eight, across the
rest of the cities, stood inside trees, a hedge, a cactus, the Falador statue, a pew,
the church altar, walls, fences and the river, and moved one to three tiles. Each of
those entries says what it stood in and carries its `ct walk` result, and the four
wanderers among the twenty-eight were given boxes with no blocked tile and no wall
inside. Six other boxes in this file, Thibault's, Netta's,
Maren's, Sefa's, Halla's and Wat's, still hold blocked tiles around a standable start
and were not re-drawn, so walk those rectangles. The walk itself is still needed: the
map cannot see a figure facing a wall, crowding a doorway, or reading wrong.

**Nothing offline can tell you whether a tile is walkable.** The dataset stores a
tile; the game stores what is on it. So each of the 127 placements below sits a
stated distance from a figure already in the dataset, and the `Placed near:` line on
every entry names that figure and the distance. **The distance is Chebyshev** — the
larger of the two axis gaps, which is what "tiles away" means when you walk it —
and `CityLiveryCheckTest.everyPlacedNearLineNamesARecordThatShipsAtTheDistanceItClaims`
checks all 127 against the data.

**Not every anchor is proven, and this section used to say they all were.** Until
2026-08-30 the sentence above read "a figure whose own tile is proven — somebody
stood on it in game". That is true of 72 of the 127. The other **55 name one of the
33 citizens added on 2026-08-29** — the ones this file's own opening says are "still
unwalked and still need walking". An unwalked figure two tiles away is not evidence
about ground, it is a second guess resting on the first. Verified examples: Farid→Tarik,
Ingrid→Aldous, Gaultier→Coren, Gorden→Ilsa, Sancie→Sela.

So there are two questions per entry, not one, and the entries separate them:

- **`Placed near: <name>, N tiles`** — where the tile was reasoned from. If the
  anchor is one of the 2026-08-29 records the line says so, in the form
  `Placed near: Tarik (unwalked), 2 tiles`.
- **the reach note**, on the entries where the nearest *genuinely* proven tile is
  far away. "Genuinely proven" means the authored tile of a citizen that came from
  upstream's dataset, on the same plane — the only tiles in this repository somebody
  is known to have stood on.

**Twenty of the 127 are nine tiles or more from the nearest genuinely proven
tile** — not seven. Seven was the figure this file published while measuring
distance to the nearest anchor of *either* kind; measured against upstream tiles
only it is 20 by Chebyshev and 22 by Euclid. (It was 21 and 24 when first measured;
the moves of 2026-10-15 changed both, and the Grand Exchange's re-staging that day took
Thackeray off the table.) The list is the QA order: work down it,
because it is sorted by the only risk this document can measure offline.

| # | Figure | City | Tiles to nearest proven | That tile |
|---|---|---|---|---|
| 1 | **Adela** | Falador | 27 | Sir Wendes |
| 2 | **Sybilla** | Falador | 26 | Sir Wendes |
| 3 | **Thurstan** | Falador | 25 | Sir Wendes |
| 4 | **Gervase** | Falador | 24 | Sir Wendes |
| 5 | **Ferrand** | Ardougne | 15 | Legends' Guard |
| 6 | **Gorse** | Draynor | 13 | Sailor |
| 7 | **Gorden** | Catherby | 11 | Joanne |
| 8 | **Thistle** | Draynor | 11 | Sailor |
| 9 | **Editha** | Falador | 11 | Sir Wendes |
| 10 | **Rashid** | Al Kharid | 10 | Ali the wanderer |
| 11 | **Basma** | Al Kharid | 10 | Ali the wanderer |
| 12 | **Isabeau** | Ardougne | 10 | Legends' Guard |
| 13 | **Thomasin** | Catherby | 10 | Charlie |
| 14 | **Bertram** | Draynor | 10 | Sailor |
| 15 | **Zaid** | Al Kharid | 9 | Ali the goat herder |
| 16 | **Sancie** | Ardougne | 9 | Legends' Guard |
| 17 | **Lark** | Draynor | 9 | Sailor |
| 18 | **Rushen** | Draynor | 9 | Sailor |
| 19 | **Isolde** | Falador | 9 | Sir Wendes |
| 20 | **Amice** | Falador | 9 | Sir Wendes |

Rows 1 to 4 are the four inside Falador's Saradomin church. They are 24 to 27 tiles
from Sir Wendes, who stands in the park — the only vouched-for ground in region
11828 — and there is no proven tile in that building or anywhere near it. Their own
`Placed near` lines point at Nessa, who is one of the 2026-08-29 records and has
never been walked either, so they are two inferences deep rather than one. They are
here because the owner asked for a Saradominist group in the church; they are the
weakest four placements in the pass by a wide margin, and if any of them is standing
in a pew or an altar the fix is to shift it into the aisle rather than to delete it.

Rows 5 to 14 are the ten this file did not previously mention at all. Seven of them
(**Ferrand, Gorse, Gorden, Editha, Rashid, Basma, Isabeau**) looked close only
because the figure they were measured against is itself unwalked.

Rows 15 to 20 are at exactly nine, and all six are out past their nearest proven tile
rather than sitting between two: Zaid has a second at twelve tiles, but it is further
along the same bearing rather than opposite, and Sancie, Lark, Rushen, Isolde and Amice
have nothing else proven within thirty tiles in any direction at all. There were seven
rows at nine until 2026-10-15. The seventh was Thackeray at the Grand Exchange, on open
ground between the Child nine tiles north-east and Walt fourteen south-west; the
Exchange's re-staging moved him onto its floor, six tiles from Walt.

Thomasin, one row up at ten, is bracketed between two proven tiles rather than out past
one — Charlie ten tiles north-west, Joanne fifteen east — which is the better of the two
ways to be far away, but still far away. The paragraph above named her as one of the
rows at nine until 2026-08-31, and named Rushen with her, who is out past a single
tile like most of the band.
`CityLiveryCheckTest.theProseAboveTheReachTableNamesFiguresFromTheRowsItClaims`
now checks that every figure named in this section belongs to the band the sentence
claims, which is the half of the mistake a test can hold.

**Eleven of the 127 are wanderers, and their boxes are unverified too.** A box is a
rectangle and the walk visits all of it, so a box with a tree in it produces a
citizen who walks through the tree. The Ground Markers block therefore carries
**149** markers, not 127: one yellow marker per figure, plus a cyan marker on the
south-west and north-east corner of each of the eleven new boxes. (Twelve and 151 until
2026-10-15, when Deverell at the Grand Exchange gave up his box for a route.)

## How to find them

Every tile below is `x, y, plane`. Copy the JSON block at the bottom of this file,
then right-click the **Ground Markers** plugin in the sidebar and choose **Import**.

- **Yellow** squares are the 127 figures, labelled with the citizen's name.
- **Cyan** squares are the 22 wander-box corners, labelled `<name> box SW` and
  `<name> box NE`.

Turn **Lively Cities** on, set **Crowd density** to `Full`, and set **Render
distance** high enough that a figure is drawn before you arrive.

**`Crowded` adds nothing to this walk and can be left alone.** Every one of these
127 records carries `"noEcho": true`, so the setting derives nothing from any of
them; it still adds the derived figures it added before this pass (51 when this pass
landed, 50 since the 2026-10-14 face repaint), all of them hanging off records
`docs/CITY-TOP-UP-CHECK.md` already covers.

## What a tick means

A ticked box means **all** of:

- the figure is standing on the ground, not inside a wall, counter, hedge, fence
  or water, and not floating;
- it is not inside a doorway or on a staircase;
- it is not standing inside a real NPC or a shop table;
- its pose reads as deliberate from a few tiles away;
- **its clothes are its city's colour, and read as cloth rather than as skin**;
- and for a wanderer, the same is true everywhere inside its cyan rectangle.

An unticked box with a note is a work item: move the tile a few squares, or trim
the box. Both are one-line edits to the record in
`src/main/resources/RegionData/<region>.json`.

**Do not "fix" a figure by deleting it.** Every city is pinned at its exact count
by `RegionDataLoaderTest.everyCityHoldsTheNumberOfCitizensItIsSupposedTo`, and a
deletion also moves the roster total, the remarks partition, the wander-box count
and this file's own marker count. Move it instead.

---

## Edgeville — 18

*Getting there: Amulet of glory, or the lodestone. Everything below is in one
region.*

**Edgeville is the one city here with no livery, and that is the thing to look
at.** It has no crest, no banner and no guard model of its own — its guards use
Falador's. Rather than invent a colour for it, its eighteen figures keep their
donor's own colours pushed towards the dark end, each by a different amount. The
question for the walk is whether that reads as *deliberately unbranded* next to
a liveried Varrock, or just as a set of muddy townsfolk.

**"Dark" here is relative to the donor, not absolute, and two figures show why that
matters.** The rule is a lightness drop applied to whatever the donor was wearing —
17 of the 18 torsos are strictly darker than their donor's and the drops run from 4
to 29 rungs — so a figure copied from somebody already in black comes out black, and
a figure copied from somebody in white comes out light grey. The two to look at:

- **Torvig** — donor "Brother Edwy", a monk in white. His legs are `91` (h0/s0/l91),
  down 12 rungs from the donor's `103`, and still one rung off Falador's own leg
  white `90`. He is the lightest figure in Edgeville and he is not a mistake; he is
  the rule working on a pale donor. If he reads as a Falador knight who wandered
  north, say so.
- **Dagg** — donor "Wilhelm". Torso `7232` at lightness 64, down 8 rungs and
  desaturated two more. Second lightest, same reason.

Two of the eighteen are at the floor and could not move: **Bregg**'s legs and boots
and **Sten**'s torso and legs are their donor's exact colours because the donor was
already at lightness 6. Sten's boot is the one slot in Edgeville that is *lighter*
than its donor — `43910` against `43906`, four rungs, both of them black. Neither is
visible; both are written down so the rule is not read as tidier than it is.
`CityLiveryCheckTest.everyEdgevilleFigureIsItsDonorsColoursDarkened` pins all of it.

**Nobody here is holding a weapon, and "that is impossible" was the wrong reason.**
The owner asked for Edgeville to read as a place PKers pass through. The claim
recorded against that was that the dataset has no armed kit to dress one from,
because the shipped `Guard` kit carries no recolour pairs at all and so cannot take
a livery. The first half is true; the conclusion is not. A read-only decode of the
1.12.36 cache says two shipped kits are armed *and* dyeable:

| record | file | held model | exposes |
|---|---|---|---|
| `Dark wizard` | 12853 | `4591` | `8741` torso, `25238` legs, `6798` hair |
| `Saradomin wizard` | 12854 | `539` | `8741` torso, `25238` legs |

Neither is among the 24 donor kits this pass uses (26 until 2026-10-15). What the two props actually are
can be settled offline and now has been:

- **`539` is a weapon** — it is the wielded model of five items: 1215 "Dragon
  dagger", 1231 "(p)", 5680 "(p+)", 5698 "(p++)" and 20407, a *second* unpoisoned
  "Dragon dagger". That is three poisoned variants and two plain ones, not the "four
  poisoned variants" this file said until 2026-08-31. The NPCs carrying it are 685
  "Stranger", 2955 "Saradomin wizard", 7309 "Ancient Wizard", 10940 "Assassin", 14193
  "Soldier" and 15689 "Warrior" — the first three were missing from the list too, and
  2955 is the same name as the shipped record that holds the model.
- **`4591` is a book, not a staff.** It is the wield model of item 3850, and the
  NPCs carrying it are NPC 4242 "Reldo" — Varrock's librarian — 7064 and 7065 "Dark
  wizard", 7066 "Wizard", 7611 "Meleti", 10617 "Lauretta" and 11446 "Apprentice
  Felix". The two "Dark wizard"s were missing from this list until 2026-08-31, which
  is worth noticing: the shipped record holding `4591` is itself named "Dark wizard",
  so the omission hid the one NPC that names the kit. The record plays
  `StandingWithBook` / `WalkingWithBook`, which is the same answer from the other
  direction.

So the honest statement is **not attempted**, not impossible. It was not attempted
here for two reasons, and both are about this pass rather than about the models. A
dagger and a book are not the staves the request implies — most Edgeville PKers are
mages — so the one kit that is genuinely PK gear is a melee kit. And adding any
figure moves the count of records carrying `noEcho`, which is pinned at exactly the
127, along with the roster total, the remarks partition, the marker count and this
file's own totals. That is a content pass with its own walk, not a correction to
this one. If somebody does it, `Saradomin wizard`'s kit dyed dark is where to start.

### Region 12342 — the bank, the road east and the ditch approach

- [ ] **Gorm** — `3092, 3494, 0`, stationary, facing west
      Examine: "Waiting on somebody who is late, and getting later."
      Kit: "Sergeant Damien" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 2 tiles

- [ ] **Sable** — `3094, 3497, 0`, stationary, facing north
      Examine: "She has counted her supplies twice and is starting again."
      Kit: "Marta" (11829) · `Think` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 4 tiles

- [ ] **Hesk** — `3093, 3500, 0`, stationary, facing east
      Examine: "Fully equipped, entirely unhurried."
      Kit: "Perrin" (12338) · `HumanLeanReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 4 tiles

- [ ] **Rand** — `3088, 3493, 0`, stationary, facing south
      Examine: "He says he is only going as far as the ditch."
      Kit: "Idris" (10804) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 3 tiles
      Says: "Only as far as the ditch."
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `4541`, a warm tan. **What to look
      for:** a face and hands that are not grey.

- [ ] **Vorn** — `3087, 3500, 0`, stationary, facing west
      Examine: "Reading the same notice board he read on the way out."
      Kit: "Emme" (12853) · `Think` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Damien, 3 tiles

- [ ] **Dagg** — `3094, 3492, 0`, stationary, facing east
      Examine: "Somebody told him the north was quiet today."
      Kit: "Wilhelm" (10804) · `HumanSmugIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 4 tiles
      **Moved 2026-10-15.** He stood on `3095, 3492`, the corner of the bank's brick
      wall between two booths. Now one tile west, on the customers' side, facing the
      booths. Checked offline with the collision map: `ct walk 3094,3492,0` STANDABLE
      open=N-SW walls=-E--.

- [ ] **Mirek** — `3092, 3503, 0`, stationary, facing north
      Examine: "He has not decided, and the deciding is the whole afternoon."
      Kit: "Nicholson" (12342) · `NervousIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Damien, 5 tiles
      **Moved 2026-10-15.** He stood on `3091, 3503`, the tree at
      `3090..3091, 3503..3504`. Now one tile east, beside it. Checked offline with the
      collision map: `ct walk 3092,3503,0` STANDABLE open=NES- walls=----.

- [ ] **Ysolde** — `3096, 3501, 0`, **wanders** `3094,3500 .. 3098,3503`, facing east
      Examine: "Back already, and not saying why."
      Kit: "Ilsa" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Andre, 6 tiles
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `5572`, a golden complexion. **What
      to look for:** a face and hands that are not crimson.

- [ ] **Brack** — `3103, 3495, 0`, stationary, facing south
      Examine: "Between the bank and the gate, as usual."
      Kit: "Bram" (12338) · `ArmsCrossedReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Eugene, 3 tiles

- [ ] **Krell** — `3108, 3499, 0`, stationary, facing east
      Examine: "Warming his hands and putting off the walk."
      Kit: "Charlie" (12852) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Eugene, 2 tiles

- [ ] **Torvig** — `3110, 3495, 0`, stationary, facing north
      Examine: "He came south with less than he went north with."
      Kit: "Brother Edwy" (10290) · `HumanLeanReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Eugene, 4 tiles

- [ ] **Sefa** — `3104, 3501, 0`, **wanders** `3102,3499 .. 3107,3503`, facing west
      Examine: "Doing a slow circuit and watching the road."
      Kit: "Wynn" (11317) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Eugene, 4 tiles
      Says: "Nothing on the road."

- [ ] **Ulf** — `3112, 3500, 0`, stationary, facing east
      Examine: "He has been talked out of it once already."
      Kit: "Eugene" (12342) · `Think` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Eugene, 6 tiles

- [ ] **Rask** — `3101, 3494, 0`, stationary, facing south
      Examine: "Checking a strap that does not need checking."
      Kit: "Perrin" (12338) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Eugene, 5 tiles
      **Moved 2026-10-15.** He stood on `3100, 3494`, the potted plant at
      `3099..3100, 3493..3494` outside the bank's east wall. Now one tile east, clear
      of it. Checked offline with the collision map: `ct walk 3101,3494,0` STANDABLE
      open=NES- walls=----.

- [ ] **Nimm** — `3127, 3515, 0`, stationary, facing east
      Examine: "She is here for the walk back, not the walk out."
      Kit: "Hesper" (10548) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      **Head repainted 2026-10-14.** Her head was `10508`, a near-black brown, under a
      hat of the same colour. Now a brown complexion (`4645`) and a slate-blue hat
      (`43420`). **What to look for:** a face, and the hat being a hat.
      Placed near: Nicholson, 3 tiles

- [ ] **Bregg** — `3133, 3513, 0`, stationary, facing north
      Examine: "Standing where he can see both ways at once."
      Kit: "Butler Jarvis" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened; boots `33030`
      Placed near: Nicholson, 4 tiles
      **Moved 2026-10-15.** He stood on `3132, 3513`, the river beside the canoe
      station (blocked ground with no object on it). Now one tile east, on the bank.
      Checked offline with the collision map: `ct walk 3133,3513,0` STANDABLE
      open=NES- walls=----.

- [ ] **Halla** — `3124, 3512, 0`, **wanders** `3122,3510 .. 3127,3514`, facing south
      Examine: "Pacing the last dry ground before the ditch."
      Kit: "Nessa" (11828) · `HumanIdle` / `HumanWalk`
      Livery: none — donor's own colours, darkened
      Placed near: Nicholson, 6 tiles

- [ ] **Sten** — `3133, 3515, 0`, stationary, facing east
      Examine: "He has done this often enough not to hurry."
      Kit: "Mysterious Old Man" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: none — donor's own colours, darkened; boots `43910`
      Placed near: Nicholson, 3 tiles

---

## Grand Exchange — 15

*Getting there: the Grand Exchange lodestone or a ring of wealth.*

**The thinnest city in the dataset at the default settings**, and the reason is
not obvious from the roster: nine of its ten entities were citizens, but six of
those are cameos, which are off by default. A player with a stock install saw
three figures in the busiest place in the game.

**Two anchors here changed after these figures were placed (2026-10-15).** Upstream's
cook "Richard" is now called "Walt" (NOTICE item 15); he has not moved. And the six
cameos closed up from a loose arc into a wedge on `3159..3161, 3494..3496`, so the
`Placed near` distances to Gunnar, Rob and Cazh below are re-measured to their new
tiles. Those tiles are checked offline with `ct walk` and have not been walked in game.

**All fifteen were re-staged the same day.** They stood one to a tile across the
compound, each on their own, and in game that read as people waiting for nothing. Now
nine stand in three groups on the Exchange's floor (a queue of four at the north
Exchange booth, three round the south-east pillar, two by the north-east one) and six
walk two loops (a couple and a solo walker round the ring outside the arches, a couple
and a solo walker in from the Varrock gate along the east road). Each group and each
couple talks in a conversation of its own. `docs/SET-PIECE-CHECK.md` has the staging
as a scene: who stands with whom, the routes, and what to look for. Here a walker's
tile is its route anchor, a tile of its loop and not where it is drawn. Every tile was
checked again with `ct walk` and the old tiles are in each entry's note; nobody's name,
kit, colours, pose or examine text changed. Thackeray, the one Grand Exchange row in the
reach table, is off it: he is six tiles from Walt now, not nine from the Child.

**All fifteen were re-dressed on 2026-12-05 (issue #13)**, and nobody moved. They
wore one violet on torso and legs; each now wears a greyer violet shirt over plain
trousers (see the livery section at the top), and every group and couple below is in
different outfits: the queue is cuts 1, 0, 2 and 3 from the front, the south-east
pillar 2, 3 and 4, the north-east pillar 5 and 0, the ring 4, 5 and 1, and the east
road 2, 1 and 0. Upstream's Child, who wanders north of the Exchange, had the same
near-white `10351` on torso and legs and now wears `3980` dark-brown trousers, the
colour the game's own Child (NPC 1132) wears on the same legs model `56184` (`NOTICE`
item 18). **What to look for:** a shirt that reads as muted violet or plum rather than
bright purple, trousers that read as cloth rather than bare legs, and the two cities
the walk should not confuse, this one and Al Kharid, still apart.

### Region 12598 — the Grand Exchange

- [ ] **Havelock** — `3167, 3492, 0`, stationary, facing west
      Examine: "A clerk, off the desk and no happier for it."
      Kit: "Butler Jarvis" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Grand Exchange cut 0 — torso `47415`, legs `45`, boots `1945`
      **Re-staged 2026-10-15.** Was `3166, 3487`, on the desk's corner beside the south booth. Now
      second in the queue at the north Exchange booth. `ct walk 3165,3494,0`
      STANDABLE open=NESW walls=----.
      **Moved later the same day.** The queue stood in a column up `x = 3165`, the
      line players walk from the north arch to the booth. It is a row along `y = 3492`
      now, east of the booth's player tile and facing west at it, and he is second in
      it. `ct walk 3167,3492,0` STANDABLE open=NESW walls=----. **What to look for:**
      the path from the arch to the booth clear of people.
      Placed near: Walt, 3 tiles

- [ ] **Prudence** — `3172, 3490, 0`, **strolls** `ge-east-road`, facing west
      Examine: "She has been quoted a price and is thinking about it."
      Kit: "Joanne" (11317) · `Think` / `HumanWalk`
      Livery: Grand Exchange cut 2 — torso `47405`, legs `24`
      **Re-staged 2026-10-15.** Was `3172, 3491`, stationary. Now walks the east road
      with Quill, lane -1; this tile is her anchor, the loop's inner turn.
      `ct walk 3172,3490,0` STANDABLE open=NESW walls=----.
      Placed near: Walt, 3 tiles

- [ ] **Merribold** — `3171, 3485, 0`, stationary, facing south
      Examine: "Holding a place in a queue that has stopped existing."
      Kit: "Nicholson" (12342) · `HumanIdle` / `HumanWalk`
      Livery: Grand Exchange cut 2 — torso `47405`, legs `24`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      **Re-staged 2026-10-15.** Was `3167, 3492`, beside the north booth. Now the third
      of the three by the south-east pillar. `ct walk 3171,3485,0` STANDABLE
      open=NESW walls=----.
      Placed near: Walt, 4 tiles

- [ ] **Quill** — `3174, 3490, 0`, **strolls** `ge-east-road`, facing west
      Examine: "Every figure agrees except one, and he has found it."
      Kit: "Brother Edwy" (10290) · `Think` / `HumanWalk`
      Livery: Grand Exchange cut 1 — torso `47425`, legs `3980`
      **Re-staged 2026-10-15.** Was `3173, 3486`, stationary. Now walks the east road
      with Prudence, lane +1; this tile is his anchor. `ct walk 3174,3490,0`
      STANDABLE open=NESW walls=----.
      Placed near: Walt, 5 tiles

- [ ] **Tallow** — `3170, 3484, 0`, stationary, facing east
      Examine: "He buys nothing and knows every price."
      Kit: "Emme" (12853) · `HumanSmugIdle` / `HumanWalk`
      Livery: Grand Exchange cut 3 — torso `47415`, legs `43420`
      **Re-staged 2026-10-15.** Was `3165, 3484`, facing west. Now faces Marchant
      across one tile by the south-east pillar. `ct walk 3170,3484,0` STANDABLE
      open=NESW walls=----.
      Placed near: Walt, 5 tiles

- [ ] **Winnifred** — `3166, 3492, 0`, stationary, facing west
      Examine: "Waiting on an offer that will not fill today."
      Kit: "Ilsa" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Grand Exchange cut 1 — torso `47425`, legs `3980`
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4558`, a fair complexion. **What to
      look for:** a face and hands that are not crimson.
      **Re-staged 2026-10-15.** Was `3161, 3490`. Now the front of the queue, on the
      tile behind the north Exchange booth's own (`3165, 3492` stays free for a
      player). `ct walk 3165,3493,0` STANDABLE open=NESW walls=----.
      **Moved later the same day.** That column was the line players walk from the
      north arch to the booth. She is now the front of a row along `y = 3492`, on the
      end of the desk beside the player tile `3165, 3492`, facing west at it.
      `ct walk 3166,3492,0` STANDABLE open=NE-W walls=--S-: the desk's wall is on her
      south edge. **What to look for:** her beside the booth, not in front of it.
      Placed near: Walt, 3 tiles

- [ ] **Bosley** — `3152, 3490, 0`, **strolls** `ge-ring`, facing north
      Examine: "He came for one thing and is leaving with four."
      Kit: "Charlie" (12852) · `HumanIdle` / `HumanWalk`
      Livery: Grand Exchange cut 4 — torso `47425`, legs `8472`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      **Re-staged 2026-10-15.** Was `3157, 3491`, stationary. Now walks the ring with
      Ottoline, lane -1; this tile is his anchor, on the ring's west side.
      `ct walk 3152,3490,0` STANDABLE open=NESW walls=----.
      Placed near: Gunnar, 7 tiles

- [ ] **Crispin** — `3168, 3492, 0`, stationary, facing west
      Examine: "Counting the same coins for the third time."
      Kit: "Bram" (12338) · `Think` / `HumanWalk`
      Livery: Grand Exchange cut 2 — torso `47405`, legs `24`
      Says: "It was more than this yesterday."
      **Re-staged 2026-10-15.** Was `3156, 3497`, facing north. Now third in the
      queue. `ct walk 3165,3495,0` STANDABLE open=NESW walls=----.
      **Moved later the same day.** The column up `x = 3165` was the line players walk
      from the north arch to the booth. He is third in a row along `y = 3492` now,
      facing west. `ct walk 3168,3492,0` STANDABLE open=NESW walls=----.
      Placed near: Walt, 3 tiles

- [ ] **Deverell** — `3160, 3502, 0`, **strolls** `ge-ring`, facing east
      Examine: "Walking the arches because standing still is worse."
      Kit: "H.A.M. Member" (12853) · `HumanIdle` / `HumanWalk`
      Livery: Grand Exchange cut 1 — torso `47425`, legs `3980`
      **Moved 2026-10-15.** He stood on `3160, 3499`, the north-west arch of the Grand
      Exchange, and his box `3158,3497 .. 3163,3501` held six blocked tiles of the
      arcade (arch walls and pillars). He moved two tiles north to `3160, 3501`, with
      the box `3158,3501 .. 3163,3503` along the outside of the arches.
      **Re-staged later the same day.** The box is gone: he walks the ring round the
      arches alone, half a lap behind Bosley and Ottoline, which is what his examine
      says he was doing. This tile is his anchor, on the ring's north side.
      `ct walk 3160,3502,0` STANDABLE open=NESW walls=----.
      Placed near: Cazh, 6 tiles

- [ ] **Marchant** — `3172, 3484, 0`, stationary, facing west
      Examine: "He is explaining the market to somebody who left."
      Kit: "Idris" (10804) · `HumanSmugIdle` / `HumanWalk`
      Livery: Grand Exchange cut 4 — torso `47425`, legs `8472`
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `3507`, a ruddy tan. **What to look
      for:** a face and hands that are not grey.
      **Re-staged 2026-10-15.** Was `3164, 3499`, in the north arch with nothing to
      lean on. Now leans on the south-east pillar's inner face, facing Tallow and
      Merribold. `ct walk 3172,3484,0` STANDABLE open=N-SW walls=-E--: the wall he
      leans on is on his east edge.
      **Stood up later the same day.** `HumanLeanReady` read in game as a figure
      bending over, so he is now `HumanSmugIdle` (12 frames, human framemap, no held
      item): upright and holding forth. Same tile, same facing, still beside the
      pillar. **What to look for:** a man standing straight, not bent at the waist.
      Placed near: Walt, 5 tiles

- [ ] **Ottoline** — `3152, 3488, 0`, **strolls** `ge-ring`, facing north
      Examine: "She has the look of somebody who bought at the top."
      Kit: "Nessa" (11828) · `SuzieIdle` / `HumanWalk`
      Livery: Grand Exchange cut 5 — torso `47405`, legs `43420`
      **Re-staged 2026-10-15.** Was `3170, 3496`, stationary. Now walks the ring with
      Bosley, lane +1; this tile is her anchor. `ct walk 3152,3488,0` STANDABLE
      open=NESW walls=----.
      Placed near: Gunnar, 7 tiles

- [ ] **Fitch** — `3176, 3489, 0`, **strolls** `ge-east-road`, facing east
      Examine: "Runner for somebody who does not come here himself."
      Kit: "Wilhelm" (10804) · `NervousIdle` / `HumanWalk`
      Livery: Grand Exchange cut 0 — torso `47415`, legs `45`
      **Moved 2026-10-15.** He stood on `3175, 3494`, an arch pillar of the Grand
      Exchange, and moved one tile east, clear of it, to `3176, 3494`.
      **Re-staged later the same day.** Now walks the east road alone, half a lap
      behind Prudence and Quill: a runner should be running errands. This tile is his
      anchor, on the road's outward row. `ct walk 3176,3489,0` STANDABLE
      open=NESW walls=----.
      Placed near: Walt, 7 tiles

- [ ] **Thackeray** — `3170, 3495, 0`, stationary, facing east
      Examine: "He has read the whole board and is starting over."
      Kit: "Demon Butler" (12853) · `Think` / `HumanWalk`
      Livery: Grand Exchange cut 5 — torso `47405`, legs `43420`
      **Re-staged 2026-10-15.** Was `3178, 3503`, out on the north-east lawn and nine
      tiles from anything proven. Now faces Pettigrew across one tile by the
      north-east pillar. `ct walk 3170,3495,0` STANDABLE open=NESW walls=----.
      Placed near: Walt, 6 tiles

- [ ] **Rowe** — `3169, 3492, 0`, stationary, facing west
      Examine: "Minding the north arch, or standing near it."
      Kit: "Sergeant Damien" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Grand Exchange cut 3 — torso `47415`, legs `43420`
      **Re-staged 2026-10-15.** Was `3183, 3509`, by the benches on the north-east
      lawn, nowhere near an arch. Now the back of the queue, two tiles short of the
      north arch, which is as near as he can mind it without standing in it.
      `ct walk 3165,3496,0` STANDABLE open=NESW walls=----.
      **Moved later the same day.** That tile was in the line players walk from the
      north arch to the booth, so the queue became a row along `y = 3492` and he is
      its back, seven tiles south of the arch rather than two. His examine and his
      line in the queue's conversation are unchanged. `ct walk 3169,3492,0` STANDABLE
      open=NESW walls=----.
      Placed near: Walt, 3 tiles

- [ ] **Pettigrew** — `3172, 3495, 0`, stationary, facing west
      Examine: "Out of the crowd on purpose."
      Kit: "Mysterious Old Man" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Grand Exchange cut 0 — torso `47415`, legs `45`, boots `1945`
      **Re-staged 2026-10-15.** Was `3175, 3463`, outside the south wall with
      nothing to lean on. Now leans on the north-east pillar's inner face, two tiles
      from the bank deposit box (`3174, 3493`) rather than beside it.
      `ct walk 3172,3495,0` STANDABLE open=N-SW walls=-E--: the wall he leans on is on
      his east edge.
      **Stood up later the same day.** `HumanLeanReady` read in game as a figure
      bending over, so he is now `ArmsCrossedReady` (12 frames, human framemap, no
      held item): upright, arms folded, out of the crowd on purpose. Same tile, same
      facing. **What to look for:** a man standing straight, not bent at the waist.
      Placed near: Walt, 6 tiles

---

## Al Kharid — 14

*Getting there: Al Kharid lodestone. 13105 is the goat pen and the road south,
13106 the road north of the toll gate, 13361 the open desert east.*

**Al Kharid's own market square is still empty and this pass did not change
that.** Every proven tile this plugin has in Al Kharid is at the goat pen, on
the toll road or out in the desert, so that is where the fourteen went. The
market would have meant placing figures twenty-five tiles from the nearest tile
anybody has stood on.

**Al Kharid's magenta is one of three purples in the set, and they are the closest
colours in it.** `NOTICE` item 12 has the measurements; the short version is that
Al Kharid's `55085` (h53, `#A310A0`), Draynor's trim `54049` (h52, `#6F0C77`) and the
Grand Exchange's `47415` (h46, `#644B90`) are one, seven and six hue rungs from each
other. **Only the one-rung gap is tighter than the Falador/Lumbridge blue pair** every
other paragraph in this file worries about; at seven and six rungs the other two are
wider than it, and this paragraph claimed all three were tighter until 2026-08-31.
(The Grand Exchange's torso was `48695`, h47/s4 `#6830AB`, until 2026-12-05; at
saturation 2 it is also far greyer than either.)

**And the pair that actually collides is on the legs, which this file never looked
at.** Al Kharid's cut-0 legs `55072` (`#740C72`, h53/s6/l32) and Draynor's trim
`54049` (`#6F0C77`, h52/s6/l33) are one rung apart on hue *and* one on lightness — an
RGB distance of **7.1**, against 66.3 for the torso pair named above. For any
practical purpose they are the same colour. Draynor's trim is a cut-3 leg colour, worn
by Hessa and Thistle; Al Kharid's `55072` is its cut-0 leg colour, worn by five. So it
is the same body part in two different cities rather than a torso against a hem. Set
aside the white `99` that Ardougne, Al Kharid and Lumbridge share as their trim on
purpose — one value published three times, which is what makes the twenty-four
published colours twenty-two distinct ones — and this is the tightest collision in the
pass. It is still nothing a walk can see, for the reason below.

None of the three was separated, because no two of them are ever on screen together —
three cities, three checkboxes, hundreds of tiles apart. **That is an argument about
geography, not about colour**, so if you ever see an Al Kharid figure and a Grand
Exchange figure in one frame, this is the pair to report.

### Region 13105 — the goat pen, south of the city

- [ ] **Farid** — `3308, 3145, 0`, stationary, facing north
      Examine: "He is paid by the goat and counts carefully."
      Kit: "Ali" (12853) · `HumanIdle` / `HumanWalk`
      Livery: Al Kharid cut 0 — torso `55085`, legs `55072`
      Placed near: Tarik (unwalked), 2 tiles

- [ ] **Layla** — `3313, 3145, 0`, stationary, facing east
      Examine: "Out of the sun for as long as it lasts."
      Kit: "Afrah" (12853) · `SuzieIdle` / `HumanWalk`
      Livery: Al Kharid cut 1 — torso `55097`, legs `55084`
      Placed near: Halima (unwalked), 3 tiles

- [ ] **Zaid** — `3304, 3141, 0`, stationary, facing west
      Examine: "Minding the gap in the fence, which is his whole job."
      Kit: "Charlie" (12852) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Al Kharid cut 2 — torso `55075`, legs `55062`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Nadir (unwalked), 5 tiles

- [ ] **Amina** — `3311, 3147, 0`, stationary, facing north
      Examine: "She has the water and everybody knows it."
      Kit: "Ilsa" (11317) · `HumanIdle` / `HumanWalk`
      Livery: Al Kharid cut 0 — torso `55085`, legs `55072`
      Placed near: Tarik (unwalked), 3 tiles
      Says: "Not until the shade moves."
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4645`, a dark brown. **What to look
      for:** a face and hands that are not crimson.

- [ ] **Karim** — `3318, 3140, 0`, stationary, facing east
      Examine: "Waiting for the herd to come back to him."
      Kit: "Bram" (12338) · `HumanLeanReady` / `HumanWalk`
      Livery: Al Kharid cut 3 — torso `55085`, legs `99`
      Placed near: Abex, 2 tiles

- [ ] **Nour** — `3305, 3138, 0`, stationary, facing south
      Examine: "She has walked in from the pass and is not walking back yet."
      Kit: "Wynn" (11317) · `Think` / `HumanWalk`
      Livery: Al Kharid cut 1 — torso `55097`, legs `55084`
      Placed near: Nadir (unwalked), 4 tiles

### Region 13106 — the road north of the toll gate

- [ ] **Hakim** — `3285, 3248, 0`, stationary, facing east
      Examine: "Toll paid, patience nearly spent."
      Kit: "Idris" (10804) · `NervousIdle` / `HumanWalk`
      Livery: Al Kharid cut 0 — torso `55085`, legs `55072`
      Placed near: Ali the wanderer, 7 tiles
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `6705`, a deep bronze. **What to look
      for:** a face and hands that are not grey.

- [ ] **Samira** — `3289, 3245, 0`, stationary, facing north
      Examine: "She has done this road often enough to know the shade."
      Kit: "Afrah" (12853) · `HumanIdle` / `HumanWalk`
      Livery: Al Kharid cut 2 — torso `55075`, legs `55062`
      Placed near: Ali the wanderer, 3 tiles

- [ ] **Rashid** — `3282, 3244, 0`, stationary, facing west
      Examine: "Second in the queue, and certain the first is stalling."
      Kit: "Ali" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Al Kharid cut 1 — torso `55097`, legs `55084`
      Placed near: Fahd (unwalked), 2 tiles

- [ ] **Basma** — `3288, 3238, 0`, stationary, facing south
      Examine: "Carrying somebody else's news north."
      Kit: "Nessa" (11828) · `SuzieIdle` / `HumanWalk`
      Livery: Al Kharid cut 0 — torso `55085`, legs `55072`
      Placed near: Reza (unwalked), 3 tiles

- [ ] **Tahir** — `3291, 3243, 0`, stationary, facing east
      Examine: "He would rather pay the toll than walk around."
      Kit: "Nicholson" (12342) · `HumanSmugIdle` / `HumanWalk`
      Livery: Al Kharid cut 3 — torso `55085`, legs `99`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Reza (unwalked), 4 tiles

### Region 13361 — the desert east of the city

- [ ] **Jamila** — `3340, 3148, 0`, stationary, facing north
      Examine: "Watching the desert for something that is not there."
      Kit: "Marta" (11829) · `Think` / `HumanWalk`
      Livery: Al Kharid cut 0 — torso `55085`, legs `55072`
      Placed near: Yusra (unwalked), 3 tiles

- [ ] **Salim** — `3336, 3154, 0`, stationary, facing west
      Examine: "He says the caravan is a day out. He said that yesterday."
      Kit: "Wilhelm" (10804) · `HumanIdle` / `HumanWalk`
      Livery: Al Kharid cut 2 — torso `55075`, legs `55062`
      Placed near: Yusra (unwalked), 3 tiles
      Says: "A day out. No more."
      **Moved 2026-10-15.** He stood on `3336, 3153`, the rockslide at
      `3335..3336, 3152..3153`, behind an invisible wall. Now one tile north, on the
      open side of it. Checked offline with the collision map: `ct walk 3336,3154,0`
      STANDABLE open=NE-- walls=---W.

- [ ] **Rania** — `3344, 3153, 0`, stationary, facing east
      Examine: "Well out of the wind, and staying there."
      Kit: "Ava" (12595) · `HumanLeanReady` / `HumanWalk`
      Livery: Al Kharid cut 1 — torso `55097`, legs `55084`
      Placed near: Ali the spy, 2 tiles
      **Moved 2026-10-15.** She stood on `3343, 3153`, a cactus. Now one tile east,
      with the cactus behind her to lean on. Checked offline with the collision map:
      `ct walk 3344,3153,0` STANDABLE open=NES- walls=----.

---

## Ardougne — 14

*Getting there: Ardougne cloak or teleport.*

**None of the three regions this plugin ships for Ardougne is the market
square** — that is region 10547 and there is no file for it. So this is the
monastery, the farm and the guild path, more densely, and the market square is
exactly as empty as it was.

*Since 2026-12-05 (issue #8) that is no longer true of the plugin, though it is
still true of this pass:* `10547.json` holds twenty set-piece figures in the market
square, in this table's Ardougne livery, and their tiles are in
`docs/SET-PIECE-CHECK.md`, not here. The castle and the zoo (10291) are still
uncovered.

### Region 10290 — the monastery

- [ ] **Aurele** — `2600, 3215, 0`, stationary, facing east
      Examine: "Here about the bell, and has been all week."
      Kit: "Brother Keptic" (10290) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Ardougne cut 0 — torso `1965`, legs `1950`
      Placed near: Brother Keptic, 3 tiles

- [ ] **Gisele** — `2592, 3213, 0`, stationary, facing west
      Examine: "She brought the bread and is waiting to be thanked."
      Kit: "Joanne" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Ardougne cut 1 — torso `1977`, legs `1962`
      Placed near: Anselm (unwalked), 3 tiles

- [ ] **Rennard** — `2598, 3210, 0`, stationary, facing south
      Examine: "Copying badly, and slowly, and in the wrong ink."
      Kit: "Brother Edwy" (10290) · `Think` / `HumanWalk`
      Livery: Ardougne cut 2 — torso `1955`, legs `1940`
      Placed near: Brother Edwy (unwalked), 3 tiles
      **Moved 2026-10-15.** He stood on `2597, 3210`, the chair on the south side of
      the copying table. Now one tile east, standing beside that chair at the same
      table, facing the way he did. Checked offline with the collision map:
      `ct walk 2598,3210,0` STANDABLE open=-ES- walls=----.

- [ ] **Blaise** — `2600, 3212, 0`, stationary, facing east
      Examine: "He has been shown the door twice and found his way back."
      Kit: "Zethrus" (12853) · `MageReady` / `HumanWalk`
      Livery: Ardougne cut 0 — torso `1965`, legs `1950`
      Placed near: Brother Keptic, 4 tiles
      **Moved 2026-10-15.** He stood on `2601, 3212`, the monastery's north-east
      diagonal wall, where a torch hangs. Now one tile west, inside the room, in the
      corner that wall makes. Checked offline with the collision map:
      `ct walk 2600,3212,0` STANDABLE open=--SW walls=NE--.

- [ ] **Odile** — `2593, 3219, 0`, stationary, facing north
      Examine: "Reading the notice on the gate, which has not changed."
      Kit: "Nessa" (11828) · `Think` / `HumanWalk`
      Livery: Ardougne cut 3 — torso `1965`, legs `99`
      Placed near: Anselm (unwalked), 3 tiles

- [ ] **Thibault** — `2604, 3216, 0`, **wanders** `2602,3214 .. 2606,3218`, facing north
      Examine: "Walking the cloister because he was told to sit still."
      Kit: "Craftsman Jim" (11571) · `HumanIdle` / `HumanWalk`
      Livery: Ardougne cut 1 — torso `1977`, legs `1962`
      Placed near: Brother Keptic, 7 tiles

### Region 10548 — the farm

- [ ] **Cerise** — `2660, 3376, 0`, stationary, facing west
      Examine: "Pigs, mud, and a fixed opinion about both."
      Kit: "Hesper" (10548) · `HumanIdle` / `HumanWalk`
      Livery: Ardougne cut 0 — torso `1965`, legs `1950`
      **Head repainted 2026-10-14.** Her head was `10508`, a near-black brown, under a
      hat of the same colour. Now a fair complexion (`4558`) and an off-white
      headscarf (`99`). **What to look for:** a face, and the scarf reading as a scarf.
      Placed near: Hesper (unwalked), 3 tiles

- [ ] **Alard** — `2666, 3372, 0`, stationary, facing south
      Examine: "The gate is shut and he is fairly sure he shut it."
      Kit: "Nicholson" (12342) · `NervousIdle` / `HumanWalk`
      Livery: Ardougne cut 2 — torso `1955`, legs `1940`
      Placed near: Plopper, 4 tiles
      **Re-based 2026-10-15.** He wore Hollis' old kit (Andre's), a man's body under the
      female hair-and-head kit `391`. Now Nicholson's, the one-headed male kit with the
      hat, in the same Ardougne cut 2 and brown hair. Not Charlie's, the same body
      with a man's head: Ferrand already wears that in this cut and this pose.
      **What to look for:** a man's face under a hat. His tile did not move.

- [ ] **Perrine** — `2658, 3371, 0`, **wanders** `2655,3369 .. 2658,3374`, facing south
      Examine: "She has the barley counted and nobody has asked."
      Kit: "Marta" (11829) · `HumanIdle` / `HumanWalk`
      Livery: Ardougne cut 1 — torso `1977`, legs `1962`
      Placed near: Hesper (unwalked), 4 tiles
      Says: "Six sacks. Six."
      **Moved 2026-10-15.** She stood on `2659, 3371`, a piece of the diagonal farm
      fence, and her box `2657,3369 .. 2661,3374` straddled that fence: two of its 30
      tiles were fence and a walk from one side to the other went through it. Now one
      tile west, and the box is `2655,3369 .. 2658,3374`, wholly on the west side of
      the fence. Checked offline with the collision map: `ct walk 2658,3371,0`
      STANDABLE open=N-SW walls=-E--, and every tile of `2655,3369 .. 2658,3374`
      STANDABLE with no wall edge inside it (24 tiles).

### Region 10804 — the Legends' Guild path

- [ ] **Gaultier** — `2726, 3360, 0`, stationary, facing west
      Examine: "The other other guard. He has the afternoon."
      Kit: "Sergeant Damien" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Ardougne cut 0 — torso `1965`, legs `1950`
      Placed near: Coren (unwalked), 2 tiles

- [ ] **Sancie** — `2731, 3356, 0`, stationary, facing east
      Examine: "Third in the queue and the calmest of the three."
      Kit: "Ilsa" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Ardougne cut 1 — torso `1977`, legs `1962`
      Placed near: Sela (unwalked), 4 tiles
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4564`, a pale complexion. **What to
      look for:** a face and hands that are not crimson.

- [ ] **Ferrand** — `2727, 3350, 0`, stationary, facing south
      Examine: "He has the letter. He is less sure about the seal."
      Kit: "Bram" (12338) · `NervousIdle` / `HumanWalk`
      Livery: Ardougne cut 2 — torso `1955`, legs `1940`
      Placed near: Sela (unwalked), 2 tiles

- [ ] **Amaury** — `2731, 3365, 0`, stationary, facing north
      Examine: "Sent up with a message and no instructions about waiting."
      Kit: "Wilhelm" (10804) · `HumanIdle` / `HumanWalk`
      Livery: Ardougne cut 3 — torso `1965`, legs `99`
      Placed near: Legends' Guard, 2 tiles
      **Moved 2026-10-15.** He stood on `2731, 3364`, the hedge along the south side
      of the guild courtyard (a bush). Now one tile north, inside the courtyard, still
      two tiles east of the Legends' Guard. Checked offline with the collision map:
      `ct walk 2731,3365,0` STANDABLE open=NE-W walls=----.

- [ ] **Isabeau** — `2726, 3355, 0`, stationary, facing west
      Examine: "She has been up this hill before and paced herself."
      Kit: "Ava" (12595) · `HumanLeanReady` / `HumanWalk`
      Livery: Ardougne cut 0 — torso `1965`, legs `1950`
      Placed near: Wilhelm (unwalked), 2 tiles

---

## Catherby — 14

*Getting there: Camelot teleport, then east.*

**Spread rather than clumped, on purpose.** The 2026-08-29 pass put four of its
six Catherby figures inside one dog's wander box. These fourteen sit in four
groups — the woods, the town centre, the eastern shore, and two figures out on
the beach between the town and the shore, which is the longest reach in
Catherby and is flagged below.

### Region 11061 — the woods west of the town

- [ ] **Selby** — `2762, 3434, 0`, stationary, facing east
      Examine: "Further in for the good wood, he says. He is not going further in."
      Kit: "Nicholson" (12342) · `HumanIdle` / `HumanWalk`
      Livery: Catherby cut 0 — torso `34490`, legs `34472`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Forester, 4 tiles
      **Moved 2026-10-15.** He stood on `2761, 3433`, the yew at
      `2760..2762, 3431..3433`. Now on open ground at its north-east corner, two tiles
      clear of Aldous, who moved to the yew next door. Checked offline with the
      collision map: `ct walk 2762,3434,0` STANDABLE open=NE-W walls=----.

- [ ] **Ingrid** — `2753, 3434, 0`, stationary, facing west
      Examine: "She has an axe and a strong view about lending it."
      Kit: "Marta" (11829) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Catherby cut 1 — torso `34502`, legs `34484`
      Placed near: Aldous (unwalked), 7 tiles
      **Moved 2026-10-15.** She stood on `2754, 3434`, the yew at
      `2754..2756, 3433..3435`. Now one tile west, clear of it, still looking west.
      Checked offline with the collision map: `ct walk 2753,3434,0` STANDABLE
      open=N-SW walls=----.

- [ ] **Halvor** — `2760, 3440, 0`, stationary, facing north
      Examine: "Keeping the long way round between himself and the bees."
      Kit: "Idris" (10804) · `NervousIdle` / `HumanWalk`
      Livery: Catherby cut 2 — torso `34480`, legs `34462`
      Placed near: Peri (unwalked), 3 tiles
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `4541`, a warm tan. **What to look
      for:** a face and hands that are not grey.

- [ ] **Netta** — `2754, 3438, 0`, **wanders** `2754,3436 .. 2757,3440`, facing south
      Examine: "Gathering, mostly. Some of it on purpose."
      Kit: "Joanne" (11317) · `HumanIdle` / `HumanWalk`
      Livery: Catherby cut 0 — torso `34490`, legs `34472`
      Placed near: Peri (unwalked), 5 tiles

### Region 11317 — the town and the eastern shore

- [ ] **Corwin** — `2831, 3444, 0`, stationary, facing east
      Examine: "He has been promised a berth and is holding out for a better one."
      Kit: "Bram" (12338) · `HumanLeanReady` / `HumanWalk`
      Livery: Catherby cut 1 — torso `34502`, legs `34484`
      Placed near: Merryn (unwalked), 4 tiles

- [ ] **Brenna** — `2824, 3445, 0`, stationary, facing west
      Examine: "Down for the tide and early by two hours."
      Kit: "Wynn" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Catherby cut 0 — torso `34490`, legs `34472`
      Placed near: Merryn (unwalked), 3 tiles

- [ ] **Tarrant** — `2830, 3439, 0`, stationary, facing south
      Examine: "Mending nothing, watching everything."
      Kit: "Charlie" (12852) · `Think` / `HumanWalk`
      Livery: Catherby cut 2 — torso `34480`, legs `34462`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Osric (unwalked), 4 tiles

- [ ] **Maren** — `2823, 3439, 0`, **wanders** `2821,3437 .. 2825,3442`, facing north
      Examine: "Doing the round of the town, twice a day, whatever the weather."
      Kit: "Nessa" (11828) · `HumanIdle` / `HumanWalk`
      Livery: Catherby cut 3 — torso `34490`, legs `12845`
      Placed near: Osric (unwalked), 3 tiles
      Says: "The wind will turn."

- [ ] **Rowena** — `2850, 3439, 0`, stationary, facing south
      Examine: "Out on the shore because the town is full of people."
      Kit: "Ilsa" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Catherby cut 0 — torso `34490`, legs `34472`
      Placed near: Ilsa (unwalked), 4 tiles
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `2524`, a rosy, fair complexion.
      **What to look for:** a face and hands that are not crimson.
      **Moved 2026-10-15.** She stood on `2851, 3439`, the evergreen at
      `2851..2852, 3438..3439`. Now one tile west, beside it. Checked offline with the
      collision map: `ct walk 2850,3439,0` STANDABLE open=N-SW walls=----.

- [ ] **Alric** — `2856, 3433, 0`, stationary, facing east
      Examine: "He has seen the boat and is not impressed by it."
      Kit: "Wilhelm" (10804) · `HumanSmugIdle` / `HumanWalk`
      Livery: Catherby cut 1 — torso `34502`, legs `34484`
      Placed near: Joanne, 2 tiles

- [ ] **Sigrun** — `2847, 3431, 0`, stationary, facing west
      Examine: "Counting sails, and getting a different answer each time."
      Kit: "Ava" (12595) · `Think` / `HumanWalk`
      Livery: Catherby cut 2 — torso `34480`, legs `34462`
      Placed near: Ilsa (unwalked), 4 tiles

- [ ] **Edrick** — `2855, 3438, 0`, **wanders** `2854,3436 .. 2855,3439`, facing north
      Examine: "Walking the headland for the view and telling everybody so."
      Kit: "Perrin" (12338) · `HumanIdle` / `HumanWalk`
      Livery: Catherby cut 0 — torso `34490`, legs `34472`
      Placed near: Joanne, 3 tiles
      **Moved 2026-10-15.** He stood on `2857, 3438`, ground the collision map blocks
      with no object on it, and his box `2855,3436 .. 2859,3440` was 17 blocked tiles
      of 25 (more of that ground, and the bush at `2856..2857, 3436..3437`). Now two
      tiles west, and the box is `2854,3436 .. 2855,3439`, the strip of open ground
      just north of Joanne's bench. Checked offline with the collision map:
      `ct walk 2855,3438,0` STANDABLE open=N-SW walls=----, and every tile of
      `2854,3436 .. 2855,3439` STANDABLE with no wall edge inside it (8 tiles).

- [ ] **Thomasin** — `2839, 3441, 0`, stationary, facing east
      Examine: "Between the beach and the bank, and in no hurry about either."
      Kit: "Emme" (12853) · `HumanLeanReady` / `HumanWalk`
      Livery: Catherby cut 1 — torso `34502`, legs `34484`
      Placed near: Charlie, 10 tiles
      **Reach note:** 10 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

- [ ] **Gorden** — `2843, 3435, 0`, stationary, facing south
      Examine: "He has the nets in and the afternoon to himself."
      Kit: "Butler Jarvis" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Catherby cut 3 — torso `34490`, legs `12845`, boots `34472`
      Placed near: Ilsa (unwalked), 8 tiles
      **Moved 2026-10-15.** He stood on `2843, 3436`, the evergreen at
      `2843..2844, 3436..3437`. Now one tile south, in front of it. Checked offline
      with the collision map: `ct walk 2843,3435,0` STANDABLE open=-ES- walls=----.

---

## Draynor — 14

*Getting there: Draynor Village lodestone or an Amulet of glory.*

**Nothing here is placed above `y 3261`, for the same reason as last time:**
`y 3264` leaves region 12338 for 12339, which ships no file and no city claims.
That constraint has not moved and neither has the margin.

Every Draynor figure in this file, and the tiles of Thistle's box, was walked offline
against the collision map on 2026-10-15. Four stood on blocked ground (a bookshelf, a
tree, the garden fence and the manor wall) and each moved one or two tiles, as its
entry says; Thistle's box was narrowed; Bertram and Orrick, with Alard in Ardougne,
were re-based off the female head kit `391`. Fourteen entries in other cities used to
name Corliss or Hollis as their donor. Those two now wear male-headed kits, so the
entries name Sefton and Andre instead, the shipped records whose kits they still wear.

**Draynor's green is the loudest colour in the pass, and that is a question for the
walk rather than a defect.** `23351` renders `#14C728`; its lightest cut `23363`
renders `#22E938`. Measured as chroma — the gap between the strongest and weakest
RGB channel — the base is 179 of 255 and the light cut is 199, both above every
other city's torso (Ardougne's red is 169, Varrock's gold 163, Catherby's teal 159).
It is a near-neon green on a farming village. It is kept because it is the value
`NOTICE` item 12 names as its source and because nothing offline can settle a
question of tone: guessing a second time before anybody has seen the first guess in
daylight would be the same move that produced it. **Look at Draynor in daylight and
say whether the village reads as farmers or as a lit sign**; if it is wrong, one
lightness rung down across all four cuts is the change, and it is a fourteen-record
edit.

### Region 12338 — the village

- [ ] **Nettie** — `3097, 3256, 0`, stationary, facing west
      Examine: "She has willows of her own and opinions about everyone else's."
      Kit: "Ilsa" (11317) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Draynor cut 0 — torso `23351`, legs `23334`
      **Face repainted 2026-10-14.** Her skin slot was `916`, a dark crimson. Now
      `4541`, a warm tan. **What to look for:** arms and face the same believable
      colour.
      Placed near: Hollis (unwalked), 6 tiles

- [ ] **Corbin** — `3095, 3253, 0`, stationary, facing south
      Examine: "He is the third person today to ask where the bank is."
      Kit: "Bram" (12338) · `NervousIdle` / `HumanWalk`
      Livery: Draynor cut 1 — torso `23363`, legs `23346`
      Placed near: Hollis (unwalked), 8 tiles

- [ ] **Wilda** — `3092, 3256, 0`, stationary, facing north
      Examine: "Out where she can see who is coming up the road."
      Kit: "Marta" (11829) · `HumanIdle` / `HumanWalk`
      Livery: Draynor cut 2 — torso `23341`, legs `23324`
      Placed near: Maud (unwalked), 2 tiles
      **Moved 2026-10-15.** She stood on `3091, 3255`, a bookshelf inside the Wise Old
      Man's north wall. Now one tile north-east, outside that wall, in the lane between
      Aggie's and Ned's, looking up it. Checked offline with the collision map:
      `ct walk 3092,3256,0` STANDABLE open=NE-W walls=--S-.

- [ ] **Bertram** — `3089, 3259, 0`, stationary, facing west
      Examine: "He came for the market and is a day early."
      Kit: "Nicholson" (12342) · `Think` / `HumanWalk`
      Livery: Draynor cut 0 — torso `23351`, legs `23334`
      Placed near: Maud (unwalked), 4 tiles
      **Re-based 2026-10-15.** He wore Corliss' old kit (Sefton's), a man's body under
      the female hair-and-head kit `391`. Now Nicholson's, the one-headed male kit with
      the hat that Wilda wears, in the same Draynor cut 0 and brown hair.
      **What to look for:** a man's face under a hat. Checked offline with the
      collision map: `ct walk 3089,3259,0` STANDABLE open=NES- walls=---W.

- [ ] **Hessa** — `3101, 3254, 0`, stationary, facing east
      Examine: "She has been told about the manor and went anyway."
      Kit: "Wynn" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Draynor cut 3 — torso `23351`, legs `54049`
      Placed near: Perrin (unwalked), 2 tiles
      **Moved 2026-10-15.** She stood on `3101, 3253`, inside the tree at
      `3101..3102, 3252..3253` south of Ned's house. Now one tile north, in front of
      it. Checked offline with the collision map: `ct walk 3101,3254,0` STANDABLE
      open=NE-W walls=----.

- [ ] **Orrick** — `3105, 3254, 0`, stationary, facing south
      Examine: "Waiting on a cart that is coming from Lumbridge, apparently."
      Kit: "Charlie" (12852) · `HumanLeanReady` / `HumanWalk`
      Livery: Draynor cut 1 — torso `23363`, legs `23346`
      Placed near: Perrin (unwalked), 2 tiles
      **Moved and re-based 2026-10-15.** He stood on `3106, 3254`, which is a piece of
      the diagonal garden fence itself. Now one tile west, in the corner the fence makes
      on his north and east sides, which is what he leans on; his facing value is
      unchanged. He also wore Hollis' old kit (Andre's), a man's body under the female
      hair-and-head kit `391`; Charlie's is the same body with a man's head, and his
      palette did not move. **What to look for:** a man's face, and a lean that has a
      fence behind it. Checked offline with the collision map: `ct walk 3105,3254,0`
      STANDABLE open=--SW walls=NE--.

- [ ] **Lark** — `3108, 3258, 0`, stationary, facing east
      Examine: "He has the road east to himself and prefers it that way."
      Kit: "Eugene" (12342) · `HumanIdle` / `HumanWalk`
      Livery: Draynor cut 2 — torso `23341`, legs `23324`
      Placed near: Odell (unwalked), 5 tiles

- [ ] **Mabb** — `3094, 3260, 0`, stationary, facing north
      Examine: "Minding a barrow with nothing in it."
      Kit: "Nessa" (11828) · `HumanIdle` / `HumanWalk`
      Livery: Draynor cut 0 — torso `23351`, legs `23334`
      Placed near: Bram (unwalked), 1 tile

- [ ] **Rushen** — `3099, 3251, 0`, stationary, facing south
      Examine: "Down from the north end, and glad of it."
      Kit: "Craftsman Jim" (11571) · `Think` / `HumanWalk`
      Livery: Draynor cut 1 — torso `23363`, legs `23346`
      **Re-based 2026-10-15.** He wore Wilhelm's kit, which stacks two torso
      models, `4123` and `11115`, and `4123` is a woman's. Now Craftsman Jim's, one torso,
      the same head `214`, with the same torso and legs colours and his near-black
      hair kept. **What to look for:** one tunic, worn the way a man wears it.
      Placed near: Sailor, 9 tiles
      Says: "It is quieter down here."
      **Reach note:** 9 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

- [ ] **Gorse** — `3086, 3256, 0`, stationary, facing west
      Examine: "She has walked the whole village and found nobody in."
      Kit: "Ava" (12595) · `SuzieIdle` / `HumanWalk`
      Livery: Draynor cut 2 — torso `23341`, legs `23324`
      Placed near: Maud (unwalked), 7 tiles

- [ ] **Thistle** — `3103, 3249, 0`, **wanders** `3102,3248 .. 3105,3250`, facing north
      Examine: "Doing the rounds, slowly, and stopping for everyone."
      Kit: "Hesper" (10548) · `HumanIdle` / `HumanWalk`
      Livery: Draynor cut 3 — torso `23351`, legs `54049`
      **Head repainted 2026-10-14.** Her head was `10508`, a near-black brown, under a
      hat of the same colour. Now a golden complexion (`5572`) and a straw-coloured
      hat (`8613`). **What to look for:** a face, and the hat being a hat.
      Placed near: Perrin (unwalked), 7 tiles
      **Box narrowed 2026-10-15.** Five of its 25 tiles were blocked, garden fence and
      fence posts at `3101, 3248`, `3101..3103, 3251` and `3103, 3247`. It is now the
      twelve tiles `3102,3248 .. 3105,3250`, every one standable, and still holds her
      tile. Checked offline with the collision map: `ct walk 3103,3249,0` STANDABLE
      open=NESW walls=----.

### Region 12340 — Draynor Manor grounds

- [ ] **Pell** — `3117, 3379, 0`, stationary, facing west
      Examine: "He keeps the hedge and will tell you about it."
      Kit: "Idris" (10804) · `HumanIdle` / `HumanWalk`
      Livery: Draynor cut 0 — torso `23351`, legs `23334`
      **Face repainted 2026-10-14.** His skin slot was `43030`, a flat grey. Now
      `5565`, a golden tan. **What to look for:** a face and hands that are not grey.
      Placed near: Cuthbert (unwalked), 3 tiles

- [ ] **Sowerby** — `3122, 3375, 0`, stationary, facing east
      Examine: "Here to value something, and putting it off."
      Kit: "Butler Jarvis" (12853) · `Think` / `HumanWalk`
      Livery: Draynor cut 1 — torso `23363`, legs `23346`, boots `54049`
      **Re-based 2026-10-15.** He wore the Mysterious Old Man's kit, which stacks
      three torso models and one of them, `4123`, is a woman's. Now Butler Jarvis's,
      one coat, with the same torso, legs and boots colours and the butler's own
      hair. **What to look for:** one coat, and boots in the Draynor trim.
      Placed near: Ghost, 2 tiles

- [ ] **Bryn** — `3116, 3374, 0`, stationary, facing south
      Examine: "She will go up to the door and no further."
      Kit: "Joanne" (11317) · `NervousIdle` / `HumanWalk`
      Livery: Draynor cut 2 — torso `23341`, legs `23324`
      Placed near: Marlow (unwalked), 3 tiles
      **Moved 2026-10-15.** She stood on `3114, 3374`, which is the manor's north wall.
      Now two tiles east, outside it, still facing the house. Checked offline with the
      collision map: `ct walk 3116,3374,0` STANDABLE open=N--- walls=--S-.

---

## Falador — 16

*Getting there: Falador lodestone.*

**Read the church section before walking Falador.** Eleven of the sixteen are in
region 11828 and four of those eleven are inside the Saradomin church, which is
roughly twenty-six tiles east of the nearest tile anybody has stood on. They are
here because the owner asked for a Saradominist group in Falador's church; they
are the least-evidenced placements in the whole pass and they are the ones to
walk first.

### Region 11828 — the park, and the church

- [ ] **Aymer** — `2964, 3388, 0`, stationary, facing north
      Examine: "In white, off duty, and standing as though he were not."
      Kit: "Sergeant Damien" (12853) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Falador cut 0 — torso `107`, legs `90`
      Placed near: Alwin (unwalked), 2 tiles

- [ ] **Godric** — `2968, 3385, 0`, stationary, facing east
      Examine: "He has walked the park twice and will walk it again."
      Kit: "Idris" (10804) · `HumanIdle` / `HumanWalk`
      Livery: Falador cut 1 — torso `119`, legs `102`
      Placed near: Alwin (unwalked), 3 tiles
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `3507`, a ruddy tan. **What to look
      for:** a face and hands that are not grey.

- [ ] **Isolde** — `2961, 3387, 0`, stationary, facing west
      Examine: "She is waiting for the bell and pretending not to be."
      Kit: "Nessa" (11828) · `SuzieIdle` / `HumanWalk`
      Livery: Falador cut 2 — torso `97`, legs `80`
      Placed near: Alwin (unwalked), 4 tiles

- [ ] **Ranulf** — `2966, 3389, 0`, stationary, facing south
      Examine: "The park is his beat and he takes it seriously."
      Kit: "Wilhelm" (10804) · `HumanLeanReady` / `HumanWalk`
      Livery: Falador cut 0 — torso `107`, legs `90`
      Placed near: Alwin (unwalked), 3 tiles

- [ ] **Editha** — `2959, 3384, 0`, stationary, facing north
      Examine: "She has the afternoon and no plans for it."
      Kit: "Ilsa" (11317) · `Think` / `HumanWalk`
      Livery: Falador cut 3 — torso `107`, legs `43818`
      Placed near: Berta (unwalked), 3 tiles
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4558`, a fair complexion. **What to
      look for:** a face and hands that are not crimson.

- [ ] **Osbert** — `2972, 3387, 0`, stationary, facing east
      Examine: "Explaining the rules of the park to nobody in particular."
      Kit: "Nicholson" (12342) · `HumanSmugIdle` / `HumanWalk`
      Livery: Falador cut 1 — torso `119`, legs `102`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Nessa (unwalked), 4 tiles

- [ ] **Amice** — `2962, 3381, 0`, **wanders** `2961,3379 .. 2962,3382`, facing west
      Examine: "Pacing out the flowerbed and losing count, like everyone here."
      Kit: "Marta" (11829) · `HumanIdle` / `HumanWalk`
      Livery: Falador cut 2 — torso `97`, legs `80`
      Placed near: Alwin (unwalked), 5 tiles
      **Moved 2026-10-15.** She stood on `2965, 3381`, the Saradomin statue in the
      middle of the flowerbed, which was also the middle of her box, so her pacing
      walked her through it. Now one tile west of it, on the flowerbed, and the box is
      `2963,3379 .. 2964,3383`, the two columns of her old box west of the statue. The
      statue was the only blocked tile in the old box. Checked offline with the
      collision map: `ct walk 2964,3381,0` STANDABLE open=N-SW walls=----, and every
      tile of `2963,3379 .. 2964,3383` STANDABLE with no wall edge inside it (10
      tiles).
      **Moved again 2026-10-15, for the protest.** The Falador protest moved into a
      ring round the statue (`docs/SET-PIECE-CHECK.md`), and four of its tiles
      (`2963, 3380` and `2964, 3381..3383`) were inside her box. She moved two tiles west, to
      the flowerbed's west side, and her box is now `2961,3379 .. 2962,3382`: the two
      columns west of her old box, less the top row, because `2962, 3383` is Berta's
      tile. No protester, no prop, the statue and none of the teleport tiles
      `2964..2966, 3377..3379` are in it, and no route passes through it. Checked
      offline the same way: `ct walk 2962,3381,0` STANDABLE open=NESW walls=----, and
      every tile of `2961,3379 .. 2962,3382` STANDABLE, open on all four sides (8
      tiles). **What to look for:** her pacing behind the protest's west side rather
      than through it.

- [ ] **Thurstan** — `2995, 3383, 0`, stationary, facing south
      Examine: "He has knelt, stood, and is now simply standing."
      Kit: "Brother Keptic" (10290) · `MageReady` / `HumanWalk`
      Livery: Falador cut 0 — torso `107`, legs `90`
      Placed near: Nessa (unwalked), 27 tiles
      **Reach note:** 27 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

- [ ] **Sybilla** — `2996, 3385, 0`, stationary, facing east
      Examine: "She came in out of the rain and stayed for the rest of it."
      Kit: "Joanne" (11317) · `Think` / `HumanWalk`
      Livery: Falador cut 1 — torso `119`, legs `102`
      Placed near: Nessa (unwalked), 28 tiles
      **Reach note:** 28 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

- [ ] **Gervase** — `2994, 3381, 0`, stationary, facing west
      Examine: "Here for the bell, the sermon, or the quiet. He has not said which."
      Kit: "Zethrus" (12853) · `MageReady` / `HumanWalk`
      Livery: Falador cut 2 — torso `97`, legs `80`
      Placed near: Nessa (unwalked), 26 tiles
      **Reach note:** 26 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

- [ ] **Adela** — `2997, 3382, 0`, stationary, facing north
      Examine: "She has read the plaque and is working out who is under it."
      Kit: "Ava" (12595) · `SuzieIdle` / `HumanWalk`
      Livery: Falador cut 0 — torso `107`, legs `90`
      Placed near: Nessa (unwalked), 29 tiles
      **Reach note:** 29 tiles from the nearest proven tile, with nothing else under it. Walk this one early.

### Region 11829 — north of the wall

- [ ] **Hamon** — `2957, 3434, 0`, stationary, facing west
      Examine: "Outside the wall because inside it is full of knights."
      Kit: "Bram" (12338) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Falador cut 1 — torso `119`, legs `102`
      Placed near: Marta (unwalked), 3 tiles

- [ ] **Eudo** — `2965, 3435, 0`, stationary, facing north
      Examine: "He has followed the squirrel this far and is committed now."
      Kit: "Charlie" (12852) · `NervousIdle` / `HumanWalk`
      Livery: Falador cut 2 — torso `97`, legs `80`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Squirrel, 2 tiles
      **Moved 2026-10-15.** He stood on `2964, 3438`, ground the collision map blocks
      with no object on it. Now three tiles south and one east, at the edge of that
      ground, two tiles from the squirrel's tile and still facing north. Checked
      offline with the collision map: `ct walk 2965,3435,0` STANDABLE open=-E-W
      walls=----.

### Region 12083 — the cabbage field

- [ ] **Rowan** — `3056, 3294, 0`, stationary, facing east
      Examine: "Two hundred and eleven, and she has not finished the row."
      Kit: "Wynn" (11317) · `HumanIdle` / `HumanWalk`
      Livery: Falador cut 0 — torso `107`, legs `90`
      Placed near: Tobias (unwalked), 3 tiles
      Says: "Two hundred and eleven."

- [ ] **Berengar** — `3061, 3289, 0`, stationary, facing south
      Examine: "He disputes the count and has not offered a better one."
      Kit: "H.A.M. Member" (12853) · `HumanSmugIdle` / `HumanWalk`
      Livery: Falador cut 3 — torso `107`, legs `43818`
      Placed near: Tobias (unwalked), 3 tiles

### Region 11571 — the Crafting Guild

- [ ] **Constance** — `2933, 3285, 0`, stationary, facing west
      Examine: "Waiting on the guild to open, which it already has."
      Kit: "Butler Jarvis" (12853) · `Think` / `HumanWalk`
      Livery: Falador cut 1 — torso `119`, legs `102`, boots `43818`
      Placed near: Craftsman Jim, 3 tiles

---

## Lumbridge — 14

*Getting there: Lumbridge lodestone or a home teleport.*

*Lumbridge already had the most citizens of any city but Varrock, and the widest
spread of proven tiles, so this is the easiest walk in the pass — every figure
is within seven tiles of a shipped one.*

### Region 12850 — the town and the castle

- [ ] **Tam** — `3222, 3230, 0`, stationary, facing west
      Examine: "New here, and it shows."
      Kit: "Charlie" (12852) · `NervousIdle` / `HumanWalk`
      Livery: Lumbridge cut 0 — torso `40500`, legs `40484`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Mike, 3 tiles

- [ ] **Nell** — `3229, 3229, 0`, stationary, facing east
      Examine: "She has given the same directions four times this morning."
      Kit: "Ilsa" (11317) · `HumanIdle` / `HumanWalk`
      Livery: Lumbridge cut 1 — torso `40512`, legs `40496`
      Placed near: Mike, 4 tiles
      Says: "It is north. Keep going."
      **Face repainted 2026-10-14.** The skin slot was `916`, a dark crimson, so the
      face and hands rendered that colour. Now `4562`, a fair complexion. **What to
      look for:** a face and hands that are not crimson.
      **Moved 2026-10-15.** She stood on `3229, 3230`, the plant at
      `3228..3229, 3230..3231`. Now one tile south, in front of it. Checked offline
      with the collision map: `ct walk 3229,3229,0` STANDABLE open=-ESW walls=----.

- [ ] **Roderick** — `3232, 3234, 0`, stationary, facing south
      Examine: "Between the shop and the castle, and stuck there."
      Kit: "Bram" (12338) · `Think` / `HumanWalk`
      Livery: Lumbridge cut 2 — torso `40490`, legs `40474`
      Placed near: Limping Locke, 3 tiles

- [ ] **Bramwell** — `3225, 3239, 0`, stationary, facing west
      Examine: "He has been warned about the wizard and is looking anyway."
      Kit: "Nicholson" (12342) · `HumanLeanReady` / `HumanWalk`
      Livery: Lumbridge cut 0 — torso `40500`, legs `40484`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Dark wizard, 3 tiles

- [ ] **Lisbeth** — `3231, 3244, 0`, stationary, facing east
      Examine: "She is not with the dwarf, and would like that understood."
      Kit: "Nessa" (11828) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Lumbridge cut 3 — torso `40500`, legs `99`
      Placed near: Drunken dwarf, 2 tiles

- [ ] **Ordric** — `3233, 3254, 0`, stationary, facing north
      Examine: "Waiting on the ferry, or on somebody who knows about the ferry."
      Kit: "Idris" (10804) · `HumanIdle` / `HumanWalk`
      Livery: Lumbridge cut 1 — torso `40512`, legs `40496`
      Placed near: Zack, 6 tiles
      **Face repainted 2026-10-14.** The skin slot was `43030`, a flat grey, so the
      face and hands rendered that colour. Now `5555`, a weathered tan. **What to
      look for:** a face and hands that are not grey.
      **Moved 2026-10-15.** He stood on `3234, 3255`, the river (blocked ground with
      no object on it). Now one tile south-west, on the bank. Checked offline with the
      collision map: `ct walk 3233,3254,0` STANDABLE open=---W walls=----.

- [ ] **Fenna** — `3218, 3253, 0`, stationary, facing south
      Examine: "She has crossed the bridge twice and is thinking about a third."
      Kit: "Marta" (11829) · `SuzieIdle` / `HumanWalk`
      Livery: Lumbridge cut 2 — torso `40490`, legs `40474`
      Placed near: Scruffy, 4 tiles

- [ ] **Wat** — `3209, 3250, 0`, **wanders** `3207,3248 .. 3212,3252`, facing west
      Examine: "Walking the north bank because the south bank is busy."
      Kit: "Craftsman Jim" (11571) · `HumanIdle` / `HumanWalk`
      Livery: Lumbridge cut 0 — torso `40500`, legs `40484`
      Placed near: Scruffy, 5 tiles

- [ ] **Gilda** — `3241, 3226, 0`, stationary, facing east
      Examine: "She has the good spot on the bank and is not moving."
      Kit: "Wynn" (11317) · `Think` / `HumanWalk`
      Livery: Lumbridge cut 1 — torso `40512`, legs `40496`
      Placed near: Fisherman, 4 tiles
      **Moved 2026-10-15.** She stood on `3241, 3228`, the wall along the riverbank.
      Now two tiles south, on the riverside path with the bank beside her. Checked
      offline with the collision map: `ct walk 3241,3226,0` STANDABLE open=-ESW
      walls=N---.

### Region 12594 — west of the road

- [ ] **Symon** — `3185, 3223, 0`, stationary, facing north
      Examine: "He has been to see the prisoner and wishes he had not."
      Kit: "Demon Butler" (12853) · `NervousIdle` / `HumanWalk`
      Livery: Lumbridge cut 2 — torso `40490`, legs `40474`
      Placed near: Sue, 3 tiles
      **Moved 2026-10-15.** He stood on `3185, 3222`, the tree at
      `3185..3186, 3221..3222`. Now one tile north, on the side of it away from the
      prisoner. Checked offline with the collision map: `ct walk 3185,3223,0`
      STANDABLE open=NE-W walls=----.

- [ ] **Alys** — `3179, 3218, 0`, stationary, facing west
      Examine: "She brings the bread down on a Tuesday."
      Kit: "Joanne" (11317) · `HumanIdle` / `HumanWalk`
      Livery: Lumbridge cut 0 — torso `40500`, legs `40484`
      Placed near: Prisoner, 3 tiles
      **Moved 2026-10-15.** She stood on `3179, 3217`, the tree at
      `3178..3179, 3216..3217`. Now one tile north, beside it. Checked offline with
      the collision map: `ct walk 3179,3218,0` STANDABLE open=NE-W walls=----.

- [ ] **Peveril** — `3187, 3252, 0`, stationary, facing east
      Examine: "Well clear of the goblins, and checking."
      Kit: "Wilhelm" (10804) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Lumbridge cut 3 — torso `40500`, legs `99`
      Placed near: Grimefang, 2 tiles

### Region 12595 — the swamp road

- [ ] **Hulda** — `3172, 3266, 0`, stationary, facing south
      Examine: "She has come down from the swamp and would rather not discuss it."
      Kit: "Ava" (12595) · `Think` / `HumanWalk`
      Livery: Lumbridge cut 1 — torso `40512`, legs `40496`
      Placed near: Rick, 4 tiles
      **Moved 2026-10-15.** She stood on `3171, 3267`, the wall along the swamp's
      edge. Now one tile south-east, on the ground in front of it. Checked offline
      with the collision map: `ct walk 3172,3266,0` STANDABLE open=-ES- walls=----.

- [ ] **Doggett** — `3174, 3266, 0`, stationary, facing north
      Examine: "He is going as far as the fence and no further."
      Kit: "Butler Jarvis" (12853) · `HumanLeanReady` / `HumanWalk`
      Livery: Lumbridge cut 0 — torso `40500`, legs `40484`, boots `99`
      Placed near: Rick, 6 tiles

---

## Varrock — 8

*Getting there: Varrock lodestone.*

**Only eight, and the reason is arithmetic rather than taste.** The densest
thirty-tile window in the dataset sits on Varrock square and already holds 76
authored entities against an object cap of 80 (when this pass was written; it is 90
against 98 since the set pieces, and the README holds the current figure). Adding to
regions 12852, 12853 or 12597 would spend a budget the city has already spent, so all
eight are north of the city or outside its east gate, where the window is empty.

### Region 12854 — north Varrock and the church

- [ ] **Aldric** — `3253, 3478, 0`, stationary, facing west
      Examine: "Early for the service, and early on purpose."
      Kit: "Brother Keptic" (10290) · `MageReady` / `HumanWalk`
      Livery: Varrock cut 0 — torso `10034`, legs `39`
      Placed near: Saradomin priest, 4 tiles
      **Moved 2026-10-15.** He stood on `3253, 3477`, a pew row: the collision map
      blocks the tile, though the cache places no object on it. Now one tile north, in
      the gap between two rows of pews. Checked offline with the collision map:
      `ct walk 3253,3478,0` STANDABLE open=NE-W walls=----.

- [ ] **Bettany** — `3257, 3476, 0`, stationary, facing east
      Examine: "She has swept this floor and would like it noticed."
      Kit: "Nessa" (11828) · `Think` / `HumanWalk`
      Livery: Varrock cut 1 — torso `10046`, legs `51`
      Placed near: Saradomin wizard, 3 tiles
      **Moved 2026-10-15.** She stood on `3257, 3477`, a pew (`3256..3258, 3477`). Now
      one tile south, in the gap between that pew and the next. Checked offline with
      the collision map: `ct walk 3257,3476,0` STANDABLE open=-E-W walls=----.

- [ ] **Cordell** — `3254, 3485, 0`, stationary, facing north
      Examine: "He has been given a candle and no further instructions."
      Kit: "Zethrus" (12853) · `HumanIdle` / `HumanWalk`
      Livery: Varrock cut 2 — torso `10024`, legs `29`
      Placed near: Saradomin priest, 3 tiles
      **Moved 2026-10-15.** He stood on `3254, 3486`, the altar at `3253..3254, 3486`.
      Now one tile south, in front of it and facing it. Checked offline with the
      collision map: `ct walk 3254,3485,0` STANDABLE open=-ESW walls=----.

- [ ] **Rosalind** — `3252, 3480, 0`, stationary, facing south
      Examine: "Sitting would be easier. She is not going to."
      Kit: "Joanne" (11317) · `SuzieIdle` / `HumanWalk`
      Livery: Varrock cut 0 — torso `10034`, legs `39`
      Placed near: Saradomin priest, 3 tiles

- [ ] **Halvard** — `3229, 3462, 0`, stationary, facing east
      Examine: "In from the north field, and still in his boots."
      Kit: "Charlie" (12852) · `HumanIdle` / `HumanWalk`
      Livery: Varrock cut 1 — torso `10046`, legs `51`
      **Re-based 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`. Now Charlie's, the same body under a man's head
      (`217`, jaw `246`), every colour kept. **What to look for:** a man's face.
      Placed near: Lily, 3 tiles

- [ ] **Wenna** — `3224, 3458, 0`, stationary, facing west
      Examine: "She has the north gate in view and likes it that way."
      Kit: "Marta" (11829) · `ArmsCrossedReady` / `HumanWalk`
      Livery: Varrock cut 2 — torso `10024`, legs `29`
      Placed near: Lily, 3 tiles

- [ ] **Garrick** — `3216, 3501, 0`, stationary, facing north
      Examine: "Here on business, like everybody on this street."
      Kit: "Nicholson" (12342) · `HumanLeanReady` / `HumanWalk`
      Livery: Varrock cut 0 — torso `10034`, legs `39`
      **Re-based 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under a man's head
      (`217`, jaw `246`) and Nicholson's hat, with the same torso and legs colours.
      **What to look for:** a man's face under the hat.
      Placed near: Kors Aertsen, 3 tiles

### Region 13109 — east of the east gate

- [ ] **Tobin** — `3270, 3428, 0`, stationary, facing east
      Examine: "Working hard, or standing near somebody who is."
      Kit: "Bram" (12338) · `HumanSmugIdle` / `HumanWalk`
      Livery: Varrock cut 1 — torso `10046`, legs `51`
      Placed near: City workman, 2 tiles

---

## What this pass deliberately did not do

- **No new model ids.** Every one of the 127 wears a `modelIds` array copied whole
  from a shipped citizen, so the dataset still contains exactly **324** distinct
  model ids. That is the figure that decides how much of this plugin an OSRS cache
  renumbering can break, and it did not move.
  (`ModelIdAuditTest.theDistinctModelIdFigureIsPinned` is where it is held. It is 328
  since the Falador set pieces of 2026-10-14 brought four of their own, NOTICE item 14.)
- **No new animations.** The dataset still uses exactly **72** distinct animation
  names. Every pose here is one the dataset already carried, on the human framemap,
  and every figure walks on `HumanWalk`. (78 since the Falador set pieces, 79 since
  Draynor's; NOTICE item 14 holds the current figure.)
- **No new scenery.** Scenery was still 42 records after this pass, untouched (44
  since the Falador set pieces' two props).
- **No new region files, and no changes to the `City` enum.** Ardougne's market
  square, Al Kharid's market and Falador's streets are still unpopulated because
  this plugin ships no proven ground in them. (Ardougne's market square has its own
  file since 2026-12-05, issue #8, with the set pieces in `docs/SET-PIECE-CHECK.md`.)
- **Nothing sits down, though fifteen figures lean.** Every pose here is a standing
  one from the set `CitizenEcho.NOT_AN_ANONYMOUS_POSE` does *not* refuse — sitting
  never appears — but `HumanLeanReady` is on fifteen of the 127, and a lean has the
  same "nothing under it" risk sitting does. `docs/SEATING-CHECK.md` is now a list
  of 45 figures rather than 31, with all fifteen added to its Leaning section, and
  no figure here is holding an invisible axe.
- **Nothing was added to Varrock's centre.** Regions 12852, 12853 and 12597 gained
  nothing: the densest thirty-tile window in the dataset is on Varrock square and
  already holds 76 authored entities against a cap of 80. That window still held
  76 after this pass, which is why every density sentence in the source still read
  the way it did. (It is 90 against 98 since the set pieces; the README, RenderPolicy and
  RenderPolicyTest hold the current figures.)
- **No existing record was touched.** The diff against the region files was
  insertions only. (Draynor's entries in this file were moved or re-based later, on
  2026-10-15, as their own entries and the Draynor section say.)

## Ground markers

Copy this whole line, then Ground Markers → Import. **149 tiles**: the 127 figures
in yellow, and the south-west and north-east corners of the eleven new wander
boxes in cyan.

```json
[{"regionId":12342,"regionX":20,"regionY":38,"z":0,"color":"#FFFFFF00","label":"Gorm"},{"regionId":12342,"regionX":22,"regionY":41,"z":0,"color":"#FFFFFF00","label":"Sable"},{"regionId":12342,"regionX":21,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Hesk"},{"regionId":12342,"regionX":16,"regionY":37,"z":0,"color":"#FFFFFF00","label":"Rand"},{"regionId":12342,"regionX":15,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Vorn"},{"regionId":12342,"regionX":22,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Dagg"},{"regionId":12342,"regionX":20,"regionY":47,"z":0,"color":"#FFFFFF00","label":"Mirek"},{"regionId":12342,"regionX":24,"regionY":45,"z":0,"color":"#FFFFFF00","label":"Ysolde"},{"regionId":12342,"regionX":22,"regionY":44,"z":0,"color":"#FF00FFFF","label":"Ysolde box SW"},{"regionId":12342,"regionX":26,"regionY":47,"z":0,"color":"#FF00FFFF","label":"Ysolde box NE"},{"regionId":12342,"regionX":31,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Brack"},{"regionId":12342,"regionX":36,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Krell"},{"regionId":12342,"regionX":38,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Torvig"},{"regionId":12342,"regionX":32,"regionY":45,"z":0,"color":"#FFFFFF00","label":"Sefa"},{"regionId":12342,"regionX":30,"regionY":43,"z":0,"color":"#FF00FFFF","label":"Sefa box SW"},{"regionId":12342,"regionX":35,"regionY":47,"z":0,"color":"#FF00FFFF","label":"Sefa box NE"},{"regionId":12342,"regionX":40,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Ulf"},{"regionId":12342,"regionX":29,"regionY":38,"z":0,"color":"#FFFFFF00","label":"Rask"},{"regionId":12342,"regionX":55,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Nimm"},{"regionId":12342,"regionX":61,"regionY":57,"z":0,"color":"#FFFFFF00","label":"Bregg"},{"regionId":12342,"regionX":52,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Halla"},{"regionId":12342,"regionX":50,"regionY":54,"z":0,"color":"#FF00FFFF","label":"Halla box SW"},{"regionId":12342,"regionX":55,"regionY":58,"z":0,"color":"#FF00FFFF","label":"Halla box NE"},{"regionId":12342,"regionX":61,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Sten"},{"regionId":12598,"regionX":31,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Havelock"},{"regionId":12598,"regionX":36,"regionY":34,"z":0,"color":"#FFFFFF00","label":"Prudence"},{"regionId":12598,"regionX":35,"regionY":29,"z":0,"color":"#FFFFFF00","label":"Merribold"},{"regionId":12598,"regionX":38,"regionY":34,"z":0,"color":"#FFFFFF00","label":"Quill"},{"regionId":12598,"regionX":34,"regionY":28,"z":0,"color":"#FFFFFF00","label":"Tallow"},{"regionId":12598,"regionX":30,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Winnifred"},{"regionId":12598,"regionX":16,"regionY":34,"z":0,"color":"#FFFFFF00","label":"Bosley"},{"regionId":12598,"regionX":32,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Crispin"},{"regionId":12598,"regionX":24,"regionY":46,"z":0,"color":"#FFFFFF00","label":"Deverell"},{"regionId":12598,"regionX":36,"regionY":28,"z":0,"color":"#FFFFFF00","label":"Marchant"},{"regionId":12598,"regionX":16,"regionY":32,"z":0,"color":"#FFFFFF00","label":"Ottoline"},{"regionId":12598,"regionX":40,"regionY":33,"z":0,"color":"#FFFFFF00","label":"Fitch"},{"regionId":12598,"regionX":34,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Thackeray"},{"regionId":12598,"regionX":33,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Rowe"},{"regionId":12598,"regionX":36,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Pettigrew"},{"regionId":13105,"regionX":44,"regionY":9,"z":0,"color":"#FFFFFF00","label":"Farid"},{"regionId":13105,"regionX":49,"regionY":9,"z":0,"color":"#FFFFFF00","label":"Layla"},{"regionId":13105,"regionX":40,"regionY":5,"z":0,"color":"#FFFFFF00","label":"Zaid"},{"regionId":13105,"regionX":47,"regionY":11,"z":0,"color":"#FFFFFF00","label":"Amina"},{"regionId":13105,"regionX":54,"regionY":4,"z":0,"color":"#FFFFFF00","label":"Karim"},{"regionId":13105,"regionX":41,"regionY":2,"z":0,"color":"#FFFFFF00","label":"Nour"},{"regionId":13106,"regionX":21,"regionY":48,"z":0,"color":"#FFFFFF00","label":"Hakim"},{"regionId":13106,"regionX":25,"regionY":45,"z":0,"color":"#FFFFFF00","label":"Samira"},{"regionId":13106,"regionX":18,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Rashid"},{"regionId":13106,"regionX":24,"regionY":38,"z":0,"color":"#FFFFFF00","label":"Basma"},{"regionId":13106,"regionX":27,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Tahir"},{"regionId":13361,"regionX":12,"regionY":12,"z":0,"color":"#FFFFFF00","label":"Jamila"},{"regionId":13361,"regionX":8,"regionY":18,"z":0,"color":"#FFFFFF00","label":"Salim"},{"regionId":13361,"regionX":16,"regionY":17,"z":0,"color":"#FFFFFF00","label":"Rania"},{"regionId":10290,"regionX":40,"regionY":15,"z":0,"color":"#FFFFFF00","label":"Aurele"},{"regionId":10290,"regionX":32,"regionY":13,"z":0,"color":"#FFFFFF00","label":"Gisele"},{"regionId":10290,"regionX":38,"regionY":10,"z":0,"color":"#FFFFFF00","label":"Rennard"},{"regionId":10290,"regionX":40,"regionY":12,"z":0,"color":"#FFFFFF00","label":"Blaise"},{"regionId":10290,"regionX":33,"regionY":19,"z":0,"color":"#FFFFFF00","label":"Odile"},{"regionId":10290,"regionX":44,"regionY":16,"z":0,"color":"#FFFFFF00","label":"Thibault"},{"regionId":10290,"regionX":42,"regionY":14,"z":0,"color":"#FF00FFFF","label":"Thibault box SW"},{"regionId":10290,"regionX":46,"regionY":18,"z":0,"color":"#FF00FFFF","label":"Thibault box NE"},{"regionId":10548,"regionX":36,"regionY":48,"z":0,"color":"#FFFFFF00","label":"Cerise"},{"regionId":10548,"regionX":42,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Alard"},{"regionId":10548,"regionX":34,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Perrine"},{"regionId":10548,"regionX":31,"regionY":41,"z":0,"color":"#FF00FFFF","label":"Perrine box SW"},{"regionId":10548,"regionX":34,"regionY":46,"z":0,"color":"#FF00FFFF","label":"Perrine box NE"},{"regionId":10804,"regionX":38,"regionY":32,"z":0,"color":"#FFFFFF00","label":"Gaultier"},{"regionId":10804,"regionX":43,"regionY":28,"z":0,"color":"#FFFFFF00","label":"Sancie"},{"regionId":10804,"regionX":39,"regionY":22,"z":0,"color":"#FFFFFF00","label":"Ferrand"},{"regionId":10804,"regionX":43,"regionY":37,"z":0,"color":"#FFFFFF00","label":"Amaury"},{"regionId":10804,"regionX":38,"regionY":27,"z":0,"color":"#FFFFFF00","label":"Isabeau"},{"regionId":11061,"regionX":10,"regionY":42,"z":0,"color":"#FFFFFF00","label":"Selby"},{"regionId":11061,"regionX":1,"regionY":42,"z":0,"color":"#FFFFFF00","label":"Ingrid"},{"regionId":11061,"regionX":8,"regionY":48,"z":0,"color":"#FFFFFF00","label":"Halvor"},{"regionId":11061,"regionX":2,"regionY":46,"z":0,"color":"#FFFFFF00","label":"Netta"},{"regionId":11061,"regionX":2,"regionY":44,"z":0,"color":"#FF00FFFF","label":"Netta box SW"},{"regionId":11061,"regionX":5,"regionY":48,"z":0,"color":"#FF00FFFF","label":"Netta box NE"},{"regionId":11317,"regionX":15,"regionY":52,"z":0,"color":"#FFFFFF00","label":"Corwin"},{"regionId":11317,"regionX":8,"regionY":53,"z":0,"color":"#FFFFFF00","label":"Brenna"},{"regionId":11317,"regionX":14,"regionY":47,"z":0,"color":"#FFFFFF00","label":"Tarrant"},{"regionId":11317,"regionX":7,"regionY":47,"z":0,"color":"#FFFFFF00","label":"Maren"},{"regionId":11317,"regionX":5,"regionY":45,"z":0,"color":"#FF00FFFF","label":"Maren box SW"},{"regionId":11317,"regionX":9,"regionY":50,"z":0,"color":"#FF00FFFF","label":"Maren box NE"},{"regionId":11317,"regionX":34,"regionY":47,"z":0,"color":"#FFFFFF00","label":"Rowena"},{"regionId":11317,"regionX":40,"regionY":41,"z":0,"color":"#FFFFFF00","label":"Alric"},{"regionId":11317,"regionX":31,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Sigrun"},{"regionId":11317,"regionX":39,"regionY":46,"z":0,"color":"#FFFFFF00","label":"Edrick"},{"regionId":11317,"regionX":38,"regionY":44,"z":0,"color":"#FF00FFFF","label":"Edrick box SW"},{"regionId":11317,"regionX":39,"regionY":47,"z":0,"color":"#FF00FFFF","label":"Edrick box NE"},{"regionId":11317,"regionX":23,"regionY":49,"z":0,"color":"#FFFFFF00","label":"Thomasin"},{"regionId":11317,"regionX":27,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Gorden"},{"regionId":12338,"regionX":25,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Nettie"},{"regionId":12338,"regionX":23,"regionY":53,"z":0,"color":"#FFFFFF00","label":"Corbin"},{"regionId":12338,"regionX":20,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Wilda"},{"regionId":12338,"regionX":17,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Bertram"},{"regionId":12338,"regionX":29,"regionY":54,"z":0,"color":"#FFFFFF00","label":"Hessa"},{"regionId":12338,"regionX":33,"regionY":54,"z":0,"color":"#FFFFFF00","label":"Orrick"},{"regionId":12338,"regionX":36,"regionY":58,"z":0,"color":"#FFFFFF00","label":"Lark"},{"regionId":12338,"regionX":22,"regionY":60,"z":0,"color":"#FFFFFF00","label":"Mabb"},{"regionId":12338,"regionX":27,"regionY":51,"z":0,"color":"#FFFFFF00","label":"Rushen"},{"regionId":12338,"regionX":14,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Gorse"},{"regionId":12338,"regionX":31,"regionY":49,"z":0,"color":"#FFFFFF00","label":"Thistle"},{"regionId":12338,"regionX":30,"regionY":48,"z":0,"color":"#FF00FFFF","label":"Thistle box SW"},{"regionId":12338,"regionX":33,"regionY":50,"z":0,"color":"#FF00FFFF","label":"Thistle box NE"},{"regionId":12340,"regionX":45,"regionY":51,"z":0,"color":"#FFFFFF00","label":"Pell"},{"regionId":12340,"regionX":50,"regionY":47,"z":0,"color":"#FFFFFF00","label":"Sowerby"},{"regionId":12340,"regionX":44,"regionY":46,"z":0,"color":"#FFFFFF00","label":"Bryn"},{"regionId":11828,"regionX":20,"regionY":60,"z":0,"color":"#FFFFFF00","label":"Aymer"},{"regionId":11828,"regionX":24,"regionY":57,"z":0,"color":"#FFFFFF00","label":"Godric"},{"regionId":11828,"regionX":17,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Isolde"},{"regionId":11828,"regionX":22,"regionY":61,"z":0,"color":"#FFFFFF00","label":"Ranulf"},{"regionId":11828,"regionX":15,"regionY":56,"z":0,"color":"#FFFFFF00","label":"Editha"},{"regionId":11828,"regionX":28,"regionY":59,"z":0,"color":"#FFFFFF00","label":"Osbert"},{"regionId":11828,"regionX":18,"regionY":53,"z":0,"color":"#FFFFFF00","label":"Amice"},{"regionId":11828,"regionX":17,"regionY":51,"z":0,"color":"#FF00FFFF","label":"Amice box SW"},{"regionId":11828,"regionX":18,"regionY":54,"z":0,"color":"#FF00FFFF","label":"Amice box NE"},{"regionId":11828,"regionX":51,"regionY":55,"z":0,"color":"#FFFFFF00","label":"Thurstan"},{"regionId":11828,"regionX":52,"regionY":57,"z":0,"color":"#FFFFFF00","label":"Sybilla"},{"regionId":11828,"regionX":50,"regionY":53,"z":0,"color":"#FFFFFF00","label":"Gervase"},{"regionId":11828,"regionX":53,"regionY":54,"z":0,"color":"#FFFFFF00","label":"Adela"},{"regionId":11829,"regionX":13,"regionY":42,"z":0,"color":"#FFFFFF00","label":"Hamon"},{"regionId":11829,"regionX":21,"regionY":43,"z":0,"color":"#FFFFFF00","label":"Eudo"},{"regionId":12083,"regionX":48,"regionY":30,"z":0,"color":"#FFFFFF00","label":"Rowan"},{"regionId":12083,"regionX":53,"regionY":25,"z":0,"color":"#FFFFFF00","label":"Berengar"},{"regionId":11571,"regionX":53,"regionY":21,"z":0,"color":"#FFFFFF00","label":"Constance"},{"regionId":12850,"regionX":22,"regionY":30,"z":0,"color":"#FFFFFF00","label":"Tam"},{"regionId":12850,"regionX":29,"regionY":29,"z":0,"color":"#FFFFFF00","label":"Nell"},{"regionId":12850,"regionX":32,"regionY":34,"z":0,"color":"#FFFFFF00","label":"Roderick"},{"regionId":12850,"regionX":25,"regionY":39,"z":0,"color":"#FFFFFF00","label":"Bramwell"},{"regionId":12850,"regionX":31,"regionY":44,"z":0,"color":"#FFFFFF00","label":"Lisbeth"},{"regionId":12850,"regionX":33,"regionY":54,"z":0,"color":"#FFFFFF00","label":"Ordric"},{"regionId":12850,"regionX":18,"regionY":53,"z":0,"color":"#FFFFFF00","label":"Fenna"},{"regionId":12850,"regionX":9,"regionY":50,"z":0,"color":"#FFFFFF00","label":"Wat"},{"regionId":12850,"regionX":7,"regionY":48,"z":0,"color":"#FF00FFFF","label":"Wat box SW"},{"regionId":12850,"regionX":12,"regionY":52,"z":0,"color":"#FF00FFFF","label":"Wat box NE"},{"regionId":12850,"regionX":41,"regionY":26,"z":0,"color":"#FFFFFF00","label":"Gilda"},{"regionId":12594,"regionX":49,"regionY":23,"z":0,"color":"#FFFFFF00","label":"Symon"},{"regionId":12594,"regionX":43,"regionY":18,"z":0,"color":"#FFFFFF00","label":"Alys"},{"regionId":12594,"regionX":51,"regionY":52,"z":0,"color":"#FFFFFF00","label":"Peveril"},{"regionId":12595,"regionX":36,"regionY":2,"z":0,"color":"#FFFFFF00","label":"Hulda"},{"regionId":12595,"regionX":38,"regionY":2,"z":0,"color":"#FFFFFF00","label":"Doggett"},{"regionId":12854,"regionX":53,"regionY":22,"z":0,"color":"#FFFFFF00","label":"Aldric"},{"regionId":12854,"regionX":57,"regionY":20,"z":0,"color":"#FFFFFF00","label":"Bettany"},{"regionId":12854,"regionX":54,"regionY":29,"z":0,"color":"#FFFFFF00","label":"Cordell"},{"regionId":12854,"regionX":52,"regionY":24,"z":0,"color":"#FFFFFF00","label":"Rosalind"},{"regionId":12854,"regionX":29,"regionY":6,"z":0,"color":"#FFFFFF00","label":"Halvard"},{"regionId":12854,"regionX":24,"regionY":2,"z":0,"color":"#FFFFFF00","label":"Wenna"},{"regionId":12854,"regionX":16,"regionY":45,"z":0,"color":"#FFFFFF00","label":"Garrick"},{"regionId":13109,"regionX":6,"regionY":36,"z":0,"color":"#FFFFFF00","label":"Tobin"}]
```

## Suggested route

**This is the cheap order, not the risk order.** The two are different lists and both
are worth having: the reach table above is what to settle first if you only have half
an hour, and this is the shortest circuit if you are doing all 127. Where they
disagree, the reach table wins — it is the one sorted by how likely a tile is to be
wrong.

One circuit, nine stops, west to east:

1. **Ardougne** — cloak to the monastery (6), north to the farm (3), east to the
   Legends' Guild path (5). 14.
2. **Catherby** — Camelot teleport. Woods first (4), then the town (4), the beach
   (2) and the eastern shore (4). 14.
3. **Falador** — lodestone. **The church first (4)** — those are the four to settle
   before anything else in this file — then the park (7), north of the wall (2),
   the Crafting Guild (1), and the cabbage field on the way out. 16.
4. **Draynor** — lodestone. The village (11), then north to the manor grounds (3).
   14.
5. **Edgeville** — glory. Bank (8), the road east (6), the ditch approach (4). 18.
6. **Grand Exchange** — one stop, but a crowded one. 15.
7. **Lumbridge** — home teleport. The castle and town (9), then west of the road
   (3) and the swamp road (2). 14.
8. **Varrock** — lodestone, north to the church (4), the north gate (2), the north
   street (1), then out of the east gate (1). 8.
9. **Al Kharid** — lodestone. The toll road (5), the goat pen (6), the desert (3).
   14.
