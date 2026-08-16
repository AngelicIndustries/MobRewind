package org.fentanylsolutions.mobrewind.api.hummingbird;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockStem;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;

/** Addon-facing flower and crop classification used by Hummingbird pollination. */
public final class HummingbirdPollinationRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(IBlockAccess world, int x, int y, int z, Block block, int metadata);
    }

    private static final List<Matcher> TARGETS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(block(Blocks.yellow_flower));
        register(block(Blocks.red_flower));
        register(HummingbirdPollinationRegistry::isFloweringDoublePlant);
        register((world, x, y, z, block, metadata) -> block instanceof BlockCrops || block instanceof BlockStem);
    }

    public static Matcher block(Block block) {
        Objects.requireNonNull(block, "block");
        return (world, x, y, z, candidate, metadata) -> candidate == block;
    }

    public static void register(Matcher matcher) {
        TARGETS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static boolean isTarget(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        for (Matcher matcher : TARGETS) {
            if (matcher.matches(world, x, y, z, block, metadata)) return true;
        }
        return false;
    }

    private static boolean isFloweringDoublePlant(IBlockAccess world, int x, int y, int z, Block block, int metadata) {
        if (block != Blocks.double_plant) return false;
        int lowerMetadata = metadata;
        if ((metadata & 8) != 0 && y > 0 && world.getBlock(x, y - 1, z) == Blocks.double_plant)
            lowerMetadata = world.getBlockMetadata(x, y - 1, z);
        int variant = lowerMetadata & 7;
        return variant == 0 || variant == 1 || variant == 4 || variant == 5;
    }

    private HummingbirdPollinationRegistry() {}
}
