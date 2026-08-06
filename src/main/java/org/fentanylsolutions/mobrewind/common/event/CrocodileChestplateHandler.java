/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Converts the modern +1 swim-speed armor modifier into twice the vanilla water acceleration. */
public final class CrocodileChestplateHandler {

    public static float adjustWaterAcceleration(EntityLivingBase entity, float acceleration) {
        return entity instanceof EntityPlayer && isWearingChestplate((EntityPlayer) entity) ? acceleration * 2
            : acceleration;
    }

    public static boolean isWearingChestplate(EntityPlayer player) {
        ItemStack chest = player.getCurrentArmor(2);
        return chest != null && chest.getItem() == ModItems.CROCODILE_CHESTPLATE;
    }

    private CrocodileChestplateHandler() {}
}
