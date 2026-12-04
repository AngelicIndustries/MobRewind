/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityTriops;

/**
 * Alex's Mobs' triops eggs, frogspawn of a sort: a clutch floating on still water, placed as a lily pad is, that
 * breaks at a touch and hatches two or three baby triops after three to ten minutes.
 */
public final class BlockTriopsEggs extends BlockLilyPad {

    public BlockTriopsEggs() {
        setBlockName("triops_eggs");
        setBlockTextureName("mobrewind:triops_eggs");
        setHardness(0);
        setStepSound(soundTypeGrass);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        world.scheduleBlockUpdate(x, y, z, this, 3600 + world.rand.nextInt(8401));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        if (!canBlockStay(world, x, y, z)) {
            world.func_147480_a(x, y, z, false);
            return;
        }
        if (world.getBlock(x, y - 1, z)
            .getMaterial() != Material.water) return;
        world.setBlockToAir(x, y, z);
        for (int i = 2 + random.nextInt(2); i > 0; i--) {
            EntityTriops baby = new EntityTriops(world);
            baby.setLocationAndAngles(x + .5, y - .5, z + .5, 1 + random.nextInt(360), 0);
            baby.makeBaby();
            world.spawnEntityInWorld(baby);
        }
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return y >= 0 && y < 256
            && world.getBlock(x, y - 1, z)
                .getMaterial() == Material.water
            && world.getBlockMetadata(x, y - 1, z) == 0;
    }

    @Override
    protected boolean canPlaceBlockOn(net.minecraft.block.Block block) {
        return block == Blocks.water;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBlockColor() {
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return 0xFFFFFF;
    }
}
