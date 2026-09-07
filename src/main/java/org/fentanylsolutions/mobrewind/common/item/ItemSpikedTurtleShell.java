/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemSpikedTurtleShell extends ItemArmor {

    public ItemSpikedTurtleShell(ArmorMaterial material) {
        super(material, 0, 0);
        setMaxDamage(455);
        setUnlocalizedName("spiked_turtle_shell");
        setTextureName("mobrewind:spiked_turtle_shell");
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.SPIKED_SCUTE
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "mobrewind:textures/armor/spiked_turtle_shell.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack stack, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelSpikedTurtleShell.forEntity(e);
    }
}
