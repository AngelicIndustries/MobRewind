/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.material.Material;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerFoodRegistry;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerPreyRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

public class EntityRoadrunner extends EntityAnimal {

    private static final int ATTACK_TICK_WATCHER = 20;
    private static final int MEEP_WATCHER = 21;
    private static final int MIN_FEATHER_INTERVAL = 24_000;
    private static final int FEATHER_INTERVAL_RANGE = 24_000;

    public float previousWingRotation;
    public float wingRotation;
    public float previousFlapAmount;
    public float flapAmount;
    public float wingRotationDelta = 1;
    public float previousAttackProgress;
    public float attackProgress;

    private int timeUntilNextFeather = nextFeatherInterval();
    private boolean hasMeepSpeed;

    public EntityRoadrunner(World world) {
        super(world);
        setSize(0.45F, 0.75F);
        experienceValue = 1;
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ATTACK_TICK_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(MEEP_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.45D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(10);
    }

    private void configureTasks() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIPanic(this, 1.1D));
        tasks.addTask(1, new EntityAIAttackOnCollide(this, 1, false));
        tasks.addTask(2, new EntityAIMate(this, 1));
        tasks.addTask(4, new EntityAIFollowParent(this, 1.1D));
        tasks.addTask(4, new TemptGoal());
        tasks.addTask(5, new WanderGoal());
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(7, new EntityAILookIdle(this));

        targetTasks.addTask(1, new PreyTargetGoal());
        targetTasks.addTask(2, new RetaliateGoal());
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        previousWingRotation = wingRotation;
        previousFlapAmount = flapAmount;
        previousAttackProgress = attackProgress;
        flapAmount = MathHelper.clamp_float(flapAmount + (onGround ? -0.3F : 1.2F), 0, 1);
        if (!onGround && wingRotationDelta < 1) wingRotationDelta = 1;
        wingRotationDelta *= 0.9F;
        wingRotation += wingRotationDelta * 2;

        int attackTick = getAttackTick();
        if (!worldObj.isRemote) {
            updateServerState(attackTick);
        } else if (isMeep()) {
            spawnMeepParticles();
        }
        attackProgress = approach(attackProgress, attackTick > 0 ? 5 : 0);

        if (!onGround && motionY < 0) motionY *= 0.8D;
        fallDistance = 0;
    }

    private void updateServerState(int attackTick) {
        EntityLivingBase target = getAttackTarget();
        if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage) {
            setAttackTarget(null);
            target = null;
        }

        boolean meep = shouldMeep();
        setMeep(meep);
        if (meep != hasMeepSpeed) {
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(meep ? 1 : 0.45D);
            hasMeepSpeed = meep;
        }

        if (!isChild() && --timeUntilNextFeather <= 0) {
            entityDropItem(new ItemStack(ModItems.ROADRUNNER_FEATHER), 0);
            timeUntilNextFeather = nextFeatherInterval();
        }

        if (attackTick <= 0) return;
        if (attackTick == 2 && target != null && getDistanceToEntity(target) < 1.3F) {
            target.attackEntityFrom(DamageSource.causeMobDamage(this), 2);
        }
        setAttackTick(attackTick - 1);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!worldObj.isRemote && getAttackTick() <= 0) setAttackTick(5);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean directImmunity = isDirectlyImmuneTo(source);
        boolean landedAnvil = isDamageType(source, DamageSource.inWall, "inWall") && isInsideAnvil();
        boolean fallingAnvil = isDamageType(source, DamageSource.fallingBlock, "fallingBlock")
            && hasNearbyFallingAnvil();
        MobRewind.debug(
            "roadrunner_damage side={} id={} type={} sourceClass={} amount={} health={} directImmune={}"
                + " landedAnvil={} fallingAnvil={} position=({},{},{})",
            worldObj.isRemote ? "CLIENT" : "SERVER",
            getEntityId(),
            source == null ? "null" : source.getDamageType(),
            source == null ? "null"
                : source.getClass()
                    .getName(),
            amount,
            getHealth(),
            directImmunity,
            landedAnvil,
            fallingAnvil,
            posX,
            posY,
            posZ);
        if (directImmunity || landedAnvil || fallingAnvil) return false;
        boolean damaged = super.attackEntityFrom(source, amount);
        MobRewind.debug("roadrunner_damage_result id={} applied={} health={}", getEntityId(), damaged, getHealth());
        return damaged;
    }

    static boolean isDirectlyImmuneTo(DamageSource source) {
        if (source == null) return false;
        String damageType = source.getDamageType();
        return source == DamageSource.cactus || source == DamageSource.anvil
            || "cactus".equals(damageType)
            || "anvil".equals(damageType);
    }

    private boolean isInsideAnvil() {
        int minX = MathHelper.floor_double(boundingBox.minX + 0.001D);
        int maxX = MathHelper.floor_double(boundingBox.maxX - 0.001D);
        int minY = MathHelper.floor_double(boundingBox.minY + 0.001D);
        int maxY = MathHelper.floor_double(boundingBox.maxY - 0.001D);
        int minZ = MathHelper.floor_double(boundingBox.minZ + 0.001D);
        int maxZ = MathHelper.floor_double(boundingBox.maxZ - 0.001D);
        for (int x = minX; x <= maxX; ++x) {
            for (int y = minY; y <= maxY; ++y) {
                for (int z = minZ; z <= maxZ; ++z) {
                    if (worldObj.getBlock(x, y, z) == Blocks.anvil) return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private boolean hasNearbyFallingAnvil() {
        List<EntityFallingBlock> fallingBlocks = worldObj
            .getEntitiesWithinAABB(EntityFallingBlock.class, boundingBox.expand(0.5D, 1, 0.5D));
        for (EntityFallingBlock fallingBlock : fallingBlocks) {
            if (isAnvilBlock(fallingBlock.func_145805_f())) return true;
        }
        return false;
    }

    private static boolean isAnvilBlock(Block block) {
        return block == Blocks.anvil || block instanceof BlockAnvil
            || block != null && block.getMaterial() == Material.anvil;
    }

    private static boolean isDamageType(DamageSource source, DamageSource vanillaSource, String damageType) {
        return source != null && (source == vanillaSource || damageType.equals(source.getDamageType()));
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        if (!isMeep()) playSound("mob.chicken.step", 0.15F, 1);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        return isRoadrunnerSpawnBlock(below) && worldObj.getFullBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    private static boolean isRoadrunnerSpawnBlock(Block block) {
        return block == Blocks.stone || block == Blocks.dirt
            || block == Blocks.grass
            || block == Blocks.sand
            || block == Blocks.gravel
            || block == Blocks.hardened_clay
            || block == Blocks.stained_hardened_clay;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return RoadrunnerFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityRoadrunner createChild(EntityAgeable mate) {
        return new EntityRoadrunner(worldObj);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        super.dropFewItems(recentlyHit, looting);
        int specialFeathers = rand.nextInt(4) - 2;
        int feathers = rand.nextInt(3);
        if (looting > 0) {
            specialFeathers += rand.nextInt(looting + 1);
            feathers += rand.nextInt(looting + 1);
        }
        for (int count = 0; count < specialFeathers; ++count) dropItem(ModItems.ROADRUNNER_FEATHER, 1);
        for (int count = 0; count < feathers; ++count) dropItem(Items.feather, 1);
    }

    @Override
    protected String getLivingSound() {
        return isMeep() || rand.nextInt(2000) == 0 ? MobRewind.MODID + ":entity.roadrunner.meep"
            : MobRewind.MODID + ":entity.roadrunner.ambient";
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":entity.roadrunner.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("MobRewindFeatherTicks", timeUntilNextFeather);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        timeUntilNextFeather = tag.getInteger("MobRewindFeatherTicks");
        if (timeUntilNextFeather <= 0) timeUntilNextFeather = nextFeatherInterval();
    }

    public boolean isMeep() {
        return worldObj != null && !worldObj.isRemote ? shouldMeep()
            : dataWatcher.getWatchableObjectByte(MEEP_WATCHER) != 0;
    }

    private boolean shouldMeep() {
        String customName = hasCustomNameTag() ? getCustomNameTag() : null;
        return (customName != null && customName.toLowerCase(Locale.ROOT)
            .contains("meep")) || MobRewind.isAprilFools();
    }

    private void setMeep(boolean meep) {
        dataWatcher.updateObject(MEEP_WATCHER, Byte.valueOf(meep ? (byte) 1 : (byte) 0));
    }

    public int getAttackTick() {
        return dataWatcher.getWatchableObjectInt(ATTACK_TICK_WATCHER);
    }

    private void setAttackTick(int attackTick) {
        dataWatcher.updateObject(ATTACK_TICK_WATCHER, Integer.valueOf(Math.max(0, attackTick)));
    }

    private void spawnMeepParticles() {
        if (!onGround || isInWater() || motionX * motionX + motionZ * motionZ <= 0.03D) return;
        double yaw = Math.toRadians(rotationYaw);
        double sideX = Math.cos(yaw) * 0.2D;
        double sideZ = Math.sin(yaw) * 0.2D;
        for (int index = 0; index < 2; ++index) {
            double distance = 1.2D - rand.nextFloat() * 0.7D;
            double backX = Math.sin(yaw) * distance;
            double backZ = -Math.cos(yaw) * distance;
            worldObj.spawnParticle(
                "smoke",
                posX + backX + sideX,
                posY + rand.nextFloat() * 0.2F,
                posZ + backZ + sideZ,
                0,
                0,
                0);
            worldObj.spawnParticle(
                "smoke",
                posX + backX - sideX,
                posY + rand.nextFloat() * 0.2F,
                posZ + backZ - sideZ,
                0,
                0,
                0);
        }
    }

    private int nextFeatherInterval() {
        return MIN_FEATHER_INTERVAL + rand.nextInt(FEATHER_INTERVAL_RANGE);
    }

    private static float approach(float value, float target) {
        if (value < target) return Math.min(target, value + 1);
        if (value > target) return Math.max(target, value - 1);
        return value;
    }

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            player = worldObj.getClosestPlayerToEntity(EntityRoadrunner.this, 10);
            return player != null && RoadrunnerFoodRegistry.isBreedingFood(player.getHeldItem());
        }

        @Override
        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) <= 100
                && RoadrunnerFoodRegistry.isBreedingFood(player.getHeldItem());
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

    private final class WanderGoal extends EntityAIBase {

        private double targetX;
        private double targetY;
        private double targetZ;

        WanderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (getAttackTarget() != null || rand.nextInt(50) != 0) return false;
            Vec3 target = RandomPositionGenerator.findRandomTarget(EntityRoadrunner.this, 25, 7);
            if (target == null) return false;
            targetX = target.xCoord;
            targetY = target.yCoord;
            targetZ = target.zCoord;
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return !getNavigator().noPath();
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(targetX, targetY, targetZ, 1);
        }
    }

    private final class PreyTargetGoal extends EntityAINearestAttackableTarget {

        PreyTargetGoal() {
            super(EntityRoadrunner.this, EntityLivingBase.class, 55, true, true, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity entity) {
                    return RoadrunnerPreyRegistry.isPrey(entity);
                }
            });
        }

        @Override
        public boolean shouldExecute() {
            return !RoadrunnerPreyRegistry.getPreyClasses()
                .isEmpty() && super.shouldExecute();
        }
    }

    private final class RetaliateGoal extends EntityAIHurtByTarget {

        RetaliateGoal() {
            super(EntityRoadrunner.this, true);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase attacker = getAITarget();
            return attacker != null && !(attacker instanceof EntityPlayer)
                && !RoadrunnerPreyRegistry.isPrey(attacker)
                && super.shouldExecute();
        }
    }
}
