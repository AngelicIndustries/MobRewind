/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.ai.SunbirdMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Faithful 1.7.10 adaptation of Alex's Mobs' Sunbird. */
public final class EntitySunbird extends EntityAnimal {

    public static final int BLESSING_DURATION = 600;
    public static final int CURSE_DURATION = 600;
    public static final int SCORCH_CHARGE_TICKS = 20;
    public static final int SCORCH_PULSE_INTERVAL = 5;
    public static final int SCORCH_FULL_TICKS = 30;
    public static final int SCORCH_CURSE_DURATION = 200;
    public static final int AURA_INTERVAL = 100;
    public static final int BEACON_RANGE = 64;
    private static final int SCORCHING_WATCHER = 20;
    private static final float DEG_TO_RAD = (float) Math.PI / 180F;
    private static final int TRACE_TICKS = 1200;
    private static final int SPAWN_COLLISION_RECOVERY_TICKS = 20;
    private static final int COLLISION_RECOVERY_STEPS = 32;
    private static final double COLLISION_RECOVERY_STEP = 0.5D;
    private static final double[][] COLLISION_RECOVERY_DIRECTIONS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 },
        { 0.7071067811865476D, 0.7071067811865476D }, { 0.7071067811865476D, -0.7071067811865476D },
        { -0.7071067811865476D, 0.7071067811865476D }, { -0.7071067811865476D, -0.7071067811865476D } };
    private final SunbirdMoveHelper sunbirdMoveHelper;

    public float birdPitch;
    public float prevBirdPitch;
    private int beaconSearchCooldown = 50;
    private ChunkCoordinates beaconPos;
    private boolean orbitClockwise;
    private float prevScorchProgress;
    private float scorchProgress;
    private int fullScorchTime;
    private int spawnCollisionRecoveryTicks = SPAWN_COLLISION_RECOVERY_TICKS;
    private int hitTraceTicks;
    private int previousHurtTime;
    private boolean qaMoveOverride;
    private int qaScorchPulseCount;

    public EntitySunbird(World world) {
        super(world);
        setSize(2.75F, 1.5F);
        isImmuneToFire = true;
        orbitClockwise = rand.nextBoolean();
        sunbirdMoveHelper = new SunbirdMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(sunbirdMoveHelper);
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        tasks.addTask(3, new RandomFlyGoal());
        tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 32));
        tasks.addTask(5, new EntityAILookIdle(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SCORCHING_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1);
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
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote && spawnCollisionRecoveryTicks > 0) {
            --spawnCollisionRecoveryTicks;
            if (resolveInitialBlockCollision()) spawnCollisionRecoveryTicks = 0;
        }
        super.onLivingUpdate();
        if (MobRewind.isDebugMode() && hurtTime > previousHurtTime) {
            hitTraceTicks = 120;
            logHitEvent("HURT_WINDOW_START", null, 0, true);
        }
        previousHurtTime = hurtTime;
        prevBirdPitch = birdPitch;
        prevScorchProgress = scorchProgress;
        double visualVerticalSpeed = worldObj.isRemote ? posY - prevPosY : motionY;
        birdPitch = (float) (-visualVerticalSpeed * 180D / Math.PI);

        if (worldObj.isRemote) spawnFeatherParticle();
        else updateServerAuraAndBeacon();

        if (isScorching()) {
            if (scorchProgress < SCORCH_CHARGE_TICKS) ++scorchProgress;
        } else if (scorchProgress > 0) --scorchProgress;

        if (!worldObj.isRemote && isScorching() && scorchProgress == SCORCH_CHARGE_TICKS) {
            if (fullScorchTime > SCORCH_FULL_TICKS) {
                setScorching(false);
                trace("SCORCH_STOP", "fullTime=" + fullScorchTime);
            } else if (fullScorchTime % SCORCH_PULSE_INTERVAL == 0) scorchTargets();
            ++fullScorchTime;
        } else fullScorchTime = 0;

        if (isTraceSunbird() && ticksExisted <= TRACE_TICKS) MobRewind.LOG.info(
            "[SUNTRACE17] TICK side={} id={} name={} tick={} pos=({},{},{}) motion=({},{},{}) yaw=(prev={},travel={},prevBody={},body={},prevHead={},head={}) pitch={}->{} birdPitch={}->{} hurt={} attackedYaw={} ground={} hcol={} vcol={} move={} target=({},{},{}) beacon={} beaconCd={} orbitClockwise={} scorching={} scorchProgress={} fullScorch={}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            prevRotationYaw,
            rotationYaw,
            prevRenderYawOffset,
            renderYawOffset,
            prevRotationYawHead,
            rotationYawHead,
            prevRotationPitch,
            rotationPitch,
            prevBirdPitch,
            birdPitch,
            hurtTime,
            attackedAtYaw,
            onGround,
            isCollidedHorizontally,
            isCollidedVertically,
            sunbirdMoveHelper.isUpdating(),
            sunbirdMoveHelper.getTargetX(),
            sunbirdMoveHelper.getTargetY(),
            sunbirdMoveHelper.getTargetZ(),
            beaconPos,
            beaconSearchCooldown,
            orbitClockwise,
            isScorching(),
            scorchProgress,
            fullScorchTime);
        if (isHitTraceActive()) {
            logHitTick();
            --hitTraceTicks;
        }
    }

    private void updateServerAuraAndBeacon() {
        if (ticksExisted % AURA_INTERVAL == 0) {
            List<EntityLivingBase> targets = getScorchingMobs();
            if (!isScorching() && !targets.isEmpty()) {
                setScorching(true);
                trace("SCORCH_START", "targets=" + targets.size());
            }
            blessNearbyPlayers();
        }

        if (beaconSearchCooldown > 0) --beaconSearchCooldown;
        if (beaconSearchCooldown > 0) return;
        beaconSearchCooldown = 100 + rand.nextInt(200);
        ChunkCoordinates closest = findClosestValidBeacon();
        if (closest != null) {
            beaconPos = closest;
            trace("BEACON_FOUND", "pos=" + closest + " nextSearch=" + beaconSearchCooldown);
        }
        if (beaconPos != null && !isValidBeacon(beaconPos) && ticksExisted > 40) {
            trace("BEACON_LOST", "pos=" + beaconPos);
            beaconPos = null;
        }
    }

    private void blessNearbyPlayers() {
        @SuppressWarnings("unchecked")
        List<EntityPlayer> players = worldObj.getEntitiesWithinAABB(EntityPlayer.class, getScorchArea());
        for (EntityPlayer player : players) tryBlessPlayer(player);
    }

    private boolean tryBlessPlayer(EntityPlayer player) {
        if (!player.isEntityAlive() || player.isPotionActive(ModEffects.SUNBIRD_BLESSING)
            || player.isPotionActive(ModEffects.SUNBIRD_CURSE)) return false;
        player.addPotionEffect(new PotionEffect(ModEffects.SUNBIRD_BLESSING.id, BLESSING_DURATION));
        trace("BLESS", "player=" + player.getCommandSenderName() + " duration=" + BLESSING_DURATION);
        return true;
    }

    private void scorchTargets() {
        List<EntityLivingBase> targets = getScorchingMobs();
        for (EntityLivingBase target : targets) {
            target.setFire(4);
            if (SunbirdScorchTargetRegistry.receivesCurse(target))
                target.addPotionEffect(new PotionEffect(ModEffects.SUNBIRD_CURSE.id, SCORCH_CURSE_DURATION));
        }
        if (MobRewind.isDebugMode()) ++qaScorchPulseCount;
        trace("SCORCH_PULSE", "fullTime=" + fullScorchTime + " targets=" + targets.size());
    }

    private List<EntityLivingBase> getScorchingMobs() {
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, getScorchArea());
        List<EntityLivingBase> result = new ArrayList<>();
        for (EntityLivingBase entity : nearby) if (SunbirdScorchTargetRegistry.isTarget(entity)) result.add(entity);
        return result;
    }

    private AxisAlignedBB getScorchArea() {
        return boundingBox.expand(15, 32, 15);
    }

    private ChunkCoordinates findClosestValidBeacon() {
        ChunkCoordinates closest = null;
        double closestDistance = Double.MAX_VALUE;
        int centerChunkX = MathHelper.floor_double(posX) >> 4;
        int centerChunkZ = MathHelper.floor_double(posZ) >> 4;
        int chunkRange = (BEACON_RANGE + 15) >> 4;
        for (int chunkX = centerChunkX - chunkRange; chunkX <= centerChunkX + chunkRange; ++chunkX) {
            for (int chunkZ = centerChunkZ - chunkRange; chunkZ <= centerChunkZ + chunkRange; ++chunkZ) {
                if (!worldObj.getChunkProvider()
                    .chunkExists(chunkX, chunkZ)) continue;
                Chunk chunk = worldObj.getChunkFromChunkCoords(chunkX, chunkZ);
                for (Object value : chunk.chunkTileEntityMap.values()) {
                    if (!(value instanceof TileEntityBeacon)) continue;
                    TileEntity tile = (TileEntity) value;
                    double dx = tile.xCoord - posX;
                    double dy = tile.yCoord - posY;
                    double dz = tile.zCoord - posZ;
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance > BEACON_RANGE * BEACON_RANGE || distance >= closestDistance) continue;
                    ChunkCoordinates candidate = new ChunkCoordinates(tile.xCoord, tile.yCoord, tile.zCoord);
                    if (!isValidBeacon(candidate)) continue;
                    closest = candidate;
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }

    private boolean isValidBeacon(ChunkCoordinates pos) {
        if (pos == null || !worldObj.blockExists(pos.posX, pos.posY, pos.posZ)) return false;
        TileEntity tile = worldObj.getTileEntity(pos.posX, pos.posY, pos.posZ);
        return tile instanceof TileEntityBeacon && ((TileEntityBeacon) tile).getLevels() > 0
            && worldObj.canBlockSeeTheSky(pos.posX, pos.posY + 1, pos.posZ);
    }

    @SideOnly(Side.CLIENT)
    private void spawnFeatherParticle() {
        float radius = 0.35F + rand.nextFloat() * 3.5F;
        float angle = DEG_TO_RAD * ((rand.nextBoolean() ? -85F : 85F) + renderYawOffset);
        float motionAngle = DEG_TO_RAD * renderYawOffset;
        double extraX = radius * MathHelper.sin((float) Math.PI + angle);
        double extraZ = radius * MathHelper.cos(angle);
        double extraMotionX = -0.2F * MathHelper.sin((float) Math.PI + motionAngle);
        double extraMotionZ = -0.2F * MathHelper.cos(motionAngle);
        double randomY = 0.2F + rand.nextFloat() * 0.3F;
        MobRewind.proxy
            .spawnSunbirdFeatherParticle(posX + extraX, posY + randomY, posZ + extraZ, extraMotionX, 0, extraMotionZ);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte event) {
        float oldLimbSwingAmount = limbSwingAmount;
        float oldPrevLimbSwingAmount = prevLimbSwingAmount;
        super.handleHealthUpdate(event);
        if (event != 2) return;
        // 1.7 hard-sets limbSwingAmount to 1.5 for the red damage flash. The modern walk-animation state does not,
        // and Sunbird's model uses this value for a large whole-body bob. Leaving the legacy value in place makes
        // every render frame interpolate from the old value to 1.5 again, appearing as permanent 20 Hz jitter.
        limbSwingAmount = oldLimbSwingAmount;
        prevLimbSwingAmount = oldPrevLimbSwingAmount;
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[SUNHIT17] DAMAGE_LIMB_RESTORE side=client id={} tick={} limb={}->{} prevLimb={}->{}",
            getEntityId(),
            ticksExisted,
            1.5F,
            limbSwingAmount,
            oldPrevLimbSwingAmount,
            prevLimbSwingAmount);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (MobRewind.isDebugMode()) {
            hitTraceTicks = 120;
            logHitEvent("ATTACK_PRE", source, amount, false);
        }
        boolean accepted = super.attackEntityFrom(source, amount);
        if (MobRewind.isDebugMode()) logHitEvent("ATTACK_POST", source, amount, accepted);
        Entity attacker = source.getEntity();
        if (!accepted || !(attacker instanceof EntityLivingBase)) return accepted;
        EntityLivingBase living = (EntityLivingBase) attacker;
        if (living.isPotionActive(ModEffects.SUNBIRD_BLESSING))
            living.removePotionEffect(ModEffects.SUNBIRD_BLESSING.id);
        living.addPotionEffect(new PotionEffect(ModEffects.SUNBIRD_CURSE.id, CURSE_DURATION));
        trace(
            "CURSE",
            "attacker=" + living.getCommandSenderName() + " duration=" + CURSE_DURATION + " damage=" + amount);
        return true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            // Remote Sunbirds already move through EntityLivingBase's tracker interpolation. Applying the last
            // received velocity here as well makes damage knockback and collision recovery fight later position
            // packets, producing small backward correction steps after otherwise smooth server movement.
            motionX = 0;
            motionY = 0;
            motionZ = 0;
            fallDistance = 0;
            return;
        }
        if (isInWater()) {
            moveFlying(strafe, forward, 0.02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.8D;
            motionY *= 0.8D;
            motionZ *= 0.8D;
        } else if (handleLavaMovement()) {
            moveFlying(strafe, forward, 0.02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.5D;
            motionY *= 0.5D;
            motionZ *= 0.5D;
        } else {
            float drag = 0.91F;
            if (onGround) {
                int x = MathHelper.floor_double(posX);
                int y = MathHelper.floor_double(boundingBox.minY) - 1;
                int z = MathHelper.floor_double(posZ);
                drag = worldObj.getBlock(x, y, z).slipperiness * 0.91F;
            }
            moveFlying(strafe, forward, 0.2F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
        }
        fallDistance = 0;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean onGround) {
        fallDistance = 0;
    }

    @Override
    public float getBrightness(float partialTick) {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partialTick) {
        return 0xF000F0;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.sunbird.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.sunbird.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.sunbird.hurt";
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return null;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public boolean getCanSpawnHere() {
        return rand.nextInt(6) == 0 && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.SUNBIRD_SPAWN_EGG);
    }

    public boolean isScorching() {
        return dataWatcher.getWatchableObjectByte(SCORCHING_WATCHER) != 0;
    }

    public void setScorching(boolean scorching) {
        dataWatcher.updateObject(SCORCHING_WATCHER, Byte.valueOf((byte) (scorching ? 1 : 0)));
    }

    public float getScorchProgress(float partialTick) {
        return (prevScorchProgress + (scorchProgress - prevScorchProgress) * partialTick) / SCORCH_CHARGE_TICKS;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if (beaconPos == null) return;
        nbt.setInteger("BeaconPosX", beaconPos.posX);
        nbt.setInteger("BeaconPosY", beaconPos.posY);
        nbt.setInteger("BeaconPosZ", beaconPos.posZ);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("BeaconPosX")) beaconPos = new ChunkCoordinates(
            nbt.getInteger("BeaconPosX"),
            nbt.getInteger("BeaconPosY"),
            nbt.getInteger("BeaconPosZ"));
        else beaconPos = null;
    }

    public boolean canBlockBeSeen(int x, int y, int z) {
        Vec3 target = Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D);
        MovingObjectPosition hit = worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ), target, false);
        return hit == null || hit.hitVec.squareDistanceTo(target) <= 1;
    }

    /**
     * Moves a newly created Sunbird out of terrain before its flight controller begins steering. Large Sunbirds can
     * otherwise be collision-clamped forever when an egg is used against a wall or on uneven ground.
     *
     * @return {@code true} when the current or recovered position is free of block collisions
     */
    public boolean resolveInitialBlockCollision() {
        if (worldObj.getCollidingBoundingBoxes(this, boundingBox)
            .isEmpty()) return true;
        double originalX = posX;
        double originalY = posY;
        double originalZ = posZ;
        for (int step = 1; step <= COLLISION_RECOVERY_STEPS; ++step) {
            double distance = step * COLLISION_RECOVERY_STEP;
            if (tryCollisionRecoveryPosition(originalX, originalY + distance, originalZ)) {
                finishCollisionRecovery(originalX, originalY, originalZ);
                return true;
            }
            for (double[] direction : COLLISION_RECOVERY_DIRECTIONS) {
                double x = originalX + direction[0] * distance;
                double z = originalZ + direction[1] * distance;
                if (tryCollisionRecoveryPosition(x, originalY, z)
                    || tryCollisionRecoveryPosition(x, originalY + distance, z)) {
                    finishCollisionRecovery(originalX, originalY, originalZ);
                    return true;
                }
            }
        }
        setPosition(originalX, originalY, originalZ);
        return false;
    }

    private boolean tryCollisionRecoveryPosition(double x, double y, double z) {
        if (y < 0 || y + height > worldObj.getActualHeight()) return false;
        setPosition(x, y, z);
        return worldObj.getCollidingBoundingBoxes(this, boundingBox)
            .isEmpty();
    }

    private void finishCollisionRecovery(double originalX, double originalY, double originalZ) {
        motionX = 0;
        motionY = 0;
        motionZ = 0;
        trace(
            "COLLISION_RECOVER",
            "from=(" + originalX + ',' + originalY + ',' + originalZ + ") to=(" + posX + ',' + posY + ',' + posZ + ')');
    }

    public boolean isTraceSunbird() {
        String name = getCustomNameTag();
        return name != null && name.startsWith("SunbirdTrace");
    }

    public boolean isHitTraceActive() {
        return MobRewind.isDebugMode() && hitTraceTicks > 0;
    }

    private void logHitTick() {
        EntityLivingBase target = getAttackTarget();
        MobRewind.LOG.info(
            "[SUNHIT17] TICK side={} id={} name={} tick={} pos=({},{},{}) prevPos=({},{},{}) lastPos=({},{},{}) motion=({},{},{}) yaw=(prev={},travel={},prevBody={},body={},prevHead={},head={}) pitch={}->{} birdPitch={}->{} hurt={}/{} resistant={} attackedYaw={} airborne={} velocityChanged={} ground={} collision=(all={},horizontal={},vertical={},boxes={}) bbox=({},{},{})-({},{},{}) interpolation=(steps={},target=({},{},{}),yaw={},pitch={}) move=(updating={},target=({},{},{})) attackTarget={}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            posX,
            posY,
            posZ,
            prevPosX,
            prevPosY,
            prevPosZ,
            lastTickPosX,
            lastTickPosY,
            lastTickPosZ,
            motionX,
            motionY,
            motionZ,
            prevRotationYaw,
            rotationYaw,
            prevRenderYawOffset,
            renderYawOffset,
            prevRotationYawHead,
            rotationYawHead,
            prevRotationPitch,
            rotationPitch,
            prevBirdPitch,
            birdPitch,
            hurtTime,
            maxHurtTime,
            hurtResistantTime,
            attackedAtYaw,
            isAirBorne,
            velocityChanged,
            onGround,
            isCollided,
            isCollidedHorizontally,
            isCollidedVertically,
            worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .size(),
            boundingBox.minX,
            boundingBox.minY,
            boundingBox.minZ,
            boundingBox.maxX,
            boundingBox.maxY,
            boundingBox.maxZ,
            newPosRotationIncrements,
            newPosX,
            newPosY,
            newPosZ,
            newRotationYaw,
            newRotationPitch,
            sunbirdMoveHelper.isUpdating(),
            sunbirdMoveHelper.getTargetX(),
            sunbirdMoveHelper.getTargetY(),
            sunbirdMoveHelper.getTargetZ(),
            target == null ? -1 : target.getEntityId());
    }

    private void logHitEvent(String event, DamageSource source, float amount, boolean accepted) {
        Entity attacker = source == null ? null : source.getEntity();
        MobRewind.LOG.info(
            "[SUNHIT17] {} side={} id={} name={} tick={} accepted={} source={} amount={} attacker=(id={},type={},pos=({},{},{})) pos=({},{},{}) motion=({},{},{}) yaw=(travel={},body={},head={}) hurt={}/{} resistant={} attackedYaw={} collision=(all={},horizontal={},vertical={},boxes={}) move=(updating={},target=({},{},{}))",
            event,
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            accepted,
            source == null ? "none" : source.damageType,
            amount,
            attacker == null ? -1 : attacker.getEntityId(),
            attacker == null ? "none"
                : attacker.getClass()
                    .getSimpleName(),
            attacker == null ? 0 : attacker.posX,
            attacker == null ? 0 : attacker.posY,
            attacker == null ? 0 : attacker.posZ,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            renderYawOffset,
            rotationYawHead,
            hurtTime,
            maxHurtTime,
            hurtResistantTime,
            attackedAtYaw,
            isCollided,
            isCollidedHorizontally,
            isCollidedVertically,
            worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .size(),
            sunbirdMoveHelper.isUpdating(),
            sunbirdMoveHelper.getTargetX(),
            sunbirdMoveHelper.getTargetY(),
            sunbirdMoveHelper.getTargetZ());
    }

    private void trace(String event, String detail) {
        if (isTraceSunbird() || isHitTraceActive()) MobRewind.LOG.info(
            "[SUNTRACE17] {} side={} id={} name={} tick={} {}",
            event,
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            detail);
    }

    void setBeaconSearchCooldownForQa(int ticks) {
        requireQaMode();
        beaconSearchCooldown = Math.max(0, ticks);
    }

    void setBeaconPosForQa(ChunkCoordinates pos) {
        requireQaMode();
        beaconPos = pos;
    }

    ChunkCoordinates getBeaconPosForQa() {
        requireQaMode();
        return beaconPos;
    }

    float getScorchProgressForQa() {
        requireQaMode();
        return scorchProgress;
    }

    int getFullScorchTimeForQa() {
        requireQaMode();
        return fullScorchTime;
    }

    void setFlightTargetForQa(double x, double y, double z, double speed) {
        requireQaMode();
        sunbirdMoveHelper.setMoveTo(x, y, z, speed);
    }

    void enableMoveOverrideForQa(double x, double y, double z, double speed) {
        requireQaMode();
        qaMoveOverride = true;
        sunbirdMoveHelper.setMoveTo(x, y, z, speed);
    }

    void disableMoveOverrideForQa() {
        requireQaMode();
        qaMoveOverride = false;
    }

    void stopFlightForQa() {
        requireQaMode();
        sunbirdMoveHelper.stop();
    }

    double[] getFlightTargetForQa() {
        requireQaMode();
        return new double[] { sunbirdMoveHelper.getTargetX(), sunbirdMoveHelper.getTargetY(),
            sunbirdMoveHelper.getTargetZ() };
    }

    boolean isFlightUpdatingForQa() {
        requireQaMode();
        return sunbirdMoveHelper.isUpdating();
    }

    boolean blessPlayerForQa(EntityPlayer player) {
        requireQaMode();
        return tryBlessPlayer(player);
    }

    int getScorchPulseCountForQa() {
        requireQaMode();
        return qaScorchPulseCount;
    }

    void applyFallForQa(float distance) {
        requireQaMode();
        fall(distance);
    }

    String[] getSoundContractForQa() {
        requireQaMode();
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    private static void requireQaMode() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Sunbird QA hooks require debug mode");
    }

    static int highFlightTargetY(int groundY, int worldHeight, int randomOffset) {
        int maximum = Math.max(1, worldHeight - 3);
        int minimum = Math.min(230, maximum);
        int range = Math.max(1, Math.min(40, maximum - minimum + 1));
        int target = minimum + Math.floorMod(randomOffset, range);
        return Math.min(maximum, Math.max(groundY, target));
    }

    private boolean isModernGoalTick() {
        return (ticksExisted & 1) != 0;
    }

    private final class RandomFlyGoal extends EntityAIBase {

        private ChunkCoordinates target;

        RandomFlyGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (qaMoveOverride) return false;
            if (sunbirdMoveHelper.isUpdating() && target != null) return false;
            target = beaconPos == null ? getBlockInViewSunbird() : getBlockInViewBeacon(beaconPos);
            if (target != null) setMoveTarget(target);
            trace("FLY_ACQUIRE", "target=" + target + " beacon=" + beaconPos);
            return true;
        }

        @Override
        public boolean continueExecuting() {
            if (qaMoveOverride) return false;
            if (!isModernGoalTick()) return true;
            return target != null && distanceSqToCenter(target) > 2.4D
                && sunbirdMoveHelper.isUpdating()
                && !isCollidedHorizontally;
        }

        @Override
        public void startExecuting() {
            trace("FLY_START", "target=" + target + " beacon=" + beaconPos);
        }

        @Override
        public void resetTask() {
            trace(
                "FLY_STOP",
                "target=" + target
                    + " distance="
                    + (target == null ? "null" : distanceSqToCenter(target))
                    + " moving="
                    + sunbirdMoveHelper.isUpdating()
                    + " hcol="
                    + isCollidedHorizontally);
            target = null;
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            if (target == null) target = beaconPos == null ? getBlockInViewSunbird() : getBlockInViewBeacon(beaconPos);
            if (beaconPos != null && rand.nextInt(100) == 0) {
                orbitClockwise = rand.nextBoolean();
                trace("ORBIT_DIRECTION", "clockwise=" + orbitClockwise);
            }
            if (target == null) return;
            setMoveTarget(target);
            trace("FLY_TICK", "target=" + target + " distance=" + distanceSqToCenter(target) + " beacon=" + beaconPos);
            if (distanceSqToCenter(target) < 2.5D) target = null;
        }

        private void setMoveTarget(ChunkCoordinates pos) {
            sunbirdMoveHelper
                .setMoveTo(pos.posX + 0.5D, pos.posY + 0.5D, pos.posZ + 0.5D, beaconPos == null ? 1 : 0.8D);
        }

        private ChunkCoordinates getBlockInViewBeacon(ChunkCoordinates orbit) {
            float angle = DEG_TO_RAD * 9 * (orbitClockwise ? -ticksExisted : ticksExisted);
            int x = MathHelper.floor_double(orbit.posX + 5 * MathHelper.sin(angle));
            int y = orbit.posY + rand.nextInt(2) + 2;
            int z = MathHelper.floor_double(orbit.posZ + 5 * MathHelper.cos(angle));
            return worldObj.isAirBlock(x, y, z) ? new ChunkCoordinates(x, y, z) : null;
        }

        private ChunkCoordinates getBlockInViewSunbird() {
            float radius = 0.75F * (0.7F * 6) * -3 - rand.nextInt(24);
            float direction = rand.nextBoolean() ? 1 : -1;
            float angle = DEG_TO_RAD * renderYawOffset + 3.15F + rand.nextFloat() * direction;
            int x = MathHelper.floor_double(posX + radius * MathHelper.sin((float) Math.PI + angle));
            int z = MathHelper.floor_double(posZ + radius * MathHelper.cos(angle));
            int groundY = worldObj.getHeightValue(x, z);
            int distanceFromGround = (int) posY - groundY;
            int targetY = distanceFromGround > 16
                ? highFlightTargetY(groundY, worldObj.getActualHeight(), rand.nextInt(40))
                : Math.min(worldObj.getActualHeight() - 3, (int) posY + rand.nextInt(16) + 1);
            if (!canBlockBeSeen(x, targetY, z) || getDistanceSq(x + 0.5D, targetY + 0.5D, z + 0.5D) <= 6) return null;
            return new ChunkCoordinates(x, targetY, z);
        }

        private double distanceSqToCenter(ChunkCoordinates pos) {
            return getDistanceSq(pos.posX + 0.5D, pos.posY + 0.5D, pos.posZ + 0.5D);
        }
    }
}
