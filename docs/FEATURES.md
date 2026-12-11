# Combat Backport features

Backport of the Minecraft 1.9 combat update to 1.7.10. Values follow the vanilla 1.9+ source and are adapted, not
invented.

## Attack cooldown and weapon speed

- Recharge time for every vanilla and modded tool and weapon: swords, axes, pickaxes, shovels, hoes, and fists.
- Fist and item base speed of 2.5, or 8 ticks (0.4 s), so spam-clicking no longer lands full hits.
- Axe material speeds: wood and stone 0.8, iron 0.9, diamond and gold 1.0. Hoe speeds range from 1.0 to 4.0.
- Heuristics for modded weapons: rapiers, daggers, battleaxes, scythes, hammers, spears, and similar.
- Tinkers' Construct support: broadsword, longsword, rapier, dagger, cutlass, cleaver, battleaxe, scythe, frypan,
  battlesign, and others.
- Attack Speed is shown in item tooltips under the damage line, as in 1.9+.
- The cooldown resets when the hotbar slot changes or when an attack misses.
- Speed and damage can be overridden per item in the config.

## Shields

- Crafted from six planks of any type and one iron ingot.
- Right-click blocks a 180-degree frontal sector, absorbs 100% of incoming damage, and deflects arrows and projectiles.
- An axe disables the shield for 5 seconds (100 ticks) with a chance of 25% + 5% per Efficiency level, or 100% on a
  sprint attack.
- Repairable with any `plankWood` on an anvil.
- Banner patterns can be copied onto a shield at a crafting table while keeping the banner.
- Authentic 3D model, inventory sprite, and blocking sounds.
- Backhand support: the shield is placed in the offhand when Backhand is installed.

## Enchantments

- **Sweeping Edge I-III:** sweep damage reaches 50%, 67%, or 75% of the sword's base damage. The ID is configurable and
  checked for collisions, with a chat message on conflict.
- **Mending:** treasure enchantment from loot, fishing, and trading that repairs equipped damaged items with experience
  orbs (2 durability per 1 XP), with ID conflict protection.

## Health and hunger

- Rapid regeneration: 1 HP every 10 ticks (0.5 s) while saturation is available at full hunger (20).
- Normal regeneration: 1 HP every 80 ticks while saturation is at least 18.

## Combat rebalance

- Armor toughness reduces armor penetration from strong hits.
- Sharpness gives +1.0 damage at level I and +0.5 per following level.
- Protection follows the 1.9+ formula.
- Vanilla sword blocking on right-click is disabled in favour of shields.
- Netherite equipment from Et Futurum Requiem is supported.

## Damage and knockback scaling

- Partial charge scales damage as `damage * (0.2 + charge^2 * 0.8)`.
- Partial charge reduces knockback to 0.1x and cancels critical hits.
- A full charge (0.9 or more) deals full damage, normal or sprint knockback, and allows critical hits.

## Sweep attack

- Performed with swords at full charge (above 0.9), while standing on the ground and not sprinting.
- Deals splash damage (1.0 damage, half a heart, plus enchantments) to enemies within 1.0 block of the main target and
  pushes them away from the player.
- Uses the vanilla 1.9+ eight-frame sweep effect and the `player.attack.sweep` sound.

## First-person re-equip animation

- The hand and held item move up smoothly on attack recharge with the vanilla 1.9+ quadratic interpolation.

## Attack indicator

- Vanilla Mojang textures.
- Three modes: `CROSSHAIR` (under the crosshair, with a `+` marker when a target is in reach), `HOTBAR` (right of the
  hotbar), and `DISABLED`.
- Hidden while the HUD is hidden with F1.
- Angelica video settings gain a button that changes the mode in game.

## Configuration

File: `config/combatbackport.cfg`. Every option is also available in the in-game config screen.

| Option | Category | Default | Meaning |
| --- | --- | --- | --- |
| `attackIndicatorMode` | `client` | `CROSSHAIR` | `CROSSHAIR`, `HOTBAR`, or `DISABLED` |
| `enableItemReequipAnimation` | `client` | `true` | first-person re-equip animation |
| `enableAttackCooldown` | `combat` | `true` | attack cooldown |
| `enableSweepAttack` | `combat` | `true` | sword sweep attack |
| `enableDamageScaling` | `combat` | `true` | damage by charge |
| `enableKnockbackScaling` | `combat` | `true` | reduced knockback on partial charge |
| `enableAirSwingCooldown` | `combat` | `true` | reset cooldown on a miss |
| `enableItemSwitchCooldown` | `combat` | `true` | reset cooldown on hotbar switch |
| `customWeaponSpeeds` | `weapons` | empty | `modid:item_name=speed` |
| `customWeaponDamages` | `weapons` | empty | `modid:item_name=damage` |
| `customSweepItems` | `weapons` | empty | force sweep for `modid:item_name` |

## Compatibility

| Mod | Status | Integration |
| --- | --- | --- |
| UniMixins | required | mixin loader for the combat hooks |
| Backhand | recommended, optional | offhand shield and two-hand combat |
| Angelica | recommended, optional | attack indicator button in the video settings |
| Et Futurum Requiem | soft | duplicate Mending removal, netherite balancing |
| Not Enough Items | soft | banner-on-shield recipe |
| VillageNames | compatible | no generation or GUI conflicts |
| lwjgl3ify | recommended, optional | raw mouse input and high-refresh displays |
| Tinkers' Construct | supported | attack speed and damage for TiC weapons |
| Hodgepodge, GTNHLib | supported | vanilla fixes and rendering helpers |
