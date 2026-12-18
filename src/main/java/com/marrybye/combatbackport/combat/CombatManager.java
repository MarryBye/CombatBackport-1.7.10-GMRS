package com.marrybye.combatbackport.combat;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.network.CombatPacketHandler;
import com.marrybye.combatbackport.network.PacketShieldCooldown;
import com.marrybye.combatbackport.network.PacketSweepAttack;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;

public class CombatManager {

    public static final CombatManager INSTANCE = new CombatManager();

    /**
     * Executes the modern sweep attack around the primary target.
     *
     * @param charge attack strength used for the main hit, in [0.0, 1.0]; 26.4 scales the sweep damage by it
     */
    public static void performSweepAttack(EntityPlayer player, Entity primaryTarget, ItemStack weapon, float charge) {
        if (!Config.enableSweepAttack || player.worldObj.isRemote) {
            return;
        }

        double reach = 1.0D;
        AxisAlignedBB box = primaryTarget.boundingBox.expand(reach, 0.25D, reach);
        List<EntityLivingBase> list = player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);

        float sweepDamage = 1.0F; // Standard vanilla Minecraft 1.9+ sweep attack base damage (1 point / 0.5 hearts)
        if (CombatBackport.sweepingEdgeEnchantment != null && weapon != null) {
            int sweepLevel = EnchantmentHelper
                .getEnchantmentLevel(CombatBackport.sweepingEdgeEnchantment.effectId, weapon);
            if (sweepLevel > 0) {
                // Modern 1.11.1+ Sweeping Edge ratio: level / (level + 1)
                float ratio = (float) sweepLevel / (float) (sweepLevel + 1);
                float baseDamage = (float) player.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue();
                sweepDamage += ratio * baseDamage;
            }
        }
        // 26.4 multiplies the whole sweep damage by the attack strength scale of the main hit.
        sweepDamage *= MathHelper.clamp_float(charge, 0.0F, 1.0F);
        int fireAspect = EnchantmentHelper.getFireAspectModifier(player);

        for (EntityLivingBase living : list) {
            if (living == player || living == primaryTarget) {
                continue;
            }
            if (!living.isEntityAlive()) {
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

            // Distance check from player (within 3.0 blocks max: distSq < 9.0)
            if (player.getDistanceSqToEntity(living) >= 9.0D) {
                continue;
            }

            // Vanilla 1.9+ sweep knockback: knockBack(player, 0.4F, sin(yaw), -cos(yaw))
            living.knockBack(
                player,
                0.4F,
                (double) MathHelper.sin(player.rotationYaw * (float) Math.PI / 180.0F),
                (double) (-MathHelper.cos(player.rotationYaw * (float) Math.PI / 180.0F)));

            // Apply sweep damage
            living.attackEntityFrom(DamageSource.causePlayerDamage(player), sweepDamage);

            if (fireAspect > 0 && !living.isBurning()) {
                living.setFire(fireAspect * 4);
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
            new PacketSweepAttack(px, py, pz, player.rotationYaw),
            new TargetPoint(player.dimension, player.posX, player.posY, player.posZ, 64.0D));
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
     * Calculates modern armor toughness for an entity.
     * Diamond armor pieces provide +2 toughness each (total 8 for full set).
     */
    public static float getArmorToughness(EntityLivingBase entity) {
        if (entity == null) {
            return 0.0F;
        }
        float toughness = 0.0F;
        for (int i = 1; i <= 4; i++) {
            ItemStack piece = entity.getEquipmentInSlot(i);
            if (piece != null && piece.getItem() instanceof ItemArmor) {
                ItemArmor armor = (ItemArmor) piece.getItem();
                ItemArmor.ArmorMaterial mat = armor.getArmorMaterial();
                if (mat != null && mat.name()
                    .toLowerCase()
                    .contains("netherite")) {
                    toughness += 3.0F;
                } else if (mat == ItemArmor.ArmorMaterial.DIAMOND
                    || (mat != null && mat.getDamageReductionAmount(armor.armorType)
                        >= ItemArmor.ArmorMaterial.DIAMOND.getDamageReductionAmount(armor.armorType))) {
                            toughness += 2.0F;
                        }
            }
        }
        return toughness;
    }

    /**
     * Retrieves the currently active shield being used to block, if any.
     */
    public static ItemStack getActiveShield(EntityPlayer player) {
        if (player == null || !player.isUsingItem()) {
            return null;
        }
        ItemStack itemInUse = ItemUseAccess.getInUse(player);
        if (itemInUse == null || !(itemInUse.getItem() instanceof ItemShield)) {
            return null;
        }
        // 26.4 shields only block after 5 ticks of use (block_delay_seconds = 0.25).
        if (player instanceof ICombatPlayer && ((ICombatPlayer) player).getShieldBlockTicks() < 5) {
            return null;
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

        // 26.4 shields block explosions. 1.7.10 only has a source entity for player-ignited explosions, so the
        // direction of the source entity must not be used to decide whether an explosion is blocked.
        if (source.isExplosion()) {
            return true;
        }

        Entity attacker = source.getSourceOfDamage() != null ? source.getSourceOfDamage() : source.getEntity();
        if (attacker == null) {
            // Modern shields require a source position. Environmental damage without one is not blockable.
            return false;
        }

        Vec3 lookVec = player.getLookVec();
        double dx = attacker.posX - player.posX;
        double dz = attacker.posZ - player.posZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 0.0D) {
            dx /= dist;
            dz /= dist;
            double dot = lookVec.xCoord * dx + lookVec.zCoord * dz;
            return dot > 0.0D;
        }
        return false;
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
        ItemStack shield = getActiveShield(player);
        if (shield == null || !canBlockDamage(player, event.source)) {
            return;
        }

        // 26.4 shields take durability damage only from hits of 3 HP or more, using 1 + floor(damage).
        if (event.ammount >= 3.0F) {
            int shieldDmg = 1 + MathHelper.floor_float(event.ammount);
            shield.damageItem(shieldDmg, player);
            if (shield.stackSize <= 0) {
                player.renderBrokenItemStack(shield);
                player.clearItemInUse();
                player.worldObj.playSoundAtEntity(
                    player,
                    "combatbackport:item.shield.break",
                    0.8F,
                    0.8F + player.worldObj.rand.nextFloat() * 0.4F);
            }
        }

        // Authentic sound effect for shield block
        player.worldObj.playSoundAtEntity(
            player,
            "combatbackport:item.shield.block",
            1.0F,
            0.8F + player.worldObj.rand.nextFloat() * 0.4F);

        // Do not touch hurtResistantTime/hurtTime here. 1.7.10 uses hurtResistantTime to blink the health bar, which
        // looks like fake damage even though the hit is fully blocked.

        // Deflect projectile
        if (event.source.isProjectile() && event.source.getSourceOfDamage() != null) {
            Entity proj = event.source.getSourceOfDamage();
            proj.motionX *= -0.2D;
            proj.motionY *= -0.2D;
            proj.motionZ *= -0.2D;
        }

        // 26.4 knocks back a melee attacker, but not the shooter of a blocked projectile and not explosion owners.
        Entity attacker = event.source.getEntity();
        if (!event.source.isProjectile() && !event.source.isExplosion() && attacker instanceof EntityLivingBase) {
            EntityLivingBase livingAttacker = (EntityLivingBase) attacker;
            ItemStack attackerWeapon = livingAttacker.getHeldItem();
            if (attackerWeapon != null && WeaponRegistry.isAxe(attackerWeapon)) {
                // 1.9.4: 25% + 5% per Efficiency level, guaranteed on a sprint attack.
                float chance = livingAttacker.isSprinting() ? 1.0F : 0.25F;
                int eff = EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId, attackerWeapon);
                chance += (float) eff * 0.05F;

                if (player.getRNG()
                    .nextFloat() < chance) {
                    disableShield(player, 100); // 5 seconds
                }
            }

            // Knock back the attacker away from the shield (1.9+ mechanic)
            livingAttacker
                .knockBack(player, 0.5F, player.posX - livingAttacker.posX, player.posZ - livingAttacker.posZ);
        }

        // Completely negate the blocked damage. A fully blocked hit gives no knockback to the defender in 26.4.
        event.setCanceled(true);
    }

    /**
     * Fallback damage scaling in LivingHurtEvent for custom weapons from other mods
     * that bypass EntityPlayer.attackTargetEntityWithCurrentItem.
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
                    if (Config.enableDamageScaling) {
                        float charge = cp.getCooledAttackStrength(0.5F);
                        event.ammount = getScaledDamage(event.ammount, charge);
                    }
                    // 26.4 resets the attack strength for every attack, even when damage scaling is disabled.
                    cp.resetAttackCooldown();
                }
            }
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
     * Applies Mending enchantment repair to equipped damaged items using picked up XP.
     * Returns remaining XP points.
     */
    public static int applyMending(EntityPlayer player, int xp) {
        if (xp <= 0 || !Config.enableMendingEnchantment) {
            return xp;
        }

        // If Et Futurum handles Mending via its own PlayerPickupXpEvent, defer to it
        if (com.marrybye.combatbackport.compat.EtFuturumCompat.isMendingEnabledInEtFuturum()) {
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
        if (Loader.isModLoaded("backhand")) {
            try {
                ItemStack offhand = xonin.backhand.api.core.BackhandUtils.getOffhandItem(player);
                if (isDamagedWithMending(offhand)) {
                    damagedMendingItems.add(offhand);
                }
            } catch (Throwable ignored) {}
        }

        if (damagedMendingItems.isEmpty()) {
            return xp;
        }

        ItemStack target = damagedMendingItems.get(
            player.getRNG()
                .nextInt(damagedMendingItems.size()));
        int damage = target.getItemDamage();
        int repairPoints = xp * 2;
        int repaired = Math.min(repairPoints, damage);

        target.setItemDamage(damage - repaired);
        int xpUsed = (repaired + 1) / 2;

        return Math.max(0, xp - xpUsed);
    }

    private static boolean isDamagedWithMending(ItemStack stack) {
        if (stack == null || !stack.isItemDamaged()) {
            return false;
        }
        int effectId = -1;
        if (CombatBackport.mendingEnchantment != null) {
            effectId = CombatBackport.mendingEnchantment.effectId;
        } else if (com.marrybye.combatbackport.compat.EtFuturumCompat.isMendingEnabledInEtFuturum()) {
            effectId = com.marrybye.combatbackport.compat.EtFuturumCompat.getEtFuturumMendingId();
        }
        if (effectId <= 0) {
            return false;
        }
        return EnchantmentHelper.getEnchantmentLevel(effectId, stack) > 0;
    }
}
