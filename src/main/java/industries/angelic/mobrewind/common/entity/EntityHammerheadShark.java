/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowBoatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomSwimmingGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.boat.BoatRegistry;
import industries.angelic.mobrewind.api.hammerhead.HammerheadRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

public final class EntityHammerheadShark extends EntityWaterMob {

    /** Its navigator keeps to water. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    public static final Behavior<EntityHammerheadShark> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityHammerheadShark>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(
                        2,
                        "injured",
                        p -> new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            50,
                            false,
                            true,
                            e -> e.getHealth() <= e.getMaxHealth() * .5))
                    .add(
                        2,
                        "squid",
                        p -> new EntityAINearestTarget3D<>(p, NAV, EntitySquid.class, 50, false, true, e -> true))
                    .add(
                        2,
                        "mimicOctopus",
                        p -> new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            80,
                            false,
                            true,
                            HammerheadRegistry::isMimicOctopus))
                    .add(
                        3,
                        "schoolingFish",
                        p -> new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            70,
                            false,
                            true,
                            HammerheadRegistry::isSchoolingFish))
                    .build(),
                ModernGoals.<EntityHammerheadShark>goalSelector()
                    .add(1, "findWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(1, "circlePrey", CirclePreyGoal::new)
                    .add(4, "swim", p -> new RandomSwimmingGoal<>(p, NAV, 0.6D, 7))
                    .add(4, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(8, "followBoat", FollowBoat::new)
                    .add(
                        9,
                        "avoidGuardians",
                        p -> new AvoidEntityGoal<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            HammerheadRegistry::isGuardian,
                            8.0F,
                            1.0D,
                            1.0D,
                            e -> true))
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1.0F): a slow-turning swim along its heading.
        .motor(AquaticMotor.of(1.0F))
        .headOwnedByMob()
        .build();

    private int circleTime, circleLimit;

    public EntityHammerheadShark(World world) {
        super(world);
        setSize(2.4F, 1.25F);
        stepHeight = 1;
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

                + " circle="
                + circleTime
                + " limit="
                + circleLimit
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
        return circleTime;
    }

    public int getCirclingLimit() {
        return circleLimit;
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

    private boolean isTracing() {
        return MobRewind.isDebugMode() && ticksExisted <= 4800
            && hasCustomNameTag()
            && getCustomNameTag().startsWith("HammerheadTrace");
    }

    public void trace(String event, String detail) {
        if (isTracing())
            MobRewind.LOG.info("[HAMMERHEAD17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    /**
     * Modern's {@code FollowBoatGoal} for any boat the boat registry knows, only in the water with no prey, as Mob
     * Rewind's was: Alex's Mobs' follows a rower even while it circles prey, two goals steering at once.
     */
    private static final class FollowBoat extends FollowBoatGoal<EntityHammerheadShark> {

        FollowBoat(String path) {
            super(path, NAV);
        }

        @Override
        public boolean canUse() {
            return mob.isInWater() && mob.getAttackTarget() == null && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isInWater() && mob.getAttackTarget() == null && super.canContinueToUse();
        }

        @Override
        protected EntityPlayer rowerNearby() {
            return BoatRegistry
                .getPlayerDriver(BoatRegistry.findMovingBoat(mob.worldObj, mob.boundingBox.expand(5, 5, 5)));
        }

        @Override
        protected Entity boatOf(EntityPlayer player) {
            return BoatRegistry.getPassengerBoat(player);
        }
    }

    /**
     * Alex's Mobs' {@code CirclePreyGoal}: with prey within 25 blocks it circles it 5 to 10 blocks out for 360 to 439
     * of its ticks, then charges and bites, sometimes losing a tooth; from further it closes in.
     */
    private static final class CirclePreyGoal extends ModernGoal<EntityHammerheadShark> {

        private float radius;
        private boolean clockwise;

        CirclePreyGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.isInWater() && mob.getAttackTarget() != null
                && mob.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public void start() {
            restart();
            mob.trace("CIRCLE_START", "limit=" + mob.circleLimit + " radius=" + radius);
        }

        private void restart() {
            mob.circleTime = 0;
            mob.circleLimit = 360 + random().nextInt(80);
            radius = 5 + random().nextFloat() * 5;
            clockwise = random().nextBoolean();
        }

        @Override
        public void stop() {
            restart();
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double dist = mob.getDistanceToEntity(target);
            if (mob.circleTime >= mob.circleLimit) {
                lookControl().setLookAt(target, 30, 30);
                navigation().moveTo(target, 1.5D);
                if (dist < 2) {
                    mob.biteTarget(target);
                    restart();
                }
            } else if (dist <= 25) {
                mob.circleTime++;
                double angle = Math.toRadians(clockwise ? -mob.circleTime : mob.circleTime);
                int x = MathHelper.floor_double(target.posX + .5 + radius * Math.sin(angle)),
                    y = MathHelper.floor_double(mob.posY),
                    z = MathHelper.floor_double(target.posZ + .5 + radius * Math.cos(angle));
                if (mob.isWater(x, y, z)) navigation().moveTo(x + .5, y + .5, z + .5, .6D);
            } else {
                lookControl().setLookAt(target, 30, 30);
                navigation().moveTo(target, .8D);
            }
        }
    }
}
