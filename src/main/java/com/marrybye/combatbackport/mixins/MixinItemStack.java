package com.marrybye.combatbackport.mixins;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.WeaponRegistry;

@Mixin(ItemStack.class)
public abstract class MixinItemStack {

    @Shadow
    public abstract Item getItem();

    @Shadow
    public abstract boolean hasTagCompound();

    @Shadow
    public abstract NBTTagCompound getTagCompound();

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void combatbackport$getAttributeModifiers(CallbackInfoReturnable<Multimap<String, AttributeModifier>> cir) {
        if (!Config.enableWeaponDamageRebalance) {
            return;
        }

        Item item = this.getItem();
        if (item == null) {
            return;
        }
        String regName = WeaponRegistry.getItemRegistryName(item);
        boolean customDamage = regName != null && WeaponRegistry.CUSTOM_DAMAGES.containsKey(regName);
        if (!customDamage && !WeaponRegistry.isRebalanceEligible(item)) {
            return;
        }
        if (this.hasTagCompound() && this.getTagCompound() != null
            && this.getTagCompound()
                .hasKey("AttributeModifiers", 9)) {
            return;
        }

        double rebalanced = WeaponRegistry.getRebalancedDamage(item, (ItemStack) (Object) this);
        if (rebalanced < 0.0D) {
            return;
        }

        String key = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
        Multimap<String, AttributeModifier> original = cir.getReturnValue();
        Multimap<String, AttributeModifier> copy = original != null ? HashMultimap.create(original)
            : HashMultimap.create();

        List<AttributeModifier> toRemove = new ArrayList<>();
        for (Map.Entry<String, AttributeModifier> entry : copy.entries()) {
            AttributeModifier modifier = entry.getValue();
            if (key.equals(entry.getKey()) && modifier != null
                && WeaponRegistry.ITEM_MODIFIER_UUID.equals(modifier.getID())) {
                toRemove.add(modifier);
            }
        }
        for (AttributeModifier modifier : toRemove) {
            copy.remove(key, modifier);
        }
        copy.put(key, new AttributeModifier(WeaponRegistry.ITEM_MODIFIER_UUID, "Weapon modifier", rebalanced, 0));
        cir.setReturnValue(copy);
    }
}
