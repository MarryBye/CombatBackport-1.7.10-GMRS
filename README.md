# Combat Backport

Backport of the Minecraft 1.9 combat update to 1.7.10 on the GT New Horizons stack.

Combat Backport adds attack cooldowns and weapon speed, shields, Sweeping Edge and Mending, the 1.9+ health and armor
rebalance, damage and knockback scaling, sweep attacks, the first-person re-equip animation, and the attack indicator.
See `docs/FEATURES.md` for the full feature and config list.

## Requirements

- Minecraft 1.7.10, Forge 10.13.4.1614
- lwjgl3ify, UniMixins, GTNHLib, Hodgepodge, Angelica
- Config UI for the in-game settings screen

Optional: Backhand, Angelica, Et Futurum Requiem, Not Enough Items, Tinkers' Construct, VillageNames.

## Build

```bash
./gradlew build
```

The jar is written to `build/libs/`. Dependencies are declared in `dependencies.gradle`. Assets are part of the
repository under `src/main/resources/assets/`; the build downloads nothing.

## Credits

Combat Backport by MarryBye. The mechanics follow the Minecraft 1.9 combat update.

## Licence

See `LICENSE`.
