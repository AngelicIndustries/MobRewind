package org.fentanylsolutions.mobrewind.api.leafcutter;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact native identities plus explicit optional providers, never class-name or translated-name guesses. */
public final class LeafcutterRegistry {

    public interface BlockTest {

        boolean matches(World w, int x, int y, int z);
    }

    private static final List<BlockTest> LEAVES = new CopyOnWriteArrayList<>(), SOIL = new CopyOnWriteArrayList<>(),
        LIGHT = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Entity>> ANTEATERS = new CopyOnWriteArrayList<>(),
        STOMP_IMMUNE = new CopyOnWriteArrayList<>();

    public static void registerLeaves(BlockTest p) {
        LEAVES.add(Objects.requireNonNull(p));
    }

    public static void registerSoil(BlockTest p) {
        SOIL.add(Objects.requireNonNull(p));
    }

    public static void registerShroomlight(BlockTest p) {
        LIGHT.add(Objects.requireNonNull(p));
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerAnteater(Predicate<Entity> p) {
        ANTEATERS.add(Objects.requireNonNull(p));
    }

    public static void registerStompImmune(Predicate<Entity> p) {
        STOMP_IMMUNE.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> tests, T value) {
        for (Predicate<T> p : tests) if (p.test(value)) return true;
        return false;
    }

    private static boolean any(List<BlockTest> tests, World w, int x, int y, int z) {
        for (BlockTest p : tests) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static boolean food(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.GONGYLIDIA || any(FOOD, s));
    }

    public static boolean leaves(World w, int x, int y, int z) {
        return w != null && w.blockExists(x, y, z)
            && (w.getBlock(x, y, z)
                .isLeaves(w, x, y, z) || any(LEAVES, w, x, y, z));
    }

    public static boolean soil(World w, int x, int y, int z) {
        if (w == null || !w.blockExists(x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        return b == Blocks.dirt || b == Blocks.grass
            || b == Blocks.mycelium
            || b == Blocks.stone
            || b == Blocks.sand
            || b == Blocks.gravel
            || b == Blocks.hardened_clay
            || b == Blocks.stained_hardened_clay
            || any(SOIL, w, x, y, z);
    }

    public static boolean shroomlight(World w, int x, int y, int z) {
        return w != null && w.blockExists(x, y, z) && any(LIGHT, w, x, y, z);
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && (b == BiomeGenBase.jungle || b == BiomeGenBase.jungleHills
            || b == BiomeGenBase.jungleEdge
            || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.JUNGLE)
            || any(HABITATS, b));
    }

    public static boolean anteater(Entity e) {
        return e != null && any(ANTEATERS, e);
    }

    public static boolean stompImmune(Entity e) {
        return e != null && any(STOMP_IMMUNE, e);
    }

    public static boolean permit(LeafcutterActionEvent.Kind kind, World w, Entity actor, Entity subject, int x, int y,
        int z, ItemStack offering) {
        return w != null && !w.isRemote
            && !MinecraftForge.EVENT_BUS.post(new LeafcutterActionEvent(kind, w, actor, subject, x, y, z, offering));
    }

    private LeafcutterRegistry() {}
}
