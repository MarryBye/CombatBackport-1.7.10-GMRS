package com.marrybye.combatbackport.client;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.mbui.client.MbUiFactory;

public class CombatGuiFactory extends MbUiFactory {

    public CombatGuiFactory() {
        super(CombatBackport.MODID, CombatConfigScreen.class);
    }
}
