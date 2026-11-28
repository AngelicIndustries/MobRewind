package industries.angelic.mobrewind.client;

import net.minecraft.item.ItemStack;

import industries.angelic.mobrewind.common.item.ItemBloodSprayer;

/** Preserve an in-use sprayer's identity across authoritative durability corrections, not real item swaps. */
public final class BloodSprayerStackSync {

    public static ItemStack reconcile(ItemStack current, ItemStack incoming) {
        if (current != null && incoming != null
            && (current.getItem() instanceof ItemBloodSprayer
                || current.getItem() instanceof industries.angelic.mobrewind.common.item.ItemHemolymphBlaster)
            && current.getItem() == incoming.getItem()
            && current.stackSize == incoming.stackSize
            && ItemStack.areItemStackTagsEqual(current, incoming)) {
            current.setItemDamage(incoming.getItemDamage());
            current.animationsToGo = incoming.animationsToGo;
            return current;
        }
        return incoming;
    }

    private BloodSprayerStackSync() {}
}
