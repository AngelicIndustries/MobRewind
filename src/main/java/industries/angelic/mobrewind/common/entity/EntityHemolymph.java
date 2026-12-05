/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.mobrewind.MobRewind;

/** Source-piercing hemolymph; bounded lifetime, server-only hit authority and saved ownership. */
public final class EntityHemolymph extends Entity {

    private EntityLivingBase shooter;
    private UUID shooterId;
    private boolean leftOwner, impacting;
    private int age, interpolation;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;

    public EntityHemolymph(World world) {
        super(world);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    public EntityHemolymph(World world, EntityWarpedMosco owner) {
        this(world);
        setShooter(owner);
        double yaw = Math.toRadians(owner.renderYawOffset), side = (owner.width + 1) * .35;
        setPosition(
            owner.posX - side * Math.sin(yaw),
            owner.posY + owner.getEyeHeight() + .2,
            owner.posZ + side * Math.cos(yaw));
    }

    public EntityHemolymph(World world, EntityLivingBase owner, boolean right) {
        this(world);
        setShooter(owner);
        double yaw = Math.toRadians(owner.rotationYawHead + (right ? 60 : -60));
        setPosition(
            owner.posX - owner.width * .5 * Math.sin(yaw),
            owner.posY + owner.getEyeHeight() - .2,
            owner.posZ + owner.width * .5 * Math.cos(yaw));
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, 0);
    }

    public void setShooter(EntityLivingBase owner) {
        shooter = owner;
        shooterId = owner == null ? null : owner.getUniqueID();
        dataWatcher.updateObject(20, owner == null ? 0 : owner.getEntityId());
    }

    public EntityLivingBase getShooter() {
        if (worldObj.isRemote) {
            Entity owner = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
            return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null;
        }
        if (shooter != null && !shooter.isDead && shooter.worldObj == worldObj) return shooter;
        if (shooterId != null) for (Object o : worldObj.loadedEntityList) {
            Entity e = (Entity) o;
            if (e instanceof EntityLivingBase && shooterId.equals(e.getUniqueID())) {
                shooter = (EntityLivingBase) e;
                return shooter;
            }
        }
        return null;
    }

    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(length) || length < 1E-8) return;
        motionX = (x / length + rand.nextGaussian() * .0075F * inaccuracy) * speed;
        motionY = (y / length + rand.nextGaussian() * .0075F * inaccuracy) * speed;
        motionZ = (z / length + rand.nextGaussian() * .0075F * inaccuracy) * speed;
        rotationYaw = prevRotationYaw = (float) Math.toDegrees(Math.atan2(motionX, motionZ));
        rotationPitch = prevRotationPitch = (float) Math
            .toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)));
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        targetX = x;
        targetY = y;
        targetZ = z;
        targetYaw = yaw;
        targetPitch = pitch;
        interpolation = Math.max(1, steps);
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
                rotationYaw += MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw) / interpolation;
                rotationPitch += MathHelper.wrapAngleTo180_float(targetPitch - rotationPitch) / interpolation;
                interpolation--;
            }
            double a = (rand.nextFloat() - .5) * .5, b = (rand.nextFloat() - .5) * .5, c = (rand.nextFloat() - .5) * .5;
            MobRewind.proxy.spawnHemolymphParticle(posX + a, posY + b, posZ + c, a * .1, b * .1, c * .1);
            return;
        }
        if (++age > 200 || !Double.isFinite(motionX + motionY + motionZ)
            || isInWater()
            || !worldObj.blockExists(
                MathHelper.floor_double(posX + motionX),
                MathHelper.floor_double(posY + motionY),
                MathHelper.floor_double(posZ + motionZ))) {
            setDead();
            return;
        }
        EntityLivingBase owner = getShooter();
        if (!leftOwner) {
            boolean overlapsRoot = false;
            if (owner != null) for (Object object : worldObj.getEntitiesWithinAABBExcludingEntity(
                this,
                boundingBox.addCoord(motionX, motionY, motionZ)
                    .expand(1, 1, 1))) {
                        Entity e = (Entity) object;
                        if (!e.isDead && e.canBeCollidedWith() && root(e) == root(owner)) {
                            overlapsRoot = true;
                            break;
                        }
                    }
            leftOwner = !overlapsRoot;
        }
        Vec3 from = Vec3.createVectorHelper(posX, posY, posZ),
            to = Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ);
        // 1.7.10's block trace moves the start it is given, which the entity checks below still need.
        MovingObjectPosition hit = worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord), to);
        double nearest = hit == null ? from.distanceTo(to) : from.distanceTo(hit.hitVec);
        for (Object o : worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            boundingBox.addCoord(motionX, motionY, motionZ)
                .expand(1, 1, 1))) {
            Entity e = (Entity) o;
            if (e.isDead || !e.canBeCollidedWith() || !leftOwner && owner != null && root(e) == root(owner)) continue;
            AxisAlignedBB box = e.boundingBox.expand(.3, .3, .3);
            MovingObjectPosition intercept = box.calculateIntercept(from, to);
            double distance = box.isVecInside(from) ? 0
                : intercept == null ? Double.MAX_VALUE : from.distanceTo(intercept.hitVec);
            if (distance < nearest) {
                nearest = distance;
                hit = new MovingObjectPosition(e);
            }
        }
        if (hit != null) {
            onImpact(hit);
            if (isDead) return;
        }
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        motionX *= .99F;
        motionY = motionY * .99F - .02F;
        motionZ *= .99F;
        rotationYaw += MathHelper
            .wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(motionX, motionZ)) - rotationYaw) * .2F;
        rotationPitch += MathHelper.wrapAngleTo180_float(
            (float) Math.toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)))
                - rotationPitch)
            * .2F;
        if (isInWater() || !worldObj.getCollidingBoundingBoxes(this, boundingBox)
            .isEmpty()) setDead();
    }

    public void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote || impacting || isDead) return;
        if (hit.entityHit == null) {
            setDead();
            return;
        }
        impacting = true;
        try {
            EntityLivingBase owner = getShooter();
            Entity target = hit.entityHit;
            if (owner != null && !target.isDead) {
                EntityLivingBase living = target instanceof EntityLivingBase ? (EntityLivingBase) target : null;
                float hp = living == null ? 0 : living.getHealth() + living.getAbsorptionAmount();
                double x = target.motionX, y = target.motionY, z = target.motionZ;
                target.attackEntityFrom(DamageSource.causeThrownDamage(this, owner), 7);
                if (living != null && living.getHealth() + living.getAbsorptionAmount() >= hp) {
                    target.motionX = x;
                    target.motionY = y;
                    target.motionZ = z;
                }
            }
        } finally {
            impacting = false;
        }
    }

    private static Entity root(Entity e) {
        // Legacy permits one passenger, but nested mounts still share a root vehicle.
        for (int depth = 0; e.ridingEntity != null && depth < 32; depth++) e = e.ridingEntity;
        return e;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        if (shooterId != null) n.setString("Owner", shooterId.toString());
        n.setBoolean("LeftOwner", leftOwner);
        n.setInteger("Age", age);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        try {
            shooterId = UUID.fromString(n.getString("Owner"));
        } catch (IllegalArgumentException ignored) {
            shooterId = null;
        }
        shooter = null;
        leftOwner = n.getBoolean("LeftOwner");
        age = MathHelper.clamp_int(n.getInteger("Age"), 0, 201);
    }
}
