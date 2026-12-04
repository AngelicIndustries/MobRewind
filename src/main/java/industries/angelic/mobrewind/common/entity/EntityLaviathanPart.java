/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.mobrewind.common.item.ModItems;

/**
 * One of a laviathan's neck, head or seat hitboxes: it passes hits and clicks to the laviathan and is never saved on
 * its own. The laviathan places it each tick.
 */
public final class EntityLaviathanPart extends EntityDragonPart {

    private final EntityLaviathan laviathan;

    EntityLaviathanPart(EntityLaviathan laviathan, String name, float width, float height) {
        super(laviathan, name, width, height);
        this.laviathan = laviathan;
        isImmuneToFire = true;
    }

    public EntityLaviathan getParent() {
        return laviathan;
    }

    @Override
    public boolean canBeCollidedWith() {
        return laviathan.isEntityAlive();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && !source.isFireDamage() && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return laviathan.interact(player);
    }

    @Override
    public boolean isEntityEqual(Entity other) {
        return other == laviathan || other == this
            || other instanceof EntityLaviathanPart && ((EntityLaviathanPart) other).laviathan == laviathan;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.LAVIATHAN_SPAWN_EGG);
    }
}
