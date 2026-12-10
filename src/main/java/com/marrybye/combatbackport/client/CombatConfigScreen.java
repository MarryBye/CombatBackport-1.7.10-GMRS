package com.marrybye.combatbackport.client;

import net.minecraft.client.gui.GuiScreen;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.configui.client.GuiConfigScreen;

public class CombatConfigScreen extends GuiConfigScreen {

    public CombatConfigScreen(GuiScreen parent) {
        super(parent, CombatBackport.MODID);
    }
}
