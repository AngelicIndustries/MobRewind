package industries.angelic.mobrewind.common.network;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.mobrewind.common.item.ItemTendonWhip;
import io.netty.buffer.ByteBuf;

/** A tendon whip swung at nothing; the server picks the mob. */
public final class PacketTendonWhip implements IMessage {

    private int version = MobRewindNetwork.PROTOCOL_VERSION;

    public void fromBytes(ByteBuf b) {
        version = b.readUnsignedByte();
    }

    public void toBytes(ByteBuf b) {
        b.writeByte(version);
    }

    public static final class Handler implements IMessageHandler<PacketTendonWhip, IMessage> {

        public IMessage onMessage(PacketTendonWhip message, MessageContext context) {
            if (message.version != MobRewindNetwork.PROTOCOL_VERSION) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            MobRewindNetwork.enqueueServerTask(() -> {
                if (player.worldObj != null && !player.worldObj.isRemote && player.isEntityAlive())
                    ItemTendonWhip.swing(player.getHeldItem(), player);
            });
            return null;
        }
    }
}
