package org.fentanylsolutions.mobrewind.api.warpedmosco;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.BiomeGenBase;

/** Exact optional providers. Upstream's default natural-spawn biome list is empty. */
public final class WarpedMoscoRegistry {

    public interface BlockMatcher {

        boolean matches(Block block, int metadata);
    }

    private static final List<BlockMatcher> BLOCKS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> TRIGGERS = new CopyOnWriteArrayList<>();

    public static void registerBreakable(BlockMatcher matcher) {
        BLOCKS.add(Objects.requireNonNull(matcher));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> matcher) {
        HABITATS.add(Objects.requireNonNull(matcher));
    }

    public static void registerTransformationTrigger(Predicate<EntityLivingBase> matcher) {
        TRIGGERS.add(Objects.requireNonNull(matcher));
    }

    public static boolean breakable(Block b, int meta) {
        if (b == Blocks.leaves || b == Blocks.leaves2) return true;
        for (BlockMatcher m : BLOCKS) if (m.matches(b, meta)) return true;
        return false;
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b != null) for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean triggers(EntityLivingBase victim) {
        for (Predicate<EntityLivingBase> p : TRIGGERS) if (p.test(victim)) return true;
        return false;
    }

    private WarpedMoscoRegistry() {}
}
