/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * Alex's Mobs' murmur head. It rests on its {@link EntityMurmur}'s shoulders and turns with it; finding a player or a
 * villager it rises on its neck and circles over its body for three seconds, then sweeps in, angry, to bite, and
 * draws back for a moment after each bite. It sends what hits it on to the body at half strength.
 * <p>
 * It lives only as long as its body is in the world and is never saved; the body grows a new one when it loads.
 */
public final class EntityMurmurHead extends EntityMob {

    /** Alex's Mobs' flying navigator. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer());

    /** Alex's Mobs' murmur head goals. */
    public static final Behavior<EntityMurmurHead> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityMurmurHead>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(
                        2,
                        "players",
                        p -> new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, 10, false, true, e -> true))
                    .add(
                        3,
                        "villagers",
                        p -> new EntityAINearestTarget3D<>(p, NAV, EntityVillager.class, 30, false, true, e -> true))
                    .build(),
                ModernGoals.<EntityMurmurHead>goalSelector()
                    .add(1, "attack", AttackGoal::new)
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                ModernGoals.controls()))
        // Its move controller pushes 0.05 a tick at where it goes, facing its target if it has one.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(true)))
        // Resting on the body, it turns with it.
        .rotationOwnedByMobWhile(EntityMurmurHead::isPulledIn)
        .build();

    private static final int BODY_ID = 20, FLAGS = 21;
    private static final int FLAG_PULLED_IN = 1, FLAG_ANGRY = 2;

    public double prevXHair, prevYHair, prevZHair, xHair, yHair, zHair;
    public float angerProgress, prevAngerProgress;
    /** The world tick it last ticked on, for its body to see it went away. */
    long lastTicked;
    /** How long it has been striking at its quarry. */
    int attackTicks;
    /** How far off the spot it flies to is, which widens its sway. */
    private double swayReach = 1;
    private boolean prevPulledIn = true;

    public EntityMurmurHead(World world) {
        super(world);
        setSize(.55F, .55F);
        experienceValue = 0;
        lastTicked = world.getTotalWorldTime();
        // Its neck reaches far out of its own box.
        ignoreFrustumCheck = true;
    }

    EntityMurmurHead(World world, EntityMurmur body) {
        this(world);
        dataWatcher.updateObject(BODY_ID, body.getEntityId());
        Vec3 base = body.getNeckBottom(1);
        setLocationAndAngles(base.xCoord, base.yCoord + .5, base.zCoord, body.rotationYaw, 0);
        xHair = prevXHair = posX;
        yHair = prevYHair = posY;
        zHair = prevZHair = posZ;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(BODY_ID, -1);
        dataWatcher.addObject(FLAGS, (byte) FLAG_PULLED_IN);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return height * .35F;
    }

    /** It comes and goes with its body. */
    @Override
    protected boolean canDespawn() {
        return false;
    }

    /** Never saved: its body grows a new one when it loads. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    public boolean writeMountToNBT(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.MURMUR_SPAWN_EGG);
    }

    /** Seen as far off as its body, though it is smaller. */
    @Override
    public boolean isInRangeToRenderDist(double distanceSq) {
        double range = 64 * renderDistanceWeight;
        return distanceSq < range * range;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    /** Resting on its body's shoulders, or heading back there. */
    public boolean isPulledIn() {
        return flag(FLAG_PULLED_IN);
    }

    void setPulledIn(boolean pulledIn) {
        flag(FLAG_PULLED_IN, pulledIn);
    }

    public boolean isAngry() {
        return flag(FLAG_ANGRY) || !isEntityAlive();
    }

    void setAngry(boolean angry) {
        flag(FLAG_ANGRY, angry);
    }

    /** Its body, on either side, if it is in the world. */
    public EntityMurmur getBody() {
        Entity body = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(BODY_ID));
        return body instanceof EntityMurmur ? (EntityMurmur) body : null;
    }

    /** Where its neck meets it. */
    public Vec3 getNeckTop(float partialTick) {
        EntityMurmur body = getBody();
        double bounce = body == null ? 0 : body.walkBounce(partialTick);
        return Vec3.createVectorHelper(
            prevPosX + (posX - prevPosX) * partialTick,
            prevPosY + (posY - prevPosY) * partialTick + bounce,
            prevPosZ + (posZ - prevPosZ) * partialTick);
    }

    /** Where its neck leaves the body: straight down from it when it rests right over its shoulders. */
    public Vec3 getNeckBottom(float partialTick) {
        EntityMurmur body = getBody();
        Vec3 top = getNeckTop(partialTick);
        if (body == null) return top.addVector(0, -.5, 0);
        Vec3 base = body.getNeckBottom(partialTick);
        double dx = top.xCoord - base.xCoord, dz = top.zCoord - base.zCoord;
        return dx * dx + dz * dz <= .06 * .06 ? Vec3.createVectorHelper(top.xCoord, base.yCoord, top.zCoord) : base;
    }

    /** Where it rests on its body. */
    private static Vec3 restOn(EntityMurmur body) {
        return body.getNeckBottom(1)
            .addVector(0, .55, 0);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        FlightMotor.travel(this);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        lastTicked = worldObj.getTotalWorldTime();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevAngerProgress = angerProgress;
        if (isAngry() && angerProgress < 5) angerProgress++;
        if (!isAngry() && angerProgress > 0) angerProgress--;
        moveHair();
        EntityMurmur body = getBody();
        if (worldObj.isRemote) {
            if (body != null) {
                // Resting, it sits on the body's shoulders here as there, rather than trailing the tracker.
                if (isPulledIn() && body.isEntityAlive()) {
                    Vec3 base = restOn(body);
                    if (base.squareDistanceTo(posX, posY, posZ) < 2.25) {
                        setPosition(base.xCoord, base.yCoord, base.zCoord);
                        newPosRotationIncrements = 0;
                    }
                }
                if (body.hurtTime > 0 || body.deathTime > 0) {
                    hurtTime = body.hurtTime;
                    deathTime = body.deathTime;
                }
            }
            return;
        }
        if (body == null || body.isDead || lastTicked - body.lastTicked > 20) {
            if (body != null || ticksExisted > 20) setDead();
            return;
        }
        if (isPulledIn() && body.isEntityAlive()) {
            Vec3 base = restOn(body);
            Vec3 to = Vec3.createVectorHelper(base.xCoord - posX, base.yCoord - posY, base.zCoord - posZ);
            if (to.lengthVector() < 1) {
                setPosition(base.xCoord, base.yCoord, base.zCoord);
                motionX = motionY = motionZ = 0;
                noClip = false;
            } else {
                noClip = true;
                to = to.normalize();
                double speed = getAttackTarget() != null && getAttackTarget().isEntityAlive() ? .3 : .15;
                motionX = to.xCoord * speed;
                motionY = to.yCoord * speed;
                motionZ = to.zCoord * speed;
            }
            rotationYaw = renderYawOffset = body.rotationYaw;
        } else {
            noClip = false;
            sway();
        }
        shareTarget(body);
        if (prevPulledIn && !isPulledIn())
            playSound("mobrewind:entity.murmur.neck", 3 * getSoundVolume(), getSoundPitch());
        prevPulledIn = isPulledIn();
    }

    /** Out on its neck it sways from side to side and up and down, the wider the farther it has to go. */
    private void sway() {
        float angle = (renderYawOffset + 90) * (float) Math.PI / 180;
        float radius = MathHelper.sin(ticksExisted * .2F) * 2;
        double scale = .003 * Math.min(swayReach, 100);
        motionX += radius * MathHelper.sin((float) Math.PI + angle) * scale;
        motionY += radius * -Math.cos(angle - Math.PI / 2) * scale;
        motionZ += radius * MathHelper.cos(angle) * scale;
        // Shimmying up what it runs into on the way to its quarry.
        if (getAttackTarget() != null && isCollidedHorizontally) motionY += .005;
    }

    /** Head and body go for the same quarry. */
    private void shareTarget(EntityMurmur body) {
        EntityLivingBase target = getAttackTarget(), bodyTarget = body.getAttackTarget();
        if (target != null && target.isEntityAlive()) {
            if (canHunt(target)) body.setAttackTarget(target);
            else {
                setAttackTarget(null);
                body.setAttackTarget(null);
            }
        } else if (bodyTarget != null && bodyTarget.isEntityAlive() && canHunt(bodyTarget)) setAttackTarget(bodyTarget);
    }

    private boolean canHunt(EntityLivingBase target) {
        return !(target instanceof EntityMurmur || target instanceof EntityMurmurHead)
            && !(target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage);
    }

    /** Its hair trails a quarter of the way behind it each tick. */
    private void moveHair() {
        prevXHair = xHair;
        prevYHair = yHair;
        prevZHair = zHair;
        if (Math.abs(posX - xHair) > 10) xHair = prevXHair = posX;
        if (Math.abs(posY - yHair) > 10) yHair = prevYHair = posY;
        if (Math.abs(posZ - zHair) > 10) zHair = prevZHair = posZ;
        xHair += (posX - xHair) * .25;
        yHair += (posY - yHair) * .25;
        zHair += (posZ - zHair) * .25;
    }

    /** What hits it hurts its body by half instead. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable() || source == DamageSource.inWall) return false;
        EntityMurmur body = getBody();
        if (body != null) return body.attackEntityFrom(source, amount * .5F);
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected String getLivingSound() {
        return isPulledIn() && !isAngry() ? "mobrewind:entity.murmur.idle" : null;
    }

    @Override
    protected String getHurtSound() {
        return getBody() == null ? "mobrewind:entity.murmur.hurt" : null;
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {}

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {}

    /**
     * Alex's Mobs' murmur head {@code AttackGoal}, ticking every other tick: it rises over its body and circles there
     * for three seconds, then sweeps at its quarry's eyes, angry, and bites within a block and a half, drawing back
     * for half a second to two seconds after each bite. Its quarry more than 64 blocks from its body, it draws back.
     */
    private static final class AttackGoal extends ModernGoal<EntityMurmurHead> {

        private int time, biteCooldown;
        private double emergeX, emergeY, emergeZ;

        AttackGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void start() {
            time = 0;
            biteCooldown = 0;
            mob.setPulledIn(false);
        }

        @Override
        public void stop() {
            time = 0;
            mob.attackTicks = 0;
            mob.swayReach = 1;
            mob.setPulledIn(true);
            mob.setAngry(false);
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            EntityMurmur body = mob.getBody();
            if (target != null) {
                // A player's eye height is 0.12 over posY, its eyes on clients, its feet on servers.
                double eyeY = target instanceof EntityPlayer ? target.boundingBox.minY + 1.62
                    : target.posY + target.getEyeHeight();
                double dx = target.posX - mob.posX, dy = eyeY - mob.posY, dz = target.posZ - mob.posZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double bodyDist = body != null ? body.getDistanceToEntity(target) : 0;
                if (bodyDist > 64) {
                    pullIn();
                } else if (biteCooldown == 0) {
                    mob.setPulledIn(false);
                    double x, y, z, speed;
                    if (time > 30) {
                        if (!mob.isAngry()) mob.playSound(
                            "mobrewind:entity.murmur.anger",
                            1.5F * mob.getSoundVolume(),
                            mob.getSoundPitch());
                        mob.setAngry(true);
                        x = target.posX;
                        y = eyeY;
                        z = target.posZ;
                        speed = 1.3D;
                    } else {
                        if (time == 0) {
                            Vec3 top = mob.getNeckTop(1);
                            emergeX = top.xCoord;
                            emergeY = top.yCoord + .5;
                            emergeZ = top.zCoord;
                        }
                        // Thirty degrees a tick round the spot it rose from, two and a half blocks out.
                        float angle = (float) Math.PI / 180 * 30 * time;
                        x = emergeX + 2.5F * MathHelper.sin((float) Math.PI + angle);
                        y = Math.max(emergeY + 2, eyeY);
                        z = emergeZ + 2.5F * MathHelper.cos(angle);
                        speed = .7D;
                    }
                    navigation().moveTo(x, y, z, speed);
                    mob.swayReach = Math.sqrt(mob.getDistanceSq(x, y, z));
                    lookControl().setLookAt(target.posX, eyeY, target.posZ, 30, 30);
                    if (dist < 1.5 && mob.canEntityBeSeen(target)) {
                        mob.playSound("mobrewind:entity.murmur.attack", mob.getSoundVolume(), mob.getSoundPitch());
                        biteCooldown = 5 + random().nextInt(15);
                        target.attackEntityFrom(DamageSource.causeMobDamage(mob), 5);
                    }
                } else {
                    pullIn();
                    lookControl().setLookAt(target.posX, eyeY, target.posZ, 30, 30);
                }
                time++;
                mob.attackTicks = time;
            }
            if (biteCooldown > 0) biteCooldown--;
        }

        private void pullIn() {
            mob.setPulledIn(true);
            mob.setAngry(false);
            mob.swayReach = 1;
            navigation().stop();
        }
    }
}
