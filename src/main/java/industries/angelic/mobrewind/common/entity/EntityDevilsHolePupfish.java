/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIRandomSwimming;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' Devils Hole pupfish: a tiny blue fish living in one cave pool in the world, the {@link PupfishChunk}.
 * It nibbles moss, now and then turning up a slime ball, and pairs chase each other about; a pair that has fed well
 * leaves a young one after the chase. A water bucket scoops it up.
 * <p>
 * Alex's Mobs never resets a pair's breeding when the partner is gone, and a missing partner crashes the chase; here
 * the young needs both.
 */
public final class EntityDevilsHolePupfish extends EntityWaterMob implements Bucketable {

    /** Alex's Mobs' {@code WaterBoundPathNavigation}. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' pupfish goals; its flopping on land, done in its tick there, is a goal so it can turn. */
    public static final Behavior<EntityDevilsHolePupfish> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityDevilsHolePupfish>goalSelector()
                    .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(2, "eatMoss", EatMossGoal::new)
                    .add(3, "chase", ChaseGoal::new)
                    .add(4, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(5, "swim", p -> new AnimalAIRandomSwimming<>(p, NAV, 1.0D, 12, 5))
                    .add(6, "flop", FlopGoal::new)
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1, 15).
        .motor(AquaticMotor.of(1.0F, 15.0F))
        .build();

    private static final int FROM_BUCKET = 20, SCALE = 21, FEEDING_TIME = 22, BABY_AGE = 23, FEED_X = 24, FEED_Y = 25,
        FEED_Z = 26, PITCH = 27;

    public float prevOnLandProgress, onLandProgress, prevFeedProgress, feedProgress, prevPupfishPitch;
    private EntityDevilsHolePupfish chasePartner;
    private int chaseTime, chaseCooldown, maxChaseTime = 300;
    private boolean chaseDriver, breedNextChase;

    public EntityDevilsHolePupfish(World world) {
        super(world);
        setSize(.6F, .4F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
        dataWatcher.addObject(SCALE, 1F);
        dataWatcher.addObject(FEEDING_TIME, 0);
        dataWatcher.addObject(BABY_AGE, 0);
        dataWatcher.addObject(FEED_X, 0);
        dataWatcher.addObject(FEED_Y, -1);
        dataWatcher.addObject(FEED_Z, 0);
        dataWatcher.addObject(PITCH, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.34F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public float getPupfishScale() {
        return dataWatcher.getWatchableObjectFloat(SCALE);
    }

    public void setPupfishScale(float scale) {
        dataWatcher.updateObject(SCALE, MathHelper.clamp_float(scale, .1F, 4F));
        resize();
    }

    private void resize() {
        float scale = getPupfishScale();
        if (Math.abs(width - .6F * scale) < 1E-6F) return;
        double x = posX, y = posY, z = posZ;
        setSize(.6F * scale, .4F * scale);
        setPosition(x, y, z);
    }

    public int getFeedingTime() {
        return dataWatcher.getWatchableObjectInt(FEEDING_TIME);
    }

    private void setFeedingTime(int ticks) {
        dataWatcher.updateObject(FEEDING_TIME, ticks);
    }

    /** The moss block it feeds on, or null. */
    public int[] getFeedingPos() {
        int y = dataWatcher.getWatchableObjectInt(FEED_Y);
        return y < 0 ? null
            : new int[] { dataWatcher.getWatchableObjectInt(FEED_X), y, dataWatcher.getWatchableObjectInt(FEED_Z) };
    }

    private void setFeedingPos(int[] pos) {
        dataWatcher.updateObject(FEED_X, pos == null ? 0 : pos[0]);
        dataWatcher.updateObject(FEED_Y, pos == null ? -1 : pos[1]);
        dataWatcher.updateObject(FEED_Z, pos == null ? 0 : pos[2]);
    }

    /** Its body's pitch: with its swim, or toward the moss it nibbles. */
    public float getPupfishPitch() {
        return dataWatcher.getWatchableObjectFloat(PITCH);
    }

    public int getBabyAge() {
        return dataWatcher.getWatchableObjectInt(BABY_AGE);
    }

    public void setBabyAge(int age) {
        dataWatcher.updateObject(BABY_AGE, age);
    }

    @Override
    public boolean isChild() {
        return getBabyAge() < 0;
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    /** Whether it is chasing or being chased, for tests. */
    public boolean isChasing() {
        return chasePartner != null;
    }

    /** A block in {@link MobConfig#pupfishEatables}, "block[@meta]". */
    static boolean moss(Block block, int meta) {
        Object name = Block.blockRegistry.getNameForObject(block);
        if (name == null) return false;
        for (String match : MobConfig.pupfishEatables) {
            String[] split = match.trim()
                .split("@");
            if (split[0].equals(name) && (split.length < 2 || Integer.parseInt(split[1]) == meta)) return true;
        }
        return false;
    }

    boolean moss(int x, int y, int z) {
        return moss(worldObj.getBlock(x, y, z), worldObj.getBlockMetadata(x, y, z));
    }

    /** In water under a cave roof, as Alex's Mobs' {@code isInCave}. */
    static boolean inCave(World world, int x, int y, int z) {
        while (y < world.getHeight() && world.getBlock(x, y, z)
            .getMaterial() == Material.water) y++;
        return SpawnTerrain.covered(world, x, y, z, 1);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setPupfishScale(.65F + rand.nextFloat() * .35F);
        return super.onSpawnWithEgg(data);
    }

    /** In cave water, and only in the pupfish chunk unless {@link MobConfig#restrictPupfishSpawns} is off. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.devilsHolePupfishSpawnRolls <= 1 || rand.nextInt(MobConfig.devilsHolePupfishSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && inCave(worldObj, x, y, z)
            && (!MobConfig.restrictPupfishSpawns || PupfishChunk.contains(worldObj, x, z))
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 6;
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag() && !isChild();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.devils_hole_pupfish.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.devils_hole_pupfish.hurt";
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.DEVILS_HOLE_PUPFISH_SPAWN_EGG);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.DEVILS_HOLE_PUPFISH_BUCKET);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("BucketScale", getPupfishScale());
        tag.setInteger("BabyAge", getBabyAge());
        tag.setFloat("Health", getHealth());
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound tag = bucket.getTagCompound();
            if (tag.hasKey("BucketScale")) setPupfishScale(tag.getFloat("BucketScale"));
            if (tag.hasKey("BabyAge")) setBabyAge(tag.getInteger("BabyAge"));
            if (tag.hasKey("Health")) setHealth(tag.getFloat("Health"));
        }
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    /** Out of water it lasts half a minute, twice a squid's time. */
    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        if (isEntityAlive() && isInsideOfMaterial(Material.water)) setAir(600);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        resize();
        prevOnLandProgress = onLandProgress;
        prevFeedProgress = feedProgress;
        prevPupfishPitch = getPupfishPitch();
        onLandProgress = MathHelper.clamp_float(onLandProgress + (isInWater() ? -1 : 1), 0, 5);
        feedProgress = MathHelper.clamp_float(feedProgress + (getFeedingTime() > 0 ? 1 : -1), 0, 5);
        int[] feeding = getFeedingPos();
        if (worldObj.isRemote) {
            if (feeding != null && getFeedingTime() > 0) nibble(feeding);
            return;
        }
        if (chaseCooldown > 0) chaseCooldown--;
        if (isChild()) setBabyAge(getBabyAge() + 1);
        float pitch = (float) -Math.toDegrees(motionY * 2.2F);
        if (feeding != null && getFeedingTime() > 0) {
            double dx = feeding[0] + .5 - posX, dy = feeding[1] + .5 - posY, dz = feeding[2] + .5 - posZ;
            pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        }
        Entities.syncAngle(this, PITCH, pitch);
    }

    /** Bits of the moss fly from its mouth. */
    private void nibble(int[] feeding) {
        Block block = worldObj.getBlock(feeding[0], feeding[1], feeding[2]);
        if (rand.nextInt(2) != 0 || block.getMaterial() == Material.air) return;
        double yaw = Math.toRadians(rotationYaw), pitch = Math.toRadians(getPupfishPitch()),
            reach = .4 * getPupfishScale();
        double mx = posX - Math.sin(yaw) * Math.cos(pitch) * reach, my = posY + height * .5 - Math.sin(pitch) * reach,
            mz = posZ + Math.cos(yaw) * Math.cos(pitch) * reach;
        String particle = "blockcrack_" + Block.getIdFromBlock(block)
            + "_"
            + worldObj.getBlockMetadata(feeding[0], feeding[1], feeding[2]);
        for (int i = 4 + rand.nextInt(2); i > 0; i--) worldObj.spawnParticle(
            particle,
            mx,
            my,
            mz,
            rand.nextGaussian() * .02,
            .1F + rand.nextFloat() * .2F,
            rand.nextGaussian() * .02);
    }

    /** In water it swims with drag, sinking a little. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .6;
        motionZ *= .9;
        motionY -= .005;
        MobLocomotion.updateSwimGait(this);
    }

    /** Whether nothing but the block itself is between its eyes and the middle of the block. */
    boolean sees(int x, int y, int z) {
        MovingObjectPosition hit = worldObj.func_147447_a(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x + .5, y + .5, z + .5),
            false,
            true,
            false);
        return hit == null || hit.blockX == x && hit.blockY == y && hit.blockZ == z;
    }

    private void spawnYoung() {
        EntityDevilsHolePupfish young = new EntityDevilsHolePupfish(worldObj);
        young.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
        young.setPupfishScale(.65F + rand.nextFloat() * .35F);
        young.setBabyAge(-24000);
        worldObj.spawnEntityInWorld(young);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setBoolean("BreedNextChase", breedNextChase);
        tag.setFloat("PupfishScale", getPupfishScale());
        tag.setInteger("BabyAge", getBabyAge());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        breedNextChase = tag.getBoolean("BreedNextChase");
        if (tag.hasKey("PupfishScale")) setPupfishScale(tag.getFloat("PupfishScale"));
        setBabyAge(tag.getInteger("BabyAge"));
    }

    /**
     * Alex's Mobs' pupfish {@code ChaseGoal}: every few seconds it pairs with the nearest pupfish not already paired,
     * and for up to half a minute one chases the other, now and then trading roles. A pair that has fed well leaves a
     * young one when the chase ends.
     */
    private static final class ChaseGoal extends ModernGoal<EntityDevilsHolePupfish> {

        private int executionCooldown = 50;

        ChaseGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater() || mob.chaseTime > mob.maxChaseTime || mob.chaseCooldown > 0) return false;
            if (mob.chasePartner != null && mob.chasePartner.isEntityAlive()) return true;
            if (executionCooldown > 0) {
                executionCooldown--;
                return false;
            }
            executionCooldown = 50 + random().nextInt(50);
            EntityDevilsHolePupfish nearest = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityDevilsHolePupfish.class, mob.boundingBox.expand(10, 8, 10))) {
                EntityDevilsHolePupfish other = (EntityDevilsHolePupfish) o;
                if (other == mob || other.chasePartner != null || other.chaseCooldown > 0) continue;
                double d = mob.getDistanceSqToEntity(other);
                if (d < best) {
                    best = d;
                    nearest = other;
                }
            }
            if (nearest == null) return false;
            mob.chasePartner = nearest;
            nearest.chasePartner = mob;
            mob.chaseDriver = true;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.chasePartner != null && mob.chasePartner.isEntityAlive() && mob.chaseTime < mob.maxChaseTime;
        }

        @Override
        public void start() {
            mob.chaseDriver = !mob.chasePartner.chaseDriver;
            mob.chaseTime = 0;
            mob.maxChaseTime = 600;
        }

        @Override
        public void stop() {
            mob.chaseTime = 0;
            mob.chaseCooldown = 100 + random().nextInt(100);
            executionCooldown = 50 + random().nextInt(20);
            EntityDevilsHolePupfish partner = mob.chasePartner;
            if (mob.breedNextChase && partner != null && partner.isEntityAlive()) {
                mob.spawnYoung();
                partner.breedNextChase = false;
                mob.breedNextChase = false;
            }
            mob.chasePartner = null;
        }

        @Override
        public void tick() {
            mob.chaseTime++;
            EntityDevilsHolePupfish partner = mob.chasePartner;
            if (partner == null) return;
            float chaserSpeed = 1.2F + random().nextFloat() * .45F, chasedSpeed = .2F + chaserSpeed * .7F;
            if (mob.chaseDriver) {
                navigation()
                    .moveTo(partner.posX, partner.boundingBox.minY + partner.height * .5, partner.posZ, chaserSpeed);
                if (random().nextInt(50) == 0) {
                    mob.chaseDriver = false;
                    partner.chaseDriver = true;
                }
                return;
            }
            Vec3 away = Vec3
                .createVectorHelper(
                    mob.posX + random().nextFloat() - .5 - partner.posX,
                    mob.posY + random().nextFloat() - .5 - partner.posY,
                    mob.posZ + random().nextFloat() - .5 - partner.posZ)
                .normalize();
            double reach = 2 + random().nextFloat() * 2;
            navigation().moveTo(
                mob.posX + away.xCoord * reach,
                mob.posY + away.yCoord * reach,
                mob.posZ + away.zCoord * reach,
                chasedSpeed);
        }
    }

    /**
     * Alex's Mobs' pupfish {@code EatMossGoal}: every ten to seventeen seconds it looks for moss it can see nearby,
     * mostly below it, swims to it and nibbles for a few seconds. Then a third of the time it turns up a slime ball,
     * and a third of the time, if grown, it is ready to breed after its next chase.
     */
    private static final class EatMossGoal extends ModernGoal<EntityDevilsHolePupfish> {

        private int[] destination;
        private int runDelay = 70, maxFeedTime = 200;

        EatMossGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater()) return false;
            if (runDelay > 0) {
                runDelay--;
                return false;
            }
            runDelay = 200 + random().nextInt(150);
            destination = search();
            return destination != null;
        }

        @Override
        public boolean canContinueToUse() {
            return destination != null && mob.moss(destination[0], destination[1], destination[2])
                && mob.getDistanceSq(destination[0] + .5, destination[1] + .5, destination[2] + .5) < 16 * 16;
        }

        @Override
        public void start() {
            maxFeedTime = 60 + random().nextInt(60);
        }

        @Override
        public void stop() {
            mob.setFeedingPos(null);
            destination = null;
            mob.setFeedingTime(0);
        }

        @Override
        public void tick() {
            if (destination == null) return;
            double x = destination[0] + .5, y = destination[1] + .5, z = destination[2] + .5;
            navigation().moveTo(x, y, z, 1.0D);
            if (mob.getDistanceSq(x, y, z) >= 1.15F) {
                mob.setFeedingPos(null);
                return;
            }
            mob.setFeedingPos(destination);
            double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ,
                length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length > 1.0E-4) {
                mob.motionX += dx / length * .1;
                mob.motionY += dy / length * .1;
                mob.motionZ += dz / length * .1;
            }
            moveControl().face(
                (float) Math.toDegrees(Math.atan2(dz, dx)) - 90,
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            mob.setFeedingTime(mob.getFeedingTime() + 1);
            if (mob.getFeedingTime() <= maxFeedTime) return;
            destination = null;
            if (random().nextInt(3) == 0) {
                EntityItem slime = mob.entityDropItem(new ItemStack(Items.slime_ball), 0);
                if (slime != null) {
                    slime.motionX *= .2;
                    slime.motionY *= .2;
                    slime.motionZ *= .2;
                }
            }
            if (random().nextInt(3) == 0 && !mob.isChild()) mob.breedNextChase = true;
        }

        /** Nearest first, in rings out to sixteen blocks, from nine below to one above. */
        private int[] search() {
            int fx = MathHelper.floor_double(mob.posX), fy = MathHelper.floor_double(mob.posY),
                fz = MathHelper.floor_double(mob.posZ);
            for (int dy = -8; dy <= 2; dy++)
                for (int ring = 0; ring < 16; ring++) for (int dx = 0; dx <= ring; dx = dx > 0 ? -dx : 1 - dx)
                    for (int dz = dx < ring && dx > -ring ? ring : 0; dz <= ring; dz = dz > 0 ? -dz : 1 - dz) {
                        int x = fx + dx, y = fy + dy - 1, z = fz + dz;
                        if (mob.moss(x, y, z) && mob.sees(x, y, z)) return new int[] { x, y, z };
                    }
            return null;
        }
    }

    /** Alex's Mobs' pupfish tick on dry land: it flops about, turning some other way. */
    private static final class FlopGoal extends ModernGoal<EntityDevilsHolePupfish> {

        FlopGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return mob.onGround && !mob.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!mob.onGround || mob.isInWater() || random().nextFloat() >= .5F) return;
            moveControl().launch(
                mob.motionX + (random().nextFloat() * 2 - 1) * .2F,
                mob.motionY + .5,
                mob.motionZ + (random().nextFloat() * 2 - 1) * .2F,
                random().nextFloat() * 360);
        }
    }
}
