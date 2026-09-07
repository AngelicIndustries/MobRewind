/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class BlockCapsid extends BlockContainer {

    public BlockCapsid() {
        super(Material.glass);
        setBlockName("capsid");
        setBlockTextureName("mobrewind:capsid");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(1.5F);
        setStepSound(soundTypeGlass);
        setLightLevel(5F / 15);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileEntityCapsid();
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
        return 0;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public boolean canCreatureSpawn(net.minecraft.entity.EnumCreatureType type, IBlockAccess w, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean isNormalCube(IBlockAccess w, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) {
        return w.getBlock(x, y, z) != this && super.shouldSideBeRendered(w, x, y, z, side);
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase p, ItemStack s) {
        w.setBlockMetadataWithNotify(x, y, z, MathHelper.floor_double(p.rotationYaw * 4 / 360 + .5) & 3, 2);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof TileEntityCapsid && ((TileEntityCapsid) t).interact(p);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block old, int meta) {
        TileEntity t = w.getTileEntity(x, y, z);
        if (t instanceof TileEntityCapsid) ((TileEntityCapsid) t).onRemoved();
        super.breakBlock(w, x, y, z, old, meta);
    }
}
