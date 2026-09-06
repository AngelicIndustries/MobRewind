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
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileFoodRegistry;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodilePreyRegistry;
import org.fentanylsolutions.mobrewind.common.block.BlockCrocodileEgg;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrocodileMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public final class EntityCrocodile extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    public static final Animation ANIMATION_LUNGE = Animation.create(23);
    public static final Animation ANIMATION_DEATHROLL = Animation.create(40);

    private static final Animation[] ANIMATIONS = { ANIMATION_LUNGE, ANIMATION_DEATHROLL };
    private static final int FLAGS_WATCHER = 20;
    private static final int STUN_WATCHER = 21;
    private static final int FLAG_DESERT = 1;
    private static final int FLAG_HAS_EGG = 2;
    private static final int FLAG_DIGGING = 4;
    private static final int FLAG_CLIMBING = 8;
    private static final double WALK_SPEED = 0.25D;
    private static final double HUNT_SPEED = 0.28D;

    public float groundProgress;
    public float prevGroundProgress;
    public float swimProgress;
    public float prevSwimProgress;
    public float baskingProgress;
    public float prevBaskingProgress;
    public float grabProgress;
    public float prevGrabProgress;
    public int baskingType;
    public boolean forcedSit;

    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private int baskingTimer;
    private int swimTimer = -1000;
    private int ticksSinceInWater;
    private int passengerTimer;
    private boolean hasHuntSpeed;

    public EntityCrocodile(World world) {
        super(world);
        setSize(2.15F, 0.75F);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(new CrocodileMoveHelper(this));
        getNavigator().setAvoidsWater(false);
        getNavigator().setCanSwim(true);
        configureTasks();
        baskingType = 0; // The audited upstream constructor uses nextInt(1), so style zero is the natural default.
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(STUN_WATCHER, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(15);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.4D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(WALK_SPEED);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(10);
    }

    private void configureTasks() {
        tasks.addTask(1, new MateGoal());
        tasks.addTask(1, new LayEggGoal());
        tasks.addTask(2, new FindWaterGoal());
        tasks.addTask(2, new LeaveWaterGoal());
        tasks.addTask(4, new CrocodileMeleeGoal());
        tasks.addTask(5, new CrocodileWanderGoal());
        tasks.addTask(6, new EntityAILookIdle(this));
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6));

        targetTasks.addTask(1, new AdultHurtByTargetGoal());
        targetTasks.addTask(2, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(4, new WildPlayerTargetGoal());
        targetTasks.addTask(5, new WildPreyTargetGoal());
        targetTasks.addTask(6, new TamedMonsterTargetGoal());
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void setScaleForAge(boolean child) {
        // EntityAgeable.setSize stores the unscaled base; apply age only afterwards.
        setSize(2.15F, 0.75F);
        super.setScaleForAge(child);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        updateProgress();
        if (!worldObj.isRemote) updateServerState();
        else spawnStunParticles();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void updateProgress() {
        prevGroundProgress = groundProgress;
        prevSwimProgress = swimProgress;
        prevBaskingProgress = baskingProgress;
        prevGrabProgress = grabProgress;
        boolean swimming = isInWater();
        groundProgress = approach(groundProgress, swimming ? 0 : 10);
        swimProgress = approach(swimProgress, swimming ? 10 : 0);
        baskingProgress = approach(baskingProgress, !swimming && isSitting() ? 10 : 0);
        grabProgress = approach(grabProgress, riddenByEntity != null ? 10 : 0);
    }

    private static float approach(float value, float target) {
        return value < target ? value + 1 : value > target ? value - 1 : value;
    }

    private void updateServerState() {
        setBesideClimbableBlock(isCollidedHorizontally);
        if (isInWater()) {
            ++swimTimer;
            ticksSinceInWater = 0;
        } else {
            ++ticksSinceInWater;
            --swimTimer;
        }

        if (baskingTimer < 0) ++baskingTimer;
        if (!isInWater() && onGround && !isTamed()) {
            if (!isSitting() && !isInLove()
                && !hasEgg()
                && baskingTimer == 0
                && getAttackTarget() == null
                && getNavigator().noPath()) {
                setSitting(true);
                baskingTimer = 1000 + rand.nextInt(750);
            }
            if (isSitting()
                && (baskingTimer <= 0 || isInLove() || hasEgg() || getAttackTarget() != null || swimTimer < -1000)) {
                setSitting(false);
                baskingTimer = -2000 - rand.nextInt(750);
            }
            if (isSitting() && baskingTimer > 0) --baskingTimer;
        }

        if (passengerTimer > 0 && riddenByEntity == null) passengerTimer = 0;
        updateHuntSpeed();
        performAnimatedCombat();
        if (isInLove() && getAttackTarget() != null) setAttackTarget(null);
        if (getStunTicks() > 0) setStunTicks(getStunTicks() - 1);
    }

    private void updateHuntSpeed() {
        boolean hunting = getAttackTarget() != null;
        if (hunting != hasHuntSpeed) {
            hasHuntSpeed = hunting;
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(hunting ? HUNT_SPEED : WALK_SPEED);
        }
    }

    private void performAnimatedCombat() {
        EntityLivingBase target = getAttackTarget();
        if (getStunTicks() == 0 && isEntityAlive()
            && target != null
            && animation == ANIMATION_LUNGE
            && (worldObj.difficultySetting != EnumDifficulty.PEACEFUL || !(target instanceof EntityPlayer))
            && animationTick > 5
            && animationTick < 9) {
            float yaw = rotationYaw * (float) Math.PI / 180;
            motionX += -MathHelper.sin(yaw) * 0.02F;
            motionZ += MathHelper.cos(yaw) * 0.02F;
            if (getDistanceToEntity(target) < 3.5F && getEntitySenses().canSee(target)) {
                boolean blocking = target instanceof EntityPlayer && ((EntityPlayer) target).isBlocking();
                if (blocking) {
                    damageBlockingItem((EntityPlayer) target);
                    setStunTicks(25 + rand.nextInt(20));
                } else {
                    // Protection/cancellation must veto capture as well as damage.
                    boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), getAttackDamage());
                    if (hit && target.isEntityAlive()
                        && isEntityAlive()
                        && target.width < width
                        && riddenByEntity == null
                        && !target.isSneaking()) target.mountEntity(this);
                }
                playSound("mobrewind:entity.crocodile.bite", getSoundVolume(), getSoundPitch());
            }
        }

        if (isEntityAlive() && target != null
            && isInWater()
            && target.ridingEntity == this
            && (worldObj.difficultySetting != EnumDifficulty.PEACEFUL || !(target instanceof EntityPlayer))) {
            if (animation == NO_ANIMATION) startAnimation(ANIMATION_DEATHROLL);
            if (animation == ANIMATION_DEATHROLL && isDeathRollDamageTick(animationTick)
                && getDistanceToEntity(target) < 5) {
                target.attackEntityFrom(DamageSource.causeMobDamage(this), 5);
            }
        }
        if (animation == ANIMATION_DEATHROLL) getNavigator().clearPathEntity();
    }

    private float getAttackDamage() {
        return (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
    }

    private void damageBlockingItem(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || !player.isBlocking()) return;
        held.damageItem(1 + MathHelper.floor_float(getAttackDamage()), player);
        if (held.stackSize <= 0) player.destroyCurrentEquippedItem();
    }

    private void spawnStunParticles() {
        if (getStunTicks() <= 0) return;
        float angle = renderYawOffset * (float) Math.PI / 180;
        double headX = 1.5F * MathHelper.sin((float) Math.PI + angle);
        double headZ = 1.5F * MathHelper.cos(angle);
        for (int i = 0; i < 5; ++i) {
            float inner = (renderYawOffset + ticksExisted * 5) * (i + 1) * (float) Math.PI / 180;
            worldObj.spawnParticle(
                "crit",
                posX + headX + 0.5F * MathHelper.sin((float) Math.PI + inner),
                posY + getEyeHeight() + 0.5F,
                posZ + headZ + 0.5F * MathHelper.cos(inner),
                0,
                0,
                0);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (animation == NO_ANIMATION && riddenByEntity == null && getStunTicks() == 0) startAnimation(ANIMATION_LUNGE);
        return true;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        renderYawOffset = MathHelper.wrapAngleTo180_float(rotationYaw - 180);
        float angle = renderYawOffset * (float) Math.PI / 180;
        double extraX = 2F * MathHelper.sin((float) Math.PI + angle);
        double extraZ = 2F * MathHelper.cos(angle);
        riddenByEntity.setPosition(posX + extraX, posY + 0.1F, posZ + extraZ);
        ++passengerTimer;
        if (!worldObj.isRemote && isEntityAlive() && passengerTimer % 40 == 0) {
            riddenByEntity.attackEntityFrom(DamageSource.causeMobDamage(this), 2);
        }
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return false;
    }

    private void startAnimation(Animation nextAnimation) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, nextAnimation);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && held.getItem() == net.minecraft.init.Items.name_tag) return false;
        if (isTamed() && isMeat(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                heal(10);
                playSound("random.eat", 1, 0.8F + rand.nextFloat() * 0.4F);
                if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }
            }
            return true;
        }
        if (super.interact(player)) return true;
        if (held != null && held.interactWithEntity(player, this)) return true;
        if (isTamed() && func_152114_e(player) && !isBreedingItem(held)) {
            if (!worldObj.isRemote) {
                forcedSit = !isSitting();
                setSitting(forcedSit);
            }
            return true;
        }
        return false;
    }

    private static boolean isMeat(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemFood
            && ((ItemFood) stack.getItem()).isWolfsFavoriteMeat();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return CrocodileFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public void setGrowingAge(int age) {
        boolean becameAdult = worldObj != null && !worldObj.isRemote && getGrowingAge() < 0 && age >= 0;
        super.setGrowingAge(age);
        if (becameAdult && worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) {
            entityDropItem(new ItemStack(ModItems.CROCODILE_SCUTE), 1);
        }
    }

    @Override
    public EntityCrocodile createChild(EntityAgeable mate) {
        return new EntityCrocodile(worldObj);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !isChild()) super.setAttackTarget(target);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        if (target == owner) return false;
        if (target instanceof EntityTameable) {
            EntityTameable pet = (EntityTameable) target;
            if (pet.isTamed() && pet.getOwner() == owner) return false;
        }
        return !(target instanceof EntityPlayer) || !(owner instanceof EntityPlayer)
            || ((EntityPlayer) owner).canAttackPlayer((EntityPlayer) target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.drown || source == DamageSource.inWall) return false;
        Entity attacker = source == null ? null : source.getEntity();
        setSitting(false);
        if (attacker != null && isTamed() && !(attacker instanceof EntityPlayer) && !"arrow".equals(source.damageType))
            amount = (amount + 1) / 3;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected boolean isMovementBlocked() {
        return super.isMovementBlocked() || getStunTicks() > 0;
    }

    @Override
    public boolean isOnLadder() {
        return super.isOnLadder() || isInWater() && isBesideClimbableBlock();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isSitting()) {
            super.moveEntityWithHeading(0, 0);
            return;
        }
        super.moveEntityWithHeading(strafe, forward);
        if (isInWater()) {
            motionX *= 1.125D;
            motionY = (motionY + 0.02D) * 1.125D;
            motionZ *= 1.125D;
            if (getAttackTarget() == null) motionY -= 0.005D;
            if (isCollidedHorizontally) motionY = Math.max(motionY, 0.1D);
        }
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
    public int getTotalArmorValue() {
        return super.getTotalArmorValue() + 8;
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && super.canDespawn();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        return y < worldObj.provider.getAverageGroundLevel() + 4
            && BlockCrocodileEgg.isProperHabitat(worldObj, x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        setDesert(
            BiomeDictionary
                .isBiomeOfType(worldObj.getBiomeGenForCoords((int) posX, (int) posZ), BiomeDictionary.Type.SANDY));
        return data;
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 1 + rand.nextInt(3);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int scutes = lootCount(rand.nextInt(4), -1, looting > 0 ? Math.round(rand.nextFloat() * looting) : 0);
        int eggs = lootCount(rand.nextInt(4), -2, looting > 0 ? Math.round(rand.nextFloat() * looting) : 0);
        for (int i = 0; i < scutes; ++i) dropItem(ModItems.CROCODILE_SCUTE, 1);
        for (int i = 0; i < eggs; ++i) dropItem(net.minecraft.item.Item.getItemFromBlock(ModBlocks.CROCODILE_EGG), 1);
    }

    @Override
    protected String getLivingSound() {
        return isChild() ? "mobrewind:entity.crocodile.baby" : "mobrewind:entity.crocodile.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.crocodile.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.crocodile.hurt";
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.CROCODILE_SPAWN_EGG);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("CrocodileSitting", isSitting());
        nbt.setBoolean("Desert", isDesert());
        nbt.setBoolean("ForcedToSit", forcedSit);
        nbt.setInteger("BaskingStyle", baskingType);
        nbt.setInteger("BaskingTimer", baskingTimer);
        nbt.setInteger("SwimTimer", swimTimer);
        nbt.setInteger("StunTimer", getStunTicks());
        nbt.setBoolean("HasEgg", hasEgg());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setSitting(nbt.getBoolean("CrocodileSitting"));
        setDesert(nbt.getBoolean("Desert"));
        forcedSit = nbt.getBoolean("ForcedToSit");
        baskingType = nbt.getInteger("BaskingStyle");
        baskingTimer = nbt.getInteger("BaskingTimer");
        swimTimer = nbt.getInteger("SwimTimer");
        setStunTicks(nbt.getInteger("StunTimer"));
        setHasEgg(nbt.getBoolean("HasEgg"));
    }

    public boolean shouldStopMoving() {
        return animation == ANIMATION_DEATHROLL || isSitting() || getStunTicks() > 0;
    }

    public boolean shouldEnterWater() {
        if (riddenByEntity != null) return true;
        return getAttackTarget() == null && !isSitting()
            && baskingTimer <= 0
            && !shouldLeaveWater()
            && swimTimer <= -1000;
    }

    public boolean shouldLeaveWater() {
        if (riddenByEntity != null) return false;
        if (getAttackTarget() != null && !getAttackTarget().isInWater()) return true;
        return swimTimer > 600;
    }

    public boolean isDesert() {
        return getCrocodileFlag(FLAG_DESERT);
    }

    public void setDesert(boolean value) {
        setCrocodileFlag(FLAG_DESERT, value);
    }

    public boolean hasEgg() {
        return getCrocodileFlag(FLAG_HAS_EGG);
    }

    public void setHasEgg(boolean value) {
        setCrocodileFlag(FLAG_HAS_EGG, value);
    }

    public boolean isDigging() {
        return getCrocodileFlag(FLAG_DIGGING);
    }

    private void setDigging(boolean value) {
        setCrocodileFlag(FLAG_DIGGING, value);
    }

    public boolean isBesideClimbableBlock() {
        return getCrocodileFlag(FLAG_CLIMBING);
    }

    private void setBesideClimbableBlock(boolean value) {
        setCrocodileFlag(FLAG_CLIMBING, value);
    }

    public int getStunTicks() {
        return dataWatcher.getWatchableObjectInt(STUN_WATCHER);
    }

    public void setStunTicks(int ticks) {
        dataWatcher.updateObject(STUN_WATCHER, Integer.valueOf(Math.max(0, ticks)));
    }

    private boolean getCrocodileFlag(int flag) {
        return (dataWatcher.getWatchableObjectByte(FLAGS_WATCHER) & flag) != 0;
    }

    private void setCrocodileFlag(int flag, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS_WATCHER);
        dataWatcher.updateObject(FLAGS_WATCHER, Byte.valueOf((byte) (value ? flags | flag : flags & ~flag)));
    }

    public boolean isCrowned() {
        return hasCustomNameTag() && isCrownedName(getCustomNameTag());
    }

    static boolean isCrownedName(String value) {
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(value);
        if (name == null) return false;
        name = name.toLowerCase(java.util.Locale.ROOT);
        return name.contains("crown") || name.contains("king") || name.contains("rool");
    }

    static boolean isWithinMatingDistance(double distanceSquared) {
        return distanceSquared < 16;
    }

    static boolean isLungeContactTick(int tick) {
        return tick > 5 && tick < 9;
    }

    static boolean isDeathRollDamageTick(int tick) {
        return tick % 10 == 0;
    }

    static int lootCount(int baseRoll, int offset, int lootingBonus) {
        return Math.max(0, baseRoll + offset + lootingBonus);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value;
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
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    private final class MateGoal extends EntityAIBase {

        private EntityCrocodile mate;
        private int delay;

        MateGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInLove() || hasEgg()) return false;
            double best = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityCrocodile> nearby = worldObj
                .getEntitiesWithinAABB(EntityCrocodile.class, boundingBox.expand(8, 8, 8));
            for (EntityCrocodile candidate : nearby) {
                double distance = getDistanceSqToEntity(candidate);
                if (canMateWith(candidate) && distance < best) {
                    mate = candidate;
                    best = distance;
                }
            }
            return mate != null;
        }

        @Override
        public void startExecuting() {
            setSitting(false);
            baskingTimer = -100;
        }

        @Override
        public boolean continueExecuting() {
            return mate != null && mate.isEntityAlive() && mate.isInLove() && delay < 60 && !hasEgg();
        }

        @Override
        public void resetTask() {
            mate = null;
            delay = 0;
        }

        @Override
        public void updateTask() {
            setSitting(false);
            getLookHelper().setLookPositionWithEntity(mate, 10, getVerticalFaceSpeed());
            getNavigator().tryMoveToEntityLiving(mate, 1);
            // 1.7 navigation keeps two 2.15-wide mobs farther apart than modern navigation; four blocks preserves
            // the upstream mating outcome without requiring overlapping collision boxes.
            if (++delay >= 60 && isWithinMatingDistance(getDistanceSqToEntity(mate))) breed();
        }

        private void breed() {
            EntityPlayer breeder = func_146083_cb();
            if (breeder == null) breeder = mate.func_146083_cb();
            if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            setHasEgg(true);
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            for (int i = 0; i < 7; ++i) {
                worldObj.spawnParticle(
                    "heart",
                    posX + rand.nextFloat() * width * 2 - width,
                    posY + 0.5D + rand.nextFloat() * height,
                    posZ + rand.nextFloat() * width * 2 - width,
                    rand.nextGaussian() * 0.02D,
                    rand.nextGaussian() * 0.02D,
                    rand.nextGaussian() * 0.02D);
            }
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot")) {
                worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, rand.nextInt(7) + 1));
            }
        }
    }

    private final class LayEggGoal extends EntityAIBase {

        private int targetX;
        private int targetY;
        private int targetZ;
        private int searchCooldown;
        private int taskTicks;

        LayEggGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!hasEgg()) return false;
            if (searchCooldown > 0) {
                --searchCooldown;
                return false;
            }
            boolean found = findTarget();
            searchCooldown = found ? 20 : 100;
            return found;
        }

        @Override
        public boolean continueExecuting() {
            if (!hasEgg() || taskTicks >= 1200 || !isTargetValid()) return false;
            double reach = width + 0.5D;
            return getDistanceSq(targetX + 0.5D, targetY + 1, targetZ + 0.5D) <= reach * reach
                || !getNavigator().noPath();
        }

        @Override
        public void startExecuting() {
            taskTicks = 0;
            setSitting(false);
            baskingTimer = -100;
            getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY + 1, targetZ + 0.5D, 1);
        }

        @Override
        public void updateTask() {
            ++taskTicks;
            getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY + 1, targetZ + 0.5D, 1);
            double reach = width + 0.5D;
            if (!isInWater() && getDistanceSq(targetX + 0.5D, targetY + 1, targetZ + 0.5D) <= reach * reach) {
                if (worldObj.isAirBlock(targetX, targetY + 1, targetZ)
                    && BlockCrocodileEgg.isProperHabitat(worldObj, targetX, targetY, targetZ)) {
                    worldObj.playSoundEffect(
                        targetX + 0.5D,
                        targetY + 1,
                        targetZ + 0.5D,
                        "dig.sand",
                        0.3F,
                        0.9F + rand.nextFloat() * 0.2F);
                    worldObj.setBlock(targetX, targetY + 1, targetZ, ModBlocks.CROCODILE_EGG, 0, 3);
                    setHasEgg(false);
                    func_146082_f(null);
                }
                setDigging(false);
            }
        }

        @Override
        public void resetTask() {
            setDigging(false);
        }

        private boolean isTargetValid() {
            return worldObj.blockExists(targetX, targetY, targetZ)
                && worldObj.blockExists(targetX, targetY + 1, targetZ)
                && worldObj.isAirBlock(targetX, targetY + 1, targetZ)
                && BlockCrocodileEgg.isProperHabitat(worldObj, targetX, targetY, targetZ);
        }

        private boolean findTarget() {
            int baseX = MathHelper.floor_double(posX);
            int baseY = MathHelper.floor_double(boundingBox.minY) - 1;
            int baseZ = MathHelper.floor_double(posZ);
            double best = Double.MAX_VALUE;
            boolean found = false;
            for (int x = baseX - 16; x <= baseX + 16; ++x) {
                for (int z = baseZ - 16; z <= baseZ + 16; ++z) {
                    for (int y = baseY - 1; y <= baseY + 1; ++y) {
                        if (!worldObj.blockExists(x, y, z) || !worldObj.blockExists(x, y + 1, z)
                            || !worldObj.isAirBlock(x, y + 1, z)
                            || !BlockCrocodileEgg.isProperHabitat(worldObj, x, y, z)) continue;
                        double distance = getDistanceSq(x + 0.5D, y + 1, z + 0.5D);
                        if (distance < best) {
                            best = distance;
                            targetX = x;
                            targetY = y;
                            targetZ = z;
                            found = true;
                        }
                    }
                }
            }
            return found;
        }
    }

    private final class FindWaterGoal extends EntityAIBase {

        private int x;
        private int y;
        private int z;
        private int travelTicks;

        FindWaterGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!onGround || isInWater() || !shouldEnterWater() || getAttackTarget() == null && rand.nextInt(30) != 0)
                return false;
            int range = riddenByEntity == null ? 15 : 45;
            int baseX = MathHelper.floor_double(posX);
            int baseY = MathHelper.floor_double(posY);
            int baseZ = MathHelper.floor_double(posZ);
            for (int i = 0; i < 15; ++i) {
                int testX = baseX + rand.nextInt(range) - range / 2;
                int testZ = baseZ + rand.nextInt(range) - range / 2;
                int testY = baseY + 3;
                while (testY > 1 && worldObj.blockExists(testX, testY, testZ)
                    && worldObj.isAirBlock(testX, testY, testZ)) {
                    --testY;
                }
                if (worldObj.blockExists(testX, testY, testZ) && worldObj.getBlock(testX, testY, testZ)
                    .getMaterial() == Material.water) {
                    x = testX;
                    y = testY;
                    z = testZ;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void startExecuting() {
            travelTicks = 0;
            navigateTowardWater();
        }

        @Override
        public void updateTask() {
            ++travelTicks;
            if (getNavigator().noPath() && travelTicks % 10 == 0) navigateTowardWater();
        }

        @Override
        public boolean continueExecuting() {
            return travelTicks < 1200 && shouldEnterWater() && !isInWater();
        }

        private void navigateTowardWater() {
            net.minecraft.util.Vec3 water = net.minecraft.util.Vec3.createVectorHelper(x + 0.5D, y, z + 0.5D);
            if (getDistanceSq(x + 0.5D, y, z + 0.5D) > 196) {
                net.minecraft.util.Vec3 hop = net.minecraft.entity.ai.RandomPositionGenerator
                    .findRandomTargetBlockTowards(EntityCrocodile.this, 10, 7, water);
                if (hop != null) {
                    getNavigator().tryMoveToXYZ(hop.xCoord, hop.yCoord, hop.zCoord, 1);
                    return;
                }
            }
            getNavigator().tryMoveToXYZ(water.xCoord, water.yCoord, water.zCoord, 1);
        }
    }

    private final class LeaveWaterGoal extends EntityAIBase {

        private int x;
        private int y;
        private int z;

        LeaveWaterGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInWater() || !shouldLeaveWater() || getAttackTarget() == null && rand.nextInt(30) != 0) return false;
            return findLand();
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(x + 0.5D, y, z + 0.5D, 1);
        }

        @Override
        public void updateTask() {
            getNavigator().tryMoveToXYZ(x + 0.5D, y, z + 0.5D, 1);
            if (isCollidedHorizontally && isInWater()) {
                float yaw = rotationYaw * (float) Math.PI / 180;
                motionX += -MathHelper.sin(yaw) * 0.2F;
                motionY += 0.1D;
                motionZ += MathHelper.cos(yaw) * 0.2F;
            }
        }

        @Override
        public boolean continueExecuting() {
            return shouldLeaveWater() && !getNavigator().noPath();
        }

        private boolean findLand() {
            int baseX = MathHelper.floor_double(posX);
            int baseY = MathHelper.floor_double(posY);
            int baseZ = MathHelper.floor_double(posZ);
            for (int i = 0; i < 8; ++i) {
                int testX = baseX + rand.nextInt(47) - 23;
                int testZ = baseZ + rand.nextInt(47) - 23;
                for (int testY = baseY + 7; testY >= baseY - 7; --testY) {
                    if (!worldObj.blockExists(testX, testY, testZ) || !worldObj.blockExists(testX, testY + 2, testZ))
                        continue;
                    Block floor = worldObj.getBlock(testX, testY, testZ);
                    if (floor.getMaterial()
                        .isSolid() && worldObj.isAirBlock(testX, testY + 1, testZ)
                        && worldObj.isAirBlock(testX, testY + 2, testZ)
                        && !hasNearbyWater(testX, testY + 1, testZ)) {
                        x = testX;
                        y = testY + 1;
                        z = testZ;
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean hasNearbyWater(int centerX, int centerY, int centerZ) {
            for (int testX = centerX - 2; testX <= centerX + 2; ++testX) {
                for (int testY = centerY - 1; testY <= centerY; ++testY) {
                    for (int testZ = centerZ - 2; testZ <= centerZ + 2; ++testZ) {
                        if (worldObj.blockExists(testX, testY, testZ) && worldObj.getBlock(testX, testY, testZ)
                            .getMaterial() == Material.water) return true;
                    }
                }
            }
            return false;
        }
    }

    private final class CrocodileMeleeGoal extends net.minecraft.entity.ai.EntityAIAttackOnCollide {

        CrocodileMeleeGoal() {
            super(EntityCrocodile.this, 1, true);
        }

        @Override
        public boolean shouldExecute() {
            if (riddenByEntity != null || getStunTicks() > 0) return false;
            EntityLivingBase target = getAttackTarget();
            return target != null && target.isEntityAlive() && isInWater() && target.isInWater()
                || super.shouldExecute();
        }

        @Override
        public boolean continueExecuting() {
            if (riddenByEntity != null || getStunTicks() > 0) return false;
            EntityLivingBase target = getAttackTarget();
            return target != null && target.isEntityAlive() && isInWater() && target.isInWater()
                || super.continueExecuting();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = getAttackTarget();
            if (target != null && isInWater() && target.isInWater()) {
                getLookHelper().setLookPositionWithEntity(target, 30, 30);
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(target.posX, target.boundingBox.minY + target.height * 0.5D, target.posZ, 1);
                double distance = getDistanceSq(target.posX, target.boundingBox.minY, target.posZ);
                double reach = width * 2 * width * 2 + target.width;
                if (distance <= reach) attackEntityAsMob(target);
                return;
            }
            super.updateTask();
        }
    }

    private final class CrocodileWanderGoal extends EntityAIBase {

        private double targetX;
        private double targetY;
        private double targetZ;
        private int directTicks;

        CrocodileWanderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (riddenByEntity != null || isSitting()
                || getAttackTarget() != null
                || !isInWater() && !shouldEnterWater()
                || rand.nextInt(7) != 0) return false;
            if (hasHome() && !isWithinHomeDistanceCurrentPosition()) {
                net.minecraft.util.ChunkCoordinates home = getHomePosition();
                net.minecraft.util.Vec3 target = net.minecraft.entity.ai.RandomPositionGenerator
                    .findRandomTargetBlockTowards(
                        EntityCrocodile.this,
                        7,
                        3,
                        net.minecraft.util.Vec3.createVectorHelper(home.posX + 0.5D, home.posY, home.posZ + 0.5D));
                if (target != null) return setTarget(target.xCoord, target.yCoord, target.zCoord);
            }
            if (isInWater() && rand.nextFloat() < 0.3F && findSurfaceTarget()) return true;
            return findRandomWaterTarget();
        }

        private boolean findSurfaceTarget() {
            int x = MathHelper.floor_double(posX);
            int y = MathHelper.floor_double(posY);
            int z = MathHelper.floor_double(posZ);
            while (y < 255 && worldObj.blockExists(x, y, z)
                && worldObj.getBlock(x, y, z)
                    .getMaterial() == Material.water) {
                ++y;
            }
            return worldObj.blockExists(x, y + 1, z) && worldObj.isAirBlock(x, y, z)
                && worldObj.isAirBlock(x, y + 1, z)
                && worldObj.getBlock(x, y - 1, z)
                    .getMaterial() == Material.water
                && setTarget(x + 0.5D, y - 1, z + 0.5D);
        }

        private boolean findRandomWaterTarget() {
            int baseX = MathHelper.floor_double(posX);
            int baseY = MathHelper.floor_double(posY);
            int baseZ = MathHelper.floor_double(posZ);
            for (int i = 0; i < 16; ++i) {
                int horizontal = i == 0 ? 7 : 10;
                int vertical = i == 0 ? 3 : 7;
                int x = baseX + rand.nextInt(horizontal * 2 + 1) - horizontal;
                int y = baseY + rand.nextInt(vertical * 2 + 1) - vertical;
                int z = baseZ + rand.nextInt(horizontal * 2 + 1) - horizontal;
                if (worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
                    .getMaterial() == Material.water) return setTarget(x + 0.5D, y + 0.5D, z + 0.5D);
            }
            return false;
        }

        private boolean setTarget(double x, double y, double z) {
            targetX = x;
            targetY = y;
            targetZ = z;
            return true;
        }

        @Override
        public void startExecuting() {
            directTicks = 0;
            if (isInWater()) {
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(targetX, targetY, targetZ, 1);
            } else getNavigator().tryMoveToXYZ(targetX, targetY, targetZ, 1);
        }

        @Override
        public void updateTask() {
            ++directTicks;
            if (isInWater()) getMoveHelper().setMoveTo(targetX, targetY, targetZ, 1);
        }

        @Override
        public boolean continueExecuting() {
            if (!isInWater()) return !getNavigator().noPath();
            return directTicks < 100 && getDistanceSq(targetX, targetY, targetZ) > 2.25D;
        }
    }

    private final class AdultHurtByTargetGoal extends EntityAIHurtByTarget {

        private int lastBabyRevengeTimer;

        AdultHurtByTargetGoal() {
            super(EntityCrocodile.this, true);
        }

        @Override
        public boolean shouldExecute() {
            boolean hurt = super.shouldExecute();
            if (!hurt || !isChild()) return hurt;
            int revengeTimer = func_142015_aE();
            if (revengeTimer != lastBabyRevengeTimer) {
                lastBabyRevengeTimer = revengeTimer;
                EntityLivingBase attacker = getAITarget();
                if (attacker != null) {
                    @SuppressWarnings("unchecked")
                    List<EntityCrocodile> nearby = worldObj
                        .getEntitiesWithinAABB(EntityCrocodile.class, boundingBox.expand(15, 10, 15));
                    for (EntityCrocodile crocodile : nearby) {
                        if (!crocodile.isChild()) crocodile.setRevengeTarget(attacker);
                    }
                }
            }
            return false;
        }
    }

    private final class WildPlayerTargetGoal extends EntityAINearestTarget3D {

        WildPlayerTargetGoal() {
            super(EntityCrocodile.this, EntityPlayer.class, 80, false, true, null);
        }

        @Override
        public boolean shouldExecute() {
            return !isChild() && !isTamed()
                && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
                && super.shouldExecute();
        }
    }

    private final class WildPreyTargetGoal extends EntityAINearestTarget3D {

        WildPreyTargetGoal() {
            super(EntityCrocodile.this, EntityLivingBase.class, 180, false, true, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity input) {
                    return input instanceof EntityLivingBase && !(input instanceof EntityCrocodile)
                        && input.isEntityAlive()
                        && CrocodilePreyRegistry.isPrey((EntityLivingBase) input);
                }
            });
        }

        @Override
        public boolean shouldExecute() {
            return !isChild() && !isTamed() && super.shouldExecute();
        }
    }

    private final class TamedMonsterTargetGoal extends EntityAINearestTarget3D {

        TamedMonsterTargetGoal() {
            super(EntityCrocodile.this, EntityLivingBase.class, 180, false, true, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity input) {
                    return input instanceof EntityLivingBase && input instanceof IMob
                        && !(input instanceof EntityCreeper)
                        && input.isEntityAlive();
                }
            });
        }

        @Override
        public boolean shouldExecute() {
            return !isChild() && isTamed() && super.shouldExecute();
        }
    }
}
