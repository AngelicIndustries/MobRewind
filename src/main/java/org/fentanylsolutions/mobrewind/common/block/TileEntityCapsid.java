/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.BlockSnapshot;

import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry.Recipe;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;

/** One-stack rising inventory. Server owns transactions; clients receive tile snapshots, never inventory writes. */
public final class TileEntityCapsid extends TileEntity implements ISidedInventory {

    private ItemStack stack;
    private int revision, transformTime;
    private boolean acting, transferred, rareSound;
    public int ticksExisted;
    public float prevFloatUpProgress, floatUpProgress, prevYawSwitchProgress, yawSwitchProgress;
    public boolean vibratingThisTick;

    @Override
    public void updateEntity() {
        ticksExisted++;
        prevFloatUpProgress = floatUpProgress;
        prevYawSwitchProgress = yawSwitchProgress;
        if (worldObj.isRemote) return;
        if (acting || !current()) return;
        boolean wasVibrating = vibratingThisTick;
        vibratingThisTick = false;
        if (stack != null && stack.stackSize > 0) {
            TileEntity upper = worldObj.blockExists(xCoord, yCoord + 1, zCoord)
                ? worldObj.getTileEntity(xCoord, yCoord + 1, zCoord)
                : null;
            if (upper instanceof IInventory) {
                if (floatUpProgress >= 1) {
                    transfer((IInventory) upper);
                    floatUpProgress = yawSwitchProgress = 0;
                } else {
                    float target = upper instanceof TileEntityCapsid
                        ? MathHelper.wrapAngleTo180_float(((TileEntityCapsid) upper).getBlockAngle() - getBlockAngle())
                        : 0;
                    floatUpProgress += .05F;
                    yawSwitchProgress += target * .1F;
                }
            } else floatUpProgress = 0;
            if (stack != null && stack.getItem() == Items.ender_eye
                && EnderiophageRegistry.rod(worldObj, xCoord, yCoord - 1, zCoord)) {
                vibratingThisTick = true;
                if (transformTime > 20) convert();
            } else if (stack != null && worldObj.getBlock(xCoord, yCoord + 1, zCoord) != ModBlocks.CAPSID) {
                Recipe recipe = EnderiophageRegistry.recipe(stack);
                if (recipe != null) {
                    floatUpProgress = 0;
                    vibratingThisTick = true;
                    if (transformTime == 1 && worldObj.rand.nextInt(100) == 0) {
                        rareSound = true;
                        worldObj.playSoundEffect(
                            xCoord + .5,
                            yCoord + .5,
                            zCoord + .5,
                            "mobrewind:mosquito_capsid_convert",
                            1,
                            1);
                    }
                    if (transformTime > (rareSound ? Math.max(160, recipe.ticks) : recipe.ticks)) craft(recipe);
                }
            }
        }
        if (vibratingThisTick) transformTime++;
        else {
            transformTime = 0;
            rareSound = false;
        }
        if (vibratingThisTick || prevFloatUpProgress != floatUpProgress
            || prevYawSwitchProgress != yawSwitchProgress
            || wasVibrating != vibratingThisTick) {
            markDirty();
            if (ticksExisted % 4 == 0 || wasVibrating != vibratingThisTick) sync();
        }
    }

    private boolean current() {
        return worldObj != null && !isInvalid()
            && worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.CAPSID
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    private boolean unchanged(int rev, ItemStack copy) {
        return current() && revision == rev && ItemStack.areItemStacksEqual(stack, copy);
    }

    private boolean permit(Kind k, ItemStack s) {
        return EnderiophageRegistry.permit(k, worldObj, null, null, xCoord, yCoord, zCoord, s);
    }

    private void transfer(IInventory target) {
        if (stack == null || acting) return;
        EnderiophageWorldData data = EnderiophageWorldData.get(worldObj);
        if (!data.lock(xCoord, yCoord, zCoord)) return;
        if (!data.lock(xCoord, yCoord + 1, zCoord)) {
            data.unlock(xCoord, yCoord, zCoord);
            return;
        }
        acting = true;
        try {
            ItemStack paid = stack.copy();
            int rev = revision;
            if (!permit(Kind.CAPSID_TRANSFER, paid) || !unchanged(rev, paid)
                || worldObj.getTileEntity(xCoord, yCoord + 1, zCoord) != target) return;
            int[] slots;
            if (target instanceof ISidedInventory) slots = ((ISidedInventory) target).getAccessibleSlotsFromSide(1);
            else {
                slots = new int[target.getSizeInventory()];
                for (int i = 0; i < slots.length; i++) slots[i] = i;
            }
            Map<Integer, ItemStack> before = new LinkedHashMap<>(), after = new LinkedHashMap<>();
            int remaining = paid.stackSize;
            for (int slot : slots) {
                if (slot < 0 || slot >= target.getSizeInventory()
                    || before.containsKey(slot)
                    || !target.isItemValidForSlot(slot, paid.copy())
                    || target instanceof ISidedInventory
                        && !((ISidedInventory) target).canInsertItem(slot, paid.copy(), 1))
                    continue;
                ItemStack old = target.getStackInSlot(slot);
                if (old != null && !same(old, paid)) continue;
                int capacity = Math.min(target.getInventoryStackLimit(), paid.getMaxStackSize())
                    - (old == null ? 0 : old.stackSize), amount = Math.min(remaining, Math.max(0, capacity));
                if (amount <= 0) continue;
                before.put(slot, old == null ? null : old.copy());
                ItemStack next = paid.copy();
                next.stackSize = amount + (old == null ? 0 : old.stackSize);
                after.put(slot, next);
                remaining -= amount;
                if (remaining == 0) break;
            }
            if (remaining != 0 || !unchanged(rev, paid) || worldObj.getTileEntity(xCoord, yCoord + 1, zCoord) != target)
                return;
            for (Map.Entry<Integer, ItemStack> e : before.entrySet())
                if (!ItemStack.areItemStacksEqual(e.getValue(), target.getStackInSlot(e.getKey()))) return;
            // Reserve the source before destination setters can invoke break/reentry callbacks.
            stack = null;
            revision++;
            sync();
            for (Map.Entry<Integer, ItemStack> e : after.entrySet()) target.setInventorySlotContents(
                e.getKey(),
                e.getValue()
                    .copy());
            target.markDirty();
        } finally {
            acting = false;
            data.unlock(xCoord, yCoord + 1, zCoord);
            data.unlock(xCoord, yCoord, zCoord);
        }
    }

    public static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (p.isSneaking()
            || held != null && held.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.CAPSID))
            return false;
        if (worldObj.isRemote) return true;
        if (acting) return false;
        EnderiophageWorldData data = EnderiophageWorldData.get(worldObj);
        if (!data.lock(xCoord, yCoord, zCoord)) return false;
        acting = true;
        try {
            ItemStack old = stack == null ? null : stack.copy(), hand = held == null ? null : held.copy();
            int rev = revision, slot = p.inventory.currentItem;
            boolean creative = p.capabilities.isCreativeMode;
            boolean insert = held != null && held.stackSize > 0
                && (old == null || same(old, held) && old.stackSize < Math.min(64, old.getMaxStackSize()));
            if (!insert && old == null) return false;
            if (!EnderiophageRegistry.permit(
                insert ? Kind.CAPSID_INSERT : Kind.CAPSID_EXTRACT,
                worldObj,
                p,
                null,
                xCoord,
                yCoord,
                zCoord,
                held) || !unchanged(rev, old)
                || !p.isEntityAlive()
                || p.worldObj != worldObj
                || p.inventory.currentItem != slot
                || p.getHeldItem() != held
                || !ItemStack.areItemStacksEqual(hand, held)
                || creative != p.capabilities.isCreativeMode) return false;
            if (insert) {
                ItemStack next = old == null ? held.copy() : old;
                next.stackSize = old == null ? 1 : old.stackSize + 1;
                if (!creative) {
                    held.stackSize--;
                    if (held.stackSize == 0) p.inventory.setInventorySlotContents(slot, null);
                    p.inventory.markDirty();
                }
                setInventorySlotContents(0, next);
            } else {
                setInventorySlotContents(0, null);
                EnderiophageWorldData.queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, old);
            }
            return true;
        } finally {
            acting = false;
            data.unlock(xCoord, yCoord, zCoord);
        }
    }

    private void craft(Recipe recipe) {
        if (acting || stack == null) return;
        acting = true;
        try {
            ItemStack before = stack.copy();
            int rev = revision;
            if (!permit(Kind.RECIPE, before) || !unchanged(rev, before) || !recipe.matches(stack)) return;
            ItemStack rest = before.copy();
            rest.stackSize--;
            setInventorySlotContents(0, recipe.result());
            if (rest.stackSize > 0)
                EnderiophageWorldData.queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, rest);
            transformTime = 0;
            rareSound = false;
        } finally {
            acting = false;
        }
    }

    private void convert() {
        if (acting || stack == null) return;
        EnderiophageWorldData data = EnderiophageWorldData.get(worldObj);
        if (!data.lock(xCoord, yCoord, zCoord)) return;
        if (!data.lock(xCoord, yCoord - 1, zCoord)) {
            data.unlock(xCoord, yCoord, zCoord);
            return;
        }
        acting = true;
        try {
            ItemStack before = stack.copy();
            int rev = revision;
            Block rod = worldObj.getBlock(xCoord, yCoord - 1, zCoord);
            int meta = worldObj.getBlockMetadata(xCoord, yCoord - 1, zCoord);
            if (!permit(Kind.CAPSID_CONVERT, before) || !unchanged(rev, before)
                || worldObj.getBlock(xCoord, yCoord - 1, zCoord) != rod
                || worldObj.getBlockMetadata(xCoord, yCoord - 1, zCoord) != meta
                || !EnderiophageRegistry.rod(worldObj, xCoord, yCoord - 1, zCoord)) return;
            BlockSnapshot top = BlockSnapshot.getBlockSnapshot(worldObj, xCoord, yCoord, zCoord);
            transferred = true;
            stack = null;
            revision++;
            if (!worldObj.setBlockToAir(xCoord, yCoord, zCoord)) {
                stack = before;
                transferred = false;
                sync();
                return;
            }
            if (!worldObj.setBlockToAir(xCoord, yCoord - 1, zCoord)) {
                if (worldObj.isAirBlock(xCoord, yCoord, zCoord)) top.restore(true, false);
                else {
                    EnderiophageWorldData.queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, before);
                    EnderiophageWorldData
                        .queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, new ItemStack(ModBlocks.CAPSID));
                }
                return;
            }
            EntityEnderiophage phage = new EntityEnderiophage(worldObj);
            phage.setPosition(xCoord + .5, yCoord - 1, zCoord + .5);
            phage.setVariant(0);
            EnderiophageWorldData.queuePhage(phage, Kind.CAPSID_CONVERT);
            // Only one eye is a reagent. Extra eyes are returned, not silently destroyed like the source.
            before.stackSize--;
            if (before.stackSize > 0)
                EnderiophageWorldData.queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, before);
            data.deliver(worldObj);
        } finally {
            acting = false;
            data.unlock(xCoord, yCoord - 1, zCoord);
            data.unlock(xCoord, yCoord, zCoord);
        }
    }

    public void onRemoved() {
        if (transferred || worldObj.isRemote || worldObj.restoringBlockSnapshots) return;
        transferred = true;
        ItemStack paid = stack;
        stack = null;
        revision++;
        if (paid != null) EnderiophageWorldData.queueItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, paid);
    }

    public float getBlockAngle() {
        return (getBlockMetadata() & 3) * 90F;
    }

    public int getTransformTime() {
        return transformTime;
    }

    private void sync() {
        markDirty();
        if (worldObj != null && !worldObj.isRemote && current()) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot == 0 ? stack : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot != 0 || amount <= 0 || stack == null || acting) return null;
        ItemStack result = stack.splitStack(Math.min(amount, stack.stackSize));
        if (stack.stackSize == 0) stack = null;
        revision++;
        transformTime = 0;
        sync();
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack value) {
        if (slot != 0) return;
        stack = value == null || value.stackSize <= 0 ? null : value.copy();
        if (stack != null) stack.stackSize = Math.min(stack.stackSize, Math.min(64, stack.getMaxStackSize()));
        revision++;
        transformTime = 0;
        rareSound = false;
        sync();
    }

    @Override
    public String getInventoryName() {
        return "container.mobrewind.capsid";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return current() && p.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == 0 && s != null && s.stackSize > 0;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return !acting && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        if (stack != null) {
            NBTTagCompound item = new NBTTagCompound();
            stack.writeToNBT(item);
            NBTTagList list = new NBTTagList();
            item.setByte("Slot", (byte) 0);
            list.appendTag(item);
            n.setTag("Items", list);
        }
        n.setInteger("TransformTime", transformTime);
        n.setBoolean("RareSound", rareSound);
        n.setFloat("FloatUp", floatUpProgress);
        n.setFloat("YawSwitch", yawSwitchProgress);
        n.setBoolean("Vibrating", vibratingThisTick);
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        NBTTagList list = n.getTagList("Items", 10);
        stack = list.tagCount() > 0 ? ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(0)) : null;
        transformTime = MathHelper.clamp_int(n.getInteger("TransformTime"), 0, 10000);
        rareSound = n.getBoolean("RareSound");
        floatUpProgress = MathHelper.clamp_float(n.getFloat("FloatUp"), 0, 1.1F);
        yawSwitchProgress = n.getFloat("YawSwitch");
        vibratingThisTick = n.getBoolean("Vibrating");
        revision++;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound n = new NBTTagCompound();
        writeToNBT(n);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, n);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 2, zCoord + 1);
    }
}
