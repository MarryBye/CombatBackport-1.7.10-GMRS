package com.marrybye.combatbackport.client;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.AttackIndicatorMode;
import com.marrybye.configui.api.ConfigCategory;
import com.marrybye.configui.api.ConfigScreenBuilder;
import com.marrybye.configui.api.ConfigScreenProvider;
import com.marrybye.configui.ui.UiIcons;

public class CombatConfigProvider implements ConfigScreenProvider {

    @Override
    public String getModId() {
        return CombatBackport.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.combatbackport.title";
    }

    @Override
    public void build(ConfigScreenBuilder builder) {
        ConfigCategory client = builder.category("client", "config.combatbackport.category.client", UiIcons.COMPASS);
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

        ConfigCategory combat = builder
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
            "config.combatbackport.enableShield",
            "config.combatbackport.enableShield.tooltip",
            () -> Config.enableShield,
            value -> Config.enableShield = value,
            true);
        builder.bool(
            combat,
            "config.combatbackport.disableSwordBlocking",
            "config.combatbackport.disableSwordBlocking.tooltip",
            () -> Config.disableSwordBlocking,
            value -> Config.disableSwordBlocking = value,
            true);

        ConfigCategory enchantments = builder
            .category("enchantments", "config.combatbackport.category.enchantments", UiIcons.BOOK_ENCHANTED);
        builder.bool(
            enchantments,
            "config.combatbackport.enableSweepingEdgeEnchantment",
            "config.combatbackport.enableSweepingEdgeEnchantment.tooltip",
            () -> Config.enableSweepingEdgeEnchantment,
            value -> Config.enableSweepingEdgeEnchantment = value,
            true);
        builder.bool(
            enchantments,
            "config.combatbackport.enableMendingEnchantment",
            "config.combatbackport.enableMendingEnchantment.tooltip",
            () -> Config.enableMendingEnchantment,
            value -> Config.enableMendingEnchantment = value,
            true);

        ConfigCategory hunger = builder.category("hunger", "config.combatbackport.category.hunger", UiIcons.PORKCHOP);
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
            40);
        builder.integer(
            hunger,
            "config.combatbackport.normalRegenTickInterval",
            "config.combatbackport.normalRegenTickInterval.tooltip",
            () -> Config.normalRegenTickInterval,
            value -> Config.normalRegenTickInterval = value,
            80,
            20,
            200);

        builder.onSave(Config::saveConfig);
    }
}
