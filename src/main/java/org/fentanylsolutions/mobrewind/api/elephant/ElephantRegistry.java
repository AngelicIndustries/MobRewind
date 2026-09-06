package org.fentanylsolutions.mobrewind.api.elephant;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact modern identities supplied by optional integrations, never name-based animal surrogates. */
public final class ElephantRegistry {

    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>(),
        BLOSSOM = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Entity>> BEES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITAT = new CopyOnWriteArrayList<>();
    private static final List<BlockFood> BLOCKS = new CopyOnWriteArrayList<>();

    public interface BlockFood {

        boolean matches(World world, int x, int y, int z);

        ItemStack picked(World world, int x, int y, int z);
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerBlossom(Predicate<ItemStack> p) {
        BLOSSOM.add(Objects.requireNonNull(p));
    }

    public static void registerBee(Predicate<Entity> p) {
        BEES.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITAT.add(Objects.requireNonNull(p));
    }

    public static void registerFoodBlock(BlockFood p) {
        BLOCKS.add(Objects.requireNonNull(p));
    }

    private static boolean matches(ItemStack s, List<Predicate<ItemStack>> predicates) {
        if (s == null || s.stackSize <= 0) return false;
        for (Predicate<ItemStack> p : predicates) if (p.test(s)) return true;
        return false;
    }

    public static boolean isBlossom(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.ACACIA_BLOSSOM || matches(s, BLOSSOM));
    }

    public static boolean isFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        Item i = s.getItem();
        if (isBlossom(s) || i == ModItems.BANANA
            || i == Items.reeds
            || i == Items.apple
            || i == Items.potato
            || i == Items.carrot
            || i == Items.golden_carrot
            || i == Items.baked_potato
            || i == Items.melon
            || i == Item.getItemFromBlock(Blocks.hay_block)
            || Block.getBlockFromItem(i) instanceof BlockLeavesBase
            || i == Item.getItemFromBlock(Blocks.sapling)
            || matches(s, FOOD)) return true;
        for (int id : OreDictionary.getOreIDs(s)) {
            String name = OreDictionary.getOreName(id);
            if (name.equals("treeLeaves") || name.equals("treeSapling")) return true;
        }
        return false;
    }

    public static boolean isBee(Entity e) {
        for (Predicate<Entity> p : BEES) if (p.test(e)) return true;
        return false;
    }

    public static boolean isAcacia(World w, int x, int y, int z) {
        return w.getBlock(x, y, z) == Blocks.leaves2 && (w.getBlockMetadata(x, y, z) & 3) == 0;
    }

    public static ItemStack forageDrop(World w, int x, int y, int z) {
        for (BlockFood p : BLOCKS) if (p.matches(w, x, y, z)) return p.picked(w, x, y, z);
        Block block = w.getBlock(x, y, z);
        if (block instanceof BlockLeavesBase || block == Blocks.hay_block || block == Blocks.melon_block)
            return new ItemStack(block, 1, block instanceof BlockLeavesBase ? w.getBlockMetadata(x, y, z) & 3 : 0);
        return null;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        for (Predicate<BiomeGenBase> p : HABITAT) if (p.test(b)) return true;
        return BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SAVANNA)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END);
    }

    private ElephantRegistry() {}
}
