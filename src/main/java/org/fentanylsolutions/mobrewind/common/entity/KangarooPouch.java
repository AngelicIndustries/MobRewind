package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;

/** An entity-owned nine-slot inventory using the native dispenser window protocol, never placed in a world. */
public final class KangarooPouch extends TileEntityDispenser {

    private final EntityKangaroo owner;

    public KangarooPouch(EntityKangaroo owner) {
        this.owner = owner;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void markDirty() {
        if (owner != null) owner.refreshEquipment();
    }

    @Override
    public String getInventoryName() {
        return net.minecraft.util.StatCollector.translateToLocal("entity.mobrewind.kangaroo.pouch");
    }

    @Override
    public boolean hasCustomInventoryName() {
        // Native S2D otherwise discards the transmitted title and constructs an unnamed dispenser.
        return true;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return owner != null && owner.canUsePouch(p);
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < 9 ? super.getStackInSlot(slot) : null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack s) {
        if (slot < 0 || slot >= 9) return;
        super.setInventorySlotContents(slot, s != null && s.stackSize > 0 ? s : null);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        return slot >= 0 && slot < 9 && amount > 0 ? super.decrStackSize(slot, amount) : null;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack result = slot >= 0 && slot < 9 ? super.getStackInSlotOnClosing(slot) : null;
        markDirty();
        return result;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot >= 0 && slot < 9;
    }
}
