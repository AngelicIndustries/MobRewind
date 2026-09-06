package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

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
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.FillBucketEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityLobster;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Water placement and lobster release commit together; cancellation never consumes the bucket. */
public final class ItemLobsterBucket extends Item {

    public ItemLobsterBucket() {
        setMaxStackSize(1);
        setUnlocalizedName("lobster_bucket");
        setTextureName("mobrewind:lobster_bucket");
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
        EntityLobster lobster = new EntityLobster(world);
        lobster.setLocationAndAngles(x + .5, y, z + .5, world.rand.nextFloat() * 360, 0);
        lobster.loadFromBucket(stack);
        if (!world.getCollidingBoundingBoxes(lobster, lobster.boundingBox)
            .isEmpty()) return false;
        BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        boolean changed = !world.provider.isHellWorld;
        if (changed && !world.setBlock(x, y, z, Blocks.flowing_water, 0, 2) && original.getMaterial() != Material.water)
            return false;
        if (ForgeEventFactory.onPlayerBlockPlace(player, snapshot, ForgeDirection.getOrientation(side))
            .isCanceled()) {
            if (changed) snapshot.restore(true, false);
            return false;
        }
        if (!world.spawnEntityInWorld(lobster)) {
            if (changed) snapshot.restore(true, false);
            return false;
        }
        if (changed) {
            if (original.getMaterial() != Material.air && !original.getMaterial()
                .isLiquid()) original.dropBlockAsItem(world, x, y, z, metadata, 0);
            world.notifyBlockChange(x, y, z, Blocks.flowing_water);
            world.markBlockForUpdate(x, y, z);
        } else world.playSoundEffect(x + .5, y + .5, z + .5, "random.fizz", .5F, 2.6F);
        lobster.trace("BUCKET_RELEASE", "variant=" + lobster.getVariant());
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

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("BucketVariantTag", 99))
            lines.add(
                net.minecraft.util.EnumChatFormatting.GRAY.toString() + net.minecraft.util.EnumChatFormatting.ITALIC
                    + StatCollector.translateToLocal(
                        "entity.mobrewind.lobster.variant_" + EntityLobster.variantName(
                            stack.getTagCompound()
                                .getInteger("BucketVariantTag"))));
    }
}
