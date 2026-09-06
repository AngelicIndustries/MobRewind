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
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemCrimsonMosquitoSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0x53403F;
    private static final int SECONDARY_COLOR = 0xC11A1A;

    public ItemCrimsonMosquitoSpawnEgg() {
        setUnlocalizedName("spawn_egg_crimson_mosquito");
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
                        .setEntityName("mobrewind.crimson_mosquito");
                    spawner.markDirty();
                    world.markBlockForUpdate(x, y, z);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
        if (world.isRemote) return true;
        int spawnX = x + EnumFacing.getFront(side)
            .getFrontOffsetX();
        int spawnY = y + EnumFacing.getFront(side)
            .getFrontOffsetY();
        int spawnZ = z + EnumFacing.getFront(side)
            .getFrontOffsetZ();
        spawn(world, stack, spawnX + 0.5D, spawnY, spawnZ + 0.5D);
        if (!player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }

    private static void spawn(World world, ItemStack stack, double x, double y, double z) {
        EntityCrimsonMosquito mosquito = new EntityCrimsonMosquito(world);
        mosquito.setLocationAndAngles(x, y, z, world.rand.nextFloat() * 360, 0);
        mosquito.rotationYawHead = mosquito.rotationYaw;
        mosquito.renderYawOffset = mosquito.rotationYaw;
        mosquito.onSpawnWithEgg((IEntityLivingData) null);
        if (stack.hasDisplayName()) mosquito.setCustomNameTag(stack.getDisplayName());
        world.spawnEntityInWorld(mosquito);
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                spawn(
                    source.getWorld(),
                    stack,
                    source.getX() + facing.getFrontOffsetX() * 1.125D,
                    source.getY() + facing.getFrontOffsetY() * 1.125D,
                    source.getZ() + facing.getFrontOffsetZ() * 1.125D);
                --stack.stackSize;
                return stack;
            }
        });
    }
}
