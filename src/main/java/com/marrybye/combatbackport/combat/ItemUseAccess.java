package com.marrybye.combatbackport.combat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Server-safe access to the item a player is currently using.
 *
 * <p>
 * 1.7.10 declares {@code EntityPlayer#getItemInUse()} as client-only, so the method is absent from the dedicated
 * server class. The backing field exists on both sides and is exposed through this mixin interface instead.
 */
public interface ItemUseAccess {

    ItemStack combatbackport$getItemInUse();

    static ItemStack getInUse(EntityPlayer player) {
        return player instanceof ItemUseAccess ? ((ItemUseAccess) player).combatbackport$getItemInUse() : null;
    }
}
