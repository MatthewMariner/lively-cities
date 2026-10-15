# Set-piece check

**Status: 27 figures in Falador to walk, none walked yet.** This file says how the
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
waypoint is out of a walker's reach. The other two, blocked tiles and doorways, need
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
- the tile and facing word (`north`, `south`, `east`, `west`: 1024, 0, 1536, 512)
  have to be the record's;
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
handle (`HumanPumpSink`) and carries nothing, because the game's own pumping animation
hides whatever the hands hold; the five behind him each carry a bucket, model 543 in
the right hand or 17371 in the left. Two children play beside the line, one either side
of it, on the small-humanoid rig. They talk in `fal-pump-queue`, fourteen lines, one
every 10 ticks. Look for: everyone facing the pump, the buckets hanging at the hand
rather than floating or buried in a leg, and the children clear of the line.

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
      Look: kit-built, a bucket in the right hand, idle `NervousIdle`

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

### Falador: the protest south of the statue (region 11828)

On the patch `2963..2968, 3375..3379`, directly south of the Statue of Saradomin
(`2965, 3381`). Every protester is dressed as one of the game's own protesters through
`npcAppearanceId`, placard and all: the Kourend Protesters 10897, 10901, 10902, 10906,
11004, 11007, 11008 and 11011 (10902 and 11011 twice each), and an old ghost dressed as
NPC 2987. Ivo and Rohese at the front face south, addressing the crowd; everyone else
faces north at the statue. The idles mix `ProtesterReady` (the Kourend protesters' own
stand), `ProtestReady`, `CheerLoop` and `AngryLoop`. They speak `fal-protest`: the 31
lines the owner approved, unedited and in that order, one every 8 ticks, dealt
round-robin across the eleven. Look for: the placards held, not through a head; the
crowd reading as a crowd from the statue's side; the two props.

- [ ] **Ivo** — `2965, 3378, 0` facing south
      uuid `add30009-4fdc-4b8e-a836-8fd53f9e9aad`
      Examine: "He started the chant and has since lost control of it."
      Part: conversation `fal-protest`, lines 1, 12 and 23 of 31
      Walk: `ct walk 2965,3378,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 10897 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Rohese** — `2967, 3378, 0` facing south
      uuid `add30010-8f91-45a4-aa43-b80b348a0f3c`
      Examine: "She keeps the list of demands, which has grown since breakfast."
      Part: conversation `fal-protest`, lines 2, 13 and 24 of 31
      Walk: `ct walk 2967,3378,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 10902 (Protester), placard 42324 in the right hand, idle `ProtestReady`

- [ ] **Osmund** — `2966, 3377, 0` facing north
      uuid `add30011-44d0-4c6d-9260-fbb5a3688868`
      Examine: "He is not sure what his sign says, but he agrees with it."
      Part: conversation `fal-protest`, lines 3, 14 and 25 of 31
      Walk: `ct walk 2966,3377,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 10901 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Lambert** — `2968, 3377, 0` facing north
      uuid `add30012-2131-4d9e-acba-25861f4a964a`
      Examine: "His sign has been corrected twice and is still wrong."
      Part: conversation `fal-protest`, lines 7, 18 and 29 of 31
      Walk: `ct walk 2968,3377,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 11011 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Felice** — `2964, 3377, 0` facing north
      uuid `add30013-4781-4a43-be75-4f9953524ff2`
      Examine: "She came for the cheering and has stayed for the cheering."
      Part: conversation `fal-protest`, lines 4, 15 and 26 of 31
      Walk: `ct walk 2964,3377,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 10902 (Protester), placard 42324 in the right hand, idle `CheerLoop`

- [ ] **Warin** — `2963, 3377, 0` facing north
      uuid `add30014-cf12-4358-971e-8237d4984270`
      Examine: "He has been on this protest longer than he has been on anything."
      Part: conversation `fal-protest`, lines 5, 16 and 27 of 31
      Walk: `ct walk 2963,3377,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 10906 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Wymond** — `2965, 3376, 0` facing north
      uuid `add30015-b52d-4400-91e4-88313575959c`
      Examine: "Furious, in a general way, about several things at once."
      Part: conversation `fal-protest`, lines 6, 17 and 28 of 31
      Walk: `ct walk 2965,3376,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 11011 (Protester), placard 42324 in the right hand, idle `AngryLoop`

- [ ] **Clement** — `2967, 3376, 0` facing north
      uuid `add30016-ae28-4b9f-a461-9c14227f9ea2`
      Examine: "He brought his own sign and his own grievance, and keeps them apart."
      Part: conversation `fal-protest`, lines 8, 19 and 30 of 31
      Walk: `ct walk 2967,3376,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 11004 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Old protester** — `2966, 3375, 0` facing north
      uuid `add30017-ba40-4378-9821-ee5b3f2792b7`
      Examine: "He joined the protest some centuries ago and sees no reason to leave now."
      Part: conversation `fal-protest`, lines 9, 20 and 31 of 31
      Walk: `ct walk 2966,3375,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 2987 (the Port Phasmatys ghost protester), placard 5399, idle `ProtestReady`

- [ ] **Benedict** — `2968, 3375, 0` facing north
      uuid `add30018-abf5-4d19-ad7f-ed3addbdc357`
      Examine: "He holds his sign at the angle that makes it hardest to read."
      Part: conversation `fal-protest`, lines 10 and 21 of 31
      Walk: `ct walk 2968,3375,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 11007 (Protester), placard 42324 in the right hand, idle `ProtestReady`

- [ ] **Mabel** — `2964, 3376, 0` facing north
      uuid `add30019-0fd6-474e-9c13-52223db83013`
      Examine: "She is here every day, for reasons that change by the hour."
      Part: conversation `fal-protest`, lines 11 and 22 of 31
      Walk: `ct walk 2964,3376,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: dressed as NPC 11008 (Protester), placard 42324 in the right hand, idle `ProtesterReady`

- [ ] **Dwarf multicannon** — `2966, 3372, 0` facing east
      uuid `add30020-af63-42d0-8657-9be149b21828`
      Examine: "A dwarf multicannon, brought along as an example of the problem."
      Part: none
      Walk: `ct walk 2966,3372,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: model 2328

- [ ] **Asgarnia flagpole** — `2963, 3378, 0` facing south
      uuid `add30021-bec5-4507-8684-27b69741f898`
      Examine: "The flag of Asgarnia, raised over the protest by somebody whose side it is on."
      Part: none
      Walk: `ct walk 2963,3378,0` STANDABLE open=NESW walls=---- (2026-10-14)
      Look: model 2281

The multicannon is a 3x3 object drawn centred on its tile, so it covers
`2965..2967, 3371..3373` in the grass strip south of the crowd; all nine of those tiles
are standable (`ct walk`, 2026-10-14), and the west loop passes two tiles west of it at
`x = 2963`.

### Falador: couples on two loops (region 11828)

Two `routes` in `11828.json`, each a closed loop that a pair walks side by side, one
on lane -1 and one on lane +1. Both were stepped as authored, exactly as the plugin
steps them, with `ct walk --path --loop` on 2026-10-14:

- `fal-square-park`: `2985,3371 2973,3378 2981,3378 2993,3371 2995,3374 3003,3377
  3006,3380 (pause 5) 2998,3377 2995,3368 3010,3362 2999,3363`, from the square's east
  edge into the park, out through its south-west gap and round past the east bank's
  north door. `PASS total steps=103 maxChebyshevFromStart(path)=25 tightSteps=6`; the
  tight steps are the park gap (`2994,3372`, `2995,3373`, `2995,3374`, `2996,3367`) and
  the turn at `3006,3380`. Two couples walk it half a lap apart (phases 0 and 53).
- `fal-square-west`: `2955,3379 2953,3379 2942,3375 2939,3386 2939,3360 2949,3357
  2951,3358 2960,3364 2963,3374 2956,3380`, from the square up and down the west street,
  east along the south wall and back up the alley to the square's south arm. `PASS
  total steps=89 maxChebyshevFromStart(path)=22 tightSteps=13`; the alley from
  `2951,3358` to `2960,3364` is one tile wide at `2955,3362`, so the pair close up there.
  One couple walks it.

Each couple talks in its own conversation, one line every 14 ticks: `fal-stroll-park`
(Gilbert and Hawise), `fal-stroll-bank` (Reynold and Matilda) and `fal-stroll-west`
(Elias and Sabine). Look for: the two walking abreast rather than through each other,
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

- [ ] **Sabine** — `2960, 3364, 0` facing north
      uuid `add30027-795f-4204-9261-f11059bdc4f5`
      Examine: "She likes the route for the protest, and the protest for the spelling."
      Part: conversation `fal-stroll-west`, lines 1, 3 and 5 of 5
      Walk: `ct walk 2960,3364,0` STANDABLE open=NE-W walls=---- (2026-10-14)
      Route: `fal-square-west`, phase 0, lane 1 (right); this tile is its anchor, a
      waypoint of the loop, not where it is drawn. Look: kit-built, `HumanWalk` / `HumanIdle`
