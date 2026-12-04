package industries.angelic.mobrewind.common.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.mobrewind.common.entity.EntityBaldEagle;
import io.netty.buffer.ByteBuf;

/** Input only: never accepts client-selected positions, victims, damage or chunk coordinates. */
public final class PacketFalconry implements IMessage {

    private int version = MobRewindNetwork.PROTOCOL_VERSION, id, epoch;
    private float yaw, pitch;
    private boolean release;

    public PacketFalconry() {}

    public PacketFalconry(int id, int epoch, float yaw, float pitch, boolean release) {
        this.id = id;
        this.epoch = epoch;
        this.yaw = yaw;
        this.pitch = pitch;
        this.release = release;
    }

    public void fromBytes(ByteBuf b) {
        version = b.readUnsignedByte();
        id = b.readInt();
        epoch = b.readInt();
        yaw = b.readFloat();
        pitch = b.readFloat();
        release = b.readBoolean();
    }

    public void toBytes(ByteBuf b) {
        b.writeByte(version);
        b.writeInt(id);
        b.writeInt(epoch);
        b.writeFloat(yaw);
        b.writeFloat(pitch);
        b.writeBoolean(release);
    }

    public static final class Handler implements IMessageHandler<PacketFalconry, IMessage> {

        public IMessage onMessage(PacketFalconry m, MessageContext c) {
            if (m.version != MobRewindNetwork.PROTOCOL_VERSION || !Float.isFinite(m.yaw) || !Float.isFinite(m.pitch))
                return null;
            EntityPlayerMP p = c.getServerHandler().playerEntity;
            MobRewindNetwork.enqueueServerTask(() -> {
                if (p.worldObj == null || p.worldObj.isRemote
                    || !p.isEntityAlive()
                    || !p.playerNetServerHandler.netManager.isChannelOpen()) return;
                if (m.id == -1) {
                    industries.angelic.mobrewind.common.entity.FalconryBird a = industries.angelic.mobrewind.common.entity.FalconryBird
                        .perchedOn(p);
                    if (a != null) a.launch(p);
                } else {
                    Entity e = p.worldObj.getEntityByID(m.id);
                    if (e instanceof EntityBaldEagle)
                        ((EntityBaldEagle) e).control(p, m.epoch, m.yaw, m.pitch, m.release);
                }
            });
            return null;
        }
    }
}
