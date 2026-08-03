package org.fentanylsolutions.mobrewind.api.grizzly;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing food classification used by Grizzly Bear AI and interactions. */
public final class GrizzlyBearFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> FOODS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> HONEY = new CopyOnWriteArrayList<>();
    private static final List<Matcher> TAMING = new CopyOnWriteArrayList<>();
    private static final List<Matcher> BREEDING = new CopyOnWriteArrayList<>();

    static {
        Matcher salmon = item(Items.fish, 1);
        registerFood(salmon);
        registerTamingFood(salmon);
        registerBreedingFood(salmon);

        Matcher honeyOre = stack -> {
            for (int oreId : OreDictionary.getOreIDs(stack)) {
                if (OreDictionary.getOreName(oreId)
                    .toLowerCase(java.util.Locale.ROOT)
                    .contains("honey")) return true;
            }
            return false;
        };
        registerFood(honeyOre);
        registerHoney(honeyOre);
    }

    public static void registerFood(Matcher matcher) {
        FOODS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerHoney(Matcher matcher) {
        HONEY.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerTamingFood(Matcher matcher) {
        TAMING.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerBreedingFood(Matcher matcher) {
        BREEDING.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static Matcher item(Item item) {
        return item(item, OreDictionary.WILDCARD_VALUE);
    }

    public static Matcher item(Item item, int metadata) {
        Objects.requireNonNull(item, "item");
        return stack -> stack != null && stack.getItem() == item
            && (metadata == OreDictionary.WILDCARD_VALUE || stack.getItemDamage() == metadata);
    }

    public static boolean isFood(ItemStack stack) {
        return matches(FOODS, stack);
    }

    public static boolean isHoney(ItemStack stack) {
        return matches(HONEY, stack);
    }

    public static boolean isTamingFood(ItemStack stack) {
        return matches(TAMING, stack);
    }

    public static boolean isBreedingFood(ItemStack stack) {
        return matches(BREEDING, stack);
    }

    private static boolean matches(List<Matcher> matchers, ItemStack stack) {
        if (stack == null) return false;
        for (Matcher matcher : matchers) {
            if (matcher.matches(stack)) return true;
        }
        return false;
    }

    private GrizzlyBearFoodRegistry() {}
}
