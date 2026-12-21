package com.marrybye.combatbackport.compat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;

/**
 * Single, isolated entry point for every Backhand API call. The nested helper is only loaded when Backhand is present,
 * so the common code can stay free of direct Backhand type references on a dedicated server.
 */
public final class BackhandCompat {

    private static final String BACKHAND_MODID = "backhand";

    private BackhandCompat() {}

    public static boolean isLoaded() {
        return Loader.isModLoaded(BACKHAND_MODID);
    }

    public static ItemStack getOffhandItem(EntityPlayer player) {
        if (player == null || !isLoaded()) {
            return null;
        }
        try {
            return BackhandHelper.getOffhandItem(player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void setOffhandItem(EntityPlayer player, ItemStack stack) {
        if (player == null || !isLoaded()) {
            return;
        }
        try {
            BackhandHelper.setOffhandItem(player, stack);
        } catch (Throwable ignored) {}
    }

    public static ItemStack getMainhandItem(EntityPlayer player) {
        if (player == null || !isLoaded()) {
            return null;
        }
        try {
            return BackhandHelper.getMainhandItem(player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isUsingOffhand(EntityPlayer player) {
        if (player == null || !isLoaded()) {
            return false;
        }
        try {
            return BackhandHelper.isUsingOffhand(player);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int getOffhandSlot(EntityPlayer player) {
        if (player == null || !isLoaded()) {
            return -1;
        }
        try {
            return BackhandHelper.getOffhandSlot(player);
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public static boolean isOffhandItemInUse(EntityPlayer player) {
        if (player == null || !isLoaded()) {
            return false;
        }
        try {
            return BackhandHelper.isOffhandItemInUse(player);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int getOffhandHotbarXOffset() {
        if (!isLoaded()) {
            return 0;
        }
        try {
            return BackhandHelper.getOffhandHotbarXOffset();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getOffhandHotbarYOffset() {
        if (!isLoaded()) {
            return 0;
        }
        try {
            return BackhandHelper.getOffhandHotbarYOffset();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static final class BackhandHelper {

        private BackhandHelper() {}

        static ItemStack getOffhandItem(EntityPlayer player) {
            return xonin.backhand.api.core.BackhandUtils.getOffhandItem(player);
        }

        static void setOffhandItem(EntityPlayer player, ItemStack stack) {
            xonin.backhand.api.core.BackhandUtils.setPlayerOffhandItem(player, stack);
        }

        static ItemStack getMainhandItem(EntityPlayer player) {
            if (player instanceof xonin.backhand.api.core.IBackhandPlayer) {
                return ((xonin.backhand.api.core.IBackhandPlayer) player).getMainhandItem();
            }
            return null;
        }

        static boolean isUsingOffhand(EntityPlayer player) {
            return xonin.backhand.api.core.BackhandUtils.isUsingOffhand(player);
        }

        static int getOffhandSlot(EntityPlayer player) {
            return xonin.backhand.api.core.BackhandUtils.getOffhandSlot(player);
        }

        static boolean isOffhandItemInUse(EntityPlayer player) {
            if (player instanceof xonin.backhand.api.core.IBackhandPlayer) {
                return ((xonin.backhand.api.core.IBackhandPlayer) player).isOffhandItemInUse();
            }
            return false;
        }

        static int getOffhandHotbarXOffset() throws ReflectiveOperationException {
            return Class.forName("xonin.backhand.utils.BackhandConfigClient")
                .getField("offhandHotbarSlotXOffset")
                .getInt(null);
        }

        static int getOffhandHotbarYOffset() throws ReflectiveOperationException {
            return Class.forName("xonin.backhand.utils.BackhandConfigClient")
                .getField("offhandHotbarSlotYOffset")
                .getInt(null);
        }
    }
}
