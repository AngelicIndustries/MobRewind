/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.List;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.HerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.gazelle.GazelleFoodRegistry;
import industries.angelic.mobrewind.common.item.GazelleLoot;
import industries.angelic.mobrewind.common.item.ModItems;

public final class EntityGazelle extends EntityAnimal implements IAnimatedEntity, IModernBabyGrowthAnimal, HerdPanic {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' {@code registerGoals}, line for line on Behavioral. */
    public static final Behavior<EntityGazelle> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityGazelle>targetSelector()
                    .build(),
                ModernGoals.<EntityGazelle>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "herdPanic", p -> new AnimalAIHerdPanic<>(p, NAV, 1.1D))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(4, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, GazelleFoodRegistry::isBreedingFood, false))
                    .add(5, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 100, 1.0D, 25, 7))
                    .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_FLICK_EARS = Animation.create(20);
    public static final Animation ANIMATION_FLICK_TAIL = Animation.create(14);
    public static final Animation ANIMATION_EAT_GRASS = Animation.create(30);

    private static final Animation[] ANIMATIONS = { ANIMATION_FLICK_EARS, ANIMATION_FLICK_TAIL, ANIMATION_EAT_GRASS };
    private static final int RUNNING_WATCHER = 20;
    private static final double WALK_SPEED = 0.25D;
    private static final double PANIC_SPEED = 0.475D;
    private static final int HERD_RANGE = 15;

    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private int panicTicks;
    private EntityLivingBase panicSource;
    private boolean hasPanicSpeed;

    public EntityGazelle(World world) {
        super(world);
        setSize(0.85F, 1.25F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(RUNNING_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(WALK_SPEED);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote) updateServerState();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void updateServerState() {
        boolean wasPanicking = panicTicks > 0;
        if (wasPanicking) --panicTicks;
        boolean running = panicTicks > 0;
        setRunning(running);
        if (running != hasPanicSpeed) {
            hasPanicSpeed = running;
            setSprinting(running);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(running ? PANIC_SPEED : WALK_SPEED);
        }
        if (wasPanicking && !running) {
            panicSource = null;
            if (getAITarget() != null) setRevengeTarget(null);
        }

        EntityLivingBase attacker = getPanicSource();
        if (animation == NO_ANIMATION && rand.nextInt(70) == 0
            && (attacker == null || getDistanceToEntity(attacker) > 30)) {
            int x = MathHelper.floor_double(posX);
            int y = MathHelper.floor_double(boundingBox.minY) - 1;
            int z = MathHelper.floor_double(posZ);
            if (worldObj.getBlock(x, y, z) == Blocks.grass && rand.nextInt(3) == 0) {
                startAnimation(ANIMATION_EAT_GRASS);
            } else {
                startAnimation(rand.nextBoolean() ? ANIMATION_FLICK_EARS : ANIMATION_FLICK_TAIL);
            }
        }
    }

    private void startAnimation(Animation nextAnimation) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, nextAnimation);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!super.attackEntityFrom(source, amount)) return false;
        if (worldObj.isRemote) return true;

        int fleeTime = 100 + rand.nextInt(150);
        EntityLivingBase attacker = source.getEntity() instanceof EntityLivingBase
            ? (EntityLivingBase) source.getEntity()
            : null;
        AxisAlignedBB area = boundingBox.expand(HERD_RANGE, HERD_RANGE / 2D, HERD_RANGE);
        List<EntityGazelle> herd = worldObj.getEntitiesWithinAABB(EntityGazelle.class, area);
        beginPanic(fleeTime, attacker);
        for (EntityGazelle gazelle : herd) {
            gazelle.beginPanic(fleeTime, attacker);
        }
        return true;
    }

    private void beginPanic(int duration, EntityLivingBase attacker) {
        panicTicks = duration;
        if (attacker != null) {
            panicSource = attacker;
            setRevengeTarget(attacker);
        }
    }

    private EntityLivingBase getPanicSource() {
        if (panicSource != null && panicSource.isEntityAlive()) return panicSource;
        EntityLivingBase revengeTarget = getAITarget();
        return revengeTarget != null && revengeTarget.isEntityAlive() ? revengeTarget : null;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return GazelleFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityGazelle createChild(EntityAgeable mate) {
        return new EntityGazelle(worldObj);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 8;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.GAZELLE_SPAWN_EGG);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        super.dropFewItems(recentlyHit, looting);
        dropLoot(GazelleLoot.getMutton(isBurning()), randomLootCount(looting));
        dropLoot(new ItemStack(ModItems.GAZELLE_HORN), randomLootCount(looting));
    }

    private int randomLootCount(int looting) {
        int count = rand.nextInt(2);
        if (looting > 0) count += Math.round(looting * rand.nextFloat());
        return count;
    }

    private void dropLoot(ItemStack prototype, int count) {
        if (prototype == null) return;
        for (int index = 0; index < count; ++index) {
            ItemStack drop = prototype.copy();
            drop.stackSize = 1;
            entityDropItem(drop, 0);
        }
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":entity.gazelle.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("GazelleRunning", isRunning());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // Paths and attacker references are intentionally transient, so normalize the whole short-lived panic state.
        panicTicks = 0;
        panicSource = null;
        setRunning(false);
        setSprinting(false);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(WALK_SPEED);
        hasPanicSpeed = false;
    }

    public boolean isRunning() {
        return dataWatcher.getWatchableObjectByte(RUNNING_WATCHER) != 0;
    }

    private void setRunning(boolean running) {
        dataWatcher.updateObject(RUNNING_WATCHER, Byte.valueOf(running ? (byte) 1 : (byte) 0));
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
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation nextAnimation) {
        animation = nextAnimation == null ? NO_ANIMATION : nextAnimation;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    @Override
    public void onPanic() {}

    @Override
    public boolean canPanic() {
        return true;
    }

    @Override
    public boolean getCanSpawnHere() {
        return SpawnRules.builtin(getClass()) ? super.getCanSpawnHere() : SpawnRules.accepts(this);
    }
}
