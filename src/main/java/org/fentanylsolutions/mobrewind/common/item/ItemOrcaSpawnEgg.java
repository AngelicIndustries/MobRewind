/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemOrcaSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0x2C2C2C;
    private static final int SECONDARY_COLOR = 0xD6D8E4;

    public ItemOrcaSpawnEgg() {
        setUnlocalizedName("spawn_egg_orca");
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
        if (world.getBlock(x, y, z) == Blocks.mob_spawner) {
            if (!world.isRemote) {
                TileEntityMobSpawner spawner = (TileEntityMobSpawner) world.getTileEntity(x, y, z);
                if (spawner != null) {
                    spawner.func_145881_a()
                        .setEntityName("mobrewind.orca");
                    spawner.markDirty();
                    world.markBlockForUpdate(x, y, z);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
        if (world.isRemote) return true;
        int spawnX = x;
        int spawnY = y;
        int spawnZ = z;
        switch (side) {
            case 0:
                --spawnY;
                break;
            case 1:
                ++spawnY;
                break;
            case 2:
                --spawnZ;
                break;
            case 3:
                ++spawnZ;
                break;
            case 4:
                --spawnX;
                break;
            case 5:
                ++spawnX;
                break;
            default:
                break;
        }
        spawnOrca(stack, player, world, spawnX + 0.5D, spawnY, spawnZ + 0.5D);
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;

        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, hit.sideHit, stack)) return stack;
        if (world.getBlock(x, y, z) instanceof BlockLiquid) {
            spawnOrca(stack, player, world, x + 0.5D, y, z + 0.5D);
        }
        return stack;
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (!(target instanceof EntityOrca) || ((EntityOrca) target).isChild()) return false;
        if (!player.worldObj.isRemote) {
            EntityOrca child = ((EntityOrca) target).createChild((EntityOrca) target);
            child.setGrowingAge(-24000);
            child.setLocationAndAngles(target.posX, target.posY, target.posZ, target.rotationYaw, 0);
            child.onSpawnWithEgg(null);
            if (stack.hasDisplayName()) child.setCustomNameTag(stack.getDisplayName());
            player.worldObj.spawnEntityInWorld(child);
            if (!player.capabilities.isCreativeMode) --stack.stackSize;
        }
        return true;
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                EntityOrca orca = createOrca(source.getWorld(), stack);
                double x = source.getX() + facing.getFrontOffsetX() * 1.125D;
                double y = source.getY() + facing.getFrontOffsetY() * 1.125D;
                double z = source.getZ() + facing.getFrontOffsetZ() * 1.125D;
                orca.setLocationAndAngles(x, y, z, source.getWorld().rand.nextFloat() * 360, 0);
                orca.onSpawnWithEgg(null);
                orca.rotationYawHead = orca.rotationYaw;
                orca.renderYawOffset = orca.rotationYaw;
                source.getWorld()
                    .spawnEntityInWorld(orca);
                --stack.stackSize;
                return stack;
            }
        });
    }

    private static EntityOrca createOrca(World world, ItemStack stack) {
        EntityOrca orca = new EntityOrca(world);
        if (stack.hasDisplayName()) orca.setCustomNameTag(stack.getDisplayName());
        return orca;
    }

    private static void spawnOrca(ItemStack stack, EntityPlayer player, World world, double x, double y, double z) {
        EntityOrca orca = createOrca(world, stack);
        orca.setLocationAndAngles(x, y, z, world.rand.nextFloat() * 360, 0);
        orca.rotationYawHead = orca.rotationYaw;
        orca.renderYawOffset = orca.rotationYaw;
        orca.onSpawnWithEgg((IEntityLivingData) null);
        if (world.spawnEntityInWorld(orca) && !player.capabilities.isCreativeMode) --stack.stackSize;
    }
}
