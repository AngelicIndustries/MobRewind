/* Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Arrays;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.centipede.CentipedeRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernGroundMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** One authoritative monster with transient vanilla multipart hitboxes, never separately saved children. */
public class EntityCaveCentipede extends EntityMob
    implements IEntityMultiPart, IEntityAdditionalSpawnData, IModernKnockbackEntity {

    @Override
    public void knockBack(Entity attacker, float damage, double dx, double dz) {
        ModernKnockback.apply(this, -dx, -dz, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    public static final int MAX_SEGMENTS = 8;
    private static final int SEGMENTS = 20;
    private final EntityCaveCentipedePart[] parts = new EntityCaveCentipedePart[MAX_SEGMENTS];
    private final float[] yawHistory = new float[64];
    private int historyIndex = -1;

    public EntityCaveCentipede(World world) {
        super(world);
        setSize(.9F, .9F);
        stepHeight = 3;
        experienceValue = 13;
        ignoreFrustumCheck = true;
        for (int i = 0; i < parts.length; i++) parts[i] = new EntityCaveCentipedePart(this, i);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(new ModernGroundMoveHelper(this));
        ((AccessorEntityLiving) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, world));
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new MeleeGoal());
        tasks.addTask(2, new StrollGoal());
        tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(4, new EntityAILookIdle(this));
        tasks.addTask(5, new FleeLightGoal());
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 20, true, true, null));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityVillager.class, 20, true, true, null));
        targetTasks.addTask(
            2,
            new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 45, true, true, new IEntitySelector() {

                public boolean isEntityApplicable(Entity e) {
                    return e instanceof EntityLivingBase && CentipedeRegistry.isPrey((EntityLivingBase) e);
                }
            }));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SEGMENTS, 5);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(35);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.22);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.5);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public int getTotalArmorValue() {
        return Math.min(20, 6 + super.getTotalArmorValue());
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public boolean allowLeashing() {
        return true;
    }

    @Override
    public void setInPortal() {}

    @Override
    public int getVerticalFaceSpeed() {
        return 1;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity entity) {
        if (worldObj.isRemote || !(entity instanceof EntityLivingBase)
            || getDistanceSqToEntity(entity) > attackReachSquared((EntityLivingBase) entity)
            || !getEntitySenses().canSee(entity)
            || !canEntityBeSeen(entity)) return false;
        EntityLivingBase target = (EntityLivingBase) entity;
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!super.attackEntityAsMob(entity) || before <= target.getHealth() + target.getAbsorptionAmount())
            return false;
        int seconds = worldObj.difficultySetting == EnumDifficulty.HARD ? 20
            : worldObj.difficultySetting == EnumDifficulty.NORMAL ? 10 : 3;
        target.addPotionEffect(new PotionEffect(Potion.poison.id, seconds * 20, 1));
        playSound("mobrewind:entity.cave_centipede.attack", getSoundVolume(), getSoundPitch());
        return true;
    }

    private double attackReachSquared(EntityLivingBase target) {
        return width * 2 * width * 2 + target.width;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setSegmentCount(5 + rand.nextInt(4));
        return super.onSpawnWithEgg(data);
    }

    public int getSegmentCount() {
        return MathHelper.clamp_int(dataWatcher.getWatchableObjectInt(SEGMENTS), 1, MAX_SEGMENTS);
    }

    public void setSegmentCount(int count) {
        dataWatcher.updateObject(SEGMENTS, MathHelper.clamp_int(count, 1, MAX_SEGMENTS));
    }

    public EntityCaveCentipedePart[] getSegments() {
        return parts;
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityCaveCentipedePart && ((EntityCaveCentipedePart) part).getParent() == this
            && ((EntityCaveCentipedePart) part).isActive()
            && attackEntityFrom(source, amount);
    }

    @Override
    public boolean getCanSpawnHere() {
        return MobConfig.enableCaveCentipedeSpawning && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && posY <= MobConfig.caveCentipedeSpawnHeight
            && !worldObj.canBlockSeeTheSky(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ))
            && worldObj.getBlockLightValue(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ)) == 0
            && (MobConfig.caveCentipedeSpawnRolls <= 1 || rand.nextInt(MobConfig.caveCentipedeSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        rotationYawHead = renderYawOffset = rotationYaw;
        updateSegments();
    }

    @Override
    protected float func_110146_f(float yaw, float distance) {
        // Root model has no articulated look yaw. Keep travel/body interpolation on the same branch.
        renderYawOffset = rotationYaw;
        return distance;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        motionX = motionY = motionZ = 0;
        prevLimbSwingAmount = limbSwingAmount;
        float moved = (float) Math.sqrt((posX - prevPosX) * (posX - prevPosX) + (posZ - prevPosZ) * (posZ - prevPosZ))
            * 4;
        limbSwingAmount += (Math.min(1, moved) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        float a = limbSwing, b = limbSwingAmount, c = prevLimbSwingAmount;
        super.handleHealthUpdate(state);
        if (state == 2) {
            limbSwing = a;
            limbSwingAmount = b;
            prevLimbSwingAmount = c;
        }
    }

    public void updateSegments() {
        if (historyIndex < 0) {
            Arrays.fill(yawHistory, rotationYaw);
            historyIndex = 0;
        }
        // Source's retained gravity advances the ring even at rest. Clients have no physics integration;
        // use a shared world-tick cadence so their trailing turn does not freeze at low walking speed.
        historyIndex = (historyIndex + 1) & 63;
        yawHistory[historyIndex] = rotationYaw;
        Entity parent = this;
        for (int i = 0; i < parts.length; i++) {
            EntityCaveCentipedePart part = parts[i];
            part.prevPosX = part.lastTickPosX = part.posX;
            part.prevPosY = part.lastTickPosY = part.posY;
            part.prevPosZ = part.lastTickPosZ = part.posZ;
            part.prevRotationYaw = part.rotationYaw;
            part.prevRotationPitch = part.rotationPitch;
            if (!part.isActive()) {
                part.setPosition(posX, posY, posZ);
                continue;
            }
            float desired = yawHistory[(historyIndex - 4 - i * 4) & 63];
            double yaw = Math.toRadians(desired), spacing = i == 0 ? .925 : .975;
            double tx = parent.posX + Math.sin(yaw) * spacing, tz = parent.posZ - Math.cos(yaw) * spacing;
            double ty = part.findGroundHeight(tx, parent.posY, tz);
            boolean reset = part.ticksExisted == 0 || part.getDistanceSq(tx, ty, tz) > 64;
            part.placeCollisionSafe(tx, ty, tz, parent, reset);
            double dx = parent.posX - part.posX, dy = parent.posY - part.posY, dz = parent.posZ - part.posZ;
            if (dx * dx + dz * dz > 1E-8) part.rotationYaw = part.prevRotationYaw + MathHelper
                .wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - part.prevRotationYaw);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            part.rotationPitch += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(pitch - part.rotationPitch), -10, 10);
            if (reset) {
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
                part.prevRotationYaw = part.rotationYaw;
                part.prevRotationPitch = part.rotationPitch;
            }
            part.ticksExisted++;
            parent = part;
        }
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!(other instanceof EntityCaveCentipedePart)) super.applyEntityCollision(other);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.cave_centipede.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        playSound("mobrewind:entity.cave_centipede.walk", 1, 1);
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {
        int n = rand.nextInt(3) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (n > 0) entityDropItem(new ItemStack(ModItems.CENTIPEDE_LEG, n), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.CAVE_CENTIPEDE_SPAWN_EGG);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SegCount", getSegmentCount());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSegmentCount(tag.hasKey("SegCount") ? tag.getInteger("SegCount") : 5);
        historyIndex = -1;
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        if (parts[0].ticksExisted == 0) updateSegments();
        out.writeByte(getSegmentCount());
        out.writeByte(Math.max(0, historyIndex));
        for (float yaw : yawHistory) out.writeFloat(yaw);
        for (int i = 0; i < getSegmentCount(); i++) {
            EntityCaveCentipedePart p = parts[i];
            out.writeFloat((float) (p.posX - posX));
            out.writeFloat((float) (p.posY - posY));
            out.writeFloat((float) (p.posZ - posZ));
            out.writeFloat(p.rotationYaw);
            out.writeFloat(p.rotationPitch);
        }
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        setSegmentCount(in.readUnsignedByte());
        historyIndex = in.readUnsignedByte() & 63;
        for (int i = 0; i < 64; i++) yawHistory[i] = in.readFloat();
        for (int i = 0; i < getSegmentCount(); i++) {
            EntityCaveCentipedePart p = parts[i];
            p.setPosition(posX + in.readFloat(), posY + in.readFloat(), posZ + in.readFloat());
            p.rotationYaw = p.prevRotationYaw = in.readFloat();
            p.rotationPitch = p.prevRotationPitch = in.readFloat();
            p.prevPosX = p.lastTickPosX = p.posX;
            p.prevPosY = p.lastTickPosY = p.posY;
            p.prevPosZ = p.lastTickPosZ = p.posZ;
            p.ticksExisted = 1;
        }
    }

    private final class MeleeGoal extends EntityAIBase {

        private int cooldown, repath;

        MeleeGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = getAttackTarget();
            return t != null && t.isEntityAlive();
        }

        public boolean continueExecuting() {
            return shouldExecute() && (!getNavigator().noPath()
                || getDistanceSqToEntity(getAttackTarget()) <= attackReachSquared(getAttackTarget()));
        }

        public void startExecuting() {
            repath = 0;
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            EntityLivingBase t = getAttackTarget();
            if (t == null) return;
            if (cooldown > 0) cooldown--;
            getLookHelper().setLookPositionWithEntity(t, 1, 1);
            if (--repath <= 0) {
                repath = 4 + rand.nextInt(7);
                getNavigator().tryMoveToEntityLiving(t, 1.4);
            }
            if (cooldown == 0 && getDistanceSqToEntity(t) <= attackReachSquared(t) && canEntityBeSeen(t)) {
                cooldown = 20;
                attackEntityAsMob(t);
            }
        }
    }

    private final class StrollGoal extends EntityAIBase {

        private Vec3 target;

        StrollGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (getAttackTarget() != null || rand.nextInt(13) != 0) return false;
            target = RandomPositionGenerator.findRandomTarget(EntityCaveCentipede.this, 10, 7);
            return target != null;
        }

        public boolean continueExecuting() {
            return getAttackTarget() == null && !getNavigator().noPath();
        }

        public void startExecuting() {
            getNavigator().tryMoveToXYZ(target.xCoord, target.yCoord, target.zCoord, 1);
        }
    }

    private final class FleeLightGoal extends EntityAIBase {

        private int tx, ty, tz;

        FleeLightGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (getAttackTarget() != null || rand.nextInt(75) != 0 || light(posX, posY, posZ) < 5) return false;
            for (int n = 0; n < 10; n++) {
                tx = MathHelper.floor_double(posX) + rand.nextInt(20) - 10;
                ty = MathHelper.floor_double(posY) + rand.nextInt(6) - 3;
                tz = MathHelper.floor_double(posZ) + rand.nextInt(20) - 10;
                if (worldObj.blockExists(tx, ty, tz) && light(tx, ty, tz) < 5) return true;
            }
            return false;
        }

        private int light(double x, double y, double z) {
            return worldObj
                .getBlockLightValue(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
        }

        public boolean continueExecuting() {
            return getAttackTarget() == null && !getNavigator().noPath();
        }

        public void startExecuting() {
            getNavigator().tryMoveToXYZ(tx + .5, ty, tz + .5, 1);
        }
    }
}
