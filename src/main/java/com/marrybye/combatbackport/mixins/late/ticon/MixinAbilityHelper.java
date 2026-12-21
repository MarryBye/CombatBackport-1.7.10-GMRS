package com.marrybye.combatbackport.mixins.late.ticon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.CombatManager;
import com.marrybye.combatbackport.combat.MovementAccess;
import com.marrybye.combatbackport.combat.WeaponRegistry;
import com.marrybye.combatbackport.compat.TiCAttackContext;

import tconstruct.library.tools.AbilityHelper;
import tconstruct.library.tools.ToolCore;

@Mixin(value = AbilityHelper.class, remap = false)
public abstract class MixinAbilityHelper {

    @WrapOperation(
        method = "onLeftClickEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/Entity;Ltconstruct/library/tools/ToolCore;I)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z",
            remap = true),
        remap = false)
    private static boolean combatbackport$scaleTiCDamage(Entity target, DamageSource source, float amount,
        Operation<Boolean> original) {
        EntityPlayer player = source != null && source.getEntity() instanceof EntityPlayer
            ? (EntityPlayer) source.getEntity()
            : null;
        if (player instanceof ICombatPlayer) {
            ICombatPlayer combatPlayer = (ICombatPlayer) player;
            float charge = combatPlayer.getCooledAttackStrength(0.5F);
            TiCAttackContext.charge = charge;
            TiCAttackContext.baseDamage = amount;
            TiCAttackContext.attempted = true;
            TiCAttackContext.succeeded = false;
            boolean previousHandled = combatPlayer.isAttackScalingHandled();
            combatPlayer.setAttackScalingHandled(true);
            try {
                float scaledAmount = amount;
                if (Config.enableAttackCooldown && Config.enableDamageScaling) {
                    scaledAmount = CombatManager.getScaledDamage(amount, charge);
                }
                // 26.4 resets the attack strength ticker before applying the hit.
                combatPlayer.resetAttackCooldown();
                CombatManager.syncCooldownToClient(player);
                boolean result = original.call(target, source, scaledAmount);
                TiCAttackContext.succeeded = result;
                return result;
            } finally {
                combatPlayer.setAttackScalingHandled(previousHandled);
            }
        }
        return original.call(target, source, amount);
    }

    @WrapOperation(
        method = "onLeftClickEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/Entity;Ltconstruct/library/tools/ToolCore;I)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;isPotionActive(Lnet/minecraft/potion/Potion;)Z",
            remap = true),
        remap = false)
    private static boolean combatbackport$modifyTiCBlindness(EntityLivingBase attacker, Potion potion,
        Operation<Boolean> original) {
        boolean active = original.call(attacker, potion);
        if (active) return true;
        if (potion == Potion.blindness && attacker instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) attacker;
            if (player instanceof ICombatPlayer) {
                float charge = ((ICombatPlayer) player).getCooledAttackStrength(0.5F);
                boolean isFullyCharged = !Config.enableAttackCooldown || charge > 0.9F;
                if (!isFullyCharged || player.isSprinting()) {
                    return true; // pretend blindness is active to cancel critical hit
                }
            }
        }
        return false;
    }

    @Inject(
        method = "onLeftClickEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/Entity;Ltconstruct/library/tools/ToolCore;I)Z",
        at = @At("RETURN"),
        remap = false)
    private static void combatbackport$afterTiCAttack(ItemStack stack, EntityLivingBase attacker, Entity target,
        ToolCore tool, int slot, CallbackInfoReturnable<Boolean> cir) {
        boolean attempted = TiCAttackContext.attempted;
        boolean success = cir.getReturnValue() && TiCAttackContext.succeeded;
        float charge = TiCAttackContext.charge;
        float baseDamage = TiCAttackContext.baseDamage;
        TiCAttackContext.attempted = false;
        TiCAttackContext.succeeded = false;
        if (!attempted || !(attacker instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) attacker;
        if (!(player instanceof ICombatPlayer)) {
            return;
        }
        if (!success) {
            if (!CombatManager.consumeShieldBlocked(player)) {
                playAttackSound(player, "combatbackport:entity.player.attack.nodamage");
            }
            return;
        }
        boolean isFullyCharged = !Config.enableAttackCooldown || charge > 0.9F;
        boolean knockbackAttack = player.isSprinting() && isFullyCharged;
        if (!Config.enableKnockbackScaling && player.isSprinting()) {
            knockbackAttack = true;
        }
        boolean isCritical = player.fallDistance > 0.0F && !player.onGround
            && !player.isOnLadder()
            && !player.isInWater()
            && !player.isPotionActive(Potion.blindness)
            && player.ridingEntity == null
            && !player.isSprinting()
            && isFullyCharged
            && target instanceof EntityLivingBase;
        double maxSweepSpeed = player.getAIMoveSpeed() * 2.5D;
        double movementSq = MovementAccess.getLastHorizontalMoveSq(player);
        boolean slowEnoughForSweep = movementSq < maxSweepSpeed * maxSweepSpeed;
        boolean sweep = Config.enableSweepAttack && isFullyCharged
            && !isCritical
            && !knockbackAttack
            && player.onGround
            && slowEnoughForSweep
            && WeaponRegistry.canSweep(stack);

        if (knockbackAttack) {
            playAttackSound(player, "combatbackport:entity.player.attack.knockback");
        } else if (isCritical) {
            playAttackSound(player, "combatbackport:entity.player.attack.crit");
        } else if (!sweep) {
            playAttackSound(
                player,
                isFullyCharged ? "combatbackport:entity.player.attack.strong"
                    : "combatbackport:entity.player.attack.weak");
        }
        if (sweep) {
            CombatManager.performSweepAttack(player, target, stack, charge, baseDamage);
        }
    }

    private static void playAttackSound(EntityPlayer player, String sound) {
        if (player.worldObj != null && !player.worldObj.isRemote) {
            player.worldObj.playSoundAtEntity(player, sound, 1.0F, 1.0F);
        }
    }
}
