package com.marrybye.combatbackport.compat;

import java.lang.reflect.Field;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragonPart;

import cpw.mods.fml.common.Loader;

public class EtFuturumCompat {

    private static Boolean etFuturumLoaded = null;
    private static Boolean mendingEnabled = null;
    private static Integer mendingId = null;
    private static Field combatSoundsField = null;
    private static boolean combatSoundsFieldChecked = false;

    private static boolean isEtFuturumLoaded() {
        if (etFuturumLoaded == null) {
            etFuturumLoaded = Loader.isModLoaded("etfuturum");
        }
        return etFuturumLoaded;
    }

    public static boolean isMendingEnabledInEtFuturum() {
        if (!isEtFuturumLoaded()) {
            return false;
        }
        if (mendingEnabled == null) {
            try {
                Class<?> cfgClass = Class.forName("ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions");
                Field field = cfgClass.getField("enableMending");
                mendingEnabled = field.getBoolean(null);
            } catch (Throwable t) {
                mendingEnabled = false;
            }
        }
        return mendingEnabled;
    }

    private static Field getCombatSoundsField() {
        if (!combatSoundsFieldChecked) {
            combatSoundsFieldChecked = true;
            if (isEtFuturumLoaded()) {
                try {
                    combatSoundsField = Class.forName("ganymedes01.etfuturum.configuration.configs.ConfigSounds")
                        .getField("combatSounds");
                } catch (Throwable t) {
                    combatSoundsField = null;
                }
            }
        }
        return combatSoundsField;
    }

    /**
     * Whether Et Futurum plays its own sounds for landed player hits. Read on every call because the option can change
     * at runtime.
     */
    public static boolean areCombatSoundsEnabled() {
        Field field = getCombatSoundsField();
        try {
            return field != null && field.getBoolean(null);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Whether Et Futurum plays the sound of a landed hit on this target, so Combat Backport must not play a second one.
     */
    public static boolean playsHitSound(Entity target) {
        return (target instanceof EntityLivingBase || target instanceof EntityDragonPart) && areCombatSoundsEnabled();
    }

    /**
     * Turns the Et Futurum hit sounds on or off. Used to keep the secondary targets of a sweep silent, as in 26.4; the
     * caller restores the previous value.
     */
    public static void setCombatSounds(boolean enabled) {
        Field field = getCombatSoundsField();
        try {
            if (field != null) {
                field.setBoolean(null, enabled);
            }
        } catch (Throwable ignored) {}
    }

    public static int getEtFuturumMendingId() {
        if (!isMendingEnabledInEtFuturum()) {
            return -1;
        }
        if (mendingId == null) {
            try {
                Class<?> cfgClass = Class.forName("ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions");
                Field field = cfgClass.getField("mendingID");
                mendingId = field.getInt(null);
            } catch (Throwable t) {
                mendingId = -1;
            }
        }
        return mendingId != null ? mendingId : -1;
    }
}
