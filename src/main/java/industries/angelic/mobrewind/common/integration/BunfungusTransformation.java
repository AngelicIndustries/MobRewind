/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.integration;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ganymedes01.etfuturum.entities.EntityRabbit;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' bunfungus transformation: mungal spores given to an Et Futurum rabbit are used up, and one time in
 * seven or so the rabbit swells into a bunfungus.
 */
public final class BunfungusTransformation {

    @SubscribeEvent
    public void interact(EntityInteractEvent event) {
        if (!(event.target instanceof EntityRabbit) || !MobConfig.bunfungusTransformation) return;
        EntityPlayer player = event.entityPlayer;
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null || stack.getItem() != ModItems.MUNGAL_SPORES) return;
        event.setCanceled(true);
        if (player.worldObj.isRemote) return;
        EntityLiving rabbit = (EntityLiving) event.target;
        if (rabbit.getRNG()
            .nextFloat() < .15F) {
            EntityBunfungus bunfungus = new EntityBunfungus(rabbit.worldObj);
            bunfungus
                .setLocationAndAngles(rabbit.posX, rabbit.posY, rabbit.posZ, rabbit.rotationYaw, rabbit.rotationPitch);
            bunfungus.renderYawOffset = bunfungus.rotationYawHead = rabbit.renderYawOffset;
            if (rabbit.hasCustomNameTag()) bunfungus.setCustomNameTag(rabbit.getCustomNameTag());
            bunfungus.setTransformsIn(EntityBunfungus.MAX_TRANSFORM_TIME);
            rabbit.setDead();
            rabbit.worldObj.spawnEntityInWorld(bunfungus);
        }
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }
}
