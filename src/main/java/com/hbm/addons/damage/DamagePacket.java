package com.hbm.addons.damage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class DamagePacket implements IMessage {

    private float damage;

    public DamagePacket() {}

    public DamagePacket(float damage) {
        this.damage = damage;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        damage = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(damage);
    }

    public static class Handler implements IMessageHandler<DamagePacket, IMessage> {
        @Override
        public IMessage onMessage(DamagePacket msg, MessageContext ctx) {
            DamageFeed.add(msg.damage);
            return null;
        }
    }
}