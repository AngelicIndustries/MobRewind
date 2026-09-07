/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Locale;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.PlatypusGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.SealPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ItemPlatypusBucket;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.item.PlatypusRewards;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Amphibious animal. Watcher20 contains sensing/visual/digging/fedora/bucket/egg bits. */
public class EntityPlatypus extends EntityAnimal implements IModernBabyGrowthAnimal {

    private static final java.util.regex.Pattern FORMATTING = java.util.regex.Pattern
        .compile("\u00a7[0-9A-FK-OR]", java.util.regex.Pattern.CASE_INSENSITIVE);

    public float prevInWaterProgress, inWaterProgress, prevDigProgress, digProgress;
    public boolean superCharged;
    private boolean noAI, acting;
    private int swimTimer = -1000, digTime, maximumRewards = 3, retryTicks;
    private ItemStack pendingReward;
    private PlatypusGoals.Move movement;

    public EntityPlatypus(World world) {
        super(world);
        setSize(.8F, .5F);
        setScale(1);
        setAir(4800);
        stepHeight = 1;
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SealPathNavigator(this, world));
        movement = new PlatypusGoals.Move(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        PlatypusGoals.install(this);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            getJumpHelper().doJump();
            setJumping(false);
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            setRevengeTarget(null);
            setDigging(false);
            setSensingVisual(false);
            setMoveForward(0);
            setAIMoveSpeed(0);
            if (movement != null) movement.stop();
        }
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(20) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, Byte.valueOf((byte) (value ? flags | bit : flags & ~bit)));
    }

    public boolean isSensing() {
        return flag(1);
    }

    public void setSensing(boolean v) {
        flag(1, v);
    }

    public boolean isSensingVisual() {
        return flag(2);
    }

    public void setSensingVisual(boolean v) {
        flag(2, v);
    }

    public boolean isDigging() {
        return flag(4);
    }

    public void setDigging(boolean v) {
        flag(4, v);
    }

    public boolean hasFedora() {
        return flag(8);
    }

    public void setFedora(boolean v) {
        flag(8, v);
    }

    public boolean fromBucket() {
        return flag(16);
    }

    public void setFromBucket(boolean v) {
        flag(16, v);
    }

    public boolean hasEgg() {
        return flag(32);
    }

    public void setHasEgg(boolean v) {
        flag(32, v);
    }

    public int getSwimTimer() {
        return swimTimer;
    }

    public void setSwimTimer(int value) {
        swimTimer = MathHelper.clamp_int(value, -12000, 12000);
    }

    public boolean shouldEnterWater() {
        return (getAITarget() != null || swimTimer <= -1000 || isSensing()) && !hasEgg();
    }

    public boolean shouldLeaveWater() {
        return swimTimer > 600 && !isSensing() || hasEgg();
    }

    public boolean isPerry() {
        return hasCustomNameTag() && FORMATTING.matcher(getCustomNameTag())
            .replaceAll("")
            .toLowerCase(Locale.ROOT)
            .contains("perry");
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return PlatypusRegistry.isBreedable(s);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityPlatypus(worldObj);
    }

    @Override
    protected boolean canDespawn() {
        return !fromBucket() && !hasCustomNameTag() && !isSensing() && !hasEgg();
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return !worldObj.provider.hasNoSky && y < 67
            && PlatypusRegistry.isSpawnBase(worldObj, x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && (MobConfig.platypusSpawnRolls <= 0 || rand.nextInt(MobConfig.platypusSpawnRolls) == 0);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAir(4800);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean isPushedByWater() {
        return false;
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
        setAir(300);
        super.onEntityUpdate();
        if (!worldObj.isRemote && isEntityAlive()) {
            if (isInsideOfMaterial(Material.water) && !isPotionActive(Potion.waterBreathing)) {
                setAir(decreaseAirSupply(air));
                if (getAir() <= -20) {
                    setAir(0);
                    attackEntityFrom(DamageSource.drown, 2);
                }
            } else setAir(4800);
        }
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevInWaterProgress = inWaterProgress;
        prevDigProgress = digProgress;
        inWaterProgress = MathHelper.clamp_float(inWaterProgress + (isInWater() ? 1 : -1), 0, 5);
        digProgress = MathHelper.clamp_float(digProgress + (isDigging() && isInWater() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            swimTimer = MathHelper.clamp_int(swimTimer + (isInWater() ? 1 : -1), -12000, 12000);
            if (retryTicks > 0) retryTicks--;
            if (ticksExisted % 20 == 0 && ticksExisted <= 3000) trace("TICK");
        } else if (isEntityAlive()) MobRewind.proxy.platypusParticles(this);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        float oldSwing = limbSwing, oldAmount = limbSwingAmount;
        if (noAI) {
            strafe = forward = 0;
            setAIMoveSpeed(0);
        }
        if (isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            motionY += movement == null ? 0 : movement.verticalInput();
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
        } else super.moveEntityWithHeading(strafe, forward);
        limbSwing = oldSwing;
        limbSwingAmount = oldAmount;
        gait();
    }

    private void gait() {
        prevLimbSwingAmount = limbSwingAmount;
        float value = Math.min(
            1,
            (float) Math.sqrt(
                (posX - prevPosX) * (posX - prevPosX) + (posY - prevPosY) * (posY - prevPosY)
                    + (posZ - prevPosZ) * (posZ - prevPosZ))
                * 4);
        limbSwingAmount += (value - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 10;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:platypus_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:platypus_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (hasFedora()) entityDropItem(new ItemStack(ModItems.FEDORA), 0);
    }

    public boolean allowed(Kind kind, Entity other, int x, int y, int z, ItemStack stack) {
        return !MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(kind, worldObj, this, other, x, y, z, stack));
    }

    private boolean heldFresh(EntityPlayer player, ItemStack s, ItemStack before) {
        return !isDead && isEntityAlive()
            && player.isEntityAlive()
            && player.worldObj == worldObj
            && player.getHeldItem() == s
            && ItemStack.areItemStacksEqual(s, before);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack s = player.getHeldItem();
        if (s == null) return super.interact(player);
        if (s.getItem() == Items.water_bucket) return ItemPlatypusBucket.capture(this, player, s);
        Kind kind = s.getItem() == ModItems.FEDORA && !hasFedora() ? Kind.EQUIP
            : PlatypusRegistry.isChargeable(s) && !isSensing() ? Kind.FEED : null;
        boolean breeding = kind == null && isBreedingItem(s)
            && (isChild() || getGrowingAge() == 0 && !isInLove() && !hasEgg());
        if (kind == null && !breeding) return isBreedingItem(s) ? false : super.interact(player);
        if (worldObj.isRemote) return true;
        if (acting) return false;
        acting = true;
        try {
            ItemStack before = s.copy();
            if (!allowed(
                kind == null ? Kind.FEED : kind,
                player,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                s) || !heldFresh(player, s, before)) return false;
            if (breeding) return super.interact(player);
            if (kind == Kind.EQUIP) {
                if (hasFedora()) return false;
                setFedora(true);
            } else {
                if (isSensing()) return false;
                beginSensing(PlatypusRegistry.isSuperChargeable(s));
            }
            if (!player.capabilities.isCreativeMode) --s.stackSize;
            trace(kind.name());
            return true;
        } finally {
            acting = false;
        }
    }

    public void beginSensing(boolean charged) {
        superCharged = charged;
        setSensing(true);
        setDigging(false);
        digTime = 0;
        maximumRewards = 2 + rand.nextInt(5);
        pendingReward = null;
        retryTicks = 0;
    }

    public boolean eatDropped(EntityItem item) {
        if (acting || worldObj.isRemote
            || isSensing()
            || isInLove()
            || item == null
            || item.isDead
            || !PlatypusRegistry.isFood(item.getEntityItem())
            || getDistanceSqToEntity(item) > 2
            || !getEntitySenses().canSee(item)) return false;
        ItemStack s = item.getEntityItem(), before = s.copy();
        acting = true;
        try {
            if (!allowed(
                Kind.FEED,
                item,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                s) || isDead || item.isDead || item.getEntityItem() != s || !ItemStack.areItemStacksEqual(s, before))
                return false;
            boolean charge = PlatypusRegistry.isChargeable(s), sup = PlatypusRegistry.isSuperChargeable(s);
            if (--s.stackSize <= 0) item.setDead();
            else item.setEntityItemStack(s);
            if (charge) beginSensing(sup);
            playSound("mob.cat.eat", 1, getSoundPitch());
            trace("DROPPED_FOOD");
            return true;
        } finally {
            acting = false;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        double mx = motionX, my = motionY, mz = motionZ;
        int immunity = hurtResistantTime, hurt = hurtTime, maxHurt = maxHurtTime;
        float last = lastDamage, oldYaw = attackedAtYaw;
        EntityLivingBase revenge = getAITarget();
        boolean hit = super.attackEntityFrom(source, amount);
        boolean accepted = hit && getHealth() + getAbsorptionAmount() < before;
        if (!accepted) {
            motionX = mx;
            motionY = my;
            motionZ = mz;
            hurtResistantTime = immunity;
            hurtTime = hurt;
            maxHurtTime = maxHurt;
            lastDamage = last;
            attackedAtYaw = oldYaw;
            setRevengeTarget(revenge);
            return false;
        }
        if (!worldObj.isRemote && !acting && source.getSourceOfDamage() instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) source.getSourceOfDamage();
            acting = true;
            try {
                if (attacker != this && attacker.isEntityAlive()
                    && allowed(
                        Kind.POISON,
                        attacker,
                        MathHelper.floor_double(posX),
                        MathHelper.floor_double(posY),
                        MathHelper.floor_double(posZ),
                        null))
                    attacker.addPotionEffect(new PotionEffect(Potion.poison.id, 100, 0));
            } finally {
                acting = false;
            }
        }
        trace("HURT");
        return true;
    }

    public int getDigTime() {
        return digTime;
    }

    public int getMaximumRewards() {
        return maximumRewards;
    }

    public boolean advanceDig(int x, int y, int z) {
        if (noAI || acting || worldObj.isRemote || !isSensing() || retryTicks > 0) return false;
        int next = digTime + 1;
        boolean payout = next % PlatypusRewards.divisor(maximumRewards) == 0;
        if (payout) {
            if (pendingReward == null) pendingReward = PlatypusRewards.select(rand, superCharged);
            acting = true;
            try {
                ItemStack before = pendingReward.copy();
                if (!allowed(Kind.REWARD, null, x, y, z, pendingReward) || !isEntityAlive()
                    || !isSensing()
                    || !ItemStack.areItemStacksEqual(before, pendingReward)) {
                    retryTicks = 20;
                    return false;
                }
                EntityItem drop = new EntityItem(worldObj, posX, posY, posZ, before.copy());
                drop.motionX *= .2;
                drop.motionY *= .2;
                drop.motionZ *= .2;
                if (!worldObj.spawnEntityInWorld(drop) || drop.isDead
                    || !isEntityAlive()
                    || !isSensing()
                    || !ItemStack.areItemStacksEqual(before, pendingReward)) {
                    drop.setDead();
                    retryTicks = 20;
                    return false;
                }
                pendingReward = null;
                trace("REWARD");
            } finally {
                acting = false;
            }
        }
        digTime = next;
        if (digTime % 5 == 0)
            playSound(worldObj.getBlock(x, y, z).stepSound.getStepResourcePath(), 1, .5F + rand.nextFloat() * .5F);
        if (digTime >= 100) {
            setSensing(false);
            setDigging(false);
            digTime = 0;
            trace("DIG_COMPLETE");
        } else setDigging(true);
        return true;
    }

    public ItemStack saveToBucket() {
        ItemStack stack = new ItemStack(ModItems.PLATYPUS_BUCKET);
        NBTTagCompound root = new NBTTagCompound(), data = new NBTTagCompound();
        writeEntityToNBT(data);
        root.setTag("PlatypusData", data);
        stack.setTagCompound(root);
        if (hasCustomNameTag()) stack.setStackDisplayName(getCustomNameTag());
        return stack;
    }

    public void loadFromBucket(ItemStack stack) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("PlatypusData", 10))
            readEntityFromNBT(
                stack.getTagCompound()
                    .getCompoundTag("PlatypusData"));
        if (stack.hasDisplayName()) setCustomNameTag(stack.getDisplayName());
        setFromBucket(true);
        func_110163_bv();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Fedora", hasFedora());
        n.setBoolean("Sensing", isSensing());
        n.setBoolean("FromBucket", fromBucket());
        n.setBoolean("HasEgg", hasEgg());
        n.setBoolean("SuperCharged", superCharged);
        n.setBoolean("NoAI", noAI);
        n.setInteger("SwimTimer", swimTimer);
        n.setInteger("DigTime", digTime);
        n.setInteger("MaximumRewards", maximumRewards);
        if (pendingReward != null) n.setTag("PendingReward", pendingReward.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setFedora(n.getBoolean("Fedora"));
        setSensing(n.getBoolean("Sensing"));
        setFromBucket(n.getBoolean("FromBucket"));
        setHasEgg(n.getBoolean("HasEgg"));
        superCharged = n.getBoolean("SuperCharged");
        setSwimTimer(n.hasKey("SwimTimer") ? n.getInteger("SwimTimer") : -1000);
        digTime = MathHelper.clamp_int(n.getInteger("DigTime"), 0, 99);
        maximumRewards = MathHelper.clamp_int(n.hasKey("MaximumRewards") ? n.getInteger("MaximumRewards") : 3, 2, 6);
        pendingReward = n.hasKey("PendingReward", 10)
            ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("PendingReward"))
            : null;
        if (pendingReward != null)
            pendingReward.stackSize = MathHelper.clamp_int(pendingReward.stackSize, 1, pendingReward.getMaxStackSize());
        setDigging(false);
        setSensingVisual(false);
        setNoAI(n.getBoolean("NoAI"));
    }

    public void trace(String action) {
        if (!worldObj.isRemote && hasCustomNameTag() && getCustomNameTag().startsWith("PlatypusTrace"))
            MobRewind.LOG.info(
                "[PlatypusTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} hp={} baby={} sensing={} digging={} digTime={} max={} super={} egg={} swimTimer={} air={}",
                action,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                renderYawOffset,
                getHealth(),
                isChild(),
                isSensing(),
                isDigging(),
                digTime,
                maximumRewards,
                superCharged,
                hasEgg(),
                swimTimer,
                getAir());
    }
}
