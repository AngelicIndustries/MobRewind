/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdFoodRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdPollinationRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.common.block.BlockHummingbirdFeeder;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.block.TileEntityHummingbirdFeeder;
import org.fentanylsolutions.mobrewind.common.entity.ai.HummingbirdMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Faithful 1.7.10 adaptation of Alex's Mobs' Hummingbird. */
public final class EntityHummingbird extends EntityAnimal implements IModernBabyGrowthAnimal {

    private static final int VARIANT_WATCHER = 20;
    private static final int CROPS_WATCHER = 21;
    private static final int FEEDER_X_WATCHER = 22;
    private static final int FEEDER_Y_WATCHER = 23;
    private static final int FEEDER_Z_WATCHER = 24;
    private static final int FLYING_WATCHER = 25;
    private static final int NO_FEEDER = Integer.MIN_VALUE;
    private final HummingbirdMoveHelper hummingbirdMoveHelper;

    public float flyProgress;
    public float prevFlyProgress;
    public float movingProgress;
    public float prevMovingProgress;
    public float sipProgress;
    public float prevSipProgress;
    public int hummingStill;
    private int pollinateCooldown;
    private int sipCooldown;
    private int loopSoundTick;
    private boolean sippy;

    public EntityHummingbird(World world) {
        super(world);
        setSize(0.45F, 0.45F);
        hummingbirdMoveHelper = new HummingbirdMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(hummingbirdMoveHelper);
        // Modern Mob staggers ordinary goals every other tick. Legacy EntityAITasks scans every third tick and
        // ticks active goals every tick, so use the modern scan cadence and let each ordinary goal skip the
        // intervening legacy update below. FloatGoal remains an every-tick goal, matching the source override.
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(CROPS_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(FEEDER_X_WATCHER, Integer.valueOf(NO_FEEDER));
        dataWatcher.addObject(FEEDER_Y_WATCHER, Integer.valueOf(NO_FEEDER));
        dataWatcher.addObject(FEEDER_Z_WATCHER, Integer.valueOf(NO_FEEDER));
        dataWatcher.addObject(FLYING_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.45D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(0);
    }

    private void configureTasks() {
        tasks.addTask(1, new MateGoal());
        tasks.addTask(2, new TemptGoal());
        tasks.addTask(3, new FollowParentGoal());
        tasks.addTask(4, new FeederGoal());
        tasks.addTask(4, new PollinateGoal());
        tasks.addTask(5, new WanderGoal());
        tasks.addTask(6, new FloatGoal());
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
        super.onLivingUpdate();
        if (!onGround && motionY < 0) motionY *= 0.4D;
        setFlying(true);
        if (isFlying() && flyProgress < 5) ++flyProgress;
        if (!isFlying() && flyProgress > 0) --flyProgress;
        if (sippy && sipProgress < 5) ++sipProgress;
        if (!sippy && sipProgress > 0) --sipProgress;
        if (sippy && sipProgress == 5) sippy = false;
        boolean moving = motionX * motionX + motionZ * motionZ >= 1.0E-3D;
        if (moving && movingProgress < 5) ++movingProgress;
        if (!moving && movingProgress > 0) --movingProgress;
        if (motionX * motionX + motionY * motionY + motionZ * motionZ < 1.0E-7D) ++hummingStill;
        else hummingStill = 0;
        if (pollinateCooldown > 0) --pollinateCooldown;
        if (sipCooldown > 0) --sipCooldown;
        if (!worldObj.isRemote && loopSoundTick == 0)
            playSound("mobrewind:entity.hummingbird.loop", getSoundVolume() * 0.33F, getSoundPitch());
        if (++loopSoundTick > 27) loopSoundTick = 0;
        prevFlyProgress = flyProgress;
        prevMovingProgress = movingProgress;
        prevSipProgress = sipProgress;
        if (isFeederTraceBird() && ticksExisted <= 240) MobRewind.LOG.info(
            "[HBTRACE17] TICK side={} tick={} pos=({},{},{}) motion=({},{},{}) ground={} hcol={} vcol={} updating={} target=({},{},{}) feeder={} sippy={} sipProgress={} movingProgress={} sipCooldown={}",
            worldObj.isRemote ? "client" : "server",
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            onGround,
            isCollidedHorizontally,
            isCollidedVertically,
            hummingbirdMoveHelper.isUpdating(),
            hummingbirdMoveHelper.getTargetX(),
            hummingbirdMoveHelper.getTargetY(),
            hummingbirdMoveHelper.getTargetZ(),
            getFeederPos(),
            sippy,
            sipProgress,
            movingProgress,
            sipCooldown);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInWater() || handleLavaMovement()) {
            super.moveEntityWithHeading(strafe, forward);
            fallDistance = 0;
            return;
        }
        moveEntity(motionX, motionY, motionZ);
        double horizontalDrag = onGround ? 0.6D : 0.91D;
        motionX *= horizontalDrag;
        motionY *= 0.91D;
        motionZ *= horizontalDrag;
        fallDistance = 0;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean onGround) {
        fallDistance = 0;
    }

    @Override
    public int getTalkInterval() {
        return 60;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.hummingbird.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.hummingbird.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.hummingbird.hurt";
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return HummingbirdFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityHummingbird createChild(EntityAgeable mate) {
        return new EntityHummingbird(worldObj);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.HUMMINGBIRD_SPAWN_EGG);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(3));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 7;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        return worldObj.blockExists(x, y, z) && worldObj.blockExists(x, y - 1, z)
            && (worldObj.isAirBlock(x, y - 1, z) || HummingbirdSpawnHabitatRegistry.isHabitat(worldObj, x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLYING_WATCHER) != 0;
    }

    public void setFlying(boolean flying) {
        dataWatcher.updateObject(FLYING_WATCHER, Byte.valueOf((byte) (flying ? 1 : 0)));
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT_WATCHER);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT_WATCHER, Integer.valueOf(Math.max(0, Math.min(2, variant))));
    }

    public int getCropsPollinated() {
        return dataWatcher.getWatchableObjectInt(CROPS_WATCHER);
    }

    public void setCropsPollinated(int crops) {
        dataWatcher.updateObject(CROPS_WATCHER, Integer.valueOf(Math.max(0, crops)));
    }

    public ChunkCoordinates getFeederPos() {
        int x = dataWatcher.getWatchableObjectInt(FEEDER_X_WATCHER);
        if (x == NO_FEEDER) return null;
        return new ChunkCoordinates(
            x,
            dataWatcher.getWatchableObjectInt(FEEDER_Y_WATCHER),
            dataWatcher.getWatchableObjectInt(FEEDER_Z_WATCHER));
    }

    public void setFeederPos(ChunkCoordinates pos) {
        int x = pos == null ? NO_FEEDER : pos.posX;
        int y = pos == null ? NO_FEEDER : pos.posY;
        int z = pos == null ? NO_FEEDER : pos.posZ;
        dataWatcher.updateObject(FEEDER_X_WATCHER, Integer.valueOf(x));
        dataWatcher.updateObject(FEEDER_Y_WATCHER, Integer.valueOf(y));
        dataWatcher.updateObject(FEEDER_Z_WATCHER, Integer.valueOf(z));
    }

    public int getPollinateCooldown() {
        return pollinateCooldown;
    }

    public int getSipCooldown() {
        return sipCooldown;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("Variant", getVariant());
        nbt.setInteger("CropsPollinated", getCropsPollinated());
        nbt.setInteger("PollinateCooldown", pollinateCooldown);
        ChunkCoordinates feeder = getFeederPos();
        if (feeder != null) {
            nbt.setInteger("HLPX", feeder.posX);
            nbt.setInteger("HLPY", feeder.posY);
            nbt.setInteger("HLPZ", feeder.posZ);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setVariant(nbt.getInteger("Variant"));
        setCropsPollinated(nbt.getInteger("CropsPollinated"));
        pollinateCooldown = nbt.getInteger("PollinateCooldown");
        if (nbt.hasKey("HLPX"))
            setFeederPos(new ChunkCoordinates(nbt.getInteger("HLPX"), nbt.getInteger("HLPY"), nbt.getInteger("HLPZ")));
        else setFeederPos(null);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id != 68) {
            super.handleHealthUpdate(id);
            return;
        }
        ChunkCoordinates feeder = getFeederPos();
        if (feeder == null) return;
        boolean particle = spawnNectarParticle();
        sippy = true;
        if (isFeederTraceBird()) MobRewind.LOG.info(
            "[HBTRACE17] EVENT68 tick={} feeder={} particle={} sipProgress={} sippy={}",
            ticksExisted,
            feeder,
            particle,
            sipProgress,
            sippy);
    }

    @SideOnly(Side.CLIENT)
    private boolean spawnNectarParticle() {
        ChunkCoordinates feeder = getFeederPos();
        if (feeder == null || rand.nextFloat() >= 0.2F) return false;
        double motionX = rand.nextGaussian() * 0.02D;
        double motionY = rand.nextGaussian() * 0.02D;
        double motionZ = rand.nextGaussian() * 0.02D;
        MobRewind.proxy.spawnHummingbirdNectarParticle(
            feeder.posX + 0.2D + rand.nextFloat() * 0.6D,
            feeder.posY + 0.1D,
            feeder.posZ + 0.2D + rand.nextFloat() * 0.6D,
            motionX,
            motionY,
            motionZ);
        return true;
    }

    public boolean canBlockBeSeen(int x, int y, int z) {
        Vec3 end = Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D);
        MovingObjectPosition hit = worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ), end, false);
        return hit == null || hit.hitVec.squareDistanceTo(end) <= 1;
    }

    private void setFlightTarget(double x, double y, double z, double speed) {
        hummingbirdMoveHelper.setMoveTo(x, y, z, speed);
    }

    String[] getSoundContractForQa() {
        requireQaMode();
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    void applyFallForQa(float distance) {
        requireQaMode();
        fall(distance);
    }

    void setFlightTargetForQa(double x, double y, double z, double speed) {
        requireQaMode();
        setFlightTarget(x, y, z, speed);
    }

    void setPollinateCooldownForQa(int ticks) {
        requireQaMode();
        pollinateCooldown = Math.max(0, ticks);
    }

    void setSipCooldownForQa(int ticks) {
        requireQaMode();
        sipCooldown = Math.max(0, ticks);
    }

    private static void requireQaMode() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Hummingbird QA hooks require debug mode");
    }

    private boolean isModernGoalTick() {
        return (ticksExisted & 1) != 0;
    }

    private final class MateGoal extends EntityAIBase {

        private EntityHummingbird mate;
        private int delay;

        MateGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInLove()) return false;
            double best = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityHummingbird> birds = worldObj
                .getEntitiesWithinAABB(EntityHummingbird.class, boundingBox.expand(8, 8, 8));
            for (EntityHummingbird candidate : birds) {
                double distance = getDistanceSqToEntity(candidate);
                if (canMateWith(candidate) && distance < best) {
                    mate = candidate;
                    best = distance;
                }
            }
            return mate != null;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return mate != null && mate.isEntityAlive() && mate.isInLove() && delay < 60;
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            getLookHelper().setLookPositionWithEntity(mate, 20, 20);
            setFlightTarget(mate.posX, mate.posY, mate.posZ, 1);
            if (++delay >= 30 && getDistanceSqToEntity(mate) < 9) breed();
        }

        @Override
        public void resetTask() {
            mate = null;
            delay = 0;
        }

        private void breed() {
            EntityHummingbird child = createChild(mate);
            EntityPlayer breeder = func_146083_cb();
            if (breeder == null) breeder = mate.func_146083_cb();
            if (breeder != null) breeder.triggerAchievement(StatList.field_151186_x);
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            child.setGrowingAge(-24000);
            child.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
            worldObj.spawnEntityInWorld(child);
            for (int i = 0; i < 7; ++i) {
                worldObj.spawnParticle(
                    "heart",
                    posX + rand.nextFloat() * width * 2 - width,
                    posY + 0.5D + rand.nextFloat() * height,
                    posZ + rand.nextFloat() * width * 2 - width,
                    rand.nextGaussian() * 0.02D,
                    rand.nextGaussian() * 0.02D,
                    rand.nextGaussian() * 0.02D);
            }
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, rand.nextInt(7) + 1));
        }
    }

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;
        private int reacquireDelay;

        TemptGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (reacquireDelay > 0) {
                --reacquireDelay;
                return false;
            }
            player = worldObj.getClosestPlayerToEntity(EntityHummingbird.this, 10);
            return player != null && HummingbirdFoodRegistry.isBreedingFood(player.getCurrentEquippedItem());
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) < 144
                && HummingbirdFoodRegistry.isBreedingFood(player.getCurrentEquippedItem());
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            getLookHelper().setLookPositionWithEntity(player, 20, 20);
            if (getDistanceSqToEntity(player) > 6.25D)
                setFlightTarget(player.posX, player.boundingBox.minY + player.height * 0.5D, player.posZ, 1);
            else hummingbirdMoveHelper.stop();
        }

        @Override
        public void resetTask() {
            player = null;
            hummingbirdMoveHelper.stop();
            reacquireDelay = 50;
        }
    }

    private final class FollowParentGoal extends EntityAIBase {

        private EntityHummingbird parent;
        private int delay;

        FollowParentGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isChild()) return false;
            double best = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityHummingbird> birds = worldObj
                .getEntitiesWithinAABB(EntityHummingbird.class, boundingBox.expand(8, 4, 8));
            for (EntityHummingbird candidate : birds) {
                if (candidate.isChild()) continue;
                double distance = getDistanceSqToEntity(candidate);
                if (distance < best) {
                    best = distance;
                    parent = candidate;
                }
            }
            return parent != null && best >= 9;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            double distance = parent == null ? Double.MAX_VALUE : getDistanceSqToEntity(parent);
            return isChild() && parent != null && parent.isEntityAlive() && distance >= 9 && distance <= 256;
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            if (--delay <= 0) {
                delay = 5;
                setFlightTarget(parent.posX, parent.posY, parent.posZ, 1);
            }
        }

        @Override
        public void resetTask() {
            parent = null;
        }
    }

    private final class FeederGoal extends EntityAIBase {

        private int runCooldown;
        private int idleAtFlowerTime;
        private int qaSearchCount;
        private ChunkCoordinates localFeeder;

        FeederGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (sipCooldown > 0) return false;
            if (runCooldown > 0) {
                --runCooldown;
                return false;
            }
            ChunkCoordinates remembered = getFeederPos();
            if (isValidFeeder(remembered)) {
                localFeeder = remembered;
                traceGoal("START_REMEMBERED", -1, -1);
                return true;
            }
            localFeeder = findClosestFeeder();
            if (localFeeder != null) {
                traceGoal("START_DISCOVERED", -1, -1);
                return true;
            }
            resetRunCooldown();
            return false;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return localFeeder != null && isValidFeeder(localFeeder) && sipCooldown == 0;
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            if (!isValidFeeder(localFeeder)) return;
            if (posY > localFeeder.posY && !onGround)
                setFlightTarget(localFeeder.posX + 0.5D, localFeeder.posY + 0.1D, localFeeder.posZ + 0.5D, 1);
            else setFlightTarget(
                localFeeder.posX + rand.nextInt(4) - 2,
                posY + 1,
                localFeeder.posZ + rand.nextInt(4) - 2,
                1);
            double dx = localFeeder.posX + 0.5D - posX;
            double dy = localFeeder.posY + 0.1D - posY;
            double dz = localFeeder.posZ + 0.5D - posZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            traceGoal("TICK", idleAtFlowerTime, distance);
            if (distance < 2.5D && posY > localFeeder.posY) {
                getLookHelper()
                    .setLookPosition(localFeeder.posX + 0.5D, localFeeder.posY + 0.1D, localFeeder.posZ + 0.5D, 20, 20);
                ++idleAtFlowerTime;
                setFeederPos(localFeeder);
                worldObj.setEntityState(EntityHummingbird.this, (byte) 68);
                traceGoal("SIP", idleAtFlowerTime, distance);
                if (idleAtFlowerTime > 55) finishSip(distance);
            }
        }

        @Override
        public void resetTask() {
            localFeeder = null;
            idleAtFlowerTime = 0;
        }

        private void finishSip(double distance) {
            int metadata = worldObj.getBlockMetadata(localFeeder.posX, localFeeder.posY, localFeeder.posZ);
            boolean drainFeeder = isFeederTraceBird() || shouldDrainFeeder(getCropsPollinated(), rand.nextInt(25));
            if (drainFeeder) {
                worldObj.setBlockMetadataWithNotify(
                    localFeeder.posX,
                    localFeeder.posY,
                    localFeeder.posZ,
                    BlockHummingbirdFeeder.metadata(0, BlockHummingbirdFeeder.isHanging(metadata)),
                    3);
                if (isFeederTraceBird()) MobRewind.LOG.info(
                    "[HBTRACE17] FEEDER_DRAIN tick={} feeder={} previousContents={}",
                    ticksExisted,
                    localFeeder,
                    BlockHummingbirdFeeder.getContents(metadata));
            }
            setCropsPollinated(getCropsPollinated() + 1);
            sipCooldown = 120 + rand.nextInt(1200);
            pollinateCooldown = Math.max(0, pollinateCooldown / 3);
            resetRunCooldown();
            traceGoal("FINISH", idleAtFlowerTime, distance);
            resetTask();
        }

        private void resetRunCooldown() {
            runCooldown = 400 + rand.nextInt(600);
        }

        private ChunkCoordinates findClosestFeeder() {
            ChunkCoordinates closest = null;
            double best = Double.MAX_VALUE;
            int validFeeders = 0;
            List<ChunkCoordinates> feeders = TileEntityHummingbirdFeeder.getLoadedFeeders(worldObj);
            for (ChunkCoordinates candidate : feeders) {
                double dx = candidate.posX + 0.5D - posX;
                double dy = candidate.posY + 0.5D - posY;
                double dz = candidate.posZ + 0.5D - posZ;
                double distance = dx * dx + dy * dy + dz * dz;
                if (distance <= 64 * 64 && distance < best) {
                    if (isValidFeeder(candidate)) {
                        ++validFeeders;
                        closest = candidate;
                        best = distance;
                    }
                }
            }
            if (isQaDebugBird() && qaSearchCount++ < 4) MobRewind.LOG.info(
                "[HummingbirdQA] feeder scan bird={} registered={} valid={} nearest={} position=({},{},{})",
                getEntityId(),
                feeders.size(),
                validFeeders,
                closest == null ? "none" : closest.posX + "," + closest.posY + "," + closest.posZ,
                posX,
                posY,
                posZ);
            return closest;
        }

        private boolean isQaDebugBird() {
            return MobRewind.isDebugMode() && "HummingbirdQa".equals(getCustomNameTag());
        }

        private boolean isValidFeeder(ChunkCoordinates pos) {
            return pos != null && worldObj.blockExists(pos.posX, pos.posY, pos.posZ)
                && worldObj.getBlock(pos.posX, pos.posY, pos.posZ) == ModBlocks.HUMMINGBIRD_FEEDER
                && BlockHummingbirdFeeder.getContents(worldObj.getBlockMetadata(pos.posX, pos.posY, pos.posZ)) == 3;
        }

        private void traceGoal(String event, int idle, double distance) {
            if (!isFeederTraceBird()) return;
            MobRewind.LOG.info(
                "[HBTRACE17] GOAL event={} tick={} idle={} distance={} pos=({},{},{}) motion=({},{},{}) ground={} hcol={} vcol={} target=({},{},{}) feeder={}",
                event,
                ticksExisted,
                idle,
                distance,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                onGround,
                isCollidedHorizontally,
                isCollidedVertically,
                hummingbirdMoveHelper.getTargetX(),
                hummingbirdMoveHelper.getTargetY(),
                hummingbirdMoveHelper.getTargetZ(),
                localFeeder);
        }
    }

    private boolean isFeederTraceBird() {
        return "FeederTrace".equals(getCustomNameTag());
    }

    static boolean shouldDrainFeeder(int cropsPollinated, int randomRoll) {
        return cropsPollinated > 2 && randomRoll == 0;
    }

    private final class PollinateGoal extends EntityAIBase {

        private int targetX;
        private int targetY;
        private int targetZ;
        private int idleAtFlowerTime;
        private int searchCooldown;

        PollinateGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (isChild() || pollinateCooldown != 0) return false;
            if (searchCooldown > 0) {
                --searchCooldown;
                return false;
            }
            // MoveToBlockGoal applies Goal.reducedTickDelay to its 200-399 tick search delay.
            searchCooldown = (201 + rand.nextInt(200)) / 2;
            return findTarget();
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !isChild() && pollinateCooldown == 0
                && HummingbirdPollinationRegistry.isTarget(worldObj, targetX, targetY, targetZ);
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            double dx = targetX + 0.5D - posX;
            double dz = targetZ + 0.5D - posZ;
            boolean reached = dx * dx + dz * dz < 9 && Math.abs(posY - targetY) <= 2;
            if (!reached) {
                double dy = targetY - posY;
                double distanceSquared = dx * dx + dy * dy + dz * dz;
                setFlightTarget(targetX + 0.5D, targetY, targetZ + 0.5D, distanceSquared >= 3 ? 0.3D : 1);
                return;
            }
            getLookHelper().setLookPosition(targetX + 0.5D, targetY, targetZ + 0.5D, 20, 20);
            if (idleAtFlowerTime++ >= 20) pollinate();
        }

        @Override
        public void resetTask() {
            idleAtFlowerTime = 0;
        }

        private boolean findTarget() {
            int centerX = MathHelper.floor_double(posX);
            int centerY = MathHelper.floor_double(posY);
            int centerZ = MathHelper.floor_double(posZ);
            for (int radius = 0; radius <= 32; ++radius) {
                for (int vertical = 0; vertical <= 8; ++vertical) {
                    if (checkLayer(centerX, centerY + vertical, centerZ, radius)) return true;
                    if (vertical > 0 && checkLayer(centerX, centerY - vertical, centerZ, radius)) return true;
                }
            }
            return false;
        }

        private boolean checkLayer(int centerX, int y, int centerZ, int radius) {
            if (y < 1 || y > 254) return false;
            if (radius == 0) return chooseTarget(centerX, y, centerZ);
            for (int offset = -radius; offset <= radius; ++offset) {
                if (chooseTarget(centerX + offset, y, centerZ - radius)
                    || chooseTarget(centerX + offset, y, centerZ + radius)
                    || chooseTarget(centerX - radius, y, centerZ + offset)
                    || chooseTarget(centerX + radius, y, centerZ + offset)) return true;
            }
            return false;
        }

        private boolean chooseTarget(int x, int y, int z) {
            if (!worldObj.blockExists(x, y, z) || !HummingbirdPollinationRegistry.isTarget(worldObj, x, y, z)
                || !canBlockBeSeen(x, y, z)) return false;
            targetX = x;
            targetY = y;
            targetZ = z;
            return true;
        }

        private void pollinate() {
            worldObj.playAuxSFX(2005, targetX, targetY, targetZ, 0);
            int count = getCropsPollinated() + 1;
            setCropsPollinated(count);
            pollinateCooldown = 200;
            if (count > 3) {
                Block block = worldObj.getBlock(targetX, targetY, targetZ);
                if (block instanceof BlockCrops && worldObj.getBlockMetadata(targetX, targetY, targetZ) < 7)
                    ((BlockCrops) block).func_149863_m(worldObj, targetX, targetY, targetZ);
                setCropsPollinated(0);
            }
        }
    }

    private final class WanderGoal extends EntityAIBase {

        private double targetX;
        private double targetY;
        private double targetZ;

        WanderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return hummingStill > 10 && rand.nextInt(15) == 0 && !hummingbirdMoveHelper.isUpdating() && chooseTarget();
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            double dx = targetX - posX;
            double dy = targetY - posY;
            double dz = targetZ - posZ;
            return dx * dx + dy * dy + dz * dz > 0.85D;
        }

        @Override
        public void startExecuting() {
            setFlightTarget(targetX, targetY, targetZ, 1);
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            setFlightTarget(targetX, targetY, targetZ, 1);
        }

        private boolean chooseTarget() {
            ChunkCoordinates feeder = getFeederPos();
            int originX = feeder == null ? MathHelper.floor_double(posX) : feeder.posX;
            int originY = feeder == null ? MathHelper.floor_double(posY) : feeder.posY;
            int originZ = feeder == null ? MathHelper.floor_double(posZ) : feeder.posZ;
            boolean found = false;
            for (int attempt = 0; attempt < 15; ++attempt) {
                int x = originX + rand.nextInt(16) - 8;
                int y = originY + 1;
                int z = originZ + rand.nextInt(16) - 8;
                while (y > 0 && worldObj.isAirBlock(x, y, z)) --y;
                y += 1 + rand.nextInt(3);
                if (y > 1 && y < 255
                    && worldObj.isAirBlock(x, y - 1, z)
                    && canBlockBeSeen(x, y, z)
                    && worldObj.isAirBlock(x, y, z)
                    && !worldObj.isAirBlock(x, y - 2, z)) {
                    targetX = x + 0.5D;
                    targetY = y + 0.5D;
                    targetZ = z + 0.5D;
                    found = true;
                }
            }
            return found;
        }
    }

    private final class FloatGoal extends EntityAIBase {

        @Override
        public boolean shouldExecute() {
            return isInWater() || handleLavaMovement();
        }

        @Override
        public boolean continueExecuting() {
            return !isModernGoalTick() || shouldExecute();
        }

        @Override
        public void updateTask() {
            if (rand.nextFloat() < 0.8F) motionY += 0.01D;
        }
    }
}
