/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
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

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.item.ModItems;

/** Alex's Mobs' sunbird, on Behavioral. */
public final class EntitySunbird extends EntityAnimal {

    /** It flies by its move control alone. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    public static final Behavior<EntitySunbird> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySunbird>goalSelector()
                    .add(0, "qaSent", SentGoal::new)
                    .add(3, "randomFly", RandomFlyGoal::new)
                    .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 32.0F))
                    .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        // Its MoveHelperController: FlightMoveController's push, facing its target if it has one.
        .motor(FlightMotor.of(FlightMotor.Profile.thrust(1.0F)))
        .build();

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
    /** Where its goals last sent it, and whether they still are, for traces and QA. */
    private double flightX, flightY, flightZ;
    private boolean flightUpdating;
    private boolean qaStop;
    private double qaX, qaY, qaZ, qaSpeed;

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
            flightUpdating,
            flightX,
            flightY,
            flightZ,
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
            flightUpdating,
            flightX,
            flightY,
            flightZ,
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
            flightUpdating,
            flightX,
            flightY,
            flightZ);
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
        enableMoveOverrideForQa(x, y, z, speed);
    }

    /** For QA: its goals give way to flying to this point until {@link #disableMoveOverrideForQa}. */
    void enableMoveOverrideForQa(double x, double y, double z, double speed) {
        requireQaMode();
        qaMoveOverride = true;
        qaX = x;
        qaY = y;
        qaZ = z;
        qaSpeed = speed;
    }

    void disableMoveOverrideForQa() {
        requireQaMode();
        qaMoveOverride = false;
    }

    void stopFlightForQa() {
        requireQaMode();
        qaStop = true;
    }

    double[] getFlightTargetForQa() {
        requireQaMode();
        return new double[] { flightX, flightY, flightZ };
    }

    boolean isFlightUpdatingForQa() {
        requireQaMode();
        return flightUpdating;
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

    /** Notes where its goals send it, for traces and QA. */
    private void noteFlight(double x, double y, double z) {
        flightX = x;
        flightY = y;
        flightZ = z;
        flightUpdating = true;
    }

    /**
     * Its {@code RandomFlyGoal}: whenever it has nowhere to go it picks a spot ahead, 9 to 33 blocks off, climbing by
     * up
     * to 16 blocks at a time until it is over 16 up and then to between 230 and 269 (below the world's top here), and
     * flies there; near a beacon it circles 5 blocks out, 2 or 3 above it, at four fifths the speed.
     */
    private static final class RandomFlyGoal extends ModernGoal<EntitySunbird> {

        private ChunkCoordinates target;

        RandomFlyGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.qaMoveOverride || moveControl().hasWanted() && target != null) return false;
            target = pick();
            if (target != null) want();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            mob.flightUpdating = moveControl().hasWanted();
            return !mob.qaMoveOverride && target != null
                && distanceSq(target) > 2.4D
                && moveControl().hasWanted()
                && !mob.isCollidedHorizontally;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public void tick() {
            if (mob.qaStop) {
                mob.qaStop = false;
                moveControl().stop();
            }
            if (target == null) target = pick();
            if (mob.beaconPos != null && random().nextInt(100) == 0) mob.orbitClockwise = random().nextBoolean();
            if (target == null) return;
            want();
            if (distanceSq(target) < 2.5D) target = null;
        }

        private void want() {
            double x = target.posX + 0.5D, y = target.posY + 0.5D, z = target.posZ + 0.5D;
            moveControl().setWantedPosition(x, y, z, mob.beaconPos == null ? 1.0D : 0.8D);
            mob.noteFlight(x, y, z);
        }

        private double distanceSq(ChunkCoordinates pos) {
            return mob.getDistanceSq(pos.posX + 0.5D, pos.posY + 0.5D, pos.posZ + 0.5D);
        }

        private ChunkCoordinates pick() {
            return mob.beaconPos == null ? inView() : aroundBeacon(mob.beaconPos);
        }

        private ChunkCoordinates aroundBeacon(ChunkCoordinates orbit) {
            float angle = DEG_TO_RAD * 9 * (mob.orbitClockwise ? -mob.ticksExisted : mob.ticksExisted);
            int x = MathHelper.floor_double(orbit.posX + 5 * MathHelper.sin(angle));
            int y = orbit.posY + random().nextInt(2) + 2;
            int z = MathHelper.floor_double(orbit.posZ + 5 * MathHelper.cos(angle));
            return mob.worldObj.isAirBlock(x, y, z) ? new ChunkCoordinates(x, y, z) : null;
        }

        private ChunkCoordinates inView() {
            float radius = -9.45F - random().nextInt(24);
            float direction = random().nextBoolean() ? 1 : -1;
            float angle = DEG_TO_RAD * mob.renderYawOffset + 3.15F + random().nextFloat() * direction;
            int x = MathHelper.floor_double(mob.posX + radius * MathHelper.sin((float) Math.PI + angle));
            int z = MathHelper.floor_double(mob.posZ + radius * MathHelper.cos(angle));
            int groundY = mob.worldObj.getHeightValue(x, z);
            int distanceFromGround = (int) mob.posY - groundY;
            int targetY = distanceFromGround > 16
                ? highFlightTargetY(groundY, mob.worldObj.getActualHeight(), random().nextInt(40))
                : Math.min(mob.worldObj.getActualHeight() - 3, (int) mob.posY + random().nextInt(16) + 1);
            if (!mob.canBlockBeSeen(x, targetY, z) || mob.getDistanceSq(x + 0.5D, targetY + 0.5D, z + 0.5D) <= 6)
                return null;
            return new ChunkCoordinates(x, targetY, z);
        }
    }

    /** For QA: flies to where it is sent while QA overrides its goals. */
    private static final class SentGoal extends ModernGoal<EntitySunbird> {

        SentGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.qaMoveOverride;
        }

        @Override
        public void tick() {
            if (mob.qaStop) {
                mob.qaStop = false;
                moveControl().stop();
                mob.flightUpdating = false;
                return;
            }
            moveControl().setWantedPosition(mob.qaX, mob.qaY, mob.qaZ, mob.qaSpeed);
            mob.noteFlight(mob.qaX, mob.qaY, mob.qaZ);
        }
    }
}
