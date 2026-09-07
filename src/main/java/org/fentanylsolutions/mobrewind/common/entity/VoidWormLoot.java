package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormRegistry;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Paid boss loot survives the head and denied item/XP joins. Ordinary saves, not cross-file crash atomicity. */
public final class VoidWormLoot extends WorldSavedData {

    private final List<NBTTagCompound> pending = new ArrayList<>();
    private final Set<UUID> issued = new HashSet<>();
    private boolean delivering;
    private int cursor;

    public VoidWormLoot(String key) {
        super(key);
    }

    public static VoidWormLoot get(World w) {
        String key = "mobrewind_void_worm_loot_" + w.provider.dimensionId;
        VoidWormLoot data = (VoidWormLoot) w.loadItemData(VoidWormLoot.class, key);
        if (data == null) {
            data = new VoidWormLoot(key);
            w.setItemData(key, data);
        }
        return data;
    }

    public int pendingCount() {
        return pending.size();
    }

    static void queue(EntityVoidWorm head, List<EntityItem> drops, int xp) {
        World w = head.worldObj;
        VoidWormLoot data = get(w);
        if (w.isRemote || !data.issued.add(head.getUniqueID())) return;
        data.markDirty();
        Vec3 point = safePoint(head);
        if (!drops.isEmpty()) residue(head, point);
        for (EntityItem original : drops) {
            if (original == null || original.getEntityItem() == null || original.getEntityItem().stackSize <= 0)
                continue;
            NBTTagCompound n = new NBTTagCompound(), entity = new NBTTagCompound();
            original.writeToNBT(entity);
            entity.setBoolean("Dead", false);
            n.setTag("Entity", entity);
            n.setDouble("X", point.xCoord);
            n.setDouble("Y", point.yCoord);
            n.setDouble("Z", point.zCoord);
            data.pending.add(n);
        }
        if (xp > 0) {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("XP", Math.min(1000000, xp));
            n.setString(
                "UUID",
                UUID.randomUUID()
                    .toString());
            n.setDouble("X", point.xCoord);
            n.setDouble("Y", point.yCoord);
            n.setDouble("Z", point.zCoord);
            data.pending.add(n);
        }
        data.markDirty();
    }

    private static Vec3 safePoint(EntityVoidWorm head) {
        World w = head.worldObj;
        int x = MathHelper.floor_double(head.posX), z = MathHelper.floor_double(head.posZ);
        int y = Math.max(3, Math.min(w.getHeight() - 4, MathHelper.floor_double(head.posY)));
        for (int i = 0; i < 256 && y + i < w.getHeight() - 3; i++) {
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x + .25, y + i, z + .25, x + .75, y + i + .5, z + .75);
            if (VoidWormRegistry.loadedBounds(w, box) && w.getCollidingBoundingBoxes(head, box)
                .isEmpty() && !w.isAnyLiquid(box)) return Vec3.createVectorHelper(x + .5, y + i, z + .5);
        }
        return Vec3.createVectorHelper(x + .5, y, z + .5); // Retained pending if no loaded clear placement yet; never
                                                           // clear a solid center.
    }

    private static void residue(EntityVoidWorm head, Vec3 point) {
        World w = head.worldObj;
        if (!w.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        int bx = MathHelper.floor_double(point.xCoord), by = MathHelper.floor_double(point.yCoord),
            bz = MathHelper.floor_double(point.zCoord);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
            int squared = dx * dx + dy * dy + dz * dz, x = bx + dx, y = by + dy, z = bz + dz;
            if (squared < 2 || squared > 4 || !VoidWormRegistry.loaded(w, x, y, z)) continue;
            Block before = w.getBlock(x, y, z);
            int meta = w.getBlockMetadata(x, y, z);
            if ((!w.isAirBlock(x, y, z) && before != ModBlocks.ENDER_RESIDUE) || w.getTileEntity(x, y, z) != null)
                continue;
            if (!VoidWormRegistry.permit(Kind.PLACE_RESIDUE, w, head, null, x, y, z, null) || head.isDead
                || !w.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing")
                || !VoidWormRegistry.loaded(w, x, y, z)
                || w.getBlock(x, y, z) != before
                || w.getBlockMetadata(x, y, z) != meta
                || w.getTileEntity(x, y, z) != null) continue;
            w.setBlock(x, y, z, ModBlocks.ENDER_RESIDUE, 4, 3);
        }
    }

    public void deliver(World w) {
        if (w.isRemote || delivering || pending.isEmpty()) return;
        delivering = true;
        try {
            int budget = Math.min(8, pending.size());
            while (budget-- > 0 && !pending.isEmpty()) {
                if (cursor >= pending.size()) cursor = 0;
                NBTTagCompound entry = pending.get(cursor);
                double x = entry.getDouble("X"), y = entry.getDouble("Y"), z = entry.getDouble("Z");
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - .25, y, z - .25, x + .25, y + .5, z + .25);
                if (y < 0 || y >= w.getHeight() || !VoidWormRegistry.loadedBounds(w, box)) {
                    cursor++;
                    continue;
                }
                UUID id = entry.hasKey("XP", 99) ? EntityVoidWorm.uuid(entry.getString("UUID"))
                    : new UUID(
                        entry.getCompoundTag("Entity")
                            .getLong("UUIDMost"),
                        entry.getCompoundTag("Entity")
                            .getLong("UUIDLeast"));
                boolean exists = false;
                for (Object o : w.loadedEntityList) if (!((Entity) o).isDead && ((Entity) o).getUniqueID()
                    .equals(id)) {
                        exists = true;
                        break;
                    }
                if (exists) {
                    pending.remove(cursor);
                    markDirty();
                    continue;
                }
                Entity output;
                if (entry.hasKey("XP", 99)) {
                    EntityXPOrb orb = new EntityXPOrb(w, x, y, z, entry.getInteger("XP"));
                    NBTTagCompound saved = new NBTTagCompound();
                    orb.writeToNBT(saved);
                    if (id != null) {
                        saved.setLong("UUIDMost", id.getMostSignificantBits());
                        saved.setLong("UUIDLeast", id.getLeastSignificantBits());
                    }
                    orb.readFromNBT(saved);
                    output = orb;
                } else {
                    EntityVoidWormLoot item = new EntityVoidWormLoot(w);
                    item.readFromNBT(entry.getCompoundTag("Entity"));
                    if (item.getEntityItem() == null || item.getEntityItem().stackSize <= 0) {
                        pending.remove(cursor);
                        markDirty();
                        continue;
                    }
                    item.setPosition(x, y, z);
                    item.age = 0;
                    item.lifespan = Integer.MAX_VALUE;
                    item.delayBeforeCanPickup = 10;
                    item.motionX = item.motionY = item.motionZ = 0;
                    output = item;
                }
                if (!w.getCollidingBoundingBoxes(output, box)
                    .isEmpty() || w.isAnyLiquid(box)) {
                    output.setDead();
                    cursor++;
                    continue;
                }
                // A successful join transfers ownership, even if another mod immediately picks up/removes that accepted
                // entity.
                if (w.spawnEntityInWorld(output)) {
                    pending.remove(cursor);
                    markDirty();
                } else {
                    output.setDead();
                    cursor++;
                }
            }
        } finally {
            delivering = false;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound e : pending) list.appendTag(e.copy());
        n.setTag("Pending", list);
        NBTTagList receipts = new NBTTagList();
        for (UUID id : issued) {
            NBTTagCompound r = new NBTTagCompound();
            r.setString("UUID", id.toString());
            receipts.appendTag(r);
        }
        n.setTag("Issued", receipts);
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        pending.clear();
        issued.clear();
        NBTTagList list = n.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) pending.add(
            (NBTTagCompound) list.getCompoundTagAt(i)
                .copy());
        list = n.getTagList("Issued", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            UUID id = EntityVoidWorm.uuid(
                list.getCompoundTagAt(i)
                    .getString("UUID"));
            if (id != null) issued.add(id);
        }
    }

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new VoidWormLoot("listener"));
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !e.world.isRemote && e.world.getTotalWorldTime() % 10 == 0)
            get(e.world).deliver(e.world);
    }
}
