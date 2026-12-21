package com.marrybye.combatbackport;

import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.RangedAttribute;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = CombatBackport.MODID,
    version = Tags.VERSION,
    name = "Combat Backport",
    guiFactory = "com.marrybye.combatbackport.client.CombatGuiFactory",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:mbui@[2.1.0,);required-after:unimixins@[0.3.2,);after:backhand;after:etfuturum;after:TConstruct")
public class CombatBackport {

    public static final String MODID = "combatbackport";
    public static final Logger LOG = LogManager.getLogger(MODID);
    public static final IAttribute ATTACK_SPEED = (new RangedAttribute("generic.attackSpeed", 4.0D, 0.0D, 1024.0D))
        .setDescription("Attack Speed")
        .setShouldWatch(true);

    public static com.marrybye.combatbackport.combat.enchantment.EnchantmentSweepingEdge sweepingEdgeEnchantment;
    public static com.marrybye.combatbackport.combat.enchantment.EnchantmentMending mendingEnchantment;
    public static com.marrybye.combatbackport.combat.item.ItemShield shield;

    @SidedProxy(
        clientSide = "com.marrybye.combatbackport.ClientProxy",
        serverSide = "com.marrybye.combatbackport.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }
}
