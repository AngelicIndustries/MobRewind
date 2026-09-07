package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkRegistry;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Saved paid item/grub deliveries with bounded loaded-only retries. Normal saves, not cross-file crash atomicity. */
public final class TarantulaHawkWorldData extends WorldSavedData {

    private final List<NBTTagCompound> pending = new ArrayList<>();
    private boolean delivering;
    private int cursor;
    private static boolean registered;

    public TarantulaHawkWorldData(String key) {
        super(key);
    }

    public static TarantulaHawkWorldData get(World w) {
        String key = "mobrewind_hawk_deliveries_" + w.provider.dimensionId;
        TarantulaHawkWorldData d = (TarantulaHawkWorldData) w.loadItemData(TarantulaHawkWorldData.class, key);
        if (d == null) {
            d = new TarantulaHawkWorldData(key);
            w.setItemData(key, d);
        }
        return d;
    }

    private static NBTTagCompound position(double x, double y, double z) {
        NBTTagCompound n = new NBTTagCompound();
        n.setDouble("X", x);
        n.setDouble("Y", y);
        n.setDouble("Z", z);
        return n;
    }

    public static void queueItem(EntityTarantulaHawk a, ItemStack s) {
        if (a.worldObj.isRemote || s == null || s.stackSize <= 0) return;
        NBTTagCompound n = position(a.posX, a.posY + .2, a.posZ);
        n.setTag(
            "Item",
            s.copy()
                .writeToNBT(new NBTTagCompound()));
        TarantulaHawkWorldData d = get(a.worldObj);
        d.pending.add(n);
        d.markDirty();
    }

    public static void queueGrub(World w, double x, double y, double z) {
        if (w.isRemote) return;
        EntityTarantulaHawk a = new EntityTarantulaHawk(w);
        a.setGrowingAge(-24000);
        a.setPosition(x, y, z);
        a.setNether(
            TarantulaHawkRegistry
                .nether(w.getBiomeGenForCoords(MathHelper.floor_double(x), MathHelper.floor_double(z))));
        NBTTagCompound n = position(x, y, z), entity = new NBTTagCompound();
        a.writeToNBT(entity);
        n.setTag("Grub", entity);
        TarantulaHawkWorldData d = get(w);
        d.pending.add(n);
        d.markDirty();
    }

    public int pendingCount() {
        return pending.size();
    }

    public static boolean clear(World w, AxisAlignedBB b) {
        return b.minY >= 0 && b.maxY < w.getActualHeight()
            && w.checkChunksExist(
                MathHelper.floor_double(b.minX) - 1,
                MathHelper.floor_double(b.minY),
                MathHelper.floor_double(b.minZ) - 1,
                MathHelper.floor_double(b.maxX) + 1,
                MathHelper.floor_double(b.maxY),
                MathHelper.floor_double(b.maxZ) + 1)
            && w.func_147461_a(b)
                .isEmpty()
            && !w.isAnyLiquid(b);
    }

    public void deliver(World w) {
        if (w.isRemote || delivering || pending.isEmpty()) return;
        delivering = true;
        try {
            int budget = Math.min(8, pending.size());
            while (budget-- > 0 && !pending.isEmpty()) {
                if (cursor >= pending.size()) cursor = 0;
                if (deliver(w, pending.get(cursor))) {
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
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        if (!Double.isFinite(x + y + z) || Math.abs(x) > 29999980
            || Math.abs(z) > 29999980
            || y < 0
            || y >= w.getActualHeight()
            || !w.blockExists(bx, MathHelper.floor_double(y), bz)) return false;
        if (n.hasKey("Item", 10)) {
            ItemStack s = ItemStack.loadItemStackFromNBT(n.getCompoundTag("Item"));
            if (s == null || s.stackSize <= 0) return true;
            EntityItem item = new EntityItem(w, x, y, z, s);
            item.delayBeforeCanPickup = 20;
            if (w.spawnEntityInWorld(item)) return true;
            item.setDead();
            return false;
        }
        if (!n.hasKey("Grub", 10)) return true;
        int surface = MathHelper.floor_double(y);
        while (surface < w.getActualHeight() - 1 && !w.isAirBlock(bx, surface, bz)) surface++;
        EntityTarantulaHawk a = new EntityTarantulaHawk(w);
        a.readFromNBT(
            (NBTTagCompound) n.getCompoundTag("Grub")
                .copy());
        for (int dy = 0; dy <= 2; dy++) for (int radius = 0; radius <= 2; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                a.setPosition(x + dx, surface + .1 + dy, z + dz);
                if (!clear(w, a.boundingBox)) continue;
                if (!TarantulaHawkRegistry.permit(Kind.HATCH, null, a, null) || !a.isEntityAlive()
                    || a.worldObj != w
                    || !clear(w, a.boundingBox)) return false;
                if (w.spawnEntityInWorld(a)) return true;
                a.setDead();
                return false;
            }
        return false;
    }

    public void readFromNBT(NBTTagCompound n) {
        pending.clear();
        NBTTagList list = n.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) pending.add(
            (NBTTagCompound) list.getCompoundTagAt(i)
                .copy());
        cursor = 0;
    }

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
