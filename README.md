# Combat Backport

Backport of modern Minecraft combat to 1.7.10 on Minecraft Forge. Mechanics follow Minecraft 26.4 where the 1.7.10 API
allows it; where 1.7.10 lacks the required data for damage type tags, item components, or the 26.4 render pipeline, the
1.9.4 behaviour is used.

Combat Backport adds attack cooldowns and weapon speed, shields, Sweeping Edge and Mending, the modern health and armor
rebalance, the modern health HUD effects, modern hunger exhaustion, damage and knockback scaling, sweep attacks, Swing
Through Grass, Backhand offhand shield support, the first-person re-equip and sweep animations, and the attack
indicator. See `docs/FEATURES.md` for the full feature and config list.

## Requirements

Combat Backport targets Minecraft 1.7.10 with Forge 10.13.4.1614. Every entry below is mandatory.

| Dependency | Minimum version | Manual download |
| --- | --- | --- |
| Minecraft Forge | 10.13.4.1614 | [Forge 1.7.10 downloads](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html) |
| MBUI | 2.1.0 | [GitHub releases](https://github.com/MarryBye/MBUI-1.7.10-GMRS/releases) |
| UniMixins | 0.3.2 | [Modrinth](https://modrinth.com/mod/unimixins) |

UniMixins provides the mixin loader and MBUI provides the configuration screen library. Both are mandatory. Download
the MBUI release jar from its GitHub releases page and place it in the `mods/` folder.

Optional: Backhand, Et Futurum Requiem, Not Enough Items, Tinkers' Construct, VillageNames.

## Installation

### From a release

1. Download `CombatBackport-<version>-1.7.10-GMRS.jar` from
   [Releases](https://github.com/MarryBye/CombatBackport-1.7.10-GMRS/releases). The plain jar is the playable one; the
   `-dev` and `-sources` jars are not.
2. Put it in the `mods/` folder of the instance.
3. Install Forge 10.13.4.1614 and add MBUI and UniMixins from the table above to the same `mods/` folder.
4. Start the game.

### From source

1. Install JDK 25. The build pins it in `.java-version` and `gradle/gradle-daemon-jvm.properties`.
2. Build the mod:

   ```bash
   ./gradlew build
   ```

3. The playable jar is written to `build/libs/` as `CombatBackport-<version>-1.7.10-GMRS.jar`. Gradle resolves the
   dependencies from `dependencies.gradle` using JitPack and remote Maven repositories; assets are part of the
   repository, so the build downloads nothing else. Do not place dependency jars in `libs/`.
4. `./gradlew runClient` starts a development client with the dependencies already on the classpath.

## Credits

Combat Backport by MarryBye. The mechanics follow Minecraft 26.4 where possible and Minecraft 1.9.4 otherwise.

## Licence

See `LICENSE`.
