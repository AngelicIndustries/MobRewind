/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrimsonMosquitoMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Faithful legacy adaptation of Alex's Mobs' Crimson Mosquito. */
public class EntityCrimsonMosquito extends EntityMob {

    public static final int DRINK_INTERVAL = 20;
    public static final int FULL_BLOOD_LEVEL = 4;
    public static final int SHOOT_WINDUP_TICKS = 5;
    public static final int FLY_CONVERSION_TICKS = 301;
    public static final int IDLE_FLIGHT_TICKS = 200;

    private static final int STATE_WATCHER = 20;
    private static final int BLOOD_WATCHER = 21;
    private static final int SCALE_WATCHER = 22;
    private static final int LURING_WATCHER = 23;
    private static final int FLEEING_WATCHER = 24;
    private static final int FLAG_FLYING = 1;
    private static final int FLAG_SHOOTING = 2;
    private static final int FLAG_SHRINKING = 4;
    private static final int FLAG_FROM_FLY = 8;
    private static final int FLAG_SICK = 16;
    private static final float GROUND_WIDTH = 1.25F;
    private static final float GROUND_HEIGHT = 1.15F;
    private static final float FLIGHT_WIDTH = 1.2F;
    private static final float FLIGHT_HEIGHT = 1.8F;

    public float prevFlyProgress;
    public float flyProgress;
    public float prevShootProgress;
    public float shootProgress;
    public float prevMosquitoScale = 1;
    public int randomWingFlapTick;

    private final CrimsonMosquitoMoveHelper mosquitoMoveHelper;
    private int flightTicks;
    private int shootingTicks;
    private int shotsFiredForQa;
    private int drinkTime;
    private int loopSoundTick;
    private int sickTicks;
    private boolean landing;
    private boolean traceFlying;
    private boolean traceRiding;
    private boolean traceShooting;
    private int traceBlood = -1;
    private float traceScale = -1;

    public EntityCrimsonMosquito(World world) {
        super(world);
        setSize(GROUND_WIDTH, GROUND_HEIGHT);
        isImmuneToFire = true;
        experienceValue = 5;
        mosquitoMoveHelper = new CrimsonMosquitoMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(mosquitoMoveHelper);
        getNavigator().setAvoidsWater(false);
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATE_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(BLOOD_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(SCALE_WATCHER, Float.valueOf(1));
        dataWatcher.addObject(LURING_WATCHER, Integer.valueOf(-1));
        dataWatcher.addObject(FLEEING_WATCHER, Integer.valueOf(-1));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
    }

    private void configureTasks() {
        tasks.addTask(2, new FlyTowardsTargetGoal());
        tasks.addTask(2, new FlyAwayFromTargetGoal());
        tasks.addTask(3, new RandomFlyGoal());
        tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 32));
        tasks.addTask(5, new EntityAILookIdle(this));
        targetTasks.addTask(1, new RetaliateGoal());
        targetTasks
            .addTask(2, new EntityAINearestTarget3D(this, EntityPlayer.class, 20, true, false, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity entity) {
                    return !(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.isCreativeMode;
                }
            }));
        targetTasks.addTask(
            2,
            // Flight is direct intent steering; an airborne animal has no meaningful ground path to its prey.
            new EntityAINearestTarget3D(this, EntityLivingBase.class, 50, true, false, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity entity) {
                    return entity instanceof EntityLivingBase
                        && CrimsonMosquitoTargetRegistry.isTarget((EntityLivingBase) entity);
                }
            }));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return height * 0.5F;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {}

    @Override
    public void onLivingUpdate() {
        prevFlyProgress = flyProgress;
        prevShootProgress = shootProgress;
        prevMosquitoScale = getMosquitoScale();
        super.onLivingUpdate();

        updatePoseProgress();
        updateRandomWingFlap();
        if (!worldObj.isRemote) {
            updateDrinking();
            updateTakeoffAndLanding();
            updateShooting();
            updateLoopSound();
        }
        updateScale();
        if (!worldObj.isRemote && isSick()) {
            sickTicks = Math.min(180, sickTicks + 1);
            if (ridingEntity == null) setAttackTarget(null);
            if (sickTicks > 100) {
                setShrinking(false);
                setMosquitoScale(Math.min(1.915F, getMosquitoScale() + .015F));
                if (sickTicks > 160) WarpedMoscoWorldActions.convert(this);
            }
        }
        traceTick();
    }

    private void updatePoseProgress() {
        flyProgress = approach(flyProgress, isFlying() ? 5 : 0);
        shootProgress = approach(shootProgress, isShooting() ? 5 : 0);
    }

    private void updateRandomWingFlap() {
        if (flyProgress == 0 && randomWingFlapTick == 0 && rand.nextInt(200) == 0)
            randomWingFlapTick = 5 + rand.nextInt(15);
        if (randomWingFlapTick > 0) --randomWingFlapTick;
    }

    private void updateDrinking() {
        if (!(ridingEntity instanceof EntityLivingBase)) {
            drinkTime = 0;
            return;
        }
        EntityLivingBase mount = (EntityLivingBase) ridingEntity;
        if (mount.isDead || mount instanceof EntityPlayer && ((EntityPlayer) mount).capabilities.isCreativeMode) {
            dismountFromVictim(false);
            return;
        }

        if (drinkTime < 0) drinkTime = 0;
        ++drinkTime;
        if (drinkTime % DRINK_INTERVAL == 0 && !isDead) {
            boolean warped = org.fentanylsolutions.mobrewind.config.MobConfig.warpedMoscoTransformation
                && (mount instanceof EntityMungus && ((EntityMungus) mount).fullyWarped()
                    || org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoRegistry.triggers(mount));
            float healthBefore = mount.getHealth() + mount.getAbsorptionAmount();
            if (mount.attackEntityFrom(DamageSource.causeMobDamage(this), warped ? 7 : 2)
                && mount.getHealth() + mount.getAbsorptionAmount() < healthBefore) {
                if (warped) {
                    if (mount instanceof EntityMungus) ((EntityMungus) mount).disableExplosion();
                    setSick(true);
                    setFlying(false);
                    flightTicks = -150 - rand.nextInt(200);
                }
                playSound("random.drink", getSoundVolume(), getSoundPitch());
                setBloodLevel(getBloodLevel() + 1);
                trace(
                    "BITE",
                    "target=" + mount.getEntityId()
                        + " drinkTime="
                        + drinkTime
                        + " health="
                        + mount.getHealth()
                        + " blood="
                        + getBloodLevel());
                if (getBloodLevel() >= FULL_BLOOD_LEVEL) dismountFromVictim(true);
            }
        }
        if (ridingEntity != null && drinkTime > 81) {
            drinkTime = -20 - rand.nextInt(20);
            Entity oldMount = ridingEntity;
            dismountFromVictim(false);
            trace(
                "TIMEOUT_DISMOUNT",
                "target=" + (oldMount == null ? -1 : oldMount.getEntityId())
                    + " drinkTime="
                    + drinkTime
                    + " blood="
                    + getBloodLevel());
        }
    }

    private void dismountFromVictim(boolean full) {
        Entity mount = ridingEntity;
        mountEntity(null);
        setFlying(false);
        flightTicks = -15;
        if (full) trace(
            "FULL_DISMOUNT",
            "target=" + (mount == null ? -1 : mount.getEntityId())
                + " drinkTime="
                + drinkTime
                + " flightTicks="
                + flightTicks);
    }

    private void updateTakeoffAndLanding() {
        EntityLivingBase target = getAttackTarget();
        if (target != null && target.isDead) {
            setAttackTarget(null);
            target = null;
        }
        if (target != null) landing = false;

        if (onGround && !isFlying() && (flightTicks >= 0 && rand.nextInt(5) == 0 || target != null)) {
            setFlying(true);
            motionX += (rand.nextFloat() * 2 - 1) * 0.2F;
            motionY += 0.5D;
            motionZ += (rand.nextFloat() * 2 - 1) * 0.2F;
            onGround = false;
            isAirBorne = true;
        }
        if (flightTicks < 0) ++flightTicks;
        if (!isFlying()) return;

        ++flightTicks;
        if (!landing && flightTicks > IDLE_FLIGHT_TICKS && target == null) landing = true;
        if (!landing) return;

        mosquitoMoveHelper.stop();
        motionX *= 0.8D;
        motionZ *= 0.8D;
        motionY = Math.max(motionY - 0.2D, -0.35D);
        if (onGround) {
            setFlying(false);
            flightTicks = -150 - rand.nextInt(200);
            landing = false;
        }
    }

    private void updateShooting() {
        if (shootingTicks <= 0) return;
        --shootingTicks;
        if (shootingTicks != 0) return;
        EntityLivingBase target = getAttackTarget();
        if (target != null && !target.isDead && getBloodLevel() > 0) spit(target);
        setShooting(false);
    }

    private void updateLoopSound() {
        if (!isFlying()) return;
        if (loopSoundTick == 0) playSound("mobrewind:entity.crimson_mosquito.loop", getSoundVolume(), getSoundPitch());
        if (++loopSoundTick > 100) loopSoundTick = 0;
    }

    private void updateScale() {
        if (isShrinking()) {
            if (getMosquitoScale() > 0.4F) setMosquitoScale(Math.max(0.4F, getMosquitoScale() - 0.1F));
        } else if (!isSick() && getMosquitoScale() < 1) {
            setMosquitoScale(Math.min(1, getMosquitoScale() + 0.05F));
        }
    }

    private void spit(EntityLivingBase target) {
        if (isSick()) return;
        EntityMosquitoSpit spit = new EntityMosquitoSpit(worldObj, this);
        double dx = target.posX - posX;
        double dy = target.posY + target.height / 3D - spit.posY;
        double dz = target.posZ - posZ;
        float arc = MathHelper.sqrt_double(dx * dx + dz * dz) * 0.2F;
        spit.setThrowableHeading(dx, dy + arc, dz, 1.5F, 10);
        playSound("random.pop", 1, 1 + (rand.nextFloat() - rand.nextFloat()) * 0.2F);
        if (!worldObj.spawnEntityInWorld(spit)) return;
        setBloodLevel(getBloodLevel() - 1);
        ++shotsFiredForQa;
        trace(
            "SPIT",
            "target=" + target.getEntityId()
                + " projectile="
                + spit.getEntityId()
                + " blood="
                + getBloodLevel()
                + " motion=("
                + spit.motionX
                + ','
                + spit.motionY
                + ','
                + spit.motionZ
                + ')');
    }

    public void setupShooting() {
        if (isShooting()) return;
        setShooting(true);
        shootingTicks = SHOOT_WINDUP_TICKS;
        trace(
            "SHOOT_START",
            "blood=" + getBloodLevel()
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId()));
    }

    public void onSpawnFromFly() {
        prevMosquitoScale = 0.2F;
        setShrinking(false);
        setMosquitoScale(0.2F);
        setFromFly(true);
        trace("FROM_FLY", "scale=" + getMosquitoScale() + " fromFly=" + isFromFly());
        for (int i = 0; i < 4; ++i) {
            double x = posX + rand.nextDouble() * 0.5D;
            double y = posY + height * 0.5D;
            double z = posZ + rand.nextDouble() * 0.5D;
            double red = rand.nextDouble() * 0.5D + 0.5D;
            if (worldObj instanceof WorldServer)
                ((WorldServer) worldObj).func_147487_a("reddust", x, y, z, 0, red, 0, 0, 0);
            else worldObj.spawnParticle("reddust", x, y, z, red, 0, 0);
        }
    }

    @Override
    public void updateRidden() {
        super.updateRidden();
        if (!(ridingEntity instanceof EntityLivingBase)) return;
        EntityLivingBase mount = (EntityLivingBase) ridingEntity;
        renderYawOffset = rotationYaw = mount.renderYawOffset;
        rotationYawHead = mount.rotationYawHead;
        prevRotationYaw = rotationYaw;
        prevRotationYawHead = rotationYawHead;
        double radians = mount.renderYawOffset * Math.PI / 180;
        setPosition(
            mount.posX - Math.sin(radians),
            Math.max(mount.posY + mount.getEyeHeight() * 0.25F, mount.posY),
            mount.posZ + Math.cos(radians));
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            // The server owns flight integration. Applying stale velocity while tracker interpolation also runs is
            // the legacy source of the fast positional/yaw oscillation previously diagnosed on flying mobs.
            motionX = 0;
            motionY = 0;
            motionZ = 0;
            fallDistance = 0;
            return;
        }
        if (isFlying()) {
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.91D;
            motionY *= 0.91D;
            motionZ *= 0.91D;
            fallDistance = 0;
        } else {
            super.moveEntityWithHeading(0, 0);
        }
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean onGround) {
        fallDistance = 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.drown
            || source == DamageSource.inWall
            || source == DamageSource.lava
            || source.isFireDamage()) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && rootVehicle(this) == rootVehicle(attacker)) amount *= 0.333F;
        if (flightTicks < 0) flightTicks = 0;
        return super.attackEntityFrom(source, amount);
    }

    private static Entity rootVehicle(Entity entity) {
        Entity root = entity;
        while (root.ridingEntity != null && root.ridingEntity != root) root = root.ridingEntity;
        return root;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.crimson_mosquito.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.crimson_mosquito.death";
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (rollDrop(rand.nextFloat(), proboscisChance(isFromFly(), getBloodLevel() > 0, looting)))
            dropItem(ModItems.MOSQUITO_PROBOSCIS, 1);
        if (rollDrop(rand.nextFloat(), bloodSacChance(isFromFly(), getBloodLevel() > 0, looting)))
            dropItem(ModItems.BLOOD_SAC, 1);
    }

    static float proboscisChance(boolean fromFly, boolean full, int looting) {
        float base = fromFly ? (full ? 0.5F : 0.3F) : 0.1F;
        return Math.min(1, base + looting * (fromFly ? 0.03F : 0.01F));
    }

    static float bloodSacChance(boolean fromFly, boolean full, int looting) {
        if (fromFly && full) return 1;
        if (!fromFly && !full) return 0;
        float base = full ? 0.8F : 0.1F;
        return Math.min(1, base + looting * 0.01F);
    }

    static boolean rollDrop(float roll, float chance) {
        return roll < chance;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.CRIMSON_MOSQUITO_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        return worldObj.blockExists(x, y, z) && worldObj.blockExists(x, y - 1, z)
            && worldObj.getBlock(x, y - 1, z)
                .getMaterial()
                .blocksMovement()
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 4;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setMosquitoScale(1);
        prevMosquitoScale = 1;
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("FlightTicks", flightTicks);
        nbt.setInteger("ShootingTicks", shootingTicks);
        nbt.setInteger("DrinkTime", drinkTime);
        nbt.setInteger("BloodLevel", getBloodLevel());
        nbt.setFloat("MosquitoScale", getMosquitoScale());
        nbt.setBoolean("Flying", isFlying());
        nbt.setBoolean("Shooting", isShooting());
        nbt.setBoolean("Shrinking", isShrinking());
        nbt.setBoolean("IsFromFly", isFromFly());
        nbt.setBoolean("Sick", isSick());
        nbt.setInteger("SickTicks", sickTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        flightTicks = nbt.getInteger("FlightTicks");
        shootingTicks = MathHelper.clamp_int(nbt.getInteger("ShootingTicks"), 0, SHOOT_WINDUP_TICKS);
        drinkTime = MathHelper.clamp_int(nbt.getInteger("DrinkTime"), -40, 82);
        setBloodLevel(nbt.getInteger("BloodLevel"));
        setMosquitoScale(nbt.hasKey("MosquitoScale") ? nbt.getFloat("MosquitoScale") : 1);
        prevMosquitoScale = getMosquitoScale();
        setFlying(nbt.getBoolean("Flying"));
        setShooting(shootingTicks > 0);
        setShrinking(nbt.getBoolean("Shrinking"));
        setFromFly(nbt.getBoolean("IsFromFly"));
        setSick(nbt.getBoolean("Sick"));
        sickTicks = MathHelper.clamp_int(nbt.getInteger("SickTicks"), 0, 180);
    }

    public boolean isFlying() {
        return hasFlag(FLAG_FLYING);
    }

    public void setFlying(boolean value) {
        if (isFlying() == value) return;
        setStateFlag(FLAG_FLYING, value);
        updateDimensions();
        if (!value) mosquitoMoveHelper.stop();
    }

    public boolean isShooting() {
        return hasFlag(FLAG_SHOOTING);
    }

    private void setShooting(boolean value) {
        setStateFlag(FLAG_SHOOTING, value);
    }

    public int getBloodLevel() {
        return Math.min(dataWatcher.getWatchableObjectInt(BLOOD_WATCHER), FULL_BLOOD_LEVEL);
    }

    public void setBloodLevel(int value) {
        dataWatcher.updateObject(BLOOD_WATCHER, Integer.valueOf(MathHelper.clamp_int(value, 0, FULL_BLOOD_LEVEL)));
    }

    public boolean isShrinking() {
        return hasFlag(FLAG_SHRINKING);
    }

    public void setShrinking(boolean value) {
        setStateFlag(FLAG_SHRINKING, value);
    }

    public boolean isFromFly() {
        return hasFlag(FLAG_FROM_FLY);
    }

    public void setFromFly(boolean value) {
        setStateFlag(FLAG_FROM_FLY, value);
    }

    public boolean isSick() {
        return hasFlag(FLAG_SICK);
    }

    public void setSick(boolean value) {
        if (!value) sickTicks = 0;
        setStateFlag(FLAG_SICK, value);
    }

    public int getSickTicks() {
        return sickTicks;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        net.minecraft.item.ItemStack held = player.getHeldItem();
        if (!isSick() && held != null
            && held.getItem() == org.fentanylsolutions.mobrewind.common.item.ModItems.WARPED_MIXTURE) {
            if (!worldObj.isRemote) {
                entityDropItem(new net.minecraft.item.ItemStack(net.minecraft.init.Items.glass_bottle), 0);
                setSick(true);
                if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            return true;
        }
        return super.interact(player);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        if (state == 79) {
            for (int i = 0; i < 27; i++) worldObj.spawnParticle(
                "explode",
                posX + (rand.nextDouble() - .5) * 3.2,
                posY + rand.nextDouble() * 3.4,
                posZ + (rand.nextDouble() - .5) * 3.2,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        } else super.handleHealthUpdate(state);
    }

    public float getMosquitoScale() {
        return dataWatcher.getWatchableObjectFloat(SCALE_WATCHER);
    }

    public void setMosquitoScale(float value) {
        dataWatcher.updateObject(
            SCALE_WATCHER,
            Float.valueOf(Float.isNaN(value) || Float.isInfinite(value) ? 1 : Math.max(0, value)));
    }

    public int getLuringLaviathan() {
        return dataWatcher.getWatchableObjectInt(LURING_WATCHER);
    }

    public void setLuringLaviathan(int value) {
        dataWatcher.updateObject(LURING_WATCHER, Integer.valueOf(value));
    }

    public int getFleeingEntityId() {
        return dataWatcher.getWatchableObjectInt(FLEEING_WATCHER);
    }

    public void setFleeingEntityId(int value) {
        dataWatcher.updateObject(FLEEING_WATCHER, Integer.valueOf(value));
    }

    private boolean hasFlag(int flag) {
        return (dataWatcher.getWatchableObjectByte(STATE_WATCHER) & flag) != 0;
    }

    private void setStateFlag(int flag, boolean value) {
        int state = dataWatcher.getWatchableObjectByte(STATE_WATCHER) & 0xFF;
        state = value ? state | flag : state & ~flag;
        dataWatcher.updateObject(STATE_WATCHER, Byte.valueOf((byte) state));
    }

    private void updateDimensions() {
        setSize(isFlying() ? FLIGHT_WIDTH : GROUND_WIDTH, isFlying() ? FLIGHT_HEIGHT : GROUND_HEIGHT);
    }

    @Override
    public void func_145781_i(int watcher) {
        super.func_145781_i(watcher);
        if (watcher == STATE_WATCHER) updateDimensions();
    }

    private boolean isFlightRouteOpen(double x, double y, double z) {
        Vec3 start = Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ);
        Vec3 end = Vec3.createVectorHelper(x, y, z);
        return worldObj.rayTraceBlocks(start, end, false) == null;
    }

    private double distanceSq(double x, double y, double z) {
        double dx = posX - x;
        double dy = posY - y;
        double dz = posZ - z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static float approach(float current, float target) {
        return current < target ? Math.min(target, current + 1) : Math.max(target, current - 1);
    }

    public boolean isTraceMosquito() {
        return MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("MosquitoTrace");
    }

    public void trace(String event, String details) {
        if (isTraceMosquito() && !worldObj.isRemote) MobRewind.LOG.info(
            "[MOSQUITOTRACE17] {} id={} name={} tick={} {}",
            event,
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            details);
    }

    private void traceTick() {
        if (!isTraceMosquito() || worldObj.isRemote) return;
        boolean riding = ridingEntity != null;
        if (ticksExisted <= 5 || ticksExisted % 10 == 0
            || traceFlying != isFlying()
            || traceRiding != riding
            || traceShooting != isShooting()
            || traceBlood != getBloodLevel()
            || Math.abs(traceScale - getMosquitoScale()) > 0.0001F) {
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
                    + ") flying="
                    + isFlying()
                    + " flightTicks="
                    + flightTicks
                    + " riding="
                    + riding
                    + " vehicle="
                    + (ridingEntity == null ? -1 : ridingEntity.getEntityId())
                    + " drinkTime="
                    + drinkTime
                    + " blood="
                    + getBloodLevel()
                    + " shooting="
                    + isShooting()
                    + " shootingTicks="
                    + shootingTicks
                    + " fromFly="
                    + isFromFly()
                    + " scale="
                    + getMosquitoScale()
                    + " sick="
                    + isSick()
                    + " target="
                    + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId())
                    + " ground="
                    + onGround
                    + " hcol="
                    + isCollidedHorizontally);
        }
        traceFlying = isFlying();
        traceRiding = riding;
        traceShooting = isShooting();
        traceBlood = getBloodLevel();
        traceScale = getMosquitoScale();
    }

    int getFlightTicksForQa() {
        return flightTicks;
    }

    int getDrinkTimeForQa() {
        return drinkTime;
    }

    int getShotsFiredForQa() {
        return shotsFiredForQa;
    }

    int getShootingTicksForQa() {
        return shootingTicks;
    }

    private final class RetaliateGoal extends EntityAIHurtByTarget {

        RetaliateGoal() {
            super(EntityCrimsonMosquito.this, false);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase attacker = getAITarget();
            return !(attacker instanceof EntityCrimsonMosquito) && super.shouldExecute();
        }
    }

    private final class FlyTowardsTargetGoal extends EntityAIBase {

        FlyTowardsTargetGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            return isFlying() && getBloodLevel() == 0
                && drinkTime >= 0
                && ridingEntity == null
                && validTarget(target)
                && canAttach(target);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase target = getAttackTarget();
            return shouldExecute() && !isCollidedHorizontally && mosquitoMoveHelper.isUpdating() && validTarget(target);
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            if ((ticksExisted & 1) == 0) return;
            mosquitoMoveHelper.setMoveTo(target.posX, target.posY, target.posZ, 1);
            AxisAlignedBB reach = boundingBox.expand(0.3D, 0.3D, 0.3D);
            if (reach.intersectsWith(target.boundingBox) && canAttach(target)
                && drinkTime == 0
                && getEntitySenses().canSee(target)) {
                mountEntity(target);
                setFlying(false);
                motionX = motionY = motionZ = 0;
                trace("MOUNT", "target=" + target.getEntityId() + " distance=" + getDistanceToEntity(target));
            }
        }

        private boolean canAttach(EntityLivingBase target) {
            return target != null && target.riddenByEntity == null;
        }
    }

    private final class FlyAwayFromTargetGoal extends EntityAIBase {

        private int spitCooldown;
        private Vec3 shootPos;

        FlyAwayFromTargetGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            if (!isFlying() || getBloodLevel() <= 0 && drinkTime >= 0 || ridingEntity != null || !validTarget(target))
                return false;
            shootPos = getShootPosition(target);
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return validTarget(getAttackTarget()) && (getBloodLevel() > 0 || drinkTime < 0)
                && isFlying()
                && !isCollidedHorizontally;
        }

        @Override
        public void resetTask() {
            spitCooldown = 20;
            shootPos = null;
        }

        @Override
        public void updateTask() {
            // This is an ordinary modern Goal, whose tick runs every other entity tick. The MoveControl and
            // five-tick shooting windup still run every entity tick; only goal-owned counters are slowed here.
            if ((ticksExisted & 1) == 0) return;
            if (spitCooldown > 0) --spitCooldown;
            EntityLivingBase target = getAttackTarget();
            if (!validTarget(target)) return;
            if (shootPos == null) shootPos = getShootPosition(target);
            if (shootPos == null) return;
            mosquitoMoveHelper.setMoveTo(shootPos.xCoord, shootPos.yCoord, shootPos.zCoord, 1);
            getLookHelper().setLookPositionWithEntity(target, 30, 30);
            if (distanceSq(shootPos.xCoord, shootPos.yCoord, shootPos.zCoord) < 2.5D) {
                if (spitCooldown == 0 && getBloodLevel() > 0) {
                    setupShooting();
                    spitCooldown = 20;
                }
                shootPos = null;
            }
        }

        private Vec3 getShootPosition(EntityLivingBase target) {
            float radius = 4 + rand.nextInt(5);
            float angle = (target.rotationYawHead + 90 + rand.nextInt(180)) * (float) Math.PI / 180;
            double x = target.posX + radius * MathHelper.sin((float) (Math.PI + angle));
            double y = target.posY + 1;
            double z = target.posZ + radius * MathHelper.cos(angle);
            if (distanceSq(x, y, z) > 30 && isFlightRouteOpen(x, y, z)) return Vec3.createVectorHelper(x, y, z);
            return Vec3.createVectorHelper(posX, posY, posZ);
        }
    }

    private final class RandomFlyGoal extends EntityAIBase {

        private Vec3 target;

        RandomFlyGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isFlying() || landing || getAttackTarget() != null) return false;
            if (!mosquitoMoveHelper.isUpdating() || target == null) {
                target = getRandomFlightTarget();
                if (target != null) mosquitoMoveHelper.setMoveTo(target.xCoord, target.yCoord, target.zCoord, 1);
                return target != null;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return target != null && isFlying()
                && !landing
                && distanceSq(target.xCoord, target.yCoord, target.zCoord) > 2.4D
                && mosquitoMoveHelper.isUpdating()
                && !isCollidedHorizontally;
        }

        @Override
        public void resetTask() {
            target = null;
        }

        @Override
        public void updateTask() {
            if (target == null) target = getRandomFlightTarget();
            if (target == null) return;
            mosquitoMoveHelper.setMoveTo(target.xCoord, target.yCoord, target.zCoord, 1);
            if (distanceSq(target.xCoord, target.yCoord, target.zCoord) < 2.5D) target = null;
        }

        private Vec3 getRandomFlightTarget() {
            float radius = 1 + rand.nextInt(5);
            float direction = rand.nextBoolean() ? 1 : -1;
            float angle = renderYawOffset * (float) Math.PI / 180 + 3.15F + rand.nextFloat() * direction;
            int x = MathHelper.floor_double(posX + radius * MathHelper.sin((float) (Math.PI + angle)));
            int z = MathHelper.floor_double(posZ + radius * MathHelper.cos(angle));
            int groundY = MathHelper.floor_double(posY) + 2;
            while (groundY > 1 && worldObj.isAirBlock(x, groundY, z)) --groundY;
            int y = groundY + 1 + rand.nextInt(isSick() ? 2 : 6);
            double targetX = x + 0.5D;
            double targetY = y + 0.5D;
            double targetZ = z + 0.5D;
            if (distanceSq(targetX, targetY, targetZ) > 6 && isFlightRouteOpen(targetX, targetY, targetZ))
                return Vec3.createVectorHelper(targetX, targetY, targetZ);
            return null;
        }
    }

    private static boolean validTarget(EntityLivingBase target) {
        return target != null && !target.isDead && target.getHealth() > 0;
    }
}
