package com.marrybye.combatbackport.client;

import java.util.ArrayList;
import java.util.List;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.AttackIndicatorMode;
import com.marrybye.mbui.api.MbConfigCategory;
import com.marrybye.mbui.api.MbConfigScreenBuilder;
import com.marrybye.mbui.api.MbConfigScreenProvider;
import com.marrybye.mbui.ui.UiIcons;

public class CombatConfigProvider implements MbConfigScreenProvider {

    @Override
    public String getModId() {
        return CombatBackport.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.combatbackport.title";
    }

    @Override
    public void build(MbConfigScreenBuilder builder) {
        MbConfigCategory client = builder.category("client", "config.combatbackport.category.client", UiIcons.COMPASS);
        builder.enumCycle(
            client,
            "config.combatbackport.attackIndicatorMode",
            "config.combatbackport.attackIndicatorMode.tooltip",
            () -> Config.attackIndicatorMode,
            value -> Config.attackIndicatorMode = value,
            AttackIndicatorMode.CROSSHAIR,
            AttackIndicatorMode.values());
        builder.bool(
            client,
            "config.combatbackport.enableItemReequipAnimation",
            "config.combatbackport.enableItemReequipAnimation.tooltip",
            () -> Config.enableItemReequipAnimation,
            value -> Config.enableItemReequipAnimation = value,
            true);

        MbConfigCategory combat = builder
            .category("combat", "config.combatbackport.category.combat", UiIcons.DIAMOND_SWORD);
        builder.bool(
            combat,
            "config.combatbackport.enableAttackCooldown",
            "config.combatbackport.enableAttackCooldown.tooltip",
            () -> Config.enableAttackCooldown,
            value -> Config.enableAttackCooldown = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableSweepAttack",
            "config.combatbackport.enableSweepAttack.tooltip",
            () -> Config.enableSweepAttack,
            value -> Config.enableSweepAttack = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableDamageScaling",
            "config.combatbackport.enableDamageScaling.tooltip",
            () -> Config.enableDamageScaling,
            value -> Config.enableDamageScaling = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableKnockbackScaling",
            "config.combatbackport.enableKnockbackScaling.tooltip",
            () -> Config.enableKnockbackScaling,
            value -> Config.enableKnockbackScaling = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableAirSwingCooldown",
            "config.combatbackport.enableAirSwingCooldown.tooltip",
            () -> Config.enableAirSwingCooldown,
            value -> Config.enableAirSwingCooldown = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableItemSwitchCooldown",
            "config.combatbackport.enableItemSwitchCooldown.tooltip",
            () -> Config.enableItemSwitchCooldown,
            value -> Config.enableItemSwitchCooldown = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableWeaponDamageRebalance",
            "config.combatbackport.enableWeaponDamageRebalance.tooltip",
            () -> Config.enableWeaponDamageRebalance,
            value -> Config.enableWeaponDamageRebalance = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableModernArmorSystem",
            "config.combatbackport.enableModernArmorSystem.tooltip",
            () -> Config.enableModernArmorSystem,
            value -> Config.enableModernArmorSystem = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.disableSwordBlocking",
            "config.combatbackport.disableSwordBlocking.tooltip",
            () -> Config.disableSwordBlocking,
            value -> Config.disableSwordBlocking = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableModernSharpness",
            "config.combatbackport.enableModernSharpness.tooltip",
            () -> Config.enableModernSharpness,
            value -> Config.enableModernSharpness = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.enableModernProtection",
            "config.combatbackport.enableModernProtection.tooltip",
            () -> Config.enableModernProtection,
            value -> Config.enableModernProtection = value,
            true);

        MbConfigCategory shield = builder
            .category("shield", "config.combatbackport.category.shield", UiIcons.CRAFTING_TABLE);
        builder.bool(
            shield,
            "config.combatbackport.enableShield",
            "config.combatbackport.enableShield.tooltip",
            () -> Config.enableShield,
            value -> Config.enableShield = value,
            true);
        builder.bool(
            shield,
            "config.combatbackport.enableShieldTuckAway",
            "config.combatbackport.enableShieldTuckAway.tooltip",
            () -> Config.enableShieldTuckAway,
            value -> Config.enableShieldTuckAway = value,
            true);
        builder.string(
            shield,
            "config.combatbackport.customTwoHandedWeapons",
            "config.combatbackport.customTwoHandedWeapons.tooltip",
            () -> join(Config.customTwoHandedWeapons),
            value -> Config.customTwoHandedWeapons = split(value),
            "");
        builder.string(
            shield,
            "config.combatbackport.customRangedWeapons",
            "config.combatbackport.customRangedWeapons.tooltip",
            () -> join(Config.customRangedWeapons),
            value -> Config.customRangedWeapons = split(value),
            "");

        MbConfigCategory enchantments = builder
            .category("enchantments", "config.combatbackport.category.enchantments", UiIcons.BOOK_ENCHANTED);
        builder.bool(
            enchantments,
            "config.combatbackport.enableSweepingEdgeEnchantment",
            "config.combatbackport.enableSweepingEdgeEnchantment.tooltip",
            () -> Config.enableSweepingEdgeEnchantment,
            value -> Config.enableSweepingEdgeEnchantment = value,
            true);
        builder.integer(
            enchantments,
            "config.combatbackport.sweepingEdgeEnchantmentId",
            "config.combatbackport.sweepingEdgeEnchantmentId.tooltip",
            () -> Config.sweepingEdgeEnchantmentId,
            value -> Config.sweepingEdgeEnchantmentId = value,
            74,
            0,
            255);
        builder.bool(
            enchantments,
            "config.combatbackport.enableMendingEnchantment",
            "config.combatbackport.enableMendingEnchantment.tooltip",
            () -> Config.enableMendingEnchantment,
            value -> Config.enableMendingEnchantment = value,
            true);
        builder.integer(
            enchantments,
            "config.combatbackport.mendingEnchantmentId",
            "config.combatbackport.mendingEnchantmentId.tooltip",
            () -> Config.mendingEnchantmentId,
            value -> Config.mendingEnchantmentId = value,
            75,
            0,
            255);

        MbConfigCategory hunger = builder.category("hunger", "config.combatbackport.category.hunger", UiIcons.PORKCHOP);
        builder.bool(
            hunger,
            "config.combatbackport.enableModernHungerRegen",
            "config.combatbackport.enableModernHungerRegen.tooltip",
            () -> Config.enableModernHungerRegen,
            value -> Config.enableModernHungerRegen = value,
            true);
        builder.integer(
            hunger,
            "config.combatbackport.fastRegenTickInterval",
            "config.combatbackport.fastRegenTickInterval.tooltip",
            () -> Config.fastRegenTickInterval,
            value -> Config.fastRegenTickInterval = value,
            10,
            1,
            1000);
        builder.integer(
            hunger,
            "config.combatbackport.normalRegenTickInterval",
            "config.combatbackport.normalRegenTickInterval.tooltip",
            () -> Config.normalRegenTickInterval,
            value -> Config.normalRegenTickInterval = value,
            80,
            1,
            1000);
        builder.integer(
            hunger,
            "config.combatbackport.starveTickInterval",
            "config.combatbackport.starveTickInterval.tooltip",
            () -> Config.starveTickInterval,
            value -> Config.starveTickInterval = value,
            80,
            1,
            1000);
        builder.decimal(
            hunger,
            "config.combatbackport.fastRegenExhaustion",
            "config.combatbackport.fastRegenExhaustion.tooltip",
            () -> Config.fastRegenExhaustion,
            value -> Config.fastRegenExhaustion = value,
            6.0F,
            0.1F,
            40.0F,
            0.1F);
        builder.decimal(
            hunger,
            "config.combatbackport.normalRegenExhaustion",
            "config.combatbackport.normalRegenExhaustion.tooltip",
            () -> Config.normalRegenExhaustion,
            value -> Config.normalRegenExhaustion = value,
            6.0F,
            0.1F,
            40.0F,
            0.1F);
        builder.integer(
            hunger,
            "config.combatbackport.fastRegenMinFood",
            "config.combatbackport.fastRegenMinFood.tooltip",
            () -> Config.fastRegenMinFood,
            value -> Config.fastRegenMinFood = value,
            20,
            1,
            20);
        builder.integer(
            hunger,
            "config.combatbackport.normalRegenMinFood",
            "config.combatbackport.normalRegenMinFood.tooltip",
            () -> Config.normalRegenMinFood,
            value -> Config.normalRegenMinFood = value,
            18,
            1,
            20);

        MbConfigCategory weapons = builder
            .category("weapons", "config.combatbackport.category.weapons", UiIcons.DIAMOND_SWORD);
        builder.string(
            weapons,
            "config.combatbackport.customWeaponSpeeds",
            "config.combatbackport.customWeaponSpeeds.tooltip",
            () -> join(Config.customWeaponSpeeds),
            value -> Config.customWeaponSpeeds = split(value),
            "");
        builder.string(
            weapons,
            "config.combatbackport.customWeaponDamages",
            "config.combatbackport.customWeaponDamages.tooltip",
            () -> join(Config.customWeaponDamages),
            value -> Config.customWeaponDamages = split(value),
            "");
        builder.string(
            weapons,
            "config.combatbackport.customSweepItems",
            "config.combatbackport.customSweepItems.tooltip",
            () -> join(Config.customSweepItems),
            value -> Config.customSweepItems = split(value),
            "");
        builder.bool(
            combat,
            "config.combatbackport.debugLogging",
            "config.combatbackport.debugLogging.tooltip",
            () -> Config.debugLogging,
            value -> Config.debugLogging = value,
            false);

        builder.onSave(Config::saveConfig);
    }

    private static String join(String[] entries) {
        if (entries == null || entries.length == 0) return "";
        StringBuilder text = new StringBuilder();
        for (String entry : entries) {
            if (entry == null || entry.trim()
                .isEmpty()) continue;
            if (text.length() > 0) text.append("; ");
            text.append(entry.trim());
        }
        return text.toString();
    }

    private static String[] split(String text) {
        if (text == null || text.trim()
            .isEmpty()) {
            return new String[0];
        }

        String[] parts = text.split(";");
        List<String> entries = new ArrayList<String>();
        for (String part : parts) {
            String entry = part.trim();
            if (!entry.isEmpty()) entries.add(entry);
        }
        return entries.toArray(new String[0]);
    }
}
