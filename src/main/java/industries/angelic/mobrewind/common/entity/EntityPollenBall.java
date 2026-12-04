/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.mobrewind.MobRewind;

/** Alex's Mobs' pollen ball: a flutter's spit, floating and homing on its target, hurting it for three. */
public final class EntityPollenBall extends EntityThrowable {

    public EntityPollenBall(World world) {
        super(world);
        setSize(.35F, .35F);
    }

    public EntityPollenBall(World world, EntityFlutter flutter) {
        super(world, flutter);
        setSize(.35F, .35F);
        double yaw = Math.toRadians(flutter.rotationYaw), pitch = Math.toRadians(flutter.getFlutterPitch()),
            up = .4 * (flutter.isChild() ? .5 : 1);
        // Alex's Mobs' offset straight up, tipped with the flutter's pitch.
        setPosition(
            flutter.posX - Math.sin(yaw) * Math.sin(pitch) * up,
            flutter.posY + Math.cos(pitch) * up,
            flutter.posZ + Math.cos(yaw) * Math.sin(pitch) * up);
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public void onUpdate() {
        EntityLivingBase thrower = getThrower();
        if (!worldObj.isRemote && thrower instanceof EntityLiving) {
            EntityLivingBase target = ((EntityLiving) thrower).getAttackTarget();
            if (target != null) setThrowableHeading(
                target.posX - posX,
                target.posY + target.height * .5 - posY,
                target.posZ - posZ,
                .35F,
                0);
        }
        if (worldObj.isRemote && rand.nextInt(2) == 0) {
            float r1 = (rand.nextFloat() - .5F) * .5F, r2 = (rand.nextFloat() - .5F) * .5F,
                r3 = (rand.nextFloat() - .5F) * .5F;
            MobRewind.proxy
                .spawnHummingbirdNectarParticle(posX + r1, posY + r2, posZ + r3, r1 * .1F, r2 * .1F, r3 * .1F);
        }
        super.onUpdate();
        if (!worldObj.isRemote && (isInWater() || ticksExisted > 200)) setDead();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        EntityLivingBase thrower = getThrower();
        if (hit.entityHit != null) {
            if (hit.entityHit == thrower) return;
            hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, thrower), 3);
        }
        setDead();
    }
}
