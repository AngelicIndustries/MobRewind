/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Locale;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILeapAtTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIMoveThroughVillage;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StringUtils;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.raccoon.RaccoonRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernGroundMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.entity.ai.RaccoonGoals;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public class EntityRaccoon extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    @Override
    public boolean handleWaterMovement() {
        // The legacy .4-per-side contraction inverts a baby's .45-high water query.
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    public static final Animation ANIMATION_ATTACK = Animation.create(12);
    private static final Animation[] ANIMATIONS = { ANIMATION_ATTACK };
    private static final int FLAGS = 20, COMMAND = 21, CARPET = 22, WASH_X = 23, WASH_Y = 24, WASH_Z = 25,
        PARTICLE_ITEM = 26, PARTICLE_META = 27;
    public float prevStandProgress, standProgress, prevBegProgress, begProgress, prevWashProgress, washProgress,
        prevSitProgress, sitProgress;
    public int maxStandTime = 75, lookForWaterBeforeEatingTimer, pickupItemCooldown, stealCooldown;
    public boolean forcedSit;
    private UUID eggThrower;
    private int standingTime, animationTick;
    private Animation animation = NO_ANIMATION;
    private final ModernGroundMoveHelper groundMove;

    public EntityRaccoon(World world) {
        super(world);
        setSize(.8F, .9F);
        stepHeight = .6F;
        groundMove = new ModernGroundMoveHelper(this);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(groundMove);
        getNavigator().setAvoidsWater(false);
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(5);
            }

            @Override
            public boolean shouldExecute() {
                return isSitting();
            }

            @Override
            public void startExecuting() {
                stopMoving();
            }

            @Override
            public void updateTask() {
                stopMoving();
            }
        });
        tasks.addTask(1, new EntityAIMate(this, 1) {

            @Override
            public boolean shouldExecute() {
                return free() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && super.continueExecuting();
            }
        });
        tasks.addTask(2, new RaccoonGoals.Wash(this));
        tasks.addTask(3, new EntityAIFollowOwner(this, 1.3, 10, 2) {

            @Override
            public boolean shouldExecute() {
                return getCommand() == 1 && free() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return getCommand() == 1 && free() && super.continueExecuting();
            }
        });
        tasks.addTask(4, new EntityAISwimming(this));
        tasks.addTask(5, new EntityAILeapAtTarget(this, .4F));
        tasks.addTask(6, new EntityAIAttackOnCollide(this, 1.1, true));
        tasks.addTask(7, new RaccoonGoals.Loot(this));
        tasks.addTask(8, new EntityAIFollowParent(this, 1.1));
        tasks.addTask(9, new RaccoonGoals.Beg(this));
        tasks.addTask(10, new EntityAIPanic(this, 1.25) {

            @Override
            public boolean shouldExecute() {
                return isChild() && super.shouldExecute();
            }
        });
        tasks.addTask(11, new RaccoonGoals.Steal(this));
        tasks.addTask(12, new EntityAIMoveThroughVillage(this, 1, true) {

            @Override
            public boolean shouldExecute() {
                return free() && getAttackTarget() == null && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && getAttackTarget() == null && super.continueExecuting();
            }
        });
        tasks.addTask(13, new org.fentanylsolutions.mobrewind.common.entity.ai.RaccoonTurtleEggGoal(this));
        tasks.addTask(14, new ModernRandomStrollGoal(this, 1, 120, 14, 7) {

            @Override
            public boolean shouldExecute() {
                return free() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && super.continueExecuting();
            }
        });
        tasks.addTask(15, new EntityAIWatchClosest(this, EntityPlayer.class, 15));
        tasks.addTask(15, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false) {

            @Override
            public boolean shouldExecute() {
                return !isChild() && super.shouldExecute();
            }
        });
        // MOVE goals share a selector so food cannot overwrite a higher-priority breeding destination.
        tasks.addTask(7, new RaccoonGoals.Food(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(4, new EntityAIOwnerHurtTarget(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(CARPET, -1);
        dataWatcher.addObject(WASH_X, 0);
        dataWatcher.addObject(WASH_Y, -1);
        dataWatcher.addObject(WASH_Z, 0);
        dataWatcher.addObject(PARTICLE_ITEM, 0);
        dataWatcher.addObject(PARTICLE_META, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(9);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isStanding() {
        return flag(1);
    }

    public void setStanding(boolean value) {
        flag(1, value);
    }

    public boolean isBegging() {
        return flag(2);
    }

    public void setBegging(boolean value) {
        flag(2, value);
    }

    public boolean isWashing() {
        return flag(4);
    }

    public void setWashing(boolean value) {
        flag(4, value);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int value) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(value, 0, 2));
        forcedSit = getCommand() == 2;
        setSitting(forcedSit);
    }

    public int getCarpetColor() {
        return dataWatcher.getWatchableObjectInt(CARPET);
    }

    public void setCarpetColor(int value) {
        dataWatcher.updateObject(CARPET, value >= 0 && value <= 15 ? value : -1);
    }

    public ChunkCoordinates getWashPos() {
        return dataWatcher.getWatchableObjectInt(WASH_Y) < 0 ? null
            : new ChunkCoordinates(
                dataWatcher.getWatchableObjectInt(WASH_X),
                dataWatcher.getWatchableObjectInt(WASH_Y),
                dataWatcher.getWatchableObjectInt(WASH_Z));
    }

    public void setWashPos(ChunkCoordinates pos) {
        dataWatcher.updateObject(WASH_X, pos == null ? 0 : pos.posX);
        dataWatcher.updateObject(WASH_Y, pos == null ? -1 : pos.posY);
        dataWatcher.updateObject(WASH_Z, pos == null ? 0 : pos.posZ);
    }

    public boolean free() {
        return !isSitting() && !isWashing();
    }

    public boolean canSeekFood() {
        return free() && !isInLove() && getAttackTarget() == null && getHeldItem() == null && pickupItemCooldown == 0;
    }

    public void stopMoving() {
        getNavigator().clearPathEntity();
        groundMove.stop();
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
        return RaccoonRegistry.isBonded(e, this)
            || isTamed() && (isOwner(e) || e instanceof EntityTameable && ((EntityTameable) e).isTamed()
                && !func_152113_b().isEmpty()
                && func_152113_b().equals(((EntityTameable) e).func_152113_b()))
            || super.isOnSameTeam(e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !isOnSameTeam(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !isOnSameTeam(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean attackEntityAsMob(Entity victim) {
        if (animation == NO_ANIMATION) setAnimation(ANIMATION_ATTACK);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null && !(attacker instanceof EntityPlayer) && !(attacker instanceof EntityArrow))
            amount = (amount + 1) / 4;
        float before = getHealth() + getAbsorptionAmount();
        boolean result = super.attackEntityFrom(source, amount);
        if (result && getHealth() + getAbsorptionAmount() < before) setSitting(false);
        return result;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevStandProgress = standProgress;
        standProgress = progress(standProgress, isStanding());
        prevBegProgress = begProgress;
        begProgress = progress(begProgress, isBegging());
        prevWashProgress = washProgress;
        washProgress = progress(washProgress, isWashing());
        prevSitProgress = sitProgress;
        sitProgress = progress(sitProgress, isSitting());
        if (!worldObj.isRemote) {
            if (isStanding() && ++standingTime > maxStandTime) {
                setStanding(false);
                standingTime = 0;
                maxStandTime = 75 + rand.nextInt(50);
            }
            if (lookForWaterBeforeEatingTimer > 0) lookForWaterBeforeEatingTimer--;
            else if (!isWashing() && pickupItemCooldown == 0 && RaccoonRegistry.isFood(getHeldItem()))
                consumeHeld(false);
            if (stealCooldown > 0) stealCooldown--;
            if (pickupItemCooldown > 0) pickupItemCooldown--;
            EntityLivingBase target = getAttackTarget();
            if (animation == ANIMATION_ATTACK && animationTick == 5
                && target != null
                && target.isEntityAlive()
                && !isOnSameTeam(target)
                && getDistanceToEntity(target) < 4
                && getEntitySenses().canSee(target)) {
                float before = target.getHealth() + target.getAbsorptionAmount();
                boolean accepted = target.attackEntityFrom(
                    DamageSource.causeMobDamage(this),
                    (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue());
                if (accepted && target.getHealth() + target.getAbsorptionAmount() < before) {
                    double angle = Math.toRadians(rotationYaw);
                    motionX += Math.sin(angle) * .06;
                    motionZ -= Math.cos(angle) * .06;
                    ModernKnockback.apply(target, target.posX - posX, target.posZ - posZ, .35);
                    trace("HIT");
                }
            }
            if (ticksExisted % 20 == 0) trace("TICK");
        } else if (isWashing()) {
            ChunkCoordinates p = getWashPos();
            if (p != null && getDistanceSq(p.posX + .5, p.posY + .5, p.posZ + .5) < 3)
                for (int i = 0; i < 4; i++) worldObj.spawnParticle(
                    "splash",
                    p.posX + rand.nextDouble(),
                    p.posY + .8,
                    p.posZ + rand.nextDouble(),
                    motionX,
                    motionY,
                    motionZ);
        }
        if (isWashing()) lockWashYaw();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private static float progress(float value, boolean on) {
        return MathHelper.clamp_float(value + (on ? 1 : -1), 0, 5);
    }

    public void lockWashYaw() {
        ChunkCoordinates p = getWashPos();
        if (p == null) return;
        float yaw = (float) Math.toDegrees(Math.atan2(p.posZ + .5 - posZ, p.posX + .5 - posX)) - 90;
        rotationYaw = prevRotationYaw = rotationYawHead = prevRotationYawHead = renderYawOffset = prevRenderYawOffset = yaw;
    }

    public void giveFood(ItemStack stack, UUID feeder, int delay) {
        if (worldObj.isRemote || stack == null || stack.stackSize <= 0) return;
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        setCurrentItemOrArmor(0, copy);
        eggThrower = RaccoonRegistry.isTamingFood(copy) ? feeder : null;
        lookForWaterBeforeEatingTimer = delay;
        trace("PICKUP");
    }

    public boolean takeDroppedItem(EntityItem entity) {
        if (worldObj.isRemote || !canSeekFood()
            || entity == null
            || entity.isDead
            || entity.delayBeforeCanPickup > 0
            || !RaccoonRegistry.isFood(entity.getEntityItem())
            || getDistanceToEntity(entity) > width + 1.5
            || !getEntitySenses().canSee(entity)) return false;
        ItemStack actual = entity.getEntityItem();
        ItemStack one = actual.copy();
        one.stackSize = 1;
        EntityPlayer player = entity.func_145800_j() == null ? null
            : worldObj.getPlayerEntityByName(entity.func_145800_j());
        UUID feeder = player == null ? null : player.getUniqueID();
        if (feeder != null && RaccoonRegistry.isTeamingFood(one) && RaccoonRegistry.bondNearby(this, feeder))
            particle(one);
        else giveFood(one, feeder, 100);
        actual.stackSize--;
        if (actual.stackSize <= 0) entity.setDead();
        else entity.setEntityItemStack(actual);
        return true;
    }

    public void consumeHeld(boolean washed) {
        if (worldObj.isRemote || !RaccoonRegistry.isFood(getHeldItem())) return;
        ItemStack held = getHeldItem(), one = held.copy();
        one.stackSize = 1;
        if (!washed || !RaccoonRegistry.dissolves(one)) {
            heal(10);
            particle(one);
            playSound("random.eat", getSoundVolume(), getSoundPitch());
        }
        if (washed && RaccoonRegistry.isTamingFood(one) && eggThrower != null && !isTamed()) {
            boolean tame = rand.nextFloat() < .3F;
            if (tame) {
                setTamed(true);
                func_152115_b(eggThrower.toString());
            }
            worldObj.setEntityState(this, (byte) (tame ? 7 : 6));
        }
        if (one.getItem()
            .hasContainerItem(one)) {
            ItemStack remainder = one.getItem()
                .getContainerItem(one);
            if (remainder != null) entityDropItem(remainder, 0);
        }
        if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
        eggThrower = null;
        trace(washed ? "WASH_FINISH" : "EAT");
    }

    private void particle(ItemStack item) {
        dataWatcher.updateObject(PARTICLE_ITEM, Item.getIdFromItem(item.getItem()));
        dataWatcher.updateObject(PARTICLE_META, item.getItemDamage());
        if (worldObj instanceof net.minecraft.world.WorldServer)
            ((net.minecraft.world.WorldServer) worldObj).getEntityTracker()
                .func_151247_a(
                    this,
                    new net.minecraft.network.play.server.S1CPacketEntityMetadata(getEntityId(), dataWatcher, true));
        worldObj.setEntityState(this, (byte) 92);
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status != 92) {
            super.handleHealthUpdate(status);
            return;
        }
        String particle = "iconcrack_" + dataWatcher.getWatchableObjectInt(PARTICLE_ITEM)
            + "_"
            + dataWatcher.getWatchableObjectInt(PARTICLE_META);
        for (int i = 0, n = 6 + rand.nextInt(3); i < n; i++) worldObj.spawnParticle(
            particle,
            posX + (rand.nextFloat() - .5) * width,
            posY + height * (.5 + rand.nextFloat() * .5),
            posZ + (rand.nextFloat() - .5) * width,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        // Resolve one branch only: modern source calls super then can additionally mutate the same stack.
        if (isBreedingItem(held) && (getGrowingAge() < 0 || getGrowingAge() == 0 && !isInLove()))
            return super.interact(player);
        if (held != null && RaccoonRegistry.isTeamingFood(held)
            && !worldObj.isRemote
            && RaccoonRegistry.bondNearby(this, player.getUniqueID())) {
            particle(held);
            consumePlayer(player, held);
            return true;
        }
        if (isTamed() && getHeldItem() != null) {
            if (!worldObj.isRemote) {
                entityDropItem(getHeldItem().copy(), 0);
                setCurrentItemOrArmor(0, null);
                eggThrower = null;
                pickupItemCooldown = 60;
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Item.getItemFromBlock(Blocks.carpet)) {
            int color = held.getItemDamage();
            if (color == getCarpetColor() || color < 0 || color > 15) return false;
            if (!worldObj.isRemote) {
                dropCarpet();
                setCarpetColor(color);
                consumePlayer(player, held);
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Items.shears && getCarpetColor() >= 0) {
            if (!worldObj.isRemote) {
                dropCarpet();
                playSound("mob.sheep.shear", 1, 1);
            }
            return true;
        }
        if (isTamed() && RaccoonRegistry.isFood(held) && !isBreedingItem(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                giveFood(held, null, 0);
                consumeHeld(false);
                consumePlayer(player, held);
            }
            return true;
        }
        if (held != null && held.interactWithEntity(player, this)) return true;
        if (isOwner(player) && !RaccoonRegistry.isFood(held) && !player.isSneaking()) {
            if (!worldObj.isRemote) {
                setCommand((getCommand() + 1) % 3);
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "entity.mobrewind.all.command_" + getCommand(),
                        getCommandSenderName()));
            }
            return true;
        }
        return super.interact(player);
    }

    private static void consumePlayer(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    private void dropCarpet() {
        if (!worldObj.isRemote && getCarpetColor() >= 0)
            entityDropItem(new ItemStack(Blocks.carpet, 1, getCarpetColor()), 0);
        setCarpetColor(-1);
    }

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        super.dropEquipment(recentlyHit, looting);
        dropCarpet();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (rand.nextInt(3) == 2) dropItem(ModItems.RACCOON_TAIL, 1);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return RaccoonRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other != this && other instanceof EntityRaccoon && isInLove() && other.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityRaccoon(worldObj);
    }

    @Override
    public void setGrowingAge(int age) {
        double x = posX, y = posY, z = posZ;
        super.setGrowingAge(age);
        setPosition(x, y, z);
    }

    @Override
    public double getMountedYOffset() {
        return height * .45;
    }

    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere()
            && (MobConfig.raccoonSpawnRolls <= 0 || rand.nextInt(MobConfig.raccoonSpawnRolls) == 0);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:raccoon_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:raccoon_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    public boolean isRigby() {
        return StringUtils.stripControlCodes(getCommandSenderName())
            .toLowerCase(Locale.ROOT)
            .contains("rigby");
    }

    @Override
    public void moveEntityWithHeading(float side, float forward) {
        if (!free()) {
            stopMoving();
            side = 0;
            forward = 0;
        }
        if (isInWater()) {
            double y = posY;
            moveFlying(side, forward, .02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .98;
            motionY *= .8;
            motionZ *= .98;
            motionY -= .005;
            if (isCollidedHorizontally && isOffsetPositionInLiquid(motionX, motionY + .6 - posY + y, motionZ))
                motionY = .3;
        } else super.moveEntityWithHeading(side, forward);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("RacSitting", isSitting());
        tag.setBoolean("ForcedToSit", forcedSit);
        tag.setInteger("RacCommand", getCommand());
        tag.setInteger("Carpet", getCarpetColor());
        tag.setInteger("StealCooldown", stealCooldown);
        tag.setInteger("FoodDelay", lookForWaterBeforeEatingTimer);
        if (eggThrower != null && RaccoonRegistry.isTamingFood(getHeldItem()))
            tag.setString("EggThrower", eggThrower.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("RacCommand"));
        forcedSit = tag.getBoolean("ForcedToSit");
        setSitting(tag.getBoolean("RacSitting"));
        setCarpetColor(tag.hasKey("Carpet", 3) ? tag.getInteger("Carpet") : -1);
        stealCooldown = MathHelper.clamp_int(tag.getInteger("StealCooldown"), 0, 72000);
        lookForWaterBeforeEatingTimer = tag.hasKey("FoodDelay", 3)
            ? MathHelper.clamp_int(tag.getInteger("FoodDelay"), 0, 1800)
            : 100;
        eggThrower = null;
        if (RaccoonRegistry.isTamingFood(getHeldItem()) && tag.hasKey("EggThrower", 8)) {
            try {
                eggThrower = UUID.fromString(tag.getString("EggThrower"));
            } catch (IllegalArgumentException ignored) {}
        }
        // Restart an interrupted wash without eating the pending player's egg on the first loaded tick.
        if (eggThrower != null && lookForWaterBeforeEatingTimer == 0) lookForWaterBeforeEatingTimer = 100;
        ItemStack held = getHeldItem();
        if (held != null) {
            if (held.stackSize <= 0) setCurrentItemOrArmor(0, null);
            else held.stackSize = Math.min(held.stackSize, held.getMaxStackSize());
        }
        setStanding(false);
        setBegging(false);
        setWashing(false);
        setWashPos(null);
        animation = NO_ANIMATION;
        animationTick = 0;
    }

    public void trace(String event) {
        if (MobRewind.isDebugMode() && getCustomNameTag().startsWith("RaccoonTrace")) MobRewind.LOG.info(
            "[RaccoonTrace] " + event
                + " id="
                + getEntityId()
                + " tick="
                + ticksExisted
                + " pos="
                + posX
                + ","
                + posY
                + ","
                + posZ
                + " held="
                + getHeldItem()
                + " wash="
                + isWashing()
                + " delay="
                + lookForWaterBeforeEatingTimer
                + " hp="
                + getHealth()
                + " tame="
                + isTamed()
                + " yaw="
                + rotationYaw);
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
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value;
        if (value == ANIMATION_ATTACK) {
            maxStandTime = 15;
            setStanding(true);
        }
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }
}
