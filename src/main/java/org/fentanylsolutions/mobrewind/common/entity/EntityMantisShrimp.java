/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpWorkEvent;
import org.fentanylsolutions.mobrewind.common.entity.ai.AmphibiousPathNavigator;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpMoveHelper;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Amphibious tamed worker. Intent steering, hit acceptance and jobs have one server authority. */
public final class EntityMantisShrimp extends EntityTameable
    implements IModernBabyGrowthAnimal, IModernKnockbackEntity {

    private static final int RIGHT_PITCH = 20, RIGHT_YAW = 21, LEFT_PITCH = 22, LEFT_YAW = 23, PUNCH = 24, COMMAND = 25,
        VARIANT = 26, MOISTURE = 27;
    public float prevRightPitch, prevRightYaw, prevLeftPitch, prevLeftYaw, prevInWaterProgress, inWaterProgress,
        prevPunchProgress, punchProgress;
    private final float[] eyeTargets = new float[4];
    private final int[] eyeCooldowns = new int[2];
    private int fishFeedings, moistureAttackTime;
    private EntityLivingBase punchVictim;
    private final MantisShrimpMoveHelper controller;
    private boolean equipmentTransaction;
    private boolean noAI;
    private org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpWork.Heat cookingHeat;
    public float swimVertical;

    public EntityMantisShrimp(World world) {
        super(world);
        setSize(1.25F, 1.2F);
        stepHeight = 1;
        controller = new MantisShrimpMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(controller);
        ((AccessorEntityLiving) (Object) this)
            .mobrewind$setLookHelper(new net.minecraft.entity.ai.EntityLookHelper(this) {

                @Override
                public void onUpdateLook() {
                    float pitch = rotationPitch;
                    super.onUpdateLook();
                    // Legacy look control resets pitch to zero every tick; swimming owns that servo.
                    if (isInWater() && controller.isUpdating()) rotationPitch = pitch;
                }
            });
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new AmphibiousPathNavigator(this, world));
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) (Object) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(5);
            }

            @Override
            public boolean shouldExecute() {
                return isSitting();
            }

            @Override
            public void updateTask() {
                stopMoving();
            }

            @Override
            public void startExecuting() {
                stopMoving();
            }
        });
        tasks.addTask(1, new EntityAIMate(this, .8) {

            @Override
            public boolean shouldExecute() {
                return !isSitting() && super.shouldExecute();
            }

            @Override
            public void startExecuting() {
                setAttackTarget(null);
                super.startExecuting();
            }
        });
        tasks.addTask(2, new MantisShrimpGoals.Mine(this));
        tasks.addTask(2, new MantisShrimpGoals.Cook(this));
        tasks.addTask(3, new MantisShrimpGoals.Follow(this));
        tasks.addTask(4, new MantisShrimpGoals.Melee(this));
        tasks.addTask(5, new MantisShrimpGoals.FindWater(this));
        tasks.addTask(6, new MantisShrimpGoals.Tempt(this));
        tasks.addTask(7, new MantisShrimpGoals.Wander(this));
        tasks.addTask(8, new EntityAILookIdle(this));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(
            3,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                60,
                true,
                false,
                e -> e instanceof EntityLivingBase && validVictim((EntityLivingBase) e)
                    && MantisShrimpRegistry.prey((EntityLivingBase) e)) {

                @Override
                public boolean shouldExecute() {
                    return !isInLove() && !isSitting() && getCommand() != 3 && super.shouldExecute();
                }

                @Override
                public boolean continueExecuting() {
                    return !isInLove() && !isSitting() && getCommand() != 3 && super.continueExecuting();
                }
            });
        targetTasks.addTask(4, new EntityAIHurtByTarget(this, false));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        for (int i = 20; i <= 23; i++) dataWatcher.addObject(i, 0F);
        for (int i = 24; i <= 26; i++) dataWatcher.addObject(i, 0);
        dataWatcher.addObject(MOISTURE, 60000);
        dataWatcher.addObject(28, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.1);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            stopMoving();
            releaseCookingHeat();
        }
    }

    public void setCookingHeat(org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpWork.Heat heat) {
        if (cookingHeat != heat) releaseCookingHeat();
        cookingHeat = heat;
    }

    private void releaseCookingHeat() {
        if (cookingHeat != null) {
            cookingHeat.close();
            cookingHeat = null;
        }
    }

    @Override
    public void setDead() {
        releaseCookingHeat();
        super.setDead();
    }

    @Override
    public void onDeath(DamageSource source) {
        releaseCookingHeat();
        super.onDeath(source);
    }

    @Override
    public boolean isCreatureType(net.minecraft.entity.EnumCreatureType type, boolean forSpawnCount) {
        return type == net.minecraft.entity.EnumCreatureType.waterCreature;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
        else stopMoving();
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed();
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public int getTotalArmorValue() {
        return 8;
    }

    @Override
    protected float applyArmorCalculations(DamageSource source, float damage) {
        return source.isUnblockable() ? damage : EntityAlligatorSnappingTurtle.armoredDamage(damage, 8, 0);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int value) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(value, 0, 3));
        setSitting(value == 2);
        if (isSitting()) stopMoving();
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int value) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(value, 0, 3));
    }

    public int getMoistness() {
        return dataWatcher.getWatchableObjectInt(MOISTURE);
    }

    public void setMoistness(int value) {
        dataWatcher.updateObject(MOISTURE, MathHelper.clamp_int(value, 0, 60000));
    }

    public int getFishFeedings() {
        return fishFeedings;
    }

    public boolean isLeftHanded() {
        return dataWatcher.getWatchableObjectByte(28) != 0;
    }

    public void setLeftHanded(boolean left) {
        dataWatcher.updateObject(28, (byte) (left ? 1 : 0));
    }

    public int getPunchTick() {
        return dataWatcher.getWatchableObjectInt(PUNCH);
    }

    public float getEyePitch(boolean left) {
        return dataWatcher.getWatchableObjectFloat(left ? LEFT_PITCH : RIGHT_PITCH);
    }

    public float getEyeYaw(boolean left) {
        return dataWatcher.getWatchableObjectFloat(left ? LEFT_YAW : RIGHT_YAW);
    }

    public boolean bucket() {
        return getHeldItem() != null && getHeldItem().getItem() == Items.water_bucket;
    }

    public boolean free() {
        return isEntityAlive() && !isSitting() && !isInLove() && getAttackTarget() == null;
    }

    public boolean availableForCooking() {
        return isEntityAlive() && !isSitting() && !isInLove();
    }

    public boolean isOwner(EntityPlayer player) {
        return isTamed() && player != null
            && player.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    public void stopMoving() {
        getNavigator().clearPathEntity();
        if (controller != null) controller.stop();
        moveForward = moveStrafing = swimVertical = 0;
    }

    public boolean validVictim(EntityLivingBase e) {
        return e != null && e != this
            && e.isEntityAlive()
            && e.worldObj == worldObj
            && !(e instanceof EntityMantisShrimp)
            && !(e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage)
            && !(e instanceof EntityPlayer && isOwner((EntityPlayer) e))
            && !(e instanceof EntityTameable && isTamed()
                && func_152113_b().equals(((EntityTameable) e).func_152113_b()));
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        super.setAttackTarget(isInLove() || !validVictim(target) ? null : target);
    }

    public boolean clearLine(double x, double y, double z) {
        return worldObj.func_147447_a(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x, y, z),
            false,
            true,
            false) == null;
    }

    public boolean clearBlock(int x, int y, int z) {
        MovingObjectPosition ray = worldObj.func_147447_a(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x + .5, y + .5, z + .5),
            false,
            true,
            false);
        return ray == null || ray.blockX == x && ray.blockY == y && ray.blockZ == z;
    }

    public void punch() {
        if (!worldObj.isRemote && getPunchTick() == 0 && punchProgress == 0) {
            dataWatcher.updateObject(PUNCH, 4);
            punchVictim = getAttackTarget();
            trace("PUNCH_START");
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity victim) {
        if (victim instanceof EntityLivingBase && getAttackTarget() == victim) punch();
        return true;
    }

    private void hit() {
        EntityLivingBase e = punchVictim;
        punchVictim = null;
        if (!validVictim(e) || getDistanceToEntity(e) >= 2.8
            || !clearLine(e.posX, e.posY + e.getEyeHeight() * .5, e.posZ)) return;
        float before = e.getHealth() + e.getAbsorptionAmount();
        double mx = e.motionX, my = e.motionY, mz = e.motionZ;
        boolean accepted = e.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
            && e.getHealth() + e.getAbsorptionAmount() < before;
        if (!accepted) {
            e.motionX = mx;
            e.motionY = my;
            e.motionZ = mz;
            trace("PUNCH_REJECTED");
            return;
        }
        double dx = e.posX - posX, dz = e.posZ - posZ, len = Math.hypot(dx, dz),
            resist = MathHelper.clamp_double(
                e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue(),
                0,
                1);
        if (len > 1E-8) {
            e.motionX = e.motionX * .5 + dx / len * 1.7 * (1 - resist);
            e.motionZ = e.motionZ * .5 + dz / len * 1.7 * (1 - resist);
        }
        e.motionY += .8 * (1 - resist);
        e.velocityChanged = true;
        if (!e.isInWater()) e.setFire(2);
        trace("PUNCH_HIT");
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevRightPitch = getEyePitch(false);
        prevRightYaw = getEyeYaw(false);
        prevLeftPitch = getEyePitch(true);
        prevLeftYaw = getEyeYaw(true);
        prevInWaterProgress = inWaterProgress;
        prevPunchProgress = punchProgress;
        inWaterProgress = MathHelper.clamp_float(inWaterProgress + (isInWater() ? 1 : -1), 0, 5);
        int tick = getPunchTick();
        if (tick > 0) {
            punchProgress = Math.min(2, punchProgress + 1);
            if (worldObj.isRemote) {
                if (prevPunchProgress == 2 && isInWater())
                    for (int i = 0, n = 10 + rand.nextInt(8); i < n; i++) worldObj.spawnParticle(
                        "bubble",
                        posX + (rand.nextDouble() - .5) * width,
                        posY + height * .5,
                        posZ + (rand.nextDouble() - .5) * width,
                        0,
                        0,
                        0);
            } else {
                if (tick == 2) hit();
                if (prevPunchProgress == 1) playSound("mobrewind:mantis_shrimp_snap", 1, 1);
                dataWatcher.updateObject(PUNCH, tick - 1);
            }
        } else punchProgress = Math.max(0, punchProgress - .25F);
        if (worldObj.isRemote) return;
        eyes();
        if (!availableForCooking() || !MantisShrimpRegistry.rice(getHeldItem()) || noAI) releaseCookingHeat();
        if (isInLove()) setAttackTarget(null);
        if (!noAI) {
            if (isWet() || bucket()) setMoistness(60000);
            else {
                setMoistness(getMoistness() - 1);
                if (getMoistness() == 0 && moistureAttackTime-- <= 0) {
                    setCommand(0);
                    attackEntityFrom(DamageSource.generic, rand.nextInt(2) == 0 ? 1 : 0);
                    moistureAttackTime = 20;
                }
            }
        }
        if (ganymedes01.etfuturum.potion.ModPotions.levitation != null
            && isPotionActive(ganymedes01.etfuturum.potion.ModPotions.levitation)) motionY *= .5;
        if (MobConfig.debugMantisShrimp && ticksExisted % 20 == 0) trace("TICK");
    }

    public static float eyeStep(float value, float target) {
        if (!Float.isFinite(value)) value = 0;
        if (!Float.isFinite(target)) target = 0;
        return MathHelper.clamp_float(value + MathHelper.clamp_float(target - value, -4, 4), -30, 30);
    }

    private void eyes() {
        for (int eye = 0; eye < 2; eye++) {
            int id = 20 + eye * 2;
            if (eyeCooldowns[eye] > 0) eyeCooldowns[eye]--;
            if (eyeCooldowns[eye] == 0 && Math.abs(dataWatcher.getWatchableObjectFloat(id) - eyeTargets[eye * 2]) < .5
                && Math.abs(dataWatcher.getWatchableObjectFloat(id + 1) - eyeTargets[eye * 2 + 1]) < .5
                && rand.nextInt(20) == 0) {
                eyeTargets[eye * 2] = rand.nextFloat() * 60 - 30;
                eyeTargets[eye * 2 + 1] = rand.nextFloat() * 60 - 30;
                eyeCooldowns[eye] = 3 + rand.nextInt(15);
            }
            for (int axis = 0; axis < 2; axis++) dataWatcher.updateObject(
                id + axis,
                eyeStep(dataWatcher.getWatchableObjectFloat(id + axis), eyeTargets[eye * 2 + axis]));
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack s = player.getCurrentEquippedItem();
        if (equipmentTransaction) return false;
        if (isBreedingItem(s) && (getGrowingAge() < 0 || getGrowingAge() == 0 && !isInLove()))
            return super.interact(player);
        if (!isTamed() && MantisShrimpRegistry.tame(s)) {
            if (!worldObj.isRemote) {
                consume(player, s);
                fishFeedings = Math.min(31, fishFeedings + 1);
                boolean tame = (fishFeedings > 10 && rand.nextInt(6) == 0 || fishFeedings > 30)
                    && !MinecraftForge.EVENT_BUS
                        .post(new MantisShrimpWorkEvent(this, MantisShrimpWorkEvent.Kind.TAME, null, s));
                if (tame) {
                    setTamed(true);
                    func_152115_b(
                        player.getUniqueID()
                            .toString());
                    stopMoving();
                }
                worldObj.setEntityState(this, (byte) (tame ? 7 : 6));
                playSound("random.eat", 1, getSoundPitch());
                trace("FEED_TAME");
            }
            return true;
        }
        if (isTamed() && MantisShrimpRegistry.fish(s)) {
            if (getHealth() >= getMaxHealth()) return false;
            if (!worldObj.isRemote) {
                float hp = getHealth();
                heal(5);
                if (getHealth() > hp) {
                    consume(player, s);
                    playSound("random.eat", 1, getSoundPitch());
                }
            }
            return true;
        }
        if (isOwner(player) && (player.isSneaking() || MantisShrimpRegistry.rice(s))) {
            if (worldObj.isRemote) return true;
            equipmentTransaction = true;
            try {
                ItemStack held = getHeldItem();
                if (held == null) {
                    if (s == null || s.stackSize <= 0) return false;
                    ItemStack one = s.copy();
                    one.stackSize = 1;
                    setCurrentItemOrArmor(0, one);
                    consume(player, s);
                } else {
                    ItemStack copy = held.copy();
                    if (MinecraftForge.EVENT_BUS
                        .post(new MantisShrimpWorkEvent(this, MantisShrimpWorkEvent.Kind.RETURN_ITEM, null, copy))
                        || !ItemStack.areItemStacksEqual(copy, getHeldItem())) return false;
                    EntityItem item = new EntityItem(worldObj, posX, posY + .3, posZ, copy);
                    item.delayBeforeCanPickup = 10;
                    if (!worldObj.spawnEntityInWorld(item)) return false;
                    if (!ItemStack.areItemStacksEqual(copy, getHeldItem())) {
                        item.setDead();
                        return false;
                    }
                    setCurrentItemOrArmor(0, null);
                }
                trace("EQUIPMENT");
                return true;
            } finally {
                equipmentTransaction = false;
            }
        }
        if (s != null && s.interactWithEntity(player, this)) return true;
        if (isOwner(player) && !isBreedingItem(s)) {
            if (!worldObj.isRemote) {
                setCommand((getCommand() + 1) % 4);
                player.addChatMessage(
                    new ChatComponentTranslation(
                        getCommand() == 3 ? "entity.mobrewind.mantis_shrimp.command_3"
                            : "entity.mobrewind.all.command_" + getCommand(),
                        getCommandSenderName()));
                trace("COMMAND");
            }
            return true;
        }
        return super.interact(player);
    }

    private static void consume(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return isTamed() && MantisShrimpRegistry.breed(s);
    }

    @Override
    public boolean canMateWith(EntityAnimal e) {
        return e != this && e instanceof EntityMantisShrimp && isInLove() && e.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable e) {
        EntityMantisShrimp child = new EntityMantisShrimp(worldObj);
        child.setVariant(rand.nextInt(3));
        return child;
    }

    @Override
    public void setGrowingAge(int age) {
        double x = posX, y = posY, z = posZ;
        super.setGrowingAge(age);
        setPosition(x, y, z);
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
    public boolean handleWaterMovement() {
        inWater = worldObj.isMaterialInBB(boundingBox.contract(.001, .001, .001), Material.water);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    public void onEntityUpdate() {
        setAir(300);
        super.onEntityUpdate();
        setAir(300);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.drown || source == DamageSource.inWall) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof ganymedes01.etfuturum.entities.EntityShulker
            || attacker instanceof ganymedes01.etfuturum.entities.EntityShulkerBullet) amount = (amount + 1) * .33F;
        float hp = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase old = getAITarget();
        EntityPlayer hitBy = attackingPlayer;
        int recent = recentlyHit;
        boolean result = super.attackEntityFrom(source, amount);
        if (getHealth() + getAbsorptionAmount() >= hp) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(old);
            attackingPlayer = hitBy;
            recentlyHit = recent;
            return false;
        }
        return result;
    }

    @Override
    public void knockBack(Entity source, float damage, double dx, double dz) {
        double len = Math.hypot(dx, dz);
        if (len < 1E-8) return;
        double force = .4 * (1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1));
        motionX = motionX * .5 - dx / len * force;
        motionZ = motionZ * .5 - dz / len * force;
        if (onGround) motionY = Math.min(.4, motionY * .5 + force);
        isAirBorne = true;
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        double retain = 1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        motionX = motionX * .5 + x * retain;
        motionZ = motionZ * .5 + z * retain;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        if (isSitting()) {
            strafe = forward = swimVertical = 0;
            stopMoving();
        }
        if (isInWater()) {
            float length = strafe * strafe + forward * forward + swimVertical * swimVertical;
            if (length >= 1E-7) {
                float scale = getAIMoveSpeed() / Math.max(1, MathHelper.sqrt_float(length));
                float sy = MathHelper.sin(rotationYaw * (float) Math.PI / 180),
                    cy = MathHelper.cos(rotationYaw * (float) Math.PI / 180);
                motionX += (strafe * cy - forward * sy) * scale;
                motionY += swimVertical * scale;
                motionZ += (forward * cy + strafe * sy) * scale;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            gait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void gait() {
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.hypot(dx, dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:mantis_shrimp_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {}

    @Override
    protected void dropEquipment(boolean recent, int looting) {
        ItemStack s = getHeldItem();
        if (s != null) {
            entityDropItem(s.copy(), 0);
            setCurrentItemOrArmor(0, null);
        }
        super.dropEquipment(recent, looting);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (posY >= 64 || MobConfig.mantisShrimpSpawnRolls > 1 && rand.nextInt(MobConfig.mantisShrimpSpawnRolls) != 0
            || MantisShrimpRegistry.mangrove(worldObj.getBiomeGenForCoords(x, z)) && rand.nextBoolean()) return false;
        while (y > 1 && worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid()) y--;
        return MantisShrimpRegistry.spawnBase(worldObj, x, y, z) && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        setLeftHanded(rand.nextFloat() < .05F);
        setVariant(
            MantisShrimpRegistry.mangrove(
                worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ))) ? 3
                    : rand.nextInt(3));
        return data;
    }

    public void randomizeEggVariant() {
        setVariant(rand.nextInt(4));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("LeftHanded", isLeftHanded());
        n.setInteger("Command", getCommand());
        n.setInteger("Variant", getVariant());
        n.setInteger("Moisture", getMoistness());
        n.setInteger("FishFeedings", fishFeedings);
        n.setInteger("MoistureAttackTime", moistureAttackTime);
        n.setBoolean("MantisShrimpSitting", isSitting());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setNoAI(n.getBoolean("NoAI"));
        setLeftHanded(n.getBoolean("LeftHanded"));
        setCommand(n.getInteger("Command"));
        setSitting(n.getBoolean("MantisShrimpSitting") || getCommand() == 2);
        setVariant(n.getInteger("Variant"));
        setMoistness(n.hasKey("Moisture") ? n.getInteger("Moisture") : 60000);
        fishFeedings = MathHelper.clamp_int(n.getInteger("FishFeedings"), 0, 31);
        moistureAttackTime = MathHelper.clamp_int(n.getInteger("MoistureAttackTime"), 0, 20);
        dataWatcher.updateObject(PUNCH, 0);
        punchVictim = null;
    }

    public void trace(String event) {
        if (MobConfig.debugMantisShrimp) MobRewind.LOG.info(
            "[MantisShrimp] {} id={} pos={},{},{} motion={},{},{} yaw={} pitch={} command={} moisture={} punch={} held={} target={}",
            event,
            getEntityId(),
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            rotationPitch,
            getCommand(),
            getMoistness(),
            getPunchTick(),
            getHeldItem(),
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId());
    }
}
