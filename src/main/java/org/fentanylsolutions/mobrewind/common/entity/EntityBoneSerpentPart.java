/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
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

    /** Vanilla axis-separated swept block collision without independent-entity block callbacks or fire handling. */
    void moveWithBlockCollisions(double x, double y, double z) {
        double requestedX = x;
        double requestedY = y;
        double requestedZ = z;
        List<AxisAlignedBB> collisions = worldObj.func_147461_a(boundingBox.addCoord(x, y, z));
        for (AxisAlignedBB collision : collisions) y = collision.calculateYOffset(boundingBox, y);
        boundingBox.offset(0, y, 0);
        for (AxisAlignedBB collision : collisions) x = collision.calculateXOffset(boundingBox, x);
        boundingBox.offset(x, 0, 0);
        for (AxisAlignedBB collision : collisions) z = collision.calculateZOffset(boundingBox, z);
        boundingBox.offset(0, 0, z);

        posX = (boundingBox.minX + boundingBox.maxX) * 0.5D;
        posY = boundingBox.minY + yOffset - ySize;
        posZ = (boundingBox.minZ + boundingBox.maxZ) * 0.5D;
        isCollidedHorizontally = requestedX != x || requestedZ != z;
        isCollidedVertically = requestedY != y;
        onGround = requestedY != y && requestedY < 0;
        isCollided = isCollidedHorizontally || isCollidedVertically;
    }

    void clearCollisionState() {
        isCollidedHorizontally = false;
        isCollidedVertically = false;
        isCollided = false;
        onGround = false;
    }
}
