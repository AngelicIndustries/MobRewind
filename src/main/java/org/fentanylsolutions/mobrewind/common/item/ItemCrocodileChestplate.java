/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemCrocodileChestplate extends ItemArmor {

    public ItemCrocodileChestplate(ArmorMaterial material) {
        super(material, 0, 1);
        setUnlocalizedName("crocodile_chestplate");
        setTextureName(MobRewind.MODID + ":crocodile_chestplate");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.CROCODILE_SCUTE
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return MobRewind.MODID + ":textures/armor/crocodile_chestplate.png";
    }
}
