/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' froststalker helmet: froststalkers take its wearer for their pack's leader and follow them. */
public final class ItemFroststalkerHelmet extends ItemArmor {

    public ItemFroststalkerHelmet(ArmorMaterial material) {
        super(material, 0, 0);
        setUnlocalizedName("froststalker_helmet");
        setTextureName("mobrewind:froststalker_helmet");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.FROSTSTALKER_HORN
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
        return "mobrewind:textures/armor/froststalker_helmet.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack s, int slot) {
        return industries.angelic.mobrewind.client.model.ModelFroststalkerHelmet.forEntity(e);
    }
}
