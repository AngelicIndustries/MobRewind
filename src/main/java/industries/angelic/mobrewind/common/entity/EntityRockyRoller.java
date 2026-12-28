/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' rocky roller: a stony cave dweller that curls into a ball and rolls at villagers and players, hurting
 * and tossing what it rolls over. Rolling into a wall while angry it sets off an earthquake that shakes those about it
 * and, under a roof where mobs may grief, brings sand and gravel down. Hitting it while it stands still hurts the
 * hitter. It now and then rolls down a drop on its own.
 */
public final class EntityRockyRoller extends EntityMob {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' rocky roller goals. While it rolls, the roll steers it. */
    public static final Behavior<EntityRockyRoller> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityRockyRoller>targetSelector()
                    .add(1, "villagers", p -> new TargetGoals.NearestAttackable<>(p, NAV, EntityVillager.class, false))
                    .add(2, "players", p -> new TargetGoals.NearestAttackable<>(p, NAV, EntityPlayer.class, false))
                    .add(3, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityRockyRoller>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new RollAt(p, NAV))
                    .add(2, "rollIdle", p -> new RollIdle(p, NAV))
                    .add(3, "stroll", p -> new RandomStrollGoal<>(p, NAV, .8D))
                    .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 8.0F))
                    .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntityRockyRoller::isRolling)))
        .walk(WalkProfile.NATURAL)
        .rotationOwnedByMobWhile(EntityRockyRoller::isRolling)
        .build();

    private static final int FLAGS = 20;
    private static final int ROLLING = 1, ANGRY = 2;

    public float prevRollProgress, rollProgress;
    public int rollCounter;
    /** The angle the model last rolled to, kept by the model so the ball settles from where it stopped. */
    public float clientRoll;
    private int maxRollTime = 50, rollCooldown, earthquakeCooldown;
    private double rollX, rollZ;
    private float rollYaw;

    public EntityRockyRoller(World world) {
        super(world);
        setSize(1.2F, 1.45F);
        experienceValue = 8;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.7);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs gives it 20 armour. */
    @Override
    public int getTotalArmorValue() {
        return 20;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isRolling() {
        return flag(ROLLING);
    }

    public void setRolling(boolean rolling) {
        flag(ROLLING, rolling);
    }

    public boolean isAngry() {
        return flag(ANGRY);
    }

    private boolean moving() {
        return motionX * motionX + motionY * motionY + motionZ * motionZ > .02;
    }

    private boolean isTarget(Entity entity) {
        return entity != null && entity == getAttackTarget();
    }

    /** Starts a roll of {@code ticks} unless it is resting from the last. */
    private void rollFor(int ticks) {
        if (rollCooldown != 0) return;
        maxRollTime = ticks;
        earthquakeCooldown = 0;
        setRolling(true);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevRollProgress = rollProgress;
        rollProgress = MathHelper.clamp_float(rollProgress + (isRolling() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            EntityLivingBase target = getAttackTarget();
            flag(ANGRY, target != null && target.isEntityAlive() && getDistanceSqToEntity(target) < 400);
        }
        if (isRolling() && rollCooldown <= 0) {
            roll();
            if (!worldObj.isRemote && isAngry() && isEntityAlive()) for (Object o : worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(.3, .3, .3))) {
                    EntityLivingBase other = (EntityLivingBase) o;
                    if (other == this || isOnSameTeam(other)) continue;
                    boolean target = isTarget(other);
                    other.attackEntityFrom(DamageSource.causeMobDamage(this), (target ? 5 : 2) + rand.nextFloat() * 2);
                    launch(other, target);
                    if (target) maxRollTime = rollCounter + 10;
                }
            if (!worldObj.isRemote && (rollCounter > 2 && !moving() || !isEntityAlive())) setRolling(false);
            stepHeight = 1;
        } else {
            stepHeight = .66F;
            rollCounter = 0;
        }
        if (rollCooldown > 0) rollCooldown--;
        if (earthquakeCooldown > 0) earthquakeCooldown--;
    }

    /**
     * Rolls straight on along the heading it set off on, from a hop at the start, until its time is up or a wall
     * stops it; a wall it hits while angry sets off an earthquake.
     */
    private void roll() {
        rollCounter++;
        if (worldObj.isRemote) return;
        if (isCollidedHorizontally && earthquakeCooldown == 0 && isAngry()) {
            earthquakeCooldown = maxRollTime;
            earthquake();
        }
        if (rollCounter > maxRollTime) {
            setRolling(false);
            rollCooldown = 10 + rand.nextInt(10);
            rollCounter = 0;
            motionX = motionY = motionZ = 0;
            return;
        }
        if (rollCounter == 1) {
            float yaw = (float) Math.toRadians(rotationYaw), speed = isChild() ? .2F : .35F;
            rollYaw = rotationYaw;
            rollX = motionX - MathHelper.sin(yaw) * speed;
            rollZ = motionZ + MathHelper.cos(yaw) * speed;
            motionX = rollX;
            motionY = .27;
            motionZ = rollZ;
        } else {
            rotationYaw = rotationYawHead = renderYawOffset = rollYaw;
            motionX = rollX;
            motionZ = rollZ;
        }
    }

    /**
     * Shakes everything within 6 blocks, and under a roof where mobs may grief brings down the sand and gravel of a
     * patch of the ceiling above.
     */
    private void earthquake() {
        boolean shook = false;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(6, 8, 6))) {
            EntityLivingBase other = (EntityLivingBase) o;
            if (other instanceof EntityRockyRoller || !other.isEntityAlive() || ModEffects.EARTHQUAKE == null) continue;
            other.addPotionEffect(new PotionEffect(ModEffects.EARTHQUAKE.id, 20, 0, true));
            shook = true;
        }
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (!worldObj.canBlockSeeTheSky(x, y, z) && worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) {
            int ceil = y + 2;
            while (!worldObj.getBlock(x, ceil, z)
                .getMaterial()
                .isSolid() && ceil < 255) ceil++;
            int i = 2 + rand.nextInt(2), j = 2 + rand.nextInt(2), k = 2 + rand.nextInt(2);
            float radius = (i + j + k) * .333F + .5F;
            for (int dx = -i; dx <= i; dx++) for (int dy = -j; dy <= j; dy++) for (int dz = -k; dz <= k; dz++) {
                if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                Block block = worldObj.getBlock(x + dx, ceil + dy, z + dz);
                if (!(block instanceof BlockFalling)) continue;
                worldObj.scheduleBlockUpdate(x + dx, ceil + dy, z + dz, block, 2);
                shook = true;
            }
        }
        if (shook) playSound("mobrewind:entity.rocky_roller.earthquake", getSoundVolume(), getSoundPitch());
    }

    private void launch(EntityLivingBase target, boolean huge) {
        if (!target.onGround) return;
        double dx = target.posX - posX, dz = target.posZ - posZ, square = Math.max(dx * dx + dz * dz, .001);
        float strength = huge ? 1 : .35F;
        target.addVelocity(dx / square * strength, huge ? .5 : .2, dz / square * strength);
        if (target instanceof EntityPlayerMP) target.velocityChanged = true;
    }

    /** Standing still, its spines hurt what hits it. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!moving() && !source.isMagicDamage()
            && !source.isExplosion()
            && source.getSourceOfDamage() instanceof EntityLivingBase
            && !(source.getSourceOfDamage() instanceof EntityRockyRoller))
            source.getSourceOfDamage()
                .attackEntityFrom(DamageSource.causeThornsDamage(this), 2);
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public void applyEntityCollision(Entity other) {
        if (other.riddenByEntity == this || other.ridingEntity == this || noClip || other.noClip) return;
        other.addVelocity(motionX, motionY, motionZ);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        // Alex's Mobs drops its shell three times in four, and tuff and pointed dripstone, which Et Futurum adds.
        if (rand.nextFloat() < .75F + .1F * looting)
            dropItem(industries.angelic.mobrewind.common.item.ModItems.ROCKY_SHELL, 1);
        drop("etfuturum:tuff", rand.nextInt(3) + (looting > 0 ? rand.nextInt(looting + 1) : 0));
        drop("etfuturum:pointed_dripstone", rand.nextInt(3) + (looting > 0 ? rand.nextInt(looting + 1) : 0));
    }

    private void drop(String name, int count) {
        Object item = Item.itemRegistry.getObject(name);
        if (item instanceof Item && count > 0) dropItem((Item) item, count);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.rocky_roller.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.rocky_roller.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        // Below y 50 out of the sky, as the caves Alex's Mobs keeps it to.
        return (MobConfig.rockyRollerSpawnRolls <= 1 || rand.nextInt(MobConfig.rockyRollerSpawnRolls) == 0) && posY < 50
            && !worldObj.canBlockSeeTheSky(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ))
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("RollCooldown", rollCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        rollCooldown = tag.getInteger("RollCooldown");
    }

    private static float yawTo(Entity from, Entity to) {
        return (float) Math.toDegrees(Math.atan2(to.posZ - from.posZ, to.posX - from.posX)) - 90;
    }

    /**
     * Alex's Mobs' {@code AIMelee}: it walks to a spot 6 or 7 blocks off its target that its target can see, then
     * turns to it and rolls at it for one and a half to three and a half seconds; after two seconds trying for the
     * spot, or already within 3 blocks, it rolls from where it is. Flags: move, look.
     *
     * <p>
     * Better than the original: it turns toward its target at its own rate before it rolls, rather than snapping.
     */
    static final class RollAt extends ModernGoal<EntityRockyRoller> {

        private int spotX, spotY = -1, spotZ, timeout;

        RollAt(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && !mob.isRolling();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double reach = 3 + target.width, distance = mob.getDistanceToEntity(target);
            if (spotY < 0 || target.getDistanceSq(spotX + .5, spotY + .5, spotZ + .5) > 60 || !seesSpot(target))
                pick(target);
            lookControl().setLookAt(target, 100, 5);
            if (timeout < 40 && spotY >= 0
                && distance <= reach
                && mob.getDistanceSq(spotX + .5, spotY + .5, spotZ + .5) > 2.25) {
                navigation().moveTo(spotX + .5, spotY + .5, spotZ + .5, 1.6D);
                timeout++;
                return;
            }
            float yaw = yawTo(mob, target);
            moveControl().face(yaw, mob.rotationPitch);
            if (Math.abs(MathHelper.wrapAngleTo180_float(yaw - mob.rotationYaw)) < 15)
                mob.rollFor(30 + mob.rand.nextInt(40));
        }

        /** Whether its target sees the spot, from half a block up. */
        private boolean seesSpot(EntityLivingBase target) {
            MovingObjectPosition hit = mob.worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(target.posX, target.posY + .5, target.posZ),
                Vec3.createVectorHelper(spotX + .5, spotY + .5, spotZ + .5));
            return hit == null || hit.blockX == spotX && hit.blockY == spotY && hit.blockZ == spotZ;
        }

        /** A spot on the ground 6 or 7 blocks plus its width off the target, at a random bearing. */
        private void pick(EntityLivingBase target) {
            float radius = random().nextInt(2) + 6 + target.width,
                angle = (float) Math.toRadians(random().nextInt(360));
            int x = MathHelper.floor_double(target.posX + radius * MathHelper.sin((float) Math.PI + angle)),
                y = MathHelper.floor_double(target.posY + target.getEyeHeight()),
                z = MathHelper.floor_double(target.posZ + radius * MathHelper.cos(angle));
            while (!mob.worldObj.isAirBlock(x, y, z) && y < 255) y++;
            while (!mob.worldObj.getBlock(x, y - 1, z)
                .getMaterial()
                .isSolid() && y > 1) y--;
            spotX = x;
            spotY = mob.getBlockPathWeight(x, y, z) > -1 ? y : -1;
            spotZ = z;
        }

        @Override
        public void stop() {
            timeout = 0;
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AIRollIdle}: with no target, standing at the brink of a drop ahead of it, it rolls for one
     * and a half to three seconds. Flags: move, look, jump.
     */
    static final class RollIdle extends ModernGoal<EntityRockyRoller> {

        RollIdle(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!mob.onGround || mob.isRolling() || mob.rollCooldown > 0) return false;
            EntityLivingBase target = mob.getAttackTarget();
            if (target != null && target.isEntityAlive()) return false;
            float yaw = (float) Math.toRadians(mob.rotationYaw), fx = -MathHelper.sin(yaw), fz = MathHelper.cos(yaw);
            int dx = Math.abs(fx) > .5 ? (int) Math.signum(fx) : 0, dz = Math.abs(fz) > .5 ? (int) Math.signum(fz) : 0;
            return mob.worldObj.isAirBlock(
                MathHelper.floor_double(mob.posX) + dx,
                MathHelper.floor_double(mob.posY) - 1,
                MathHelper.floor_double(mob.posZ) + dz);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public void start() {
            mob.rollFor(30 + mob.rand.nextInt(30));
        }
    }
}
