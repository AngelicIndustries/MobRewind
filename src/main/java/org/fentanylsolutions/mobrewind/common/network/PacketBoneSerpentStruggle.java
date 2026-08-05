package org.fentanylsolutions.mobrewind.common.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketBoneSerpentStruggle implements IMessage {

    private int protocolVersion;

    @SuppressWarnings("unused")
    public PacketBoneSerpentStruggle() {}

    PacketBoneSerpentStruggle(int protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readUnsignedByte();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(protocolVersion);
    }

    public static final class Handler implements IMessageHandler<PacketBoneSerpentStruggle, IMessage> {

        @Override
        public IMessage onMessage(PacketBoneSerpentStruggle message, MessageContext context) {
            if (message.protocolVersion != MobRewindNetwork.PROTOCOL_VERSION) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            MobRewindNetwork.enqueueServerTask(() -> attemptEscape(player));
            return null;
        }

        private static void attemptEscape(EntityPlayerMP player) {
            if (player.worldObj == null || player.worldObj.isRemote || !player.isEntityAlive()) return;
            Entity riding = player.ridingEntity;
            if (riding instanceof EntityBoneSerpent) {
                ((EntityBoneSerpent) riding).mobrewind$attemptStruggleEscape(player);
            }
        }
    }
}
