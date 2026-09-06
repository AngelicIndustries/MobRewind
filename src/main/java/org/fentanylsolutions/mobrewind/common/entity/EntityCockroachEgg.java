/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityCockroachEgg extends EntityThrowable {

    public EntityCockroachEgg(World world) {
        super(world);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    public EntityCockroachEgg(World world, EntityLivingBase owner) {
        super(world, owner);
        setSize(.5F, .5F);
        isImmuneToFire = true;
        setPosition(owner.posX, owner.posY + owner.getEyeHeight() - .1, owner.posZ);
        double yaw = Math.toRadians(owner.rotationYaw), pitch = Math.toRadians(owner.rotationPitch);
        setThrowableHeading(
            -Math.sin(yaw) * Math.cos(pitch),
            -Math.sin(pitch),
            Math.cos(yaw) * Math.cos(pitch),
            1.5F,
            1);
        motionX += owner.motionX;
        motionZ += owner.motionZ;
        if (!owner.onGround) motionY += owner.motionY;
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float speed, float spread) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < 1E-8) return;
        motionX = (x / length + triangle() * .0172275 * spread) * speed;
        motionY = (y / length + triangle() * .0172275 * spread) * speed;
        motionZ = (z / length + triangle() * .0172275 * spread) * speed;
        rotationYaw = prevRotationYaw = (float) (Math.atan2(motionX, motionZ) * 180 / Math.PI);
        rotationPitch = prevRotationPitch = (float) (Math
            .atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)) * 180
            / Math.PI);
    }

    private double triangle() {
        return rand.nextDouble() - rand.nextDouble();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote || isDead) return;
        int count = rand.nextInt(3);
        for (int i = 0; i < count; i++) {
            EntityCockroach baby = new EntityCockroach(worldObj);
            baby.setGrowingAge(-24000);
            baby.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
            baby.onSpawnWithEgg(null);
            baby.setHomeArea(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                20);
            worldObj.spawnEntityInWorld(baby);
        }
        worldObj.setEntityState(this, (byte) 3);
        setDead();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == 3) {
            for (int i = 0; i < 8; i++) worldObj.spawnParticle(
                "iconcrack_" + Item.getIdFromItem(ModItems.COCKROACH_OOTHECA),
                posX,
                posY,
                posZ,
                (rand.nextFloat() - .5) * .08,
                (rand.nextFloat() - .5) * .08,
                (rand.nextFloat() - .5) * .08);
        } else super.handleHealthUpdate(status);
    }
}
