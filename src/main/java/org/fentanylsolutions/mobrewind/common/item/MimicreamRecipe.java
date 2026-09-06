/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.mimicube.MimicubeRegistry;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** A copied, fully worn tool; the original is retained by the narrowly scoped crafting-slot bridge. */
public final class MimicreamRecipe implements IRecipe {

    public static int originalSlot(IInventory inv) {
        if (!MobConfig.mimicreamRepair || inv.getSizeInventory() != 9) return -1;
        int original = -1, cream = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null || s.stackSize <= 0) return -1;
            if (s.getItem() == ModItems.MIMICREAM) cream++;
            else if (original < 0 && s.stackSize == 1 && s.isItemStackDamageable() && !blacklisted(s)) original = i;
            else return -1;
        }
        return cream == 8 ? original : -1;
    }

    public static boolean blacklisted(ItemStack stack) {
        String name = String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
        for (String entry : MobConfig.mimicreamBlacklist) if (name.equals(entry)) return true;
        return false;
    }

    public static ItemStack copyTool(ItemStack original) {
        ItemStack result = original.copy();
        result.stackSize = 1;
        result.setItemDamage(result.getMaxDamage());
        if (result.hasTagCompound()) {
            NBTTagCompound tag = result.getTagCompound();
            NBTTagList old = tag.getTagList("ench", 10), clean = new NBTTagList();
            for (int i = 0; i < old.tagCount(); i++) {
                NBTTagCompound enchantment = old.getCompoundTagAt(i);
                if (!MimicubeRegistry.isMending(enchantment.getShort("id"))) clean.appendTag(enchantment.copy());
            }
            if (tag.hasKey("ench", 9)) tag.setTag("ench", clean);
        }
        MimicubeRegistry.sanitizeCopy(result);
        return result;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return originalSlot(inv) >= 0;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        int slot = originalSlot(inv);
        return slot < 0 ? null : copyTool(inv.getStackInSlot(slot));
    }

    @Override
    public int getRecipeSize() {
        return 9;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
