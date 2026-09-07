/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;
import org.fentanylsolutions.mobrewind.common.block.LeafcutterWorldData;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.block.TileEntityLeafcutterAnthill;

public final class ItemLeafcutterPupa extends Item {

    public ItemLeafcutterPupa() {
        setUnlocalizedName("leafcutter_ant_pupa");
        setTextureName("mobrewind:leafcutter_ant_pupa");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (y < 1 || !LeafcutterRegistry.soil(w, x, y, z)
            || !LeafcutterRegistry.soil(w, x, y - 1, z)
            || w.getTileEntity(x, y, z) != null
            || w.getTileEntity(x, y - 1, z) != null
            || !p.canPlayerEdit(x, y, z, side, stack)
            || !p.canPlayerEdit(x, y - 1, z, side, stack)) return false;
        if (w.isRemote) return true;
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        if (!data.lock(x, y - 1, z)) {
            data.unlock(x, y, z);
            return false;
        }
        BlockSnapshot top = null, bottom = null;
        TileEntityLeafcutterAnthill tile = null;
        boolean committed = false;
        try {
            ItemStack copy = stack.copy();
            int slot = p.inventory.currentItem;
            boolean creative = p.capabilities.isCreativeMode;
            Block a = w.getBlock(x, y, z), b = w.getBlock(x, y - 1, z);
            int am = w.getBlockMetadata(x, y, z), bm = w.getBlockMetadata(x, y - 1, z);
            if (!LeafcutterRegistry.permit(Kind.NEST_PLACE, w, p, null, x, y, z, stack)
                || !fresh(p, w, stack, copy, slot, creative)
                || w.getBlock(x, y, z) != a
                || w.getBlockMetadata(x, y, z) != am
                || w.getBlock(x, y - 1, z) != b
                || w.getBlockMetadata(x, y - 1, z) != bm
                || w.getTileEntity(x, y, z) != null
                || w.getTileEntity(x, y - 1, z) != null) return false;
            top = BlockSnapshot.getBlockSnapshot(w, x, y, z);
            bottom = BlockSnapshot.getBlockSnapshot(w, x, y - 1, z);
            if (!w.setBlock(x, y, z, ModBlocks.LEAFCUTTER_ANTHILL, 0, 2)) return false;
            if (!(w.getTileEntity(x, y, z) instanceof TileEntityLeafcutterAnthill)) return false;
            tile = (TileEntityLeafcutterAnthill) w.getTileEntity(x, y, z);
            if (!w.setBlock(x, y - 1, z, ModBlocks.LEAFCUTTER_ANT_CHAMBER, 0, 2)) return false;
            if (!w.captureBlockSnapshots
                && ForgeEventFactory
                    .onPlayerMultiBlockPlace(p, Arrays.asList(top, bottom), ForgeDirection.getOrientation(side))
                    .isCanceled()
                || !fresh(p, w, stack, copy, slot, creative)
                || w.getBlock(x, y, z) != ModBlocks.LEAFCUTTER_ANTHILL
                || w.getTileEntity(x, y, z) != tile
                || w.getBlockMetadata(x, y, z) != 0
                || w.getBlock(x, y - 1, z) != ModBlocks.LEAFCUTTER_ANT_CHAMBER
                || w.getBlockMetadata(x, y - 1, z) != 0
                || tile.getAntCount() != 0) return false;
            if (!tile.initializeColony(3)) return false;
            if (!creative) {
                stack.stackSize--;
                // The outer Forge placement hook may refund this very stack; vanilla clears an empty slot later.
                p.inventory.markDirty();
            }
            committed = true;
            w.notifyBlockChange(x, y, z, ModBlocks.LEAFCUTTER_ANTHILL);
            w.notifyBlockChange(x, y - 1, z, ModBlocks.LEAFCUTTER_ANT_CHAMBER);
            w.playSoundEffect(x + .5, y + .5, z + .5, "step.gravel", 1, 1);
            return true;
        } finally {
            if (!committed) {
                if (top != null && w.getBlock(x, y, z) == ModBlocks.LEAFCUTTER_ANTHILL
                    && w.getTileEntity(x, y, z) == tile
                    && tile != null
                    && tile.getAntCount() == 0) top.restore(true, false);
                if (bottom != null && w.getBlock(x, y - 1, z) == ModBlocks.LEAFCUTTER_ANT_CHAMBER
                    && w.getBlockMetadata(x, y - 1, z) == 0) bottom.restore(true, false);
            }
            data.unlock(x, y - 1, z);
            data.unlock(x, y, z);
        }
    }

    private boolean fresh(EntityPlayer p, World w, ItemStack s, ItemStack copy, int slot, boolean creative) {
        return p.isEntityAlive() && p.worldObj == w
            && p.inventory.currentItem == slot
            && p.getHeldItem() == s
            && ItemStack.areItemStacksEqual(copy, s)
            && p.capabilities.isCreativeMode == creative;
    }
}
