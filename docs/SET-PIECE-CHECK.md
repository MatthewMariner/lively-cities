# Set-piece check

**Status: 97 figures to walk, none walked yet: 27 in Falador, 14 in Varrock, 12 in Draynor and 24 at
the water queues of Lumbridge, Al Kharid, Edgeville and Ardougne; the Grand Exchange's
fifteen townsfolk, re-staged into groups and routes on 2026-10-15; and, at the end, the
twenty in Ardougne's market square, added on 2026-12-05 and walked offline only.** This file says how the
tiles were checked before they were shipped, what that check cannot tell you, and
then lists every set-piece figure with its tile. Each commit that adds `add3` records
adds one entry per record in the same commit, and `SetPieceCheckTest` turns the build
red if it does not.

The set pieces are the small scenes the owner asked for on 2026-10-14, "little things
that make the city feel alive": water queues at a city's water source, an eternal
protest in Falador's square, couples strolling fixed routes through Falador and
Varrock, and a few Draynor figures who stand beside the village's quest rather than in
it. `NOTICE` item 14 is the licence-side disclosure; this file is the work order for
the person with a client open.

## How the tiles were checked offline

On 2026-10-14, before any record was written, every tile a figure stands on and every
tile of every route was checked against the **Skretzo shortest-path collision map**
(the `collision-map.zip` the Shortest Path plugin ships, master as of 2026-10-14)
read through the offline cache toolkit, with the placed objects and definitions taken
from OpenRS2 cache #2740 (oldschool live, build 241, 2026-10-14). Nothing in that
check touches the game client or a live service.

What the check does, per tile, with `ct walk x,y,plane`:

- it reports **STANDABLE** if at least one edge of the tile is open and **BLOCKED**
  if none is, so a figure is never placed on a tile the map says nothing can enter;
- it lists which edges are open and which carry a wall, so a figure is not placed in
  a corner that is open on one side only to the wrong room;
- for a **route**, `ct walk --path --loop` steps it exactly as the plugin does (each
  tick `x += signum(dx)`, `y += signum(dy)`, diagonal first) and reports the first
  step that is blocked, whether it is a wall edge, an object edge or the corner of a
  diagonal, together with the loop length, the furthest the walker gets from its
  first waypoint, and the "tight" steps where fewer than two tiles beside the walker
  are open, which is where a couple walking abreast would clip a wall;
- `ct locs` and `ct map` show what is placed around a spot (counters, stalls,
  benches, fences, doors), so a tile that is technically standable but is the
  doorway of a house, the inside of a stall or the middle of a flowerbed is caught by
  looking rather than by collision.

The rules that follow from it: no figure on a blocked tile; no two figures on one
tile; no figure on a route's path; nothing in a doorway; and every waypoint of a route
within 32 tiles of the record that walks it. Three of those are also held by the build,
against the shipped data: `SetPiecePlacementTest` fails if a set-piece record shares a
tile with any other record in the dataset, or if any record that is not itself a
stroller stands on a tile a route passes through (the engine's own step-by-step
expansion of the loop, not just its waypoints); `ShippedRouteLintTest` fails if a
waypoint is out of a walker's reach. Since 2026-10-15 `SetPiecePlacementTest` also fails
if a wanderer's box takes in a set piece's tile, and `ProtestPlacementTest` holds the
Falador protest to facing its statue and the Falador teleport spot to staying clear. The other two, blocked tiles and doorways, need
the collision map, which the build does not carry, so they rest on the `Walk:` line in
each entry and on whoever walks this list.

Each entry below carries the exact `ct walk` evidence for its own tile, so a walker
can see what the check saw.

## What the offline check cannot tell you

The map is a snapshot of one build. It says what the collision flags are; it does not
say what the world looks like. In particular it **cannot tell you**:

- whether a **door** is open or shut when you arrive. The map records doors as wall
  edges and treats some as open and some as closed, so a figure beside one can be
  standing in a doorway the check had no way to see;
- whether a **real NPC**, a shop table, a queue of players or a temporary object is
  standing on the tile. Collision covers the scenery the cache places, not what
  walks or spawns at runtime, and not anything a varbit or a quest state changes;
- whether the figure's **model clips** a neighbouring prop. A tile can be open and
  the person on it can still have an arm through a banner, a bucket in a wall or a
  hat in a canopy, because the check knows tiles and not meshes;
- whether it **faces something sensible**. Orientation is chosen from the map, and a
  figure that faces a wall, or away from the thing it is queueing for, is a visual
  judgement;
- whether it **reads right**: that a queue looks like a queue and a couple like a
  couple from a few tiles away, that a protest is legible, that nobody is floating
  because a tile sits on a slope or a bridge the check treated as flat ground;
- whether two figures standing on **adjacent tiles** look like a pair or like a
  collision, which is a thing about distance, not about walls.

All of those are what this file asks a human to look at. A tick here means "somebody
stood next to this and it was fine", and an unticked box with a note is a work item.

## How to walk it

For each entry below, go to the tile (the coordinates are `x, y, plane` in world
tiles) and check:

- the figure is standing on the ground, not inside a wall, counter, fence or water,
  and not floating;
- it is not in a doorway, on a staircase, or inside a real NPC;
- it faces the way the entry says, and that way makes sense;
- its pose and any prop it carries read as deliberate from a few tiles away;
- and, for a figure with a conversation part, that it speaks when the player is near
  and that its line follows the previous speaker's.

**Do not "fix" a figure by deleting it.** Move it a tile or two instead: deleting
moves the per-city counts, the echo and remark counts and the model and animation
pins, and they are all pinned.

## The format of an entry

Every entry has this shape, and `SetPieceCheckTest` reads it, so the shape is a
contract and not a style:

```
- [ ] **Name** — `x, y, plane` facing south
      uuid `add30001-1a2b-4c3d-8e4f-0123456789ab`
      Examine: "One dry sentence."
      Part: conversation `fal-protest`, lines 3, 9 and 15 of 30 (or: none)
      Walk: `ct walk 2965,3376,0` STANDABLE, open edges N E S W (2026-10-14)
```

- the bold name is the record's `name`; a scenery record has no name, so its bold
  label is a short description and the test checks the uuid instead;
- the tile and facing word (`north`, `south`, `east`, `west`: 1024, 0, 1536, 512, and
  the diagonals `north-east`, `north-west`, `south-east`, `south-west`: 1280, 768, 1792,
  256) have to be the record's;
- the uuid is how the record is found, and it has to be listed exactly once;
- `Examine:` quotes the record's `examineText`, with line wrapping collapsed;
- `Part:` names every line the record speaks, by conversation id, 1-based line number
  and the conversation's length (`lines 1 and 12 of 14`, `line 5 of 14`), or says
  `none`, and has to match the data exactly;
- `Walk:` is the offline evidence for that tile, pasted from `ct walk`, and the tile it
  names has to be the record's own;
- anything after `Walk:` (`Look:`, `Route:`) is for the person walking and is not
  checked.

## The figures

### Falador: the queue at the Waterpump (region 11828)

The Waterpump (object 24004) is a 2x2 at `2947..2948, 3382..3383`, beside the west
bank. The queue runs east from its east side along `y = 3382`, the line FACTS lists as
its east queue line, everyone facing west at the pump. Hodge, at the front, works the
handle (`HumanPumpSink`) and carries nothing, because the real pumper carries nothing
(the plugin draws raw models and hides no hand items, so a bucket would stay in his
hands rather than vanish); the five behind him each carry a bucket, model 543 in
the right hand or 17371 in the left. Two children play beside the line, one either side
of it, on the small-humanoid rig. They talk in `fal-pump-queue`, fourteen lines, one
every 10 ticks. Look for: everyone facing the pump, the buckets hanging at the hand
rather than floating or buried in a leg, and the children clear of the line.

Complaints: `waterQueue` on `fal-pump-queue`, object 24004, footprint `2947, 3382, 0` to
`2948, 3383, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the pump and Hodge,
at the front, grumbles, then Margery behind him three ticks later.

- [ ] **Hodge** — `2949, 3382, 0` facing west
      uuid `add30001-a21b-45cb-9fe6-5a0076089afe`
      Examine: "First in the queue, and so, by a rule nobody wrote down, the one who pumps."
      Part: conversation `fal-pump-queue`, lines 3 and 13 of 14
      Walk: `ct walk 2949,3382,0` STANDABLE open=NES- walls=---- (2026-10-14)
      Look: kit-built, idle `HumanPumpSink`

- [ ] **Margery** — `2950, 3382, 0` facing west
      uuid `add30002-50ea-4a84-82e8-77d2828c33f5`
      Examine: "She has brought two buckets' worth of patience and one bucket."
      Part: conversation `fal-pump-queue`, lines 2 and 12 of 14
      Walk: `ct walk 2950,3382,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`

- [ ] **Walter** — `2951, 3382, 0` facing west
      uuid `add30003-11da-46d1-a8ba-ff9ce9ebf316`
      Examine: "Counting the people ahead of him for the third time, and getting a different answer."
      Part: conversation `fal-pump-queue`, lines 7 and 9 of 14
      Walk: `ct walk 2951,3382,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `Think`

- [ ] **Cecily** — `2952, 3382, 0` facing west
      uuid `add30004-4e6d-49ec-9470-7eee907b224e`
      Examine: "She keeps glancing at the pump, as though it might notice and hurry up."
      Part: conversation `fal-pump-queue`, line 5 of 14
      Walk: `ct walk 2952,3382,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`
      **Bucket moved 2026-10-15.** It was the right-hand bucket `543`, and `NervousIdle`
      brings the right hand to the mouth, so it sat in front of the face; now the
      left-hand bucket `17371`. **What to look for:** the bucket at the left hand
      through the whole idle, clear of the face.

- [ ] **Piers** — `2953, 3382, 0` facing west
      uuid `add30005-80ca-485a-bb57-af2a9fff5c01`
      Examine: "He has a theory about the pump and is waiting for somebody to ask."
      Part: conversation `fal-pump-queue`, lines 4 and 6 of 14
      Walk: `ct walk 2953,3382,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `HumanSmugIdle`

- [ ] **Avice** — `2954, 3382, 0` facing west
      uuid `add30006-9568-47fb-993c-1936ca32d245`
      Examine: "She is keeping a place in the queue for her mother, who is at home."
      Part: conversation `fal-pump-queue`, lines 8 and 10 of 14
      Walk: `ct walk 2954,3382,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the right hand, idle `SuzieIdle`

- [ ] **Tibb** — `2951, 3383, 0` facing south
      uuid `add30007-9171-4cd9-b61a-898b4f258dab`
      Examine: "He has asked how long it will be, and will ask again shortly."
      Part: conversation `fal-pump-queue`, lines 1 and 14 of 14
      Walk: `ct walk 2951,3383,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, idle `ChildPlay1`

- [ ] **Emmot** — `2953, 3381, 0` facing north
      uuid `add30008-516b-4c60-aa45-f3d8d59479ab`
      Examine: "Using the wait to practise jumping, with the queue as an audience."
      Part: conversation `fal-pump-queue`, line 11 of 14
      Walk: `ct walk 2953,3381,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, idle `ChildStarJump`

### Falador: the protest round the statue (region 11828)

**Moved 2026-10-15, after the first walk in game.** The owner teleported in, liked it, and
asked for the protest to come "down towards the main square a bit". It used to stand on
`2963..2968, 3375..3379`, south of the Statue of Saradomin (`2965, 3381`), on and around
the tile the Falador teleport puts you on. It now stands in a ring round the statue,
chanting at it: five on the tiles touching the statue on its west, north and east
sides, two more and the flagpole in a rank behind the north side, one on each diagonal
south-west and south-east of it, and one on each side of the teleport spot. The south
is left open. Nothing stands on `2964..2966, 3377..3379`, where the teleport lands you
(at about `2965, 3378`), so you arrive in the mouth of the horseshoe with the crowd in
front of you and on both sides. Every protester faces the statue, to the nearest eighth
of a turn, which is why this section uses the diagonal facings as well (`south-west`
256, `north-west` 768, `north-east` 1280, `south-east` 1792).

```
          2963  2964  2965  2966  2967
   3383     .   Old   flag  Bene    .
   3382     .   Feli  Ivo   Wymo    .
   3381     .   Osmu  STAT  Lamb    .
   3380   Clem    .     .     .   Mabe
   3379     .    [  teleport  ]     .
   3378   Rohe   [    gap     ]   Wari
   3377     .    [            ]     .
   3376              cannon 2966..2968, 3374..3376
```

Every protester is dressed as one of the game's own protesters through
`npcAppearanceId`, placard and all: the Kourend Protesters 10897, 10901, 10902, 10906,
11004, 11007, 11008 and 11011 (10902 and 11011 twice each), and an old ghost dressed as
NPC 2987, who stands in the back rank. The idles mix `ProtesterReady` (the Kourend
protesters' own stand), `ProtestReady`, `CheerLoop` and `AngryLoop`. They speak
`fal-protest`: the 31 lines the owner approved, unedited and in that order, one every 8
ticks, dealt round-robin across the eleven. Nobody's lines moved with them.

**Redemption.** Four of them, one at each diagonal of the ring, carry
`"overheadPrayer": "Redemption"`: Felice (north-west, front rank), Benedict
(north-east, back rank), Rohese (the south-west flank) and Warin (the south-east flank).
The icon is the game's own Redemption headicon, the heart, drawn above the head where a
player's prayer icon goes, with any overhead line they say lifted above it.

**The cannon turns.** It carries `"animationCycle"` with the eight multicannon turns in
compass order, `McannonNTurn` through `McannonNwTurn`, so it turns a full circle without
stopping and pauses briefly at each eighth, as the game's own cannon does. It moved
too, from `2966, 3372` to `2967, 3375`, the edge of the crowd south-east of the teleport
spot.

**Who moved to make room.** Three park figures were in the way, and each moved the
shortest distance that kept it where it made sense. Amice, who paces the flowerbed,
now paces its west side (`2961..2962, 3379..3382`) instead of the strip between the
statue and the crowd, and her entry in `docs/CITY-LIVERY-CHECK.md` says so. Dunstan's
box lost its two southern rows (`2963..2970, 3384..3387`) and he starts a tile north,
on `2967, 3384`, which `docs/CITY-TOP-UP-CHECK.md` records. And Sir Wendes, an upstream
record, keeps his tile, but his box lost the same two rows (`2962..2970, 3384..3390`) so
that his walk no longer goes through the crowd; `NOTICE` item 16 discloses it. No box
now overlaps a protester, the statue, the teleport gap or the cannon.

Look for: every face turned to the statue; the placards held, not through a head; the
four hearts, one on each corner of the ring, and the lines above them rather than on
them; the cannon turning steadily round, with no snap between one turn and the next;
and the teleport spot clear, so you land beside the crowd and not inside it.

- [ ] **Ivo** — `2965, 3382, 0` facing south
      uuid `add30009-4fdc-4b8e-a836-8fd53f9e9aad`
      Examine: "He started the chant and has since lost control of it."
      Part: conversation `fal-protest`, lines 1, 12 and 23 of 31
      Walk: `ct walk 2965,3382,0` STANDABLE open=NE-W walls=---- (2026-10-15)
      Look: front and centre on the statue's north side, its back to the park.
      Dressed as NPC 10897 (Protester), placard 42324 in the right hand, idle
      `ProtesterReady`. The closed south edge is the statue.

- [ ] **Rohese** — `2963, 3378, 0` facing north-east
      uuid `add30010-8f91-45a4-aa43-b80b348a0f3c`
      Examine: "She keeps the list of demands, which has grown since breakfast."
      Part: conversation `fal-protest`, lines 2, 13 and 24 of 31
      Walk: `ct walk 2963,3378,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: the south-west flank, two tiles west of the teleport spot. Dressed as NPC
      10902 (Protester), placard 42324 in the right hand, idle `ProtestReady`.
      **Redemption** overhead: a heart above her head.

- [ ] **Osmund** — `2964, 3381, 0` facing east
      uuid `add30011-44d0-4c6d-9260-fbb5a3688868`
      Examine: "He is not sure what his sign says, but he agrees with it."
      Part: conversation `fal-protest`, lines 3, 14 and 25 of 31
      Walk: `ct walk 2964,3381,0` STANDABLE open=N-SW walls=---- (2026-10-15)
      Look: against the statue's west side. Dressed as NPC 10901 (Protester), placard
      42324 in the right hand, idle `ProtesterReady`. The closed east edge is the statue.

- [ ] **Lambert** — `2966, 3381, 0` facing west
      uuid `add30012-2131-4d9e-acba-25861f4a964a`
      Examine: "His sign has been corrected twice and is still wrong."
      Part: conversation `fal-protest`, lines 7, 18 and 29 of 31
      Walk: `ct walk 2966,3381,0` STANDABLE open=NES- walls=---- (2026-10-15)
      Look: against the statue's east side. Dressed as NPC 11011 (Protester), placard
      42324 in the right hand, idle `ProtesterReady`. The closed west edge is the statue.

- [ ] **Felice** — `2964, 3382, 0` facing south-east
      uuid `add30013-4781-4a43-be75-4f9953524ff2`
      Examine: "She came for the cheering and has stayed for the cheering."
      Part: conversation `fal-protest`, lines 4, 15 and 26 of 31
      Walk: `ct walk 2964,3382,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: the statue's north-west corner. Dressed as NPC 10902 (Protester), placard
      42324 in the right hand, idle `CheerLoop`; the placard held, and not floating while
      the arms move. **Redemption** overhead: a heart that stays over her head while she
      cheers.

- [ ] **Warin** — `2967, 3378, 0` facing north-west
      uuid `add30014-cf12-4358-971e-8237d4984270`
      Examine: "He has been on this protest longer than he has been on anything."
      Part: conversation `fal-protest`, lines 5, 16 and 27 of 31
      Walk: `ct walk 2967,3378,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: the south-east flank, two tiles east of the teleport spot, with the cannon
      behind him. Dressed as NPC 10906 (Protester), placard 42324 in the right hand, idle
      `ProtesterReady`. **Redemption** overhead: a heart above his head.

- [ ] **Wymond** — `2966, 3382, 0` facing south-west
      uuid `add30015-b52d-4400-91e4-88313575959c`
      Examine: "Furious, in a general way, about several things at once."
      Part: conversation `fal-protest`, lines 6, 17 and 28 of 31
      Walk: `ct walk 2966,3382,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: the statue's north-east corner. Dressed as NPC 11011 (Protester), placard
      42324 in the right hand, idle `AngryLoop`; the placard held, and not floating while
      the arms move.

- [ ] **Clement** — `2963, 3380, 0` facing north-east
      uuid `add30016-ae28-4b9f-a461-9c14227f9ea2`
      Examine: "He brought his own sign and his own grievance, and keeps them apart."
      Part: conversation `fal-protest`, lines 8, 19 and 30 of 31
      Walk: `ct walk 2963,3380,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: south-west of the statue, between Osmund and Rohese. Dressed as NPC 11004
      (Protester), placard 42324 in the right hand, idle `ProtesterReady`.

- [ ] **Old protester** — `2964, 3383, 0` facing south-east
      uuid `add30017-ba40-4378-9821-ee5b3f2792b7`
      Examine: "He joined the protest some centuries ago and sees no reason to leave now."
      Part: conversation `fal-protest`, lines 9, 20 and 31 of 31
      Walk: `ct walk 2964,3383,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: in the back rank, west of the flagpole, looking over Felice's shoulder.
      Dressed as NPC 2987 (the Port Phasmatys ghost protester), placard 5399, idle
      `ProtestReady`.

- [ ] **Benedict** — `2966, 3383, 0` facing south-west
      uuid `add30018-abf5-4d19-ad7f-ed3addbdc357`
      Examine: "He holds his sign at the angle that makes it hardest to read."
      Part: conversation `fal-protest`, lines 10 and 21 of 31
      Walk: `ct walk 2966,3383,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: in the back rank, east of the flagpole. Dressed as NPC 11007 (Protester),
      placard 42324 in the right hand, idle `ProtestReady`. **Redemption** overhead: a
      heart above his head, behind Wymond's.

- [ ] **Mabel** — `2967, 3380, 0` facing north-west
      uuid `add30019-0fd6-474e-9c13-52223db83013`
      Examine: "She is here every day, for reasons that change by the hour."
      Part: conversation `fal-protest`, lines 11 and 22 of 31
      Walk: `ct walk 2967,3380,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: south-east of the statue, between Lambert and Warin. Dressed as NPC 11008
      (Protester), placard 42324 in the right hand, idle `ProtesterReady`.

- [ ] **Dwarf multicannon** — `2967, 3375, 0` facing east
      uuid `add30020-af63-42d0-8657-9be149b21828`
      Examine: "A dwarf multicannon, brought along as an example of the problem."
      Part: none
      Walk: `ct walk 2967,3375,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: model 2328, turning: `animationCycle` is the eight turns from `McannonNTurn`
      to `McannonNwTurn` in compass order. Facing east is where its first turn is
      measured from; it does not stay there.

- [ ] **Asgarnia flagpole** — `2965, 3383, 0` facing south
      uuid `add30021-bec5-4507-8684-27b69741f898`
      Examine: "The flag of Asgarnia, raised over the protest by somebody whose side it is on."
      Part: none
      Walk: `ct walk 2965,3383,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: model 2281, in the back rank directly behind Ivo, so from the teleport spot
      it flies over the statue.

The multicannon is a 3x3 object drawn centred on its tile, so it covers
`2966..2968, 3374..3376`, the soil and grass south-east of the teleport spot. All nine
tiles are standable and open on all four sides (`ct walk`, 2026-10-15). None is a
protester's, a route's or the teleport gap's, the nearest protester (Warin) is two rows
north of its top edge, and the house wall on the east side of `x = 2969` is a tile
beyond its east edge, which leaves room for the barrel as it turns (the model reaches
176 units, about 1.4 tiles, from its centre along either axis, and the wall is 2.5 tiles
from it). The west loop passes three tiles west of it, at `x = 2963`.

Both Falador loops were stepped again after the move, with the crowd, the cannon and the
moved boxes as avoid boxes (`ct walk --path --loop`, 2026-10-15): `fal-square-park`
with `--avoid 2961,3374,2969,3390` PASS, 102 steps, and `fal-square-west` with `--avoid
2961,3377,2970,3390 --avoid 2966,3374,2968,3376` PASS, 89 steps, and neither enters an
avoid box. The control, an avoid box on the west
loop's own step at `2962,3375`, is reported.

### Falador: couples on two loops (region 11828)

Two `routes` in `11828.json`, each a closed loop that a pair walks side by side, one
on lane -1 and one on lane +1. Both were stepped as authored, exactly as the plugin
steps them, with `ct walk --path --loop` on 2026-10-14:

- `fal-square-park`: `2985,3371 2973,3378 2981,3378 2993,3371 2995,3374 3004,3376
  3004,3379 (pause 5) 3000,3379 2998,3377 2995,3368 3010,3362 2999,3363`, from the
  square's east edge into the park, along its south side to clear ground at the east end of
  the lawn, where the couples stand for five ticks, and back out through the park's gap
  and round the south side. `PASS total steps=102 maxChebyshevFromStart(path)=25
  tightSteps=5`; the tight steps are the park gap (`2994,3372`, `2995,3373` and
  `2995,3374` going in, `2995,3374` and `2995,3373` coming out) and the corner at
  `2996,3367`. Two couples walk it half a lap apart (phases 0 and 53 of a 107-tick lap).
  **Re-routed 2026-10-15.** It crossed the park's flowerbeds (`3000,3377`, `3001,3377`,
  `3005,3379`, `3006,3380`) on both legs and stopped for five ticks standing in one
  (`3006,3380`). Now out along `y = 3376`, which carries only ground decoration, up
  `x = 3004` to a stop on clear ground at `3004,3379`, and back along `y = 3379` and the
  diagonal through `2999,3378`; every tile of the lap was checked against `ct locs` for
  walkable named scenery (flowerbeds, flowers, mole hills, ferns) and none is on it.
  (The old text called the stop "round past the east bank's north door"; there is no
  door or bank within ten tiles of it.)
- `fal-square-west`: `2955,3379 2953,3379 2942,3375 2939,3386 2939,3360 2949,3357
  2951,3358 2960,3364 2963,3374 2956,3380`, from the square up and down the west street,
  east along the south wall and back up the alley to the square's south arm. `PASS
  total steps=89 maxChebyshevFromStart(path)=22 tightSteps=13`; the alley from
  `2951,3358` to `2960,3364` is one tile wide at `2955,3362`, so the pair close up there.
  One couple walks it.

Each couple talks in its own conversation, one line every 13, 17 or 15 ticks, so that
no two of them speak on the same ticks: `fal-stroll-park` (Gilbert and Hawise, every 13),
`fal-stroll-bank` (Reynold and Matilda, every 17) and `fal-stroll-west` (Elias and
Sabine, every 15). Look for: the two walking abreast rather than through each other,
nobody cutting a wall corner in the park gap or the alley, and the lines arriving while
they are still in earshot.

- [ ] **Gilbert** — `2993, 3371, 0` facing north
      uuid `add30022-e82a-4293-a063-b27e923a86b5`
      Examine: "He suggested the long way round and is now committed to it."
      Part: conversation `fal-stroll-park`, lines 1, 3 and 5 of 5
      Walk: `ct walk 2993,3371,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `fal-square-park`, phase 0, lane -1 (left); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Hawise** — `2995, 3374, 0` facing north
      uuid `add30023-42fc-48ce-a0f2-be43157bd0c7`
      Examine: "She is walking at his pace, which is to say slightly ahead of him."
      Part: conversation `fal-stroll-park`, lines 2 and 4 of 5
      Walk: `ct walk 2995,3374,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `fal-square-park`, phase 0, lane 1 (right); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Reynold** — `2998, 3377, 0` facing west
      uuid `add30024-fe87-4fa2-ac5c-ded07e84c800`
      Examine: "He is fairly sure he locked the door, and is walking it off."
      Part: conversation `fal-stroll-bank`, lines 2, 4 and 6 of 6
      Walk: `ct walk 2998,3377,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `fal-square-park`, phase 53, lane -1 (left); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`
      **Re-dressed 2026-10-15.** He wore head `6086` with its white headwrap, the Al
      Kharid market seller's whole kit. Now a bare head, `214` with the jaw `247`,
      everything else kept. **What to look for:** no headwrap, and dark hair.

- [ ] **Matilda** — `2995, 3368, 0` facing south
      uuid `add30025-daee-4ece-b9c3-23c4ecb312cf`
      Examine: "She has asked about the door, and will ask again at the bank."
      Part: conversation `fal-stroll-bank`, lines 1, 3 and 5 of 6
      Walk: `ct walk 2995,3368,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `fal-square-park`, phase 53, lane 1 (right); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Elias** — `2953, 3379, 0` facing west
      uuid `add30026-760d-4da5-9713-f5f138a161eb`
      Examine: "He walks this way every day and still reads every sign on it."
      Part: conversation `fal-stroll-west`, lines 2 and 4 of 5
      Walk: `ct walk 2953,3379,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `fal-square-west`, phase 0, lane -1 (left); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`
      **Re-dressed 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under head `217`, jaw
      `246` and Nicholson's hat, with his green tunic and dark trousers kept, the
      sleeves in the tunic's green and brown hair. **What to look for:** a man's face
      under the hat.

- [ ] **Sabine** — `2960, 3364, 0` facing north
      uuid `add30027-795f-4204-9261-f11059bdc4f5`
      Examine: "She likes the route for the protest, and the protest for the spelling."
      Part: conversation `fal-stroll-west`, lines 1, 3 and 5 of 5
      Walk: `ct walk 2960,3364,0` STANDABLE open=NE-W walls=---- (2026-10-14)
      Route: `fal-square-west`, phase 0, lane 1 (right); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

### Varrock: the queue at the square fountain (region 12853)

The square's fountain (object 7143) is four 2x2 corner pieces at `3210..3211, 3426..3427`,
`3214..3215, 3426..3427`, `3210..3211, 3430..3431` and `3214..3215, 3430..3431`, with a
standable plus-shaped walkway between them. The queue stands at the south-west piece and
runs south along `x = 3210` from `3210, 3425` (the tile touching the piece, whose north edge
is the fountain) down to `3210, 3420`, six adults facing north at the water: FACTS section A
lists exactly this line (`3210,3425 .. 3210,3419`, room 14/14) and it is trimmed here to six
tiles. The other three pieces were ruled out for the neighbours: the south-east piece's line
runs east along `y = 3427`, which the bank loop `var-square-bank` crosses at `3218..3219`; the
two north pieces' lines run up the north road, where the palace-road loop climbs.

What the line has to avoid, and does: Emme (the scripted H.A.M. protester, `3209, 3425`) is
beside the front of the line, not in it; the pigeon prop (`3212, 3426`) is in the walkway beside the piece, two
columns east of the line; the rat (`3214, 3420`) and Nightfire the cat (`3215, 3419`) are four
and five tiles east of the line and the cat is who the queue talks about; neither
loop passes within two tiles of the line (the bank loop's nearest tile is `3218, 3423`, eight
columns east, and the palace road stays at `y >= 3429`); and the
Silver merchant's wander box (`3207..3209, 3425..3433`) stops one column short of it. Each
adult carries a bucket, 543 in the right hand or 17371 in the left, as in Falador's queue,
and they have different idles: `HumanIdle`, `SuzieIdle`, `Think`, `NervousIdle`,
`HumanSmugIdle`. Two children play beside the line on the small-humanoid rig, one on each
side of it (`ChildPlay2` and `ChildStarJump`, the two rigs Oliver and Emmot use). They
talk in `var-fountain-queue`, fourteen lines, one every 10 ticks. Look for: everyone facing
north at the fountain and not at the cat, the buckets hanging at the hand, the line not
fighting the pigeon or Emme for the same square of ground, and the children clear of it.

Complaints: `waterQueue` on `var-fountain-queue`, object 7143, footprint `3210, 3426, 0` to
`3211, 3427, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the south-west piece
and Odo, at the front, grumbles, then Edith three ticks later; at the other three pieces
nobody does.

- [ ] **Odo** — `3210, 3425, 0` facing north
      uuid `add30028-54fa-4bab-9d9e-d871eaca8d62`
      Examine: "He reached the front an hour ago and is in no hurry to use it."
      Part: conversation `var-fountain-queue`, line 2 of 14
      Walk: `ct walk 3210,3425,0` STANDABLE open=-ESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`
      **Re-dressed 2026-10-15.** He wore Sefton's kit, a man's body under the female
      hair-and-head kit `391`. Now Nicholson's, the same body under head `217`, jaw
      `246` and Nicholson's hat, with his blue tunic and brown trousers kept, blue
      cuffs and grey hair; the bucket stays in his right hand, which `HumanIdle` keeps
      down. **What to look for:** a man's face under the hat.

- [ ] **Edith** — `3210, 3424, 0` facing north
      uuid `add30029-a63c-4301-a8c3-dc2448b1b416`
      Examine: "She asked three people which queue this was and was given three answers."
      Part: conversation `var-fountain-queue`, line 1 of 14
      Walk: `ct walk 3210,3424,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `SuzieIdle`

- [ ] **Berenger** — `3210, 3423, 0` facing north
      uuid `add30030-0900-482b-b3b0-803f06056a7b`
      Examine: "He brings up the palace whenever water comes up, and sometimes when it does not."
      Part: conversation `var-fountain-queue`, lines 3 and 5 of 14
      Walk: `ct walk 3210,3423,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `Think`
      **Re-dressed 2026-10-15.** He wore Andre's kit, a man's body under the female
      hair-and-head kit `391`, and the right-hand bucket `543`, which `Think` swung over
      his head. Now Charlie's kit (head `217`, jaw `246`) with his palette kept, and the
      left-hand bucket `17371`. **What to look for:** a man's face, and the bucket
      staying at his left hand while he scratches his head.

- [ ] **Hilda** — `3210, 3422, 0` facing north
      uuid `add30031-9064-4367-86b8-46400effe0fe`
      Examine: "Her bucket is the only thing in the queue that has been told to wait quietly."
      Part: conversation `var-fountain-queue`, lines 4, 10 and 12 of 14
      Walk: `ct walk 3210,3422,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`
      **Hair recoloured 2026-10-15.** It was `12876`, which decodes to a pale lime
      (hue 12, saturation 4, lightness 76). Now `8638`, a pale blond (hue 8,
      saturation 3, lightness 62). **What to look for:** blond hair.

- [ ] **Colm** — `3210, 3421, 0` facing north
      uuid `add30032-9879-42cf-ab4d-df9ffc7cd9bc`
      Examine: "He suspects the cat on the crates of keeping a tally."
      Part: conversation `var-fountain-queue`, lines 6, 8 and 14 of 14
      Walk: `ct walk 3210,3421,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the right hand, idle `HumanSmugIdle`

- [ ] **Wystan** — `3210, 3420, 0` facing north
      uuid `add30033-37e5-46c1-9ba8-f7dc2a3c1045`
      Examine: "Last in line, and already explaining why it was not his fault."
      Part: conversation `var-fountain-queue`, lines 7 and 13 of 14
      Walk: `ct walk 3210,3420,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, a bucket in the left hand, idle `HumanIdle`
      **Re-dressed 2026-10-15.** He wore head `6086` with its white headwrap, the Al
      Kharid market seller's whole kit. Now a bare head, `217` with the bearded jaw
      `249`, everything else kept. **What to look for:** no headwrap, and dark hair.

- [ ] **Pip** — `3211, 3423, 0` facing west
      uuid `add30034-d997-4ae3-a7eb-526b306e73be`
      Examine: "He has been told to stand still and is reading the instruction generously."
      Part: conversation `var-fountain-queue`, line 9 of 14
      Walk: `ct walk 3211,3423,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, idle `ChildPlay2`

- [ ] **Tamsin** — `3209, 3421, 0` facing north
      uuid `add30035-5a5d-4683-85da-3d9135c13edb`
      Examine: "She is practising for the moment the queue finally moves."
      Part: conversation `var-fountain-queue`, line 11 of 14
      Walk: `ct walk 3209,3421,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: kit-built, idle `ChildStarJump`
      **Hair recoloured 2026-10-15.** It was `14908`, which decodes to a lime green
      (hue 14, saturation 4, lightness 60). Now `8892`, a golden blond (hue 8,
      saturation 5, lightness 60). **What to look for:** blond hair.

### Varrock: couples on two loops (region 12853)

Two `routes` in `12853.json`, each a closed loop that a pair walks side by side, one on lane
-1 and one on lane +1, stepped as authored with `ct walk --path --loop` on 2026-10-14:

- `var-palace-road`: `3205,3439 3211,3437 3212,3456 (pause 5) 3213,3438 3200,3429
  3183,3431 3194,3431 3200,3438 3204,3439`, from the corner west of the square's north end up the palace
  approach and back, then west along the main road to the west bank's door and home. The approach
  between the two garden fences is two tiles wide, so the loop walks up `x = 3212` and back down
  `x = 3213`, one lane each way, and the couple takes the pause at the gate. `PASS total steps=96
  maxChebyshevFromStart(path)=22 tightSteps=34`; 24 of those 34 are the approach itself
  (geometry, not a routing flaw) and the rest are corners at the square's north-west and the west road. One couple walks it.
  **Straightened 2026-10-15.** It used to open with a waypoint at `3205,3440`, so the leg
  closing the loop stepped north-east into that tile (walls on its north and east edges, no
  free side tile) and straight back south: a 135 degree turn into a dead corner at the
  seam, which is where both figures start. It now runs straight along `y = 3439`.
- `var-square-bank`: `3233,3430 3220,3430 3216,3433 3218,3423 3218,3426 3250,3429 3253,3422
  (pause 4) 3253,3426 3249,3430`, from the road east of the square through it, past the fountain's east side, east along `y = 3426..3429` to the east bank's door and back along `y = 3430`. `PASS total steps=93
  maxChebyshevFromStart(path)=20 tightSteps=13`: five at the bank's doorway (`3253, 3423 .. 3426`),
  the pinch at `3219, 3427`, and seven on the return row where `y = 3431` is blocked (`3221`,
  `3222`, `3226`, `3227`, `3243`, `3244` and `3249`). Two couples walk it half a lap apart (phases 0 and 48 of a
  97-tick lap).
  **Return leg moved a row 2026-10-15.** It ran back west along `y = 3429`, the row the
  outward leg runs east along, so the two couples passed through each other twice a lap
  (Hamo on Cicely, Beatrix on Rafe) on the busiest street in the square. The street is
  three rows wide; the way back is now `y = 3430`, and
  `SetPiecePlacementTest.twoCouplesOnOneRouteNeverShareATileOrTradeTiles` holds it so.

Anchors: a stroller's `worldLocation` has to be within 32 tiles of every waypoint of its
route. The palace road's are waypoints; the bank loop spans `3216..3253`, so only a tile in
`3221..3248` is in reach of both ends, and its four figures are anchored on its own straight along
`y = 3429` (all four are tiles of its outward leg, none a waypoint any more). The anchor is only where the
record starts being counted; the figure is drawn wherever its phase puts it.

The three couples talk in their own conversations, one line every 15, 13 or 17 ticks so that
no two speak on the same ticks: `var-stroll-palace` (Ansel and Linnet, every 15),
`var-stroll-bank` (Hamo and Beatrix, every 13) and `var-stroll-fountain` (Rafe and
Cicely, every 17, who talk about the queue they are passing). Look for: the palace couple climbing and descending the approach
on separate lanes and pausing at the gate, the bank couples half a lap apart, nobody cutting a corner
at the bank door, and the wanderers (Ambatu, Elara, Rufus) who share these streets crossing the
couples without a fuss.

- [ ] **Ansel** — `3200, 3429, 0` facing west
      uuid `add30036-52c3-48e7-a855-71327bbfcaf1`
      Examine: "He is walking to the palace to be waved at, and has his doubts."
      Part: conversation `var-stroll-palace`, lines 2 and 4 of 5
      Walk: `ct walk 3200,3429,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-palace-road`, phase 0, lane -1 (left); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Linnet** — `3200, 3438, 0` facing east
      uuid `add30037-1e06-45aa-bd25-710cee947b56`
      Examine: "She counts any twitch of the palace guard as a wave."
      Part: conversation `var-stroll-palace`, lines 1, 3 and 5 of 5
      Walk: `ct walk 3200,3438,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-palace-road`, phase 0, lane 1 (right); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Hamo** — `3233, 3429, 0` facing west
      uuid `add30038-4c35-4375-958e-21c5c5f21be8`
      Examine: "He likes the bank for the hush, a view the bank would dispute."
      Part: conversation `var-stroll-bank`, lines 2, 4 and 6 of 6
      Walk: `ct walk 3233,3429,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-square-bank`, phase 0, lane -1 (left); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Beatrix** — `3235, 3429, 0` facing west
      uuid `add30039-8a5f-4eb1-a81c-1a8930f4a820`
      Examine: "She is a step ahead of him so that she is right on arrival."
      Part: conversation `var-stroll-bank`, lines 1, 3 and 5 of 6
      Walk: `ct walk 3235,3429,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-square-bank`, phase 0, lane 1 (right); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Rafe** — `3237, 3429, 0` facing west
      uuid `add30040-cd49-454e-910a-d9c20dcb2ea2`
      Examine: "He remembered that there was a thing and is walking as if that were it."
      Part: conversation `var-stroll-fountain`, lines 2, 4 and 6 of 6
      Walk: `ct walk 3237,3429,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-square-bank`, phase 48, lane -1 (left); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Cicely** — `3239, 3429, 0` facing west
      uuid `add30041-3a46-4cb7-826b-e7dcea28a019`
      Examine: "She is composing a list in her head, and he is on it."
      Part: conversation `var-stroll-fountain`, lines 1, 3 and 5 of 6
      Walk: `ct walk 3239,3429,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Route: `var-square-bank`, phase 48, lane 1 (right); this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

### Draynor: beside the quests, not in them (regions 12338 and 12340)

Twelve figures who stand next to Draynor's quests rather than in them. None of them is a
copy of a quest character: Morgan, Aggie, Ned, Count Draynor, Veronica, Professor
Oddenstein, Leela, Joe, Lady Keli, the Wise Old Man and Spria are on the deny list in
`AuthoredRecordsTest`, and every figure here is kit-built from a shipped one-headed kit
with a palette of its own. Nobody walks, so there is no route to keep clear. The places
come from FACTS section D (each house identified by its quest scenery, since NPC spawns
are not in the cache) and every tile was checked with `ct walk` and looked at with
`ct locs` on 2026-10-15.

Two of the places the brief suggested are not used, and why. Morgan's door (`3098, 3271`)
is in region 12339, which ships no file and which no city claims, so a figure there
would be one the Draynor checkbox could not switch off; Wymar selling garlic, Agnes
buying it and Ralf whittling stakes stand instead
at the north edge of 12338 (`y 3263`), on the lane up to his house, on its last row, one
tile short of the region line (`y 3264` is 12339). Draynor has no water source with room for a seven-tile line (FACTS
section A), so there is no queue here. The jail is not used either: the market gossip
talks about it from the market.

**The manor gate** (region 12340). The gate is the open two-tile gap at `x 3109..3110` in
the fence along `y 3330/3331`, flanked by two lanterns. The game marks the start of Ernest
the Chicken at `3110, 3330`, so Veronica can be standing in the gap; the four figures keep
two tiles clear of it on either side. Ebba leads a ghost tour that ends at the gate: she
stands with her back to the fence east of the gap and waves her two customers on
(`WaveLoop`, the one animation name this batch adds), and Godwin and Joan stand facing her
and the manor. Hob, a farmer with a sack, faces them from the west side of the gap. They
talk in `dra-manor-gate`, twelve lines, one every 12 ticks. Look for: the gap left clear,
nobody in the fence, and Ebba's wave reading as "this way" rather than "goodbye".

- [ ] **Ebba** — `3113, 3330, 0` facing south
      uuid `add30042-ea68-4e31-a98b-93146746e42c`
      Examine: "She has led this tour to the gate a hundred times and through it never."
      Part: conversation `dra-manor-gate`, lines 1, 3, 7, 10 and 12 of 12
      Walk: `ct walk 3113,3330,0` STANDABLE open=--SW walls=NE-- (2026-10-15)
      Look: kit-built (Mary's kit), idle `WaveLoop`, the fence at her back

- [ ] **Godwin** — `3113, 3328, 0` facing north
      uuid `add30043-a099-4b10-8650-6ff2d5f88d08`
      Examine: "He paid for the ghost tour and is hoping for very little ghost."
      Part: conversation `dra-manor-gate`, lines 2, 5 and 11 of 12
      Walk: `ct walk 3113,3328,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Charlie's kit), idle `NervousIdle`

- [ ] **Joan** — `3114, 3328, 0` facing north
      uuid `add30044-e428-490e-a8a4-1b5b47124774`
      Examine: "She came for the fright and is getting it secondhand, off Godwin."
      Part: conversation `dra-manor-gate`, lines 4 and 9 of 12
      Walk: `ct walk 3114,3328,0` STANDABLE open=NE-W walls=---- (2026-10-15)
      Look: kit-built (Ava's kit), idle `HumanSmugIdle`

- [ ] **Hob** — `3107, 3329, 0` facing east
      uuid `add30045-c01e-40c1-bd31-b8bd9eeb3aa1`
      Examine: "He has walked up from the farm with a sack, in case the chicken comes quietly."
      Part: conversation `dra-manor-gate`, lines 6 and 8 of 12
      Walk: `ct walk 3107,3329,0` STANDABLE open=-ES- walls=N--W (2026-10-15)
      Look: kit-built (Eugene's kit), idle `Think`, in the corner the fence makes west of
      the gap

**The lane up to Morgan's** (region 12338). Open ground along `y 3263`, north of Ned's
house and below Morgan's, where everyone going up to his door passes. Wymar sells garlic
facing Agnes, who already wears six bulbs of it; Ralf whittles stakes beside him, facing
down the lane, with the Fletching apprentice's knife and `Fletching` idle. `x 3098` is left
clear between Agnes and Wymar. They talk in `dra-garlic-lane`, ten lines, one every 12
ticks. Look for: the knife in Ralf's hand rather than in his leg, and the three reading as
a stall rather than a queue.

- [ ] **Wymar** — `3099, 3263, 0` facing west
      uuid `add30046-a39b-4702-83e0-783a1eeeaac6`
      Examine: "He has pitched where everybody walking up to Morgan's has to pass him."
      Part: conversation `dra-garlic-lane`, lines 1, 3, 8 and 10 of 10
      Walk: `ct walk 3099,3263,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Nicholson's kit, with the hat), idle `HumanIdle`

- [ ] **Agnes** — `3097, 3263, 0` facing east
      uuid `add30047-e6fe-4a77-95f9-5660d04422a8`
      Examine: "She smells strongly of garlic and is confident it is worth it."
      Part: conversation `dra-garlic-lane`, lines 2, 4, 6 and 9 of 10
      Walk: `ct walk 3097,3263,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Joanne's kit), idle `SuzieIdle`

- [ ] **Ralf** — `3101, 3263, 0` facing south
      uuid `add30048-3210-4ffb-b0c9-3b2847147502`
      Examine: "He whittles stakes, and nobody who buys one has ever said what for."
      Part: conversation `dra-garlic-lane`, lines 5 and 7 of 10
      Walk: `ct walk 3101,3263,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (the Fletching apprentice's kit, knife included), idle `Fletching`

**Aggie's and Ned's doors** (region 12338). Aggie's door is on the east wall of her house
at `3088, 3258`, and Mirabel queues one tile back from its step (`3089, 3258` is left
clear), facing it; Bertram, a liveried figure already there, stands beside the step. Ned's
door is on his east wall at `3101, 3258`; Tibby, with wool for a wig, and Simkin, a sailor
who wants a boat to Crandor, queue one and two tiles back from its step (`3102, 3258` is
left clear), facing it. They talk in `dra-ned-door`, eight lines, one every 12 ticks;
Mirabel says nothing. Look for: both doorsteps clear, and Tibby and Simkin reading as a
queue of two rather than a collision.

- [ ] **Mirabel** — `3090, 3258, 0` facing west
      uuid `add30049-86e6-4be2-b3c5-88e02fc2525f`
      Examine: "She is the whole of the queue outside Aggie's, and is taking it seriously."
      Part: none
      Walk: `ct walk 3090,3258,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Jofridr's kit), idle `Think`, dressed drab on purpose

- [ ] **Tibby** — `3103, 3258, 0` facing west
      uuid `add30050-ea8a-48bf-b742-99206d955ca4`
      Examine: "She has an armful of wool and an appointment Ned does not know about yet."
      Part: conversation `dra-ned-door`, lines 2, 4, 6 and 8 of 8
      Walk: `ct walk 3103,3258,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Grace's kit), idle `HumanIdle`, a wool-white top

- [ ] **Simkin** — `3104, 3258, 0` facing west
      uuid `add30051-9db8-45cd-b644-474679e374c0`
      Examine: "A sailor in want of a captain, and he has heard that Ned will do."
      Part: conversation `dra-ned-door`, lines 1, 3, 5 and 7 of 8
      Walk: `ct walk 3104,3258,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built (Charlie's kit in navy and white), idle `HumanIdle`

**The bank and the market** (region 12338). Herve stands outside the bank with its north
wall at his back, two tiles east of its doors (`3092..3093`), facing the Wise Old Man's
house across the lane. Ysmay stands at the west side of the rag market stall (`3083..3084,
3251..3252`), facing it. Neither speaks; their examine lines carry them. Look for: the
bank doors clear, and Ysmay not inside the stall's counter.

- [ ] **Herve** — `3095, 3247, 0` facing north
      uuid `add30052-11b3-454e-b315-90887db30c56`
      Examine: "He guarded the bank the day it was robbed and still keeps an eye on the house across the lane."
      Part: none
      Walk: `ct walk 3095,3247,0` STANDABLE open=NE-W walls=--S- (2026-10-15)
      Look: kit-built (Craftsman Jim's kit, white-haired), idle `ArmsCrossedReady`

- [ ] **Ysmay** — `3082, 3251, 0` facing east
      uuid `add30053-d1a5-462f-80aa-d9e945f63c4d`
      Examine: "She knows who is in the jail, what for, and what they had for breakfast."
      Part: none
      Walk: `ct walk 3082,3251,0` STANDABLE open=N-SW walls=---- (2026-10-15)
      Look: kit-built (Mary's kit), idle `SuzieIdle`

### The other four water queues (regions 12850, 13105, 12342 and 10290)

One queue at each of four more cities' water, six figures apiece: five adults facing the
water, each with a bucket (543 in the right hand or 17371 in the left, as in Falador's and
Varrock's queues) and a different idle, and one child on the small-humanoid rig beside the
line. Every line is five of the seven tiles FACTS section A lists for that source, nearest
the water first, and every tile was checked with `ct walk` and looked at with `ct locs` and
`ct map` on 2026-10-15. Nobody walks, so there is no route to keep clear, and each queue
talks in a conversation of its own, ten or eleven lines, one every 10 ticks. Catherby,
Draynor and the Grand Exchange have no source with room for a line (FACTS section A), so
they have no queue. Look, at each one, for: everyone facing the water and not the
neighbours, the buckets hanging at the hand rather than floating or buried in a leg, the
child clear of the line, and nobody standing in a doorway.

### Lumbridge: the south fountain (region 12850)

The castle's front courtyard has two fountains (object 879, 2x2) at `3221..3222, 3210..3211`
and `3221..3222, 3226..3227`. The queue uses the south one, along `x = 3221` from `3221, 3212`
(the tile touching the fountain) north to `3221, 3216`, everyone facing south. FACTS lists the
line as `3221,3212 .. 3221,3218` and it is trimmed here to five tiles, because the hedge row at
`y = 3217` (the statue at `3217, 3217`, bushes at `3218` and `3219`, and more bush pieces at
`3220` and `3223`) is pierced at `3221..3222` by the path to the castle door, and nobody should
queue in a thoroughfare. The north fountain is left alone: Mike the gardener stands beside it
(`3225, 3227`) and Tam and Nell are a few tiles beyond. The child, Jankin, stands east of the
line at `3223, 3214` and faces it. They talk in `lum-fountain-queue`, ten lines, about the
castle, the goblins by the river and the new adventurers; Jankin asks about the toes.

Complaints: `waterQueue` on `lum-fountain-queue`, object 879, footprint `3221, 3210, 0` to
`3222, 3211, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the south fountain
and Wulfric grumbles, then Osanna three ticks later; at the north fountain nobody does.

- [ ] **Wulfric** — `3221, 3212, 0` facing south
      uuid `add30054-32cc-4896-b614-24b1ea125c50`
      Examine: "He is first in line and in no hurry to find out what that earns him."
      Part: conversation `lum-fountain-queue`, lines 1, 3 and 10 of 10
      Walk: `ct walk 3221,3212,0` STANDABLE open=NE-W walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`

- [ ] **Osanna** — `3221, 3213, 0` facing south
      uuid `add30055-d1e8-41ba-82ae-66617b21822c`
      Examine: "She has watched three generations of adventurers cross this courtyard and has notes."
      Part: conversation `lum-fountain-queue`, lines 2 and 9 of 10
      Walk: `ct walk 3221,3213,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `SuzieIdle`

- [ ] **Godfrey** — `3221, 3214, 0` facing south
      uuid `add30056-9c2b-4de1-87a6-15de0a514e83`
      Examine: "He has counted the castle's windows twice while waiting and got two answers."
      Part: conversation `lum-fountain-queue`, line 4 of 10
      Walk: `ct walk 3221,3214,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `Think`
      **Bucket moved 2026-10-15.** It was the right-hand bucket `543`, and `Think`
      lifts the right hand to scratch the head, so it swung over the crown; now the
      left-hand bucket `17371`. **What to look for:** the bucket at the left hand
      through the whole idle, clear of the face.

- [ ] **Lettice** — `3221, 3215, 0` facing south
      uuid `add30057-6c2a-4ff5-93e9-b4ad86719d9f`
      Examine: "Her bucket has been mended so often that the patches have patches."
      Part: conversation `lum-fountain-queue`, lines 5 and 7 of 10
      Walk: `ct walk 3221,3215,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`

- [ ] **Hamond** — `3221, 3216, 0` facing south
      uuid `add30058-a711-4812-928c-1b4a654f8125`
      Examine: "He says the goblins by the river have shouted about armour since his father's time."
      Part: conversation `lum-fountain-queue`, line 6 of 10
      Walk: `ct walk 3221,3216,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanSmugIdle`

- [ ] **Jankin** — `3223, 3214, 0` facing west
      uuid `add30059-a196-42a6-8b49-fc7dfaf5c15c`
      Examine: "He has been told the fountain is not for paddling and is considering the wording."
      Part: conversation `lum-fountain-queue`, line 8 of 10
      Walk: `ct walk 3223,3214,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, idle `ChildPlay1`

### Al Kharid: the well on the main road (region 13105)

Al Kharid has a well (object 878, 1x1) at `3293, 3183` and a fountain (879, 2x2) at
`3292..3293, 3172..3173`, and the fountain is indoors, in the palace. The well is outdoors on
the road through the middle of town, between the palace and the market, and it is the
busier spot: these are the first figures in the town centre, because the dataset's other Al
Kharid citizens stand at the south-east edge (`3304..3318, 3138..3147`) and by the toll gate
to the north. The queue runs west from the well along `y = 3183`, from `3292, 3183` (touching
the well) to `3288, 3183`, everyone facing east; that is FACTS's west line trimmed to five of
its seven tiles, so the last figure is three tiles short of the cactus at `3284, 3183`. The
child, Samir, stands on the north side of the line at `3289, 3184`. The six wear shipped
kits (Tarik's, Halima's and Basma's among them, all Al Kharid's own), in whites, sand and
indigo, and carry no desert theme tag: `PlacementLintTest` asks
that a desert-tagged citizen stand in a desert city, and these are simply people in one, so
the lint passes them as generic. They talk in `alk-well-queue`, ten lines, about the heat
and the ten-coin toll gate.

Complaints: `waterQueue` on `alk-well-queue`, object 878, footprint `3293, 3183, 0` to
`3293, 3183, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the well and Jabir
grumbles, then Soraya three ticks later.

- [ ] **Jabir** — `3292, 3183, 0` facing east
      uuid `add30060-fec2-4632-a695-0292a732c6f1`
      Examine: "He is first at the well and keeps glancing north, as though the toll gate might follow him."
      Part: conversation `alk-well-queue`, lines 1, 3 and 10 of 10
      Walk: `ct walk 3292,3183,0` STANDABLE open=N-SW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`

- [ ] **Soraya** — `3291, 3183, 0` facing east
      uuid `add30061-ca2a-46a8-bb99-3d36d4a45401`
      Examine: "She wears her shawl damp, which is the one trick the heat has not found."
      Part: conversation `alk-well-queue`, lines 2 and 8 of 10
      Walk: `ct walk 3291,3183,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `SuzieIdle`

- [ ] **Daoud** — `3290, 3183, 0` facing east
      uuid `add30062-da3e-4b41-afc7-25d37f66a51a`
      Examine: "He has quoted the price of the gate to everyone in the queue and is starting again."
      Part: conversation `alk-well-queue`, lines 4 and 7 of 10
      Walk: `ct walk 3290,3183,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `Think`
      **Bucket moved 2026-10-15.** It was the right-hand bucket `543`, and `Think`
      lifts the right hand to scratch the head, so it swung over the crown; now the
      left-hand bucket `17371`. **What to look for:** the bucket at the left hand
      through the whole idle, clear of the face.

- [ ] **Yara** — `3289, 3183, 0` facing east
      uuid `add30063-3bf2-4a2e-bd23-dfb60ede7050`
      Examine: "She is standing in the shade of the person in front, and takes a step with them."
      Part: conversation `alk-well-queue`, line 5 of 10
      Walk: `ct walk 3289,3183,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`

- [ ] **Imran** — `3288, 3183, 0` facing east
      uuid `add30064-fda4-4ae7-8fb7-a0722e128074`
      Examine: "He walked in from Lumbridge this morning and is still telling the heat about it."
      Part: conversation `alk-well-queue`, line 6 of 10
      Walk: `ct walk 3288,3183,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanSmugIdle`

- [ ] **Samir** — `3289, 3184, 0` facing east
      uuid `add30065-59ed-49ae-911b-0bb9456c00bc`
      Examine: "He is trying to stand in the shadow of a bucket and has been moved three times."
      Part: conversation `alk-well-queue`, line 9 of 10
      Walk: `ct walk 3289,3184,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, idle `ChildStarJump`

### Edgeville: the well (region 12342)

The well (object 884, 2x2) is at `3084..3085, 3502..3503`, on open ground south of the
Wilderness sign (`3085, 3506`) and the ditch beyond it. The queue runs south from it along
`x = 3085`, from `3085, 3501` (touching the well) to `3085, 3497`, everyone facing north;
FACTS's line is `3085,3501 .. 3085,3495` and is trimmed to five tiles. The strip is six
tiles wide between the building wall at `x = 3083` and the bank's wall at `x = 3089`. Vorn
stands at `3087, 3500`, two columns east of the line, and Rand at `3088, 3493`, below the
end of it; neither is on it. The child, Jory, stands west of the line at `3084, 3499`. They
talk in `edge-well-queue`, eleven lines, about the ditch and the bank.

Complaints: `waterQueue` on `edge-well-queue`, object 884, footprint `3084, 3502, 0` to
`3085, 3503, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the well and Edric
grumbles, then Hild three ticks later.

- [ ] **Edric** — `3085, 3501, 0` facing north
      uuid `add30066-4521-48b5-bce7-fcb2ee1d8531`
      Examine: "He keeps one eye on the Wilderness ditch, in case the Wilderness has something to say."
      Part: conversation `edge-well-queue`, lines 1 and 3 of 11
      Walk: `ct walk 3085,3501,0` STANDABLE open=-ESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`

- [ ] **Hild** — `3085, 3500, 0` facing north
      uuid `add30067-d902-42e1-ad18-74c9640e77fc`
      Examine: "She was told the bank has a queue too, and made a point of it."
      Part: conversation `edge-well-queue`, lines 2 and 7 of 11
      Walk: `ct walk 3085,3500,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `Think`

- [ ] **Ketil** — `3085, 3499, 0` facing north
      uuid `add30068-d091-4a6e-b006-b9c20ba36864`
      Examine: "He says he is queueing for water and not for a quiet place to avoid the bank."
      Part: conversation `edge-well-queue`, lines 4 and 11 of 11
      Walk: `ct walk 3085,3499,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`
      **Bucket moved 2026-10-15.** It was the right-hand bucket `543`, and `NervousIdle`
      brings the right hand to the mouth, so it sat in front of the face; now the
      left-hand bucket `17371`. **What to look for:** the bucket at the left hand
      through the whole idle, clear of the face.

- [ ] **Una** — `3085, 3498, 0` facing north
      uuid `add30069-cd2c-46d7-a5c9-7947ecb13eb4`
      Examine: "She holds a bucket in one hand and a bank slip in the other and cannot say which is heavier."
      Part: conversation `edge-well-queue`, lines 5 and 10 of 11
      Walk: `ct walk 3085,3498,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `HumanSmugIdle`

- [ ] **Thorold** — `3085, 3497, 0` facing north
      uuid `add30070-6cda-4f0c-b089-29ef89a332da`
      Examine: "He has been to the ditch and back twice today and has nothing in his bucket to show for it."
      Part: conversation `edge-well-queue`, lines 6 and 8 of 11
      Walk: `ct walk 3085,3497,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanIdle`

- [ ] **Jory** — `3084, 3499, 0` facing north
      uuid `add30071-a55e-4c92-8345-2eb3e2dae1ec`
      Examine: "He has been told to keep away from the ditch and is practising walking away in a straight line."
      Part: conversation `edge-well-queue`, line 9 of 11
      Walk: `ct walk 3084,3499,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, idle `ChildPlay2`

### Ardougne: the well south of the zoo (region 10290)

FACTS lists two Ardougne wells. The one at `2639, 3369` is a farm well among potato fields,
twenty tiles from the nearest citizens, with nothing about it to talk about; the one at
`2612..2613, 3254..3255` (object 884, 2x2) stands on the road just outside the south wall of
Ardougne's zoo, with the zoo's food troughs on the other side of the fence, and is the one used. The queue runs
west from it along `y = 3254`, from `2611, 3254` (touching the well) to `2607, 3254`,
everyone facing east; FACTS's line is `2611,3254 .. 2605,3254` and is trimmed to five tiles.
The boulder at `2599..2600, 3255..3256` and the trees to the north and south are clear of
it. The child, Perkin, stands south of the line at `2609, 3253`. They talk in
`ard-well-queue`, ten lines, about the market thieves and the zoo's monkeys.

Complaints: `waterQueue` on `ard-well-queue`, object 884, footprint `2612, 3254, 0` to
`2613, 3255, 0`, 6 complaints and 3 repeats. Look for: fill a bucket at the well and Joyce
grumbles, then Osbern three ticks later.

- [ ] **Joyce** — `2611, 3254, 0` facing east
      uuid `add30072-7f10-4aa7-b21e-feaba9019582`
      Examine: "She walked out from the market because the well there is always spoken for."
      Part: conversation `ard-well-queue`, lines 1, 4 and 10 of 10
      Walk: `ct walk 2611,3254,0` STANDABLE open=N-SW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `SuzieIdle`

- [ ] **Osbern** — `2610, 3254, 0` facing east
      uuid `add30073-11be-4511-b8af-88f41d45c180`
      Examine: "He keeps one hand on his purse and the other on the bucket, and has only two hands."
      Part: conversation `ard-well-queue`, lines 2 and 9 of 10
      Walk: `ct walk 2610,3254,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `HumanIdle`

- [ ] **Petra** — `2609, 3254, 0` facing east
      uuid `add30074-0984-4215-8894-16c630c77ba8`
      Examine: "She mucks out at the zoo and has walked here for water no animal has been near."
      Part: conversation `ard-well-queue`, lines 5 and 7 of 10
      Walk: `ct walk 2609,3254,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `Think`
      **Bucket moved 2026-10-15.** It was the right-hand bucket `543`, and `Think`
      lifts the right hand to scratch the head, so it swung over the crown; now the
      left-hand bucket `17371`. **What to look for:** the bucket at the left hand
      through the whole idle, clear of the face.

- [ ] **Oswin** — `2608, 3254, 0` facing east
      uuid `add30075-e155-4ccc-8eee-a67c70e211f7`
      Examine: "He lost a purse in the market last week and has been looking at everyone's hands since."
      Part: conversation `ard-well-queue`, line 3 of 10
      Walk: `ct walk 2608,3254,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the left hand, idle `NervousIdle`
      **Re-dressed 2026-10-15.** He wore head `6086` with its white headwrap, the Al
      Kharid market seller's whole kit. Now a bare head, `217` with the jaw `246`,
      everything else kept. **What to look for:** no headwrap, and dark hair.

- [ ] **Rosamund** — `2607, 3254, 0` facing east
      uuid `add30076-04b3-4d27-b92e-f24334339aaf`
      Examine: "She has not decided whether the market or the zoo is worse for the nerves."
      Part: conversation `ard-well-queue`, line 8 of 10
      Walk: `ct walk 2607,3254,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, a bucket in the right hand, idle `HumanSmugIdle`

- [ ] **Perkin** — `2609, 3253, 0` facing east
      uuid `add30077-8fb8-4e6e-aa7d-db3ef1de3787`
      Examine: "He has asked six times whether the monkeys can swim and is still waiting to be answered."
      Part: conversation `ard-well-queue`, line 6 of 10
      Walk: `ct walk 2609,3253,0` STANDABLE open=NESW walls=---- (2026-10-15)
      Look: kit-built, idle `ChildStarJump`

### The Grand Exchange: groups and routes (region 12598)

**This one adds nobody.** On 2026-10-15 the plugin author asked for the crowds at the
Grand Exchange to stand in formations or walk paths, "because them standing there
awkwardly kinda just sucks". The fifteen townsfolk there are NOTICE item 12's (`add2`) records,
placed on 2026-09-01 one to a tile across the compound, each facing nothing in
particular. They are re-staged in place: same uuids, names, kits, colours, poses, examine
text and remarks, new tiles, facings and, for six of them, a route. The six cameos
(`3159..3161, 3494..3496`, behind their own setting), Walt the cook at `3169, 3489`, his
brazier, the Squirrel and the Child are upstream's or the crew's and did not move.

Because they are not `add3` records they are not entries in the format above, and
`SetPieceCheckTest` does not read them. The table at the end of this section is read
instead, by `GrandExchangeStagingTest`, which checks every row's tile, facing,
conversation and route against the data, and holds the staging itself to its rules:
everybody standing is in a group that talks together, each group faces its own centre or
the booth it queues for, every walker is on a route, and no route comes within two tiles
of the cameo crew or touches the desk.

The floor, one character per tile, north up (`.` standable, `#` blocked, `X` an Exchange
booth's player tile, `B` a bank booth's, `C` the cameo crew, `W` Walt, `f` his brazier,
`Q` the queue, `T` the three, `P` the pair, `r` and `e` the two routes with `+` where
they cross, `R` and `E` the walkers' anchors):

```
      5         6         7         8         9     
     90123456789012345678901234567890123456789012345
3504 ..................................##.......##..
3503 ..................................##...##.....#
3502 .........rrRrrrrrrrrrrr................##.....#
3501 ........r..............r.....................##
3500 .......r...##......##...r.............##....###
3499 ......r....##......##....r............##...###.
3498 .....r....##.........#....r...............###..
3497 ....r......................r.............###...
3496 ...r......C.C...............r............##....
3495 ...r...#....C........P.P#...r............#.....
3494 ...r.##...CCC............##.r............#...##
3493 ...r.#...................##.r...........###..##
3492 ...r...........XXQQQQ.......r............#.....
3491 ...r..........####..........r..................
3490 ...R..........####B....EeEee+eeeeeeeeeeeeeeee..
3489 ...r.........B####B.W..eeeeE+eeeeeeeeeeeeeeee..
3488 ...R..........####..f.......r..................
3487 ...r...........XX...........r............#.....
3486 ...r.#....................#.r........##.###....
3485 ...r.##...............T..##.r........##..#..##.
3484 ...r...#.............T.T#...r............#..##.
3483 ...r........................r............#.....
3482 ....r......................r.............#.....
3481 .....r....#..........#....r.............###....
3480 ......r....#........#....r........#.....##.....
3479 .......r...##......##...r........#....####.....
3478 ........r..............r........#.....####....#
3477 .........rrrrrrrrrrrrrr.........#...#..###....#
3476 .................................#..#.###......
3475 .................................#....##.......
```

**The groups.** Nine stand, in three groups, all inside the ring of arches.

- **The queue at the north Exchange booth** (`ge-booth-queue`, twelve lines, every 11
  ticks): four in a row along `y = 3492` from `3166, 3492` to `3169, 3492`, all facing
  west at the booth's player tile. They used to stand in a column up `x = 3165`, which
  is the straight line a player takes from the north arch's gap (`3162..3167`,
  `3499..3500`) to `3165, 3492`, and anyone walking in to use the clerk walked through
  the queue. The row starts beside that tile, on the end of the desk, and runs east
  away from the approach, so the way in from the arch is clear all the way down.
  `3165, 3492`, where a player stands to use the clerk, stays free, and whoever is
  there is who the queue is waiting for. Rowe, at the back, says he is not queueing
  and is minding the arch; he is seven tiles south of it now, at the far end of the
  row, with the clear walk to the booth between him and it. The cameo crew is five
  columns west, so the queue reads as its own group and not as the crew's tail, and the pillar pair's nearest member, Thackeray at
  `3170, 3495`, is three tiles from Rowe.
- **Three by the south-east pillar** (`ge-market-talk`, twelve lines, every 13 ticks):
  Marchant stands by the pillar's inner face at `3172, 3484` (its wall is on his east
  edge), Tallow faces him from `3170, 3484` across one empty tile, and Merribold stands
  on `3171, 3485` between them, facing the gap. Marchant explains the market; Merribold
  is still listening.
- **Two by the north-east pillar** (`ge-pillar-pair`, six lines, every 15 ticks):
  Pettigrew stands by that pillar's inner face at `3172, 3495`, Thackeray faces him from
  `3170, 3495`. The bank deposit box is at `3174, 3493`, two tiles from Pettigrew, and
  nobody stands beside it.

**The routes.** Six walk, stepped with `ct walk --path --loop` on 2026-10-15.

- `ge-ring`: `3158,3502 3171,3502 3177,3496 3177,3483 3171,3477 3158,3477 3152,3483
  3152,3496`, an octagon two tiles outside the arches, clockwise. `PASS total steps=76
  maxChebyshevFromStart(path)=25 tightSteps=0`. Bosley and Ottoline walk it as a couple
  (phase 0, lanes -1 and +1) and talk in `ge-stroll-ring` (seven lines, every 17 ticks);
  Deverell walks it alone at phase 38, half a lap behind them. Nearest it comes to the
  cameo crew is four tiles, outside the north-west arch, with the arch between.
- `ge-east-road`: `3193,3490 3172,3490 (pause 4) 3172,3489 3193,3489`, in through the
  compound's east gate from the Varrock road along `y = 3490`, through the east gap
  between the arches to the floor, a look round, and back out along `y = 3489`. `PASS
  total steps=44 maxChebyshevFromStart(path)=21 tightSteps=0`, a lap of 48 ticks with
  the pause. The gate is four tiles wide (`3190, 3488..3491`) and the loop uses its two
  middle rows, so no lane brushes its walls. Prudence and Quill walk it as a couple
  (phase 0) and talk in `ge-stroll-road` (six lines, every 19 ticks); Fitch, the
  runner, walks it alone at phase 24. Its inner turn is three tiles from Walt and his
  brazier and clear of the east bank booth (`3167, 3489..3490`).

The two routes cross at `3177, 3489` and `3177, 3490`, where the ring's east side meets
the road. Walkers on different routes can be on one of those tiles on one tick and pass
through each other there, the way players do; the build only rules out two walkers of
one route meeting (`SetPiecePlacementTest`).

**What the offline check covered.** Every standing tile and every anchor is STANDABLE in
`ct walk` (the table has each one's line). No standing figure is on a route's path, on
another figure's tile, on a booth tile, in one of the four gaps in the ring of arches or
beside the deposit box; every route tile is three or more tiles from every cameo and off
the desk. Each figure is within eight tiles of upstream's or the crew's ground (Walt, or
a cameo), so none of them is in `docs/CITY-LIVERY-CHECK.md`'s reach table, and Thackeray,
who was, is off it. The game's own Grand Exchange NPCs (the clerks and bankers stand
inside the desk; the tutor and the specialist traders stand around the compound) are not
in the cache's map data, so whether one of them is standing on a tile here is a thing
only a walk can say.

**`Crowded` does not change here.** All fifteen carry `"noEcho": true` and six are
strollers, which never seed one, so the Grand Exchange still derives exactly two figures
at that density, both echoes of the Squirrel at `3179, 3457` and `3179, 3459`, outside the
south wall and nowhere near the groups; the dataset still derives 51.

**What to look for.** The queue standing in a row beside the north booth, facing the
player tile with a player on it, and nobody standing in the path from the north arch to
that tile; the three by the south-east pillar and the two by the north-east
one facing each other rather than past each other; the ring couple abreast round the outside of the arches with Deverell
opposite them, and nobody walking through an arch pillar; the road couple coming in
through the east gate side by side, pausing on the floor and going back out on the next
row, with Fitch passing them going the other way; and nobody standing in the line
between the south arch and the south booth, which is where players walk.

| Figure | Tile | Facing | Talks in | Walks | Walk |
|---|---|---|---|---|---|
| **Winnifred** | `3166, 3492, 0` | west | `ge-booth-queue` | stands | `ct walk 3166,3492,0` STANDABLE open=NE-W walls=--S- |
| **Havelock** | `3167, 3492, 0` | west | `ge-booth-queue` | stands | `ct walk 3167,3492,0` STANDABLE open=NESW walls=---- |
| **Crispin** | `3168, 3492, 0` | west | `ge-booth-queue` | stands | `ct walk 3168,3492,0` STANDABLE open=NESW walls=---- |
| **Rowe** | `3169, 3492, 0` | west | `ge-booth-queue` | stands | `ct walk 3169,3492,0` STANDABLE open=NESW walls=---- |
| **Merribold** | `3171, 3485, 0` | south | `ge-market-talk` | stands | `ct walk 3171,3485,0` STANDABLE open=NESW walls=---- |
| **Tallow** | `3170, 3484, 0` | east | `ge-market-talk` | stands | `ct walk 3170,3484,0` STANDABLE open=NESW walls=---- |
| **Marchant** | `3172, 3484, 0` | west | `ge-market-talk` | stands | `ct walk 3172,3484,0` STANDABLE open=N-SW walls=-E-- |
| **Thackeray** | `3170, 3495, 0` | east | `ge-pillar-pair` | stands | `ct walk 3170,3495,0` STANDABLE open=NESW walls=---- |
| **Pettigrew** | `3172, 3495, 0` | west | `ge-pillar-pair` | stands | `ct walk 3172,3495,0` STANDABLE open=N-SW walls=-E-- |
| **Bosley** | `3152, 3490, 0` | north | `ge-stroll-ring` | `ge-ring`, phase 0, lane -1 | `ct walk 3152,3490,0` STANDABLE open=NESW walls=---- |
| **Ottoline** | `3152, 3488, 0` | north | `ge-stroll-ring` | `ge-ring`, phase 0, lane 1 | `ct walk 3152,3488,0` STANDABLE open=NESW walls=---- |
| **Prudence** | `3172, 3490, 0` | west | `ge-stroll-road` | `ge-east-road`, phase 0, lane -1 | `ct walk 3172,3490,0` STANDABLE open=NESW walls=---- |
| **Quill** | `3174, 3490, 0` | west | `ge-stroll-road` | `ge-east-road`, phase 0, lane 1 | `ct walk 3174,3490,0` STANDABLE open=NESW walls=---- |
| **Fitch** | `3176, 3489, 0` | east | none | `ge-east-road`, phase 24, lane 0 | `ct walk 3176,3489,0` STANDABLE open=NESW walls=---- |
| **Deverell** | `3160, 3502, 0` | east | none | `ge-ring`, phase 38, lane 0 | `ct walk 3160,3502,0` STANDABLE open=NESW walls=---- |

### Ardougne: the market square (region 10547)

**Twenty figures, walked offline only on 2026-12-05; the in-game walk is pending.**
GitHub issue #8: East Ardougne's market square is region 10547, and until this commit no
file covered it, so the city's centre was empty while its monastery, farm and guild path
were not. `City.ARDOUGNE` now claims 10547 with its other three regions. The castle and
the zoo, in 10291, are still not covered; `CityLandmarkTest` names that gap.

Every tile below was checked with the toolkit rebuilt on 2026-12-05 against the same
collision map (Skretzo, commit `7c2a8115`) and cache (OpenRS2 #2740) as the rest of this
file; its validator re-runs every `Walk:` line here and agrees with all of them. The
square is a plaza about seven tiles by twelve, ringed by sixteen 2x2 stalls: four along
the north side (`y = 3314..3315`), four down the west side (`x = 2655..2657`), four down
the east side (`x = 2667..2668`) and four along the south side (`y = 3296..3298`). Half of
them are the game's thieving stalls (silver, silk twice, baker's twice, gem, spice, fur)
and half are plain "Market stall" scenery with no actions.

The floor, one character per tile, north up (`.` standable, with house walls not drawn;
`#` blocked; `S` a stall's footprint; `D` a door; `r` the plaza ring and `m` the round of
the stall blocks; `R` and `M` their walkers' anchors; `K` the three at the silk stall,
`G` the two at the gem stall, `P` the three gossiping, `W` Walkelin, `o` a lone shopper):

```
       012345678901234567890123   (last digit of x; x runs 2650..2673)
 3319  ...#####...#.#....#...##
 3318  .......................#
 3317  ...mmmmmmmmmmmmmmm#.....
 3316  ...m...#.........m.D...#
 3315  ...m...SSSS.SSSS.m..#..#
 3314  ..#m...SSSS.SSSS.m.....#
 3313  ..#m....o...KKK..mmmm...
 3312  ..#m.SSo.rrrrrrr....m...
 3311  ...m.SS..r.....roSS#m...
 3310  .#.m.SS..r.....r.SS.m...
 3309  ...m.SSo.r.....r.SS#m...
 3308  ...m.....r..P..r.SS#m...
 3307  ...m.....r.P.P.r....m..#
 3306  ...m.....r.....r....M..#
 3305  ...m.SS..r.....r....m...
 3304  D..m.SS..r.....rGSS.m...
 3303  ...m.#SSor.W...rGSS.m...
 3302  .#.m.#SS.r.....r.SS.m.#.
 3301  ...m.....RRrrrrr.SS.m..#
 3300  .#.Mmmmmmmmmmmmmmmmmm..#
 3299  ....#....o..............
 3298  .##.....SSSS.o..........
 3297  D..#....SSSS.SSSS#......
 3296  ...D.........SSSS#..#...
 3295  .....#..................
```

**The shoppers.** Each stands on the tile touching a stall on the square's side of it,
with that stall edge closed and the other three open, facing the stall. Which side of a
stall is its counter is not in the cache, so "the square's side" is a choice: the real
stallholders, who are not in the map data, are expected on the far side, behind their
stalls. The three at the north silk stall talk in `ard-silk-stall` (ten lines, every 11
ticks); the pair at the gem stall in `ard-gem-stall` (six lines, every 9 ticks). The
other seven shop alone and say nothing.

**The middle of the square.** Three gossip in a triangle at `2661..2663, 3307..3308`,
facing its centre, about whoever was caught at the cake stall this morning
(`ard-plaza-gossip`, nine lines, every 12 ticks). Walkelin stands alone a few tiles
south, counting his coins. All four are inside the ring and clear of it.

**The routes.** Two, stepped with `ct walk --path --loop` on 2026-12-05.

- `ard-plaza-ring`: `2659,3301 2665,3301 2665,3312 2659,3312`, round the open middle of
  the square one tile in from the stalls. `PASS total steps=34
  maxChebyshevFromStart(path)=11 tightSteps=0`, so a couple can walk it abreast all the
  way round. Tancred and Amabel walk it (phase 0, lanes -1 and +1) and talk in
  `ard-stroll-ring` (six lines, every 13 ticks). It runs one row inside the survey's
  first candidate loop so that it never shares the south row, `y = 3300`, with the
  route below.
- `ard-market-round`: `2653,3300 2670,3300 2670,3313 2667,3313 2667,3317 2653,3317`,
  along the south row, up the lane east of the east stalls, round behind the north
  stalls and back down the west street. `PASS total steps=68
  maxChebyshevFromStart(path)=17 tightSteps=11`; the tight steps are where it passes the
  boxes at `2654,3299`, the stall corners at `2667..2668, 3300`, the barrel and boxes
  behind the east stalls (`2670, 3308..3311`), the north-east corner and the sacks
  (`2667,3317`, `2657,3317`) and the narrow foot of the west street (`2653, 3312..3314`).
  Single walkers only: Fulk at phase 0 and Basilia at phase 34, half a lap apart.

The two routes never share a tile. Nobody standing is on either route, on another
figure's tile, inside a stall, counter or crate footprint, or within two tiles of a door
(the closest any of them comes is four tiles: Ulric, from the door at `2666,3294`
south of the fur stall). Each route
also passes `ct locs` with no named object on any tile of its lap.

**What only a walk can say.** The thieving stalls have their own stallholders and the
square has guards and knights who walk it; none of them is in the cache's map data, so
whether one of them stands on, or walks through, a tile here is unknown. Players thieve
from these stalls all day, and the shoppers stand where a thief would stand. All twenty
wear Ardougne's livery (`docs/CITY-LIVERY-CHECK.md`), red at three lightnesses over red
or white legs, which is the rule as the build holds it today; a calmer pass like the
Grand Exchange's is a separate change.

**What to look for.** Every shopper standing at a stall's open face rather than inside
it, and facing it; the three at the north silk stall reading as a family (two at the
cloth, the man at the end with his arms crossed, facing them); the gem pair side by side;
the gossips facing into their triangle; the ring couple walking abreast round the
middle of the square without clipping a stall corner; Fulk and Basilia on the outer round
passing behind the east and north stalls without walking through a barrel, a stallholder
or a guard; and nobody standing where the game's own stallholders stand.

#### The north stalls

- [ ] **Bartram** — `2658, 3313, 0` facing north
      uuid `add30085-8a45-4e61-866f-1b5b4a492173`
      Examine: "He is pricing a silver ring and has not yet decided who it is for."
      Part: none
      Walk: `ct walk 2658,3313,0` STANDABLE open=-ESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `Think`; at the silver stall's front, facing it; the sacks at
      2657,3316 are behind the stall, not beside him.

- [ ] **Clarice** — `2662, 3313, 0` facing north
      uuid `add30082-c60a-48a8-a63e-06bbca551b0b`
      Examine: "She has felt every bolt of silk on the stall and is starting again."
      Part: conversation `ard-silk-stall`, lines 1, 3, 5, 8 and 10 of 10
      Walk: `ct walk 2662,3313,0` STANDABLE open=-ESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `Think`; on the square side of the north silk stall, facing the
      cloth.

- [ ] **Yvette** — `2663, 3313, 0` facing north
      uuid `add30083-b8fb-4e13-a965-00f329151346`
      Examine: "Her mother is choosing the silk. She is choosing which one to argue for."
      Part: conversation `ard-silk-stall`, lines 2, 6 and 9 of 10
      Walk: `ct walk 2663,3313,0` STANDABLE open=-ESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `SuzieIdle`; beside her mother, facing the stall.

- [ ] **Hamelin** — `2664, 3313, 0` facing west
      uuid `add30084-03bf-4aab-a902-ded209081185`
      Examine: "He was told the silk would not take long, and believed it the first time."
      Part: conversation `ard-silk-stall`, lines 4 and 7 of 10
      Walk: `ct walk 2664,3313,0` STANDABLE open=-ESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `ArmsCrossedReady`; at the end of the row, in front of the plain
      market stall, facing his wife and daughter rather than the cloth.

#### The west stalls

- [ ] **Gunnora** — `2657, 3312, 0` facing west
      uuid `add30086-2f53-4999-90bc-af277335bb8b`
      Examine: "She came for bread, and is now choosing the cake she did not come for."
      Part: none
      Walk: `ct walk 2657,3312,0` STANDABLE open=NES- walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `SuzieIdle`; at the east face of the west baker's stall, facing
      it.

- [ ] **Emeline** — `2657, 3309, 0` facing west
      uuid `add30097-ca0d-4747-a7b5-2b28c00ce19c`
      Examine: "She is waiting at a stall nobody is keeping, in case somebody comes back."
      Part: none
      Walk: `ct walk 2657,3309,0` STANDABLE open=NES- walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanIdle`; at the east face of the plain market stall on the
      west side, which sells nothing, facing it.

- [ ] **Eustace** — `2658, 3303, 0` facing west
      uuid `add30090-c82e-4762-b4d8-a2b0ba6f0a25`
      Examine: "He is checking the silk for moth, finding none, and checking again."
      Part: none
      Walk: `ct walk 2658,3303,0` STANDABLE open=NES- walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `Think`; at the east face of the south silk stall, facing it;
      the crates at 2655,3302..3303 are on its far side.

#### The east stalls

- [ ] **Drogo** — `2666, 3311, 0` facing east
      uuid `add30087-368a-45bd-bc70-405282e95509`
      Examine: "He watches the baker's hands the way the baker watches his."
      Part: none
      Walk: `ct walk 2666,3311,0` STANDABLE open=N-SW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanIdle`; at the west face of the east baker's stall, facing
      it; the boxes at 2669,3311 are behind the stall.

- [ ] **Lorcan** — `2666, 3304, 0` facing east
      uuid `add30088-c266-47f5-8300-77ceb453403c`
      Examine: "He is haggling with the gem merchant, and losing at a steady pace."
      Part: conversation `ard-gem-stall`, lines 1, 3 and 5 of 6
      Walk: `ct walk 2666,3304,0` STANDABLE open=N-SW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanSmugIdle`; at the west face of the gem stall, facing it,
      beside his wife.

- [ ] **Nicolette** — `2666, 3303, 0` facing east
      uuid `add30089-e422-465e-b98a-04fcd155447e`
      Examine: "She told him the price was fair before he started, and is waiting to be right."
      Part: conversation `ard-gem-stall`, lines 2, 4 and 6 of 6
      Walk: `ct walk 2666,3303,0` STANDABLE open=N-SW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `ArmsCrossedReady`; beside her husband at the gem stall, arms
      crossed.

#### The south stalls

- [ ] **Roswitha** — `2659, 3299, 0` facing south
      uuid `add30091-62b4-4d85-806d-40e047b6aa78`
      Examine: "She can name every spice on the stall and has bought none of them yet."
      Part: none
      Walk: `ct walk 2659,3299,0` STANDABLE open=NE-W walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanSmugIdle`; at the north face of the spice stall, facing
      it.

- [ ] **Ulric** — `2663, 3298, 0` facing south
      uuid `add30092-3638-465a-a21a-abae2b4618f4`
      Examine: "He wants a fur for the winter and an excuse for the price."
      Part: none
      Walk: `ct walk 2663,3298,0` STANDABLE open=NE-W walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanIdle`; at the north face of the fur stall, facing it.

#### The middle of the square

- [ ] **Serlo** — `2661, 3307, 0` facing east
      uuid `add30093-616e-4e08-8611-8f619d73867e`
      Examine: "He knows who was caught at the cake stall this morning, and is telling everyone."
      Part: conversation `ard-plaza-gossip`, lines 1, 4 and 7 of 9
      Walk: `ct walk 2661,3307,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `ArmsCrossedReady`; west of the gossiping three, facing east
      into the group.

- [ ] **Jowan** — `2663, 3307, 0` facing west
      uuid `add30094-4e34-4468-8f8d-487ccd2a4997`
      Examine: "He has heard this story twice today, and it was a different stall each time."
      Part: conversation `ard-plaza-gossip`, lines 2, 6 and 9 of 9
      Walk: `ct walk 2663,3307,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `HumanSmugIdle`; east of the gossiping three, facing west into
      the group.

- [ ] **Griselda** — `2662, 3308, 0` facing south
      uuid `add30095-5e18-402a-866e-63319419d98a`
      Examine: "She was there when it happened, and it did not happen like that."
      Part: conversation `ard-plaza-gossip`, lines 3, 5 and 8 of 9
      Walk: `ct walk 2662,3308,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `Think`; north of the gossiping three, facing south into the
      group.

- [ ] **Walkelin** — `2661, 3303, 0` facing west
      uuid `add30096-e7da-41c7-983b-f31a2e424aa0`
      Examine: "He has counted his coins twice since he came into the square."
      Part: none
      Walk: `ct walk 2661,3303,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Look: kit-built, idle `NervousIdle`; alone in the square, facing the south silk stall
      four tiles off, counting his coins.

#### The walkers

- [ ] **Tancred** — `2659, 3301, 0` facing east
      uuid `add30078-2c7a-4b38-83aa-e6049bf3a000`
      Examine: "He agreed to one turn round the market, and that was three turns ago."
      Part: conversation `ard-stroll-ring`, lines 2, 4 and 6 of 6
      Walk: `ct walk 2659,3301,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Route: `ard-plaza-ring`, phase 0, lane -1 (left); this tile is its anchor, a tile of
      the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Amabel** — `2660, 3301, 0` facing east
      uuid `add30079-c800-4fb9-87f4-6432ef60952b`
      Examine: "She is not buying anything. She is looking, which takes longer."
      Part: conversation `ard-stroll-ring`, lines 1, 3 and 5 of 6
      Walk: `ct walk 2660,3301,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Route: `ard-plaza-ring`, phase 0, lane 1 (right); this tile is its anchor, a tile of
      the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Fulk** — `2653, 3300, 0` facing east
      uuid `add30080-8dbb-48f6-bedc-22b90a9d4dd4`
      Examine: "He walks the long way round the stalls so that nobody can sell him anything."
      Part: none
      Walk: `ct walk 2653,3300,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Route: `ard-market-round`, phase 0, lane 0; this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`

- [ ] **Basilia** — `2670, 3306, 0` facing north
      uuid `add30081-2e40-467c-8a11-4e356d60796a`
      Examine: "She does a lap of the square before she lets herself spend anything."
      Part: none
      Walk: `ct walk 2670,3306,0` STANDABLE open=NESW walls=---- (2026-12-05, offline only; in-game walk pending)
      Route: `ard-market-round`, phase 34, lane 0; this tile is its anchor, a tile of the
      loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`
