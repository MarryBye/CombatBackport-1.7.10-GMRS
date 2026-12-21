package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Defers the arrow's setFire(5) call on a hit until after attackEntityFrom succeeds, so a blocked burning arrow never
 * ignites the defender.
 */
@Mixin(EntityArrow.class)
public abstract class MixinEntityArrow {

    @Unique
    private int combatbackport$pendingFireSeconds = 0;

    @WrapOperation(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setFire(I)V"))
    private void combatbackport$deferHitFire(Entity target, int seconds, Operation<Void> original) {
        if ((Object) this != target) {
            this.combatbackport$pendingFireSeconds = seconds;
            return;
        }
        original.call(target, seconds);
    }

    @WrapOperation(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
    private boolean combatbackport$applyDeferredFire(Entity target, DamageSource source, float amount,
        Operation<Boolean> original) {
        boolean result = original.call(target, source, amount);
        int pending = this.combatbackport$pendingFireSeconds;
        this.combatbackport$pendingFireSeconds = 0;
        if (result && pending > 0) {
            target.setFire(pending);
        }
        return result;
    }
}
