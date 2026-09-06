/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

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

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.seal.SealOfferingEvent;
import org.fentanylsolutions.mobrewind.api.seal.SealRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.SealGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.SealMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SealPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.SealRewards;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Watchers:20 roll float,21 bask/dig/arctic flags byte,22 variant byte,23 bob int,24 body pitch float. */
public class EntitySeal extends EntityAnimal implements IModernBabyGrowthAnimal {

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
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SealPathNavigator(this, world));
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(new SealMoveHelper(this));
        SealGoals.install(this);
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

    public boolean shouldEnterWater() {
        return !shouldLeaveWater() && swimTimer <= -1000;
    }

    public boolean shouldLeaveWater() {
        return riddenByEntity == null
            && (swimTimer > 600 || getAttackTarget() != null && !getAttackTarget().isInWater());
    }

    public boolean hasPendingReward() {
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
        dataWatcher
            .updateObject(24, Float.valueOf(getBodyPitch() + MathHelper.clamp_float(pitch - getBodyPitch(), -5, 5)));
        float delta = MathHelper.wrapAngleTo180_float(prevRotationYaw - rotationYaw), roll = getSwimAngle();
        roll = isInWater() && Math.abs(delta) > .05F ? roll + (delta > 0 ? 2 : -2)
            : roll - MathHelper.clamp_float(roll, -10, 10);
        dataWatcher.updateObject(20, Float.valueOf(MathHelper.clamp_float(roll, -70, 70)));
        if (revengeCooldown > 0) revengeCooldown--;
        if (revengeCooldown == 0 && getAITarget() != null) setRevengeTarget(null);
        boolean interrupted = isInWater() || isInLove()
            || getAttackTarget() != null
            || getAITarget() != null
            || revengeCooldown > 0
            || hasPendingReward()
            || getMoveHelper().isUpdating();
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
            && !isInLove()
            && revengeCooldown == 0
            && (SealRegistry.isOffering(item) || SealRegistry.isBreedable(item));
    }

    public boolean consumeOffering(EntityItem dropped) {
        if (worldObj.isRemote || !isEntityAlive()
            || dropped == null
            || dropped.isDead
            || getDistanceSqToEntity(dropped) >= 2
            || !wantsFood(dropped.getEntityItem())) return false;
        ItemStack item = dropped.getEntityItem();
        if (MinecraftForge.EVENT_BUS.post(new SealOfferingEvent(this, dropped)) || !isEntityAlive()
            || dropped.isDead
            || dropped.getEntityItem() != item
            || !wantsFood(item)) return false;
        EntityPlayer thrower = resolveThrower(dropped);
        boolean fish = SealRegistry.isOffering(item);
        item.stackSize--;
        if (item.stackSize <= 0) dropped.setDead();
        else dropped.setEntityItemStack(item);
        if (fish) {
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
        net.minecraft.pathfinding.PathEntity path = getNavigator().getPath();
        MobRewind.LOG.info(
            "[SealPath] id={} tick={} motion={},{},{} collision={} path={} control={}",
            getEntityId(),
            ticksExisted,
            motionX,
            motionY,
            motionZ,
            isCollidedHorizontally,
            path == null ? "none"
                : path.getCurrentPathIndex() + "/" + path.getCurrentPathLength() + " next=" + path.getPosition(this),
            ((SealMoveHelper) getMoveHelper()).debugState());
    }
}
