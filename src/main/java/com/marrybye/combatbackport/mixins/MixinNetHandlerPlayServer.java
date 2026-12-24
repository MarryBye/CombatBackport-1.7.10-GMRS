package com.marrybye.combatbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C09PacketHeldItemChange;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.combat.CombatManager;
import com.marrybye.combatbackport.combat.MovementAccess;
import com.marrybye.combatbackport.combat.SwingThroughGrassHelper;
import com.marrybye.combatbackport.compat.BackhandCompat;

@Mixin(NetHandlerPlayServer.class)
public abstract class MixinNetHandlerPlayServer {

    @Shadow
    public EntityPlayerMP playerEntity;

    @Unique
    private int combatbackport$slotBeforeChange = -1;

    @Inject(method = "processHeldItemChange", at = @At("HEAD"))
    private void combatbackport$beforeHeldItemChange(C09PacketHeldItemChange packet, CallbackInfo ci) {
        if (this.playerEntity != null && this.playerEntity.inventory != null
            && this.playerEntity.inventory.currentItem != BackhandCompat.getOffhandSlot(this.playerEntity)) {
            this.combatbackport$slotBeforeChange = this.playerEntity.inventory.currentItem;
        }
    }

    @Inject(method = "processHeldItemChange", at = @At("RETURN"))
    private void combatbackport$afterHeldItemChange(C09PacketHeldItemChange packet, CallbackInfo ci) {
        if (this.playerEntity == null || this.playerEntity.inventory == null) {
            return;
        }
        int currentSlot = this.playerEntity.inventory.currentItem;
        if (currentSlot == BackhandCompat.getOffhandSlot(this.playerEntity)) {
            // Backhand selects the offhand slot for a moment on every right click; the main hand keeps its item.
            return;
        }
        if (currentSlot != this.combatbackport$slotBeforeChange && Config.enableItemSwitchCooldown
            && this.playerEntity instanceof ICombatPlayer) {
            ((ICombatPlayer) this.playerEntity).resetAttackCooldown();
            CombatManager.syncCooldownToClient(this.playerEntity);
        }
        this.combatbackport$slotBeforeChange = currentSlot;
    }

    @Inject(method = "setPlayerLocation", at = @At("HEAD"))
    private void combatbackport$resetMovementOnTeleport(double x, double y, double z, float yaw, float pitch,
        CallbackInfo ci) {
        if (this.playerEntity != null) {
            MovementAccess.resetMovementTracking(this.playerEntity);
        }
    }

    @WrapOperation(
        method = "processUseEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayerMP;canEntityBeSeen(Lnet/minecraft/entity/Entity;)Z"))
    private boolean combatbackport$canSeeThroughPassable(EntityPlayerMP player, Entity target,
        Operation<Boolean> original) {
        if (original.call(player, target)) {
            return true;
        }
        return Config.enableSwingThroughGrass && SwingThroughGrassHelper.hasLineOfSightThroughPassable(player, target);
    }
}
