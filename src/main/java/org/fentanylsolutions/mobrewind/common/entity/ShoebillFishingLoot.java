/* Alex's Mobs' pinned vanilla1.20.1 fishing context, adapted for native1.7 item identities. */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** No hook/position in the source loot context: open-water treasure and jungle bamboo cannot match. */
public final class ShoebillFishingLoot {

    private static final int[] FISH = { 60, 25, 2, 13 }, JUNK = { 17, 10, 10, 10, 10, 5, 2, 10, 5, 1, 10, 10 };

    public static int junkWeight(int level) {
        return Math.max(0, 10 - Math.max(0, Math.min(10, level)));
    }

    public static int fishWeight(int level) {
        return (int) Math.floor(85 - Math.max(0, Math.min(10, level)) * .5);
    }

    public static int index(int ticket, boolean fish) {
        if (ticket < 0) throw new IllegalArgumentException("Negative loot ticket");
        int[] weights = fish ? FISH : JUNK;
        for (int i = 0; i < weights.length; i++) {
            ticket -= weights[i];
            if (ticket < 0) return i;
        }
        throw new IllegalArgumentException("Loot ticket outside table");
    }

    public static ItemStack roll(Random random, int level) {
        boolean fish = random.nextInt(junkWeight(level) + fishWeight(level)) >= junkWeight(level);
        int slot = index(random.nextInt(100), fish);
        if (fish) return new ItemStack(Items.fish, 1, slot);
        ItemStack result;
        switch (slot) {
            case 0:
                return new ItemStack(Blocks.waterlily);
            case 1:
                result = new ItemStack(Items.leather_boots);
                break;
            case 2:
                return new ItemStack(Items.leather);
            case 3:
                return new ItemStack(Items.bone);
            case 4:
                return new ItemStack(Items.potionitem, 1, 0);
            case 5:
                return new ItemStack(Items.string);
            case 6:
                result = new ItemStack(Items.fishing_rod);
                break;
            case 7:
                return new ItemStack(Items.bowl);
            case 8:
                return new ItemStack(Items.stick);
            case 9:
                return new ItemStack(Items.dye, 10, 0);
            case 10:
                return new ItemStack(Blocks.tripwire_hook);
            default:
                return new ItemStack(Items.rotten_flesh);
        }
        result.setItemDamage((int) Math.floor((1 - random.nextFloat() * .9F) * result.getMaxDamage()));
        return result;
    }

    private ShoebillFishingLoot() {}
}
