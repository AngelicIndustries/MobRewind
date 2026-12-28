/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.behavioral.compat.alexsmobs.HerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreathAirGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomSwimmingGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.seal.SealOfferingEvent;
import industries.angelic.mobrewind.api.seal.SealRegistry;
import industries.angelic.mobrewind.common.item.SealRewards;
import industries.angelic.mobrewind.config.MobConfig;

/** Watchers:20 roll float,21 bask/dig/arctic flags byte,22 variant byte,23 bob int,24 body pitch float. */
public class EntitySeal extends EntityAnimal
    implements IModernBabyGrowthAnimal, SemiAquatic, HerdPanic, TargetsDroppedItems {

    /** It walks on land and swims under water, as Alex's Mobs switches between its two navigators. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its prey, foods and offerings from
     * {@link SealRegistry} and its dive for a reward kept as it was. As before, it neither goes after prey, food nor a
     * tempter, nor swims about, while it panics, is in love, has a target or owes a reward.
     */
    public static final Behavior<EntitySeal> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySeal>targetSelector()
                    .add(
                        1,
                        "prey",
                        p -> ModernGoals.onlyWhen(
                            mob -> mob.available() && !mob.hasPendingReward(),
                            new TargetGoals.NearestAttackable<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                55,
                                true,
                                true,
                                SealRegistry::isPrey)))
                    .add(
                        2,
                        "targetItems",
                        // It walks to the item from the target selector, so it must also let go when the seal is
                        // hit or in love, or it and the panic or breed goal would both drive it.
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.available() && !mob.hasPendingReward(),
                            new CreatureAITargetItems<>(p, NAV, false)))
                    .build(),
                ModernGoals.<EntitySeal>goalSelector()
                    .add(0, "bask", BaskGoal::new)
                    .add(1, "breathAir", p -> new BreathAirGoal<>(p, NAV))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                    .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(4, "herdPanic", p -> new AnimalAIHerdPanic<>(p, NAV, 1.6D))
                    .add(5, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.0D, true))
                    .add(6, "diveForItems", DiveGoal::new)
                    .add(
                        7,
                        "swim",
                        p -> ModernGoals.onlyWhile(
                            mob -> !mob.isBasking() && mob.available() && !mob.hasPendingReward(),
                            new RandomSwimmingGoal<>(p, NAV, 1.0D, 7)))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .add(9, "avoidOrcas", p -> new AvoidEntityGoal<>(p, NAV, EntityOrca.class, 20.0F, 1.3D, 1.0D))
                    .add(
                        10,
                        "tempt",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.available() && !mob.hasPendingReward(),
                            new TemptGoal<>(
                                p,
                                NAV,
                                1.1D,
                                item -> SealRegistry.isOffering(item) || SealRegistry.isBreedable(item),
                                false)))
                    .build(),
                ModernGoals.controls()))
        // Alex's Mobs' head: a degree off its body at most, pitching a degree a tick.
        .walk(WalkProfile.NATURAL.withHead(10, 1, 1))
        .motor(SwitchMotor.amphibious(AquaticMotor.of(1.5F)))
        .build();

    private static final java.util.regex.Pattern FORMATTING = java.util.regex.Pattern
        .compile("\u00a7[0-9A-FK-OR]", java.util.regex.Pattern.CASE_INSENSITIVE);

    public float prevSwimAngle, prevBaskProgress, baskProgress, prevDigProgress, digProgress;
    public float prevBobbingProgress, bobbingProgress, prevBodyPitch;
    public int revengeCooldown, fishFeedings;
    public UUID feederUUID;
    private int baskingTimer, swimTimer = -1000;
    private SealRewards.Selection reward;
    private boolean warnedReward;

    public EntitySeal(World world) {
        super(world);
        setSize(1.45F, .9F);
        stepHeight = 1;
        equipmentDropChances[0] = 2; // A committed gift is real loot, copied equipment is not used here.
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Float.valueOf(0));
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
        dataWatcher.addObject(22, Byte.valueOf((byte) 0));
        dataWatcher.addObject(23, Integer.valueOf(0));
        dataWatcher.addObject(24, Float.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue((double) .18F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public float getEyeHeight() {
        return height * .85F;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 1;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(21) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(21);
        dataWatcher.updateObject(21, Byte.valueOf((byte) (value ? flags | bit : flags & ~bit)));
    }

    public boolean isBasking() {
        return flag(1);
    }

    public void setBasking(boolean b) {
        flag(1, b);
    }

    public boolean isDigging() {
        return flag(2);
    }

    public void setDigging(boolean b) {
        flag(2, b);
    }

    public boolean isArctic() {
        return flag(4);
    }

    public void setArctic(boolean b) {
        flag(4, b);
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectByte(22);
    }

    public void setVariant(int v) {
        dataWatcher.updateObject(22, Byte.valueOf((byte) MathHelper.clamp_int(v, 0, 1)));
    }

    public float getSwimAngle() {
        return dataWatcher.getWatchableObjectFloat(20);
    }

    public float getBodyPitch() {
        return dataWatcher.getWatchableObjectFloat(24);
    }

    public void setBobTicks(int ticks) {
        dataWatcher.updateObject(23, Integer.valueOf(MathHelper.clamp_int(ticks, 0, 39)));
    }

    public boolean isTearsEasterEgg() {
        return hasCustomNameTag() && isTearsName(getCustomNameTag());
    }

    public static boolean isTearsName(String name) {
        // EnumChatFormatting's convenient stripping helper is client-only in the dedicated 1.7 runtime.
        return name != null && FORMATTING.matcher(name)
            .replaceAll("")
            .toLowerCase(Locale.ROOT)
            .contains("he was");
    }

    @Override
    public boolean getAlwaysRenderNameTagForRender() {
        return isTearsEasterEgg() || super.getAlwaysRenderNameTagForRender();
    }

    /** Free of everything that keeps it from resting, hunting, eating or wandering. */
    public boolean available() {
        return revengeCooldown == 0 && !isInLove() && getAttackTarget() == null;
    }

    @Override
    public boolean shouldEnterWater() {
        return !shouldLeaveWater() && swimTimer <= -1000;
    }

    @Override
    public boolean shouldStopMoving() {
        return isBasking();
    }

    @Override
    public int getWaterSearchRange() {
        return 32;
    }

    @Override
    public void onPanic() {}

    @Override
    public boolean canPanic() {
        return !isBasking();
    }

    @Override
    public boolean shouldLeaveWater() {
        return riddenByEntity == null
            && (swimTimer > 600 || getAttackTarget() != null && !getAttackTarget().isInWater());
    }

    /** Whether it owes its feeder a reward it can still bring: one to dig for, or one in its mouth. */
    public boolean hasPendingReward() {
        if (reward != null && getHeldItem() == null) return false;
        return feederUUID != null || reward != null;
    }

    public String pendingRewardKey() {
        return reward == null ? "" : reward.key;
    }

    public EntityPlayer feeder() {
        return feederUUID == null ? null : worldObj.func_152378_a(feederUUID);
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        super.setScaleForAge(child);
        setPosition(x, y, z);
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
    public void onEntityUpdate() {
        int air = getAir();
        setAir(300); // Suppress the legacy 300-air reset/drown branch; apply the source supply once below.
        super.onEntityUpdate();
        if (!worldObj.isRemote && isEntityAlive()) {
            if (isInsideOfMaterial(Material.water) && !isPotionActive(net.minecraft.potion.Potion.waterBreathing)) {
                setAir(decreaseAirSupply(air));
                if (getAir() <= -20) {
                    setAir(0);
                    attackEntityFrom(DamageSource.drown, 2);
                }
            } else setAir(4800);
        }
    }

    @Override
    public void onLivingUpdate() {
        prevSwimAngle = getSwimAngle();
        prevBodyPitch = getBodyPitch();
        prevBaskProgress = baskProgress;
        prevDigProgress = digProgress;
        prevBobbingProgress = bobbingProgress;
        super.onLivingUpdate();
        baskProgress = progress(baskProgress, isBasking());
        digProgress = progress(digProgress, isDigging() && isInWater());
        bobbingProgress = progress(bobbingProgress, dataWatcher.getWatchableObjectInt(23) > 0);
        if (worldObj.isRemote) {
            digParticles();
            return;
        }
        float pitch = isInWater() ? MathHelper.clamp_float((float) (-motionY * 180 / Math.PI * 2.5), -45, 45) : 0;
        Entities.syncAngle(this, 24, getBodyPitch() + MathHelper.clamp_float(pitch - getBodyPitch(), -5, 5));
        float delta = MathHelper.wrapAngleTo180_float(prevRotationYaw - rotationYaw), roll = getSwimAngle();
        roll = isInWater() && Math.abs(delta) > .05F ? roll + (delta > 0 ? 2 : -2)
            : roll - MathHelper.clamp_float(roll, -10, 10);
        Entities.syncAngle(this, 20, MathHelper.clamp_float(roll, -70, 70));
        if (revengeCooldown > 0) revengeCooldown--;
        if (revengeCooldown == 0 && getAITarget() != null) setRevengeTarget(null);
        boolean interrupted = isInWater() || isInLove()
            || getAttackTarget() != null
            || getAITarget() != null
            || revengeCooldown > 0
            || hasPendingReward()
            || moveForward != 0;
        if (isBasking() && (interrupted || baskingTimer > 1000 && rand.nextInt(100) == 0)) setBasking(false);
        else if (!isBasking() && !interrupted && baskingTimer == 0 && rand.nextInt(15) == 0) setBasking(true);
        baskingTimer = isBasking() ? Math.min(1000000, baskingTimer + 1) : 0;
        swimTimer = MathHelper.clamp_int(swimTimer + (isInWater() ? 1 : -1), -1000000, 1000000);
        int bob = dataWatcher.getWatchableObjectInt(23);
        if (bob > 0) setBobTicks(bob - 1);
        else if (!isInWater() && revengeCooldown == 0 && rand.nextInt(300) == 0) setBobTicks(20 + rand.nextInt(20));
        if (reward != null && getHeldItem() == null && ticksExisted % 40 == 0) materializeReward();
        if (ticksExisted % 20 == 0) trace("TICK");
    }

    private static float progress(float p, boolean active) {
        return MathHelper.clamp_float(p + (active ? 1 : -1), 0, 5);
    }

    private void digParticles() {
        if (!isDigging() || !isInWater()) return;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY - .2),
            z = MathHelper.floor_double(posZ);
        Block block = worldObj.getBlock(x, y, z);
        if (!block.isOpaqueCube()) return;
        for (int i = 0, n = 4 + rand.nextInt(2); i < n; i++) worldObj.spawnParticle(
            "blockcrack_" + Block.getIdFromBlock(block) + "_" + worldObj.getBlockMetadata(x, y, z),
            x + rand.nextFloat(),
            y + 1,
            z + rand.nextFloat(),
            rand.nextGaussian() * .02,
            .1 + rand.nextFloat() * .2,
            rand.nextGaussian() * .02);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        float oldSwing = limbSwing, oldAmount = limbSwingAmount;
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        if (isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            if (getAttackTarget() == null) motionY -= .005;
            if (isDigging()) motionY -= .02;
        } else super.moveEntityWithHeading(strafe, forward);
        limbSwing = oldSwing;
        limbSwingAmount = oldAmount;
        gait();
    }

    private void gait() {
        prevLimbSwingAmount = limbSwingAmount;
        float amount = Math.min(1, (float) Math.hypot(posX - prevPosX, posZ - prevPosZ) * (isInWater() ? 4 : 48));
        limbSwingAmount += (amount - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        float before = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, damage);
        if (!worldObj.isRemote && accepted && getHealth() + getAbsorptionAmount() < before) {
            int duration = 100 + rand.nextInt(150);
            revengeCooldown = duration;
            setBasking(false);
            for (Object o : worldObj.getEntitiesWithinAABB(EntitySeal.class, boundingBox.expand(15, 7.5, 15))) {
                EntitySeal seal = (EntitySeal) o;
                seal.revengeCooldown = duration;
                seal.setBasking(false);
                if (source.getEntity() instanceof EntityLivingBase)
                    seal.setRevengeTarget((EntityLivingBase) source.getEntity());
            }
            trace("HERD_PANIC");
        }
        return accepted;
    }

    public boolean wantsFood(ItemStack item) {
        return getHeldItem() == null && !hasPendingReward()
            && reward == null
            && !isInLove()
            && revengeCooldown == 0
            && (SealRegistry.isOffering(item) || SealRegistry.isBreedable(item));
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return wantsFood(stack);
    }

    /** The offering can still be refused by its event; the goal then leaves it where it lies. */
    @Override
    public boolean mayTakeItem(EntityItem dropped) {
        if (worldObj.isRemote || !isEntityAlive()
            || dropped == null
            || dropped.isDead
            || getDistanceSqToEntity(dropped) >= 2
            || !wantsFood(dropped.getEntityItem())) return false;
        ItemStack item = dropped.getEntityItem();
        return !(MinecraftForge.EVENT_BUS.post(new SealOfferingEvent(this, dropped)) || !isEntityAlive()
            || dropped.isDead
            || dropped.getEntityItem() != item
            || !wantsFood(item));
    }

    /**
     * Eats one of the offering, which the goal then takes from the stack on the ground. A third fish in a row from
     * one thrower makes them its feeder, whom it dives for a reward for.
     */
    @Override
    public void onGetItem(EntityItem dropped) {
        ItemStack item = dropped.getEntityItem();
        EntityPlayer thrower = resolveThrower(dropped);
        if (SealRegistry.isOffering(item)) {
            fishFeedings++;
            String sound = SealRegistry.eatingSound();
            if (sound != null) playSound(sound, getSoundVolume(), getSoundPitch());
            if (fishFeedings >= 3) {
                fishFeedings = 0;
                feederUUID = thrower == null ? null : thrower.getUniqueID();
            }
        }
        heal(10);
        setBasking(false);
        trace("OFFERING");
    }

    /** Eats one of an offering at once, as the goal does once it reaches it. */
    public boolean consumeOffering(EntityItem dropped) {
        if (!mayTakeItem(dropped)) return false;
        onGetItem(dropped);
        ItemStack item = dropped.getEntityItem();
        item.stackSize--;
        if (item.stackSize <= 0) dropped.setDead();
        else dropped.setEntityItemStack(item);
        return true;
    }

    protected EntityPlayer resolveThrower(EntityItem dropped) {
        return dropped.func_145800_j() == null ? null : worldObj.getPlayerEntityByName(dropped.func_145800_j());
    }

    /** Called once at the dig threshold; a committed selection survives all navigation interruption. */
    public void commitReward() {
        if (worldObj.isRemote || reward != null || getHeldItem() != null || feederUUID == null) return;
        reward = SealRewards.select(rand);
        materializeReward();
        setDigging(false);
        trace("REWARD_COMMIT");
    }

    /**
     * Whether a committed reward is in its mouth, trying once more to make a pending one: its item's provider may have
     * arrived since.
     */
    boolean rewardInMouth() {
        materializeReward();
        return getHeldItem() != null;
    }

    private void materializeReward() {
        if (reward == null || getHeldItem() != null) return;
        ItemStack item = SealRewards.resolve(reward);
        if (item != null) setCurrentItemOrArmor(0, item);
        else if (!warnedReward) {
            warnedReward = true;
            MobRewind.LOG.warn(
                "Seal {} reward {} is pending an exact item provider; selection retained, not rerolled.",
                getEntityId(),
                reward.key);
        }
    }

    public boolean deliverReward(EntityPlayer player) {
        ItemStack held = getHeldItem();
        if (worldObj.isRemote || player == null
            || feederUUID == null
            || !feederUUID.equals(player.getUniqueID())
            || held == null
            || getDistanceSqToEntity(player) >= 4) return false;
        EntityItem item = new EntityItem(worldObj, posX, posY + getEyeHeight(), posZ, held.copy());
        item.delayBeforeCanPickup = 10;
        double dx = player.posX - posX, dz = player.posZ - posZ,
            dy = player.posY + player.getEyeHeight() - posY - getEyeHeight();
        double yaw = Math.atan2(dz, dx), pitch = Math.atan2(dy, Math.hypot(dx, dz)),
            noise = rand.nextFloat() * Math.PI * 2;
        double amplitude = .02 * rand.nextFloat();
        item.motionX = Math.cos(yaw) * Math.cos(pitch) * .5 + Math.cos(noise) * amplitude;
        item.motionZ = Math.sin(yaw) * Math.cos(pitch) * .5 + Math.sin(noise) * amplitude;
        item.motionY = Math.sin(pitch) * .2 + .1 + (rand.nextFloat() - rand.nextFloat()) * .1;
        if (!worldObj.spawnEntityInWorld(item)) return false;
        setCurrentItemOrArmor(0, null);
        reward = null;
        feederUUID = null;
        warnedReward = false;
        trace("REWARD_DELIVERED");
        return true;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return SealRegistry.isBreedable(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable parent) {
        EntitySeal baby = new EntitySeal(worldObj);
        baby.setArctic(
            SealRegistry
                .isArctic(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ))));
        return baby;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        SealGroup group = data instanceof SealGroup ? (SealGroup) data : new SealGroup(rand.nextInt(2));
        setVariant(group.variant);
        setArctic(
            SealRegistry
                .isArctic(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ))));
        if (group.count++ > 0 && rand.nextFloat() <= .05F) setGrowingAge(-24000);
        setAir(4800);
        rotationPitch = 0;
        return group;
    }

    private static final class SealGroup implements IEntityLivingData {

        final int variant;
        int count;

        SealGroup(int variant) {
            this.variant = variant;
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Block ground = worldObj.getBlock(x, y - 1, z);
        BiomeGenBase biome = worldObj.getBiomeGenForCoords(x, z);
        boolean valid = biome == BiomeGenBase.frozenOcean ? ground == Blocks.ice
            : SealRegistry.isDiggable(ground) || ground == Blocks.stone
                || ground == Blocks.hardened_clay
                || ground == Blocks.stained_hardened_clay
                || ground == Blocks.ice
                || ground == Blocks.packed_ice
                || ground == Blocks.snow;
        return valid && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && (MobConfig.sealSpawnRolls <= 1 || rand.nextInt(MobConfig.sealSpawnRolls) == 0);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:seal_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:seal_hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:seal_hurt";
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Arctic", isArctic());
        tag.setBoolean("Basking", isBasking());
        tag.setInteger("BaskingTimer", baskingTimer);
        tag.setInteger("SwimTimer", swimTimer);
        tag.setInteger("FishFeedings", fishFeedings);
        tag.setInteger("Variant", getVariant());
        if (feederUUID != null) tag.setString("FeederUUID", feederUUID.toString());
        if (reward != null) {
            tag.setString("SealReward", reward.key);
            tag.setInteger("SealRewardCount", reward.count);
            tag.setFloat("SealRewardDamage", reward.damageFraction);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setArctic(tag.getBoolean("Arctic"));
        setBasking(tag.getBoolean("Basking"));
        baskingTimer = MathHelper.clamp_int(tag.getInteger("BaskingTimer"), 0, 1000000);
        swimTimer = tag.hasKey("SwimTimer") ? MathHelper.clamp_int(tag.getInteger("SwimTimer"), -1000000, 1000000)
            : -1000;
        fishFeedings = MathHelper.clamp_int(tag.getInteger("FishFeedings"), 0, 2);
        setVariant(tag.getInteger("Variant"));
        feederUUID = null;
        reward = null;
        try {
            if (tag.hasKey("FeederUUID")) feederUUID = UUID.fromString(tag.getString("FeederUUID"));
        } catch (IllegalArgumentException ignored) { /* Invalid legacy data must not crash chunk loading. */ }
        String key = tag.getString("SealReward");
        if (!key.isEmpty() && key.length() <= 128) {
            float damage = tag.getFloat("SealRewardDamage");
            reward = new SealRewards.Selection(
                key,
                MathHelper.clamp_int(tag.getInteger("SealRewardCount"), 1, 64),
                Float.isFinite(damage) ? MathHelper.clamp_float(damage, -1, 1) : -1);
        }
        setDigging(false);
        setBobTicks(0);
        warnedReward = false;
        equipmentDropChances[0] = 2;
    }

    public void trace(String action) {
        if (!getCustomNameTag().startsWith("SealTrace")) return;
        MobRewind.LOG.info(
            "[SealTrace] side={} id={} tick={} action={} xyz={},{},{} water={} air={} yaw={} head={} pitch={} bask={} dig={} fish={} owner={} reward={}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            action,
            posX,
            posY,
            posZ,
            isInWater(),
            getAir(),
            rotationYaw,
            rotationYawHead,
            getBodyPitch(),
            isBasking(),
            isDigging(),
            fishFeedings,
            feederUUID,
            pendingRewardKey());
        MobRewind.LOG.info(
            "[SealPath] id={} tick={} motion={},{},{} collision={}",
            getEntityId(),
            ticksExisted,
            motionX,
            motionY,
            motionZ,
            isCollidedHorizontally);
    }

    private static boolean water(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    /**
     * Alex's Mobs' {@code SealAIBask}: holds still while it basks on land, until it is hurt or given a target. As
     * before, food on the ground nearby gets it up, rather than leaving it to fight its resting.
     */
    private static final class BaskGoal extends ModernGoal<EntitySeal> {

        BaskGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isBasking() || mob.isInWater() || !mob.available() || mob.hasPendingReward()) return false;
            // Its resting stops the path the food goal walks, so it gives way at once.
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(8, 3, 8))) {
                EntityItem item = (EntityItem) o;
                if (!item.isDead && mob.wantsFood(item.getEntityItem())) {
                    mob.setBasking(false);
                    return false;
                }
            }
            return true;
        }

        @Override
        public void tick() {
            navigation().stop();
        }

        @Override
        public void stop() {
            mob.setBasking(false);
        }
    }

    /**
     * Alex's Mobs' {@code SealAIDiveForItems}: for a player who fed it three fish it dives to diggable ground under
     * water within 7 blocks, digs there for 100 of its ticks and brings the player what it found. The reward is chosen
     * once, when the digging is done, and kept through any interruption until it is handed over.
     */
    private static final class DiveGoal extends ModernGoal<EntitySeal> {

        private int[] dig;
        private int digTicks, elapsed, nextSearch;

        DiveGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.available() || mob.feeder() == null || mob.ticksExisted < nextSearch) return false;
            if (mob.rewardInMouth()) return true;
            // A reward still waiting for its item holds nothing: the seal goes about its business meanwhile.
            if (!mob.pendingRewardKey()
                .isEmpty()) {
                nextSearch = mob.ticksExisted + 20;
                return false;
            }
            nextSearch = mob.ticksExisted + 20;
            dig = null;
            World world = mob.worldObj;
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                bz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int px = bx + random().nextInt(15) - 7, pz = bz + random().nextInt(15) - 7,
                    py = by + (mob.isInWater() ? 0 : 3);
                if (!world.blockExists(px, py, pz)) continue;
                while (py > 1 && world.isAirBlock(px, py, pz)) py--;
                if (!water(world, px, py, pz)) continue;
                while (py > 1 && water(world, px, py, pz)) py--;
                if (SealRegistry.isDiggable(world.getBlock(px, py, pz), world.getBlockMetadata(px, py, pz))
                    && water(world, px, py + 1, pz)) {
                    dig = new int[] { px, py, pz };
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            digTicks = elapsed = 0;
            mob.setBasking(false);
            mob.trace("DIVE_START");
        }

        @Override
        public boolean canContinueToUse() {
            return mob.available() && mob.feeder() != null
                && elapsed < 1200
                && (mob.getHeldItem() != null || mob.pendingRewardKey()
                    .isEmpty() && dig != null
                    && water(mob.worldObj, dig[0], dig[1] + 1, dig[2]));
        }

        @Override
        public void tick() {
            elapsed++;
            mob.setBasking(false);
            if (mob.getHeldItem() != null) {
                mob.setDigging(false);
                EntityPlayer player = mob.feeder();
                if (mob.deliverReward(player)) {
                    navigation().stop();
                    return;
                }
                navigation().moveTo(player, 1.0D);
            } else if (dig != null) {
                if (mob.getDistanceSq(dig[0] + .5, dig[1] + 1.5, dig[2] + .5) < 2) {
                    navigation().stop();
                    mob.setDigging(true);
                    digTicks++;
                    if (digTicks % 5 == 0) mob.playSound(
                        mob.worldObj.getBlock(dig[0], dig[1], dig[2]).stepSound.getStepResourcePath(),
                        1,
                        .5F + random().nextFloat() * .5F);
                    if (digTicks >= 100) {
                        mob.commitReward();
                        digTicks = 0;
                    }
                } else {
                    mob.setDigging(false);
                    navigation().moveTo(dig[0] + .5, dig[1] + 1, dig[2] + .5, 1.0D);
                }
            }
        }

        @Override
        public void stop() {
            navigation().stop();
            mob.setDigging(false);
            dig = null;
            digTicks = elapsed = 0;
        }
    }
}
