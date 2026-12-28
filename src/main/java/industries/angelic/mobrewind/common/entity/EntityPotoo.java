/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.Arrays;
import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.entity.ai.BirdFlight;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' potoo: a dark forest bird that perches on the edge of a log or leaves, asleep all day, and flies about
 * at night snatching flies. Its eyes widen as the light fades, and in pitch dark it calls. It sits on a falconry glove.
 */
public final class EntityPotoo extends EntityAnimal implements FalconryBird, IModernBabyGrowthAnimal {

    /** On foot by path; in the air by path too, as Alex's Mobs' flying navigator. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER
        .whenever(EntityPotoo::isFlying, NavProfile.of(Free.flyer()));

    /** Alex's Mobs' potoo goals. */
    public static final Behavior<EntityPotoo> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityPotoo>targetSelector()
                    .add(
                        1,
                        "flies",
                        p -> new TargetGoals.NearestAttackable<>(p, NAV, EntityFly.class, 100, true, true, e -> true))
                    .build(),
                ModernGoals.<EntityPotoo>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, EntityPotoo::breedingFood, false))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(3, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(4, "perch", PerchGoal::new)
                    .add(5, "melee", MeleeGoal::new)
                    .add(6, "flyIdle", FlyIdleGoal::new)
                    .build(),
                ModernGoals.controls(mob -> mob.ridingEntity != null || mob.onGlove())))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController(this, 0.6F, false, true) in the air: facing its way, held up by its speed.
        .motor(
            SwitchMotor.flying(
                EntityPotoo::isFlying,
                FlightMotor.Profile.thrust(0.6F)
                    .facingTarget(false)
                    .withYSupport()))
        // It turns to face its perch, and sits the glove's way.
        .rotationOwnedByMobWhile(mob -> mob.isPerching() || mob.onGlove())
        .build();

    private static final int FLAGS = 20, PERCH_X = 21, PERCH_Y = 22, PERCH_Z = 23, PERCH_DIRECTION = 24,
        MOUTH_TICK = 25, BRIGHTNESS = 26, GLOVE = 27;
    private static final int FLAG_FLYING = 1, FLAG_PERCHING = 2, FLAG_SLEEPING = 4;
    /** Alex's Mobs' horizontal directions by 2D data value: south, west, north, east. */
    private static final int[][] SIDES = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };

    /** The light it has seen over the last 64 ticks, for its eyes. */
    public final float[] ringBuffer = new float[64];
    public float prevFlyProgress, flyProgress, prevMouthProgress, mouthProgress, prevPerchProgress, perchProgress;
    public int ringBufferIndex = -1;
    private int lastScreamTimestamp, perchCooldown = 100, timeFlying;

    public EntityPotoo(World world) {
        super(world);
        setSize(.6F, .8F);
    }

    /** Alex's Mobs' {@code insect_items}. */
    public static boolean breedingFood(ItemStack stack) {
        return stack != null && (stack.getItem() == ModItems.MAGGOT || stack.getItem() == ModItems.MOSQUITO_LARVA
            || stack.getItem() == ModItems.LEAFCUTTER_ANT_PUPA);
    }

    /** Alex's Mobs' {@code potoo_perches}: logs and leaves. */
    private boolean perchBlock(int x, int y, int z) {
        Block block = worldObj.getBlock(x, y, z);
        return block.isWood(worldObj, x, y, z) || block.isLeaves(worldObj, x, y, z);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(PERCH_X, 0);
        dataWatcher.addObject(PERCH_Y, -1);
        dataWatcher.addObject(PERCH_Z, 0);
        dataWatcher.addObject(PERCH_DIRECTION, 2);
        dataWatcher.addObject(MOUTH_TICK, 0);
        dataWatcher.addObject(BRIGHTNESS, 0);
        dataWatcher.addObject(GLOVE, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        byte b = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? b | bit : b & ~bit));
    }

    public boolean isFlying() {
        return flag(FLAG_FLYING);
    }

    public void setFlying(boolean flying) {
        if (flying && !AirTravel.canFly(this)) flying = false;
        if (!flying || !isChild()) flag(FLAG_FLYING, flying);
    }

    public boolean isPerching() {
        return flag(FLAG_PERCHING);
    }

    void setPerching(boolean perching) {
        flag(FLAG_PERCHING, perching);
    }

    public boolean isSleeping() {
        return flag(FLAG_SLEEPING);
    }

    private int[] perchPos() {
        int y = dataWatcher.getWatchableObjectInt(PERCH_Y);
        return y < 0 ? null
            : new int[] { dataWatcher.getWatchableObjectInt(PERCH_X), y, dataWatcher.getWatchableObjectInt(PERCH_Z) };
    }

    private void setPerchPos(int[] pos) {
        dataWatcher.updateObject(PERCH_X, pos == null ? 0 : pos[0]);
        dataWatcher.updateObject(PERCH_Y, pos == null ? -1 : pos[1]);
        dataWatcher.updateObject(PERCH_Z, pos == null ? 0 : pos[2]);
    }

    private int perchDirection() {
        return dataWatcher.getWatchableObjectInt(PERCH_DIRECTION) & 3;
    }

    public void openMouth(int duration) {
        dataWatcher.updateObject(MOUTH_TICK, duration);
        lastScreamTimestamp = ticksExisted;
    }

    @Override
    public EntityPlayer perchOwner() {
        Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(GLOVE));
        return e instanceof EntityPlayer ? (EntityPlayer) e : null;
    }

    /** Sitting on a falconry glove. */
    public boolean onGlove() {
        return dataWatcher.getWatchableObjectInt(GLOVE) >= 0;
    }

    private static boolean glove(EntityPlayer player) {
        return player.getHeldItem() != null && player.getHeldItem()
            .getItem() == ModItems.FALCONRY_GLOVE;
    }

    /** Swung off the glove, it flies off ahead; Alex's Mobs' potoo does nothing more when launched. */
    @Override
    public boolean launch(EntityPlayer player) {
        if (worldObj.isRemote || perchOwner() != player) return false;
        offGlove();
        double yaw = Math.toRadians(player.rotationYaw);
        setPosition(player.posX, player.posY + player.getEyeHeight() - height * .5, player.posZ);
        motionX = -Math.sin(yaw) * .5;
        motionZ = Math.cos(yaw) * .5;
        setFlying(true);
        return true;
    }

    private void offGlove() {
        dataWatcher.updateObject(GLOVE, -1);
    }

    /** Alex's Mobs' {@code rideTick} on a player: on the glove hand, turned half of 135 degrees out from the body. */
    private void positionOnGlove(EntityPlayer player) {
        double angle = Math.toRadians(player.renderYawOffset - 315);
        setPosition(
            player.posX + .6 * Math.sin(Math.PI + angle),
            player.boundingBox.minY + player.height * .45,
            player.posZ + .6 * Math.cos(angle));
        renderYawOffset = rotationYaw = MathHelper.wrapAngleTo180_float(player.rotationYaw - 67.5F);
        rotationYawHead = MathHelper.wrapAngleTo180_float(player.rotationYawHead - 67.5F);
        motionX = motionY = motionZ = 0;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityPotoo(worldObj);
    }

    /** With a falconry glove in hand, an adult hops onto it, if no bird is on it already. */
    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        if (isChild() || !glove(player) || FalconryBird.perchedOn(player) != null) return false;
        if (!worldObj.isRemote) {
            setFlying(false);
            setPerching(false);
            flag(FLAG_SLEEPING, false);
            dataWatcher.updateObject(GLOVE, player.getEntityId());
            positionOnGlove(player);
        }
        return true;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || onGlove() && source == DamageSource.fall) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getSourceOfDamage() instanceof EntityLivingBase) setPerching(false);
        return hurt;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.potoo.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    /** Alex's Mobs' loot: up to a feather, one more per looting level at most. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) entityDropItem(new ItemStack(Items.feather, count), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.POTOO_SPAWN_EGG);
    }

    /** Alex's Mobs': in the light, on leaves or a log. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.potooSpawnRolls <= 1 || rand.nextInt(MobConfig.potooSpawnRolls) == 0)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && (below.isLeaves(worldObj, x, y - 1, z) || below.isWood(worldObj, x, y - 1, z))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    /** How wide its pupils are: the light {@code bufferOffset} ticks ago. */
    public float getEyeScale(int bufferOffset, float partial) {
        float prev = ringBuffer[ringBufferIndex - bufferOffset - 1 & 63],
            now = ringBuffer[ringBufferIndex - bufferOffset & 63];
        return prev + (now - prev) * partial;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevPerchProgress = perchProgress;
        prevMouthProgress = mouthProgress;
        prevFlyProgress = flyProgress;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        perchProgress = MathHelper.clamp_float(perchProgress + (isPerching() ? 1 : -1), 0, 5);
        if (ringBufferIndex < 0) Arrays.fill(ringBuffer, 15);
        if (++ringBufferIndex == ringBuffer.length) ringBufferIndex = 0;
        ringBuffer[ringBufferIndex] = dataWatcher.getWatchableObjectInt(BRIGHTNESS);
        if (perchCooldown > 0) perchCooldown--;
        int mouth = dataWatcher.getWatchableObjectInt(MOUTH_TICK);
        mouthProgress = MathHelper.clamp_float(mouthProgress + (mouth > 0 ? 1 : -1), 0, 5);
        if (onGlove()) {
            EntityPlayer player = perchOwner();
            if (player != null) positionOnGlove(player);
        }
        if (worldObj.isRemote) return;
        if (mouth > 0) dataWatcher.updateObject(MOUTH_TICK, mouth - 1);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        dataWatcher.updateObject(BRIGHTNESS, worldObj.getBlockLightValue(x, y, z));
        if (onGlove()) {
            EntityPlayer player = perchOwner();
            if (player == null || !player.isEntityAlive() || !glove(player)) offGlove();
            setFlying(false);
            setPerching(false);
        }
        if (isFlying()) {
            if (!onGround && !isInWater()) motionY *= .6F;
            else if (grounded() && timeFlying > 20) setFlying(false);
            timeFlying++;
        } else timeFlying = 0;
        EntityLivingBase target = getAttackTarget();
        boolean hunting = target != null && target.isEntityAlive();
        flag(FLAG_SLEEPING, isPerching() && riddenByEntity == null && worldObj.isDaytime() && !hunting);
        int[] perch = perchPos();
        if (isPerching() && perch != null) {
            if (perchBlock(perch[0], perch[1], perch[2])
                && getDistanceSq(perch[0] + .5, perch[1] + .5, perch[2] + .5) <= 2.25) slideTowardsPerch();
            else setPerching(false);
        }
        // In the pitch dark it calls every two seconds; in the dusk, now and then.
        if (!isSleeping() && !hunting) {
            int since = ticksExisted - lastScreamTimestamp;
            float eyes = getEyeScale(10, 1);
            if (eyes == 0 && since > 40 || eyes < 7 && since > 300 && since % 300 == 0 && rand.nextInt(4) == 0) {
                openMouth(30);
                playSound("mobrewind:entity.potoo.call", getSoundVolume(), getSoundPitch());
            }
        }
    }

    /** It slides to the edge of its perch on the side it chose and faces the middle. */
    private void slideTowardsPerch() {
        int[] perch = perchPos();
        int[] side = SIDES[perchDirection()];
        double bx = perch[0] + .5, by = perch[1] + 1, bz = perch[2] + .5;
        double dx = bx + side[0] * .35F - posX, dy = by - posY, dz = bz + side[1] * .35F - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > 1.0E-6) {
            double step = (distance > 1 ? .25F : distance * .1F) / distance;
            motionX += dx * step;
            motionY += dy * step;
            motionZ += dz * step;
        }
        face(bx, bz);
    }

    private void face(double x, double z) {
        float yaw = (float) Math.toDegrees(-Math.atan2(x - posX, z - posZ));
        rotationYaw = rotationYawHead = renderYawOffset = yaw;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isFlying() && !AirTravel.canFly(this)) {
            setFlying(false);
            motionY = Math.min(0, motionY);
        }
        if (onGlove()) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (worldObj.isRemote || ridingEntity != null || !isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // No gravity while it flies, as Alex's Mobs'.
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        AirTravel.travel(this, drag, drag == .91F ? .98 : drag);
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    /** On the ground, or skimming it: what lets it land. */
    boolean grounded() {
        return onGround || BirdFlight.touchingGround(this);
    }

    /**
     * Alex's Mobs' {@code isValidPerchFromSide}: a log or leaves, open above, and open or not a full block on that
     * side.
     */
    boolean validPerch(int x, int y, int z, int direction) {
        int[] side = SIDES[direction & 3];
        int ox = x + side[0], oz = z + side[1];
        Block above = worldObj.getBlock(x, y + 1, z), beside = worldObj.getBlock(ox, y, oz);
        return perchBlock(x, y, z) && (!above.isNormalCube() || worldObj.isAirBlock(x, y + 1, z))
            && (!beside.isNormalCube() && !perchBlock(ox, y, oz) || worldObj.isAirBlock(ox, y, oz));
    }

    private boolean overWaterOrVoid() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 0 && worldObj.isAirBlock(x, y, z)) y--;
        return y <= 0 || worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid() || worldObj.getBlock(x, y, z) == Blocks.vine;
    }

    /** Alex's Mobs' {@code getToucanGround}: the top of the solid ground or water at a column, from its height. */
    private int groundY(int x, int z) {
        int y = MathHelper.floor_double(posY);
        while (y < 255 && worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid()) y++;
        while (y > 0 && !worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()
            && !worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid())
            y--;
        return y;
    }

    /** Alex's Mobs' {@code getBlockInViewAway}: a spot it can see five to nine blocks off, five to nine up. */
    private Vec3 inViewAway() {
        float radius = 5 + rand.nextInt(5), sign = rand.nextBoolean() ? 1 : -1;
        double angle = Math.toRadians(renderYawOffset) + 3.15F + rand.nextFloat() * sign;
        int x = MathHelper.floor_double(posX + radius * Math.sin(Math.PI + angle)),
            z = MathHelper.floor_double(posZ + radius * Math.cos(angle)), ground = groundY(x, z);
        int up = worldObj.getBlock(x, ground, z)
            .isLeaves(worldObj, x, ground, z) ? 1 + rand.nextInt(3) : 5 + rand.nextInt(5);
        Vec3 at = Vec3.createVectorHelper(x + .5, ground + up + .5, z + .5);
        return BirdFlight.clearLine(this, at.xCoord, at.yCoord, at.zCoord)
            && getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 1 ? at : null;
    }

    /** Alex's Mobs' {@code getBlockGrounding}: the solid ground straight below it, if it can see the spot over it. */
    private Vec3 grounding() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 1 && !worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()) y--;
        return BirdFlight.clearLine(this, x + .5, y + 1.5, z + .5) ? Vec3.createVectorHelper(x + .5, y - .5, z + .5)
            : null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Flying", isFlying());
        tag.setBoolean("Perching", isPerching());
        tag.setInteger("PerchDir", perchDirection());
        int[] perch = perchPos();
        if (perch != null) {
            tag.setInteger("PerchX", perch[0]);
            tag.setInteger("PerchY", perch[1]);
            tag.setInteger("PerchZ", perch[2]);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFlying(tag.getBoolean("Flying"));
        setPerching(tag.getBoolean("Perching"));
        dataWatcher.updateObject(PERCH_DIRECTION, tag.getInteger("PerchDir") & 3);
        if (tag.hasKey("PerchY"))
            setPerchPos(new int[] { tag.getInteger("PerchX"), tag.getInteger("PerchY"), tag.getInteger("PerchZ") });
    }

    /**
     * Alex's Mobs' {@code AIPerch}: now and then it finds the edge of a log or leaves near it, flies there, settles on
     * the edge and stays, asleep, all day, or for fifteen seconds at night.
     */
    private static final class PerchGoal extends ModernGoal<EntityPotoo> {

        private int[] perch;
        private int perchDirection = -1, perchingTime, runCooldown, pathRecalcTime;

        PerchGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean hunting() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public boolean canUse() {
            if (hunting() || mob.onGlove()) return false;
            if (runCooldown > 0) {
                runCooldown--;
                return false;
            }
            if (mob.isPerching() || mob.perchCooldown != 0 || random().nextInt(35) != 0) return false;
            perchingTime = 0;
            int[] known = mob.perchPos();
            if (known != null && mob.validPerch(known[0], known[1], known[2], mob.perchDirection())) {
                perch = known;
                perchDirection = mob.perchDirection();
            } else findPerch();
            runCooldown = 120 + random().nextInt(140);
            return perch != null && perchDirection >= 0;
        }

        /** The block under it, any side, or a log or leaves top within seven blocks, on any of its four sides. */
        private void findPerch() {
            perch = null;
            perchDirection = -1;
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY - .5),
                bz = MathHelper.floor_double(mob.posZ);
            int facing = MathHelper.floor_double(mob.rotationYaw * 4 / 360 + .5) & 3;
            for (int i = 0; i < 4; i++) {
                int direction = (facing + i) & 3;
                if (mob.validPerch(bx, by, bz, direction)) {
                    perch = new int[] { bx, by, bz };
                    perchDirection = direction;
                    return;
                }
            }
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(mob.posX) + random().nextInt(14) - 7,
                    y = MathHelper.floor_double(mob.posY) + 3,
                    z = MathHelper.floor_double(mob.posZ) + random().nextInt(14) - 7;
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 0 && mob.worldObj.isAirBlock(x, y, z)) y--;
                int direction = random().nextInt(4);
                if (mob.validPerch(x, y, z, direction)) {
                    perch = new int[] { x, y, z };
                    perchDirection = direction;
                    return;
                }
            }
        }

        @Override
        public void start() {
            pathRecalcTime = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return (perchingTime < 300 || mob.worldObj.isDaytime()) && !hunting()
                && mob.ridingEntity == null
                && !mob.onGlove();
        }

        @Override
        public void tick() {
            if (mob.isPerching()) {
                perchingTime++;
                navigation().stop();
                int[] at = mob.perchPos();
                int[] side = SIDES[mob.perchDirection()];
                double bx = at[0] + .5, by = at[1] + 1, bz = at[2] + .5;
                double distance = mob.getDistanceSq(bx + side[0] * .35F, by, bz + side[1] * .35F);
                if (perchingTime <= 10
                    || distance <= 2.3F && mob.validPerch(at[0], at[1], at[2], mob.perchDirection())) {
                    if (distance > 1) {
                        mob.slideTowardsPerch();
                        if (at[1] + 1.2F > mob.boundingBox.minY) mob.motionY += .2F;
                    }
                } else mob.setPerching(false);
            } else if (perch != null) {
                double cx = perch[0] + .5, cz = perch[2] + .5;
                if (mob.getDistanceSq(cx, perch[1] + .5, cz) > 100) mob.setFlying(true);
                double dx = cx - mob.posX, dz = cz - mob.posZ;
                if (dx * dx + dz * dz >= 1 && mob.isFlying()) {
                    if (pathRecalcTime <= 0) {
                        pathRecalcTime = random().nextInt(30) + 30;
                        navigation().moveTo(cx, perch[1] + 2.5F, cz, 1.0D);
                    }
                } else {
                    if (pathRecalcTime <= 0) {
                        pathRecalcTime = random().nextInt(30) + 30;
                        navigation().moveTo(cx, perch[1] + 1.5F, cz, 1.0D);
                    }
                    if (navigation().isDone()) moveControl().setWantedPosition(cx, perch[1] + 1.5F, cz, 1.0D);
                }
                int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY - .5),
                    bz = MathHelper.floor_double(mob.posZ);
                if (bx == perch[0] && by == perch[1] && bz == perch[2]) {
                    mob.motionX = mob.motionY = mob.motionZ = 0;
                    mob.setPerching(true);
                    mob.setFlying(false);
                    mob.setPerchPos(perch);
                    mob.dataWatcher.updateObject(PERCH_DIRECTION, perchDirection);
                    navigation().stop();
                    perch = null;
                } else mob.setPerching(false);
            }
            if (pathRecalcTime > 0) pathRecalcTime--;
        }

        @Override
        public void stop() {
            mob.setPerching(false);
            mob.perchCooldown = 120 + random().nextInt(1200);
            perch = null;
            perchDirection = -1;
        }
    }

    /**
     * Alex's Mobs' {@code AIMelee}: awake, it flies at its prey and snaps; anything half a block wide or less it
     * swallows whole.
     */
    private static final class MeleeGoal extends ModernGoal<EntityPotoo> {

        private int biteCooldown;

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return !mob.isSleeping() && mob.ridingEntity == null
                && !mob.onGlove()
                && target != null
                && target.isEntityAlive();
        }

        @Override
        public void tick() {
            if (biteCooldown > 0) biteCooldown--;
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            mob.setFlying(true);
            mob.setPerching(false);
            moveControl().setWantedPosition(target.posX, target.posY + target.height * .5, target.posZ, 1.5D);
            if (mob.getDistanceToEntity(target) >= 1.4F) return;
            if (biteCooldown == 0) {
                mob.openMouth(7);
                biteCooldown = 10;
            }
            if (mob.mouthProgress >= 4.5F) {
                target.attackEntityFrom(DamageSource.causeMobDamage(mob), 2);
                if (target.width <= .5F) target.setDead();
            }
        }
    }

    /**
     * Alex's Mobs' {@code AIFlyIdle} for the potoo: now and then it flies off to a spot it can see, and after ten
     * seconds aloft comes down to land.
     */
    private static final class FlyIdleGoal extends ModernGoal<EntityPotoo> {

        private double x, y, z;

        FlyIdleGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (mob.riddenByEntity != null || mob.isPerching()
                || target != null && target.isEntityAlive()
                || mob.ridingEntity != null
                || mob.onGlove()) return false;
            if (random().nextInt(45) != 0 && !mob.isFlying()) return false;
            Vec3 to = mob.timeFlying >= 200 && !mob.overWaterOrVoid() ? mob.grounding() : mob.inViewAway();
            if (to == null) return false;
            x = to.xCoord;
            y = to.yCoord;
            z = to.zCoord;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isFlying() && mob.getDistanceSq(x, y, z) > 5;
        }

        @Override
        public void start() {
            mob.setFlying(true);
            moveControl().setWantedPosition(x, y, z, 1.0D);
        }

        @Override
        public void tick() {
            moveControl().setWantedPosition(x, y, z, 1.0D);
            if (mob.isFlying() && mob.grounded() && mob.timeFlying > 10) mob.setFlying(false);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }
}
