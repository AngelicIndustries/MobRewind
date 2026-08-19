package org.fentanylsolutions.mobrewind.api.gorilla;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Addon-facing substrate classification for natural Gorilla spawning. */
public final class GorillaSpawnHabitatRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(Block block, int metadata);
    }

    private static final List<Matcher> SUBSTRATES = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(block(Blocks.leaves));
        register(block(Blocks.leaves2));
        register(block(Blocks.log));
        register(block(Blocks.log2));
        register(block(Blocks.grass));
    }

    public static void register(Matcher matcher) {
        SUBSTRATES.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static Matcher block(Block block) {
        Objects.requireNonNull(block, "block");
        return (candidate, metadata) -> candidate == block;
    }

    public static boolean isSubstrate(Block block, int metadata) {
        if (block == null) return false;
        for (Matcher matcher : SUBSTRATES) {
            if (matcher.matches(block, metadata)) return true;
        }
        return false;
    }

    private GorillaSpawnHabitatRegistry() {}
}
