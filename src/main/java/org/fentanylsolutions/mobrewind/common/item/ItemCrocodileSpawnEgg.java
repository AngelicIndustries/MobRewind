/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemCrocodileSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0x738940;
    private static final int SECONDARY_COLOR = 0xA6A15E;

    public ItemCrocodileSpawnEgg() {
        setUnlocalizedName("spawn_egg_crocodile");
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
        EntityCrocodile crocodile = new EntityCrocodile(world);
        crocodile.setLocationAndAngles(spawnX + 0.5D, spawnY, spawnZ + 0.5D, world.rand.nextFloat() * 360, 0);
        crocodile.rotationYawHead = crocodile.rotationYaw;
        crocodile.renderYawOffset = crocodile.rotationYaw;
        crocodile.onSpawnWithEgg((IEntityLivingData) null);
        if (stack.hasDisplayName()) crocodile.setCustomNameTag(stack.getDisplayName());
        world.spawnEntityInWorld(crocodile);
        if (!player.capabilities.isCreativeMode) --stack.stackSize;
        return true;
    }
}
