package com.marrybye.combatbackport.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.marrybye.combatbackport.Config;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders the 26.4 health HUD, including the delayed display health and the blinking hearts used for damage and
 * natural healing. Forge 1.7.10's default health widget uses the client-side hurt timer and prevHealth, which do not
 * produce the modern regeneration blink; the vanilla texture cells already contain the blinking container and heart
 * sprites needed by the 26.4 logic.
 */
@SideOnly(Side.CLIENT)
public class HealthHudRenderer {

    public static final HealthHudRenderer INSTANCE = new HealthHudRenderer();

    private final Random rand = new Random();

    private EntityPlayer trackedPlayer;
    private World trackedWorld;
    private int lastTick = Integer.MIN_VALUE;
    private int lastHealth;
    private int displayHealth;
    private long lastHealthTime;
    private long healthBlinkTime;

    public void reset() {
        this.trackedPlayer = null;
        this.trackedWorld = null;
        this.lastTick = Integer.MIN_VALUE;
        this.lastHealth = 0;
        this.displayHealth = 0;
        this.lastHealthTime = 0L;
        this.healthBlinkTime = 0L;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRenderHealth(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HEALTH || !Config.enableModernHealthHud) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }

        int tickCount = mc.ingameGUI != null ? mc.ingameGUI.getUpdateCounter() : 0;
        this.updateHealthTracker(mc.thePlayer, tickCount);
        this.renderHearts(mc, mc.thePlayer, event.resolution, tickCount);
        event.setCanceled(true);
        // GuiIngameForge returns right after the canceled Pre event, so publish the matching Post event here.
        MinecraftForge.EVENT_BUS
            .post(new RenderGameOverlayEvent.Post(event, RenderGameOverlayEvent.ElementType.HEALTH));
    }

    private void updateHealthTracker(EntityPlayer player, int tickCount) {
        long now = Minecraft.getSystemTime();
        if (player != this.trackedPlayer || player.worldObj != this.trackedWorld) {
            this.trackedPlayer = player;
            this.trackedWorld = player.worldObj;
            this.lastTick = tickCount;
            this.lastHealth = MathHelper.ceiling_float_int(player.getHealth());
            this.displayHealth = this.lastHealth;
            this.lastHealthTime = now;
            this.healthBlinkTime = 0L;
            return;
        }

        if (tickCount == this.lastTick) {
            return;
        }
        this.lastTick = tickCount;

        // Port of Hud.tickPlayerHealth() from Minecraft 26.4.
        int currentHealth = MathHelper.ceiling_float_int(player.getHealth());
        if (currentHealth < this.lastHealth) {
            this.lastHealthTime = now;
            this.healthBlinkTime = (long) tickCount + 20L;
        } else if (currentHealth > this.lastHealth) {
            this.lastHealthTime = now;
            this.healthBlinkTime = (long) tickCount + 10L;
        }

        if (now - this.lastHealthTime > 1000L) {
            this.displayHealth = currentHealth;
            this.lastHealthTime = now;
        }

        this.lastHealth = currentHealth;
    }

    private void renderHearts(Minecraft mc, EntityPlayer player, ScaledResolution resolution, int tickCount) {
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();

        int currentHealth = MathHelper.ceiling_float_int(player.getHealth());
        int oldHealth = this.displayHealth;
        boolean blink = this.healthBlinkTime > tickCount && (this.healthBlinkTime - tickCount) / 3L % 2L == 1L;

        IAttributeInstance maxHealthAttribute = player.getEntityAttribute(SharedMonsterAttributes.maxHealth);
        float maxHealth = maxHealthAttribute != null ? (float) maxHealthAttribute.getAttributeValue() : 20.0F;
        maxHealth = Math.max(maxHealth, (float) currentHealth);

        int absorption = MathHelper.ceiling_float_int(player.getAbsorptionAmount());
        int healthRows = MathHelper.ceiling_float_int((maxHealth + (float) absorption) / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (healthRows - 2), 3);

        int left = width / 2 - 91;
        int top = height - GuiIngameForge.left_height;
        GuiIngameForge.left_height += healthRows * rowHeight;
        if (rowHeight != 10) {
            GuiIngameForge.left_height += 10 - rowHeight;
        }

        int healthContainerCount = MathHelper.ceiling_float_int(maxHealth / 2.0F);
        int absorptionContainerCount = MathHelper.ceiling_float_int((float) absorption / 2.0F);
        int maxHealthHalves = healthContainerCount * 2;

        this.rand.setSeed((long) tickCount * 312871L);

        int regenOffset = -1;
        if (player.isPotionActive(Potion.regeneration)) {
            regenOffset = tickCount % Math.max(1, MathHelper.ceiling_float_int(maxHealth + 5.0F));
        }

        int textureTop = 9 * (mc.theWorld.getWorldInfo()
            .isHardcoreModeEnabled() ? 5 : 0);
        int margin = 16;
        if (player.isPotionActive(Potion.poison)) {
            margin += 36;
        } else if (player.isPotionActive(Potion.wither)) {
            margin += 72;
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            mc.getTextureManager()
                .bindTexture(Gui.icons);

            for (int container = healthContainerCount + absorptionContainerCount - 1; container >= 0; --container) {
                int row = container / 10;
                int column = container % 10;
                int x = left + column * 8;
                int y = top - row * rowHeight;

                if (currentHealth + absorption <= 4) {
                    y += this.rand.nextInt(2);
                }
                if (container < healthContainerCount && container == regenOffset) {
                    y -= 2;
                }

                this.drawIcon(x, y, blink ? 25 : 16, textureTop);

                int halves = container * 2;
                if (container >= healthContainerCount) {
                    int absorptionHalves = halves - maxHealthHalves;
                    if (absorptionHalves < absorption) {
                        boolean halfHeart = absorptionHalves + 1 == absorption;
                        // 1.7.10 stores absorption hearts at fixed columns 160/169, independent of poison/wither.
                        this.drawIcon(x, y, halfHeart ? 169 : 160, textureTop);
                    }
                }

                if (blink && halves < oldHealth) {
                    boolean halfHeart = halves + 1 == oldHealth;
                    this.drawIcon(x, y, margin + (halfHeart ? 63 : 54), textureTop);
                }

                if (halves < currentHealth) {
                    boolean halfHeart = halves + 1 == currentHealth;
                    this.drawIcon(x, y, margin + (halfHeart ? 45 : 36), textureTop);
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void drawIcon(int x, int y, int textureX, int textureY) {
        float scale = 1.0F / 256.0F;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + 9, -90.0D, (double) (textureX * scale), (double) ((textureY + 9) * scale));
        tessellator.addVertexWithUV(
            x + 9,
            y + 9,
            -90.0D,
            (double) ((textureX + 9) * scale),
            (double) ((textureY + 9) * scale));
        tessellator.addVertexWithUV(x + 9, y, -90.0D, (double) ((textureX + 9) * scale), (double) (textureY * scale));
        tessellator.addVertexWithUV(x, y, -90.0D, (double) (textureX * scale), (double) (textureY * scale));
        tessellator.draw();
    }
}
