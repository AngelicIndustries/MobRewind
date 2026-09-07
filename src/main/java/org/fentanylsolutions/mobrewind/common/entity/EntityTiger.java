/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.tiger.TigerActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.common.entity.ai.TigerGoals;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorAnimalLove;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/** Untameable ambush predator. Attack intent, delayed victim and grapple identity have one owner. */
public final class EntityTiger extends EntityAnimal implements IAnimatedEntity, SteppingGroundNavigator.CollisionQuery {

    public static final Animation ANIMATION_PAW_R = Animation.create(15), ANIMATION_PAW_L = Animation.create(15),
        ANIMATION_LEAP = Animation.create(20), ANIMATION_TAIL_FLICK = Animation.create(45);
    public float prevSitProgress, sitProgress, prevSleepProgress, sleepProgress, prevHoldProgress, holdProgress,
        prevStealthProgress, stealthProgress;
    private Animation animation = NO_ANIMATION;
    private int animationTick, holdTime, sittingTime, maxSitTime, jumpCooldown, forcedAge, growthParticles,
        prevScared = -1;
    private boolean noAI, acting, breedingCommit, leapLaunched, strikeUsed, foraging;
    private EntityLivingBase animationVictim, heldVictim;
    private UUID angerTarget, lastScaredUUID, savedHeld;
    private int heldResolveTicks;
    private final TigerGoals.Move movement;

    public EntityTiger(World w) {
        super(w);
        setSize(1.45F, 1.2F);
        setScale(1);
        stepHeight = .6F;
        experienceValue = 5;
        movement = new TigerGoals.Move(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        SteppingGroundNavigator navigator = new SteppingGroundNavigator(this, w);
        navigator.setStraightShortcuts(true);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(navigator);
        ((AccessorEntityAITasks) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIPanic(this, 1.25) {

            public boolean shouldExecute() {
                return isChild() && !noAI && super.shouldExecute();
            }
        });
        tasks.addTask(3, new TigerGoals.Melee(this));
        tasks.addTask(4, new TigerGoals.Breed(this));
        tasks.addTask(2, new TigerGoals.Food(this));
        EntityAIFollowParent parent = new EntityAIFollowParent(this, 1.1);
        parent.setMutexBits(1);
        tasks.addTask(6, parent);
        tasks.addTask(7, new TigerGoals.Wander(this));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 25));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(2, new TigerGoals.Prey(this, true));
        targetTasks.addTask(3, new TigerGoals.Prey(this, false));
    }

    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, -1);
        dataWatcher.addObject(23, -1);
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(86);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(12);
    }

    public boolean isAIEnabled() {
        return true;
    }

    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(20) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int f = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? f | bit : f & ~bit));
    }

    public boolean isWhite() {
        return flag(1);
    }

    public void setWhite(boolean b) {
        flag(1, b);
    }

    public boolean isRunning() {
        return flag(2);
    }

    public void setRunning(boolean b) {
        flag(2, b);
        if (!worldObj.isRemote) {
            setSprinting(b);
            stepHeight = b ? 1 : .6F;
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(b ? .4F : .25F);
        }
    }

    public boolean isSitting() {
        return flag(4);
    }

    public void setSitting(boolean b) {
        flag(4, b);
    }

    public boolean isSleeping() {
        return flag(8);
    }

    public void setSleeping(boolean b) {
        flag(8, b);
    }

    public boolean isStealth() {
        return flag(16);
    }

    public void setStealth(boolean b) {
        flag(16, b);
    }

    public boolean isHolding() {
        return flag(32);
    }

    public int getRemainingPersistentAngerTime() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public void setRemainingPersistentAngerTime(int t) {
        dataWatcher.updateObject(21, MathHelper.clamp_int(t, 0, 1600));
    }

    public int getHoldTime() {
        return holdTime;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean b) {
        noAI = b;
        if (b) {
            releaseHold();
            setAttackTarget(null);
            setStealth(false);
            setRunning(false);
            animationVictim = null;
            movement.stop();
            getNavigator().clearPathEntity();
        }
    }

    public boolean shouldMove() {
        return !noAI && !isSitting() && !isSleeping() && !isHolding() && savedHeld == null;
    }

    public void wake() {
        setSleeping(false);
        setSitting(false);
        sittingTime = 0;
    }

    public boolean isForaging() {
        return foraging;
    }

    public boolean isResolvingHold() {
        return savedHeld != null;
    }

    public void setForaging(boolean b) {
        foraging = b;
        if (b) wake();
    }

    public boolean canForage() {
        return !noAI && !acting
            && savedHeld == null
            && !isInLove()
            && !isHolding()
            && animation == NO_ANIMATION
            && ridingEntity == null
            && riddenByEntity == null;
    }

    public static boolean blessed(EntityLivingBase v) {
        return v != null && ModEffects.TIGERS_BLESSING != null && v.isPotionActive(ModEffects.TIGERS_BLESSING);
    }

    public boolean validVictim(EntityLivingBase v) {
        return v != null && v != this
            && v.isEntityAlive()
            && v.worldObj == worldObj
            && !(v instanceof EntityTiger)
            && !isOnSameTeam(v)
            && !blessed(v)
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage);
    }

    public boolean reachable(EntityLivingBase v, double reach) {
        return validVictim(v) && getDistanceSqToEntity(v) < reach * reach && canEntityBeSeen(v);
    }

    public void setAttackTarget(EntityLivingBase v) {
        if (v != null && (!validVictim(v) || isChild() || noAI)) v = null;
        if (v != getAttackTarget()) {
            animationVictim = null;
            releaseHold();
        }
        super.setAttackTarget(v);
        if (v != null) {
            wake();
            if (!v.getUniqueID()
                .equals(angerTarget)) {
                angerTarget = v.getUniqueID();
                setRemainingPersistentAngerTime(800 + rand.nextInt(801));
            }
        }
    }

    public void stopHunt() {
        setStealth(false);
        setRunning(false);
        releaseHold();
        getNavigator().clearPathEntity();
    }

    public void faceIntent(EntityLivingBase v) {
        if (v != null) movement.face(v.posX, v.posZ);
    }

    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    protected void fall(float distance) {}

    protected void updateFallState(double y, boolean ground) {
        fallDistance = 0;
    }

    public void knockBack(Entity e, float amount, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    public List<AxisAlignedBB> blockCollisions(AxisAlignedBB b) {
        return TigerFoliage.collisions(this, b);
    }

    protected void jump() {
        if (shouldMove() && !isHolding()) super.jump();
    }

    public void applyEntityCollision(Entity e) {
        if (e != heldVictim) super.applyEntityCollision(e);
    }

    protected void collideWithEntity(Entity e) {
        if (e != heldVictim) super.collideWithEntity(e);
    }

    public void moveEntityWithHeading(float strafe, float forward) {
        if (!shouldMove() || animation == ANIMATION_LEAP) {
            strafe = forward = 0;
            moveForward = moveStrafing = 0;
        }
        boolean water = isInWater();
        super.moveEntityWithHeading(strafe, forward);
        if (water && !noAI) {
            motionX *= .99 / .8;
            motionZ *= .99 / .8;
            motionY = (motionY + .02) * .99 / .8 - .02;
        }
    }

    public void combatTick() {
        if (savedHeld != null) return;
        EntityLivingBase v = getAttackTarget();
        if (noAI || !validVictim(v) || isChild()) {
            setAttackTarget(null);
            return;
        }
        double d = getDistanceToEntity(v);
        if (d > 86) {
            setAttackTarget(null);
            return;
        }
        if (animation == ANIMATION_LEAP) faceIntent(v);
        // OG AIMelee does not request every-tick updates:70 goal ticks are140 entity ticks.
        if ((ticksExisted & 1) != 0) return;
        if (jumpCooldown > 0) jumpCooldown--;
        if (isHolding()) {
            setRunning(false);
            setStealth(false);
            getNavigator().clearPathEntity();
            return;
        }
        setStealth(d > 20);
        setRunning(d <= 20);
        if (d <= 20) scare(v);
        if (animation == NO_ANIMATION && d < 12 && onGround && jumpCooldown == 0) beginLeap(v);
        if (animation == NO_ANIMATION && (jumpCooldown > 0 || isInWater()) && d < 4 + v.width) beginPaw(v);
        if (animation == ANIMATION_LEAP) {
            getNavigator().clearPathEntity();
            faceIntent(v);
        } else if (ticksExisted % 5 == 0) getNavigator().tryMoveToEntityLiving(v, isStealth() ? .75 : 1);
    }

    public boolean beginPaw(EntityLivingBase v) {
        if (noAI || acting || isHolding() || animation != NO_ANIMATION || !reachable(v, 4 + v.width)) return false;
        setAnimation(rand.nextBoolean() ? ANIMATION_PAW_L : ANIMATION_PAW_R);
        animationVictim = v;
        return true;
    }

    public boolean beginLeap(EntityLivingBase v) {
        if (noAI || acting || isHolding() || animation != NO_ANIMATION || !validVictim(v)) return false;
        setAnimation(ANIMATION_LEAP);
        animationVictim = v;
        jumpCooldown = 70;
        return true;
    }

    public boolean attackEntityAsMob(Entity e) {
        return e instanceof EntityLivingBase && beginPaw((EntityLivingBase) e);
    }

    private void scare(EntityLivingBase v) {
        if (v.getUniqueID()
            .equals(lastScaredUUID) || acting) return;
        acting = true;
        try {
            if (!TigerRegistry.permit(Kind.FEAR, this, v, null) || noAI
                || !isEntityAlive()
                || v != getAttackTarget()
                || !reachable(v, 20.001)) return;
            lastScaredUUID = v.getUniqueID();
            dataWatcher.updateObject(22, v.getEntityId());
            v.addPotionEffect(new PotionEffect(ModEffects.FEAR.id, 100, 0, true));
            trace("FEAR");
        } finally {
            acting = false;
        }
    }

    void tickAttack() {
        EntityLivingBase v = animationVictim;
        if (noAI || acting || v != getAttackTarget() || !validVictim(v)) return;
        if ((animation == ANIMATION_PAW_L || animation == ANIMATION_PAW_R) && animationTick == 8 && !strikeUsed) {
            strikeUsed = true;
            hit(v, 7 + rand.nextInt(5), 4 + v.width);
        }
        if (animation == ANIMATION_LEAP) {
            if (!leapLaunched && animationTick >= 5 && animationTick < 11 && onGround && canEntityBeSeen(v)) {
                double dx = v.posX - posX, dz = v.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz),
                    speed = Math.min(getDistanceToEntity(v), 15) * .2F;
                if (len > 1E-4) {
                    motionX = dx / len * speed;
                    motionZ = dz / len * speed;
                }
                motionY = .3F + .1F * MathHelper.clamp_double(v.posY + v.getEyeHeight() - posY, 0, 2);
                leapLaunched = true;
                isAirBorne = true;
                trace("LEAP");
            }
            if (!strikeUsed && animationTick >= 15 && reachable(v, 3 + v.width)) {
                strikeUsed = true;
                boolean accepted = hit(v, 2, 3 + v.width);
                if (accepted) beginHold(v);
            }
        }
    }

    private boolean hit(EntityLivingBase v, float damage, double reach) {
        if (acting || noAI || !isEntityAlive() || v != getAttackTarget() || !reachable(v, reach)) return false;
        acting = true;
        try {
            if (!TigerRegistry.permit(Kind.ATTACK, this, v, null) || noAI
                || !isEntityAlive()
                || v != getAttackTarget()
                || !reachable(v, reach)) return false;
            RejectedMobHitState old = new RejectedMobHitState(v);
            int love = v instanceof EntityAnimal ? ((AccessorAnimalLove) (Object) v).mobrewind$getLoveTime() : 0;
            float hp = v.getHealth() + v.getAbsorptionAmount();
            boolean accepted = v.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
                && v.getHealth() + v.getAbsorptionAmount() < hp;
            if (!accepted) {
                old.restore();
                if (love > 0 && v instanceof EntityAnimal && !((EntityAnimal) v).isInLove())
                    ((AccessorAnimalLove) (Object) v).mobrewind$setLoveTime(love);
            } else {
                trace("HIT");
                if (!v.isEntityAlive() && isEntityAlive()) heal(5);
            }
            return accepted;
        } finally {
            acting = false;
        }
    }

    private boolean canHold(EntityLivingBase v) {
        return !noAI && isEntityAlive()
            && v == getAttackTarget()
            && reachable(v, 3 + v.width)
            && v.ridingEntity == null
            && v.riddenByEntity == null
            && ridingEntity == null
            && riddenByEntity == null;
    }

    private void beginHold(EntityLivingBase v) {
        if (acting || !canHold(v)) return;
        acting = true;
        try {
            if (!TigerRegistry.permit(Kind.GRAPPLE, this, v, null) || !canHold(v)) return;
            heldVictim = v;
            holdTime = 0;
            flag(32, true);
            dataWatcher.updateObject(23, v.getEntityId());
            setRunning(false);
            setStealth(false);
            trace("HOLD");
        } finally {
            acting = false;
        }
    }

    public void releaseHold() {
        flag(32, false);
        heldVictim = null;
        savedHeld = null;
        heldResolveTicks = 0;
        holdTime = 0;
        dataWatcher.updateObject(23, -1);
    }

    private void tickHold() {
        if (savedHeld != null) {
            if (++heldResolveTicks > 100) {
                releaseHold();
                return;
            }
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(8, 8, 8))) {
                EntityLivingBase v = (EntityLivingBase) o;
                if (savedHeld.equals(v.getUniqueID()) && validVictim(v)) {
                    int time = holdTime;
                    super.setAttackTarget(v);
                    heldVictim = v;
                    holdTime = time;
                    savedHeld = null;
                    flag(32, true);
                    dataWatcher.updateObject(23, v.getEntityId());
                    break;
                }
            }
        }
        if (!isHolding()) return;
        EntityLivingBase v = heldVictim;
        if (noAI || v != getAttackTarget() || !reachable(v, 8) || v.ridingEntity != null || v.riddenByEntity != null) {
            releaseHold();
            return;
        }
        if (acting) return;
        acting = true;
        boolean allowed;
        try {
            allowed = TigerRegistry.permit(Kind.GRAPPLE, this, v, null);
        } finally {
            acting = false;
        }
        if (!allowed || noAI
            || !isEntityAlive()
            || heldVictim != v
            || v != getAttackTarget()
            || !reachable(v, 8)
            || v.ridingEntity != null
            || v.riddenByEntity != null) {
            releaseHold();
            return;
        }
        setRunning(false);
        setStealth(false);
        getNavigator().clearPathEntity();
        rotationPitch = 0;
        if (holdTime % 20 == 0) hit(v, 5 + rand.nextInt(2), 8);
        if (!isHolding() || heldVictim != v || !reachable(v, 8) || noAI) {
            releaseHold();
            return;
        }
        double radius = 1 + v.width * .5, angle = Math.toRadians(rotationYaw),
            dx = posX - Math.sin(angle) * radius - v.posX, dz = posZ + Math.cos(angle) * radius - v.posZ,
            dy = posY - .5 - v.posY, length = Math.sqrt(dx * dx + dy * dy + dz * dz),
            scale = length > .6 ? .6 / length : 1;
        // Keep source pull direction, but never inject an unbounded remote teleport-like velocity.
        v.motionX = dx * scale;
        v.motionY = dy * scale;
        v.motionZ = dz * scale;
        v.velocityChanged = true;
        if (++holdTime > 100) releaseHold();
    }

    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall) return false;
        RejectedMobHitState old = new RejectedMobHitState(this);
        int love = loveTime();
        float hp = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < hp;
        if (!accepted) {
            old.restore();
            if (!isInLove()) restoreLove(love);
            return false;
        }
        wake();
        Entity attacker = source.getEntity();
        if (attacker instanceof EntityLivingBase) {
            EntityLivingBase v = (EntityLivingBase) attacker;
            if (blessed(v)) v.removePotionEffect(ModEffects.TIGERS_BLESSING.id);
            if (!noAI && validVictim(v)) {
                if (isChild()) {
                    for (Object o : worldObj.getEntitiesWithinAABB(EntityTiger.class, boundingBox.expand(86, 10, 86))) {
                        EntityTiger a = (EntityTiger) o;
                        if (!a.isChild() && !a.noAI) a.setAttackTarget(v);
                    }
                } else setAttackTarget(v);
            }
        }
        return true;
    }

    public void onLivingUpdate() {
        prevSitProgress = sitProgress;
        prevSleepProgress = sleepProgress;
        prevHoldProgress = holdProgress;
        prevStealthProgress = stealthProgress;
        if (!worldObj.isRemote) {
            EntityLivingBase v = getAttackTarget();
            if (v != null && !validVictim(v)) {
                setAttackTarget(null);
                setRevengeTarget(null);
            }
            if ((isSitting() || isSleeping()) && (getAttackTarget() != null || isInLove() || foraging || isInWater()))
                wake();
        }
        super.onLivingUpdate();
        sitProgress = approach(sitProgress, isSitting() ? 5 : 0, 1);
        sleepProgress = approach(sleepProgress, isSleeping() ? 5 : 0, 1);
        holdProgress = approach(holdProgress, isHolding() ? 5 : 0, 1);
        stealthProgress = approach(stealthProgress, isStealth() ? 10 : 0, isStealth() ? .25F : 1);
        if (!worldObj.isRemote && !noAI && isEntityAlive()) {
            if (getRemainingPersistentAngerTime() > 0) {
                setRemainingPersistentAngerTime(getRemainingPersistentAngerTime() - 1);
                if (getRemainingPersistentAngerTime() == 0) {
                    angerTarget = null;
                    setAttackTarget(null);
                    setRevengeTarget(null);
                }
            }
            if (getAttackTarget() == null && angerTarget != null && ticksExisted % 20 == 0) for (Object o : worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(86, 10, 86))) {
                    EntityLivingBase v = (EntityLivingBase) o;
                    if (angerTarget.equals(v.getUniqueID()) && validVictim(v)) {
                        super.setAttackTarget(v);
                        break;
                    }
                }
            if ((isSitting() || isSleeping()) && ++sittingTime > maxSitTime) {
                wake();
                maxSitTime = 100 + rand.nextInt(50);
            }
            double speed2 = motionX * motionX + motionY * motionY + motionZ * motionZ;
            if (canForage() && getAttackTarget() == null
                && !foraging
                && speed2 < .03
                && !isSitting()
                && !isSleeping()
                && !isInWater()
                && rand.nextInt(100) == 0) {
                sittingTime = 0;
                boolean sit = rand.nextBoolean();
                maxSitTime = (sit ? 100 : 200) + rand.nextInt(550);
                setSitting(sit);
                setSleeping(!sit);
            }
            if (speed2 < .03 && animation == NO_ANIMATION
                && !isSleeping()
                && !isSitting()
                && !isHolding()
                && rand.nextInt(100) == 0) setAnimation(ANIMATION_TAIL_FLICK);
            tickAttack();
            tickHold();
            if (getGrowingAge() == 0 && forcedAge > 0) {
                setGrowingAge(forcedAge);
                forcedAge = 0;
            }
        }
        if (worldObj.isRemote) {
            int id = dataWatcher.getWatchableObjectInt(22);
            if (id != prevScared) {
                Entity v = worldObj.getEntityByID(id);
                if (v != null) MobRewind.proxy.spawnTigerShock(v);
            }
            prevScared = id;
            if (growthParticles > 0 && growthParticles-- % 4 == 0) worldObj.spawnParticle(
                "happyVillager",
                posX + (rand.nextFloat() - .5) * width,
                posY + rand.nextFloat() * height,
                posZ + (rand.nextFloat() - .5) * width,
                0,
                0,
                0);
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (!worldObj.isRemote && ticksExisted % 10 == 0) trace("TICK");
    }

    private static float approach(float a, float b, float step) {
        return a < b ? Math.min(b, a + step) : Math.max(b, a - step);
    }

    public boolean isBreedingItem(ItemStack s) {
        return TigerRegistry.breeding(s);
    }

    public EntityAgeable createChild(EntityAgeable other) {
        EntityTiger b = new EntityTiger(worldObj);
        b.setWhite(
            rand.nextDouble() < TigerRegistry
                .whiteChance(isWhite(), other instanceof EntityTiger && ((EntityTiger) other).isWhite()));
        return b;
    }

    int loveTime() {
        return ((AccessorAnimalLove) (Object) this).mobrewind$getLoveTime();
    }

    private void restoreLove(int t) {
        ((AccessorAnimalLove) (Object) this).mobrewind$setLoveTime(t);
    }

    public boolean readyToBreed() {
        return !noAI && !acting
            && !breedingCommit
            && isEntityAlive()
            && getGrowingAge() == 0
            && isInLove()
            && getAttackTarget() == null
            && !isHolding();
    }

    private boolean pairValid(EntityTiger m) {
        return isEntityAlive() && m.isEntityAlive()
            && !noAI
            && !m.noAI
            && m.worldObj == worldObj
            && getGrowingAge() == 0
            && m.getGrowingAge() == 0
            && isInLove()
            && m.isInLove()
            && getAttackTarget() == null
            && m.getAttackTarget() == null
            && getDistanceSqToEntity(m) < 9
            && canEntityBeSeen(m);
    }

    public boolean breedWith(EntityTiger m) {
        if (worldObj.isRemote || m == null || m == this || !readyToBreed() || !m.readyToBreed() || !pairValid(m))
            return false;
        breedingCommit = m.breedingCommit = true;
        try {
            if (!TigerRegistry.permit(Kind.BREED, this, m, null) || !pairValid(m)) return false;
            EntityTiger baby = (EntityTiger) createChild(m);
            baby.setGrowingAge(-24000);
            baby.setPosition(posX, posY, posZ);
            if (!baby.blockCollisions(baby.boundingBox)
                .isEmpty()) return false;
            int la = loveTime(), lb = m.loveTime();
            EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : m.func_146083_cb();
            setGrowingAge(6000);
            m.setGrowingAge(6000);
            resetInLove();
            m.resetInLove();
            if (!worldObj.spawnEntityInWorld(baby)) {
                baby.setDead();
                if (isEntityAlive() && getGrowingAge() == 6000 && !isInLove()) {
                    setGrowingAge(0);
                    restoreLove(la);
                }
                if (m.isEntityAlive() && m.getGrowingAge() == 6000 && !m.isInLove()) {
                    m.setGrowingAge(0);
                    m.restoreLove(lb);
                }
                return false;
            }
            worldObj.setEntityState(this, (byte) 18);
            if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            trace("BIRTH");
            return true;
        } finally {
            breedingCommit = m.breedingCommit = false;
        }
    }

    private boolean validHeld(EntityPlayer p, int slot, ItemStack s, ItemStack before) {
        return isEntityAlive() && p.isEntityAlive()
            && p.worldObj == worldObj
            && getDistanceSqToEntity(p) < 64
            && p.inventory.currentItem == slot
            && p.inventory.getStackInSlot(slot) == s
            && ItemStack.areItemStacksEqual(s, before);
    }

    private static ItemStack container(ItemStack s) {
        ItemStack one = s.copy();
        one.stackSize = 1;
        return one.getItem()
            .hasContainerItem(one)
                ? one.getItem()
                    .getContainerItem(one)
                : null;
    }

    public boolean interact(EntityPlayer p) {
        ItemStack s = p.getHeldItem();
        if (!isBreedingItem(s) || !(isChild() || getGrowingAge() == 0 && !isInLove())) return super.interact(p);
        if (acting || breedingCommit) return false;
        if (worldObj.isRemote) return true;
        int slot = p.inventory.currentItem, age = getGrowingAge(), love = loveTime();
        ItemStack before = s.copy();
        boolean creative = p.capabilities.isCreativeMode;
        acting = true;
        try {
            if (!TigerRegistry.permit(Kind.FEED, this, p, before) || !validHeld(p, slot, s, before)
                || getGrowingAge() != age
                || loveTime() != love
                || creative != p.capabilities.isCreativeMode) return false;
            ItemStack rest = creative ? null : container(before);
            if (!validHeld(p, slot, s, before) || getGrowingAge() != age
                || loveTime() != love
                || creative != p.capabilities.isCreativeMode) return false;
            if (!creative) {
                ItemStack left = s.copy();
                left.stackSize--;
                p.inventory.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
                p.inventory.markDirty();
                TigerDeliveries.queue(this, rest);
            }
            if (age < 0) {
                int gain = (int) ((-age / 20) * .1F) * 20;
                setGrowingAge(Math.min(0, age + gain));
                forcedAge += getGrowingAge() - age;
                if (getGrowingAge() == 0) {
                    setGrowingAge(forcedAge);
                    forcedAge = 0;
                }
                worldObj.setEntityState(this, (byte) 70);
            } else func_146082_f(p);
            wake();
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean validFood(EntityItem e, ItemStack s, ItemStack before) {
        return canForageState() && e.isEntityAlive()
            && e.worldObj == worldObj
            && e.ticksExisted > 10
            && e.getEntityItem() == s
            && ItemStack.areItemStacksEqual(s, before)
            && TigerRegistry.meat(s)
            && getDistanceSqToEntity(e) < 3
            && canEntityBeSeen(e);
    }

    private boolean canForageState() {
        return !noAI && isEntityAlive()
            && !isInLove()
            && !isHolding()
            && animation == NO_ANIMATION
            && ridingEntity == null
            && riddenByEntity == null;
    }

    public boolean acceptDroppedFood(EntityItem e) {
        if (worldObj.isRemote || !canForage() || e == null || e.getEntityItem() == null) return false;
        ItemStack s = e.getEntityItem(), before = s.copy();
        if (!validFood(e, s, before)) return false;
        String thrower = e.getEntityData()
            .getString("MobRewindThrowerUUID");
        String throwerName = e.func_145800_j();
        EntityPlayer p = null;
        if (!thrower.isEmpty()) {
            try {
                p = worldObj.func_152378_a(UUID.fromString(thrower));
            } catch (IllegalArgumentException ignored) {}
        } else if (e.func_145800_j() != null) p = worldObj.getPlayerEntityByName(e.func_145800_j());
        acting = true;
        try {
            if (!TigerRegistry.permit(Kind.FEED, this, e, before) || !validFood(e, s, before)
                || !thrower.equals(
                    e.getEntityData()
                        .getString("MobRewindThrowerUUID"))
                || !java.util.Objects.equals(throwerName, e.func_145800_j())) return false;
            ItemStack rest = container(before);
            if (!validFood(e, s, before) || !thrower.equals(
                e.getEntityData()
                    .getString("MobRewindThrowerUUID"))
                || !java.util.Objects.equals(throwerName, e.func_145800_j())) return false;
            ItemStack left = s.copy();
            left.stackSize--;
            if (left.stackSize > 0) e.setEntityItemStack(left);
            else e.setDead();
            TigerDeliveries.queue(this, rest);
            heal(5);
            wake();
            foraging = false;
            playSound("mob.cat.eat", getSoundVolume(), getSoundPitch());
            if (p != null && p.isEntityAlive()
                && p.worldObj == worldObj
                && rand.nextFloat() < TigerRegistry.blessingChance(before)
                && TigerRegistry.permit(Kind.BLESS, this, p, before)
                && isEntityAlive()
                && !noAI
                && p.isEntityAlive()
                && p.worldObj == worldObj) {
                p.addPotionEffect(new PotionEffect(ModEffects.TIGERS_BLESSING.id, 12000));
                setAttackTarget(null);
                setRevengeTarget(null);
                angerTarget = null;
                setRemainingPersistentAngerTime(0);
                trace("BLESS");
            }
            trace("FOOD");
            return true;
        } finally {
            acting = false;
        }
    }

    public void handleHealthUpdate(byte b) {
        if (b == 70) {
            growthParticles = 40;
            return;
        }
        super.handleHealthUpdate(b);
    }

    protected String getLivingSound() {
        return isStealth() ? null
            : getRemainingPersistentAngerTime() > 0 ? "mobrewind:tiger_angry" : "mobrewind:tiger_idle";
    }

    public int getTalkInterval() {
        return getRemainingPersistentAngerTime() > 0 ? 40 : 80;
    }

    protected String getHurtSound() {
        return "mobrewind:tiger_hurt";
    }

    protected String getDeathSound() {
        return getHurtSound();
    }

    protected void dropFewItems(boolean player, int looting) {}

    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.tigerSpawnRolls == 0 || rand.nextInt(MobConfig.tigerSpawnRolls) == 0)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && !worldObj.isAnyLiquid(boundingBox)
            && blockCollisions(boundingBox).isEmpty()
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    public Animation getAnimation() {
        return animation;
    }

    public void setAnimation(Animation a) {
        if (a == animation) return;
        if (a == null) a = NO_ANIMATION;
        animation = a;
        animationTick = 0;
        strikeUsed = false;
        leapLaunched = false;
        animationVictim = null;
    }

    public int getAnimationTick() {
        return animationTick;
    }

    public void setAnimationTick(int t) {
        animationTick = t;
    }

    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_PAW_R, ANIMATION_PAW_L, ANIMATION_LEAP, ANIMATION_TAIL_FLICK };
    }

    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("White", isWhite());
        n.setBoolean("TigerSitting", isSitting());
        n.setBoolean("TigerSleeping", isSleeping());
        n.setBoolean("NoAI", noAI);
        n.setInteger("RestTime", sittingTime);
        n.setInteger("MaxRestTime", maxSitTime);
        n.setInteger("JumpCooldown", jumpCooldown);
        n.setInteger("ForcedAge", forcedAge);
        for (int i = 0; i < getAnimations().length; i++) if (animation == getAnimations()[i]) {
            n.setInteger("TigerAnimation", i + 1);
            n.setInteger("TigerAnimationTick", animationTick);
        }
        n.setInteger("AngerTime", getRemainingPersistentAngerTime());
        if (angerTarget != null) n.setString("AngerTarget", angerTarget.toString());
        if (lastScaredUUID != null) n.setString("LastScared", lastScaredUUID.toString());
        UUID hold = heldVictim != null ? heldVictim.getUniqueID() : savedHeld;
        if (hold != null) {
            n.setString("HeldVictim", hold.toString());
            n.setInteger("HoldTime", holdTime);
        }
    }

    private static UUID uuid(NBTTagCompound n, String key) {
        try {
            return UUID.fromString(n.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        releaseHold();
        super.setAttackTarget(null);
        setAnimation(NO_ANIMATION);
        movement.stop();
        getNavigator().clearPathEntity();
        setStealth(false);
        setRunning(false);
        foraging = false;
        setWhite(n.getBoolean("White"));
        setSleeping(n.getBoolean("TigerSleeping"));
        setSitting(n.getBoolean("TigerSitting"));
        maxSitTime = MathHelper.clamp_int(n.getInteger("MaxRestTime"), 0, 749);
        sittingTime = MathHelper.clamp_int(n.getInteger("RestTime"), 0, maxSitTime);
        jumpCooldown = MathHelper.clamp_int(n.getInteger("JumpCooldown"), 0, 70);
        forcedAge = MathHelper.clamp_int(n.getInteger("ForcedAge"), 0, 24000);
        angerTarget = uuid(n, "AngerTarget");
        lastScaredUUID = uuid(n, "LastScared");
        setRemainingPersistentAngerTime(n.getInteger("AngerTime"));
        setNoAI(n.getBoolean("NoAI"));
        savedHeld = noAI ? null : uuid(n, "HeldVictim");
        holdTime = MathHelper.clamp_int(n.getInteger("HoldTime"), 0, 100);
        heldVictim = null;
        heldResolveTicks = 0;
        animationVictim = null;
        int anim = n.getInteger("TigerAnimation") - 1;
        if (anim >= 0 && anim < getAnimations().length) {
            setAnimation(getAnimations()[anim]);
            animationTick = MathHelper.clamp_int(n.getInteger("TigerAnimationTick"), 0, animation.getDuration() - 1);
            // Resume presentation/cooldown, never replay a saved hit or take a fresh leap impulse.
            strikeUsed = leapLaunched = true;
        }
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("Tiger")) MobRewind.LOG.info(
            "[TigerTrace] {} id={} tick={} pos={},{},{} yaw={} run={} stealth={} hold={} holdTime={} animation={} frame={} target={}",
            event,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            rotationYaw,
            isRunning(),
            isStealth(),
            isHolding(),
            holdTime,
            animation == ANIMATION_LEAP ? "leap" : animation == NO_ANIMATION ? "none" : "paw",
            animationTick,
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId());
    }
}
