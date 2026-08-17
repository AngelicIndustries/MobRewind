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

import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemSunbirdSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0xF6694F;
    private static final int SECONDARY_COLOR = 0xFFDDA0;
    private static final double SPAWN_CLEARANCE = 0.01D;

    public ItemSunbirdSpawnEgg() {
        setUnlocalizedName("spawn_egg_sunbird");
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
                        .setEntityName("mobrewind.sunbird");
                    spawner.markDirty();
                    world.markBlockForUpdate(x, y, z);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
            }
            return true;
        }
        if (world.isRemote) return true;
        EntitySunbird sunbird = createSunbird(world, stack);
        double spawnX = x + 0.5D;
        double spawnY = y;
        double spawnZ = z + 0.5D;
        double halfWidth = sunbird.width * 0.5D;
        switch (side) {
            case 0:
                spawnY = y - sunbird.height - SPAWN_CLEARANCE;
                break;
            case 1:
                spawnY = y + 1 + SPAWN_CLEARANCE;
                break;
            case 2:
                spawnZ = z - halfWidth - SPAWN_CLEARANCE;
                break;
            case 3:
                spawnZ = z + 1 + halfWidth + SPAWN_CLEARANCE;
                break;
            case 4:
                spawnX = x - halfWidth - SPAWN_CLEARANCE;
                break;
            case 5:
                spawnX = x + 1 + halfWidth + SPAWN_CLEARANCE;
                break;
            default:
                break;
        }
        sunbird.setLocationAndAngles(spawnX, spawnY, spawnZ, world.rand.nextFloat() * 360, 0);
        sunbird.rotationYawHead = sunbird.rotationYaw;
        sunbird.renderYawOffset = sunbird.rotationYaw;
        if (!sunbird.resolveInitialBlockCollision()) return true;
        if (world.spawnEntityInWorld(sunbird) && !player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }

    public void registerDispenserBehavior() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                EntitySunbird sunbird = createSunbird(source.getWorld(), stack);
                double horizontalDistance = 0.5D + sunbird.width * 0.5D + SPAWN_CLEARANCE;
                double x = source.getX() + facing.getFrontOffsetX() * horizontalDistance;
                double y = source.getY();
                double z = source.getZ() + facing.getFrontOffsetZ() * horizontalDistance;
                if (facing == EnumFacing.UP) y += 0.5D + SPAWN_CLEARANCE;
                else if (facing == EnumFacing.DOWN) y -= 0.5D + sunbird.height + SPAWN_CLEARANCE;
                sunbird.setLocationAndAngles(x, y, z, source.getWorld().rand.nextFloat() * 360, 0);
                sunbird.rotationYawHead = sunbird.rotationYaw;
                sunbird.renderYawOffset = sunbird.rotationYaw;
                if (sunbird.resolveInitialBlockCollision() && source.getWorld()
                    .spawnEntityInWorld(sunbird)) --stack.stackSize;
                return stack;
            }
        });
    }

    private static EntitySunbird createSunbird(World world, ItemStack stack) {
        EntitySunbird sunbird = new EntitySunbird(world);
        sunbird.onSpawnWithEgg(null);
        if (stack.hasDisplayName()) sunbird.setCustomNameTag(stack.getDisplayName());
        return sunbird;
    }
}
