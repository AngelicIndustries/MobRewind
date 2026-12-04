/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.transmutation;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityTransmutationTable;

/**
 * Alex's Mobs' transmutation table menu: one slot for a stack, and three buttons that turn it into one of the table's
 * offers, as many as fit the same share of a full stack, at least one, for three experience points.
 *
 * <p>
 * As in Alex's Mobs, the buttons need three levels though they take three points.
 */
public final class ContainerTransmutationTable extends Container {

    /** Experience points a transmutation costs, and levels it needs. */
    public static final int COST = 3;

    private final TileEntityTransmutationTable table;
    private final EntityPlayer player;
    private final IInventory input = new InventoryBasic("Transmute", false, 1) {

        @Override
        public void markDirty() {
            super.markDirty();
            onCraftMatrixChanged(this);
        }
    };
    private final Slot transmuteSlot;

    public ContainerTransmutationTable(InventoryPlayer inventory, TileEntityTransmutationTable table) {
        this.table = table;
        player = inventory.player;
        addSlotToContainer(transmuteSlot = new Slot(input, 0, 83, 83) {

            @Override
            public boolean isItemValid(ItemStack stack) {
                return Transmutables.canTransmute(stack);
            }
        });
        for (int k = 0; k < 3; k++) for (int j = 0; j < 9; j++)
            addSlotToContainer(new Slot(inventory, j + k * 9 + 9, 8 + j * 18, 119 + k * 18));
        for (int k = 0; k < 9; k++) addSlotToContainer(new Slot(inventory, k, 8 + k * 18, 177));
        if (!player.worldObj.isRemote && !table.hasPossibilities()) table.reroll(player);
    }

    public TileEntityTransmutationTable table() {
        return table;
    }

    public Slot transmuteSlot() {
        return transmuteSlot;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player.worldObj.getBlock(table.xCoord, table.yCoord, table.zCoord) == ModBlocks.TRANSMUTATION_TABLE
            && player.getDistanceSq(table.xCoord + .5, table.yCoord + .5, table.zCoord + .5) <= 64;
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        super.onCraftMatrixChanged(inventory);
        if (!player.worldObj.isRemote && !table.hasPossibilities()) table.reroll(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack copy = null;
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        copy = stack.copy();
        if (index != 0) {
            if (!transmuteSlot.isItemValid(stack) || !mergeItemStack(stack, 0, 1, false)) return null;
        } else if (!mergeItemStack(stack, 1, 37, false)) return null;
        if (stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        if (stack.stackSize == copy.stackSize) return null;
        slot.onPickupFromSlot(player, stack);
        return copy;
    }

    /** A transmute button; the client's press arrives here through vanilla's enchanting-button packet. */
    @Override
    public boolean enchantItem(EntityPlayer player, int button) {
        return transmute(player, button);
    }

    /** Turns the slot's stack into an offer. Server side; true if it did. */
    public boolean transmute(EntityPlayer player, int button) {
        ItemStack from = transmuteSlot.getStack(), offer = table.getPossibility(button);
        if (player.worldObj.isRemote || from == null || offer == null || !table.hasPossibilities()) return false;
        if (player.experienceLevel < COST && !player.capabilities.isCreativeMode) return false;
        ItemStack to = offer.copy();
        double divisible = (double) from.getMaxStackSize() / to.getMaxStackSize();
        to.stackSize = Math.max((int) Math.floor(from.stackSize / divisible), 1);
        transmuteSlot.putStack(to);
        if (!player.capabilities.isCreativeMode) takeExperience(player, COST);
        table.postTransmute(player, from, to);
        return true;
    }

    /** Takes experience points, dropping levels as modern's negative experience does. */
    static void takeExperience(EntityPlayer player, int points) {
        int total = Math.round(player.experience * player.xpBarCap());
        for (int level = 0; level < player.experienceLevel; level++) total += barCap(level);
        player.experience = 0;
        player.experienceLevel = 0;
        player.experienceTotal = 0;
        player.addExperience(Math.max(total - points, 0));
    }

    private static int barCap(int level) {
        return level >= 30 ? 62 + (level - 30) * 7 : level >= 15 ? 17 + (level - 15) * 3 : 17;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (player.worldObj.isRemote) return;
        ItemStack stack = input.getStackInSlotOnClosing(0);
        if (stack != null && !player.inventory.addItemStackToInventory(stack))
            player.dropPlayerItemWithRandomChoice(stack, false);
    }
}
