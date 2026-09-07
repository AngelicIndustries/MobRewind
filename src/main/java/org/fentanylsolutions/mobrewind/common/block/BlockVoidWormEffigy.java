/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** Static six-facing trophy: source collision is two cuboids, not a solid unit cube. */
public final class BlockVoidWormEffigy extends Block {

    private int renderer = -1;

    public BlockVoidWormEffigy() {
        super(Material.rock);
        setBlockName("void_worm_effigy");
        setBlockTextureName("mobrewind:void_worm_effigy");
        setHardness(1.5F);
        setHarvestLevel("pickaxe", 0);
        setStepSound(soundTypeStone);
        setCreativeTab(CreativeTabs.tabDecorations);
    }

    public void setRenderer(int id) {
        renderer = id;
    }

    @Override
    public int getRenderType() {
        return renderer;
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
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return BlockGustmaker.metadataForFacing(side);
    }

    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection axis) {
        int face = ForgeDirection.getOrientation(BlockGustmaker.facing(w.getBlockMetadata(x, y, z)))
            .getRotation(axis)
            .ordinal();
        return w.setBlockMetadataWithNotify(x, y, z, BlockGustmaker.metadataForFacing(face), 3);
    }

    /** Transform the source north-facing model into Minecraft's six blockstate orientations. */
    public static double[] rotate(double x, double y, double z, int face) {
        switch (face) {
            case 0:
                return new double[] { x, z, 1 - y };
            case 1:
                return new double[] { x, 1 - z, y };
            case 3:
                return new double[] { 1 - x, y, 1 - z };
            case 4:
                return new double[] { z, y, 1 - x };
            case 5:
                return new double[] { 1 - z, y, x };
            default:
                return new double[] { x, y, z };
        }
    }

    public static AxisAlignedBB shape(boolean base, int face) {
        double[] a = rotate(base ? 0 : .25, base ? 0 : .25, base ? .5625 : 0, face);
        double[] b = rotate(base ? 1 : .75, base ? 1 : .75, base ? 1 : .625, face);
        return AxisAlignedBB.getBoundingBox(
            Math.min(a[0], b[0]),
            Math.min(a[1], b[1]),
            Math.min(a[2], b[2]),
            Math.max(a[0], b[0]),
            Math.max(a[1], b[1]),
            Math.max(a[2], b[2]));
    }

    @Override
    public void addCollisionBoxesToList(World w, int x, int y, int z, AxisAlignedBB query, List list, Entity entity) {
        int face = BlockGustmaker.facing(w.getBlockMetadata(x, y, z));
        for (int i = 0; i < 2; i++) {
            AxisAlignedBB box = shape(i == 0, face).getOffsetBoundingBox(x, y, z);
            if (query.intersectsWith(box)) list.add(box);
        }
    }
}
