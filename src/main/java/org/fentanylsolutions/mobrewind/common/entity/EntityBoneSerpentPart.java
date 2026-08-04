/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** A transient vanilla multipart hitbox. It is never registered or saved as an independent entity. */
public final class EntityBoneSerpentPart extends EntityDragonPart {

    private final EntityBoneSerpent serpent;
    private final int bodyIndex;

    EntityBoneSerpentPart(EntityBoneSerpent serpent, int bodyIndex) {
        super(serpent, bodyIndex == EntityBoneSerpent.MAX_SEGMENTS - 1 ? "tail" : "body_" + bodyIndex, 1, 1);
        this.serpent = serpent;
        this.bodyIndex = bodyIndex;
    }

    public int getBodyIndex() {
        return bodyIndex;
    }

    public boolean isActive() {
        return bodyIndex < serpent.getSegmentCount();
    }

    public boolean isTail() {
        return isActive() && bodyIndex == serpent.getSegmentCount() - 1;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isActive() && serpent.isEntityAlive();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return isActive() && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return isActive() && serpent.interactFirst(player);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.BONE_SERPENT_SPAWN_EGG);
    }

    @Override
    public boolean isEntityEqual(Entity entity) {
        return super.isEntityEqual(entity)
            || entity instanceof EntityBoneSerpentPart && ((EntityBoneSerpentPart) entity).serpent == serpent;
    }
}
