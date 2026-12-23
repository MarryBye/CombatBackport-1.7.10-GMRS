package com.marrybye.combatbackport;

import java.io.File;

import net.minecraft.enchantment.Enchantment;
import net.minecraftforge.common.config.Configuration;

import com.marrybye.combatbackport.combat.AttackIndicatorMode;
import com.marrybye.combatbackport.combat.WeaponRegistry;
import com.marrybye.combatbackport.compat.TwoHandedCompat;
import com.marrybye.combatbackport.network.PacketSyncConfig;

public class Config {

    public static Configuration configuration;

    // HUD / Client
    public static AttackIndicatorMode attackIndicatorMode = AttackIndicatorMode.CROSSHAIR;
    public static boolean enableModernHealthHud = true;

    // Combat Mechanics
    public static boolean enableAttackCooldown = true;
    public static boolean enableSweepAttack = true;
    public static boolean enableDamageScaling = true;
    public static boolean enableKnockbackScaling = true;
    public static boolean enableAirSwingCooldown = true;
    public static boolean enableItemSwitchCooldown = true;
    public static boolean enableItemReequipAnimation = true;

    // 1.9+ Rebalance Mechanics
    public static boolean enableWeaponDamageRebalance = true;
    public static boolean enableModernArmorSystem = true;
    public static boolean disableSwordBlocking = true;
    public static boolean enableModernSharpness = true;
    public static boolean enableModernProtection = true;
    public static boolean enableSweepingEdgeEnchantment = true;
    public static int sweepingEdgeEnchantmentId = 74;
    public static boolean enableShield = true;
    public static boolean enableShieldTuckAway = true;
    public static boolean enableMendingEnchantment = true;
    public static int mendingEnchantmentId = 75;
    public static boolean enableModernHungerRegen = true;
    public static boolean enableModernHungerExhaustion = true;
    public static int fastRegenTickInterval = 10;
    public static int normalRegenTickInterval = 80;
    public static int starveTickInterval = 80;
    public static float fastRegenExhaustion = 6.0F;
    public static float normalRegenExhaustion = 6.0F;
    public static int fastRegenMinFood = 20;
    public static int normalRegenMinFood = 18;
    public static boolean enableDebugLogging = false;

    // Shield mechanics
    public static int shieldBlockDelayTicks = 5;
    public static float shieldDamageReduction = 1.0F;
    public static int shieldDisableDurationTicks = 100;
    public static boolean axeAlwaysDisablesShield = true;

    // Swing Through Grass
    public static boolean enableSwingThroughGrass = true;
    public static boolean swingThroughLeaves = false;
    public static String[] swingThroughCustomBlocks = new String[0];

    // Custom items configuration
    public static String[] customWeaponSpeeds = new String[0];
    public static String[] customWeaponDamages = new String[0];
    public static String[] customSweepItems = new String[0];
    public static String[] customTwoHandedWeapons = new String[0];
    public static String[] customRangedWeapons = new String[0];

    private static volatile boolean resyncRequested = false;
    private static boolean serverSyncActive = false;
    private static ServerSyncSnapshot localSnapshot = null;

    private static final class ServerSyncSnapshot {

        boolean enableAttackCooldown;
        boolean enableDamageScaling;
        boolean enableKnockbackScaling;
        boolean enableSweepAttack;
        boolean enableAirSwingCooldown;
        boolean enableItemSwitchCooldown;
        boolean enableWeaponDamageRebalance;
        boolean disableSwordBlocking;
        boolean enableShield;
        boolean enableShieldTuckAway;
        boolean enableSwingThroughGrass;
        boolean swingThroughLeaves;
        boolean axeAlwaysDisablesShield;
        int shieldBlockDelayTicks;
        int shieldDisableDurationTicks;
        float shieldDamageReduction;
        String[] customWeaponSpeeds;
        String[] customWeaponDamages;
        String[] customSweepItems;
        String[] customTwoHandedWeapons;
        String[] customRangedWeapons;
        String[] swingThroughCustomBlocks;

        static ServerSyncSnapshot capture() {
            ServerSyncSnapshot s = new ServerSyncSnapshot();
            s.enableAttackCooldown = Config.enableAttackCooldown;
            s.enableDamageScaling = Config.enableDamageScaling;
            s.enableKnockbackScaling = Config.enableKnockbackScaling;
            s.enableSweepAttack = Config.enableSweepAttack;
            s.enableAirSwingCooldown = Config.enableAirSwingCooldown;
            s.enableItemSwitchCooldown = Config.enableItemSwitchCooldown;
            s.enableWeaponDamageRebalance = Config.enableWeaponDamageRebalance;
            s.disableSwordBlocking = Config.disableSwordBlocking;
            s.enableShield = Config.enableShield;
            s.enableShieldTuckAway = Config.enableShieldTuckAway;
            s.enableSwingThroughGrass = Config.enableSwingThroughGrass;
            s.swingThroughLeaves = Config.swingThroughLeaves;
            s.axeAlwaysDisablesShield = Config.axeAlwaysDisablesShield;
            s.shieldBlockDelayTicks = Config.shieldBlockDelayTicks;
            s.shieldDisableDurationTicks = Config.shieldDisableDurationTicks;
            s.shieldDamageReduction = Config.shieldDamageReduction;
            s.customWeaponSpeeds = Config.customWeaponSpeeds != null ? Config.customWeaponSpeeds.clone()
                : new String[0];
            s.customWeaponDamages = Config.customWeaponDamages != null ? Config.customWeaponDamages.clone()
                : new String[0];
            s.customSweepItems = Config.customSweepItems != null ? Config.customSweepItems.clone() : new String[0];
            s.customTwoHandedWeapons = Config.customTwoHandedWeapons != null ? Config.customTwoHandedWeapons.clone()
                : new String[0];
            s.customRangedWeapons = Config.customRangedWeapons != null ? Config.customRangedWeapons.clone()
                : new String[0];
            s.swingThroughCustomBlocks = Config.swingThroughCustomBlocks != null
                ? Config.swingThroughCustomBlocks.clone()
                : new String[0];
            return s;
        }

        void restore() {
            Config.enableAttackCooldown = this.enableAttackCooldown;
            Config.enableDamageScaling = this.enableDamageScaling;
            Config.enableKnockbackScaling = this.enableKnockbackScaling;
            Config.enableSweepAttack = this.enableSweepAttack;
            Config.enableAirSwingCooldown = this.enableAirSwingCooldown;
            Config.enableItemSwitchCooldown = this.enableItemSwitchCooldown;
            Config.enableWeaponDamageRebalance = this.enableWeaponDamageRebalance;
            Config.disableSwordBlocking = this.disableSwordBlocking;
            Config.enableShield = this.enableShield;
            Config.enableShieldTuckAway = this.enableShieldTuckAway;
            Config.enableSwingThroughGrass = this.enableSwingThroughGrass;
            Config.swingThroughLeaves = this.swingThroughLeaves;
            Config.axeAlwaysDisablesShield = this.axeAlwaysDisablesShield;
            Config.shieldBlockDelayTicks = this.shieldBlockDelayTicks;
            Config.shieldDisableDurationTicks = this.shieldDisableDurationTicks;
            Config.shieldDamageReduction = this.shieldDamageReduction;
            Config.customWeaponSpeeds = this.customWeaponSpeeds;
            Config.customWeaponDamages = this.customWeaponDamages;
            Config.customSweepItems = this.customSweepItems;
            Config.customTwoHandedWeapons = this.customTwoHandedWeapons;
            Config.customRangedWeapons = this.customRangedWeapons;
            Config.swingThroughCustomBlocks = this.swingThroughCustomBlocks;
        }
    }

    public static void synchronizeConfiguration(File configFile) {
        if (configuration == null) {
            configuration = new Configuration(configFile);
        }

        attackIndicatorMode = AttackIndicatorMode.fromString(
            configuration.getString(
                "attackIndicatorMode",
                "client",
                attackIndicatorMode.name(),
                "Attack indicator position. Options: CROSSHAIR, HOTBAR, DISABLED"));

        enableModernHealthHud = configuration.getBoolean(
            "enableModernHealthHud",
            "client",
            enableModernHealthHud,
            "Use the 26.4 health HUD with heart damage/healing blink and regeneration bounce.");

        enableAttackCooldown = configuration.getBoolean(
            "enableAttackCooldown",
            "combat",
            enableAttackCooldown,
            "Enable modern attack cooldown mechanic.");

        enableSweepAttack = configuration.getBoolean(
            "enableSweepAttack",
            "combat",
            enableSweepAttack,
            "Enable modern sweep attack (AoE damage and knockback on fully-charged sword strikes).");

        enableDamageScaling = configuration.getBoolean(
            "enableDamageScaling",
            "combat",
            enableDamageScaling,
            "Scale damage based on attack cooldown readiness (Damage * (0.2 + charge^2 * 0.8)).");

        enableKnockbackScaling = configuration.getBoolean(
            "enableKnockbackScaling",
            "combat",
            enableKnockbackScaling,
            "Suppress the sprint knockback bonus when the attack is not fully charged. Base knockback and the Knockback enchantment are unchanged, as in 1.9+.");

        enableAirSwingCooldown = configuration.getBoolean(
            "enableAirSwingCooldown",
            "combat",
            enableAirSwingCooldown,
            "Reset attack cooldown when swinging at empty air, as in 1.9+.");

        enableItemSwitchCooldown = configuration.getBoolean(
            "enableItemSwitchCooldown",
            "combat",
            enableItemSwitchCooldown,
            "Reset attack cooldown when switching active hotbar item.");

        enableItemReequipAnimation = configuration.getBoolean(
            "enableItemReequipAnimation",
            "client",
            enableItemReequipAnimation,
            "Enable modern 1.9+ item re-equip rising animation based on attack cooldown.");

        enableWeaponDamageRebalance = configuration.getBoolean(
            "enableWeaponDamageRebalance",
            "combat",
            enableWeaponDamageRebalance,
            "Rebalance weapons and tools damage according to Minecraft 1.9+ stats.");

        enableModernArmorSystem = configuration.getBoolean(
            "enableModernArmorSystem",
            "combat",
            enableModernArmorSystem,
            "Enable modern 1.9+ armor calculation formula with damage diminishing returns and diamond armor toughness.");

        disableSwordBlocking = configuration.getBoolean(
            "disableSwordBlocking",
            "combat",
            disableSwordBlocking,
            "Disable sword blocking on right click (1.9+ combat style).");

        enableModernSharpness = configuration.getBoolean(
            "enableModernSharpness",
            "combat",
            enableModernSharpness,
            "Update Sharpness enchantment to 1.9+ (+1.0 at level 1, +0.5 per additional level).");

        enableModernProtection = configuration.getBoolean(
            "enableModernProtection",
            "combat",
            enableModernProtection,
            "Update Protection enchantment to 1.9+ linear EPF without RNG.");

        enableSweepingEdgeEnchantment = configuration.getBoolean(
            "enableSweepingEdgeEnchantment",
            "enchantments",
            enableSweepingEdgeEnchantment,
            "Enable Sweeping Edge enchantment (boosts sweep attack damage).");

        int maxEnchantId = getMaxEnchantmentId();

        sweepingEdgeEnchantmentId = configuration.getInt(
            "sweepingEdgeEnchantmentId",
            "enchantments",
            sweepingEdgeEnchantmentId,
            0,
            maxEnchantId,
            "Enchantment ID for Sweeping Edge. If this ID is already occupied by another mod or invalid, Combat Backport will automatically reassign it to the next available free ID and notify in the in-game chat.");

        enableMendingEnchantment = configuration.getBoolean(
            "enableMendingEnchantment",
            "enchantments",
            enableMendingEnchantment,
            "Enable Mending enchantment (repairs damaged items when collecting XP).");

        mendingEnchantmentId = configuration.getInt(
            "mendingEnchantmentId",
            "enchantments",
            mendingEnchantmentId,
            0,
            maxEnchantId,
            "Enchantment ID for Mending. If this ID is already occupied by another mod or invalid, Combat Backport will automatically reassign it to the next available free ID and notify in the in-game chat.");

        enableShield = configuration.getBoolean(
            "enableShield",
            "combat",
            enableShield,
            "Enable modern 1.9+ shield item, blocking, axe disabling, and planks repair.");

        enableModernHungerRegen = configuration.getBoolean(
            "enableModernHungerRegen",
            "combat",
            enableModernHungerRegen,
            "Enable modern 1.9+ rapid health regeneration when saturation is high and hunger bar is full.");

        enableModernHungerExhaustion = configuration.getBoolean(
            "enableModernHungerExhaustion",
            "hunger",
            enableModernHungerExhaustion,
            "Use modern 26.4 hunger exhaustion values for attacks, jumping, swimming, walking, damage, and mining.");

        fastRegenTickInterval = configuration.getInt(
            "fastRegenTickInterval",
            "combat",
            fastRegenTickInterval,
            1,
            1000,
            "Tick interval for rapid saturated regeneration (mode 1). Vanilla is 10 ticks (0.5s).");

        normalRegenTickInterval = configuration.getInt(
            "normalRegenTickInterval",
            "combat",
            normalRegenTickInterval,
            1,
            1000,
            "Tick interval for normal regeneration (mode 2). Vanilla is 80 ticks (4.0s).");

        starveTickInterval = configuration.getInt(
            "starveTickInterval",
            "combat",
            starveTickInterval,
            1,
            1000,
            "Tick interval for starvation damage when hunger is empty. Vanilla is 80 ticks (4.0s).");

        fastRegenExhaustion = configuration.getFloat(
            "fastRegenExhaustion",
            "combat",
            fastRegenExhaustion,
            0.1F,
            40.0F,
            "Exhaustion added by a full rapid heal; saturation spent per heal is capped at this value. Vanilla 26.4 is 6.0; 1.9.4 is 4.0.");

        normalRegenExhaustion = configuration.getFloat(
            "normalRegenExhaustion",
            "combat",
            normalRegenExhaustion,
            0.1F,
            40.0F,
            "Exhaustion added by each normal heal. Vanilla 26.4 is 6.0; 1.9.4 is 4.0.");

        fastRegenMinFood = configuration.getInt(
            "fastRegenMinFood",
            "combat",
            fastRegenMinFood,
            1,
            20,
            "Minimum food level required for rapid saturated regeneration. Vanilla 1.9+ is 20.");

        normalRegenMinFood = configuration.getInt(
            "normalRegenMinFood",
            "combat",
            normalRegenMinFood,
            1,
            20,
            "Minimum food level required for normal regeneration. Vanilla 1.9+ is 18.");

        customWeaponSpeeds = configuration.getStringList(
            "customWeaponSpeeds",
            "weapons",
            customWeaponSpeeds,
            "Custom weapon attack speeds in format 'modid:item_name=speed'.");

        customWeaponDamages = configuration.getStringList(
            "customWeaponDamages",
            "weapons",
            customWeaponDamages,
            "Custom weapon base damages in format 'modid:item_name=damage'.");

        customSweepItems = configuration.getStringList(
            "customSweepItems",
            "weapons",
            customSweepItems,
            "Items forced to enable sweep attacks in format 'modid:item_name'.");

        enableShieldTuckAway = configuration.getBoolean(
            "enableShieldTuckAway",
            "shield",
            enableShieldTuckAway,
            "Tuck away (lower down and disable) offhand shield when holding or charging two-handed or ranged weapons.");

        customTwoHandedWeapons = configuration.getStringList(
            "customTwoHandedWeapons",
            "shield",
            customTwoHandedWeapons,
            "Registry names of custom two-handed weapons in format 'modid:item_name'.");

        customRangedWeapons = configuration.getStringList(
            "customRangedWeapons",
            "shield",
            customRangedWeapons,
            "Registry names of custom ranged weapons in format 'modid:item_name'.");

        shieldBlockDelayTicks = configuration.getInt(
            "shieldBlockDelayTicks",
            "shield",
            shieldBlockDelayTicks,
            0,
            40,
            "Ticks a shield must be held before it blocks damage. Vanilla 26.4 is 5 ticks (0.25s).");

        shieldDamageReduction = configuration.getFloat(
            "shieldDamageReduction",
            "shield",
            shieldDamageReduction,
            0.0F,
            1.0F,
            "Fraction of incoming damage blocked by a shield. Vanilla 26.4 is 1.0 (100%).");

        shieldDisableDurationTicks = configuration.getInt(
            "shieldDisableDurationTicks",
            "shield",
            shieldDisableDurationTicks,
            0,
            600,
            "Ticks a shield is disabled after an axe hit. Vanilla is 100 ticks (5s).");

        axeAlwaysDisablesShield = configuration.getBoolean(
            "axeAlwaysDisablesShield",
            "shield",
            axeAlwaysDisablesShield,
            "Axes always disable shields (26.4). When false, use the 1.9.4 chance formula: 25% + 5% per Efficiency level, 100% on a sprint attack.");

        enableSwingThroughGrass = configuration.getBoolean(
            "enableSwingThroughGrass",
            "combat",
            enableSwingThroughGrass,
            "Allow left-click attacks to hit entities through grass, flowers, webs, and other non-solid blocks without breaking them.");

        swingThroughLeaves = configuration.getBoolean(
            "swingThroughLeaves",
            "combat",
            swingThroughLeaves,
            "Also allow attacks to pass through leaves. Leaves have collision, so this is optional.");

        swingThroughCustomBlocks = configuration.getStringList(
            "swingThroughCustomBlocks",
            "combat",
            swingThroughCustomBlocks,
            "Extra passable block registry names for Swing Through Grass in format 'modid:block_name'.");

        enableDebugLogging = configuration.getBoolean(
            "enableDebugLogging",
            "client",
            enableDebugLogging,
            "Write diagnostic messages to the log (off by default).");

        refreshWeaponCaches();

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    public static int getMaxEnchantmentId() {
        int maxEnchantId = 255;
        try {
            if (Enchantment.enchantmentsList != null) {
                maxEnchantId = Math.max(255, Enchantment.enchantmentsList.length - 1);
            }
        } catch (Throwable ignored) {}
        return maxEnchantId;
    }

    /**
     * Applies the server runtime override to the local client state without touching the local configuration file.
     */
    public static void applyServerSync(PacketSyncConfig packet) {
        if (!serverSyncActive) {
            localSnapshot = ServerSyncSnapshot.capture();
            serverSyncActive = true;
        }
        enableAttackCooldown = packet.enableAttackCooldown;
        enableDamageScaling = packet.enableDamageScaling;
        enableKnockbackScaling = packet.enableKnockbackScaling;
        enableSweepAttack = packet.enableSweepAttack;
        enableAirSwingCooldown = packet.enableAirSwingCooldown;
        enableItemSwitchCooldown = packet.enableItemSwitchCooldown;
        enableWeaponDamageRebalance = packet.enableWeaponDamageRebalance;
        disableSwordBlocking = packet.disableSwordBlocking;
        enableShield = packet.enableShield;
        enableShieldTuckAway = packet.enableShieldTuckAway;
        enableSwingThroughGrass = packet.enableSwingThroughGrass;
        swingThroughLeaves = packet.swingThroughLeaves;
        axeAlwaysDisablesShield = packet.axeAlwaysDisablesShield;
        shieldBlockDelayTicks = packet.shieldBlockDelayTicks;
        shieldDisableDurationTicks = packet.shieldDisableDurationTicks;
        shieldDamageReduction = packet.shieldDamageReduction;
        customWeaponSpeeds = packet.customWeaponSpeeds != null ? packet.customWeaponSpeeds : new String[0];
        customWeaponDamages = packet.customWeaponDamages != null ? packet.customWeaponDamages : new String[0];
        customSweepItems = packet.customSweepItems != null ? packet.customSweepItems : new String[0];
        customTwoHandedWeapons = packet.customTwoHandedWeapons != null ? packet.customTwoHandedWeapons : new String[0];
        customRangedWeapons = packet.customRangedWeapons != null ? packet.customRangedWeapons : new String[0];
        swingThroughCustomBlocks = packet.swingThroughCustomBlocks != null ? packet.swingThroughCustomBlocks
            : new String[0];
        refreshWeaponCaches();
    }

    /**
     * Restores local values after leaving a server that sent a runtime override.
     */
    public static void restoreLocalConfigAfterDisconnect() {
        if (!serverSyncActive) {
            return;
        }
        if (localSnapshot != null) {
            localSnapshot.restore();
            localSnapshot = null;
        }
        serverSyncActive = false;
        refreshWeaponCaches();
    }

    /**
     * Rebuilds the runtime weapon tables from the currently loaded lists. Runs at startup and after the in-game screen
     * applies changes, so a new custom entry works without restarting.
     */
    public static void refreshWeaponCaches() {
        WeaponRegistry.clearCache();
        WeaponRegistry.CUSTOM_SPEEDS.clear();
        for (String entry : customWeaponSpeeds) {
            String[] parts = entry.split("=");
            if (parts.length == 2) {
                try {
                    float speed = Float.parseFloat(parts[1].trim());
                    if (speed > 0.0F && !Float.isInfinite(speed)) {
                        WeaponRegistry.CUSTOM_SPEEDS.put(parts[0].trim(), speed);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }

        WeaponRegistry.CUSTOM_DAMAGES.clear();
        for (String entry : customWeaponDamages) {
            String[] parts = entry.split("=");
            if (parts.length == 2) {
                try {
                    float damage = Float.parseFloat(parts[1].trim());
                    if (damage >= 0.0F && !Float.isInfinite(damage)) {
                        WeaponRegistry.CUSTOM_DAMAGES.put(parts[0].trim(), damage);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }

        WeaponRegistry.CUSTOM_SWEEP_ITEMS.clear();
        for (String entry : customSweepItems) {
            if (!entry.trim()
                .isEmpty()) {
                WeaponRegistry.CUSTOM_SWEEP_ITEMS.add(entry.trim());
            }
        }

        TwoHandedCompat.init(customTwoHandedWeapons, customRangedWeapons);
    }

    public static void saveConfig() {
        if (configuration == null) {
            return;
        }

        // While connected to a server, server-synchronized fields in the local file must stay at the pre-session
        // local values; the runtime override remains active in memory until disconnect.
        ServerSyncSnapshot serverValues = serverSyncActive && localSnapshot != null ? localSnapshot
            : ServerSyncSnapshot.capture();

        configuration.get("client", "attackIndicatorMode", attackIndicatorMode.name())
            .set(attackIndicatorMode.name());
        configuration.get("client", "enableModernHealthHud", true, "Use the modern health HUD.")
            .set(enableModernHealthHud);
        configuration.get("client", "enableItemReequipAnimation", true, "Enable item re-equip animation.")
            .set(enableItemReequipAnimation);
        configuration.get("client", "enableDebugLogging", false, "Write diagnostic messages to the log.")
            .set(enableDebugLogging);

        configuration.get("combat", "enableAttackCooldown", true, "Enable attack cooldown.")
            .set(serverValues.enableAttackCooldown);
        configuration.get("combat", "enableSweepAttack", true, "Enable sweep attacks.")
            .set(serverValues.enableSweepAttack);
        configuration.get("combat", "enableDamageScaling", true, "Enable damage scaling.")
            .set(serverValues.enableDamageScaling);
        configuration.get("combat", "enableKnockbackScaling", true, "Suppress sprint knockback on partial charge.")
            .set(serverValues.enableKnockbackScaling);
        configuration.get("combat", "enableAirSwingCooldown", true, "Reset cooldown on an air swing.")
            .set(serverValues.enableAirSwingCooldown);
        configuration.get("combat", "enableItemSwitchCooldown", true, "Reset cooldown on item switch.")
            .set(serverValues.enableItemSwitchCooldown);
        configuration.get("combat", "enableWeaponDamageRebalance", true, "Rebalance weapon damage.")
            .set(serverValues.enableWeaponDamageRebalance);
        configuration.get("combat", "enableModernArmorSystem", true, "Enable the modern armor system.")
            .set(enableModernArmorSystem);
        configuration.get("combat", "disableSwordBlocking", true, "Disable sword blocking.")
            .set(serverValues.disableSwordBlocking);
        configuration.get("combat", "enableModernSharpness", true, "Enable modern Sharpness.")
            .set(enableModernSharpness);
        configuration.get("combat", "enableModernProtection", true, "Enable modern Protection.")
            .set(enableModernProtection);
        configuration.get("combat", "enableShield", true, "Enable shields.")
            .set(serverValues.enableShield);
        configuration.get("combat", "enableModernHungerRegen", true, "Enable modern hunger regeneration.")
            .set(enableModernHungerRegen);
        configuration.get("combat", "fastRegenTickInterval", 10, "Fast regeneration interval.")
            .set(fastRegenTickInterval);
        configuration.get("combat", "normalRegenTickInterval", 80, "Normal regeneration interval.")
            .set(normalRegenTickInterval);
        configuration.get("combat", "starveTickInterval", 80, "Starvation interval.")
            .set(starveTickInterval);
        configuration.get("combat", "fastRegenExhaustion", 6.0F, "Exhaustion added by a full rapid heal.")
            .set(fastRegenExhaustion);
        configuration.get("combat", "normalRegenExhaustion", 6.0F, "Exhaustion added by each normal heal.")
            .set(normalRegenExhaustion);
        configuration.get("combat", "fastRegenMinFood", 20, "Minimum food for fast regeneration.")
            .set(fastRegenMinFood);
        configuration.get("combat", "normalRegenMinFood", 18, "Minimum food for normal regeneration.")
            .set(normalRegenMinFood);
        configuration.get("combat", "enableSwingThroughGrass", true, "Attack through non-solid blocks.")
            .set(serverValues.enableSwingThroughGrass);
        configuration.get("combat", "swingThroughLeaves", false, "Also attack through leaves.")
            .set(serverValues.swingThroughLeaves);
        configuration.get("combat", "swingThroughCustomBlocks", new String[0], "Extra passable blocks.")
            .set(serverValues.swingThroughCustomBlocks);

        configuration.get("hunger", "enableModernHungerExhaustion", true, "Use modern exhaustion values.")
            .set(enableModernHungerExhaustion);

        configuration.get("enchantments", "enableSweepingEdgeEnchantment", true, "Enable Sweeping Edge.")
            .set(enableSweepingEdgeEnchantment);
        configuration.get("enchantments", "sweepingEdgeEnchantmentId", 74, "Sweeping Edge enchantment id.")
            .set(sweepingEdgeEnchantmentId);
        configuration.get("enchantments", "enableMendingEnchantment", true, "Enable Mending.")
            .set(enableMendingEnchantment);
        configuration.get("enchantments", "mendingEnchantmentId", 75, "Mending enchantment id.")
            .set(mendingEnchantmentId);

        configuration.get("weapons", "customWeaponSpeeds", new String[0], "Custom weapon attack speeds.")
            .set(serverValues.customWeaponSpeeds);
        configuration.get("weapons", "customWeaponDamages", new String[0], "Custom weapon base damages.")
            .set(serverValues.customWeaponDamages);
        configuration.get("weapons", "customSweepItems", new String[0], "Items forced to sweep.")
            .set(serverValues.customSweepItems);
        configuration.get("shield", "enableShieldTuckAway", true, "Tuck away shields for two-handed weapons.")
            .set(serverValues.enableShieldTuckAway);
        configuration.get("shield", "customTwoHandedWeapons", new String[0], "Custom two-handed weapons.")
            .set(serverValues.customTwoHandedWeapons);
        configuration.get("shield", "customRangedWeapons", new String[0], "Custom ranged weapons.")
            .set(serverValues.customRangedWeapons);
        configuration.get("shield", "shieldBlockDelayTicks", 5, "Shield block delay in ticks.")
            .set(serverValues.shieldBlockDelayTicks);
        configuration.get("shield", "shieldDamageReduction", 1.0F, "Fraction of damage blocked by a shield.")
            .set(serverValues.shieldDamageReduction);
        configuration.get("shield", "shieldDisableDurationTicks", 100, "Shield disable duration in ticks.")
            .set(serverValues.shieldDisableDurationTicks);
        configuration.get("shield", "axeAlwaysDisablesShield", true, "Axes always disable shields.")
            .set(serverValues.axeAlwaysDisablesShield);

        configuration.save();
        refreshWeaponCaches();
        resyncRequested = true;
    }

    /** Lets the server thread send changed options to players who are already connected (LAN guests). */
    public static boolean consumeResyncRequest() {
        if (!resyncRequested) {
            return false;
        }
        resyncRequested = false;
        return true;
    }
}
