package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;

/** Vanilla Forge placement capture still owns cancellation; only the colony payload is restored here. */
public final class ItemBlockLeafcutterAnthill extends ItemBlock {

    public ItemBlockLeafcutterAnthill(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World w, int x, int y, int z, int side, float hx,
        float hy, float hz, int meta) {
        if (w.isRemote) return super.placeBlockAt(stack, player, w, x, y, z, side, hx, hy, hz, meta);
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        try {
            ItemStack copy = stack.copy();
            Block old = w.getBlock(x, y, z);
            int oldMeta = w.getBlockMetadata(x, y, z);
            if (!LeafcutterRegistry.permit(Kind.NEST_PLACE, w, player, null, x, y, z, stack) || !player.isEntityAlive()
                || player.worldObj != w
                || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(copy, stack)
                || w.getBlock(x, y, z) != old
                || w.getBlockMetadata(x, y, z) != oldMeta) return false;
            if (!super.placeBlockAt(stack, player, w, x, y, z, side, hx, hy, hz, meta)) return false;
            TileEntity tile = w.getTileEntity(x, y, z);
            if (w.getBlock(x, y, z) == field_150939_a && tile instanceof TileEntityLeafcutterAnthill
                && copy.hasTagCompound()) {
                NBTTagCompound n = copy.getTagCompound()
                    .getCompoundTag("BlockEntityTag");
                ((TileEntityLeafcutterAnthill) tile).readColony(n);
            }
            return true;
        } finally {
            data.unlock(x, y, z);
        }
    }
}
