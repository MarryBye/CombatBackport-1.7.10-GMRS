package com.marrybye.combatbackport.mixins;

import java.util.Random;

import net.minecraft.client.gui.GuiIngame;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiIngame.class)
public interface AccessorGuiIngame {

    @Accessor("rand")
    Random combatbackport$getRand();
}
