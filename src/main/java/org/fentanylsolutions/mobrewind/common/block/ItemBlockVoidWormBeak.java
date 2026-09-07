package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The original placed trophy is animated 3D; its inventory item deliberately uses a separate flat icon. */
public final class ItemBlockVoidWormBeak extends ItemBlock {

    public ItemBlockVoidWormBeak(Block b) {
        super(b);
    }

    @Override
    public int getSpriteNumber() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        itemIcon = r.registerIcon("mobrewind:void_worm_beak");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return itemIcon;
    }
}
