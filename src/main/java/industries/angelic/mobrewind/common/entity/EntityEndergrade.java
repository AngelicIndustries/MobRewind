/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MoveToBlockGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.endergrade.EndergradeRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Always-flying chorus feeder and saddle mount. Watchers20=byte saddle,21=int bite ticks. */
public final class EntityEndergrade extends EntityAnimal implements IModernBabyGrowthAnimal {

    /** {@code DirectPathNavigator}: straight to where it is sent. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    public static final Behavior<EntityEndergrade> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityEndergrade>targetSelector()
                .add(1, "targetItems", ItemGoal::new)
                .build(),
            ModernGoals.<EntityEndergrade>goalSelector()
                .add(0, "ridden", RiddenGoal::new)
                .add(1, "breakFlowers", FlowerGoal::new)
                .add(2, "breed", p -> new BreedGoal<EntityEndergrade>(p, NAV, 1.2D) {

                    @Override
                    public void start() {
                        super.start();
                        mob.stopWandering = true;
                    }

                    @Override
                    public void stop() {
                        super.stop();
                        mob.stopWandering = false;
                    }
                })
                .add(
                    3,
                    "tempt",
                    p -> new TemptGoal<EntityEndergrade>(p, NAV, 1.1D, EndergradeRegistry::isBreedingFood, false) {

                        @Override
                        public void start() {
                            super.start();
                            mob.stopWandering = true;
                        }

                        @Override
                        public void stop() {
                            super.stop();
                            mob.stopWandering = false;
                        }
                    })
                .add(4, "randomFly", WanderGoal::new)
                .add(5, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            // A rider with a chorus on a stick flies it, from its travel.
            ModernGoals.controls(EntityEndergrade::isControlled)))
        // Its move control: FlightMoveController's push at a tenth, facing where it is sent, so a knock doesn't
        // turn it round.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(0.1F)
                    .facingCourse()))
        // A rider turns and pitches it from its travel.
        .rotationOwnedByMob()
        .headOwnedByMob()
        .build();

    public static final float MAX_FLIGHT_PITCH = 45;
    public static final float MAX_FLIGHT_PITCH_STEP = 3;
    public float tartigradePitch, prevTartigradePitch, biteProgress, prevBiteProgress;
    private boolean hasItemTarget;
    private boolean stopWandering;
    private int lastPitchRenderTraceTick = -1;

    public EntityEndergrade(World world) {
        super(world);
        setSize(.95F, .85F);
    }

    /** Whether a rider with a chorus on a stick flies it. */
    public boolean isControlled() {
        return getControllingPlayer() != null;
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
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.ENDERGRADE_SPAWN_EGG);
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
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (held != null && held.getItem() == Items.saddle && !isSaddled()) {
            if (!worldObj.isRemote) {
                setSaddled(true);
                if (!player.capabilities.isCreativeMode) --held.stackSize;
            }
            return true;
        }
        if (industries.angelic.mobrewind.common.effect.ModEffects.ENDER_FLU != null
            && isPotionActive(industries.angelic.mobrewind.common.effect.ModEffects.ENDER_FLU)
            && isBreedingItem(held))
            return industries.angelic.mobrewind.common.event.EnderFluEvents.feed(player, this, true);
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
            posY + getMountedYOffset() + MobLocomotion.riderOffset(riddenByEntity),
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
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : dryDrag;
        AirTravel.travel(this, drag, isInWater() ? drag : .98);
        if (rider != null) onGround = motionY <= 0 && hasGroundSupport();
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
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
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

    /** Not a goal of Alex's Mobs': while a rider flies it, its own goals give way. */
    private static final class RiddenGoal extends ModernGoal<EntityEndergrade> {

        RiddenGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isControlled();
        }
    }

    /** Where {@code getGroundPosition} lands: the ground below, or sea level over the void. */
    private int groundBelow(int x, int y, int z) {
        while (y > 1 && worldObj.isAirBlock(x, y, z)) --y;
        return y <= 1 ? worldObj.provider.getAverageGroundLevel() : y;
    }

    /**
     * Alex's Mobs' {@code EndergradeAIBreakFlowers}: a grown endergrade goes to a chorus flower or the like within 32
     * blocks, hovers within 2 blocks across and 2 up or down of it for a second and bites it off; as before, only where
     * mobs may grief and no one else stops the break.
     */
    private static final class FlowerGoal extends MoveToBlockGoal<EntityEndergrade> {

        private int idleAtFlowerTime;
        private boolean above;

        FlowerGoal(String path) {
            super(path, NAV, 1.0D, 32, 8);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && !mob.hasItemTarget && !mob.isControlled() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.hasItemTarget && super.canContinueToUse();
        }

        @Override
        public void stop() {
            idleAtFlowerTime = 0;
            mob.stopWandering = false;
        }

        @Override
        public double acceptedDistance() {
            return 2.0D;
        }

        @Override
        public void tick() {
            super.tick();
            mob.stopWandering = true;
            double dx = blockX - (int) mob.posX, dz = blockZ - (int) mob.posZ;
            if (dx * dx + dz * dz >= acceptedDistance() * acceptedDistance()) {
                above = false;
                ++tryTicks;
                moveControl().setWantedPosition(blockX + 0.5D, blockY + 0.5D, blockZ + 0.5D, 1.0D);
            } else {
                above = true;
                --tryTicks;
            }
            if (above && Math.abs(mob.posY - blockY) <= 2.0D) {
                lookControl().setLookAt(blockX + 0.5D, blockY, blockZ + 0.5D, 30, 30);
                if (idleAtFlowerTime >= 20) {
                    mob.bite();
                    breakFlower();
                    stop();
                } else++idleAtFlowerTime;
            }
        }

        @Override
        protected boolean isReachedTarget() {
            return above;
        }

        private void breakFlower() {
            World world = mob.worldObj;
            if (!world.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) return;
            BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(
                blockX,
                blockY,
                blockZ,
                world,
                world.getBlock(blockX, blockY, blockZ),
                world.getBlockMetadata(blockX, blockY, blockZ),
                FakePlayerFactory.getMinecraft((WorldServer) world));
            if (MinecraftForge.EVENT_BUS.post(event)) return;
            world.func_147480_a(blockX, blockY, blockZ, true);
            mob.trace("FLOWER", "pos=" + blockX + "," + blockY + "," + blockZ);
        }

        @Override
        protected boolean isValidTarget(World world, int x, int y, int z) {
            return EndergradeRegistry.isFlower(world.getBlock(x, y, z));
        }
    }

    /**
     * Its {@code RandomFlyGoal}: when nothing else holds it, it floats to a spot it can see 1 to 5 blocks behind its
     * heading, 1 to 6 above the ground there.
     */
    private static final class WanderGoal extends ModernGoal<EntityEndergrade> {

        private int[] target;

        WanderGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.stopWandering || mob.hasItemTarget || mob.isControlled()) return false;
            if (moveControl().hasWanted() && target != null) return false;
            target = pick();
            if (target != null) want();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && !mob.stopWandering
                && !mob.hasItemTarget
                && distanceSq() > 2.4D
                && moveControl().hasWanted()
                && !mob.isCollidedHorizontally;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public void tick() {
            if (target == null) target = pick();
            if (target == null) return;
            want();
            if (distanceSq() < 2.5D) target = null;
        }

        private void want() {
            moveControl().setWantedPosition(target[0] + 0.5D, target[1] + 0.5D, target[2] + 0.5D, 1.0D);
        }

        private double distanceSq() {
            return mob.getDistanceSq(target[0] + 0.5D, target[1] + 0.5D, target[2] + 0.5D);
        }

        private int[] pick() {
            float radius = 1 + random().nextInt(5);
            float neg = random().nextBoolean() ? 1.0F : -1.0F;
            float angle = (float) Math.PI / 180F * mob.renderYawOffset + 3.15F + random().nextFloat() * neg;
            int x = MathHelper.floor_double(mob.posX + radius * MathHelper.sin((float) Math.PI + angle));
            int z = MathHelper.floor_double(mob.posZ + radius * MathHelper.cos(angle));
            int y = mob.groundBelow(x, MathHelper.floor_double(mob.posY + 2.0D), z) + 1 + random().nextInt(6);
            return mob.routeOpen(x + 0.5D, y + 0.5D, z + 0.5D) && mob.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) > 6.0D
                ? new int[] { x, y, z }
                : null;
        }
    }

    /**
     * Alex's Mobs' {@code EndergradeAITargetItems}: with nothing in its mouth and no rider on it, it looks with one
     * chance in ten a check and every half second for its food within 9 blocks, floats to it and eats one, healing 5.
     */
    private static final class ItemGoal extends ModernGoal<EntityEndergrade> {

        private EntityItem target;

        ItemGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || mob.isControlled() || mob.getHeldItem() != null) return false;
            if ((mob.worldObj.getTotalWorldTime() + mob.getEntityId()) % 10L != 0L
                && (mob.getAge() >= 100 || random().nextInt(10) != 0)) return false;
            double x = mob.posX + 0.5D, y = mob.posY + 0.5D, z = mob.posZ + 0.5D, nearest = Double.MAX_VALUE;
            target = null;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 9, y - 9, z - 9, x + 9, y + 9, z + 9))) {
                EntityItem item = (EntityItem) o;
                double distance = mob.getDistanceSqToEntity(item);
                if (!item.isDead && EndergradeRegistry.isFood(item.getEntityItem()) && distance < nearest) {
                    target = item;
                    nearest = distance;
                }
            }
            if (target == null) return false;
            mob.stopWandering = true;
            mob.hasItemTarget = true;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return moveControl().hasWanted();
        }

        @Override
        public void start() {
            moveControl().setWantedPosition(target.posX, target.posY, target.posZ, 1.0D);
            mob.trace("ITEM_TARGET", "id=" + target.getEntityId());
        }

        @Override
        public void tick() {
            if (target == null || target.isDead) {
                stop();
                return;
            }
            moveControl().setWantedPosition(target.posX, target.posY, target.posZ, 1.0D);
            if (mob.getDistanceSqToEntity(target) < 2.0D && mob.getHeldItem() == null) {
                ItemStack held = target.getEntityItem()
                    .copy();
                held.stackSize = 1;
                mob.bite();
                mob.setCurrentItemOrArmor(0, held);
                mob.heal(5);
                mob.playSound("mob.cat.eat", 1, 1);
                ItemStack remaining = target.getEntityItem()
                    .copy();
                if (--remaining.stackSize <= 0) target.setDead();
                else target.setEntityItemStack(remaining);
                mob.trace("EAT", "health=" + mob.getHealth() + " remaining=" + remaining.stackSize);
                stop();
            }
        }

        @Override
        public void stop() {
            target = null;
            mob.hasItemTarget = false;
            mob.stopWandering = false;
        }
    }
}
