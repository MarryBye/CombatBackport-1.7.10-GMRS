package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.world.EnumDifficulty;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.ServerTickAccess;

/**
 * Replaces the 1.7.10 hunger update with the modern (26.4) health regeneration rules. The 26.4 constants are used
 * directly; when a server owner wants the 1.9.4 behaviour instead, setting the fast and normal exhaustion values to 4.0
 * reproduces it, because the rapid heal is proportional to the saturation spent.
 */
@Mixin(FoodStats.class)
public abstract class MixinFoodStats {

    @Shadow
    private int foodLevel;

    @Shadow
    private float foodSaturationLevel;

    @Shadow
    private float foodExhaustionLevel;

    @Shadow
    private int foodTimer;

    @Shadow
    private int prevFoodLevel;

    @Shadow
    public abstract void addExhaustion(float exhaustion);

    @Inject(method = "onUpdate", at = @At("HEAD"), cancellable = true)
    private void combatbackport$modernHungerUpdate(EntityPlayer player, CallbackInfo ci) {
        if (!Config.enableModernHungerRegen) {
            return;
        }
        ci.cancel();

        this.prevFoodLevel = this.foodLevel;
        if (player == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        // The server calls this once per movement packet, so a client could otherwise speed up its own regeneration.
        if (player instanceof ServerTickAccess && !((ServerTickAccess) player).combatbackport$consumeFoodTick()) {
            return;
        }

        EnumDifficulty difficulty = player.worldObj.difficultySetting;
        boolean naturalRegen = player.worldObj.getGameRules()
            .getGameRuleBooleanValue("naturalRegeneration");

        // 26.4 ServerPlayer.tickRegeneration: Peaceful restores saturation every 20 ticks and one hunger point every
        // 10 ticks while food is missing. The naturalRegeneration gamerule gates all of it.
        if (difficulty == EnumDifficulty.PEACEFUL && naturalRegen) {
            if (player.ticksExisted % 20 == 0) {
                if (player.getHealth() < player.getMaxHealth()) {
                    player.heal(1.0F);
                }
                if (this.foodSaturationLevel < 20.0F) {
                    this.foodSaturationLevel += 1.0F;
                }
            }
            if (player.ticksExisted % 10 == 0 && this.foodLevel < 20) {
                this.foodLevel += 1;
            }
        }

        // 26.4 processes at most one 4.0 exhaustion unit per tick, and only when it is strictly above 4.0.
        if (this.foodExhaustionLevel > 4.0F) {
            this.foodExhaustionLevel -= 4.0F;
            if (this.foodSaturationLevel > 0.0F) {
                this.foodSaturationLevel = Math.max(this.foodSaturationLevel - 1.0F, 0.0F);
            } else if (difficulty != EnumDifficulty.PEACEFUL) {
                this.foodLevel = Math.max(this.foodLevel - 1, 0);
            }
        }

        boolean canHeal = player.shouldHeal();

        if (naturalRegen && this.foodSaturationLevel > 0.0F && canHeal && this.foodLevel >= Config.fastRegenMinFood) {
            ++this.foodTimer;
            if (this.foodTimer >= Config.fastRegenTickInterval) {
                // 26.4: spend at most 6 saturation per heal and heal proportionally to the saturation spent.
                float saturationCost = Math.max(0.1F, Config.fastRegenExhaustion);
                float saturationSpent = Math.min(this.foodSaturationLevel, saturationCost);
                player.heal(saturationSpent / saturationCost);
                this.addExhaustion(saturationSpent);
                this.foodTimer = 0;
            }
        } else if (naturalRegen && this.foodLevel >= Config.normalRegenMinFood && canHeal) {
            ++this.foodTimer;
            if (this.foodTimer >= Config.normalRegenTickInterval) {
                player.heal(1.0F);
                this.addExhaustion(Config.normalRegenExhaustion);
                this.foodTimer = 0;
            }
        } else if (this.foodLevel <= 0) {
            ++this.foodTimer;
            if (this.foodTimer >= Config.starveTickInterval) {
                if (player.isEntityAlive() && (player.getHealth() > 10.0F || difficulty == EnumDifficulty.HARD
                    || (player.getHealth() > 1.0F && difficulty == EnumDifficulty.NORMAL))) {
                    player.attackEntityFrom(DamageSource.starve, 1.0F);
                }
                this.foodTimer = 0;
            }
        } else {
            // 26.4 keeps the shared timer while switching between regeneration modes; it is cleared only here.
            this.foodTimer = 0;
        }
    }
}
