/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeapRandomly;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' bunfungus: a huge, sleepy mushroom rabbit of the mushroom fields that guards munguses and squashes
 * monsters, belly-flopping and slamming everything near and leaping at what is far. It begs for carrots; fed one, it
 * grows stronger and defends a mungus even against players. A rabbit given mungal spores may turn into one.
 */
public final class EntityBunfungus extends EntityCreature implements IAnimatedEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' bunfungus goals. Asleep or still turning from a rabbit it only fights. */
    public static final Behavior<EntityBunfungus> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityBunfungus>targetSelector()
                    .add(2, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(
                        3,
                        "monsters",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLiving.class,
                            5,
                            false,
                            false,
                            EntityBunfungus::squashes))
                    .build(),
                ModernGoals.<EntityBunfungus>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new Melee(p, NAV))
                    .add(2, "beg", p -> new Beg(p, NAV))
                    .add(
                        3,
                        "wander",
                        p -> ModernGoals
                            .onlyWhen(EntityBunfungus::awake, new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 16, 7)))
                    .add(
                        4,
                        "leap",
                        p -> ModernGoals.onlyWhen(EntityBunfungus::awake, new AnimalAILeapRandomly<>(p, NAV, 60, 7)))
                    .add(
                        9,
                        "lookAtPlayer",
                        p -> ModernGoals.onlyWhen(
                            EntityBunfungus::awake,
                            new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F)))
                    .add(
                        10,
                        "lookAround",
                        p -> ModernGoals.onlyWhen(EntityBunfungus::awake, new LookGoals.RandomLookAround<>(p, NAV)))
                    .build(),
                ModernGoals.controls(mob -> !mob.awake())))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_SLAM = Animation.create(20);
    public static final Animation ANIMATION_BELLY = Animation.create(10);
    public static final Animation ANIMATION_EAT = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_EAT, ANIMATION_BELLY, ANIMATION_SLAM };
    public static final int MAX_TRANSFORM_TIME = 50;
    private static final int FLAGS = 20, TRANSFORMS_IN = 21;
    private static final int JUMPING = 1, SLEEPING = 2, BEGGING = 4, CARROTED = 8;

    public float prevJumpProgress, jumpProgress, prevReboundProgress, reboundProgress, prevSleepProgress, sleepProgress,
        prevInterestedProgress, interestedProgress;
    public int prevTransformTime;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntityBunfungus(World world) {
        super(world);
        setSize(1.85F, 2.1F);
    }

    /** What it fights: monsters but creepers, and not water monsters in the water. */
    public static boolean squashes(EntityLiving mob) {
        return mob instanceof IMob && !(mob instanceof EntityCreeper)
            && !(mob instanceof net.minecraft.entity.passive.EntityWaterMob && mob.isInWater());
    }

    /** What it begs for and eats: carrots and golden carrots. */
    public static boolean carrot(ItemStack stack) {
        return stack != null && (stack.getItem() == Items.carrot || stack.getItem() == Items.golden_carrot);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(TRANSFORMS_IN, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(80);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.21);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isSleeping() {
        return flag(SLEEPING);
    }

    public void setSleeping(boolean sleeping) {
        flag(SLEEPING, sleeping);
    }

    /** Asleep, or crouched at the start of a slam. */
    public boolean isSleepingPose() {
        return isSleeping() || animation == ANIMATION_SLAM && animationTick < 10;
    }

    public boolean isCarroted() {
        return flag(CARROTED);
    }

    public void setCarroted(boolean carroted) {
        flag(CARROTED, carroted);
    }

    public boolean isBegging() {
        return flag(BEGGING) && animation != ANIMATION_EAT;
    }

    public void setBegging(boolean begging) {
        flag(BEGGING, begging);
    }

    /** Ticks left turning from a rabbit, up to 50. */
    public int transformsIn() {
        return Math.min(dataWatcher.getWatchableObjectInt(TRANSFORMS_IN), MAX_TRANSFORM_TIME);
    }

    public boolean isRabbitForm() {
        return transformsIn() > 0;
    }

    public void setTransformsIn(int ticks) {
        dataWatcher.updateObject(TRANSFORMS_IN, ticks);
    }

    /** Awake and done turning from a rabbit: free to wander, leap and look about. */
    public boolean awake() {
        return !isRabbitForm() && !isSleeping();
    }

    /** It defends a mungus against anything but players, and against players too once fed a carrot. */
    public boolean defendsMungusAgainst(EntityLivingBase attacker) {
        return !(attacker instanceof EntityPlayer) || isCarroted();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        if (!carrot(stack) || getHeldItem() != null) return super.interact(player);
        if (!worldObj.isRemote) {
            ItemStack one = stack.copy();
            one.stackSize = 1;
            setCurrentItemOrArmor(0, one);
            if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevJumpProgress = jumpProgress;
        prevReboundProgress = reboundProgress;
        prevSleepProgress = sleepProgress;
        prevInterestedProgress = interestedProgress;
        prevTransformTime = transformsIn();
        if (!worldObj.isRemote) flag(JUMPING, !onGround);
        if (flag(JUMPING) && !isInWater()) {
            if (jumpProgress < 5) {
                jumpProgress += .5F;
                if (reboundProgress > 0) reboundProgress--;
            }
            if (jumpProgress >= 5 && reboundProgress < 5) reboundProgress += .5F;
        } else {
            reboundProgress = Math.max(reboundProgress - 1, 0);
            jumpProgress = Math.max(jumpProgress - 1, 0);
        }
        sleepProgress = MathHelper.clamp_float(sleepProgress + (isSleepingPose() ? 1 : -1), 0, 5);
        interestedProgress = MathHelper.clamp_float(interestedProgress + (isBegging() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) {
            MobRewind.proxy.bunfungusParticles(this);
            AnimationHandler.INSTANCE.updateAnimations(this);
            return;
        }
        EntityLivingBase target = getAttackTarget();
        if (target != null && target.isEntityAlive()) {
            if (isSleeping()) setSleeping(false);
            if (animationTick == 5) attack(target);
        }
        if (ticksExisted % 40 == 0) heal(1);
        if (animation == NO_ANIMATION && carrot(getHeldItem())) startAnimation(ANIMATION_EAT);
        if (animation == ANIMATION_EAT) {
            if (animationTick % 4 == 0) playSound("random.eat", getSoundVolume(), getSoundPitch());
            ItemStack held = getHeldItem();
            if (animationTick >= 18 && held != null) {
                if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
                setCarroted(true);
                addPotionEffect(new PotionEffect(Potion.damageBoost.id, 1000));
                addPotionEffect(new PotionEffect(Potion.regeneration.id, 1000, 1));
                heal(8);
            }
        }
        if (transformsIn() > 0) setTransformsIn(transformsIn() - 1);
        if (worldObj.isDaytime() && target == null && !isBegging() && !isInWater()) {
            if (ticksExisted % 10 == 0 && rand.nextInt(300) == 0) setSleeping(true);
        } else if (isSleeping()) setSleeping(false);
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /**
     * The landing of a belly flop launches and hurts its target and monsters within 2 blocks of it; a slam knocks them
     * back.
     */
    private void attack(EntityLivingBase target) {
        double distance = getDistanceToEntity(target);
        boolean belly = animation == ANIMATION_BELLY && distance < 3.5,
            slam = animation == ANIMATION_SLAM && distance < 2.5;
        if (!belly && !slam) return;
        boolean hit = false;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(2, 2, 2))) {
            EntityLivingBase other = (EntityLivingBase) o;
            if (other != target && !(other instanceof IMob) || other instanceof EntityCreeper) continue;
            hit = true;
            if (belly) launch(other);
            else ModernKnockback.pullBeforeHit(this, other, .2);
            other.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        }
        if (hit) playSound("mobrewind:entity.bunfungus.attack", getSoundVolume(), getSoundPitch());
    }

    private void launch(EntityLivingBase target) {
        if (!target.onGround) return;
        double dx = target.posX - posX, dz = target.posZ - posZ, square = Math.max(dx * dx + dz * dz, .001);
        float strength = 6 + rand.nextFloat() * 2;
        target.addVelocity(dx / square * strength, .6F + rand.nextFloat() * .7F, dz / square * strength);
        target.velocityChanged = true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!awake()) strafe = forward = 0;
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    protected String getLivingSound() {
        return isSleeping() ? null : "mobrewind:entity.bunfungus.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.bunfungus.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int count = rand.nextInt(3);
        if (count > 0) entityDropItem(new ItemStack(Blocks.red_mushroom, count), 0);
    }

    @Override
    protected void dropEquipment(boolean hitByPlayer, int looting) {
        ItemStack held = getHeldItem();
        if (held != null) entityDropItem(held, 0);
        setCurrentItemOrArmor(0, null);
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return forSpawnCount ? type == EnumCreatureType.creature : super.isCreatureType(type, false);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        return (MobConfig.bunfungusSpawnRolls <= 1 || rand.nextInt(MobConfig.bunfungusSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .isOpaqueCube()
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Sleeping", isSleeping());
        tag.setBoolean("Carroted", isCarroted());
        tag.setInteger("TransformsIn", transformsIn());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSleeping(tag.getBoolean("Sleeping"));
        setCarroted(tag.getBoolean("Carroted"));
        setTransformsIn(tag.getInteger("TransformsIn"));
    }

    private void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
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

    /**
     * Alex's Mobs' {@code BunfungusAIMelee}: within 2 blocks of its target's edge it belly-flops or slams; landing a
     * leap there hurts it for 5 hearts; 5 blocks off or more, seeing it, it leaps at it every half second; between, it
     * walks up. Flags: move, look.
     */
    static final class Melee extends ModernGoal<EntityBunfungus> {

        private boolean jumped;
        private int jumpCooldown;

        Melee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null || !target.isEntityAlive()) return false;
            jumped = false;
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (jumpCooldown > 0) jumpCooldown--;
            double distance = mob.getDistanceToEntity(target) - target.width;
            if (distance < 2) {
                if (jumped) {
                    if (!mob.onGround) target.attackEntityFrom(DamageSource.causeMobDamage(mob), 10);
                    jumped = false;
                } else if (mob.animation == NO_ANIMATION)
                    mob.startAnimation(random().nextBoolean() ? ANIMATION_SLAM : ANIMATION_BELLY);
            } else if (distance >= 5 && mob.getEntitySenses()
                .canSee(target) && jumpCooldown <= 0 && !mob.isInWater()) {
                    navigation().stop();
                    if (mob.onGround) {
                        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ,
                            length = Math.sqrt(dx * dx + dz * dz);
                        if (length > 1e-4) {
                            dx = dx / length * .9 + mob.motionX * .8;
                            dz = dz / length * .9 + mob.motionZ * .8;
                        }
                        moveControl().launch(dx, .6, dz, (float) Math.toDegrees(Math.atan2(-dx, dz)));
                        jumped = true;
                        jumpCooldown = 10;
                    }
                } else navigation().moveTo(target, 1.0D);
            lookControl().setLookAt(target, 30, 30);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code BunfungusAIBeg}: while the nearest player within 32 blocks holds a carrot it wakes, walks up
     * and begs within 3.5 blocks, until it holds one; then it waits 5 seconds before begging again. Flags: move, look.
     */
    static final class Beg extends ModernGoal<EntityBunfungus> {

        private EntityPlayer player;
        private int delay;

        Beg(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (delay > 0) {
                delay--;
                return false;
            }
            player = mob.worldObj.getClosestPlayerToEntity(mob, 32);
            return player != null && carrot(player.getHeldItem());
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getHeldItem() == null && canUse();
        }

        @Override
        public void tick() {
            if (player == null) return;
            mob.setSleeping(false);
            lookControl().setLookAt(player, 30, 40);
            if (mob.getDistanceSqToEntity(player) < 12) {
                navigation().stop();
                mob.setBegging(true);
            } else navigation().moveTo(player, 1.0D);
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
            delay = 100;
            mob.setBegging(false);
        }
    }
}
