# Nostalgia markets: the in-game check

89 figures, NOTICE item 21, added 2026-12-28. The tiles, facings and outfits below come from
the region files. Nothing here has been seen in a live client yet.

Set up: **Nostalgia markets** on, **Crowd density** `Crowded`, **Render distance** 30.

1. **Off by default.** On a fresh profile neither market is there.
2. **The switch.** Tick it in Falador: sellers appear within a few seconds. Untick: gone at once.
3. **Density.** Step `Sparse` to `Crowded`; each step only adds. The tier column says who.
4. **Bodies.** No missing legs or heads, no second head under a helm, hats sit on heads.
5. **Weapons and staffs** are in the hand and not in the floor.
6. **Lines** can be read, move as listed and are never all one seller's. A full market keeps
   five calls up, plus haggles: is that too loud?
7. **Colours.** Tick **Flashing market colours**: the magenta `*` stays beside every coloured line.
8. **Haggles.** Both halves are there together and answer each other, in plain text. With
   **Stay for** at 30 or **Chance every** at 30 or less they only haggle, so check the hagglers'
   own effects at the defaults.
9. **Examine** gives the goods, the price and "Not a real player."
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
