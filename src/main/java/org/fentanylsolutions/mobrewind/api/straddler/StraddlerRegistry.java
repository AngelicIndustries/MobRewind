package org.fentanylsolutions.mobrewind.api.straddler;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;

/** Exact basalt-delta, Nether base stone and missing material/entity providers. */
public final class StraddlerRegistry {

    public interface BlockMatcher {

        boolean matches(Block block, int metadata);
    }

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<BlockMatcher> BASES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> STRIDERS = new CopyOnWriteArrayList<>();
    private static Supplier<ItemStack> basalt;

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerBase(BlockMatcher p) {
        BASES.add(Objects.requireNonNull(p));
    }

    public static void registerGrowable(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerStrider(Predicate<EntityLivingBase> p) {
        STRIDERS.add(Objects.requireNonNull(p));
    }

    public static void registerBasaltDrop(Supplier<ItemStack> p) {
        basalt = Objects.requireNonNull(p);
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b != null) for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean base(Block b, int m) {
        if (b == Blocks.netherrack) return true;
        for (BlockMatcher p : BASES) if (p.matches(b, m)) return true;
        return false;
    }

    public static boolean growable(ItemStack s) {
        if (s != null && s.stackSize > 0) for (Predicate<ItemStack> p : FOOD) if (p.test(s)) return true;
        return false;
    }

    public static boolean strider(EntityLivingBase e) {
        for (Predicate<EntityLivingBase> p : STRIDERS) if (p.test(e)) return true;
        return false;
    }

    public static ItemStack basaltDrop() {
        ItemStack s = basalt == null ? null : basalt.get();
        return s == null ? null : s.copy();
    }

    private StraddlerRegistry() {}
}
