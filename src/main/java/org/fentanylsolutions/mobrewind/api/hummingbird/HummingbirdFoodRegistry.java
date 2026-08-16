package org.fentanylsolutions.mobrewind.api.hummingbird;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing breeding-flower and feeder-sweetener classification for Hummingbirds. */
public final class HummingbirdFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> BREEDING_FOODS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> FEEDER_SWEETENERS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        registerBreedingFood(block(Blocks.yellow_flower));
        registerBreedingFood(block(Blocks.red_flower));
        registerBreedingFood(block(Blocks.double_plant, 0));
        registerBreedingFood(block(Blocks.double_plant, 1));
        registerBreedingFood(block(Blocks.double_plant, 4));
        registerBreedingFood(block(Blocks.double_plant, 5));
        registerFeederSweetener(item(Items.sugar));
    }

    public static void registerBreedingFood(Matcher matcher) {
        BREEDING_FOODS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerFeederSweetener(Matcher matcher) {
        FEEDER_SWEETENERS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static Matcher item(Item item) {
        return item(item, OreDictionary.WILDCARD_VALUE);
    }

    public static Matcher item(Item item, int metadata) {
        Objects.requireNonNull(item, "item");
        return stack -> stack != null && stack.getItem() == item
            && (metadata == OreDictionary.WILDCARD_VALUE || stack.getItemDamage() == metadata);
    }

    public static Matcher block(Block block) {
        return block(block, OreDictionary.WILDCARD_VALUE);
    }

    public static Matcher block(Block block, int metadata) {
        return item(Item.getItemFromBlock(Objects.requireNonNull(block, "block")), metadata);
    }

    public static boolean isBreedingFood(ItemStack stack) {
        return matches(BREEDING_FOODS, stack);
    }

    public static boolean isFeederSweetener(ItemStack stack) {
        return matches(FEEDER_SWEETENERS, stack);
    }

    private static boolean matches(List<Matcher> matchers, ItemStack stack) {
        if (stack == null) return false;
        for (Matcher matcher : matchers) {
            if (matcher.matches(stack)) return true;
        }
        return false;
    }

    private HummingbirdFoodRegistry() {}
}
