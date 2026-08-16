package org.fentanylsolutions.mobrewind.common.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/** Loaded-chunk point-of-interest marker for the source Hummingbird feeder search. */
public final class TileEntityHummingbirdFeeder extends TileEntity {

    private static final Map<World, Set<Long>> LOADED_FEEDERS = new WeakHashMap<>();

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        register(worldObj, xCoord, yCoord, zCoord);
    }

    @Override
    public void invalidate() {
        unregister(worldObj, xCoord, yCoord, zCoord);
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        unregister(worldObj, xCoord, yCoord, zCoord);
        super.onChunkUnload();
    }

    /** Returns feeder positions whose chunks currently have a validated marker tile. */
    public static synchronized List<ChunkCoordinates> getLoadedFeeders(World world) {
        Set<Long> positions = LOADED_FEEDERS.get(world);
        if (positions == null || positions.isEmpty()) return Collections.emptyList();
        List<ChunkCoordinates> result = new ArrayList<>(positions.size());
        for (long position : positions) result.add(unpackPosition(position));
        return result;
    }

    static void forget(World world, int x, int y, int z) {
        unregister(world, x, y, z);
    }

    private static synchronized void register(World world, int x, int y, int z) {
        if (world == null) return;
        LOADED_FEEDERS.computeIfAbsent(world, ignored -> new HashSet<>())
            .add(packPosition(x, y, z));
    }

    private static synchronized void unregister(World world, int x, int y, int z) {
        if (world == null) return;
        Set<Long> positions = LOADED_FEEDERS.get(world);
        if (positions == null) return;
        positions.remove(packPosition(x, y, z));
        if (positions.isEmpty()) LOADED_FEEDERS.remove(world);
    }

    static long packPosition(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | y & 0xFFFL;
    }

    static ChunkCoordinates unpackPosition(long position) {
        int x = (int) (position >> 38);
        int y = (int) (position & 0xFFFL);
        int z = (int) (position << 26 >> 38);
        return new ChunkCoordinates(x, y, z);
    }
}
