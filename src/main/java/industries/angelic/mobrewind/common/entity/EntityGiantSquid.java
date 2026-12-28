/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' giant squid: a deep-ocean squid nine blocks long that swims mantle first, its tentacles trailing along
 * the way it turned. It hunts small fish, closing on them tentacles first and reeling them in; hurt it and it inks and
 * grapples back. Cachalot whales hunt it, and it flees them; caught in one's jaws it struggles, inks and may tear free,
 * losing a tentacle. Shallow water pales it. A squid struck by lightning becomes a blue one.
 * <p>
 * Alex's Mobs only lets it pick prey while it is out of the water, so it never hunts; this one hunts in the water.
 */
public final class EntityGiantSquid extends EntityWaterMob implements IEntityMultiPart, ModernGait {

    /** Alex's Mobs' {@code WaterBoundPathNavigation}. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' giant squid goals. */
    public static final Behavior<EntityGiantSquid> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityGiantSquid>targetSelector()
                    .add(
                        1,
                        "hurtBy",
                        p -> new TargetGoals.HurtBy<EntityGiantSquid>(p, NAV, false, EntityCachalotWhale.class))
                    .add(
                        3,
                        "prey",
                        p -> ModernGoals.onlyWhen(
                            mob -> mob.isInWater() && !mob.isCaptured(),
                            new EntityAINearestTarget3D<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                70,
                                false,
                                true,
                                EntityGiantSquid::prey)))
                    .build(),
                ModernGoals.<EntityGiantSquid>goalSelector()
                    .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(1, "avoidWhales", AvoidWhalesGoal::new)
                    .add(2, "melee", MeleeGoal::new)
                    .add(3, "deepwaterSwimming", DeepwaterSwimmingGoal::new)
                    .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntityGiantSquid::isCaptured)))
        // AquaticMoveController(this, 1.2, 5); near its prey directPitch turns its back to it, 10 degrees a tick.
        .motor(AquaticMotor.backingWhile(1.2F, 5.0F, EntityGiantSquid::isBacking, 10.0F))
        // A cachalot holding it in its jaws turns it.
        .rotationOwnedByMobWhile(EntityGiantSquid::heldByWhale)
        .fullDetail()
        .build();

    private static final int PITCH = 20, DEPRESSURIZATION = 21, BACKING = 22, GRABBING = 23, CAPTURED = 24, BLUE = 25,
        GRAB_ENTITY = 26;

    private final EntityGiantSquidPart mantle1, mantle2, mantle3, tentacles1, tentacles2, tentacles3, tentacles4,
        tentacles5, tentacles6;
    private final EntityGiantSquidPart[] parts;
    /** The body's yaw and pitch over the last 64 ticks, for the trailing tentacles. */
    public final float[][] ringBuffer = new float[64][2];
    public int ringBufferIndex = -1;
    public float prevSquidPitch, prevDepressurization, grabProgress, prevGrabProgress, dryProgress, prevDryProgress,
        capturedProgress, prevCapturedProgress;
    private int humTick, holdTime, resetCapturedStateIn;
    private boolean naturalSpawn;

    public EntityGiantSquid(World world) {
        super(world);
        setSize(.9F, 1.2F);
        mantle1 = new EntityGiantSquidPart(this, "mantle1", .9F);
        mantle2 = new EntityGiantSquidPart(this, "mantle2", 1.2F);
        mantle3 = new EntityGiantSquidPart(this, "mantle3", .45F);
        tentacles1 = new EntityGiantSquidPart(this, "tentacles1", .9F);
        tentacles2 = new EntityGiantSquidPart(this, "tentacles2", 1.0F);
        tentacles3 = new EntityGiantSquidPart(this, "tentacles3", 1.2F);
        tentacles4 = new EntityGiantSquidPart(this, "tentacles4", 1.2F);
        tentacles5 = new EntityGiantSquidPart(this, "tentacles5", 1.2F);
        tentacles6 = new EntityGiantSquidPart(this, "tentacles6", 1.2F);
        parts = new EntityGiantSquidPart[] { mantle1, mantle2, mantle3, tentacles1, tentacles2, tentacles3, tentacles4,
            tentacles5, tentacles6 };
        ignoreFrustumCheck = true;
        renderDistanceWeight = 4;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(PITCH, 0F);
        dataWatcher.addObject(DEPRESSURIZATION, 0F);
        dataWatcher.addObject(BACKING, (byte) 0);
        dataWatcher.addObject(GRABBING, (byte) 0);
        dataWatcher.addObject(CAPTURED, (byte) 0);
        dataWatcher.addObject(BLUE, (byte) 0);
        dataWatcher.addObject(GRAB_ENTITY, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(38);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs' {@code giant_squid_targets}: the small fish it hunts. */
    static boolean prey(EntityLivingBase entity) {
        return entity instanceof EntityBlobfish || entity instanceof EntityCatfish
            || entity instanceof EntityFlyingFish
            || entity instanceof EntityDevilsHolePupfish
            || entity instanceof EntityTriops;
    }

    private boolean flag(int id) {
        return dataWatcher.getWatchableObjectByte(id) != 0;
    }

    private void flag(int id, boolean value) {
        dataWatcher.updateObject(id, (byte) (value ? 1 : 0));
    }

    public float getSquidPitch() {
        return MathHelper.clamp_float(dataWatcher.getWatchableObjectFloat(PITCH), -90, 90);
    }

    private void setSquidPitch(float pitch) {
        dataWatcher.updateObject(PITCH, MathHelper.clamp_float(pitch, -90, 90));
    }

    public float getDepressurization() {
        return MathHelper.clamp_float(dataWatcher.getWatchableObjectFloat(DEPRESSURIZATION), 0, 1);
    }

    /** Close to its prey it turns its back on it and closes tentacles first. */
    public boolean isBacking() {
        return flag(BACKING);
    }

    public boolean isGrabbing() {
        return flag(GRABBING);
    }

    void setGrabbing(boolean grabbing) {
        flag(GRABBING, grabbing);
    }

    public boolean isCaptured() {
        return flag(CAPTURED);
    }

    private boolean heldByWhale() {
        return isCaptured() || resetCapturedStateIn > 0;
    }

    public boolean isBlue() {
        return flag(BLUE);
    }

    public void setBlue(boolean blue) {
        flag(BLUE, blue);
    }

    /** What it holds: its target, or on clients the entity the server names. */
    public Entity getGrabbedEntity() {
        if (!worldObj.isRemote) return getAttackTarget();
        int id = dataWatcher.getWatchableObjectInt(GRAB_ENTITY);
        return id == -1 ? null : worldObj.getEntityByID(id);
    }

    /** Its body faces back from where it swims. */
    public float bodyYaw() {
        return rotationYaw + 180;
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityGiantSquidPart && ((EntityGiantSquidPart) part).getParent() == this
            && attackEntityFrom(source, amount);
    }

    /** It inks half the time something hurts it, unless a whale has it. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || !super.attackEntityFrom(source, amount)) return false;
        if (!worldObj.isRemote && getAITarget() != null && !isCaptured() && rand.nextBoolean()) spawnInk();
        return true;
    }

    private void spawnInk() {
        playSound("mob.squid.say", getSoundVolume(), .5F * getSoundPitch());
        worldObj.setEntityState(this, (byte) 67);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id != 67) {
            super.handleHealthUpdate(id);
            return;
        }
        double yaw = Math.toRadians(bodyYaw()), pitch = Math.toRadians(getSquidPitch());
        double dx = -Math.sin(yaw) * Math.cos(pitch) * 1.2, dy = -Math.sin(pitch) * 1.2,
            dz = Math.cos(yaw) * Math.cos(pitch) * 1.2;
        for (int i = 0; i < 30; i++) {
            double scale = (.8 + rand.nextFloat() * 2) * .1;
            MobRewind.proxy.spawnInkParticle(
                posX + dx,
                posY + dy + .5,
                posZ + dz,
                (dx + rand.nextFloat() - .5) * scale,
                (dy + rand.nextFloat() - .5) * scale,
                (dz + rand.nextFloat() - .5) * scale);
        }
    }

    /**
     * Alex's Mobs' {@code tickCaptured}, from a cachalot whose jaws hold it: now and then it inks and hurts the whale,
     * and then may tear free, leaving a tentacle behind a fifth of the time. True when it gets away.
     */
    public boolean tickCaptured(EntityCachalotWhale whale) {
        resetCapturedStateIn = 25;
        if (rand.nextInt(13) == 0) {
            spawnInk();
            whale.attackEntityFrom(DamageSource.causeMobDamage(this), 4 + rand.nextInt(4));
            if (rand.nextFloat() <= .3F) {
                flag(CAPTURED, false);
                if (rand.nextFloat() < .2F) dropItem(ModItems.LOST_TENTACLE, 1);
                return true;
            }
        }
        flag(CAPTURED, true);
        setSquidPitch(0);
        return false;
    }

    @Override
    public void applyEntityCollision(Entity entity) {
        if (!isCaptured()) super.applyEntityCollision(entity);
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (naturalSpawn) {
            // Alex's Mobs' doInitialPosing: three to five blocks off the sea floor.
            int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
            while (y > 1 && worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid()) y--;
            setPosition(x + .5, y + 3 + rand.nextInt(3), z + .5);
        }
        return super.onSpawnWithEgg(data);
    }

    /** In water two blocks deep. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!(MobConfig.giantSquidSpawnRolls <= 1 || rand.nextInt(MobConfig.giantSquidSpawnRolls) == 0)
            || worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water
            || worldObj.getBlock(x, y + 1, z)
                .getMaterial() != Material.water
            || !worldObj.checkNoEntityCollision(boundingBox)) return false;
        naturalSpawn = true;
        return true;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.giant_squid.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.giant_squid.hurt";
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.GIANT_SQUID_SPAWN_EGG);
    }

    /** Four to eight ink sacs. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        entityDropItem(new ItemStack(Items.dye, 4 + rand.nextInt(5), 0), 0);
    }

    private boolean humming() {
        // Formatting codes stripped; 1.7.10's helpers for that are client-only.
        String name = getCustomNameTag().replaceAll("(?i)\u00a7[0-9a-fk-or]", "");
        return name.toLowerCase()
            .contains("squid games!!") || MobRewind.isAprilFools();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (ticksExisted % 100 == 0) heal(2);
        prevSquidPitch = getSquidPitch();
        prevDepressurization = getDepressurization();
        prevDryProgress = dryProgress;
        prevGrabProgress = grabProgress;
        prevCapturedProgress = capturedProgress;
        dryProgress = MathHelper.clamp_float(dryProgress + (isInWater() ? -1 : 1), 0, 5);
        grabProgress = MathHelper.clamp_float(grabProgress + (isGrabbing() ? .25F : -.25F), 0, 5);
        capturedProgress = MathHelper.clamp_float(capturedProgress + (isCaptured() ? .5F : -.5F), 0, 5);
        if (isGrabbing()) holdGrabbed();
        else holdTime = 0;
        updateRingBuffer();
        updateParts();
        if (worldObj.isRemote) return;
        float pitch = getSquidPitch();
        pitch -= MathHelper.clamp_float(pitch, -2, 2);
        if (isInWater()) pitch += (float) motionY * 45 * (isBacking() ? -1 : 1);
        setSquidPitch(pitch);
        // Not under water to the top of its body, it drops.
        if (!onGround && worldObj
            .getBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(boundingBox.maxY),
                MathHelper.floor_double(posZ))
            .getMaterial() != Material.water) motionY -= .1F;
        float pressure = depressureLevel(), now = getDepressurization();
        dataWatcher.updateObject(
            DEPRESSURIZATION,
            now < pressure ? Math.min(pressure, now + .1F) : Math.max(pressure, now - .1F));
        if (humming() && humTick++ % 20 == 0) playSound("mobrewind:entity.giant_squid.games", getSoundVolume(), 1);
        if (resetCapturedStateIn > 0) resetCapturedStateIn--;
        else if (isCaptured()) flag(CAPTURED, false);
    }

    /**
     * Holds what it grabbed a few blocks before its tentacles, reeling it in from nine to two as it grips, and from
     * the second second bites it every second. After fifty seconds it lets go.
     */
    private void holdGrabbed() {
        Entity target = getGrabbedEntity();
        if (!worldObj.isRemote && target != null) {
            dataWatcher.updateObject(GRAB_ENTITY, target.getEntityId());
            if (holdTime % 20 == 0 && holdTime > 30)
                target.attackEntityFrom(DamageSource.causeMobDamage(this), 3 + rand.nextInt(5));
        }
        if (target != null && target.isEntityAlive()) {
            double reach = 2 + (1 - grabProgress * .2F) * 7, yaw = Math.toRadians(bodyYaw());
            target.motionX = posX - Math.sin(yaw) * reach - target.posX;
            // Local players store eye level in posY. Both sides must reel their feet to the same depth.
            target.motionY = posY - target.boundingBox.minY;
            target.motionZ = posZ + Math.cos(yaw) * reach - target.posZ;
        }
        if (++holdTime > 1000) {
            holdTime = 0;
            if (!worldObj.isRemote) setGrabbing(false);
        }
        if (!worldObj.isRemote && target == null) dataWatcher.updateObject(GRAB_ENTITY, -1);
    }

    private void updateRingBuffer() {
        if (ringBufferIndex < 0) for (float[] entry : ringBuffer) {
            entry[0] = bodyYaw();
            entry[1] = getSquidPitch();
        }
        ringBufferIndex = ringBufferIndex + 1 & 63;
        ringBuffer[ringBufferIndex][0] = bodyYaw();
        ringBuffer[ringBufferIndex][1] = getSquidPitch();
    }

    /** Alex's Mobs' {@code getRingBuffer}: the body's yaw or pitch {@code offset} ticks ago. */
    public float getRingBuffer(int offset, float partialTicks, boolean pitch) {
        int i = ringBufferIndex - offset & 63, j = ringBufferIndex - offset - 1 & 63, k = pitch ? 1 : 0;
        float prev = ringBuffer[j][k], now = ringBuffer[i][k];
        return rotlerp(prev, prev + (now - prev) * partialTicks, 10);
    }

    private static float rotlerp(float from, float to, float max) {
        float f = from + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - from), -max, max);
        return f < 0 ? f + 360 : f > 360 ? f - 360 : f;
    }

    /** The mantle ahead, the tentacles behind, each where the body pointed a little while ago. */
    private void updateParts() {
        float pitch = (float) Math.toRadians(getSquidPitch()) * .8F;
        place(mantle1, pitch, .9F, 0);
        place(mantle2, pitch, 1.6F, 0);
        place(mantle3, pitch, 2.45F, 0);
        place(tentacles1, pitch, -.8F, 0);
        place(tentacles2, pitch, -1.5F, 0);
        place(tentacles3, pitch, -2.3F, 5);
        place(tentacles4, pitch, -3.4F, 10);
        place(tentacles5, pitch, -5.4F, 15);
        place(tentacles6, pitch, -7.4F, 20);
    }

    private void place(EntityGiantSquidPart part, float pitch, float offset, int bufferOffset) {
        double x = part.posX, y = part.posY, z = part.posZ;
        double yaw = Math.toRadians(getRingBuffer(bufferOffset, 1, false)), flat = 1 - Math.abs(getSquidPitch() / 90);
        part.setPosition(
            posX + Math.sin(yaw) * flat * offset,
            posY + pitch * offset,
            posZ - Math.cos(yaw) * flat * offset);
        part.prevPosX = part.lastTickPosX = x;
        part.prevPosY = part.lastTickPosY = y;
        part.prevPosZ = part.lastTickPosZ = z;
    }

    /** How little water is over it, to ten blocks; more than that and it is under full pressure. */
    private float depressureLevel() {
        int above = 0;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        while (above < 10) {
            Material material = worldObj.getBlock(x, y + above, z)
                .getMaterial();
            if (material != Material.water && !material.isSolid()) break;
            above++;
        }
        return 1 - above / 10F;
    }

    /** In water it swims with drag, and holds its depth better while it hunts. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        motionX *= .9;
        motionY *= getAttackTarget() == null ? .6 : .9;
        motionZ *= .9;
        moveEntity(motionX, motionY, motionZ);
        MobLocomotion.updateSwimGait(this);
    }

    /** Its gait follows how far it swam, up and down too. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 8;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Blue", isBlue());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setBlue(tag.getBoolean("Blue"));
    }

    /** Alex's Mobs' giant squid {@code AIAvoidWhales}: it flees a cachalot within fifty blocks, faster when close. */
    private static final class AvoidWhalesGoal extends ModernGoal<EntityGiantSquid> {

        private EntityCachalotWhale whale;
        private int runDelay;

        AvoidWhalesGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater() || mob.isCollidedHorizontally || mob.isCaptured() || runDelay-- > 0) return false;
            EntityCachalotWhale closest = null;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityCachalotWhale.class, mob.boundingBox.expand(50, 50, 50))) {
                EntityCachalotWhale found = (EntityCachalotWhale) o;
                if (closest == null || found.getDistanceToEntity(mob) < closest.getDistanceToEntity(mob))
                    closest = found;
            }
            if (closest != null) {
                whale = closest;
                return true;
            }
            runDelay = 50 + random().nextInt(50);
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return whale != null && whale.isEntityAlive()
                && !mob.isCollidedHorizontally
                && mob.getDistanceToEntity(whale) < 60;
        }

        @Override
        public void stop() {
            whale = null;
        }

        @Override
        public void tick() {
            if (whale == null || !whale.isEntityAlive()) return;
            double dx = mob.posX - whale.posX, dy = mob.posY - whale.posY, dz = mob.posZ - whale.posZ,
                length = Math.sqrt(dx * dx + dy * dy + dz * dz), away = 12 + random().nextInt(5);
            if (length < 1.0E-4) return;
            navigation().moveTo(
                mob.posX + dx / length * away,
                mob.posY + dy / length * away,
                mob.posZ + dz / length * away,
                length < 20 ? 1.9F : 1.3F);
        }
    }

    /**
     * Alex's Mobs' giant squid {@code AIDeepwaterSwimming}: it swims to random water nearby, kept to the lower part of
     * deep water.
     */
    private static final class DeepwaterSwimmingGoal extends ModernGoal<EntityGiantSquid> {

        private int[] moveTo;

        DeepwaterSwimmingGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.riddenByEntity != null || mob.getAttackTarget() != null && !mob.isGrabbing() || !mob.isInWater())
                return false;
            if (!navigation().isDone() && random().nextInt(30) != 0) return false;
            moveTo = find();
            return moveTo != null;
        }

        private boolean water(int x, int y, int z) {
            return mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        private int[] find() {
            int fx = MathHelper.floor_double(mob.posX), fy = MathHelper.floor_double(mob.posY),
                fz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int x = fx + random().nextInt(16) - 8, y = fy + random().nextInt(32) - 16,
                    z = fz + random().nextInt(16) - 8;
                if (water(x, y, z)) return deeper(x, y, z);
            }
            return null;
        }

        private int[] deeper(int x, int y, int z) {
            int surface = y, floor = y;
            while (water(x, surface, z) && surface < 255) surface++;
            while (water(x, floor, z) && floor > 0) floor--;
            int depth = surface - floor;
            if (depth < 10) return new int[] { x, y, z };
            return new int[] { x, floor + 1 + random().nextInt((int) (depth * .4)), z };
        }

        @Override
        public void start() {
            navigation().moveTo(moveTo[0] + .5, moveTo[1] + .5, moveTo[2] + .5, 1.0D);
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation().isDone();
        }
    }

    /**
     * Alex's Mobs' giant squid {@code AIMelee}: it swims at its target, turning its back on it within fourteen blocks,
     * and grabs it once it can see it within seven.
     */
    private static final class MeleeGoal extends ModernGoal<EntityGiantSquid> {

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return mob.isInWater() && target != null && target.isEntityAlive();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double distance = mob.getDistanceToEntity(target);
            if (mob.canEntityBeSeen(target) && distance < 7) mob.setGrabbing(true);
            else navigation().moveTo(target.posX, target.posY, target.posZ, 1.0D);
            mob.flag(BACKING, distance < 14);
        }

        @Override
        public void stop() {
            mob.flag(BACKING, false);
            mob.setGrabbing(false);
        }
    }
}
