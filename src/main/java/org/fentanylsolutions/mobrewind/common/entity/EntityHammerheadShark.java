/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.boat.BoatRegistry;
import org.fentanylsolutions.mobrewind.api.hammerhead.HammerheadRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.AquaticMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.WaterPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

public final class EntityHammerheadShark extends EntityWaterMob {

    private final CirclePreyGoal circle = new CirclePreyGoal();

    public EntityHammerheadShark(World world) {
        super(world);
        setSize(2.4F, 1.25F);
        stepHeight = 1;
        AccessorEntityLiving access = (AccessorEntityLiving) (Object) this;
        access.mobrewind$setMoveHelper(new AquaticMoveHelper(this));
        access.mobrewind$setNavigator(new WaterPathNavigator(this, world, 1.5));
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) (Object) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(1, new ReturnWaterGoal());
        tasks.addTask(1, circle);
        tasks.addTask(4, new RandomSwimGoal());
        tasks.addTask(4, new EntityAILookIdle(this));
        tasks.addTask(8, new BoatGoal());
        tasks.addTask(9, new AvoidGuardianGoal());
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(
            2,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                50,
                false,
                true,
                e -> ((EntityLivingBase) e).getHealth() <= ((EntityLivingBase) e).getMaxHealth() * .5));
        targetTasks.addTask(2, new EntityAINearestTarget3D(this, EntitySquid.class, 50, false, true, null));
        targetTasks.addTask(
            2,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                80,
                false,
                true,
                e -> HammerheadRegistry.isMimicOctopus((EntityLivingBase) e)));
        targetTasks.addTask(
            3,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                70,
                false,
                true,
                e -> HammerheadRegistry.isSchoolingFish((EntityLivingBase) e)));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(5);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.5);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote && isTracing() && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId())
                + " prey="
                + targetDetails(getAttackTarget())
                + " navigation="
                + navigationDetails()
                + " controller="
                + ((AquaticMoveHelper) getMoveHelper()).debugState()
                + " circle="
                + circle.time
                + " limit="
                + circle.limit
                + " water="
                + isInWater()
                + " air="
                + getAir());
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateGait();
            return;
        }
        if (isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            if (getAttackTarget() == null) motionY -= .005;
            updateGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateGait() {
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        // The source model ignores independent look yaw. Body travel history owns its render transform.
        renderYawOffset = rotationYaw;
        if (worldObj.isRemote) prevRenderYawOffset = prevRotationYaw;
        return limb;
    }

    @Override
    public void handleHealthUpdate(byte event) {
        float limb = limbSwingAmount, prev = prevLimbSwingAmount;
        super.handleHealthUpdate(event);
        if (event == 2) {
            limbSwingAmount = limb;
            prevLimbSwingAmount = prev;
        }
    }

    public boolean biteTarget(EntityLivingBase victim) {
        if (worldObj.isRemote || victim == null
            || !victim.isEntityAlive()
            || getDistanceToEntity(victim) >= 2
            || !canEntityBeSeen(victim)) return false;
        boolean accepted = victim.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        if (accepted) {
            if (rand.nextFloat() < .3F) dropItem(ModItems.SHARK_TOOTH, 1);
            trace("BITE", "victim=" + victim.getEntityId() + " health=" + victim.getHealth());
        }
        return accepted;
    }

    @Override
    public boolean getCanSpawnHere() {
        return posY > 45 && posY < 63
            && isWater(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))
            && (MobConfig.hammerheadSharkSpawnRolls <= 0 || rand.nextInt(MobConfig.hammerheadSharkSpawnRolls) == 0)
            && super.getCanSpawnHere()
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    private boolean isWater(int x, int y, int z) {
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    public int getCirclingTime() {
        return circle.time;
    }

    public int getCirclingLimit() {
        return circle.limit;
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        EntityLivingBase previous = getAttackTarget();
        super.setAttackTarget(target);
        if (previous != target && isTracing())
            trace("TARGET_CHANGE", "old=" + targetDetails(previous) + " new=" + targetDetails(target));
    }

    private String targetDetails(EntityLivingBase target) {
        return target == null ? "none"
            : target.getEntityId() + ":"
                + target.getClass()
                    .getSimpleName()
                + "@"
                + target.posX
                + ","
                + target.posY
                + ","
                + target.posZ
                + " hp="
                + target.getHealth()
                + " alive="
                + target.isEntityAlive()
                + " distance="
                + getDistanceToEntity(target)
                + " visible="
                + canEntityBeSeen(target);
    }

    private String navigationDetails() {
        net.minecraft.pathfinding.PathEntity path = getNavigator().getPath();
        if (path == null || path.isFinished()) return "none";
        return path.getCurrentPathIndex() + "/" + path.getCurrentPathLength() + " next=" + path.getPosition(this);
    }

    private boolean isTracing() {
        return MobRewind.isDebugMode() && ticksExisted <= 4800
            && hasCustomNameTag()
            && getCustomNameTag().startsWith("HammerheadTrace");
    }

    public void trace(String event, String detail) {
        if (isTracing())
            MobRewind.LOG.info("[HAMMERHEAD17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    private final class CirclePreyGoal extends EntityAIBase {

        int time, limit;
        float radius;
        boolean clockwise;

        CirclePreyGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return isInWater() && getAttackTarget() != null && getAttackTarget().isEntityAlive();
        }

        @Override
        public void startExecuting() {
            time = 0;
            limit = 360 + rand.nextInt(80);
            radius = 5 + rand.nextFloat() * 5;
            clockwise = rand.nextBoolean();
            trace("CIRCLE_START", "limit=" + limit + " radius=" + radius);
        }

        @Override
        public void resetTask() {
            if (isTracing()) trace("CIRCLE_STOP", "prey=" + targetDetails(getAttackTarget()) + " time=" + time);
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            if (ticksExisted % 2 == 0 || !shouldExecute()) return;
            EntityLivingBase target = getAttackTarget();
            if (time >= limit) {
                faceEntity(target, 30, 30);
                boolean route = getNavigator().tryMoveToEntityLiving(target, 1.5);
                if (isTracing() && ticksExisted % 20 == 1) trace(
                    "CHASE",
                    "route=" + route + " prey=" + targetDetails(target) + " path=" + navigationDetails());
                if (getDistanceToEntity(target) < 2) {
                    boolean accepted = biteTarget(target);
                    if (isTracing()) trace("BITE_ATTEMPT", "accepted=" + accepted + " prey=" + targetDetails(target));
                    startExecuting();
                }
            } else if (getDistanceToEntity(target) <= 25) {
                time++;
                double angle = Math.toRadians(clockwise ? -time : time);
                int x = MathHelper.floor_double(target.posX + .5 + radius * Math.sin(angle)),
                    y = MathHelper.floor_double(posY),
                    z = MathHelper.floor_double(target.posZ + .5 + radius * Math.cos(angle));
                if (isWater(x, y, z)) getNavigator().tryMoveToXYZ(x + .5, y, z + .5, .6);
                if (time == limit) trace("CHARGE", "elapsed=" + time);
            } else {
                faceEntity(target, 30, 30);
                getNavigator().tryMoveToEntityLiving(target, .8);
            }
        }
    }

    private final class RandomSwimGoal extends EntityAIBase {

        double x, y, z;

        RandomSwimGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInWater() || getAttackTarget() != null || rand.nextInt(7) != 0) return false;
            for (int i = 0; i < 10; i++) {
                x = MathHelper.floor_double(posX) + rand.nextInt(21) - 10 + .5;
                y = MathHelper.floor_double(posY) + rand.nextInt(15) - 7;
                z = MathHelper.floor_double(posZ) + rand.nextInt(21) - 10 + .5;
                if (((WaterPathNavigator) getNavigator()).clearWater((int) Math.floor(x), (int) y, (int) Math.floor(z)))
                    return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(x, y, z, .6);
        }

        @Override
        public boolean continueExecuting() {
            return isInWater() && getAttackTarget() == null && !getNavigator().noPath();
        }

        @Override
        public void resetTask() {
            getNavigator().clearPathEntity();
        }
    }

    private final class ReturnWaterGoal extends EntityAIBase {

        int x, y, z, cooldown;
        boolean found;

        ReturnWaterGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (isInWater() || --cooldown > 0) return false;
            cooldown = 20;
            found = false;
            double best = Double.MAX_VALUE;
            int ox = MathHelper.floor_double(posX), oy = MathHelper.floor_double(posY),
                oz = MathHelper.floor_double(posZ);
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) for (int dy = -3; dy <= 1; dy++) {
                double dist = dx * dx + dz * dz + dy * dy;
                if (dist >= best) continue;
                if (((WaterPathNavigator) getNavigator()).clearWater(ox + dx, oy + dy, oz + dz)) {
                    x = ox + dx;
                    y = oy + dy;
                    z = oz + dz;
                    best = dist;
                    found = true;
                }
            }
            return found;
        }

        @Override
        public boolean continueExecuting() {
            return found && !isInWater() && isWater(x, y, z);
        }

        @Override
        public void updateTask() {
            if (ticksExisted % 10 == 0) getNavigator().tryMoveToXYZ(x + .5, y, z + .5, 1);
            if (getNavigator().noPath()) getMoveHelper().setMoveTo(x + .5, y, z + .5, 1);
        }

        @Override
        public void resetTask() {
            found = false;
            getNavigator().clearPathEntity();
        }
    }

    private final class BoatGoal extends EntityAIBase {

        Entity boat;
        EntityPlayer driver;

        // Modern FollowBoatGoal claims no flags. A MOVE mutex lets random swimming evict boat following.
        BoatGoal() {}

        @Override
        public boolean shouldExecute() {
            if (!isInWater() || getAttackTarget() != null) return false;
            boat = BoatRegistry.findMovingBoat(worldObj, boundingBox.expand(5, 5, 5));
            driver = BoatRegistry.getPlayerDriver(boat);
            return driver != null;
        }

        @Override
        public void startExecuting() {
            trace(
                "BOAT_START",
                "boat=" + boat.getEntityId()
                    + " type="
                    + boat.getClass()
                        .getName()
                    + " driver="
                    + driver.getEntityId());
        }

        @Override
        public boolean continueExecuting() {
            return boat != null && !boat.isDead
                && isInWater()
                && getAttackTarget() == null
                && getDistanceSqToEntity(boat) < 256
                && driver != null
                && BoatRegistry.getPlayerDriver(boat) == driver;
        }

        @Override
        public void updateTask() {
            if (!continueExecuting()) return;
            if (ticksExisted % 10 == 0) {
                // Vanilla boats have a lower collision hull than EFR boats. Keep the full shark below it.
                double y = Math.min(boat.posY - 1, boat.boundingBox.minY - height - .1);
                boolean route = getNavigator().tryMoveToXYZ(boat.posX, y, boat.posZ, 1);
                trace("BOAT_PATH", "boat=" + boat.getEntityId() + " route=" + route + " y=" + y);
            }
        }

        @Override
        public void resetTask() {
            trace("BOAT_STOP", "boat=" + (boat == null ? -1 : boat.getEntityId()));
            boat = null;
            driver = null;
            getNavigator().clearPathEntity();
        }
    }

    private final class AvoidGuardianGoal extends EntityAIBase {

        EntityLivingBase guardian;

        AvoidGuardianGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInWater()) return false;
            for (Object e : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(8, 3, 8)))
                if (HammerheadRegistry.isGuardian((EntityLivingBase) e)) {
                    guardian = (EntityLivingBase) e;
                    return true;
                }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return guardian != null && guardian.isEntityAlive() && isInWater() && getDistanceSqToEntity(guardian) < 64;
        }

        @Override
        public void updateTask() {
            if (ticksExisted % 10 == 0) getNavigator()
                .tryMoveToXYZ(posX + (posX - guardian.posX) * 2, posY, posZ + (posZ - guardian.posZ) * 2, 1);
        }

        @Override
        public void resetTask() {
            guardian = null;
            getNavigator().clearPathEntity();
        }
    }
}
