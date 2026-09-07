package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

public final class ItemEmuLeggings extends ItemArmor {

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void addInformation(ItemStack s, net.minecraft.entity.player.EntityPlayer p, java.util.List lines,
        boolean advanced) {
        lines.add(net.minecraft.util.StatCollector.translateToLocal("item.emu_leggings.desc"));
    }

    private static final ArmorMaterial EMU = EnumHelper
        .addArmorMaterial("MOBREWIND_EMU", 9, new int[] { 4, 4, 4, 4 }, 20);

    public ItemEmuLeggings() {
        super(EMU, 0, 2);
        setMaxDamage(144);
        setUnlocalizedName("emu_leggings");
        setTextureName("mobrewind:emu_leggings");
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity e, int slot, String type) {
        return "mobrewind:textures/armor/emu_leggings.png";
    }

    @Override
    public boolean getIsRepairable(ItemStack armor, ItemStack material) {
        return material != null && material.getItem() == ModItems.EMU_FEATHER || super.getIsRepairable(armor, material);
    }
}
