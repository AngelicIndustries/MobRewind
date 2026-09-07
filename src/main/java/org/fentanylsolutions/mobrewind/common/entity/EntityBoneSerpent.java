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
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.ai.BoneSerpentLocomotion;
import org.fentanylsolutions.mobrewind.common.item.BoneSerpentLoot;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

public class EntityBoneSerpent extends EntityMob implements IEntityMultiPart, IEntityAdditionalSpawnData {

    public static final int MIN_SEGMENTS = 7;
    public static final int MAX_SEGMENTS = 14;

    private static final double SEGMENT_RADIUS = 0.9D;
    private static final double MAX_COLLIDED_SEGMENT_GAP_SQUARED = 1.35D * 1.35D;
    private static final double DRAGGED_PLAYER_MOUTH_DISTANCE = 1.1D;
    private static final float MAX_MOUTH_OPEN_PROGRESS = 5;
    private static final int MOUTH_OPEN_WATCHER = 20;
    private static final int SOUND_MOUTH_OPEN_TICKS = 12;

    private final EntityBoneSerpentPart[] segments = new EntityBoneSerpentPart[MAX_SEGMENTS];
    private final BoneSerpentTrail segmentTrail = new BoneSerpentTrail();
    private final double[] segmentTrailSample = new double[3];
    private final double[] directLandVelocity = new double[3];
    private final BoneSerpentLocomotion locomotion;

    public int jumpCooldown;
    public float previousMouthOpenProgress;
    public float mouthOpenProgress;
    private int segmentCount = MIN_SEGMENTS;
    private int draggedVictimTicks;
    private int soundMouthOpenTicks;
    private boolean attackLunging;
    private int mobrewind$debugPursuitPhaseTick = -1;
    private double mobrewind$debugSampleX = Double.NaN;
    private double mobrewind$debugSampleY = Double.NaN;
    private double mobrewind$debugSampleZ = Double.NaN;
    private String mobrewind$debugPursuitPhase = "never";
    private int mobrewind$tailRecoveryTraceAge = -1;

    public EntityBoneSerpent(World world) {
        super(world);
        setSize(1.2F, 1.15F);
        isImmuneToFire = true;
        ignoreFrustumCheck = true;
        experienceValue = 10;
        for (int index = 0; index < segments.length; ++index) {
            segments[index] = new EntityBoneSerpentPart(this, index);
        }
        locomotion = new BoneSerpentLocomotion(this);
        if (!world.isRemote) setSegmentCount(MIN_SEGMENTS + rand.nextInt(8));
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(MOUTH_OPEN_WATCHER, Byte.valueOf((byte) 0));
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
        tasks.addTask(0, new EntityAILookIdle(this));
        tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 6));

        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        targetTasks.addTask(
            5,
            new org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D(
                this,
                EntitySoulVulture.class,
                10,
                true,
                false,
                null));
        IEntitySelector nonNeutralTarget = new IEntitySelector() {

            @Override
            public boolean isEntityApplicable(Entity entity) {
                return !MobConfig.neutralBoneSerpents && !isSerpentFriend(entity);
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
    protected void updateAITasks() {
        super.updateAITasks();
        if (isSerpentFriend(getAttackTarget())) setAttackTarget(null);
        locomotion.tick();
    }

    private EntityStraddleboard friendlyBoard;
    private int nextBoardSearch;

    public static boolean isSerpentFriend(Entity entity) {
        return entity != null && entity.ridingEntity instanceof EntityStraddleboard
            && !((EntityStraddleboard) entity.ridingEntity).isRemoveLogic()
            && ((EntityStraddleboard) entity.ridingEntity).shouldSerpentFriend();
    }

    /** Loaded entities only; refresh the source's 100..249 tick search without introducing a second movement writer. */
    public EntityStraddleboard getFriendlyBoard() {
        if (friendlyBoard != null && (friendlyBoard.isRemoveLogic() || friendlyBoard.worldObj != worldObj
            || friendlyBoard.riddenByEntity == null
            || !friendlyBoard.riddenByEntity.isEntityAlive()
            || !friendlyBoard.shouldSerpentFriend()
            || getDistanceSqToEntity(friendlyBoard) > 40000)) friendlyBoard = null;
        if (--nextBoardSearch <= 0) {
            nextBoardSearch = 100 + rand.nextInt(150);
            double nearest = Double.MAX_VALUE;
            for (Object value : worldObj
                .getEntitiesWithinAABB(EntityStraddleboard.class, boundingBox.expand(100, 15, 100))) {
                EntityStraddleboard board = (EntityStraddleboard) value;
                double distance = getDistanceSqToEntity(board);
                if (!board.isRemoveLogic() && board.riddenByEntity != null
                    && board.riddenByEntity.isEntityAlive()
                    && board.shouldSerpentFriend()
                    && distance < nearest) {
                    nearest = distance;
                    friendlyBoard = board;
                }
            }
        }
        return friendlyBoard;
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        previousMouthOpenProgress = mouthOpenProgress;
        mouthOpenProgress = approach(mouthOpenProgress, isMouthOpen() ? MAX_MOUTH_OPEN_PROGRESS : 0, 1);
        if (jumpCooldown > 0) {
            --jumpCooldown;
            rotationPitch = (float) (-motionY * 180 / Math.PI);
        }
        updateSegmentPositions();
        if (!worldObj.isRemote) {
            updateDraggedVictim();
            updateMouthAnimationState();
            pushEntitiesFromSegments();
        }
        mobrewind$debugPursuitWatchdog();
    }

    /**
     * The 1.7 client normally stretches every mob correction across three ticks. That is visible as rubber-banding
     * on a fast ballistic breach, even when the server sends an update every tick.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        super.setPositionAndRotation2(x, y, z, yaw, pitch, 1);
    }

    private void updateSegmentPositions() {
        double headTravel = segmentTrail.update(posX, posY, posZ);
        boolean traceTailRecovery = mobrewind$shouldTraceTailRecovery();
        StringBuilder segmentTrace = traceTailRecovery ? new StringBuilder() : null;
        double yaw = rotationYaw * Math.PI / 180;
        double fallbackX = Math.sin(yaw);
        double fallbackZ = -Math.cos(yaw);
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

            Entity predecessor = index == 0 ? this : segments[index - 1];
            segmentTrail
                .sample(posX, posY, posZ, (index + 1) * SEGMENT_RADIUS, fallbackX, 0, fallbackZ, segmentTrailSample);
            double targetDeltaX = segmentTrailSample[0] - part.posX;
            double targetDeltaY = segmentTrailSample[1] - part.posY;
            double targetDeltaZ = segmentTrailSample[2] - part.posZ;
            double oldPartX = part.posX;
            double oldPartY = part.posY;
            double oldPartZ = part.posZ;
            double targetDistanceSquared = targetDeltaX * targetDeltaX + targetDeltaY * targetDeltaY
                + targetDeltaZ * targetDeltaZ;
            boolean reset = part.ticksExisted == 0 || targetDistanceSquared > 64
                || part.ticksExisted % 20 == 0 && !worldObj.func_147461_a(part.boundingBox)
                    .isEmpty();
            if (reset) {
                placeSegmentAtSafeTarget(part, index);
            } else if (targetDistanceSquared > 1.0E-10D) {
                // The part performs vanilla's swept AABB offset calculation against blocks only. Sampling the head's
                // travelled polyline prevents corner cutting, while the sweep protects fast breaches and newly
                // loaded terrain without making transient parts invoke block callbacks as independent entities.
                part.moveWithBlockCollisions(targetDeltaX, targetDeltaY, targetDeltaZ);
            } else {
                part.clearCollisionState();
            }
            double predecessorDeltaX = predecessor.posX - part.posX;
            double predecessorDeltaY = predecessor.posY - part.posY;
            double predecessorDeltaZ = predecessor.posZ - part.posZ;
            double predecessorDistanceSquared = predecessorDeltaX * predecessorDeltaX
                + predecessorDeltaY * predecessorDeltaY
                + predecessorDeltaZ * predecessorDeltaZ;
            if (!reset && part.isCollided
                && predecessorDistanceSquared > MAX_COLLIDED_SEGMENT_GAP_SQUARED
                && collapseSegmentToSafePredecessor(part, predecessor)) {
                reset = true;
            }
            if (reset) {
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
            }
            double deltaX = predecessor.posX - part.posX;
            double deltaY = predecessor.posY - part.posY;
            double deltaZ = predecessor.posZ - part.posZ;
            double linkHorizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            part.rotationYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
            part.rotationPitch = (float) (-Math.atan2(deltaY, linkHorizontal) * 180 / Math.PI);
            if (traceTailRecovery) {
                mobrewind$appendTailRecoverySegmentTrace(
                    segmentTrace,
                    index,
                    part,
                    oldPartX,
                    oldPartY,
                    oldPartZ,
                    segmentTrailSample[0],
                    segmentTrailSample[1],
                    segmentTrailSample[2],
                    reset);
            }
            ++part.ticksExisted;
        }
        if (mobrewind$tailRecoveryTraceAge >= 0) {
            if (traceTailRecovery) {
                mobrewind$logTailRecoveryTrace(headTravel, segmentTrace);
            } else {
                mobrewind$advanceTailRecoveryTrace();
            }
        }
    }

    /** Starts a short, debug-only trace spanning a landed serpent's complete return to liquid. */
    public void mobrewind$beginTailRecoveryTrace() {
        if (worldObj.isRemote || !MobRewind.isDebugMode()) return;
        mobrewind$tailRecoveryTraceAge = 0;
        MobRewind.debug(
            "bone_serpent_tail_recovery_begin serpent={} segments={} pos=({},{},{})",
            getEntityId(),
            getSegmentCount(),
            mobrewind$rounded(posX),
            mobrewind$rounded(posY),
            mobrewind$rounded(posZ));
    }

    private boolean mobrewind$shouldTraceTailRecovery() {
        if (worldObj.isRemote || !MobRewind.isDebugMode() || mobrewind$tailRecoveryTraceAge < 0) return false;
        // The first two seconds are sampled every tick; the rest every other tick to keep long recoveries readable.
        return mobrewind$tailRecoveryTraceAge < 40 || mobrewind$tailRecoveryTraceAge % 2 == 0;
    }

    private void mobrewind$appendTailRecoverySegmentTrace(StringBuilder trace, int index, EntityBoneSerpentPart part,
        double oldX, double oldY, double oldZ, double targetX, double targetY, double targetZ, boolean reset) {
        if (trace.length() > 0) trace.append(';');
        double movedX = part.posX - oldX;
        double movedY = part.posY - oldY;
        double movedZ = part.posZ - oldZ;
        double moved = Math.sqrt(movedX * movedX + movedY * movedY + movedZ * movedZ);
        double errorX = targetX - part.posX;
        double errorY = targetY - part.posY;
        double errorZ = targetZ - part.posZ;
        double targetError = Math.sqrt(errorX * errorX + errorY * errorY + errorZ * errorZ);
        trace.append(index)
            .append(":p(")
            .append(mobrewind$rounded(part.posX))
            .append(',')
            .append(mobrewind$rounded(part.posY))
            .append(',')
            .append(mobrewind$rounded(part.posZ))
            .append(")/m")
            .append(mobrewind$rounded(moved))
            .append("/t(")
            .append(mobrewind$rounded(targetX))
            .append(',')
            .append(mobrewind$rounded(targetY))
            .append(',')
            .append(mobrewind$rounded(targetZ))
            .append(")/e")
            .append(mobrewind$rounded(targetError))
            .append("/liq")
            .append(mobrewind$isPartInLiquid(part) ? 1 : 0)
            .append("/col")
            .append(part.isCollided ? 1 : 0)
            .append("/terrain")
            .append(
                worldObj.func_147461_a(part.boundingBox)
                    .isEmpty() ? 0 : 1)
            .append("/reset")
            .append(reset ? 1 : 0);
    }

    private void mobrewind$logTailRecoveryTrace(double headTravel, StringBuilder segmentTrace) {
        MobRewind.debug(
            "bone_serpent_tail_recovery serpent={} age={} locomotion=({}) head=({},{},{}) headTravel={} headLiquid={} headGround={} headCollided=({},{}) segments=[{}]",
            getEntityId(),
            mobrewind$tailRecoveryTraceAge,
            locomotion.mobrewind$getDebugState(),
            mobrewind$rounded(posX),
            mobrewind$rounded(posY),
            mobrewind$rounded(posZ),
            mobrewind$rounded(headTravel),
            isInLiquid(),
            onGround,
            isCollidedHorizontally,
            isCollidedVertically,
            segmentTrace);
        mobrewind$advanceTailRecoveryTrace();
    }

    private void mobrewind$advanceTailRecoveryTrace() {
        if (++mobrewind$tailRecoveryTraceAge >= 160) {
            MobRewind.debug("bone_serpent_tail_recovery_end serpent={} reason=timeout", getEntityId());
            mobrewind$tailRecoveryTraceAge = -1;
        }
    }

    private boolean mobrewind$isPartInLiquid(EntityBoneSerpentPart part) {
        int x = MathHelper.floor_double(part.posX);
        int y = MathHelper.floor_double(part.boundingBox.minY + 0.05D);
        int z = MathHelper.floor_double(part.posZ);
        Material material = worldObj.getBlock(x, y, z)
            .getMaterial();
        return material == Material.water || material == Material.lava;
    }

    private boolean collapseSegmentToSafePredecessor(EntityBoneSerpentPart part, Entity predecessor) {
        AxisAlignedBB predecessorBounds = part.boundingBox.getOffsetBoundingBox(
            predecessor.posX - part.posX,
            predecessor.posY - part.posY,
            predecessor.posZ - part.posZ);
        if (!worldObj.func_147461_a(predecessorBounds)
            .isEmpty()) return false;
        part.setPosition(predecessor.posX, predecessor.posY, predecessor.posZ);
        part.clearCollisionState();
        return true;
    }

    private void placeSegmentAtSafeTarget(EntityBoneSerpentPart part, int index) {
        AxisAlignedBB targetBounds = part.boundingBox.getOffsetBoundingBox(
            segmentTrailSample[0] - part.posX,
            segmentTrailSample[1] - part.posY,
            segmentTrailSample[2] - part.posZ);
        if (worldObj.func_147461_a(targetBounds)
            .isEmpty()) {
            part.setPosition(segmentTrailSample[0], segmentTrailSample[1], segmentTrailSample[2]);
            part.clearCollisionState();
            return;
        }

        Entity predecessor = index == 0 ? this : segments[index - 1];
        AxisAlignedBB predecessorBounds = part.boundingBox.getOffsetBoundingBox(
            predecessor.posX - part.posX,
            predecessor.posY - part.posY,
            predecessor.posZ - part.posZ);
        if (worldObj.func_147461_a(predecessorBounds)
            .isEmpty()) {
            part.setPosition(predecessor.posX, predecessor.posY, predecessor.posZ);
        } else {
            part.setPosition(posX, posY, posZ);
        }
        part.clearCollisionState();
    }

    @SuppressWarnings("unchecked")
    private void pushEntitiesFromSegments() {
        for (int index = 0; index < getSegmentCount(); ++index) {
            EntityBoneSerpentPart part = segments[index];
            List<Entity> entities = worldObj
                .getEntitiesWithinAABBExcludingEntity(this, part.boundingBox.expand(0.2D, 0, 0.2D));
            for (Entity entity : entities) {
                if (entity != this && entity != riddenByEntity
                    && !(entity instanceof EntityBoneSerpent)
                    && !(entity instanceof EntityBoneSerpentPart)
                    && entity.canBePushed()) {
                    entity.applyEntityCollision(part);
                }
            }
        }
    }

    @Override
    public void applyEntityCollision(Entity entity) {
        // A crowded chain must not apply one push impulse per overlapping segment to another chain's parent.
        if (entity instanceof EntityBoneSerpent || entity instanceof EntityBoneSerpentPart) return;
        super.applyEntityCollision(entity);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (isSerpentFriend(target)) return false;
        boolean hit = super.attackEntityAsMob(target);
        if (!hit || worldObj.isRemote) return hit;

        triggerMouthAnimation(SOUND_MOUTH_OPEN_TICKS);
        tryStartDragging(target);
        return true;
    }

    /** Called by the EntityLivingBase knockback mixin so this value remains exact and can be set to zero. */
    public void mobrewind$applyAttackKnockback(EntityLivingBase target, double deltaX, double deltaZ) {
        double resistance = MathHelper.clamp_double(
            target.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(),
            0,
            1);
        double strength = MobConfig.boneSerpentAttackKnockback * (1 - resistance);
        if (strength <= 0) return;

        double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (distance < 1.0E-4D) {
            float yaw = rotationYaw * (float) Math.PI / 180;
            deltaX = MathHelper.sin(yaw);
            deltaZ = -MathHelper.cos(yaw);
            distance = 1;
        }
        target.isAirBorne = true;
        target.velocityChanged = true;
        target.motionX = target.motionX / 2 - deltaX / distance * strength;
        target.motionY = Math.min(0.4D, target.motionY / 2 + Math.min(0.4D, strength));
        target.motionZ = target.motionZ / 2 - deltaZ / distance * strength;
    }

    private void tryStartDragging(Entity target) {
        if (!MobConfig.enableBoneSerpentDragging || MobConfig.boneSerpentDragChance <= 0
            || !(target instanceof EntityPlayer)
            || riddenByEntity != null) return;

        EntityPlayer player = (EntityPlayer) target;
        if (player.capabilities.disableDamage || player.isSneaking()
            || player.ridingEntity != null
            || !player.isEntityAlive()
            || rand.nextDouble() >= MobConfig.boneSerpentDragChance) return;

        player.mountEntity(this);
        draggedVictimTicks = 1;
        updateMouthAnimationState();
        MobRewind.debug("Bone Serpent {} grabbed player {}", getEntityId(), player.getCommandSenderName());
    }

    private void updateDraggedVictim() {
        if (draggedVictimTicks <= 0) return;
        if (!(riddenByEntity instanceof EntityPlayer) || riddenByEntity.isDead) {
            draggedVictimTicks = 0;
            return;
        }

        EntityPlayer player = (EntityPlayer) riddenByEntity;
        ++draggedVictimTicks;
        if (!MobConfig.enableBoneSerpentDragging || !isEntityAlive()
            || draggedVictimTicks >= MobConfig.boneSerpentMaximumDragTicks) {
            MobRewind.debug(
                "Bone Serpent {} released player {} after {} ticks",
                getEntityId(),
                player.getCommandSenderName(),
                draggedVictimTicks);
            draggedVictimTicks = 0;
            player.mountEntity(null);
        }
    }

    private void updateMouthAnimationState() {
        if (soundMouthOpenTicks > 0) --soundMouthOpenTicks;
        boolean open = attackLunging || soundMouthOpenTicks > 0 || draggedVictimTicks > 0 && riddenByEntity != null;
        dataWatcher.updateObject(MOUTH_OPEN_WATCHER, Byte.valueOf(open ? (byte) 1 : (byte) 0));
    }

    private void triggerMouthAnimation(int ticks) {
        if (worldObj.isRemote) return;
        soundMouthOpenTicks = Math.max(soundMouthOpenTicks, ticks);
        updateMouthAnimationState();
    }

    public void setAttackLunging(boolean lunging) {
        if (worldObj.isRemote || attackLunging == lunging) return;
        attackLunging = lunging;
        updateMouthAnimationState();
    }

    public boolean isMouthOpen() {
        return dataWatcher.getWatchableObjectByte(MOUTH_OPEN_WATCHER) != 0;
    }

    public boolean isDragging(Entity entity) {
        return draggedVictimTicks > 0 && riddenByEntity == entity;
    }

    public void mobrewind$attemptStruggleEscape(EntityPlayer player) {
        if (worldObj.isRemote || !isDragging(player)) return;
        // Call the sound directly: struggle feedback must not animate a jaw clamped around the player.
        playSound(getHurtSound(), 0.8F, 0.95F + rand.nextFloat() * 0.1F);
        boolean escaped = struggleSucceeds(rand.nextDouble(), MobConfig.boneSerpentStruggleEscapeChance);
        MobRewind.debug(
            "Player {} struggled against Bone Serpent {} (escaped={})",
            player.getCommandSenderName(),
            getEntityId(),
            escaped);
        if (!escaped) return;

        draggedVictimTicks = 0;
        player.mountEntity(null);
        updateMouthAnimationState();
    }

    static boolean struggleSucceeds(double roll, double chance) {
        return chance > 0 && roll < chance;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double yaw = rotationYaw * Math.PI / 180;
        double pitch = rotationPitch * Math.PI / 180;
        double horizontal = Math.cos(pitch);
        double forwardX = -Math.sin(yaw) * horizontal;
        double forwardY = -Math.sin(pitch);
        double forwardZ = Math.cos(yaw) * horizontal;
        riddenByEntity.setPosition(
            posX + forwardX * DRAGGED_PLAYER_MOUTH_DISTANCE,
            posY + 0.05D + forwardY * DRAGGED_PLAYER_MOUTH_DISTANCE + riddenByEntity.getYOffset(),
            posZ + forwardZ * DRAGGED_PLAYER_MOUTH_DISTANCE);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return !isDragging(rider);
    }

    public boolean isInLiquid() {
        return isInWater() || handleLavaMovement();
    }

    /**
     * The encounter state must not treat a head standing on a platform edge as submerged because its wide box grazes
     * lava.
     */
    public boolean isCenteredInLiquid() {
        Material material = worldObj
            .getBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double((boundingBox.minY + boundingBox.maxY) * 0.5D),
                MathHelper.floor_double(posZ))
            .getMaterial();
        return material == Material.water || material == Material.lava;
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

    public void mobrewind$recordPursuitDebugState(String phase) {
        if (!MobRewind.isDebugMode()) return;
        if (phase.equals(mobrewind$debugPursuitPhase)) return;
        mobrewind$debugPursuitPhase = phase;
        mobrewind$debugPursuitPhaseTick = ticksExisted;
    }

    @SuppressWarnings("unchecked")
    private void mobrewind$debugPursuitWatchdog() {
        if (worldObj.isRemote || !MobRewind.isDebugMode() || ticksExisted % 20 != 0) return;
        EntityLivingBase target = getAttackTarget();
        if (target == null) {
            if (ticksExisted % 100 != 0) return;
            MobRewind.debug(
                "bone_serpent_idle_watchdog serpent={} locomotion=({}) pos=({},{},{}) bboxY=({},{}) motion=({},{},{}) pitch={} centeredLiquid={} inWater={} inLava={} onGround={} collidedH={} collidedV={} blocks=(feet:{},center:{},head:{},below:{})",
                getEntityId(),
                locomotion.mobrewind$getDebugState(),
                mobrewind$rounded(posX),
                mobrewind$rounded(posY),
                mobrewind$rounded(posZ),
                mobrewind$rounded(boundingBox.minY),
                mobrewind$rounded(boundingBox.maxY),
                mobrewind$rounded(motionX),
                mobrewind$rounded(motionY),
                mobrewind$rounded(motionZ),
                mobrewind$rounded(rotationPitch),
                isCenteredInLiquid(),
                isInWater(),
                isInLava(),
                onGround,
                isCollidedHorizontally,
                isCollidedVertically,
                mobrewind$blockAt(posX, boundingBox.minY + 0.01D, posZ),
                mobrewind$blockAt(posX, posY, posZ),
                mobrewind$blockAt(posX, boundingBox.maxY - 0.01D, posZ),
                mobrewind$blockAt(posX, boundingBox.minY - 0.01D, posZ));
            return;
        }

        double moved = Double.isNaN(mobrewind$debugSampleX) ? Double.NaN
            : Math.sqrt(getDistanceSq(mobrewind$debugSampleX, mobrewind$debugSampleY, mobrewind$debugSampleZ));
        mobrewind$debugSampleX = posX;
        mobrewind$debugSampleY = posY;
        mobrewind$debugSampleZ = posZ;

        double highestBodyY = boundingBox.maxY;
        double maximumSegmentGap = 0;
        int collidingSegments = 0;
        int terrainIntersections = 0;
        Entity predecessor = this;
        for (EntityBoneSerpentPart part : segments) {
            if (!part.isActive()) continue;
            highestBodyY = Math.max(highestBodyY, part.boundingBox.maxY);
            maximumSegmentGap = Math.max(maximumSegmentGap, part.getDistanceToEntity(predecessor));
            if (part.isCollided) ++collidingSegments;
            if (!worldObj.func_147461_a(part.boundingBox)
                .isEmpty()) ++terrainIntersections;
            predecessor = part;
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
            "bone_serpent_watchdog serpent={} phase={} phaseAge={} locomotion=({}) activeTasks=[{}] pos=({},{},{}) bboxY=({},{}) highestBodyY={} maxSegmentGap={} collidingSegments={} terrainIntersections={} moved1s={} motion=({},{},{}) target={} targetPos=({},{},{}) targetDistance={} canSee={} jumpCooldown={} pitch={} onGround={} collidedH={} collidedV={} inWater={} inLava={} navigatorNoPath={} blocks=(feet:{},center:{},head:{},below:{})",
            getEntityId(),
            mobrewind$debugPursuitPhase,
            mobrewind$debugPursuitPhaseTick < 0 ? -1 : ticksExisted - mobrewind$debugPursuitPhaseTick,
            locomotion.mobrewind$getDebugState(),
            activeTasks,
            mobrewind$rounded(posX),
            mobrewind$rounded(posY),
            mobrewind$rounded(posZ),
            mobrewind$rounded(boundingBox.minY),
            mobrewind$rounded(boundingBox.maxY),
            mobrewind$rounded(highestBodyY),
            mobrewind$rounded(maximumSegmentGap),
            collidingSegments,
            terrainIntersections,
            mobrewind$rounded(moved),
            mobrewind$rounded(motionX),
            mobrewind$rounded(motionY),
            mobrewind$rounded(motionZ),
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

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && locomotion.usesDirectLandMovement()) {
            moveDirectlyTowardLiquid();
        } else if (isInLiquid()) {
            // BoneSerpentLocomotion owns the complete velocity vector. Mixing EntityMoveHelper's strafe input into
            // it creates a second controller and produces the characteristic start-stop/rubber-band motion.
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.9D;
            motionY *= 0.9D;
            motionZ *= 0.9D;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    /**
     * Preserve the return controller's world-space velocity while still using Minecraft's swept-AABB collision and
     * gravity. Feeding that velocity through vanilla ground travel couples it to the idle move-helper inputs and can
     * leave a landed serpent permanently motionless on an otherwise unobstructed platform.
     */
    private void moveDirectlyTowardLiquid() {
        locomotion.copyDirectLandVelocity(directLandVelocity);
        double requestedX = directLandVelocity[0];
        double requestedY = onGround && directLandVelocity[1] >= 0 ? -0.08D : directLandVelocity[1];
        double requestedZ = directLandVelocity[2];
        double oldX = posX;
        double oldY = posY;
        double oldZ = posZ;
        moveEntity(requestedX, requestedY, requestedZ);

        double actualX = posX - oldX;
        double actualY = posY - oldY;
        double actualZ = posZ - oldZ;
        float friction = 0.91F;
        if (onGround) {
            Block below = worldObj.getBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(boundingBox.minY) - 1,
                MathHelper.floor_double(posZ));
            friction = below.slipperiness * 0.91F;
        }
        motionX = actualX * friction;
        motionY = (actualY - 0.08D) * 0.9800000190734863D;
        motionZ = actualZ * friction;
        updateDirectMovementAnimation(actualX, actualZ);
    }

    private void updateDirectMovementAnimation(double deltaX, double deltaZ) {
        prevLimbSwingAmount = limbSwingAmount;
        float targetAmount = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ) * 4;
        if (targetAmount > 1) targetAmount = 1;
        limbSwingAmount += (targetAmount - limbSwingAmount) * 0.4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.drown
            || source == DamageSource.inWall
            || source == DamageSource.lava
            || source != null && source.isFireDamage()) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote) triggerMouthAnimation(SOUND_MOUTH_OPEN_TICKS);
        return hurt;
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
        boolean hasSegmentSnapshot = segments[0].ticksExisted > 0;
        buffer.writeBoolean(hasSegmentSnapshot);
        if (hasSegmentSnapshot) {
            for (int index = 0; index < segmentCount; ++index) {
                EntityBoneSerpentPart part = segments[index];
                buffer.writeFloat((float) (part.posX - posX));
                buffer.writeFloat((float) (part.posY - posY));
                buffer.writeFloat((float) (part.posZ - posZ));
            }
        }
        MobRewind.debug(
            "Sending Bone Serpent {} with {} segments (snapshot={})",
            getEntityId(),
            segmentCount,
            hasSegmentSnapshot);
    }

    @Override
    public void readSpawnData(ByteBuf additionalData) {
        setSegmentCount(additionalData.readUnsignedByte());
        boolean hasSegmentSnapshot = additionalData.readBoolean();
        if (hasSegmentSnapshot) {
            for (int index = 0; index < segmentCount; ++index) {
                EntityBoneSerpentPart part = segments[index];
                part.setPosition(
                    posX + additionalData.readFloat(),
                    posY + additionalData.readFloat(),
                    posZ + additionalData.readFloat());
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
                part.ticksExisted = 1;
            }
            seedSegmentTrailFromCurrentParts();
        }
        MobRewind.debug(
            "Received Bone Serpent {} with {} segments (snapshot={})",
            getEntityId(),
            segmentCount,
            hasSegmentSnapshot);
    }

    /**
     * Multipart children are transient and are not tracked as entities. Seed the local arc-length history from the
     * authoritative spawn snapshot so a reconnect displays the server's existing submerged curve immediately.
     */
    private void seedSegmentTrailFromCurrentParts() {
        segmentTrail.reset();
        for (int index = segmentCount - 1; index >= 0; --index) {
            EntityBoneSerpentPart part = segments[index];
            segmentTrail.update(part.posX, part.posY, part.posZ);
        }
        segmentTrail.update(posX, posY, posZ);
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
        if (hasLernieName(hasCustomNameTag() ? getCustomNameTag() : null)) dropItem(Items.diamond, 1);
    }

    static boolean hasLernieName(String customName) {
        return "Lernie".equals(customName);
    }

    @Override
    protected String getLivingSound() {
        return MobRewind.MODID + ":entity.bone_serpent.ambient";
    }

    @Override
    public void playLivingSound() {
        if (!worldObj.isRemote) triggerMouthAnimation(SOUND_MOUTH_OPEN_TICKS);
        super.playLivingSound();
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

    private static float approach(float current, float target, float step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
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
        // Breach/return state is deliberately transient and restarts as idle after a load. Entity's generic NBT
        // nevertheless restores the last body pitch; retaining it makes the head and a cold segment trail resume a
        // long-finished jump visually. Locomotion will derive a new pitch from live motion when appropriate.
        rotationPitch = 0;
        prevRotationPitch = 0;
    }
}
