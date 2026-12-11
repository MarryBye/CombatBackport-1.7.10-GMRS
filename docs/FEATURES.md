# Combat Backport features

Backport of modern Minecraft combat to 1.7.10. Values follow the 26.4 source where the 1.7.10 API allows it; when
1.7.10 lacks the required data (damage type tags, item components, the 26.4 render pipeline), the 1.9.4 behaviour is
used and recorded in the relevant section.

## Attack cooldown and weapon speed

- Recharge time for every vanilla and modded tool and weapon: swords, axes, pickaxes, shovels, hoes, and fists.
- Fist and item base speed of 4.0, or 5 ticks (0.25 s), so spam-clicking no longer lands full hits.
- Axe material speeds: wood and stone 0.8, iron 0.9, diamond and gold 1.0.
- Hoe material speeds: wood and gold 1.0, stone 2.0, iron 3.0, diamond 4.0.
- Heuristics for modded weapons: rapiers, daggers, battleaxes, scythes, hammers, spears, and similar.
- Tinkers' Construct support: broadsword, longsword, rapier, dagger, cutlass, cleaver, battleaxe, scythe, frypan,
  battlesign, and others.
- Attack Speed is shown in item tooltips under the damage line, as in 1.9+.
- The cooldown resets when the hotbar slot changes. An optional `enableAirSwingCooldown` can also reset it on a miss;
  it is off by default because 1.9/26.4 do not reset the cooldown on air swings.
- Speed and damage can be overridden per item in the config.

## Shields

- Crafted from six planks of any type and one iron ingot.
- Blocks after 5 ticks (0.25 s) of use, in a 180-degree frontal sector.
- Absorbs 100% of damage from non-bypassing sources, as in 26.4. (1.9.4 let 33% of melee damage through; the mod
  follows 26.4 here.)
- Takes durability damage only from hits of 3 HP or more, using `1 + floor(damage)` (26.4 `BlocksAttacks` component).
- Bypassing sources follow the 26.4 `minecraft:bypasses_shield` tag as far as 1.7.10 can express it: unblockable
  sources (fall, drowning, starvation, magic, wither, void, fire ticks, suffocation), fire/lava, cactus, falling
  anvils/blocks. Explosions are fully blockable.
- An axe disables the shield for 5 seconds (100 ticks) with a chance of 25% + 5% per Efficiency level, or 100% on a
  sprint attack (1.9.4 rule; 26.4 uses the item component). While disabled, the shield is lowered on both the server
  and the client, and cannot be raised again until the cooldown ends.
- Repairable with any `plankWood` on an anvil.
- Banner patterns can be copied onto a shield at a crafting table.
- 336 durability, as in 26.4. (1.9.4 used 337.)
- The legacy 1.7.10 sword-block 50% damage reduction is suppressed for shields, so hits that bypass the shield
  (for example from behind) deal full damage.
- A successful block plays only the shield block sound. Java Edition has no separate shield-model impact animation and
  does not apply a hurt flash/sound for a blocked hit (26.4 behaviour).
- Authentic 3D model, inventory sprite, and blocking sounds.
- Backhand support: the shield is placed in the offhand when Backhand is installed.

## Enchantments

- **Sweeping Edge I-III:** sweep damage bonus is 50%, 67%, or 75% of the sword's base damage, as in 1.11.1+. The ID is
  configurable and checked for collisions, with a chat message on conflict.
- **Mending:** treasure enchantment from loot, fishing, and trading that repairs equipped damaged items with experience
  orbs (2 durability per 1 XP), with ID conflict protection.

## Health and hunger

- Rapid regeneration: every 10 ticks (0.5 s) at full hunger (20) with saturation available. As in 26.4, it spends at
  most 6 saturation and heals proportionally (`spent / 6` HP). Setting `fastRegenExhaustion` to 4.0 reproduces the
  1.9.4 rule (`spent / 4`).
- Normal regeneration: 1 HP every 80 ticks while hunger is at least 18, adding 6 exhaustion. Setting
  `normalRegenExhaustion` to 4.0 reproduces 1.9.4.
- As in 26.4, exhaustion is processed once per tick when it exceeds 4.0, and the shared regeneration timer is not reset
  when the mode changes.

## Combat rebalance

- Armor toughness reduces armor penetration from strong hits.
- Sharpness gives +1.0 damage at level I and +0.5 per following level.
- Protection follows the 1.9+ formula.
- Vanilla sword blocking on right-click is disabled in favour of shields. Only `ItemSword` and TiC weapon block actions
  are affected; other mods' blocking items keep working.
- Netherite equipment from Et Futurum Requiem is supported.

## Damage and knockback scaling

- Partial charge scales damage as `damage * (0.2 + charge^2 * 0.8)`.
- Partial charge cancels critical hits and suppresses the sprint knockback bonus.
- Base knockback and the Knockback enchantment are unchanged by the charge, as in 1.9+.
- A full charge (above 0.9) deals full damage, normal or sprint knockback, and allows critical hits.

## Sweep attack

- Performed with swords at full charge (above 0.9), on the ground, not sprinting, and while horizontal movement is
  below 2.5x the movement speed attribute (26.4 rule; 1.9.4 uses a per-tick distance check).
- Deals splash damage (1.0 damage, half a heart, plus Sweeping Edge) to enemies within 1.0 block of the main target and
  pushes them away from the player.
- Uses the vanilla eight-frame sweep effect and the `player.attack.sweep` sound.

## First-person re-equip animation

- The hand and held item move up on attack recharge with the 1.9.4 cubic interpolation (`charge^3`, step 0.4). The
  26.4 render pipeline does not exist in 1.7.10, so the 1.9.4 renderer logic is the fallback.

## Attack indicator

- Vanilla Mojang textures.
- Three modes: `CROSSHAIR` (under the crosshair, 17 px progress bar, with a `+` marker at full charge when a target is
  in reach and the cooldown period is longer than 5 ticks), `HOTBAR` (right of the hotbar, 19 px progress), and
  `DISABLED`.
- Hidden while the HUD is hidden with F1.
- Angelica video settings gain a control that changes the mode in game. In Angelica 2.2.52 it is added by
  `MixinSodiumGameOptionPages` to the General page; `AngelicaIntegration` is a guarded fallback for future
  Celeritas-based versions.

## Configuration

File: `config/combatbackport.cfg`. Every option is also available in the in-game config screen.

| Option | Category | Default | Meaning |
| --- | --- | --- | --- |
| `attackIndicatorMode` | `client` | `CROSSHAIR` | `CROSSHAIR`, `HOTBAR`, or `DISABLED` |
| `enableItemReequipAnimation` | `client` | `true` | first-person re-equip animation |
| `enableAttackCooldown` | `combat` | `true` | attack cooldown |
| `enableSweepAttack` | `combat` | `true` | sword sweep attack |
| `enableDamageScaling` | `combat` | `true` | damage by charge |
| `enableKnockbackScaling` | `combat` | `true` | suppress sprint knockback on partial charge |
| `enableAirSwingCooldown` | `combat` | `false` | reset cooldown on an air swing (not vanilla) |
| `enableItemSwitchCooldown` | `combat` | `true` | reset cooldown on hotbar switch |
| `fastRegenExhaustion` | `combat` | `6.0` | saturation spent by a full rapid heal (26.4; 1.9.4 is 4.0) |
| `normalRegenExhaustion` | `combat` | `6.0` | exhaustion per normal heal (26.4; 1.9.4 is 4.0) |
| `customWeaponSpeeds` | `weapons` | empty | `modid:item_name=speed` |
| `customWeaponDamages` | `weapons` | empty | `modid:item_name=damage` |
| `customSweepItems` | `weapons` | empty | force sweep for `modid:item_name` |

## Compatibility

| Mod | Status | Integration |
| --- | --- | --- |
| UniMixins | required | mixin loader for the combat hooks |
| Backhand | recommended, optional | offhand shield and two-hand combat |
| Angelica | recommended, optional | attack indicator control in the video settings (legacy page mixin, Celeritas fallback) |
| Et Futurum Requiem | soft | duplicate Mending removal, netherite balancing |
| Not Enough Items | soft | banner-on-shield recipe |
| VillageNames | compatible | no generation or GUI conflicts |
| lwjgl3ify | recommended, optional | raw mouse input and high-refresh displays |
| Tinkers' Construct | supported | attack speed and damage for TiC weapons |
| Hodgepodge, GTNHLib | supported | vanilla fixes and rendering helpers |
