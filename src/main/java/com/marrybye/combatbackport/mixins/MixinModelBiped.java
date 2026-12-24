package com.marrybye.combatbackport.mixins;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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

    @Shadow
    public boolean aimedBow;

    @Shadow
    public ModelRenderer bipedHead;

    @Unique
    private int combatbackport$savedHeldItemLeft;

    @Unique
    private int combatbackport$savedHeldItemRight;

    @Inject(method = "setRotationAngles", at = @At("HEAD"))
    private void combatbackport$raiseShieldArm(float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        this.combatbackport$savedHeldItemLeft = this.heldItemLeft;
        this.combatbackport$savedHeldItemRight = this.heldItemRight;
        int hand = combatbackport$getShieldHand(entity);
        // Value 3 is the arm pitch of 26.4 HumanoidModel.poseBlockingArm without the head part, 1 is a held item.
        if (hand == 1) {
            this.heldItemRight = 3;
            this.heldItemLeft = Math.min(this.heldItemLeft, 1);
        } else if (hand == 2) {
            this.heldItemLeft = 3;
            this.heldItemRight = Math.min(this.heldItemRight, 1);
        }
    }

    /** 26.4 HumanoidModel.poseBlockingArm: the arm turns inwards and follows the head within limits. */
    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void combatbackport$turnShieldArm(float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        this.heldItemLeft = this.combatbackport$savedHeldItemLeft;
        this.heldItemRight = this.combatbackport$savedHeldItemRight;
        int hand = combatbackport$getShieldHand(entity);
        if (hand == 0 || this.aimedBow) {
            return;
        }
        ModelRenderer arm = hand == 1 ? this.bipedRightArm : this.bipedLeftArm;
        arm.rotateAngleX += MathHelper.clamp_float(this.bipedHead.rotateAngleX, -1.3962634F, 0.43633232F);
        arm.rotateAngleY += (hand == 1 ? -0.5235988F : 0.5235988F)
            + MathHelper.clamp_float(this.bipedHead.rotateAngleY, -0.5235988F, 0.5235988F);
    }

    @Unique
    private static int combatbackport$getShieldHand(Entity entity) {
        return entity instanceof EntityPlayer ? ClientShieldRenderHandler.getRaisedShieldHand((EntityPlayer) entity)
            : 0;
    }
}
