/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** Blood projectile fired by full Crimson Mosquitoes and the Blood Sprayer. */
public final class EntityMosquitoSpit extends EntityThrowable {

    public static final float DAMAGE = 4;
    public static final float GRAVITY = 0.06F;

    public EntityMosquitoSpit(World world) {
        super(world);
        configureProjectile();
    }

    public EntityMosquitoSpit(World world, EntityCrimsonMosquito mosquito) {
        super(world, mosquito);
        configureProjectile();
        double radians = mosquito.renderYawOffset * Math.PI / 180;
        double side = (mosquito.width + 1) * 0.35D;
        setPosition(
            mosquito.posX - side * MathHelper.sin((float) radians),
            mosquito.posY + mosquito.getEyeHeight() + 0.2D,
            mosquito.posZ + side * MathHelper.cos((float) radians));
    }

    public EntityMosquitoSpit(World world, EntityLivingBase shooter, boolean right) {
        super(world, shooter);
        configureProjectile();
        float yaw = shooter.rotationYawHead + (right ? 60 : -60);
        double radians = yaw * Math.PI / 180;
        setPosition(
            shooter.posX - shooter.width * 0.5D * MathHelper.sin((float) radians),
            shooter.posY + shooter.getEyeHeight() - 0.2D,
            shooter.posZ + shooter.width * 0.5D * MathHelper.cos((float) radians));
    }

    private void configureProjectile() {
        setSize(0.5F, 0.5F);
        isImmuneToFire = true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isInWater() || ticksExisted > 200) setDead();
    }

    @Override
    protected float getGravityVelocity() {
        return GRAVITY;
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        if (hit.entityHit != null) {
            EntityLivingBase owner = getThrower();
            Entity target = hit.entityHit;
            if (owner != null) target.attackEntityFrom(DamageSource.causeThrownDamage(this, owner), DAMAGE);
            if (target instanceof EntityCrimsonMosquito) {
                EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) target;
                mosquito.setBloodLevel(mosquito.getBloodLevel() + 1);
            }
            if (owner instanceof EntityCrimsonMosquito) {
                ((EntityCrimsonMosquito) owner).trace(
                    "SPIT_HIT",
                    "projectile=" + getEntityId() + " target=" + target.getEntityId() + " alive=" + !target.isDead);
            }
        }
        // The modern source only explicitly removes on block impact. Consuming a projectile on either kind of hit
        // prevents a slow spit from damaging the same large target repeatedly on successive legacy collision ticks.
        setDead();
    }
}
