package org.fentanylsolutions.mobrewind.api.kangaroo;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraft.world.biome.BiomeGenSavanna;

/** Exact source food/biome tags and modern vanilla weapon values. Species-specific extension hooks. */
public final class KangarooRegistry {

    public interface SpawnBase {

        boolean matches(World world, int x, int y, int z);
    }

    public interface PlantFood {

        int nutrition(ItemStack stack);
    }

    public interface Weapon {

        double bonus(ItemStack stack);
    }

    private static final List<Predicate<ItemStack>> TAMING = new CopyOnWriteArrayList<>(),
        BREEDING = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();
    private static final List<PlantFood> PLANTS = new CopyOnWriteArrayList<>();
    private static final List<Weapon> WEAPONS = new CopyOnWriteArrayList<>();

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAMING.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREEDING.add(Objects.requireNonNull(p));
    }

    public static void registerPlantFood(PlantFood p) {
        PLANTS.add(Objects.requireNonNull(p));
    }

    public static void registerWeapon(Weapon p) {
        WEAPONS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(SpawnBase p) {
        BASES.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T v) {
        for (Predicate<T> p : ps) if (p.test(v)) return true;
        return false;
    }

    public static boolean tameFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.carrot || any(TAMING, s));
    }

    public static boolean breedFood(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == Item.getItemFromBlock(Blocks.deadbush)
                || s.getItem() == Item.getItemFromBlock(Blocks.tallgrass) && s.getItemDamage() == 1
                || any(BREEDING, s));
    }

    public static int nutrition(ItemStack s) {
        if (s == null || s.stackSize <= 0) return 0;
        for (PlantFood p : PLANTS) {
            int value = p.nutrition(s);
            if (value > 0) return value;
        }
        return s.getItem() instanceof ItemFood && !((ItemFood) s.getItem()).isWolfsFavoriteMeat()
            ? ((ItemFood) s.getItem()).func_150905_g(s)
            : 0;
    }

    public static double legacyWeaponBonus(ItemStack s) {
        if (s == null || s.stackSize <= 0) return 0;
        double result = 0;
        for (Object o : s.getAttributeModifiers()
            .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()))
            result += ((AttributeModifier) o).getAmount();
        return result;
    }

    public static double weaponBonus(ItemStack s) {
        if (s == null || s.stackSize <= 0) return 0;
        for (Weapon p : WEAPONS) {
            double value = p.bonus(s);
            if (Double.isFinite(value) && value >= 0) return value;
        }
        // Explicit AttributeModifiers NBT owns its values, as it does in modern Minecraft.
        if (s.hasTagCompound() && s.getTagCompound()
            .hasKey("AttributeModifiers")) return legacyWeaponBonus(s);
        Item i = s.getItem();
        if (i == Items.wooden_sword || i == Items.golden_sword) return 3;
        if (i == Items.stone_sword) return 4;
        if (i == Items.iron_sword) return 5;
        if (i == Items.diamond_sword) return 6;
        if (i == Items.wooden_axe || i == Items.golden_axe) return 6;
        if (i == Items.stone_axe || i == Items.iron_axe || i == Items.diamond_axe) return 8;
        if (i == Items.wooden_pickaxe || i == Items.golden_pickaxe) return 1;
        if (i == Items.stone_pickaxe) return 2;
        if (i == Items.iron_pickaxe) return 3;
        if (i == Items.diamond_pickaxe) return 4;
        if (i == Items.wooden_shovel || i == Items.golden_shovel) return 1.5;
        if (i == Items.stone_shovel) return 2.5;
        if (i == Items.iron_shovel) return 3.5;
        if (i == Items.diamond_shovel) return 4.5;
        return legacyWeaponBonus(s);
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b == null) return false;
        if (any(HABITATS, b) || b == BiomeGenBase.savanna
            || b == BiomeGenBase.savannaPlateau
            || b == BiomeGenBase.mesa
            || b == BiomeGenBase.mesaPlateau
            || b == BiomeGenBase.mesaPlateau_F
            || b.getClass() == BiomeGenMesa.class
            || b.getClass() == BiomeGenSavanna.class) return true;
        return b instanceof net.minecraft.world.biome.BiomeGenMutated
            && (b.getBiomeClass() == BiomeGenMesa.class || b.getBiomeClass() == BiomeGenSavanna.class);
    }

    public static boolean spawnBase(World w, int x, int y, int z) {
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        if (b == Blocks.stone || b == Blocks.dirt
            || b == Blocks.grass
            || b == Blocks.mycelium
            || b == Blocks.sand
            || b == Blocks.gravel
            || b == Blocks.hardened_clay
            || b == Blocks.stained_hardened_clay) return true;
        for (SpawnBase p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private KangarooRegistry() {}
}
