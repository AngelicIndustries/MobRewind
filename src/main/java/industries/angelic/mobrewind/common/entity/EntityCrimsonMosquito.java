/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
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

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry;
import industries.angelic.mobrewind.common.item.ModItems;

/** Faithful legacy adaptation of Alex's Mobs' Crimson Mosquito. */
public class EntityCrimsonMosquito extends EntityMob {

    /** It flies by its move control alone. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    public static final Behavior<EntityCrimsonMosquito> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityCrimsonMosquito>targetSelector()
                .add(
                    1,
                    "hurtBy",
                    p -> new TargetGoals.HurtBy<>(p, NAV, false, EntityCrimsonMosquito.class, EntityWarpedMosco.class))
                .add(
                    2,
                    "players",
                    p -> new EntityAINearestTarget3D<>(
                        p,
                        NAV,
                        EntityPlayer.class,
                        20,
                        true,
                        false,
                        player -> !player.capabilities.isCreativeMode && !repellent(player)))
                .add(
                    2,
                    "prey",
                    p -> new EntityAINearestTarget3D<>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        50,
                        true,
                        false,
                        CrimsonMosquitoTargetRegistry::isTarget))
                .build(),
            ModernGoals.<EntityCrimsonMosquito>goalSelector()
                .add(1, "fleeRepellent", FleeRepellentGoal::new)
                .add(1, "luredByLaviathan", LuredGoal::new)
                .add(2, "flyTowardsTarget", FlyTowardsTargetGoal::new)
                .add(2, "flyAwayFromTarget", FlyAwayFromTargetGoal::new)
                .add(3, "randomFly", RandomFlyGoal::new)
                .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 32.0F))
                .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            // On foot its move control does nothing and its travel takes no input.
            ModernGoals.controls(mob -> !mob.isFlying())))
        // Its move control: FlightMoveController's push, facing its target or else where it is sent.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingCourse()))
        .build();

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
    private int repellentCheckTime;
    private float traceScale = -1;

    public EntityCrimsonMosquito(World world) {
        super(world);
        setSize(GROUND_WIDTH, GROUND_HEIGHT);
        isImmuneToFire = true;
        experienceValue = 5;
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
            followLure();
            avoidRepellent();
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
            boolean warped = industries.angelic.mobrewind.config.MobConfig.warpedMoscoTransformation
                && (mount instanceof EntityMungus && ((EntityMungus) mount).fullyWarped()
                    || industries.angelic.mobrewind.api.warpedmosco.WarpedMoscoRegistry.triggers(mount));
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

        if (onGround && !isFlying()
            && AirTravel.canFly(this)
            && (flightTicks >= 0 && rand.nextInt(5) == 0 || target != null)) {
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
        setPosition(mount.posX - Math.sin(radians), MobLocomotion.attachmentY(mount), mount.posZ + Math.cos(radians));
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isFlying() && !AirTravel.canFly(this)) {
            setFlying(false);
            motionY = Math.min(0, motionY);
        }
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
            AirTravel.travel(this, 0.91D, 0.91D);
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
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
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
        if (value && !AirTravel.canFly(this)) value = false;
        if (isFlying() == value) return;
        setStateFlag(FLAG_FLYING, value);
        updateDimensions();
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
            && held.getItem() == industries.angelic.mobrewind.common.item.ModItems.WARPED_MIXTURE) {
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

    private static boolean validTarget(EntityLivingBase target) {
        return target != null && !target.isDead && target.getHealth() > 0;
    }

    /** Its speed: a sick mosquito's move control slows it to 0.35. */
    private double flightSpeed() {
        return isSick() ? 0.35D : 1.0D;
    }

    /**
     * Its {@code FlyTowardsTarget}: flying with no blood in it, it flies at a target nothing else rides, and lands
     * on it to drink once within reach and in view.
     */
    private static final class FlyTowardsTargetGoal extends ModernGoal<EntityCrimsonMosquito> {

        FlyTowardsTargetGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return mob.isFlying() && mob.getBloodLevel() == 0
                && mob.drinkTime >= 0
                && mob.ridingEntity == null
                && validTarget(target)
                && target.riddenByEntity == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !mob.isCollidedHorizontally && moveControl().hasWanted();
        }

        @Override
        public void start() {
            tick();
        }

        @Override
        public void stop() {
            moveControl().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (!validTarget(target)) return;
            moveControl().setWantedPosition(target.posX, target.posY, target.posZ, mob.flightSpeed());
            AxisAlignedBB reach = mob.boundingBox.expand(0.3D, 0.3D, 0.3D);
            if (reach.intersectsWith(target.boundingBox) && target.riddenByEntity == null
                && mob.drinkTime == 0
                && mob.getEntitySenses()
                    .canSee(target)) {
                mob.mountEntity(target);
                mob.setFlying(false);
                mob.motionX = mob.motionY = mob.motionZ = 0;
                mob.trace("MOUNT", "target=" + target.getEntityId() + " distance=" + mob.getDistanceToEntity(target));
            }
        }
    }

    /**
     * Its {@code FlyAwayFromTarget}: flying with blood in it, or put off drinking, it keeps 4 to 8 blocks from its
     * target, behind it, and spits blood at it from there every second.
     */
    private static final class FlyAwayFromTargetGoal extends ModernGoal<EntityCrimsonMosquito> {

        private int spitCooldown;
        private Vec3 shootPos;

        FlyAwayFromTargetGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (!mob.isFlying() || mob.getBloodLevel() <= 0 && mob.drinkTime >= 0
                || mob.ridingEntity != null
                || !validTarget(target)) return false;
            shootPos = shootPosition(target);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return validTarget(mob.getAttackTarget()) && (mob.getBloodLevel() > 0 || mob.drinkTime < 0)
                && mob.isFlying()
                && !mob.isCollidedHorizontally;
        }

        @Override
        public void stop() {
            spitCooldown = 20;
            shootPos = null;
            moveControl().stop();
        }

        @Override
        public void tick() {
            if (spitCooldown > 0) --spitCooldown;
            EntityLivingBase target = mob.getAttackTarget();
            if (!validTarget(target)) return;
            if (shootPos == null) shootPos = shootPosition(target);
            moveControl().setWantedPosition(shootPos.xCoord, shootPos.yCoord, shootPos.zCoord, mob.flightSpeed());
            lookControl().setLookAt(target, 30, 30);
            if (mob.distanceSq(shootPos.xCoord, shootPos.yCoord, shootPos.zCoord) < 2.5D) {
                if (spitCooldown == 0 && mob.getBloodLevel() > 0) {
                    mob.setupShooting();
                    spitCooldown = 20;
                }
                shootPos = null;
            }
        }

        private Vec3 shootPosition(EntityLivingBase target) {
            float radius = 4 + random().nextInt(5);
            float angle = (target.rotationYawHead + 90 + random().nextInt(180)) * (float) Math.PI / 180;
            double x = target.posX + radius * MathHelper.sin((float) (Math.PI + angle));
            double y = target.posY + 1;
            double z = target.posZ + radius * MathHelper.cos(angle);
            if (mob.distanceSq(x, y, z) > 30 && mob.isFlightRouteOpen(x, y, z)) return Vec3.createVectorHelper(x, y, z);
            return Vec3.createVectorHelper(mob.posX, mob.posY, mob.posZ);
        }
    }

    /** Wearing mosquito repellent, or a triops, which preys on mosquito larvae. */
    static boolean repellent(EntityLivingBase entity) {
        return entity instanceof EntityTriops
            || industries.angelic.mobrewind.common.effect.ModEffects.MOSQUITO_REPELLENT != null
                && entity.isPotionActive(industries.angelic.mobrewind.common.effect.ModEffects.MOSQUITO_REPELLENT);
    }

    /** The repellent wearer it keeps away from, if any. */
    EntityLivingBase fleeing() {
        Entity entity = worldObj.getEntityByID(getFleeingEntityId());
        return entity instanceof EntityLivingBase && repellent((EntityLivingBase) entity)
            && getDistanceToEntity(entity) < 20 ? (EntityLivingBase) entity : null;
    }

    /**
     * Alex's Mobs' mosquito keeps away from what wears repellent within 20 blocks, giving up whatever it hunts; it
     * looks around for repellent within 30 blocks every two and a half seconds when it hunts nothing.
     */
    private void avoidRepellent() {
        EntityLivingBase target = getAttackTarget();
        if (getFleeingEntityId() != -1) {
            if (fleeing() == null) {
                setFleeingEntityId(-1);
                return;
            }
            setAttackTarget(null);
            setRevengeTarget(null);
            if (ridingEntity != null) mountEntity(null);
            return;
        }
        if (target == null && ticksExisted - repellentCheckTime > 50) {
            repellentCheckTime = ticksExisted;
            EntityLivingBase closest = null;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(30, 30, 30))) {
                EntityLivingBase entity = (EntityLivingBase) o;
                if (repellent(entity)
                    && (closest == null || getDistanceToEntity(entity) < getDistanceToEntity(closest)))
                    closest = entity;
            }
            if (closest != null) setFleeingEntityId(closest.getEntityId());
        }
        if (target != null && repellent(target) && getDistanceToEntity(target) < 20)
            setFleeingEntityId(target.getEntityId());
    }

    /** Alex's Mobs' mosquito fleeing repellent: it flies at 1.2 to spots eight blocks away from it. */
    private static final class FleeRepellentGoal extends ModernGoal<EntityCrimsonMosquito> {

        private Vec3 fleePos;

        FleeRepellentGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.fleeing() != null;
        }

        @Override
        public void stop() {
            fleePos = null;
        }

        @Override
        public void tick() {
            EntityLivingBase from = mob.fleeing();
            if (from == null) return;
            if (fleePos == null || fleePos.squareDistanceTo(mob.posX, mob.posY, mob.posZ) < 9
                || random().nextInt(40) == 0) {
                double dx = mob.posX - from.posX, dz = mob.posZ - from.posZ,
                    length = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                fleePos = Vec3.createVectorHelper(
                    mob.posX + dx / length * 8 + random().nextInt(5) - 2,
                    mob.posY + random().nextInt(5) - 2,
                    mob.posZ + dz / length * 8 + random().nextInt(5) - 2);
            }
            mob.setFlying(true);
            moveControl().setWantedPosition(fleePos.xCoord, fleePos.yCoord + 1, fleePos.zCoord, 1.2D);
        }
    }

    /** The resting laviathan whose smoke draws it in, if any. */
    EntityLaviathan luringLaviathan() {
        Entity entity = worldObj.getEntityByID(getLuringLaviathan());
        return entity instanceof EntityLaviathan && ((EntityLaviathan) entity).isChilling() ? (EntityLaviathan) entity
            : null;
    }

    /** Drawn to a laviathan's smoke, it forgets what it hunts and takes wing; the smoke gone, it is free. */
    private void followLure() {
        if (getLuringLaviathan() == -1) return;
        if (luringLaviathan() == null) {
            setLuringLaviathan(-1);
            return;
        }
        setAttackTarget(null);
        setRevengeTarget(null);
        setFlying(true);
    }

    /** Alex's Mobs' mosquito drawn to a resting laviathan: it flies at 0.7 into the laviathan's beak. */
    private static final class LuredGoal extends ModernGoal<EntityCrimsonMosquito> {

        LuredGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.isFlying() && mob.luringLaviathan() != null;
        }

        @Override
        public void tick() {
            EntityLaviathan laviathan = mob.luringLaviathan();
            if (laviathan == null) return;
            Vec3 lure = laviathan.getLureMosquitoPos();
            moveControl().setWantedPosition(lure.xCoord, lure.yCoord, lure.zCoord, .7D);
            lookControl().setLookAt(laviathan, 10, 10);
        }
    }

    /**
     * Its {@code RandomFlyGoal}: flying with no target and not landing, it flits to spots it can see 1 to 5 blocks
     * behind its heading, 1 to 6 over the ground, or 1 to 2 when sick.
     */
    private static final class RandomFlyGoal extends ModernGoal<EntityCrimsonMosquito> {

        private Vec3 target;

        RandomFlyGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isFlying() || mob.landing || mob.getAttackTarget() != null) return false;
            if (moveControl().hasWanted() && target != null) return false;
            target = pick();
            if (target != null) want();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && mob.isFlying()
                && !mob.landing
                && mob.distanceSq(target.xCoord, target.yCoord, target.zCoord) > 2.4D
                && moveControl().hasWanted()
                && !mob.isCollidedHorizontally;
        }

        @Override
        public void stop() {
            target = null;
            moveControl().stop();
        }

        @Override
        public void tick() {
            if (target == null) target = pick();
            if (target == null) return;
            want();
            if (mob.distanceSq(target.xCoord, target.yCoord, target.zCoord) < 2.5D) target = null;
        }

        private void want() {
            moveControl().setWantedPosition(target.xCoord, target.yCoord, target.zCoord, mob.flightSpeed());
        }

        private Vec3 pick() {
            float radius = 1 + random().nextInt(5);
            float direction = random().nextBoolean() ? 1 : -1;
            float angle = mob.renderYawOffset * (float) Math.PI / 180 + 3.15F + random().nextFloat() * direction;
            int x = MathHelper.floor_double(mob.posX + radius * MathHelper.sin((float) (Math.PI + angle)));
            int z = MathHelper.floor_double(mob.posZ + radius * MathHelper.cos(angle));
            int groundY = MathHelper.floor_double(mob.posY) + 2;
            while (groundY > 1 && mob.worldObj.isAirBlock(x, groundY, z)) --groundY;
            int y = groundY + 1 + random().nextInt(mob.isSick() ? 2 : 6);
            double tx = x + 0.5D, ty = y + 0.5D, tz = z + 0.5D;
            return mob.distanceSq(tx, ty, tz) > 6 && mob.isFlightRouteOpen(tx, ty, tz)
                ? Vec3.createVectorHelper(tx, ty, tz)
                : null;
        }
    }
}
