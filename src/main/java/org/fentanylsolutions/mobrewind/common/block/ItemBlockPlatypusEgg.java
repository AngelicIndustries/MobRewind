package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemBlockPlatypusEgg extends ItemBlock {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public ItemBlockPlatypusEgg(Block block) {
        super(block);
        setUnlocalizedName("platypus_egg");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getSpriteNumber() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icon = r.registerIcon("mobrewind:platypus_egg");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icon;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (w.getBlock(x, y, z) == ModBlocks.PLATYPUS_EGG && BlockPlatypusEgg.eggs(w.getBlockMetadata(x, y, z)) < 4)
            return ModBlocks.PLATYPUS_EGG.stackEgg(w, player, stack, x, y, z, side);
        return super.onItemUse(stack, player, w, x, y, z, side, hx, hy, hz);
    }
}
