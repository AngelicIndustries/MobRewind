/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' comb jelly: a glowing jelly of cold dark seas, blue, green or red, that drifts slowly from one spot of
 * open water to the next, tumbling as it goes. A water bucket scoops it up.
 */
public final class EntityCombJelly extends EntityWaterMob implements Bucketable {

    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' comb jelly has no goals: it drifts in its tick, here its one goal. */
    public static final Behavior<EntityCombJelly> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCombJelly>goalSelector()
                    .add(1, "drift", DriftGoal::new)
                    .build(),
                ModernGoals.controls()))
        // It turns a degree a tick, as Alex's Mobs' rotlerp; the drift launches it with that heading.
        .motor(AquaticMotor.of(1.0F, 1.0F))
        .build();

    private static final int VARIANT = 20, JELLY_PITCH = 21, FROM_BUCKET = 22, SCALE = 23;

    public float prevOnLandProgress, onLandProgress, prevJellyPitch;
    /**
     * 1.7.10 zeroes each motion under 0.005 before the AI runs; modern versions only under 0.003. The jelly's whole
     * drift
     * is that slow, so what modern versions would keep is put back for its AI.
     */
    private double keptX, keptY, keptZ;

    public EntityCombJelly(World world) {
        super(world);
        setSize(.65F, .8F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(JELLY_PITCH, 0F);
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
        dataWatcher.addObject(SCALE, 1F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, variant);
    }

    public float getJellyPitch() {
        return MathHelper.clamp_float(dataWatcher.getWatchableObjectFloat(JELLY_PITCH), -90, 90);
    }

    /** Its pitch on the server, unrounded by what is sent. */
    private float jellyPitch;

    private void setJellyPitch(float pitch) {
        jellyPitch = MathHelper.clamp_float(pitch, -90, 90);
        Entities.syncAngle(this, JELLY_PITCH, jellyPitch);
    }

    public float getJellyScale() {
        return dataWatcher.getWatchableObjectFloat(SCALE);
    }

    void setJellyScale(float scale) {
        dataWatcher
            .updateObject(SCALE, Float.isFinite(scale) && scale > 0 ? MathHelper.clamp_float(scale, .25F, 4) : 1);
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(3));
        setJellyScale(.8F + rand.nextFloat() * .4F);
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
    }

    /**
     * Alex's Mobs': in water two blocks deep, in the dark at night. Alex's Mobs checks the terrapin's spawn rolls here
     * by mistake; this uses its own.
     */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        float time = worldObj.getCelestialAngle(1);
        return (MobConfig.combJellySpawnRolls <= 1 || rand.nextInt(MobConfig.combJellySpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && worldObj.getBlockLightValue(x, y, z) <= 4
            && time > .27F
            && time <= .8F
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.comb_jelly.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    /** Up to two rainbow jellies, more with looting. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int jellies = rand.nextInt(3) + Math.round(looting * rand.nextFloat());
        if (jellies > 0) dropItem(industries.angelic.mobrewind.common.item.ModItems.RAINBOW_JELLY, jellies);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.COMB_JELLY_SPAWN_EGG);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.COMB_JELLY_BUCKET);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("BucketScale", getJellyScale());
        tag.setInteger("BucketVariantTag", getVariant());
        tag.setFloat("Health", getHealth());
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound tag = bucket.getTagCompound();
            if (tag.hasKey("BucketScale")) setJellyScale(tag.getFloat("BucketScale"));
            if (tag.hasKey("BucketVariantTag")) setVariant(tag.getInteger("BucketVariantTag"));
            if (tag.hasKey("Health")) setHealth(tag.getFloat("Health"));
        }
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    @Override
    public void onLivingUpdate() {
        keptX = motionX;
        keptY = motionY;
        keptZ = motionZ;
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        prevJellyPitch = getJellyPitch();
        onLandProgress = MathHelper.clamp_float(onLandProgress + (isInWater() ? -1 : 1), 0, 5);
        if (worldObj.isRemote || !isInWater()) return;
        // It tumbles with its speed across, a degree and a half for each hundredth, and rights itself half a degree a
        // tick; bumping into something lifts it.
        float pitch = jellyPitch + (float) ((Math.abs(motionX) + Math.abs(motionZ)) * 30);
        pitch -= MathHelper.clamp_float(pitch, -.5F, .5F);
        setJellyPitch(pitch);
        if (isCollidedHorizontally) motionY += .2F;
    }

    @Override
    protected void updateAITasks() {
        if (motionX == 0 && Math.abs(keptX) >= .003) motionX = keptX;
        if (motionY == 0 && Math.abs(keptY) >= .003) motionY = keptY;
        if (motionZ == 0 && Math.abs(keptZ) >= .003) motionZ = keptZ;
        super.updateAITasks();
    }

    /** In water it drifts with no gravity and much drag, as Alex's Mobs' travel; on land it flops down. */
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
        MobLocomotion.updateSwimGait(this);
    }

    /** Whether the middle of a block is in plain sight, or as good as. */
    boolean sees(int x, int y, int z) {
        Vec3 to = Vec3.createVectorHelper(x + .5, y + .5, z + .5);
        MovingObjectPosition hit = worldObj
            .func_147447_a(Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ), to, false, true, false);
        return hit == null || hit.hitVec.squareDistanceTo(to) <= 1;
    }

    /** How deep in water its body is, from its feet. */
    double waterHeight() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        int top = y;
        while (top < 255 && worldObj.getBlock(x, top, z)
            .getMaterial() == Material.water) top++;
        return top - posY;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setFloat("JellyScale", getJellyScale());
        tag.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        setJellyScale(tag.hasKey("JellyScale") ? tag.getFloat("JellyScale") : 1);
        setVariant(tag.getInteger("Variant"));
    }

    /**
     * Alex's Mobs' comb jelly tick: it drifts toward a spot of open water up to five blocks off, gently, turning a
     * degree a tick, and picks another now and then, once there or once it can't see it; near the surface it sinks.
     */
    private static final class DriftGoal extends ModernGoal<EntityCombJelly> {

        private int tx, ty = -1, tz;

        DriftGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private boolean water(int x, int y, int z) {
            return mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        @Override
        public void tick() {
            boolean none = ty < 0;
            if (none || random().nextInt(120) == 0
                || mob.getDistanceSq(tx + .5, ty + .5, tz + .5) < 5
                || mob.ticksExisted % 10 == 0 && !mob.sees(tx, ty, tz)) {
                int x = MathHelper.floor_double(mob.posX) + random().nextInt(10) - 5,
                    y = MathHelper.floor_double(mob.posY) + random().nextInt(6) - 3,
                    z = MathHelper.floor_double(mob.posZ) + random().nextInt(10) - 5;
                if (water(x, y, z) && water(x, y + 1, z)) {
                    tx = x;
                    ty = y;
                    tz = z;
                }
            }
            double motionY = mob.motionY;
            if (mob.waterHeight() < mob.height) {
                ty = -1;
                motionY -= .02;
            }
            if (ty < 0) {
                moveControl().launch(mob.motionX, motionY, mob.motionZ);
                return;
            }
            double dx = tx + .5 - mob.posX, dy = ty + .5 - mob.posY, dz = tz + .5 - mob.posZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            double push = distance < 1.0E-6 ? 0 : .004 / distance;
            moveControl().launch(mob.motionX + dx * push, motionY + dy * push, mob.motionZ + dz * push, yaw);
        }
    }
}
