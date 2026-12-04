/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.material.Material;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.EntityLiving;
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

import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.Bucketable;

/**
 * Alex's Mobs' {@code MobBucketItem}: a bucket of water with a {@link Bucketable} mob in it. Emptied on a block or
 * from a dispenser it places the water and lets the mob out as it was; the water and the mob go in together, and a
 * cancelled placement keeps the bucket full.
 */
public final class ItemMobBucket extends Item {

    private final Function<World, ? extends EntityLiving> mob;
    private final boolean water;

    public ItemMobBucket(String name, Function<World, ? extends EntityLiving> mob) {
        this(name, mob, true);
    }

    /** A bucket that releases its mob into open air, leaving no water, for mobs that live out of it. */
    public ItemMobBucket(String name, Function<World, ? extends EntityLiving> mob, boolean water) {
        this.mob = mob;
        this.water = water;
        setMaxStackSize(1);
        setUnlocalizedName(name);
        setTextureName("mobrewind:" + name);
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || !world.canMineBlock(player, hit.blockX, hit.blockY, hit.blockZ)) return stack;
        FillBucketEvent event = new FillBucketEvent(player, stack, world, hit);
        if (MinecraftForge.EVENT_BUS.post(event)) return stack;
        if (event.getResult() == Event.Result.ALLOW)
            return player.capabilities.isCreativeMode ? stack : event.result == null ? stack : event.result;
        ForgeDirection d = ForgeDirection.getOrientation(hit.sideHit);
        boolean success = empty(
            world,
            player,
            stack,
            hit.blockX + d.offsetX,
            hit.blockY + d.offsetY,
            hit.blockZ + d.offsetZ,
            hit.sideHit);
        return success && !player.capabilities.isCreativeMode ? new ItemStack(Items.bucket) : stack;
    }

    public boolean empty(World world, EntityPlayer player, ItemStack stack, int x, int y, int z, int side) {
        if (world.isRemote || y < 1
            || y > 254
            || !world.blockExists(x, y, z)
            || !world.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        Block original = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        if (original.getMaterial() != Material.water && !world.isAirBlock(x, y, z)
            && !original.isReplaceable(world, x, y, z)) return false;
        if (world.getTileEntity(x, y, z) != null) return false;
        EntityLiving released = mob.apply(world);
        released.setLocationAndAngles(x + .5, y, z + .5, world.rand.nextFloat() * 360, 0);
        ((Bucketable) released).loadFromBucket(stack);
        if (!world.getCollidingBoundingBoxes(released, released.boundingBox)
            .isEmpty()) return false;
        BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        boolean changed = water && !world.provider.isHellWorld;
        if (changed && !world.setBlock(x, y, z, Blocks.flowing_water, 0, 2) && original.getMaterial() != Material.water)
            return false;
        if (ForgeEventFactory.onPlayerBlockPlace(player, snapshot, ForgeDirection.getOrientation(side))
            .isCanceled()) {
            if (changed) snapshot.restore(true, false);
            return false;
        }
        if (!world.spawnEntityInWorld(released)) {
            if (changed) snapshot.restore(true, false);
            return false;
        }
        if (changed) {
            if (original.getMaterial() != Material.air && !original.getMaterial()
                .isLiquid()) original.dropBlockAsItem(world, x, y, z, metadata, 0);
            world.notifyBlockChange(x, y, z, Blocks.flowing_water);
            world.markBlockForUpdate(x, y, z);
        } else if (water) world.playSoundEffect(x + .5, y + .5, z + .5, "random.fizz", .5F, 2.6F);
        return true;
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing face = BlockDispenser.func_149937_b(source.getBlockMetadata());
                WorldServer world = (WorldServer) source.getWorld();
                return empty(
                    world,
                    FakePlayerFactory.getMinecraft(world),
                    stack,
                    source.getXInt() + face.getFrontOffsetX(),
                    source.getYInt() + face.getFrontOffsetY(),
                    source.getZInt() + face.getFrontOffsetZ(),
                    source.getBlockMetadata() & 7) ? new ItemStack(Items.bucket) : stack;
            }
        });
    }
}
