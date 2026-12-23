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
import com.marrybye.combatbackport.compat.EtFuturumCompat;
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
            TiCAttackContext context = TiCAttackContext.get();
            context.charge = charge;
            context.baseDamage = amount;
            context.attempted = true;
            context.succeeded = false;
            context.sprinting = player.isSprinting();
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
                context.succeeded = result;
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
        TiCAttackContext context = TiCAttackContext.get();
        boolean attempted = context.attempted;
        boolean success = cir.getReturnValue() && context.succeeded;
        boolean sprinting = context.sprinting;
        float charge = context.charge;
        float baseDamage = context.baseDamage;
        context.attempted = false;
        context.succeeded = false;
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
        boolean knockbackAttack = sprinting && (isFullyCharged || !Config.enableKnockbackScaling);
        boolean isCritical = player.fallDistance > 0.0F && !player.onGround
            && !player.isOnLadder()
            && !player.isInWater()
            && !player.isPotionActive(Potion.blindness)
            && player.ridingEntity == null
            && !sprinting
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

        if (!EtFuturumCompat.playsHitSound(target)) {
            // 26.4 plays the knockback sound in addition to the strong hit sound.
            if (knockbackAttack) {
                playAttackSound(player, "combatbackport:entity.player.attack.knockback");
            }
            if (isCritical) {
                playAttackSound(player, "combatbackport:entity.player.attack.crit");
            } else if (!sweep) {
                playAttackSound(
                    player,
                    isFullyCharged ? "combatbackport:entity.player.attack.strong"
                        : "combatbackport:entity.player.attack.weak");
            }
        }
        if (sweep) {
            CombatManager.performSweepAttack(player, target, stack, charge, baseDamage);
        }
    }

    @WrapOperation(
        method = "calcKnockback",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isSprinting()Z", remap = true),
        remap = false)
    private static boolean combatbackport$scaleTiCSprintKnockback(Entity attacker, Operation<Boolean> original) {
        if (!original.call(attacker)) {
            return false;
        }
        TiCAttackContext context = TiCAttackContext.get();
        return !Config.enableAttackCooldown || !Config.enableKnockbackScaling
            || !context.attempted
            || context.charge > 0.9F;
    }

    @WrapOperation(
        method = "onLeftClickEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/Entity;Ltconstruct/library/tools/ToolCore;I)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V",
            remap = true),
        remap = false)
    private static void combatbackport$modernTiCAttackExhaustion(EntityPlayer player, float exhaustion,
        Operation<Void> original) {
        original.call(player, Config.enableModernHungerExhaustion && exhaustion == 0.3F ? 0.1F : exhaustion);
    }

    private static void playAttackSound(EntityPlayer player, String sound) {
        if (player.worldObj != null && !player.worldObj.isRemote) {
            player.worldObj.playSoundAtEntity(player, sound, 1.0F, 1.0F);
        }
    }
}
