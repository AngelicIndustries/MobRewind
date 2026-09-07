/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.snappingturtle.SnappingTurtleRegistry;

/** Source HHH/HCH shaped recipe, with an exact modern turtle-helmet provider. */
public final class SpikedTurtleShellRecipe implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        for (int offset = 0; offset < 2; offset++) {
            boolean valid = true;
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) {
                ItemStack s = inv.getStackInRowAndColumn(x, y);
                int row = y - offset;
                if (row == 0 || row == 1 && x != 1) {
                    if (s == null || s.stackSize <= 0 || s.getItem() != ModItems.SPIKED_SCUTE) valid = false;
                } else if (row == 1) {
                    if (!SnappingTurtleRegistry.turtleHelmet(s)) valid = false;
                } else if (s != null) valid = false;
            }
            if (valid) return true;
        }
        return false;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return matches(inv, null) ? getRecipeOutput() : null;
    }

    @Override
    public int getRecipeSize() {
        return 6;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(ModItems.SPIKED_TURTLE_SHELL);
    }
}
