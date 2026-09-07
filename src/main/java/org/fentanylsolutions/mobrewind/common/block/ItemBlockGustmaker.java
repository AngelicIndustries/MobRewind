package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Resolve placement before onBlockAdded can emit into an already-powered circuit. */
public final class ItemBlockGustmaker extends ItemBlock {

    public ItemBlockGustmaker(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        return super.placeBlockAt(
            stack,
            player,
            world,
            x,
            y,
            z,
            side,
            hitX,
            hitY,
            hitZ,
            BlockGustmaker.metadataForFacing(BlockPistonBase.determineOrientation(world, x, y, z, player)));
    }
}
