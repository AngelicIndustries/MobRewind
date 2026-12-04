/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** Alex's Mobs' mud ball, a mudskipper's spit: it hurts what it hits a little and slows it for three seconds. */
public final class EntityMudBall extends EntityThrowable {

    public EntityMudBall(World world) {
        super(world);
        setSize(.35F, .35F);
    }

    public EntityMudBall(World world, EntityMudskipper mudskipper) {
        super(world, mudskipper);
        setSize(.35F, .35F);
        double yaw = Math.toRadians(mudskipper.rotationYaw), forward = .2 * mudskipper.width;
        setPosition(
            mudskipper.posX - Math.sin(yaw) * forward,
            mudskipper.posY + mudskipper.height * .5,
            mudskipper.posZ + Math.cos(yaw) * forward);
    }

    /** Alex's Mobs' {@code doBehavior}: 0.9 of its speed a tick and 0.06 of gravity. */
    @Override
    protected float getGravityVelocity() {
        return .06F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // EntityThrowable keeps 0.99 a tick in air and 0.8 in water; Alex's Mobs' mud keeps 0.9 either way.
        double keep = isInWater() ? .9 / .8 : .9 / .99;
        motionX *= keep;
        motionY *= keep;
        motionZ *= keep;
        if (!worldObj.isRemote && ticksExisted > 200) setDead();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        EntityLivingBase owner = getThrower();
        if (hit.entityHit != null) {
            if (hit.entityHit == owner) return;
            if (hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, owner), 1 + rand.nextInt(3))
                && hit.entityHit instanceof EntityLivingBase)
                ((EntityLivingBase) hit.entityHit).addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60));
        }
        worldObj.setEntityState(this, (byte) 3);
        setDead();
    }

    /** It bursts in bits of mud, Et Futurum's if it is there, else dirt. */
    @Override
    public void handleHealthUpdate(byte id) {
        if (id != 3) {
            super.handleHealthUpdate(id);
            return;
        }
        Block mud = Block.getBlockFromName("etfuturum:mud");
        if (mud == null || mud == Blocks.air) mud = Blocks.dirt;
        String particle = "blockcrack_" + Block.getIdFromBlock(mud) + "_0";
        for (int i = 0; i < 8; i++) worldObj.spawnParticle(particle, posX, posY, posZ, 0, 0, 0);
    }
}
