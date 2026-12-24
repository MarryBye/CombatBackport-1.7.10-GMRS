package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor;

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
import com.marrybye.combatbackport.combat.MovementAccess;
import com.marrybye.combatbackport.combat.ServerTickAccess;
import com.marrybye.combatbackport.combat.WeaponRegistry;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.BackhandCompat;
import com.marrybye.combatbackport.compat.EtFuturumCompat;
import com.marrybye.combatbackport.compat.TwoHandedCompat;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer extends EntityLivingBase
    implements ICombatPlayer, ItemUseAccess, MovementAccess, ServerTickAccess {

    /** Hunger updates that may be processed at once after a network delay (one second). */
    @Unique
    private static final int FOOD_TICK_RESERVE = 20;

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
    private Item combatbackport$lastMainHandItem = null;

    @Unique
    private int combatbackport$shieldCooldown = 0;

    @Unique
    private int combatbackport$shieldRaisedTicks = 0;

    @Unique
    private int combatbackport$foodTickBudget = FOOD_TICK_RESERVE;

    @Unique
    private float combatbackport$fallbackCharge = -1.0F;

    @Unique
    private boolean combatbackport$attackScalingHandled = false;

    @Unique
    private float combatbackport$currentAttackCharge = -1.0F;

    @Unique
    private float combatbackport$baseAttackDamage = 0.0F;

    @Unique
    private double combatbackport$lastHorizontalMoveSq = 0.0D;

    @Unique
    private double combatbackport$lastTickX;

    @Unique
    private double combatbackport$lastTickZ;

    @Unique
    private boolean combatbackport$hasLastTickPos = false;

    @Unique
    private int combatbackport$lastSyncedShieldHand = 0;

    public MixinEntityPlayer(World world) {
        super(world);
    }

    @Unique
    private void combatbackport$checkSlotChange() {
        if (this.inventory == null) {
            return;
        }
        int slot = this.inventory.currentItem;
        if (slot == BackhandCompat.getOffhandSlot((EntityPlayer) (Entity) this)) {
            return;
        }
        ItemStack held = this.inventory.getCurrentItem();
        Item item = held != null ? held.getItem() : null;
        boolean initialized = this.combatbackport$lastSelectedSlot != -1;
        // 26.4 compares the held item itself, so swapping a weapon into the selected slot also restarts the cooldown.
        boolean changed = this.combatbackport$lastSelectedSlot != slot || this.combatbackport$lastMainHandItem != item;
        this.combatbackport$lastSelectedSlot = slot;
        this.combatbackport$lastMainHandItem = item;
        if (initialized && changed && Config.enableItemSwitchCooldown) {
            this.combatbackport$ticksSinceLastSwing = 0;
            CombatManager.syncCooldownToClient((EntityPlayer) (Entity) this);
        }
    }

    @Unique
    private void combatbackport$advanceCooldowns(int ticks) {
        this.combatbackport$ticksSinceLastSwing += ticks;
        this.combatbackport$shieldCooldown = Math.max(0, this.combatbackport$shieldCooldown - ticks);
    }

    @Override
    public void combatbackport$serverTick(int elapsedTicks) {
        combatbackport$advanceCooldowns(elapsedTicks);
        boolean raised = this.itemInUse != null && this.itemInUse.getItem() instanceof ItemShield;
        this.combatbackport$shieldRaisedTicks = raised ? this.combatbackport$shieldRaisedTicks + elapsedTicks : 0;
        this.combatbackport$foodTickBudget = Math
            .min(this.combatbackport$foodTickBudget + elapsedTicks, FOOD_TICK_RESERVE);
        this.combatbackport$fallbackCharge = -1.0F;
    }

    @Override
    public boolean combatbackport$consumeFoodTick() {
        if (this.combatbackport$foodTickBudget <= 0) {
            return false;
        }
        this.combatbackport$foodTickBudget--;
        return true;
    }

    @Override
    public float combatbackport$getFallbackCharge() {
        if (this.combatbackport$fallbackCharge < 0.0F) {
            this.combatbackport$fallbackCharge = this.getCooledAttackStrength(0.5F);
        }
        return this.combatbackport$fallbackCharge;
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void combatbackport$onPlayerUpdate(CallbackInfo ci) {
        // The server runs onUpdate once per movement packet; its timers advance in combatbackport$serverTick instead.
        if (this.worldObj.isRemote) {
            combatbackport$advanceCooldowns(1);
        }
        if (!this.combatbackport$hasLastTickPos) {
            this.combatbackport$lastTickX = this.posX;
            this.combatbackport$lastTickZ = this.posZ;
            this.combatbackport$hasLastTickPos = true;
            this.combatbackport$lastHorizontalMoveSq = 0.0D;
        } else {
            double dx = this.posX - this.combatbackport$lastTickX;
            double dz = this.posZ - this.combatbackport$lastTickZ;
            this.combatbackport$lastHorizontalMoveSq = dx * dx + dz * dz;
            this.combatbackport$lastTickX = this.posX;
            this.combatbackport$lastTickZ = this.posZ;
        }
        this.combatbackport$checkSlotChange();

        if (this.itemInUse != null && this.itemInUse.getItem() instanceof ItemShield) {
            EntityPlayer player = (EntityPlayer) (Entity) this;
            if (this.combatbackport$shieldCooldown > 0 || !TwoHandedCompat.canUseShield(player, this.itemInUse)) {
                player.clearItemInUse();
            }
        }

        if (!this.worldObj.isRemote) {
            EntityPlayer player = (EntityPlayer) (Entity) this;
            int syncHand = CombatManager.getRaisedShieldHand(player);
            if (syncHand != this.combatbackport$lastSyncedShieldHand) {
                this.combatbackport$lastSyncedShieldHand = syncHand;
                CombatManager.broadcastShieldState(player, syncHand);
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

    @Inject(method = "applyEntityAttributes", at = @At("RETURN"))
    private void combatbackport$registerAttackSpeedAttribute(CallbackInfo ci) {
        if (this.getAttributeMap()
            .getAttributeInstanceByName(CombatBackport.ATTACK_SPEED.getAttributeUnlocalizedName()) == null) {
            this.getAttributeMap()
                .registerAttribute(CombatBackport.ATTACK_SPEED);
        }
    }

    @Override
    public float getAttackCooldownPeriod() {
        float speed = WeaponRegistry.getAttackSpeed(this.getCurrentEquippedItem());
        IAttributeInstance attackSpeed = this.getEntityAttribute(CombatBackport.ATTACK_SPEED);
        if (attackSpeed != null) {
            speed += (float) (attackSpeed.getAttributeValue() - CombatBackport.ATTACK_SPEED.getDefaultValue());
        }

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

    @Unique
    private float combatbackport$getAttackCharge() {
        if (this.combatbackport$currentAttackCharge < 0.0F) {
            this.combatbackport$currentAttackCharge = this.getCooledAttackStrength(0.5F);
        }
        return this.combatbackport$currentAttackCharge;
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"))
    private void combatbackport$beforeAttack(Entity targetEntity, CallbackInfo ci) {
        this.combatbackport$checkSlotChange();
        this.combatbackport$currentAttackCharge = -1.0F;
        this.combatbackport$baseAttackDamage = 0.0F;
        this.combatbackport$attackScalingHandled = false;
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/ai/attributes/IAttributeInstance;getAttributeValue()D"))
    private double combatbackport$scaleAttackDamage(IAttributeInstance instance, Operation<Double> original) {
        double baseDamage = original.call(instance);
        this.combatbackport$baseAttackDamage = (float) baseDamage;
        if (!Config.enableAttackCooldown || !Config.enableDamageScaling) {
            return baseDamage;
        }
        float charge = combatbackport$getAttackCharge();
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
        return modifier * combatbackport$getAttackCharge();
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
        if (!Config.enableAttackCooldown) {
            return true;
        }
        return combatbackport$getAttackCharge() > 0.9F;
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
            boolean isFullyCharged = !Config.enableAttackCooldown || combatbackport$getAttackCharge() > 0.9F;
            if (!isFullyCharged || this.isSprinting()) {
                return true; // pretend blindness is active to cancel critical hit
            }
        }
        return false;
    }

    @Unique
    private void combatbackport$playAttackSound(String sound, float volume, float pitch) {
        if (!this.worldObj.isRemote) {
            this.worldObj.playSoundAtEntity((EntityPlayer) (Entity) this, sound, volume, pitch);
        }
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
    private boolean combatbackport$handleAttackSuccess(Entity target, DamageSource source, float amount,
        Operation<Boolean> original) {
        float charge = combatbackport$getAttackCharge();
        boolean isFullyCharged = !Config.enableAttackCooldown || charge > 0.9F;
        boolean isCritical = this.fallDistance > 0.0F && !this.onGround
            && !this.isOnLadder()
            && !this.isInWater()
            && !this.isPotionActive(Potion.blindness)
            && this.ridingEntity == null
            && !this.isSprinting()
            && isFullyCharged
            && target instanceof EntityLivingBase;

        // 26.4 checks the horizontal movement per tick against (movement speed * 2.5).
        double maxSweepSpeed = this.getAIMoveSpeed() * 2.5D;
        boolean slowEnoughForSweep = this.combatbackport$lastHorizontalMoveSq < maxSweepSpeed * maxSweepSpeed;

        ItemStack stack = this.getCurrentEquippedItem();
        boolean canSweep = Config.enableSweepAttack && isFullyCharged
            && !isCritical
            && !this.isSprinting()
            && this.onGround
            && slowEnoughForSweep
            && WeaponRegistry.canSweep(stack);
        float baseDamage = this.combatbackport$baseAttackDamage;
        if (baseDamage <= 0.0F) {
            baseDamage = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue();
        }
        boolean knockbackAttack = this.isSprinting() && isFullyCharged;
        if (!Config.enableKnockbackScaling && this.isSprinting()) {
            knockbackAttack = true;
        }

        if (Config.enableDebugLogging) {
            CombatBackport.LOG.info(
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

        this.combatbackport$attackScalingHandled = true;
        try {
            // 26.4 resets the attack strength ticker before applying the hit.
            this.resetAttackCooldown();
            CombatManager.syncCooldownToClient((EntityPlayer) (Entity) this);

            boolean success = original.call(target, source, amount);
            if (success) {
                if (!EtFuturumCompat.playsHitSound(target)) {
                    // 26.4 plays the knockback sound in addition to the strong hit sound.
                    if (knockbackAttack) {
                        combatbackport$playAttackSound("combatbackport:entity.player.attack.knockback", 1.0F, 1.0F);
                    }
                    if (isCritical) {
                        combatbackport$playAttackSound("combatbackport:entity.player.attack.crit", 1.0F, 1.0F);
                    } else if (!canSweep) {
                        combatbackport$playAttackSound(
                            isFullyCharged ? "combatbackport:entity.player.attack.strong"
                                : "combatbackport:entity.player.attack.weak",
                            1.0F,
                            1.0F);
                    }
                }
                if (canSweep) {
                    CombatManager.performSweepAttack((EntityPlayer) (Entity) this, target, stack, charge, baseDamage);
                }
            } else if (!CombatManager.consumeShieldBlocked((EntityPlayer) (Entity) this)) {
                combatbackport$playAttackSound("combatbackport:entity.player.attack.nodamage", 1.0F, 1.0F);
            }
            return success;
        } finally {
            // Extra damage dealt by the weapon's hitEntity belongs to this attack, so it must not be scaled again by
            // the freshly reset cooldown. The flag is cleared when the attack method returns.
            this.combatbackport$attackScalingHandled = true;
        }
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
    private void combatbackport$afterAttack(Entity targetEntity, CallbackInfo ci) {
        this.combatbackport$attackScalingHandled = false;
        this.combatbackport$currentAttackCharge = -1.0F;
        this.combatbackport$baseAttackDamage = 0.0F;
    }

    @WrapOperation(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;heal(F)V"))
    private void combatbackport$modernPeacefulRegen(EntityPlayer player, float amount, Operation<Void> original) {
        if (Config.enableModernHungerRegen) {
            // 26.4 handles Peaceful regeneration in ServerPlayer.tickRegeneration every 20 ticks; the modern
            // FoodStats update performs that restore and refreshes saturation/food as well.
            return;
        }
        original.call(player, amount);
    }

    @WrapOperation(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V"))
    private void combatbackport$modernAttackExhaustion(EntityPlayer player, float exhaustion,
        Operation<Void> original) {
        if (Config.enableModernHungerExhaustion && exhaustion == 0.3F) {
            exhaustion = 0.1F;
        }
        original.call(player, exhaustion);
    }

    @WrapOperation(
        method = "jump",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V"))
    private void combatbackport$modernJumpExhaustion(EntityPlayer player, float exhaustion, Operation<Void> original) {
        if (Config.enableModernHungerExhaustion) {
            if (exhaustion == 0.8F) {
                exhaustion = 0.2F;
            } else if (exhaustion == 0.2F) {
                exhaustion = 0.05F;
            }
        }
        original.call(player, exhaustion);
    }

    @WrapOperation(
        method = "addMovementStat",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V", ordinal = 0))
    private void combatbackport$modernDiveExhaustion(EntityPlayer player, float exhaustion, Operation<Void> original) {
        if (Config.enableModernHungerExhaustion) {
            exhaustion = exhaustion * (0.01F / 0.015F);
        }
        original.call(player, exhaustion);
    }

    @WrapOperation(
        method = "addMovementStat",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V", ordinal = 1))
    private void combatbackport$modernSwimExhaustion(EntityPlayer player, float exhaustion, Operation<Void> original) {
        if (Config.enableModernHungerExhaustion) {
            exhaustion = exhaustion * (0.01F / 0.015F);
        }
        original.call(player, exhaustion);
    }

    @WrapOperation(
        method = "addMovementStat",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V", ordinal = 3))
    private void combatbackport$modernWalkExhaustion(EntityPlayer player, float exhaustion, Operation<Void> original) {
        if (Config.enableModernHungerExhaustion) {
            exhaustion = 0.0F;
        }
        original.call(player, exhaustion);
    }

    @WrapOperation(
        method = "damageEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/DamageSource;getHungerDamage()F"))
    private float combatbackport$modernDamageExhaustion(DamageSource source, Operation<Float> original) {
        float value = original.call(source);
        if (Config.enableModernHungerExhaustion && value == 0.3F) {
            return 0.1F;
        }
        return value;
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
        int useTicks = inUse.getMaxItemUseDuration() - this.itemInUseCount;
        return this.worldObj.isRemote ? useTicks : Math.min(useTicks, this.combatbackport$shieldRaisedTicks);
    }

    @Override
    public double combatbackport$getLastHorizontalMoveSq() {
        return this.combatbackport$lastHorizontalMoveSq;
    }

    @Override
    public void combatbackport$resetMovementTracking() {
        this.combatbackport$hasLastTickPos = false;
        this.combatbackport$lastHorizontalMoveSq = 0.0D;
    }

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
        if (stack != this.itemInUse) {
            this.combatbackport$shieldRaisedTicks = 0;
        }
        // 1.9+ removed vanilla sword blocking. Only cancel actual blocking; modded sword right-click abilities stay
        // intact.
        if (!Config.disableSwordBlocking || stack == null || !(stack.getItem() instanceof ItemSword)) {
            return;
        }
        boolean plainSword = stack.getItem()
            .getClass() == ItemSword.class;
        boolean blockingAction = stack.getItem()
            .getItemUseAction(stack) == EnumAction.block;
        if (plainSword || blockingAction) {
            ci.cancel();
        }
    }

    /**
     * Replaces the 1.7.10 flat armor calculation for player damage with the 26.4 formula. Mods implementing
     * {@link ISpecialArmor} keep the Forge contract and are delegated to the original implementation.
     */
    @WrapOperation(
        method = "damageEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/common/ISpecialArmor$ArmorProperties;ApplyArmor(Lnet/minecraft/entity/EntityLivingBase;[Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;D)F"))
    private float combatbackport$applyModernArmor(EntityLivingBase entity, ItemStack[] inventory, DamageSource source,
        double damage, Operation<Float> original) {
        if (!Config.enableModernArmorSystem || source.isUnblockable()) {
            return original.call(entity, inventory, source, damage);
        }
        if (inventory == null) {
            return (float) damage;
        }
        ItemStack[] specialInventory = null;
        for (int i = 0; i < inventory.length; i++) {
            ItemStack stack = inventory[i];
            if (stack != null && stack.getItem() instanceof ISpecialArmor) {
                if (specialInventory == null) {
                    specialInventory = new ItemStack[inventory.length];
                }
                specialInventory[i] = stack;
            }
        }
        float remainingDamage = (float) damage;
        if (specialInventory != null) {
            remainingDamage = original.call(entity, specialInventory, source, damage);
            // Forge clears a broken piece only in the array it was given.
            for (int i = 0; i < inventory.length; i++) {
                if (inventory[i] != null && inventory[i].getItem() instanceof ISpecialArmor
                    && inventory[i].stackSize <= 0) {
                    inventory[i] = null;
                }
            }
        }
        if (remainingDamage <= 0.0F) {
            return 0.0F;
        }
        float armor = 0.0F;
        float toughness = 0.0F;
        int itemDamage = Math.max(1, (int) (remainingDamage / 4.0F));
        for (int i = 0; i < inventory.length; i++) {
            ItemStack stack = inventory[i];
            if (stack != null && stack.getItem() instanceof ItemArmor && !(stack.getItem() instanceof ISpecialArmor)) {
                ItemArmor armorItem = (ItemArmor) stack.getItem();
                armor += (float) armorItem.damageReduceAmount;
                toughness += CombatManager.getArmorToughness(stack);
                stack.damageItem(itemDamage, entity);
                if (stack.stackSize <= 0) {
                    inventory[i] = null;
                }
            }
        }
        return CombatManager.applyModernArmorFormula(remainingDamage, armor, toughness);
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
