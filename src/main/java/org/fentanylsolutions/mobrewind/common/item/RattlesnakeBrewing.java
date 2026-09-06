package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;

/** Ordinary drinkable Poison + Rattle -> Poisonous Essence, matching the pinned brewing recipe. */
public final class RattlesnakeBrewing {

    public static boolean hasRattle(ItemStack[] slots) {
        return slots != null && slots.length > 3
            && slots[3] != null
            && slots[3].stackSize > 0
            && slots[3].getItem() == ModItems.RATTLESNAKE_RATTLE;
    }

    public static boolean isOrdinaryPoison(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && stack.getItem() == Items.potionitem
            && stack.getItemDamage() == 8196
            && (!stack.hasTagCompound() || !stack.getTagCompound()
                .hasKey("CustomPotionEffects"));
    }

    public static boolean canBrew(ItemStack[] slots) {
        if (!hasRattle(slots)) return false;
        for (int i = 0; i < 3; i++) if (isOrdinaryPoison(slots[i])) return true;
        return false;
    }

    public static boolean brew(ItemStack[] slots) {
        if (!canBrew(slots) || ForgeEventFactory.onPotionAttemptBreaw(slots) || !canBrew(slots)) return false;
        for (int i = 0; i < 3; i++) if (isOrdinaryPoison(slots[i])) slots[i] = new ItemStack(ModItems.POISON_BOTTLE);
        if (--slots[3].stackSize <= 0) slots[3] = null;
        ForgeEventFactory.onPotionBrewed(slots);
        return true;
    }

    private RattlesnakeBrewing() {}
}
