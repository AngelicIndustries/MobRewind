/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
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

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.snowleopard.SnowLeopardOfferingEvent;
import industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry;
import industries.angelic.mobrewind.common.entity.ai.SnowLeopardAIMelee;
import industries.angelic.mobrewind.config.MobConfig;

/** Wild cold-climate predator with protected claw/pounce transactions and exclusive movement ownership. */
public final class EntitySnowLeopard extends EntityAnimal
    implements IAnimatedEntity, IModernBabyGrowthAnimal, TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its prey and meat from
     * {@link SnowLeopardRegistry}. As before, it hunts neither as a cub nor in love, goes for meat only when it has
     * nothing else on its mind and doesn't wander off while resting, in love or after a target. It holds still while
     * it sits or sleeps, as its original's {@code travel} has it.
     */
    public static final Behavior<EntitySnowLeopard> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySnowLeopard>targetSelector()
                    .add(1, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                    .add(
                        2,
                        "prey",
                        p -> ModernGoals.onlyWhen(
                            mob -> !mob.isChild() && !mob.isInLove(),
                            new TargetGoals.NearestAttackable<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                10,
                                false,
                                true,
                                SnowLeopardRegistry::isPrey)))
                    .add(
                        3,
                        "targetItems",
                        p -> ModernGoals
                            .onlyWhen(EntitySnowLeopard::wantsFood, new CreatureAITargetItems<>(p, NAV, false, 30)))
                    .build(),
                ModernGoals.<EntitySnowLeopard>goalSelector()
                    .add(1, "float", p -> new FloatGoal<>(p, NAV))
                    .add(2, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                    .add(3, "melee", p -> new SnowLeopardAIMelee(p, NAV))
                    .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(6, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(
                        7,
                        "stroll",
                        p -> ModernGoals.onlyWhile(
                            mob -> !mob.isResting() && !mob.isInLove() && mob.getAttackTarget() == null,
                            new RandomStrollGoal<>(p, NAV, 1.0D, 70)))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntitySnowLeopard::isResting)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_ATTACK_R = Animation.create(13), ANIMATION_ATTACK_L = Animation.create(13);
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private EntityLivingBase clawVictim;
    private static final int SIT = 20, SLEEP = 21, SNEAK = 22, TACKLE = 23;
    public float prevSitProgress, sitProgress, prevSleepProgress, sleepProgress, prevSneakProgress, sneakProgress,
        prevTackleProgress, tackleProgress;
    private int sittingTime, maxSitTime = 75;
    private boolean slowed;

    public EntitySnowLeopard(World w) {
        super(w);
        setSize(1.2F, 1.3F);
        setScale(1);
        stepHeight = 2;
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
    }

    public boolean isSleeping() {
        return dataWatcher.getWatchableObjectByte(SLEEP) != 0;
    }

    public void setSleeping(boolean v) {
        dataWatcher.updateObject(SLEEP, (byte) (v ? 1 : 0));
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

    /** Whether it is in the air on a leap at its prey. */
    public boolean isLeaping() {
        return isTackling();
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
            }
            if (isResting() && (++sittingTime > maxSitTime || getAttackTarget() != null || isInLove() || isInWater())) {
                wake();
                maxSitTime = 100 + rand.nextInt(50);
            }
            if (getAttackTarget() == null && !isInLove()
                && moveForward == 0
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

    /**
     * The motion of a leap at {@code v}, as Alex's Mobs works it out: 0.9 toward it, plus four fifths of the motion it
     * has, and 0.6 up; null when it can't leap at it.
     */
    public double[] leapToward(EntityLivingBase v) {
        if (worldObj.isRemote || !onGround
            || isChild()
            || isResting()
            || v == null
            || !v.isEntityAlive()
            || getAttackTarget() != v
            || !canEntityBeSeen(v)) return null;
        double dx = v.posX - posX, dz = v.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1E-4) return null;
        trace("LEAP");
        return new double[] { dx / d * .9 + motionX * .8, motionY * .8 + .6, dz / d * .9 + motionZ * .8 };
    }

    /** Leaps at {@code v} at once, for checks; its melee goal leaps through its motor. */
    public boolean beginLeap(EntityLivingBase v) {
        double[] leap = leapToward(v);
        if (leap == null) return false;
        setSlSneaking(false);
        motionX = leap[0];
        motionY = leap[1];
        motionZ = leap[2];
        setTackling(true);
        isAirBorne = true;
        velocityChanged = true;
        return true;
    }

    /** Whether a claw at {@code v} would land now. */
    public boolean inClawReach(EntityLivingBase v) {
        return validContact(v, false);
    }

    /** The landing blow of a leap: two and a half times its damage. */
    public boolean pounce(EntityLivingBase v) {
        return strike(v, true);
    }

    public void endLeap() {
        setTackling(false);
    }

    @Override
    public boolean canTargetItem(ItemStack s) {
        return SnowLeopardRegistry.isMeat(s);
    }

    /** Spotting meat gets it up from a rest, as before. */
    @Override
    public void onFindTarget(EntityItem item) {
        wake();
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

    /**
     * The meal can still be refused by its event or changed by it; the goal then leaves it where it lies. A container
     * the meal leaves is dropped here, before the goal takes the meal, and taken back if the drop changed it.
     */
    @Override
    public boolean mayTakeItem(EntityItem e) {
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
        return true;
    }

    /** Eats one of the meal, which the goal then takes from the stack on the ground. */
    @Override
    public void onGetItem(EntityItem e) {
        heal(5);
        wake();
        trace("EAT");
    }

    /** Eats one of a meal at once, as the goal does once it reaches it. */
    public boolean consumeOffering(EntityItem e) {
        if (!mayTakeItem(e)) return false;
        onGetItem(e);
        ItemStack original = e.getEntityItem();
        if (--original.stackSize <= 0) e.setDead();
        else e.setEntityItemStack(original);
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
        if (isResting()) {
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
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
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
            isLeaping(),
            isTackling(),
            sittingTime,
            maxSitTime,
            animation == ANIMATION_ATTACK_L ? 1 : animation == ANIMATION_ATTACK_R ? 2 : 0,
            animationTick,
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId());
    }
}
