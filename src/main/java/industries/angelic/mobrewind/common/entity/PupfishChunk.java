/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.io.File;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.RegionFileCache;

import cpw.mods.fml.common.IWorldGenerator;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' pupfish chunk: the one chunk in the Overworld where Devils Hole pupfish live, a random one within
 * {@link MobConfig#pupfishChunkSpawnDistance} blocks of the origin, chosen from the world seed the first time it is
 * needed. Alex's Mobs picks a chunk over a deep aquifer, which 1.7.10 lacks; this one picks a chunk not yet
 * generated and, when it generates, hollows out a moss-lined cave pool with a few pupfish in it.
 */
public final class PupfishChunk extends WorldSavedData implements IWorldGenerator {

    private static final String KEY = "mobrewind_pupfish_chunk";

    private boolean chosen, none;
    private int chunkX, chunkZ;

    public PupfishChunk(String key) {
        super(key);
    }

    /** The world generator that hollows out the pool. */
    public PupfishChunk() {
        this(KEY);
    }

    private static PupfishChunk data(World world) {
        PupfishChunk data = (PupfishChunk) world.loadItemData(PupfishChunk.class, KEY);
        if (data == null) {
            data = new PupfishChunk(KEY);
            world.setItemData(KEY, data);
        }
        return data;
    }

    /** The pupfish chunk, or null off the Overworld, on clients, unrestricted or when none could be chosen. */
    public static ChunkCoordIntPair of(World world) {
        if (world.isRemote || world.provider.dimensionId != 0 || !MobConfig.restrictPupfishSpawns) return null;
        PupfishChunk data = data(world);
        if (!data.chosen) data.choose(world);
        return data.none ? null : new ChunkCoordIntPair(data.chunkX, data.chunkZ);
    }

    public static boolean contains(World world, int x, int z) {
        ChunkCoordIntPair chunk = of(world);
        return chunk != null && x >> 4 == chunk.chunkXPos && z >> 4 == chunk.chunkZPos;
    }

    /** Sets the pupfish chunk, for tests and commands. */
    public static void set(World world, int chunkX, int chunkZ) {
        PupfishChunk data = data(world);
        data.chosen = true;
        data.none = false;
        data.chunkX = chunkX;
        data.chunkZ = chunkZ;
        data.markDirty();
    }

    private void choose(World world) {
        Random random = new Random(world.getSeed());
        int range = Math.max(16, MobConfig.pupfishChunkSpawnDistance);
        for (int tries = 0; tries < 64 && !chosen; tries++) {
            int x = (random.nextInt(range * 2) - range) >> 4, z = (random.nextInt(range * 2) - range) >> 4;
            if (generated(world, x, z)) continue;
            chunkX = x;
            chunkZ = z;
            chosen = true;
        }
        if (chosen) MobRewind.LOG.info("Pupfish chunk at {} ~ {}", chunkX << 4, chunkZ << 4);
        else MobRewind.LOG.info("Found no ungenerated chunk for pupfish; no pupfish will spawn in this world");
        none = !chosen;
        chosen = true;
        markDirty();
    }

    /** Whether the chunk is loaded or saved, without loading it or making a region file. */
    private static boolean generated(World world, int x, int z) {
        IChunkProvider provider = world.getChunkProvider();
        if (provider.chunkExists(x, z)) return true;
        File dir = world.getSaveHandler()
            .getWorldDirectory();
        if (dir == null || !new File(dir, "region/r." + (x >> 5) + "." + (z >> 5) + ".mca").exists()) return false;
        return RegionFileCache.createOrLoadRegionFile(dir, x, z)
            .chunkExists(x & 31, z & 31);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        ChunkCoordIntPair chunk = of(world);
        if (chunk == null || chunk.chunkXPos != chunkX || chunk.chunkZPos != chunkZ) return;
        int x = (chunkX << 4) + 8, z = (chunkZ << 4) + 8;
        int top = Math.min(SpawnTerrain.seaLevel(world) - 13, world.getHeightValue(x, z) - 12);
        if (top < 12) return;
        hollow(world, random, x, top, z);
    }

    /**
     * A cave pool under a rock roof: an oval hollow about ten blocks across, water in its lower half, moss in its walls
     * and floor, and five pupfish. Bedrock and liquids stay; it never reaches outside its chunk.
     */
    public static void hollow(World world, Random random, int x, int y, int z) {
        for (int dx = -6; dx <= 6; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -6; dz <= 6; dz++) {
            double d = dx * dx / 25.0 + dy * dy / 9.0 + dz * dz / 25.0;
            int bx = x + dx, by = y + dy, bz = z + dz;
            Block block = world.getBlock(bx, by, bz);
            if (block == Blocks.bedrock || block.getMaterial()
                .isLiquid()) continue;
            if (d < 1) world.setBlock(bx, by, bz, dy < 0 ? Blocks.water : Blocks.air, 0, 2);
            else if (d < 1.5 && block.getMaterial() == Material.rock && random.nextInt(dy < 0 ? 2 : 4) == 0)
                world.setBlock(bx, by, bz, Blocks.mossy_cobblestone, 0, 2);
        }
        for (int i = 0; i < 5; i++) {
            EntityDevilsHolePupfish pupfish = new EntityDevilsHolePupfish(world);
            pupfish.setLocationAndAngles(
                x + random.nextInt(5) - 2 + .5,
                y - 2,
                z + random.nextInt(5) - 2 + .5,
                random.nextFloat() * 360,
                0);
            pupfish.onSpawnWithEgg(null);
            // Generated far from players, it would despawn at once.
            pupfish.func_110163_bv();
            world.spawnEntityInWorld(pupfish);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        chosen = tag.getBoolean("Chosen");
        none = tag.getBoolean("None");
        chunkX = tag.getInteger("ChunkX");
        chunkZ = tag.getInteger("ChunkZ");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setBoolean("Chosen", chosen);
        tag.setBoolean("None", none);
        tag.setInteger("ChunkX", chunkX);
        tag.setInteger("ChunkZ", chunkZ);
    }
}
