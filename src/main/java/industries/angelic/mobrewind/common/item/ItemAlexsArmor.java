/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.List;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.AlexsArmorModels;

/**
 * Alex's Mobs' later armor, worn as a 3D model of its own: the novelty hat, flying fish boots, rock shell chestplate
 * and unsettling kimono. A description line, when the lang has one, says what it does.
 */
public final class ItemAlexsArmor extends ItemArmor {

    private final String name;
    private final Item repair;

    /** {@code slot} is 1.7.10's armor type: 0 helmet, 1 chestplate, 2 leggings, 3 boots. */
    public ItemAlexsArmor(String name, ArmorMaterial material, int slot, Item repair) {
        super(material, 0, slot);
        this.name = name;
        this.repair = repair;
        setUnlocalizedName(name);
        setTextureName("mobrewind:" + name);
        setCreativeTab(CreativeTabs.tabCombat);
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return repair != null && material != null && material.getItem() == repair
            || super.getIsRepairable(armor, material);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        String key = getUnlocalizedName() + ".desc";
        if (StatCollector.canTranslate(key)) lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal(key));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "mobrewind:textures/armor/" + name + ".png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, int slot) {
        return AlexsArmorModels.get(name, wearer);
    }
}
