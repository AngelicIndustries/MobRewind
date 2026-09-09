/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockBananaPeel extends Block {

    private int renderId = -1;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom;

    public BlockBananaPeel() {
        super(Material.plants);
        setBlockName("banana_peel");
        setBlockTextureName("mobrewind:banana_peel");
        setHardness(.2F);
        setStepSound(soundTypeGrass);
        setCreativeTab(CreativeTabs.tabDecorations);
        slipperiness = 1;
        setBlockBounds(.125F, 0, .125F, .875F, .25F, .875F);
    }

    public void setRenderId(int id) {
        renderId = id;
    }

    /** Vanilla samples a full block below the feet, missing the peel's fractional-height collider. */
    public static Block frictionSample(Entity entity, Block sampled) {
        int x = MathHelper.floor_double(entity.posX), y = MathHelper.floor_double(entity.boundingBox.minY - .01),
            z = MathHelper.floor_double(entity.posZ);
        Block foot = entity.worldObj.getBlock(x, y, z);
        return foot instanceof BlockBananaPeel && Math.abs(entity.boundingBox.minY - y - .5625) < .02 ? foot : sampled;
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + .5625, z + 1);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!World.doesBlockHaveSolidTopSurface(world, x, y - 1, z) && !world.isRemote) {
            dropBlockAsItem(world, x, y, z, 0, 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons) {
        blockIcon = icons.registerIcon("mobrewind:banana_peel");
        top = icons.registerIcon("mobrewind:banana_peel_top");
        bottom = icons.registerIcon("mobrewind:banana_peel_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 0 ? bottom : side == 1 ? top : blockIcon;
    }
}
