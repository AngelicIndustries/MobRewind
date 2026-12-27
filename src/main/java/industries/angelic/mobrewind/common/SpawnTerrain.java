package industries.angelic.mobrewind.common;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import industries.angelic.biomic.api.BiomicBiomeApi;

public final class SpawnTerrain {

    private static final boolean BIOMIC = Loader.isModLoaded("biomic")
        && SpawnTerrain.class.getResource("/industries/angelic/biomic/api/BiomicBiomeApi.class") != null;

    private SpawnTerrain() {}

    public static int seaLevel(World world) {
        int horizon = (int) world.provider.getHorizon();
        return horizon > 0 ? horizon : 63;
    }

    public static BiomeGenBase biome(Entity mob) {
        return biome(
            mob.worldObj,
            MathHelper.floor_double(mob.posX),
            MathHelper.floor_double(mob.boundingBox.minY),
            MathHelper.floor_double(mob.posZ));
    }

    public static BiomeGenBase biome(World world, int x, int y, int z) {
        return BIOMIC ? vertical(world, x, y, z) : world.getBiomeGenForCoords(x, z);
    }

    @Optional.Method(modid = "biomic")
    private static BiomeGenBase vertical(World world, int x, int y, int z) {
        return BiomicBiomeApi.getBiome(world, x, y, z);
    }

    // Count the occupied water block. Stop once the depth test is decided.
    public static int waterDepth(World world, int x, int y, int z, int limit) {
        int depth = 0;
        while (depth < limit && y + depth < world.getHeight()
            && world.getBlock(x, y + depth, z)
                .getMaterial() == Material.water)
            depth++;
        return depth;
    }

    public static boolean upperWater(World world, int x, int y, int z) {
        int depth = waterDepth(world, x, y, z, 18);
        return depth > 0 && depth <= 17;
    }

    // Ignore trees and stop at a section of open air. A distant sky island is not a cave roof.
    public static boolean covered(World world, int x, int y, int z, int depth) {
        int top = world.getHeightValue(x, z);
        if (top - y < depth) return false;
        Chunk chunk = world.getChunkFromBlockCoords(x, z);
        int ground = y;
        for (int by = y; by < top && by < ground + 16; by++) {
            Block block = chunk.getBlock(x & 15, by, z & 15);
            if (!block.getMaterial()
                .blocksMovement() || block.isLeaves(world, x, by, z) || block.isWood(world, x, by, z)) continue;
            ground = by + 1;
            if (ground - y >= depth) return true;
        }
        return false;
    }
}
