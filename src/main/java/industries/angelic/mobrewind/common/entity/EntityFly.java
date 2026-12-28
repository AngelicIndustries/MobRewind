/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.fly.FlyFoodRegistry;
import industries.angelic.mobrewind.api.fly.FlyHabitatRegistry;
import industries.angelic.mobrewind.api.fly.FlyTargetRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;

/** Alex's Mobs' small ambient fly, on Behavioral. */
public final class EntityFly extends EntityAnimal implements IModernBabyGrowthAnimal {

    /** {@code FlyingPathNavigation}: paths through the air. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer());
    /** {@code FlyingMoveControl(this, 20, true)} with its flying speed of 0.8. */
    private static final FlightMotor.Profile FLIGHT = FlightMotor.Profile.hovering(0.8F, 20F);

    public static final Behavior<EntityFly> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityFly>goalSelector()
                    .add(1, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(2, "tempt", p -> new TemptGoal<>(p, NAV, 1.25D, FlyFoodRegistry::isTemptingFood, false))
                    .add(3, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.25D))
                    .add(3, "avoidSpider", p -> new AvoidEntityGoal<>(p, NAV, EntitySpider.class, 6.0F, 1.0D, 1.2D))
                    .add(4, "annoyZombie", AnnoyZombieGoal::new)
                    .add(5, "wander", WanderGoal::new)
                    .add(6, "float", p -> new FloatGoal<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        .motor(FlightMotor.of(FLIGHT))
        .build();

    /** For QA: only flies where it is sent. */
    private static final Behavior<EntityFly> MANUAL = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityFly>goalSelector()
                    .add(0, "sent", SentGoal::new)
                    .build(),
                ModernGoals.controls()))
        .motor(FlightMotor.of(FLIGHT))
        .build();

    private static final int NO_DESPAWN_WATCHER = 20;
    private int conversionTime;
    private Vec3 sentTo;
    private double sentSpeed;

    public EntityFly(World world) {
        super(world);
        setSize(0.35F, 0.35F);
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
        if (mosquito.isTraceMosquito()) MobRewind.LOG.info(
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
        return y > SpawnTerrain.seaLevel(worldObj) && rand.nextInt(4) == 0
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

    private static void requireDebug() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Fly QA hooks require debug mode");
    }

    /** For QA: drops its own goals for one that only flies where {@link #setFlightTargetForQa} sends it. */
    void prepareForQaManualFlight() {
        requireDebug();
        sentTo = null;
        Hosts.drive(this, MANUAL);
    }

    boolean setFlightTargetForQa(double x, double y, double z, double speed) {
        requireDebug();
        sentTo = Vec3.createVectorHelper(x, y, z);
        sentSpeed = speed;
        return true;
    }

    int getExperiencePointsForQa(EntityPlayer player) {
        requireDebug();
        return getExperiencePoints(player);
    }

    boolean canDespawnForQa() {
        requireDebug();
        return canDespawn();
    }

    void evaluateDespawnForQa() {
        requireDebug();
        despawnEntity();
    }

    /** Whether its brain runs the goal of this name now, e.g. {@code followParent}. */
    boolean isGoalRunningForQa(String name) {
        requireDebug();
        if (Hosts.brainOf(this) == null) return false;
        for (String path : Hosts.brainOf(this)
            .agent()
            .runningLeaves()) if (path.endsWith("/" + name)) return true;
        return false;
    }

    String[] getSoundContractForQa() {
        requireDebug();
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    void applyFallForQa(float distance) {
        requireDebug();
        fall(distance);
    }

    /**
     * Alex's Mobs' {@code AnnoyZombieGoal}: a zombie or the like with 2 health or more within 5 blocks, looked for
     * with one chance in eight a check and every half second, which the fly buzzes about, biting it for 1 every 100 of
     * its ticks while within reach, until it is down to 2.
     */
    private static final class AnnoyZombieGoal extends ModernGoal<EntityFly> {

        private EntityLivingBase target;
        private int cooldown;

        AnnoyZombieGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || mob.riddenByEntity != null) return false;
            if ((mob.worldObj.getTotalWorldTime() + mob.getEntityId()) % 10L != 0L
                && (mob.getAge() >= 100 || random().nextInt(8) != 0)) return false;
            double x = mob.posX + 0.5D, y = mob.posY + 0.5D, z = mob.posZ + 0.5D;
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> nearby = mob.worldObj.getEntitiesWithinAABB(
                EntityLivingBase.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 5, y - 5, z - 5, x + 5, y + 5, z + 5));
            target = null;
            double best = Double.MAX_VALUE;
            for (EntityLivingBase candidate : nearby) {
                if (!candidate.isEntityAlive() || !FlyTargetRegistry.isTarget(candidate) || candidate.getHealth() < 2)
                    continue;
                double distance = mob.getDistanceSqToEntity(candidate);
                if (distance < best) {
                    best = distance;
                    target = candidate;
                }
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isEntityAlive()
                && mob.worldObj.getEntityByID(target.getEntityId()) == target;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public void tick() {
            if (cooldown > 0) --cooldown;
            if (target == null) return;
            if (navigation().isDone()) {
                int dx = random().nextInt(3) - 1;
                int dz = random().nextInt(3) - 1;
                int dy = (int) ((random().nextInt(3) - 1) * Math.ceil(target.height));
                navigation().moveTo(target.posX + dx, target.posY + dy, target.posZ + dz, 1.0D);
            }
            if (mob.getDistanceSqToEntity(target) < 3.0D) {
                if (target.getHealth() > 2.0F) {
                    if (cooldown == 0) {
                        target.attackEntityFrom(DamageSource.generic, 1.0F);
                        cooldown = 100;
                    }
                } else stop();
            }
        }
    }

    /**
     * Its own {@code WanderGoal}: one check in three when it has nowhere to go, it flies to a spot up to 8 blocks off
     * within a quarter turn of where it looks, 1 to 3 blocks over the ground, or failing that one in the air.
     */
    private static final class WanderGoal extends ModernGoal<EntityFly> {

        WanderGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return navigation().isDone() && random().nextInt(3) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return navigation().isInProgress();
        }

        @Override
        public void start() {
            Vec3 look = mob.getLook(1.0F);
            Vec3 spot = RandomPos.hover(mob, 8, 7, look.xCoord, look.zCoord, (float) Math.PI / 2F, 3, 1);
            if (spot == null) spot = RandomPos.airAndWater(mob, 8, 4, -2, look.xCoord, look.zCoord, Math.PI / 2D);
            if (spot != null) navigation().moveTo(spot.xCoord, spot.yCoord, spot.zCoord, 1.0D);
        }
    }

    /** For QA: flies where it is sent. */
    private static final class SentGoal extends ModernGoal<EntityFly> {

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
                navigation().moveTo(mob.sentTo.xCoord, mob.sentTo.yCoord, mob.sentTo.zCoord, mob.sentSpeed);
        }
    }
}
