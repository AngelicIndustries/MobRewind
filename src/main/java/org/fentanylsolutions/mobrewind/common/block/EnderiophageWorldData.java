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

import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Bounded saved delivery of consumed-resource results, never forcing recipient chunks. Normal saves, not crash atomic.
 */
public final class EnderiophageWorldData extends WorldSavedData {

    private final List<NBTTagCompound> pending = new ArrayList<>();
    private final Set<String> locks = new HashSet<>();
    private boolean delivering;
    private int cursor;
    private static boolean registered;

    public EnderiophageWorldData(String key) {
        super(key);
    }

    public static EnderiophageWorldData get(World w) {
        String key = "mobrewind_enderiophage_" + w.provider.dimensionId;
        EnderiophageWorldData d = (EnderiophageWorldData) w.loadItemData(EnderiophageWorldData.class, key);
        if (d == null) {
            d = new EnderiophageWorldData(key);
            w.setItemData(key, d);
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

    private static NBTTagCompound position(double x, double y, double z) {
        if (!Double.isFinite(x + y + z)) throw new IllegalArgumentException("Nonfinite handoff");
        NBTTagCompound n = new NBTTagCompound();
        n.setDouble("X", x);
        n.setDouble("Y", y);
        n.setDouble("Z", z);
        return n;
    }

    public static void queueItem(World w, double x, double y, double z, ItemStack s) {
        if (w.isRemote || s == null || s.stackSize <= 0) return;
        NBTTagCompound n = position(x, y, z), item = new NBTTagCompound();
        s.copy()
            .writeToNBT(item);
        n.setTag("Item", item);
        EnderiophageWorldData d = get(w);
        d.pending.add(n);
        d.markDirty();
    }

    public static void queuePhage(EntityEnderiophage p, Kind kind) {
        if (p.worldObj.isRemote) return;
        NBTTagCompound n = position(p.posX, p.posY, p.posZ), entity = new NBTTagCompound();
        p.writeToNBT(entity);
        n.setTag("Phage", entity);
        n.setString("Kind", kind.name());
        EnderiophageWorldData d = get(p.worldObj);
        d.pending.add(n);
        d.markDirty();
    }

    public static boolean clear(World w, AxisAlignedBB box) {
        if (box.minY < 0 || box.maxY >= w.getActualHeight()) return false;
        if (!w.checkChunksExist(
            MathHelper.floor_double(box.minX) - 1,
            MathHelper.floor_double(box.minY),
            MathHelper.floor_double(box.minZ) - 1,
            MathHelper.floor_double(box.maxX) + 1,
            MathHelper.floor_double(box.maxY),
            MathHelper.floor_double(box.maxZ) + 1)) return false;
        for (int x = MathHelper.floor_double(box.minX); x <= MathHelper.floor_double(box.maxX); x++)
            for (int z = MathHelper.floor_double(box.minZ); z <= MathHelper.floor_double(box.maxZ); z++)
                if (!w.blockExists(x, MathHelper.floor_double(box.minY), z)) return false;
        return w.func_147461_a(box)
            .isEmpty() && !w.isAnyLiquid(box);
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
            || y >= w.getActualHeight()
            || !w.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        if (n.hasKey("Item", 10)) {
            ItemStack s = ItemStack.loadItemStackFromNBT(n.getCompoundTag("Item"));
            if (s == null || s.stackSize <= 0) return true;
            EntityItem item = new EntityItem(w, x, y, z, s);
            item.delayBeforeCanPickup = 10;
            if (w.spawnEntityInWorld(item)) return true;
            item.setDead();
            return false;
        }
        if (!n.hasKey("Phage", 10)) return true;
        EntityEnderiophage p = new EntityEnderiophage(w);
        p.readFromNBT(
            (NBTTagCompound) n.getCompoundTag("Phage")
                .copy());
        Kind kind = "CAPSID_CONVERT".equals(n.getString("Kind")) ? Kind.CAPSID_CONVERT : Kind.FLU_HATCH;
        // Only a small loaded neighborhood is tried per obligation. A crowded/blocked site is retried later.
        for (int dy = 0; dy <= 2; dy++) for (int radius = 0; radius <= 2; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                p.setPosition(x + dx, y + dy, z + dz);
                if (!clear(w, p.boundingBox)) continue;
                if (!EnderiophageRegistry.permit(
                    kind,
                    w,
                    p,
                    null,
                    MathHelper.floor_double(x),
                    MathHelper.floor_double(y),
                    MathHelper.floor_double(z),
                    null)) return false;
                if (!p.isEntityAlive() || p.worldObj != w || !clear(w, p.boundingBox)) return false;
                if (w.spawnEntityInWorld(p)) return true;
                p.setDead();
                return false;
            }
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        pending.clear();
        NBTTagList list = n.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) pending.add(
            (NBTTagCompound) list.getCompoundTagAt(i)
                .copy());
        cursor = 0;
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound p : pending) list.appendTag(p.copy());
        n.setTag("Pending", list);
    }

    public static void register() {
        if (!registered) {
            registered = true;
            FMLCommonHandler.instance()
                .bus()
                .register(new Handler());
        }
    }

    public static final class Handler {

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent e) {
            if (e.phase == TickEvent.Phase.END && !e.world.isRemote && e.world.getTotalWorldTime() % 10 == 0)
                get(e.world).deliver(e.world);
        }
    }
}
