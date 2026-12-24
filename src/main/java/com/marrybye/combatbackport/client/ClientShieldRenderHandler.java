package com.marrybye.combatbackport.client;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.ItemUseAccess;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.TwoHandedCompat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Tells which hand of a player holds a raised shield on this client. */
@SideOnly(Side.CLIENT)
public final class ClientShieldRenderHandler {

    private ClientShieldRenderHandler() {}

    /** 0 = no raised shield, 1 = main hand, 2 = offhand. */
    public static int getRaisedShieldHand(EntityPlayer player) {
        if (!Config.enableShield || player == null) {
            return 0;
        }
        if (player instanceof EntityOtherPlayerMP) {
            return ClientShieldTracker.getHand(player.getEntityId());
        }
        if (player instanceof ICombatPlayer && ((ICombatPlayer) player).getShieldCooldown() > 0) {
            return 0;
        }
        if (!player.isUsingItem()) {
            return 0;
        }
        ItemStack inUse = ItemUseAccess.getInUse(player);
        if (inUse == null || !(inUse.getItem() instanceof ItemShield)) {
            return 0;
        }
        if (!TwoHandedCompat.canUseShield(player, inUse)) {
            return 0;
        }
        return TwoHandedCompat.isOffhand(player, inUse) ? 2 : 1;
    }
}
