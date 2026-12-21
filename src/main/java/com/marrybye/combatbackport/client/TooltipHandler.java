package com.marrybye.combatbackport.client;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.combat.WeaponRegistry;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class TooltipHandler {

    public static final TooltipHandler INSTANCE = new TooltipHandler();
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat(
        "#.##",
        DecimalFormatSymbols.getInstance(Locale.ROOT));

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onItemTooltip(ItemTooltipEvent event) {
        if (!Config.enableAttackCooldown) {
            return;
        }

        ItemStack stack = event.itemStack;
        if (stack == null || stack.getItem() == null) {
            return;
        }

        if (!WeaponRegistry.isWeaponOrTool(stack)) {
            return;
        }

        float speed = WeaponRegistry.getAttackSpeed(stack);
        String formattedSpeed = DECIMAL_FORMAT.format(speed);
        String speedLabel = StatCollector.translateToLocal("attribute.name.generic.attackSpeed");
        if (speedLabel == null || speedLabel.equals("attribute.name.generic.attackSpeed")) {
            speedLabel = "Attack Speed";
        }

        // Vanilla 1.9+ formatting style: " 1.6 Attack Speed" (in dark green / blue)
        String speedLine = EnumChatFormatting.DARK_GREEN + " " + formattedSpeed + " " + speedLabel;

        List<String> tooltip = event.toolTip;
        if (tooltip == null) {
            return;
        }

        // Check if tooltip already contains attack speed to avoid duplication
        for (String line : tooltip) {
            if (line.contains(speedLabel)) {
                return;
            }
        }

        String localizedAttackDamage = StatCollector.translateToLocal("attribute.name.generic.attackDamage");
        if (localizedAttackDamage == null || localizedAttackDamage.equals("attribute.name.generic.attackDamage")) {
            localizedAttackDamage = "Attack Damage";
        }

        // Search from the end for a real attribute line such as "+7 Attack Damage"; never match arbitrary lore
        // containing the word "damage".
        int insertIndex = -1;
        for (int i = tooltip.size() - 1; i >= 0; i--) {
            if (isAttackDamageLine(tooltip.get(i), localizedAttackDamage)) {
                insertIndex = i + 1;
                break;
            }
        }

        if (insertIndex >= 0 && insertIndex <= tooltip.size()) {
            tooltip.add(insertIndex, speedLine);
        } else {
            tooltip.add(speedLine);
        }
    }

    private static boolean isAttackDamageLine(String rawLine, String localizedAttackDamage) {
        if (rawLine == null) {
            return false;
        }
        String clean = EnumChatFormatting.getTextWithoutFormattingCodes(rawLine);
        if (clean == null) {
            return false;
        }
        clean = clean.trim();
        String label = localizedAttackDamage != null ? localizedAttackDamage.trim() : "Attack Damage";
        if (label.isEmpty()) {
            label = "Attack Damage";
        }
        if (matchesAttributeLine(clean, label)) {
            return true;
        }
        return (matchesAttributeLine(clean, "Attack Damage") || matchesAttributeLine(clean, "Урон"));
    }

    private static boolean matchesAttributeLine(String line, String label) {
        if (label == null || label.isEmpty()) {
            return false;
        }
        return Pattern
            .compile("^[+\\-]?\\s*\\d+(?:[.,]\\d+)?\\s+" + Pattern.quote(label) + "$", Pattern.CASE_INSENSITIVE)
            .matcher(line)
            .matches();
    }
}
