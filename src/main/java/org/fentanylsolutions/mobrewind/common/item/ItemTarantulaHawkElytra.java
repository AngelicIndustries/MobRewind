/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Native chest armor; the optional EFR bridge supplies flight without a second physics implementation. */
public final class ItemTarantulaHawkElytra extends ItemArmor {

    @SideOnly(Side.CLIENT)
    private IIcon broken;

    public ItemTarantulaHawkElytra(ArmorMaterial material) {
        super(material, 0, 1);
        setMaxDamage(800);
        setUnlocalizedName("tarantula_hawk_elytra");
        setTextureName("mobrewind:tarantula_hawk_elytra");
    }

    public static boolean isHawk(ItemStack s) {
        return s != null && s.getItem() instanceof ItemTarantulaHawkElytra;
    }

    public static boolean usable(ItemStack s) {
        return isHawk(s) && s.getItemDamage() < 799;
    }

    public void setDamage(ItemStack s, int damage) {
        super.setDamage(s, Math.min(799, Math.max(0, damage)));
    }

    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.uncommon;
    }

    public boolean getIsRepairable(ItemStack armor, ItemStack repair) {
        return repair != null && repair.getItem() == ModItems.TARANTULA_HAWK_WING_FRAGMENT;
    }

    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        super.registerIcons(r);
        broken = r.registerIcon("mobrewind:tarantula_hawk_elytra_broken");
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return damage >= 799 ? broken : itemIcon;
    }

    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
        return "mobrewind:textures/armor/tarantula_hawk_elytra.png";
    }

    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack s, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelHawkElytra.forEntity(e);
    }
}
