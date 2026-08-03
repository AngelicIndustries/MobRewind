package org.fentanylsolutions.mobrewind.api.roadrunner;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Addon-facing breeding and temptation food classification for Roadrunners. */
public final class RoadrunnerFoodRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(ItemStack stack);
    }

    private static final List<Matcher> BREEDING_FOODS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        // Alex's Mobs uses its insect-items tag. Spider Eyes keep the mechanic usable until those items are ported.
        registerBreedingFood(item(Items.spider_eye));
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

    private RoadrunnerFoodRegistry() {}
}
