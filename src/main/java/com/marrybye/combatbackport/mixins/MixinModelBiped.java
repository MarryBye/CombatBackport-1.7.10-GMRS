package com.marrybye.combatbackport.mixins;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.combatbackport.client.ClientShieldRenderHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mixin(ModelBiped.class)
public abstract class MixinModelBiped {

    @Shadow
    public ModelRenderer bipedRightArm;

    @Shadow
    public ModelRenderer bipedLeftArm;

    @Shadow
    public int heldItemLeft;

    @Shadow
    public int heldItemRight;

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void combatbackport$shieldBlockPose(float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof EntityPlayer)) {
            return;
        }
        int hand = ClientShieldRenderHandler.getRaisedShieldHand((EntityPlayer) entity);
        if (hand == 1 && this.heldItemRight == 3) {
            this.bipedRightArm.rotateAngleY = 0.5236F;
        } else if (hand == 2 && this.heldItemLeft == 3) {
            this.bipedLeftArm.rotateAngleY = -0.5236F;
        }
    }
}
