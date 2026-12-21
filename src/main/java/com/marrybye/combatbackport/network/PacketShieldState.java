package com.marrybye.combatbackport.network;

import com.marrybye.combatbackport.CombatBackport;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Synchronizes a player's shield blocking hand to tracking clients. hand: 0 = none, 1 = main hand, 2 = offhand.
 */
public class PacketShieldState implements IMessage {

    public int entityId;
    public int hand;

    public PacketShieldState() {}

    public PacketShieldState(int entityId, int hand) {
        this.entityId = entityId;
        this.hand = hand;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.hand = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeByte(this.hand);
    }

    public static class Handler implements IMessageHandler<PacketShieldState, IMessage> {

        @Override
        public IMessage onMessage(PacketShieldState message, MessageContext ctx) {
            CombatBackport.proxy.handleShieldState(message.entityId, message.hand, message.hand > 0);
            return null;
        }
    }
}
