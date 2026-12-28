/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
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
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' flying fish: a little ocean fish, schooling in one of three colours, that now and then leaps from the
 * water and glides a few blocks on its fins; hurt one and the whole school takes off. A water bucket scoops it up.
 */
public final class EntityFlyingFish extends EntityWaterMob implements Bucketable {

    /** Alex's Mobs' swimmer navigator. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' flying fish goals. */
    public static final Behavior<EntityFlyingFish> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityFlyingFish>goalSelector()
                    .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(2, "glide", GlideGoal::new)
                    .add(3, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(4, "swim", p -> new AnimalAIRandomSwimming<>(p, NAV, 1.0D, 12, 5))
                    .add(5, "flop", FlopGoal::new)
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1, 15).
        .motor(
            (fish, behavior) -> new SwitchMotor<>(
                fish,
                EntityFlyingFish::isGliding,
                AquaticMotor.<EntityFlyingFish>of(1.0F, 15.0F)
                    .create(fish, behavior),
                new FlightMotor(
                    fish,
                    FlightMotor.Profile.thrust(1)
                        .withTurnRate(15))))
        .build();

    private static final int GLIDING = 20, VARIANT = 21, FROM_BUCKET = 22, FISH_PITCH = 23;

    public float prevOnLandProgress, onLandProgress, prevFlyProgress, flyProgress, prevFishPitch;
    private int glideIn;

    public EntityFlyingFish(World world) {
        super(world);
        setSize(.6F, .4F);
        glideIn = rand.nextInt(75) + 50;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(GLIDING, (byte) 0);
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
        dataWatcher.addObject(FISH_PITCH, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isGliding() {
        return dataWatcher.getWatchableObjectByte(GLIDING) != 0;
    }

    void setGliding(boolean gliding) {
        dataWatcher.updateObject(GLIDING, (byte) (gliding ? 1 : 0));
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    private void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, variant);
    }

    /** Its body's pitch with its swim, turned nine degrees a tick; nose up as it glides. */
    public float getFishPitch() {
        return dataWatcher.getWatchableObjectFloat(FISH_PITCH);
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    /** A school shares its colour, as Alex's Mobs' {@code FlyingFishGroupData}. */
    private static final class School implements IEntityLivingData {

        final int variant;

        School(int variant) {
            this.variant = variant;
        }
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (!(data instanceof School)) data = new School(rand.nextInt(3));
        setVariant(((School) data).variant);
        super.onSpawnWithEgg(null);
        return data;
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    /** Alex's Mobs gives it the cod's sounds, which 1.7.10 lacks; it is as quiet as a squid. */
    @Override
    protected String getHurtSound() {
        return null;
    }

    @Override
    protected String getDeathSound() {
        return null;
    }

    @Override
    protected void fall(float distance) {}

    /** One flying fish, and now and then bone meal. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        dropItem(ModItems.FLYING_FISH, 1);
        if (rand.nextFloat() < .05F) entityDropItem(new ItemStack(Items.dye, 1, 15), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.FLYING_FISH_SPAWN_EGG);
    }

    /** In water two blocks deep. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.flyingFishSpawnRolls <= 1 || rand.nextInt(MobConfig.flyingFishSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.FLYING_FISH_BUCKET);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Variant", getVariant());
        tag.setFloat("Health", getHealth());
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound tag = bucket.getTagCompound();
            if (tag.hasKey("Variant")) setVariant(tag.getInteger("Variant"));
            if (tag.hasKey("Health")) setHealth(tag.getFloat("Health"));
        }
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    /** Hurt by something, it and every flying fish within fifteen blocks makes ready to leap. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getEntity() != null) {
            glideIn = 0;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityFlyingFish.class, boundingBox.expand(15, 7.5, 15)))
                ((EntityFlyingFish) o).glideIn = 0;
        }
        return hurt;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        prevFlyProgress = flyProgress;
        prevFishPitch = getFishPitch();
        boolean onLand = !isInWater() && onGround;
        onLandProgress = MathHelper.clamp_float(onLandProgress + (onLand ? 1 : -1), 0, 5);
        flyProgress = MathHelper.clamp_float(flyProgress + (isGliding() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        if (isGliding() && !isInWater() && motionY < 0) motionY *= .5;
        if (glideIn > 0) glideIn--;
        float pitch = (float) -Math.toDegrees(motionY * 3);
        if (isGliding()) pitch = -pitch;
        float now = getFishPitch();
        Entities.syncAngle(
            this,
            FISH_PITCH,
            now + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(pitch - now), -9, 9));
    }

    /** In water it swims with drag, sinking a little. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            // The tracker already interpolated this tick's position, including takeoff and re-entry.
            MobLocomotion.updateHorizontalGait(this);
            return;
        }
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .6;
        motionZ *= .9;
        if (getAttackTarget() == null) motionY -= .005;
        MobLocomotion.updateHorizontalGait(this);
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

    private boolean water(int x, int y, int z) {
        return worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        setVariant(tag.getInteger("Variant"));
    }

    /**
     * Alex's Mobs' flying fish {@code GlideGoal}: when ready, or now and then, it finds open air over the water it can
     * see and a spot a few blocks beyond, swims up, leaps and glides on toward it. Alex's Mobs' push sideways uses
     * the wrong axis and never pushes north or south; this one does.
     */
    private static final class GlideGoal extends ModernGoal<EntityFlyingFish> {

        private int[] surface, glide;

        GlideGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater() || mob.glideIn != 0 && random().nextInt(80) != 0) return false;
            int[] found = findSurface();
            if (found == null) return false;
            int[] to = findGlideTo(found);
            if (to == null) return false;
            surface = found;
            glide = to;
            mob.glideIn = 0;
            return true;
        }

        /** Air over water within eight blocks that it can see. */
        private int[] findSurface() {
            int fx = MathHelper.floor_double(mob.posX), fy = MathHelper.floor_double(mob.posY),
                fz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int x = fx + random().nextInt(16) - 8, y = fy, z = fz + random().nextInt(16) - 8;
                while (mob.water(x, y, z) && y < 255) y++;
                if (!mob.water(x, y, z) && mob.water(x, y - 1, z) && mob.sees(x, y, z)) return new int[] { x, y, z };
            }
            return null;
        }

        /** A spot over water two to nine blocks past the surface, away from it, that it can see. */
        private int[] findGlideTo(int[] surface) {
            double dx = surface[0] - MathHelper.floor_double(mob.posX),
                dz = surface[2] - MathHelper.floor_double(mob.posZ),
                dy = surface[1] - MathHelper.floor_double(mob.posY), length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-6) return null;
            for (double scale = random().nextDouble() * 8 + 1; scale > 2; scale--) {
                int x = surface[0] + (int) (dx / length * scale), z = surface[2] + (int) (dz / length * scale);
                if (!mob.water(x, surface[1], z) && mob.water(x, surface[1] - 1, z) && mob.sees(x, surface[1], z))
                    return new int[] { x, surface[1], z };
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return surface != null && glide != null && (!mob.onGround || mob.isInWater());
        }

        @Override
        public void stop() {
            surface = null;
            glide = null;
            mob.glideIn = random().nextInt(75) + 150;
            mob.setGliding(false);
        }

        @Override
        public void tick() {
            if (surface == null) return;
            double sx = surface[0] + .5, sy = surface[1] + .5, sz = surface[2] + .5;
            if (mob.isInWater() && mob.getDistanceSq(sx, sy, sz) > 3) {
                navigation().moveTo(sx, surface[1] + 1, sz, 1.2D);
                if (mob.isGliding()) stop();
                return;
            }
            navigation().stop();
            // The last swimmable path node is submerged. Swim the final fraction of a block before
            // launching so the leap does not spend several ticks losing speed to water drag.
            if (!mob.isGliding() && mob.isInWater() && surface[1] - mob.posY > .45D) {
                moveControl().setWantedPosition(sx, sy, sz, .6D);
                return;
            }
            if (!AirTravel.canFly(mob)) {
                stop();
                return;
            }
            double fx = glide[0] - surface[0], fz = glide[2] - surface[2], length = Math.sqrt(fx * fx + fz * fz);
            if (length < .2) {
                double yaw = Math.toRadians(mob.rotationYaw);
                fx = -Math.sin(yaw);
                fz = Math.cos(yaw);
                length = 1;
            }
            double up = 0;
            if (!mob.isGliding()) up = .4F + random().nextFloat() * .2F;
            else if (mob.isInWater() && mob.motionY <= 0) {
                stop();
                return;
            }
            // The original only applies the X projection of its push. Keep its mean magnitude across
            // headings (mean absolute cosine = 2/pi) while still allowing north/south glides.
            double push = .1 * (2 / Math.PI) / length;
            double mx = mob.motionX + fx * push, my = mob.motionY + up, mz = mob.motionZ + fz * push;
            moveControl().launch(mx, my, mz, (float) Math.toDegrees(Math.atan2(mz, mx)) - 90);
            mob.setGliding(true);
        }
    }

    /** Alex's Mobs' flying fish tick on dry land: now and then it flops, turning some other way. */
    private static final class FlopGoal extends ModernGoal<EntityFlyingFish> {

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
            if (!mob.onGround || mob.isInWater() || random().nextFloat() >= .05F) return;
            moveControl().launch(
                mob.motionX + (random().nextFloat() * 2 - 1) * .2F,
                mob.motionY + .5,
                mob.motionZ + (random().nextFloat() * 2 - 1) * .2F,
                random().nextFloat() * 360);
        }
    }
}
