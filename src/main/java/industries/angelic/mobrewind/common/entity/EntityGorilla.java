/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.Comparator;
import java.util.EnumSet;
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

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.gorilla.GorillaBreakableRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaFoodRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaSpawnHabitatRegistry;
import industries.angelic.mobrewind.common.item.ModItems;

public class EntityGorilla extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    public static final Behavior<EntityGorilla> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityGorilla>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true))
                .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                .build(),
            ModernGoals.<EntityGorilla>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "sit", SitGoal::new)
                .add(2, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.2D, true))
                .add(2, "caravan", p -> new CaravanGoal(p, 0.8D))
                .add(3, "chargeLooker", p -> new ChargeLookerGoal(p, 1.6D))
                // Alex's Mobs' CreatureAITargetItems, among the goals here so it doesn't steer beside them.
                .add(4, "seekFood", SeekFoodGoal::new)
                .add(4, "tempt", TemptGoal::new)
                .add(4, "rideParent", p -> new RideParentGoal(p, 1.25D))
                .add(5, "forage", ForageGoal::new)
                .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                // Alex's Mobs' AIWalkIdle: a silverback wanders about every 10 ticks, the rest every 120.
                .add(6, "walkIdle", p -> new RandomStrollGoal<EntityGorilla>(p, NAV, 0.8D, 120) {

                    @Override
                    protected int chance() {
                        return reducedTickDelay(mob.isSilverback() ? 10 : 120);
                    }
                })
                .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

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
    private boolean qaSuppressRandomPoses;

    public EntityGorilla(World world) {
        super(world);
        setSize(1.15F, 1.35F);
        stepHeight = 1.1F;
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

    private static final class SitGoal extends ModernGoal<EntityGorilla> {

        SitGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isSitting();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isSitting();
        }

        @Override
        public void start() {
            navigation().stop();
        }
    }

    private static final class TemptGoal extends ModernGoal<EntityGorilla> {

        private EntityPlayer player;

        TemptGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!canPursueFoodDistraction(mob.isInLove())) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && GorillaFoodRegistry.isTamingFood(player.getHeldItem());
        }

        @Override
        public boolean canContinueToUse() {
            return canPursueFoodDistraction(mob.isInLove()) && player != null
                && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) <= 100
                && GorillaFoodRegistry.isTamingFood(player.getHeldItem());
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            lookControl().setLookAt(player, 30, mob.getVerticalFaceSpeed());
            if (mob.getDistanceSqToEntity(player) < 6.25D) navigation().stop();
            else navigation().moveTo(player, 1.1D);
        }
    }

    private static final class SeekFoodGoal extends ModernGoal<EntityGorilla> {

        private EntityItem target;

        SeekFoodGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean canUse() {
            if (!canPursueFoodDistraction(mob.isInLove()) || mob.getHeldItem() != null
                || mob.isSitting()
                || random().nextInt(10) != 0) return false;
            List<EntityItem> items = mob.worldObj
                .getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(16, 4, 16));
            target = items.stream()
                .filter(Entity::isEntityAlive)
                .filter(item -> GorillaFoodRegistry.isFoodstuff(item.getEntityItem()))
                .min(Comparator.comparingDouble(mob::getDistanceSqToEntity))
                .orElse(null);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canPursueFoodDistraction(mob.isInLove()) && target != null
                && target.isEntityAlive()
                && mob.getHeldItem() == null
                && GorillaFoodRegistry.isFoodstuff(target.getEntityItem())
                && (mob.getDistanceSqToEntity(target) < 2.25D || !navigation().isDone());
        }

        @Override
        public void stop() {
            target = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            lookControl().setLookAt(target, 30, mob.getVerticalFaceSpeed());
            navigation().moveTo(target, 1.1D);
            if (mob.getDistanceSqToEntity(target) < 2.25D) mob.takeFood(target);
        }
    }

    private static final class RideParentGoal extends ModernGoal<EntityGorilla> {

        private final double speed;
        private EntityGorilla parent;
        private int delay;

        RideParentGoal(String path, double speed) {
            super(path, NAV);
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean canUse() {
            if (!mob.isChild() || mob.ridingEntity != null) return false;
            List<EntityGorilla> gorillas = mob.worldObj
                .getEntitiesWithinAABB(EntityGorilla.class, mob.boundingBox.expand(8, 4, 8));
            parent = gorillas.stream()
                .filter(gorilla -> !gorilla.isChild() && gorilla.riddenByEntity == null)
                .min(Comparator.comparingDouble(mob::getDistanceSqToEntity))
                .orElse(null);
            return parent != null && mob.getDistanceSqToEntity(parent) >= 2;
        }

        @Override
        public boolean canContinueToUse() {
            if (!mob.isChild() || parent == null || !parent.isEntityAlive() || parent.riddenByEntity != null)
                return false;
            double distance = mob.getDistanceSqToEntity(parent);
            return distance >= 2 && distance <= 256 && mob.ridingEntity != parent;
        }

        @Override
        public void start() {
            delay = 0;
        }

        @Override
        public void stop() {
            parent = null;
        }

        @Override
        public void tick() {
            if (--delay <= 0) {
                delay = 10;
                navigation().moveTo(parent, speed);
            }
            if (mob.getDistanceToEntity(parent) < 2) {
                mob.mountEntity(parent);
                mob.trace(
                    "RIDE_MOUNT",
                    "parent=" + mob.entityId(parent) + " distance=" + mob.getDistanceToEntity(parent));
                parent = null;
            }
        }
    }

    private static final class ChargeLookerGoal extends ModernGoal<EntityGorilla> {

        private final double speed;
        private EntityPlayer starer;
        private int runDelay;

        ChargeLookerGoal(String path, double speed) {
            super(path, NAV);
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean canUse() {
            if (!mob.isSilverback() || mob.isTamed() || runDelay-- != 0) return false;
            List<EntityPlayer> players = mob.worldObj
                .getEntitiesWithinAABB(EntityPlayer.class, mob.boundingBox.expand(20, 20, 20));
            starer = players.stream()
                .filter(player -> player.isEntityAlive() && isLookingAt(player, mob))
                .min(Comparator.comparingDouble(mob::getDistanceSqToEntity))
                .orElse(null);
            // Both the modern and legacy goal selectors poll can-use goals every three ticks. The reference's
            // 100-299-check delay after a miss therefore leaves a player waiting 15-45 seconds if they begin looking
            // just after the first scan. Keep its long post-display cooldown, but retry a failed acquisition promptly.
            runDelay = starer == null ? FAILED_STARE_RETRY_CHECKS : 100 + random().nextInt(200);
            mob.trace(
                "STARE_SCAN",
                "players=" + players.size()
                    + " acquired="
                    + (starer == null ? "none" : starer.getCommandSenderName())
                    + " distance="
                    + (starer == null ? -1 : mob.getDistanceToEntity(starer)));
            return starer != null;
        }

        @Override
        public boolean canContinueToUse() {
            return starer != null && mob.isEntityAlive();
        }

        @Override
        public void stop() {
            mob.trace(
                "STARE_STOP",
                "player=" + (starer == null ? "none" : starer.getCommandSenderName())
                    + " mob.animation="
                    + mob.animationName()
                    + " mob.animationTick="
                    + mob.animationTick);
            starer = null;
            mob.setSprinting(false);
            runDelay = 300 + random().nextInt(200);
        }

        @Override
        public void tick() {
            mob.setSitting(false);
            mob.poundChestCooldown = 50;
            if (mob.getDistanceToEntity(starer) > 1 + starer.width + mob.width) {
                navigation().moveTo(starer, speed);
                mob.setSprinting(!mob.isSitting() && !mob.isStanding());
                return;
            }
            navigation().stop();
            lookControl().setLookAt(starer, 180, 30);
            mob.setSprinting(false);
            if (mob.animation == NO_ANIMATION) mob.startAnimation(ANIMATION_POUNDCHEST);
            if (mob.animation == ANIMATION_POUNDCHEST && mob.animationTick >= 10) stop();
        }
    }

    private static final class CaravanGoal extends ModernGoal<EntityGorilla> {

        private double speed;
        private int distanceCheck;

        CaravanGoal(String path, double speed) {
            super(path, NAV);
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean canUse() {
            if (mob.isSilverback() || mob.inCaravan() || mob.isSitting()) return false;
            List<EntityGorilla> gorillas = mob.worldObj
                .getEntitiesWithinAABB(EntityGorilla.class, mob.boundingBox.expand(15, 7.5D, 15));
            EntityGorilla candidate = nearestCaravanEnd(gorillas);
            if (candidate == null) candidate = nearestFreeSilverback(gorillas);
            if (candidate == null || mob.getDistanceSqToEntity(candidate) < 2
                || !candidate.isSilverback() && !firstIsSilverback(candidate, 1)) return false;
            mob.joinCaravan(candidate);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (mob.isSitting() || !mob.inCaravan() || !mob.caravanHead.isEntityAlive() || !firstIsSilverback(mob, 0)) {
                return false;
            }
            double distance = mob.getDistanceSqToEntity(mob.caravanHead);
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
        public void stop() {
            mob.leaveCaravan();
            speed = 1.5D;
        }

        @Override
        public void tick() {
            if (!mob.inCaravan() || mob.isSitting()) return;
            double distance = mob.getDistanceToEntity(mob.caravanHead);
            double dx = mob.caravanHead.posX - mob.posX;
            double dy = mob.caravanHead.posY - mob.posY;
            double dz = mob.caravanHead.posZ - mob.posZ;
            double length = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-5D) return;
            double scale = Math.max(distance - CARAVAN_TARGET_GAP, 0) / length;
            double targetX = mob.posX + dx * scale;
            double targetY = mob.posY + dy * scale;
            double targetZ = mob.posZ + dz * scale;
            if (distance <= CARAVAN_TARGET_GAP) {
                navigation().stop();
                return;
            }
            if (distance <= 6 && mob.canEntityBeSeen(mob.caravanHead)) {
                navigation().stop();
                moveControl().setWantedPosition(targetX, targetY, targetZ, speed);
            } else if (navigation().isDone()) {
                navigation().moveTo(targetX, targetY, targetZ, speed);
            }
            if (mob.ticksExisted <= TRACE_TICKS && mob.ticksExisted % 10 == 0) {
                mob.trace(
                    "CARAVAN_PATH",
                    "head=" + mob.entityId(mob.caravanHead)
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
                .filter(gorilla -> gorilla != mob && gorilla.inCaravan() && !gorilla.hasCaravanTrail())
                .min(Comparator.comparingDouble(mob::getDistanceSqToEntity))
                .orElse(null);
        }

        private EntityGorilla nearestFreeSilverback(List<EntityGorilla> gorillas) {
            return gorillas.stream()
                .filter(gorilla -> gorilla != mob && gorilla.isSilverback() && !gorilla.hasCaravanTrail())
                .min(Comparator.comparingDouble(mob::getDistanceSqToEntity))
                .orElse(null);
        }

        private boolean firstIsSilverback(EntityGorilla gorilla, int depth) {
            if (depth > 8) return false;
            if (!gorilla.inCaravan()) return false;
            if (gorilla.caravanHead.isSilverback()) return true;
            return firstIsSilverback(gorilla.caravanHead, depth + 1);
        }
    }

    private static final class ForageGoal extends ModernGoal<EntityGorilla> {

        private int targetX;
        private int targetY;
        private int targetZ;
        private int idleAtLeaves;
        private int searchCooldown;
        private int travelTicks;
        private boolean hasTarget;

        ForageGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.isChild() || mob.getHeldItem() != null || --searchCooldown > 0) return false;
            searchCooldown = 200 + random().nextInt(200);
            hasTarget = findTarget();
            return hasTarget;
        }

        @Override
        public boolean canContinueToUse() {
            return hasTarget && !mob.isChild() && mob.getHeldItem() == null && travelTicks < 1_200 && isTargetValid();
        }

        @Override
        public void start() {
            idleAtLeaves = 0;
            travelTicks = 0;
            navigation().moveTo(targetX + 0.5D, targetY, targetZ + 0.5D, 1);
            mob.trace("FORAGE_START", "target=(" + targetX + ',' + targetY + ',' + targetZ + ')');
        }

        @Override
        public void stop() {
            hasTarget = false;
            idleAtLeaves = 0;
            navigation().stop();
        }

        @Override
        public void tick() {
            ++travelTicks;
            double dx = targetX + 0.5D - mob.posX;
            double dz = targetZ + 0.5D - mob.posZ;
            if (dx * dx + dz * dz >= 4) {
                if (travelTicks % 20 == 0) navigation().moveTo(targetX + 0.5D, targetY, targetZ + 0.5D, 1);
                return;
            }
            if (Math.abs(mob.posY - targetY) > 3) return;

            lookControl().setLookAt(targetX + 0.5D, targetY, targetZ + 0.5D, 30, mob.getVerticalFaceSpeed());
            if (mob.posY + 2 < targetY) {
                if (mob.animation == NO_ANIMATION) startBreakAnimation();
                mob.maxStandTime = 60;
                mob.setStanding(true);
            } else if (mob.animation == NO_ANIMATION) {
                startBreakAnimation();
            }
            if (idleAtLeaves++ >= FORAGE_BREAK_TICKS) breakTarget();
            else if (idleAtLeaves == 1 || idleAtLeaves == FORAGE_BREAK_TICKS) {
                mob.trace(
                    "FORAGE_REACHED",
                    "target=(" + targetX
                        + ','
                        + targetY
                        + ','
                        + targetZ
                        + ") idle="
                        + idleAtLeaves
                        + " dy="
                        + Math.abs(mob.posY - targetY));
            }
        }

        private void startBreakAnimation() {
            mob.startAnimation(random().nextBoolean() ? ANIMATION_BREAKBLOCK_L : ANIMATION_BREAKBLOCK_R);
        }

        private boolean findTarget() {
            int originX = MathHelper.floor_double(mob.posX);
            int originY = MathHelper.floor_double(mob.posY);
            int originZ = MathHelper.floor_double(mob.posZ);
            int xBias = random().nextBoolean() ? 1 : -1;
            int zBias = random().nextBoolean() ? 1 : -1;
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
                Block block = mob.worldObj.getBlock(x, y, z);
                int metadata = mob.worldObj.getBlockMetadata(x, y, z);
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
                mob.worldObj.getBlock(targetX, targetY, targetZ),
                mob.worldObj.getBlockMetadata(targetX, targetY, targetZ));
        }

        private void breakTarget() {
            if (!mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) return;
            Block block = mob.worldObj.getBlock(targetX, targetY, targetZ);
            int metadata = mob.worldObj.getBlockMetadata(targetX, targetY, targetZ);
            if (!GorillaBreakableRegistry.isBreakable(block, metadata)) {
                stop();
                return;
            }
            mob.worldObj.setBlockToAir(targetX, targetY, targetZ);
            mob.trace(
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
            if (GorillaBreakableRegistry.dropsBananas(block, metadata) && random().nextInt(30) == 0) {
                spawnForageDrop(new ItemStack(ModItems.BANANA));
            }
            stop();
        }

        private void spawnForageDrop(ItemStack stack) {
            EntityItem item = new EntityItem(
                mob.worldObj,
                targetX + random().nextFloat(),
                targetY + random().nextFloat(),
                targetZ + random().nextFloat(),
                stack);
            item.delayBeforeCanPickup = 10;
            mob.worldObj.spawnEntityInWorld(item);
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

    private static final class GorillaGroupData implements IEntityLivingData {

        private int spawned;
    }
}
