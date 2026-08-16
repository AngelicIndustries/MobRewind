/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdFoodRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockHummingbirdFeeder extends BlockContainer {

    private static final int CONTENT_MASK = 3;
    private static final int HANGING_BIT = 4;
    private final IIcon[] contentIcons = new IIcon[4];
    private int renderType;

    public BlockHummingbirdFeeder() {
        super(Material.iron);
        setBlockName("hummingbird_feeder");
        setHardness(0.5F);
        setStepSound(soundTypeMetal);
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabDecorations);
        setBlockBounds(4 / 16F, 0, 4 / 16F, 12 / 16F, 12 / 16F, 12 / 16F);
    }

    public void setFeederRenderType(int value) {
        renderType = value;
    }

    @Override
    public int getRenderType() {
        return renderType;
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
    public int getRenderBlockPass() {
        // The solid shell is emitted in pass 0. Water and nectar volumes are emitted in pass 1 so shader packs can
        // process those quads as water without classifying the rest of the feeder as a fluid.
        return 1;
    }

    @Override
    public boolean canRenderInPass(int pass) {
        return pass == 0 || pass == 1;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityHummingbirdFeeder();
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (isHanging(world.getBlockMetadata(x, y, z))) setBlockBounds(4 / 16F, 0, 4 / 16F, 12 / 16F, 1, 12 / 16F);
        else setBlockBounds(4 / 16F, 0, 4 / 16F, 12 / 16F, 12 / 16F, 12 / 16F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return canStand(world, x, y, z) || canHang(world, x, y, z);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
        int metadata) {
        if (side == 0 && canHang(world, x, y, z)) return metadata(0, true);
        if (side == 1 && canStand(world, x, y, z)) return metadata(0, false);
        if (canStand(world, x, y, z)) return metadata(0, false);
        return metadata(0, true);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, net.minecraft.block.Block neighbor) {
        int metadata = world.getBlockMetadata(x, y, z);
        boolean supported = isHanging(metadata) ? canHang(world, x, y, z) : canStand(world, x, y, z);
        if (!supported) {
            dropBlockAsItem(world, x, y, z, metadata, 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int oldMetadata) {
        // Non-ticking tiles are handled inconsistently by some legacy world optimizers. Remove the POI eagerly so
        // a broken feeder can never leave a stale registry entry even if its tile invalidation is deferred.
        TileEntityHummingbirdFeeder.forget(world, x, y, z);
        super.breakBlock(world, x, y, z, oldBlock, oldMetadata);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getCurrentEquippedItem();
        boolean sweetener = HummingbirdFoodRegistry.isFeederSweetener(held);
        boolean water = isWaterBottle(held);
        int oldMetadata = world.getBlockMetadata(x, y, z);
        int next = nextContents(getContents(oldMetadata), sweetener, water);
        if (next < 0) return false;
        if (!world.isRemote) {
            world.setBlockMetadataWithNotify(x, y, z, metadata(next, isHanging(oldMetadata)), 3);
            if (!player.capabilities.isCreativeMode) {
                --held.stackSize;
                if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                if (water) giveBottle(player);
            }
        }
        return true;
    }

    private static void giveBottle(EntityPlayer player) {
        ItemStack bottle = new ItemStack(Items.glass_bottle);
        if (!player.inventory.addItemStackToInventory(bottle)) player.dropPlayerItemWithRandomChoice(bottle, false);
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack != null && stack.getItem() == Items.potionitem && stack.getItemDamage() == 0;
    }

    static int nextContents(int contents, boolean sweetener, boolean water) {
        if (contents == 0 && water) return 1;
        if (contents == 0 && sweetener) return 2;
        if (contents == 1 && sweetener || contents == 2 && water) return 3;
        return -1;
    }

    private static boolean canStand(World world, int x, int y, int z) {
        if (World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) return true;
        AxisAlignedBB support = world.getBlock(x, y - 1, z)
            .getCollisionBoundingBoxFromPool(world, x, y - 1, z);
        return collisionSupportsCenter(support, x + 0.5D, y, z + 0.5D, true);
    }

    private static boolean canHang(World world, int x, int y, int z) {
        if (world.getBlock(x, y + 1, z)
            .isSideSolid(world, x, y + 1, z, ForgeDirection.DOWN)) return true;
        AxisAlignedBB support = world.getBlock(x, y + 1, z)
            .getCollisionBoundingBoxFromPool(world, x, y + 1, z);
        return collisionSupportsCenter(support, x + 0.5D, y + 1, z + 0.5D, false);
    }

    static boolean collisionSupportsCenter(AxisAlignedBB bounds, double centerX, double faceY, double centerZ,
        boolean topFace) {
        if (bounds == null || bounds.minX > centerX
            || bounds.maxX < centerX
            || bounds.minZ > centerZ
            || bounds.maxZ < centerZ) return false;
        return topFace ? bounds.maxY >= faceY : bounds.minY <= faceY;
    }

    @Override
    public int damageDropped(int metadata) {
        return 0;
    }

    @Override
    public int getMobilityFlag() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        contentIcons[0] = register.registerIcon(MobRewind.MODID + ":bird_feeder_empty");
        contentIcons[1] = register.registerIcon(MobRewind.MODID + ":bird_feeder_water");
        contentIcons[2] = register.registerIcon(MobRewind.MODID + ":bird_feeder_sugar");
        contentIcons[3] = register.registerIcon(MobRewind.MODID + ":bird_feeder_filled");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return contentIcons[getContents(metadata)];
    }

    public static int metadata(int contents, boolean hanging) {
        return Math.max(0, Math.min(3, contents)) | (hanging ? HANGING_BIT : 0);
    }

    public static int getContents(int metadata) {
        return metadata & CONTENT_MASK;
    }

    public static boolean isHanging(int metadata) {
        return (metadata & HANGING_BIT) != 0;
    }

    public static boolean hasLiquid(int metadata) {
        int contents = getContents(metadata);
        return contents == 1 || contents == 3;
    }

    public static boolean hasNectar(int metadata) {
        return getContents(metadata) == 3;
    }
}
