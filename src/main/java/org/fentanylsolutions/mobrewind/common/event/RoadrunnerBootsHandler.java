/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.event;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class RoadrunnerBootsHandler {

    private static final UUID SAND_SPEED_MODIFIER_ID = UUID.fromString("7e0292f2-9434-48d5-a29f-9583af7df28e");
    private static final AttributeModifier SAND_SPEED_BONUS = new AttributeModifier(
        SAND_SPEED_MODIFIER_ID,
        "Mob Rewind Roadrunner sand speed bonus",
        0.1D,
        0).setSaved(false);

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new RoadrunnerBootsHandler());
    }

    public static boolean ignoresSoulSandSlowdown(Entity entity) {
        return MobConfig.roadrunnerBootsIgnoreSoulSandSlowdown && entity instanceof EntityPlayer
            && isWearingRoadrunnerBoots((EntityPlayer) entity);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer) || event.entityLiving.worldObj.isRemote) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        IAttributeInstance speed = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        boolean shouldApply = isWearingRoadrunnerBoots(player) && isStandingOnSand(player);
        boolean applied = speed.getModifier(SAND_SPEED_MODIFIER_ID) != null;
        if (shouldApply && !applied) speed.applyModifier(SAND_SPEED_BONUS);
        else if (!shouldApply && applied) speed.removeModifier(SAND_SPEED_BONUS);
    }

    private static boolean isWearingRoadrunnerBoots(EntityPlayer player) {
        ItemStack boots = player.getCurrentArmor(0);
        return boots != null && boots.getItem() == ModItems.ROADRUNNER_BOOTS;
    }

    private static boolean isStandingOnSand(EntityPlayer player) {
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY - 0.1D);
        int z = MathHelper.floor_double(player.posZ);
        return player.worldObj.getBlock(x, y, z) == Blocks.sand;
    }

    private RoadrunnerBootsHandler() {}
}
