package org.fentanylsolutions.mobrewind.api.crocodile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing substrate registry shared by Crocodile spawning and egg laying/hatching. */
public final class CrocodileHabitatRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(IBlockAccess world, int x, int y, int z, Block block, int metadata);
    }

    private static final List<Matcher> HABITATS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(block(Blocks.stone));
        register(block(Blocks.dirt));
        register(block(Blocks.grass));
        register(block(Blocks.mycelium));
        register(block(Blocks.sand));
        register(block(Blocks.gravel));
        register(block(Blocks.hardened_clay));
        register(block(Blocks.stained_hardened_clay));
    }

    public static Matcher block(Block block) {
        return block(block, OreDictionary.WILDCARD_VALUE);
    }

    public static Matcher block(Block block, int metadata) {
        Objects.requireNonNull(block, "block");
        return (world, x, y, z, candidate, candidateMetadata) -> candidate == block
            && (metadata == OreDictionary.WILDCARD_VALUE || metadata == candidateMetadata);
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

    private CrocodileHabitatRegistry() {}
}
