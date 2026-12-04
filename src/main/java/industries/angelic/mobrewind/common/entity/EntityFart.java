/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.mobrewind.MobRewind;

/**
 * Alex's Mobs' stink ray cloud: it drifts, slowing, for a second and a half. What it hits reels with nausea for 15
 * seconds and reeks so that every creature within 15 blocks turns on it.
 */
public final class EntityFart extends EntityThrowable {

    public EntityFart(World world) {
        super(world);
        setSize(.5F, .5F);
    }

    /** Puffed out at the shooter's side, by its right hand or its left. */
    public EntityFart(World world, EntityLivingBase shooter, boolean right) {
        super(world, shooter);
        setSize(.5F, .5F);
        float rot = (float) Math.toRadians(shooter.rotationYawHead + (right ? 60 : -60));
        double eyes = shooter.boundingBox.minY
            + (shooter instanceof net.minecraft.entity.player.EntityPlayer ? 1.62 : shooter.getEyeHeight());
        setPosition(
            shooter.posX - shooter.width * .5 * MathHelper.sin(rot),
            eyes - .2,
            shooter.posZ + shooter.width * .5 * MathHelper.cos(rot));
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // Modern's 0.95 drag over the throwable's own 0.99.
        motionX *= .96;
        motionY *= .96;
        motionZ *= .96;
        if (!worldObj.isRemote && ticksExisted > 30) setDead();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (hit.entityHit == null) {
            if (!worldObj.isRemote) setDead();
            return;
        }
        if (!(hit.entityHit instanceof EntityLivingBase) || hit.entityHit == getThrower()) return;
        EntityLivingBase living = (EntityLivingBase) hit.entityHit;
        if (worldObj.isRemote) {
            for (int i = 0; i < 10 + rand.nextInt(6); i++) MobRewind.proxy.smelly(
                worldObj,
                living.posX + (rand.nextDouble() - .5) * living.width * 2,
                living.boundingBox.minY + rand.nextDouble() * living.height,
                living.posZ + (rand.nextDouble() - .5) * living.width * 2,
                0,
                0,
                0);
            return;
        }
        living.addPotionEffect(new PotionEffect(Potion.confusion.id, 300, 0));
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLiving.class, living.boundingBox.expand(15, 15, 15))) {
            EntityLiving nearby = (EntityLiving) o;
            if (nearby == living || nearby.isOnSameTeam(living)
                || living.isOnSameTeam(nearby)
                || hit.entityHit instanceof EntityDragonPart) continue;
            nearby.setRevengeTarget(living);
            nearby.setAttackTarget(living);
        }
        setDead();
    }
}
