/* Derived from Minecraft's leather dye recipe as used by Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

/** Source 1.20 palette and brightness-preserving blend, not legacy sheep colors. */
public final class StraddleboardDyeRecipe implements IRecipe {

    private static final int[] COLORS = { 0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA,
        0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21 };

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        boolean board = false, dye = false;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null) continue;
            if (s.stackSize <= 0) return false;
            if (s.getItem() == ModItems.STRADDLEBOARD) {
                if (board) return false;
                board = true;
            } else if (s.getItem() == Items.dye && s.getItemDamage() >= 0 && s.getItemDamage() < 16) dye = true;
            else return false;
        }
        return board && dye;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        if (!matches(inv, null)) return null;
        ItemStack result = null;
        int red = 0, green = 0, blue = 0, brightness = 0, count = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null) continue;
            int color;
            if (s.getItem() == ModItems.STRADDLEBOARD) {
                result = s.copy();
                result.stackSize = 1;
                if (!ItemStraddleboard.hasColor(s)) continue;
                color = ItemStraddleboard.color(s);
            } else color = COLORS[15 - s.getItemDamage()];
            int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
            red += r;
            green += g;
            blue += b;
            brightness += Math.max(r, Math.max(g, b));
            count++;
        }
        red /= count;
        green /= count;
        blue /= count;
        float mean = (float) brightness / count, maximum = Math.max(red, Math.max(green, blue));
        if (maximum > 0) {
            red = (int) (red * mean / maximum);
            green = (int) (green * mean / maximum);
            blue = (int) (blue * mean / maximum);
        }
        ItemStraddleboard.setColor(result, red << 16 | green << 8 | blue);
        return result;
    }

    @Override
    public int getRecipeSize() {
        return 10;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
