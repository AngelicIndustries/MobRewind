package org.fentanylsolutions.mobrewind.api.crocodile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing registry for Crocodile breeding foods. */
public final class CrocodileFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> BREEDING_FOODS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        registerBreedingFood(item(Items.rotten_flesh));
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

    public static boolean isBreedingFood(ItemStack stack) {
        if (stack == null) return false;
        for (Matcher matcher : BREEDING_FOODS) {
            if (matcher.matches(stack)) return true;
        }
        return false;
    }

    private CrocodileFoodRegistry() {}
}
