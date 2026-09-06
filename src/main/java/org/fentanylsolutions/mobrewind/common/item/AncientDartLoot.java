package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Exactly one added dart in each generated source temple container; never replace existing loot. */
public final class AncientDartLoot {

    public static boolean add(IInventory inventory) {
        if (!MobConfig.addAncientDartsToTempleLoot) return false;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) if (inventory.getStackInSlot(slot) == null) {
            inventory.setInventorySlotContents(slot, new ItemStack(ModItems.ANCIENT_DART));
            return true;
        }
        return false;
    }

    private AncientDartLoot() {}
}
