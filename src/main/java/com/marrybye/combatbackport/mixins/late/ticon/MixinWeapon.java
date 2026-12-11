package com.marrybye.combatbackport.mixins.late.ticon;

import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.combatbackport.Config;

import tconstruct.library.tools.Weapon;

@Mixin(Weapon.class)
public abstract class MixinWeapon {

    /**
     * Disables the old sword-style block action on TiC weapons without touching any other right-click action they may
     * expose (bows, special attacks, and so on). This keeps the 1.9+ "swords do not block" rule while staying soft
     * with the rest of Tinkers' Construct.
     */
    @Inject(method = "getItemUseAction", at = @At("RETURN"), cancellable = true)
    private void combatbackport$getTiCItemUseAction(ItemStack stack, CallbackInfoReturnable<EnumAction> cir) {
        if (Config.disableSwordBlocking && cir.getReturnValue() == EnumAction.block) {
            cir.setReturnValue(EnumAction.none);
        }
    }
}
