/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.straddler.StraddlerEvent;
import org.fentanylsolutions.mobrewind.api.straddler.StraddlerRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.AmphibiousPathNavigator;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.StraddlerMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/** Lava-surface artillery. No ranged ammo gate: the source count watcher is only saved metadata. */
public final class EntityStraddler extends EntityMob implements IAnimatedEntity {

    public static final Animation ANIMATION_LAUNCH = Animation.create(30);
    private static final Animation[] ANIMATIONS = { ANIMATION_LAUNCH };
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private double beforeTravelX, beforeTravelZ;
    private boolean noAI, launching, emitted;
    private final StraddlerMoveHelper movement;

    public EntityStraddler(World world) {
        super(world);
        setSize(1.65F, 3);
        stepHeight = .6F;
        isImmuneToFire = true;
        movement = new StraddlerMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new AmphibiousPathNavigator(this, world) {

            @Override
            public boolean clearWater(int x, int y, int z) {
                // Surface walker, not an underwater lava swimmer. Water/ground routes remain valid.
                if (world.blockExists(x, y + 1, z) && world.getBlock(x, y + 1, z)
                    .getMaterial() == Material.lava) return false;
                return super.clearWater(x, y, z);
            }
        });
        ((AccessorEntityAITasks) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(1, new Shoot());
        tasks.addTask(7, new EntityAIBase() {

            private Vec3 destination;
            {
                setMutexBits(1);
            }

            @Override
            public boolean shouldExecute() {
                if (noAI || rand.nextInt(60) != 0) return false;
                destination = RandomPositionGenerator.findRandomTarget(EntityStraddler.this, 10, 7);
                return destination != null;
            }

            @Override
            public void startExecuting() {
                getNavigator().tryMoveToXYZ(destination.xCoord, destination.yCoord, destination.zCoord, 1);
            }

            @Override
            public boolean continueExecuting() {
                return !noAI && !getNavigator().noPath();
            }

            @Override
            public void resetTask() {
                getNavigator().clearPathEntity();
                movement.stop();
            }
        });
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8));
        tasks.addTask(8, new EntityAILookIdle(this));
        tasks.addTask(9, new EntityAIBase() {

            private EntityLivingBase watching;
            private int remaining;
            {
                setMutexBits(2);
            }

            @Override
            public boolean shouldExecute() {
                if (noAI || rand.nextFloat() >= .02F) return false;
                double closest = 64;
                watching = null;
                for (Object value : worldObj
                    .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(8, 3, 8))) {
                    EntityLivingBase e = (EntityLivingBase) value;
                    double distance = getDistanceSqToEntity(e);
                    if (e.isEntityAlive() && distance < closest && StraddlerRegistry.strider(e)) {
                        watching = e;
                        closest = distance;
                    }
                }
                return watching != null;
            }

            @Override
            public void startExecuting() {
                remaining = 40 + rand.nextInt(40);
            }

            @Override
            public boolean continueExecuting() {
                return !noAI && watching != null
                    && watching.isEntityAlive()
                    && watching.worldObj == worldObj
                    && getDistanceSqToEntity(watching) <= 64
                    && remaining > 0;
            }

            @Override
            public void updateTask() {
                getLookHelper().setLookPositionWithEntity(watching, 10, getVerticalFaceSpeed());
                remaining--;
            }

            @Override
            public void resetTask() {
                watching = null;
            }
        });
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestTarget3D(this, EntityPlayer.class, 10, true, false, null));
        targetTasks.addTask(3, new EntityAINearestTarget3D(this, EntityVillager.class, 10, true, false, null));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(28);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            getNavigator().clearPathEntity();
            movement.stop();
            setAttackTarget(null);
        }
    }

    @Override
    public int getTotalArmorValue() {
        return 5;
    }

    @Override
    protected float applyArmorCalculations(DamageSource d, float amount) {
        return d.isUnblockable() ? amount : EntityAlligatorSnappingTurtle.armoredDamage(amount, 5, 0);
    }

    @Override
    public void knockBack(net.minecraft.entity.Entity e, float amount, double x, double z) {
        double d = Math.sqrt(x * x + z * z);
        if (d < 1E-8) return;
        double resistance = 1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        if (resistance <= 0) return;
        motionX = motionX * .5 - x / d * .4 * resistance;
        motionZ = motionZ * .5 - z / d * .4 * resistance;
        motionY = Math.min(.4, motionY * .5 + .4 * resistance);
    }

    @Override
    public boolean attackEntityFrom(DamageSource d, float amount) {
        if (d.isFireDamage()) return false;
        float hp = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase revenge = getAITarget(), target = getAttackTarget();
        net.minecraft.entity.Entity old = entityToAttack;
        EntityPlayer p = attackingPlayer;
        int recent = recentlyHit;
        boolean hit = super.attackEntityFrom(d, amount);
        if (getHealth() + getAbsorptionAmount() >= hp) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(revenge);
            setAttackTarget(target);
            entityToAttack = old;
            attackingPlayer = p;
            recentlyHit = recent;
            return false;
        }
        return hit;
    }

    public int getStradpoleCount() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setStradpoleCount(int count) {
        dataWatcher.updateObject(20, MathHelper.clamp_int(count, 0, 100000));
    }

    public boolean shouldShoot() {
        return true;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:straddler_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:straddler_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected void fall(float distance) {
        if (StraddlerLiquids.depth(this, Material.lava) <= 0) super.fall(distance);
    }

    @Override
    protected float func_110146_f(float yaw, float amount) {
        renderYawOffset = rotationYaw;
        return amount;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            boolean lava = StraddlerLiquids.depth(this, Material.lava) > 0;
            float oldForward = moveForward;
            float speed = (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()
                * (animation == ANIMATION_LAUNCH ? .5F : 1)
                * (lava ? .2F : 1);
            setAIMoveSpeed(speed);
            setMoveForward(oldForward);
            if (lava || isInWater()) {
                // Modern LivingEntity zeros below .003; legacy zeros below .005 before travel.
                // Preserve the narrow source-valid range so slow lava acceleration can accumulate.
                if (motionX == 0 && Math.abs(beforeTravelX) >= .003 && Math.abs(beforeTravelX) < .005)
                    motionX = beforeTravelX;
                if (motionZ == 0 && Math.abs(beforeTravelZ) >= .003 && Math.abs(beforeTravelZ) < .005)
                    motionZ = beforeTravelZ;
                if (lava) {
                    double depth = StraddlerLiquids.depth(this, Material.lava);
                    // Preserve deep buoyancy; settle toward half-submersion without zeroing horizontal intent.
                    motionY = MathHelper.clamp_double((depth - .5) * .2, -.1, .2);
                    fallDistance = 0;
                }
                moveFlying(strafe, forward, speed);
                moveEntity(motionX, motionY, motionZ);
                motionX *= .9F;
                motionY *= .9F;
                motionZ *= .9F;
                if (getAttackTarget() == null && !lava) motionY -= .005;
                if (lava && StraddlerLiquids.depth(this, Material.lava) <= .52) onGround = true;
            } else super.moveEntityWithHeading(strafe, forward);
        }
        prevLimbSwingAmount = limbSwingAmount;
        double x = posX - prevPosX, z = posZ - prevPosZ;
        float gait = Math.min(1, (float) Math.sqrt(x * x + z * z) * 4);
        limbSwingAmount += (gait - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public void onLivingUpdate() {
        beforeTravelX = motionX;
        beforeTravelZ = motionZ;
        super.onLivingUpdate();
        if (!worldObj.isRemote && !noAI && isEntityAlive() && animation == ANIMATION_LAUNCH) {
            if (animationTick == 2) playSound("random.bow", 2, .8F + rand.nextFloat() * .4F);
            if (animationTick == 20 && !emitted) {
                emitted = true;
                launch(getAttackTarget());
            }
        }
        if (!worldObj.isRemote && ticksExisted % 10 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " anim="
                + animationTick
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId()));
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    boolean launch(EntityLivingBase target) {
        if (worldObj.isRemote || launching || noAI || !validTarget(target)) return false;
        launching = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.LAUNCH, this, null))
                || !validTarget(target)
                || noAI
                || !isEntityAlive()) return false;
            EntityStradpole pole = new EntityStradpole(worldObj);
            pole.setParentId(getUniqueID());
            pole.setPosition(posX, posY + getEyeHeight(), posZ);
            double x = target.posX - posX, y = target.posY + target.getEyeHeight() - 1.1F - pole.posY,
                z = target.posZ - posZ;
            pole.shoot(x, y + Math.sqrt(x * x + y * y + z * z) * .2, z, 2, 0);
            if (!worldObj.getCollidingBoundingBoxes(pole, pole.boundingBox)
                .isEmpty() || !worldObj.spawnEntityInWorld(pole)) return false;
            if (!validTarget(target) || !isEntityAlive() || noAI) {
                pole.setDead();
                return false;
            }
            playSound("random.bow", 2, 1 / (rand.nextFloat() * .4F + .8F));
            trace("LAUNCH", "pole=" + pole.getEntityId() + " target=" + target.getEntityId());
            return true;
        } finally {
            launching = false;
        }
    }

    private boolean validTarget(EntityLivingBase target) {
        return target != null && target.isEntityAlive()
            && target.worldObj == worldObj
            && getDistanceSqToEntity(target) <= 32 * 32
            && canEntityBeSeen(target)
            && !(target instanceof EntityStraddler)
            && !(target instanceof EntityStradpole)
            && (!(target instanceof EntityPlayer) || !((EntityPlayer) target).capabilities.disableDamage);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && (MobConfig.straddlerSpawnRolls <= 1 || rand.nextInt(MobConfig.straddlerSpawnRolls) == 0)
            && StraddlerRegistry.base(worldObj.getBlock(x, y, z), worldObj.getBlockMetadata(x, y, z))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (rand.nextFloat() < .2F + .05F * looting) entityDropItem(new ItemStack(ModItems.STRADDLITE), 0);
        int count = rand.nextInt(4) + Math.round(rand.nextFloat() * looting);
        ItemStack stone = StraddlerRegistry.basaltDrop();
        if (count > 0 && stone != null) {
            stone.stackSize = count;
            entityDropItem(stone, 0);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("StradpoleCount", getStradpoleCount());
        n.setBoolean("NoAI", noAI);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setStradpoleCount(n.getInteger("StradpoleCount"));
        setNoAI(n.getBoolean("NoAI"));
        animation = NO_ANIMATION;
        animationTick = 0;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value == null ? NO_ANIMATION : value;
        animationTick = 0;
        emitted = false;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        animationTick = tick;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    void startLaunch() {
        if (animation != ANIMATION_LAUNCH) AnimationHandler.INSTANCE.sendAnimationMessage(this, ANIMATION_LAUNCH);
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && MobConfig.debugStraddler)
            MobRewind.LOG.info("[STRADDLERTRACE17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    final class Shoot extends EntityAIBase {

        private int seen, strafing = -1;
        private boolean clockwise, backwards;

        Shoot() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !noAI && validTarget(getAttackTarget());
        }

        @Override
        public boolean continueExecuting() {
            return !noAI && getAttackTarget() != null && getAttackTarget().isEntityAlive();
        }

        @Override
        public void resetTask() {
            seen = 0;
            strafing = -1;
            getNavigator().clearPathEntity();
            movement.stop();
        }

        @Override
        public void updateTask() {
            if ((ticksExisted & 1) != 0) return;
            EntityLivingBase target = getAttackTarget();
            if (target == null) return;
            boolean sight = canEntityBeSeen(target);
            if (sight != (seen > 0)) seen = 0;
            seen += sight ? 1 : -1;
            double distance = getDistanceSqToEntity(target);
            if (distance <= 256 && seen >= 20) {
                getNavigator().clearPathEntity();
                strafing++;
            } else {
                getNavigator().tryMoveToEntityLiving(target, .5);
                strafing = -1;
            }
            if (strafing >= 20) {
                if (rand.nextFloat() < .3) clockwise = !clockwise;
                if (rand.nextFloat() < .3) backwards = !backwards;
                strafing = 0;
            }
            if (strafing >= 0) {
                if (distance > 192) backwards = false;
                else if (distance < 64) backwards = true;
                movement.strafe(backwards ? -.5F : .5F, clockwise ? .5F : -.5F, target);
            }
            getLookHelper().setLookPositionWithEntity(target, 30, 30);
            if (sight && validTarget(target)) startLaunch();
        }
    }
}
