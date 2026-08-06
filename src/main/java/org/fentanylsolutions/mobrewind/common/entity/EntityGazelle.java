/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.gazelle.GazelleFoodRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernLandRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.GazelleLoot;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public final class EntityGazelle extends EntityAnimal implements IAnimatedEntity, IModernBabyGrowthAnimal {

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
        getNavigator().setAvoidsWater(true);
        configureTasks();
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

    private void configureTasks() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new HerdPanicGoal());
        tasks.addTask(2, new EntityAIMate(this, 1));
        tasks.addTask(4, new EntityAIFollowParent(this, 1.1D));
        tasks.addTask(4, new TemptGoal());
        tasks.addTask(5, new ModernLandRandomStrollGoal(this, 1, 100, 25, 7));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 15));
        tasks.addTask(7, new EntityAILookIdle(this));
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

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            player = worldObj.getClosestPlayerToEntity(EntityGazelle.this, 10);
            return player != null && GazelleFoodRegistry.isBreedingFood(player.getHeldItem());
        }

        @Override
        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) <= 100
                && GazelleFoodRegistry.isBreedingFood(player.getHeldItem());
        }

        @Override
        public void resetTask() {
            player = null;
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(player) < 6.25D) getNavigator().clearPathEntity();
            else getNavigator().tryMoveToEntityLiving(player, 1.1D);
        }
    }

    private final class HerdPanicGoal extends EntityAIBase {

        private double targetX;
        private double targetY;
        private double targetZ;
        private boolean targetIsWater;
        private boolean changedWaterPreference;
        private boolean previousAvoidsWater;

        HerdPanicGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase attacker = getPanicSource();
            if (panicTicks <= 0 || attacker == null) return false;

            Vec3 target = isBurning() ? findNearbyWater() : null;
            targetIsWater = target != null;
            if (target == null) {
                target = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
                    EntityGazelle.this,
                    16,
                    7,
                    Vec3.createVectorHelper(attacker.posX, attacker.posY, attacker.posZ));
            }
            if (target == null) return false;
            targetX = target.xCoord;
            targetY = target.yCoord;
            targetZ = target.zCoord;
            return true;
        }

        @Override
        public void startExecuting() {
            if (targetIsWater) {
                previousAvoidsWater = getNavigator().getAvoidsWater();
                getNavigator().setAvoidsWater(false);
                changedWaterPreference = true;
            }
            getNavigator().tryMoveToXYZ(targetX, targetY, targetZ, 1.1D);
        }

        @Override
        public void resetTask() {
            if (changedWaterPreference) getNavigator().setAvoidsWater(previousAvoidsWater);
            changedWaterPreference = false;
            targetIsWater = false;
        }

        @Override
        public boolean continueExecuting() {
            return panicTicks > 0 && !getNavigator().noPath();
        }

        private Vec3 findNearbyWater() {
            int centerX = MathHelper.floor_double(posX);
            int centerY = MathHelper.floor_double(boundingBox.minY);
            int centerZ = MathHelper.floor_double(posZ);
            double closestDistance = Double.MAX_VALUE;
            Vec3 closest = null;
            for (int x = centerX - 5; x <= centerX + 5; ++x) {
                for (int y = centerY - 4; y <= centerY + 4; ++y) {
                    for (int z = centerZ - 5; z <= centerZ + 5; ++z) {
                        Block block = worldObj.getBlock(x, y, z);
                        if (block.getMaterial() != Material.water) continue;
                        double distance = getDistanceSq(x + 0.5D, y, z + 0.5D);
                        if (distance < closestDistance) {
                            closestDistance = distance;
                            closest = Vec3.createVectorHelper(x + 0.5D, y, z + 0.5D);
                        }
                    }
                }
            }
            return closest;
        }
    }
}
