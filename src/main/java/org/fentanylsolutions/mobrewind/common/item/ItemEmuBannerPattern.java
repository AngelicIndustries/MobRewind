package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Source emu pattern, consumed as the reusable legacy EFR special-pattern ingredient. */
public final class ItemEmuBannerPattern extends Item {

    public ItemEmuBannerPattern() {
        setMaxStackSize(1);
        setUnlocalizedName("banner_pattern_australia_1");
        // Source uses Minecraft's generic pattern-paper icon, not Alex's Mobs artwork. Reuse legacy paper.
        setTextureName("paper");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.banner_pattern_australia_1.desc"));
    }

    @Override
    public boolean hasContainerItem(ItemStack s) {
        return true;
    }

    @Override
    public ItemStack getContainerItem(ItemStack s) {
        ItemStack copy = s.copy();
        copy.stackSize = 1;
        return copy;
    }

    @Override
    public boolean doesContainerItemLeaveCraftingGrid(ItemStack s) {
        return false;
    }
}
