package org.fentanylsolutions.mobrewind.api.gorilla;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Addon-facing block classification for Gorilla foraging. */
public final class GorillaBreakableRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(Block block, int metadata);
    }

    private static final List<Matcher> BREAKABLES = new CopyOnWriteArrayList<>();
    private static final List<Matcher> BANANA_DROPPERS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        registerBreakable(block(Blocks.leaves));
        registerBreakable(block(Blocks.leaves2));
        registerBananaDropBlock((block, metadata) -> block == Blocks.leaves && (metadata & 3) == 3);
    }

    public static void registerBreakable(Matcher matcher) {
        BREAKABLES.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerBananaDropBlock(Matcher matcher) {
        BANANA_DROPPERS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static Matcher block(Block block) {
        Objects.requireNonNull(block, "block");
        return (candidate, metadata) -> candidate == block;
    }

    public static boolean isBreakable(Block block, int metadata) {
        return matches(BREAKABLES, block, metadata);
    }

    public static boolean dropsBananas(Block block, int metadata) {
        return matches(BANANA_DROPPERS, block, metadata);
    }

    private static boolean matches(List<Matcher> matchers, Block block, int metadata) {
        if (block == null) return false;
        for (Matcher matcher : matchers) {
            if (matcher.matches(block, metadata)) return true;
        }
        return false;
    }

    private GorillaBreakableRegistry() {}
}
