package org.fentanylsolutions.mobrewind.common.item;

import java.util.function.BooleanSupplier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.material.Material;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.FillBucketEvent;

import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;

import cpw.mods.fml.common.eventhandler.Event;

/** Water and persistent animal commit together; retain hook-replaced slots and vetoed inventory payouts. */
public final class ItemPlatypusBucket extends Item {

    private static final ThreadLocal<Boolean> ACTING = new ThreadLocal<>();

    public ItemPlatypusBucket() {
        setMaxStackSize(1);
        setUnlocalizedName("platypus_bucket");
        setTextureName("mobrewind:platypus_bucket");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 0 ? Items.water_bucket.getIconFromDamage(0) : itemIcon;
    }

    public static boolean capture(EntityPlatypus p, EntityPlayer player, ItemStack stack) {
        if (!p.isEntityAlive() || stack == null || stack.getItem() != Items.water_bucket || stack.stackSize < 1)
            return false;
        if (p.worldObj.isRemote) return true;
        if (Boolean.TRUE.equals(ACTING.get())) return false;
        ACTING.set(true);
        try {
            ItemStack before = stack.copy();
            if (!p.allowed(
                Kind.CAPTURE,
                player,
                MathHelper.floor_double(p.posX),
                MathHelper.floor_double(p.posY),
                MathHelper.floor_double(p.posZ),
                stack) || !p.isEntityAlive()
                || player.worldObj != p.worldObj
                || !player.isEntityAlive()
                || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(before, stack)) return false;
            ItemStack filled = p.saveToBucket();
            if (!player.capabilities.isCreativeMode && stack.stackSize == 1)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, filled);
            else {
                int empty = -1;
                boolean already = false;
                for (int i = 0; i < player.inventory.mainInventory.length; i++) {
                    ItemStack present = player.inventory.mainInventory[i];
                    if (present == null && empty < 0) empty = i;
                    if (ItemStack.areItemStacksEqual(present, filled)) already = true;
                }
                if (!(player.capabilities.isCreativeMode && already)) {
                    if (empty >= 0) player.inventory.setInventorySlotContents(empty, filled);
                    else {
                        EntityItem drop = new EntityItem(p.worldObj, player.posX, player.posY, player.posZ, filled);
                        if (!p.worldObj.spawnEntityInWorld(drop) || drop.isDead
                            || !p.isEntityAlive()
                            || player.getHeldItem() != stack
                            || !ItemStack.areItemStacksEqual(before, stack)) {
                            drop.setDead();
                            return false;
                        }
                    }
                }
                if (!player.capabilities.isCreativeMode) --stack.stackSize;
            }
            p.playSound("game.neutral.swim", 1, 1);
            p.trace("BUCKET_CAPTURE");
            p.setDead();
            player.inventory.markDirty();
            return true;
        } finally {
            ACTING.remove();
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote || Boolean.TRUE.equals(ACTING.get())) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(w, p, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || !w.canMineBlock(p, hit.blockX, hit.blockY, hit.blockZ)) return stack;
        ItemStack before = stack.copy();
        FillBucketEvent event = new FillBucketEvent(p, stack, w, hit);
        ACTING.set(true);
        boolean canceled;
        try {
            canceled = MinecraftForge.EVENT_BUS.post(event);
        } finally {
            ACTING.remove();
        }
        if (p.getHeldItem() != stack) return p.getHeldItem();
        if (canceled || !ItemStack.areItemStacksEqual(before, stack)) return stack;
        if (event.getResult() == Event.Result.ALLOW)
            return p.capabilities.isCreativeMode || event.result == null ? stack : event.result;
        ForgeDirection f = ForgeDirection.getOrientation(hit.sideHit);
        boolean success = empty(
            w,
            p,
            stack,
            hit.blockX + f.offsetX,
            hit.blockY + f.offsetY,
            hit.blockZ + f.offsetZ,
            hit.sideHit);
        if (p.getHeldItem() != stack) return p.getHeldItem();
        return success && !p.capabilities.isCreativeMode ? new ItemStack(Items.bucket) : stack;
    }

    public boolean empty(World w, EntityPlayer p, ItemStack stack, int x, int y, int z, int side) {
        boolean held = p.getHeldItem() == stack;
        return empty(w, p, stack, x, y, z, side, () -> !held || p.getHeldItem() == stack);
    }

    private boolean empty(World w, EntityPlayer p, ItemStack stack, int x, int y, int z, int side,
        BooleanSupplier ownerFresh) {
        if (w.isRemote || Boolean.TRUE.equals(ACTING.get())
            || stack == null
            || stack.stackSize < 1
            || y < 1
            || y > 254
            || !w.checkChunksExist(x - 1, y, z - 1, x + 1, y + 1, z + 1)
            || !w.canMineBlock(p, x, y, z)
            || !p.canPlayerEdit(x, y, z, side, stack)) return false;
        Block original = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        if (original.getMaterial() != Material.water && !w.isAirBlock(x, y, z) && !original.isReplaceable(w, x, y, z)
            || w.getTileEntity(x, y, z) != null) return false;
        ItemStack before = stack.copy();
        BooleanSupplier fresh = () -> ownerFresh.getAsBoolean() && p.isEntityAlive()
            && p.worldObj == w
            && ItemStack.areItemStacksEqual(before, stack);
        ACTING.set(true);
        try {
            EntityPlatypus animal = new EntityPlatypus(w);
            animal.loadFromBucket(stack);
            animal.setLocationAndAngles(x + .5, y, z + .5, p.rotationYaw, 0);
            if (!animal.allowed(Kind.RELEASE, p, x, y, z, stack) || !fresh.getAsBoolean()
                || w.getBlock(x, y, z) != original
                || w.getBlockMetadata(x, y, z) != meta
                || !w.getCollidingBoundingBoxes(animal, animal.boundingBox)
                    .isEmpty())
                return false;
            BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(w, x, y, z);
            boolean changed = !w.provider.isHellWorld && original.getMaterial() != Material.water;
            if (changed && !w.setBlock(x, y, z, Blocks.flowing_water, 0, 2)) return false;
            boolean denied = ForgeEventFactory.onPlayerBlockPlace(p, snapshot, ForgeDirection.getOrientation(side))
                .isCanceled();
            if (denied || !fresh.getAsBoolean()
                || !sameFluid(w, x, y, z, changed, original, meta)
                || !w.spawnEntityInWorld(animal)) {
                animal.setDead();
                rollback(w, x, y, z, changed, snapshot);
                return false;
            }
            if (!fresh.getAsBoolean() || animal.isDead
                || animal.worldObj != w
                || animal.getDistanceSq(x + .5, y, z + .5) > .01
                || !sameFluid(w, x, y, z, changed, original, meta)) {
                animal.setDead();
                rollback(w, x, y, z, changed, snapshot);
                return false;
            }
            if (changed) {
                if (original.getMaterial() != Material.air && !original.getMaterial()
                    .isLiquid()) original.dropBlockAsItem(w, x, y, z, meta, 0);
                w.notifyBlockChange(x, y, z, Blocks.flowing_water);
                w.markBlockForUpdate(x, y, z);
            } else if (w.provider.isHellWorld) w.playSoundEffect(x + .5, y + .5, z + .5, "random.fizz", .5F, 2.6F);
            animal.trace("BUCKET_RELEASE");
            return true;
        } finally {
            ACTING.remove();
        }
    }

    private static boolean sameFluid(World w, int x, int y, int z, boolean changed, Block original, int meta) {
        return changed ? w.getBlock(x, y, z) == Blocks.flowing_water && w.getBlockMetadata(x, y, z) == 0
            : w.getBlock(x, y, z) == original && w.getBlockMetadata(x, y, z) == meta;
    }

    private static void rollback(World w, int x, int y, int z, boolean changed, BlockSnapshot snapshot) {
        if (changed && w.getBlock(x, y, z) == Blocks.flowing_water && w.getBlockMetadata(x, y, z) == 0)
            snapshot.restore(true, false);
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                IInventory inventory = (IInventory) source.getBlockTileEntity();
                int slot = -1;
                for (int i = 0; i < inventory.getSizeInventory(); i++) if (inventory.getStackInSlot(i) == stack) {
                    slot = i;
                    break;
                }
                if (slot < 0) return stack;
                final int index = slot;
                EnumFacing f = BlockDispenser.func_149937_b(source.getBlockMetadata());
                WorldServer w = (WorldServer) source.getWorld();
                boolean ok = empty(
                    w,
                    FakePlayerFactory.getMinecraft(w),
                    stack,
                    source.getXInt() + f.getFrontOffsetX(),
                    source.getYInt() + f.getFrontOffsetY(),
                    source.getZInt() + f.getFrontOffsetZ(),
                    source.getBlockMetadata() & 7,
                    () -> w.getTileEntity(source.getXInt(), source.getYInt(), source.getZInt()) == inventory
                        && inventory.getStackInSlot(index) == stack);
                ItemStack current = inventory.getStackInSlot(index);
                if (current != stack) return current == null ? new ItemStack(ItemPlatypusBucket.this, 0) : current;
                return ok ? new ItemStack(Items.bucket) : stack;
            }
        });
    }
}
