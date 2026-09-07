package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.material.Material;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.FillBucketEvent;

import org.fentanylsolutions.mobrewind.api.straddler.StraddlerEvent;
import org.fentanylsolutions.mobrewind.common.entity.EntityStradpole;

import cpw.mods.fml.common.eventhandler.Event;

/** Atomic lava placement + persistent larva release, including ordinary Forge bucket/place gates. */
public final class ItemStradpoleBucket extends Item {

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 0 ? Items.lava_bucket.getIconFromDamage(0) : itemIcon;
    }

    private static final ThreadLocal<Boolean> RELEASING = new ThreadLocal<>();

    public ItemStradpoleBucket() {
        setMaxStackSize(1);
        setUnlocalizedName("stradpole_bucket");
        setTextureName("mobrewind:stradpole_bucket");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || Boolean.TRUE.equals(RELEASING.get())) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || !world.canMineBlock(player, hit.blockX, hit.blockY, hit.blockZ)) return stack;
        FillBucketEvent event = new FillBucketEvent(player, stack, world, hit);
        ItemStack beforeEvent = stack.copy();
        RELEASING.set(true);
        try {
            if (MinecraftForge.EVENT_BUS.post(event)) return stack;
        } finally {
            RELEASING.remove();
        }
        if (player.getHeldItem() != stack || !ItemStack.areItemStacksEqual(stack, beforeEvent) || stack.stackSize < 1)
            return stack;
        if (event.getResult() == Event.Result.ALLOW)
            return player.capabilities.isCreativeMode || event.result == null ? stack : event.result;
        ForgeDirection face = ForgeDirection.getOrientation(hit.sideHit);
        boolean success = empty(
            world,
            player,
            stack,
            hit.blockX + face.offsetX,
            hit.blockY + face.offsetY,
            hit.blockZ + face.offsetZ,
            hit.sideHit);
        return success && !player.capabilities.isCreativeMode ? new ItemStack(Items.bucket) : stack;
    }

    public boolean empty(World world, EntityPlayer player, ItemStack stack, int x, int y, int z, int side) {
        if (world.isRemote || Boolean.TRUE.equals(RELEASING.get())
            || y < 1
            || y > 254
            || !world.blockExists(x, y, z)
            || !world.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, side, stack)
            || stack.stackSize < 1) return false;
        ItemStack before = stack.copy();
        boolean held = player.getHeldItem() == stack;
        Block original = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        if (!world.isAirBlock(x, y, z) && original.getMaterial() != Material.lava
            || world.getTileEntity(x, y, z) != null) return false;
        RELEASING.set(true);
        try {
            EntityStradpole pole = new EntityStradpole(world);
            pole.setLocationAndAngles(x + .5, y, z + .5, player.rotationYaw, 0);
            pole.loadFromBucket(stack);
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.RELEASE, pole, player))
                || !fresh(player, stack, before, held, world)
                || world.getBlock(x, y, z) != original
                || world.getBlockMetadata(x, y, z) != metadata
                || !world.getCollidingBoundingBoxes(pole, pole.boundingBox)
                    .isEmpty())
                return false;
            BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(world, x, y, z);
            boolean changed = original.getMaterial() != Material.lava;
            if (changed && !world.setBlock(x, y, z, Blocks.flowing_lava, 0, 2)) return false;
            boolean placed = !ForgeEventFactory
                .onPlayerBlockPlace(player, snapshot, ForgeDirection.getOrientation(side))
                .isCanceled();
            if (!placed || !fresh(player, stack, before, held, world)
                || world.getBlock(x, y, z)
                    .getMaterial() != Material.lava
                || !world.spawnEntityInWorld(pole)) {
                if (changed && world.getBlock(x, y, z) == Blocks.flowing_lava && world.getBlockMetadata(x, y, z) == 0)
                    snapshot.restore(true, false);
                return false;
            }
            if (!fresh(player, stack, before, held, world) || world.getBlock(x, y, z)
                .getMaterial() != Material.lava
                || pole.isDead
                || pole.worldObj != world
                || pole.getDistanceSq(x + .5, y, z + .5) > .01) {
                pole.setDead();
                if (changed && world.getBlock(x, y, z) == Blocks.flowing_lava && world.getBlockMetadata(x, y, z) == 0)
                    snapshot.restore(true, false);
                return false;
            }
            world.notifyBlockChange(x, y, z, world.getBlock(x, y, z));
            world.markBlockForUpdate(x, y, z);
            pole.trace("BUCKET_RELEASE", "persistent");
            return true;
        } finally {
            RELEASING.remove();
        }
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                WorldServer world = (WorldServer) source.getWorld();
                EnumFacing f = BlockDispenser.func_149937_b(source.getBlockMetadata());
                return empty(
                    world,
                    FakePlayerFactory.getMinecraft(world),
                    stack,
                    source.getXInt() + f.getFrontOffsetX(),
                    source.getYInt() + f.getFrontOffsetY(),
                    source.getZInt() + f.getFrontOffsetZ(),
                    source.getBlockMetadata() & 7) ? new ItemStack(Items.bucket) : stack;
            }
        });
    }

    private static boolean fresh(EntityPlayer player, ItemStack stack, ItemStack before, boolean held, World world) {
        return player.worldObj == world && player.isEntityAlive()
            && ItemStack.areItemStacksEqual(stack, before)
            && (!held || player.getHeldItem() == stack);
    }
}
