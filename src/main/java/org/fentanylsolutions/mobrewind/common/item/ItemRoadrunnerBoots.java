/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelRoadrunnerBoots;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemRoadrunnerBoots extends ItemArmor {

    @SideOnly(Side.CLIENT)
    private ModelBiped armorModel;

    public ItemRoadrunnerBoots(ArmorMaterial material) {
        super(material, 0, 3);
        setUnlocalizedName("roadrunner_boots");
        setTextureName(MobRewind.MODID + ":roadrunner_boots");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return (material != null && material.getItem() == ModItems.ROADRUNNER_FEATHER)
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.BLUE + StatCollector.translateToLocal("item.roadrunner_boots.desc"));
        if (MobConfig.roadrunnerBootsIgnoreSoulSandSlowdown) {
            tooltip
                .add(EnumChatFormatting.BLUE + StatCollector.translateToLocal("item.roadrunner_boots.soul_sand_desc"));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return MobRewind.MODID + ":textures/armor/roadrunner_boots.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int armorSlot) {
        if (armorModel == null) armorModel = new ModelRoadrunnerBoots();
        armorModel.bipedHead.showModel = false;
        armorModel.bipedHeadwear.showModel = false;
        armorModel.bipedBody.showModel = false;
        armorModel.bipedRightArm.showModel = false;
        armorModel.bipedLeftArm.showModel = false;
        armorModel.bipedRightLeg.showModel = true;
        armorModel.bipedLeftLeg.showModel = true;
        armorModel.isSneak = entity.isSneaking();
        armorModel.isRiding = entity.isRiding();
        armorModel.isChild = entity.isChild();
        return armorModel;
    }
}
