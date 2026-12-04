/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * Alex's Mobs' skunk spray: a stinking film on a block face that fades away after a couple of minutes. A glass bottle
 * scoops it up as a stink bottle. Its metadata is the face of its own space it lies on, the one against the block
 * holding it; Alex's Mobs lets one space hold spray on several faces, where here each holds one.
 */
public final class BlockSkunkSpray extends Block {

    private static final float THICKNESS = .1F / 16;

    public BlockSkunkSpray() {
        super(Material.vine);
        setBlockName("skunk_spray");
        setBlockTextureName("mobrewind:skunk_spray");
        setHardness(0);
        setStepSound(soundTypeCloth);
        setLightOpacity(0);
    }

    /** Sprays the face {@code face} of the space at x, y, z if it is free and the block beside that face holds it. */
    public static boolean place(World world, int x, int y, int z, ForgeDirection face) {
        Block block = world.getBlock(x, y, z);
        if (block != ModBlocks.SKUNK_SPRAY && !block.isReplaceable(world, x, y, z) || !holds(world, x, y, z, face))
            return false;
        return world.setBlock(x, y, z, ModBlocks.SKUNK_SPRAY, face.ordinal(), 3);
    }

    private static boolean holds(World world, int x, int y, int z, ForgeDirection face) {
        return face != ForgeDirection.UNKNOWN
            && world.isSideSolid(x + face.offsetX, y + face.offsetY, z + face.offsetZ, face.getOpposite(), false);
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
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float t = THICKNESS;
        switch (ForgeDirection.getOrientation(world.getBlockMetadata(x, y, z))) {
            case UP:
                setBlockBounds(0, 1 - t, 0, 1, 1, 1);
                break;
            case NORTH:
                setBlockBounds(0, 0, 0, 1, 1, t);
                break;
            case SOUTH:
                setBlockBounds(0, 0, 1 - t, 1, 1, 1);
                break;
            case WEST:
                setBlockBounds(0, 0, 0, t, 1, 1);
                break;
            case EAST:
                setBlockBounds(1 - t, 0, 0, 1, 1, 1);
                break;
            default:
                setBlockBounds(0, 0, 0, 1, t, 1);
                break;
        }
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0, 0, 0, 1, THICKNESS, 1);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        world.scheduleBlockUpdate(x, y, z, this, 50 + world.rand.nextInt(51));
    }

    /**
     * Alex's Mobs ages it a step one time in eight every two and a half to five seconds, and it is gone after four
     * steps; here it goes one time in thirty-two, about as long on average.
     */
    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (random.nextInt(32) == 0) world.setBlockToAir(x, y, z);
        else world.scheduleBlockUpdate(x, y, z, this, 50 + random.nextInt(51));
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!holds(world, x, y, z, ForgeDirection.getOrientation(world.getBlockMetadata(x, y, z))))
            world.setBlockToAir(x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.glass_bottle) return false;
        if (world.isRemote) return true;
        world.setBlockToAir(x, y, z);
        if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        ItemStack bottle = new ItemStack(ModItems.STINK_BOTTLE);
        if (!player.inventory.addItemStackToInventory(bottle)) player.dropPlayerItemWithRandomChoice(bottle, false);
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (random.nextInt(2) != 0) return;
        ForgeDirection face = ForgeDirection.getOrientation(world.getBlockMetadata(x, y, z));
        double px = face.offsetX == 0 ? random.nextDouble() : .5 + face.offsetX * .4,
            py = face.offsetY == 0 ? random.nextDouble() : .5 + face.offsetY * .4,
            pz = face.offsetZ == 0 ? random.nextDouble() : .5 + face.offsetZ * .4;
        MobRewind.proxy.smelly(world, x + px, y + py, z + pz, 0, 0, 0);
    }
}
