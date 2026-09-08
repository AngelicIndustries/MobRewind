/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.snowleopard.SnowLeopardOfferingEvent;
import org.fentanylsolutions.mobrewind.api.snowleopard.SnowLeopardRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.entity.ai.SnowLeopardGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.SnowLeopardMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/** Wild cold-climate predator with protected claw/pounce transactions and exclusive movement ownership. */
public final class EntitySnowLeopard extends EntityAnimal implements IAnimatedEntity, IModernBabyGrowthAnimal {

    public static final Animation ANIMATION_ATTACK_R = Animation.create(13), ANIMATION_ATTACK_L = Animation.create(13);
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private EntityLivingBase clawVictim;
    private static final int SIT = 20, SLEEP = 21, SNEAK = 22, TACKLE = 23;
    public float prevSitProgress, sitProgress, prevSleepProgress, sleepProgress, prevSneakProgress, sneakProgress,
        prevTackleProgress, tackleProgress;
    private int sittingTime, maxSitTime = 75, leapTicks;
    private boolean slowed, foodGoalActive;
    private EntityLivingBase leapVictim;
    private boolean leapHit;
    private final SnowLeopardMoveHelper controller;

    public EntitySnowLeopard(World w) {
        super(w);
        setSize(1.2F, 1.3F);
        setScale(1);
        stepHeight = 2;
        controller = new SnowLeopardMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(controller);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, w));
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) (Object) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIPanic(this, 1.25) {

            @Override
            public boolean shouldExecute() {
                return isChild() && super.shouldExecute();
            }
        });
        tasks.addTask(3, new SnowLeopardGoals.Melee(this));
        tasks.addTask(5, new EntityAIMate(this, 1));
        tasks.addTask(6, new EntityAIFollowParent(this, 1.1));
        tasks.addTask(7, new SnowLeopardGoals.Food(this));
        tasks.addTask(8, new ModernRandomStrollGoal(this, 1, 70, 10, 7) {

            @Override
            public boolean shouldExecute() {
                return !isResting() && !isInLove() && getAttackTarget() == null && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return !isResting() && !isInLove() && getAttackTarget() == null && super.continueExecuting();
            }
        });
        tasks.addTask(9, new EntityAIWatchClosest(this, EntityPlayer.class, 15));
        tasks.addTask(9, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false) {

            @Override
            public boolean shouldExecute() {
                return !isChild() && super.shouldExecute();
            }
        });
        targetTasks.addTask(
            2,
            new EntityAINearestAttackableTarget(
                this,
                EntityLivingBase.class,
                5,
                false,
                true,
                e -> !isChild() && !isInLove()
                    && e instanceof EntityLivingBase
                    && SnowLeopardRegistry.isPrey((EntityLivingBase) e)));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        for (int i = SIT; i <= TACKLE; i++) dataWatcher.addObject(i, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.35F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntitySnowLeopard(worldObj);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return SnowLeopardRegistry.isBreeding(s);
    }

    public boolean isSitting() {
        return dataWatcher.getWatchableObjectByte(SIT) != 0;
    }

    public void setSitting(boolean v) {
        dataWatcher.updateObject(SIT, (byte) (v ? 1 : 0));
        if (v) stopMoving();
    }

    public boolean isSleeping() {
        return dataWatcher.getWatchableObjectByte(SLEEP) != 0;
    }

    public void setSleeping(boolean v) {
        dataWatcher.updateObject(SLEEP, (byte) (v ? 1 : 0));
        if (v) stopMoving();
    }

    public boolean isSLSneaking() {
        return dataWatcher.getWatchableObjectByte(SNEAK) != 0;
    }

    public void setSlSneaking(boolean v) {
        dataWatcher.updateObject(SNEAK, (byte) (v ? 1 : 0));
    }

    public boolean isTackling() {
        return dataWatcher.getWatchableObjectByte(TACKLE) != 0;
    }

    public void setTackling(boolean v) {
        dataWatcher.updateObject(TACKLE, (byte) (v ? 1 : 0));
    }

    public boolean isResting() {
        return isSitting() || isSleeping();
    }

    public boolean isLeaping() {
        return leapTicks > 0;
    }

    public void setFoodGoalActive(boolean v) {
        foodGoalActive = v;
        if (v) wake();
    }

    public boolean wantsFood() {
        return isEntityAlive() && !isInLove()
            && getAttackTarget() == null
            && !isLeaping()
            && animation == NO_ANIMATION
            && getHeldItem() == null;
    }

    public void wake() {
        setSitting(false);
        setSleeping(false);
        sittingTime = 0;
    }

    public void stopMoving() {
        if (controller != null) controller.stop();
        getNavigator().clearPathEntity();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevSleepProgress = sleepProgress;
        prevSneakProgress = sneakProgress;
        prevTackleProgress = tackleProgress;
        sitProgress = progress(sitProgress, isSitting(), 5, .5F);
        sleepProgress = progress(sleepProgress, isSleeping(), 5, .5F);
        sneakProgress = progress(sneakProgress, isSLSneaking(), 5, .5F);
        tackleProgress = progress(tackleProgress, isTackling(), 3, 1);
        if (!worldObj.isRemote) {
            if (isSLSneaking() != slowed) {
                slowed = isSLSneaking();
                getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(slowed ? .25F : .35F);
            }
            EntityLivingBase target = getAttackTarget();
            if (target != null && (!target.isEntityAlive() || isChild() || isInLove() && target != getAITarget())) {
                setAttackTarget(null);
                endLeap();
                setSlSneaking(false);
                stopMoving();
            }
            if (isResting() && (++sittingTime > maxSitTime || getAttackTarget() != null
                || isInLove()
                || isInWater()
                || foodGoalActive)) {
                wake();
                maxSitTime = 100 + rand.nextInt(50);
            }
            if (getAttackTarget() == null && !isInLove()
                && !foodGoalActive
                && getNavigator().noPath()
                && motionX * motionX + motionY * motionY + motionZ * motionZ < .03
                && animation == NO_ANIMATION
                && !isResting()
                && !isInWater()
                && rand.nextInt(340) == 0) {
                sittingTime = 0;
                if (rand.nextBoolean()) {
                    maxSitTime = 200 + rand.nextInt(800);
                    setSitting(true);
                } else {
                    maxSitTime = 2000 + rand.nextInt(2600);
                    setSleeping(true);
                }
            }
            if (animationTick == 7 && (animation == ANIMATION_ATTACK_L || animation == ANIMATION_ATTACK_R)) {
                EntityLivingBase victim = clawVictim;
                clawVictim = null;
                strike(victim, false);
            }
            if (leapTicks > 0) {
                leapTicks--;
                if (leapVictim == null || !leapVictim.isEntityAlive() || getAttackTarget() != leapVictim) {
                    endLeap();
                } else {
                    rotationYaw = SnowLeopardMoveHelper
                        .intentYaw(rotationYaw, leapVictim.posX - posX, leapVictim.posZ - posZ);
                    renderYawOffset = rotationYaw;
                    setTackling(!onGround);
                    if (!leapHit && getDistanceSqToEntity(leapVictim) < 9 && strike(leapVictim, true)) leapHit = true;
                    if (leapTicks == 0 || onGround && leapTicks <= 37) endLeap();
                }
            }
            if (MobRewind.isDebugMode() && hasCustomNameTag()
                && getCustomNameTag().startsWith("SnowLeopardTrace")
                && ticksExisted <= 3000
                && ticksExisted % 10 == 0) trace("TICK");
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private static float progress(float p, boolean on, float max, float step) {
        return MathHelper.clamp_float(p + (on ? step : -step), 0, max);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        boolean result = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && getHealth() + getAbsorptionAmount() < before) {
            wake();
            if (isChild() && source.getEntity() instanceof EntityLivingBase) {
                EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
                for (Object o : worldObj
                    .getEntitiesWithinAABB(EntitySnowLeopard.class, boundingBox.expand(64, 10, 64))) {
                    EntitySnowLeopard adult = (EntitySnowLeopard) o;
                    if (!adult.isChild() && adult.getAttackTarget() == null && attacker != adult)
                        adult.setAttackTarget(attacker);
                }
            }
        }
        return result;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || isChild() || !(target instanceof EntityLivingBase) || animation != NO_ANIMATION)
            return false;
        EntityLivingBase v = (EntityLivingBase) target;
        if (!validContact(v, false)) return false;
        clawVictim = v;
        setAnimation(rand.nextBoolean() ? ANIMATION_ATTACK_L : ANIMATION_ATTACK_R);
        return true;
    }

    private boolean validContact(EntityLivingBase v, boolean pounce) {
        if (v == null || v == this
            || !v.isEntityAlive()
            || v.worldObj != worldObj
            || getAttackTarget() != v
            || isChild()
            || !clearEye(this)
            || !clearEye(v)
            || !canEntityBeSeen(v)) return false;
        double reach = pounce ? 3 : width + v.width + .6;
        return getDistanceSqToEntity(v) < reach * reach;
    }

    private boolean strike(EntityLivingBase v, boolean pounce) {
        if (worldObj.isRemote || !validContact(v, pounce)) return false;
        float before = v.getHealth() + v.getAbsorptionAmount(),
            damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
                * (pounce ? 2.5F : 1);
        double mx = v.motionX, my = v.motionY, mz = v.motionZ;
        v.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        boolean accepted = v.getHealth() + v.getAbsorptionAmount() < before;
        if (!accepted) {
            v.motionX = mx;
            v.motionY = my;
            v.motionZ = mz;
            return false;
        }
        if (!pounce) {
            double angle = Math.toRadians(rotationYaw + (animation == ANIMATION_ATTACK_L ? 90 : -90));
            v.addVelocity(-Math.sin(angle) * .5, 0, Math.cos(angle) * .5);
            v.velocityChanged = true;
        }
        trace(pounce ? "POUNCE_HIT" : "CLAW_HIT");
        return true;
    }

    private boolean clearEye(EntityLivingBase e) {
        double y = e.posY + e.getEyeHeight();
        return worldObj
            .func_147461_a(
                net.minecraft.util.AxisAlignedBB
                    .getBoundingBox(e.posX - .001, y - .001, e.posZ - .001, e.posX + .001, y + .001, e.posZ + .001))
            .isEmpty();
    }

    public boolean beginLeap(EntityLivingBase v) {
        if (worldObj.isRemote || !onGround
            || isChild()
            || isResting()
            || v == null
            || !v.isEntityAlive()
            || getAttackTarget() != v
            || !canEntityBeSeen(v)) return false;
        double dx = v.posX - posX, dz = v.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1E-4) return false;
        stopMoving();
        setSlSneaking(false);
        motionX = dx / d * .9 + motionX * .8;
        motionZ = dz / d * .9 + motionZ * .8;
        motionY = .6F;
        leapTicks = 40;
        leapVictim = v;
        leapHit = false;
        setTackling(true);
        isAirBorne = true;
        velocityChanged = true;
        trace("LEAP");
        return true;
    }

    public void endLeap() {
        leapTicks = 0;
        leapVictim = null;
        leapHit = false;
        setTackling(false);
    }

    public boolean canTargetItem(ItemStack s) {
        return SnowLeopardRegistry.isMeat(s);
    }

    private boolean validMeal(EntityItem e) {
        return e != null && !e.isDead
            && clearEye(this)
            && e.worldObj == worldObj
            && wantsFood()
            && canTargetItem(e.getEntityItem())
            && getDistanceSqToEntity(e) < 2
            && worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
                Vec3.createVectorHelper(e.posX, e.posY + .1, e.posZ)) == null;
    }

    public boolean consumeOffering(EntityItem e) {
        if (worldObj.isRemote || !validMeal(e)) return false;
        ItemStack original = e.getEntityItem(), snapshot = original.copy();
        if (MinecraftForge.EVENT_BUS.post(new SnowLeopardOfferingEvent(this, e)) || !validMeal(e)
            || e.getEntityItem() != original
            || !ItemStack.areItemStacksEqual(original, snapshot)) return false;
        ItemStack one = original.copy();
        one.stackSize = 1;
        ItemStack returned = one.getItem()
            .hasContainerItem(one)
                ? one.getItem()
                    .getContainerItem(one)
                : null;
        EntityItem container = null;
        if (returned != null && returned.stackSize > 0) {
            container = new EntityItem(worldObj, posX, posY + .2, posZ, returned.copy());
            container.delayBeforeCanPickup = 10;
            if (!worldObj.spawnEntityInWorld(container)) return false;
        }
        if (!validMeal(e) || e.getEntityItem() != original || !ItemStack.areItemStacksEqual(original, snapshot)) {
            if (container != null) container.setDead();
            return false;
        }
        if (--original.stackSize <= 0) e.setDead();
        else e.setEntityItemStack(original);
        heal(5);
        wake();
        trace("EAT");
        return true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            // Server interpolation supplies displacement, but the skipped travel method also owned gait.
            prevLimbSwingAmount = limbSwingAmount;
            float gait = Math.min(1, (float) Math.hypot(posX - prevPosX, posZ - prevPosZ) * 4);
            limbSwingAmount += (gait - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isResting() || isLeaping()) {
            strafe = forward = 0;
        }
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void fall(float amount) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {}

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.snow_leopard.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.snow_leopard.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return SnowLeopardRegistry.isSpawnBase(worldObj, x, y - 1, z) && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && (MobConfig.snowLeopardSpawnRolls <= 0 || rand.nextInt(MobConfig.snowLeopardSpawnRolls) == 0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Sitting", isSitting());
        n.setBoolean("Sleeping", isSleeping());
        n.setInteger("RestTime", sittingTime);
        n.setInteger("MaxRestTime", maxSitTime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setSleeping(n.getBoolean("Sleeping"));
        setSitting(!isSleeping() && n.getBoolean("Sitting"));
        sittingTime = MathHelper.clamp_int(n.getInteger("RestTime"), 0, 4600);
        maxSitTime = n.hasKey("MaxRestTime", 99) ? MathHelper.clamp_int(n.getInteger("MaxRestTime"), 1, 4600) : 75;
        animation = NO_ANIMATION;
        animationTick = 0;
        clawVictim = null;
        endLeap();
        setSlSneaking(false);
        slowed = false;
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.35F);
        stopMoving();
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        animation = a == null ? NO_ANIMATION : a;
        animationTick = 0;
        if (animation == NO_ANIMATION) clawVictim = null;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int t) {
        animationTick = t;
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_ATTACK_L, ANIMATION_ATTACK_R };
    }

    public void trace(String label) {
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[SnowLeopardTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} health={} sneak={} leap={} tackle={} rest={}/{} anim={}/{} target={}",
            label,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            renderYawOffset,
            getHealth(),
            isSLSneaking(),
            leapTicks,
            isTackling(),
            sittingTime,
            maxSitTime,
            animation == ANIMATION_ATTACK_L ? 1 : animation == ANIMATION_ATTACK_R ? 2 : 0,
            animationTick,
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId());
    }
}
