package com.marrybye.combatbackport.client;

import com.marrybye.combatbackport.CombatBackport;
import com.marrybye.configui.client.ConfigUiFactory;

public class CombatGuiFactory extends ConfigUiFactory {

    public CombatGuiFactory() {
        super(CombatBackport.MODID, CombatConfigScreen.class);
    }
}
