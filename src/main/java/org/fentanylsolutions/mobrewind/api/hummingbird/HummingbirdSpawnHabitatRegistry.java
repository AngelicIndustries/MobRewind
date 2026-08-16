package org.fentanylsolutions.mobrewind.api.hummingbird;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;

/** Addon-facing substrate classification used by natural Hummingbird spawning. */
public final class HummingbirdSpawnHabitatRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(IBlockAccess world, int x, int y, int z, Block block, int metadata);
    }

    private static final List<Matcher> HABITATS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(block(Blocks.grass));
        register((world, x, y, z, block, metadata) -> block.isLeaves(world, x, y, z));
        register((world, x, y, z, block, metadata) -> block.isWood(world, x, y, z));
    }

    public static Matcher block(Block block) {
        Objects.requireNonNull(block, "block");
        return (world, x, y, z, candidate, metadata) -> candidate == block;
    }

    public static void register(Matcher matcher) {
        HABITATS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static boolean isHabitat(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        for (Matcher matcher : HABITATS) {
            if (matcher.matches(world, x, y, z, block, metadata)) return true;
        }
        return false;
    }

    private HummingbirdSpawnHabitatRegistry() {}
}
