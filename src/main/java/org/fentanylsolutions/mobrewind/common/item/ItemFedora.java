package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemFedora extends ItemArmor {

    private static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("MOBREWIND_FEDORA", 10, new int[] { 2, 2, 2, 2 }, 30);

    public ItemFedora() {
        super(MATERIAL, 0, 0);
        setMaxDamage(130);
        setUnlocalizedName("fedora");
        setTextureName("mobrewind:fedora");
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == Items.leather || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity e, int slot, String type) {
        return "mobrewind:textures/armor/fedora.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack stack, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelFedora.forEntity(e);
    }

    public static boolean wearing(EntityLivingBase e) {
        ItemStack stack = e.getEquipmentInSlot(4);
        return stack != null && stack.getItem() instanceof ItemFedora;
    }
}
