/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Pinned trader-elephant table. Missing exact providers retain their tickets, never get rerolled. */
public final class ElephantTraderLoot {

    private static final String[] KEYS = { "alexsmobs:crocodile_scute", "alexsmobs:banana", "alexsmobs:acacia_blossom",
        "minecraft:stick", "alexsmobs:cockroach_wing_fragment", "alexsmobs:shark_tooth", "alexsmobs:mosquito_larva",
        "alexsmobs:centipede_leg", "alexsmobs:emu_egg", "alexsmobs:emu_feather",
        "alexsmobs:tarantula_hawk_wing_fragment", "alexsmobs:maggot", "minecraft:sand", "minecraft:cobweb" };
    private static final int[] WEIGHTS = { 1, 5, 5, 3, 5, 5, 11, 3, 4, 2, 5, 14, 20, 3 };
    private static final Map<String, Supplier<ItemStack>> PROVIDERS = new ConcurrentHashMap<>();

    public static final class Selection {

        public final String key;
        public final int count;

        public Selection(String key, int count) {
            this.key = key;
            this.count = count;
        }
    }

    public static int totalWeight() {
        int n = 0;
        for (int weight : WEIGHTS) n += weight;
        return n;
    }

    public static int index(int ticket) {
        if (ticket < 0 || ticket >= totalWeight()) throw new IllegalArgumentException("ticket");
        for (int i = 0; i < WEIGHTS.length; i++) {
            ticket -= WEIGHTS[i];
            if (ticket < 0) return i;
        }
        throw new AssertionError();
    }

    public static List<Selection> select(Random r) {
        List<Selection> result = new ArrayList<>();
        if (r.nextInt(2) > 0 && r.nextInt(2) > 0) result.add(new Selection("minecraft:emerald", 1));
        if (r.nextInt(2) > 0 && r.nextInt(2) > 0) result.add(new Selection("alexsmobs:animal_dictionary", 1));
        int rolls = 2 + r.nextInt(12);
        for (int n = 0; n < rolls; n++) {
            int i = index(r.nextInt(totalWeight()));
            result.add(new Selection(KEYS[i], i == 4 || i == 11 || i == 12 ? 1 + r.nextInt(2) : 1));
        }
        return result;
    }

    public static void register(String key, Supplier<ItemStack> provider) {
        PROVIDERS.put(Objects.requireNonNull(key), Objects.requireNonNull(provider));
    }

    public static ItemStack resolve(Selection selected) {
        Supplier<ItemStack> p = PROVIDERS.get(selected.key);
        ItemStack s = p == null ? nativeReward(selected.key) : p.get();
        if (s == null || s.stackSize <= 0) return null;
        s = s.copy();
        s.stackSize = selected.count;
        return s;
    }

    private static ItemStack nativeReward(String key) {
        switch (key) {
            case "minecraft:emerald":
                return new ItemStack(Items.emerald);
            case "minecraft:stick":
                return new ItemStack(Items.stick);
            case "minecraft:sand":
                return new ItemStack(Blocks.sand);
            case "minecraft:cobweb":
                return new ItemStack(Blocks.web);
            case "alexsmobs:crocodile_scute":
                return new ItemStack(ModItems.CROCODILE_SCUTE);
            case "alexsmobs:banana":
                return new ItemStack(ModItems.BANANA);
            case "alexsmobs:acacia_blossom":
                return new ItemStack(ModItems.ACACIA_BLOSSOM);
            case "alexsmobs:cockroach_wing_fragment":
                return new ItemStack(ModItems.COCKROACH_WING_FRAGMENT);
            case "alexsmobs:shark_tooth":
                return new ItemStack(ModItems.SHARK_TOOTH);
            case "alexsmobs:mosquito_larva":
                return new ItemStack(ModItems.MOSQUITO_LARVA);
            case "alexsmobs:centipede_leg":
                return new ItemStack(ModItems.CENTIPEDE_LEG);
            case "alexsmobs:maggot":
                return new ItemStack(ModItems.MAGGOT);
            default:
                return null;
        }
    }

    private ElephantTraderLoot() {}
}
