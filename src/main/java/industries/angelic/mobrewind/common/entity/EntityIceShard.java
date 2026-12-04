/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** Alex's Mobs' ice shard: a splinter a froststalker shakes off its spikes, hurting what it hits. */
public final class EntityIceShard extends EntityThrowable {

    public EntityIceShard(World world) {
        super(world);
        setSize(.45F, .45F);
    }

    public EntityIceShard(World world, EntityFroststalker stalker) {
        super(world, stalker);
        setSize(.45F, .45F);
        setPosition(
            stalker.posX + (rand.nextDouble() * 2 - 1) * stalker.width * .5,
            stalker.posY + stalker.getEyeHeight() + .1,
            stalker.posZ + (rand.nextDouble() * 2 - 1) * stalker.width * .5);
    }

    @Override
    protected float getGravityVelocity() {
        return .02F;
    }

    /** Alex's Mobs keeps 0.99 of its speed a tick in the air. */
    @Override
    protected float func_70182_d() {
        return 1;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote && rand.nextInt(2) == 0) worldObj.spawnParticle(
            "snowshovel",
            posX + (rand.nextFloat() - .5) * .5,
            posY + (rand.nextFloat() - .5) * .5,
            posZ + (rand.nextFloat() - .5) * .5,
            0,
            0,
            0);
        if (!worldObj.isRemote && (isInWater() || ticksExisted > 200)) setDead();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        EntityLivingBase owner = getThrower();
        if (hit.entityHit != null) {
            if (hit.entityHit == owner || hit.entityHit instanceof EntityFroststalker) return;
            if (owner != null)
                hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, owner), 2 + rand.nextFloat() * 3);
        }
        setDead();
    }
}
