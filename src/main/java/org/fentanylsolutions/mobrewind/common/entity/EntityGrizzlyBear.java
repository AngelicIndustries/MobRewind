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

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearFoodRegistry;
import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearHiveRegistry;
import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearHiveRegistry.Position;
import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearHiveRegistry.Target;
import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearPreyRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityGrizzlyBear extends EntityTameable
    implements IAnimatedEntity, IModernBabyGrowthAnimal, IModernKnockbackEntity {

    public static final Animation ANIMATION_MAUL = Animation.create(20);
    public static final Animation ANIMATION_SNIFF = Animation.create(12);
    public static final Animation ANIMATION_SWIPE_RIGHT = Animation.create(15);
    public static final Animation ANIMATION_SWIPE_LEFT = Animation.create(20);

    private static final Animation[] ANIMATIONS = { ANIMATION_MAUL, ANIMATION_SNIFF, ANIMATION_SWIPE_RIGHT,
        ANIMATION_SWIPE_LEFT };
    private static final int STATE_WATCHER = 20;
    private static final int COMMAND_WATCHER = 21;
    private static final int FLAG_STANDING = 1;
    private static final int FLAG_HONEYED = 2;
    private static final int FLAG_EATING = 4;
    private static final int FLAG_SNOWY = 8;
    private static final int HONEYED_DURATION = 700;
    private static final int MIN_FUR_INTERVAL = 24_000;
    private static final int FUR_INTERVAL_RANGE = 24_000;
    private static final int RIDE_DEBUG_SAMPLE_INTERVAL = 5;
    private static final double HIVE_INTERACTION_GAP_SQ = 2.25D;

    public float prevStandProgress;
    public float standProgress;
    public float prevSitProgress;
    public float sitProgress;

    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private int standingTime;
    private int maxStandTime = 75;
    private int sittingTime;
    private int maxSitTime = 75;
    private int eatingTime;
    private int honeyedTime;
    private int furTime = nextFurInterval();
    private int snowCheckTime;
    private boolean permanentSnow;
    private UUID salmonThrower;
    private boolean debugRideTracking;
    private boolean debugWasOnGround;
    private boolean debugWasStanding;
    private boolean debugWasSitting;
    private boolean debugHadRotationDivergence;
    private double debugLastRideX;
    private double debugLastRideY;
    private double debugLastRideZ;
    private float debugLastRideYaw;
    private float debugLastRidePitch;

    public EntityGrizzlyBear(World world) {
        super(world);
        setSize(1.6F, 1.8F);
        stepHeight = 1;
        experienceValue = 12;
        setEquipmentDropChance(0, 2);
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATE_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(COMMAND_WATCHER, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(55);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.6D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    private void configureTasks() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new SitGoal());
        tasks.addTask(2, new FollowOwnerGoal());
        tasks.addTask(4, new MeleeGoal());
        tasks.addTask(4, new PanicGoal());
        tasks.addTask(5, new TemptGoal());
        tasks.addTask(5, new EntityAIFollowParent(this, 1.25D));
        tasks.addTask(5, new RaidHiveGoal());
        tasks.addTask(6, new EntityAIMate(this, 1));
        tasks.addTask(7, new ModernRandomStrollGoal(this, 0.75D, 120, 10, 7));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(8, new EntityAILookIdle(this));

        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(3, new RetaliateGoal());
        targetTasks.addTask(4, new SeekFoodGoal());
        targetTasks.addTask(5, new AttackPlayerGoal());
        int preyPriority = 7;
        for (Class<? extends EntityLivingBase> preyClass : GrizzlyBearPreyRegistry.getPreyClasses()) {
            targetTasks.addTask(
                preyPriority++,
                new EntityAINearestAttackableTarget(this, preyClass, 10, true, false, new IEntitySelector() {

                    @Override
                    public boolean isEntityApplicable(Entity entity) {
                        return !isTamed();
                    }
                }));
        }
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        prevStandProgress = standProgress;
        prevSitProgress = sitProgress;
        standProgress = approach(standProgress, isStanding() ? 10 : 0);
        sitProgress = approach(sitProgress, isSitting() ? 10 : 0);

        if (!worldObj.isRemote) {
            updateServerState();
        } else if (isEating()) {
            spawnEatingParticles();
        }

        AnimationHandler.INSTANCE.updateAnimations(this);
        debugRideState();
    }

    private void updateServerState() {
        if (isCreativePlayer(getAttackTarget())) setAttackTarget(null);
        if (riddenByEntity != null) {
            // Rider input owns movement and combat selection while mounted. Do not let a stale AI path or target
            // compete with it between movement ticks.
            getNavigator().clearPathEntity();
            setAttackTarget(null);
        }

        ItemStack held = getHeldItem();
        if (held != null && GrizzlyBearFoodRegistry.isFood(held)) {
            setEating(true);
            setSitting(true);
            setStanding(false);
        } else if (isEating()) {
            setEating(false);
            eatingTime = 0;
            if (getCommand() != 2) setSitting(false);
        }

        if (isEating()) updateEating();
        updateTimedPoses();
        updateCombat();
        updateHoney();
        updateFur();
        updateSnow();

        if (getCommand() == 2 && isTamed() && riddenByEntity == null) setSitting(true);
        if (riddenByEntity != null) setSitting(false);

        if (animation == NO_ANIMATION && !isStanding() && !isSitting() && rand.nextInt(2_500) == 0) {
            startAnimation(ANIMATION_SNIFF);
        }
    }

    private void updateEating() {
        ++eatingTime;
        if (eatingTime % 5 == 0) playSound("random.eat", 0.8F, 0.9F + rand.nextFloat() * 0.2F);
        if (eatingTime <= 100) return;

        ItemStack stack = getHeldItem();
        if (stack != null) {
            if (GrizzlyBearFoodRegistry.isHoney(stack)) {
                setHoneyed(true);
                honeyedTime = HONEYED_DURATION;
                heal(10);
            } else {
                heal(4);
            }

            if (!isTamed() && salmonThrower != null && GrizzlyBearFoodRegistry.isTamingFood(stack)) {
                if (rand.nextFloat() < 0.3F) {
                    setTamed(true);
                    func_152115_b(salmonThrower.toString());
                    worldObj.setEntityState(this, (byte) 7);
                } else {
                    worldObj.setEntityState(this, (byte) 6);
                }
            }

            Item item = stack.getItem();
            if (item.hasContainerItem(stack)) entityDropItem(item.getContainerItem(stack), 0);
        }

        setCurrentItemOrArmor(0, null);
        salmonThrower = null;
        eatingTime = 0;
        setEating(false);
        if (getCommand() != 2) setSitting(false);
    }

    private void updateTimedPoses() {
        if (isStanding() && ++standingTime > maxStandTime) {
            setStanding(false);
            standingTime = 0;
            maxStandTime = 75 + rand.nextInt(50);
        }
        if (isSitting() && getCommand() != 2 && !isEating() && ++sittingTime > maxSitTime) {
            setSitting(false);
            sittingTime = 0;
            maxSitTime = 75 + rand.nextInt(50);
        }
        if (riddenByEntity == null && animation == NO_ANIMATION
            && !isStanding()
            && !isSitting()
            && rand.nextInt(1_500) == 0) {
            maxSitTime = 300 + rand.nextInt(250);
            setSitting(true);
        }
        if (getCommand() != 2 && isSitting() && getAttackTarget() != null && !isEating()) setSitting(false);
        if (isSitting()) getNavigator().clearPathEntity();
    }

    private void updateCombat() {
        EntityLivingBase target = getAttackTarget();
        if (riddenByEntity instanceof EntityPlayer) {
            EntityPlayer rider = (EntityPlayer) riddenByEntity;
            EntityLivingBase riderTarget = rider.getLastAttacker();
            if (isValidRiderTarget(rider, riderTarget)) {
                target = riderTarget;
                if (animation == NO_ANIMATION || animation == ANIMATION_SNIFF) startRandomAttackAnimation();
            }
        }

        if (target == null) {
            if (riddenByEntity == null) setSprinting(false);
            return;
        }

        setSprinting(true);
        if (getDistanceToEntity(target) >= target.width + width + 2.5F) return;

        if (animation == ANIMATION_MAUL && animationTick > 3 && animationTick % 5 == 0) {
            hurtTarget(target, 0);
        } else if (animation == ANIMATION_SWIPE_LEFT && animationTick == 7) {
            hurtTarget(target, 1);
        } else if (animation == ANIMATION_SWIPE_RIGHT && animationTick == 7) {
            hurtTarget(target, -1);
        }
    }

    private boolean isValidRiderTarget(EntityLivingBase rider, EntityLivingBase target) {
        return target != null && target != this
            && target != rider
            && target.isEntityAlive()
            && getDistanceToEntity(target) < width + 3
            && !isOnSameTeam(target)
            && func_142018_a(target, rider);
    }

    private void hurtTarget(EntityLivingBase target, int swipeDirection) {
        // Recheck at contact: a target visible during wind-up may now be behind a wall.
        if (!target.isEntityAlive() || !canEntityBeSeen(target)) return;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        if (!target.attackEntityFrom(DamageSource.causeMobDamage(this), damage) || swipeDirection == 0) return;

        float angle = (rotationYaw + 90 * swipeDirection) * (float) Math.PI / 180;
        target.addVelocity(MathHelper.sin(angle) * 0.5F, 0.1D, -MathHelper.cos(angle) * 0.5F);
    }

    @Override
    public void knockBack(Entity attacker, float damage, double deltaX, double deltaZ) {
        double distance = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);
        if (distance < 1.0E-4D) return;
        applyModernKnockback(-deltaX / distance * 0.4D, -deltaZ / distance * 0.4D);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        applyModernKnockback(x, z);
    }

    private void applyModernKnockback(double x, double z) {
        double resistance = MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        double multiplier = 1 - resistance;
        double strength = MathHelper.sqrt_double(x * x + z * z) * multiplier;
        if (strength <= 0) return;

        isAirBorne = true;
        velocityChanged = true;
        motionX = motionX / 2 + x * multiplier;
        if (onGround) motionY = Math.min(0.4D, motionY / 2 + strength);
        motionZ = motionZ / 2 + z * multiplier;
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    private void updateHoney() {
        if (isHoneyed() && --honeyedTime <= 0) {
            honeyedTime = 0;
            setHoneyed(false);
        }
    }

    private void updateFur() {
        if (isTamed() && !isChild() && --furTime <= 0) {
            dropItem(ModItems.BEAR_FUR, 1);
            furTime = nextFurInterval();
        }
    }

    private void updateSnow() {
        if (snowCheckTime > 0) {
            --snowCheckTime;
            return;
        }
        snowCheckTime = 200 + rand.nextInt(400);
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);

        if (isSnowy()) {
            if (!permanentSnow && (isBurning() || isInWater() || !isSnowingAt(worldObj, x, y + 1, z))) setSnowy(false);
        } else if (isSnowingAt(worldObj, x, y, z)) {
            setSnowy(true);
        }
    }

    public static boolean isSnowingAt(World world, int x, int y, int z) {
        if (!world.isRaining() || !world.canBlockSeeTheSky(x, y, z) || world.getPrecipitationHeight(x, z) > y) {
            return false;
        }
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome != null && biome.getEnableSnow();
    }

    private void spawnEatingParticles() {
        ItemStack held = getHeldItem();
        if (held == null) return;
        String particle = "iconcrack_" + Item.getIdFromItem(held.getItem()) + "_" + held.getItemDamage();
        for (int index = 0; index < 3; ++index) {
            worldObj.spawnParticle(
                particle,
                posX + (rand.nextFloat() - 0.5F) * width,
                posY + height * (0.5F + rand.nextFloat() * 0.5F),
                posZ + (rand.nextFloat() - 0.5F) * width,
                rand.nextGaussian() * 0.02D,
                rand.nextGaussian() * 0.02D,
                rand.nextGaussian() * 0.02D);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!worldObj.isRemote && (animation == NO_ANIMATION || animation == ANIMATION_SNIFF)) {
            startRandomAttackAnimation();
        }
        return true;
    }

    private void startRandomAttackAnimation() {
        if (rand.nextBoolean()) {
            startAnimation(ANIMATION_MAUL);
        } else {
            startAnimation(rand.nextBoolean() ? ANIMATION_SWIPE_LEFT : ANIMATION_SWIPE_RIGHT);
        }
    }

    private void startAnimation(Animation nextAnimation) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, nextAnimation);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || "sting".equals(source.getDamageType())) return false;
        setSitting(false);
        aiSit.setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof net.minecraft.entity.projectile.EntityArrow)) {
            amount = (amount + 1) / 3;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        super.setAttackTarget(isCreativePlayer(target) ? null : target);
    }

    private static boolean isCreativePlayer(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) return false;
        EntityPlayer player = (EntityPlayer) entity;
        return player.capabilities.isCreativeMode || player.capabilities.disableDamage;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        Item heldItem = held == null ? null : held.getItem();
        Item snowLayer = Item.getItemFromBlock(Blocks.snow_layer);

        if (heldItem == snowLayer && !isSnowy()) {
            if (!worldObj.isRemote) {
                consumeOne(player, held);
                permanentSnow = true;
                setSnowy(true);
                playSound("dig.snow", 1, 1);
            }
            return true;
        }
        if (heldItem instanceof ItemSpade && isSnowy()) {
            if (!worldObj.isRemote) {
                permanentSnow = false;
                setSnowy(false);
                held.damageItem(1, player);
                playSound("dig.snow", 1, 1);
            }
            return true;
        }

        if (super.interact(player)) return true;
        if (!isTamed() || !func_152114_e(player) || isBreedingItem(held)) return false;

        if (!worldObj.isRemote) {
            if (!player.isSneaking() && !isChild()) {
                player.mountEntity(this);
            } else {
                setCommand((getCommand() + 1) % 3);
                boolean sit = getCommand() == 2;
                aiSit.setSitting(sit);
                setSitting(sit);
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "entity.mobrewind.grizzly_bear.command." + getCommand(),
                        getCommandSenderName()));
            }
        }
        return true;
    }

    private static void consumeOne(EntityPlayer player, ItemStack stack) {
        if (player.capabilities.isCreativeMode) return;
        if (--stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (riddenByEntity instanceof EntityLivingBase && isTamed()) {
            EntityLivingBase rider = (EntityLivingBase) riddenByEntity;
            getNavigator().clearPathEntity();
            prevRotationYaw = rotationYaw = rider.rotationYaw;
            rotationPitch = rider.rotationPitch * 0.25F;
            setRotation(rotationYaw, rotationPitch);
            rotationYawHead = renderYawOffset = rotationYaw;
            strafe = rider.moveStrafing * 0.5F;
            forward = rider.moveForward;
            if (forward <= 0) forward *= 0.25F;
            stepHeight = 1;
            jumpMovementFactor = getAIMoveSpeed() * 0.1F;
            if (!worldObj.isRemote) {
                setAIMoveSpeed((float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
                super.moveEntityWithHeading(strafe, forward);
            } else {
                updateClientMountedGait();
            }
        } else {
            stepHeight = 1;
            super.moveEntityWithHeading(strafe, isSitting() ? 0 : forward);
        }
    }

    @SideOnly(Side.CLIENT)
    private void updateClientMountedGait() {
        // The server owns mounted movement, so the remote bear must not run vanilla movement physics. Preserve the
        // animation bookkeeping from the tail of EntityLivingBase#moveEntityWithHeading, though: hurt packets set
        // limbSwingAmount to 1.5, and without this update it remains stuck there and produces a sawtooth render pose.
        prevLimbSwingAmount = limbSwingAmount;
        double deltaX = posX - prevPosX;
        double deltaZ = posZ - prevPosZ;
        float targetAmount = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ) * 4;
        if (targetAmount > 1) targetAmount = 1;
        limbSwingAmount += (targetAmount - limbSwingAmount) * 0.4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int rotationIncrements) {
        if (MobRewind.isDebugMode() && riddenByEntity instanceof EntityLivingBase) {
            MobRewind.debug(
                String.format(
                    Locale.ROOT,
                    "ride_packet side=CLIENT bear=%d tick=%d increments=%d "
                        + "position=(%.5f,%.5f,%.5f)->(%.5f,%.5f,%.5f) delta=(%.5f,%.5f,%.5f) "
                        + "rotation=(yaw %.2f->%.2f,pitch %.2f->%.2f) ground=%s fall=%.3f",
                    getEntityId(),
                    ticksExisted,
                    rotationIncrements,
                    posX,
                    posY,
                    posZ,
                    x,
                    y,
                    z,
                    x - posX,
                    y - posY,
                    z - posZ,
                    rotationYaw,
                    yaw,
                    rotationPitch,
                    pitch,
                    onGround,
                    fallDistance));
        }
        super.setPositionAndRotation2(x, y, z, yaw, pitch, rotationIncrements);
    }

    private void debugRideState() {
        if (!MobRewind.isDebugMode()) return;

        EntityLivingBase rider = riddenByEntity instanceof EntityLivingBase ? (EntityLivingBase) riddenByEntity : null;
        if (rider == null) {
            if (debugRideTracking) logRideState("dismount", null);
            debugRideTracking = false;
            debugHadRotationDivergence = false;
            return;
        }

        StringBuilder events = new StringBuilder();
        boolean starting = !debugRideTracking;
        if (starting) {
            appendDebugEvent(events, "mount");
            debugRideTracking = true;
            debugLastRideX = posX;
            debugLastRideY = posY;
            debugLastRideZ = posZ;
            debugLastRideYaw = rotationYaw;
            debugLastRidePitch = rotationPitch;
            debugWasOnGround = onGround;
            debugWasStanding = isStanding();
            debugWasSitting = isSitting();
        } else {
            if (onGround != debugWasOnGround) appendDebugEvent(events, onGround ? "land" : "airborne");
            if (isStanding() != debugWasStanding) {
                appendDebugEvent(events, isStanding() ? "standing_on" : "standing_off");
            }
            if (isSitting() != debugWasSitting) appendDebugEvent(events, isSitting() ? "sitting_on" : "sitting_off");

            double dx = posX - debugLastRideX;
            double dy = posY - debugLastRideY;
            double dz = posZ - debugLastRideZ;
            if (Math.abs(dy) > 0.35D || dx * dx + dz * dz > 0.75D * 0.75D) {
                appendDebugEvent(events, "position_jump");
            }
            if (Math.abs(MathHelper.wrapAngleTo180_float(rotationYaw - debugLastRideYaw)) > 20
                || Math.abs(rotationPitch - debugLastRidePitch) > 15) {
                appendDebugEvent(events, "rotation_jump");
            }
        }

        float bodyDifference = Math.abs(MathHelper.wrapAngleTo180_float(rotationYaw - renderYawOffset));
        float headDifference = Math.abs(MathHelper.wrapAngleTo180_float(rotationYawHead - renderYawOffset));
        boolean hasRotationDivergence = Math.abs(rotationPitch) > 25 || bodyDifference > 25 || headDifference > 45;
        if (hasRotationDivergence != debugHadRotationDivergence) {
            appendDebugEvent(events, hasRotationDivergence ? "rotation_divergence_on" : "rotation_divergence_off");
        }

        if (events.length() > 0 || ticksExisted % RIDE_DEBUG_SAMPLE_INTERVAL == 0) {
            logRideState(events.length() == 0 ? "sample" : events.toString(), rider);
        }

        debugLastRideX = posX;
        debugLastRideY = posY;
        debugLastRideZ = posZ;
        debugLastRideYaw = rotationYaw;
        debugLastRidePitch = rotationPitch;
        debugWasOnGround = onGround;
        debugWasStanding = isStanding();
        debugWasSitting = isSitting();
        debugHadRotationDivergence = hasRotationDivergence;
    }

    private void logRideState(String event, EntityLivingBase rider) {
        double previousX = debugRideTracking ? debugLastRideX : posX;
        double previousY = debugRideTracking ? debugLastRideY : posY;
        double previousZ = debugRideTracking ? debugLastRideZ : posZ;
        EntityLivingBase target = getAttackTarget();
        String riderState = rider == null ? "none"
            : String.format(
                Locale.ROOT,
                "%s#%d pos=(%.5f,%.5f,%.5f) offset=(%.5f,%.5f,%.5f) "
                    + "rotation=(yaw %.2f->%.2f,pitch %.2f->%.2f) input=(strafe=%.3f,forward=%.3f) "
                    + "motion=(%.5f,%.5f,%.5f)",
                rider.getCommandSenderName(),
                rider.getEntityId(),
                rider.posX,
                rider.posY,
                rider.posZ,
                rider.posX - posX,
                rider.posY - posY,
                rider.posZ - posZ,
                rider.prevRotationYaw,
                rider.rotationYaw,
                rider.prevRotationPitch,
                rider.rotationPitch,
                rider.moveStrafing,
                rider.moveForward,
                rider.motionX,
                rider.motionY,
                rider.motionZ);

        MobRewind.debug(
            String.format(
                Locale.ROOT,
                "ride_diag side=%s bear=%d tick=%d event=%s "
                    + "position=(%.5f,%.5f,%.5f) delta=(%.5f,%.5f,%.5f) motion=(%.5f,%.5f,%.5f) "
                    + "collision=(ground=%s,horizontal=%s,vertical=%s,airborne=%s,fall=%.3f) "
                    + "bounds=(minY=%.5f,maxY=%.5f,width=%.3f,height=%.3f,yOffset=%.3f,ySize=%.3f,step=%.3f) "
                    + "rotation=(yaw %.2f->%.2f,pitch %.2f->%.2f,body %.2f->%.2f,head %.2f->%.2f,"
                    + "bodyDiff=%.2f,headDiff=%.2f) "
                    + "pose=(standing=%s %.2f->%.2f,sitting=%s %.2f->%.2f,animation=%s@%d) "
                    + "gait=(amount %.3f->%.3f,swing=%.3f,mountedYOffset=%.5f) "
                    + "interpolation=(steps=%d,target=(%.5f,%.5f,%.5f),rotation=(%.2f,%.2f)) "
                    + "navigation=(hasPath=%s,target=%d) rider={%s}",
                worldObj.isRemote ? "CLIENT" : "SERVER",
                getEntityId(),
                ticksExisted,
                event,
                posX,
                posY,
                posZ,
                posX - previousX,
                posY - previousY,
                posZ - previousZ,
                motionX,
                motionY,
                motionZ,
                onGround,
                isCollidedHorizontally,
                isCollidedVertically,
                isAirBorne,
                fallDistance,
                boundingBox.minY,
                boundingBox.maxY,
                width,
                height,
                yOffset,
                ySize,
                stepHeight,
                prevRotationYaw,
                rotationYaw,
                prevRotationPitch,
                rotationPitch,
                prevRenderYawOffset,
                renderYawOffset,
                prevRotationYawHead,
                rotationYawHead,
                MathHelper.wrapAngleTo180_float(rotationYaw - renderYawOffset),
                MathHelper.wrapAngleTo180_float(rotationYawHead - renderYawOffset),
                isStanding(),
                prevStandProgress,
                standProgress,
                isSitting(),
                prevSitProgress,
                sitProgress,
                getDebugAnimationName(),
                animationTick,
                prevLimbSwingAmount,
                limbSwingAmount,
                limbSwing,
                getMountedYOffset(),
                newPosRotationIncrements,
                newPosX,
                newPosY,
                newPosZ,
                newRotationYaw,
                newRotationPitch,
                !getNavigator().noPath(),
                target == null ? -1 : target.getEntityId(),
                riderState));
    }

    private String getDebugAnimationName() {
        if (animation == NO_ANIMATION) return "none";
        if (animation == ANIMATION_MAUL) return "maul";
        if (animation == ANIMATION_SNIFF) return "sniff";
        if (animation == ANIMATION_SWIPE_RIGHT) return "swipe_right";
        if (animation == ANIMATION_SWIPE_LEFT) return "swipe_left";
        return "unknown";
    }

    private static void appendDebugEvent(StringBuilder events, String event) {
        if (events.length() > 0) events.append(',');
        events.append(event);
    }

    @Override
    public double getMountedYOffset() {
        // Keep the passenger and camera synchronized with the full-body walking bob used by the reference model.
        // Without this compensation the bear appears to jitter beneath its rider, most visibly while descending.
        float gaitAmount = Math.min(0.25F, limbSwingAmount);
        float gaitOffset = 0.12F * MathHelper.cos(limbSwing * 0.7F) * 0.7F * gaitAmount;
        return height - 0.3D + gaitOffset + sitProgress * 0.01D + standProgress * 0.07D;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity != null) {
            riddenByEntity.setPosition(posX, posY + getMountedYOffset() + riddenByEntity.getYOffset(), posZ);
        }
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && GrizzlyBearFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.GRIZZLY_BEAR_SPAWN_EGG);
    }

    @Override
    public EntityGrizzlyBear createChild(EntityAgeable other) {
        EntityGrizzlyBear child = new EntityGrizzlyBear(worldObj);
        if (isTamed()) {
            child.setTamed(true);
            child.func_152115_b(func_152113_b());
        }
        return child;
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityGrizzlyBear && super.canMateWith(other);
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
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        BearGroupData group = data instanceof BearGroupData ? (BearGroupData) data : new BearGroupData();
        if (group.spawned > 0) setGrowingAge(-24_000);
        ++group.spawned;
        super.onSpawnWithEgg(group);
        return group;
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && super.canDespawn();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        super.dropFewItems(recentlyHit, looting);
        int fur = rand.nextInt(4) - 1;
        if (looting > 0) fur += Math.round(looting * rand.nextFloat());
        for (int count = 0; count < fur; ++count) dropItem(ModItems.BEAR_FUR, 1);
        if (MobConfig.enableBearDustDrops && rand.nextFloat() < 0.01F * (looting + 1)) {
            dropItem(ModItems.BEAR_DUST, 1);
        }
    }

    @Override
    protected String getLivingSound() {
        return MobRewind.MODID + ":entity.grizzly_bear.ambient";
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":entity.grizzly_bear.hurt";
    }

    @Override
    protected String getDeathSound() {
        return MobRewind.MODID + ":entity.grizzly_bear.death";
    }

    @Override
    protected float getSoundVolume() {
        return 0.9F;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("MobRewindCommand", (byte) getCommand());
        tag.setInteger("MobRewindHoneyTicks", honeyedTime);
        tag.setBoolean("MobRewindSnowy", isSnowy());
        tag.setBoolean("MobRewindPermanentSnow", permanentSnow);
        tag.setInteger("MobRewindFurTicks", furTime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        int savedCommand = tag.getByte("MobRewindCommand");
        setCommand(savedCommand >= 0 && savedCommand <= 2 ? savedCommand : 0);
        honeyedTime = Math.max(0, tag.getInteger("MobRewindHoneyTicks"));
        setHoneyed(honeyedTime > 0);
        setSnowy(tag.getBoolean("MobRewindSnowy"));
        permanentSnow = tag.getBoolean("MobRewindPermanentSnow");
        furTime = tag.getInteger("MobRewindFurTicks");
        if (furTime <= 0) furTime = nextFurInterval();
        boolean sit = getCommand() == 2;
        aiSit.setSitting(sit);
        setSitting(sit);
    }

    public void takeFood(EntityItem entityItem) {
        if (worldObj.isRemote || entityItem == null || !entityItem.isEntityAlive()) return;
        ItemStack source = entityItem.getEntityItem();
        if (!GrizzlyBearFoodRegistry.isFood(source)) return;

        ItemStack previous = getHeldItem();
        if (previous != null) entityDropItem(previous, 0);
        ItemStack single = source.copy();
        single.stackSize = 1;
        setCurrentItemOrArmor(0, single);

        if (isHoneyed() && GrizzlyBearFoodRegistry.isTamingFood(single) && entityItem.func_145800_j() != null) {
            EntityPlayer player = worldObj.getPlayerEntityByName(entityItem.func_145800_j());
            salmonThrower = player == null ? null : player.getUniqueID();
        } else {
            salmonThrower = null;
        }

        if (--source.stackSize <= 0) {
            entityItem.setDead();
        } else {
            entityItem.setEntityItemStack(source);
        }
    }

    public boolean isStanding() {
        return hasState(FLAG_STANDING);
    }

    public void setStanding(boolean standing) {
        setState(FLAG_STANDING, standing);
        updateDimensions(isChild());
    }

    @Override
    public void setScaleForAge(boolean child) {
        if (dataWatcher != null) updateDimensions(child);
        else super.setScaleForAge(child);
    }

    private void updateDimensions(boolean child) {
        // EntityAgeable.setSize stores the unscaled base; apply age only afterwards.
        setSize(isStanding() ? 1.7F : 1.6F, isStanding() ? 2.75F : 1.8F);
        super.setScaleForAge(child);
    }

    public boolean isHoneyed() {
        return hasState(FLAG_HONEYED);
    }

    public void setHoneyed(boolean honeyed) {
        setState(FLAG_HONEYED, honeyed);
    }

    public boolean isEating() {
        return hasState(FLAG_EATING);
    }

    public void setEating(boolean eating) {
        setState(FLAG_EATING, eating);
    }

    public boolean isSnowy() {
        return hasState(FLAG_SNOWY);
    }

    public void setSnowy(boolean snowy) {
        setState(FLAG_SNOWY, snowy);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND_WATCHER);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND_WATCHER, Integer.valueOf(MathHelper.clamp_int(command, 0, 2)));
    }

    private boolean hasState(int flag) {
        return (dataWatcher.getWatchableObjectByte(STATE_WATCHER) & flag) != 0;
    }

    private void setState(int flag, boolean value) {
        byte current = dataWatcher.getWatchableObjectByte(STATE_WATCHER);
        dataWatcher
            .updateObject(STATE_WATCHER, Byte.valueOf(value ? (byte) (current | flag) : (byte) (current & ~flag)));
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
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation nextAnimation) {
        animation = nextAnimation == null ? NO_ANIMATION : nextAnimation;
        if (animation == ANIMATION_MAUL) {
            maxStandTime = 21;
            setStanding(true);
        } else if (animation == ANIMATION_SWIPE_LEFT || animation == ANIMATION_SWIPE_RIGHT) {
            maxStandTime = 2 + rand.nextInt(5);
            setStanding(true);
        }
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    private static float approach(float current, float target) {
        return current < target ? current + 1 : current > target ? current - 1 : current;
    }

    private int nextFurInterval() {
        return MIN_FUR_INTERVAL + rand.nextInt(FUR_INTERVAL_RANGE);
    }

    private final class SitGoal extends EntityAIBase {

        SitGoal() {
            setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            return (getCommand() == 2 || isEating() || isSitting()) && riddenByEntity == null && onGround;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            getNavigator().clearPathEntity();
            setSitting(true);
        }
    }

    private final class FollowOwnerGoal extends EntityAIFollowOwner {

        FollowOwnerGoal() {
            super(EntityGrizzlyBear.this, 1.2D, 5, 2);
        }

        @Override
        public boolean shouldExecute() {
            return getCommand() == 1 && super.shouldExecute();
        }

        @Override
        public boolean continueExecuting() {
            return getCommand() == 1 && super.continueExecuting();
        }
    }

    private final class MeleeGoal extends EntityAIAttackOnCollide {

        MeleeGoal() {
            super(EntityGrizzlyBear.this, 1.25D, true);
        }

        @Override
        public void resetTask() {
            setStanding(false);
            super.resetTask();
        }
    }

    private final class PanicGoal extends EntityAIPanic {

        PanicGoal() {
            super(EntityGrizzlyBear.this, 2);
        }

        @Override
        public boolean shouldExecute() {
            return (isChild() || isBurning()) && super.shouldExecute();
        }
    }

    private final class RetaliateGoal extends EntityAIHurtByTarget {

        RetaliateGoal() {
            super(EntityGrizzlyBear.this, true);
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            if (isChild()) setAttackTarget(null);
        }
    }

    private final class AttackPlayerGoal extends EntityAINearestAttackableTarget {

        AttackPlayerGoal() {
            super(EntityGrizzlyBear.this, EntityPlayer.class, 3, true);
        }

        @Override
        public boolean shouldExecute() {
            return !isTamed() && !isChild() && !isHoneyed() && super.shouldExecute();
        }

        @Override
        protected double getTargetDistance() {
            return 5;
        }
    }

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            player = worldObj.getClosestPlayerToEntity(EntityGrizzlyBear.this, 10);
            return player != null && GrizzlyBearFoodRegistry.isFood(player.getHeldItem());
        }

        @Override
        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) <= 100
                && GrizzlyBearFoodRegistry.isFood(player.getHeldItem());
        }

        @Override
        public void resetTask() {
            player = null;
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(player) < 6.25D) {
                getNavigator().clearPathEntity();
            } else {
                getNavigator().tryMoveToEntityLiving(player, 1.1D);
            }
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
            if (getHeldItem() != null || isSitting() || rand.nextInt(10) != 0) return false;
            AxisAlignedBB search = boundingBox.expand(16, 4, 16);
            List<EntityItem> items = worldObj.getEntitiesWithinAABB(EntityItem.class, search);
            target = items.stream()
                .filter(Entity::isEntityAlive)
                .filter(item -> GrizzlyBearFoodRegistry.isFood(item.getEntityItem()))
                .min(Comparator.comparingDouble(EntityGrizzlyBear.this::getDistanceSqToEntity))
                .orElse(null);
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return target != null && target.isEntityAlive()
                && getHeldItem() == null
                && GrizzlyBearFoodRegistry.isFood(target.getEntityItem())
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

    private final class RaidHiveGoal extends EntityAIBase {

        private Target target;
        private int raidTime;
        private int travelTime;

        RaidHiveGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (isChild() || isSitting()
                || getHeldItem() != null
                || !GrizzlyBearHiveRegistry.hasAdapters()
                || !worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing")
                || rand.nextInt(20) != 0) {
                return false;
            }
            target = GrizzlyBearHiveRegistry.findTarget(EntityGrizzlyBear.this, 32, 8);
            return target != null;
        }

        @Override
        public void startExecuting() {
            Position position = target.getPosition();
            MobRewind.debug(
                "hive_raid bear={} event=start target=({}, {}, {})",
                getEntityId(),
                position.x,
                position.y,
                position.z);
        }

        @Override
        public boolean continueExecuting() {
            boolean griefing = worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
            boolean valid = target != null && target.isValid(EntityGrizzlyBear.this);
            boolean continuing = griefing && valid && travelTime < 600;
            if (!continuing) {
                MobRewind.debug(
                    "hive_raid bear={} event=continue_rejected griefing={} valid={} raidTime={} travelTime={}",
                    getEntityId(),
                    griefing,
                    valid,
                    raidTime,
                    travelTime);
            }
            return continuing;
        }

        @Override
        public void resetTask() {
            MobRewind
                .debug("hive_raid bear={} event=reset raidTime={} travelTime={}", getEntityId(), raidTime, travelTime);
            target = null;
            raidTime = 0;
            travelTime = 0;
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            ++travelTime;
            Position position = target.getPosition();
            getLookHelper().setLookPosition(position.x + 0.5D, position.y + 0.5D, position.z + 0.5D, 30, 30);
            double horizontalGap = getHorizontalGapSq(position);
            if (horizontalGap > HIVE_INTERACTION_GAP_SQ || Math.abs(posY - position.y) > 3) {
                getNavigator().tryMoveToXYZ(position.x + 0.5D, position.y, position.z + 0.5D, 1);
                return;
            }

            getNavigator().clearPathEntity();
            if (raidTime == 0) {
                MobRewind.debug(
                    "hive_raid bear={} event=reached target=({}, {}, {}) horizontalGapSq={} verticalDistance={}",
                    getEntityId(),
                    position.x,
                    position.y,
                    position.z,
                    horizontalGap,
                    Math.abs(posY - position.y));
            }
            if (position.y > posY + 2) {
                maxStandTime = 60;
                setStanding(true);
                if (animation == NO_ANIMATION) startAnimation(ANIMATION_MAUL);
            } else if (animation == NO_ANIMATION) {
                startAnimation(rand.nextBoolean() ? ANIMATION_SWIPE_LEFT : ANIMATION_SWIPE_RIGHT);
            }

            if (++raidTime >= 20) {
                boolean raided = target.raid(EntityGrizzlyBear.this);
                MobRewind.debug("hive_raid bear={} event=raid result={}", getEntityId(), raided);
                resetTask();
            }
        }

        private double getHorizontalGapSq(Position position) {
            double xGap = Math.max(position.x - boundingBox.maxX, boundingBox.minX - (position.x + 1));
            double zGap = Math.max(position.z - boundingBox.maxZ, boundingBox.minZ - (position.z + 1));
            xGap = Math.max(0, xGap);
            zGap = Math.max(0, zGap);
            return xGap * xGap + zGap * zGap;
        }
    }

    private static final class BearGroupData implements IEntityLivingData {

        private int spawned;
    }
}
