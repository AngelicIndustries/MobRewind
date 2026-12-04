/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.transmutation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Alex's Mobs' transmutation table loot tables, common, uncommon and rare, in 1.7.10 items: Et Futurum Requiem's
 * where it has them, else the nearest vanilla item, else left out (kelp, nautilus shells).
 */
public final class Transmutables {

    public static final int COMMON = 0, UNCOMMON = 1, RARE = 2;

    /** Each tier's entries as "item@meta|fallback@meta" and their weights. */
    private static final Object[][] TABLES = {
        { "minecraft:dirt", 25, "minecraft:cobblestone", 20, "minecraft:sand", 15, "minecraft:sand@1", 2,
            "minecraft:stick", 22, "minecraft:torch", 3, "minecraft:snowball", 15, "minecraft:clay_ball", 6,
            "etfuturum:stone@1", 4, "etfuturum:stone@3", 4, "etfuturum:stone@5", 4, "etfuturum:cobbled_deepslate", 1,
            "minecraft:netherrack", 1 },
        { "etfuturum:raw_ore@1|minecraft:iron_ore", 20, "etfuturum:raw_ore@0", 25,
            "etfuturum:raw_ore@2|minecraft:gold_ore", 2, "minecraft:coal", 20, "minecraft:glowstone_dust", 4,
            "minecraft:slime_ball", 3, "minecraft:feather", 3, "minecraft:book", 4, "minecraft:flint", 22,
            "minecraft:gunpowder", 5, "minecraft:redstone", 5, "minecraft:pumpkin", 2, "minecraft:melon", 3,
            "minecraft:wheat", 9, "mobrewind:capsid", 1, "mobrewind:acacia_blossom", 1 },
        { "minecraft:diamond", 1, "minecraft:emerald", 2, "mobrewind:mimicream", 1, "etfuturum:raw_ore@0", 12,
            "minecraft:quartz", 12, "etfuturum:amethyst_shard", 10, "minecraft:dye@4", 10, "minecraft:ender_pearl", 9,
            "minecraft:blaze_rod", 12, "etfuturum:prismarine_crystals", 12, "etfuturum:prismarine_shard", 12,
            "etfuturum:shulker_shell", 1, "etfuturum:end_rod", 4, "etfuturum:gilded_blackstone", 20,
            "minecraft:ghast_tear", 5 } };

    private static final List<List<ItemStack>> ITEMS = new ArrayList<>();
    private static final List<int[]> WEIGHTS = new ArrayList<>();

    private Transmutables() {}

    /** Looks the tables' items up, once every mod has registered its own. */
    public static void resolve() {
        ITEMS.clear();
        WEIGHTS.clear();
        for (Object[] table : TABLES) {
            List<ItemStack> items = new ArrayList<>();
            List<Integer> weights = new ArrayList<>();
            for (int i = 0; i < table.length; i += 2) {
                ItemStack stack = find((String) table[i]);
                if (stack == null) continue;
                items.add(stack);
                weights.add((Integer) table[i + 1]);
            }
            ITEMS.add(items);
            WEIGHTS.add(
                weights.stream()
                    .mapToInt(Integer::intValue)
                    .toArray());
        }
    }

    private static ItemStack find(String names) {
        for (String name : names.split("\\|")) {
            int at = name.indexOf('@');
            Object item = Item.itemRegistry.getObject(at < 0 ? name : name.substring(0, at));
            if (item instanceof Item)
                return new ItemStack((Item) item, 1, at < 0 ? 0 : Integer.parseInt(name.substring(at + 1)));
        }
        return null;
    }

    /** A weighted pick from a tier, or null if none of its items exist. */
    public static ItemStack roll(int tier, Random random) {
        if (ITEMS.isEmpty()) resolve();
        List<ItemStack> items = ITEMS.get(tier);
        int[] weights = WEIGHTS.get(tier);
        int total = 0;
        for (int weight : weights) total += weight;
        if (total == 0) return null;
        int pick = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            pick -= weights[i];
            if (pick < 0) return items.get(i)
                .copy();
        }
        return null;
    }

    /** Whether an item may go in a table: anything that stacks, but beacons. */
    public static boolean canTransmute(ItemStack stack) {
        return stack != null && stack.getMaxStackSize() > 1
            && stack.getItem() != Item.getItemFromBlock(net.minecraft.init.Blocks.beacon);
    }
}
