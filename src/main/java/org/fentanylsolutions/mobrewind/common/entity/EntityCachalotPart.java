/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Standard native multipart hit routing: clients send an entity ID, never a claimed damage amount. */
public final class EntityCachalotPart extends EntityDragonPart {

    private final EntityCachalotWhale parent;
    private final float originalWidth, originalHeight;

    EntityCachalotPart(EntityCachalotWhale parent, String name, float width, float height) {
        super(parent, name, width, height);
        this.parent = parent;
        originalWidth = width;
        originalHeight = height;
    }

    public EntityCachalotWhale getParent() {
        return parent;
    }

    public void resize() {
        float scale = parent.isChild() ? .5F : 1;
        setSize(originalWidth * scale, originalHeight * scale);
    }

    @Override
    public boolean canBeCollidedWith() {
        return parent.isEntityAlive();
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return parent.interactFirst(player);
    }

    @Override
    public boolean isEntityEqual(Entity e) {
        return e == this || e == parent || e instanceof EntityCachalotPart && ((EntityCachalotPart) e).parent == parent;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CACHALOT_WHALE_SPAWN_EGG);
    }
}
