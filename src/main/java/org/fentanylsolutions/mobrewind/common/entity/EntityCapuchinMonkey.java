/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.capuchin.CapuchinRegistry;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernGroundMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public class EntityCapuchinMonkey extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    public static final Animation ANIMATION_THROW = Animation.create(12), ANIMATION_HEADTILT = Animation.create(15),
        ANIMATION_SCRATCH = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_THROW, ANIMATION_SCRATCH, ANIMATION_HEADTILT };
    private static final int COMMAND = 20, VARIANT = 21, DART = 22, DART_TARGET = 23;
    public float prevSitProgress, sitProgress;
    public boolean forcedSit, attackDecision;
    private int animationTick, sittingTime, maxSitTime = 75, rideCooldown;
    private Animation animation = NO_ANIMATION;
    private EntityItem activeFood;
    private final ModernGroundMoveHelper groundMove;

    public EntityCapuchinMonkey(World world) {
        super(world);
        setSize(.65F, .75F);
        stepHeight = 2;
        groundMove = new ModernGroundMoveHelper(this);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(groundMove);
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, new SitGoal());
        tasks.addTask(3, new MeleeGoal());
        tasks.addTask(3, new RangedGoal());
        tasks.addTask(4, new TemptGoal());
        tasks.addTask(6, new EntityAIFollowOwner(this, 1, 10, 2) {

            @Override
            public boolean shouldExecute() {
                return getCommand() == 1 && free() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return getCommand() == 1 && free() && super.continueExecuting();
            }
        });
        tasks.addTask(7, new EntityAIMate(this, 1) {

            @Override
            public boolean shouldExecute() {
                return ridingEntity == null && !isSitting() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return ridingEntity == null && !isSitting() && super.continueExecuting();
            }
        });
        tasks.addTask(8, new ModernRandomStrollGoal(this, 1, 60, 10, 7) {

            @Override
            public boolean shouldExecute() {
                return free() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && super.continueExecuting();
            }
        });
        tasks.addTask(10, new EntityAIWatchClosest(this, EntityPlayer.class, 8));
        tasks.addTask(10, new EntityAILookIdle(this));
        targetTasks.addTask(1, new FoodGoal());
        targetTasks.addTask(2, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(4, new EntityAIHurtByTarget(this, true) {

            @Override
            public boolean shouldExecute() {
                return !(getAITarget() instanceof EntityCapuchinMonkey) && super.shouldExecute();
            }
        });
        targetTasks.addTask(5, new BalloonGoal());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(DART, (byte) 0);
        dataWatcher.addObject(DART_TARGET, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.4);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
        forcedSit = command == 2;
        setSitting(forcedSit);
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(variant, 0, 3));
    }

    public boolean hasDart() {
        return dataWatcher.getWatchableObjectByte(DART) != 0;
    }

    public void setDart(boolean dart) {
        dataWatcher.updateObject(DART, (byte) (dart ? 1 : 0));
        if (dart) attackDecision = true;
    }

    public void setDartTarget(Entity e) {
        dataWatcher.updateObject(DART_TARGET, e == null ? -1 : e.getEntityId());
        if (e instanceof EntityLivingBase) setAttackTarget((EntityLivingBase) e);
    }

    public Entity getDartTarget() {
        Entity e = hasDart() ? worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(DART_TARGET)) : null;
        return e != null && e.isEntityAlive() ? e : getAttackTarget();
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
        if (source == DamageSource.inWall || isEntityInvulnerable()) return false;
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 4;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && CapuchinRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityCapuchinMonkey && other != this
            && isTamed()
            && ((EntityCapuchinMonkey) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    @Override
    public EntityCapuchinMonkey createChild(EntityAgeable mate) {
        EntityCapuchinMonkey baby = new EntityCapuchinMonkey(worldObj);
        baby.setVariant(getVariant());
        return baby;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        Group group = data instanceof Group ? (Group) data : new Group(rand.nextInt(4));
        setVariant(group.variant);
        if (group.count++ > 0 && rand.nextFloat() <= .05F) setGrowingAge(-24000);
        super.onSpawnWithEgg(group);
        return group;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 8;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.capuchinMonkeySpawnRolls <= 1 || rand.nextInt(MobConfig.capuchinMonkeySpawnRolls) == 0)
            && CapuchinRegistry.isSpawnSubstrate(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:capuchin_monkey_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:capuchin_monkey_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        super.dropEquipment(recentlyHit, looting);
        if (hasDart() && !worldObj.isRemote) dropItem(ModItems.ANCIENT_DART, 1);
        setDart(false);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CAPUCHIN_MONKEY_SPAWN_EGG);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == ModItems.CAPUCHIN_MONKEY_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (CapuchinRegistry.isTamingFood(held)) {
            if (!isTamed()) {
                if (!worldObj.isRemote) {
                    consume(p, held);
                    boolean success = rand.nextInt(5) == 0;
                    if (success) {
                        setTamed(true);
                        func_152115_b(
                            p.getUniqueID()
                                .toString());
                        setAttackTarget(null);
                    }
                    worldObj.setEntityState(this, (byte) (success ? 7 : 6));
                    trace("TAME", "success=" + success);
                }
                return true;
            }
            if (!isBreedingItem(held) && getHealth() < getMaxHealth()) {
                if (!worldObj.isRemote) {
                    consume(p, held);
                    heal(5);
                }
                return true;
            }
        }
        if (super.interact(p)) return true;
        if (!isOwner(p) || CapuchinRegistry.isDroppedFood(held)) return false;
        if (worldObj.isRemote) return true;
        if (held != null && held.getItem() == ModItems.ANCIENT_DART && !hasDart()) {
            setDart(true);
            consume(p, held);
            return true;
        }
        if (held != null && held.getItem() == Items.shears && hasDart()) {
            setDart(false);
            held.damageItem(1, p);
            return true;
        }
        if (p.isSneaking() && p.riddenByEntity == null && ridingEntity == null) {
            mountEntity(p);
            rideCooldown = 20;
            attackDecision = true;
            getNavigator().clearPathEntity();
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        getNavigator().clearPathEntity();
        p.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        if (ridingEntity instanceof EntityLivingBase && isOwner((EntityLivingBase) ridingEntity)) attackDecision = true;
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 10);
        stepHeight = 2;
        if (!worldObj.isRemote) {
            if (rideCooldown > 0) --rideCooldown;
            if (!forcedSit && isSitting() && ++sittingTime > maxSitTime) {
                setSitting(false);
                sittingTime = 0;
                maxSitTime = 75 + rand.nextInt(50);
            }
            if (!forcedSit && isSitting() && (getDartTarget() != null || getCommand() == 1 || isInLove()))
                setSitting(false);
            if (getAnimation() == NO_ANIMATION && !isSitting()
                && !isInLove()
                && getCommand() != 1
                && ridingEntity == null
                && rand.nextInt(1500) == 0) {
                maxSitTime = 300 + rand.nextInt(250);
                setSitting(true);
            }
            if (getAnimation() == NO_ANIMATION && rand.nextInt(300) == 0) setAnimation(ANIMATION_HEADTILT);
            if (isSitting() || ridingEntity != null) getNavigator().clearPathEntity();
            if (getAnimation() == ANIMATION_SCRATCH && animationTick == 10) scratch();
            if (getAnimation() == ANIMATION_THROW && animationTick == 5) throwAtTarget();
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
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
                + " ranged="
                + attackDecision
                + " dart="
                + hasDart()
                + " riding="
                + (ridingEntity == null ? -1 : ridingEntity.getEntityId())
                + " animation="
                + animationName()
                + " frame="
                + animationTick
                + " love="
                + isInLove());
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        if (worldObj.isRemote || e == null || allied(e)) return false;
        if (getAnimation() == NO_ANIMATION) setAnimation(ANIMATION_SCRATCH);
        return true;
    }

    void scratch() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive()
            || allied(target)
            || getDistanceSqToEntity(target) > width * 2 * width * 2 + target.width
            || !canEntityBeSeen(target)) return;
        float before = target.getHealth() + target.getAbsorptionAmount();
        boolean hit = target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
            && target.getHealth() + target.getAbsorptionAmount() < before;
        if (hit) {
            double dx = target.posX - posX, dz = target.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz);
            if (len > 1E-4) {
                target.motionX = target.motionX * .5 + dx / len;
                target.motionZ = target.motionZ * .5 + dz / len;
                target.motionY = Math.min(.4, target.motionY * .5 + .4);
                target.velocityChanged = true;
            }
            float yaw = (float) Math.toRadians(rotationYaw);
            motionX -= MathHelper.sin(yaw) * .3;
            motionZ += MathHelper.cos(yaw) * .3;
            setLastAttacker(target);
        }
        setAttackDecision(target);
        trace("SCRATCH", "accepted=" + hit + " frame=" + animationTick);
    }

    boolean throwAtTarget() {
        Entity target = getDartTarget();
        if (target == null || !target.isEntityAlive() || allied(target) || !canEntityBeSeen(target)) return false;
        double dx = target.posX + target.motionX - posX, dz = target.posZ + target.motionZ - posZ,
            dy = target.posY + target.getEyeHeight() - 1.1 - posY;
        double distance = Math.sqrt(dx * dx + dz * dz);
        EntityTossedItem projectile = new EntityTossedItem(worldObj, this);
        projectile.setDart(hasDart());
        projectile.setThrowableHeading(dx, dy + distance * .2, dz, hasDart() ? 1.15F : .75F, 8);
        boolean spawned = worldObj.spawnEntityInWorld(projectile);
        if (spawned) setAttackDecision(target);
        trace(
            "THROW",
            "frame=" + animationTick
                + " spawned="
                + spawned
                + " dart="
                + hasDart()
                + " velocity="
                + projectile.motionX
                + ","
                + projectile.motionY
                + ","
                + projectile.motionZ);
        return spawned;
    }

    public void setAttackDecision(Entity target) {
        attackDecision = target instanceof IMob || hasDart() || ridingEntity != null || !attackDecision;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (ridingEntity != null) {
            motionX = motionY = motionZ = 0;
            limbSwingAmount = prevLimbSwingAmount = 0;
            return;
        }
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            prevLimbSwingAmount = limbSwingAmount;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            limbSwingAmount += (Math.min(1, MathHelper.sqrt_double(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isSitting()) {
            strafe = forward = 0;
            groundMove.stop();
        }
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public void updateRidden() {
        Entity vehicle = ridingEntity;
        if (vehicle instanceof EntityLivingBase && isOwner((EntityLivingBase) vehicle)) {
            if (!vehicle.isEntityAlive()) {
                mountEntity(null);
                return;
            }
            motionX = motionY = motionZ = 0;
            onUpdate();
            if (ridingEntity != null) {
                rotationYaw = vehicle.rotationYaw;
                rotationYawHead = renderYawOffset = ((EntityLivingBase) vehicle).rotationYawHead;
                setPosition(vehicle.posX, vehicle.posY + vehicle.height + .1, vehicle.posZ);
                limbSwing = limbSwingAmount = prevLimbSwingAmount = 0;
                if (!worldObj.isRemote && rideCooldown == 0 && vehicle.isSneaking()) {
                    mountEntity(null);
                    attackDecision = false;
                }
            }
        } else super.updateRidden();
    }

    void eatDroppedItem(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        heal(5);
        if (CapuchinRegistry.isBanana(stack) && rand.nextInt(4) == 0)
            entityDropItem(new ItemStack(ModBlocks.BANANA_PEEL), 0);
        String thrower = item.func_145800_j();
        EntityPlayer player = thrower == null ? null : worldObj.getPlayerEntityByName(thrower);
        if (!isTamed() && player != null && CapuchinRegistry.isTamingFood(stack)) {
            boolean success = rand.nextInt(5) == 0;
            if (success) {
                setTamed(true);
                func_152115_b(
                    player.getUniqueID()
                        .toString());
                setAttackTarget(null);
            }
            worldObj.setEntityState(this, (byte) (success ? 7 : 6));
        }
        if (--stack.stackSize <= 0) item.setDead();
        else item.setEntityItemStack(stack);
        trace("FOOD", "health=" + getHealth() + " tame=" + isTamed());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("MonkeySitting", isSitting());
        tag.setBoolean("HasDart", hasDart());
        tag.setBoolean("ForcedToSit", forcedSit);
        tag.setInteger("Command", getCommand());
        tag.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("Command"));
        forcedSit = tag.getBoolean("ForcedToSit");
        setSitting(tag.getBoolean("MonkeySitting"));
        setDart(tag.getBoolean("HasDart"));
        setVariant(tag.getInteger("Variant"));
        setDartTarget(null);
        animation = NO_ANIMATION;
        animationTick = rideCooldown = sittingTime = 0;
    }

    @Override
    public Animation getAnimation() {
        return animation == null ? NO_ANIMATION : animation;
    }

    @Override
    public void setAnimation(Animation value) {
        if (value != getAnimation()) animationTick = 0;
        animation = value;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int value) {
        animationTick = value;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    private String animationName() {
        return getAnimation() == ANIMATION_THROW ? "THROW"
            : getAnimation() == ANIMATION_SCRATCH ? "SCRATCH"
                : getAnimation() == ANIMATION_HEADTILT ? "HEADTILT" : "NONE";
    }

    private boolean free() {
        return !isSitting() && ridingEntity == null && !isInLove() && getDartTarget() == null && activeFood == null;
    }

    private void trace(String event, String detail) {
        if (hasCustomNameTag() && getCustomNameTag().startsWith("CapuchinTrace")) MobRewind.LOG.info(
            "[CapuchinTrace] side={} id={} tick={} event={} {}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            event,
            detail);
    }

    private static final class Group implements IEntityLivingData {

        final int variant;
        int count;

        Group(int variant) {
            this.variant = variant;
        }
    }

    private final class SitGoal extends EntityAIBase {

        SitGoal() {
            setMutexBits(5);
        }

        public boolean shouldExecute() {
            return isSitting() && ridingEntity == null && !isInWater();
        }

        public void startExecuting() {
            getNavigator().clearPathEntity();
            groundMove.stop();
        }

        public void updateTask() {
            getNavigator().clearPathEntity();
            groundMove.stop();
        }
    }

    private final class MeleeGoal extends EntityAIBase {

        int repath;

        MeleeGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = getAttackTarget();
            return t != null && t.isEntityAlive()
                && !allied(t)
                && !attackDecision
                && !isSitting()
                && ridingEntity == null
                && !isInLove();
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            EntityLivingBase t = getAttackTarget();
            getLookHelper().setLookPositionWithEntity(t, 30, 30);
            if (--repath <= 0) {
                getNavigator().tryMoveToEntityLiving(t, 1);
                repath = 4 + rand.nextInt(7);
            }
            if (getDistanceSqToEntity(t) <= width * 2 * width * 2 + t.width && canEntityBeSeen(t)) attackEntityAsMob(t);
        }
    }

    private final class RangedGoal extends EntityAIBase {

        int seen, strafeTime = -1;
        boolean clockwise, backward;
        double maxDistance;

        RangedGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            Entity t = getDartTarget();
            return t != null && t.isEntityAlive() && !allied(t) && attackDecision && !isSitting() && !isInLove();
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void startExecuting() {
            maxDistance = 225 * (hasDart() ? 2 : 1);
        }

        public void resetTask() {
            seen = 0;
            strafeTime = -1;
            getNavigator().clearPathEntity();
            groundMove.stop();
            if (getAnimation() == ANIMATION_THROW) setAnimation(NO_ANIMATION);
        }

        public void updateTask() {
            if ((ticksExisted & 1) == 0) return;
            Entity t = getDartTarget();
            if (t == null) return;
            double distance = getDistanceSqToEntity(t);
            boolean visible = canEntityBeSeen(t);
            if (visible != (seen > 0)) seen = 0;
            seen += visible ? 1 : -1;
            if (distance <= maxDistance && seen >= 20) {
                getNavigator().clearPathEntity();
                strafeTime++;
            } else {
                if (ridingEntity == null) getNavigator().tryMoveToXYZ(t.posX, t.posY, t.posZ, 1);
                strafeTime = -1;
            }
            if (strafeTime >= 20) {
                if (rand.nextFloat() < .3) clockwise = !clockwise;
                if (rand.nextFloat() < .3) backward = !backward;
                strafeTime = 0;
            }
            if (strafeTime > -1 && ridingEntity == null) {
                if (distance > maxDistance * .75) backward = false;
                else if (distance < maxDistance * .25) backward = true;
                groundMove.strafe(backward ? -.5F : .5F, clockwise ? .5F : -.5F);
                faceEntity(t, 30, 30);
            } else getLookHelper().setLookPositionWithEntity(t, 30, 30);
            if (visible) setAnimation(ANIMATION_THROW);
        }
    }

    private final class TemptGoal extends EntityAIBase {

        EntityPlayer player;
        double x, y, z;
        float yaw, pitch;
        int cooldown;

        TemptGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!free()) return false;
            player = worldObj.getClosestPlayerToEntity(EntityCapuchinMonkey.this, 10);
            return player != null && CapuchinRegistry.isTamingFood(player.getHeldItem());
        }

        public void startExecuting() {
            x = player.posX;
            y = player.posY;
            z = player.posZ;
            yaw = player.rotationYaw;
            pitch = player.rotationPitch;
        }

        public boolean continueExecuting() {
            if (player == null || !player.isEntityAlive()
                || !free()
                || !CapuchinRegistry.isTamingFood(player.getHeldItem())
                || getDistanceSqToEntity(player) > 100) return false;
            if (getDistanceSqToEntity(player) < 36) {
                if (player.getDistanceSq(x, y, z) > .01 || Math.abs(player.rotationPitch - pitch) > 5
                    || Math.abs(MathHelper.wrapAngleTo180_float(player.rotationYaw - yaw)) > 5) return false;
            } else {
                x = player.posX;
                y = player.posY;
                z = player.posZ;
            }
            yaw = player.rotationYaw;
            pitch = player.rotationPitch;
            return true;
        }

        public void resetTask() {
            player = null;
            getNavigator().clearPathEntity();
            cooldown = 34;
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(player) < 6.25) {
                getNavigator().clearPathEntity();
                if ((ticksExisted & 1) == 1 && rand.nextInt(14) == 0) setAnimation(ANIMATION_HEADTILT);
            } else getNavigator().tryMoveToEntityLiving(player, 1.1);
        }
    }

    private final class FoodGoal extends EntityAIBase {

        EntityItem food;
        int repath;

        FoodGoal() {
            setMutexBits(3);
        }

        private boolean allowed() {
            return !isSitting() && ridingEntity == null && !isInLove() && getDartTarget() == null;
        }

        public boolean shouldExecute() {
            if (!allowed() || rand.nextInt(10) != 0) return false;
            food = null;
            double best = Double.MAX_VALUE;
            for (Object o : worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(posX - 8.5, posY - 8.5, posZ - 8.5, posX + 9.5, posY + 9.5, posZ + 9.5))) {
                EntityItem e = (EntityItem) o;
                double d = getDistanceSqToEntity(e);
                if (!e.isDead && CapuchinRegistry.isDroppedFood(e.getEntityItem()) && d < best && canEntityBeSeen(e)) {
                    best = d;
                    food = e;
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
                && CapuchinRegistry.isDroppedFood(food.getEntityItem())
                && getDistanceSqToEntity(food) < 324;
        }

        public void resetTask() {
            food = activeFood = null;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            if (--repath <= 0) {
                getNavigator().tryMoveToXYZ(food.posX, food.posY, food.posZ, 1);
                repath = 10;
            }
            if (getDistanceSqToEntity(food) < 2 && canEntityBeSeen(food)) {
                eatDroppedItem(food);
                food = activeFood = null;
                getNavigator().clearPathEntity();
            }
        }
    }

    private final class BalloonGoal extends EntityAIBase {

        Entity target;
        int unseen;

        BalloonGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!hasDart() || isInLove() || isSitting() || getAttackTarget() != null || rand.nextInt(40) != 0)
                return false;
            target = null;
            double best = 256;
            for (Object o : worldObj.getEntitiesWithinAABB(Entity.class, boundingBox.expand(16, 16, 16))) {
                Entity e = (Entity) o;
                double d = getDistanceSqToEntity(e);
                if (e.isEntityAlive() && !allied(e)
                    && CapuchinRegistry.isDartTarget(e)
                    && d < best
                    && canEntityBeSeen(e)) {
                    target = e;
                    best = d;
                }
            }
            return target != null;
        }

        public void startExecuting() {
            unseen = 0;
            setDartTarget(target);
            attackDecision = true;
        }

        public boolean continueExecuting() {
            if (target == null || !target.isEntityAlive()
                || !hasDart()
                || isInLove()
                || isSitting()
                || allied(target)
                || getDistanceSqToEntity(target) > 256) return false;
            if (canEntityBeSeen(target)) unseen = 0;
            return ++unseen <= 60;
        }

        public void resetTask() {
            if (getDartTarget() == target) setAttackTarget(null);
            setDartTarget(null);
            target = null;
        }
    }
}
