/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.boat.BoatRegistry;
import org.fentanylsolutions.mobrewind.api.cachalot.CachalotActionEvent;
import org.fentanylsolutions.mobrewind.api.cachalot.CachalotActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.cachalot.CachalotRegistry;
import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.CachalotMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.WaterPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorAnimalLove;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Large air-breathing multipart whale. One orientation controller owns travel, combat and body yaw. */
public final class EntityCachalotWhale extends EntityAnimal implements IEntityMultiPart {

    public static final int MAX_AIR = 4000;
    public final EntityCachalotPart headPart, bodyFrontPart, bodyPart, tail1Part, tail2Part, tail3Part;
    public final EntityCachalotPart[] whaleParts;
    public final double[][] ringBuffer = new double[64][3];
    public int ringBufferIndex = -1, grabTime;
    public float prevChargingProgress, chargeProgress, prevSleepProgress, sleepProgress, prevBeachedProgress,
        beachedProgress, prevGrabProgress, grabProgress;
    private final CachalotMoveHelper movement;
    private boolean noAI, acting, delivering, breedingCommit, receivedEcho, prevEyesInWater, hasRewardedPlayer;
    private int chargeCooldown, echoTimer, spoutTimer, blockBreakCounter, despawnDelay = 47999, echoEpoch, preySearch,
        randomSwim, babyFollow, breedTime, forcedAge, growthParticles, revengeStamp;
    private UUID rewardPlayer, lastAggressor;
    private EntityCachalotWhale mate;
    private final List<ItemStack> pending = new ArrayList<>();
    private final Map<UUID, Integer> launched = new HashMap<>();
    private boolean trace;

    public EntityCachalotWhale(World world) {
        super(world);
        setSize(9, 4);
        setScale(1);
        setAir(MAX_AIR);
        headPart = new EntityCachalotPart(this, "head", 3, 3.5F);
        bodyFrontPart = new EntityCachalotPart(this, "front", 4, 4);
        bodyPart = new EntityCachalotPart(this, "body", 5, 4);
        tail1Part = new EntityCachalotPart(this, "tail1", 4, 3);
        tail2Part = new EntityCachalotPart(this, "tail2", 3, 2);
        tail3Part = new EntityCachalotPart(this, "tail3", 3, .7F);
        whaleParts = new EntityCachalotPart[] { headPart, bodyFrontPart, bodyPart, tail1Part, tail2Part, tail3Part };
        movement = new CachalotMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new WaterPathNavigator(this, world, 8));
        ((AccessorEntityLiving) (Object) this).mobrewind$setLookHelper(new EntityLookHelper(this) {

            @Override
            public void onUpdateLook() {
                rotationYawHead = renderYawOffset = rotationYaw;
            }
        });
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(7);
            }

            @Override
            public boolean shouldExecute() {
                return !noAI;
            }

            @Override
            public void updateTask() {
                brain();
            }

            @Override
            public void resetTask() {
                stopMoving();
            }
        });
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(160);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.2F);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(30);
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(20) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isCharging() {
        return flag(1);
    }

    public void setCharging(boolean v) {
        flag(1, v);
    }

    public boolean isSleeping() {
        return flag(2);
    }

    public void setSleeping(boolean v) {
        flag(2, v);
    }

    public boolean isBeached() {
        return flag(4);
    }

    public void setBeached(boolean v) {
        flag(4, v);
    }

    public boolean isAlbino() {
        return flag(8);
    }

    public void setAlbino(boolean v) {
        boolean was = isAlbino();
        flag(8, v);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(v ? 230 : 160);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(v ? 45 : 30);
        if (v && !was) setHealth(230);
        else if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    public boolean isDespawnBeach() {
        return flag(16);
    }

    public void setDespawnBeach(boolean v) {
        flag(16, v);
    }

    public boolean isGrabbing() {
        return flag(32);
    }

    public void setGrabbing(boolean v) {
        flag(32, v);
        if (!v) dataWatcher.updateObject(21, -1);
    }

    public boolean isHoldingSquidLeft() {
        return flag(64);
    }

    public void setHoldingSquidLeft(boolean v) {
        flag(64, v);
    }

    public boolean hasCaughtSquid() {
        return dataWatcher.getWatchableObjectInt(21) >= 0;
    }

    public Entity getCaughtSquid() {
        return hasCaughtSquid() ? worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(21)) : null;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean v) {
        noAI = v;
        if (v) {
            stopMoving();
            setCharging(false);
            setGrabbing(false);
        }
    }

    public int getEchoEpoch() {
        return echoEpoch;
    }

    public boolean hasReceivedEcho() {
        return receivedEcho;
    }

    public int getChargeCooldown() {
        return chargeCooldown;
    }

    public int getSpoutTimer() {
        return spoutTimer;
    }

    public int getPendingCount() {
        return pending.size();
    }

    public boolean hasRewardedPlayer() {
        return hasRewardedPlayer;
    }

    public CachalotMoveHelper movement() {
        return movement;
    }

    public void setTrace(boolean v) {
        trace = v;
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean isCreatureType(net.minecraft.entity.EnumCreatureType type, boolean counting) {
        return type == net.minecraft.entity.EnumCreatureType.waterCreature;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    @Override
    public float getEyeHeight() {
        return height * .85F;
    }

    @Override
    public void setScaleForAge(boolean child) {
        // Legacy size growth otherwise moves the centre diagonally by half the width difference.
        double x = posX, y = posY, z = posZ;
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public boolean isPushedByWater() {
        return isBeached();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return false;
    }

    @Override
    public void applyEntityCollision(Entity other) {}

    @Override
    protected void collideWithNearbyEntities() {}

    @Override
    protected void fall(float distance) {}

    @Override
    protected boolean canDespawn() {
        return !isSleeping() && !isCharging() && !isDespawnBeach() && !isAlbino();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:cachalot_whale_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:cachalot_whale_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected float getSoundVolume() {
        return (float) MobConfig.cachalotVolume;
    }

    @Override
    protected void dropFewItems(boolean hit, int looting) {}

    @Override
    public Entity[] getParts() {
        return whaleParts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityCachalotPart && ((EntityCachalotPart) part).getParent() == this
            && attackEntityFrom(source, amount);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CACHALOT_WHALE_SPAWN_EGG);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target != getAttackTarget()) {
            receivedEcho = false;
            echoTimer = 0;
            echoEpoch++;
            setCharging(false);
            setGrabbing(false);
        }
        super.setAttackTarget(target);
    }

    public boolean validTarget(EntityLivingBase v) {
        return v != null && v != this
            && v.worldObj == worldObj
            && v.isEntityAlive()
            && !(v instanceof EntityCachalotWhale)
            && !isOnSameTeam(v)
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.isCreativeMode);
    }

    public boolean receiveEcho(UUID target, int epoch) {
        EntityLivingBase v = getAttackTarget();
        if (noAI || !isEntityAlive()
            || v == null
            || epoch != echoEpoch
            || !v.getUniqueID()
                .equals(target)
            || !validTarget(v)) return false;
        receivedEcho = true;
        return true;
    }

    public boolean permit(Kind kind, Entity subject) {
        return !MinecraftForge.EVENT_BUS.post(new CachalotActionEvent(kind, this, subject, null));
    }

    public void stopMoving() {
        getNavigator().clearPathEntity();
        if (movement != null) movement.stop();
        setMoveForward(0);
        setAIMoveSpeed(0);
    }

    public boolean sleepTime() {
        long time = Math.floorMod(worldObj.getWorldTime(), 24000L);
        return time > 18000 && time < 22812 && isInWater();
    }

    @Override
    public void onEntityUpdate() {
        int air = getAir();
        super.onEntityUpdate();
        boolean eyes = isInsideOfMaterial(Material.water);
        if (!worldObj.isRemote && isEntityAlive() && !eyes) {
            if (!noAI && prevEyesInWater && air < MAX_AIR / 2 && spoutTimer == 0) spoutTimer = 20 + rand.nextInt(10);
            setAir(MAX_AIR);
        }
        prevEyesInWater = eyes;
    }

    @Override
    public void onLivingUpdate() {
        prevChargingProgress = chargeProgress;
        prevSleepProgress = sleepProgress;
        prevBeachedProgress = beachedProgress;
        prevGrabProgress = grabProgress;
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            if (isEntityAlive() && ticksExisted % 200 == 0) heal(2);
            if (chargeCooldown > 0) chargeCooldown--;
            if (!noAI && onGround && !isInWater()) {
                setBeached(true);
                setSleeping(false);
            }
            if (!noAI && isBeached() && isInsideOfMaterial(Material.water)) {
                EntityPlayer player = worldObj.getClosestPlayerToEntity(this, 50);
                if (player != null && !player.getUniqueID()
                    .equals(lastAggressor) && !hasRewardedPlayer) rewardPlayer = player.getUniqueID();
                setBeached(false);
                despawnDelay = 47999;
            }
            if (isDespawnBeach() && --despawnDelay <= 0) {
                clearLeashed(true, false);
                setDead();
            }
            if (!noAI && spoutTimer > 0) {
                worldObj.setEntityState(this, (byte) 67);
                spoutTimer--;
                motionX = motionY = motionZ = 0;
                rotationPitch = 0;
                stopMoving();
            }
            if (!noAI && isCharging()) launchNearby();
            if (!noAI) breakBlocks();
            if (ticksExisted % 10 == 0) deliverPending();
            if (growthParticles > 0 && --growthParticles % 4 == 0) worldObj.setEntityState(this, (byte) 14);
        }
        if (isBeached()) {
            motionX *= .5;
            motionZ *= .5;
        }
        chargeProgress = progress(chargeProgress, isCharging());
        sleepProgress = progress(sleepProgress, isSleeping());
        beachedProgress = progress(beachedProgress, isBeached());
        grabProgress = progress(grabProgress, isGrabbing());
        grabTime = isGrabbing() ? grabTime + 1 : 0;
        renderYawOffset = rotationYawHead = rotationYaw;
        prevRenderYawOffset = prevRotationYawHead = prevRotationYaw;
        updateParts();
        if (trace && !worldObj.isRemote && ticksExisted % 20 == 0) MobRewind.LOG.info(
            "[CachalotTrace] tick=" + ticksExisted
                + " pos="
                + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " pitch="
                + rotationPitch
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " charging="
                + isCharging()
                + " echo="
                + receivedEcho
                + " air="
                + getAir()
                + " beached="
                + isBeached()
                + " asleep="
                + isSleeping()
                + " move="
                + movement.debugState());
    }

    private static float progress(float p, boolean on) {
        return on ? Math.min(10, p + 1) : Math.max(0, p - 1);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYawHead = rotationYaw;
        prevRenderYawOffset = prevRotationYawHead = prevRotationYaw;
        return limb;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationYawHead(float yaw) {
        rotationYawHead = rotationYaw;
        prevRotationYawHead = prevRotationYaw;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isInWater()) {
            moveFlying(noAI ? 0 : strafe, noAI ? 0 : forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            prevLimbSwingAmount = limbSwingAmount;
            float amount = Math.min(1, (float) Math.sqrt(motionX * motionX + motionZ * motionZ) * 4);
            limbSwingAmount += (amount - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
        } else super.moveEntityWithHeading(noAI ? 0 : strafe, noAI ? 0 : forward);
    }

    private void brain() {
        if (noAI || !isEntityAlive()) {
            stopMoving();
            return;
        }
        EntityLivingBase revenge = getAITarget();
        if (func_142015_aE() != revengeStamp) {
            revengeStamp = func_142015_aE();
            if (validTarget(revenge)) {
                if (!isChild()) setAttackTarget(revenge);
                for (Object o : worldObj
                    .getEntitiesWithinAABB(EntityCachalotWhale.class, boundingBox.expand(32, 16, 32))) {
                    EntityCachalotWhale w = (EntityCachalotWhale) o;
                    if (w != this && !w.isChild() && !w.noAI && w.getAttackTarget() == null && w.validTarget(revenge))
                        w.setAttackTarget(revenge);
                }
            }
        }
        EntityLivingBase target = getAttackTarget();
        if (!validTarget(target) || isChild() && target == revenge) {
            setAttackTarget(null);
            target = null;
        }
        if (getAir() < 140) {
            setSleeping(false);
            setCharging(false);
            breathe();
            return;
        }
        if (isBeached()) {
            setCharging(false);
            stopMoving();
            return;
        }
        if (rewardPlayer != null && !hasRewardedPlayer) {
            EntityPlayer p = worldObj.func_152378_a(rewardPlayer);
            if (p != null && p.isEntityAlive() && p.worldObj == worldObj && isInWater()) {
                if (getDistanceSqToEntity(p) < 100) reward(p);
                else path(p.posX, p.posY, p.posZ, .5);
                return;
            }
        }
        if (target == null && isInLove() && getGrowingAge() == 0 && breedGoal()) return;
        if (target == null && sleepTime()) {
            setSleeping(true);
            setCharging(false);
            stopMoving();
            int y = MathHelper.floor_double(posY);
            while (y < worldObj.getActualHeight() - 1
                && water(MathHelper.floor_double(posX), y, MathHelper.floor_double(posZ))) y++;
            if (y - posY < (isChild() ? 7 : 12)) motionY = Math.max(-.2, motionY - .06);
            else if (rand.nextInt(100) == 0)
                motionY = MathHelper.clamp_double(motionY + rand.nextGaussian() * .06, -.2, .2);
            return;
        }
        setSleeping(false);
        if (target == null && --preySearch <= 0 && !isInLove()) {
            preySearch = 30;
            double best = 32 * 32;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(32, 32, 32))) {
                EntityLivingBase v = (EntityLivingBase) o;
                double d = getDistanceSqToEntity(v);
                if (d < best && validTarget(v) && v.isInWater() && CachalotRegistry.prey(v)) {
                    best = d;
                    target = v;
                }
            }
            if (target != null) setAttackTarget(target);
        }
        if (target != null) {
            combat(target);
            return;
        }
        setCharging(false);
        setGrabbing(false);
        if (isChild() && --babyFollow <= 0) {
            babyFollow = 10;
            EntityCachalotWhale parent = null;
            double best = 32 * 32;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityCachalotWhale.class, boundingBox.expand(32, 16, 32))) {
                EntityCachalotWhale p = (EntityCachalotWhale) o;
                double d = getDistanceSqToEntity(p);
                if (p != this && !p.isChild() && p.isEntityAlive() && d < best) {
                    best = d;
                    parent = p;
                }
            }
            if (parent != null && best >= 100) {
                path(parent.posX, parent.posY, parent.posZ, 1.1);
                return;
            }
        }
        if (!isInWater()) {
            stopMoving();
            return;
        }
        if (--randomSwim <= 0 || getNavigator().noPath()) {
            randomSwim = 40;
            Entity boat = BoatRegistry.findMovingBoat(worldObj, boundingBox.expand(5, 5, 5));
            if (boat != null) {
                EntityPlayer driver = BoatRegistry.getPlayerDriver(boat);
                if (driver != null) {
                    Vec3 look = driver.getLookVec();
                    path(boat.posX + look.xCoord * 10, boat.posY - 2, boat.posZ + look.zCoord * 10, 1);
                    return;
                }
            }
            for (int i = 0; i < 10; i++) {
                int x = MathHelper.floor_double(posX) + rand.nextInt(49) - 24,
                    y = MathHelper.floor_double(posY) + rand.nextInt(17) - 8,
                    z = MathHelper.floor_double(posZ) + rand.nextInt(49) - 24;
                if (water(x, y, z) && getNavigator().tryMoveToXYZ(x + .5, y, z + .5, .6)) break;
            }
        }
        if (!isInsideOfMaterial(Material.water) && getAir() > 140) motionY -= .06;
    }

    private boolean water(int x, int y, int z) {
        return y >= 0 && y < worldObj.getActualHeight()
            && worldObj.blockExists(x, y, z)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
    }

    private void path(double x, double y, double z, double speed) {
        if (ticksExisted % 10 == 0 || getNavigator().noPath()) getNavigator().tryMoveToXYZ(x, y, z, speed);
    }

    private void breathe() {
        stopMoving();
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), base = MathHelper.floor_double(posY);
        int goal = base + 4;
        for (int y = base; y <= base + 8 && y < worldObj.getActualHeight(); y++)
            if (worldObj.blockExists(x, y, z) && worldObj.isAirBlock(x, y, z)) {
                goal = y - (int) (height * .25);
                break;
            }
        if (isInsideOfMaterial(Material.water)) motionY = Math.min(.3, motionY + .05F);
        movement.setMoveTo(posX, goal, posZ, .7);
    }

    private void combat(EntityLivingBase v) {
        if (!validTarget(v)) {
            setAttackTarget(null);
            return;
        }
        if (isGrabbing()) {
            captureTick(v);
            return;
        }
        boolean wait = v != getAITarget() && !(v instanceof EntityPlayer) && v.isInWater();
        if (wait && !receivedEcho) {
            setCharging(false);
            if (echoTimer % 10 == 0 && permit(Kind.ECHO, v) && validTarget(v) && getAttackTarget() == v && !noAI) {
                Vec3 mouth = getReturnEchoVector();
                EntityCachalotEcho echo = new EntityCachalotEcho(worldObj, this, v, echoEpoch);
                echo.setPosition(mouth.xCoord, mouth.yCoord, mouth.zCoord);
                echo.setThrowableHeading(
                    v.posX - mouth.xCoord,
                    v.posY + v.height * .1 - mouth.yCoord,
                    v.posZ - mouth.zCoord,
                    1,
                    0);
                if (worldObj.spawnEntityInWorld(echo) && echoTimer % 40 == 0)
                    playSound("mobrewind:cachalot_whale_click", getSoundVolume(), getSoundPitch());
            }
            echoTimer++;
            path(v.posX, v.posY, v.posZ, .25);
            return;
        }
        double dx = v.posX - posX, dz = v.posZ - posZ;
        float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        boolean aligned = dx * dx + dz * dz < 4 || Math.abs(MathHelper.wrapAngleTo180_float(wanted - rotationYaw)) < 4;
        if (chargeCooldown == 0 && aligned) {
            setCharging(true);
            if (getDistanceSqToEntity(v) < width * width && chargeProgress > 4 && canEntityBeSeen(v)) chargeHit(v);
        } else setCharging(false);
        if (getDistanceSqToEntity(v) < width * width * .5 && !isCharging()) {
            stopMoving();
            movement.face(v.posX, v.posY, v.posZ);
            motionX *= .8;
            motionZ *= .8;
        } else if (isCharging() && isInWater() && v.isInWater() && canEntityBeSeen(v)) {
            getNavigator().clearPathEntity();
            movement.setMoveTo(v.posX, v.posY, v.posZ, 1);
        } else path(v.posX, v.posY, v.posZ, 1);
    }

    public boolean chargeHit(EntityLivingBase v) {
        if (worldObj.isRemote || noAI
            || acting
            || !validTarget(v)
            || getAttackTarget() != v
            || !isCharging()
            || chargeProgress <= 4
            || getDistanceSqToEntity(v) >= width * width
            || !canEntityBeSeen(v)) return false;
        acting = true;
        try {
            CachalotRegistry.Capturable capture = isChild() ? null : CachalotRegistry.capture(v);
            if (!permit(capture == null ? Kind.HIT : Kind.GRAB, v) || noAI
                || !isCharging()
                || chargeProgress <= 4
                || !validTarget(v)
                || getAttackTarget() != v
                || getDistanceSqToEntity(v) >= width * width
                || !canEntityBeSeen(v)) return false;
            boolean accepted;
            if (capture != null) {
                setGrabbing(true);
                setHoldingSquidLeft(rand.nextBoolean());
                dataWatcher.updateObject(21, v.getEntityId());
                accepted = true;
            } else {
                RejectedMobHitState state = new RejectedMobHitState(v);
                int love = v instanceof EntityAnimal ? ((AccessorAnimalLove) (Object) v).mobrewind$getLoveTime() : 0;
                float health = v.getHealth() + v.getAbsorptionAmount();
                accepted = v.attackEntityFrom(
                    DamageSource.causeMobDamage(this),
                    (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
                    && v.getHealth() + v.getAbsorptionAmount() < health;
                if (!accepted) {
                    state.restore();
                    if (love > 0 && !((EntityAnimal) v).isInLove())
                        ((AccessorAnimalLove) (Object) v).mobrewind$setLoveTime(love);
                }
            }
            setCharging(false);
            chargeCooldown = v instanceof EntityPlayer ? 30 : 100;
            if (accepted && rand.nextInt(10) == 0) pending.add(new ItemStack(ModItems.CACHALOT_WHALE_TOOTH));
            if (accepted) breakBoat(v);
            return accepted;
        } finally {
            acting = false;
        }
    }

    private void captureTick(EntityLivingBase v) {
        if (acting || noAI) return;
        acting = true;
        try {
            updateCaptured(v);
        } finally {
            acting = false;
        }
    }

    private void updateCaptured(EntityLivingBase v) {
        CachalotRegistry.Capturable provider = CachalotRegistry.capture(v);
        if (provider == null || grabTime > 300 || !validTarget(v)) {
            setGrabbing(false);
            return;
        }
        stopMoving();
        if (!permit(Kind.MOVE_CAPTURED, v) || noAI || !validTarget(v) || getAttackTarget() != v) {
            setGrabbing(false);
            return;
        }
        Vec3 mouth = getMouthVec();
        AxisAlignedBB box = v.boundingBox.copy()
            .offset(mouth.xCoord - v.posX, mouth.yCoord - v.posY, mouth.zCoord - v.posZ);
        if (!worldObj.func_147461_a(box)
            .isEmpty()) {
            setGrabbing(false);
            return;
        }
        v.setPosition(mouth.xCoord, mouth.yCoord, mouth.zCoord);
        v.rotationYaw = rotationYaw + (isHoldingSquidLeft() ? 90 : -90);
        dataWatcher.updateObject(21, v.getEntityId());
        if (provider.tickCaptured(v, this)) {
            setGrabbing(false);
            return;
        }
        if (grabTime > 30 && grabTime % 20 == 0
            && permit(Kind.HIT, v)
            && validTarget(v)
            && getAttackTarget() == v
            && !noAI) {
            RejectedMobHitState state = new RejectedMobHitState(v);
            int love = v instanceof EntityAnimal ? ((AccessorAnimalLove) (Object) v).mobrewind$getLoveTime() : 0;
            float health = v.getHealth() + v.getAbsorptionAmount();
            if (!v.attackEntityFrom(DamageSource.causeMobDamage(this), 4 + rand.nextInt(4))
                || v.getHealth() + v.getAbsorptionAmount() >= health) {
                state.restore();
                if (love > 0 && !((EntityAnimal) v).isInLove())
                    ((AccessorAnimalLove) (Object) v).mobrewind$setLoveTime(love);
            }
        }
    }

    private void launchNearby() {
        if (ticksExisted % 100 == 0) launched.entrySet()
            .removeIf(e -> e.getValue() < ticksExisted - 20);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, headPart.boundingBox.expand(1, 1, 1))) {
            EntityLivingBase v = (EntityLivingBase) o;
            Integer last = launched.get(v.getUniqueID());
            if (!validTarget(v) || !(v.onGround || v.isInWater())
                || last != null && ticksExisted - last < 20
                || !canEntityBeSeen(v)
                || !permit(Kind.LAUNCH, v)
                || noAI
                || !validTarget(v)
                || !isCharging()
                || !canEntityBeSeen(v)
                || !headPart.boundingBox.expand(1, 1, 1)
                    .intersectsWith(v.boundingBox))
                continue;
            double dx = v.posX - posX, dz = v.posZ - posZ, d = Math.max(.001, dx * dx + dz * dz);
            double x = dx / d * 2, z = dz / d * 2, length = Math.sqrt(x * x + z * z);
            if (length > 2) {
                x *= 2 / length;
                z *= 2 / length;
            }
            v.addVelocity(x, .5, z);
            v.velocityChanged = true;
            launched.put(v.getUniqueID(), ticksExisted);
        }
    }

    private void reward(EntityPlayer p) {
        if (acting || hasRewardedPlayer || rewardPlayer == null) return;
        acting = true;
        try {
            if (permit(Kind.REWARD, p) && !noAI
                && isEntityAlive()
                && p.isEntityAlive()
                && p.worldObj == worldObj
                && getDistanceSqToEntity(p) < 100
                && p.getUniqueID()
                    .equals(rewardPlayer)
                && !p.getUniqueID()
                    .equals(lastAggressor)
                && !hasRewardedPlayer) {
                pending.add(new ItemStack(ModItems.AMBERGRIS, 2 + rand.nextInt(2)));
                hasRewardedPlayer = true;
                rewardPlayer = null;
            }
        } finally {
            acting = false;
        }
    }

    private void deliverPending() {
        if (delivering || pending.isEmpty()) return;
        delivering = true;
        try {
            ItemStack s = pending.get(0);
            Vec3 mouth = getMouthVec();
            EntityItem item = new EntityItem(worldObj, mouth.xCoord, mouth.yCoord, mouth.zCoord, s.copy());
            item.delayBeforeCanPickup = 10;
            if (worldObj.spawnEntityInWorld(item)) pending.remove(s);
            else item.setDead();
        } finally {
            delivering = false;
        }
    }

    private void breakBoat(EntityLivingBase victim) {
        CachalotBoatDestruction.breakBoat(this, victim, pending);
    }

    public void breakBlocks() {
        if (worldObj.isRemote || noAI || acting || !isEntityAlive()) return;
        if (blockBreakCounter > 0) {
            blockBreakCounter--;
            return;
        }
        if (!worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        boolean charging = isCharging() && getAttackTarget() != null && MobConfig.cachalotDestruction, broke = false;
        int minX = MathHelper.floor_double(boundingBox.minX), maxX = MathHelper.floor_double(boundingBox.maxX),
            minY = Math.max(0, MathHelper.floor_double(boundingBox.minY) - 1),
            maxY = Math.min(worldObj.getActualHeight() - 1, MathHelper.floor_double(boundingBox.maxY) + 1),
            minZ = MathHelper.floor_double(boundingBox.minZ), maxZ = MathHelper.floor_double(boundingBox.maxZ);
        acting = true;
        try {
            for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
                if (!worldObj.blockExists(x, y, z) || !CachalotRegistry.breakable(worldObj, x, y, z, charging))
                    continue;
                Block b = worldObj.getBlock(x, y, z);
                int meta = worldObj.getBlockMetadata(x, y, z);
                if (b.getMaterial()
                    .isLiquid() || b == Blocks.air) continue;
                if (MinecraftForge.EVENT_BUS.post(new CachalotActionEvent(Kind.BREAK_BLOCK, this, null, null, x, y, z))
                    || noAI
                    || !isEntityAlive()
                    || !worldObj.getGameRules()
                        .getGameRuleBooleanValue("mobGriefing")
                    || worldObj.getBlock(x, y, z) != b
                    || worldObj.getBlockMetadata(x, y, z) != meta
                    || !CachalotRegistry.breakable(
                        worldObj,
                        x,
                        y,
                        z,
                        isCharging() && getAttackTarget() != null && MobConfig.cachalotDestruction)
                    || x < MathHelper.floor_double(boundingBox.minX)
                    || x > MathHelper.floor_double(boundingBox.maxX)
                    || y < MathHelper.floor_double(boundingBox.minY) - 1
                    || y > MathHelper.floor_double(boundingBox.maxY) + 1
                    || z < MathHelper.floor_double(boundingBox.minZ)
                    || z > MathHelper.floor_double(boundingBox.maxZ)) continue;
                boolean ice = OrcaBreakableRegistry.isIceReplacement(worldObj, x, y, z);
                if (worldObj.func_147480_a(x, y, z, true)) {
                    if (ice && worldObj.isAirBlock(x, y, z)) worldObj.setBlock(x, y, z, Blocks.water, 0, 3);
                    motionX *= .6;
                    motionZ *= .6;
                    broke = true;
                }
            }
        } finally {
            acting = false;
        }
        if (broke) blockBreakCounter = charging ? 2 : 20;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote) return false;
        RejectedMobHitState state = new RejectedMobHitState(this);
        float hp = getHealth() + getAbsorptionAmount();
        int love = loveTime();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < hp;
        if (!accepted) {
            state.restore();
            if (!isInLove()) setLoveTime(love);
        } else {
            setSleeping(false);
            if (source.getEntity() instanceof EntityLivingBase) lastAggressor = source.getEntity()
                .getUniqueID();
        }
        return accepted;
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return CachalotRegistry.food(s);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (!isBreedingItem(held)) return false;
        boolean baby = isChild();
        int age = getGrowingAge();
        if (!baby && (age != 0 || isInLove())) return false;
        if (worldObj.isRemote) return true;
        if (noAI || acting) return false;
        int slot = player.inventory.currentItem;
        ItemStack snapshot = held.copy();
        boolean creative = player.capabilities.isCreativeMode;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new CachalotActionEvent(Kind.FEED, this, player, held)) || noAI
                || !isEntityAlive()
                || !player.isEntityAlive()
                || player.worldObj != worldObj
                || player.inventory.currentItem != slot
                || player.getHeldItem() != held
                || !ItemStack.areItemStacksEqual(snapshot, held)
                || player.capabilities.isCreativeMode != creative
                || getGrowingAge() != age
                || isInLove()
                || !isBreedingItem(held)) return false;
            if (!creative && --held.stackSize <= 0) player.inventory.setInventorySlotContents(slot, null);
            if (baby) {
                int grow = (int) ((-age / 20) * .1F) * 20;
                int next = Math.min(0, age + grow);
                forcedAge += next - age;
                setGrowingAge(next == 0 ? forcedAge : next);
                growthParticles = 40;
            } else func_146082_f(player);
            return true;
        } finally {
            acting = false;
        }
    }

    private int loveTime() {
        return ((AccessorAnimalLove) (Object) this).mobrewind$getLoveTime();
    }

    private void setLoveTime(int n) {
        ((AccessorAnimalLove) (Object) this).mobrewind$setLoveTime(n);
    }

    private boolean ready() {
        return !noAI && !acting
            && !breedingCommit
            && isEntityAlive()
            && getGrowingAge() == 0
            && isInLove()
            && getAttackTarget() == null;
    }

    private boolean breedGoal() {
        if (mate == null || !mate.ready() || getDistanceSqToEntity(mate) > 64 * 64) {
            mate = null;
            breedTime = 0;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityCachalotWhale.class, boundingBox.expand(8, 8, 8))) {
                EntityCachalotWhale p = (EntityCachalotWhale) o;
                if (p != this && p.ready()) {
                    mate = p;
                    break;
                }
            }
        }
        if (mate == null) return false;
        // A long, slowly turning swimmer must brake inside courtship reach; chasing the mate's
        // exact center makes both adults overshoot and orbit until their love timers expire.
        if (getDistanceSqToEntity(mate) < 6.25) {
            stopMoving();
            motionX *= .5;
            motionY *= .5;
            motionZ *= .5;
            movement.face(mate.posX, mate.posY, mate.posZ);
        } else path(mate.posX, mate.posY, mate.posZ, 1);
        if (++breedTime >= 60 && getDistanceSqToEntity(mate) < 9) {
            breedWith(mate);
            mate = null;
            breedTime = 0;
        }
        return true;
    }

    public boolean breedWith(EntityCachalotWhale other) {
        if (other == null || other == this
            || worldObj.isRemote
            || other.worldObj != worldObj
            || !ready()
            || !other.ready()
            || getDistanceSqToEntity(other) >= 9) return false;
        breedingCommit = other.breedingCommit = true;
        try {
            if (!permit(Kind.BREED, other) || noAI
                || other.noAI
                || other.worldObj != worldObj
                || !isEntityAlive()
                || !other.isEntityAlive()
                || getGrowingAge() != 0
                || other.getGrowingAge() != 0
                || !isInLove()
                || !other.isInLove()
                || getAttackTarget() != null
                || other.getAttackTarget() != null
                || getDistanceSqToEntity(other) >= 9) return false;
            EntityCachalotWhale child = createChild(other);
            child.setGrowingAge(-24000);
            child.setPosition(posX, posY, posZ);
            if (!worldObj.func_147461_a(child.boundingBox)
                .isEmpty()) return false;
            int a = loveTime(), b = other.loveTime();
            EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : other.func_146083_cb();
            setGrowingAge(6000);
            other.setGrowingAge(6000);
            resetInLove();
            other.resetInLove();
            if (!worldObj.spawnEntityInWorld(child)) {
                child.setDead();
                if (isEntityAlive() && getGrowingAge() == 6000 && !isInLove()) {
                    setGrowingAge(0);
                    setLoveTime(a);
                }
                if (other.isEntityAlive() && other.getGrowingAge() == 6000 && !other.isInLove()) {
                    other.setGrowingAge(0);
                    other.setLoveTime(b);
                }
                return false;
            }
            worldObj.setEntityState(this, (byte) 18);
            if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            return true;
        } finally {
            breedingCommit = other.breedingCommit = false;
        }
    }

    @Override
    public EntityCachalotWhale createChild(EntityAgeable other) {
        EntityCachalotWhale child = new EntityCachalotWhale(worldObj);
        child.setAlbino(isAlbino());
        return child;
    }

    private static final class SpawnGroup implements IEntityLivingData {

        int size;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAir(MAX_AIR);
        rotationPitch = 0;
        setAlbino(rand.nextInt(100) == 0);
        SpawnGroup group = data instanceof SpawnGroup ? (SpawnGroup) data : new SpawnGroup();
        if (group.size++ > 0 && rand.nextFloat() <= .75F) setGrowingAge(-24000);
        return group;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (!water(x, y, z) || !MobConfig.enableCachalotWhaleSpawning
            || !CachalotRegistry.habitat(worldObj.getBiomeGenForCoords(x, z))) return false;
        while (water(x, y, z) && y < worldObj.getActualHeight() - 1) y++;
        return y < 78 && worldObj.canBlockSeeTheSky(x, y, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.func_147461_a(boundingBox)
                .isEmpty()
            && (MobConfig.cachalotWhaleSpawnRolls <= 0 || rand.nextInt(MobConfig.cachalotWhaleSpawnRolls) == 0);
    }

    public Vec3 getMouthVec() {
        double yaw = Math.toRadians(rotationYaw);
        return Vec3.createVectorHelper(
            headPart.posX - Math.sin(yaw) * headPart.width * .5,
            headPart.posY + .25,
            headPart.posZ + Math.cos(yaw) * headPart.width * .5);
    }

    public Vec3 getReturnEchoVector() {
        Vec3 v = getMouthVec();
        return v.addVector(0, .25, 0);
    }

    public double[] getMovementOffsets(int delay, float partial) {
        if (ringBufferIndex < 0) return new double[] { rotationYaw, posY, 0 };
        int a = (ringBufferIndex - delay) & 63, b = (a - 1) & 63;
        double f = 1 - partial;
        return new double[] {
            ringBuffer[a][0] + MathHelper.wrapAngleTo180_double(ringBuffer[b][0] - ringBuffer[a][0]) * f,
            ringBuffer[a][1] + (ringBuffer[b][1] - ringBuffer[a][1]) * f, 0 };
    }

    public void updateParts() {
        if (whaleParts == null) return;
        boolean first = ringBufferIndex < 0;
        if (first) for (double[] row : ringBuffer) {
            row[0] = rotationYaw;
            row[1] = posY;
        }
        ringBufferIndex = (ringBufferIndex + 1) & 63;
        ringBuffer[ringBufferIndex][0] = rotationYaw;
        ringBuffer[ringBufferIndex][1] = posY;
        float pitch = Math.min(rotationPitch, -sleepProgress * 9), scale = isChild() ? .5F : 1;
        double pr = Math.toRadians(pitch), yaw = Math.toRadians(rotationYaw), flat = 1 - Math.abs(pitch / 90F),
            sx = Math.sin(yaw) * flat, cz = Math.cos(yaw) * flat;
        place(bodyPart, sx * .5, -pr * .5, -cz * .5, scale, first);
        place(bodyFrontPart, -sx * 3.5, -pr * 3, cz * 3.5, scale, first);
        place(headPart, -sx * 7, -pr * 5, cz * 7, scale, first);
        double history = getMovementOffsets(5, 1)[0],
            vertical = Math.cos(Math.toRadians((getMovementOffsets(5, 1)[1] - getMovementOffsets(10, 1)[1]) * 10));
        for (int i = 0; i < 3; i++) {
            double tailYaw = yaw
                + Math.toRadians(MathHelper.wrapAngleTo180_double(getMovementOffsets(15 + i * 5, 1)[0] - history)),
                offset = (i + 1) * -3.6 - 2;
            place(
                whaleParts[i + 3],
                -(sx * .5 + Math.sin(tailYaw) * flat * offset) * vertical,
                pr * 1.5 * (i + 1),
                (cz * .5 + Math.cos(tailYaw) * flat * offset) * vertical,
                scale,
                first);
        }
    }

    private void place(EntityCachalotPart p, double x, double y, double z, float scale, boolean first) {
        p.resize();
        double oldX = p.posX, oldY = p.posY, oldZ = p.posZ;
        p.setPosition(posX + x * scale, posY + y * scale, posZ + z * scale);
        p.prevPosX = p.lastTickPosX = first ? p.posX : oldX;
        p.prevPosY = p.lastTickPosY = first ? p.posY : oldY;
        p.prevPosZ = p.lastTickPosZ = first ? p.posZ : oldZ;
        p.ticksExisted++;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id == 67) org.fentanylsolutions.mobrewind.client.particle.CachalotParticles.spout(this);
        else if (id == 14) worldObj.spawnParticle(
            "happyVillager",
            posX + (rand.nextDouble() - .5) * width,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - .5) * width,
            0,
            0,
            0);
        else super.handleHealthUpdate(id);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Albino", isAlbino());
        n.setBoolean("Beached", isBeached());
        n.setBoolean("BeachedDespawnFlag", isDespawnBeach());
        n.setBoolean("GivenReward", hasRewardedPlayer);
        n.setInteger("DespawnDelay", despawnDelay);
        n.setInteger("ForcedAge", forcedAge);
        n.setInteger("EchoEpoch", echoEpoch);
        n.setBoolean("TraceCachalot", trace);
        if (rewardPlayer != null) n.setString("RewardPlayer", rewardPlayer.toString());
        if (lastAggressor != null) n.setString("LastAggressor", lastAggressor.toString());
        NBTTagList list = new NBTTagList();
        for (ItemStack s : pending) {
            NBTTagCompound entry = new NBTTagCompound();
            s.writeToNBT(entry);
            list.appendTag(entry);
        }
        n.setTag("PendingDrops", list);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        float health = getHealth();
        setAlbino(n.getBoolean("Albino"));
        setHealth(Math.min(health, getMaxHealth()));
        setBeached(n.getBoolean("Beached"));
        setDespawnBeach(n.getBoolean("BeachedDespawnFlag"));
        hasRewardedPlayer = n.getBoolean("GivenReward");
        despawnDelay = n.hasKey("DespawnDelay") ? n.getInteger("DespawnDelay") : 47999;
        forcedAge = Math.max(0, n.getInteger("ForcedAge"));
        echoEpoch = n.getInteger("EchoEpoch") + 1;
        trace = n.getBoolean("TraceCachalot");
        rewardPlayer = uuid(n.getString("RewardPlayer"));
        lastAggressor = uuid(n.getString("LastAggressor"));
        pending.clear();
        NBTTagList list = n.getTagList("PendingDrops", 10);
        for (int i = 0; i < Math.min(128, list.tagCount()); i++) {
            ItemStack s = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
            if (s != null && s.stackSize > 0) pending.add(s);
        }
        setNoAI(n.getBoolean("NoAI"));
        ringBufferIndex = -1;
    }

    private static UUID uuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
