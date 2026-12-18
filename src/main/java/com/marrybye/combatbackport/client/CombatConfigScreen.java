package com.marrybye.combatbackport.client;

import net.minecraft.client.gui.GuiScreen;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.mbui.client.MbConfigScreen;

public class CombatConfigScreen extends MbConfigScreen {

    public CombatConfigScreen(GuiScreen parent) {
        super(parent, CombatBackport.MODID);
    }
}
