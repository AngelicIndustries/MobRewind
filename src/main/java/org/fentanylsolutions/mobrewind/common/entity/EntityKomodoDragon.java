/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Locale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.StatList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.komodo.KomodoRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Ground movement keeps vanilla's single body-yaw owner; wrestling and riding supply explicit intent. */
public class EntityKomodoDragon extends EntityTameable implements IModernBabyGrowthAnimal {

    private static final int COMMAND = 20, FLAGS = 21, ANGLE = 22;
    public float prevJostleAngle, prevJostleProgress, jostleProgress, prevSitProgress, sitProgress;
    public int slaughterCooldown, timeUntilSpit = 24000 + rand.nextInt(12000), jostleCooldown = 100 + rand.nextInt(40),
        jostleTimer;
    private int riderAttackCooldown;
    private float nextJostleAngle;
    private EntityKomodoDragon jostlingPartner;
    private EntityItem activeFood;
    private boolean jostleDirection, forceJostle;
    private final JostleMoveHelper jostleMove;

    public EntityKomodoDragon(World world) {
        super(world);
        setSize(1.9F, .9F);
        stepHeight = .6F;
        jostleMove = new JostleMoveHelper();
        ((org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving) this)
            .mobrewind$setMoveHelper(jostleMove);
        tasks.addTask(0, new RiderGoal());
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new SitGoal());
        tasks.addTask(2, new MeleeGoal());
        tasks.addTask(3, new FollowGoal());
        tasks.addTask(4, new JostleGoal());
        tasks.addTask(5, new TemptGoal());
        tasks.addTask(5, new FleeAdultGoal());
        tasks.addTask(6, new BreedGoal());
        tasks.addTask(6, new ModernRandomStrollGoal(this, 1, 50, 10, 7) {

            @Override
            public boolean shouldExecute() {
                return freeToWander() && jostlingPartner == null && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return freeToWander() && jostlingPartner == null && super.continueExecuting();
            }
        });
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(3, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(4, new FoodGoal());
        targetTasks.addTask(6, new HuntGoal(0, 50));
        targetTasks.addTask(7, new HuntGoal(1, 150));
        targetTasks.addTask(8, new HuntGoal(2, 180));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(ANGLE, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.23);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int value) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(value, 0, 2));
        setSitting(value == 2 && riddenByEntity == null);
    }

    public boolean isSaddled() {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & 1) != 0;
    }

    public void setSaddled(boolean value) {
        flag(1, value);
    }

    public boolean isJostling() {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & 2) != 0;
    }

    public void setJostling(boolean value) {
        flag(2, value);
        setScaleForAge(isChild());
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | bit : flags & ~bit));
    }

    public float getJostleAngle() {
        return dataWatcher.getWatchableObjectFloat(ANGLE);
    }

    public void setJostleAngle(float value) {
        dataWatcher.updateObject(ANGLE, MathHelper.clamp_float(value, -10, 10));
    }

    public EntityKomodoDragon getJostlingPartner() {
        return jostlingPartner;
    }

    public boolean isMaid() {
        String n = MobNameVariants.strip(getCommandSenderName());
        return n != null && (n.toLowerCase(Locale.ROOT)
            .contains("maid")
            || n.toLowerCase(Locale.ROOT)
                .contains("coda"));
    }

    @Override
    public void setScaleForAge(boolean child) {
        boolean standing = !child && isJostling();
        double oldX = posX, oldY = posY, oldZ = posZ;
        setSize(standing ? 1.35F : 1.9F, standing ? 1.85F : .9F);
        super.setScaleForAge(child);
        // Entity.setSize anchors minX/minZ and moves growing bodies diagonally; modern resizing is centered.
        setPosition(oldX, oldY, oldZ);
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

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !isOnSameTeam(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || (!isChild() || slaughterCooldown > 0) && riddenByEntity == null && !isOnSameTeam(target))
            super.setAttackTarget(target);
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.poison.id && super.isPotionApplicable(effect);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) return false;
        setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(attacker instanceof EntityArrow)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 3;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || !(target instanceof EntityLivingBase)
            || !target.isEntityAlive()
            || isOnSameTeam((EntityLivingBase) target)
            || !canEntityBeSeen(target)) return false;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        EntityLivingBase living = (EntityLivingBase) target;
        float before = living.getHealth() + living.getAbsorptionAmount();
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
            && living.getHealth() + living.getAbsorptionAmount() < before;
        if (hit) {
            int seconds = worldObj.difficultySetting.getDifficultyId() == 3 ? 20
                : worldObj.difficultySetting.getDifficultyId() == 2 ? 10 : 5;
            ((EntityLivingBase) target).addPotionEffect(new PotionEffect(Potion.poison.id, 20 * seconds, 0));
            setLastAttacker(target);
        }
        trace("BITE", "accepted=" + hit + " target=" + target.getEntityId());
        return hit;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && KomodoRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityKomodoDragon createChild(EntityAgeable mate) {
        return new EntityKomodoDragon(worldObj);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityKomodoDragon && other != this
            && isTamed()
            && ((EntityKomodoDragon) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    private static void consume(EntityPlayer player, ItemStack stack, int amount) {
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize -= amount;
            if (stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == ModItems.KOMODO_DRAGON_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, player, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (held != null && KomodoRegistry.isTamingFood(held)) {
            if (!isTamed()) {
                if (!worldObj.isRemote) {
                    int count = held.stackSize;
                    boolean tame = count > 58 + rand.nextInt(16);
                    consume(player, held, count);
                    if (tame) {
                        setTamed(true);
                        func_152115_b(
                            player.getUniqueID()
                                .toString());
                        setAttackTarget(null);
                        getNavigator().clearPathEntity();
                    }
                    worldObj.setEntityState(this, (byte) (tame ? 7 : 6));
                    trace("TAME", "count=" + count + " accepted=" + tame);
                }
                return true;
            }
            if (getHealth() < getMaxHealth()) {
                if (!worldObj.isRemote) {
                    consume(player, held, 1);
                    heal(10);
                }
                return true;
            }
        }
        if (super.interact(player)) return true;
        if (!isOwner(player)) return false;
        if (worldObj.isRemote) return true;
        if (held != null && held.getItem() == Items.saddle && !isSaddled()) {
            consume(player, held, 1);
            setSaddled(true);
            return true;
        }
        if (held != null && held.getItem() == Items.shears && isSaddled()) {
            setSaddled(false);
            dropItem(Items.saddle, 1);
            return true;
        }
        if (!player.isSneaking() && !isChild() && isSaddled() && riddenByEntity == null) {
            player.mountEntity(this);
            endJostle(false);
            setSitting(false);
            setAttackTarget(null);
            getNavigator().clearPathEntity();
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        getNavigator().clearPathEntity();
        player.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        prevJostleAngle = getJostleAngle();
        if (!worldObj.isRemote) setSitting(getCommand() == 2 && riddenByEntity == null);
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevJostleProgress = jostleProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        jostleProgress = MathHelper.clamp_float(jostleProgress + (isJostling() ? 1 : -1), 0, 5);
        setScaleForAge(isChild());
        if (!worldObj.isRemote) {
            if (slaughterCooldown > 0) --slaughterCooldown;
            if (jostleCooldown > 0) --jostleCooldown;
            if (riderAttackCooldown > 0) --riderAttackCooldown;
            if (isEntityAlive() && !isChild() && --timeUntilSpit <= 0) {
                dropItem(ModItems.KOMODO_SPIT, 1);
                timeUntilSpit = 24000 + rand.nextInt(12000);
                trace("SPIT", "next=" + timeUntilSpit);
            }
            setJostleAngle(getJostleAngle() + Math.signum(nextJostleAngle - getJostleAngle()));
            if (riddenByEntity instanceof EntityPlayer) {
                EntityLivingBase prey = ((EntityPlayer) riddenByEntity).getLastAttacker();
                if (prey != null && prey != this
                    && prey.isEntityAlive()
                    && !isOnSameTeam(prey)
                    && getDistanceToEntity(prey) < width + 3
                    && riderAttackCooldown == 0) {
                    attackEntityAsMob(prey);
                    riderAttackCooldown = 20;
                }
            }
            if (jostlingPartner != null
                && (!jostlingPartner.isEntityAlive() || !canJostleNow() || !jostlingPartner.canJostleNow()))
                endJostle(false);
        }
        if (ticksExisted <= 1200 && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " jostle="
                + isJostling()
                + " partner="
                + (jostlingPartner == null ? -1 : jostlingPartner.getEntityId())
                + " timer="
                + jostleTimer
                + " angle="
                + getJostleAngle()
                + " love="
                + isInLove()
                + " size="
                + width
                + ","
                + height);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (riddenByEntity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) riddenByEntity;
            rotationYaw = player.rotationYaw;
            rotationPitch = player.rotationPitch * .25F;
            renderYawOffset = rotationYawHead = rotationYaw;
            stepHeight = 1;
            strafe = player.moveForward != 0 ? player.moveStrafing * .25F : 0;
            forward = player.moveForward * .5F * (player.moveForward < 0 ? .5F : 1);
            if (!worldObj.isRemote) {
                getNavigator().clearPathEntity();
                setAttackTarget(null);
                setAIMoveSpeed(
                    (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue() * 2);
                super.moveEntityWithHeading(strafe, forward);
            } else {
                motionX = motionY = motionZ = 0;
                updateRemoteGait();
            }
            return;
        }
        stepHeight = .6F;
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateRemoteGait();
            return;
        }
        if (isInWater()) {
            double oldY = posY;
            moveFlying(strafe, forward, .02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .98;
            motionY *= .8;
            motionZ *= .98;
            motionY -= .02;
            if (isCollidedHorizontally && isOffsetPositionInLiquid(motionX, motionY + .6 - posY + oldY, motionZ))
                motionY = .3;
            updateRemoteGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateRemoteGait() {
        prevLimbSwingAmount = limbSwingAmount;
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        float gait = Math.min(1, MathHelper.sqrt_double(dx * dx + dz * dz) * 4);
        limbSwingAmount += (gait - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public double getMountedYOffset() {
        return height - .2 + .12 * Math.cos(limbSwing * .7) * .7 * Math.min(.25, limbSwingAmount);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (isSaddled() && !worldObj.isRemote) dropItem(Items.saddle, 1);
        setSaddled(false);
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote) endJostle(false);
        super.setDead();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:komodo_dragon_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:komodo_dragon_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.KOMODO_DRAGON_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.komodoDragonSpawnRolls <= 1 || rand.nextInt(MobConfig.komodoDragonSpawnRolls) == 0)
            && KomodoRegistry.isSpawnSubstrate(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SpitTime", timeUntilSpit);
        tag.setInteger("KomodoCommand", getCommand());
        tag.setInteger("JostlingCooldown", jostleCooldown);
        tag.setBoolean("Saddle", isSaddled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("SpitTime")) timeUntilSpit = Math.max(0, tag.getInteger("SpitTime"));
        setCommand(tag.getInteger("KomodoCommand"));
        jostleCooldown = Math.max(0, tag.getInteger("JostlingCooldown"));
        setSaddled(tag.getBoolean("Saddle"));
        endJostle(false);
        setScaleForAge(isChild());
    }

    private boolean freeToWander() {
        return !isSitting() && riddenByEntity == null && !isInLove() && getAttackTarget() == null && activeFood == null;
    }

    private boolean canJostleNow() {
        return isEntityAlive() && !isChild()
            && freeToWander()
            && ridingEntity == null
            && getCommand() != 1
            && jostleCooldown == 0;
    }

    private boolean canHunt() {
        return !isChild() && freeToWander() && jostlingPartner == null;
    }

    private boolean freshSight(Entity entity) {
        return canEntityBeSeen(entity);
    }

    void forceJostleWith(EntityKomodoDragon other) {
        if (other == this || other == null || !canJostleNow() || !other.canJostleNow()) return;
        jostlingPartner = other;
        other.jostlingPartner = this;
        forceJostle = other.forceJostle = true;
    }

    private void endJostle(boolean cooldown) {
        EntityKomodoDragon other = jostlingPartner;
        jostlingPartner = null;
        jostleTimer = 0;
        nextJostleAngle = 0;
        forceJostle = false;
        setJostling(false);
        if (jostleMove != null) jostleMove.clearStrafe();
        if (cooldown) jostleCooldown = 700 + rand.nextInt(2000);
        if (other != null && other.jostlingPartner == this) {
            other.jostlingPartner = null;
            other.jostleTimer = 0;
            other.nextJostleAngle = 0;
            other.forceJostle = false;
            other.setJostling(false);
            other.jostleMove.clearStrafe();
            other.getNavigator()
                .clearPathEntity();
            if (cooldown) other.jostleCooldown = 700 + other.rand.nextInt(2000);
        }
    }

    private void pushFrom(EntityKomodoDragon other, float strength) {
        if (!onGround) return;
        double dx = posX - other.posX, dz = posZ - other.posZ, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1E-4) return;
        motionX = motionX * .5 + dx / len * strength;
        motionY = .3;
        motionZ = motionZ * .5 + dz / len * strength;
        velocityChanged = true;
    }

    private void trace(String event, String detail) {
        if (hasCustomNameTag() && getCustomNameTag().startsWith("KomodoTrace")) MobRewind.LOG.info(
            "[KomodoTrace] side={} id={} tick={} event={} {}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            event,
            detail);
    }

    private final class RiderGoal extends EntityAIBase {

        RiderGoal() {
            setMutexBits(7);
        }

        public boolean shouldExecute() {
            return riddenByEntity instanceof EntityPlayer;
        }

        public void startExecuting() {
            getNavigator().clearPathEntity();
            endJostle(false);
        }

        public void updateTask() {
            getNavigator().clearPathEntity();
            setAttackTarget(null);
        }
    }

    private final class SitGoal extends EntityAIBase {

        SitGoal() {
            setMutexBits(5);
        }

        public boolean shouldExecute() {
            return isSitting() && riddenByEntity == null && !isInWater();
        }

        public void startExecuting() {
            getNavigator().clearPathEntity();
            endJostle(false);
        }

        public void updateTask() {
            getNavigator().clearPathEntity();
            setAIMoveSpeed(0);
        }
    }

    /** 1.7's melee goal uses attackTick<=20 and attacks every tick: own modern 20-world-tick cooldown. */
    private final class MeleeGoal extends EntityAIBase {

        private int cooldown, repath;

        MeleeGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = getAttackTarget();
            return t != null && t.isEntityAlive() && !isSitting() && riddenByEntity == null && !isOnSameTeam(t);
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            EntityLivingBase t = getAttackTarget();
            if (t == null) return;
            getLookHelper().setLookPositionWithEntity(t, 30, 30);
            if (--repath <= 0) {
                getNavigator().tryMoveToEntityLiving(t, 2);
                repath = 4 + rand.nextInt(7);
            }
            if (cooldown > 0) --cooldown;
            double reach = width * 2 * width * 2 + t.width;
            if (getDistanceSq(t.posX, t.boundingBox.minY, t.posZ) <= reach && cooldown == 0 && freshSight(t)) {
                attackEntityAsMob(t);
                cooldown = 20;
            }
        }
    }

    private final class FollowGoal extends EntityAIBase {

        EntityLivingBase owner;
        int delay;

        FollowGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            owner = getOwner();
            return owner != null && getCommand() == 1 && freeToWander() && getDistanceSqToEntity(owner) >= 36;
        }

        public boolean continueExecuting() {
            return owner != null && owner.isEntityAlive()
                && getCommand() == 1
                && freeToWander()
                && getDistanceSqToEntity(owner) > 9;
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
            owner = null;
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(owner, 10, getVerticalFaceSpeed());
            if (--delay > 0) return;
            delay = 10;
            getNavigator().tryMoveToEntityLiving(owner, 1.2);
            if (getDistanceSqToEntity(owner) < 144 || getLeashed() || riddenByEntity != null) return;
            int ox = MathHelper.floor_double(owner.posX), oy = MathHelper.floor_double(owner.boundingBox.minY),
                oz = MathHelper.floor_double(owner.posZ);
            for (int i = 0; i < 10; i++) {
                int dx = rand.nextInt(7) - 3, dz = rand.nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                double px = ox + dx + .5, pz = oz + dz + .5;
                AxisAlignedBB box = boundingBox.copy()
                    .offset(px - posX, oy - posY, pz - posZ);
                if (World.doesBlockHaveSolidTopSurface(worldObj, ox + dx, oy - 1, oz + dz)
                    && worldObj.getCollidingBoundingBoxes(EntityKomodoDragon.this, box)
                        .isEmpty()
                    && !worldObj.isAnyLiquid(box)) {
                    setPosition(px, oy, pz);
                    getNavigator().clearPathEntity();
                    break;
                }
            }
        }
    }

    private final class TemptGoal extends EntityAIBase {

        EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (isTamed() || !freeToWander()) return false;
            player = worldObj.getClosestPlayerToEntity(EntityKomodoDragon.this, 10);
            return player != null && KomodoRegistry.isTamingFood(player.getHeldItem());
        }

        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && !isTamed()
                && freeToWander()
                && getDistanceSqToEntity(player) < 100
                && KomodoRegistry.isTamingFood(player.getHeldItem());
        }

        public void resetTask() {
            player = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(player) < 6.25) getNavigator().clearPathEntity();
            else getNavigator().tryMoveToEntityLiving(player, 1.1);
        }
    }

    private final class FoodGoal extends EntityAIBase {

        EntityItem food;
        int delay;

        FoodGoal() {
            setMutexBits(3);
        }

        private boolean allowed() {
            return !isSitting() && riddenByEntity == null
                && !isInLove()
                && getAttackTarget() == null
                && jostlingPartner == null;
        }

        public boolean shouldExecute() {
            if (!allowed() || rand.nextInt(10) != 0) return false;
            double best = Double.MAX_VALUE;
            food = null;
            for (Object o : worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(posX - 8.5, posY - 8.5, posZ - 8.5, posX + 9.5, posY + 9.5, posZ + 9.5))) {
                EntityItem item = (EntityItem) o;
                double d = getDistanceSqToEntity(item);
                if (!item.isDead && KomodoRegistry.isDroppedFood(item.getEntityItem())
                    && d < best
                    && freshSight(item)) {
                    best = d;
                    food = item;
                }
            }
            return food != null;
        }

        public void startExecuting() {
            activeFood = food;
            delay = 0;
        }

        public boolean continueExecuting() {
            return allowed() && food != null
                && !food.isDead
                && KomodoRegistry.isDroppedFood(food.getEntityItem())
                && getDistanceSqToEntity(food) < 400;
        }

        public void resetTask() {
            food = null;
            activeFood = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            if (--delay <= 0) {
                getNavigator().tryMoveToXYZ(food.posX, food.posY, food.posZ, 1);
                delay = 10;
            }
            // Same broad-body final-waypoint gap as wrestling; preserve source sqrt(2) item contact range.
            if (getDistanceSqToEntity(food) < 16 && worldObj
                .getCollidingBoundingBoxes(
                    EntityKomodoDragon.this,
                    boundingBox.addCoord(food.posX - posX, 0, food.posZ - posZ))
                .isEmpty()) {
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(food.posX, food.posY, food.posZ, 1);
            }
            getLookHelper().setLookPositionWithEntity(food, 30, 30);
            if (getDistanceSqToEntity(food) < 2 && freshSight(food)) {
                ItemStack stack = food.getEntityItem();
                if (--stack.stackSize <= 0) food.setDead();
                else food.setEntityItemStack(stack);
                heal(10);
                trace("FOOD", "health=" + getHealth());
                food = null;
                activeFood = null;
                getNavigator().clearPathEntity();
            }
        }
    }

    private final class HuntGoal extends EntityAIBase {

        final int kind, chance;
        EntityLivingBase prey;

        HuntGoal(int kind, int chance) {
            this.kind = kind;
            this.chance = chance;
            setMutexBits(1);
        }

        private boolean candidate(EntityLivingBase e) {
            if (e == EntityKomodoDragon.this || !e.isEntityAlive()
                || isOnSameTeam(e)
                || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) return false;
            if (kind == 0)
                return e instanceof EntityKomodoDragon && (e.isChild() || e.getHealth() <= e.getMaxHealth() * .7F);
            if (kind == 1) return e instanceof EntityPlayer;
            return KomodoRegistry.isPrey(e);
        }

        public boolean shouldExecute() {
            if (!canHunt() || rand.nextInt(chance) != 0) return false;
            double best = 256;
            prey = null;
            for (Object o : worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(16, kind == 2 ? 16 : 4, 16))) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = getDistanceSqToEntity(e);
                if (candidate(e) && d < best && (kind == 2 || freshSight(e))) {
                    best = d;
                    prey = e;
                }
            }
            return prey != null;
        }

        public void startExecuting() {
            setAttackTarget(prey);
        }

        public boolean continueExecuting() {
            return !isInLove() && !isSitting()
                && riddenByEntity == null
                && prey != null
                && getAttackTarget() == prey
                && candidate(prey)
                && getDistanceSqToEntity(prey) < 1024;
        }

        public void resetTask() {
            if (getAttackTarget() == prey) setAttackTarget(null);
            prey = null;
        }
    }

    private final class FleeAdultGoal extends EntityAIBase {

        EntityKomodoDragon adult;
        Vec3 away;

        FleeAdultGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!isChild() || !freeToWander()) return false;
            adult = null;
            double best = Double.MAX_VALUE;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityKomodoDragon.class, boundingBox.expand(32, 4, 32))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = getDistanceSqToEntity(e);
                if (!e.isChild() && e.isEntityAlive() && d < best) {
                    best = d;
                    adult = e;
                }
            }
            if (adult == null || best > 19) return false;
            away = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
                EntityKomodoDragon.this,
                32,
                7,
                Vec3.createVectorHelper(adult.posX, adult.posY, adult.posZ));
            return away != null && adult.getDistanceSq(away.xCoord, away.yCoord, away.zCoord) > best;
        }

        public void startExecuting() {
            getNavigator().tryMoveToXYZ(away.xCoord, away.yCoord, away.zCoord, 1.25);
        }

        public boolean continueExecuting() {
            return isChild() && adult != null && adult.isEntityAlive() && !getNavigator().noPath();
        }

        public void resetTask() {
            adult = null;
            getNavigator().clearPathEntity();
        }
    }

    private final class BreedGoal extends EntityAIBase {

        EntityKomodoDragon mate;
        int time;

        BreedGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!isInLove() || isSitting() || riddenByEntity != null) return false;
            mate = null;
            double best = 64;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityKomodoDragon.class, boundingBox.expand(8, 8, 8))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = getDistanceSqToEntity(e);
                if (canMateWith(e) && d < best) {
                    best = d;
                    mate = e;
                }
            }
            return true;
        }

        public boolean continueExecuting() {
            return isInLove() && !isSitting()
                && riddenByEntity == null
                && time < (mate == null ? 120 : 60)
                && (mate == null || mate.isEntityAlive() && mate.isInLove());
        }

        public void startExecuting() {
            time = 0;
        }

        public void resetTask() {
            time = 0;
            mate = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            time++;
            if (mate != null) {
                getLookHelper().setLookPositionWithEntity(mate, 10, getVerticalFaceSpeed());
                getNavigator().tryMoveToEntityLiving(mate, 1);
            } else getNavigator().clearPathEntity();
            if (time >= (mate == null ? 120 : 60) && (mate == null || getDistanceSqToEntity(mate) < 9))
                spawnBabies(mate == null ? EntityKomodoDragon.this : mate);
        }
    }

    int spawnBabies(EntityKomodoDragon mate) {
        if (worldObj.isRemote || !isInLove() || !mate.isInLove()) return 0;
        int count = 2 + rand.nextInt(2), spawned = 0;
        EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : mate.func_146083_cb();
        for (int i = 0; i < count; i++) {
            EntityKomodoDragon baby = createChild(mate);
            baby.setGrowingAge(-24000);
            baby.setLocationAndAngles(posX, posY, posZ, 0, 0);
            if (worldObj.spawnEntityInWorld(baby)) {
                spawned++;
                if (worldObj.getGameRules()
                    .getGameRuleBooleanValue("doMobLoot"))
                    worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            }
        }
        if (spawned > 0) {
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            slaughterCooldown = 200;
            worldObj.setEntityState(this, (byte) 18);
            if (breeder != null) breeder.triggerAchievement(StatList.field_151186_x);
        }
        trace("BREED", "paired=" + (mate != this) + " spawned=" + spawned);
        return spawned;
    }

    private final class JostleMoveHelper extends EntityMoveHelper {

        boolean strafe;
        float forward, side;

        JostleMoveHelper() {
            super(EntityKomodoDragon.this);
        }

        void strafe(float f, float s) {
            strafe = true;
            forward = f;
            side = s;
        }

        void clearStrafe() {
            strafe = false;
            setMoveForward(0);
            moveStrafing = 0;
        }

        @Override
        public void onUpdateMoveHelper() {
            if (strafe && jostlingPartner != null) {
                strafe = false;
                setAIMoveSpeed(
                    (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue() * .25F);
                setMoveForward(forward);
                moveStrafing = side;
            } else {
                moveStrafing = 0;
                super.onUpdateMoveHelper();
            }
        }
    }

    private final class JostleGoal extends EntityAIBase {

        float angle;

        JostleGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!canJostleNow()) return false;
            if (jostlingPartner != null) return true;
            if (!forceJostle && rand.nextInt(30) != 0) return false;
            EntityKomodoDragon nearest = null;
            double best = 256;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityKomodoDragon.class, boundingBox.expand(16, 16, 16))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = getDistanceSqToEntity(e);
                if (e != EntityKomodoDragon.this && e.canJostleNow() && e.jostlingPartner == null && d < best) {
                    nearest = e;
                    best = d;
                }
            }
            if (nearest != null) forceJostleWith(nearest);
            return jostlingPartner != null;
        }

        public boolean continueExecuting() {
            return canJostleNow() && jostlingPartner != null && jostlingPartner.canJostleNow();
        }

        public void startExecuting() {
            jostleTimer = 0;
            angle = 0;
            forceJostle = false;
            jostleDirection = rand.nextBoolean();
            if (jostlingPartner != null) jostlingPartner.jostleDirection = jostleDirection;
        }

        public void resetTask() {
            endJostle(false);
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            EntityKomodoDragon other = jostlingPartner;
            if (other == null) return;
            double dx = posX - other.posX, dz = posZ - other.posZ, d = Math.sqrt(dx * dx + dz * dz);
            // A legacy broad-body path may finish >3 blocks from its target. Close that final gap using
            // collision-checked movement intent; never teleport or steer from recoil velocity.
            if (d > 2.4 && d < 4
                && Math.abs(posY - other.posY) < .5
                && worldObj.getCollidingBoundingBoxes(EntityKomodoDragon.this, boundingBox.addCoord(-dx, 0, -dz))
                    .isEmpty()) {
                // Raise before contact: two 1.9-wide horizontal boxes cannot reach a 2.4 diagonal gap.
                setJostling(d < 3);
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(other.posX, other.posY, other.posZ, 1);
                return;
            }
            if ((ticksExisted & 1) == 0) return;
            if (d <= 2.4) {
                faceEntity(other, 30, 30);
                rotationYawHead = rotationYaw;
            }
            setJostling(d <= 2.4);
            if (d < 1.8) {
                getNavigator().clearPathEntity();
                jostleMove.strafe(-.5F, 0);
            } else if (d > 2.4) {
                setJostling(false);
                getNavigator().tryMoveToEntityLiving(other, 1);
            } else {
                getNavigator().clearPathEntity();
                angle += jostleDirection ? 1 : -1;
                if (angle >= 10) jostleDirection = false;
                if (angle <= -10) jostleDirection = true;
                jostleMove.strafe(rand.nextFloat() - .5F, jostleDirection ? -.4F : .4F);
                if (rand.nextInt(15) == 0) pushFrom(other, .1F);
                nextJostleAngle = angle;
                ++jostleTimer;
                ++other.jostleTimer;
                if (jostleTimer > 500 || Math.abs(posY - other.posY) > 2) {
                    pushFrom(other, .4F);
                    other.pushFrom(EntityKomodoDragon.this, .4F);
                    trace("JOSTLE_END", "timer=" + jostleTimer);
                    endJostle(true);
                }
            }
        }
    }
}
