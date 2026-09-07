package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Paid bottles, sheared hoods and loot survive their source eagle and denied item joins. */
public final class BaldEagleDeliveries extends WorldSavedData {

    private final List<NBTTagCompound> pending = new ArrayList<>();
    private boolean delivering;
    private int cursor;
    private static boolean registered;

    public BaldEagleDeliveries(String key) {
        super(key);
    }

    public static BaldEagleDeliveries get(World w) {
        String key = "mobrewind_eagle_drops_" + w.provider.dimensionId;
        BaldEagleDeliveries d = (BaldEagleDeliveries) w.loadItemData(BaldEagleDeliveries.class, key);
        if (d == null) {
            d = new BaldEagleDeliveries(key);
            w.setItemData(key, d);
        }
        return d;
    }

    public static void queue(EntityBaldEagle a, ItemStack stack) {
        if (a.worldObj.isRemote || stack == null || stack.stackSize <= 0) return;
        NBTTagCompound n = new NBTTagCompound();
        n.setDouble("X", a.posX);
        n.setDouble("Y", a.posY);
        n.setDouble("Z", a.posZ);
        n.setTag(
            "Stack",
            stack.copy()
                .writeToNBT(new NBTTagCompound()));
        BaldEagleDeliveries d = get(a.worldObj);
        d.pending.add(n);
        d.markDirty();
    }

    public int pendingCount() {
        return pending.size();
    }

    public void deliver(World w) {
        if (w.isRemote || delivering || pending.isEmpty()) return;
        delivering = true;
        try {
            int count = Math.min(8, pending.size());
            while (count-- > 0 && !pending.isEmpty()) {
                if (cursor >= pending.size()) cursor = 0;
                NBTTagCompound n = pending.get(cursor);
                double x = n.getDouble("X"), y = n.getDouble("Y"), z = n.getDouble("Z");
                if (!Double.isFinite(x + y + z) || Math.abs(x) > 29999980
                    || Math.abs(z) > 29999980
                    || y < 0
                    || y >= w.getActualHeight()
                    || !w.blockExists(
                        MathHelper.floor_double(x),
                        MathHelper.floor_double(y),
                        MathHelper.floor_double(z))) {
                    cursor++;
                    continue;
                }
                ItemStack stack = ItemStack.loadItemStackFromNBT(n.getCompoundTag("Stack"));
                if (stack == null || stack.stackSize <= 0) {
                    pending.remove(cursor);
                    markDirty();
                    continue;
                }
                EntityItem drop = new EntityItem(w, x, y + .2, z, stack.copy());
                drop.delayBeforeCanPickup = 20;
                if (w.spawnEntityInWorld(drop)) {
                    pending.remove(cursor);
                    markDirty();
                } else {
                    drop.setDead();
                    cursor++;
                }
            }
        } finally {
            delivering = false;
        }
    }

    public void readFromNBT(NBTTagCompound n) {
        pending.clear();
        NBTTagList list = n.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) pending.add(
            (NBTTagCompound) list.getCompoundTagAt(i)
                .copy());
    }

    public void writeToNBT(NBTTagCompound n) {
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound entry : pending) list.appendTag(entry.copy());
        n.setTag("Pending", list);
    }

    public static void register() {
        if (registered) return;
        registered = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new BaldEagleDeliveries("listener"));
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !e.world.isRemote && e.world.getTotalWorldTime() % 10 == 0)
            get(e.world).deliver(e.world);
    }
}
