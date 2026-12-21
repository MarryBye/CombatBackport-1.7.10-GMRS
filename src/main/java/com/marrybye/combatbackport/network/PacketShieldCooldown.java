package com.marrybye.combatbackport.network;

import com.marrybye.combatbackport.CombatBackport;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketShieldCooldown implements IMessage {

    private int ticks;

    public PacketShieldCooldown() {}

    public PacketShieldCooldown(int ticks) {
        this.ticks = ticks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.ticks = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.ticks);
    }

    public static class Handler implements IMessageHandler<PacketShieldCooldown, IMessage> {

        @Override
        public IMessage onMessage(PacketShieldCooldown message, MessageContext ctx) {
            CombatBackport.proxy.handleShieldCooldown(message.ticks);
            return null;
        }
    }
}
