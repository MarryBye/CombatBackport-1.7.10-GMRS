package com.marrybye.combatbackport.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.BackhandCompat;
import com.marrybye.combatbackport.compat.EtFuturumCompat;
import com.marrybye.combatbackport.compat.TwoHandedCompat;
import com.marrybye.combatbackport.network.CombatPacketHandler;
import com.marrybye.combatbackport.network.PacketShieldCooldown;
import com.marrybye.combatbackport.network.PacketSweepAttack;
import com.marrybye.combatbackport.network.PacketSyncCooldown;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;

public class CombatManager {

    public static final CombatManager INSTANCE = new CombatManager();

    private static final Map<Entity, Long> SHIELD_BLOCKED_ATTACKERS = Collections
        .synchronizedMap(new WeakHashMap<Entity, Long>());
    private static final ThreadLocal<Boolean> APPLYING_PARTIAL_BLOCK = new ThreadLocal<Boolean>();

    /**
     * Executes the modern sweep attack around the primary target.
     *
     * @param charge     attack strength used for the main hit, in [0.0, 1.0]; 26.4 scales the sweep damage by it
     * @param baseDamage base attack damage used by Sweeping Edge
     */
    public static void performSweepAttack(EntityPlayer player, Entity primaryTarget, ItemStack weapon, float charge,
        float baseDamage) {
        if (!Config.enableSweepAttack || player == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || primaryTarget == null
            || primaryTarget.boundingBox == null) {
            return;
        }

        double reach = 1.0D;
        AxisAlignedBB box = primaryTarget.boundingBox.expand(reach, 0.25D, reach);
        List<EntityLivingBase> list = player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);

        float sweepScale = Config.enableDamageScaling ? MathHelper.clamp_float(charge, 0.0F, 1.0F) : 1.0F;
        float sweepDamage = 1.0F; // Standard vanilla Minecraft 1.9+ sweep attack base damage (1 point / 0.5 hearts)
        if (CombatBackport.sweepingEdgeEnchantment != null && weapon != null) {
            int sweepLevel = EnchantmentHelper
                .getEnchantmentLevel(CombatBackport.sweepingEdgeEnchantment.effectId, weapon);
            if (sweepLevel > 0) {
                // Modern 1.11.1+ Sweeping Edge ratio: level / (level + 1)
                float ratio = (float) sweepLevel / (float) (sweepLevel + 1);
                if (baseDamage <= 0.0F) {
                    baseDamage = (float) player.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue();
                }
                // 26.4 uses the base damage after the attack strength scaling of the main hit.
                sweepDamage += ratio * getScaledDamage(baseDamage, charge);
            }
        }
        // 26.4 multiplies the whole sweep damage by the attack strength scale of the main hit.
        sweepDamage *= sweepScale;
        int fireAspect = EnchantmentHelper.getFireAspectModifier(player);

        boolean previousHandled = false;
        if (player instanceof ICombatPlayer) {
            ICombatPlayer combatPlayer = (ICombatPlayer) player;
            previousHandled = combatPlayer.isAttackScalingHandled();
            combatPlayer.setAttackScalingHandled(true);
        }
        boolean etFuturumSounds = EtFuturumCompat.areCombatSoundsEnabled();
        if (etFuturumSounds) {
            EtFuturumCompat.setCombatSounds(false);
        }
        try {
            for (EntityLivingBase living : list) {
                if (living == player || living == primaryTarget) {
                    continue;
                }
                if (!living.isEntityAlive()) {
                    continue;
                }
                // 26.4 never hits invulnerable/creative entities with sweep.
                if (living instanceof EntityPlayer && ((EntityPlayer) living).capabilities.disableDamage) {
                    continue;
                }
                // Do not hit tamed pets owned by the player
                if (living instanceof EntityTameable && ((EntityTameable) living).getOwner() == player) {
                    continue;
                }
                // Do not hit teammates
                if (player.isOnSameTeam(living)) {
                    continue;
                }
                // 26.4 limits the sweep to 3 blocks around the attacker.
                if (player.getDistanceSqToEntity(living) >= 9.0D) {
                    continue;
                }

                // Apply sweep damage first; knockback only when the hit actually lands.
                boolean hit = living.attackEntityFrom(DamageSource.causePlayerDamage(player), sweepDamage);
                if (hit) {
                    // Vanilla 1.9+ sweep knockback: knockBack(player, 0.4F, sin(yaw), -cos(yaw))
                    living.knockBack(
                        player,
                        0.4F,
                        (double) MathHelper.sin(player.rotationYaw * (float) Math.PI / 180.0F),
                        (double) (-MathHelper.cos(player.rotationYaw * (float) Math.PI / 180.0F)));
                    // 26.4 runs the post-attack enchantment effects (Fire Aspect, Bane of Arthropods, Thorns) here.
                    if (fireAspect > 0) {
                        living.setFire(fireAspect * 4);
                    }
                    EnchantmentHelper.func_151384_a(living, player);
                    EnchantmentHelper.func_151385_b(player, living);
                }
            }
        } finally {
            if (etFuturumSounds) {
                EtFuturumCompat.setCombatSounds(true);
            }
            if (player instanceof ICombatPlayer) {
                ((ICombatPlayer) player).setAttackScalingHandled(previousHandled);
            }
        }

        // Play authentic sweep sound
        player.worldObj
            .playSoundEffect(player.posX, player.posY, player.posZ, "combatbackport:player.attack.sweep", 1.0F, 1.0F);

        // Broadcast sweep particle packet to tracking clients (spawnSweepParticles formula)
        double d0 = (double) (-MathHelper.sin(player.rotationYaw * (float) Math.PI / 180.0F));
        double d1 = (double) (MathHelper.cos(player.rotationYaw * (float) Math.PI / 180.0F));
        double px = player.posX + d0;
        double py = player.posY + (double) player.height * 0.5D;
        double pz = player.posZ + d1;

        CombatPacketHandler.INSTANCE.sendToAllAround(
            new PacketSweepAttack(px, py, pz, player.rotationYaw, player.getEntityId()),
            new TargetPoint(player.dimension, player.posX, player.posY, player.posZ, 64.0D));
    }

    /**
     * Applies the Minecraft 26.4 armor formula: damage * (1 - clamp(armor - damage / (2 + toughness / 4), armor * 0.2,
     * 20) / 25).
     */
    public static float applyModernArmorFormula(float damage, float armor, float toughness) {
        float divisor = 2.0F + toughness / 4.0F;
        float effectiveArmor = MathHelper.clamp_float(armor - damage / divisor, armor * 0.2F, 20.0F);
        return damage * (1.0F - effectiveArmor / 25.0F);
    }

    /**
     * Calculates scaled damage based on attack cooldown charge.
     */
    public static float getScaledDamage(float baseDamage, float charge) {
        if (!Config.enableDamageScaling) {
            return baseDamage;
        }
        // Vanilla 1.9+ formula: baseDamage * (0.2 + charge^2 * 0.8)
        float factor = 0.2F + (charge * charge) * 0.8F;
        return baseDamage * factor;
    }

    /**
     * Calculates modern armor toughness for an entity. Diamond armor pieces provide +2 toughness each (total 8 for full
     * set), netherite pieces +3 each (total 12).
     */
    public static float getArmorToughness(EntityLivingBase entity) {
        if (entity == null) {
            return 0.0F;
        }
        float toughness = 0.0F;
        for (int i = 1; i <= 4; i++) {
            toughness += getArmorToughness(entity.getEquipmentInSlot(i));
        }
        return toughness;
    }

    public static float getArmorToughness(ItemStack piece) {
        if (piece == null || !(piece.getItem() instanceof ItemArmor)) {
            return 0.0F;
        }
        ItemArmor armor = (ItemArmor) piece.getItem();
        ItemArmor.ArmorMaterial mat = armor.getArmorMaterial();
        if (mat != null && mat.name()
            .toLowerCase()
            .contains("netherite")) {
            return 3.0F;
        }
        if (mat == ItemArmor.ArmorMaterial.DIAMOND || (mat != null && mat.getDamageReductionAmount(armor.armorType)
            >= ItemArmor.ArmorMaterial.DIAMOND.getDamageReductionAmount(armor.armorType))) {
            return 2.0F;
        }
        return 0.0F;
    }

    /**
     * Retrieves the shield currently raised for visual blocking, without the 5-tick damage-blocking delay. Used by the
     * shield hand synchronization so remote clients see the raise animation immediately.
     */
    public static ItemStack getRaisedShield(EntityPlayer player) {
        if (player == null || !player.isUsingItem()) {
            return null;
        }
        ItemStack itemInUse = ItemUseAccess.getInUse(player);
        if (itemInUse == null || !(itemInUse.getItem() instanceof ItemShield)) {
            return null;
        }
        if (player instanceof ICombatPlayer && ((ICombatPlayer) player).getShieldCooldown() > 0) {
            return null;
        }
        if (!TwoHandedCompat.canUseShield(player, itemInUse)) {
            return null;
        }
        return itemInUse;
    }

    public static int getRaisedShieldHand(EntityPlayer player) {
        ItemStack raised = getRaisedShield(player);
        if (raised == null) {
            return 0;
        }
        return TwoHandedCompat.isOffhand(player, raised) ? 2 : 1;
    }

    /**
     * Retrieves the currently active shield being used to block, if any.
     */
    public static ItemStack getActiveShield(EntityPlayer player) {
        ItemStack itemInUse = getRaisedShield(player);
        if (itemInUse == null) {
            return null;
        }
        if (player instanceof ICombatPlayer) {
            ICombatPlayer combatPlayer = (ICombatPlayer) player;
            // 26.4 shields only block after a configured delay (vanilla 5 ticks, 0.25s).
            if (combatPlayer.getShieldBlockTicks() < Config.shieldBlockDelayTicks) {
                return null;
            }
        }
        return itemInUse;
    }

    /**
     * Checks if the incoming damage source can be blocked by the player's shield.
     *
     * <p>
     * 1.7.10 has no damage type tags, so the 26.4 {@code minecraft:bypasses_shield} tag is reconstructed from the
     * damage sources available in this version. Everything marked {@link DamageSource#isUnblockable()} already
     * bypasses shields (fall, drowning, starvation, magic, wither, void, fire ticks, suffocation). In addition, 26.4
     * bypasses cactus, falling anvils/blocks and fire/lava, while explosions are fully blockable.
     */
    public static boolean canBlockDamage(EntityPlayer player, DamageSource source) {
        if (source.isUnblockable()) {
            return false;
        }
        if (source == DamageSource.inFire || source == DamageSource.onFire
            || source == DamageSource.lava
            || source == DamageSource.cactus
            || source == DamageSource.anvil
            || source == DamageSource.fallingBlock) {
            return false;
        }

        // The source entity of a 1.7.10 explosion is the player who ignited it, so the direction comes from the
        // explosion
        // itself. Modded explosions that do not use the vanilla damage loop have no known position and stay blockable.
        if (source.isExplosion()) {
            Explosion explosion = ExplosionTracker.getCurrent();
            return explosion == null
                || isInFront(player, explosion.explosionX - player.posX, explosion.explosionZ - player.posZ);
        }

        Entity attacker = source.getSourceOfDamage() != null ? source.getSourceOfDamage() : source.getEntity();
        if (attacker == null) {
            // Modern shields require a source position. Environmental damage without one is not blockable.
            return false;
        }

        double dx = attacker.posX - player.posX;
        double dz = attacker.posZ - player.posZ;
        double dist = Math.sqrt(dx * dx + dz * dz);

        Entity projectile = source.isProjectile() ? source.getSourceOfDamage() : null;
        if (projectile != null) {
            boolean passedCenter = (dx * projectile.motionX + dz * projectile.motionZ) > 0.0D;
            if (dist <= 0.25D || passedCenter) {
                double vx = -projectile.motionX;
                double vz = -projectile.motionZ;
                if (vx * vx + vz * vz > 1.0E-12D) {
                    return isInFront(player, vx, vz);
                }
            }
        }
        return isInFront(player, dx, dz);
    }

    /**
     * Checks the 180 degree frontal sector. The look direction comes from yaw only, so looking up or down never breaks
     * blocking. As in 26.4, the edge of the sector and a source at the player's own position count as blocked.
     */
    private static boolean isInFront(EntityPlayer player, double dx, double dz) {
        double yawRad = player.rotationYaw * Math.PI / 180.0D;
        return -Math.sin(yawRad) * dx + Math.cos(yawRad) * dz >= -1.0E-6D;
    }

    /**
     * Returns the damage that would reach the shield, or 0 when the hit is going to be ignored anyway. The attack event
     * fires before the checks at the top of {@code EntityPlayer#attackEntityFrom}, while 26.4 blocks after them.
     */
    private static float getIncomingDamage(EntityPlayer player, DamageSource source, float amount) {
        if (player.isEntityInvulnerable() || player.getHealth() <= 0.0F
            || (player.capabilities.disableDamage && !source.canHarmInCreative())) {
            return 0.0F;
        }
        if (source.isDifficultyScaled()) {
            switch (player.worldObj.difficultySetting) {
                case PEACEFUL:
                    return 0.0F;
                case EASY:
                    return amount / 2.0F + 1.0F;
                case HARD:
                    return amount * 3.0F / 2.0F;
                default:
                    return amount;
            }
        }
        return amount;
    }

    /**
     * Returns 0 when not blocking, 1 for main hand, 2 for offhand.
     */
    public static int getShieldBlockingHand(EntityPlayer player) {
        return getRaisedShieldHand(player);
    }

    public static void broadcastShieldState(EntityPlayer player, int hand) {
        if (player == null || !(player.worldObj instanceof net.minecraft.world.WorldServer)) {
            return;
        }
        net.minecraft.world.WorldServer world = (net.minecraft.world.WorldServer) player.worldObj;
        java.util.Set<EntityPlayer> tracking = world.getEntityTracker()
            .getTrackingPlayers(player);
        for (EntityPlayer viewer : tracking) {
            if (viewer instanceof EntityPlayerMP) {
                CombatPacketHandler.INSTANCE.sendTo(
                    new com.marrybye.combatbackport.network.PacketShieldState(player.getEntityId(), hand),
                    (EntityPlayerMP) viewer);
            }
        }
    }

    @SubscribeEvent
    public void onStartTracking(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (event.target instanceof EntityPlayer && event.entityPlayer instanceof EntityPlayerMP) {
            EntityPlayer target = (EntityPlayer) event.target;
            int hand = getRaisedShieldHand(target);
            CombatPacketHandler.INSTANCE.sendTo(
                new com.marrybye.combatbackport.network.PacketShieldState(target.getEntityId(), hand),
                (EntityPlayerMP) event.entityPlayer);
        }
    }

    /**
     * Marks the attacker whose hit was blocked so the attacker does not play the nodamage sound for the blocked hit.
     */
    public static void markShieldBlocked(Entity attacker) {
        if (attacker != null) {
            SHIELD_BLOCKED_ATTACKERS.put(attacker, System.currentTimeMillis());
        }
    }

    public static boolean consumeShieldBlocked(EntityPlayer attacker) {
        // Entities compare by id, so in singleplayer the client player would match the server's entry.
        if (attacker == null || attacker.worldObj.isRemote) {
            return false;
        }
        Long time = SHIELD_BLOCKED_ATTACKERS.remove(attacker);
        return time != null && System.currentTimeMillis() - time < 1000L;
    }

    /**
     * Handles modern shield blocking in LivingAttackEvent.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingAttack(LivingAttackEvent event) {
        if (!Config.enableShield || !(event.entityLiving instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer player = (EntityPlayer) event.entityLiving;
        if (player.worldObj.isRemote || Boolean.TRUE.equals(APPLYING_PARTIAL_BLOCK.get())) {
            return;
        }
        ItemStack shield = getActiveShield(player);
        if (shield == null || !canBlockDamage(player, event.source)) {
            return;
        }
        float incoming = getIncomingDamage(player, event.source, event.ammount);
        if (incoming <= 0.0F) {
            return;
        }

        boolean broke = false;
        // 26.4 shields take durability damage only from hits of 3 HP or more, using 1 + floor(damage).
        if (incoming >= 3.0F) {
            int shieldDmg = 1 + MathHelper.floor_float(incoming);
            shield.damageItem(shieldDmg, player);
            if (shield.stackSize <= 0) {
                broke = true;
                boolean offhandShield = TwoHandedCompat.isOffhand(player, shield);
                if (offhandShield) {
                    BackhandCompat.setOffhandItem(player, null);
                } else {
                    ItemStack current = player.inventory.getCurrentItem();
                    if (current == shield || (current != null && current.getItem() instanceof ItemShield)) {
                        player.destroyCurrentEquippedItem();
                    } else if (BackhandCompat.getOffhandItem(player) == shield) {
                        BackhandCompat.setOffhandItem(player, null);
                    }
                }
                player.clearItemInUse();
                player.worldObj.playSoundAtEntity(
                    player,
                    "combatbackport:item.shield.break",
                    0.8F,
                    0.8F + player.worldObj.rand.nextFloat() * 0.4F);
            }
        }

        if (!broke) {
            // Authentic sound effect for shield block
            player.worldObj.playSoundAtEntity(
                player,
                "combatbackport:item.shield.block",
                1.0F,
                0.8F + player.worldObj.rand.nextFloat() * 0.4F);
        }

        // Do not touch hurtResistantTime/hurtTime here. 1.7.10 uses hurtResistantTime to blink the health bar, which
        // looks like fake damage even though the hit is fully blocked.

        // A melee hit with an axe disables the shield. A fully blocked hit moves nobody in 26.4.
        Entity attacker = event.source.getEntity();
        if (!event.source.isProjectile() && !event.source.isExplosion() && attacker instanceof EntityLivingBase) {
            EntityLivingBase livingAttacker = (EntityLivingBase) attacker;
            ItemStack attackerWeapon = livingAttacker.getHeldItem();
            if (attackerWeapon != null && WeaponRegistry.isAxe(attackerWeapon)) {
                boolean disable;
                if (Config.axeAlwaysDisablesShield) {
                    disable = true;
                } else {
                    // 1.9.4: 25% + 5% per Efficiency level, guaranteed on a sprint attack.
                    float chance = livingAttacker.isSprinting() ? 1.0F : 0.25F;
                    int eff = EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId, attackerWeapon);
                    chance += (float) eff * 0.05F;
                    disable = player.getRNG()
                        .nextFloat() < chance;
                }
                if (disable && Config.shieldDisableDurationTicks > 0) {
                    disableShield(player, Config.shieldDisableDurationTicks);
                }
            }
        }

        markShieldBlocked(attacker);
        // Completely negate the blocked damage. A fully blocked hit gives no knockback to the defender in 26.4.
        event.setCanceled(true);

        float reduction = MathHelper.clamp_float(Config.shieldDamageReduction, 0.0F, 1.0F);
        if (reduction < 0.999F && event.ammount > 0.0F) {
            float residual = event.ammount * (1.0F - reduction);
            if (residual > 0.0F) {
                boolean previousHandled = false;
                EntityPlayer attackingPlayer = event.source.getEntity() instanceof EntityPlayer
                    ? (EntityPlayer) event.source.getEntity()
                    : null;
                if (attackingPlayer instanceof ICombatPlayer) {
                    previousHandled = ((ICombatPlayer) attackingPlayer).isAttackScalingHandled();
                    ((ICombatPlayer) attackingPlayer).setAttackScalingHandled(true);
                }
                APPLYING_PARTIAL_BLOCK.set(Boolean.TRUE);
                try {
                    boolean hurt = player.attackEntityFrom(event.source, residual);
                    if (hurt && attacker instanceof EntityPlayer) {
                        EntityPlayer livingAttacker = (EntityPlayer) attacker;
                        ItemStack weapon = livingAttacker.getHeldItem();
                        if (weapon != null) {
                            weapon.damageItem(1, livingAttacker);
                            if (weapon.stackSize <= 0) {
                                livingAttacker.destroyCurrentEquippedItem();
                            }
                        }
                    }
                } finally {
                    APPLYING_PARTIAL_BLOCK.remove();
                    if (attackingPlayer instanceof ICombatPlayer) {
                        ((ICombatPlayer) attackingPlayer).setAttackScalingHandled(previousHandled);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer && event.entityLiving.worldObj != null
            && !event.entityLiving.worldObj.isRemote) {
            broadcastShieldState((EntityPlayer) event.entityLiving, 0);
        }
    }

    /**
     * Fallback damage scaling in LivingHurtEvent for custom weapons from other mods that bypass
     * EntityPlayer.attackTargetEntityWithCurrentItem.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        if (!Config.enableAttackCooldown) {
            return;
        }
        if (event.source != null && event.source.getEntity() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.source.getEntity();
            if (player instanceof ICombatPlayer) {
                ICombatPlayer cp = (ICombatPlayer) player;
                if (!cp.isAttackScalingHandled() && !event.source.isProjectile()
                    && !event.source.isMagicDamage()
                    && !event.source.isExplosion()
                    && !event.source.isFireDamage()) {
                    float charge = player instanceof ServerTickAccess
                        ? ((ServerTickAccess) player).combatbackport$getFallbackCharge()
                        : cp.getCooledAttackStrength(0.5F);
                    if (Config.enableDamageScaling) {
                        event.ammount = getScaledDamage(event.ammount, charge);
                    }
                    // 26.4 resets the attack strength for every attack, even when damage scaling is disabled.
                    cp.resetAttackCooldown();
                    syncCooldownToClient(player);
                }
            }
        }
    }

    /**
     * Sends the authoritative attack and shield cooldown state to the owning client.
     */
    public static void syncCooldownToClient(EntityPlayer player) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        if (player instanceof EntityPlayerMP && player instanceof ICombatPlayer) {
            ICombatPlayer combatPlayer = (ICombatPlayer) player;
            CombatPacketHandler.INSTANCE.sendTo(
                new PacketSyncCooldown(combatPlayer.getTicksSinceLastSwing(), combatPlayer.getShieldCooldown()),
                (EntityPlayerMP) player);
        }
    }

    /**
     * Disables the shield for the specified duration in ticks (e.g. 100 ticks = 5s).
     */
    public static void disableShield(EntityPlayer player, int ticks) {
        if (player instanceof ICombatPlayer) {
            ((ICombatPlayer) player).setShieldCooldown(ticks);
        }
        player.clearItemInUse();
        player.worldObj.playSoundAtEntity(
            player,
            "combatbackport:item.shield.break",
            0.8F,
            0.8F + player.worldObj.rand.nextFloat() * 0.4F);

        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) {
            CombatPacketHandler.INSTANCE.sendTo(new PacketShieldCooldown(ticks), (EntityPlayerMP) player);
        }
    }

    /**
     * Applies Mending enchantment repair to equipped damaged items using picked up XP. Returns remaining XP points.
     */
    public static int applyMending(EntityPlayer player, int xp) {
        if (xp <= 0 || !Config.enableMendingEnchantment) {
            return xp;
        }

        // If Et Futurum handles Mending via its own PlayerPickupXpEvent, defer to it
        if (EtFuturumCompat.isMendingEnabledInEtFuturum()) {
            return xp;
        }

        List<ItemStack> damagedMendingItems = new ArrayList<>();

        // Main hand
        ItemStack main = player.getCurrentEquippedItem();
        if (isDamagedWithMending(main)) {
            damagedMendingItems.add(main);
        }

        // Armor
        if (player.inventory.armorInventory != null) {
            for (ItemStack armor : player.inventory.armorInventory) {
                if (isDamagedWithMending(armor)) {
                    damagedMendingItems.add(armor);
                }
            }
        }

        // Offhand (Backhand mod support)
        ItemStack offhand = BackhandCompat.getOffhandItem(player);
        if (isDamagedWithMending(offhand)) {
            damagedMendingItems.add(offhand);
        }

        if (damagedMendingItems.isEmpty()) {
            return xp;
        }

        while (xp > 0 && !damagedMendingItems.isEmpty()) {
            int index = player.getRNG()
                .nextInt(damagedMendingItems.size());
            ItemStack target = damagedMendingItems.get(index);
            int damage = target.getItemDamage();
            if (damage <= 0) {
                damagedMendingItems.remove(index);
                continue;
            }
            int repairPoints = xp * 2;
            int repaired = Math.min(repairPoints, damage);
            target.setItemDamage(damage - repaired);
            int xpUsed = Math.max(1, (repaired + 1) / 2);
            xp = Math.max(0, xp - xpUsed);
            if (target.getItemDamage() <= 0) {
                damagedMendingItems.remove(index);
            }
        }

        return xp;
    }

    private static boolean isDamagedWithMending(ItemStack stack) {
        if (stack == null || !stack.isItemDamaged()) {
            return false;
        }
        int effectId = -1;
        if (CombatBackport.mendingEnchantment != null) {
            effectId = CombatBackport.mendingEnchantment.effectId;
        } else if (EtFuturumCompat.isMendingEnabledInEtFuturum()) {
            effectId = EtFuturumCompat.getEtFuturumMendingId();
        }
        if (effectId < 0) {
            return false;
        }
        return EnchantmentHelper.getEnchantmentLevel(effectId, stack) > 0;
    }
}
