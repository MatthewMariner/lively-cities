# Maintenance: after an OSRS update

How to check that the dataset still resolves against the current game cache, and what
to do when it does not. The build and run commands are in the
[DETAILS.md](DETAILS.md#development); the update runbook for the Plugin Hub is
[SUBMISSION.md](SUBMISSION.md).

## Checking the dataset still resolves

The predecessor to this plugin ("Citizens") died this way: an August 2024 OSRS
update renumbered player-model cache ids, most of its citizens broke visually,
the hub disabled the plugin over the resulting "who is this man with no legs"
confusion, and — although a contributor quietly fixed the ids over a year
later — the hub listing was never revived. The dataset here addresses game
content the same way theirs did: by raw numeric cache id (`modelIds`) and by
animation name resolved to a numeric id (`idleAnimation`/`moveAnimation`, and each
entry of an `animationCycle`, via `LivelyAnimation`). **Run this after every OSRS update that could renumber
cache content** — new NPC/model/animation releases, and especially anything
described as reworking existing models.

There are two checks, because only one of them can run without a live client.

### 1. The offline dataset audit — runs on every `./gradlew test`

No client needed. `ModelIdAuditTest`, `LivelyAnimationTest`, `CacheIdAuditTest`
and `RegionDataLoaderTest` already assert, over the shipped JSON alone:

- every `modelIds` entry is positive and not implausibly large (see
  `CacheIdPlausibility` for where the ceiling comes from)
- every entity has either a `modelIds` array or an `npcAppearanceId`, and never
  neither — and never both, which would leave a hand-typed model list as dead
  weight (the `npcAppearanceId` wins when a record carries both)
- every `npcAppearanceId` is inside the same plausible range, which bites
  harder there: `gameval.NpcID`'s highest constant in 1.12.36 is 16346
- the dataset's distinct-model-id count is pinned (currently 362; 324 until the
  Falador set pieces brought two buckets, a multicannon and a flagpole, 328 until
  the women's chin 437, 329 until the town strays
  brought thirteen animal bodies, 342 until the nostalgia markets brought eleven
  pieces of armour and weapons, and 353 until Draynor's rework brought penguins,
  a Tree spirit, a troll and other animals) and its
  distinct-`npcAppearanceId` count is pinned (currently 49; 7 until the same set
  pieces dressed their protest as nine of the game's protesters, 16 until the markets
  wore 33 more) — if either test
  fails after you *intentionally* changed the dataset, update the pinned
  number in `ModelIdAuditTest`; if you did not touch the dataset, something
  else changed it. (The crowd at `Crowded` is 564 — 520 authored citizens
  plus 44 derived ones. The nostalgia scenes' 185 come on top while they are switched
  on, and seed nothing. It read 566 until
  Draynor was reworked later on 2026-12-30, 465 until 2026-12-30 added 101 townsfolk that seed
  nothing, 415 until the town strays added 50 citizens that
  seed nothing, 395 until Ardougne's market square added 20 citizens
  that seed nothing, 371 until the four other water queues added 24 citizens
  that seed nothing, 358 until the Draynor set pieces added 12 citizens
  that seed nothing and re-based "Corliss" onto a kit whose palette deals two ways
  where his old one dealt one, so he seeds a second echo; 344 until the Varrock set
  pieces added 14 citizens
  that seed nothing either, 319 until the Falador set pieces added 25 citizens,
  none of which seeds anything, and 320 until the 2026-10-14 head repair, when the farm
  woman "Hesper" stopped seeding two (a head painted a complexion cannot be dealt
  round a wardrobe), and 318 in the commit that made that change, until the face
  repaint that followed it moved three more seeds (a palette whose colours are all skin, or whose face
  and trim now match, has a rotation that crosses no boundary, and a palette with one
  skin tone among greys has none); it read 326 until the 2026-08-29 quality pass and
  briefly read 324 before that, which a note here once called a coincidence
  with the model-id count; it is not even that any more. The two are unrelated
  quantities and neither should ever be "corrected" to agree with the other:
  one is a property of the game cache and the other of the echo derivation)
- every animation name the dataset uses resolves in `LivelyAnimation`
- the whole dataset loads with zero skipped records

These catch authoring mistakes (a stray digit, an empty array, an unknown
animation name), but **they cannot tell you whether an id still resolves in
the current game cache** — that needs a live client, which the normal test
suite deliberately never has.

### 2. The cache-backed validator — `./gradlew auditCacheIds`

This is the real check, and the one to run after a suspected renumbering:

```
./gradlew auditCacheIds
```

This launches the same dev client `./gradlew run` does, with one extra system
property set. On startup, `LivelyCitiesPlugin` walks every distinct model id,
merged-object id, `npcAppearanceId` and animation id the shipped dataset
references and asks the live client (`client.loadModelData(id)`,
`client.getNpcDefinition(id)` and `client.loadAnimation(id)`) whether each one
still resolves — these calls are the only real ground truth, which is why this
cannot be a unit test.

An `npcAppearanceId` is checked through `NpcAppearance.resolve`, i.e. the same
code path the renderer uses, so "the lookup worked but the composition has no
models" counts as a failure rather than as a green id in front of an invisible
citizen.

The client does not need to be logged into a world; the cache is loaded before
the login screen. Watch the client log for a summary line
(`Lively Cities cache id audit: N model id(s) checked (M failing), ...`), then
open the full report:

```
~/.runelite/lively-cities/model-id-audit.txt
```

The report is a small, diffable, sorted plain-text file — commit it (or just
compare it by eye against a previous run) to see exactly what changed. It has
five sections: failing model ids, failing merged-object ids, failing NPC
appearance ids, failing animation ids, and a **known-permanent-null** section
for animation ids that are
*expected* to fail — currently just `BeeIdle=0`, because
`client.loadAnimation(0)` returns null by design (no frame lengths, not a Maya
animation), not because of a broken cache entry. A real regression never shows
up in that section; if `BeeIdle=0` starts appearing under failing ids instead,
that would itself be worth a second look.

**What a failure looks like:** one or more ids listed under "failing" that are
not in the known-permanent-null section. That id no longer resolves in the
current cache — the exact failure mode that killed Citizens.

**What to do about it:**

1. Note every failing id and which entities used it (grep `RegionData/*.json`
   for the id).
2. Work out the replacement id — usually by finding the equivalent NPC/object
   in-game and checking what it uses now (the in-game examine/right-click
   tools, or a cache browser, are the fastest way; this plugin does not ship
   its own id-lookup tool).
3. Update the affected `modelIds`/animation names in the region JSON.
4. Re-run `./gradlew test` (the offline audit will catch anything now
   implausible) and `./gradlew auditCacheIds` again to confirm the report is
   clean.
5. Commit the fix with the region files and a note of which ids changed and
   why — this is exactly the historical record the predecessor's manifest
   never got updated to reflect.

Never ship a fix without re-running `auditCacheIds`: gc's own fix for Citizens
was self-described as comprehensive only "for the most part," which is why
that check exists at all rather than trusting a manual diff.
