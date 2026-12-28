/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.MoveToBlockGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdFoodRegistry;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdPollinationRegistry;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdSpawnHabitatRegistry;
import industries.angelic.mobrewind.common.block.BlockHummingbirdFeeder;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityHummingbirdFeeder;
import industries.angelic.mobrewind.common.item.ModItems;

/** Alex's Mobs' hummingbird, on Behavioral. */
public final class EntityHummingbird extends EntityAnimal implements IModernBabyGrowthAnimal {

    /** {@code FlyingPathNavigation}: paths through the air. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer());
    /** {@code FlightMoveController(this, 1.5F)}. */
    private static final FlightMotor.Profile FLIGHT = FlightMotor.Profile.thrust(1.5F);

    public static final Behavior<EntityHummingbird> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityHummingbird>goalSelector()
                    .add(1, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(2, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, HummingbirdFoodRegistry::isBreedingFood, false))
                    .add(3, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.0D))
                    .add(4, "useFeeder", FeederGoal::new)
                    .add(4, "pollinate", PollinateGoal::new)
                    .add(5, "wander", WanderGoal::new)
                    .add(6, "float", p -> new FloatGoal<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        .motor(FlightMotor.of(FLIGHT))
        .build();

    /** For QA: only flies where it is sent. */
    private static final Behavior<EntityHummingbird> MANUAL = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityHummingbird>goalSelector()
                    .add(0, "sent", SentGoal::new)
                    .build(),
                ModernGoals.controls()))
        .motor(FlightMotor.of(FLIGHT))
        .build();

    private static final int VARIANT_WATCHER = 20;
    private static final int CROPS_WATCHER = 21;
    private static final int FEEDER_X_WATCHER = 22;
    private static final int FEEDER_Y_WATCHER = 23;
    private static final int FEEDER_Z_WATCHER = 24;
    private static final int FLYING_WATCHER = 25;
    private static final int NO_FEEDER = Integer.MIN_VALUE;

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
    private Vec3 sentTo;

    public EntityHummingbird(World world) {
        super(world);
        setSize(0.45F, 0.45F);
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
        if (!worldObj.isRemote) setFlying(true);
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
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInWater() || handleLavaMovement()) {
            super.moveEntityWithHeading(strafe, forward);
            fallDistance = 0;
            return;
        }
        if (!AirTravel.canFly(this)) {
            motionY = Math.min(0, motionY);
            super.moveEntityWithHeading(strafe, forward);
        } else FlightMotor.travel(this);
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

    /** Its walk target value: anywhere in the air, for its random flights. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return worldObj.isAirBlock(x, y, z) ? 10.0F : 0.0F;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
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
        if (flying && !AirTravel.canFly(this)) flying = false;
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

    String[] getSoundContractForQa() {
        requireQaMode();
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    void applyFallForQa(float distance) {
        requireQaMode();
        fall(distance);
    }

    /** For QA: drops its own goals for one that only flies to this point. */
    void setFlightTargetForQa(double x, double y, double z, double speed) {
        requireQaMode();
        sentTo = Vec3.createVectorHelper(x, y, z);
        Hosts.drive(this, MANUAL);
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

    private boolean isFeederTraceBird() {
        return "FeederTrace".equals(getCustomNameTag());
    }

    static boolean shouldDrainFeeder(int cropsPollinated, int randomRoll) {
        return cropsPollinated > 2 && randomRoll == 0;
    }

    /**
     * Alex's Mobs' {@code AIUseFeeder}: unless it sipped lately, it goes to the feeder it remembers or the nearest
     * full one within 64 blocks, looking again every 400 to 999 of its ticks, hovers above it and sips; after 55 of
     * its ticks there it may empty it, and leaves it alone for 120 to 1319.
     */
    private static final class FeederGoal extends ModernGoal<EntityHummingbird> {

        private int runCooldown;
        private int idleAtFlowerTime;
        private ChunkCoordinates localFeeder;

        FeederGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (mob.sipCooldown > 0) return false;
            if (runCooldown > 0) {
                --runCooldown;
                return false;
            }
            ChunkCoordinates remembered = mob.getFeederPos();
            if (isValidFeeder(remembered)) {
                localFeeder = remembered;
                return true;
            }
            ChunkCoordinates closest = null;
            double best = Double.MAX_VALUE;
            for (ChunkCoordinates candidate : TileEntityHummingbirdFeeder.getLoadedFeeders(mob.worldObj)) {
                double distance = mob.getDistanceSq(candidate.posX, candidate.posY, candidate.posZ);
                if (distance <= 64 * 64 && distance < best && isValidFeeder(candidate)) {
                    closest = candidate;
                    best = distance;
                }
            }
            if (closest != null) {
                localFeeder = closest;
                return true;
            }
            runCooldown = 400 + random().nextInt(600);
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return localFeeder != null && isValidFeeder(localFeeder) && mob.sipCooldown == 0;
        }

        @Override
        public void stop() {
            localFeeder = null;
            idleAtFlowerTime = 0;
        }

        @Override
        public void tick() {
            if (localFeeder == null || !isValidFeeder(localFeeder)) return;
            if (mob.posY > localFeeder.posY && !mob.onGround) moveControl()
                .setWantedPosition(localFeeder.posX + 0.5D, localFeeder.posY + 0.1D, localFeeder.posZ + 0.5D, 1.0D);
            else moveControl().setWantedPosition(
                localFeeder.posX + random().nextInt(4) - 2,
                mob.posY + 1.0D,
                localFeeder.posZ + random().nextInt(4) - 2,
                1.0D);
            double distance = Math
                .sqrt(mob.getDistanceSq(localFeeder.posX + 0.5D, localFeeder.posY + 0.1D, localFeeder.posZ + 0.5D));
            if (distance < 2.5D && mob.posY > localFeeder.posY) {
                lookControl()
                    .setLookAt(localFeeder.posX + 0.5D, localFeeder.posY + 0.1D, localFeeder.posZ + 0.5D, 30, 30);
                ++idleAtFlowerTime;
                mob.setFeederPos(localFeeder);
                mob.worldObj.setEntityState(mob, (byte) 68);
                if (idleAtFlowerTime > 55) {
                    int metadata = mob.worldObj.getBlockMetadata(localFeeder.posX, localFeeder.posY, localFeeder.posZ);
                    if (mob.isFeederTraceBird() || shouldDrainFeeder(mob.getCropsPollinated(), random().nextInt(25)))
                        mob.worldObj.setBlockMetadataWithNotify(
                            localFeeder.posX,
                            localFeeder.posY,
                            localFeeder.posZ,
                            BlockHummingbirdFeeder.metadata(0, BlockHummingbirdFeeder.isHanging(metadata)),
                            3);
                    mob.setCropsPollinated(mob.getCropsPollinated() + 1);
                    mob.sipCooldown = 120 + random().nextInt(1200);
                    mob.pollinateCooldown = Math.max(0, mob.pollinateCooldown / 3);
                    runCooldown = 400 + random().nextInt(600);
                    stop();
                }
            }
        }

        private boolean isValidFeeder(ChunkCoordinates pos) {
            return pos != null && mob.worldObj.blockExists(pos.posX, pos.posY, pos.posZ)
                && mob.worldObj.getBlock(pos.posX, pos.posY, pos.posZ) == ModBlocks.HUMMINGBIRD_FEEDER
                && BlockHummingbirdFeeder.getContents(mob.worldObj.getBlockMetadata(pos.posX, pos.posY, pos.posZ)) == 3;
        }
    }

    /**
     * Alex's Mobs' {@code HummingbirdAIPollinate}: a grown bird off its cooldown goes to a flower or crop it can see
     * within 32 blocks, hovers within 3 blocks across and 2 up or down of it for a second and pollinates it; every
     * fourth one grows a crop a stage. Then it leaves flowers alone for 200 of its ticks.
     */
    private static final class PollinateGoal extends MoveToBlockGoal<EntityHummingbird> {

        private int idleAtFlowerTime;
        private boolean above;

        PollinateGoal(String path) {
            super(path, NAV, 1.0D, 32, 8);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && mob.pollinateCooldown == 0 && super.canUse();
        }

        @Override
        public void stop() {
            idleAtFlowerTime = 0;
        }

        @Override
        public double acceptedDistance() {
            return 3.0D;
        }

        @Override
        public void tick() {
            super.tick();
            double dx = blockX - Math.floor(mob.posX), dz = blockZ - Math.floor(mob.posZ);
            if (dx * dx + dz * dz >= acceptedDistance() * acceptedDistance()) {
                above = false;
                ++tryTicks;
                double speed = mob.getDistanceSq(blockX + 0.5D, blockY + 1.5D, blockZ + 0.5D) >= 3.0D
                    ? speedModifier * 0.3D
                    : speedModifier;
                moveControl().setWantedPosition(blockX + 0.5D, blockY + 1, blockZ + 0.5D, speed);
            } else {
                above = true;
                --tryTicks;
            }
            if (above && Math.abs(mob.posY - blockY) <= 2.0D) {
                lookControl().setLookAt(blockX + 0.5D, blockY, blockZ + 0.5D, 30, 30);
                if (idleAtFlowerTime >= 20) {
                    pollinate();
                    stop();
                } else++idleAtFlowerTime;
            }
        }

        @Override
        protected boolean isReachedTarget() {
            return above;
        }

        private void pollinate() {
            mob.worldObj.playAuxSFX(2005, blockX, blockY, blockZ, 0);
            mob.setCropsPollinated(mob.getCropsPollinated() + 1);
            mob.pollinateCooldown = 200;
            if (mob.getCropsPollinated() > 3) {
                Block block = mob.worldObj.getBlock(blockX, blockY, blockZ);
                if (block instanceof BlockCrops && mob.worldObj.getBlockMetadata(blockX, blockY, blockZ) < 7)
                    ((BlockCrops) block).func_149863_m(mob.worldObj, blockX, blockY, blockZ);
                mob.setCropsPollinated(0);
            }
        }

        @Override
        protected boolean isValidTarget(World world, int x, int y, int z) {
            return HummingbirdPollinationRegistry.isTarget(world, x, y, z) && mob.pollinateCooldown == 0
                && mob.canBlockBeSeen(x, y, z);
        }
    }

    /**
     * Alex's Mobs' {@code HummingbirdAIWander(16, 6, 15, 1)}: once it has hung still for half a second, one check in
     * fifteen it flies to a spot it can see two blocks over the ground, up to 8 blocks from its feeder or itself.
     */
    private static final class WanderGoal extends ModernGoal<EntityHummingbird> {

        private Vec3 point;

        WanderGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.hummingStill > 10 && random().nextInt(15) == 0 && !moveControl().hasWanted();
        }

        @Override
        public boolean canContinueToUse() {
            return point != null && mob.getDistanceSq(point.xCoord, point.yCoord, point.zCoord) > 0.85D;
        }

        @Override
        public void stop() {
            point = null;
        }

        @Override
        public void start() {
            point = randomLocation();
            tick();
        }

        @Override
        public void tick() {
            if (point != null) moveControl().setWantedPosition(point.xCoord, point.yCoord, point.zCoord, 1.0D);
        }

        private Vec3 randomLocation() {
            ChunkCoordinates feeder = mob.getFeederPos();
            int ox = feeder == null ? MathHelper.floor_double(mob.posX) : feeder.posX;
            int oy = feeder == null ? MathHelper.floor_double(mob.posY) : feeder.posY;
            int oz = feeder == null ? MathHelper.floor_double(mob.posZ) : feeder.posZ;
            Vec3 found = null;
            for (int i = 0; i < 15; ++i) {
                int x = ox + random().nextInt(16) - 8, y = oy + 1, z = oz + random().nextInt(16) - 8;
                while (y > 0 && mob.worldObj.isAirBlock(x, y, z)) --y;
                y += 1 + random().nextInt(3);
                if (mob.worldObj.isAirBlock(x, y - 1, z) && mob.canBlockBeSeen(x, y, z)
                    && mob.worldObj.isAirBlock(x, y, z)
                    && !mob.worldObj.isAirBlock(x, y - 2, z))
                    found = Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D);
            }
            return found;
        }
    }

    /** For QA: flies where it is sent. */
    private static final class SentGoal extends ModernGoal<EntityHummingbird> {

        SentGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.sentTo != null;
        }

        @Override
        public void tick() {
            if (mob.sentTo != null)
                moveControl().setWantedPosition(mob.sentTo.xCoord, mob.sentTo.yCoord, mob.sentTo.zCoord, 1.0D);
        }
    }
}
