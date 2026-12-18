package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.CombatManager;
import com.marrybye.combatbackport.combat.ItemUseAccess;
import com.marrybye.combatbackport.combat.WeaponRegistry;
import com.marrybye.combatbackport.combat.item.ItemShield;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer extends EntityLivingBase implements ICombatPlayer, ItemUseAccess {

    @Shadow
    public InventoryPlayer inventory;

    @Shadow
    public abstract ItemStack getCurrentEquippedItem();

    @Shadow
    private ItemStack itemInUse;

    @Shadow
    private int itemInUseCount;

    @Unique
    private int combatbackport$ticksSinceLastSwing = 0;

    @Unique
    private int combatbackport$lastSelectedSlot = -1;

    @Unique
    private int combatbackport$shieldCooldown = 0;

    public MixinEntityPlayer(World world) {
        super(world);
    }

    @Unique
    private void combatbackport$checkSlotChange() {
        if (this.inventory == null) {
            return;
        }
        if (this.combatbackport$lastSelectedSlot == -1) {
            this.combatbackport$lastSelectedSlot = this.inventory.currentItem;
            return;
        }
        if (Config.enableItemSwitchCooldown) {
            if (this.combatbackport$lastSelectedSlot != this.inventory.currentItem) {
                this.combatbackport$lastSelectedSlot = this.inventory.currentItem;
                this.combatbackport$ticksSinceLastSwing = 0;
            }
        }
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void combatbackport$onPlayerUpdate(CallbackInfo ci) {
        this.combatbackport$ticksSinceLastSwing++;
        if (this.combatbackport$shieldCooldown > 0) {
            this.combatbackport$shieldCooldown--;
        }
        this.combatbackport$checkSlotChange();

        if (this.isPotionActive(Potion.digSlowdown)) {
            ItemStack held = this.getHeldItem();
            if (held != null && held.getItem() != null
                && held.getItem()
                    .getClass()
                    .getSimpleName()
                    .contains("Cleaver")) {
                PotionEffect effect = this.getActivePotionEffect(Potion.digSlowdown);
                if (effect != null && effect.getDuration() <= 20) {
                    this.removePotionEffect(Potion.digSlowdown.id);
                }
            }
        }
    }

    @Override
    public float getCooledAttackStrength(float adjustTicks) {
        if (!Config.enableAttackCooldown) {
            return 1.0F;
        }
        float period = getAttackCooldownPeriod();
        float charge = ((float) this.combatbackport$ticksSinceLastSwing + adjustTicks) / period;
        return MathHelper.clamp_float(charge, 0.0F, 1.0F);
    }

    @Override
    public void resetAttackCooldown() {
        this.combatbackport$ticksSinceLastSwing = 0;
    }

    @Override
    public int getTicksSinceLastSwing() {
        return this.combatbackport$ticksSinceLastSwing;
    }

    @Override
    public void setTicksSinceLastSwing(int ticks) {
        this.combatbackport$ticksSinceLastSwing = ticks;
    }

    @Override
    public float getAttackCooldownPeriod() {
        float speed = WeaponRegistry.getAttackSpeed(this.getCurrentEquippedItem());

        // Apply Haste (+10% per level) and Mining Fatigue (-10% per level)
        float speedMultiplier = 1.0F;
        if (this.isPotionActive(Potion.digSpeed)) {
            PotionEffect haste = this.getActivePotionEffect(Potion.digSpeed);
            if (haste != null) {
                speedMultiplier += 0.1F * (float) (haste.getAmplifier() + 1);
            }
        }
        if (this.isPotionActive(Potion.digSlowdown)) {
            PotionEffect fatigue = this.getActivePotionEffect(Potion.digSlowdown);
            if (fatigue != null) {
                speedMultiplier -= 0.1F * (float) (fatigue.getAmplifier() + 1);
            }
        }
        if (speedMultiplier < 0.1F) {
            speedMultiplier = 0.1F;
        }
        speed *= speedMultiplier;

        if (speed <= 0.1F) {
            speed = 0.1F;
        }
        return 20.0F / speed;
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"))
    private void combatbackport$beforeAttack(Entity targetEntity, CallbackInfo ci) {
        this.combatbackport$checkSlotChange();
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/ai/attributes/IAttributeInstance;getAttributeValue()D"))
    private double combatbackport$scaleAttackDamage(IAttributeInstance instance, Operation<Double> original) {
        double baseDamage = original.call(instance);
        if (!Config.enableAttackCooldown || !Config.enableDamageScaling) {
            return baseDamage;
        }
        float charge = this.getCooledAttackStrength(0.5F);
        this.combatbackport$attackScalingHandled = true;
        return (double) CombatManager.getScaledDamage((float) baseDamage, charge);
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;getEnchantmentModifierLiving(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/EntityLivingBase;)F"))
    private float combatbackport$scaleEnchantModifier(EntityLivingBase attacker, EntityLivingBase target,
        Operation<Float> original) {
        float modifier = original.call(attacker, target);
        if (!Config.enableAttackCooldown || !Config.enableDamageScaling) {
            return modifier;
        }
        float charge = this.getCooledAttackStrength(0.5F);
        return modifier * charge;
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isSprinting()Z"))
    private boolean combatbackport$modifySprintKnockback(EntityPlayer player, Operation<Boolean> original) {
        boolean sprinting = original.call(player);
        if (!sprinting) {
            return false;
        }
        if (!Config.enableKnockbackScaling) {
            return true;
        }
        float charge = this.getCooledAttackStrength(0.5F);
        return !Config.enableAttackCooldown || charge > 0.9F;
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;isPotionActive(Lnet/minecraft/potion/Potion;)Z"))
    private boolean combatbackport$modifyBlindnessCheck(EntityPlayer player, Potion potion,
        Operation<Boolean> original) {
        boolean active = original.call(player, potion);
        if (active) {
            return true;
        }
        if (potion == Potion.blindness) {
            float charge = this.getCooledAttackStrength(0.5F);
            boolean isFullyCharged = !Config.enableAttackCooldown || charge > 0.9F;
            if (!isFullyCharged || this.isSprinting()) {
                return true; // pretend blindness is active to cancel critical hit
            }
        }
        return false;
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
    private boolean combatbackport$handleAttackSuccess(Entity target, DamageSource source, float amount,
        Operation<Boolean> original) {
        float charge = this.getCooledAttackStrength(0.5F);
        boolean isFullyCharged = !Config.enableAttackCooldown || charge > 0.9F;
        boolean isCritical = this.fallDistance > 0.0F && !this.onGround
            && !this.isOnLadder()
            && !this.isInWater()
            && !this.isPotionActive(Potion.blindness)
            && this.ridingEntity == null
            && !this.isSprinting()
            && isFullyCharged
            && target instanceof EntityLivingBase;

        // 26.4 checks the horizontal movement speed against 2.5x the movement speed attribute.
        double maxSweepSpeed = this.getAIMoveSpeed() * 2.5D;
        double movementSq = this.motionX * this.motionX + this.motionZ * this.motionZ;
        boolean slowEnoughForSweep = movementSq < maxSweepSpeed * maxSweepSpeed;

        ItemStack stack = this.getCurrentEquippedItem();
        boolean canSweep = Config.enableSweepAttack && isFullyCharged
            && !isCritical
            && !this.isSprinting()
            && this.onGround
            && slowEnoughForSweep
            && WeaponRegistry.canSweep(stack);

        if (CombatBackport.LOG.isDebugEnabled()) {
            CombatBackport.LOG.debug(
                String.format(
                    "[Combat] Attacker: %s -> Target: %s | Cooldown Charge: %.2f (FullyCharged: %b) | Dealt Damage: %.2f | Critical: %b | Sweep: %b | Item: %s",
                    this.getCommandSenderName(),
                    target != null ? target.getClass()
                        .getSimpleName() : "null",
                    charge,
                    isFullyCharged,
                    amount,
                    isCritical,
                    canSweep,
                    stack != null ? stack.getDisplayName() : "Empty Hand"));
        }

        boolean success = original.call(target, source, amount);
        if (success && canSweep) {
            CombatManager.performSweepAttack((EntityPlayer) (Object) this, target, stack, charge);
        }
        return success;
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
    private void combatbackport$afterAttack(Entity targetEntity, CallbackInfo ci) {
        this.resetAttackCooldown();
        this.combatbackport$attackScalingHandled = false;
    }

    @Override
    public int getShieldCooldown() {
        return this.combatbackport$shieldCooldown;
    }

    @Override
    public void setShieldCooldown(int ticks) {
        this.combatbackport$shieldCooldown = ticks;
    }

    @Override
    public ItemStack combatbackport$getItemInUse() {
        return this.itemInUse;
    }

    @Override
    public int getShieldBlockTicks() {
        ItemStack inUse = this.itemInUse;
        if (inUse == null || !(inUse.getItem() instanceof ItemShield)) {
            return 0;
        }
        return inUse.getMaxItemUseDuration() - this.itemInUseCount;
    }

    @Unique
    private boolean combatbackport$attackScalingHandled = false;

    @Override
    public boolean isAttackScalingHandled() {
        return this.combatbackport$attackScalingHandled;
    }

    @Override
    public void setAttackScalingHandled(boolean handled) {
        this.combatbackport$attackScalingHandled = handled;
    }

    @Inject(method = "setItemInUse", at = @At("HEAD"), cancellable = true)
    private void combatbackport$preventSwordBlockInUse(ItemStack stack, int duration, CallbackInfo ci) {
        // 1.9+ removed vanilla sword blocking. Only ItemSword is affected; other mods' blocking items keep working.
        if (Config.disableSwordBlocking && stack != null && stack.getItem() instanceof ItemSword) {
            ci.cancel();
        }
    }

    /**
     * 1.7.10 {@code EntityPlayer.damageEntity} still applies the old sword-block 50% damage reduction whenever
     * {@code isBlocking()} is true, and an ItemShield uses {@code EnumAction.block}. Cancel that legacy reduction for
     * shields so a hit that the shield did not block (for example from behind) deals full 26.4 damage.
     */
    @WrapOperation(
        method = "damageEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isBlocking()Z"))
    private boolean combatbackport$skipLegacyShieldHalving(EntityPlayer player, Operation<Boolean> original) {
        if (Config.enableShield) {
            ItemStack inUse = this.itemInUse;
            if (inUse != null && inUse.getItem() instanceof ItemShield) {
                return false;
            }
        }
        return original.call(player);
    }
}
