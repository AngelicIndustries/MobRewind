/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.common.entity.EntityGust;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Six-facing pulse source. A powered block spends 20 ticks on and 20 ticks off. */
public final class BlockGustmaker extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon top, side, frontOff, frontOn;

    public BlockGustmaker() {
        super(Material.rock);
        setBlockName("gustmaker");
        setHardness(1.5F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        top = r.registerIcon("mobrewind:gustmaker_top");
        side = r.registerIcon("mobrewind:gustmaker_side");
        frontOff = r.registerIcon("mobrewind:gustmaker_front_off");
        frontOn = r.registerIcon("mobrewind:gustmaker_front_on");
        blockIcon = frontOff;
    }

    public static int facing(int metadata) {
        int face = metadata & 7;
        // Metadata zero is the source's default north-facing model, including the inventory item.
        return face == 0 ? 2 : face == 2 ? 0 : face <= 5 ? face : 2;
    }

    public static int metadataForFacing(int face) {
        return face == 0 ? 2 : face == 2 ? 0 : face <= 5 && face >= 0 ? face : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int metadata) {
        int direction = facing(metadata);
        if (face == direction) return (metadata & 8) != 0 ? frontOn : frontOff;
        return face == (direction < 2 ? direction ^ 1 : 1) ? top : side;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (!world.isRemote) {
            world.setBlockMetadataWithNotify(
                x,
                y,
                z,
                metadataForFacing(BlockPistonBase.determineOrientation(world, x, y, z, placer))
                    | (world.getBlockMetadata(x, y, z) & 8),
                2);
            pulse(world, x, y, z, false);
        }
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        pulse(world, x, y, z, false);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
        pulse(world, x, y, z, false);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        pulse(world, x, y, z, true);
    }

    private void pulse(World world, int x, int y, int z, boolean tickOff) {
        if (world.isRemote || world.getBlock(x, y, z) != this) return;
        int metadata = world.getBlockMetadata(x, y, z);
        boolean triggered = (metadata & 8) != 0;
        boolean powered = world.isBlockIndirectlyGettingPowered(x, y, z)
            || world.isBlockIndirectlyGettingPowered(x, y - 1, z)
            || world.isBlockIndirectlyGettingPowered(x, y + 1, z);
        if (powered && !triggered) {
            // Reserve the pulse before callback-producing spawn: a reentrant neighbor callback cannot duplicate it.
            world.setBlockMetadataWithNotify(x, y, z, (metadata & 7) | 8, 2);
            ForgeDirection d = ForgeDirection.getOrientation(facing(metadata));
            EntityGust gust = new EntityGust(world);
            gust.setPosition(x + .5 + d.offsetX * .7, y + .15 + d.offsetY * .7, z + .5 + d.offsetZ * .7);
            gust.setGustDir(d.offsetX * .1F, d.offsetY * .1F, d.offsetZ * .1F);
            gust.setVertical(d.offsetY != 0);
            if (world.spawnEntityInWorld(gust)
                && (world.getBlock(x, y, z) != this || facing(world.getBlockMetadata(x, y, z)) != facing(metadata)))
                gust.setDead();
            if (world.getBlock(x, y, z) == this) world.scheduleBlockUpdate(x, y, z, this, 20);
        } else if (triggered && tickOff) {
            world.setBlockMetadataWithNotify(x, y, z, metadata & 7, 2);
            world.scheduleBlockUpdate(x, y, z, this, 20);
        }
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        int metadata = world.getBlockMetadata(x, y, z);
        return world.setBlockMetadataWithNotify(
            x,
            y,
            z,
            metadataForFacing(
                ForgeDirection.getOrientation(facing(metadata))
                    .getRotation(axis)
                    .ordinal())
                | (metadata & 8),
            3);
    }
}
