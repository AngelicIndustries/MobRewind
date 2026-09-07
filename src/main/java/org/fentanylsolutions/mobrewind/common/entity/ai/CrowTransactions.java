package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.api.crow.CrowRegistry;
import org.fentanylsolutions.mobrewind.api.crow.CrowTransferEvent;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrow;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Freshly validated, sided inventory and crop transactions. Caller never clears a failed transfer. */
public final class CrowTransactions {

    public static int frameSide(int direction) {
        return new int[] { 3, 4, 2, 5 }[direction & 3];
    }

    public static ChunkCoordinates backing(EntityItemFrame frame) {
        return new ChunkCoordinates(frame.field_146063_b, frame.field_146064_c, frame.field_146062_d);
    }

    public static boolean filter(ItemStack display, ItemStack held) {
        return display != null && held != null
            && held.stackSize > 0
            && display.getItem() == held.getItem()
            && display.getItemDamage() == held.getItemDamage();
    }

    private static IInventory inventory(EntityCrow bird, EntityItemFrame frame) {
        if (frame == null || frame.isDead
            || frame.worldObj != bird.worldObj
            || !filter(frame.getDisplayedItem(), bird.getHeldItem())) return null;
        ChunkCoordinates p = backing(frame);
        if (!bird.worldObj.blockExists(p.posX, p.posY, p.posZ)) return null;
        TileEntity tile = bird.worldObj.getTileEntity(p.posX, p.posY, p.posZ);
        return tile instanceof IInventory && !tile.isInvalid() ? (IInventory) tile : null;
    }

    private static int[] slots(IInventory inv, int side) {
        if (inv instanceof ISidedInventory) return ((ISidedInventory) inv).getAccessibleSlotsFromSide(side);
        int[] slots = new int[inv.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    private static boolean canInsert(IInventory inv, int slot, int side, ItemStack held) {
        return slot >= 0 && slot < inv.getSizeInventory()
            && inv.isItemValidForSlot(slot, held)
            && (!(inv instanceof ISidedInventory) || ((ISidedInventory) inv).canInsertItem(slot, held, side));
    }

    private static int room(IInventory inv, int slot, ItemStack held) {
        ItemStack old = inv.getStackInSlot(slot);
        if (old != null && (!old.isItemEqual(held) || !ItemStack.areItemStackTagsEqual(old, held))) return 0;
        return Math
            .max(0, Math.min(inv.getInventoryStackLimit(), held.getMaxStackSize()) - (old == null ? 0 : old.stackSize));
    }

    public static boolean accepts(EntityCrow bird, EntityItemFrame frame) {
        IInventory inv = inventory(bird, frame);
        if (inv == null) return false;
        int side = frameSide(frame.hangingDirection);
        for (int slot : slots(inv, side))
            if (canInsert(inv, slot, side, bird.getHeldItem()) && room(inv, slot, bird.getHeldItem()) > 0) return true;
        return false;
    }

    public static int deposit(EntityCrow bird, EntityItemFrame frame) {
        if (bird.worldObj.isRemote || !bird.free()
            || bird.isSitting()
            || bird.isInLove()
            || bird.getCommand() != 3
            || frame == null
            || bird.getDistanceSqToEntity(frame) >= 4
            || !bird.clearLine(frame.posX, frame.posY, frame.posZ)) return 0;
        IInventory inv = inventory(bird, frame);
        if (inv == null) return 0;
        ChunkCoordinates p = backing(frame);
        int direction = frame.hangingDirection;
        ItemStack held = bird.getHeldItem()
            .copy(),
            display = frame.getDisplayedItem()
                .copy();
        if (MinecraftForge.EVENT_BUS
            .post(new CrowTransferEvent(bird, CrowTransferEvent.Kind.DEPOSIT, frame, inv, p, held))
            || inventory(bird, frame) != inv
            || frame.hangingDirection != direction
            || !backing(frame).equals(p)
            || !ItemStack.areItemStacksEqual(bird.getHeldItem(), held)
            || !ItemStack.areItemStacksEqual(frame.getDisplayedItem(), display)
            || !bird.free()
            || bird.isSitting()
            || bird.isInLove()
            || bird.getCommand() != 3
            || bird.getDistanceSqToEntity(frame) >= 4
            || !bird.clearLine(frame.posX, frame.posY, frame.posZ)) return 0;
        int remaining = held.stackSize, side = frameSide(direction);
        for (int slot : slots(inv, side)) {
            if (remaining <= 0) break;
            if (!canInsert(inv, slot, side, held)) continue;
            int count = Math.min(remaining, room(inv, slot, held));
            if (count <= 0) continue;
            ItemStack old = inv.getStackInSlot(slot), next = old == null ? held.copy() : old.copy();
            int previousCount = old == null ? 0 : old.stackSize;
            next.stackSize = previousCount + count;
            inv.setInventorySlotContents(slot, next);
            ItemStack actual = inv.getStackInSlot(slot);
            int accepted = actual != null && actual.isItemEqual(held) && ItemStack.areItemStackTagsEqual(actual, held)
                ? Math.max(0, Math.min(count, actual.stackSize - previousCount))
                : 0;
            remaining -= accepted;
            // Commit each accepted slot before another provider callback, so later exceptions cannot duplicate it.
            ItemStack rest = held.copy();
            rest.stackSize = remaining;
            bird.setCurrentItemOrArmor(0, remaining == 0 ? null : rest);
        }
        if (remaining < held.stackSize) {
            inv.markDirty();
            bird.peck();
            bird.trace("DEPOSIT");
        }
        return held.stackSize - remaining;
    }

    public static boolean peckCrop(EntityCrow bird, ChunkCoordinates p) {
        if (!(bird.worldObj instanceof WorldServer) || p == null
            || bird.isTamed()
            || bird.isChild()
            || !MobConfig.crowsStealCrops
            || !bird.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
            || !bird.worldObj.blockExists(p.posX, p.posY, p.posZ)
            || bird.getDistanceSq(p.posX + .5, p.posY + .5, p.posZ + .5) > 4) return false;
        WorldServer w = (WorldServer) bird.worldObj;
        CrowRegistry.Crop crop = CrowRegistry.crop(w, p.posX, p.posY, p.posZ);
        if (crop == null) return false;
        MovingObjectPosition ray = w.func_147447_a(
            Vec3.createVectorHelper(bird.posX, bird.posY + bird.getEyeHeight(), bird.posZ),
            Vec3.createVectorHelper(p.posX + .5, p.posY + .3, p.posZ + .5),
            false,
            false,
            false);
        // Crops have no collision box. A missing ray is clear; an intervening solid block is not.
        if (ray != null && (ray.blockX != p.posX || ray.blockY != p.posY || ray.blockZ != p.posZ)) return false;
        Block block = w.getBlock(p.posX, p.posY, p.posZ);
        int meta = w.getBlockMetadata(p.posX, p.posY, p.posZ);
        if (!block.canEntityDestroy(w, p.posX, p.posY, p.posZ, bird)) return false;
        if (MinecraftForge.EVENT_BUS.post(new CrowTransferEvent(bird, CrowTransferEvent.Kind.CROP, null, null, p, null))
            || MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(p.posX, p.posY, p.posZ, w, block, meta, FakePlayerFactory.getMinecraft(w)))
            || w.getBlock(p.posX, p.posY, p.posZ) != block
            || w.getBlockMetadata(p.posX, p.posY, p.posZ) != meta
            || !w.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
            || !MobConfig.crowsStealCrops
            || bird.isTamed()) return false;
        int next = crop.peckMetadata(w, p.posX, p.posY, p.posZ);
        if (next >= 0) return next < meta && w.setBlockMetadataWithNotify(p.posX, p.posY, p.posZ, next, 3);
        List<EntityItem> spawned = new ArrayList<>();
        ArrayList<ItemStack> drops = block.getDrops(w, p.posX, p.posY, p.posZ, meta, 0);
        float chance = net.minecraftforge.event.ForgeEventFactory.fireBlockHarvesting(
            drops,
            w,
            block,
            p.posX,
            p.posY,
            p.posZ,
            meta,
            0,
            1,
            false,
            FakePlayerFactory.getMinecraft(w));
        if (w.getBlock(p.posX, p.posY, p.posZ) != block || w.getBlockMetadata(p.posX, p.posY, p.posZ) != meta)
            return false;
        for (ItemStack stack : drops) {
            if (stack == null || stack.stackSize <= 0
                || bird.getRNG()
                    .nextFloat() > chance)
                continue;
            EntityItem item = new EntityItem(w, p.posX + .5, p.posY + .2, p.posZ + .5, stack.copy());
            item.delayBeforeCanPickup = 10;
            if (!w.spawnEntityInWorld(item)) {
                for (EntityItem previous : spawned) previous.setDead();
                return false;
            }
            spawned.add(item);
        }
        if (w.getBlock(p.posX, p.posY, p.posZ) != block || w.getBlockMetadata(p.posX, p.posY, p.posZ) != meta
            || !w.setBlockToAir(p.posX, p.posY, p.posZ)) {
            for (EntityItem previous : spawned) previous.setDead();
            return false;
        }
        bird.trace("CROP");
        return true;
    }

    private CrowTransactions() {}
}
