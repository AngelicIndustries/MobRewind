/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.mobrewind.MobRewind;

/** Constant-direction wind, deliberately permeable to solids; only the server pushes or merges. */
public final class EntityGust extends Entity {

    private int age, interpolation;
    private Entity carried;
    private double targetX, targetY, targetZ;

    public EntityGust(World world) {
        super(world);
        setSize(.8F, .8F);
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0F);
        dataWatcher.addObject(22, 0F);
        dataWatcher.addObject(23, 0F);
    }

    public void setVertical(boolean value) {
        dataWatcher.updateObject(20, (byte) (value ? 1 : 0));
    }

    public boolean getVertical() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public float getGustDir(int axis) {
        return dataWatcher.getWatchableObjectFloat(21 + MathHelper.clamp_int(axis, 0, 2));
    }

    public void setGustDir(float x, float y, float z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(length)) {
            x = y = z = 0;
        } else if (length > 1.5) {
            x *= 1.5 / length;
            y *= 1.5 / length;
            z *= 1.5 / length;
        }
        dataWatcher.updateObject(21, x);
        dataWatcher.updateObject(22, y);
        dataWatcher.updateObject(23, z);
    }

    @Override
    public void applyEntityCollision(Entity other) {}

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        targetX = x;
        targetY = y;
        targetZ = z;
        interpolation = Math.max(1, steps);
        rotationYaw = yaw;
        rotationPitch = pitch;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            if (interpolation > 0) {
                setPosition(
                    posX + (targetX - posX) / interpolation,
                    posY + (targetY - posY) / interpolation,
                    posZ + (targetZ - posZ) / interpolation);
                interpolation--;
            }
            MobRewind.proxy.spawnGusterParticle(
                true,
                0,
                posX + (rand.nextFloat() * 2 - 1) * width * .45,
                posY,
                posZ + (rand.nextFloat() * 2 - 1) * width * .45,
                posX,
                posY + rand.nextFloat() * height,
                posZ);
            return;
        }
        double dx = getGustDir(0), dy = getGustDir(1), dz = getGustDir(2);
        if (++age > 300 || posY > worldObj.getHeight()
            || posY < -64
            || isInWater()
            || !worldObj.blockExists(
                MathHelper.floor_double(posX + dx),
                MathHelper.floor_double(MathHelper.clamp_double(posY + dy, 0, 255)),
                MathHelper.floor_double(posZ + dz))) {
            setDead();
            return;
        }
        // Ray uses previous velocity, as in upstream. Ordinary blocks shorten the ray but do not destroy wind.
        if (age > 4) {
            Vec3 from = Vec3.createVectorHelper(posX, posY, posZ),
                to = Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ);
            // 1.7.10's block trace moves the start it is given, which the entity checks below still need.
            MovingObjectPosition block = worldObj
                .rayTraceBlocks(Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord), to);
            double nearest = block == null ? from.distanceTo(to) : from.distanceTo(block.hitVec);
            Entity hit = null;
            for (Object o : worldObj.getEntitiesWithinAABBExcludingEntity(
                this,
                boundingBox.addCoord(motionX, motionY, motionZ)
                    .expand(1, 1, 1))) {
                Entity e = (Entity) o;
                if (e.isDead) continue;
                MovingObjectPosition intercept = e.boundingBox.expand(.3, .3, .3)
                    .calculateIntercept(from, to);
                double distance = e.boundingBox.expand(.3, .3, .3)
                    .isVecInside(from) ? 0 : intercept == null ? Double.MAX_VALUE : from.distanceTo(intercept.hitVec);
                if (distance < nearest) {
                    nearest = distance;
                    hit = e;
                }
            }
            if (hit instanceof EntityGust) {
                mergeInto((EntityGust) hit);
                return;
            }
            if (hit != null) carried = hit;
        }
        List<?> nearby = new ArrayList<>(
            worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(.1, .1, .1)));
        setPosition(posX + dx, posY + dy, posZ + dz);
        motionX = dx;
        motionY = dy - .06F;
        motionZ = dz;
        rotationYaw += MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dx, dz)) - rotationYaw) * .2F;
        rotationPitch += MathHelper.wrapAngleTo180_float(
            (float) Math.toDegrees(Math.atan2(motionY, Math.sqrt(dx * dx + dz * dz))) - rotationPitch) * .2F;
        if (isInWater()) {
            setDead();
            return;
        }
        if (carried != null && !GusterMotion.apply(this, carried, dx, motionY + .063, dz, 2, false)) carried = null;
        for (Object o : nearby) {
            Entity e = (Entity) o;
            if (e instanceof EntityGust) continue;
            GusterMotion.apply(this, e, dx, Math.max(0, motionY + .068), dz, 2, true);
        }
    }

    public boolean mergeInto(EntityGust other) {
        if (worldObj.isRemote || other == this
            || isDead
            || other.isDead
            || other.worldObj != worldObj
            || getDistanceSqToEntity(other) > 4) return false;
        other.setPosition((posX + other.posX) * .5, (posY + other.posY) * .5, (posZ + other.posZ) * .5);
        other.setGustDir(
            getGustDir(0) + other.getGustDir(0),
            getGustDir(1) + other.getGustDir(1),
            getGustDir(2) + other.getGustDir(2));
        other.age = Math.max(age, other.age);
        setDead();
        return true;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        n.setBoolean("VerticalTornado", getVertical());
        n.setFloat("GustDirX", getGustDir(0));
        n.setFloat("GustDirY", getGustDir(1));
        n.setFloat("GustDirZ", getGustDir(2));
        n.setInteger("Age", age);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        setVertical(n.getBoolean("VerticalTornado"));
        setGustDir(n.getFloat("GustDirX"), n.getFloat("GustDirY"), n.getFloat("GustDirZ"));
        age = MathHelper.clamp_int(n.getInteger("Age"), 0, 301);
    }
}
