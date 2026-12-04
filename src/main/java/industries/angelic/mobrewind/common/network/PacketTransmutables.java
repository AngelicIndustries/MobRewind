package industries.angelic.mobrewind.common.network;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.mobrewind.MobRewind;
import io.netty.buffer.ByteBuf;

/** A transmutation table's three offers, to a player who has it open. */
public final class PacketTransmutables implements IMessage {

    private final ItemStack[] stacks = new ItemStack[3];

    public PacketTransmutables() {}

    public PacketTransmutables(ItemStack a, ItemStack b, ItemStack c) {
        stacks[0] = a;
        stacks[1] = b;
        stacks[2] = c;
    }

    public void fromBytes(ByteBuf b) {
        for (int i = 0; i < 3; i++) stacks[i] = ByteBufUtils.readItemStack(b);
    }

    public void toBytes(ByteBuf b) {
        for (ItemStack stack : stacks) ByteBufUtils.writeItemStack(b, stack);
    }

    public static final class Handler implements IMessageHandler<PacketTransmutables, IMessage> {

        public IMessage onMessage(PacketTransmutables message, MessageContext context) {
            MobRewind.proxy.showTransmutables(message.stacks[0], message.stacks[1], message.stacks[2]);
            return null;
        }
    }
}
