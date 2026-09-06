package org.fentanylsolutions.mobrewind.api.rattlesnake;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Exact legacy defaults and addon hooks for Rattlesnake food, prey, and spawning. */
public final class RattlesnakeRegistry {

    private static final List<Predicate<ItemStack>> FOODS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> SUBSTRATES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final Set<String> NAMED_HABITATS = new HashSet<>(
        Arrays.asList(
            "ancient sands",
            "desert canyon",
            "desert oasis",
            "desert spires",
            "red oasis",
            "sandstone valley",
            "warped mesa",
            "white mesa"));

    public static void registerFood(Predicate<ItemStack> matcher) {
        FOODS.add(Objects.requireNonNull(matcher));
    }

    public static void registerPrey(Predicate<EntityLivingBase> matcher) {
        PREY.add(Objects.requireNonNull(matcher));
    }

    public static void registerSubstrate(Predicate<Block> matcher) {
        SUBSTRATES.add(Objects.requireNonNull(matcher));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> matcher) {
        HABITATS.add(Objects.requireNonNull(matcher));
    }

    public static boolean isFood(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return false;
        // Legacy ItemFood's meat flag is the equivalent used by wolves, including Rotten Flesh and optional meats.
        if (stack.getItem() instanceof ItemFood && ((ItemFood) stack.getItem()).isWolfsFavoriteMeat()) return true;
        for (Predicate<ItemStack> matcher : FOODS) if (matcher.test(stack)) return true;
        return false;
    }

    public static boolean isPrey(EntityLivingBase entity) {
        if (entity == null || !entity.isEntityAlive()) return false;
        String name = EntityList.getEntityString(entity);
        if ("etfuturum.rabbit".equals(name) || "Rabbit".equals(name) || "mobrewind.jerboa".equals(name)) return true;
        for (Predicate<EntityLivingBase> matcher : PREY) if (matcher.test(entity)) return true;
        return false;
    }

    public static boolean isSubstrate(Block block) {
        if (block == null) return false;
        if (block == Blocks.stone || block == Blocks.dirt
            || block == Blocks.grass
            || block == Blocks.mycelium
            || block == Blocks.sand
            || block == Blocks.gravel
            || block == Blocks.hardened_clay
            || block == Blocks.stained_hardened_clay) return true;
        String name = (String) Block.blockRegistry.getNameForObject(block);
        if ("etfuturum:mud".equals(name) || "etfuturum:stone".equals(name) || "etfuturum:deepslate".equals(name))
            return true;
        for (Predicate<Block> matcher : SUBSTRATES) if (matcher.test(block)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        if (biome == null) return false;
        for (Predicate<BiomeGenBase> matcher : HABITATS) if (matcher.test(biome)) return true;
        if (BiomeDictionary.isBiomeOfType(biome, Type.NETHER) || BiomeDictionary.isBiomeOfType(biome, Type.END))
            return false;
        return BiomeDictionary.isBiomeOfType(biome, Type.MESA)
            || BiomeDictionary.isBiomeOfType(biome, Type.DRY) && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)
            || biome.biomeName != null && NAMED_HABITATS.contains(
                biome.biomeName.toLowerCase(Locale.ROOT)
                    .replace('_', ' '));
    }

    private RattlesnakeRegistry() {}
}
