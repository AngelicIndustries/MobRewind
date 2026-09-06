package org.fentanylsolutions.mobrewind.common.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.mobrewind.common.entity.EntityElephant;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** No client-selected entity, inventory, charge duration or damage. Validate current server mount and wheat. */
public final class PacketElephantCharge implements IMessage {

    private int version = MobRewindNetwork.PROTOCOL_VERSION;

    public PacketElephantCharge() {}

    public void fromBytes(ByteBuf buffer) {
        version = buffer.readUnsignedByte();
    }

    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(version);
    }

    public static final class Handler implements IMessageHandler<PacketElephantCharge, IMessage> {

        public IMessage onMessage(PacketElephantCharge message, MessageContext context) {
            if (message.version != MobRewindNetwork.PROTOCOL_VERSION) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            MobRewindNetwork.enqueueServerTask(() -> {
                if (player.worldObj != null && !player.worldObj.isRemote
                    && player.isEntityAlive()
                    && player.ridingEntity instanceof EntityElephant)
                    ((EntityElephant) player.ridingEntity).triggerCharge(player);
            });
            return null;
        }
    }
}
