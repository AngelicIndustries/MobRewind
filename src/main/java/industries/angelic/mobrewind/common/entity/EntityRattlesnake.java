/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.rattlesnake.RattlesnakeRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Neutral, warning-coiling snake with source-timed poisonous bites. */
public class EntityRattlesnake extends EntityAnimal implements IAnimatedEntity, IModernBabyGrowthAnimal {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its prey from {@link RattlesnakeRegistry}.
     * It holds still while coiled on the ground, as before.
     */
    public static final Behavior<EntityRattlesnake> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityRattlesnake>targetSelector()
                    .add(
                        1,
                        "prey",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            15,
                            true,
                            true,
                            RattlesnakeRegistry::isPrey))
                    .add(3, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(4, "strikeClose", ShortDistanceTarget::new)
                    .build(),
                ModernGoals.<EntityRattlesnake>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.2D, true))
                    .add(2, "warnPredators", WarnPredatorsGoal::new)
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(4, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(5, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 7, 7))
                    .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.onGround && mob.isCurled())))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_BITE = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_BITE };
    private static final int CURLED_WATCHER = 20;
    private static final int RATTLING_WATCHER = 21;
    public static final int BITE_SOUND_FRAME = 4;
    public static final int BITE_HIT_FRAME = 8;
    public static final int POISON_DURATION = 300;
    public float prevCurlProgress;
    public float curlProgress;
    public int randomTongueTick;
    private int maxCurlTime = 75;
    private int curlTime;
    private int loopSoundTick;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntityRattlesnake(World world) {
        super(world);
        setSize(0.95F, 0.35F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(CURLED_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(RATTLING_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.28F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevCurlProgress = curlProgress;
        curlProgress = isCurled() ? Math.min(5, curlProgress + 0.5F) : Math.max(0, curlProgress - 1);
        if (randomTongueTick == 0 && rand.nextInt(15) == 0) randomTongueTick = 10 + rand.nextInt(20);
        if (randomTongueTick > 0) --randomTongueTick;
        if (!worldObj.isRemote) {
            updateRest();
            updateBite();
            if (isRattling()) {
                if (loopSoundTick == 0)
                    playSound("mobrewind:entity.rattlesnake.loop", getSoundVolume() * 0.5F, getSoundPitch());
                if (++loopSoundTick > 50) loopSoundTick = 0;
            }
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (isTraceSnake() && ticksExisted <= 1200 && ticksExisted % 10 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " body="
                + renderYawOffset
                + " head="
                + rotationYawHead
                + " curl="
                + isCurled()
                + " progress="
                + curlProgress
                + " rattling="
                + isRattling()
                + " animation="
                + animationTick
                + " baby="
                + isChild()
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId()));
    }

    private void updateRest() {
        EntityLivingBase target = getAttackTarget();
        if (target != null && (!target.isEntityAlive()
            || target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage)) {
            setAttackTarget(null);
            target = null;
            setRattling(false);
        }
        if (isCurled() && !isRattling() && ++curlTime > maxCurlTime) {
            setCurled(false);
            curlTime = 0;
            maxCurlTime = 75 + rand.nextInt(50);
        }
        if (target != null || isInLove()) {
            setCurled(false);
            if (isInLove()) setRattling(false);
            return;
        }
        if (isRattling()) setCurled(true);
        if (!isCurled() && rand.nextInt(500) == 0) {
            maxCurlTime = 300 + rand.nextInt(250);
            setCurled(true);
        }
    }

    private void updateBite() {
        if (animation != ANIMATION_BITE) return;
        if (animationTick == BITE_SOUND_FRAME) {
            playSound("mobrewind:entity.rattlesnake.attack", getSoundVolume(), getSoundPitch());
            trace("BITE_SOUND", "frame=" + animationTick);
        }
        EntityLivingBase target = getAttackTarget();
        if (animationTick != BITE_HIT_FRAME || target == null
            || !target.isEntityAlive()
            || getDistanceToEntity(target) >= 2
            || !getEntitySenses().canSee(target)) return;
        boolean roadrunner = target instanceof EntityRoadrunner;
        float damage = roadrunner ? 1
            : (isChild() ? 2 : 1) * (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (hit && !roadrunner)
            target.addPotionEffect(new PotionEffect(Potion.poison.id, POISON_DURATION, isChild() ? 4 : 2));
        trace(
            "BITE_HIT",
            "frame=" + animationTick
                + " damage="
                + damage
                + " accepted="
                + hit
                + " poison="
                + (hit && !roadrunner)
                + " baby="
                + isChild());
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!worldObj.isRemote && animation == NO_ANIMATION)
            AnimationHandler.INSTANCE.sendAnimationMessage(this, ANIMATION_BITE);
        return true;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.poison.id && super.isPotionApplicable(effect);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (onGround && isCurled()) strafe = forward = 0;
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return RattlesnakeRegistry.isFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityRattlesnake(worldObj);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.rattlesnake.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (!isChild() && rand.nextBoolean()) dropItem(ModItems.RATTLESNAKE_RATTLE, 1);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.RATTLESNAKE_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return worldObj.blockExists(x, y - 1, z) && RattlesnakeRegistry.isSubstrate(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && (MobConfig.rattlesnakeSpawnRolls <= 0 || rand.nextInt(MobConfig.rattlesnakeSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        // Upstream's warning target, coil timer, and bite are transient; never resurrect a targetless warning.
        setCurled(false);
        setRattling(false);
        curlTime = loopSoundTick = animationTick = 0;
        maxCurlTime = 75;
        animation = NO_ANIMATION;
        curlProgress = prevCurlProgress = 0;
    }

    public boolean isCurled() {
        return dataWatcher.getWatchableObjectByte(CURLED_WATCHER) != 0;
    }

    public void setCurled(boolean value) {
        if (value == isCurled()) return;
        dataWatcher.updateObject(CURLED_WATCHER, Byte.valueOf((byte) (value ? 1 : 0)));
        trace("CURL", "curled=" + value + " curlTime=" + curlTime + " max=" + maxCurlTime);
    }

    public boolean isRattling() {
        return dataWatcher.getWatchableObjectByte(RATTLING_WATCHER) != 0;
    }

    public void setRattling(boolean value) {
        if (value == isRattling()) return;
        dataWatcher.updateObject(RATTLING_WATCHER, Byte.valueOf((byte) (value ? 1 : 0)));
        trace("RATTLE", "rattling=" + value);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int value) {
        animationTick = value;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    public boolean isTraceSnake() {
        return MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("RattlesnakeTrace");
    }

    public void trace(String event, String details) {
        if (isTraceSnake()) MobRewind.LOG.info(
            "[SNAKETRACE17] {} side={} id={} tick={} {}",
            event,
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            details);
    }

    static boolean isWarnable(Entity entity) {
        return entity != null && entity.isEntityAlive()
            && (entity instanceof EntityRoadrunner
                || entity instanceof EntityPlayer && !((EntityPlayer) entity).capabilities.disableDamage);
    }

    /**
     * Alex's Mobs' {@code WarnPredatorsGoal}: a player or roadrunner within 5 blocks, looked for one check in twenty,
     * gets rattled at from a coil while it stays that close and the snake has nothing to attack. As before, not while
     * in love.
     */
    private static final class WarnPredatorsGoal extends ModernGoal<EntityRattlesnake> {

        private EntityLivingBase predator;

        WarnPredatorsGoal(String path) {
            super(path, NAV);
        }

        @Override
        public boolean canUse() {
            if (mob.isInLove() || mob.getAttackTarget() != null || random().nextInt(20) != 0) return false;
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> nearby = mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(5, 5, 5));
            double closest = Double.MAX_VALUE;
            predator = null;
            for (EntityLivingBase entity : nearby) {
                double distance = mob.getDistanceSqToEntity(entity);
                if (isWarnable(entity) && distance < closest) {
                    predator = entity;
                    closest = distance;
                }
            }
            return predator != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.isInLove() && mob.getAttackTarget() == null
                && isWarnable(predator)
                && mob.getDistanceSqToEntity(predator) < 25;
        }

        @Override
        public void tick() {
            mob.setRattling(true);
            mob.setCurled(true);
            mob.curlTime = 0;
            lookControl().setLookAt(predator, 30, 30);
        }

        @Override
        public void stop() {
            predator = null;
            mob.setRattling(false);
        }
    }

    /** Alex's Mobs' {@code ShortDistanceTarget}: strikes at a player who comes within 2 blocks, uncoiling to rattle. */
    private static final class ShortDistanceTarget
        extends TargetGoals.NearestAttackable<EntityRattlesnake, EntityPlayer> {

        ShortDistanceTarget(String path) {
            super(path, NAV, EntityPlayer.class, 3, true, true, EntityRattlesnake::isWarnable);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && super.canUse();
        }

        @Override
        protected double getFollowDistance() {
            return 2;
        }

        @Override
        public void start() {
            super.start();
            mob.setCurled(false);
            mob.setRattling(true);
        }

        @Override
        public void stop() {
            super.stop();
            mob.setRattling(false);
        }
    }
}
