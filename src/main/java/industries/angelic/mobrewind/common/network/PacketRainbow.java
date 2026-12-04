package industries.angelic.mobrewind.common.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.mobrewind.MobRewind;
import io.netty.buffer.ByteBuf;

/** An entity's rainbow jelly look, to the players who see it. */
public final class PacketRainbow implements IMessage {

    private int entityId, type;

    public PacketRainbow() {}

    PacketRainbow(int entityId, int type) {
        this.entityId = entityId;
        this.type = type;
    }

    @Override
    public void fromBytes(ByteBuf b) {
        entityId = b.readInt();
        type = b.readUnsignedByte();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(entityId);
        b.writeByte(type);
    }

    public static final class Handler implements IMessageHandler<PacketRainbow, IMessage> {

        @Override
        public IMessage onMessage(PacketRainbow message, MessageContext context) {
            MobRewind.proxy.applyRainbow(message.entityId, message.type);
            return null;
        }
    }
}
