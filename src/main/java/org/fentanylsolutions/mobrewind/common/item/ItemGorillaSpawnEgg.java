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
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemGorillaSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0x595B5D;
    private static final int SECONDARY_COLOR = 0x1C1C21;

    public ItemGorillaSpawnEgg() {
        setUnlocalizedName("spawn_egg_gorilla");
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
                        .setEntityName("mobrewind.gorilla");
                    spawner.markDirty();
                    world.markBlockForUpdate(x, y, z);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
        if (world.isRemote) return true;

        EntityGorilla gorilla = createGorilla(world, stack);
        double xOffset = side == 4 ? -gorilla.width * 0.5D : side == 5 ? gorilla.width * 0.5D : 0;
        double zOffset = side == 2 ? -gorilla.width * 0.5D : side == 3 ? gorilla.width * 0.5D : 0;
        gorilla.setLocationAndAngles(
            x + 0.5D
                + EnumFacing.getFront(side)
                    .getFrontOffsetX() * 0.5D
                + xOffset,
            y + (side == 1 ? 1.01D : side == 0 ? -gorilla.height - 0.01D : 0),
            z + 0.5D
                + EnumFacing.getFront(side)
                    .getFrontOffsetZ() * 0.5D
                + zOffset,
            world.rand.nextFloat() * 360,
            0);
        gorilla.rotationYawHead = gorilla.rotationYaw;
        gorilla.renderYawOffset = gorilla.rotationYaw;
        if (world.checkNoEntityCollision(gorilla.boundingBox)
            && world.getCollidingBoundingBoxes(gorilla, gorilla.boundingBox)
                .isEmpty()
            && world.spawnEntityInWorld(gorilla)
            && !player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                EntityGorilla gorilla = createGorilla(source.getWorld(), stack);
                double horizontal = 0.5D + gorilla.width * 0.5D + 0.01D;
                double x = source.getX() + facing.getFrontOffsetX() * horizontal;
                double y = source.getY();
                double z = source.getZ() + facing.getFrontOffsetZ() * horizontal;
                if (facing == EnumFacing.UP) y += 0.51D;
                else if (facing == EnumFacing.DOWN) y -= 0.5D + gorilla.height + 0.01D;
                gorilla.setLocationAndAngles(x, y, z, source.getWorld().rand.nextFloat() * 360, 0);
                gorilla.rotationYawHead = gorilla.rotationYaw;
                gorilla.renderYawOffset = gorilla.rotationYaw;
                if (source.getWorld()
                    .checkNoEntityCollision(gorilla.boundingBox)
                    && source.getWorld()
                        .getCollidingBoundingBoxes(gorilla, gorilla.boundingBox)
                        .isEmpty()
                    && source.getWorld()
                        .spawnEntityInWorld(gorilla))
                    --stack.stackSize;
                return stack;
            }
        });
    }

    private static EntityGorilla createGorilla(World world, ItemStack stack) {
        EntityGorilla gorilla = new EntityGorilla(world);
        gorilla.onSpawnWithEgg(null);
        if (stack.hasDisplayName()) gorilla.setCustomNameTag(stack.getDisplayName());
        return gorilla;
    }
}
