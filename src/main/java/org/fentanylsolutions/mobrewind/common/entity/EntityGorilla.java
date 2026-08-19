/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaFoodRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public class EntityGorilla extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    public static final Animation ANIMATION_BREAKBLOCK_R = Animation.create(20);
    public static final Animation ANIMATION_BREAKBLOCK_L = Animation.create(20);
    public static final Animation ANIMATION_POUNDCHEST = Animation.create(40);
    public static final Animation ANIMATION_ATTACK = Animation.create(20);
    public static final int EATING_DURATION = 100;
    public static final int ATTACK_HIT_TICK = 10;
    public static final int FORAGE_BREAK_TICKS = 20;
    public static final int RANDOM_SIT_CHANCE = 1_500;
    public static final int RANDOM_POUND_CHANCE = 800;
    public static final double CARAVAN_TARGET_GAP = 2.4D;
    static final int FAILED_STARE_RETRY_CHECKS = 6;

    private static final int TRACE_TICKS = 1_200;
    private static final Animation[] ANIMATIONS = { ANIMATION_BREAKBLOCK_R, ANIMATION_BREAKBLOCK_L,
        ANIMATION_POUNDCHEST, ANIMATION_ATTACK };
    private static final int STATE_WATCHER = 20;
    private static final int FLAG_SILVERBACK = 1;
    private static final int FLAG_STANDING = 2;
    private static final int FLAG_SITTING = 4;
    private static final int FLAG_EATING = 8;

    public int maxStandTime = 75;
    public float prevStandProgress;
    public float prevSitProgress;
    public float standProgress;
    public float sitProgress;
    public boolean forcedSit;
    public int poundChestCooldown;

    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private int standingTime;
    private int sittingTime;
    private int maxSitTime = 75;
    private int eatingTime;
    private boolean hasSilverbackAttributes;
    private UUID bananaThrowerID;
    private EntityGorilla caravanHead;
    private EntityGorilla caravanTail;
    private final ForageGoal forageGoal;
    private boolean qaSuppressRandomPoses;

    public EntityGorilla(World world) {
        super(world);
        setSize(1.15F, 1.35F);
        stepHeight = 1.1F;
        forageGoal = new ForageGoal();
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATE_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(7);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.5D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
    }

    private void configureTasks() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new SitGoal());
        tasks.addTask(2, new MeleeGoal());
        tasks.addTask(2, new CaravanGoal(0.8D));
        tasks.addTask(3, new ChargeLookerGoal(1.6D));
        tasks.addTask(4, new TemptGoal());
        tasks.addTask(4, new RideParentGoal(1.25D));
        tasks.addTask(5, forageGoal);
        tasks.addTask(5, new EntityAIMate(this, 1));
        tasks.addTask(6, new GorillaStrollGoal());
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(8, new EntityAILookIdle(this));

        targetTasks.addTask(1, new SeekFoodGoal());
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        ItemStack held = getHeldItem();
        if (held != null && GorillaFoodRegistry.isFoodstuff(held)) {
            setEating(true);
            setSitting(true);
            setStanding(false);
        } else if (isEating()) {
            setEating(false);
            eatingTime = 0;
            if (!forcedSit) setSitting(false);
        }

        if (isEating()) updateEating();

        prevSitProgress = sitProgress;
        prevStandProgress = standProgress;
        sitProgress = approach(sitProgress, isSitting() ? 10 : 0);
        standProgress = approach(standProgress, isStanding() ? 10 : 0);

        updateBabyRidingState();
        updateTimedPoses();

        if (!worldObj.isRemote) {
            if (forcedSit && riddenByEntity == null && isTamed()) setSitting(true);
            updateRandomChestPound();
            updateAttackDamage();
            updateSilverbackAttributes();
            if (poundChestCooldown > 0) --poundChestCooldown;
        }

        AnimationHandler.INSTANCE.updateAnimations(this);
        if (isTraceGorilla() && ticksExisted <= TRACE_TICKS && (ticksExisted <= 5 || ticksExisted % 10 == 0)) {
            EntityLivingBase target = getAttackTarget();
            trace(
                "TICK",
                "pos=(" + posX
                    + ','
                    + posY
                    + ','
                    + posZ
                    + ") motion=("
                    + motionX
                    + ','
                    + motionY
                    + ','
                    + motionZ
                    + ") silverback="
                    + isSilverback()
                    + " baby="
                    + isChild()
                    + " tame="
                    + isTamed()
                    + " sitting="
                    + isSitting()
                    + " sitProgress="
                    + sitProgress
                    + " standing="
                    + isStanding()
                    + " standProgress="
                    + standProgress
                    + " eating="
                    + isEating()
                    + " eatingTime="
                    + eatingTime
                    + " held="
                    + stackName(getHeldItem())
                    + " animation="
                    + animationName()
                    + " animationTick="
                    + animationTick
                    + " riding="
                    + entityId(ridingEntity)
                    + " rider="
                    + entityId(riddenByEntity)
                    + " limb=("
                    + prevLimbSwingAmount
                    + ','
                    + limbSwingAmount
                    + ','
                    + limbSwing
                    + ") prevPos=("
                    + prevPosX
                    + ','
                    + prevPosY
                    + ','
                    + prevPosZ
                    + ')'
                    + " caravanHead="
                    + entityId(caravanHead)
                    + " target="
                    + entityId(target));
        }
    }

    private void updateEating() {
        ++eatingTime;
        ItemStack stack = getHeldItem();
        if (worldObj.isRemote && stack != null && !isLeafStack(stack)) spawnEatingParticles(stack);
        if (eatingTime % 5 == 0) playSound("random.eat", getSoundVolume(), getSoundPitch());
        if (worldObj.isRemote || eatingTime <= EATING_DURATION) return;

        if (stack != null) {
            heal(4);
            boolean tamed = false;
            if (!isTamed() && GorillaFoodRegistry.isTamingFood(stack) && bananaThrowerID != null) {
                if (shouldTameFromBanana()) {
                    setTamed(true);
                    func_152115_b(bananaThrowerID.toString());
                    worldObj.setEntityState(this, (byte) 7);
                    tamed = true;
                } else {
                    worldObj.setEntityState(this, (byte) 6);
                }
            }
            trace(
                "EAT_COMPLETE",
                "item=" + stackName(
                    stack) + " health=" + getHealth() + " tamed=" + tamed + " thrower=" + bananaThrowerID);
            Item item = stack.getItem();
            if (item.hasContainerItem(stack)) entityDropItem(item.getContainerItem(stack), 0);
            if (--stack.stackSize <= 0) setCurrentItemOrArmor(0, null);
        }
        bananaThrowerID = null;
        eatingTime = 0;
    }

    private void spawnEatingParticles(ItemStack stack) {
        String particle = "iconcrack_" + Item.getIdFromItem(stack.getItem()) + "_" + stack.getItemDamage();
        for (int i = 0; i < 3; ++i) {
            worldObj.spawnParticle(
                particle,
                posX + rand.nextFloat() * width - width * 0.5F,
                posY + height * 0.5F + rand.nextFloat() * height * 0.5F,
                posZ + rand.nextFloat() * width - width * 0.5F,
                rand.nextGaussian() * 0.02D,
                rand.nextGaussian() * 0.02D,
                rand.nextGaussian() * 0.02D);
        }
    }

    protected boolean shouldTameFromBanana() {
        return rand.nextFloat() < 0.3F;
    }

    private static boolean isLeafStack(ItemStack stack) {
        return stack != null && Block.getBlockFromItem(stack.getItem()) instanceof BlockLeavesBase;
    }

    private void updateBabyRidingState() {
        if (ridingEntity instanceof EntityGorilla) {
            if (!isChild()) {
                mountEntity(null);
            } else {
                EntityGorilla mount = (EntityGorilla) ridingEntity;
                prevRotationYaw = rotationYaw = mount.renderYawOffset;
                prevRotationYawHead = rotationYawHead = mount.renderYawOffset;
                prevRenderYawOffset = renderYawOffset = mount.renderYawOffset;
            }
        }
    }

    private void updateTimedPoses() {
        if (isStanding() && ++standingTime > maxStandTime) {
            setStanding(false);
            standingTime = 0;
            maxStandTime = 75 + rand.nextInt(50);
        }
        if (!forcedSit && isSitting() && ++sittingTime > maxSitTime) {
            setSitting(false);
            sittingTime = 0;
            maxSitTime = 75 + rand.nextInt(50);
        }
        if (!forcedSit && isSitting() && (getAttackTarget() != null || isStanding()) && !isEating()) {
            setSitting(false);
        }
        if (!qaSuppressRandomPoses && !worldObj.isRemote
            && animation == NO_ANIMATION
            && !isStanding()
            && !isSitting()
            && rand.nextInt(RANDOM_SIT_CHANCE) == 0) {
            maxSitTime = 300 + rand.nextInt(250);
            setSitting(true);
        }
        if (isSitting()) getNavigator().clearPathEntity();
    }

    private void updateRandomChestPound() {
        if (!qaSuppressRandomPoses && sitProgress == 0
            && poundChestCooldown <= 0
            && isSilverback()
            && rand.nextInt(RANDOM_POUND_CHANCE) == 0
            && animation == NO_ANIMATION
            && !isSitting()
            && getHeldItem() == null) startAnimation(ANIMATION_POUNDCHEST);
    }

    private void updateAttackDamage() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || animation != ANIMATION_ATTACK || animationTick != ATTACK_HIT_TICK) return;
        float yaw = rotationYaw * (float) Math.PI / 180;
        motionX += -MathHelper.sin(yaw) * 0.02F;
        motionZ += MathHelper.cos(yaw) * 0.02F;
        target.knockBack(this, 1, target.posX - posX, target.posZ - posZ);
        target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue());
        trace(
            "ATTACK_HIT",
            "target=" + target.getEntityId()
                + " damage="
                + getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue()
                + " distance="
                + getDistanceToEntity(target));
    }

    private void updateSilverbackAttributes() {
        if (!hasSilverbackAttributes && isSilverback() && !isChild()) {
            hasSilverbackAttributes = true;
            updateDimensions();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50);
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(10);
            heal(50);
            trace(
                "ATTRIBUTES",
                "silverback=true maxHealth=" + getMaxHealth()
                    + " damage="
                    + getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue()
                    + " size="
                    + width
                    + 'x'
                    + height);
        } else if (hasSilverbackAttributes && (!isSilverback() || isChild())) {
            hasSilverbackAttributes = false;
            updateDimensions();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
            // This value is intentionally 8 in the pinned reference after removing silverback status.
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8);
            heal(30);
            trace(
                "ATTRIBUTES",
                "silverback=false maxHealth=" + getMaxHealth()
                    + " damage="
                    + getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue()
                    + " size="
                    + width
                    + 'x'
                    + height);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!worldObj.isRemote && animation == NO_ANIMATION) startAnimation(ANIMATION_ATTACK);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof net.minecraft.entity.projectile.EntityArrow)) {
            amount = (amount + 1) / 2;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            if (player.capabilities.isCreativeMode || player.capabilities.disableDamage) target = null;
        }
        super.setAttackTarget(target);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag) return super.interact(player);

        if (isTamed() && GorillaFoodRegistry.isTamingFood(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                heal(5);
                consumeOne(player, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
            }
            return true;
        }

        if (super.interact(player)) return true;
        if (held != null && held.interactWithEntity(player, this)) return true;
        if (!isTamed() || !func_152114_e(player) || isBreedingItem(held)) return false;

        if (!worldObj.isRemote) {
            forcedSit = !isSitting();
            setSitting(forcedSit);
        }
        return true;
    }

    private static void consumeOne(EntityPlayer player, ItemStack stack) {
        if (player.capabilities.isCreativeMode || stack == null) return;
        if (--stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && GorillaFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityGorilla createChild(EntityAgeable other) {
        return new EntityGorilla(worldObj);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityGorilla && super.canMateWith(other);
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && super.canDespawn();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 8;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        int metadata = worldObj.getBlockMetadata(x, y - 1, z);
        return worldObj.getBlockLightValue(x, y, z) > 8
            && (below == Blocks.air || GorillaSpawnHabitatRegistry.isSubstrate(below, metadata))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        GorillaGroupData group;
        if (data instanceof GorillaGroupData) {
            group = (GorillaGroupData) data;
            setSilverback(group.spawned == 0);
            if (group.spawned > 0 && rand.nextFloat() < 0.05F) setGrowingAge(-24_000);
        } else {
            group = new GorillaGroupData();
            setSilverback(rand.nextBoolean());
        }
        ++group.spawned;
        super.onSpawnWithEgg(group);
        updateDimensions();
        return group;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Silverback", isSilverback());
        tag.setBoolean("Standing", isStanding());
        tag.setBoolean("GorillaSitting", isSitting());
        tag.setBoolean("ForcedToSit", forcedSit);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSilverback(tag.getBoolean("Silverback"));
        setStanding(tag.getBoolean("Standing"));
        setSitting(tag.getBoolean("GorillaSitting"));
        forcedSit = tag.getBoolean("ForcedToSit");
        updateDimensions();
    }

    @Override
    protected String getLivingSound() {
        return MobRewind.MODID + ":entity.gorilla.ambient";
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":entity.gorilla.hurt";
    }

    @Override
    protected String getDeathSound() {
        return MobRewind.MODID + ":entity.gorilla.hurt";
    }

    @Override
    protected float getSoundVolume() {
        return 1;
    }

    public void takeFood(EntityItem entityItem) {
        if (worldObj.isRemote || entityItem == null || !entityItem.isEntityAlive()) return;
        ItemStack source = entityItem.getEntityItem();
        if (!GorillaFoodRegistry.isFoodstuff(source)) return;

        ItemStack previous = getHeldItem();
        if (previous != null) entityDropItem(previous, 0);
        ItemStack single = source.copy();
        single.stackSize = 1;
        setCurrentItemOrArmor(0, single);

        bananaThrowerID = null;
        String throwerName = entityItem.func_145800_j();
        if (!isTamed() && GorillaFoodRegistry.isTamingFood(single) && throwerName != null) {
            EntityPlayer thrower = worldObj.getPlayerEntityByName(throwerName);
            if (thrower != null) bananaThrowerID = thrower.getUniqueID();
        }

        if (--source.stackSize <= 0) entityItem.setDead();
        else entityItem.setEntityItemStack(source);
        trace("ITEM_PICKUP", "item=" + stackName(single) + " thrower=" + bananaThrowerID);
    }

    public boolean isSilverback() {
        return hasState(FLAG_SILVERBACK);
    }

    public void setSilverback(boolean silverback) {
        setState(FLAG_SILVERBACK, silverback);
        updateDimensions();
    }

    public boolean isStanding() {
        return hasState(FLAG_STANDING);
    }

    public void setStanding(boolean standing) {
        setState(FLAG_STANDING, standing);
    }

    @Override
    public boolean isSitting() {
        return hasState(FLAG_SITTING);
    }

    @Override
    public void setSitting(boolean sitting) {
        setState(FLAG_SITTING, sitting);
    }

    public boolean isEating() {
        return hasState(FLAG_EATING);
    }

    public void setEating(boolean eating) {
        setState(FLAG_EATING, eating);
    }

    private boolean hasState(int flag) {
        return (dataWatcher.getWatchableObjectByte(STATE_WATCHER) & flag) != 0;
    }

    private void setState(int flag, boolean enabled) {
        byte state = dataWatcher.getWatchableObjectByte(STATE_WATCHER);
        byte updated = enabled ? (byte) (state | flag) : (byte) (state & ~flag);
        if (state != updated) dataWatcher.updateObject(STATE_WATCHER, Byte.valueOf(updated));
    }

    @Override
    public void setScaleForAge(boolean child) {
        super.setScaleForAge(child);
        if (dataWatcher != null) updateDimensions();
    }

    private void updateDimensions() {
        boolean baby = isChild();
        boolean large = isSilverback() && !baby;
        // EntityAgeable keeps a separate unscaled base size. Update that first, then reapply its age scale;
        // invoking Entity#setSize alone leaves the live bounding box on the previous dimensions.
        setSize(large ? 1.35F : 1.15F, large ? 1.95F : 1.35F);
        super.setScaleForAge(baby);
    }

    public static float calculateWidth(boolean silverback, boolean baby) {
        return (silverback && !baby ? 1.35F : 1.15F) * (baby ? 0.5F : 1);
    }

    public static float calculateHeight(boolean silverback, boolean baby) {
        return (silverback && !baby ? 1.95F : 1.35F) * (baby ? 0.5F : 1);
    }

    @Override
    public double getMountedYOffset() {
        return height * 0.65F * getGorillaScale() * (isSilverback() ? 0.75F : 1);
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        setSitting(false);
        if (riddenByEntity instanceof EntityGorilla) {
            EntityGorilla baby = (EntityGorilla) riddenByEntity;
            baby.setStanding(isStanding());
            baby.setSitting(isSitting());
            baby.renderYawOffset = renderYawOffset;
        }
        float radius = -0.03F * sitProgress - 0.03F * standProgress;
        float angle = renderYawOffset * (float) Math.PI / 180;
        double extraX = radius * MathHelper.sin((float) Math.PI + angle);
        double extraZ = radius * MathHelper.cos(angle);
        riddenByEntity.setPosition(
            posX + extraX,
            posY + getMountedYOffset()
                + (riddenByEntity instanceof EntityGorilla ? 0.14D : riddenByEntity.getYOffset()),
            posZ + extraZ);
    }

    public EntityGorilla getNearestSilverback(double distance) {
        AxisAlignedBB area = boundingBox.expand(distance, distance / 2, distance);
        @SuppressWarnings("unchecked")
        List<EntityGorilla> gorillas = worldObj.getEntitiesWithinAABB(EntityGorilla.class, area);
        return gorillas.stream()
            .filter(EntityGorilla::isSilverback)
            .min(Comparator.comparingDouble(this::getDistanceSqToEntity))
            .orElse(null);
    }

    public void leaveCaravan() {
        trace("CARAVAN_LEAVE", "head=" + entityId(caravanHead));
        if (caravanHead != null) caravanHead.caravanTail = null;
        caravanHead = null;
    }

    public void joinCaravan(EntityGorilla head) {
        caravanHead = head;
        head.caravanTail = this;
        trace("CARAVAN_JOIN", "head=" + entityId(head) + " distance=" + getDistanceToEntity(head));
    }

    public boolean hasCaravanTrail() {
        return caravanTail != null;
    }

    public boolean inCaravan() {
        return caravanHead != null;
    }

    public EntityGorilla getCaravanHead() {
        return caravanHead;
    }

    public float getGorillaScale() {
        return isChild() ? 0.5F : isSilverback() ? 1.3F : 1;
    }

    public boolean isDonkeyKong() {
        return isDonkeyKongName(getCommandSenderName());
    }

    public boolean isFunkyKong() {
        return isFunkyKongName(getCommandSenderName());
    }

    public static boolean isDonkeyKongName(String name) {
        if (name == null) return false;
        String normalized = name.toLowerCase(Locale.ROOT);
        return normalized.contains("donkey") && normalized.contains("kong") || normalized.equals("dk");
    }

    public static boolean isFunkyKongName(String name) {
        if (name == null) return false;
        String normalized = name.toLowerCase(Locale.ROOT);
        return normalized.contains("funky") && normalized.contains("kong");
    }

    public boolean isHarambe() {
        String name = getCommandSenderName();
        return name != null && name.toLowerCase(Locale.ROOT)
            .contains("harambe");
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.GORILLA_SPAWN_EGG);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
        trace("ANIMATION", "animation=" + animationName() + " animationTick=" + animationTick);
        if (animation == ANIMATION_POUNDCHEST) {
            maxStandTime = 45;
            setStanding(true);
        } else if (animation == ANIMATION_ATTACK) {
            maxStandTime = 10;
            setStanding(true);
        }
    }

    private void startAnimation(Animation animation) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, animation);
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

    private static float approach(float value, float target) {
        return value < target ? value + 1 : value > target ? value - 1 : value;
    }

    public boolean isTraceGorilla() {
        String name = getCustomNameTag();
        return MobRewind.isDebugMode() && name != null && name.startsWith("GorillaTrace");
    }

    private void trace(String event, String details) {
        if (isTraceGorilla()) MobRewind.LOG.info(
            "[GORILLATRACE17] {} side={} id={} name={} tick={} {}",
            event,
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            details);
    }

    private String animationName() {
        if (animation == ANIMATION_BREAKBLOCK_R) return "break_right";
        if (animation == ANIMATION_BREAKBLOCK_L) return "break_left";
        if (animation == ANIMATION_POUNDCHEST) return "pound_chest";
        if (animation == ANIMATION_ATTACK) return "attack";
        return "none";
    }

    private static int entityId(Entity entity) {
        return entity == null ? -1 : entity.getEntityId();
    }

    private static String stackName(ItemStack stack) {
        return stack == null ? "air" : Item.itemRegistry.getNameForObject(stack.getItem()) + "x" + stack.stackSize;
    }

    static boolean isLookingAt(EntityPlayer player, EntityGorilla gorilla) {
        Vec3 look = player.getLook(1)
            .normalize();
        Vec3 toward = Vec3.createVectorHelper(
            gorilla.posX - player.posX,
            gorilla.posY + gorilla.getEyeHeight() - (player.posY + player.getEyeHeight()),
            gorilla.posZ - player.posZ);
        double distance = toward.lengthVector();
        if (distance < 1.0E-5D) return true;
        toward = toward.normalize();
        return look.dotProduct(toward) > 1 - 0.025D / distance && player.canEntityBeSeen(gorilla);
    }

    static boolean canPursueFoodDistraction(boolean inLove) {
        return !inLove;
    }

    private final class SitGoal extends EntityAIBase {

        SitGoal() {
            setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            return isSitting();
        }

        @Override
        public boolean continueExecuting() {
            return isSitting();
        }

        @Override
        public void startExecuting() {
            getNavigator().clearPathEntity();
        }
    }

    private final class MeleeGoal extends EntityAIAttackOnCollide {

        MeleeGoal() {
            super(EntityGorilla.this, 1.2D, true);
        }
    }

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!canPursueFoodDistraction(isInLove())) return false;
            player = worldObj.getClosestPlayerToEntity(EntityGorilla.this, 10);
            return player != null && GorillaFoodRegistry.isTamingFood(player.getHeldItem());
        }

        @Override
        public boolean continueExecuting() {
            return canPursueFoodDistraction(isInLove()) && player != null
                && player.isEntityAlive()
                && getDistanceSqToEntity(player) <= 100
                && GorillaFoodRegistry.isTamingFood(player.getHeldItem());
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

    private final class SeekFoodGoal extends EntityAIBase {

        private EntityItem target;

        SeekFoodGoal() {
            setMutexBits(3);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (!canPursueFoodDistraction(isInLove()) || getHeldItem() != null || isSitting() || rand.nextInt(10) != 0)
                return false;
            List<EntityItem> items = worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(16, 4, 16));
            target = items.stream()
                .filter(Entity::isEntityAlive)
                .filter(item -> GorillaFoodRegistry.isFoodstuff(item.getEntityItem()))
                .min(Comparator.comparingDouble(EntityGorilla.this::getDistanceSqToEntity))
                .orElse(null);
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return canPursueFoodDistraction(isInLove()) && target != null
                && target.isEntityAlive()
                && getHeldItem() == null
                && GorillaFoodRegistry.isFoodstuff(target.getEntityItem())
                && (getDistanceSqToEntity(target) < 2.25D || !getNavigator().noPath());
        }

        @Override
        public void resetTask() {
            target = null;
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(target, 30, getVerticalFaceSpeed());
            getNavigator().tryMoveToEntityLiving(target, 1.1D);
            if (getDistanceSqToEntity(target) < 2.25D) takeFood(target);
        }
    }

    private final class RideParentGoal extends EntityAIBase {

        private final double speed;
        private EntityGorilla parent;
        private int delay;

        RideParentGoal(double speed) {
            this.speed = speed;
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (!isChild() || ridingEntity != null) return false;
            List<EntityGorilla> gorillas = worldObj
                .getEntitiesWithinAABB(EntityGorilla.class, boundingBox.expand(8, 4, 8));
            parent = gorillas.stream()
                .filter(gorilla -> !gorilla.isChild() && gorilla.riddenByEntity == null)
                .min(Comparator.comparingDouble(EntityGorilla.this::getDistanceSqToEntity))
                .orElse(null);
            return parent != null && getDistanceSqToEntity(parent) >= 2;
        }

        @Override
        public boolean continueExecuting() {
            if (!isChild() || parent == null || !parent.isEntityAlive() || parent.riddenByEntity != null) return false;
            double distance = getDistanceSqToEntity(parent);
            return distance >= 2 && distance <= 256 && ridingEntity != parent;
        }

        @Override
        public void startExecuting() {
            delay = 0;
        }

        @Override
        public void resetTask() {
            parent = null;
        }

        @Override
        public void updateTask() {
            if (--delay <= 0) {
                delay = 10;
                getNavigator().tryMoveToEntityLiving(parent, speed);
            }
            if (getDistanceToEntity(parent) < 2) {
                mountEntity(parent);
                trace("RIDE_MOUNT", "parent=" + entityId(parent) + " distance=" + getDistanceToEntity(parent));
                parent = null;
            }
        }
    }

    private final class GorillaStrollGoal extends ModernRandomStrollGoal {

        GorillaStrollGoal() {
            super(EntityGorilla.this, 0.8D, 120, 10, 7);
        }

        @Override
        protected int getExecutionChance() {
            // Modern intervals 10/120 translate to legacy goal-selector polling intervals 4/40.
            return isSilverback() ? 4 : 40;
        }
    }

    private final class ChargeLookerGoal extends EntityAIBase {

        private final double speed;
        private EntityPlayer starer;
        private int runDelay;

        ChargeLookerGoal(double speed) {
            this.speed = speed;
            setMutexBits(3);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (!isSilverback() || isTamed() || runDelay-- != 0) return false;
            List<EntityPlayer> players = worldObj
                .getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(20, 20, 20));
            starer = players.stream()
                .filter(player -> player.isEntityAlive() && isLookingAt(player, EntityGorilla.this))
                .min(Comparator.comparingDouble(EntityGorilla.this::getDistanceSqToEntity))
                .orElse(null);
            // Both the modern and legacy goal selectors poll can-use goals every three ticks. The reference's
            // 100-299-check delay after a miss therefore leaves a player waiting 15-45 seconds if they begin looking
            // just after the first scan. Keep its long post-display cooldown, but retry a failed acquisition promptly.
            runDelay = starer == null ? FAILED_STARE_RETRY_CHECKS : 100 + rand.nextInt(200);
            trace(
                "STARE_SCAN",
                "players=" + players.size()
                    + " acquired="
                    + (starer == null ? "none" : starer.getCommandSenderName())
                    + " distance="
                    + (starer == null ? -1 : getDistanceToEntity(starer)));
            return starer != null;
        }

        @Override
        public boolean continueExecuting() {
            return starer != null && isEntityAlive();
        }

        @Override
        public void resetTask() {
            trace(
                "STARE_STOP",
                "player=" + (starer == null ? "none" : starer.getCommandSenderName())
                    + " animation="
                    + animationName()
                    + " animationTick="
                    + animationTick);
            starer = null;
            setSprinting(false);
            runDelay = 300 + rand.nextInt(200);
        }

        @Override
        public void updateTask() {
            setSitting(false);
            poundChestCooldown = 50;
            if (getDistanceToEntity(starer) > 1 + starer.width + width) {
                getNavigator().tryMoveToEntityLiving(starer, speed);
                setSprinting(!isSitting() && !isStanding());
                return;
            }
            getNavigator().clearPathEntity();
            getLookHelper().setLookPositionWithEntity(starer, 180, 30);
            setSprinting(false);
            if (animation == NO_ANIMATION) startAnimation(ANIMATION_POUNDCHEST);
            if (animation == ANIMATION_POUNDCHEST && animationTick >= 10) resetTask();
        }
    }

    private final class CaravanGoal extends EntityAIBase {

        private double speed;
        private int distanceCheck;

        CaravanGoal(double speed) {
            this.speed = speed;
            setMutexBits(1);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (isSilverback() || inCaravan() || isSitting()) return false;
            List<EntityGorilla> gorillas = worldObj
                .getEntitiesWithinAABB(EntityGorilla.class, boundingBox.expand(15, 7.5D, 15));
            EntityGorilla candidate = nearestCaravanEnd(gorillas);
            if (candidate == null) candidate = nearestFreeSilverback(gorillas);
            if (candidate == null || getDistanceSqToEntity(candidate) < 2
                || !candidate.isSilverback() && !firstIsSilverback(candidate, 1)) return false;
            joinCaravan(candidate);
            return true;
        }

        @Override
        public boolean continueExecuting() {
            if (isSitting() || !inCaravan()
                || !caravanHead.isEntityAlive()
                || !firstIsSilverback(EntityGorilla.this, 0)) {
                return false;
            }
            double distance = getDistanceSqToEntity(caravanHead);
            if (distance > 676) {
                if (speed <= 1.5D) {
                    speed *= 1.2D;
                    distanceCheck = 40;
                    return true;
                }
                if (distanceCheck == 0) return false;
            }
            if (distanceCheck > 0) --distanceCheck;
            return true;
        }

        @Override
        public void resetTask() {
            leaveCaravan();
            speed = 1.5D;
        }

        @Override
        public void updateTask() {
            if (!inCaravan() || isSitting()) return;
            double distance = getDistanceToEntity(caravanHead);
            double dx = caravanHead.posX - posX;
            double dy = caravanHead.posY - posY;
            double dz = caravanHead.posZ - posZ;
            double length = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-5D) return;
            double scale = Math.max(distance - CARAVAN_TARGET_GAP, 0) / length;
            double targetX = posX + dx * scale;
            double targetY = posY + dy * scale;
            double targetZ = posZ + dz * scale;
            if (distance <= CARAVAN_TARGET_GAP) {
                getNavigator().clearPathEntity();
                return;
            }
            if (distance <= 6 && canEntityBeSeen(caravanHead)) {
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(targetX, targetY, targetZ, speed);
            } else if (getNavigator().noPath()) {
                getNavigator().tryMoveToXYZ(targetX, targetY, targetZ, speed);
            }
            if (ticksExisted <= TRACE_TICKS && ticksExisted % 10 == 0) {
                trace(
                    "CARAVAN_PATH",
                    "head=" + entityId(caravanHead)
                        + " distance="
                        + distance
                        + " speed="
                        + speed
                        + " target=("
                        + targetX
                        + ','
                        + targetY
                        + ','
                        + targetZ
                        + ')');
            }
        }

        private EntityGorilla nearestCaravanEnd(List<EntityGorilla> gorillas) {
            return gorillas.stream()
                .filter(gorilla -> gorilla != EntityGorilla.this && gorilla.inCaravan() && !gorilla.hasCaravanTrail())
                .min(Comparator.comparingDouble(EntityGorilla.this::getDistanceSqToEntity))
                .orElse(null);
        }

        private EntityGorilla nearestFreeSilverback(List<EntityGorilla> gorillas) {
            return gorillas.stream()
                .filter(
                    gorilla -> gorilla != EntityGorilla.this && gorilla.isSilverback() && !gorilla.hasCaravanTrail())
                .min(Comparator.comparingDouble(EntityGorilla.this::getDistanceSqToEntity))
                .orElse(null);
        }

        private boolean firstIsSilverback(EntityGorilla gorilla, int depth) {
            if (depth > 8) return false;
            if (!gorilla.inCaravan()) return false;
            if (gorilla.caravanHead.isSilverback()) return true;
            return firstIsSilverback(gorilla.caravanHead, depth + 1);
        }
    }

    private final class ForageGoal extends EntityAIBase {

        private int targetX;
        private int targetY;
        private int targetZ;
        private int idleAtLeaves;
        private int searchCooldown;
        private int travelTicks;
        private boolean hasTarget;

        ForageGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (isChild() || getHeldItem() != null || --searchCooldown > 0) return false;
            searchCooldown = 200 + rand.nextInt(200);
            hasTarget = findTarget();
            return hasTarget;
        }

        @Override
        public boolean continueExecuting() {
            return hasTarget && !isChild() && getHeldItem() == null && travelTicks < 1_200 && isTargetValid();
        }

        @Override
        public void startExecuting() {
            idleAtLeaves = 0;
            travelTicks = 0;
            getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 1);
            trace("FORAGE_START", "target=(" + targetX + ',' + targetY + ',' + targetZ + ')');
        }

        @Override
        public void resetTask() {
            hasTarget = false;
            idleAtLeaves = 0;
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            ++travelTicks;
            double dx = targetX + 0.5D - posX;
            double dz = targetZ + 0.5D - posZ;
            if (dx * dx + dz * dz >= 4) {
                if (travelTicks % 20 == 0) getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 1);
                return;
            }
            if (Math.abs(posY - targetY) > 3) return;

            getLookHelper().setLookPosition(targetX + 0.5D, targetY, targetZ + 0.5D, 30, getVerticalFaceSpeed());
            if (posY + 2 < targetY) {
                if (animation == NO_ANIMATION) startBreakAnimation();
                maxStandTime = 60;
                setStanding(true);
            } else if (animation == NO_ANIMATION) {
                startBreakAnimation();
            }
            if (idleAtLeaves++ >= FORAGE_BREAK_TICKS) breakTarget();
            else if (idleAtLeaves == 1 || idleAtLeaves == FORAGE_BREAK_TICKS) {
                trace(
                    "FORAGE_REACHED",
                    "target=(" + targetX
                        + ','
                        + targetY
                        + ','
                        + targetZ
                        + ") idle="
                        + idleAtLeaves
                        + " dy="
                        + Math.abs(posY - targetY));
            }
        }

        private void startBreakAnimation() {
            startAnimation(rand.nextBoolean() ? ANIMATION_BREAKBLOCK_L : ANIMATION_BREAKBLOCK_R);
        }

        private boolean findTarget() {
            int originX = MathHelper.floor_double(posX);
            int originY = MathHelper.floor_double(posY);
            int originZ = MathHelper.floor_double(posZ);
            int xBias = rand.nextBoolean() ? 1 : -1;
            int zBias = rand.nextBoolean() ? 1 : -1;
            for (int radius = 0; radius <= 32; ++radius) {
                for (int xOffset = -radius; xOffset <= radius; ++xOffset) {
                    for (int zEdge = -1; zEdge <= 1; zEdge += 2) {
                        int zOffset = radius * zEdge;
                        if (validAt(originX + xOffset * xBias, originY, originZ + zOffset * zBias)) return true;
                    }
                }
                for (int zOffset = -radius + 1; zOffset < radius; ++zOffset) {
                    for (int xEdge = -1; xEdge <= 1; xEdge += 2) {
                        if (validAt(originX + radius * xEdge * xBias, originY, originZ + zOffset * zBias)) return true;
                    }
                }
            }
            return false;
        }

        private boolean validAt(int x, int originY, int z) {
            for (int yOffset = -3; yOffset <= 3; ++yOffset) {
                int y = originY + yOffset;
                Block block = worldObj.getBlock(x, y, z);
                int metadata = worldObj.getBlockMetadata(x, y, z);
                if (GorillaBreakableRegistry.isBreakable(block, metadata)) {
                    targetX = x;
                    targetY = y;
                    targetZ = z;
                    return true;
                }
            }
            return false;
        }

        private boolean isTargetValid() {
            return GorillaBreakableRegistry.isBreakable(
                worldObj.getBlock(targetX, targetY, targetZ),
                worldObj.getBlockMetadata(targetX, targetY, targetZ));
        }

        private void breakTarget() {
            if (!worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) return;
            Block block = worldObj.getBlock(targetX, targetY, targetZ);
            int metadata = worldObj.getBlockMetadata(targetX, targetY, targetZ);
            if (!GorillaBreakableRegistry.isBreakable(block, metadata)) {
                resetTask();
                return;
            }
            worldObj.setBlockToAir(targetX, targetY, targetZ);
            trace(
                "FORAGE_BREAK",
                "target=(" + targetX
                    + ','
                    + targetY
                    + ','
                    + targetZ
                    + ") block="
                    + Block.blockRegistry.getNameForObject(block)
                    + " metadata="
                    + metadata
                    + " bananaEligible="
                    + GorillaBreakableRegistry.dropsBananas(block, metadata));
            Item item = Item.getItemFromBlock(block);
            if (item != null) spawnForageDrop(new ItemStack(item, 1, metadata));
            if (GorillaBreakableRegistry.dropsBananas(block, metadata) && rand.nextInt(30) == 0) {
                spawnForageDrop(new ItemStack(ModItems.BANANA));
            }
            resetTask();
        }

        private void spawnForageDrop(ItemStack stack) {
            EntityItem item = new EntityItem(
                worldObj,
                targetX + rand.nextFloat(),
                targetY + rand.nextFloat(),
                targetZ + rand.nextFloat(),
                stack);
            item.delayBeforeCanPickup = 10;
            worldObj.spawnEntityInWorld(item);
        }
    }

    // Debug QA hooks are package-private so release gameplay cannot invoke them through an API.
    void setHeldFoodForQa(ItemStack stack) {
        setCurrentItemOrArmor(0, stack);
    }

    void suppressRandomPosesForQa() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Gorilla QA hooks require debug mode");
        qaSuppressRandomPoses = true;
    }

    int getEatingTimeForQa() {
        return eatingTime;
    }

    boolean hasSilverbackAttributesForQa() {
        return hasSilverbackAttributes;
    }

    UUID getBananaThrowerForQa() {
        return bananaThrowerID;
    }

    void forceForageTargetForQa(int x, int y, int z) {
        tasks.removeTask(forageGoal);
        forageGoal.targetX = x;
        forageGoal.targetY = y;
        forageGoal.targetZ = z;
        forageGoal.hasTarget = true;
        forageGoal.startExecuting();
    }

    void tickForcedForageForQa() {
        if (forageGoal.hasTarget) forageGoal.updateTask();
    }

    private static final class GorillaGroupData implements IEntityLivingData {

        private int spawned;
    }
}
