package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.registry.GameRegistry;

/** Resolves the modern mutton items supplied by optional 1.7.10 backports. */
public final class GazelleLoot {

    private static ItemStack rawMutton;
    private static ItemStack cookedMutton;

    public static void resolveMutton() {
        rawMutton = findOre("listAllmuttonraw");
        cookedMutton = findOre("listAllmuttoncooked");
        if (rawMutton == null) rawMutton = find("etfuturum", "mutton_raw");
        if (cookedMutton == null && rawMutton != null) {
            ItemStack smelted = FurnaceRecipes.smelting()
                .getSmeltingResult(rawMutton);
            cookedMutton = smelted == null ? null : smelted.copy();
        }
        if (cookedMutton == null) cookedMutton = find("etfuturum", "mutton_cooked");
        if (rawMutton != null && cookedMutton != null) {
            MobRewind.LOG.info("Resolved compatible raw and cooked Gazelle mutton drops");
        } else {
            rawMutton = null;
            cookedMutton = null;
            MobRewind.LOG.warn("No compatible raw/cooked mutton items were found; Gazelles will only drop horns");
        }
    }

    public static ItemStack getMutton(boolean cooked) {
        ItemStack prototype = cooked ? cookedMutton : rawMutton;
        return prototype == null ? null : prototype.copy();
    }

    private static ItemStack findOre(String name) {
        for (ItemStack stack : OreDictionary.getOres(name)) {
            if (stack == null || stack.getItem() == null) continue;
            ItemStack result = stack.copy();
            result.stackSize = 1;
            if (result.getItemDamage() == OreDictionary.WILDCARD_VALUE) result.setItemDamage(0);
            return result;
        }
        return null;
    }

    private static ItemStack find(String modid, String name) {
        Item item = GameRegistry.findItem(modid, name);
        return item == null ? null : new ItemStack(item);
    }

    private GazelleLoot() {}
}
