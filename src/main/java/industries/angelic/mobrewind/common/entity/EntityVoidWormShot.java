/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import industries.angelic.mobrewind.api.voidworm.VoidWormRegistry;
import industries.angelic.mobrewind.config.MobConfig;

/** Source straight/homing/ballistic phases; the server alone sweeps, steers, hits and expires it. */
public final class EntityVoidWormShot extends Entity {

    private EntityLivingBase shooter;
    private UUID shooterId;
    private boolean leftOwner, impacting;
    private int age, interpolation, lookupDelay;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;
    public float prevStopHomingProgress;

    public EntityVoidWormShot(World world) {
        super(world);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    public EntityVoidWormShot(World world, EntityLivingBase owner) {
        this(world);
        setShooter(owner);
        double yaw = Math.toRadians(owner.renderYawOffset), side = (owner.width + 1) * .35;
        setPosition(owner.posX - side * Math.sin(yaw), owner.posY + 1, owner.posZ + side * Math.cos(yaw));
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0F);
        dataWatcher.addObject(22, 0);
    }

    public float getStopHomingProgress() {
        return dataWatcher.getWatchableObjectFloat(21);
    }

    public int getShotAge() {
        return worldObj.isRemote ? dataWatcher.getWatchableObjectInt(22) : age;
    }

    public void setShooter(EntityLivingBase owner) {
        shooter = owner;
        shooterId = owner == null ? null : owner.getUniqueID();
        dataWatcher.updateObject(20, owner == null ? 0 : owner.getEntityId());
    }

    public EntityLivingBase getShooter() {
        Entity owner = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
        if (owner instanceof EntityLivingBase && !owner.isDead
            && (worldObj.isRemote || owner == shooter || shooterId != null && shooterId.equals(owner.getUniqueID())))
            return (EntityLivingBase) owner;
        if (worldObj.isRemote || shooterId == null || lookupDelay > 0) return null;
        lookupDelay = 20;
        for (Object o : worldObj.loadedEntityList) {
            Entity e = (Entity) o;
            if (e instanceof EntityLivingBase && !e.isDead && shooterId.equals(e.getUniqueID())) {
                setShooter((EntityLivingBase) e);
                return shooter;
            }
        }
        return null;
    }

    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(length) || length < 1E-8 || !Float.isFinite(speed + inaccuracy)) return;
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
        interpolation = Math.max(1, Math.min(10, steps));
    }

    @Override
    public void onUpdate() {
        prevStopHomingProgress = getStopHomingProgress();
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
            motionX = motionY = motionZ = 0;
            return;
        }
        if (lookupDelay > 0) lookupDelay--;
        if (++age > 400 || isDead || !Double.isFinite(motionX + motionY + motionZ) || isInWater()) {
            setDead();
            return;
        }
        dataWatcher.updateObject(22, age);
        EntityLivingBase owner = getShooter();
        if (age > 40) {
            int progress = Math.min(40, (int) getStopHomingProgress() + 1);
            dataWatcher.updateObject(21, (float) progress);
            EntityLivingBase target = owner instanceof EntityLiving ? ((EntityLiving) owner).getAttackTarget() : null;
            if (progress < 40 && target != null && target.isEntityAlive() && target.worldObj == worldObj) {
                double dx = target.posX - posX, dy = target.posY + target.getEyeHeight() - posY,
                    dz = target.posZ - posZ;
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (length > 1E-8) {
                    double speed = VoidWormMath.homingSpeed(progress) / length;
                    motionX = dx * speed;
                    motionY = dy * speed;
                    motionZ = dz * speed;
                }
            } else motionY -= .09;
        }
        // Invalid NBT or external velocity writes must not turn a swept query into an unbounded chunk scan.
        double speedSquared = motionX * motionX + motionY * motionY + motionZ * motionZ;
        if (!Double.isFinite(speedSquared)) {
            setDead();
            return;
        }
        if (speedSquared > 16) {
            double factor = 4 / Math.sqrt(speedSquared);
            motionX *= factor;
            motionY *= factor;
            motionZ *= factor;
        }
        if (!worldObj.checkChunksExist(
            MathHelper.floor_double(Math.min(posX, posX + motionX)) - 1,
            0,
            MathHelper.floor_double(Math.min(posZ, posZ + motionZ)) - 1,
            MathHelper.floor_double(Math.max(posX, posX + motionX)) + 1,
            255,
            MathHelper.floor_double(Math.max(posZ, posZ + motionZ)) + 1)) {
            setDead();
            return;
        }
        if (!leftOwner && (owner == null || !owner.boundingBox.expand(1, 1, 1)
            .intersectsWith(boundingBox))) leftOwner = true;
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
            if (e.isDead || !e.canBeCollidedWith()
                || e instanceof IVoidWormEntity
                || e instanceof EntityVoidWormShot
                || !leftOwner && owner != null && root(e) == root(owner)) continue;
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
            return;
        }
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        motionX *= .99F;
        motionY *= .99F;
        motionZ *= .99F;
        rotationYaw += VoidWormMath.wrap((float) Math.toDegrees(Math.atan2(motionX, motionZ)) - rotationYaw) * .2F;
        rotationPitch += VoidWormMath.wrap(
            (float) Math.toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)))
                - rotationPitch)
            * .2F;
        if (isInWater() || !worldObj.func_147461_a(boundingBox)
            .isEmpty()) setDead();
    }

    public void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote || impacting || isDead) return;
        impacting = true;
        try {
            EntityLivingBase owner = getShooter();
            Entity target = hit.entityHit;
            double x = posX, y = posY, z = posZ;
            double tx = target == null ? 0 : target.posX, ty = target == null ? 0 : target.posY,
                tz = target == null ? 0 : target.posZ;
            if (owner != null && target != null
                && !target.isDead
                && !(target instanceof IVoidWormEntity)
                && VoidWormRegistry.permit(Kind.SHOT, this, target)
                && !isDead
                && target.worldObj == worldObj
                && !target.isDead
                && getShooter() == owner
                && posX == x
                && posY == y
                && posZ == z
                && target.posX == tx
                && target.posY == ty
                && target.posZ == tz) {
                EntityLivingBase living = target instanceof EntityLivingBase ? (EntityLivingBase) target : null;
                float hp = living == null ? 0 : living.getHealth() + living.getAbsorptionAmount();
                boolean accepted = target.attackEntityFrom(
                    DamageSource.causeThrownDamage(this, owner),
                    (float) (4 * MobConfig.voidWormDamageModifier));
                if (accepted && target instanceof EntityPlayer
                    && living.getHealth() + living.getAbsorptionAmount() < hp)
                    VoidWormRegistry.disableShield((EntityPlayer) target);
            }
        } finally {
            playSound("dig.glass", 1, .5F);
            setDead();
            impacting = false;
        }
    }

    private static Entity root(Entity e) {
        for (int i = 0; e.ridingEntity != null && i < 32; i++) e = e.ridingEntity;
        return e;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        if (shooterId != null) n.setString("Owner", shooterId.toString());
        n.setBoolean("LeftOwner", leftOwner);
        n.setInteger("Age", age);
        n.setFloat("HomeTime", getStopHomingProgress());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        try {
            shooterId = UUID.fromString(n.getString("Owner"));
        } catch (IllegalArgumentException ignored) {
            shooterId = null;
        }
        shooter = null;
        lookupDelay = 0;
        leftOwner = n.getBoolean("LeftOwner");
        age = Math.max(0, Math.min(401, n.getInteger("Age")));
        dataWatcher.updateObject(22, age);
        dataWatcher.updateObject(21, VoidWormMath.clamp(n.getFloat("HomeTime"), 0, 40));
    }
}
