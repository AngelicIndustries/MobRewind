package org.fentanylsolutions.mobrewind.common.item;

import java.util.Calendar;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemSombrero extends ItemArmor {

    private static final Calendar START_DATE = Calendar.getInstance();
    private static final boolean APRIL_FOOLS = START_DATE.get(Calendar.MONTH) == Calendar.APRIL
        && START_DATE.get(Calendar.DAY_OF_MONTH) == 1;
    @SideOnly(Side.CLIENT)
    private IIcon sillyIcon;

    public ItemSombrero(ArmorMaterial material) {
        super(material, 0, 0);
        setMaxDamage(182); // Pinned AM material indexes HELMET ordinal0:13 *14, not legacy helmet base11.
        setUnlocalizedName("sombrero");
        setTextureName("mobrewind:sombrero");
    }

    public static boolean isAprilFools() {
        return APRIL_FOOLS;
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack ingredient) {
        return ingredient != null && ingredient.getItem() == Item.getItemFromBlock(Blocks.hay_block)
            || super.getIsRepairable(armor, ingredient);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "mobrewind:textures/armor/sombrero.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        return org.fentanylsolutions.mobrewind.client.model.ModelSombrero.forEntity(entity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {
        super.registerIcons(icons);
        sillyIcon = icons.registerIcon("mobrewind:sombrero_upside_down");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return APRIL_FOOLS ? sillyIcon : super.getIconFromDamage(damage);
    }
}
