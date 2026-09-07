/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockLeafcutterAnthill extends BlockContainer {

    private IIcon top;

    public BlockLeafcutterAnthill() {
        super(Material.ground);
        setBlockName("leafcutter_anthill");
        setHardness(1.3F);
        setStepSound(soundTypeGravel);
        setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileEntityLeafcutterAnthill();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon("mobrewind:leafcutter_anthill");
        top = r.registerIcon("mobrewind:leafcutter_anthill_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : blockIcon;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public void harvestBlock(World w, EntityPlayer p, int x, int y, int z, int meta) {}

    private TileEntityLeafcutterAnthill tile(World w, int x, int y, int z) {
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof TileEntityLeafcutterAnthill ? (TileEntityLeafcutterAnthill) t : null;
    }

    public ItemStack colonyItem(TileEntityLeafcutterAnthill t) {
        ItemStack item = new ItemStack(this);
        if (t != null && t.getAntCount() > 0) {
            NBTTagCompound root = new NBTTagCompound();
            root.setTag("BlockEntityTag", t.colonyTag());
            item.setTagCompound(root);
        }
        return item;
    }

    @Override
    public boolean removedByPlayer(World w, EntityPlayer p, int x, int y, int z, boolean harvest) {
        if (w.isRemote) return w.setBlockToAir(x, y, z);
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        try {
            TileEntityLeafcutterAnthill t = tile(w, x, y, z);
            if (t == null) return w.setBlockToAir(x, y, z);
            NBTTagCompound before = t.colonyTag();
            boolean preserve = EnchantmentHelper.getSilkTouchModifier(p)
                || p.capabilities.isCreativeMode && t.getAntCount() > 0;
            if (!LeafcutterRegistry.permit(Kind.TAKE_NEST, w, p, null, x, y, z, p.getHeldItem())
                || w.getBlock(x, y, z) != this
                || tile(w, x, y, z) != t
                || !before.equals(t.colonyTag())) return false;
            ItemStack item = preserve ? colonyItem(t) : null;
            if (!preserve) BlockLeafcutterAntChamber.angerNearby(w, p, x, y, z);
            if (w.getBlock(x, y, z) != this || tile(w, x, y, z) != t) return false;
            if (preserve) t.setTransferred(true);
            boolean removed = w.setBlockToAir(x, y, z);
            if (!removed && preserve) t.setTransferred(false);
            if (removed && item != null
                && w.getGameRules()
                    .getGameRuleBooleanValue("doTileDrops"))
                LeafcutterWorldData.queueItem(w, x + .5, y + .5, z + .5, item);
            return removed;
        } finally {
            data.unlock(x, y, z);
        }
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block previous, int meta) {
        TileEntityLeafcutterAnthill t = tile(w, x, y, z);
        if (t != null) t.transferOnRemoval();
        super.breakBlock(w, x, y, z, previous, meta);
    }

    @Override
    public void onFallenUpon(World w, int x, int y, int z, Entity e, float distance) {
        if (!w.isRemote && e instanceof EntityLivingBase && !LeafcutterRegistry.stompImmune(e)) {
            TileEntityLeafcutterAnthill t = tile(w, x, y, z);
            if (t != null) t.angerAnts((EntityLivingBase) e, false);
        }
        super.onFallenUpon(w, x, y, z, e, distance);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        ItemStack held = p.getHeldItem();
        if (!LeafcutterRegistry.food(held)) return false;
        if (w.isRemote) return true;
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        try {
            TileEntityLeafcutterAnthill t = tile(w, x, y, z);
            if (t == null || !t.hasQueen()) return false;
            int slot = p.inventory.currentItem;
            ItemStack copy = held.copy();
            boolean creative = p.capabilities.isCreativeMode;
            if (!LeafcutterRegistry.permit(Kind.FEED, w, p, null, x, y, z, held) || !p.isEntityAlive()
                || p.worldObj != w
                || p.inventory.currentItem != slot
                || p.getHeldItem() != held
                || !ItemStack.areItemStacksEqual(copy, held)
                || p.capabilities.isCreativeMode != creative
                || tile(w, x, y, z) != t) return false;
            // Payment is reserved before spawn callbacks, refunded on a blocked/rejected release.
            if (!creative) {
                held.stackSize--;
                if (held.stackSize == 0) p.inventory.setInventorySlotContents(slot, null);
                p.inventory.markDirty();
            }
            if (t.releaseQueens() > 0) return true;
            if (!creative) {
                ItemStack refund = copy.copy();
                refund.stackSize = 1;
                ItemStack current = p.inventory.getStackInSlot(slot);
                if (current == held && held.stackSize == copy.stackSize - 1) {
                    held.stackSize++;
                } else if (current == null && copy.stackSize == 1) p.inventory.setInventorySlotContents(slot, refund);
                else if (!p.inventory.addItemStackToInventory(refund))
                    LeafcutterWorldData.queueItem(w, p.posX, p.posY, p.posZ, refund);
                p.inventory.markDirty();
            }
            return false;
        } finally {
            data.unlock(x, y, z);
        }
    }
}
