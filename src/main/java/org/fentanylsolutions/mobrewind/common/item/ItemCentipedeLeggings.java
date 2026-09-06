package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemCentipedeLeggings extends ItemArmor {

    public ItemCentipedeLeggings(ArmorMaterial material) {
        super(material, 0, 2);
        // Pinned AMArmorMaterial indexes the modern LEGGINGS enum ordinal into its 16-base slot.
        setMaxDamage(320);
        setUnlocalizedName("centipede_leggings");
        setTextureName("mobrewind:centipede_leggings");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.CENTIPEDE_LEG
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "mobrewind:textures/armor/centipede_leggings.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("item.centipede_leggings.desc"));
    }
}
