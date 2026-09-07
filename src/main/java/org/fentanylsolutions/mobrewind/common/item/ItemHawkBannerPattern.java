package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemHawkBannerPattern extends Item {

    public ItemHawkBannerPattern() {
        setMaxStackSize(1);
        setUnlocalizedName("banner_pattern_new_mexico");
        setTextureName("paper");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.banner_pattern_new_mexico.desc"));
    }

    public boolean hasContainerItem(ItemStack s) {
        return true;
    }

    public ItemStack getContainerItem(ItemStack s) {
        ItemStack c = s.copy();
        c.stackSize = 1;
        return c;
    }

    public boolean doesContainerItemLeaveCraftingGrid(ItemStack s) {
        return false;
    }
}
