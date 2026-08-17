package org.fentanylsolutions.mobrewind.api.orca;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.oredict.OreDictionary;

/** Blocks an Orca may destroy while swimming through them. */
public final class OrcaBreakableRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(IBlockAccess world, int x, int y, int z, Block block, int metadata);
    }

    private static final List<Matcher> BREAKABLES = new CopyOnWriteArrayList<>();
    private static final List<Matcher> ICE_REPLACEMENTS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        registerIce(block(Blocks.ice));
        register(block(Blocks.waterlily));
    }

    public static void register(Matcher matcher) {
        BREAKABLES.add(Objects.requireNonNull(matcher, "matcher"));
    }

    /** Registers an ice-like breakable that becomes source water rather than dropping. */
    public static void registerIce(Matcher matcher) {
        matcher = Objects.requireNonNull(matcher, "matcher");
        ICE_REPLACEMENTS.add(matcher);
        BREAKABLES.add(matcher);
    }

    public static Matcher block(Block block) {
        return block(block, OreDictionary.WILDCARD_VALUE);
    }

    public static Matcher block(Block block, int metadata) {
        Objects.requireNonNull(block, "block");
        return (world, x, y, z, candidate, candidateMetadata) -> candidate == block
            && (metadata == OreDictionary.WILDCARD_VALUE || metadata == candidateMetadata);
    }

    public static boolean isBreakable(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        for (Matcher matcher : BREAKABLES) if (matcher.matches(world, x, y, z, block, metadata)) return true;
        return false;
    }

    public static boolean isIceReplacement(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        for (Matcher matcher : ICE_REPLACEMENTS) if (matcher.matches(world, x, y, z, block, metadata)) return true;
        return false;
    }

    private OrcaBreakableRegistry() {}
}
