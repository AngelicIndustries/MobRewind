/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry;
import org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoEvent;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.WarpedMoscoMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/** Large amphibious-flight monster. All combat/world changes are authoritative on the server. */
public final class EntityWarpedMosco extends EntityMob implements IAnimatedEntity, IModernKnockbackEntity {

    public static final Animation ANIMATION_PUNCH_R = Animation.create(25), ANIMATION_PUNCH_L = Animation.create(25),
        ANIMATION_SLAM = Animation.create(35), ANIMATION_SUCK = Animation.create(60),
        ANIMATION_SPIT = Animation.create(60);
    private static final Animation[] ANIMATIONS = { ANIMATION_PUNCH_L, ANIMATION_PUNCH_R, ANIMATION_SLAM,
        ANIMATION_SUCK, ANIMATION_SPIT };
    private Animation animation = NO_ANIMATION;
    private int animationTick, timeFlying, loopSoundTick, lastSuckTick = -1;
    private boolean noAI, grabbing;
    private EntityLivingBase animationVictim;
    private final WarpedMoscoMoveHelper movement;
    public float flyLeftProgress, prevLeftFlyProgress, flyRightProgress, prevFlyRightProgress;

    public EntityWarpedMosco(World world) {
        super(world);
        setSize(1.99F, 3.25F);
        experienceValue = 30;
        isImmuneToFire = true;
        movement = new WarpedMoscoMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        // Follow range controls acquisition, not an unbounded legacy chunk-cache path request.
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new PathNavigate(this, world) {

            @Override
            public float getPathSearchRange() {
                return 32;
            }
        });
        getNavigator().setCanSwim(true);
        ((AccessorEntityAITasks) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new Attack());
        tasks.addTask(4, new Wander());
        tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 32));
        tasks.addTask(5, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(
            2,
            new EntityAINearestTarget3D(
                this,
                EntityPlayer.class,
                5,
                true,
                false,
                e -> !(e instanceof EntityPlayer) || !((EntityPlayer) e).capabilities.disableDamage));
        targetTasks.addTask(
            2,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                50,
                true,
                false,
                e -> e instanceof EntityLivingBase && !(e instanceof EntityWarpedMosco)
                    && !(e instanceof EntityCrimsonMosquito)
                    && CrimsonMosquitoTargetRegistry.isTarget((EntityLivingBase) e)));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) 1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(128);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            movement.stop();
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            releasePassenger();
        }
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
        if (!(target instanceof EntityCrimsonMosquito) && !(target instanceof EntityWarpedMosco))
            super.setRevengeTarget(target);
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public int getTotalArmorValue() {
        return 10;
    }

    @Override
    protected float applyArmorCalculations(DamageSource source, float damage) {
        return source.isUnblockable() ? damage : EntityAlligatorSnappingTurtle.armoredDamage(damage, 10, 2);
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setFlying(boolean flying) {
        if (isFlying() == flying) return;
        dataWatcher.updateObject(20, (byte) (flying ? 1 : 0));
        setDashRight(rand.nextBoolean());
        if (movement != null) movement.stop();
        getNavigator().clearPathEntity();
        trace("FLIGHT", "active=" + flying);
    }

    public boolean isDashRight() {
        return dataWatcher.getWatchableObjectByte(21) != 0;
    }

    public void setDashRight(boolean right) {
        dataWatcher.updateObject(21, (byte) (right ? 1 : 0));
    }

    public int getTimeFlying() {
        return timeFlying;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:warped_mosco_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:warped_mosco_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public void knockBack(Entity attacker, float amount, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source.isFireDamage()) return false;
        float hp = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase revenge = getAITarget(), target = getAttackTarget();
        Entity legacy = entityToAttack;
        EntityPlayer player = attackingPlayer;
        int recent = recentlyHit;
        boolean accepted = super.attackEntityFrom(source, amount);
        if (getHealth() + getAbsorptionAmount() >= hp) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(revenge);
            setAttackTarget(target);
            entityToAttack = legacy;
            attackingPlayer = player;
            recentlyHit = recent;
            return false;
        }
        return accepted;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            updateLimbSwing();
            return;
        }
        if ((animation == ANIMATION_SUCK || animation == ANIMATION_SLAM) && animationTick > 8) {
            strafe = forward = 0;
            movement.stop();
            getNavigator().clearPathEntity();
        }
        if (isFlying()) {
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91F;
            motionY *= .98F;
            motionZ *= .91F;
            updateLimbSwing();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateLimbSwing() {
        prevLimbSwingAmount = limbSwingAmount;
        double x = posX - prevPosX, z = posZ - prevPosZ;
        float amount = Math.min(1, (float) Math.sqrt(x * x + z * z) * 4);
        limbSwingAmount += (amount - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public void onLivingUpdate() {
        prevLeftFlyProgress = flyLeftProgress;
        prevFlyRightProgress = flyRightProgress;
        super.onLivingUpdate();
        flyLeftProgress = approach(flyLeftProgress, isFlying() && !isDashRight() ? 5 : 0);
        flyRightProgress = approach(flyRightProgress, isFlying() && isDashRight() ? 5 : 0);
        if (!worldObj.isRemote) {
            if (isFlying()) {
                timeFlying++;
                if (loopSoundTick == 0)
                    playSound("mobrewind:entity.crimson_mosquito.loop", getSoundVolume(), getSoundPitch() * .3F);
                if (++loopSoundTick > 100) loopSoundTick = 0;
                if (ridingEntity != null || riddenByEntity != null) setFlying(false);
            } else timeFlying = 0;
            if (!noAI) {
                if (isCollidedHorizontally && !WarpedMoscoWorldActions.breakObstacles(this) && onGround)
                    getJumpHelper().setJumping();
                resolveAnimation();
            }
            if (riddenByEntity != null && (noAI || !isEntityAlive() || animation != ANIMATION_SUCK)) releasePassenger();
            if (ticksExisted % 10 == 0) trace(
                "TICK",
                "health=" + getHealth()
                    + " fly="
                    + isFlying()
                    + " yaw="
                    + rotationYaw
                    + " pos="
                    + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + " motion="
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + " anim="
                    + animationIndex()
                    + ":"
                    + animationTick);
        }
        if (animation == ANIMATION_SLAM && animationTick == 19 && worldObj.isRemote) groundParticles();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private static float approach(float v, float target) {
        return v < target ? v + 1 : v > target ? v - 1 : v;
    }

    public boolean visible(EntityLivingBase target) {
        return target != null && target.isEntityAlive()
            && target.worldObj == worldObj
            && !isOnSameTeam(target)
            && !(target instanceof EntityWarpedMosco)
            && !(target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage)
            && getEntitySenses().canSee(target);
    }

    public boolean hit(EntityLivingBase target, float damage, double knockback) {
        if (worldObj.isRemote || !visible(target)) return false;
        float hp = target.getHealth() + target.getAbsorptionAmount();
        double x = target.motionX, y = target.motionY, z = target.motionZ;
        target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        boolean accepted = target.getHealth() + target.getAbsorptionAmount() < hp;
        if (!accepted) {
            target.motionX = x;
            target.motionY = y;
            target.motionZ = z;
        } else if (knockback > 0 && target.isEntityAlive() && target.worldObj == worldObj) {
            ModernKnockback.apply(target, target.posX - posX, target.posZ - posZ, knockback);
            // Upstream mistakenly reads the attacker's resistance (1), suppressing the extra lift. Preserve observed
            // lift=0.
        }
        trace(
            "HIT",
            "victim=" + target.getEntityId()
                + " accepted="
                + accepted
                + " damage="
                + damage
                + " animation="
                + animationIndex()
                + ":"
                + animationTick);
        return accepted;
    }

    private void resolveAnimation() {
        EntityLivingBase target = animationVictim;
        if (target == null || !target.isEntityAlive()) return;
        if (animation == ANIMATION_SUCK && animationTick == 3) grab(target);
        if ((animation == ANIMATION_PUNCH_L || animation == ANIMATION_PUNCH_R) && animationTick == 13
            && getDistanceSqToEntity(target) < 4.7 * 4.7)
            hit(target, (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(), .9);
        if (animation == ANIMATION_SLAM && animationTick == 19) {
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(5, 5, 5))) {
                EntityLivingBase victim = (EntityLivingBase) o;
                if (victim != this && hit(victim, 10 + rand.nextFloat() * 8, 0) && victim.onGround) {
                    double dx = victim.posX - posX, dz = victim.posZ - posZ, d = Math.max(dx * dx + dz * dz, .001);
                    double resistance = 1 - MathHelper.clamp_double(
                        victim.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                            .getAttributeValue(),
                        0,
                        1);
                    victim.motionX += MathHelper.clamp_double(dx / d * .5, -1.5, 1.5) * resistance;
                    victim.motionZ += MathHelper.clamp_double(dz / d * .5, -1.5, 1.5) * resistance;
                    victim.motionY += .2 * resistance;
                    victim.velocityChanged = true;
                }
            }
        }
    }

    public boolean grab(EntityLivingBase victim) {
        if (worldObj.isRemote || grabbing
            || riddenByEntity != null
            || victim.ridingEntity != null
            || victim.riddenByEntity != null
            || !visible(victim)
            || getDistanceSqToEntity(victim) >= 4.7 * 4.7) return false;
        grabbing = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new WarpedMoscoEvent(WarpedMoscoEvent.Kind.GRAB, this, victim, 0, 0, 0))
                || !isEntityAlive()
                || !visible(victim)
                || riddenByEntity != null
                || victim.ridingEntity != null
                || getDistanceSqToEntity(victim) >= 4.7 * 4.7
                || !passengerSpace(victim)) return false;
            victim.mountEntity(this);
            trace("GRAB", "victim=" + victim.getEntityId() + " accepted=" + (victim.ridingEntity == this));
            return victim.ridingEntity == this;
        } finally {
            grabbing = false;
        }
    }

    private Vec3 passengerPosition() {
        double yaw = Math.toRadians(renderYawOffset), raise = .15 * MathHelper.clamp_int(animationTick - 10, 0, 15);
        return Vec3.createVectorHelper(posX - 2 * Math.sin(yaw), posY + .1 + raise, posZ + 2 * Math.cos(yaw));
    }

    private boolean passengerSpace(Entity victim) {
        Vec3 p = passengerPosition();
        AxisAlignedBB box = victim.boundingBox
            .getOffsetBoundingBox(p.xCoord - victim.posX, p.yCoord - victim.posY, p.zCoord - victim.posZ);
        return worldObj.checkChunksExist(
            MathHelper.floor_double(box.minX),
            MathHelper.floor_double(box.minY),
            MathHelper.floor_double(box.minZ),
            MathHelper.floor_double(box.maxX),
            MathHelper.floor_double(box.maxY),
            MathHelper.floor_double(box.maxZ))
            && worldObj.getCollidingBoundingBoxes(victim, box)
                .isEmpty();
    }

    @Override
    public void updateRiderPosition() {
        Entity rider = riddenByEntity;
        if (rider == null) return;
        if (!worldObj.isRemote && (animation != ANIMATION_SUCK || !isEntityAlive() || !passengerSpace(rider))) {
            releasePassenger();
            return;
        }
        Vec3 p = passengerPosition();
        rider.setPosition(p.xCoord, p.yCoord, p.zCoord);
        if (!worldObj.isRemote && rider instanceof EntityLivingBase
            && animationTick != lastSuckTick
            && (animationTick - 10) % 4 == 0) {
            lastSuckTick = animationTick;
            if (hit(
                (EntityLivingBase) rider,
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(),
                0)) addPotionEffect(new PotionEffect(Potion.regeneration.id, 100, 1));
        }
    }

    public void releasePassenger() {
        if (riddenByEntity != null) {
            Entity rider = riddenByEntity;
            rider.mountEntity(null);
            rider.fallDistance = 0;
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote) releasePassenger();
        super.setDead();
    }

    public void startAnimation(Animation value) {
        if (animation != value) {
            animationTick = 0;
            animationVictim = getAttackTarget();
            lastSuckTick = -1;
            AnimationHandler.INSTANCE.sendAnimationMessage(this, value);
        }
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value;
        if (value != ANIMATION_SUCK && !worldObj.isRemote) releasePassenger();
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int value) {
        animationTick = value;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    public int animationIndex() {
        for (int i = 0; i < ANIMATIONS.length; i++) if (animation == ANIMATIONS[i]) return i + 1;
        return 0;
    }

    public static boolean ranged(float hp, float max) {
        return hp < Math.floor(max * .25F);
    }

    public void spit(EntityLivingBase target) {
        if (worldObj.isRemote || animation != ANIMATION_SPIT || !visible(target)) return;
        for (int i = 0; i < 2 + rand.nextInt(2); i++) {
            EntityHemolymph shot = new EntityHemolymph(worldObj, this);
            double dx = target.posX - posX, dz = target.posZ - posZ;
            shot.shoot(
                dx,
                target.posY + target.height / 3 - shot.posY + Math.sqrt(dx * dx + dz * dz) * .2,
                dz,
                1.5F,
                5);
            if (worldObj.spawnEntityInWorld(shot))
                playSound("random.pop", 1, 1 + (rand.nextFloat() - rand.nextFloat()) * .2F);
        }
        trace("SPIT", "animationTick=" + animationTick + " target=" + target.getEntityId());
    }

    public int groundY(int x, int z) {
        int y = MathHelper.floor_double(posY);
        while (y > 0 && worldObj.blockExists(x, y, z)
            && !worldObj.getBlock(x, y, z)
                .getMaterial()
                .isSolid()
            && !worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid())
            y--;
        return y;
    }

    public boolean isOverLiquid() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 2 && worldObj.blockExists(x, y, z) && worldObj.isAirBlock(x, y, z)) y--;
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid();
    }

    private boolean clear(Vec3 p) {
        return p != null && p.yCoord > 0
            && p.yCoord + height < worldObj.getActualHeight()
            && worldObj.blockExists(
                MathHelper.floor_double(p.xCoord),
                MathHelper.floor_double(p.yCoord),
                MathHelper.floor_double(p.zCoord))
            && worldObj.rayTraceBlocks(Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ), p) == null
            && worldObj
                .getCollidingBoundingBoxes(
                    this,
                    boundingBox.getOffsetBoundingBox(p.xCoord - posX, p.yCoord - posY, p.zCoord - posZ))
                .isEmpty();
    }

    private void groundParticles() {
        for (int a = 0; a < 4; a++) for (int i = 0; i < 20 + rand.nextInt(12); i++) {
            double angle = Math.toRadians(renderYawOffset) + i, x = posX + 2.3 * Math.sin(angle),
                z = posZ + 2.3 * Math.cos(angle);
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), by = groundY(bx, bz);
            if (!worldObj.blockExists(bx, by, bz)) continue;
            Block block = worldObj.getBlock(bx, by, bz);
            if (block.getMaterial()
                .isSolid())
                worldObj.spawnParticle(
                    "blockcrack_" + Block.getIdFromBlock(block) + "_" + worldObj.getBlockMetadata(bx, by, bz),
                    x,
                    by + .8,
                    z,
                    rand.nextGaussian() * .07,
                    rand.nextGaussian() * .07,
                    rand.nextGaussian() * .07);
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && (MobConfig.warpedMoscoSpawnRolls <= 0 || rand.nextInt(MobConfig.warpedMoscoSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && World.doesBlockHaveSolidTopSurface(
                worldObj,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(boundingBox.minY) - 1,
                MathHelper.floor_double(posZ));
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        entityDropItem(
            new ItemStack(ModItems.HEMOLYMPH_SAC, 1 + rand.nextInt(5) + Math.round(rand.nextFloat() * looting)),
            0);
        if (rand.nextFloat() < .7F + .1F * looting) entityDropItem(new ItemStack(ModItems.WARPED_MUSCLE), 0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Flying", isFlying());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setNoAI(n.getBoolean("NoAI"));
        setFlying(n.getBoolean("Flying"));
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && MobConfig.debugWarpedMosco)
            MobRewind.LOG.info("[MOSCOTRACE17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    private final class Attack extends EntityAIBase {

        private int upTicks, dashCooldown, repath, lastSpit = -1;
        private Vec3 farTarget;

        Attack() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return !noAI && getAttackTarget() != null && getAttackTarget().isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void resetTask() {
            upTicks = dashCooldown = repath = 0;
            lastSpit = -1;
            farTarget = null;
            movement.stop();
            getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() {
            // Modern ordinary goals update on alternating entity ticks, unlike legacy EntityAITasks.
            if ((ticksExisted & 1) != 0) return;
            if (dashCooldown > 0) dashCooldown--;
            EntityLivingBase victim = getAttackTarget();
            if (victim == null || !victim.isEntityAlive()) return;
            double distance = getDistanceSqToEntity(victim);
            boolean range = ranged(getHealth(), getMaxHealth());
            if (isFlying() || range || distance > 144 && visible(victim)) {
                setFlying(true);
                ++upTicks;
                if (range) {
                    if (farTarget == null || getDistanceSq(farTarget.xCoord, farTarget.yCoord, farTarget.zCoord) < 9
                        || !clear(farTarget)) {
                        float radius = 10 + rand.nextInt(8);
                        double angle = Math.toRadians(victim.rotationYawHead + 90 + rand.nextInt(180));
                        Vec3 candidate = Vec3.createVectorHelper(
                            MathHelper.floor_double(victim.posX - radius * Math.sin(angle)) + .5,
                            victim.posY + 1 + victim.getEyeHeight() * .6,
                            MathHelper.floor_double(victim.posZ + radius * Math.cos(angle)) + .5);
                        farTarget = clear(candidate) ? candidate : null;
                    }
                    if (farTarget != null) movement.setMoveTo(farTarget.xCoord, farTarget.yCoord, farTarget.zCoord, 3);
                    if (animation == NO_ANIMATION) startAnimation(ANIMATION_SPIT);
                    if (upTicks % 30 == 0) heal(1);
                    if (animation == ANIMATION_SPIT && animationTick != lastSpit
                        && (animationTick == 10 || animationTick == 20 || animationTick == 30 || animationTick == 40)) {
                        lastSpit = animationTick;
                        spit(victim);
                    }
                    if (animationTick < 10) lastSpit = -1;
                } else if (upTicks > 20 || distance < 36)
                    movement.setMoveTo(victim.posX, victim.posY + victim.getEyeHeight() * .6, victim.posZ, 5);
                else movement.setMoveTo(posX, posY + 3, posZ, .5);
            } else if (--repath <= 0) {
                repath = 10;
                getNavigator().tryMoveToEntityLiving(victim, 1.25);
            }
            if (isFlying() && distance < 4.3 * 4.3) {
                if (dashCooldown == 0 || victim.onGround || victim.isInWater() || victim.handleLavaMovement()) {
                    hit(victim, 5, 1);
                    dashCooldown = 30;
                }
                int ground = groundY(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
                if (Math.abs(posY - ground) < 3 && !isOverLiquid()) {
                    timeFlying += 300;
                    setFlying(false);
                }
            } else if (!isFlying() && distance < 16 && animation == NO_ANIMATION && visible(victim)) {
                Animation attack = ANIMATIONS[rand.nextInt(4)];
                if (attack == ANIMATION_SUCK && (victim.ridingEntity != null || victim.riddenByEntity != null))
                    attack = ANIMATION_SLAM;
                startAnimation(attack);
            }
        }
    }

    private final class Wander extends EntityAIBase {

        private Vec3 destination;
        private boolean flight;
        private int repath;

        Wander() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (noAI || ridingEntity != null || riddenByEntity != null || getAttackTarget() != null) return false;
            if (!isFlying() && rand.nextInt(30) != 0) return false;
            flight = onGround ? rand.nextInt(8) == 0 : rand.nextInt(5) > 0 && timeFlying < 200;
            if (isOverLiquid()) flight = true;
            if (flight) {
                float radius = -9.45F - rand.nextInt(24);
                double angle = Math.toRadians(renderYawOffset) + 3.15
                    + (rand.nextBoolean() ? 1 : -1) * rand.nextFloat();
                int x = MathHelper.floor_double(posX + radius * Math.sin(Math.PI + angle)),
                    z = MathHelper.floor_double(posZ + radius * Math.cos(angle));
                if (!worldObj.blockExists(x, MathHelper.floor_double(posY), z)) return false;
                int ground = groundY(x, z);
                boolean land = timeFlying >= 50 && !isOverLiquid();
                destination = Vec3.createVectorHelper(
                    x + .5,
                    ground + 1 + (land ? 0 : (posY - ground > 8 ? 3 + rand.nextInt(10) : rand.nextInt(6))),
                    z + .5);
                if (!clear(destination)) return false;
            } else destination = RandomPositionGenerator.findRandomTarget(EntityWarpedMosco.this, 20, 7);
            return destination != null;
        }

        @Override
        public void startExecuting() {
            repath = 0;
            if (flight) setFlying(true);
            updateTask();
        }

        @Override
        public boolean continueExecuting() {
            if (noAI || getAttackTarget() != null || ridingEntity != null || riddenByEntity != null) return false;
            return flight
                ? isFlying() && getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord) > 20
                    && !isCollidedHorizontally
                : !getNavigator().noPath();
        }

        @Override
        public void updateTask() {
            if ((ticksExisted & 1) != 0) return;
            if (flight) movement.setMoveTo(destination.xCoord, destination.yCoord, destination.zCoord, 1);
            else if (--repath <= 0) {
                repath = 10;
                getNavigator().tryMoveToXYZ(destination.xCoord, destination.yCoord, destination.zCoord, 1);
            }
            if (isFlying() && onGround && (!flight || timeFlying > 10)) setFlying(false);
        }

        @Override
        public void resetTask() {
            getNavigator().clearPathEntity();
            movement.stop();
        }
    }
}
