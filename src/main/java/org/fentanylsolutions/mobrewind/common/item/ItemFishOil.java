/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.config.MobConfig;

public final class ItemFishOil extends ItemFood {

    public ItemFishOil() {
        super(0, .2F, false);
        setAlwaysEdible();
        setUnlocalizedName("fish_oil");
        setTextureName("mobrewind:fish_oil");
        setContainerItem(Items.glass_bottle);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.drink;
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || stack.stackSize <= 0) return stack;
        player.getFoodStats()
            .addStats(0, .2F);
        if (MobConfig.fishOilMeme) player.addPotionEffect(new PotionEffect(ModEffects.OILED.id, 1200, 0));
        if (player.capabilities.isCreativeMode) return stack;
        --stack.stackSize;
        if (stack.stackSize == 0) return new ItemStack(Items.glass_bottle);
        ItemStack bottle = new ItemStack(Items.glass_bottle);
        if (!player.inventory.addItemStackToInventory(bottle)) player.entityDropItem(bottle, 0);
        return stack;
    }
}
