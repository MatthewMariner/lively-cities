# Set-piece check

**Status: no set-piece figure exists yet, so there is nothing on this list to walk.**
This file is the scaffolding: it says how the tiles are checked before they are
shipped, what that check cannot tell you, and the format every entry will take. Each
commit that adds `add3` records adds one entry per record in the same commit, and
`SetPieceCheckTest` turns the build red if it does not.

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

The rules that follow from it, which the shipped data is also held to by tests where
a test can hold them: no figure on a blocked tile; no two figures on one tile; no
figure on a route's path; nothing in a doorway; and every waypoint of a route within
32 tiles of the record that walks it.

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
- `Walk:` is the offline evidence for that tile, pasted from `ct walk`.

## The figures

No `add3` record ships yet. Entries will appear below, grouped by scene, as the
records are added.
