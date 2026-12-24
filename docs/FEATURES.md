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
- Attack Speed is shown in item tooltips under the damage line, as in 1.9+. The player also exposes the
  `generic.attackSpeed` attribute with base 4.0 so other mods can apply standard `AttributeModifier`s; the weapon table
  remains the base item speed source.
- The attack charge is evaluated once per valid attack. The cooldown resets immediately before `attackEntityFrom`, not
  when the attack is cancelled, and the server synchronizes the resulting tick count to the owner's client. The
  cooldown resets when the hotbar slot changes or another item appears in the selected slot; the server handles every
  `C09PacketHeldItemChange`, closing the one-tick `A -> B -> A` swap bypass. A swing at empty air resets it as well, as in
  1.9/26.4; `enableAirSwingCooldown` turns that off.
- Attack, shield, and hunger timers follow the real time of the server, 20 ticks per second. 1.7.10 updates a player
  once per movement packet, so a client that sends extra packets cannot recharge or regenerate faster. A server running
  below 20 TPS still charges attacks at the speed the attack indicator shows.
- The immunity of a target after a hit is shortened by the time a slow server has missed, for player melee attacks only.
- Speed and damage can be overridden per item in the config. The server sends its active combat, shield, Swing Through
  Grass, and custom item tables to connected clients as a runtime override that is restored when leaving the server.
- Combat sounds are played from the server: crit, knockback, sweep, strong, weak, and no-damage hits. A sprint hit plays
  the knockback and the strong sound, as in 26.4. While `combatSounds` of Et Futurum Requiem is on, that mod plays the
  sounds of landed hits and only the sweep, no-damage, and shield sounds come from Combat Backport. The sounds.json
  paths use the `combatbackport:` domain prefix.

## Shields

- Crafted from six planks of any type and one iron ingot.
- Blocks after a configurable delay, 5 ticks (0.25 s) by default, in a 180-degree frontal sector computed from yaw
  only, so looking up or down does not break blocking.
- Absorbs the configured fraction of damage, 100% by default, from non-bypassing sources, as in 26.4. When
  `shieldDamageReduction` is lower than 1.0, the residual damage is passed through the normal damage pipeline.
- Takes durability damage only from hits of 3 HP or more, using `1 + floor(damage)` (26.4 `BlocksAttacks` component).
  A broken shield is removed from the acting hand, main hand or Backhand offhand, with a single break sound.
- Bypassing sources follow the 26.4 `minecraft:bypasses_shield` tag as far as 1.7.10 can express it: unblockable
  sources (fall, drowning, starvation, magic, wither, void, fire ticks, suffocation), fire/lava, cactus, falling
  anvils/blocks. Explosions are blocked only from the front, using the position of the
  explosion; modded explosions without a known position are always blockable.
- Blocked arrows rebound once through the vanilla arrow logic and never ignite the player; burning arrows only apply
  fire after a successful hit.
- An axe disables the shield for the configured duration (100 ticks, 5 s, by default). By default, as in 26.4, an axe
  always disables the shield; with `axeAlwaysDisablesShield` off, the 1.9.4 chance formula applies: 25% + 5% per
  Efficiency level, 100% on a sprint attack. While disabled, the shield is lowered on both sides and cannot be raised
  again until the cooldown ends.
- Repairable with any `plankWood` on an anvil. The shield cannot be enchanted at an enchanting table in 1.9+/26.4; it
  can still receive Unbreaking and Mending from enchanted books on an anvil.
- Banner patterns can be copied onto a shield at a crafting table. The 3D model renders the banner base color and
  pattern layers, including the 26.4 pattern textures and legacy pattern ids such as `b`. Banner `Base` and pattern
  `Color` NBT values use the Et Futurum/1.7.10 order `0 = white ... 15 = black`, matching the 26.4 tint palette.
- 336 durability, as in 26.4. (1.9.4 used 337.)
- The legacy 1.7.10 sword-block 50% damage reduction is suppressed for shields, so hits that bypass the shield
  (for example from behind) deal full damage.
- A fully blocked hit does not move the attacker or the defender, as in 26.4. Hits ignored by creative mode or Peaceful
  difficulty do not wear the shield, and its durability uses the damage after difficulty scaling.
- A successful block plays only the shield block sound. Java Edition has no separate shield-model impact animation and
  does not apply a hurt flash/sound for a blocked hit (26.4 behaviour).
- A translucent cooldown overlay is drawn over shield slots in the hotbar and over the Backhand offhand slot.
- Authentic 3D model, inventory sprite, smooth raise/lower animation, and blocking sounds.
- The shield is held as in 26.4 in both hands, idle and raised, in first and third person: the renderer uses the
  display transforms of the 26.4 `shield` and `shield_blocking` models, and the raised arm turns inwards and follows
  the head like `HumanoidModel.poseBlockingArm`. The short raise and lower motion in first person is an addition,
  26.4 switches the model at once.
- Backhand support: the shield is placed in the offhand when Backhand is installed. The raised blocking hand is
  synchronized to tracking clients immediately, without waiting for the damage-blocking delay, and cleared on logout,
  death, respawn, and dimension change so other players see the shield pose correctly. Offhand use priority yields to context
  interaction items such as blocks, hoes, shears, flint and steel, buckets, leads, and name tags while keeping food,
  bows, throwables, fishing rods, two-handed weapons, and TiC special weapons on the main hand.

## Enchantments

- **Sweeping Edge I-III:** sweep damage bonus is 50%, 67%, or 75% of the weapon's base damage, as in 1.11.1+. The ID is
  configurable and checked for collisions, with a chat message on conflict. TiC attacks pass their actual base damage
  into the sweep calculation.
- **Mending:** treasure enchantment from dungeon and structure chests and fishing treasure, repairing equipped damaged items, including the
  Backhand offhand, with experience orbs (2 durability per 1 XP). A large orb or experience amount continues repairing
  the next damaged Mending item after one item is full. Mending is incompatible with Infinity and has ID conflict
  protection.
  When Et Futurum Requiem has its own Mending enabled, only that one exists and it does all repairs. Librarian trades are
  left to Villager Trades Backport.
- **Protection:** linear EPF without RNG, applied once in `EnchantmentHelper.getEnchantmentModifierDamage` and capped
  at 20 EPF. Protection gives 1 EPF per level, Fire/Blast/Projectile Protection 2, Feather Falling 3. A full
  Protection IV set gives 16 EPF (64% reduction); Feather Falling IV plus three Protection IV pieces reaches the 20
  EPF cap (80%).

## Health and hunger

- Rapid regeneration: every 10 ticks (0.5 s) at full hunger (20) with saturation available. As in 26.4, it spends at
  most 6 saturation and heals proportionally (`spent / 6` HP). Setting `fastRegenExhaustion` to 4.0 reproduces the
  1.9.4 rule (`spent / 4`).
- Normal regeneration: 1 HP every 80 ticks while hunger is at least 18, adding 6 exhaustion. Setting
  `normalRegenExhaustion` to 4.0 reproduces 1.9.4.
- Peaceful regeneration follows 26.4 `ServerPlayer.tickRegeneration`: every 20 ticks it restores 1 HP while hurt and adds
  1 saturation up to 20, and every 10 ticks it restores 1 hunger while food is below 20. The `naturalRegeneration`
  gamerule turns all of it off. Disabling `enableModernHungerRegen` restores the 1.7.10 240-tick heal and the original regeneration
  rules.
- The health HUD follows 26.4 `Hud` when `enableModernHealthHud` is on: hearts blink white on damage and healing, the
  regeneration effect moves one heart up by two pixels using a `ceil(maxHealth + 5)` cycle, and low-health wobble
  accounts for absorption hearts. Absorption is drawn as withered hearts while withered. The initial health sync on
  login and respawn does not blink. The renderer runs at low priority, preserves GL state, publishes the matching Post
  event, and can be turned off in MBUI so other health HUD mods can replace it. With Tinkers' Construct it draws up to 20
  maximum health; above that the coloured heart bar of Tinkers' Construct is used.
- As in 26.4, exhaustion is processed once per tick when it exceeds 4.0, and the shared regeneration timer is not reset
  when the mode changes.
- **Modern hunger exhaustion:** enabled by default, uses the 26.4 constants for attacks (`0.1`), jumps (`0.05`, sprint
  jump `0.2`), swimming/diving (`0.01`), walking (`0.0`), damage (`0.1`) and mining (`0.005`, including ice).
  Tinkers' Construct attacks use the same value. Disabling it restores
  the exact 1.7.10 values.

## Combat rebalance

- **Modern armor:** players and mobs use the 26.4 formula
  `damage * (1 - clamp(armor - damage / (2 + toughness / 4), armor * 0.2, 20) / 25)`. Diamond armor gives 2 toughness
  per piece, netherite 3. Armor durability is damaged by `max(1, floor(damage / 4))` per piece. Items implementing
  Forge `ISpecialArmor` run first through their Forge contract; remaining damage then goes through the 26.4 formula
  using the armor and toughness of the regular `ItemArmor` slots, so mixed sets keep both behaviours.
- Sharpness gives +1.0 damage at level I and +0.5 per following level.
- Protection follows the linear 1.9+/26.4 EPF formula.
- Vanilla sword blocking on right-click is disabled in favour of shields. Only plain `ItemSword` blocking and actual
  block actions are affected; modded swords with custom right-click abilities and other mods' blocking items keep
  working.
- Vanilla damage rebalance is limited to `minecraft` swords/axes/pickaxes/shovels and Et Futurum netherite tools.
  Modded weapons keep their original attack damage and custom attribute modifiers; they still receive attack speed and
  can be rebalanced explicitly through `customWeaponDamages`. NBT `AttributeModifiers` on an item stack are never
  overwritten. Modded item caches are keyed by item and metadata, and TiC ingots/parts are no longer mistaken for
  weapons.
- Netherite equipment from Et Futurum Requiem is supported.

## Damage and knockback scaling

- Partial charge scales damage as `damage * (0.2 + charge^2 * 0.8)`.
- Partial charge cancels critical hits and suppresses the sprint knockback bonus.
- Base knockback and the Knockback enchantment are unchanged by the charge, as in 1.9+.
- A full charge (above 0.9) deals full damage, normal or sprint knockback, and allows critical hits.

## Sweep attack

- Performed with swords at full charge (above 0.9), on the ground, not sprinting, and while the real horizontal
  movement per tick is below 2.5 times the movement speed attribute (26.4 rule). Server-side movement is tracked from
  actual position changes instead of `motionX/Z`, so sprinting and Speed II do not trigger sweep.
- Deals splash damage (1.0 damage, half a heart, plus Sweeping Edge multiplied by the weapon's base damage) to enemies
  within 1.0 block of the main target, scaled by attack charge.
- Damage is applied before knockback and knockback is applied only if the hit lands; creative players, teammates, the
  player's tamed pets, and targets beyond 3 blocks are excluded. Fire Aspect, Bane of Arthropods, and Thorns also apply to
  secondary targets, as in 26.4.
- Uses the vanilla eight-frame sweep effect, rendered as a camera-facing billboard, and the `player.attack.sweep`
  sound. A short horizontal first-person blade sweep is shown for the attacker's own sweep.
- Tinkers' Construct weapons use their actual tool damage for Sweeping Edge, and the post-attack cooldown handling does
  not double-scale or prematurely reset the cooldown.

## Swing Through Grass

- Left-clicking a passable non-solid block attempts to find an attackable entity through it within reach and before
  the first solid block. If one is found, the entity is attacked and the block is not broken; otherwise the vanilla
  block interaction runs and the grass breaks normally.
- Passable blocks are non-liquid blocks without a collision box, plus optional leaves and configured custom blocks.
  Leaves are controlled by `swingThroughLeaves` and are off by default.
- A voxel DDA ray trace checks every collision box added by `addCollisionBoxesToList` and stops at the first solid
  collision box, so entities behind walls, doors, glass, panes, fences, stairs, slabs, or other multi-box blocks cannot
  be hit. The client starts the ray at the camera eye position used by the vanilla pick ray, and the server applies
  the same line-of-sight check in `NetHandlerPlayServer.processUseEntity` to both the target center and eye height,
  allowing the normal 6-block reach only when no solid block lies between the attacker and the target.
- The crosshair `+` indicator is also shown for a target reachable through passable blocks.

## First-person animations

- The hand and held item move up on attack recharge with the 1.9.4 cubic interpolation (`charge^3`, step 0.4). The
  26.4 render pipeline does not exist in 1.7.10, so the 1.9.4 renderer logic is the fallback. The offhand Backhand
  renderer is left untouched, and main-hand slot changes update correctly for identical item types and re-equip on
  type changes in the same slot.

## Attack indicator

- Vanilla Mojang textures.
- Three modes: `CROSSHAIR` (under the crosshair, 17 px progress bar, with a `+` marker at full charge when a target is
  in reach and the cooldown period is longer than 5 ticks), `HOTBAR` (right of the hotbar, 19 px progress), and
  `DISABLED`.
- Progress widths and heights are clamped to the sprite dimensions. After drawing, the `Gui.icons` texture binding is
  restored so boss bars and other HUD elements keep the correct texture. The whole indicator is hidden when the attack
  cooldown is disabled or the HUD is hidden with F1.
- The `HOTBAR` indicator checks the Backhand offhand slot position and shifts if the slot would overlap.
- The mode is changed in the MBUI configuration screen.

## Compatibility

| Mod | Status | Integration |
| --- | --- | --- |
| UniMixins | required | mixin loader for the combat hooks |
| MBUI | required | MBUI configuration screen and Forge GUI factory |
| Backhand | optional | offhand shield, two-handed combat, offhand and third-person blocking sync |
| Et Futurum Requiem | soft | its Mending and hit sounds replace ours while enabled there, netherite balancing and tools, banners on shields |
| Not Enough Items | soft | banner-on-shield recipe |
| Villager Trades Backport | supported | sells Mending and Sweeping Edge books, its banners decorate shields |
| Oceans And Caves | supported | trident attack speed 1.1 without sweep |
| VillageNames | compatible | no generation or GUI conflicts |
| Tinkers' Construct | supported | attack speed, damage, sweep and Cleaver fatigue suppression |

Optional mod calls are isolated through `BackhandCompat`, reflection, or late mixins; no optional mod class is required
on a dedicated server.

## Configuration

File: `config/combatbackport.cfg`. Every option is also available in the MBUI in-game config screen, grouped by
category.

| Option | Category | Default | Meaning |
| --- | --- | --- | --- |
| `attackIndicatorMode` | `client` | `CROSSHAIR` | `CROSSHAIR`, `HOTBAR`, or `DISABLED` |
| `enableModernHealthHud` | `client` | `true` | 26.4 heart blink and regeneration HUD effect |
| `enableItemReequipAnimation` | `client` | `true` | first-person re-equip animation |
| `enableDebugLogging` | `client` | `false` | write diagnostic attack logs |
| `enableAttackCooldown` | `combat` | `true` | attack cooldown |
| `enableSweepAttack` | `combat` | `true` | sword sweep attack |
| `enableDamageScaling` | `combat` | `true` | damage by charge |
| `enableKnockbackScaling` | `combat` | `true` | suppress sprint knockback on partial charge |
| `enableAirSwingCooldown` | `combat` | `true` | reset cooldown on an air swing |
| `enableItemSwitchCooldown` | `combat` | `true` | reset cooldown on hotbar switch |
| `enableWeaponDamageRebalance` | `combat` | `true` | 1.9+ weapon and tool damage |
| `enableModernArmorSystem` | `combat` | `true` | 1.9+ armor formula with toughness |
| `disableSwordBlocking` | `combat` | `true` | disable vanilla sword blocking |
| `enableModernSharpness` | `combat` | `true` | 1.9+ Sharpness scaling |
| `enableModernProtection` | `combat` | `true` | 1.9+ linear Protection |
| `enableModernHungerRegen` | `combat` | `true` | 1.9+ saturation-based regeneration |
| `enableModernHungerExhaustion` | `hunger` | `true` | 26.4 exhaustion values |
| `fastRegenTickInterval` | `combat` | `10` | ticks between rapid regeneration heals |
| `normalRegenTickInterval` | `combat` | `80` | ticks between normal regeneration heals |
| `starveTickInterval` | `combat` | `80` | ticks between starvation damage ticks |
| `fastRegenExhaustion` | `combat` | `6.0` | exhaustion added by a full rapid heal (26.4; 1.9.4 is 4.0) |
| `normalRegenExhaustion` | `combat` | `6.0` | exhaustion per normal heal (26.4; 1.9.4 is 4.0) |
| `fastRegenMinFood` | `combat` | `20` | minimum food for rapid regeneration |
| `normalRegenMinFood` | `combat` | `18` | minimum food for normal regeneration |
| `enableShield` | `combat` | `true` | modern shield item and blocking |
| `enableSwingThroughGrass` | `combat` | `true` | attack through non-solid blocks |
| `swingThroughLeaves` | `combat` | `false` | also allow attacks through leaves |
| `swingThroughCustomBlocks` | `combat` | empty | extra passable blocks, `modid:block_name` |
| `enableShieldTuckAway` | `shield` | `true` | lower offhand shield while holding a two-handed or ranged weapon |
| `shieldBlockDelayTicks` | `shield` | `5` | ticks before a raised shield blocks damage |
| `shieldDamageReduction` | `shield` | `1.0` | fraction of damage blocked by a shield |
| `shieldDisableDurationTicks` | `shield` | `100` | ticks a shield is disabled after an axe hit |
| `axeAlwaysDisablesShield` | `shield` | `true` | axes always disable shields; false uses 1.9.4 chance |
| `customTwoHandedWeapons` | `shield` | empty | `modid:item_name` list of extra two-handed weapons |
| `customRangedWeapons` | `shield` | empty | `modid:item_name` list of extra ranged weapons |
| `enableSweepingEdgeEnchantment` | `enchantments` | `true` | Sweeping Edge enchantment |
| `sweepingEdgeEnchantmentId` | `enchantments` | `74` | Sweeping Edge enchantment ID |
| `enableMendingEnchantment` | `enchantments` | `true` | Mending enchantment |
| `mendingEnchantmentId` | `enchantments` | `75` | Mending enchantment ID |
| `customWeaponSpeeds` | `weapons` | empty | `modid:item_name=speed` overrides |
| `customWeaponDamages` | `weapons` | empty | `modid:item_name=damage` overrides |
| `customSweepItems` | `weapons` | empty | items forced to sweep, `modid:item_name` |
