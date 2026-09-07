/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.DirectFlightNavigator;
import org.fentanylsolutions.mobrewind.common.entity.ai.EndergradeMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Always-flying chorus feeder and saddle mount. Watchers20=byte saddle,21=int bite ticks. */
public final class EntityEndergrade extends EntityAnimal implements IModernBabyGrowthAnimal {

    public static final float MAX_FLIGHT_PITCH = 45;
    public static final float MAX_FLIGHT_PITCH_STEP = 3;
    public float tartigradePitch, prevTartigradePitch, biteProgress, prevBiteProgress;
    private boolean hasItemTarget;
    private int lastPitchRenderTraceTick = -1;

    public EntityEndergrade(World world) {
        super(world);
        setSize(.95F, .85F);
        AccessorEntityLiving access = (AccessorEntityLiving) (Object) this;
        access.mobrewind$setMoveHelper(new EndergradeMoveHelper(this));
        access.mobrewind$setNavigator(new DirectFlightNavigator(this, world));
        tasks.addTask(0, new RiderGoal());
        tasks.addTask(1, new FlowerGoal());
        tasks.addTask(2, new EntityAIMate(this, 1.2) {

            @Override
            public boolean shouldExecute() {
                return getControllingPlayer() == null && super.shouldExecute();
            }
        });
        tasks.addTask(3, new TemptGoal());
        tasks.addTask(4, new WanderGoal());
        tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 10));
        tasks.addTask(5, new EntityAILookIdle(this));
        targetTasks.addTask(1, new ItemGoal());
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
        dataWatcher.addObject(21, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.15);
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public float getEyeHeight() {
        return height * .5F;
    }

    public boolean isSaddled() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setSaddled(boolean value) {
        dataWatcher.updateObject(20, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    public void bite() {
        dataWatcher.updateObject(21, Integer.valueOf(5));
    }

    public int getBiteTicks() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public boolean isFlying() {
        return true;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return EndergradeRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable parent) {
        return new EntityEndergrade(worldObj);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Saddled", isSaddled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSaddled(tag.getBoolean("Saddled"));
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.endergrade.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (isSaddled()) dropItem(Items.saddle, 1);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && held.getItem() == Items.saddle && !isSaddled()) {
            if (!worldObj.isRemote) {
                setSaddled(true);
                if (!player.capabilities.isCreativeMode) --held.stackSize;
            }
            return true;
        }
        if (org.fentanylsolutions.mobrewind.common.effect.ModEffects.ENDER_FLU != null
            && isPotionActive(org.fentanylsolutions.mobrewind.common.effect.ModEffects.ENDER_FLU)
            && isBreedingItem(held))
            return org.fentanylsolutions.mobrewind.common.event.EnderFluEvents.feed(player, this, true);
        if (super.interact(player)) return true;
        if (!isBreedingItem(held) && !player.isSneaking() && isSaddled() && riddenByEntity == null) {
            if (!worldObj.isRemote) player.mountEntity(this);
            return true;
        }
        return false;
    }

    public EntityPlayer getControllingPlayer() {
        if (!(riddenByEntity instanceof EntityPlayer)) return null;
        EntityPlayer player = (EntityPlayer) riddenByEntity;
        ItemStack held = player.getCurrentEquippedItem();
        return held != null && held.getItem() == ModItems.CHORUS_ON_A_STICK ? player : null;
    }

    @Override
    public double getMountedYOffset() {
        return height - .1 + .12 * Math.cos(limbSwing * .7) * .7 * Math.min(.25, limbSwingAmount);
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double angle = Math.toRadians(renderYawOffset);
        riddenByEntity.setPosition(
            posX + .25 * Math.sin(angle),
            posY + getMountedYOffset() + riddenByEntity.getYOffset(),
            posZ - .25 * Math.cos(angle));
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return false;
    }

    @Override
    public boolean canBeSteered() {
        return getControllingPlayer() != null;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        // The remote travel path deliberately does not extrapolate tracker motion. Maintain its
        // locomotion animation explicitly; legacy hurt status must not become a permanent gait.
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
        prevTartigradePitch = tartigradePitch;
        double vy = worldObj.isRemote ? posY - prevPosY : motionY;
        tartigradePitch = approachFlightPitch(tartigradePitch, vy);
        prevBiteProgress = biteProgress;
        int bite = getBiteTicks();
        if (bite > 0) {
            biteProgress = Math.min(5, biteProgress + 1);
            if (!worldObj.isRemote) dataWatcher.updateObject(21, Integer.valueOf(bite - 1));
        } else biteProgress = Math.max(0, biteProgress - 1);
        if (worldObj.isRemote && getDistanceSq(prevPosX, prevPosY, prevPosZ) > .005) {
            double angle = Math.toRadians(renderYawOffset);
            MobRewind.proxy.spawnEndergradeParticle(
                posX + (rand.nextDouble() - .5) * width,
                posY + .3,
                posZ + (rand.nextDouble() - .5) * width,
                .2 * Math.sin(angle),
                0,
                -.2 * Math.cos(angle));
        }
        if (ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " verticalMotion="
                + vy
                + " rawPitch="
                + -Math.toDegrees(vy * 3)
                + " bodyPitch="
                + tartigradePitch
                + " saddle="
                + isSaddled()
                + " rider="
                + (riddenByEntity != null)
                + " bite="
                + bite);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            return;
        }
        EntityPlayer rider = getControllingPlayer();
        // Gravity-free legacy movement clears onGround whenever requested Y is zero. Use actual
        // sole contact for a controlled mount, without adding gravity or a fake downward impulse.
        if (rider != null) onGround = motionY <= 0 && hasGroundSupport();
        float groundFriction = onGround ? worldObj.getBlock(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY - .01),
            MathHelper.floor_double(posZ)).slipperiness : .6F;
        // Sample before movement like modern travel: takeoff/landing may change onGround below.
        double dryDrag = rider == null ? .91 : riddenHorizontalDrag(onGround, groundFriction);
        if (rider != null) {
            getNavigator().clearPathEntity();
            if (rider.moveForward != 0 || rider.moveStrafing != 0) {
                rotationYaw = rider.rotationYaw;
                prevRotationYaw = renderYawOffset = rotationYawHead = rotationYaw;
                rotationPitch = rider.rotationPitch * .25F;
            }
            setSprinting(rider.moveForward != 0);
            float speed = (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()
                * (onGround ? .2F : .8F);
            if (rider.moveForward != 0) {
                // Modern LivingEntity uses ridden speed * .1 in air, then normalizes the complete
                // three-dimensional input. Applying ridden speed directly made all axes about 10x
                // too fast, and the velocity-derived body pose could rotate through entire circles.
                Vec3 impulse = riddenMovementImpulse(
                    rider.moveStrafing,
                    rider.moveForward,
                    rider.rotationPitch,
                    rotationYaw,
                    speed,
                    onGround,
                    groundFriction);
                motionX += impulse.xCoord;
                motionY += impulse.yCoord;
                motionZ += impulse.zCoord;
            }
            stepHeight = 1;
        }
        moveEntity(motionX, motionY, motionZ);
        if (rider != null) onGround = motionY <= 0 && hasGroundSupport();
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : dryDrag;
        motionX *= drag;
        motionZ *= drag;
        motionY *= isInWater() ? drag : .98;
        fallDistance = 0;
    }

    public static Vec3 riddenMovementImpulse(float strafe, float forward, float lookPitch, float yaw, float speed,
        boolean grounded) {
        return riddenMovementImpulse(strafe, forward, lookPitch, yaw, speed, grounded, .6F);
    }

    public static Vec3 riddenMovementImpulse(float strafe, float forward, float lookPitch, float yaw, float speed,
        boolean grounded, float groundFriction) {
        if (forward == 0) return Vec3.createVectorHelper(0, 0, 0);
        double vertical = -Math.sin(Math.toRadians(lookPitch)) * .35F;
        double length = Math.sqrt(strafe * strafe + vertical * vertical + forward * forward);
        float acceleration = grounded ? .21600002F / (groundFriction * groundFriction * groundFriction) : .1F;
        double scale = speed * acceleration / Math.max(1, length);
        double sin = Math.sin(Math.toRadians(yaw)), cos = Math.cos(Math.toRadians(yaw));
        return Vec3.createVectorHelper(
            (strafe * cos - forward * sin) * scale,
            vertical * scale,
            (forward * cos + strafe * sin) * scale);
    }

    public static double riddenHorizontalDrag(boolean grounded, float groundFriction) {
        return grounded ? groundFriction * .91F : .91F;
    }

    private boolean hasGroundSupport() {
        net.minecraft.util.AxisAlignedBB sole = boundingBox.copy();
        sole.maxY = sole.minY;
        sole.minY -= 1E-5;
        return !worldObj.getCollidingBoundingBoxes(this, sole)
            .isEmpty();
    }

    public static float approachFlightPitch(float previous, double verticalMotion) {
        // Preserve the source slope for ordinary flight; bounded linear interpolation (not angle
        // wrapping) keeps recoil, collisions and tracker corrections from flipping the model.
        float target = MathHelper
            .clamp_float((float) -Math.toDegrees(verticalMotion * 3), -MAX_FLIGHT_PITCH, MAX_FLIGHT_PITCH);
        return previous + MathHelper.clamp_float(target - previous, -MAX_FLIGHT_PITCH_STEP, MAX_FLIGHT_PITCH_STEP);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte event) {
        float limb = limbSwingAmount, previous = prevLimbSwingAmount;
        super.handleHealthUpdate(event);
        if (event == 2) {
            limbSwingAmount = limb;
            prevLimbSwingAmount = previous;
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        return (MobConfig.endergradeSpawnRolls <= 0 || rand.nextInt(MobConfig.endergradeSpawnRolls) == 0) && !worldObj
            .isAirBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY) - 1, MathHelper.floor_double(posZ))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 6;
    }

    private boolean routeOpen(double x, double y, double z) {
        return worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x, y, z),
            false) == null;
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && ticksExisted <= 1200
            && hasCustomNameTag()
            && getCustomNameTag().startsWith("EndergradeTrace"))
            MobRewind.LOG.info(
                "[ENDERGRADE17] {} side={} id={} tick={} {}",
                event,
                worldObj.isRemote ? "client" : "server",
                getEntityId(),
                ticksExisted,
                detail);
    }

    public void traceModelPitch(float interpolatedPitch, float finalBodyRadians, float partialTick) {
        if (!MobRewind.isDebugMode() || ticksExisted % 20 != 0 || lastPitchRenderTraceTick == ticksExisted) return;
        lastPitchRenderTraceTick = ticksExisted;
        trace(
            "MODEL_PITCH",
            "previous=" + prevTartigradePitch
                + " current="
                + tartigradePitch
                + " partial="
                + partialTick
                + " interpolated="
                + interpolatedPitch
                + " bodyWithGait="
                + Math.toDegrees(finalBodyRadians));
    }

    private final class RiderGoal extends EntityAIBase {

        RiderGoal() {
            setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            return getControllingPlayer() != null;
        }

        @Override
        public void startExecuting() {
            getNavigator().clearPathEntity();
        }
    }

    private final class TemptGoal extends EntityAIBase {

        private EntityPlayer player;

        TemptGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (isInLove() || hasItemTarget || getControllingPlayer() != null) return false;
            player = worldObj.getClosestPlayerToEntity(EntityEndergrade.this, 10);
            return player != null && isBreedingItem(player.getCurrentEquippedItem());
        }

        @Override
        public boolean continueExecuting() {
            return player != null && player.isEntityAlive()
                && getDistanceSqToEntity(player) < 100
                && isBreedingItem(player.getCurrentEquippedItem())
                && !isInLove()
                && !hasItemTarget
                && getControllingPlayer() == null;
        }

        @Override
        public void updateTask() {
            if (getDistanceSqToEntity(player) > 6.25)
                getMoveHelper().setMoveTo(player.posX, player.posY, player.posZ, 1.1);
            else getNavigator().clearPathEntity();
        }

        @Override
        public void resetTask() {
            player = null;
            getNavigator().clearPathEntity();
        }
    }

    private final class WanderGoal extends EntityAIBase {

        private Vec3 target;

        WanderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (hasItemTarget || isInLove() || getControllingPlayer() != null) return false;
            int radius = 1 + rand.nextInt(5);
            double angle = Math.toRadians(renderYawOffset) + 3.15 + rand.nextFloat() * (rand.nextBoolean() ? 1 : -1);
            int x = MathHelper.floor_double(posX - radius * Math.sin(angle)),
                z = MathHelper.floor_double(posZ + radius * Math.cos(angle));
            int y = MathHelper.floor_double(posY) + 2;
            while (y > 1 && worldObj.blockExists(x, y, z) && worldObj.isAirBlock(x, y, z)) --y;
            if (y <= 1) y = worldObj.provider.getAverageGroundLevel();
            y += 1 + rand.nextInt(6);
            target = Vec3.createVectorHelper(x + .5, y + .5, z + .5);
            return getDistanceSq(target.xCoord, target.yCoord, target.zCoord) > 6
                && routeOpen(target.xCoord, target.yCoord, target.zCoord);
        }

        @Override
        public void startExecuting() {
            getMoveHelper().setMoveTo(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        public boolean continueExecuting() {
            return target != null && !hasItemTarget
                && !isInLove()
                && getControllingPlayer() == null
                && getMoveHelper().isUpdating()
                && !isCollidedHorizontally
                && getDistanceSq(target.xCoord, target.yCoord, target.zCoord) > 2.4;
        }

        @Override
        public void resetTask() {
            target = null;
            getNavigator().clearPathEntity();
        }
    }

    private final class ItemGoal extends EntityAIBase {

        private EntityItem target;

        ItemGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (isInLove() || getHeldItem() != null
                || getControllingPlayer() != null
                || ridingEntity != null
                || ticksExisted % 10 != 0 && rand.nextInt(10) != 0) return false;
            double nearest = Double.MAX_VALUE;
            target = null;
            for (Object entry : worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(9, 9, 9))) {
                EntityItem item = (EntityItem) entry;
                double distance = getDistanceSqToEntity(item);
                if (!item.isDead && EndergradeRegistry.isFood(item.getEntityItem())
                    && distance < nearest
                    && routeOpen(item.posX, item.posY, item.posZ)) {
                    target = item;
                    nearest = distance;
                }
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            hasItemTarget = true;
            trace(
                "ITEM_TARGET",
                "id=" + target.getEntityId() + " pos=" + target.posX + "," + target.posY + "," + target.posZ);
        }

        @Override
        public boolean continueExecuting() {
            return target != null && !target.isDead
                && !isInLove()
                && getControllingPlayer() == null
                && getHeldItem() == null
                && getDistanceSqToEntity(target) < 256;
        }

        @Override
        public void updateTask() {
            if (!continueExecuting()) return;
            if (ticksExisted % 20 == 0) trace(
                "ITEM_APPROACH",
                "id=" + target.getEntityId()
                    + " distance="
                    + getDistanceSqToEntity(target)
                    + " visible="
                    + routeOpen(target.posX, target.posY, target.posZ));
            getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1);
            if (getDistanceSqToEntity(target) < 2 && routeOpen(target.posX, target.posY, target.posZ)) {
                ItemStack held = target.getEntityItem()
                    .copy();
                held.stackSize = 1;
                setCurrentItemOrArmor(0, held);
                ItemStack remaining = target.getEntityItem()
                    .copy();
                --remaining.stackSize;
                if (remaining.stackSize <= 0) target.setDead();
                else target.setEntityItemStack(remaining);
                bite();
                heal(5);
                playSound("mob.cat.eat", 1, 1);
                trace("EAT", "health=" + getHealth() + " remaining=" + remaining.stackSize);
                resetTask();
            }
        }

        @Override
        public void resetTask() {
            target = null;
            hasItemTarget = false;
            getNavigator().clearPathEntity();
        }
    }

    private final class FlowerGoal extends EntityAIBase {

        private int x, y, z, scan, waiting, cooldown;
        private boolean target;

        FlowerGoal() {
            setMutexBits(1);
        }

        private boolean allowed() {
            return !isChild() && !isInLove()
                && !hasItemTarget
                && getControllingPlayer() == null
                && worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean shouldExecute() {
            if (!allowed() || --cooldown > 0) return false;
            for (int checks = 0; checks < 512; checks++, scan++) {
                if (scan >= 65 * 65 * 17) {
                    scan = 0;
                    cooldown = 200;
                    return false;
                }
                int dx = alternating(scan / 17 % 65), dz = alternating(scan / (17 * 65)), dy = alternating(scan % 17);
                int bx = MathHelper.floor_double(posX) + dx, by = MathHelper.floor_double(posY) + dy,
                    bz = MathHelper.floor_double(posZ) + dz;
                if (worldObj.blockExists(bx, by, bz) && EndergradeRegistry.isFlower(worldObj.getBlock(bx, by, bz))) {
                    x = bx;
                    y = by;
                    z = bz;
                    target = true;
                    waiting = 0;
                    scan++;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return target && allowed()
                && worldObj.blockExists(x, y, z)
                && EndergradeRegistry.isFlower(worldObj.getBlock(x, y, z));
        }

        @Override
        public void updateTask() {
            if (!continueExecuting()) return;
            double dx = x + .5 - posX, dz = z + .5 - posZ;
            if (dx * dx + dz * dz >= 4 || Math.abs(posY - y) > 2) {
                getMoveHelper().setMoveTo(x + .5, y + .5, z + .5, 1);
                waiting = 0;
            } else {
                getNavigator().clearPathEntity();
                // MoveToBlockGoal requires per-tick updates: OG reached-target fixture breaks on tick21.
                if (++waiting >= 21) {
                    Block block = worldObj.getBlock(x, y, z);
                    BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(
                        x,
                        y,
                        z,
                        worldObj,
                        block,
                        worldObj.getBlockMetadata(x, y, z),
                        FakePlayerFactory.getMinecraft((WorldServer) worldObj));
                    if (!MinecraftForge.EVENT_BUS.post(event) && allowed()) {
                        bite();
                        worldObj.func_147480_a(x, y, z, true);
                        trace("FLOWER", "pos=" + x + "," + y + "," + z + " wait=" + waiting);
                    }
                    resetTask();
                    cooldown = 200;
                }
            }
        }

        @Override
        public void resetTask() {
            target = false;
            waiting = 0;
            getNavigator().clearPathEntity();
        }

        private int alternating(int n) {
            return n % 2 == 0 ? n / 2 : -(n + 1) / 2;
        }
    }
}
