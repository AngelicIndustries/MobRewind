/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import industries.angelic.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry;
import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;
import industries.angelic.mobrewind.config.MobConfig;

/** Persistent colony identity; accepted release is the only operation that consumes an occupant record. */
public final class TileEntityLeafcutterAnthill extends TileEntity {

    private static final Map<World, Set<ChunkCoordinates>> HIVES = new WeakHashMap<>();
    private final List<Ant> ants = new ArrayList<>();
    private int leafFeedings;
    private long revision;
    private boolean acting, transferred;

    private static final class Ant {

        final NBTTagCompound data;
        int ticks;
        final int minimum;
        final boolean queen;

        Ant(NBTTagCompound data, int ticks, int minimum, boolean queen) {
            this.data = (NBTTagCompound) data.copy();
            this.ticks = Math.max(0, ticks);
            this.minimum = Math.max(0, minimum);
            this.queen = queen;
            this.data.setBoolean("Queen", queen);
        }
    }

    @Override
    public void validate() {
        super.validate();
        index(true);
    }

    @Override
    public void invalidate() {
        index(false);
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        index(false);
        super.onChunkUnload();
    }

    private void index(boolean add) {
        if (worldObj == null || worldObj.isRemote) return;
        Set<ChunkCoordinates> set = HIVES.computeIfAbsent(worldObj, w -> new HashSet<>());
        ChunkCoordinates p = new ChunkCoordinates(xCoord, yCoord, zCoord);
        if (add) set.add(p);
        else set.remove(p);
    }

    public static List<TileEntityLeafcutterAnthill> nearby(World w, double x, double y, double z, double range) {
        List<TileEntityLeafcutterAnthill> result = new ArrayList<>();
        Set<ChunkCoordinates> locations = HIVES.get(w);
        if (locations == null) return result;
        for (ChunkCoordinates p : new ArrayList<>(locations)) {
            double dx = p.posX + .5 - x, dy = p.posY + 1 - y, dz = p.posZ + .5 - z;
            if (dx * dx + dy * dy + dz * dz > range * range || !w.blockExists(p.posX, p.posY, p.posZ)) continue;
            TileEntity tile = w.getTileEntity(p.posX, p.posY, p.posZ);
            if (tile instanceof TileEntityLeafcutterAnthill && !tile.isInvalid())
                result.add((TileEntityLeafcutterAnthill) tile);
            else locations.remove(p);
        }
        result.sort((a, b) -> Double.compare(a.distance(x, y, z), b.distance(x, y, z)));
        return result;
    }

    public double distance(double x, double y, double z) {
        double dx = xCoord + .5 - x, dy = yCoord + 1 - y, dz = zCoord + .5 - z;
        return dx * dx + dy * dy + dz * dz;
    }

    public int getAntCount() {
        return ants.size();
    }

    public int getLeafFeedings() {
        return leafFeedings;
    }

    public boolean hasQueen() {
        for (Ant a : ants) if (a.queen) return true;
        return false;
    }

    public boolean isFullOfAnts() {
        return ants.size() >= MobConfig.leafcutterAntColonySize;
    }

    private boolean present() {
        return worldObj != null && !worldObj.isRemote
            && !isInvalid()
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    private void changed() {
        revision++;
        markDirty();
    }

    public boolean initializeColony(int count) {
        if (!present() || acting || !ants.isEmpty()) return false;
        acting = true;
        try {
            for (int i = 0; i < Math.min(count, MobConfig.leafcutterAntColonySize); i++) {
                EntityLeafcutterAnt ant = new EntityLeafcutterAnt(worldObj);
                ant.setQueen(i == 0);
                ant.setPosition(xCoord + .5, yCoord + 1, zCoord + .5);
                ant.setHivePos(xCoord, yCoord, zCoord);
                NBTTagCompound data = new NBTTagCompound();
                ant.writeToNBT(data);
                ants.add(new Ant(data, 100, 200, i == 0));
            }
            changed();
            return !ants.isEmpty();
        } finally {
            acting = false;
        }
    }

    public boolean tryEnterHive(EntityLeafcutterAnt ant, boolean leaf) {
        return tryEnterHive(ant, leaf, 0);
    }

    public boolean atEntrance(EntityLeafcutterAnt ant) {
        return ant != null && distance(ant.posX, ant.posY, ant.posZ) < 1.2
            && net.minecraft.util.MathHelper.floor_double(ant.posX) == xCoord
            && net.minecraft.util.MathHelper.floor_double(ant.boundingBox.minY - .2) == yCoord
            && net.minecraft.util.MathHelper.floor_double(ant.posZ) == zCoord;
    }

    public boolean tryEnterHive(EntityLeafcutterAnt ant, boolean leaf, int elapsed) {
        if (!present() || acting
            || transferred
            || isFullOfAnts()
            || ant == null
            || !ant.isEntityAlive()
            || ant.isNoAI()
            || ant.worldObj != worldObj
            || ant.hasLeaf() != leaf
            || !atEntrance(ant)
            || ant.ridingEntity != null
            || ant.riddenByEntity != null) return false;
        acting = true;
        long before = revision;
        try {
            if (!LeafcutterRegistry.permit(Kind.ENTER_HIVE, worldObj, ant, null, xCoord, yCoord, zCoord, null)
                || !present()
                || revision != before
                || isFullOfAnts()
                || !ant.isEntityAlive()
                || ant.isNoAI()
                || ant.worldObj != worldObj
                || ant.hasLeaf() != leaf
                || !atEntrance(ant)
                || ant.ridingEntity != null
                || ant.riddenByEntity != null) return false;
            NBTTagCompound data = new NBTTagCompound();
            ant.setHivePos(xCoord, yCoord, zCoord);
            ant.writeToNBT(data);
            ants.add(new Ant(data, elapsed, leaf ? 100 : 200, ant.isQueen()));
            ant.setDead();
            changed();
            if (leaf) {
                leafFeedings++;
                if (ant.getRNG()
                    .nextFloat() < MobConfig.leafcutterAntFungusGrowChance) changeFungus(true);
                if (!present() || transferred) return true;
                int population = ants.size();
                for (Object o : worldObj.getEntitiesWithinAABB(
                    EntityLeafcutterAnt.class,
                    net.minecraft.util.AxisAlignedBB
                        .getBoundingBox(xCoord - 32, yCoord - 32, zCoord - 32, xCoord + 33, yCoord + 33, zCoord + 33)))
                    if (((EntityLeafcutterAnt) o).isEntityAlive()) population++;
                if (leafFeedings >= MobConfig.leafcutterAntRepopulateFeedings
                    && population < (int) Math.ceil(MobConfig.leafcutterAntColonySize * .5)
                    && hasQueen()
                    && !isFullOfAnts()) {
                    EntityLeafcutterAnt worker = new EntityLeafcutterAnt(worldObj);
                    worker.setHivePos(xCoord, yCoord, zCoord);
                    NBTTagCompound blank = new NBTTagCompound();
                    worker.writeToNBT(blank);
                    long version = revision;
                    if (LeafcutterRegistry.permit(Kind.BIRTH, worldObj, null, worker, xCoord, yCoord, zCoord, null)
                        && present()
                        && !transferred
                        && revision == version
                        && !isFullOfAnts()
                        && hasQueen()) {
                        ants.add(new Ant(blank, 0, 100, false));
                        leafFeedings = 0;
                    }
                }
                changed();
            }
            worldObj.playSoundEffect(xCoord + .5, yCoord + .5, zCoord + .5, "step.gravel", .25F, 1.5F);
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean release(Ant record, EntityLivingBase attacker) {
        if (!present() || !ants.contains(record)) return false;
        long before = revision;
        EntityLeafcutterAnt ant = new EntityLeafcutterAnt(worldObj);
        ant.readFromNBT((NBTTagCompound) record.data.copy());
        ant.clearLeashed(false, false);
        ant.setLeaf(false);
        ant.setHivePos(xCoord, yCoord, zCoord);
        ant.setPosition(xCoord + .5, yCoord + 1, zCoord + .5);
        if (record.queen || attacker != null) ant.setStayOutOfHiveCountdown(400);
        if (!LeafcutterWorldData.clear(worldObj, ant.boundingBox)
            || !LeafcutterRegistry.permit(Kind.RELEASE, worldObj, ant, attacker, xCoord, yCoord, zCoord, null)
            || !present()
            || revision != before
            || !ants.contains(record)
            || !ant.isEntityAlive()
            || ant.worldObj != worldObj
            || !LeafcutterWorldData.clear(worldObj, ant.boundingBox)) return false;
        // Reserve before the join callback: removing the block inside that callback must not queue this ant twice.
        ants.remove(record);
        changed();
        if (!worldObj.spawnEntityInWorld(ant) || !ant.isEntityAlive() || ant.worldObj != worldObj) {
            ant.setDead();
            if (present() && !transferred) {
                ants.add(record);
                changed();
            } else LeafcutterWorldData.queueAnt(worldObj, xCoord, yCoord, zCoord, record.data);
            return false;
        }
        if (attacker != null && ant.getDistanceSqToEntity(attacker) <= 16) ant.angerAt(attacker);
        worldObj.playSoundEffect(xCoord + .5, yCoord + .5, zCoord + .5, "step.gravel", .25F, 1.7F);
        return true;
    }

    public int releaseQueens() {
        return releaseMatching(null, true, false);
    }

    public int angerAnts(EntityLivingBase target, boolean workersOnly) {
        return releaseMatching(target, false, workersOnly);
    }

    private int releaseMatching(EntityLivingBase target, boolean queensOnly, boolean workersOnly) {
        if (!present() || acting) return 0;
        acting = true;
        int count = 0;
        try {
            for (Ant a : new ArrayList<>(ants))
                if ((!queensOnly || a.queen) && (!workersOnly || !a.queen) && release(a, target)) count++;
            return count;
        } finally {
            acting = false;
        }
    }

    @Override
    public void updateEntity() {
        if (!present() || acting || transferred) return;
        index(true);
        acting = true;
        try {
            for (Ant a : new ArrayList<>(ants)) {
                int age = a.data.getInteger("Age");
                if (age != 0) a.data.setInteger("Age", age + (age < 0 ? 1 : -1));
                int cooldown = a.data.getInteger("BabyCooldown");
                if (cooldown > 0) a.data.setInteger("BabyCooldown", cooldown - 1);
                // One that can't get out tries again in a second.
                if (!a.queen && a.ticks > a.minimum && !release(a, null)) a.ticks = a.minimum - 20;
                if (a.ticks < Integer.MAX_VALUE) a.ticks++;
            }
            if (worldObj.getTotalWorldTime() % 20 == 0) changed();
        } finally {
            acting = false;
        }
        if (worldObj.getTotalWorldTime() % 20 == 0 && isNearFire()) angerAnts(null, false);
    }

    public boolean isNearFire() {
        if (worldObj == null) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++)
            for (int dz = -1; dz <= 1; dz++) if (worldObj.blockExists(xCoord + dx, yCoord + dy, zCoord + dz)
                && worldObj.getBlock(xCoord + dx, yCoord + dy, zCoord + dz) instanceof net.minecraft.block.BlockFire)
                return true;
        return false;
    }

    public boolean growFungus() {
        if (!present() || acting || ants.isEmpty()) return false;
        acting = true;
        try {
            return changeFungus(true) >= 0;
        } finally {
            acting = false;
        }
    }

    public boolean shrinkFungus() {
        return shrinkFungusLevel() >= 0;
    }

    /** {@link #shrinkFungus()}, telling how much fungus the chamber had before, or -1 if none shrank. */
    public int shrinkFungusLevel() {
        if (!present() || acting) return -1;
        acting = true;
        try {
            return changeFungus(false);
        } finally {
            acting = false;
        }
    }

    /** The chamber's fungus before the change, or -1 if none changed. */
    private int changeFungus(boolean grow) {
        if (!present() || grow && ants.isEmpty()) return -1;
        int bottom = yCoord - 1;
        while (bottom > 0 && worldObj.blockExists(xCoord, bottom - 1, zCoord)
            && worldObj.getBlock(xCoord, bottom - 1, zCoord) == ModBlocks.LEAFCUTTER_ANT_CHAMBER) bottom--;
        ChunkCoordinates chosen = null;
        for (int y = bottom; y <= yCoord && chosen == null; y++) {
            if (chamber(xCoord, y, zCoord, grow)) chosen = new ChunkCoordinates(xCoord, y, zCoord);
            else {
                int count = 0;
                for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++)
                    if (chamber(xCoord + dx, y, zCoord + dz, grow) && worldObj.rand.nextInt(++count) == 0)
                        chosen = new ChunkCoordinates(xCoord + dx, y, zCoord + dz);
            }
        }
        if (chosen == null) return -1;
        int x = chosen.posX, y = chosen.posY, z = chosen.posZ, meta = worldObj.getBlockMetadata(x, y, z);
        long before = revision;
        if (!LeafcutterRegistry
            .permit(grow ? Kind.GROW_FUNGUS : Kind.SHRINK_FUNGUS, worldObj, null, null, x, y, z, null) || !present()
            || revision != before
            || !chamber(x, y, z, grow)
            || worldObj.getBlockMetadata(x, y, z) != meta) return -1;
        return worldObj.setBlockMetadataWithNotify(x, y, z, meta + (grow ? 1 : -1), 3) ? meta : -1;
    }

    private boolean chamber(int x, int y, int z, boolean grow) {
        if (!worldObj.blockExists(x, y, z) || worldObj.getBlock(x, y, z) != ModBlocks.LEAFCUTTER_ANT_CHAMBER)
            return false;
        int value = worldObj.getBlockMetadata(x, y, z);
        return grow ? value >= 0 && value < 5 : value > 0 && value <= 5;
    }

    public NBTTagList getAnts() {
        NBTTagList list = new NBTTagList();
        for (Ant a : ants) {
            NBTTagCompound n = new NBTTagCompound();
            n.setTag("EntityData", a.data.copy());
            n.setInteger("TicksInHive", a.ticks);
            n.setInteger("MinOccupationTicks", a.minimum);
            n.setBoolean("Queen", a.queen);
            list.appendTag(n);
        }
        return list;
    }

    public NBTTagCompound colonyTag() {
        NBTTagCompound n = new NBTTagCompound();
        n.setTag("Ants", getAnts());
        n.setInteger("LeafFeedings", leafFeedings);
        return n;
    }

    public void readColony(NBTTagCompound n) {
        if (acting) return;
        ants.clear();
        NBTTagList list = n.getTagList("Ants", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound a = list.getCompoundTagAt(i), data = a.getCompoundTag("EntityData");
            ants.add(
                new Ant(
                    data,
                    a.getInteger("TicksInHive"),
                    a.getInteger("MinOccupationTicks"),
                    data.hasKey("Queen") ? data.getBoolean("Queen") : a.getBoolean("Queen")));
        }
        leafFeedings = Math.max(0, n.getInteger("LeafFeedings"));
        changed();
    }

    public void setTransferred(boolean value) {
        transferred = value;
    }

    public void transferOnRemoval() {
        // Forge is returning the original pupa/occupied item, not destroying a paid colony.
        if (worldObj == null || worldObj.isRemote || worldObj.restoringBlockSnapshots || transferred) return;
        transferred = true;
        for (Ant a : ants) LeafcutterWorldData.queueAnt(worldObj, xCoord, yCoord, zCoord, a.data);
        ants.clear();
        changed();
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        readColony(n);
        transferred = false;
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        n.setTag("Ants", getAnts());
        n.setInteger("LeafFeedings", leafFeedings);
    }
}
