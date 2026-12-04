/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import industries.angelic.mobrewind.common.network.MobRewindNetwork;
import industries.angelic.mobrewind.common.transmutation.ContainerTransmutationTable;
import industries.angelic.mobrewind.common.transmutation.Transmutables;
import industries.angelic.mobrewind.common.transmutation.TransmutationData;

/**
 * Alex's Mobs' transmutation table: it offers three things to turn a stack into, a common, an uncommon and a rare one,
 * rolled again after every transmutation. Up to a fifth of the time one of the first two is instead something the
 * player has transmuted away here before, the likelier the more they have.
 *
 * <p>
 * Alex's Mobs saves the players' memories and the offers under each other's keys, so neither outlasts a reload; here
 * both are kept.
 */
public final class TileEntityTransmutationTable extends TileEntity {

    private static final Random RANDOM = new Random();

    public int ticksExisted;
    private int totalTransmuteCount;
    private final Map<UUID, TransmutationData> playerToData = new HashMap<>();
    private final ItemStack[] possibilities = new ItemStack[3];
    private UUID rerollPlayer;

    @Override
    public void updateEntity() {
        ticksExisted++;
        if (rerollPlayer == null || worldObj.isRemote) return;
        EntityPlayer player = worldObj.func_152378_a(rerollPlayer);
        if (player != null) {
            worldObj.playSoundEffect(
                xCoord + .5,
                yCoord + .5,
                zCoord + .5,
                "mobrewind:block.transmutation_table.transmute",
                1,
                .9F + player.getRNG()
                    .nextFloat() * .2F);
            randomizeResults(player);
        }
        rerollPlayer = null;
    }

    private void randomizeResults(EntityPlayer player) {
        for (int i = 0; i < 3; i++) possibilities[i] = Transmutables.roll(i, RANDOM);
        TransmutationData data = playerToData.get(player.getUniqueID());
        if (data != null && RANDOM.nextFloat() < Math.min(.01875 * data.getTotalWeight(), .2)) {
            ItemStack stack = data.getRandomItem(RANDOM);
            if (stack != null) possibilities[RANDOM.nextInt(2)] = stack;
        }
        markDirty();
        sendPossibilities();
    }

    /** The offers, to everyone with this table open. */
    public void sendPossibilities() {
        for (Object o : worldObj.playerEntities)
            if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).openContainer instanceof ContainerTransmutationTable
                && ((ContainerTransmutationTable) ((EntityPlayerMP) o).openContainer).table() == this)
                sendPossibilitiesTo((EntityPlayerMP) o);
    }

    public void sendPossibilitiesTo(EntityPlayerMP player) {
        MobRewindNetwork.sendTransmutables(player, getPossibility(0), getPossibility(1), getPossibility(2));
    }

    public boolean hasPossibilities() {
        for (ItemStack possibility : possibilities) if (possibility == null) return false;
        return true;
    }

    /** One offer, or null. */
    public ItemStack getPossibility(int i) {
        return possibilities[Math.max(0, Math.min(i, 2))];
    }

    /** Remembers a transmutation and rolls new offers next tick. */
    public void postTransmute(EntityPlayer player, ItemStack from, ItemStack to) {
        TransmutationData data = playerToData.get(player.getUniqueID());
        if (data == null) playerToData.put(player.getUniqueID(), data = new TransmutationData());
        data.onTransmuteItem(from, to);
        totalTransmuteCount += from.stackSize;
        markDirty();
        reroll(player);
    }

    /** Rolls new offers for a player next tick. */
    public void reroll(EntityPlayer player) {
        rerollPlayer = player.getUniqueID();
    }

    public int getTotalTransmuteCount() {
        return totalTransmuteCount;
    }

    public TransmutationData getData(EntityPlayer player) {
        return playerToData.get(player.getUniqueID());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        totalTransmuteCount = tag.getInteger("TotalCount");
        playerToData.clear();
        NBTTagList list = tag.getTagList("PlayerTransmutationData", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            playerToData.put(
                new UUID(entry.getLong("UUIDMost"), entry.getLong("UUIDLeast")),
                TransmutationData.fromNBT(entry.getCompoundTag("TransmutationData")));
        }
        for (int i = 0; i < 3; i++) possibilities[i] = tag.hasKey("Possibility" + i)
            ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Possibility" + i))
            : null;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("TotalCount", totalTransmuteCount);
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, TransmutationData> data : playerToData.entrySet()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong(
                "UUIDMost",
                data.getKey()
                    .getMostSignificantBits());
            entry.setLong(
                "UUIDLeast",
                data.getKey()
                    .getLeastSignificantBits());
            entry.setTag(
                "TransmutationData",
                data.getValue()
                    .saveAsNBT());
            list.appendTag(entry);
        }
        tag.setTag("PlayerTransmutationData", list);
        for (int i = 0; i < 3; i++) if (possibilities[i] != null)
            tag.setTag("Possibility" + i, possibilities[i].writeToNBT(new NBTTagCompound()));
    }
}
