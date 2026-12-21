package com.marrybye.combatbackport.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class EntitySweepFX extends EntityFX {

    private static final ResourceLocation[] SWEEP_TEXTURES = new ResourceLocation[] {
        new ResourceLocation("combatbackport", "textures/particle/sweep_0.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_1.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_2.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_3.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_4.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_5.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_6.png"),
        new ResourceLocation("combatbackport", "textures/particle/sweep_7.png") };

    // 26.4 AttackSweepParticle uses quadSize = 1.0F; its vertices are generated at +/- quadSize.
    private static final float HALF_SIZE = 1.0F;

    private final float brightness;

    public EntitySweepFX(World world, double x, double y, double z) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.particleMaxAge = 4;
        this.brightness = this.rand.nextFloat() * 0.6F + 0.4F;
        this.noClip = true;
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;

        if (this.particleAge++ >= this.particleMaxAge) {
            this.setDead();
        }
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    @Override
    public void renderParticle(Tessellator unused, float partialTicks, float rotX, float rotXZ, float rotZ, float rotYZ,
        float rotXY) {
        float progress = ((float) this.particleAge + partialTicks) / (float) this.particleMaxAge;
        if (progress > 1.0F) {
            progress = 1.0F;
        }

        int frame = (int) (progress * 7.99F);
        if (frame < 0) frame = 0;
        if (frame > 7) frame = 7;

        ResourceLocation currentTexture = SWEEP_TEXTURES[frame];

        float px = (float) (this.prevPosX + (this.posX - this.prevPosX) * (double) partialTicks - interpPosX);
        float py = (float) (this.prevPosY + (this.posY - this.prevPosY) * (double) partialTicks - interpPosY);
        float pz = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * (double) partialTicks - interpPosZ);

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(currentTexture);

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            // 26.4 AttackSweepParticle uses an unrotated camera-facing billboard (LOOKAT_XYZ). The particle is
            // spawned in front of the attacker, but its quad is never rolled by the attacker's yaw; doing so made the
            // sweep appear upside down or mirrored depending on the direction the player was facing.
            float rightX = ActiveRenderInfo.rotationX;
            float rightZ = ActiveRenderInfo.rotationZ;
            float upX = ActiveRenderInfo.rotationYZ;
            float upY = ActiveRenderInfo.rotationXZ;
            float upZ = ActiveRenderInfo.rotationXY;

            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            tess.setColorRGBA_F(this.brightness, this.brightness, this.brightness, 1.0F);
            tess.setBrightness(15728880);
            tess.addVertexWithUV(
                px - rightX * HALF_SIZE - upX * HALF_SIZE,
                py - upY * HALF_SIZE,
                pz - rightZ * HALF_SIZE - upZ * HALF_SIZE,
                1.0D,
                1.0D);
            tess.addVertexWithUV(
                px - rightX * HALF_SIZE + upX * HALF_SIZE,
                py + upY * HALF_SIZE,
                pz - rightZ * HALF_SIZE + upZ * HALF_SIZE,
                1.0D,
                0.0D);
            tess.addVertexWithUV(
                px + rightX * HALF_SIZE + upX * HALF_SIZE,
                py + upY * HALF_SIZE,
                pz + rightZ * HALF_SIZE + upZ * HALF_SIZE,
                0.0D,
                0.0D);
            tess.addVertexWithUV(
                px + rightX * HALF_SIZE - upX * HALF_SIZE,
                py - upY * HALF_SIZE,
                pz + rightZ * HALF_SIZE - upZ * HALF_SIZE,
                0.0D,
                1.0D);
            tess.draw();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
