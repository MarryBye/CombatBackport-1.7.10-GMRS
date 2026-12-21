package com.marrybye.combatbackport.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.BackhandCompat;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Draws a translucent white cooldown overlay over shield slots in the hotbar and the Backhand offhand slot.
 */
@SideOnly(Side.CLIENT)
public class ShieldCooldownOverlay {

    public static final ShieldCooldownOverlay INSTANCE = new ShieldCooldownOverlay();

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HOTBAR) {
            return;
        }
        if (!Config.enableShield) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.gameSettings.hideGUI) {
            return;
        }
        EntityPlayer player = mc.thePlayer;
        if (!(player instanceof ICombatPlayer)) {
            return;
        }
        int cooldown = ((ICombatPlayer) player).getShieldCooldown();
        if (cooldown <= 0) {
            return;
        }
        int max = Math.max(1, Config.shieldDisableDurationTicks);
        float ratio = MathHelper.clamp_float((float) cooldown / (float) max, 0.0F, 1.0F);
        if (ratio <= 0.0F) {
            return;
        }

        ScaledResolution res = event.resolution;
        int screenWidth = res.getScaledWidth();
        int screenHeight = res.getScaledHeight();

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.6F);

            // Main hotbar shield slots
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = player.inventory.mainInventory[slot];
                if (stack != null && stack.getItem() instanceof ItemShield) {
                    int x = screenWidth / 2 - 88 + slot * 20;
                    int y = screenHeight - 19;
                    drawCooldownRect(x, y, ratio);
                }
            }

            // Backhand offhand slot
            ItemStack offhand = BackhandCompat.getOffhandItem(player);
            if (offhand != null && offhand.getItem() instanceof ItemShield) {
                int x = screenWidth / 2 - 125 + BackhandCompat.getOffhandHotbarXOffset() + 3;
                int y = screenHeight - 22 - BackhandCompat.getOffhandHotbarYOffset() + 3;
                drawCooldownRect(x, y, ratio);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            mc.getTextureManager()
                .bindTexture(Gui.icons);
        }
    }

    private static void drawCooldownRect(int x, int y, float ratio) {
        int height = Math.max(0, Math.min(16, Math.round(16.0F * ratio)));
        if (height <= 0) {
            return;
        }
        int top = y + 16 - height;
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setColorRGBA_F(1.0F, 1.0F, 1.0F, 0.6F);
        tess.addVertex(x, top + height, 300.0D);
        tess.addVertex(x + 16, top + height, 300.0D);
        tess.addVertex(x + 16, top, 300.0D);
        tess.addVertex(x, top, 300.0D);
        tess.draw();
    }
}
