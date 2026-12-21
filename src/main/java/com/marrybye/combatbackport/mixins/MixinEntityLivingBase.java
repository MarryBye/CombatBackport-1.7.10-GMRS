package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.CombatManager;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase {

    @Shadow
    public abstract int getTotalArmorValue();

    @Shadow
    protected abstract void damageArmor(float damage);

    @Inject(method = "applyArmorCalculations", at = @At("HEAD"), cancellable = true)
    private void combatbackport$applyArmorCalculations(DamageSource source, float damage,
        CallbackInfoReturnable<Float> cir) {
        if (!Config.enableModernArmorSystem) {
            return;
        }

        if (!source.isUnblockable()) {
            this.damageArmor(damage);
            float armor = (float) this.getTotalArmorValue();
            float toughness = CombatManager.getArmorToughness((EntityLivingBase) (Object) this);
            cir.setReturnValue(CombatManager.applyModernArmorFormula(damage, armor, toughness));
        }
    }
}
