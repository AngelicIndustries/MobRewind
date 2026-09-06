/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Vanilla collision/enchantment/pickup mechanics with the source water-drag and aquatic damage exceptions. */
public final class EntitySharkToothArrow extends EntityArrow {

    public EntitySharkToothArrow(World world) {
        super(world);
    }

    public EntitySharkToothArrow(World world, EntityLivingBase shooter, float speed) {
        super(world, shooter, speed);
    }

    @Override
    public boolean isInWater() {
        return false;
    }

    public boolean hit(Entity victim, DamageSource source, float damage) {
        boolean accepted = victim.attackEntityFrom(source, damage);
        if (accepted && victim instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) victim;
            // Source attempts seven after the ordinary hit. Preserve vanilla hurt resistance: this is
            // not seven unconditional extra damage and must not bypass a cancelled first hit.
            if (living.getCreatureAttribute() != EnumCreatureAttribute.UNDEAD && living.canBreatheUnderwater())
                living.attackEntityFrom(source, 7);
        }
        return accepted;
    }
}
