package com.marrybye.combatbackport.network;

import com.marrybye.combatbackport.CombatBackport;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketSweepAttack implements IMessage {

    public double x;
    public double y;
    public double z;
    public float yaw;
    public int attackerEntityId;

    public PacketSweepAttack() {}

    public PacketSweepAttack(double x, double y, double z, float yaw, int attackerEntityId) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.attackerEntityId = attackerEntityId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.yaw = buf.readFloat();
        this.attackerEntityId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.yaw);
        buf.writeInt(this.attackerEntityId);
    }

    public static class Handler implements IMessageHandler<PacketSweepAttack, IMessage> {

        @Override
        public IMessage onMessage(PacketSweepAttack message, MessageContext ctx) {
            CombatBackport.proxy
                .handleSweepAttack(message.x, message.y, message.z, message.yaw, message.attackerEntityId);
            return null;
        }
    }
}
