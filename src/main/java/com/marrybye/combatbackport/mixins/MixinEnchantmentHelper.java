package com.marrybye.combatbackport.mixins;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.combatbackport.Config;

@Mixin(EnchantmentHelper.class)
public abstract class MixinEnchantmentHelper {

    @Inject(method = "getEnchantmentModifierDamage", at = @At("HEAD"), cancellable = true)
    private static void combatbackport$linearProtectionEpf(ItemStack[] stacks, DamageSource source,
        CallbackInfoReturnable<Integer> cir) {
        if (!Config.enableModernProtection) {
            return;
        }
        int totalEpf = 0;
        if (stacks != null) {
            for (ItemStack stack : stacks) {
                if (stack == null) {
                    continue;
                }
                NBTTagList enchantments = stack.getEnchantmentTagList();
                if (enchantments == null) {
                    continue;
                }
                for (int i = 0; i < enchantments.tagCount(); i++) {
                    NBTTagCompound tag = enchantments.getCompoundTagAt(i);
                    int id = tag.getShort("id");
                    int level = tag.getShort("lvl");
                    if (id >= 0 && Enchantment.enchantmentsList != null
                        && id < Enchantment.enchantmentsList.length
                        && Enchantment.enchantmentsList[id] != null) {
                        totalEpf += Enchantment.enchantmentsList[id].calcModifierDamage(level, source);
                    }
                }
            }
        }
        cir.setReturnValue(Math.min(20, totalEpf));
    }
}
