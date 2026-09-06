package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemMooseHeadgear extends ItemArmor {

    public ItemMooseHeadgear(ArmorMaterial material) {
        super(material, 0, 0);
        setMaxDamage(247);
        setUnlocalizedName("moose_headgear");
        setTextureName("mobrewind:moose_headgear");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.MOOSE_ANTLER
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
        return "mobrewind:textures/armor/moose_headgear.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack s, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelMooseHeadgear.forEntity(e);
    }
}
