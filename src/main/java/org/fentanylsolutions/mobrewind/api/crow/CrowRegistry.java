package org.fentanylsolutions.mobrewind.api.crow;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

/** Exact vanilla identities and opt-in modern tag providers. No arbitrary surrogate items/animals. */
public final class CrowRegistry {

    public interface BlockRule {

        boolean matches(World world, int x, int y, int z);
    }

    public interface Crop extends BlockRule {

        /** New metadata after one peck; -1 destroys with normal protected drops. */
        int peckMetadata(World world, int x, int y, int z);
    }

    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>(),
        SEEDS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> FEARED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityPlayer>> DISMOUNT = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<BlockRule> HOMES = new CopyOnWriteArrayList<>(), PUMPKINS = new CopyOnWriteArrayList<>();
    private static final List<Crop> CROPS = new CopyOnWriteArrayList<>();
    private static final Crop VANILLA_CROP = new Crop() {

        public boolean matches(World w, int x, int y, int z) {
            net.minecraft.block.Block b = w.getBlock(x, y, z);
            return b == Blocks.wheat || b == Blocks.carrots || b == Blocks.potatoes;
        }

        public int peckMetadata(World w, int x, int y, int z) {
            return w.getBlockMetadata(x, y, z) - 1;
        }
    };

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerPumpkinSeeds(Predicate<ItemStack> p) {
        SEEDS.add(Objects.requireNonNull(p));
    }

    public static void registerFearedAnimal(Predicate<EntityLivingBase> p) {
        FEARED.add(Objects.requireNonNull(p));
    }

    public static void registerDismountCondition(Predicate<EntityPlayer> p) {
        DISMOUNT.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerHome(BlockRule p) {
        HOMES.add(Objects.requireNonNull(p));
    }

    public static void registerPumpkin(BlockRule p) {
        PUMPKINS.add(Objects.requireNonNull(p));
    }

    public static void registerCrop(Crop p) {
        CROPS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    public static boolean seeds(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.pumpkin_seeds || any(SEEDS, s));
    }

    public static boolean food(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() instanceof ItemFood || seeds(s)
                || s.getItem() == Items.wheat_seeds
                || s.getItem() == Items.melon_seeds
                || s.getItem() == Items.egg
                || s.getItem() == Items.sugar
                || any(FOOD, s));
    }

    public static boolean feared(EntityLivingBase e) {
        return e != null && e.isEntityAlive()
            && (e instanceof EntityPlayer ? !((EntityPlayer) e).capabilities.isCreativeMode : any(FEARED, e));
    }

    public static boolean dismount(EntityPlayer p) {
        return any(DISMOUNT, p);
    }

    public static boolean home(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) == Blocks.hay_block) return true;
        for (BlockRule p : HOMES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static boolean pumpkin(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) == Blocks.pumpkin || w.getBlock(x, y, z) == Blocks.lit_pumpkin) return true;
        for (BlockRule p : PUMPKINS) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static Crop crop(World w, int x, int y, int z) {
        for (Crop p : CROPS) if (p.matches(w, x, y, z)) return p;
        return VANILLA_CROP.matches(w, x, y, z) ? VANILLA_CROP : null;
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && (any(HABITATS, b) || !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.FOREST)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.CONIFEROUS)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.PLAINS)
                    && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SAVANNA)));
    }

    private CrowRegistry() {}
}
