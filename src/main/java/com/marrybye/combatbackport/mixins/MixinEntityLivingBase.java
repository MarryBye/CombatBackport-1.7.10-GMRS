package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.CombatManager;
import com.marrybye.combatbackport.combat.ServerClock;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase extends Entity {

    /** {@link ServerClock#getLagTicks()} up to which {@code hurtResistantTime} is already correct. */
    @Unique
    private int combatbackport$hurtLagTicks;

    public MixinEntityLivingBase(World world) {
        super(world);
    }

    @Shadow
    public abstract int getTotalArmorValue();

    @Shadow
    protected abstract void damageArmor(float damage);

    /**
     * The half second of immunity after a hit counts server ticks. On a slow server it outlasts the attack cooldown and
     * swallows fully charged hits, so the time the server has missed is taken off for player melee attacks.
     */
    @Inject(method = "attackEntityFrom", at = @At("HEAD"))
    private void combatbackport$catchUpImmunity(DamageSource source, float amount,
        CallbackInfoReturnable<Boolean> cir) {
        if (!Config.enableAttackCooldown || this.worldObj.isRemote
            || this.hurtResistantTime <= 0
            || source.isProjectile()
            || !(source.getEntity() instanceof EntityPlayer)) {
            return;
        }
        int lag = ServerClock.getLagTicks();
        int missed = Math.max(0, lag - this.combatbackport$hurtLagTicks);
        this.hurtResistantTime = Math.max(0, this.hurtResistantTime - missed);
        this.combatbackport$hurtLagTicks = lag;
    }

    @Inject(
        method = "attackEntityFrom",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/EntityLivingBase;hurtResistantTime:I",
            opcode = Opcodes.PUTFIELD))
    private void combatbackport$startImmunity(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!this.worldObj.isRemote) {
            this.combatbackport$hurtLagTicks = ServerClock.getLagTicks();
        }
    }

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
