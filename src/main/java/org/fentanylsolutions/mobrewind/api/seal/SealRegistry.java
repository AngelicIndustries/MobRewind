package org.fentanylsolutions.mobrewind.api.seal;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact tags/providers for seals. Register during initialization; unavailable rewards are not reweighted. */
public final class SealRegistry {

    private static final List<Predicate<ItemStack>> OFFERINGS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> BREEDING = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final Set<Block> DIGGABLE = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<String, Supplier<ItemStack>> REWARDS = new HashMap<>();
    private static String eatingSound;

    public static void registerOffering(Predicate<ItemStack> matcher) {
        OFFERINGS.add(Objects.requireNonNull(matcher));
    }

    public static void registerBreedable(Predicate<ItemStack> matcher) {
        BREEDING.add(Objects.requireNonNull(matcher));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> matcher) {
        HABITATS.add(Objects.requireNonNull(matcher));
    }

    public static void registerPrey(Predicate<EntityLivingBase> matcher) {
        PREY.add(Objects.requireNonNull(matcher));
    }

    public static void registerDiggable(Block block) {
        DIGGABLE.add(Objects.requireNonNull(block));
    }

    public static void registerReward(String modernKey, Supplier<ItemStack> item) {
        REWARDS.put(Objects.requireNonNull(modernKey), Objects.requireNonNull(item));
    }

    public static ItemStack reward(String key) {
        Supplier<ItemStack> provider = REWARDS.get(key);
        ItemStack stack = provider == null ? null : provider.get();
        return stack == null || stack.stackSize <= 0 ? null : stack.copy();
    }

    public static void registerEatingSound(String resource) {
        eatingSound = Objects.requireNonNull(resource);
    }

    public static String eatingSound() {
        return eatingSound;
    }

    public static boolean isOffering(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return false;
        if (stack.getItem() == Items.fish) return stack.getItemDamage() >= 0 && stack.getItemDamage() <= 3;
        if (stack.getItem() == Items.cooked_fished) return stack.getItemDamage() >= 0 && stack.getItemDamage() <= 1;
        for (Predicate<ItemStack> p : OFFERINGS) if (p.test(stack)) return true;
        return false;
    }

    public static boolean isBreedable(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return false;
        if (stack.getItem() == ModItems.LOBSTER_TAIL || stack.getItem() == ModItems.COOKED_LOBSTER_TAIL) return true;
        for (Predicate<ItemStack> p : BREEDING) if (p.test(stack)) return true;
        return false;
    }

    public static boolean isDiggable(Block b) {
        return b == Blocks.sand || b == Blocks.gravel
            || b == Blocks.grass
            || b == Blocks.dirt
            || b == Blocks.clay
            || DIGGABLE.contains(b);
    }

    public static boolean isDiggable(Block block, int metadata) {
        return isDiggable(block) && (block != Blocks.dirt || metadata == 0);
    }

    public static boolean isPrey(EntityLivingBase entity) {
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(entity)) return true;
        return false;
    }

    public static boolean isArctic(BiomeGenBase biome) {
        return biome != null && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.BEACH)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)
                    && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.COLD));
    }

    private SealRegistry() {}
}
