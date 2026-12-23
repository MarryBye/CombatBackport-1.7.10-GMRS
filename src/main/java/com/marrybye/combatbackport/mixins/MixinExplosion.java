package com.marrybye.combatbackport.mixins;

import net.minecraft.world.Explosion;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.combatbackport.combat.ExplosionTracker;

@Mixin(Explosion.class)
public abstract class MixinExplosion {

    @Unique
    private Explosion combatbackport$outerExplosion;

    @Inject(method = "doExplosionA", at = @At("HEAD"))
    private void combatbackport$enterExplosion(CallbackInfo ci) {
        // Damage may trigger a nested explosion, so the outer one is restored afterwards.
        this.combatbackport$outerExplosion = ExplosionTracker.getCurrent();
        ExplosionTracker.setCurrent((Explosion) (Object) this);
    }

    @Inject(method = "doExplosionA", at = @At("RETURN"))
    private void combatbackport$leaveExplosion(CallbackInfo ci) {
        ExplosionTracker.setCurrent(this.combatbackport$outerExplosion);
        this.combatbackport$outerExplosion = null;
    }
}
