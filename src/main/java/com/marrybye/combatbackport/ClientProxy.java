package com.marrybye.combatbackport;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.client.AttackIndicatorRenderer;
import com.marrybye.combatbackport.client.CombatConfigProvider;
import com.marrybye.combatbackport.client.HealthHudRenderer;
import com.marrybye.combatbackport.client.TooltipHandler;
import com.marrybye.combatbackport.client.particle.EntitySweepFX;
import com.marrybye.combatbackport.client.renderer.ShieldItemRenderer;
import com.marrybye.combatbackport.combat.ItemUseAccess;
import com.marrybye.combatbackport.combat.ServerClock;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.mbui.api.MbUiRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    private int clientTickCount = 0;
    private boolean clientNotified = false;
    private static long sweepAnimationStartTime = 0L;

    public static float getSweepAnimationProgress(float partialTicks) {
        if (sweepAnimationStartTime <= 0L) {
            return 0.0F;
        }
        long elapsed = Minecraft.getSystemTime() - sweepAnimationStartTime;
        if (elapsed < 0L || elapsed > 240L) {
            sweepAnimationStartTime = 0L;
            return 0.0F;
        }
        float progress = ((float) elapsed + partialTicks * 16.0F) / 240.0F;
        return Math.max(0.0F, Math.min(1.0F, progress));
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MinecraftForge.EVENT_BUS.register(AttackIndicatorRenderer.INSTANCE);
        MinecraftForge.EVENT_BUS.register(TooltipHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.marrybye.combatbackport.client.ClientShieldRenderHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.marrybye.combatbackport.client.ShieldCooldownOverlay.INSTANCE);
        MinecraftForge.EVENT_BUS.register(HealthHudRenderer.INSTANCE);
        MbUiRegistry.register(new CombatConfigProvider());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        if (CombatBackport.shield != null) {
            MinecraftForgeClient.registerItemRenderer(CombatBackport.shield, new ShieldItemRenderer());
        }
    }

    @Override
    public void handleSyncConfig(com.marrybye.combatbackport.network.PacketSyncConfig message) {
        // The host shares its Config fields with the integrated server. An override would keep changes made in the
        // configuration screen out of the file and discard them when the world is closed.
        if (!Minecraft.getMinecraft()
            .isIntegratedServerRunning()) {
            Config.applyServerSync(message);
        }
    }

    @Override
    public void handleSweepAttack(double x, double y, double z, float yaw, int attackerEntityId) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != null) {
            EntitySweepFX fx = new EntitySweepFX(mc.theWorld, x, y, z);
            mc.effectRenderer.addEffect(fx);
        }
        if (mc.thePlayer != null && mc.thePlayer.getEntityId() == attackerEntityId) {
            sweepAnimationStartTime = Minecraft.getSystemTime();
        }
    }

    @Override
    public void handleShieldCooldown(int ticks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer instanceof ICombatPlayer) {
            ((ICombatPlayer) mc.thePlayer).setShieldCooldown(ticks);
            ItemStack inUse = ItemUseAccess.getInUse(mc.thePlayer);
            if (inUse != null && inUse.getItem() instanceof ItemShield) {
                mc.thePlayer.clearItemInUse();
            }
        }
    }

    @Override
    public void handleSyncCooldown(int ticksSinceLastSwing, int shieldCooldown) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer instanceof ICombatPlayer) {
            ICombatPlayer combatPlayer = (ICombatPlayer) mc.thePlayer;
            combatPlayer.setTicksSinceLastSwing(ticksSinceLastSwing);
            combatPlayer.setShieldCooldown(shieldCooldown);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        // The integrated server does not tick while the game is paused, and the pause must not charge anything.
        if (Minecraft.getMinecraft()
            .isGamePaused()) {
            ServerClock.restart();
        }
    }

    @SubscribeEvent
    public void onClientPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.CLIENT || event.player == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || event.player != mc.thePlayer) {
            return;
        }
        if (mc.theWorld != null) {
            com.marrybye.combatbackport.client.ClientShieldTracker.prune(mc.theWorld);
        }
        HealthHudRenderer.INSTANCE.tick(mc.thePlayer);
        if (!mc.isIntegratedServerRunning() && !conflictRecords.isEmpty() && !clientNotified) {
            clientTickCount++;
            if (clientTickCount >= 20) {
                clientNotified = true;
                sendConflictNotifications(event.player);
            }
        }
    }

    @Override
    public void handleShieldState(int entityId, int hand, boolean blocking) {
        com.marrybye.combatbackport.client.ClientShieldTracker.setState(entityId, hand, blocking);
    }

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        clientTickCount = 0;
        clientNotified = false;
        sweepAnimationStartTime = 0L;
        com.marrybye.combatbackport.client.ClientShieldTracker.clear();
        HealthHudRenderer.INSTANCE.reset();
        Config.restoreLocalConfigAfterDisconnect();
    }
}
