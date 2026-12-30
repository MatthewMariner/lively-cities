<div align="center">

# Lively Cities

**Gielinor's cities are empty. This fills them.**

Cosmetic townsfolk who stand, sit, work and wander through the streets of Old School
RuneScape — client-side, purely visual, and gone the moment you switch it off.

[![RuneLite](https://img.shields.io/badge/RuneLite-1.13.9-blue)](https://runelite.net)
[![Java](https://img.shields.io/badge/Java-11-orange)](https://runelite.net)
[![License](https://img.shields.io/badge/license-BSD--2--Clause-green)](LICENSE)
[![Tests](https://img.shields.io/badge/tests-796-brightgreen)](#development)

</div>

> [!TIP]
> **On the Plugin Hub.** Install it from inside RuneLite — the wrench icon, then **Plugin
> Hub**, then search for *Lively Cities*. There is also a
> [listing page](https://runelite.net/plugin-hub/show/lively-cities). To build it yourself
> instead, see [Development](#development).

<!-- SCREENSHOT: hero — Varrock square at Crowded density, mid-afternoon, no interface panels
     open. Wide, 16:9, showing several citizens at different distances. Save as
     docs/img/hero.png and replace this comment with:  ![Varrock square](docs/img/hero.png) -->

---

## What it does

Varrock square has a handful of guards and a general store. Falador's streets are bare.
Lumbridge is a castle with nobody in it. The world is beautifully built and almost entirely
unpopulated, and once you notice it you cannot stop noticing it.

Lively Cities adds **744 hand-placed figures** across **33 regions** — a fletching apprentice
working at her bench, a drunken peasant near the tavern, two thieves sitting on a wall in
Varrock, a squirrel, a rat, someone cooking over a fire. Some stand, some sit, some walk a
route. They talk occasionally. Every town also has its strays: a stray dog or two, a few
cats (some asleep where they lie) and an animal or two that belong to the place, like the
gulls on the Draynor and Catherby shores or a lizard in Al Kharid. 185 of them are the
[2007 nostalgia scenes](#settings), hidden until you ask for them. They are entirely local to your client: no packets, no server
load, and **nothing another player can see**.

| | |
|---|---|
| **744 entities** | 515 citizens + 185 nostalgia figures + 44 pieces of scenery |
| **111 wander**, 31 stroll, 558 stand still | the thirty-one walk fifteen fixed loops, most of them in couples; 5 of the 558 are `ScriptedCitizen` records whose script nothing runs — [see below](#known-limitations) |
| **10 places** | Varrock (152), Lumbridge (59), Falador (133), Al Kharid (73), Ardougne (98), Catherby (65), Draynor (55), the Grand Exchange (30), Edgeville (49), Seers' Village (30). Every one but Ardougne and the Grand Exchange includes nostalgia figures, who are off by default |
| **A colour per city** | Varrock's gold, Falador's white, Lumbridge's blue, Ardougne's red — measured off the game's own banners and armour. The other four liveried cities have no heraldry of their own, so their colours are named choices instead, and Edgeville has no livery at all |
| **566 at Crowded** | the 515 citizens at an optional density that adds 51 derived extras on top |

<!-- SCREENSHOT: a close-up of two or three citizens with distinct appearances, ideally one
     mid-walk. Save as docs/img/citizens.png and replace with:
     ![Citizens](docs/img/citizens.png) -->

---

## The side panel

There is a button in RuneLite's sidebar from the moment the plugin is switched on, unless you
turn **Show sidebar button** off in the settings. It shows the things a settings screen
structurally cannot.

<!-- SCREENSHOT: the side panel, taken while standing in Varrock so the header and at least
     one card carry live numbers, with the Places list and the hidden-and-muted section both
     visible. Save as docs/img/panel.png and replace this comment with:
     ![The side panel](docs/img/panel.png) -->

**Where you are, and what is actually up.** The place you are standing in, how many figures
the client has on screen this instant, how many of those are walking, how many are talking,
and how many the loaded scene covers in total. When a street looks thinner than you expected,
this is where you find out whether that is the render distance, the density dial, or a
checkbox you turned off a month ago.

**A card per place rather than ten identical tickboxes.** Each card says how many citizens
the dataset puts there and how many of them are on screen right now — and that second number
is not only for the place you are standing in, because the game keeps up to nine regions
loaded at once and the figures two streets over are as real as the ones in front of you.
Clicking a card makes exactly the write the settings screen's checkbox makes: they are one
setting shown twice, not two settings that can disagree.

**The way back from one Hide or one Mute.** Everyone you have hidden or muted gets a row —
their name, their city, and a restore for each override it carries. That was the gap worth
closing: hiding and muting are per citizen, and the only undo the plugin shipped undid all of
them at once, so taking back the one you regretted cost every other decision you had made.
Somebody who is both hidden and muted is one row with both restores on it. The names come out
of the dataset rather than out of whatever is loaded, so the citizen you silenced in Falador
is still named while you are standing in Varrock.

**The density dial where you can see it**, as four buttons instead of a dropdown three
sections into the settings.

The search box filters the places and the overridden citizens together, and clears with the ×.

**Opened at the login screen it still has something to say.** The ten places and their
rosters, the density dial, and everyone you have hidden or muted are all facts about the
plugin and your profile rather than about the session, so they are there before you log in.
Only the live figures are waiting for a world.

Nothing the panel does is invisible from the other side: every value it writes goes to the
same config key the settings screen reads.

---

## Settings

Everything is a dial, because the thing this plugin's predecessor got most complained about
was having none.

<!-- SCREENSHOT: the RuneLite config panel for Lively Cities, Cities section expanded so the
     checkboxes are visible. Save as docs/img/config.png and replace with:
     ![Settings](docs/img/config.png) -->

**Crowd density** — `Sparse` · `Normal` · `Full` · `Crowded`. Thinning is deterministic: the
same people are always the ones kept, so a street looks the same every time you walk down it
rather than reshuffling every login. `Crowded` goes the other way and adds derived extras.

**Nostalgia scenes** — off by default. Brings back 2007. A player-killing crowd at Edgeville's ditch, a drop
party at Falador's Party Room, woodcutters on Draynor's willows, Lumbridge's cow field, hide runners in Al
Kharid, fishers on Catherby's beach, flax and maples in Seers' Village, and the street markets: 58 sellers in
Falador, from the park to the east bank, and 27 around Varrock's west bank, with a buyer
walking each from `Normal` and a second from `Full`. They stand in dragon, trimmed rune, Barrows and dragonhide, a few in a party hat
or a santa hat, and call out goods at the prices of October and November 2007, haggling with each other
now and then. How many turn up follows **Crowd density**: 12, 24, 42 or 58 sellers in Falador and 6,
10, 20 or 27 in Varrock, and the goods each market was famous for are the last to go. They are off
by default because a crowd in player gear could be taken for one. Their names are their trade
("Whip seller"), Examine says what the item went for and that it is not a real player, and
none of them can be traded with. Every side panel card with a scene has the same switch.

**Show sidebar button** — on by default. Untick it and the button leaves RuneLite's sidebar
straight away; tick it and it comes back. Nothing else changes. With it off, the one thing you
cannot do is restore a single hidden or muted citizen, because that list lives in the panel;
**Unhide all citizens** and **Unmute all citizens** stay on the settings screen either way.

**Render distance** — 5 to 30 tiles, default 25. This is the dial that actually changes what
you see. Above about 16 tiles distant figures will sometimes pop in as the client recentres
its scene; that is a limit of how much world the game keeps loaded, not a bug, and the setting
says so.

**Overhead text** — a hard off switch, plus four dials behind it: how often anyone speaks,
how long a line stays up, and two that bound where the talking happens.
**Chatter distance** (1 to 30 tiles, default 15) is how close somebody has to be before they
will say anything, and it is deliberately tighter than the render distance, because a citizen
twenty tiles away is scenery.
**At most on screen** (1 to 12, default 3) is what stops a crowd becoming a wall of text:
Varrock square holds forty citizens, and at the tightest cadence the other dials allow, about
nine of them would be talking at any moment without it. It limits the random remarks only:
a scripted exchange between citizens is never cut off by it, because a dialogue that drops
lines reads as broken. Its lines still count towards the limit, so a random remark only starts
while the total, script included, is under it.
You can also mute one individual by right-clicking them, and
**Unmute all citizens** gives everybody their voice back — the same shape as Hide and
"Unhide all" below, and it unticks itself once it has been acted on. To give one person their
voice back rather than everybody, use the side panel (turn **Show sidebar button** on if you
have hidden it).

**Chatter colour** — `Magenta` (default) or `Yellow, like the game`, the first setting under
Chatter. Magenta is the plugin's own colour, the same as the right-click menu. Yellow draws
overhead lines in the game's overhead yellow so the street blends in, and keeps a small magenta
`*` in front of every line so a citizen can still be told from a real player. It applies on the
next frame, with no restart. The right-click menu stays magenta in both.

**Flashing market colours** — off by default. Lets some market sellers call out in the old red,
green, cyan, flashing and glowing text. The magenta `*` stays in front of every coloured line.
The old wave, shake, scroll and slide are there with this off or on. The market has its own
limit of five random calls at once, apart from **At most on screen** (the haggles are on top of both), and **Chance every**
slows its sellers too, though a full market keeps all five going until well past the default.

**The water queues notice queue-jumpers.** Six towns have a queue at their water: Falador's
pump, the south-west piece of Varrock square's fountain, Lumbridge's south fountain, and the
wells in Al Kharid, Edgeville and Ardougne. Fill a bucket, jug, vial, bowl, waterskin or
watering can there and the front of the line complains overhead, with the next person along
chiming in a moment later; come back within five minutes and they say it again, with feeling.
Each queue grumbles at most once every 30 seconds, only overhead in the chatter colour, never in
the chat box and never by name, and only when chatter could speak anyway: Overhead text off, a
mute, a hide, an unticked city or the chatter distance silences it too. Water anywhere else,
including Varrock's other three fountain pieces and Lumbridge's north fountain, gets no
reaction.

**10 city checkboxes** — turn any place off and its citizens vanish on the click, not on the
next region crossing.

**Friend cameos** — off by default, and staying that way. Six named, human-looking figures
standing as one crew on the north-west side of the Grand Exchange: caricatures of the author's
friends, posted up in a wedge facing the courtyard. A king in a crown and crimson plate stands
at the point with his arms folded; a White Knight with his sword on his shoulder and a Shayzien
soldier with folded arms are at his shoulders, a wizard and a sailor finish the two arms, and a
hooded rogue looking pleased with himself stands right behind the king, inside the V. Everything else in this plugin is a townsperson; a cluster of named humans at the
busiest bank in the game is the one thing here that could be mistaken for real players, so nobody
sees them unless they tick the box. They obey the Grand Exchange checkbox too, Examine says
outright that each is a likeness and not a player, and any of them can be hidden or muted
individually like any other citizen.

---

## It stays out of your way

This is the part that matters more than the citizens, and it is deliberate.

- **They never steal a click.** Every menu entry is deprioritised, so anything real sorts
  above them. Hold an item or a spell on your cursor and citizens produce no clickbox at
  all — you cannot misclick one while using an item on something.
- **Fake is obvious.** Their right-click target is a colour the game never uses for a real
  one, and Examine says outright what they are.
- **Nothing reaches the server.** No packets, no input generation, no interaction with real
  NPCs, objects or scene tiles. That is enforced structurally in the tests, not just
  asserted: the test client throws on every real-action call, so any code path reaching for
  one fails the build.
- **Don't like someone?** Right-click → **Hide**. It persists, the side panel lists everyone
  you have hidden with a restore each (it needs **Show sidebar button** on), and "Unhide all" brings them back in one go
  from the settings screen, with the button on or off.
- **It measures its own cost rather than promising there isn't one.** The clickbox — the
  expensive part — is computed when you right-click and never per frame, so the only
  per-frame work is sliding walking figures between tiles.
  Measured over 19,000 frames of ordinary play: **8µs at the 99th percentile**, about
  half a percent of one frame. That figure is from 2026-08-29, at 184 entities; the
  dataset held 311 after the 2026-09-01 livery pass, 388 after the Falador,
  Varrock and Draynor set pieces of 2026-10-14 and the four other water queues of 2026-10-15,
  held 408 after Ardougne's market square of 2026-12-05, and held 458 after the town strays
  of 2026-12-06 and held 547 with the nostalgia markets and holds 744 with the scenes and townsfolk of 2026-12-30, and it has not been re-measured — that needs a live client and is
  outstanding.
  `./gradlew runWithTimings` reproduces it.

<!-- SCREENSHOT: right-click menu on a citizen showing Examine / Hide / Mute below the real
     options, with the coloured target text visible. Save as docs/img/menu.png and replace
     with:  ![Right-click menu](docs/img/menu.png) -->

---

## Credits, and why this exists

Lively Cities is a successor to **[Citizens](https://github.com/gc/citizens)** by Magnaboy,
skeldoor, jebscape and Diabolickal — BSD-2 licensed, and genuinely good. It reached ~7,700
installs and a Jagex moderator publicly called the idea great.

Then an August 2024 game update renumbered player-model cache ids. Its citizens broke
visually, someone posted *"Who is this man? Why does he not have any legs?"*, the hub disabled
it, and although a contributor fixed the ids fourteen months later the listing was never
revived. The demand outlived the maintenance by well over a year.

**This plugin ships their placement dataset**, under their licence and with their notice
retained — that data is hundreds of hours of walking around Gielinor deciding where a person
should stand, and throwing it away would have been vandalism. See [NOTICE](NOTICE) for exactly
what is derived: the dataset, the animation-name table, the model lighting constants, and the
twenty-two modifications we have made to their data.

What is new is everything that stops it dying the same way:

- **`./gradlew auditCacheIds`** walks every cache id the dataset depends on and reports what
  no longer resolves. The failure that killed Citizens is now a diffable text file.
- **Partial models never render.** If some of a figure's parts fail to load, it does not
  spawn half-built — that is what "no legs" actually was.
- **New figures are dressed by NPC id, not by raw model id.** A record can carry
  `npcAppearanceId` and clone an existing NPC's models and colours instead of listing cache
  numbers nobody can look up. That is one indirection further from the geometry an artist
  reworks, it is a named constant in `gameval.NpcID`, and the audit above covers it — which
  is the whole reason to prefer it. The vendored figures keep their `modelIds`; the one
  exception is Rufus, who had no boots in his (see below).
- **New figures reuse cache ids wherever they can.** The 33 citizens added to the thin
  cities on 2026-08-29, and the 127 added on 2026-09-01, each wear a `modelIds` array
  copied whole out of a record already in the dataset. Distinct model ids: 324 before,
  324 after, 324 after that. A new number here is a new thing that can break on a game
  update, and neither pass added one — see [NOTICE](NOTICE) items 8 and 12. The Falador
  set pieces of 2026-10-14 added four, on purpose and counted: two buckets to carry to the
  pump, and a dwarf multicannon and a flagpole for the protest, because nothing already in
  the dataset could stand in for them. That figure is now 328 — see item 14 — and 329 since the women's chin 437, item 17.
- **A placement lint** checks each figure's theme against the region it stands in. It caught
  six citizens impersonating the Barrows Brothers above their own crypts; they were renamed
  to anonymous barrow wights, and the Barrows has since left the dataset entirely.
- **796 tests**, and every guard has been broken on purpose and watched fail. A test nobody
  has seen fail is a hypothesis.

---

## Known limitations

Stated plainly, because you will find them anyway.

- **The dataset is still lopsided, and it is ten places rather than twenty-four.**
  515 citizens for the whole game (the nostalgia figures aside), 89 of them in Varrock. It is a good deal less lopsided
  than it was — Varrock held 44% of the roster before the 2026-09-01 livery pass and held
  26% after it — but Varrock is still the flagship, and its centre is the one part of the
  map that pass could not add to: the densest thirty-tile window in the dataset is on
  Varrock square and already holds 91 authored entities against an object cap of 98 (all 98 with the markets on at
  `Crowded`). (The
  pass did add eight records to Varrock overall — seven in the church, region 12854, and
  one east of the east gate, region 13109 — just none of them in the square itself.)

  The five thinnest survivors were brought up to ten citizens each on 2026-08-29 — Al
  Kharid, Catherby, Falador, Ardougne and Draynor had three or four figures apiece before
  that, which reads as a quiet town rather than a populated one. **None of those 33 tiles
  has been walked in game.** Nothing offline can tell you whether a tile is walkable, so
  each new figure was placed within a few tiles of a placement the predecessor's authors
  made, or inside a wander box they drew; both are inferences, and a figure standing in a
  wall is the way they fail. Every one is listed with its tile in
  [docs/CITY-TOP-UP-CHECK.md](docs/CITY-TOP-UP-CHECK.md), with a Ground Markers import
  block, and that walk is the next thing this plugin needs.

  A second pass on 2026-09-01 added **127 more**, in every city but Varrock's centre, and
  gave each city a livery — a colour measured off its own banners, crest or guards, worn on
  the torso and legs of every generic townsperson standing in it. **None of those 127 tiles
  has been walked either**, and they are listed in
  [docs/CITY-LIVERY-CHECK.md](docs/CITY-LIVERY-CHECK.md) with their own Ground Markers
  block. Four of them — a Saradominist group inside Falador's church — stand roughly
  twenty-six tiles from the nearest tile anybody has stood on, which is the weakest
  evidence in either pass and is flagged as such.

  Even topped up, some cities are still populated somewhere other than where a player
  would look for them. Ardougne's market square has been covered since 2026-12-05: twenty
  figures shop at its stalls, gossip in the middle of it and walk two loops round it, besides
  the city's monastery, farm and Legends' Guild path. Its castle road, zoo, church and banks
  have had people since 2026-12-30, with their tiles in
  [docs/TOWNSFOLK-CHECK.md](docs/TOWNSFOLK-CHECK.md). The market's tiles were checked
  offline against a collision map and are listed in
  [docs/SET-PIECE-CHECK.md](docs/SET-PIECE-CHECK.md); none has been walked in game. Draynor now holds 36 citizens in
  two regions: 26 in region 12338, around Ned's house, the lanes beside it, the bank and the
  market, and 10 in region 12340, six in the manor grounds beside the Ghost's box and four at
  the manor gate. The 18 that predate the set pieces in 12338 are the thinnest evidence in
  either pass rather than vouched-for ground — that file shipped exactly one citizen,
  Sailor, and one piece of scenery before either pass touched it, so seventeen figures hang
  off those same two proven tiles, and `docs/CITY-TOP-UP-CHECK.md` and
  `docs/CITY-LIVERY-CHECK.md` between them say which two. On 2026-10-15 every Draynor tile
  was checked offline against a collision map, and the five figures that were standing in a
  wall, a bookcase, a tree, a fence or on a crate were moved a tile or two. Later the same
  day every other tile the two passes placed was checked the same way, and the thirty that
  stood inside a tree, a wall, a statue, a pew or the river were moved a few tiles too.
  The Grand Exchange's fifteen were then re-staged, also on 2026-10-15, from one figure to
  a tile into a queue at the north booth, two groups by the pillars and six walkers on two
  loops; those tiles were checked the same way and have not been walked in game either.

  Fifteen thinner places were removed outright on 2026-08-24 rather than shipped as they
  were: thirteen of the original twenty-four held one or two figures, and ticking "Canifis"
  to find one person there reads as a broken plugin, not as a sparse one. Those were
  Barrows, Piscatoris, the Ranging Guild, Camelot, Taverley, Castle Wars, the Farming Guild,
  the Lumber Yard, the Motherlode Mine, Otto's Grotto, Trollheim, Paterdomus, Canifis, Musa
  Point and Rimmington. Earning those places back with enough content to deserve a checkbox
  is content authoring, and it is the main work left.
- **Five figures are typed `ScriptedCitizen` and no script runs.** The vendored format has
  a `startScript` field naming a behaviour — `edgevilleSmith`, `gardenerScript`,
  `apothecaryScript`, `lumbridgeGardenerScript`, `testScript` — and this plugin parses it and
  executes nothing. There is no script engine here and none is planned. The five records
  (Eugene in Edgeville, the Assistant Apothecary and the Gardener in Varrock, Mike in
  Lumbridge, Emme in Varrock) therefore stand exactly where they were placed, playing their
  idle animation, indistinguishable in behaviour from the 553 `StationaryCitizen`s. The field
  is carried through the loader rather than dropped so that the shipped files stay a faithful
  copy of the format they came from — see `EntityRecord`, which says the same thing at the
  field. Anything a reader might think those five do, they do not.
- **A figure whose record was short a model is re-dressed rather than patched.** Rufus in
  Varrock square had no footwear model in his twelve — the record simply never carried one.
  Guessing which raw id to add could have given him a hat for feet, so he now wears
  `NpcID.FARMER1` (the game's own generic "Farmer") through `npcAppearanceId` instead. That
  replaces his whole appearance rather than patching it, so the twelve hand-picked ids and
  their six recolour pairs are gone; he reads as an ordinary farming trader now, complete,
  rather than as a distinctive barefoot one. He also stops seeding `Crowded` extras, because
  an NPC-dressed citizen has no record palette to re-deal — two ambient bodies fewer at
  that density than he would otherwise have contributed.
- **Twenty-nine figures sit down and nobody has checked what they sit on.** `Sitting`
  played on a tile with no bench under it renders as squatting in mid-air, and whether
  a seat is there is a question only a live client can answer — the dataset stores a
  tile, not what is on it. Their **poses** are deliberately left exactly as the
  predecessor authored them, because most were placed by someone standing in the room and
  a citizen genuinely sitting on a pub bench is good content. (Five of them — Thalindra,
  the Dark wizard, Nightfire, Dofur and Simon — did have their *walk* corrected, for the
  skeleton reason in [NOTICE](NOTICE); none of them moves, and none of them changed
  position or pose.) Every one is listed with its tile, pose and examine text in
  [docs/SEATING-CHECK.md](docs/SEATING-CHECK.md), together with thirteen more who *lean*
  rather than sit and have the same problem in a different shape — forty-two figures on
  one walk, with a Ground Markers import block covering all of them so the walk is a walk
  rather than a search.
- **One cameo's costume is an approximation, and it is the one wearing armour.** Peter
  wears `NpcID.CORSCURS_LORD_MARSHAL` — Lord Marshal Brogan's full Shayzien plate —
  because it is imposing with no bare skin anywhere in it. It is not a portrait: the
  brief was "a soldier", the constant is a named quest NPC, and nothing offline can ask
  a composition what it looks like. He replaced `NpcID.BARBARIAN`, which was picked for
  being the most muscular human body in the named constants and read on video as a naked
  man standing in the busiest bank in the game. If Brogan's plate turns out to read as
  "that specific quest NPC" rather than "a soldier", that is a costume change, not a bug.
- **"No trousers" had two causes, and both are now closed.** A figure with
  no trouser model is impossible — `BodySlotLintTest` asks the dataset whether every
  human has geometry at the shin, the hand and the floor. A figure whose trouser model is
  *painted the colour of a face* is a separate fault, and it shipped twice.

  The first pass, on 2026-08-30, refused one exact value: `4550`, the base colour the
  client substitutes for a player's face. It left seventeen records that paint the legs
  base a flesh-*class* tan, on the reasoning that most were dark leather browns and no
  categorical test separates "a brown trouser" from "a complexion". Playing at `Full` on
  2026-08-31 settled it: figures still looked trouserless. *Marlow*'s tan was one hue step
  and two lightness steps from the face colour.

  So the rule for the legs slot is now the whole gamut rather than the one value, and all
  seventeen were repainted — ten of them upstream's, disclosed as `NOTICE` item 11. The
  gamut is the plugin's own `CitizenEcho.isFlesh`, measured off 3,320 face recolours in the
  game's cache, so the lint and the `Crowded` derivation ask the same question. It is not
  widened to the other garment slots: the hair and boots bases are themselves inside the
  gamut, so the rule there would refuse the game's own colours, and a flesh-toned tunic is
  not what a player reads as nakedness. Fourteen torso slots still carry a tan, pinned by a
  test so the number cannot grow unnoticed. Six upstream records paint the face colour onto
  arm, hand and head geometry, which is where skin belongs, and were left alone.
- **A black head and a doubled head were the same blind spot, and now have a test.**
  The Ardougne farm people were not missing heads: their
  head model is authored in one colour, four records painted it near-black, and no test
  knew that model was a face. `BodySlots` now carries a measured table of the 29 head
  models, and `BodySlotLintTest` asks that every kit-built human wears one head and that
  its face slot is either untouched or a complexion that is not black (the gamut looks at
  hue and saturation only, so the face rule adds a lightness floor of its own, measured
  between the darkest complexion upstream ships and the black the farm shipped). Five
  upstream kits that wear two or more heads remain, named in the test so the list can only
  shrink. The 24 faces this project's own records had painted grey, crimson or white were
  repainted in the commit after it, in a different complexion each where they could be, and
  nothing of that kind is left.
- **Distant figures pop in** past ~16 tiles. See Render distance above.
- **Smoothing needs RuneLite's own Animation Smoothing plugin** turned on. With it off,
  nothing in the game interpolates — real NPCs included — so our figures look equally steppy.
- **The right-click guard has one layout it cannot see.** It suppresses citizen entries on
  interface clicks by looking for a "Walk here" option, and the minimap carries one of those
  too — so the minimap panel is excluded by its own on-screen rectangle instead, using
  RuneLite's own three component ids for it. The fourth layout, `TOPLEVEL_OSM`, has a
  different id and is not covered; RuneLite's own minimap-anchored overlays do not handle it
  either. On that layout a citizen projecting under the minimap can still be offered a
  (harmless, local) Examine.
- **Figures fill in over a few seconds rather than all at once**, and that is deliberate.
  Walking into a busy square asks the client to build a lot of models in one go, which used
  to cause a visible stutter, so the work is spread across ticks — nearest figures first.
  The densest corner of Varrock takes about seven seconds to finish arriving from cold.
  The measurements behind that trade, and the thresholds they were judged against, are in
  `FrameTimings`' javadoc and in `docs/SUBMISSION.md`.
- **Crowded adds derived figures, not authored ones.** They are silent, they do not wander,
  and they wear their source's colours rearranged. They are ambience, not characters.
  It adds 51 of them against 515 authored citizens, and it adds them unevenly: 21 in
  Varrock, 10 in Draynor, 9 in Falador, **none at all in Lumbridge or Ardougne**. That is a
  smaller and patchier setting than it was — it used to add 184 — because most of what it used
  to add was wrong, and it is a smaller share of the crowd than it was again because the
  authored half nearly doubled on 2026-09-01 while this half did not move. The 127
  figures that pass added derive nothing: a derived figure wears its source's colours
  rearranged, and rearranging a city's livery is exactly what a livery cannot survive. A derived figure only gets made now if its source's own palette can
  be rearranged without moving a skin tone onto a garment or moving the game's own face
  colour off the slot the author put it on, and if its source is not sitting on
  something, holding something, or lined up against a piece of scenery.
- **The nostalgia tiles have not been walked on either.** All 178 figures that stand were checked offline
  against the game's collision map, and one whose tile the live map will not vouch for is
  not shown. Prices come from archived 2007 price guides; an item with no price on
  record says "offer" rather than a made-up number.
- **The cameo tiles have not been walked on.** The six were first placed off the Grand
  Exchange's wiki map, and their crew's wedge (2026-10-15) has been checked offline against the
  game's collision map tile by tile, but nobody has stood there to look. To stop that becoming a figure inside a bank booth, a cameo
  is the one kind of authored figure whose tile has to pass the game's own collision map before
  it will render — so a bad tile means an absent cameo rather than a broken-looking one. If one
  of them never appears with the setting on, that is what happened; please report the tile.

## Found a bug?

Please open an issue — there are templates for [bug reports and feature
requests](../../issues/new/choose). The most useful bug report names **where you were
standing** and **what you expected instead**, since almost everything here is positional.

If it is a rendering problem, `~/.runelite/logs/client.log` filtered to `livelycities` is
usually decisive, and pasting it saves a round trip.

---

## Development

Built against RuneLite client **1.13.9**, targeting Java 11 bytecode. Requires a JDK ≥ 11;
the Gradle wrapper handles the rest. The version is pinned in `build.gradle` rather than
left as `latest.release`, so this number and the ones in `./gradlew test` stay true between
builds; bump it deliberately after an OSRS update, alongside the [cache id
audit](docs/MAINTENANCE.md).

```bash
./gradlew build            # compile and run the 796 tests
./gradlew run              # a dev client with the plugin loaded
./gradlew auditCacheIds    # dev client + walk every cache id (see below)
./gradlew runWithTimings   # dev client + measure our own frame cost (see below)

./run-windows.sh --audit    # the same walk, on a Windows-side client
./run-windows.sh --timings  # the same measurement, on a Windows-side client
```

### For reviewers

- **What it touches.** `RuneLiteObject`s built from cache model data (`loadModelData`,
  `mergeModels`, `loadAnimation`, `getNpcDefinition`); right-click entries created
  through `client.getMenu().createMenuEntry`, typed `MenuAction.RUNELITE`,
  deprioritised, and only while a menu is being opened over a citizen; two `Overlay`s,
  one for overhead text and one for the overhead prayer icons a few citizens wear (the
  game's own headicon sprites, through `SpriteManager`); one `NavigationButton` with a `PluginPanel`; settings through `ConfigManager`; a
  local `GAMEMESSAGE` through `addChatMessage` for what a citizen's own right-click
  options print. And one read of live game state beyond the player's tile: the inventory's
  `ItemContainerChanged`, for the counts of six kinds of water container, so that when one
  is filled within a tile of one of the six water queues' water, that queue can complain
  overhead. Only the last counts are kept, nothing is stored or sent, and the counts are
  forgotten on login, hop and logout.
- **What it does not do.** No network access; no file I/O in the shipped jar (a test
  scans `src/main` for filesystem APIs; the dataset is read off the classpath); no
  reflection; no threads of its own; no input generated or injected (besides the scene, the game
  state and its own right-click entries, the one game event it reads is the inventory change above); no interaction with real NPCs,
  objects or tiles — the test client throws on any real-action call, and on any request for
  an item container, so that event is the only way the inventory is seen. Nothing is read
  about other players.
- **Shutdown** deactivates every object and removes both overlays and the sidebar
  button, whether or not the setting had already hidden it. Objects the client still reports as registered are retained and retried
  rather than dropped.
- **Config group** `livelycities`. Keys have moved into named constants with their string
  values unchanged; none has been renamed.
- **Dataset provenance.** The placements are the BSD-2 licensed Citizens plugin's, with
  its notice retained and every modification listed in [NOTICE](NOTICE).
- **Tests** run headless against a fake client; nothing in the suite needs a game.

**On WSL, prefer the `run-windows.sh` forms.** The Gradle tasks launch a Linux-side client
whose `user.home` is `~`, so they read `~/.runelite/credentials.properties` rather than the
one the Jagex Launcher writes under `C:\Users\<you>\`. The result is a client logged in as a
stale character that relaunching in the launcher cannot fix — and since RuneLite refreshes
that token on startup, the file looks current. `run-windows.sh` copies the Windows
credentials in every run, and is faster besides.

`run-windows.sh` builds in WSL and launches the client natively on Windows using RuneLite's
own bundled JRE — faster than WSLg, and no Windows JDK needed. It defaults to an isolated
`user.home` so your real profiles are never written to.

### Where the two reports are written from

Both `auditCacheIds` and `runWithTimings` write a file, and neither of them ships. The
*measuring* and the *auditing* are in `src/main` — counters, the cache walk, and the plain
text they produce. The *writing* is in `src/test/java`, in a second RuneLite plugin
(`LivelyCitiesDevReportsPlugin`) that only the dev tasks above ever load, because all three
run on `sourceSets.test.runtimeClasspath`. Nothing changes about the tooling; it simply is
not in the jar the Plugin Hub builds.

That split is there because the hub's automated reviewer will not look at a plugin that does
file I/O — see [docs/SUBMISSION.md](docs/SUBMISSION.md#no-filesystem-writes-in-the-shipped-jar)
for the maintainer's own words and the two PRs they come from. What can be checked, and is
checked by a test, is narrow and literal: **no class in `src/main` names a filesystem API.**
The dataset is still read with `getResourceAsStream` off the classpath, which is not a
filesystem access and which the plugin cannot ship without.

### After an OSRS update

The predecessor plugin died when a game update renumbered cache ids and nobody noticed.
The offline dataset audit runs on every `./gradlew test`; the cache-backed one is
`./gradlew auditCacheIds` against a live client. What each checks, how to read the
report, and what to do about a failing id are in
[docs/MAINTENANCE.md](docs/MAINTENANCE.md).

---

<div align="center">
<sub>Cosmetic and local. Sends nothing to the server. Not affiliated with Jagex.</sub>
</div>
