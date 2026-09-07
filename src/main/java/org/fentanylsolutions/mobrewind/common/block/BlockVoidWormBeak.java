/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** Six-facing redstone trophy. Its source beak has a selection shape but no movement collision. */
public final class BlockVoidWormBeak extends BlockContainer {

    public BlockVoidWormBeak() {
        super(Material.rock);
        setBlockName("void_worm_beak");
        setBlockTextureName("mobrewind:void_worm_beak");
        setHardness(1);
        setHarvestLevel("pickaxe", 0);
        setStepSound(soundTypeStone);
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    public static int facing(int metadata) {
        return BlockGustmaker.facing(metadata);
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int metadata) {
        return BlockGustmaker.metadataForFacing(side) | (w.isBlockIndirectlyGettingPowered(x, y, z) ? 8 : 0);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int metadata) {
        return new TileEntityVoidWormBeak();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
        if (facing(w.getBlockMetadata(x, y, z)) < 2) setBlockBounds(0, 0, .25F, 1, 1, .75F);
        else setBlockBounds(0, .25F, 0, 1, .75F, 1);
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        updatePower(w, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block block) {
        updatePower(w, x, y, z);
    }

    private void updatePower(World w, int x, int y, int z) {
        if (w.isRemote || w.getBlock(x, y, z) != this) return;
        int old = w.getBlockMetadata(x, y, z), next = (old & 7) | (w.isBlockIndirectlyGettingPowered(x, y, z) ? 8 : 0);
        if (old != next) w.setBlockMetadataWithNotify(x, y, z, next, 3);
    }

    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection axis) {
        int meta = w.getBlockMetadata(x, y, z);
        int face = ForgeDirection.getOrientation(facing(meta))
            .getRotation(axis)
            .ordinal();
        return w.setBlockMetadataWithNotify(x, y, z, BlockGustmaker.metadataForFacing(face) | (meta & 8), 3);
    }
}
