package com.marrybye.combatbackport.client;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.ItemUseAccess;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.TwoHandedCompat;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Applies the synchronized third-person shield blocking pose to remote players even if their offhand item use state is
 * not represented by the vanilla main-hand pose.
 */
@SideOnly(Side.CLIENT)
public class ClientShieldRenderHandler {

    public static final ClientShieldRenderHandler INSTANCE = new ClientShieldRenderHandler();

    private static final class SavedPose {

        private final int[] values;

        private SavedPose(RenderPlayer renderer) {
            ModelBiped[] models = new ModelBiped[] { renderer.modelBipedMain, renderer.modelArmor,
                renderer.modelArmorChestplate };
            this.values = new int[models.length * 2];
            for (int i = 0; i < models.length; i++) {
                ModelBiped model = models[i];
                if (model != null) {
                    this.values[i * 2] = model.heldItemLeft;
                    this.values[i * 2 + 1] = model.heldItemRight;
                }
            }
        }

        private void restore(RenderPlayer renderer) {
            ModelBiped[] models = new ModelBiped[] { renderer.modelBipedMain, renderer.modelArmor,
                renderer.modelArmorChestplate };
            for (int i = 0; i < models.length && i * 2 + 1 < this.values.length; i++) {
                ModelBiped model = models[i];
                if (model != null) {
                    model.heldItemLeft = this.values[i * 2];
                    model.heldItemRight = this.values[i * 2 + 1];
                }
            }
        }
    }

    private final Map<RenderPlayer, SavedPose> savedPoses = new IdentityHashMap<RenderPlayer, SavedPose>();

    public static int getRaisedShieldHand(EntityPlayer player) {
        if (!Config.enableShield || player == null) {
            return 0;
        }
        if (player instanceof EntityOtherPlayerMP) {
            return ClientShieldTracker.getHand(player.getEntityId());
        }
        if (player instanceof ICombatPlayer && ((ICombatPlayer) player).getShieldCooldown() > 0) {
            return 0;
        }
        if (!player.isUsingItem()) {
            return 0;
        }
        ItemStack inUse = ItemUseAccess.getInUse(player);
        if (inUse == null || !(inUse.getItem() instanceof ItemShield)) {
            return 0;
        }
        if (!TwoHandedCompat.canUseShield(player, inUse)) {
            return 0;
        }
        return TwoHandedCompat.isOffhand(player, inUse) ? 2 : 1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLivingPre(RenderLivingEvent.Pre event) {
        if (!(event.entity instanceof EntityPlayer) || !(event.renderer instanceof RenderPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.entity;
        int hand = player instanceof EntityOtherPlayerMP ? ClientShieldTracker.getHand(player.getEntityId())
            : getRaisedShieldHand(player);
        if (hand == 0) {
            return;
        }
        RenderPlayer renderer = (RenderPlayer) event.renderer;
        this.savedPoses.put(renderer, new SavedPose(renderer));
        if (hand == 1) {
            setHeldItemRight(renderer.modelBipedMain, 3);
            setHeldItemRight(renderer.modelArmor, 3);
            setHeldItemRight(renderer.modelArmorChestplate, 3);
        } else if (hand == 2) {
            setHeldItemLeft(renderer.modelBipedMain, 3);
            setHeldItemLeft(renderer.modelArmor, 3);
            setHeldItemLeft(renderer.modelArmorChestplate, 3);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        SavedPose pose = this.savedPoses.remove(event.renderer);
        if (pose != null) {
            pose.restore(event.renderer);
        }
    }

    private static void setHeldItemLeft(ModelBiped model, int value) {
        if (model != null) {
            model.heldItemLeft = value;
        }
    }

    private static void setHeldItemRight(ModelBiped model, int value) {
        if (model != null) {
            model.heldItemRight = value;
        }
    }
}
