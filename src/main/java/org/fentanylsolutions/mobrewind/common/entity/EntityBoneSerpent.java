/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.ai.BoneSerpentAIFindLava;
import org.fentanylsolutions.mobrewind.common.entity.ai.BoneSerpentAIJump;
import org.fentanylsolutions.mobrewind.common.entity.ai.BoneSerpentAIMeleeJump;
import org.fentanylsolutions.mobrewind.common.entity.ai.BoneSerpentAIRandomSwimming;
import org.fentanylsolutions.mobrewind.common.item.BoneSerpentLoot;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public class EntityBoneSerpent extends EntityMob implements IEntityMultiPart, IEntityAdditionalSpawnData {

    public static final int MIN_SEGMENTS = 7;
    public static final int MAX_SEGMENTS = 14;

    private static final double SEGMENT_RADIUS = 0.9D;
    private static final double SEGMENT_BEND_STIFFNESS = 0.2D;
    private static final int LEGACY_RANDOM_SWIM_CHANCE = 5;
    private static final int LEGACY_BREACH_CHANCE = 7;

    private final EntityBoneSerpentPart[] segments = new EntityBoneSerpentPart[MAX_SEGMENTS];

    public int jumpCooldown;
    private int segmentCount = MIN_SEGMENTS;
    private int mobrewind$debugMoveTargetTick = -1;
    private int mobrewind$debugPursuitPhaseTick = -1;
    private double mobrewind$debugMoveTargetX;
    private double mobrewind$debugMoveTargetY;
    private double mobrewind$debugMoveTargetZ;
    private double mobrewind$debugMoveTargetSpeed;
    private double mobrewind$debugSampleX = Double.NaN;
    private double mobrewind$debugSampleY = Double.NaN;
    private double mobrewind$debugSampleZ = Double.NaN;
    private boolean mobrewind$debugMoveTargetUpdating;
    private String mobrewind$debugPursuitPhase = "never";

    public EntityBoneSerpent(World world) {
        super(world);
        setSize(1.2F, 1.15F);
        isImmuneToFire = true;
        ignoreFrustumCheck = true;
        experienceValue = 10;
        for (int index = 0; index < segments.length; ++index) {
            segments[index] = new EntityBoneSerpentPart(this, index);
        }
        if (!world.isRemote) setSegmentCount(MIN_SEGMENTS + rand.nextInt(8));
        configureTasks();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(25);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.45D);
    }

    private void configureTasks() {
        tasks.addTask(0, new BoneSerpentAIFindLava(this));
        tasks.addTask(1, new BoneSerpentAIMeleeJump(this));
        tasks.addTask(2, new BoneSerpentAIJump(this, LEGACY_BREACH_CHANCE));
        tasks.addTask(3, new BoneSerpentAIRandomSwimming(this, 1, LEGACY_RANDOM_SWIM_CHANCE));
        tasks.addTask(4, new EntityAILookIdle(this));
        tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 6));

        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        IEntitySelector nonNeutralTarget = new IEntitySelector() {

            @Override
            public boolean isEntityApplicable(Entity entity) {
                return !MobConfig.neutralBoneSerpents;
            }
        };
        targetTasks.addTask(
            2,
            new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true, false, nonNeutralTarget));
        targetTasks.addTask(
            3,
            new EntityAINearestAttackableTarget(this, EntityVillager.class, 10, true, false, nonNeutralTarget));
        targetTasks.addTask(
            4,
            new EntityAINearestAttackableTarget(this, EntitySkeleton.class, 10, true, false, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity entity) {
                    return entity instanceof EntitySkeleton && ((EntitySkeleton) entity).getSkeletonType() == 1;
                }
            }));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (jumpCooldown > 0) {
            --jumpCooldown;
            rotationPitch = (float) (-motionY * 180 / Math.PI);
        }
        updateSegmentPositions();
        if (!worldObj.isRemote) pushEntitiesFromSegments();
        mobrewind$debugPursuitWatchdog();
    }

    private void updateSegmentPositions() {
        Entity predecessor = this;
        int activeSegments = getSegmentCount();
        for (int index = 0; index < segments.length; ++index) {
            EntityBoneSerpentPart part = segments[index];
            part.lastTickPosX = part.prevPosX = part.posX;
            part.lastTickPosY = part.prevPosY = part.posY;
            part.lastTickPosZ = part.prevPosZ = part.posZ;
            part.prevRotationYaw = part.rotationYaw;
            part.prevRotationPitch = part.rotationPitch;

            if (index >= activeSegments) {
                part.setPosition(posX, posY, posZ);
                continue;
            }

            // One forward-reaching position-based pass: enforce exact link length, then relax each link toward its
            // predecessor's trailing tangent. Distance-only chains preserve arbitrary arches forever; the bend
            // constraint lets a stopped serpent settle without reintroducing copied-transform oscillation.
            double offsetX = part.posX - predecessor.posX;
            double offsetY = part.posY - predecessor.posY;
            double offsetZ = part.posZ - predecessor.posZ;
            double distanceSquared = offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ;
            boolean reset = part.ticksExisted == 0 || distanceSquared < 1.0E-8D || distanceSquared > 16;
            double yaw = predecessor.rotationYaw * Math.PI / 180;
            double pitch = predecessor.rotationPitch * Math.PI / 180;
            double horizontal = Math.cos(pitch);
            double desiredX = Math.sin(yaw) * horizontal;
            double desiredY = Math.sin(pitch);
            double desiredZ = -Math.cos(yaw) * horizontal;
            if (!reset) {
                double inverseDistance = 1 / Math.sqrt(distanceSquared);
                offsetX *= inverseDistance;
                offsetY *= inverseDistance;
                offsetZ *= inverseDistance;
                double retain = 1 - SEGMENT_BEND_STIFFNESS;
                desiredX = offsetX * retain + desiredX * SEGMENT_BEND_STIFFNESS;
                desiredY = offsetY * retain + desiredY * SEGMENT_BEND_STIFFNESS;
                desiredZ = offsetZ * retain + desiredZ * SEGMENT_BEND_STIFFNESS;
                double blendedLength = Math.sqrt(desiredX * desiredX + desiredY * desiredY + desiredZ * desiredZ);
                if (blendedLength > 1.0E-8D) {
                    desiredX /= blendedLength;
                    desiredY /= blendedLength;
                    desiredZ /= blendedLength;
                }
            }
            double targetX = predecessor.posX + desiredX * SEGMENT_RADIUS;
            double targetY = predecessor.posY + desiredY * SEGMENT_RADIUS;
            double targetZ = predecessor.posZ + desiredZ * SEGMENT_RADIUS;
            part.setPosition(targetX, targetY, targetZ);
            if (reset) {
                part.prevPosX = part.lastTickPosX = targetX;
                part.prevPosY = part.lastTickPosY = targetY;
                part.prevPosZ = part.lastTickPosZ = targetZ;
            }
            double deltaX = predecessor.posX - part.posX;
            double deltaY = predecessor.posY - part.posY;
            double deltaZ = predecessor.posZ - part.posZ;
            horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            part.rotationYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
            part.rotationPitch = (float) (-Math.atan2(deltaY, horizontal) * 180 / Math.PI);
            ++part.ticksExisted;
            predecessor = part;
        }
    }

    @SuppressWarnings("unchecked")
    private void pushEntitiesFromSegments() {
        for (int index = 0; index < getSegmentCount(); ++index) {
            EntityBoneSerpentPart part = segments[index];
            List<Entity> entities = worldObj
                .getEntitiesWithinAABBExcludingEntity(this, part.boundingBox.expand(0.2D, 0, 0.2D));
            for (Entity entity : entities) {
                if (entity != this && !(entity instanceof EntityBoneSerpentPart) && entity.canBePushed()) {
                    entity.applyEntityCollision(part);
                }
            }
        }
    }

    public boolean isInLiquid() {
        return isInWater() || handleLavaMovement();
    }

    public boolean isInLava() {
        return handleLavaMovement();
    }

    /** True when the center is resting exactly above liquid while another part of the hitbox touches an edge. */
    public boolean isOverLiquidSurface() {
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        Material feetMaterial = worldObj.getBlock(x, MathHelper.floor_double(boundingBox.minY + 0.01D), z)
            .getMaterial();
        if (feetMaterial == Material.water || feetMaterial == Material.lava) return false;
        Material belowMaterial = worldObj.getBlock(x, MathHelper.floor_double(boundingBox.minY - 0.01D), z)
            .getMaterial();
        return belowMaterial == Material.water || belowMaterial == Material.lava;
    }

    /** Called by the EntityMoveHelper mixin; its fields cannot otherwise be replaced cleanly in 1.7. */
    public void mobrewind$updateLiquidMoveHelper(double targetX, double targetY, double targetZ, double speed,
        boolean updating) {
        if (MobRewind.isDebugMode()) {
            mobrewind$debugMoveTargetTick = ticksExisted;
            mobrewind$debugMoveTargetX = targetX;
            mobrewind$debugMoveTargetY = targetY;
            mobrewind$debugMoveTargetZ = targetZ;
            mobrewind$debugMoveTargetSpeed = speed;
            mobrewind$debugMoveTargetUpdating = updating;
        }
        motionY += 0.005D;
        if (!updating) {
            setAIMoveSpeed(0);
            return;
        }
        double deltaX = targetX - posX;
        double deltaY = targetY - posY;
        double deltaZ = targetZ - posZ;
        double squaredDistance = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
        if (squaredDistance < 2.5000003E-7D) {
            setAIMoveSpeed(0);
            return;
        }
        double horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (horizontal > 1.0E-5D) {
            float targetYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
            rotationYaw = limitAngle(rotationYaw, targetYaw, 10);
            renderYawOffset = rotationYaw;
            rotationYawHead = rotationYaw;
        }
        float movement = (float) (speed
            * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        setAIMoveSpeed(movement * 0.02F);
        float targetPitch = MathHelper.clamp_float((float) (-Math.atan2(deltaY, horizontal) * 180 / Math.PI), -85, 85);
        // Preserve the source controller's passive buoyancy, but cancel it while actively descending. Otherwise the
        // proportional correction reaches an equilibrium above its destination and can never satisfy a depth goal.
        if (deltaY < 0) motionY -= 0.005D;
        motionY += getAIMoveSpeed() * deltaY * 0.6D;
        rotationPitch = limitAngle(rotationPitch, targetPitch, 1);
        moveForward = horizontal > 0.05D ? MathHelper.cos(rotationPitch * (float) Math.PI / 180) * movement : 0;
    }

    public void mobrewind$recordPursuitDebugState(String phase) {
        if (!MobRewind.isDebugMode()) return;
        mobrewind$debugPursuitPhase = phase;
        mobrewind$debugPursuitPhaseTick = ticksExisted;
    }

    @SuppressWarnings("unchecked")
    private void mobrewind$debugPursuitWatchdog() {
        if (worldObj.isRemote || !MobRewind.isDebugMode() || ticksExisted % 20 != 0) return;
        EntityLivingBase target = getAttackTarget();
        if (target == null) return;

        double moved = Double.isNaN(mobrewind$debugSampleX) ? Double.NaN
            : Math.sqrt(getDistanceSq(mobrewind$debugSampleX, mobrewind$debugSampleY, mobrewind$debugSampleZ));
        mobrewind$debugSampleX = posX;
        mobrewind$debugSampleY = posY;
        mobrewind$debugSampleZ = posZ;

        double highestBodyY = boundingBox.maxY;
        for (EntityBoneSerpentPart part : segments) {
            if (part.isActive()) highestBodyY = Math.max(highestBodyY, part.boundingBox.maxY);
        }
        StringBuilder activeTasks = new StringBuilder();
        List<EntityAITasks.EntityAITaskEntry> executingTasks = ((AccessorEntityAITasks) (Object) tasks)
            .mobrewind$getExecutingTaskEntries();
        for (EntityAITasks.EntityAITaskEntry entry : executingTasks) {
            if (activeTasks.length() > 0) activeTasks.append(',');
            activeTasks.append(entry.priority)
                .append(':')
                .append(
                    entry.action.getClass()
                        .getSimpleName());
        }
        MobRewind.debug(
            "bone_serpent_watchdog serpent={} phase={} phaseAge={} activeTasks=[{}] pos=({},{},{}) bboxY=({},{}) highestBodyY={} moved1s={} motion=({},{},{}) moveForward={} aiMoveSpeed={} moveTarget=({},{},{}) moveSpeed={} moveUpdating={} moveAge={} target={} targetPos=({},{},{}) targetDistance={} canSee={} jumpCooldown={} pitch={} onGround={} collidedH={} collidedV={} inWater={} inLava={} navigatorNoPath={} blocks=(feet:{},center:{},head:{},below:{})",
            getEntityId(),
            mobrewind$debugPursuitPhase,
            mobrewind$debugPursuitPhaseTick < 0 ? -1 : ticksExisted - mobrewind$debugPursuitPhaseTick,
            activeTasks,
            mobrewind$rounded(posX),
            mobrewind$rounded(posY),
            mobrewind$rounded(posZ),
            mobrewind$rounded(boundingBox.minY),
            mobrewind$rounded(boundingBox.maxY),
            mobrewind$rounded(highestBodyY),
            mobrewind$rounded(moved),
            mobrewind$rounded(motionX),
            mobrewind$rounded(motionY),
            mobrewind$rounded(motionZ),
            mobrewind$rounded(moveForward),
            mobrewind$rounded(getAIMoveSpeed()),
            mobrewind$rounded(mobrewind$debugMoveTargetX),
            mobrewind$rounded(mobrewind$debugMoveTargetY),
            mobrewind$rounded(mobrewind$debugMoveTargetZ),
            mobrewind$rounded(mobrewind$debugMoveTargetSpeed),
            mobrewind$debugMoveTargetUpdating,
            mobrewind$debugMoveTargetTick < 0 ? -1 : ticksExisted - mobrewind$debugMoveTargetTick,
            target.getEntityId(),
            mobrewind$rounded(target.posX),
            mobrewind$rounded(target.posY),
            mobrewind$rounded(target.posZ),
            mobrewind$rounded(getDistanceToEntity(target)),
            getEntitySenses().canSee(target),
            jumpCooldown,
            mobrewind$rounded(rotationPitch),
            onGround,
            isCollidedHorizontally,
            isCollidedVertically,
            isInWater(),
            isInLava(),
            getNavigator().noPath(),
            mobrewind$blockAt(posX, boundingBox.minY + 0.01D, posZ),
            mobrewind$blockAt(posX, posY, posZ),
            mobrewind$blockAt(posX, boundingBox.maxY - 0.01D, posZ),
            mobrewind$blockAt(posX, boundingBox.minY - 0.01D, posZ));
    }

    private String mobrewind$blockAt(double x, double y, double z) {
        Block block = worldObj
            .getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
        return String.valueOf(Block.blockRegistry.getNameForObject(block));
    }

    private static double mobrewind$rounded(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return value;
        return Math.round(value * 100) / 100D;
    }

    private static float limitAngle(float current, float target, float limit) {
        float difference = MathHelper.wrapAngleTo180_float(target - current);
        return current + MathHelper.clamp_float(difference, -limit, limit);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInLiquid()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.9D;
            motionY *= 0.9D;
            motionZ *= 0.9D;
            if (getAttackTarget() == null) motionY -= 0.005D;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.drown
            || source == DamageSource.inWall
            || source == DamageSource.lava
            || source != null && source.isFireDamage()) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {
        super.fall(distance);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public void setInPortal() {}

    @Override
    public boolean allowLeashing() {
        return !getLeashed();
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.wither.id && super.isPotionApplicable(effect);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL || rand.nextInt(40) != 0 || !isInLava()) return false;
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        int surfaceY = y;
        while (surfaceY < worldObj.getActualHeight() - 1 && worldObj.getBlock(x, surfaceY, z)
            .getMaterial() == Material.lava) {
            ++surfaceY;
        }
        return worldObj.isAirBlock(x, surfaceY, z) && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return type == EnumCreatureType.waterCreature || super.isCreatureType(type, forSpawnCount);
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityBoneSerpentPart && ((EntityBoneSerpentPart) part).isActive()
            && attackEntityFrom(source, amount);
    }

    @Override
    public Entity[] getParts() {
        return segments;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    public EntityBoneSerpentPart[] getSegments() {
        return segments;
    }

    public int getSegmentCount() {
        return segmentCount;
    }

    private void setSegmentCount(int count) {
        segmentCount = MathHelper.clamp_int(count, MIN_SEGMENTS, MAX_SEGMENTS);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeByte(segmentCount);
        MobRewind.debug("Sending Bone Serpent {} with {} segments", getEntityId(), segmentCount);
    }

    @Override
    public void readSpawnData(ByteBuf additionalData) {
        setSegmentCount(additionalData.readUnsignedByte());
        MobRewind.debug("Received Bone Serpent {} with {} segments", getEntityId(), segmentCount);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.BONE_SERPENT_SPAWN_EGG);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        super.dropFewItems(recentlyHit, looting);
        int teeth = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        int bones = 10 + rand.nextInt(6) + (looting > 0 ? rand.nextInt(looting * 3 + 1) : 0);
        int boneBlocks = 1 + rand.nextInt(4) + (looting > 0 ? rand.nextInt(looting * 2 + 1) : 0);
        for (int count = 0; count < teeth; ++count) dropItem(ModItems.BONE_SERPENT_TOOTH, 1);
        while (bones > 0) {
            int stackSize = Math.min(bones, Items.bone.getItemStackLimit());
            entityDropItem(new ItemStack(Items.bone, stackSize), 0);
            bones -= stackSize;
        }
        ItemStack boneBlock = BoneSerpentLoot.getBoneBlock();
        if (boneBlock != null) {
            boneBlock.stackSize = boneBlocks;
            entityDropItem(boneBlock, 0);
        }
    }

    @Override
    protected String getLivingSound() {
        return MobRewind.MODID + ":entity.bone_serpent.ambient";
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":entity.bone_serpent.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected float getSoundVolume() {
        return 1;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("MobRewindSegments", (byte) getSegmentCount());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        int count = tag.hasKey("MobRewindSegments") ? tag.getByte("MobRewindSegments") : MIN_SEGMENTS + rand.nextInt(8);
        setSegmentCount(count);
    }
}
