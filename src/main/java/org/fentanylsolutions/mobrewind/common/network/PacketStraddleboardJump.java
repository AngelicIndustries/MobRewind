package org.fentanylsolutions.mobrewind.common.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Only a key edge, never a client-selected charge duration or entity. */
public final class PacketStraddleboardJump implements IMessage {

    private int version = MobRewindNetwork.PROTOCOL_VERSION;
    private boolean pressed;

    public PacketStraddleboardJump() {}

    public PacketStraddleboardJump(boolean pressed) {
        this.pressed = pressed;
    }

    public void fromBytes(ByteBuf b) {
        version = b.readUnsignedByte();
        pressed = b.readBoolean();
    }

    public void toBytes(ByteBuf b) {
        b.writeByte(version);
        b.writeBoolean(pressed);
    }

    public static final class Handler implements IMessageHandler<PacketStraddleboardJump, IMessage> {

        public IMessage onMessage(PacketStraddleboardJump message, MessageContext context) {
            if (message.version != MobRewindNetwork.PROTOCOL_VERSION) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            MobRewindNetwork.enqueueServerTask(() -> {
                if (player.worldObj != null && !player.worldObj.isRemote
                    && player.isEntityAlive()
                    && player.ridingEntity instanceof EntityStraddleboard)
                    ((EntityStraddleboard) player.ridingEntity).jumpInput(player, message.pressed);
            });
            return null;
        }
    }
}
