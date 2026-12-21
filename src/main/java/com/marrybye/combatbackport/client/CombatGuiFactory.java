package com.marrybye.combatbackport.client;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.mbui.client.MbUiFactory;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class CombatGuiFactory extends MbUiFactory {

    public CombatGuiFactory() {
        super(CombatBackport.MODID, CombatConfigScreen.class);
    }
}
