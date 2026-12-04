/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * Alex's Mobs' {@code Bucketable}: a water mob a water bucket scoops up into its own bucket, which lets it out again
 * as it was. See {@link industries.angelic.mobrewind.common.item.ItemMobBucket}.
 */
public interface Bucketable {

    /** Its filled bucket, keeping its name and what it is. */
    ItemStack saveToBucket();

    /** Takes what its bucket kept; a mob from a bucket stays when players are far. */
    void loadFromBucket(ItemStack bucket);

    /** Alex's Mobs' {@code bucketMobPickup}: a player's water bucket scoops it up. Called from its interact. */
    static boolean pickUp(EntityLiving mob, EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.water_bucket || !mob.isEntityAlive()) return false;
        if (mob.worldObj.isRemote) return true;
        ItemStack filled = ((Bucketable) mob).saveToBucket();
        if (player.capabilities.isCreativeMode) {
            if (!player.inventory.addItemStackToInventory(filled)) player.entityDropItem(filled, 0);
        } else if (--held.stackSize <= 0) player.setCurrentItemOrArmor(0, filled);
        else if (!player.inventory.addItemStackToInventory(filled)) player.entityDropItem(filled, 0);
        mob.playSound("game.neutral.swim.splash", .5F, 1.2F);
        mob.setDead();
        return true;
    }
}
