/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.fly.FlyFoodRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyTargetRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.FlyMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Faithful 1.7.10 adaptation of Alex's Mobs' small ambient Fly. */
public final class EntityFly extends EntityAnimal implements IModernBabyGrowthAnimal {

    private static final String MOTION_DEBUG_NAME = "FlyMotionQA";
    private static final int NO_DESPAWN_WATCHER = 20;
    private final FlyMoveHelper flyMoveHelper;
    private int conversionTime;

    public EntityFly(World world) {
        super(world);
        setSize(0.35F, 0.35F);
        flyMoveHelper = new FlyMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(flyMoveHelper);
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(NO_DESPAWN_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1);
    }

    private void configureTasks() {
        tasks.addTask(1, new MateGoal());
        tasks.addTask(2, new TemptGoal());
        tasks.addTask(3, new FollowParentGoal());
        tasks.addTask(3, new AvoidSpiderGoal());
        tasks.addTask(4, new AnnoyZombieGoal());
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
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote && isInLove() && !isNoDespawn()) setNoDespawn(true);
        if (!worldObj.isRemote && isInNether()) updateNetherConversion();
        if (isMotionDebugEnabled()) logMotionState();
    }

    private void updateNetherConversion() {
        setNoDespawn(true);
        if (++conversionTime < EntityCrimsonMosquito.FLY_CONVERSION_TICKS) return;
        EntityCrimsonMosquito mosquito = new EntityCrimsonMosquito(worldObj);
        mosquito.setLocationAndAngles(posX, posY, posZ, rotationYaw, rotationPitch);
        mosquito.rotationYawHead = rotationYawHead;
        mosquito.renderYawOffset = renderYawOffset;
        mosquito.onSpawnWithEgg(null);
        if (hasCustomNameTag() && getCustomNameTag().startsWith("MosquitoTraceFly"))
            mosquito.setCustomNameTag("MosquitoTraceConverted");
        // A cancelled Forge spawn must leave the source alive. Retry after one second instead of constructing
        // and cancelling a new entity on every tick; successful conversions still occur at tick 301.
        if (!worldObj.spawnEntityInWorld(mosquito)) {
            conversionTime = EntityCrimsonMosquito.FLY_CONVERSION_TICKS - 20;
            return;
        }
        mosquito.onSpawnFromFly();
        if (isMotionDebugEnabled() || mosquito.isTraceMosquito()) MobRewind.LOG.info(
            "[MOSQUITOTRACE17] FLY_CONVERT id={} tick={} conversionTime={} mosquito={}",
            getEntityId(),
            ticksExisted,
            conversionTime,
            mosquito.getEntityId());
        setDead();
    }

    public boolean isInNether() {
        return worldObj != null && worldObj.provider != null && worldObj.provider.dimensionId == -1;
    }

    public int getConversionTime() {
        return conversionTime;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        if (isMotionDebugEnabled()) {
            MobRewind.LOG.info(
                String.format(
                    Locale.ROOT,
                    "fly_motion_packet side=CLIENT id=%d tick=%d increments=%d "
                        + "position=(%.6f,%.6f,%.6f)->(%.6f,%.6f,%.6f) delta=(%.6f,%.6f,%.6f) "
                        + "motion=(%.6f,%.6f,%.6f) rotation=(%.2f,%.2f)->(%.2f,%.2f)",
                    getEntityId(),
                    ticksExisted,
                    increments,
                    posX,
                    posY,
                    posZ,
                    x,
                    y,
                    z,
                    x - posX,
                    y - posY,
                    z - posZ,
                    motionX,
                    motionY,
                    motionZ,
                    rotationYaw,
                    rotationPitch,
                    yaw,
                    pitch));
        }
        super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
    }

    private boolean isMotionDebugEnabled() {
        return MobRewind.isDebugMode() && hasCustomNameTag() && MOTION_DEBUG_NAME.equals(getCustomNameTag());
    }

    private void logMotionState() {
        double centerY = boundingBox.minY + height * 0.5D;
        double targetX = flyMoveHelper.getTargetX();
        double targetY = flyMoveHelper.getTargetY();
        double targetZ = flyMoveHelper.getTargetZ();
        double errorX = targetX - posX;
        double errorY = targetY - centerY;
        double errorZ = targetZ - posZ;
        MobRewind.LOG.info(
            String.format(
                Locale.ROOT,
                "fly_motion_tick side=%s id=%d tick=%d "
                    + "position=(%.6f,%.6f,%.6f) centerY=%.6f delta=(%.6f,%.6f,%.6f) "
                    + "motion=(%.6f,%.6f,%.6f) controller=(updating=%s,engaged=%s,speed=%.4f,"
                    + "target=(%.6f,%.6f,%.6f),error=(%.6f,%.6f,%.6f),distance=%.6f) "
                    + "collision=(ground=%s,horizontal=%s,vertical=%s,airborne=%s) "
                    + "bounds=(minY=%.6f,maxY=%.6f,height=%.3f) rotation=(yaw=%.2f,pitch=%.2f) "
                    + "interpolation=(steps=%d,target=(%.6f,%.6f,%.6f))",
                worldObj.isRemote ? "CLIENT" : "SERVER",
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                centerY,
                posX - prevPosX,
                posY - prevPosY,
                posZ - prevPosZ,
                motionX,
                motionY,
                motionZ,
                flyMoveHelper.isUpdating(),
                flyMoveHelper.hasEngagedFlight(),
                flyMoveHelper.getSpeed(),
                targetX,
                targetY,
                targetZ,
                errorX,
                errorY,
                errorZ,
                Math.sqrt(errorX * errorX + errorY * errorY + errorZ * errorZ),
                onGround,
                isCollidedHorizontally,
                isCollidedVertically,
                isAirBorne,
                boundingBox.minY,
                boundingBox.maxY,
                height,
                rotationYaw,
                rotationPitch,
                newPosRotationIncrements,
                newPosX,
                newPosY,
                newPosZ));
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInWater() || handleLavaMovement()) {
            super.moveEntityWithHeading(strafe, forward);
            fallDistance = 0;
            return;
        }
        // The source FlyingMoveControl disables gravity even while idle. Gravity here makes newly created Flies drop
        // before the first AI target and makes the client fall between server movement packets.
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
    public boolean isBreedingItem(ItemStack stack) {
        return FlyFoodRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (FlyFoodRegistry.isHealingFood(held)) {
            if (!worldObj.isRemote) {
                if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                setNoDespawn(true);
                heal(2);
            }
            return true;
        }
        return super.interact(player);
    }

    @Override
    public EntityFly createChild(EntityAgeable mate) {
        EntityFly child = new EntityFly(worldObj);
        child.setNoDespawn(true);
        return child;
    }

    public boolean isNoDespawn() {
        return dataWatcher.getWatchableObjectByte(NO_DESPAWN_WATCHER) != 0;
    }

    public void setNoDespawn(boolean value) {
        dataWatcher.updateObject(NO_DESPAWN_WATCHER, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    @Override
    protected boolean canDespawn() {
        return !isNoDespawn() && !hasCustomNameTag() && !getLeashed();
    }

    @Override
    public int getTalkInterval() {
        return 30;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.fly.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.fly.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.fly.hurt";
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int count = maggotDropCount(rand.nextInt(3), maggotLootingBonus(rand.nextFloat(), looting));
        for (int i = 0; i < count; ++i) dropItem(ModItems.MAGGOT, 1);
    }

    static int maggotLootingBonus(float randomRoll, int looting) {
        return looting > 0 ? Math.round(randomRoll * looting) : 0;
    }

    static int maggotDropCount(int base, int lootingBonus) {
        return Math.max(0, base + lootingBonus);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.FLY_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        return y > 63 && rand.nextInt(4) == 0
            && worldObj.blockExists(x, y, z)
            && worldObj.blockExists(x, y - 1, z)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z) == 0
            && FlyHabitatRegistry.isHabitat(worldObj, x, y - 1, z)
            && hasSpawnClusterRoom()
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    private boolean hasSpawnClusterRoom() {
        @SuppressWarnings("unchecked")
        List<EntityFly> nearby = worldObj.getEntitiesWithinAABB(EntityFly.class, boundingBox.expand(16, 8, 16));
        int others = 0;
        for (EntityFly fly : nearby) {
            if (fly != this && ++others >= 2) return false;
        }
        return true;
    }

    @Override
    public boolean isCreatureType(net.minecraft.entity.EnumCreatureType type, boolean forSpawnCount) {
        if (type != net.minecraft.entity.EnumCreatureType.ambient) return false;
        return !forSpawnCount || !isNoDespawn() && !super.isNoDespawnRequired() && !hasCustomNameTag() && !getLeashed();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        super.onSpawnWithEgg(data);
        FlyGroupData group;
        if (data instanceof FlyGroupData) {
            group = (FlyGroupData) data;
            if (rand.nextFloat() <= 0.05F) setGrowingAge(-24000);
            ++group.members;
        } else group = new FlyGroupData();
        return group;
    }

    private static final class FlyGroupData implements IEntityLivingData {

        private int members = 1;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("NoFlyDespawn", isNoDespawn());
        nbt.setInteger("MosquitoConversionTime", conversionTime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setNoDespawn(nbt.getBoolean("NoFlyDespawn"));
        conversionTime = nbt.getInteger("MosquitoConversionTime");
    }

    private boolean setFlightTarget(double x, double y, double z, double speed) {
        if (flyMoveHelper.isUpdating()) {
            if (!flyMoveHelper.isTargetNear(x, y, z, 0.5D) && isFlightRouteOpen(x, y, z))
                flyMoveHelper.setMoveTo(x, y, z, speed);
            return true;
        }
        if (isFlightRouteOpen(x, y, z)) {
            flyMoveHelper.setMoveTo(x, y, z, speed);
            return true;
        }

        double dx = x - posX;
        double dy = y - (boundingBox.minY + height * 0.5D);
        double dz = z - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < 0.01D) return false;
        for (int i = 0; i < 16; ++i) {
            double forward = Math.min(3, distance);
            double candidateX = posX + dx / distance * forward + rand.nextInt(7) - 3;
            double candidateY = boundingBox.minY + height * 0.5D + dy / distance * forward + rand.nextInt(7) - 3;
            double candidateZ = posZ + dz / distance * forward + rand.nextInt(7) - 3;
            if (isOpenFlightTarget(candidateX, candidateY, candidateZ)
                && isFlightRouteOpen(candidateX, candidateY, candidateZ)) {
                flyMoveHelper.setMoveTo(candidateX, candidateY, candidateZ, speed);
                return true;
            }
        }
        flyMoveHelper.stop();
        return false;
    }

    private boolean isOpenFlightTarget(double x, double y, double z) {
        int blockX = MathHelper.floor_double(x);
        int blockY = MathHelper.floor_double(y);
        int blockZ = MathHelper.floor_double(z);
        if (!worldObj.blockExists(blockX, blockY, blockZ) || !worldObj.isAirBlock(blockX, blockY, blockZ)) return false;
        double currentCenterY = boundingBox.minY + height * 0.5D;
        AxisAlignedBB shifted = boundingBox.getOffsetBoundingBox(x - posX, y - currentCenterY, z - posZ);
        return worldObj.getCollidingBoundingBoxes(this, shifted)
            .isEmpty() && !worldObj.isAnyLiquid(shifted);
    }

    private boolean isFlightRouteOpen(double x, double y, double z) {
        double startY = boundingBox.minY + height * 0.5D;
        double dx = x - posX;
        double dy = y - startY;
        double dz = z - posZ;
        int steps = Math.max(1, MathHelper.ceiling_double_int(Math.sqrt(dx * dx + dy * dy + dz * dz) * 2));
        for (int i = 1; i <= steps; ++i) {
            double fraction = (double) i / steps;
            AxisAlignedBB sample = boundingBox.getOffsetBoundingBox(dx * fraction, dy * fraction, dz * fraction);
            if (!worldObj.getCollidingBoundingBoxes(this, sample)
                .isEmpty() || worldObj.isAnyLiquid(sample)) return false;
            int blockX = MathHelper.floor_double(posX + dx * fraction);
            int blockY = MathHelper.floor_double(startY + dy * fraction);
            int blockZ = MathHelper.floor_double(posZ + dz * fraction);
            if (!worldObj.blockExists(blockX, blockY, blockZ)) return false;
            net.minecraft.block.material.Material material = worldObj.getBlock(blockX, blockY, blockZ)
                .getMaterial();
            if (worldObj.getBlock(blockX, blockY, blockZ) == net.minecraft.init.Blocks.cocoa
                || material == net.minecraft.block.material.Material.fire
                || material.isLiquid()
                || isNextToFireDanger(blockX, blockY, blockZ)) return false;
        }
        return true;
    }

    private boolean isNextToFireDanger(int x, int y, int z) {
        for (int offsetX = -1; offsetX <= 1; ++offsetX) {
            for (int offsetY = -1; offsetY <= 1; ++offsetY) {
                for (int offsetZ = -1; offsetZ <= 1; ++offsetZ) {
                    net.minecraft.block.material.Material material = worldObj
                        .getBlock(x + offsetX, y + offsetY, z + offsetZ)
                        .getMaterial();
                    if (material == net.minecraft.block.material.Material.fire
                        || material == net.minecraft.block.material.Material.lava) return true;
                }
            }
        }
        return false;
    }

    void prepareForQaManualFlight() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        tasks.taskEntries.clear();
        flyMoveHelper.stop();
    }

    boolean setFlightTargetForQa(double x, double y, double z, double speed) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return setFlightTarget(x, y, z, speed);
    }

    boolean isOpenFlightTargetForQa(double x, double y, double z) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return isOpenFlightTarget(x, y, z);
    }

    boolean isFlightRouteOpenForQa(double x, double y, double z) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return isFlightRouteOpen(x, y, z);
    }

    int getExperiencePointsForQa(EntityPlayer player) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return getExperiencePoints(player);
    }

    boolean hasTaskContractForQa(String simpleName, int priority, int mutexBits) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        for (Object entryObject : tasks.taskEntries) {
            EntityAITasks.EntityAITaskEntry entry = (EntityAITasks.EntityAITaskEntry) entryObject;
            if (entry.priority == priority && entry.action.getMutexBits() == mutexBits
                && simpleName.equals(
                    entry.action.getClass()
                        .getSimpleName()))
                return true;
        }
        return false;
    }

    boolean canDespawnForQa() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return canDespawn();
    }

    void evaluateDespawnForQa() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        despawnEntity();
    }

    boolean isTaskRunningForQa(String simpleName) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        List<EntityAITasks.EntityAITaskEntry> entries = ((AccessorEntityAITasks) (Object) tasks)
            .mobrewind$getExecutingTaskEntries();
        for (EntityAITasks.EntityAITaskEntry entry : entries) if (simpleName.equals(
            entry.action.getClass()
                .getSimpleName()))
            return true;
        return false;
    }

    String[] getSoundContractForQa() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    void applyFallForQa(float distance) {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
        fall(distance);
    }

    private final class MateGoal extends EntityAIBase {

        private EntityFly mate;
        private int delay;

        MateGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!isInLove()) return false;
            double best = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityFly> flies = worldObj.getEntitiesWithinAABB(EntityFly.class, boundingBox.expand(8, 8, 8));
            for (EntityFly candidate : flies) {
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
            return mate != null && mate.isEntityAlive() && mate.isInLove() && delay < 60;
        }

        @Override
        public void resetTask() {
            mate = null;
            delay = 0;
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(mate, 20, 20);
            setFlightTarget(mate.posX, mate.boundingBox.minY + mate.height * 0.5D, mate.posZ, 1);
            if (++delay >= 60 && getDistanceSqToEntity(mate) < 9) breed();
        }

        private void breed() {
            EntityFly child = createChild(mate);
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
            player = worldObj.getClosestPlayerToEntity(EntityFly.this, 10);
            return player != null && FlyFoodRegistry.isTemptingFood(player.getCurrentEquippedItem());
        }

        @Override
        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) < 144
                && FlyFoodRegistry.isTemptingFood(player.getCurrentEquippedItem());
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(player, 20, 20);
            if (getDistanceSqToEntity(player) > 6.25D)
                setFlightTarget(player.posX, player.boundingBox.minY + player.height * 0.5D, player.posZ, 1.25D);
            else flyMoveHelper.stop();
        }

        @Override
        public void resetTask() {
            player = null;
            flyMoveHelper.stop();
            // Legacy selectors sample new goals every three ticks; 34 samples preserves the source's ~100-tick delay.
            reacquireDelay = 34;
        }
    }

    private final class FollowParentGoal extends EntityAIBase {

        private EntityFly parent;
        private int delay;

        @Override
        public boolean shouldExecute() {
            if (!isChild()) return false;
            double best = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityFly> flies = worldObj.getEntitiesWithinAABB(EntityFly.class, boundingBox.expand(8, 4, 8));
            for (EntityFly candidate : flies) {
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
            double distance = parent == null ? Double.MAX_VALUE : getDistanceSqToEntity(parent);
            return isChild() && parent != null && parent.isEntityAlive() && distance >= 9 && distance <= 256;
        }

        @Override
        public void updateTask() {
            if (--delay <= 0) {
                delay = 10;
                setFlightTarget(parent.posX, parent.boundingBox.minY + parent.height * 0.5D, parent.posZ, 1.25D);
            }
        }

        @Override
        public void resetTask() {
            parent = null;
        }
    }

    private final class AvoidSpiderGoal extends EntityAIBase {

        private EntitySpider spider;

        AvoidSpiderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            @SuppressWarnings("unchecked")
            List<EntitySpider> spiders = worldObj
                .getEntitiesWithinAABB(EntitySpider.class, boundingBox.expand(6, 3, 6));
            double best = Double.MAX_VALUE;
            for (EntitySpider candidate : spiders) {
                double distance = getDistanceSqToEntity(candidate);
                if (candidate.isEntityAlive() && distance < best) {
                    spider = candidate;
                    best = distance;
                }
            }
            return spider != null;
        }

        @Override
        public boolean continueExecuting() {
            return spider != null && spider.isEntityAlive() && getDistanceSqToEntity(spider) < 64;
        }

        @Override
        public void updateTask() {
            flyMoveHelper.stop();
            double dx = posX - spider.posX;
            double dz = posZ - spider.posZ;
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length < 0.01D) length = 1;
            double targetX = posX + dx / length * 6;
            double targetY = posY + 1 + rand.nextInt(3);
            double targetZ = posZ + dz / length * 6;
            setFlightTarget(targetX, targetY, targetZ, getDistanceSqToEntity(spider) < 49 ? 1.2D : 1);
        }

        @Override
        public void resetTask() {
            spider = null;
        }
    }

    private final class AnnoyZombieGoal extends EntityAIBase {

        private EntityLivingBase zombie;
        private int cooldown;

        AnnoyZombieGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (riddenByEntity != null || ridingEntity != null) return false;
            if (worldObj.getTotalWorldTime() % 10 != 0) {
                if (entityAge >= 100 || rand.nextInt(8) != 0) return false;
            }
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> zombies = worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(5, 5, 5));
            double best = Double.MAX_VALUE;
            for (EntityLivingBase candidate : zombies) {
                if (!FlyTargetRegistry.isTarget(candidate) || !candidate.isEntityAlive() || candidate.getHealth() < 2)
                    continue;
                double distance = getDistanceSqToEntity(candidate);
                if (distance < best) {
                    best = distance;
                    zombie = candidate;
                }
            }
            return zombie != null;
        }

        @Override
        public boolean continueExecuting() {
            return zombie != null;
        }

        @Override
        public void updateTask() {
            if (cooldown > 0) --cooldown;
            if (!flyMoveHelper.isUpdating()) {
                setFlightTarget(
                    zombie.posX + rand.nextInt(3) - 1,
                    zombie.posY + (rand.nextInt(3) - 1) * Math.ceil(zombie.height),
                    zombie.posZ + rand.nextInt(3) - 1,
                    1);
            }
            if (getDistanceSqToEntity(zombie) < 3) {
                if (zombie.getHealth() > 2 && cooldown == 0) {
                    zombie.attackEntityFrom(DamageSource.generic, 1);
                    // The modern goal ticks every other game tick; use 200 legacy ticks for the same cadence.
                    cooldown = 200;
                } else if (zombie.getHealth() <= 2) resetTask();
            }
        }

        @Override
        public void resetTask() {
            zombie = null;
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
            if (flyMoveHelper.isUpdating() || rand.nextInt(3) != 0) return false;
            return chooseSourceWanderTarget(8, 7, 0, true) || chooseSourceWanderTarget(8, 4, -2, false);
        }

        private boolean chooseSourceWanderTarget(int horizontalRange, int verticalRange, int verticalOffset,
            boolean hoverAboveSolid) {
            double viewAngle = rotationYaw * Math.PI / 180;
            for (int attempt = 0; attempt < 10; ++attempt) {
                double angle = viewAngle + (rand.nextDouble() * 2 - 1) * Math.PI * 0.5D;
                double radial = Math.sqrt(rand.nextDouble()) * Math.sqrt(2) * horizontalRange;
                double offsetX = -Math.sin(angle) * radial;
                double offsetZ = Math.cos(angle) * radial;
                if (Math.abs(offsetX) > horizontalRange || Math.abs(offsetZ) > horizontalRange) continue;
                int x = MathHelper.floor_double(posX + offsetX);
                int y = MathHelper.floor_double(posY) + rand.nextInt(verticalRange * 2 + 1)
                    - verticalRange
                    + verticalOffset;
                int z = MathHelper.floor_double(posZ + offsetZ);
                y = Math.max(1, Math.min(254, y));
                if (worldObj.getBlock(x, y, z)
                    .isNormalCube()) {
                    while (y < 254 && worldObj.getBlock(x, y, z)
                        .isNormalCube()) ++y;
                    if (hoverAboveSolid) {
                        int clearance = rand.nextInt(3) + 1;
                        while (clearance-- > 0 && y < 254
                            && !worldObj.getBlock(x, y + 1, z)
                                .isNormalCube())
                            ++y;
                    }
                }
                double candidateX = x + 0.5D;
                double candidateZ = z + 0.5D;
                if (isOpenFlightTarget(candidateX, y, candidateZ) && isFlightRouteOpen(candidateX, y, candidateZ)) {
                    targetX = candidateX;
                    targetY = y;
                    targetZ = candidateZ;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void startExecuting() {
            setFlightTarget(targetX, targetY, targetZ, 1);
        }

        @Override
        public boolean continueExecuting() {
            return flyMoveHelper.isUpdating();
        }
    }

    private final class FloatGoal extends EntityAIBase {

        @Override
        public boolean shouldExecute() {
            return isInWater() || handleLavaMovement();
        }

        @Override
        public void updateTask() {
            if (rand.nextFloat() < 0.8F) motionY += 0.01D;
        }
    }
}
