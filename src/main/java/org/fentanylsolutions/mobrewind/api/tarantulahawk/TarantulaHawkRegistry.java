package org.fentanylsolutions.mobrewind.api.tarantulahawk;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockSand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;

/** Source identities with explicit extension points, never every arthropod or every warm biome. */
public final class TarantulaHawkRegistry {

    private static final List<Predicate<ItemStack>> FLOWERS = new CopyOnWriteArrayList<>(),
        TAME = new CopyOnWriteArrayList<>(), BREED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> SAND = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();

    public static void registerFlower(Predicate<ItemStack> p) {
        FLOWERS.add(Objects.requireNonNull(p));
    }

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerSand(Predicate<Block> p) {
        SAND.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T v) {
        for (Predicate<T> p : ps) if (p.test(v)) return true;
        return false;
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.stackSize > 0;
    }

    public static boolean tame(ItemStack s) {
        return valid(s) && (s.getItem() == Items.spider_eye || any(TAME, s));
    }

    public static boolean breed(ItemStack s) {
        return valid(s) && (s.getItem() == Items.fermented_spider_eye || any(BREED, s));
    }

    public static boolean flower(ItemStack s) {
        if (!valid(s)) return false;
        Block b = Block.getBlockFromItem(s.getItem());
        int meta = s.getItemDamage();
        return b instanceof BlockFlower
            || s.getItem() == Item.getItemFromBlock(Blocks.double_plant)
                && (meta == 0 || meta == 1 || meta == 4 || meta == 5)
            || any(FLOWERS, s);
    }

    public static boolean sand(Block b) {
        return b instanceof BlockSand || any(SAND, b);
    }

    public static boolean prey(EntityLivingBase e) {
        return e != null && e.isEntityAlive() && (e instanceof EntitySpider || any(PREY, e));
    }

    public static boolean nether(BiomeGenBase b) {
        return b != null && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER);
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null
            && (any(HABITATS, b) || !nether(b) && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.MESA)
                && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.HOT)
                && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.DRY)
                && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SANDY));
    }

    public static boolean permit(TarantulaHawkActionEvent.Kind kind, EntityTarantulaHawk a, Entity e, ItemStack s) {
        return !MinecraftForge.EVENT_BUS.post(new TarantulaHawkActionEvent(kind, a, e, s));
    }

    private TarantulaHawkRegistry() {}
}
