/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Runs at the actual melee damage call, so cancelled/no-damage attacks cannot shove protected entities. */
public final class MooseHeadgearHandler {

    public static boolean attack(EntityPlayer player, Entity target, DamageSource source, float damage) {
        ItemStack helmet = player.getEquipmentInSlot(4);
        boolean eligible = !player.worldObj.isRemote && helmet != null
            && helmet.getItem() == ModItems.MOOSE_HEADGEAR
            && target instanceof EntityLivingBase;
        float before = eligible
            ? ((EntityLivingBase) target).getHealth() + ((EntityLivingBase) target).getAbsorptionAmount()
            : 0;
        double vx = target.motionX, vy = target.motionY, vz = target.motionZ;
        boolean changed = target.velocityChanged;
        boolean accepted = target.attackEntityFrom(source, damage);
        if (eligible && accepted
            && ((EntityLivingBase) target).getHealth() + ((EntityLivingBase) target).getAbsorptionAmount() < before) {
            double yaw = Math.toRadians(player.rotationYaw);
            knock((EntityLivingBase) target, -Math.sin(yaw), Math.cos(yaw), 1);
        } else if (eligible) {
            // Legacy attackEntityFrom applies its vanilla knockback even after LivingHurtEvent cancellation.
            target.motionX = vx;
            target.motionY = vy;
            target.motionZ = vz;
            target.velocityChanged = changed;
            return false;
        }
        return accepted;
    }

    public static void knock(EntityLivingBase victim, double awayX, double awayZ, double strength) {
        org.fentanylsolutions.mobrewind.common.entity.ModernKnockback.apply(victim, awayX, awayZ, strength);
    }

    private MooseHeadgearHandler() {}
}
