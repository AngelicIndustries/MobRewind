/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' farseer: a being from beyond the dimensions that crosses over only at the edge of the world. It hangs
 * unseen until a player comes within nine blocks, tears open a portal and climbs out of it, then hunts players with
 * four clawed arms up close and a beam from its eye from afar, the beam searing through armor and enchantments.
 * <p>
 * 1.7.10 has no world border: it comes within {@link MobConfig#farseerBorderSpawnDistance} of the world's edge at 30
 * million blocks out, where modern's default border lies. Its beam pierces armor and protection as Alex's Mobs'
 * dictionary says and its older versions did; Alex's Mobs 1.20's lost that. Its transmutation table is not ported.
 */
public final class EntityFarseer extends EntityMob implements IAnimatedEntity {

    /** Where modern's default world border lies. */
    public static final double WORLD_EDGE = 29999984;

    public static final Animation ANIMATION_EMERGE = Animation.create(50);
    private static final Animation[] ANIMATIONS = { ANIMATION_EMERGE };

    /** Alex's Mobs' flying navigator. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer());

    /** Alex's Mobs' farseer goals; until it has climbed out of its portal it neither moves nor hunts. */
    public static final Behavior<EntityFarseer> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityFarseer>targetSelector()
                    .add(
                        1,
                        "hurtBy",
                        p -> ModernGoals.onlyWhen(EntityFarseer::isOut, new TargetGoals.HurtBy<>(p, NAV, false)))
                    .add(
                        2,
                        "players",
                        p -> ModernGoals.onlyWhen(
                            EntityFarseer::isOut,
                            new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, 3, false, true, e -> true)))
                    .build(),
                ModernGoals.<EntityFarseer>goalSelector()
                    .add(0, "emerge", EmergeGoal::new)
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "attack", AttackGoal::new)
                    .add(3, "randomFly", RandomFlyGoal::new)
                    .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        // Its move controller pushes 0.05 a tick at where it goes, swaying, and it faces its quarry.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(true)
                    .swaying()))
        .build();

    public static final int LASER_ATTACK_DURATION = 10;
    private static final int HAS_EMERGED = 20, FLAGS = 21, LASER_ENTITY_ID = 22, LASER_ATTACK_LVL = 23,
        LASER_DISTANCE = 24;
    private static final int FLAG_ANGRY = 1, FLAG_MELEEING = 2;
    /** Entity states: a hand starts a strike, 40 to 43; ends it, 44 to 47; a beam turns its quarry to static, 49. */
    private static final byte STRIKE = 40, STRUCK = 44, DISSOLVE = 49;

    public final double[][] positions = new double[64][4];
    public final float[] claspProgress = new float[4], prevClaspProgress = new float[4], strikeProgress = new float[4],
        prevStrikeProgress = new float[4];
    public final boolean[] isStriking = new boolean[4];
    public int posPointer = -1;
    public float angryProgress, prevAngryProgress, prevLaserLvl;
    public Vec3 angryShakeVec = Vec3.createVectorHelper(0, 0, 0);
    private float faceCameraProgress, prevFaceCameraProgress;
    private int claspingHand = -1, meleeCooldown;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntityFarseer(World world) {
        super(world);
        setSize(.99F, 1.5F);
        experienceValue = 20;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(HAS_EMERGED, (byte) 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(LASER_ENTITY_ID, -1);
        dataWatcher.addObject(LASER_ATTACK_LVL, 0);
        dataWatcher.addObject(LASER_DISTANCE, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(70);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.35F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Modern's armor attribute of 6, which 1.7.10 lacks. */
    @Override
    public int getTotalArmorValue() {
        return Math.min(20, super.getTotalArmorValue() + 6);
    }

    @Override
    public float getEyeHeight() {
        return height * .7F;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        FlightMotor.travel(this);
    }

    /** Dark enough, and near the edge of the world unless that is turned off. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.farseerSpawnRolls <= 1 || rand.nextInt(MobConfig.farseerSpawnRolls) == 0)
            && (!MobConfig.restrictFarseerSpawns
                || distanceToWorldEdge(posX, posZ) < MobConfig.farseerBorderSpawnDistance)
            && super.getCanSpawnHere();
    }

    public static double distanceToWorldEdge(double x, double z) {
        return WORLD_EDGE - Math.max(Math.abs(x), Math.abs(z));
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.farseer.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.farseer.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.FARSEER_SPAWN_EGG);
    }

    /** Now and then one of its arms, more often with looting. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int arms = rand.nextInt(2) + Math.round(looting * rand.nextFloat());
        if (arms > 0) dropItem(ModItems.FARSEER_ARM, arms);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Emerged", hasEmerged());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setHasEmerged(tag.getBoolean("Emerged"));
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    public boolean isAngry() {
        return flag(FLAG_ANGRY);
    }

    void setAngry(boolean angry) {
        flag(FLAG_ANGRY, angry);
    }

    private boolean isMeleeing() {
        return flag(FLAG_MELEEING);
    }

    private void setMeleeing(boolean meleeing) {
        flag(FLAG_MELEEING, meleeing);
    }

    public boolean hasEmerged() {
        return dataWatcher.getWatchableObjectByte(HAS_EMERGED) != 0;
    }

    void setHasEmerged(boolean emerged) {
        dataWatcher.updateObject(HAS_EMERGED, (byte) (emerged ? 1 : 0));
    }

    /** Out of its portal and hunting. */
    public boolean isOut() {
        return hasEmerged() && animation != ANIMATION_EMERGE;
    }

    public boolean hasLaser() {
        return dataWatcher.getWatchableObjectInt(LASER_ENTITY_ID) != -1 && animation != ANIMATION_EMERGE;
    }

    private void setLaserTarget(EntityLivingBase target) {
        dataWatcher.updateObject(LASER_ENTITY_ID, target == null ? -1 : target.getEntityId());
    }

    public int getLaserAttackLvl() {
        return dataWatcher.getWatchableObjectInt(LASER_ATTACK_LVL);
    }

    public float getLaserDistance() {
        return dataWatcher.getWatchableObjectFloat(LASER_DISTANCE);
    }

    public EntityLivingBase getLaserTarget() {
        if (!hasLaser()) return null;
        if (!worldObj.isRemote) return getAttackTarget();
        Entity target = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(LASER_ENTITY_ID));
        return target instanceof EntityLivingBase ? (EntityLivingBase) target : null;
    }

    /** Coming through its portal it can't be hurt. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (animation == ANIMATION_EMERGE && source != DamageSource.outOfWorld) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevFaceCameraProgress = faceCameraProgress;
        prevLaserLvl = getLaserAttackLvl();
        if (animation == ANIMATION_EMERGE) {
            if (!worldObj.isRemote) setHasEmerged(true);
            faceCameraProgress = 1;
        } else if (faceCameraProgress > 0) faceCameraProgress = Math.max(0, faceCameraProgress - .2F);
        prevAngryProgress = angryProgress;
        for (int i = 0; i < 4; i++) {
            prevClaspProgress[i] = claspProgress[i];
            prevStrikeProgress[i] = strikeProgress[i];
        }
        if (posPointer < 0) for (double[] position : positions) {
            position[0] = posX;
            position[1] = posY;
            position[2] = posZ;
            position[3] = renderYawOffset;
        }
        if (++posPointer == positions.length) posPointer = 0;
        positions[posPointer][0] = posX;
        positions[posPointer][1] = posY;
        positions[posPointer][2] = posZ;
        positions[posPointer][3] = renderYawOffset;
        if (isAngry() && angryProgress < 5) angryProgress++;
        if (!isAngry() && angryProgress > 0) angryProgress--;
        if (isEntityAlive()) {
            clasp();
            emerge();
            strike();
            if (hasLaser()) beam();
        }
        angryShakeVec = isAngry()
            ? Vec3.createVectorHelper(rand.nextFloat() - .5F, rand.nextFloat() - .5F, rand.nextFloat() - .5F)
            : Vec3.createVectorHelper(0, 0, 0);
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /** Now and then a hand clasps shut and opens again, more often when it is angry. */
    private void clasp() {
        if (rand.nextInt(isAngry() ? 12 : 40) == 0 && claspingHand == -1) {
            int i = rand.nextInt(4);
            if (claspProgress[i] == 0) claspingHand = i;
        }
        if (claspingHand >= 0) {
            if (claspProgress[claspingHand] < 5) claspProgress[claspingHand]++;
            else claspingHand = -1;
        } else for (int i = 0; i < 4; i++) if (claspProgress[i] > 0) claspProgress[i]--;
    }

    /** Unseen until a player comes within nine blocks; then it climbs out of its portal. */
    private void emerge() {
        if (!worldObj.isRemote) {
            if (!hasEmerged()) {
                setInvisible(true);
                if (animation != ANIMATION_EMERGE && worldObj.getClosestPlayer(posX, posY, posZ, 9) != null)
                    AnimationHandler.INSTANCE.sendAnimationMessage(this, ANIMATION_EMERGE);
            } else setInvisible(isPotionActive(Potion.invisibility));
        }
        if (animation != ANIMATION_EMERGE) return;
        if (worldObj.isRemote) MobRewind.proxy.spawnStaticSpark(
            posX + (rand.nextDouble() - .5) * width * .75,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - .5) * width * .75,
            (rand.nextFloat() - .5F) * .2F,
            rand.nextFloat() * .2F,
            (rand.nextFloat() - .5F) * .2F);
        if (animationTick == 1) playSound("mobrewind:entity.farseer.emerge", getSoundVolume(), getSoundPitch());
    }

    /** In reach of its quarry a hand strikes every five ticks, hurting it if it is still within four blocks. */
    private void strike() {
        EntityLivingBase target = getAttackTarget();
        if (!worldObj.isRemote && target != null && isMeleeing() && meleeCooldown == 0) {
            meleeCooldown = 5;
            int i = rand.nextInt(4);
            isStriking[i] = true;
            worldObj.setEntityState(this, (byte) (STRIKE + i));
        }
        if (meleeCooldown > 0) meleeCooldown--;
        for (int i = 0; i < 4; i++) {
            if (isStriking[i] && isMeleeing()) {
                if (strikeProgress[i] < 5) strikeProgress[i]++;
                if (strikeProgress[i] == 5) {
                    isStriking[i] = false;
                    if (!worldObj.isRemote) {
                        worldObj.setEntityState(this, (byte) (STRUCK + i));
                        if (target != null && getDistanceToEntity(target) <= 4)
                            target.attackEntityFrom(DamageSource.causeMobDamage(this), 5 + rand.nextInt(5));
                    }
                }
            } else if (strikeProgress[i] > 0) strikeProgress[i]--;
        }
    }

    /** Its beam: how far it reaches, and static sparks along it as it charges. */
    private void beam() {
        EntityLivingBase target = getLaserTarget();
        if (target == null) return;
        Vec3 hit = laserHit(target);
        double eyeY = posY + getEyeHeight();
        double dx = hit.xCoord - posX, dy = hit.yCoord - eyeY, dz = hit.zCoord - posZ;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!worldObj.isRemote) {
            dataWatcher.updateObject(LASER_DISTANCE, (float) length);
            return;
        }
        if (length < 1.0E-4) return;
        dx /= length;
        dy /= length;
        dz /= length;
        float progress = getLaserAttackLvl() / (float) LASER_ATTACK_DURATION;
        for (double d = rand.nextDouble(); d < length * progress;) {
            d += .5 + 2 * rand.nextDouble();
            double spread = d / (length * progress);
            MobRewind.proxy.spawnStaticSpark(
                posX + dx * d + (rand.nextDouble() - .5) * spread,
                eyeY + dy * d,
                posZ + dz * d + (rand.nextDouble() - .5) * spread,
                (rand.nextFloat() - .5F) * .2F,
                rand.nextFloat() * .2F,
                (rand.nextFloat() - .5F) * .2F);
        }
    }

    /** Eye height for players on either side: their posY is their eyes on clients and their feet on servers. */
    static double eyeY(EntityLivingBase e) {
        return e instanceof EntityPlayer ? e.boundingBox.minY + 1.62 : e.posY + e.getEyeHeight();
    }

    /** Where its beam at the target's eyes stops: the first block in the way, or the eyes. */
    Vec3 laserHit(EntityLivingBase target) {
        Vec3 eyes = Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            at = Vec3.createVectorHelper(target.posX, eyeY(target), target.posZ);
        MovingObjectPosition hit = worldObj
            .func_147447_a(eyes, Vec3.createVectorHelper(at.xCoord, at.yCoord, at.zCoord), false, true, false);
        return hit == null || hit.hitVec == null ? at : hit.hitVec;
    }

    private boolean isTargetBlocked(Vec3 to) {
        Vec3 eyes = Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ);
        return worldObj.func_147447_a(eyes, to, false, true, false) != null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id >= STRIKE && id < STRIKE + 4) isStriking[id - STRIKE] = true;
        else if (id >= STRUCK && id < STRUCK + 4) isStriking[id - STRUCK] = false;
        else if (id == DISSOLVE) dissolve();
        else super.handleHealthUpdate(id);
    }

    /** What its beam killed goes up in static. */
    @SideOnly(Side.CLIENT)
    private void dissolve() {
        EntityLivingBase target = getLaserTarget();
        if (target == null) return;
        for (int i = 0; i < 40; i++) MobRewind.proxy.spawnStaticSpark(
            target.posX + (rand.nextDouble() - .5) * target.width * 1.5,
            target.boundingBox.minY + rand.nextDouble() * target.height,
            target.posZ + (rand.nextDouble() - .5) * target.width * 1.5,
            (rand.nextFloat() - .5F) * .3F,
            rand.nextFloat() * .3F,
            (rand.nextFloat() - .5F) * .3F);
    }

    /** Its trail of past positions, for its arms to lag behind it. */
    public double getLatencyVar(int pointer, int index, float partialTick) {
        if (deathTime > 0 || getHealth() <= 0) partialTick = 1;
        int i = posPointer - pointer & 63, j = posPointer - pointer - 1 & 63;
        double before = positions[j][index];
        return before + MathHelper.wrapAngleTo180_double(positions[i][index] - before) * partialTick;
    }

    public Vec3 getLatencyOffsetVec(int offset, float partialTick) {
        double x = prevPosX + (posX - prevPosX) * partialTick, y = prevPosY + (posY - prevPosY) * partialTick,
            z = prevPosZ + (posZ - prevPosZ) * partialTick;
        double yaw = Math.toRadians(getLatencyVar(offset, 3, partialTick)), cos = Math.cos(yaw), sin = Math.sin(yaw);
        double ox = getLatencyVar(offset, 0, partialTick) - x, oy = getLatencyVar(offset, 1, partialTick) - y,
            oz = getLatencyVar(offset, 2, partialTick) - z;
        return Vec3.createVectorHelper(ox * cos + oz * sin, oy, oz * cos - ox * sin);
    }

    public Vec3 calculateAfterimagePos(float partialTick, boolean flip, float speed) {
        float f = (partialTick + ticksExisted) * speed, f1 = .1F;
        double x = Math.sin(f) * f1, y = Math.cos(f - Math.PI / 2) * f1, z = -Math.cos(f) * f1;
        return flip ? Vec3.createVectorHelper(z, -y, x) : Vec3.createVectorHelper(x, y, z);
    }

    public int getPortalFrame() {
        if (animation != ANIMATION_EMERGE) return 0;
        if (animationTick < 10) return 0;
        if (animationTick < 20) return 1;
        if (animationTick < 30) return 2;
        if (animationTick > 40) {
            int i = 50 - animationTick;
            return i < 6 ? i < 3 ? 0 : 1 : 2;
        }
        return 3;
    }

    public float getPortalOpacity(float partialTicks) {
        if (animation != ANIMATION_EMERGE) return 0;
        float tick = animationTick - 1 + partialTicks;
        return tick < 5 ? tick / 5 : 1;
    }

    public float getFarseerOpacity(float partialTicks) {
        if (animation != ANIMATION_EMERGE) return 1;
        float progress = (animationTick - 1 + partialTicks) / ANIMATION_EMERGE.getDuration();
        return progress > .5F ? (progress - .5F) / .5F : 0;
    }

    public float getFacingCameraAmount(float partialTicks) {
        return prevFaceCameraProgress + (faceCameraProgress - prevFaceCameraProgress) * partialTicks;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        animationTick = tick;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    /** Its beam: through armor and protection, with a death message of four. */
    public static DamageSource beamDamage(EntityFarseer farseer) {
        return new EntityDamageSource("farseer", farseer) {

            @Override
            public IChatComponent func_151519_b(EntityLivingBase victim) {
                String key = "death.attack.farseer_" + victim.getRNG()
                    .nextInt(4);
                EntityLivingBase killer = victim.func_94060_bK();
                return killer != null
                    ? new ChatComponentTranslation(key + ".player", victim.func_145748_c_(), killer.func_145748_c_())
                    : new ChatComponentTranslation(key, victim.func_145748_c_());
            }
        }.setDamageBypassesArmor()
            .setDamageIsAbsolute();
    }

    /** Holds it still, out of reach of its other goals, until it has climbed out of its portal. */
    private static final class EmergeGoal extends ModernGoal<EntityFarseer> {

        EmergeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !mob.isOut();
        }
    }

    /**
     * Alex's Mobs' farseer {@code AttackGoal}, ticking every other tick: it beams or claws, switching after five
     * seconds without landing a hit. Beaming, it charges ten ticks a shot, hovers in place within 17 blocks with a
     * clear line and comes closer without one, and rests four to six seconds after seven shots. Clawing, it closes in
     * and strikes within four blocks.
     */
    private static final class AttackGoal extends ModernGoal<EntityFarseer> {

        private boolean attackDecision = true;
        private int timeSinceLastSuccessfulAttack, laserCooldown, laserUseTime, lasersShot;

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
        public void stop() {
            lasersShot = 0;
            laserCooldown = 0;
            laserUseTime = 0;
            attackDecision = random().nextBoolean();
            mob.setLaserTarget(null);
            mob.dataWatcher.updateObject(LASER_ATTACK_LVL, 0);
            mob.setMeleeing(false);
            timeSinceLastSuccessfulAttack = 0;
            mob.setAngry(false);
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (laserCooldown > 0) laserCooldown--;
            if (++timeSinceLastSuccessfulAttack > 100) {
                timeSinceLastSuccessfulAttack = 0;
                attackDecision = !attackDecision;
            }
            if (target == null) return;
            double dist = mob.getDistanceToEntity(target);
            boolean canLaserHit = willLaserHit(target);
            if (laserCooldown == 0 && attackDecision && canLaserHit && dist > 2) {
                mob.setAngry(true);
                mob.setLaserTarget(target);
                if (laserUseTime == 0)
                    mob.playSound("mobrewind:entity.farseer.beam", mob.getSoundVolume(), mob.getSoundPitch());
                if (++laserUseTime > LASER_ATTACK_DURATION) {
                    laserUseTime = 0;
                    float tenth = target.getMaxHealth() * .1F;
                    if (target.attackEntityFrom(beamDamage(mob), random().nextInt(2) + Math.max(6, tenth))
                        && !target.isEntityAlive()) mob.worldObj.setEntityState(mob, DISSOLVE);
                    timeSinceLastSuccessfulAttack = 0;
                    if (lasersShot++ > 5) {
                        lasersShot = 0;
                        laserCooldown = 80 + random().nextInt(40);
                        mob.setLaserTarget(null);
                        attackDecision = random().nextBoolean();
                    }
                }
                mob.dataWatcher.updateObject(LASER_ATTACK_LVL, laserUseTime);
                lookControl().setLookAt(target.posX, eyeY(target), target.posZ, 180, 180);
                if (dist < 17) navigation().stop();
                else navigation().moveTo(target, 1.0D);
                mob.setMeleeing(false);
            } else {
                if (!canLaserHit && dist > 10) mob.setAngry(false);
                if (mob.hasLaser()) mob.setLaserTarget(null);
                mob.dataWatcher.updateObject(LASER_ATTACK_LVL, 0);
                mob.setMeleeing(dist < 4);
                if (dist < 4) timeSinceLastSuccessfulAttack = 0;
                else navigation().moveTo(target.posX, eyeY(target), target.posZ, 1.0D);
            }
        }

        private boolean willLaserHit(EntityLivingBase target) {
            Vec3 hit = mob.laserHit(target);
            return hit.squareDistanceTo(target.posX, eyeY(target), target.posZ) < 1
                && !mob.isPotionActive(Potion.blindness);
        }
    }

    /**
     * Alex's Mobs' farseer {@code RandomFlyGoal}: with nothing to hunt, now and then it flies at 0.6 to a spot two or
     * three blocks over the ground five to fourteen blocks off, mostly ahead of it, that it can see.
     */
    private static final class RandomFlyGoal extends ModernGoal<EntityFarseer> {

        private double x, y, z;
        private boolean going;

        RandomFlyGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!navigation().isDone() || mob.getAttackTarget() != null || random().nextInt(4) != 0) return false;
            return going = pick();
        }

        @Override
        public boolean canContinueToUse() {
            return going && mob.getAttackTarget() == null;
        }

        @Override
        public void stop() {
            going = false;
        }

        @Override
        public void tick() {
            if (!going) return;
            moveControl().setWantedPosition(x, y, z, .6F);
            if (mob.getDistanceSq(x, y, z) < 4 || mob.isCollidedHorizontally) going = false;
        }

        private boolean pick() {
            float radius = 5 + random().nextInt(10), side = random().nextBoolean() ? 1 : -1;
            float angle = (float) Math.toRadians(mob.rotationYaw) + 3.15F * random().nextFloat() * side;
            int gx = (int) (mob.posX + radius * MathHelper.sin((float) Math.PI + angle)),
                gz = (int) (mob.posZ + radius * MathHelper.cos(angle)), gy = (int) mob.posY;
            while (gy < 256 && mob.worldObj.getBlock(gx, gy, gz)
                .getMaterial()
                .isLiquid()) gy++;
            while (gy > 1 && mob.worldObj.isAirBlock(gx, gy, gz)) gy--;
            gy += 2 + random().nextInt(2);
            if (mob.isTargetBlocked(Vec3.createVectorHelper(gx + .5, gy + 1.5, gz + .5))) return false;
            x = gx + .5;
            y = gy + .5;
            z = gz + .5;
            return true;
        }
    }
}
