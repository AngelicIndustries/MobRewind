/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' crystallized banana slug mucus, which liquid a banana slug slime block soaks up turns into. Like
 * leaves it keeps count of how far it is from slime, up to seven blocks, and wastes away past that unless placed by
 * hand. Its metadata: the distance, 1 to 7, and 8 when placed by hand.
 */
public final class BlockCrystalizedMucus extends Block {

    private static final int DECAY_DISTANCE = 7, PERSISTENT = 8;

    public BlockCrystalizedMucus() {
        super(Material.glass);
        setBlockName("crystalized_banana_slug_mucus");
        setBlockTextureName("mobrewind:crystalized_banana_slug_mucus");
        setStepSound(soundTypeGlass);
        setHardness(.1F);
        setLightOpacity(1);
        setTickRandomly(true);
        setCreativeTab(CreativeTabs.tabDecorations);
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
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y, z) != this && super.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(Item.getItemFromBlock(this));
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        world.setBlockMetadataWithNotify(x, y, z, distance(world, x, y, z) | PERSISTENT, 2);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        world.scheduleBlockUpdate(x, y, z, this, 1);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        world.scheduleBlockUpdate(x, y, z, this, 1);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z), distance = distance(world, x, y, z);
        if ((meta & 7) != distance) world.setBlockMetadataWithNotify(x, y, z, distance | meta & PERSISTENT, 3);
        if ((meta & PERSISTENT) == 0 && distance >= DECAY_DISTANCE) world.setBlockToAir(x, y, z);
    }

    /** One more than its nearest neighbor's: banana slug slime counts none, other blocks seven. */
    private static int distance(World world, int x, int y, int z) {
        int distance = DECAY_DISTANCE;
        for (int[] d : new int[][] { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
            { 0, 0, -1 } }) {
            Block block = world.getBlock(x + d[0], y + d[1], z + d[2]);
            int at = block == ModBlocks.BANANA_SLUG_SLIME_BLOCK ? 0
                : block instanceof BlockCrystalizedMucus ? world.getBlockMetadata(x + d[0], y + d[1], z + d[2]) & 7
                    : DECAY_DISTANCE;
            distance = Math.min(distance, at + 1);
        }
        return distance;
    }
}
