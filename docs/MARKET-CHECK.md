# Nostalgia scenes: the in-game check

185 figures, NOTICE item 21: the two markets of 2026-12-28 and the seven other scenes of
2026-12-30, which start at [Edgeville](#edgeville-the-wilderness-edge-12342json). The tiles, facings and outfits below come from
the region files. Nothing here has been seen in a live client yet.

Set up: **Nostalgia scenes** on, **Crowd density** `Crowded`, **Render distance** 30.

1. **On by default.** On a fresh profile the scenes are there without touching a setting. A profile that
   ran an earlier build of this branch keeps the "off" it saved, so tick it there.
2. **The switch.** Untick it in Falador: the sellers go at once. Tick: back within a few seconds.
   **The update line.** The first login prints one hot pink line in the chatbox. Log out and in: no second one.
   **PvP worlds.** On one, Edgeville's bank and ditch have no pker crowd, and its townsfolk are still there.
3. **Density.** Step `Sparse` to `Crowded`; each step only adds. The tier column says who.
4. **Bodies.** No missing legs or heads, no second head under a helm, hats sit on heads.
5. **Weapons and staffs** are in the hand and not in the floor.
6. **Lines** can be read, move as listed and are never all one seller's. A full scene keeps
   five calls up, plus haggles: is that too loud?
7. **Colours.** **Flashing nostalgia text** is on by default: the magenta `*` stays beside every coloured line.
8. **Haggles.** Both halves are there together and answer each other, in plain text. With
   **Stay for** at 30 or **Chance every** at 30 or less they only haggle, so check the hagglers'
   own effects at the defaults.
9. **Examine** ends "Not a real player." for everybody, and gives the price for priced goods.
10. **Frame rate** in Varrock at `Crowded`: `./run-windows.sh --timings`.

## Falador, north side (11828.json)

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Dharok seller | 2998, 3385 | Sparse | NPC 16606 | wave red |
| [ ] | Green hide seller | 2996, 3358 | Sparse | NPC 16618 | green |
| [ ] | Nature rune seller | 3005, 3351 | Sparse | NPC 3249 | plain |
| [ ] | Whip seller | 3007, 3390 | Sparse | dragon kit | wave |
| [ ] | Rune armour seller | 3004, 3365 | Sparse | NPC 6019 | plain |
| [ ] | Odd armour seller | 3007, 3365 | Normal | NPC 2659 | plain |
| [ ] | Third age seller | 2974, 3380 | Normal | NPC 1578 | wave2 glow1 |
| [ ] | Bandos seller | 2965, 3365 | Normal | NPC 8213 | flash1 |
| [ ] | Enchanted robe seller | 2984, 3378 | Normal | NPC 1575 | cyan |
| [ ] | Dark bow seller | 2963, 3376 | Normal | NPC 2643 | plain |
| [ ] | Blessed hide seller | 2977, 3376 | Normal | NPC 1576 | green |
| [ ] | Dragon full helm seller | 2967, 3373 | Normal | dragon kit | red |
| [ ] | Dragonfire shield seller | 2965, 3371 | Full | dragon kit | slide flash1 |
| [ ] | Vestment seller | 2974, 3365 | Full | NPC 8532 | white |
| [ ] | Black mask seller | 2995, 3378 | Full | NPC 2876 + model 15935 | plain |
| [ ] | Dragon axe seller | 2997, 3380 | Full | NPC 3653 | plain |
| [ ] | Berserker ring seller | 2998, 3374 | Full | NPC 4420 | shake |
| [ ] | Gnome scarf seller | 2991, 3373 | Full | NPC 2660 | scroll green |
| [ ] | Beret seller | 2997, 3370 | Full | NPC 500 | plain |
| [ ] | Obsidian seller | 3007, 3380 | Full | NPC 6019 | plain |
| [ ] | Fury seller | 3001, 3374 | Full | NPC 3246 | wave red |
| [ ] | Infinity seller | 3005, 3370 | Full | NPC 3470 | cyan |
| [ ] | Verac buyer | 2993, 3387 | Crowded | NPC 4420 | plain |
| [ ] | Cannonball seller | 3001, 3358 | Crowded | NPC 2882 | plain |
| [ ] | Law rune seller | 3007, 3358 | Crowded | NPC 1578 | scroll |
| [ ] | Whip buyer | 3004, 3391 | Crowded | NPC 16618 | plain |
| [ ] | Godsword buyer | 2970, 3366 | Crowded | trimmed rune kit | plain |
| [ ] | Elegant clothes swapper | 2979, 3380 | Crowded | NPC 2690 | plain |
| [ ] | Dark bow buyer | 2965, 3376 | Crowded | NPC 1157 | plain |
| [ ] | Ahrim seller | 2997, 3388 | Crowded | NPC 3470 | plain |
| [ ] | Black hide seller | 2996, 3363 | Crowded | NPC 2643 | plain |
| [ ] | Essence buyer | 3007, 3346 | Crowded | NPC 3246 | plain |
| [ ] | Bulk buyer | 3001, 3362, walks `fal-market-bank` | Normal | NPC 6019 | plain |
| [ ] | Window shopper | 2997, 3376, walks `fal-market-park` | Full | NPC 15605 | plain |

## Falador, north gate (11829.json)

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Dragon chain seller | 3006, 3393 | Sparse | dragon kit | glow1 |
| [ ] | Blue party hat seller | 2992, 3398 | Normal | NPC 6019 + model 187 | wave flash2 |
| [ ] | Red party hat buyer | 2987, 3398 | Crowded | NPC 2662 | plain |

## Falador, park side (12084.json)

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Shark seller | 3016, 3363 | Sparse | NPC 1790 | shake |
| [ ] | Ranarr seed seller | 3023, 3359 | Sparse | NPC 500 | plain |
| [ ] | Mystic seller | 3015, 3372 | Sparse | NPC 3249 | cyan |
| [ ] | Dragon legs seller | 3012, 3383 | Sparse | dragon kit | slide |
| [ ] | Dragon bones seller | 3009, 3360 | Sparse | NPC 3653 | plain |
| [ ] | Jewellery seller | 3010, 3357 | Sparse | NPC 2873 | scroll |
| [ ] | Glory seller | 3009, 3365 | Normal | NPC 1157 | wave glow3 |
| [ ] | Santa hat seller | 3013, 3389 | Normal | NPC 2873 + model 189 | flash1 |
| [ ] | Dragon scimitar seller | 3012, 3365 | Normal | dragon kit | red |
| [ ] | Key half seller | 3016, 3357 | Normal | NPC 2813 | plain |
| [ ] | Rock-shell seller | 3008, 3374 | Full | NPC 2661 | plain |
| [ ] | Robin hood hat seller | 3008, 3384 | Full | NPC 2643 | glow2 |
| [ ] | Saradomin armour seller | 3019, 3386 | Full | trimmed rune kit | plain |
| [ ] | Rune boots seller | 3012, 3378 | Full | NPC 1577 | plain |
| [ ] | Cavalier seller | 3014, 3377 | Full | NPC 15605 | plain |
| [ ] | Gilded armour seller | 3023, 3381 | Full | NPC 15693 | wave2 glow3 |
| [ ] | God page buyer | 3023, 3366 | Full | NPC 8532 | plain |
| [ ] | Price checker | 3014, 3357 | Full | NPC 3208 | plain |
| [ ] | Lobster seller | 3020, 3363 | Crowded | NPC 3688 | plain |
| [ ] | Ranarr seller | 3024, 3353 | Crowded | NPC 5832 | green |
| [ ] | Mystic buyer | 3010, 3370 | Crowded | NPC 1575 | plain |
| [ ] | Dragon boots seller | 3015, 3383 | Crowded | dragon kit | plain |
| [ ] | Halloween mask seller | 3009, 3388 | Crowded | NPC 2813 + model 3188 | wave flash3 |

## Varrock, west bank (12597.json)

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Death rune seller | 3196, 3442 | Sparse | NPC 3246 | wave |
| [ ] | Rune platebody seller | 3179, 3422 | Sparse | NPC 1577 | plain |
| [ ] | Lobby seller | 3176, 3430 | Sparse | NPC 1790 | shake |
| [ ] | Hide body seller | 3198, 3422 | Sparse | NPC 1576 | green |
| [ ] | Trimmed rune seller | 3179, 3411 | Sparse | trimmed rune kit | wave cyan |
| [ ] | Clean herb seller | 3176, 3442 | Sparse | NPC 8532 | plain |
| [ ] | Coal seller | 3189, 3422 | Normal | NPC 2882 | red |
| [ ] | Yew log seller | 3183, 3441 | Normal | NPC 3653 | slide |
| [ ] | Big bones seller | 3177, 3435 | Normal | NPC 2661 | plain |
| [ ] | Two-handed sword buyer | 3181, 3431 | Normal | NPC 2660 | plain |
| [ ] | Chaos rune seller | 3195, 3436 | Full | NPC 3249 | plain |
| [ ] | Rune scimitar seller | 3178, 3427 | Full | NPC 6019 | flash2 |
| [ ] | Swordfish seller | 3171, 3427 | Full | NPC 3688 | plain |
| [ ] | Mithril arrow seller | 3197, 3427 | Full | NPC 16618 | plain |
| [ ] | Gold-trimmed rune seller | 3183, 3417 | Full | NPC 16353 | scroll glow1 |
| [ ] | Vial buyer | 3178, 3446 | Full | NPC 500 | plain |
| [ ] | Iron ore buyer | 3184, 3422 | Full | NPC 2873 | plain |
| [ ] | Yew log buyer | 3183, 3436 | Full | NPC 1157 | plain |
| [ ] | Big bones buyer | 3175, 3436 | Full | NPC 2813 | plain |
| [ ] | Odds and ends swapper | 3189, 3428 | Full | NPC 2690 | plain |
| [ ] | Rune essence buyer | 3195, 3448 | Crowded | NPC 1578 | plain |
| [ ] | Plateskirt seller | 3179, 3418 | Crowded | NPC 15605 | plain |
| [ ] | Lobby buyer | 3173, 3431 | Crowded | NPC 3208 | plain |
| [ ] | Feather seller | 3198, 3424 | Crowded | NPC 2643 | plain |
| [ ] | Dragon med helm seller | 3178, 3406 | Crowded | trimmed rune kit | plain |
| [ ] | Newt seller | 3174, 3442 | Crowded | NPC 5832 | plain |
| [ ] | Runite ore seller | 3184, 3427 | Crowded | NPC 2876 | wave |
| [ ] | Bargain hunter | 3180, 3429, walks `var-market-west` | Normal | NPC 2876 | plain |
| [ ] | Browser | 3178, 3430, walks `var-market-east` | Full | NPC 2873 | plain |

## Edgeville, the Wilderness edge (12342.json)

A team getting ready at the ditch. `edge-team-talk` runs from `Sparse`. Nobody here is an indicator of anything: they never react to players.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Barrows pker | 3086, 3519 | Sparse | NPC 16606 | wave red |
| [ ] | Whip pker | 3088, 3519 | Sparse | dragon or trimmed rune kit | silent |
| [ ] | Team captain | 3093, 3519 | Sparse | dragon or trimmed rune kit | plain |
| [ ] | Hybrid pker | 3099, 3519 | Sparse | NPC 3249 | cyan |
| [ ] | Archer pker | 3089, 3517 | Normal | NPC 2643 | silent |
| [ ] | Food buyer | 3087, 3505 | Normal | NPC 16618 | plain |
| [ ] | Axe pker | 3095, 3519 | Normal | NPC 4420 | silent |
| [ ] | Pker with a dark bow | 3101, 3518 | Full | NPC 1576 | silent |
| [ ] | Rune pker | 3096, 3517 | Full | NPC 6019 | plain |
| [ ] | Loot carrier | 3095, 3505 | Full | NPC 2659 | plain |
| [ ] | Mage pker | 3092, 3505 | Full | NPC 1578 | silent |
| [ ] | Pure | 3085, 3516 | Crowded | NPC 1157 | silent |
| [ ] | Trimmed pker | 3097, 3506 | Crowded | dragon or trimmed rune kit | silent |
| [ ] | Watcher | 3099, 3505 | Crowded | NPC 2661 | silent |

## Falador, the Party Room (12084.json)

Guests waiting for balloons round the room. Dancers dance and cheer on the spot.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Party host | 3040, 3382 | Sparse | NPC 6019 + model 187 | wave flash1 |
| [ ] | Santa hat wearer | 3046, 3381 | Sparse | NPC 2873 + model 189 | silent |
| [ ] | Guest in robes | 3051, 3379 | Sparse | NPC 3470 | plain |
| [ ] | Guest in a mask | 3043, 3373 | Sparse | NPC 2813 + model 3188 | glow2 |
| [ ] | Whip wearer | 3043, 3379 | Normal | dragon or trimmed rune kit | silent |
| [ ] | Dancer | 3041, 3376 | Normal | NPC 15605 | silent |
| [ ] | Red hat hopeful | 3044, 3375 | Normal | NPC 2662 | plain |
| [ ] | Early guest | 3046, 3376 | Full | NPC 500 | silent |
| [ ] | Gilded guest | 3048, 3375 | Full | NPC 16353 | silent |
| [ ] | Guest with a full bag | 3051, 3376 | Full | NPC 2873 | plain |
| [ ] | Late guest | 3049, 3382 | Full | NPC 2813 | silent |
| [ ] | Robed guest | 3046, 3373 | Crowded | NPC 8532 | silent |
| [ ] | Second dancer | 3049, 3373 | Crowded | NPC 2660 | silent |
| [ ] | Guest by the door | 3045, 3370 | Crowded | NPC 1790 | silent |

## Draynor, the willows (12338.json)

Each cutter faces a willow and swings at it. Check that the axe meets the tree.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Willow cutter | 3082, 3237 | Sparse | townsfolk kit | plain |
| [ ] | Axe collector | 3090, 3235 | Sparse | townsfolk kit | silent |
| [ ] | Fire lighter | 3095, 3229 | Sparse | townsfolk kit | plain |
| [ ] | Woodcutter | 3089, 3231 | Sparse | townsfolk kit | plain |
| [ ] | Bank runner | 3092, 3238 | Normal | NPC 2659 | silent |
| [ ] | Log buyer | 3091, 3233 | Normal | NPC 5832 | plain |
| [ ] | Patient cutter | 3087, 3227 | Normal | townsfolk kit | silent |
| [ ] | Second fire lighter | 3096, 3230 | Full | townsfolk kit | silent |
| [ ] | Beginner with an axe | 3087, 3228 | Full | townsfolk kit | plain |
| [ ] | Idle cutter | 3093, 3230 | Full | NPC 2813 | silent |
| [ ] | Night cutter | 3086, 3232 | Crowded | townsfolk kit | silent |
| [ ] | Axe admirer | 3097, 3227 | Crowded | NPC 3653 | silent |

## Lumbridge, the cow field, south (12850.json)

`cow-field-beggar` runs from `Sparse`.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Hide buyer | 3251, 3262 | Sparse | NPC 5832 | plain |
| [ ] | Beggar | 3249, 3261 | Sparse | townsfolk kit | plain |
| [ ] | First day fighter | 3257, 3260 | Normal | townsfolk kit | silent |
| [ ] | Bone burier | 3260, 3263 | Normal | townsfolk kit | silent |
| [ ] | Generous stranger | 3251, 3261 | Normal | dragon or trimmed rune kit | silent |
| [ ] | Beef collector | 3249, 3258 | Full | NPC 3208 | silent |
| [ ] | Learning mage | 3259, 3258 | Full | NPC 1575 | silent |
| [ ] | Field regular | 3256, 3257 | Crowded | NPC 2813 | plain |

## Lumbridge, the cow field, north (12851.json)

The same crowd, in the next region file.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Hide collector | 3255, 3266 | Sparse | townsfolk kit | plain |
| [ ] | Cow fighter | 3258, 3269 | Sparse | NPC 6019 | silent |
| [ ] | Beginner archer | 3253, 3269 | Full | NPC 2643 | plain |
| [ ] | Tan runner | 3261, 3268 | Crowded | NPC 15605 | silent |

## Al Kharid, the bank and the tanner (13105.json)

Two runners loop `alk-hide-run` between the bank and the tanner, half a lap apart.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Leather seller | 3275, 3166 | Sparse | NPC 3653 | plain |
| [ ] | Hide runner | 3276, 3176, walks `alk-hide-run` | Sparse | NPC 1157 | plain |
| [ ] | Bar buyer | 3276, 3165 | Sparse | NPC 2882 | plain |
| [ ] | Smelter | 3276, 3184 | Sparse | townsfolk kit | plain |
| [ ] | Scimitar buyer | 3277, 3169 | Normal | NPC 6019 | plain |
| [ ] | Second hide runner | 3276, 3176, walks `alk-hide-run` | Normal | NPC 2660 | silent |
| [ ] | Jewellery maker | 3270, 3163 | Normal | NPC 2873 | plain |
| [ ] | Ore carrier | 3274, 3177 | Full | NPC 2659 | silent |
| [ ] | Toll complainer | 3277, 3178 | Full | townsfolk kit | plain |
| [ ] | Hide counter | 3271, 3164 | Full | NPC 5832 | silent |
| [ ] | Desert tourist | 3268, 3176 | Full | NPC 500 | silent |
| [ ] | Rune trader | 3276, 3162 | Crowded | NPC 3246 | plain |
| [ ] | Smith in training | 3270, 3176 | Crowded | NPC 8532 | silent |
| [ ] | Bank stander | 3274, 3162 | Crowded | NPC 2661 | silent |

## Catherby, the beach (11317.json)

Fishers face the water. One runner loops `cath-fish-run` to the bank.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Lobster fisher | 2835, 3432 | Sparse | townsfolk kit | plain |
| [ ] | Shark fisher | 2844, 3430 | Sparse | townsfolk kit | plain |
| [ ] | Raw fish seller | 2835, 3436 | Sparse | NPC 1790 | plain |
| [ ] | Swordfish fisher | 2848, 3429 | Sparse | townsfolk kit | silent |
| [ ] | Shore fisher | 2839, 3433 | Normal | townsfolk kit | silent |
| [ ] | Fish runner | 2839, 3432, walks `cath-fish-run` | Normal | NPC 16618 | silent |
| [ ] | Range hopeful | 2820, 3440 | Normal | NPC 2690 | plain |
| [ ] | Net caster | 2846, 3430 | Full | townsfolk kit | silent |
| [ ] | Certificate hunter | 2838, 3435 | Full | NPC 3688 | plain |
| [ ] | Food stocker | 2853, 3432 | Full | NPC 4420 | silent |
| [ ] | Beach idler | 2848, 3433 | Full | NPC 2813 | silent |
| [ ] | Quiet fisher | 2840, 3432 | Crowded | townsfolk kit | silent |
| [ ] | Bait collector | 2842, 3436 | Crowded | NPC 3208 | silent |
| [ ] | Beginner fisher | 2855, 3432 | Crowded | townsfolk kit | plain |

## Seers' Village, bank and maples (10806.json)

`seers-flax-haggle` runs from `Sparse`.

| | Who | Tile | From | Wears | Text |
|---|---|---|---|---|---|
| [ ] | Flax seller | 2723, 3486 | Sparse | NPC 1578 | plain |
| [ ] | Bowstring buyer | 2722, 3486 | Sparse | NPC 2643 | plain |
| [ ] | Maple cutter | 2721, 3500 | Sparse | townsfolk kit | plain |
| [ ] | Bow seller | 2727, 3486 | Sparse | NPC 3653 | plain |
| [ ] | Flax picker | 2719, 3486 | Normal | townsfolk kit | silent |
| [ ] | Second cutter | 2727, 3500 | Normal | townsfolk kit | silent |
| [ ] | Spinner | 2730, 3486 | Normal | NPC 3249 | plain |
| [ ] | Dragon trader | 2728, 3484 | Normal | dragon or trimmed rune kit | plain |
| [ ] | Santa hat trader | 2725, 3484 | Full | NPC 2873 + model 189 | wave |
| [ ] | Yew seeker | 2733, 3488 | Full | NPC 16618 | silent |
| [ ] | Third cutter | 2731, 3500 | Full | townsfolk kit | silent |
| [ ] | Courthouse visitor | 2733, 3494 | Full | NPC 500 | silent |
| [ ] | Camelot tourist | 2719, 3489 | Crowded | dragon or trimmed rune kit | silent |
| [ ] | Rune carrier | 2731, 3489 | Crowded | NPC 3246 | silent |
| [ ] | Bow stringer | 2721, 3484 | Crowded | NPC 2873 | silent |
| [ ] | Log carrier | 2724, 3499 | Crowded | NPC 2659 | silent |
