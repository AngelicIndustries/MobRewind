/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;

public final class ItemBearDust extends Item {

    public ItemBearDust() {
        setUnlocalizedName("bear_dust");
        setTextureName(MobRewind.MODID + ":bear_dust");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMaterials);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        world.playSoundAtEntity(
            player,
            MobRewind.MODID + ":item.bear_dust",
            0.75F,
            world.rand.nextFloat() * 0.2F + 0.9F);
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }
}
