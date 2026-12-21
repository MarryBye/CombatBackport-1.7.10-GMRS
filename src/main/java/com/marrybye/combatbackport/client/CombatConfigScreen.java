package com.marrybye.combatbackport.client;

import net.minecraft.client.gui.GuiScreen;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.mbui.client.MbConfigScreen;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class CombatConfigScreen extends MbConfigScreen {

    public CombatConfigScreen(GuiScreen parent) {
        super(parent, CombatBackport.MODID);
    }
}
