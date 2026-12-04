/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import industries.angelic.mobrewind.api.seal.SealRegistry;

/** Exact pinned seal_reward weights. The nested junk table has no ORIGIN in PIGLIN_BARTER, so bamboo is excluded. */
public final class SealRewards {

    public static final class Entry {

        public final String key;
        public final int weight, min, max;

        Entry(String key, int weight, int min, int max) {
            this.key = key;
            this.weight = weight;
            this.min = min;
            this.max = max;
        }
    }

    public static final class Selection {

        public final String key;
        public final int count;
        public final float damageFraction;

        public Selection(String key, int count, float damageFraction) {
            this.key = key;
            this.count = count;
            this.damageFraction = damageFraction;
        }
    }

    private static final Entry[] ENTRIES = { new Entry("minecraft:gameplay/fishing/junk", 4, 1, 1),
        new Entry("minecraft:potion", 10, 1, 1), new Entry("minecraft:scute", 2, 1, 1),
        new Entry("minecraft:ink_sac", 19, 1, 1), new Entry("alexsmobs:shark_tooth", 21, 1, 1),
        new Entry("alexsmobs:serrated_shark_tooth", 8, 1, 1), new Entry("minecraft:sand", 60, 1, 10),
        new Entry("minecraft:kelp", 60, 2, 4), new Entry("minecraft:prismarine_shard", 8, 2, 5),
        new Entry("minecraft:clay_ball", 20, 5, 32), new Entry("minecraft:prismarine_crystals", 10, 1, 1),
        new Entry("minecraft:nautilus_shell", 1, 1, 1), new Entry("alexsmobs:fish_bones", 6, 1, 1),
        new Entry("minecraft:turtle_egg", 1, 1, 1), new Entry("minecraft:turtle_egg", 1, 1, 1),
        new Entry("minecraft:tube_coral", 2, 1, 1), new Entry("minecraft:brain_coral", 2, 1, 1),
        new Entry("minecraft:bubble_coral", 2, 1, 1), new Entry("minecraft:fire_coral", 2, 1, 1),
        new Entry("minecraft:horn_coral", 2, 1, 1), new Entry("minecraft:tube_coral_block", 1, 1, 1),
        new Entry("minecraft:brain_coral_block", 1, 1, 1), new Entry("minecraft:bubble_coral_block", 1, 1, 1),
        new Entry("minecraft:fire_coral_block", 1, 1, 1), new Entry("minecraft:horn_coral_block", 1, 1, 1),
        new Entry("alexsmobs:lobster_bucket", 2, 1, 1), new Entry("alexsmobs:music_disc_thime", 2, 1, 1),
        new Entry("minecraft:wet_sponge", 20, 1, 2), new Entry("minecraft:gravel", 40, 8, 16) };
    private static final String[] JUNK = { "lily_pad", "leather_boots", "leather", "bone", "potion", "string",
        "fishing_rod", "bowl", "stick", "ink_sac", "tripwire_hook", "rotten_flesh" };
    private static final int[] JUNK_WEIGHTS = { 17, 10, 10, 10, 10, 5, 2, 10, 5, 1, 10, 10 };

    public static Entry[] entries() {
        return ENTRIES.clone();
    }

    public static int totalWeight() {
        int total = 0;
        for (Entry e : ENTRIES) total += e.weight;
        return total;
    }

    public static Entry at(int ticket) {
        if (ticket < 0 || ticket >= totalWeight()) throw new IllegalArgumentException("ticket");
        for (Entry e : ENTRIES) {
            ticket -= e.weight;
            if (ticket < 0) return e;
        }
        throw new AssertionError();
    }

    public static Selection select(Random random) {
        Entry e = at(random.nextInt(totalWeight()));
        if (!e.key.equals("minecraft:gameplay/fishing/junk"))
            return new Selection(e.key, e.min == e.max ? e.min : e.min + random.nextInt(e.max - e.min + 1), -1);
        int total = 0;
        for (int n : JUNK_WEIGHTS) total += n;
        int ticket = random.nextInt(total), index = 0;
        for (; index < JUNK_WEIGHTS.length - 1; index++) {
            ticket -= JUNK_WEIGHTS[index];
            if (ticket < 0) break;
        }
        String key = JUNK[index];
        float damage = key.equals("leather_boots") || key.equals("fishing_rod") ? 1 - random.nextFloat() * .9F : -1;
        return new Selection("minecraft:" + key, key.equals("ink_sac") ? 10 : 1, damage);
    }

    public static ItemStack resolve(Selection selection) {
        ItemStack stack = SealRegistry.reward(selection.key);
        if (stack != null) {
            stack.stackSize = Math.min(Math.max(1, selection.count), stack.getMaxStackSize());
            if (selection.damageFraction >= 0 && stack.isItemStackDamageable())
                stack.setItemDamage((int) Math.floor(selection.damageFraction * stack.getMaxDamage()));
        }
        return stack;
    }

    public static void registerDefaults() {
        SealRegistry.registerReward("minecraft:potion", () -> new ItemStack(Items.potionitem));
        SealRegistry.registerReward("minecraft:ink_sac", () -> new ItemStack(Items.dye, 1, 0));
        SealRegistry.registerReward("minecraft:sand", () -> new ItemStack(Blocks.sand));
        SealRegistry.registerReward("minecraft:clay_ball", () -> new ItemStack(Items.clay_ball));
        SealRegistry.registerReward("minecraft:gravel", () -> new ItemStack(Blocks.gravel));
        SealRegistry.registerReward("minecraft:lily_pad", () -> new ItemStack(Blocks.waterlily));
        SealRegistry.registerReward("minecraft:leather_boots", () -> new ItemStack(Items.leather_boots));
        SealRegistry.registerReward("minecraft:leather", () -> new ItemStack(Items.leather));
        SealRegistry.registerReward("minecraft:bone", () -> new ItemStack(Items.bone));
        SealRegistry.registerReward("minecraft:string", () -> new ItemStack(Items.string));
        SealRegistry.registerReward("minecraft:fishing_rod", () -> new ItemStack(Items.fishing_rod));
        SealRegistry.registerReward("minecraft:bowl", () -> new ItemStack(Items.bowl));
        SealRegistry.registerReward("minecraft:stick", () -> new ItemStack(Items.stick));
        SealRegistry.registerReward("minecraft:tripwire_hook", () -> new ItemStack(Blocks.tripwire_hook));
        SealRegistry.registerReward("minecraft:rotten_flesh", () -> new ItemStack(Items.rotten_flesh));
        SealRegistry.registerReward("alexsmobs:shark_tooth", () -> new ItemStack(ModItems.SHARK_TOOTH));
        SealRegistry
            .registerReward("alexsmobs:serrated_shark_tooth", () -> new ItemStack(ModItems.SERRATED_SHARK_TOOTH));
        SealRegistry.registerReward("alexsmobs:fish_bones", () -> new ItemStack(ModItems.FISH_BONES));
        SealRegistry.registerReward("alexsmobs:lobster_bucket", () -> new ItemStack(ModItems.LOBSTER_BUCKET));
        SealRegistry.registerReward("alexsmobs:music_disc_thime", () -> new ItemStack(ModItems.MUSIC_DISC_THIME));
    }

    private SealRewards() {}
}
