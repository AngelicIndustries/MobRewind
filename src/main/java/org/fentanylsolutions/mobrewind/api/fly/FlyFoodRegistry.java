package org.fentanylsolutions.mobrewind.api.fly;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing Fly breeding, healing, and temptation food classification. */
public final class FlyFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> BREEDING_FOODS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> HEALING_FOODS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        registerBreedingFood(item(Items.rotten_flesh));
        registerHealingFood(item(Items.sugar));
    }

    public static void registerBreedingFood(Matcher matcher) {
        BREEDING_FOODS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerHealingFood(Matcher matcher) {
        HEALING_FOODS.add(Objects.requireNonNull(matcher, "matcher"));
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
        return matches(BREEDING_FOODS, stack);
    }

    public static boolean isHealingFood(ItemStack stack) {
        return matches(HEALING_FOODS, stack);
    }

    public static boolean isTemptingFood(ItemStack stack) {
        return isBreedingFood(stack) || isHealingFood(stack);
    }

    private static boolean matches(List<Matcher> matchers, ItemStack stack) {
        if (stack == null) return false;
        for (Matcher matcher : matchers) {
            if (matcher.matches(stack)) return true;
        }
        return false;
    }

    private FlyFoodRegistry() {}
}
