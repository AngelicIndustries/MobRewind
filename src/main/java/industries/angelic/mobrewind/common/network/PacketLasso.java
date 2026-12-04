package industries.angelic.mobrewind.common.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.mobrewind.MobRewind;
import io.netty.buffer.ByteBuf;

/** Who holds an entity on a vine lasso, -1 for no one, to the players who see it. */
public final class PacketLasso implements IMessage {

    private int entityId, type;

    public PacketLasso() {}

    PacketLasso(int entityId, int type) {
        this.entityId = entityId;
        this.type = type;
    }

    @Override
    public void fromBytes(ByteBuf b) {
        entityId = b.readInt();
        type = b.readInt();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(entityId);
        b.writeInt(type);
    }

    public static final class Handler implements IMessageHandler<PacketLasso, IMessage> {

        @Override
        public IMessage onMessage(PacketLasso message, MessageContext context) {
            MobRewind.proxy.applyLasso(message.entityId, message.type);
            return null;
        }
    }
}
