/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Locale;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.warpedtoad.WarpedToadRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.AmphibiousPathNavigator;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernGroundMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

public class EntityWarpedToad extends EntityTameable implements IModernBabyGrowthAnimal, IModernKnockbackEntity {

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

    // Vanilla tameable uses16/17; age12. All states below are server-authoritative.
    private static final int LENGTH = 20, OUT = 21, COMMAND = 22, JUMP = 23;
    public float blinkProgress, prevBlinkProgress, attackProgress, prevAttackProgress, sitProgress, prevSitProgress,
        swimProgress, prevSwimProgress, jumpProgress, prevJumpProgress, reboundProgress, prevReboundProgress;
    private final AmphibiousPathNavigator amphibious;
    private int swimTimer = -100;
    private boolean leaping;
    private EntityLivingBase tongueVictim;
    private EntityItem activeFood;

    public EntityWarpedToad(World world) {
        super(world);
        setSize(.9F, 1.4F);
        stepHeight = 1;
        isImmuneToFire = true;
        amphibious = new AmphibiousPathNavigator(this, world);
        ((AccessorEntityLiving) this).mobrewind$setNavigator(amphibious);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(new MoveHelper());
        tasks.addTask(0, new SitGoal());
        tasks.addTask(1, new TongueGoal());
        tasks.addTask(2, new FollowGoal());
        tasks.addTask(3, new WaterGoal(false));
        tasks.addTask(3, new WaterGoal(true));
        tasks.addTask(3, new EntityAIMate(this, .8) {

            @Override
            public boolean shouldExecute() {
                return !isSitting() && getAttackTarget() == null && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return !isSitting() && getAttackTarget() == null && super.continueExecuting();
            }
        });
        tasks.addTask(4, new TemptGoal());
        tasks.addTask(5, new SwimGoal());
        tasks.addTask(6, new LeapGoal());
        tasks.addTask(7, new ModernRandomStrollGoal(this, 1, 60, 5, 4) {

            @Override
            public boolean shouldExecute() {
                return free() && !shouldSwim() && !leaping && !shouldEnterWater() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && !shouldSwim() && !leaping && super.continueExecuting();
            }
        });
        tasks.addTask(10, new EntityAIWatchClosest(this, EntityPlayer.class, 10));
        tasks.addTask(11, new EntityAILookIdle(this));
        targetTasks.addTask(1, new FoodGoal());
        targetTasks.addTask(2, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(4, new PreyGoal());
        targetTasks.addTask(5, new EntityAIHurtByTarget(this, false));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(LENGTH, 1F);
        dataWatcher.addObject(OUT, (byte) 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(JUMP, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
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
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void jump() {
        motionY = .5;
        isAirBorne = true;
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        setSize(.9F, 1.4F);
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public float getEyeHeight() {
        return height * .85F;
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    public boolean handleLavaMovement() {
        return worldObj.isMaterialInBB(boundingBox.contract(.001, .001, .001), Material.lava);
    }

    public boolean shouldSwim() {
        return isInWater() || handleLavaMovement();
    }

    public boolean shouldEnterWater() {
        return swimTimer < -200 && !isSitting() && getCommand() != 1;
    }

    public boolean shouldLeaveWater() {
        return swimTimer > 600 && !isSitting() && getCommand() != 1;
    }

    int swimTimerForQa() {
        return swimTimer;
    }

    void setSwimTimerForQa(int ticks) {
        swimTimer = ticks;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
    }

    public float getTongueLength() {
        return dataWatcher.getWatchableObjectFloat(LENGTH);
    }

    public void setTongueLength(float length) {
        dataWatcher.updateObject(LENGTH, Float.isFinite(length) ? MathHelper.clamp_float(length, 1, 10) : 1F);
    }

    public boolean isTongueOut() {
        return dataWatcher.getWatchableObjectByte(OUT) != 0;
    }

    private void setTongueOut(boolean out) {
        dataWatcher.updateObject(OUT, (byte) (out ? 1 : 0));
    }

    public boolean isBlinking() {
        return blinkProgress > 1 || blinkProgress < -1 || attackProgress > 1;
    }

    public boolean isBased() {
        String n = MobNameVariants.strip(getCommandSenderName());
        return n != null && n.toLowerCase(Locale.ROOT)
            .contains("pepe");
    }

    public boolean isOwner(EntityLivingBase e) {
        return e != null && isTamed()
            && e.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    @Override
    public boolean func_152114_e(EntityLivingBase e) {
        return isOwner(e);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase e) {
        if (isTamed() && (isOwner(e) || e instanceof EntityTameable && ((EntityTameable) e).isTamed()
            && !func_152113_b().isEmpty()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b()))) return true;
        return super.isOnSameTeam(e);
    }

    public boolean allied(Entity e) {
        return e == this || e instanceof EntityLivingBase && isOnSameTeam((EntityLivingBase) e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !allied(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !allied(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) return false;
        setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 3;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && WarpedToadRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityWarpedToad && other != this
            && isTamed()
            && ((EntityWarpedToad) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    @Override
    public EntityWarpedToad createChild(EntityAgeable mate) {
        return new EntityWarpedToad(worldObj);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == ModItems.WARPED_TOAD_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (!isTamed() && WarpedToadRegistry.isTamingFood(held)) {
            if (!worldObj.isRemote) {
                consume(p, held);
                boolean success = rand.nextInt(3) == 0;
                if (success) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setAttackTarget(null);
                }
                worldObj.setEntityState(this, (byte) (success ? 7 : 6));
            }
            return true;
        }
        if (isTamed() && WarpedToadRegistry.isFood(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                consume(p, held);
                heal(5);
            }
            return true;
        }
        if (super.interact(p)) return true;
        if (!isOwner(p) || WarpedToadRegistry.isFood(held)) return false;
        if (!worldObj.isRemote) {
            setCommand((getCommand() + 1) % 3);
            setSitting(getCommand() == 2);
            getNavigator().clearPathEntity();
            p.addChatMessage(
                new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        }
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("ToadSitting", isSitting());
        tag.setInteger("Command", getCommand());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("Command"));
        setSitting(tag.getBoolean("ToadSitting"));
        abortTongue();
        swimTimer = -100;
        leaping = false;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 5;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return (MobConfig.warpedToadSpawnRolls <= 1 || rand.nextInt(MobConfig.warpedToadSpawnRolls) == 0)
            && (worldObj.getBlock(x, y - 1, z)
                .isOpaqueCube()
                || worldObj.getBlock(x, y - 1, z)
                    .getMaterial() == Material.lava)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:warped_toad_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:warped_toad_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        Item item = rand.nextBoolean() ? Items.nether_wart : WarpedToadRegistry.getShroomlight();
        int count = rand.nextInt(2) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (item != null && count > 0) dropItem(item, count);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.WARPED_TOAD_SPAWN_EGG);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            swimTimer = shouldSwim() ? Math.max(0, swimTimer) + 1 : Math.min(0, swimTimer) - 1;
            dataWatcher.updateObject(JUMP, (byte) (onGround ? 0 : 1));
            if (onGround) leaping = false;
        }
        updatePoseAndTongue();
        if (ticksExisted <= 1200 && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " yaw="
                + rotationYaw
                + " wet="
                + shouldSwim()
                + " timer="
                + swimTimer
                + " attack="
                + attackProgress);
    }

    void updatePoseAndTongue() {
        prevBlinkProgress = blinkProgress;
        prevAttackProgress = attackProgress;
        prevSitProgress = sitProgress;
        prevSwimProgress = swimProgress;
        prevJumpProgress = jumpProgress;
        prevReboundProgress = reboundProgress;
        blinkProgress = MathHelper.clamp_float(blinkProgress + (ticksExisted % 50 > 42 ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        swimProgress = MathHelper.clamp_float(swimProgress + (shouldSwim() ? 1 : -1), 0, 5);
        if (dataWatcher.getWatchableObjectByte(JUMP) != 0 && !isInWater()) {
            if (jumpProgress < 5) {
                jumpProgress += .5F;
                reboundProgress = Math.max(0, reboundProgress - 1);
            }
            if (jumpProgress >= 5) reboundProgress = Math.min(5, reboundProgress + .5F);
        } else {
            jumpProgress = Math.max(0, jumpProgress - 1);
            reboundProgress = Math.max(0, reboundProgress - 1);
        }
        if (isTongueOut() && attackProgress < 5) attackProgress++;
        if (!worldObj.isRemote && attackProgress > 0) {
            EntityLivingBase t = tongueVictim;
            if (t == null || t != getAttackTarget()
                || !t.isEntityAlive()
                || allied(t)
                || isSitting()
                || getDistanceSqToEntity(t) > 100
                || !canEntityBeSeen(t)) {
                abortTongue();
                return;
            }
            if (isTongueOut()) {
                double dx = t.posX - posX, dz = t.posZ - posZ;
                float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
                rotationYaw += MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw);
                rotationPitch = (float) -Math.toDegrees(
                    Math.atan2(t.posY + t.getEyeHeight() - posY - getEyeHeight(), Math.sqrt(dx * dx + dz * dz)));
            } else {
                rotationPitch = 0;
                if (t instanceof EntityCrimsonMosquito) ((EntityCrimsonMosquito) t).setShrinking(true);
                double radius = attackProgress * .144 * getTongueLength(), yaw = Math.toRadians(rotationYaw);
                double dx = posX - radius * Math.sin(yaw) - t.posX, dy = posY + getEyeHeight() - t.height - t.posY,
                    dz = posZ + radius * Math.cos(yaw) - t.posZ;
                // Source omits posY, producing world-height-sized downward velocities. Keep the correct endpoint,
                // constrain a single pull to the active tongue reach, and let normal collision resolve it.
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz), factor = length > 10 ? 10 / length : 1;
                t.motionX = dx * factor;
                t.motionY = dy * factor;
                t.motionZ = dz * factor;
                t.velocityChanged = true;
                if (attackProgress == .5F) {
                    float before = t.getHealth() + t.getAbsorptionAmount();
                    float damage = t instanceof EntityCrimsonMosquito ? Float.MAX_VALUE
                        : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
                    boolean accepted = t.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
                        && t.getHealth() + t.getAbsorptionAmount() < before;
                    trace("TONGUE_HIT", "target=" + t.getEntityId() + " accepted=" + accepted + " damage=" + damage);
                }
            }
            renderYawOffset = rotationYawHead = rotationYaw;
        }
        if (!worldObj.isRemote && attackProgress == 5 && isTongueOut()) {
            setTongueOut(false);
            attackProgress = 4;
        }
        if (attackProgress > 0 && !isTongueOut()) attackProgress -= .5F;
        if (!worldObj.isRemote && attackProgress == 0) releaseVictim();
    }

    public boolean beginTongue(EntityLivingBase t) {
        if (worldObj.isRemote || t == null
            || !t.isEntityAlive()
            || allied(t)
            || isSitting()
            || getDistanceSqToEntity(t) >= 64
            || !canEntityBeSeen(t)
            || attackProgress != 0
            || isTongueOut()) return false;
        setAttackTarget(t);
        tongueVictim = t;
        setTongueLength((float) getDistanceToEntity(t) + 2);
        setTongueOut(true);
        trace("TONGUE_START", "target=" + t.getEntityId() + " length=" + getTongueLength());
        return true;
    }

    private void releaseVictim() {
        if (tongueVictim instanceof EntityCrimsonMosquito) ((EntityCrimsonMosquito) tongueVictim).setShrinking(false);
        tongueVictim = null;
    }

    private void abortTongue() {
        setTongueOut(false);
        releaseVictim();
        attackProgress = prevAttackProgress = 0;
        rotationPitch = 0;
    }

    @Override
    public void setDead() {
        releaseVictim();
        super.setDead();
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        if (attackProgress > 0 || jumpProgress > 0 || shouldSwim()) {
            renderYawOffset = rotationYaw;
            rotationYawHead = rotationYaw;
            return limb;
        }
        return super.func_110146_f(yaw, limb);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isSitting()) {
            getNavigator().clearPathEntity();
            strafe = forward = 0;
        }
        if (!isSitting() && shouldSwim()) {
            if (!worldObj.isRemote) moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            if (getAttackTarget() == null) motionY -= .005;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private boolean free() {
        return !isSitting() && !isInLove() && getAttackTarget() == null && activeFood == null && ridingEntity == null;
    }

    private void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("ToadTrace"))
            MobRewind.LOG.info("[ToadTrace17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    private final class MoveHelper extends EntityMoveHelper {

        private final ModernGroundMoveHelper ground = new ModernGroundMoveHelper(EntityWarpedToad.this);
        private double x, y, z, speed;
        private boolean moving;

        MoveHelper() {
            super(EntityWarpedToad.this);
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = speed > 0;
        }

        @Override
        public boolean isUpdating() {
            return moving;
        }

        @Override
        public double getSpeed() {
            return speed;
        }

        @Override
        public void onUpdateMoveHelper() {
            setMoveForward(0);
            moveStrafing = 0;
            setAIMoveSpeed(0);
            boolean wet = shouldSwim();
            if (wet) motionY += .005;
            if (isSitting() || leaping) {
                moving = false;
                return;
            }
            if (!moving) return;
            moving = false;
            if (!wet) {
                ground.setMoveTo(x, y, z, speed);
                ground.onUpdateMoveHelper();
                return;
            }
            double dx = x - posX, dy = y - posY, dz = z - posZ, r = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (r < .25) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            if (dx * dx + dz * dz > .001)
                rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - rotationYaw), -3, 3);
            renderYawOffset = rotationYawHead = rotationYaw;
            float movement = (float) (speed
                * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()
                * 1.2
                * .4);
            setAIMoveSpeed(movement);
            setMoveForward(movement);
            motionY += movement * dy / r * .6;
            // Bounded breach assist, only against a higher dry path node, never repeated additive impulses.
            if (isCollidedHorizontally && dy > 0
                && !amphibious
                    .isFluid(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
                motionY = Math.max(motionY, .3);
        }
    }

    private final class SitGoal extends EntityAIBase {

        SitGoal() {
            setMutexBits(7);
        }

        public boolean shouldExecute() {
            return isSitting();
        }

        public void startExecuting() {
            getNavigator().clearPathEntity();
            abortTongue();
        }

        public void updateTask() {
            getNavigator().clearPathEntity();
        }
    }

    private final class TongueGoal extends EntityAIBase {

        int cooldown;

        TongueGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = getAttackTarget();
            return t != null && t.isEntityAlive()
                && !allied(t)
                && !isSitting()
                && !isInLove()
                && riddenByEntity == null;
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void resetTask() {
            cooldown = 40;
            getNavigator().clearPathEntity();
            abortTongue();
        }

        public void updateTask() {
            if (cooldown > 0) cooldown--;
            if ((ticksExisted & 1) == 0) return;
            EntityLivingBase t = getAttackTarget();
            if (t == null) return;
            if (cooldown == 0 && beginTongue(t)) cooldown = 20;
            getNavigator().tryMoveToEntityLiving(t, 1.4);
        }
    }

    private final class FollowGoal extends EntityAIBase {

        EntityLivingBase owner;
        int recalc;

        FollowGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            owner = getOwner();
            return owner != null && getCommand() == 1 && free() && getDistanceSqToEntity(owner) >= 16;
        }

        public boolean continueExecuting() {
            return owner != null && owner.isEntityAlive()
                && getCommand() == 1
                && free()
                && getDistanceSqToEntity(owner) > 4;
        }

        public void startExecuting() {
            recalc = 0;
        }

        public void resetTask() {
            owner = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(owner, 10, getVerticalFaceSpeed());
            if (--recalc > 0) return;
            recalc = 20;
            if (getLeashed() || ridingEntity != null) return;
            if (getDistanceSqToEntity(owner) < 144) {
                getNavigator().tryMoveToEntityLiving(owner, 1.3);
                return;
            }
            for (int tries = 0; tries < 10; tries++) {
                int x = MathHelper.floor_double(owner.posX) + rand.nextInt(7) - 3,
                    y = MathHelper.floor_double(owner.posY) + rand.nextInt(3) - 1,
                    z = MathHelper.floor_double(owner.posZ) + rand.nextInt(7) - 3;
                if (Math.abs(x - owner.posX) < 2 && Math.abs(z - owner.posZ) < 2) continue;
                if (!World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z) || worldObj.getBlock(x, y - 1, z)
                    .isLeaves(worldObj, x, y - 1, z) || !amphibious.clearWater(x, y, z) || amphibious.isFluid(x, y, z))
                    continue;
                AxisAlignedBB box = boundingBox.getOffsetBoundingBox(x + .5 - posX, y - posY, z + .5 - posZ);
                if (!worldObj.checkNoEntityCollision(box)) continue;
                setPositionAndUpdate(x + .5, y, z + .5);
                getNavigator().clearPathEntity();
                return;
            }
        }
    }

    private final class TemptGoal extends EntityAIBase {

        EntityPlayer player;
        int cooldown;

        TemptGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!free() || leaping) return false;
            player = worldObj.getClosestPlayerToEntity(EntityWarpedToad.this, 10);
            return player != null && WarpedToadRegistry.isFood(player.getHeldItem());
        }

        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && free()
                && !leaping
                && getDistanceSqToEntity(player) < 100
                && WarpedToadRegistry.isFood(player.getHeldItem());
        }

        public void resetTask() {
            player = null;
            cooldown = 34;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(player) < 6.25) getNavigator().clearPathEntity();
            else getNavigator().tryMoveToEntityLiving(player, 1);
        }
    }

    private final class FoodGoal extends EntityAIBase {

        EntityItem food;
        int repath;

        FoodGoal() {
            setMutexBits(3);
        }

        private boolean allowed() {
            return !isSitting() && !isInLove() && getAttackTarget() == null && ridingEntity == null && !leaping;
        }

        public boolean shouldExecute() {
            if (!allowed() || worldObj.getTotalWorldTime() % 10 != 0 && rand.nextInt(10) != 0) return false;
            food = null;
            double best = Double.MAX_VALUE;
            for (Object o : worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(posX - 8.5, posY - 8.5, posZ - 8.5, posX + 9.5, posY + 9.5, posZ + 9.5))) {
                EntityItem e = (EntityItem) o;
                double d = getDistanceSqToEntity(e);
                if (!e.isDead && e.ticksExisted > 0 && WarpedToadRegistry.isFood(e.getEntityItem()) && d < best) {
                    food = e;
                    best = d;
                }
            }
            return food != null;
        }

        public void startExecuting() {
            activeFood = food;
            repath = 0;
        }

        public boolean continueExecuting() {
            return allowed() && food != null
                && !food.isDead
                && WarpedToadRegistry.isFood(food.getEntityItem())
                && getDistanceSqToEntity(food) < 324;
        }

        public void resetTask() {
            food = activeFood = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            if ((ticksExisted & 1) == 0) return;
            if (--repath <= 0) {
                getNavigator().tryMoveToXYZ(food.posX, food.posY, food.posZ, 1);
                repath = 30 + rand.nextInt(40);
            }
            if (getDistanceSqToEntity(food) < 2 && canEntityBeSeen(food)) {
                heal(5);
                ItemStack s = food.getEntityItem();
                if (--s.stackSize <= 0) food.setDead();
                else food.setEntityItemStack(s);
                resetTask();
            }
        }
    }

    private final class PreyGoal extends EntityAIBase {

        EntityLivingBase prey;

        PreyGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!free() || rand.nextInt(50) != 0) return false;
            prey = null;
            double best = 1024;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(32, 32, 32))) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = getDistanceSqToEntity(e);
                if (e.isEntityAlive() && !allied(e) && WarpedToadRegistry.isPrey(e) && d < best) {
                    prey = e;
                    best = d;
                }
            }
            return prey != null && (getDistanceSqToEntity(prey) < 64 && canEntityBeSeen(prey)
                || getNavigator().getPathToEntityLiving(prey) != null);
        }

        public boolean continueExecuting() {
            return prey != null && prey.isEntityAlive()
                && !allied(prey)
                && !isSitting()
                && !isInLove()
                && getDistanceSqToEntity(prey) < 1024;
        }

        public void startExecuting() {
            setAttackTarget(prey);
        }

        public void resetTask() {
            if (getAttackTarget() == prey) setAttackTarget(null);
            prey = null;
        }
    }

    private final class SwimGoal extends EntityAIBase {

        Vec3 point;

        SwimGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!free() || leaping || !shouldSwim() && !shouldEnterWater() || rand.nextInt(7) != 0) return false;
            point = null;
            int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY),
                bz = MathHelper.floor_double(posZ);
            if (rand.nextFloat() < .3) {
                int y = by;
                while (y < 253 && amphibious.isFluid(bx, y, bz)) y++;
                if (y > by && worldObj.isAirBlock(bx, y, bz)
                    && worldObj.isAirBlock(bx, y + 1, bz)
                    && amphibious.clearWater(bx, y - 1, bz)) point = Vec3.createVectorHelper(bx + .5, y - 1, bz + .5);
            }
            for (int i = 0; point == null && i < 15; i++) {
                int x = bx + rand.nextInt(21) - 10, y = by + rand.nextInt(15) - 7, z = bz + rand.nextInt(21) - 10;
                if (amphibious.isFluid(x, y, z) && amphibious.clearWater(x, y, z))
                    point = Vec3.createVectorHelper(x + .5, y, z + .5);
            }
            return point != null;
        }

        public void startExecuting() {
            getNavigator().tryMoveToXYZ(point.xCoord, point.yCoord, point.zCoord, 1);
        }

        public boolean continueExecuting() {
            return free() && !getNavigator().noPath();
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
        }
    }

    private final class LeapGoal extends EntityAIBase {

        Vec3 point;

        LeapGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!free() || shouldSwim() || !onGround || !getNavigator().noPath() || rand.nextInt(50) != 0) return false;
            point = RandomPositionGenerator.findRandomTarget(EntityWarpedToad.this, 7, 7);
            return point != null && getDistanceSq(point.xCoord, point.yCoord, point.zCoord) < 49
                && worldObj.rayTraceBlocks(Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ), point) == null;
        }

        public void startExecuting() {
            double dx = point.xCoord - posX, dz = point.zCoord - posZ, r = Math.sqrt(dx * dx + dz * dz);
            if (r < .01) return;
            motionX = motionX * .8 + dx / r * .9;
            motionZ = motionZ * .8 + dz / r * .9;
            motionY = .6;
            rotationYaw += (float) MathHelper
                .wrapAngleTo180_double(Math.toDegrees(Math.atan2(dz, dx)) - 90 - rotationYaw);
            renderYawOffset = rotationYawHead = rotationYaw;
            leaping = true;
            onGround = false;
            isAirBorne = true;
            getNavigator().clearPathEntity();
        }

        public boolean continueExecuting() {
            return leaping && !onGround && !shouldSwim();
        }
    }

    private final class WaterGoal extends EntityAIBase {

        final boolean leave;
        Vec3 point;
        int repath;

        WaterGoal(boolean leave) {
            this.leave = leave;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!free() || leaping
                || (leave ? !isInWater() || !shouldLeaveWater() : !onGround || isInWater() || !shouldEnterWater())
                || rand.nextInt(30) != 0) return false;
            point = null;
            int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY),
                bz = MathHelper.floor_double(posZ);
            if (!leave) {
                for (int i = 0; i < 15; i++) {
                    int x = bx + rand.nextInt(8) - 4, z = bz + rand.nextInt(8) - 4, y = by + 3;
                    while (y > 1 && worldObj.isAirBlock(x, y, z)) y--;
                    if (worldObj.getBlock(x, y, z)
                        .getMaterial() == Material.water && amphibious.clearWater(x, y, z))
                        point = Vec3.createVectorHelper(x + .5, y, z + .5);
                }
            } else {
                for (int i = 0; i < 8 && point == null; i++) {
                    Vec3 candidate = RandomPositionGenerator.findRandomTarget(EntityWarpedToad.this, 23, 7);
                    if (candidate == null) continue;
                    int x = MathHelper.floor_double(candidate.xCoord), y = MathHelper.floor_double(candidate.yCoord),
                        z = MathHelper.floor_double(candidate.zCoord);
                    boolean dry = true;
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                        for (int dy = 0; dy < 2; dy++) if (worldObj.getBlock(x + dx, y + dy, z + dz)
                            .getMaterial() == Material.water) dry = false;
                    if (dry && World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
                        && amphibious.clearWater(x, y, z)) point = Vec3.createVectorHelper(x + .5, y, z + .5);
                }
            }
            return point != null;
        }

        public void startExecuting() {
            repath = 0;
        }

        public boolean continueExecuting() {
            return free() && (leave ? isInWater() : !isInWater())
                && point != null
                && getDistanceSq(point.xCoord, point.yCoord, point.zCoord) > .25;
        }

        public void updateTask() {
            if (--repath <= 0) {
                getNavigator().tryMoveToXYZ(point.xCoord, point.yCoord, point.zCoord, 1);
                repath = 10;
            }
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
            point = null;
        }
    }
}
