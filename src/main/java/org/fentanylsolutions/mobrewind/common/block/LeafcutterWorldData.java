package org.fentanylsolutions.mobrewind.common.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Paid colony handoffs survive tile removal and rejected joins. Never generate chunks to deliver a reward. */
public final class LeafcutterWorldData extends WorldSavedData {

    private final List<NBTTagCompound> pending = new ArrayList<>();
    private final Set<String> locks = new HashSet<>();
    private boolean delivering;
    private int cursor;
    private static boolean registered;

    public LeafcutterWorldData(String name) {
        super(name);
    }

    public static LeafcutterWorldData get(World world) {
        String key = "mobrewind_leafcutter_" + world.provider.dimensionId;
        LeafcutterWorldData d = (LeafcutterWorldData) world.loadItemData(LeafcutterWorldData.class, key);
        if (d == null) {
            d = new LeafcutterWorldData(key);
            world.setItemData(key, d);
        }
        return d;
    }

    public boolean lock(int x, int y, int z) {
        return locks.add(x + ":" + y + ":" + z);
    }

    public void unlock(int x, int y, int z) {
        locks.remove(x + ":" + y + ":" + z);
    }

    public int pendingCount() {
        return pending.size();
    }

    public static void queueItem(World w, double x, double y, double z, ItemStack stack) {
        if (w.isRemote || stack == null || stack.stackSize <= 0) return;
        NBTTagCompound n = position(x, y, z);
        NBTTagCompound item = new NBTTagCompound();
        stack.copy()
            .writeToNBT(item);
        n.setTag("Item", item);
        LeafcutterWorldData d = get(w);
        d.pending.add(n);
        d.markDirty();
    }

    public static void queueAnt(World w, int x, int y, int z, NBTTagCompound ant) {
        if (w.isRemote || ant == null) return;
        NBTTagCompound n = position(x + .5, y + 1, z + .5);
        n.setTag("Ant", ant.copy());
        LeafcutterWorldData d = get(w);
        d.pending.add(n);
        d.markDirty();
    }

    private static NBTTagCompound position(double x, double y, double z) {
        if (!Double.isFinite(x + y + z)) throw new IllegalArgumentException("Nonfinite colony handoff");
        NBTTagCompound n = new NBTTagCompound();
        n.setDouble("X", x);
        n.setDouble("Y", y);
        n.setDouble("Z", z);
        return n;
    }

    public void deliver(World w) {
        if (w.isRemote || delivering || pending.isEmpty()) return;
        delivering = true;
        try {
            int budget = Math.min(16, pending.size());
            while (budget-- > 0 && !pending.isEmpty()) {
                if (cursor >= pending.size()) cursor = 0;
                NBTTagCompound n = pending.get(cursor);
                if (deliver(w, n)) {
                    pending.remove(cursor);
                    markDirty();
                } else cursor++;
            }
        } finally {
            delivering = false;
        }
    }

    private boolean deliver(World w, NBTTagCompound n) {
        double x = n.getDouble("X"), y = n.getDouble("Y"), z = n.getDouble("Z");
        if (!Double.isFinite(x + y + z) || Math.abs(x) > 29999980
            || Math.abs(z) > 29999980
            || y < 0
            || y >= w.getActualHeight()) return false;
        if (!w.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        if (n.hasKey("Item", 10)) {
            ItemStack stack = ItemStack.loadItemStackFromNBT(n.getCompoundTag("Item"));
            if (stack == null || stack.stackSize <= 0) return true;
            EntityItem item = new EntityItem(w, x, y, z, stack);
            item.delayBeforeCanPickup = 10;
            if (w.spawnEntityInWorld(item)) return true;
            item.setDead();
            return false;
        }
        if (!n.hasKey("Ant", 10)) return true;
        EntityLeafcutterAnt ant = new EntityLeafcutterAnt(w);
        ant.readFromNBT(
            (NBTTagCompound) n.getCompoundTag("Ant")
                .copy());
        ant.clearLeashed(false, false);
        ant.setLeaf(false);
        ant.setStayOutOfHiveCountdown(400);
        // Emergency releases search a small loaded volume instead of forcing animals into solid blocks.
        for (int dy = 0; dy <= 2; dy++) for (int radius = 0; radius <= 3; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                ant.setPosition(x + dx, y + dy, z + dz);
                if (!clear(w, ant.boundingBox)) continue;
                if (!LeafcutterRegistry.permit(
                    Kind.RELEASE,
                    w,
                    ant,
                    null,
                    MathHelper.floor_double(x),
                    MathHelper.floor_double(y) - 1,
                    MathHelper.floor_double(z),
                    null)) return false;
                if (!ant.isEntityAlive() || ant.worldObj != w || !clear(w, ant.boundingBox)) return false;
                if (w.spawnEntityInWorld(ant)) return true;
                ant.setDead();
                return false;
            }
        return false;
    }

    public static boolean clear(World w, AxisAlignedBB box) {
        return box.minY >= 0 && box.maxY < w.getActualHeight()
            && w.checkChunksExist(
                MathHelper.floor_double(box.minX) - 1,
                MathHelper.floor_double(box.minY),
                MathHelper.floor_double(box.minZ) - 1,
                MathHelper.floor_double(box.maxX) + 1,
                MathHelper.floor_double(box.maxY),
                MathHelper.floor_double(box.maxZ) + 1)
            && w.func_147461_a(box)
                .isEmpty()
            && !w.isAnyLiquid(box)
            && w.checkNoEntityCollision(box);
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        pending.clear();
        NBTTagList entries = n.getTagList("Pending", 10);
        for (int i = 0; i < entries.tagCount(); i++) pending.add(
            (NBTTagCompound) entries.getCompoundTagAt(i)
                .copy());
        cursor = 0;
    }

    @Override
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
            .register(new Ticker());
    }

    public static final class Ticker {

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent e) {
            if (!e.world.isRemote && e.phase == TickEvent.Phase.END && e.world.getTotalWorldTime() % 10 == 0)
                get(e.world).deliver(e.world);
        }
    }
}
