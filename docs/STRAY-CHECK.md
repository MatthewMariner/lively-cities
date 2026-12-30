# Stray check

The town strays (NOTICE item 20, 2026-12-06): fifty animals, four to six in each of the
nine cities, that give every town a stray dog or two, a cat or two and one local animal.
Each one is an `add4` record with `noEcho: true`, so it never seeds a Passer-by, and
none of them speaks in a conversation. This is the walk list for them, one entry per
record, in the same shape as `docs/SET-PIECE-CHECK.md`, and `StrayCheckTest` reads it
with the same parser (`FigureChecklist`) plus a check on each wander box.

What there is, per city:

- **Stray dogs** (nine): the game's own stray-dog bodies (models 18167 to 18170, the
  NPCs Stray dog 2902, 2922, 3829 and 3830), on `DogIdle` / `DogWalk`. Each wears a coat
  of its own, written down per entry: two are the game's palettes (2922's brindle,
  3830's dark brindle) and seven are new natural coats (greys, browns, sandy, tan,
  black and tan) on the same three recolour slots, 33, 49 and 24.
- **Small dogs** (nine): the game's 2026 house breeds (Corgi, Pug, Chihuahua, Border
  Collie) and Al Kharid's Jackal, each a different model in its own coat, on the 2018
  dog rig (`SmallDogIdle` / `SmallDogWalk`, framemap 1491).
- **Cats** (eighteen): the plain world cat (models 3010 and 3006, the NPCs Cat 1621,
  1622, 1624 and Black Cat 4780) at the game's own size (60/128, `scale` -0.47).
  Three coats are the game's own palettes (ginger 1621, black 1622 and 4780, which
  share one, blue-grey 1624); fifteen are new natural coats on the same slots (61, 16 and 127): charcoal,
  cream, tabbies, pale ginger, smoky brown. Nine wander on `KittenIdle` /
  `KittenWalk`; nine sleep on their tile on `CatSleep` (2159, the cat rig's own sleep,
  not `CatSit`).
- **Raccoons** (six, one per city except Varrock, Grand Exchange and Al Kharid):
  model 11724 on the shipped raccoon animations, Raccoon 1420's palette and five
  browns and greys of its three slots.
- **One local animal per city where it fits**: a red squirrel at the Grand Exchange,
  a crow at Edgeville, a brown hen at Lumbridge, seagulls at Draynor and Catherby (one
  in the model's own grey, one dark-backed), a small sandy lizard at Al Kharid, a
  mallard drake at Falador and a rat at Ardougne.

Colours are the game's 16-bit HSL (`hue << 10 | saturation << 7 | lightness`), and
every look is unique across the whole roster under the twin rule (`modelIds`,
`modelRecolorFind`, `modelRecolorReplace`).

## How the tiles were checked offline

With `ct`, the offline collision tool the other checklists quote (Skretzo's
collision map, OpenRS2 cache #2740), on 2026-12-06: `ct walk x,y,0` on every anchor,
which is the `Walk:` line, and on every tile of every wander box, which is the `Box:`
line. All fifty anchors and all box tiles came back `STANDABLE` with every edge open.
Every anchor is at least two tiles (Chebyshev) from every other shipped record's tile,
each box lies inside its record's own region and takes in no set-piece tile. To
re-check after a move, re-run `ct walk` on the new tile and on each tile of the box and
paste the anchor's line here.

## What the offline check cannot tell you

Whether a tile is inside a real NPC's usual spot, a shop table the map does not mark,
or a doorway people stand in; how the coats read on screen; whether a cat asleep on a
tile looks right there. Those need a person walking the list in a client.

## The format of an entry

```
- [ ] **Name** — `x, y, plane` facing south
      uuid `add40001-1a2b-4c3d-8e4f-0123456789ab`
      Examine: "One dry sentence."
      Part: none
      Walk: `ct walk 3173,3434,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3172, 3432` to `3175, 3435`, 16 tiles, every one `ct walk` STANDABLE (or: none)
      Look: source NPC (models; recolour find to replace; scale), coat; idle / move
      Where: why the tile was chosen
```

- name, tile, facing, uuid, `Examine:`, `Part:` and `Walk:` are read exactly as in
  `docs/SET-PIECE-CHECK.md` (the facing words: south 0, west 512, north 1024, east 1536);
- `Box:` has to be the record's `wanderBoxBL` and `wanderBoxTR`, or `none` for a stray
  that stays on its tile;
- `Look:` and `Where:` are for the person walking and are not checked.

**Do not "fix" a stray by deleting it.** Move it instead: every count it touches is
pinned.

## The strays

### Varrock

- [ ] **Cobble** — `3173, 3434, 0` facing south
      uuid `add40001-38f9-40e1-9161-e04f2de2d884`
      Examine: "Patrols the bank plaza and has never once made a deposit."
      Part: none
      Walk: `ct walk 3173,3434,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3172, 3432` to `3175, 3435`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 2922 (models 18168, 18170, 18167; recolour 33, 49, 24 to 5652, 5413, 6028), brindle, the game's own 2922 palette; DogIdle / DogWalk
      Where: Edge of the west bank plaza beside the trees, clear of the palace-road route and the bank queue.

- [ ] **Pickle** — `3237, 3464, 0` facing west
      uuid `add40002-c010-4609-87dc-7b3d3cb50e3d`
      Examine: "A small dog with a large opinion of the alley."
      Part: none
      Walk: `ct walk 3237,3464,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3236, 3463` to `3239, 3466`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Corgi 16549 (models 55847), the model's own red-and-white coat; SmallDogIdle / SmallDogWalk
      Where: Quiet north-east alley between buildings with a tree and a manhole nearby, well away from the square.

- [ ] **Soot** — `3211, 3385, 0` facing west
      uuid `add40003-1075-44a1-a5e0-c172c0b852e1`
      Examine: "Keeps to the alley and to its own counsel."
      Part: none
      Walk: `ct walk 3211,3385,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3210, 3384` to `3212, 3387`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1622 (models 3010, 3006; recolour 61, 16, 127 to 22, 10, 40; scale -0.47), charcoal; KittenIdle / KittenWalk
      Where: Narrow-ish alley beside house walls and a crate south of the east kids' yard; box stays two tiles off the house doors.

- [ ] **Marmalade** — `3170, 3443, 0` facing south
      uuid `add40004-ccff-4f84-9333-24c05ab9b3cd`
      Examine: "Asleep at the foot of the tree and in no hurry to be anywhere else."
      Part: none
      Walk: `ct walk 3170,3443,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 8105, 5916, 5673; scale -0.47), ginger, the game's own 1621 palette; CatSleep / KittenWalk
      Where: Curled against the tree at the west plaza edge, open ground, no stool or seat involved.

### Grand Exchange

- [ ] **Haggle** — `3146, 3505, 0` facing east
      uuid `add40005-456a-4d97-bb24-43dd1679052b`
      Examine: "Haggles for scraps with everyone who walks past, and wins."
      Part: none
      Walk: `ct walk 3146,3505,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3145, 3504` to `3148, 3507`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 3829 (models 18168, 18169, 18167; recolour 33, 49, 24 to 40, 58, 30), light grey; DogIdle / DogWalk
      Where: North-west corner of the plaza by the buildings and trees, far from the ring route and the booth queue.

- [ ] **Biscuit** — `3181, 3483, 0` facing west
      uuid `add40006-d118-428b-a480-06d50da38feb`
      Examine: "Waiting for an owner who has gone off to trade something."
      Part: none
      Walk: `ct walk 3181,3483,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3180, 3482` to `3183, 3485`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Corgi 16550 (models 61978), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: East side of the plaza near the tree and the east wall, south of the east-road route.

- [ ] **Sixpence** — `3161, 3471, 0` facing north
      uuid `add40007-e011-4467-87f4-ba3dc13e73db`
      Examine: "Walks the south edge of the plaza as though it held the lease."
      Part: none
      Walk: `ct walk 3161,3471,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3160, 3470` to `3163, 3473`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Black Cat 4780 (models 3010, 3006; recolour 61, 16, 127 to 12, 12, 33; scale -0.47), black, the game's own 4780 palette; KittenIdle / KittenWalk
      Where: South plaza strip against the building wall, clear of the ge-ring route at y=3477.

- [ ] **Dumpling** — `3189, 3508, 0` facing east
      uuid `add40008-cb1f-46be-b117-42817ef84910`
      Examine: "Asleep on the warm stone, and not for sale."
      Part: none
      Walk: `ct walk 3189,3508,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 8410, 8380, 8430; scale -0.47), cream; CatSleep / KittenWalk
      Where: North-east corner by a tree, open ground clear of Child's wander box.

- [ ] **Hobnob** — `3157, 3512, 0` facing south
      uuid `add40009-3780-4a3e-a5d1-cc7c57492eb5`
      Examine: "Checks the plaza's trees for a bargain."
      Part: none
      Walk: `ct walk 3157,3512,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3155, 3511` to `3158, 3514`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Squirrel 1416 (models 11723; recolour 4300, 7240, 61, 5173 to 5169, 7227, 49, 5161), red, the game's own 1416 palette; SquirrelIdle / SquirrelWalk
      Where: North-west by the trees at the building edge, far from the existing south squirrel.

### Edgeville

- [ ] **Scraps** — `3105, 3506, 0` facing south
      uuid `add40010-89d6-426d-b927-0578ca6fe591`
      Examine: "Fed by every adventurer who has just survived something."
      Part: none
      Walk: `ct walk 3105,3506,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3104, 3505` to `3107, 3508`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 2902 (models 18168, 18170, 18167; recolour 33, 49, 24 to 12, 6686, 6), black and tan; DogIdle / DogWalk
      Where: Open yard north of the bank beside the north building, clear of Sefa's box and the door at x=3101.

- [ ] **Truffle** — `3088, 3485, 0` facing north
      uuid `add40011-1926-4dba-a761-927486c931df`
      Examine: "Sniffs every boot that comes out of the bank."
      Part: none
      Walk: `ct walk 3088,3485,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3087, 3484` to `3090, 3486`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Pug 16558 (models 55851), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: Street south of the bank between the south buildings and the bank wall, a wide road not a one-tile path.

- [ ] **Mackerel** — `3081, 3504, 0` facing south
      uuid `add40012-5d21-4302-a048-555c965c1615`
      Examine: "Keeps an eye on the well queue, mainly the buckets."
      Part: none
      Walk: `ct walk 3081,3504,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3079, 3503` to `3082, 3505`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 7724, 6804, 7616; scale -0.47), brown tabby; KittenIdle / KittenWalk
      Where: West lane between two buildings by the well; box stays clear of the queue line at x=3085 and the well.

- [ ] **Pewter** — `3111, 3504, 0` facing east
      uuid `add40013-0bf8-4c77-a7c5-f1c631efe156`
      Examine: "Asleep in the sun, well away from the Wilderness ditch."
      Part: none
      Walk: `ct walk 3111,3504,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1624 (models 3010, 3006; recolour 61, 16 to 43175, 10304; scale -0.47), blue-grey, the game's own 1624 palette; CatSleep / KittenWalk
      Where: Open ground east of the bank yard beside a tree, away from the queue and seats.

- [ ] **Rummage** — `3118, 3511, 0` facing west
      uuid `add40014-82d9-4dc6-92da-9a017d0dae7a`
      Examine: "Has been through every bin in Edgeville and has views on all of them."
      Part: none
      Walk: `ct walk 3118,3511,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3117, 3510` to `3120, 3513`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 5272, 5276, 2217), the game's own 1420 palette; RaccoonIdle / RaccoonWalk
      Where: Open ground by the trees at the north-east edge of town, clear of Halla's box.

- [ ] **Gristle** — `3096, 3515, 0` facing north
      uuid `add40015-ed29-4e4a-a266-7dd8bf8f1c07`
      Examine: "Watches the ditch and everyone who steps over it."
      Part: none
      Walk: `ct walk 3096,3515,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Crow 2070 (models 26851), the model's own black; CrowPerch / CrowWalk
      Where: Road at the north edge of town beside a tree, near the Wilderness ditch.

### Lumbridge

- [ ] **Tatters** — `3209, 3239, 0` facing south
      uuid `add40016-51c9-4a79-84a2-1dfce423e649`
      Examine: "He has made the alley behind the general store his own and charges nobody rent."
      Part: none
      Walk: `ct walk 3209,3239,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3208, 3238` to `3210, 3240`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 3830 (models 18169, 18168, 18167; recolour 33, 49, 24 to 8720, 8481, 9096), dark brindle, the game's own 3830 palette; DogIdle / DogWalk
      Where: Grassy dead-end alley between the general store's back wall and the long wall to the south; out of every road.

- [ ] **Nutmeg** — `3235, 3219, 0` facing west
      uuid `add40017-84e0-49f6-8871-c2c661d0e7fe`
      Examine: "He sits through the whole service from the church lawn and has opinions about the sermon."
      Part: none
      Walk: `ct walk 3235,3219,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3234, 3218` to `3237, 3221`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Chihuahua 16543 (models 61972), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: Open lawn north of the church, away from the church doors and the castle-front fountain queue.

- [ ] **Pudding** — `3217, 3200, 0` facing south
      uuid `add40018-d292-41e5-aea7-d3186e1f5344`
      Examine: "She patrols the castle's back path and has never once been seen using the front door."
      Part: none
      Walk: `ct walk 3217,3200,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3216, 3200` to `3219, 3201`, 8 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1622 (models 3010, 3006; recolour 61, 16, 127 to 54, 6424, 80; scale -0.47), grey tabby; KittenIdle / KittenWalk
      Where: Narrow path along the castle's south wall, a 4x2 strip with no door onto it.

- [ ] **Old Tom** — `3250, 3258, 0` facing east
      uuid `add40019-cb24-4e2b-a6a0-88f1b55309b1`
      Examine: "He sleeps against the farm fence as if he had paid for the spot."
      Part: none
      Walk: `ct walk 3250,3258,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 7982, 5920, 5680; scale -0.47), pale ginger; CatSleep / KittenWalk
      Where: Verge of the farm road beside the fence; open ground, no stool needed for sleep.

- [ ] **Tinker** — `3244, 3236, 0` facing north
      uuid `add40020-a461-48bd-9d58-0e84db62ed30`
      Examine: "She has been washing the same stolen biscuit by the canoe station for some time."
      Part: none
      Walk: `ct walk 3244,3236,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3243, 3235` to `3246, 3238`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 5422, 5426, 6352), light brown; RaccoonIdle / RaccoonWalk
      Where: Dead trees and rocks by the canoe station on the riverbank, a plausible scavenging spot.

- [ ] **Mrs Pecks** — `3216, 3260, 0` facing east
      uuid `add40021-aac9-4521-a2cd-b4439e1f1f2e`
      Examine: "She is fairly sure the farm gate is there for her to wait beside and not to go through."
      Part: none
      Walk: `ct walk 3216,3260,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3215, 3259` to `3218, 3262`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Chicken 2804 (models 23905; recolour 6466, 6470, 6474 to 6577, 6697, 6817; scale -0.66), brown, the game's own 2804 palette; ChickenIdle / ChickenWalk
      Where: Grass lane beside the farm pen fence, two tiles from the gate, clear of the Grace route.

### Draynor

- [ ] **Gravy** — `3108, 3242, 0` facing south
      uuid `add40022-c054-4396-98d8-edbb8e454610`
      Examine: "He keeps to the lane behind the bank on the grounds that people there carry sandwiches."
      Part: none
      Walk: `ct walk 3108,3242,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3107, 3241` to `3109, 3243`, 9 tiles, every one `ct walk` STANDABLE (2026-12-30)
      Look: Stray dog 3829 (models 18168, 18169, 18167; recolour 33, 49, 24 to 6546, 6556, 6538), chocolate brown; DogIdle / DogWalk
      Where: Small grass court east of the bank between oak and hedge; not on any street.

- [ ] **Crumb** — `3073, 3247, 0` facing north
      uuid `add40023-6a74-4671-81bc-4ad3c60e30a8`
      Examine: "A small dog at the village edge, undecided about whether he belongs to anyone."
      Part: none
      Walk: `ct walk 3073,3247,0` STANDABLE, open edges N E S W (2026-12-30)
      Box: `3072, 3246` to `3074, 3248`, 9 tiles, every one `ct walk` STANDABLE (2026-12-30)
      Look: Border Collie 16546 (models 61976), the model's own patched coat; SmallDogIdle / SmallDogWalk
      Where: Grass at the market's west edge. His first box was sea, which the collision map calls open.

- [ ] **Smudge** — `3110, 3252, 0` facing west
      uuid `add40024-f230-4aea-8f6b-62cb17f934eb`
      Examine: "She has the village's back lane under what she calls supervision."
      Part: none
      Walk: `ct walk 3110,3252,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3108, 3251` to `3111, 3254`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Black Cat 4780 (models 3010, 3006; recolour 61, 16, 127 to 8, 8, 26; scale -0.47), black; KittenIdle / KittenWalk
      Where: Quiet nook between two houses, beside walls; no door opens onto the box.

- [ ] **Kipper** — `3077, 3247, 0` facing east
      uuid `add40025-a372-49fe-bf7b-27d43293eae8`
      Examine: "Asleep under the toy stall, which she regards as a tent."
      Part: none
      Walk: `ct walk 3077,3247,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1622 (models 3010, 3006; recolour 61, 16, 127 to 100, 70, 120; scale -0.47), pale grey and white; CatSleep / KittenWalk
      Where: Open ground beside the toy stall at the west end of the market street, off the road.

- [ ] **Rascal** — `3081, 3240, 0` facing south
      uuid `add40026-12bf-4729-b272-06c72964000b`
      Examine: "He was last seen with a stolen sandwich and still looks proud of it."
      Part: none
      Walk: `ct walk 3081,3240,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3080, 3239` to `3082, 3242`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 5282, 5286, 7360), grey-brown; RaccoonIdle / RaccoonWalk
      Where: Tree pocket south-west of the bank under the willows, a natural raccoon haunt.

- [ ] **Gullible** — `3103, 3210, 0` facing north
      uuid `add40027-69c4-4411-8cf8-0210e02535d6`
      Examine: "It has been told there are no chips here and has not believed a word of it."
      Part: none
      Walk: `ct walk 3103,3210,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3101, 3209` to `3104, 3212`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Seagull 1338 (models 26874), the model's own grey and white; SeagullIdle / DuckWalk
      Where: Bank of the stream south of the village, two tiles from the water; Draynor has no jetty.

### Al Kharid

- [ ] **Dune** — `3278, 3164, 0` facing west
      uuid `add40028-1b46-41ef-8039-7635cae3a9f4`
      Examine: "A dog who has decided the palace wall casts the best shade in town."
      Part: none
      Walk: `ct walk 3278,3164,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3277, 3162` to `3280, 3166`, 20 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 2922 (models 18168, 18170, 18167; recolour 33, 49, 24 to 8498, 8510, 8614), sandy; DogIdle / DogWalk
      Where: Wide street between the bank block and the palace wall, a 4x5 box on open sand.

- [ ] **Dusty** — `3307, 3176, 0` facing north
      uuid `add40029-21f4-41bf-8175-c9af82d62096`
      Examine: "Half desert jackal and half street dog, and the desert half is losing."
      Part: none
      Walk: `ct walk 3307,3176,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3306, 3175` to `3309, 3178`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Jackal 4185 (models 26260), the model's own sandy coat; SmallDogIdle / SmallDogWalk
      Where: Open desert lane east of the palace, between the palace wall and the cacti.

- [ ] **Saffron** — `3279, 3181, 0` facing south
      uuid `add40030-5ef4-4ead-9317-e568e7db3a68`
      Examine: "She walks the market street as if she were owed a cut of the kebabs."
      Part: none
      Walk: `ct walk 3279,3181,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3278, 3180` to `3281, 3182`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 9010, 6818, 6580; scale -0.47), sandy ginger; KittenIdle / KittenWalk
      Where: Market street south-west of the palace, east of the kebab shop door (the box starts a tile clear of it).

- [ ] **Pasha** — `3310, 3163, 0` facing north
      uuid `add40031-6876-45e2-be04-c1cb22368438`
      Examine: "Asleep in a patch of sun against the wall, ignoring a perfectly good shade."
      Part: none
      Walk: `ct walk 3310,3163,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1624 (models 3010, 3006; recolour 61, 16 to 43182, 10310; scale -0.47), light blue-grey; CatSleep / KittenWalk
      Where: Sunny strip against the palace annex wall on the east lane, clear of the curtain doorway.

- [ ] **Skink** — `3301, 3181, 0` facing south
      uuid `add40032-a8aa-4fd8-8e48-05f524c84a1d`
      Examine: "A small lizard that does a press-up every time you look at it."
      Part: none
      Walk: `ct walk 3301,3181,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3300, 3180` to `3303, 3182`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Small Lizard 463 (models 9831; recolour 10644, 10529, 10407, 10526, 10650, 334 to 7960, 7962, 9125, 6563, 7585, 4407; scale -0.31), sandy, the game's own 463 palette; LizardIdle / LizardWalk
      Where: Sunny edge of the south street near the cacti, east of the well queue.

### Falador

- [ ] **Fudge** — `2999, 3387, 0` facing south
      uuid `add40033-3af6-4cee-b1c3-07789f43cd7e`
      Examine: "Treats the park flowerbeds as his own."
      Part: none
      Walk: `ct walk 2999,3387,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2998, 3386` to `3001, 3389`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 3830 (models 18169, 18168, 18167; recolour 33, 49, 24 to 5658, 5418, 6030), warm brindle; DogIdle / DogWalk
      Where: Park lawn north of the square, clear of the benches on y 3390 and the picnickers at 2994-2997.

- [ ] **Bramble** — `2966, 3368, 0` facing north
      uuid `add40034-00fa-4e4b-92da-21711f9ea537`
      Examine: "A small, hopeful dog working the street south of the square."
      Part: none
      Walk: `ct walk 2966,3368,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2965, 3366` to `2968, 3369`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Pug 16559 (models 61985), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: Wide south road below the square, east of the west loop (x 2963) and clear of the statues at y 3364.

- [ ] **Mabs** — `2984, 3384, 0` facing west
      uuid `add40035-16da-4c79-9ee3-df65bcec1e5f`
      Examine: "A blue-grey cat doing her rounds of the park."
      Part: none
      Walk: `ct walk 2984,3384,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2983, 3383` to `2986, 3386`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1624 (models 3010, 3006; recolour 61, 16 to 42148, 10298; scale -0.47), dark blue-grey; KittenIdle / KittenWalk
      Where: Lawn at the west end of the park by the benches at x 2981; box stays east of the benches.

- [ ] **Clover** — `2996, 3360, 0` facing east
      uuid `add40036-d6bd-4d10-8e77-e2d15ea1f518`
      Examine: "Asleep in the sun and daring anyone to move him."
      Part: none
      Walk: `ct walk 2996,3360,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 9556, 8626, 9452; scale -0.47), cream and tan; CatSleep / KittenWalk
      Where: Open grass at the foot of the south wall beside the lone tree at 2998,3358, well off the park route.

- [ ] **Ruckus** — `3005, 3355, 0` facing east
      uuid `add40037-9b55-41f5-928e-97caaa62f932`
      Examine: "A raccoon casing the lawn behind the bank."
      Part: none
      Walk: `ct walk 3005,3355,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3004, 3354` to `3007, 3357`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 38, 44, 70), grey; RaccoonIdle / RaccoonWalk
      Where: Quiet lawn by the east bank's back wall, in the south-east corner of the region.

- [ ] **Waddles** — `3006, 3378, 0` facing west
      uuid `add40038-ccb7-4f91-969e-2d40c730499d`
      Examine: "Has wandered up from the park pond with opinions about the flowerbeds."
      Part: none
      Walk: `ct walk 3006,3378,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `3005, 3377` to `3007, 3379`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Drake 2004 (models 26873), the model's own mallard colours; DuckIdle / DuckWalk
      Where: East end of the park lawn, the nearest 11828 ground to the pond (the pond itself is region 12084, which is not a Falador region).

### Catherby

- [ ] **Barley** — `2804, 3433, 0` facing east
      uuid `add40039-33c6-400f-9617-0d7658653e01`
      Examine: "Lives off whatever falls off the charter ship's crates."
      Part: none
      Walk: `ct walk 2804,3433,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2803, 3432` to `2806, 3435`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 3829 (models 18168, 18169, 18167; recolour 33, 49, 24 to 7592, 7604, 7708), tan; DogIdle / DogWalk
      Where: Courtyard between the bank and the dock, beside the crate at 2805,3431.

- [ ] **Haddock** — `2851, 3430, 0` facing south
      uuid `add40040-42be-4f68-b127-5b6e8a73051d`
      Examine: "Smells faintly of fish and is proud of it."
      Part: none
      Walk: `ct walk 2851,3430,0` STANDABLE, open edges N E S W (2026-12-30)
      Box: `2850, 3429` to `2852, 3431`, 9 tiles, every one `ct walk` STANDABLE (2026-12-30)
      Look: Chihuahua 16544 (models 61974), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: Dry sand on the eastern beach. He shipped at 2831,3430, which is sea: the collision map calls it standable (issue #14).

- [ ] **Toffee** — `2827, 3438, 0` facing north
      uuid `add40041-7138-49ca-b025-4b98abbf801c`
      Examine: "A ginger cat who knows which stalls sell fish."
      Part: none
      Walk: `ct walk 2827,3438,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2826, 3437` to `2828, 3439`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 7078, 6040, 5798; scale -0.47), deep ginger; KittenIdle / KittenWalk
      Where: The back street behind the beach wall, near the fishing shop.

- [ ] **Pippin** — `2808, 3434, 0` facing south
      uuid `add40042-9d43-4951-919d-e96e81b49059`
      Examine: "A tabby cat sleeping off a herring."
      Part: none
      Walk: `ct walk 2808,3434,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Cat 1621 (models 3010, 3006; recolour 61, 16, 127 to 7604, 7706, 8522; scale -0.47), light brown tabby; CatSleep / KittenWalk
      Where: Open flagstones east of the dock courtyard, in front of the bank wall but clear of its doors and the gap at x 2804.

- [ ] **Pilfer** — `2832, 3451, 0` facing north
      uuid `add40043-d565-4c20-8479-29a60c8e303a`
      Examine: "A raccoon helping itself to the fishing shop's bins."
      Part: none
      Walk: `ct walk 2832,3451,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2831, 3450` to `2833, 3452`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 6436, 6440, 7372), warm brown; RaccoonIdle / RaccoonWalk
      Where: Open yard behind the fishing shop, beside the evergreens.

- [ ] **Gully** — `2790, 3429, 0` facing east
      uuid `add40044-f0cc-4961-b7b6-e5d65f5004db`
      Examine: "Squawks at the bay and at anyone holding a fish."
      Part: none
      Walk: `ct walk 2790,3429,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2789, 3428` to `2792, 3431`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Seagull 1338 (models 26874; recolour 10287, 10295 to 10268, 10274), dark-backed; SeagullIdle / DuckWalk
      Where: The shore of the dock bay among the bullrushes, west of the crate courtyard.

### Ardougne

- [ ] **Mudge** — `2642, 3368, 0` facing west
      uuid `add40045-50ab-4792-b761-00bd6a817792`
      Examine: "Guards the farm well and nothing else."
      Part: none
      Walk: `ct walk 2642,3368,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2641, 3367` to `2644, 3369`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Stray dog 3830 (models 18169, 18168, 18167; recolour 33, 49, 24 to 8, 6818, 4), black and tan, darker; DogIdle / DogWalk
      Where: Beside the farm well and haystack on the north farm.

- [ ] **Scamper** — `2620, 3256, 0` facing east
      uuid `add40046-bdf3-42ab-8a26-85691196c2bf`
      Examine: "A scruffy mutt that follows the zoo's carts for scraps."
      Part: none
      Walk: `ct walk 2620,3256,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2619, 3255` to `2622, 3257`, 12 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Pug 16560 (models 61984), the model's own coat; SmallDogIdle / SmallDogWalk
      Where: The road east of the zoo well, past the tree at 2617,3254 and the queue tiles at x 2607-2611.

- [ ] **Sooty** — `2613, 3242, 0` facing south
      uuid `add40047-7856-4556-899d-2a633d9d4029`
      Examine: "A scruffy dark cat watching the sewer valve for rats."
      Part: none
      Walk: `ct walk 2613,3242,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2612, 3241` to `2615, 3244`, 16 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Cat 1622 (models 3010, 3006; recolour 61, 16, 127 to 6292, 6282, 6306; scale -0.47), smoky brown-black; KittenIdle / KittenWalk
      Where: Meadow just east of the sewer valve at 2611,3242, south of the zoo road.

- [ ] **Dozy** — `2627, 3383, 0` facing east
      uuid `add40048-35da-409b-ac2a-ccae04e65f68`
      Examine: "A black cat asleep beside the haystack, taking up all the warm bit."
      Part: none
      Walk: `ct walk 2627,3383,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: none, it stays on its tile
      Look: Black Cat 4780 (models 3010, 3006; recolour 61, 16, 127 to 14, 10, 40; scale -0.47), black, a touch lighter; CatSleep / KittenWalk
      Where: Open ground by the haystack at 2625,3384, outside the barn wall (x 2628).

- [ ] **Filch** — `2627, 3390, 0` facing west
      uuid `add40049-e1ca-40fe-b9ce-4a13ce353727`
      Examine: "A raccoon that has found the barn's sacks."
      Part: none
      Walk: `ct walk 2627,3390,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2626, 3389` to `2628, 3391`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Raccoon 1420 (models 11724; recolour 5161, 5165, 7240 to 4254, 4258, 6206), dark brown; RaccoonIdle / RaccoonWalk
      Where: North-west corner of the barn among the hay bales and sacks.

- [ ] **Squeak** — `2650, 3369, 0` facing north
      uuid `add40050-97cd-4a49-b868-7e46b9ce3700`
      Examine: "A rat that has found the farm's grain."
      Part: none
      Walk: `ct walk 2650,3369,0` STANDABLE, open edges N E S W (2026-12-06)
      Box: `2649, 3368` to `2651, 3370`, 9 tiles, every one `ct walk` STANDABLE (2026-12-06)
      Look: Rat 2492 (models 9610; recolour 8741 to 6312), grey-brown; RatIdle / RatWalk
      Where: Beside the grain sacks at 2647,3366-3367 on the farm.
