/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityRattlesnake;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemRattlesnakeSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0xCEB994;
    private static final int SECONDARY_COLOR = 0x937A5B;

    public ItemRattlesnakeSpawnEgg() {
        setUnlocalizedName("spawn_egg_rattlesnake");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return Items.spawn_egg.getIconFromDamageForRenderPass(damage, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? PRIMARY_COLOR : SECONDARY_COLOR;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!player.canPlayerEdit(x, y, z, side, stack) || !world.canMineBlock(player, x, y, z)) return false;
        if (world.getBlock(x, y, z) == Blocks.mob_spawner) {
            if (!world.isRemote) {
                TileEntityMobSpawner spawner = (TileEntityMobSpawner) world.getTileEntity(x, y, z);
                if (spawner != null) {
                    spawner.func_145881_a()
                        .setEntityName("mobrewind.rattlesnake");
                    spawner.markDirty();
                    world.markBlockForUpdate(x, y, z);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
        if (world.isRemote) return true;

        EntityRattlesnake rattlesnake = createRattlesnake(world, stack);
        double xOffset = side == 4 ? -rattlesnake.width * 0.5D : side == 5 ? rattlesnake.width * 0.5D : 0;
        double zOffset = side == 2 ? -rattlesnake.width * 0.5D : side == 3 ? rattlesnake.width * 0.5D : 0;
        rattlesnake.setLocationAndAngles(
            x + 0.5D
                + EnumFacing.getFront(side)
                    .getFrontOffsetX() * 0.5D
                + xOffset,
            y + (side == 1 ? 1.01D : side == 0 ? -rattlesnake.height - 0.01D : 0),
            z + 0.5D
                + EnumFacing.getFront(side)
                    .getFrontOffsetZ() * 0.5D
                + zOffset,
            world.rand.nextFloat() * 360,
            0);
        rattlesnake.rotationYawHead = rattlesnake.rotationYaw;
        rattlesnake.renderYawOffset = rattlesnake.rotationYaw;
        if (world.checkNoEntityCollision(rattlesnake.boundingBox)
            && world.getCollidingBoundingBoxes(rattlesnake, rattlesnake.boundingBox)
                .isEmpty()
            && world.spawnEntityInWorld(rattlesnake)
            && !player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (!(target instanceof EntityRattlesnake) || ((EntityRattlesnake) target).isChild()) return false;
        if (!player.worldObj.isRemote) {
            EntityRattlesnake child = createRattlesnake(player.worldObj, stack);
            child.setGrowingAge(-24000);
            child.setLocationAndAngles(target.posX, target.posY, target.posZ, target.rotationYaw, 0);
            if (player.worldObj.spawnEntityInWorld(child) && !player.capabilities.isCreativeMode) --stack.stackSize;
        }
        return true;
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                EntityRattlesnake rattlesnake = createRattlesnake(source.getWorld(), stack);
                double horizontal = 0.5D + rattlesnake.width * 0.5D + 0.01D;
                double x = source.getX() + facing.getFrontOffsetX() * horizontal;
                double y = source.getY();
                double z = source.getZ() + facing.getFrontOffsetZ() * horizontal;
                if (facing == EnumFacing.UP) y += 0.51D;
                else if (facing == EnumFacing.DOWN) y -= 0.5D + rattlesnake.height + 0.01D;
                rattlesnake.setLocationAndAngles(x, y, z, source.getWorld().rand.nextFloat() * 360, 0);
                rattlesnake.rotationYawHead = rattlesnake.rotationYaw;
                rattlesnake.renderYawOffset = rattlesnake.rotationYaw;
                if (source.getWorld()
                    .checkNoEntityCollision(rattlesnake.boundingBox)
                    && source.getWorld()
                        .getCollidingBoundingBoxes(rattlesnake, rattlesnake.boundingBox)
                        .isEmpty()
                    && source.getWorld()
                        .spawnEntityInWorld(rattlesnake))
                    --stack.stackSize;
                return stack;
            }
        });
    }

    private static EntityRattlesnake createRattlesnake(World world, ItemStack stack) {
        EntityRattlesnake rattlesnake = new EntityRattlesnake(world);
        rattlesnake.onSpawnWithEgg(null);
        if (stack.hasDisplayName()) rattlesnake.setCustomNameTag(stack.getDisplayName());
        return rattlesnake;
    }
}
