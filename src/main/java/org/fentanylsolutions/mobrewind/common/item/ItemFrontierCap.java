package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemFrontierCap extends ItemArmor {

    public ItemFrontierCap(ArmorMaterial material) {
        super(material, 0, 0);
        setMaxDamage(221);
        setUnlocalizedName("frontier_cap");
        setTextureName("mobrewind:frontier_cap");
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.RACCOON_TAIL
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "mobrewind:textures/armor/frontier_cap.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelFrontierCap.forEntity(entity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("unchecked")
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.frontier_cap.desc"));
    }
}
