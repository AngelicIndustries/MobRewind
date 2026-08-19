package org.fentanylsolutions.mobrewind.api.gorilla;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Addon-facing food classification used by Gorilla item seeking, taming, healing, and breeding. */
public final class GorillaFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> FOODSTUFFS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> TAMING_FOODS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> BREEDING_FOODS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;

        Matcher bananas = stack -> item(ModItems.BANANA).matches(stack) || matchesOre(stack, "cropBanana")
            || matchesOre(stack, "fruitBanana");
        registerFoodstuff(bananas);
        registerTamingFood(bananas);
        registerBreedingFood(bananas);
        registerFoodstuff(block(Blocks.leaves));
        registerFoodstuff(block(Blocks.leaves2));
        registerFoodstuff(item(Items.reeds));
        registerFoodstuff(item(Items.apple));
    }

    public static void registerFoodstuff(Matcher matcher) {
        FOODSTUFFS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerTamingFood(Matcher matcher) {
        TAMING_FOODS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerBreedingFood(Matcher matcher) {
        BREEDING_FOODS.add(Objects.requireNonNull(matcher, "matcher"));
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
        return item(Item.getItemFromBlock(Objects.requireNonNull(block, "block")));
    }

    public static boolean isFoodstuff(ItemStack stack) {
        return matches(FOODSTUFFS, stack);
    }

    public static boolean isTamingFood(ItemStack stack) {
        return matches(TAMING_FOODS, stack);
    }

    public static boolean isBreedingFood(ItemStack stack) {
        return matches(BREEDING_FOODS, stack);
    }

    private static boolean matches(List<Matcher> matchers, ItemStack stack) {
        if (stack == null) return false;
        for (Matcher matcher : matchers) {
            if (matcher.matches(stack)) return true;
        }
        return false;
    }

    private static boolean matchesOre(ItemStack stack, String oreName) {
        if (stack == null) return false;
        int wanted = OreDictionary.getOreID(oreName);
        for (int oreId : OreDictionary.getOreIDs(stack)) {
            if (oreId == wanted) return true;
        }
        return false;
    }

    private GorillaFoodRegistry() {}
}
