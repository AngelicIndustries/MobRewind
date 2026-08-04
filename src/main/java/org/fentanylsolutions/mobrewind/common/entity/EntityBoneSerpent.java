/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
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

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

public class EntityBoneSerpent extends EntityMob implements IEntityMultiPart, IEntityAdditionalSpawnData {

    public static final int MIN_SEGMENTS = 7;
    public static final int MAX_SEGMENTS = 14;

    private static final double SEGMENT_RADIUS = 0.9D;
    private static final int LEGACY_RANDOM_SWIM_CHANCE = 5;
    private static final int LEGACY_BREACH_CHANCE = 7;

    private final EntityBoneSerpentPart[] segments = new EntityBoneSerpentPart[MAX_SEGMENTS];

    public int jumpCooldown;
    private int segmentCount = MIN_SEGMENTS;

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

            float predecessorYaw = predecessor.prevRotationYaw;
            double targetX = predecessor.prevPosX
                + MathHelper.sin(predecessorYaw * (float) Math.PI / 180) * SEGMENT_RADIUS;
            double targetY = predecessor.prevPosY;
            double targetZ = predecessor.prevPosZ
                - MathHelper.cos(predecessorYaw * (float) Math.PI / 180) * SEGMENT_RADIUS;
            if (part.ticksExisted == 0 || part.getDistanceSq(targetX, targetY, targetZ) > 16) {
                part.setPosition(targetX, targetY, targetZ);
                part.prevPosX = part.lastTickPosX = targetX;
                part.prevPosY = part.lastTickPosY = targetY;
                part.prevPosZ = part.lastTickPosZ = targetZ;
            } else {
                part.setPosition(targetX, targetY, targetZ);
            }
            double deltaX = predecessor.posX - part.posX;
            double deltaY = predecessor.posY - part.posY;
            double deltaZ = predecessor.posZ - part.posZ;
            double horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            float targetPitch = (float) (-Math.atan2(deltaY, horizontal) * 180 / Math.PI);
            part.rotationPitch = limitAngle(part.rotationPitch, targetPitch, 5);
            part.rotationYaw = predecessorYaw;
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

    /** Called by the EntityMoveHelper mixin; its fields cannot otherwise be replaced cleanly in 1.7. */
    public void mobrewind$updateLiquidMoveHelper(double targetX, double targetY, double targetZ, double speed,
        boolean updating) {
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
        float targetYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
        rotationYaw = limitAngle(rotationYaw, targetYaw, 10);
        renderYawOffset = rotationYaw;
        rotationYawHead = rotationYaw;
        float movement = (float) (speed
            * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        setAIMoveSpeed(movement * 0.02F);
        double horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        float targetPitch = MathHelper.clamp_float((float) (-Math.atan2(deltaY, horizontal) * 180 / Math.PI), -85, 85);
        motionY += getAIMoveSpeed() * deltaY * 0.6D;
        rotationPitch = limitAngle(rotationPitch, targetPitch, 1);
        moveForward = MathHelper.cos(rotationPitch * (float) Math.PI / 180) * movement;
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
