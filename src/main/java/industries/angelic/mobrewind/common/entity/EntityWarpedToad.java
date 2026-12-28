/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.Locale;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeapRandomly;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwner;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Cell;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.warpedtoad.WarpedToadRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

public class EntityWarpedToad extends EntityTameable
    implements IModernBabyGrowthAnimal, IModernKnockbackEntity, TargetsDroppedItems, Follower, SemiAquatic {

    /** Alex's Mobs' ground navigation on land; in water or lava its {@code BoneSerpentPathNavigator}. */
    private static final NavProfile NAV = NavProfile.of(
        Either.of(
            Ground.walker(),
            Free.swimmer()
                .alsoThrough(Cell.LAVA)));

    public static final Behavior<EntityWarpedToad> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityWarpedToad>targetSelector()
                    .add(1, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false))
                    .add(2, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                    .add(3, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                    .add(4, "prey", Prey::new)
                    .add(5, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityWarpedToad>goalSelector()
                    .add(0, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                    .add(1, "tongue", Tongue::new)
                    .add(2, "followOwner", p -> new TameableAIFollowOwner<>(p, NAV, 1.3D, 4.0F, 2.0F, false))
                    .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                    .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(3, "breed", p -> ModernGoals.onlyWhile(EntityWarpedToad::free, new BreedGoal<>(p, NAV, 0.8D)))
                    .add(
                        4,
                        "tempt",
                        p -> ModernGoals.onlyWhile(
                            EntityWarpedToad::free,
                            new TemptGoal<>(p, NAV, 1.0D, WarpedToadRegistry::isFood, false)))
                    .add(
                        5,
                        "swim",
                        p -> ModernGoals.onlyWhile(
                            mob -> !mob.isSitting() && mob.getAttackTarget() == null,
                            new SemiAquaticAIRandomSwimming<>(p, NAV, 1.0D, 7)))
                    .add(
                        6,
                        "leap",
                        p -> ModernGoals.onlyWhile(mob -> !mob.isSitting(), new AnimalAILeapRandomly<>(p, NAV, 50, 7)))
                    .add(
                        7,
                        "wander",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.free() && !mob.shouldSwim() && !mob.shouldEnterWater(),
                            new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 5, 4)))
                    .add(10, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(11, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        // Alex's Mobs' AquaticMoveController(1.2) in water or lava, its ground move control on land.
        .motor(SwitchMotor.steering(mob -> mob.shouldSwim() && !mob.onGround, AquaticMotor.of(1.2F)))
        .walk(WalkProfile.NATURAL)
        .build();

    @Override
    public void knockBack(Entity attacker, float damage, double dx, double dz) {
        ModernKnockback.apply(this, -dx, -dz, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    // Vanilla tameable uses16/17; age12. All states below are server-authoritative.
    private static final int LENGTH = 20, OUT = 21, COMMAND = 22, JUMP = 23;
    public float blinkProgress, prevBlinkProgress, attackProgress, prevAttackProgress, sitProgress, prevSitProgress,
        swimProgress, prevSwimProgress, jumpProgress, prevJumpProgress, reboundProgress, prevReboundProgress;
    private int swimTimer = -100;
    private boolean leaping;
    private EntityLivingBase tongueVictim;

    public EntityWarpedToad(World world) {
        super(world);
        setSize(.9F, 1.4F);
        stepHeight = 1;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(LENGTH, 1F);
        dataWatcher.addObject(OUT, (byte) 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(JUMP, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void jump() {
        motionY = .5;
        isAirBorne = true;
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        setSize(.9F, 1.4F);
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public float getEyeHeight() {
        return height * .85F;
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    public boolean handleLavaMovement() {
        return worldObj.isMaterialInBB(boundingBox.contract(.001, .001, .001), Material.lava);
    }

    public boolean shouldSwim() {
        return isInWater() || handleLavaMovement();
    }

    public boolean shouldEnterWater() {
        return swimTimer < -200 && !isSitting() && getCommand() != 1;
    }

    public boolean shouldLeaveWater() {
        return swimTimer > 600 && !isSitting() && getCommand() != 1;
    }

    int swimTimerForQa() {
        return swimTimer;
    }

    void setSwimTimerForQa(int ticks) {
        swimTimer = ticks;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
    }

    public float getTongueLength() {
        return dataWatcher.getWatchableObjectFloat(LENGTH);
    }

    public void setTongueLength(float length) {
        dataWatcher.updateObject(LENGTH, Float.isFinite(length) ? MathHelper.clamp_float(length, 1, 10) : 1F);
    }

    public boolean isTongueOut() {
        return dataWatcher.getWatchableObjectByte(OUT) != 0;
    }

    private void setTongueOut(boolean out) {
        dataWatcher.updateObject(OUT, (byte) (out ? 1 : 0));
    }

    public boolean isBlinking() {
        return blinkProgress > 1 || blinkProgress < -1 || attackProgress > 1;
    }

    public boolean isBased() {
        String n = MobNameVariants.strip(getCommandSenderName());
        return n != null && n.toLowerCase(Locale.ROOT)
            .contains("pepe");
    }

    public boolean isOwner(EntityLivingBase e) {
        return e != null && isTamed()
            && e.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    @Override
    public boolean func_152114_e(EntityLivingBase e) {
        return isOwner(e);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase e) {
        if (isTamed() && (isOwner(e) || e instanceof EntityTameable && ((EntityTameable) e).isTamed()
            && !func_152113_b().isEmpty()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b()))) return true;
        return super.isOnSameTeam(e);
    }

    public boolean allied(Entity e) {
        return e == this || e instanceof EntityLivingBase && isOnSameTeam((EntityLivingBase) e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !allied(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !allied(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) return false;
        setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 3;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && WarpedToadRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityWarpedToad && other != this
            && isTamed()
            && ((EntityWarpedToad) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    @Override
    public EntityWarpedToad createChild(EntityAgeable mate) {
        return new EntityWarpedToad(worldObj);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == ModItems.WARPED_TOAD_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (!isTamed() && WarpedToadRegistry.isTamingFood(held)) {
            if (!worldObj.isRemote) {
                consume(p, held);
                boolean success = rand.nextInt(3) == 0;
                if (success) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setAttackTarget(null);
                }
                worldObj.setEntityState(this, (byte) (success ? 7 : 6));
            }
            return true;
        }
        if (isTamed() && WarpedToadRegistry.isFood(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                consume(p, held);
                heal(5);
            }
            return true;
        }
        if (super.interact(p)) return true;
        if (!isOwner(p) || WarpedToadRegistry.isFood(held)) return false;
        if (!worldObj.isRemote) {
            setCommand((getCommand() + 1) % 3);
            setSitting(getCommand() == 2);
            p.addChatMessage(
                new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        }
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("ToadSitting", isSitting());
        tag.setInteger("Command", getCommand());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("Command"));
        setSitting(tag.getBoolean("ToadSitting"));
        abortTongue();
        swimTimer = -100;
        leaping = false;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 5;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return (MobConfig.warpedToadSpawnRolls <= 1 || rand.nextInt(MobConfig.warpedToadSpawnRolls) == 0)
            && (worldObj.getBlock(x, y - 1, z)
                .isOpaqueCube()
                || worldObj.getBlock(x, y - 1, z)
                    .getMaterial() == Material.lava)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:warped_toad_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:warped_toad_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        Item item = rand.nextBoolean() ? Items.nether_wart : WarpedToadRegistry.getShroomlight();
        int count = rand.nextInt(2) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (item != null && count > 0) dropItem(item, count);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.WARPED_TOAD_SPAWN_EGG);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            swimTimer = shouldSwim() ? Math.max(0, swimTimer) + 1 : Math.min(0, swimTimer) - 1;
            dataWatcher.updateObject(JUMP, (byte) (onGround ? 0 : 1));
            if (onGround) leaping = false;
        }
        updatePoseAndTongue();
        if (ticksExisted <= 1200 && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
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
                + " yaw="
                + rotationYaw
                + " wet="
                + shouldSwim()
                + " timer="
                + swimTimer
                + " attack="
                + attackProgress);
    }

    void updatePoseAndTongue() {
        prevBlinkProgress = blinkProgress;
        prevAttackProgress = attackProgress;
        prevSitProgress = sitProgress;
        prevSwimProgress = swimProgress;
        prevJumpProgress = jumpProgress;
        prevReboundProgress = reboundProgress;
        blinkProgress = MathHelper.clamp_float(blinkProgress + (ticksExisted % 50 > 42 ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        swimProgress = MathHelper.clamp_float(swimProgress + (shouldSwim() ? 1 : -1), 0, 5);
        if (dataWatcher.getWatchableObjectByte(JUMP) != 0 && !isInWater()) {
            if (jumpProgress < 5) {
                jumpProgress += .5F;
                reboundProgress = Math.max(0, reboundProgress - 1);
            }
            if (jumpProgress >= 5) reboundProgress = Math.min(5, reboundProgress + .5F);
        } else {
            jumpProgress = Math.max(0, jumpProgress - 1);
            reboundProgress = Math.max(0, reboundProgress - 1);
        }
        if (isTongueOut() && attackProgress < 5) attackProgress++;
        if (!worldObj.isRemote && attackProgress > 0) {
            EntityLivingBase t = tongueVictim;
            if (t == null || t != getAttackTarget()
                || !t.isEntityAlive()
                || allied(t)
                || isSitting()
                || getDistanceSqToEntity(t) > 100
                || !canEntityBeSeen(t)) {
                abortTongue();
                return;
            }
            // The tongue goal turns it to its victim while the tongue is out.
            if (!isTongueOut()) {
                if (t instanceof EntityCrimsonMosquito) ((EntityCrimsonMosquito) t).setShrinking(true);
                double radius = attackProgress * .144 * getTongueLength(), yaw = Math.toRadians(rotationYaw);
                double dx = posX - radius * Math.sin(yaw) - t.posX, dy = posY + getEyeHeight() - t.height - t.posY,
                    dz = posZ + radius * Math.cos(yaw) - t.posZ;
                // Source omits posY, producing world-height-sized downward velocities. Keep the correct endpoint,
                // constrain a single pull to the active tongue reach, and let normal collision resolve it.
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz), factor = length > 10 ? 10 / length : 1;
                t.motionX = dx * factor;
                t.motionY = dy * factor;
                t.motionZ = dz * factor;
                t.velocityChanged = true;
                if (attackProgress == .5F) {
                    float before = t.getHealth() + t.getAbsorptionAmount();
                    float damage = t instanceof EntityCrimsonMosquito ? Float.MAX_VALUE
                        : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
                    boolean accepted = t.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
                        && t.getHealth() + t.getAbsorptionAmount() < before;
                    trace("TONGUE_HIT", "target=" + t.getEntityId() + " accepted=" + accepted + " damage=" + damage);
                }
            }
        }
        if (!worldObj.isRemote && attackProgress == 5 && isTongueOut()) {
            setTongueOut(false);
            attackProgress = 4;
        }
        if (attackProgress > 0 && !isTongueOut()) attackProgress -= .5F;
        if (!worldObj.isRemote && attackProgress == 0) releaseVictim();
    }

    public boolean beginTongue(EntityLivingBase t) {
        if (worldObj.isRemote || t == null
            || !t.isEntityAlive()
            || allied(t)
            || isSitting()
            || getDistanceSqToEntity(t) >= 64
            || !canEntityBeSeen(t)
            || attackProgress != 0
            || isTongueOut()) return false;
        setAttackTarget(t);
        tongueVictim = t;
        setTongueLength((float) getDistanceToEntity(t) + 2);
        setTongueOut(true);
        trace("TONGUE_START", "target=" + t.getEntityId() + " length=" + getTongueLength());
        return true;
    }

    private void releaseVictim() {
        if (tongueVictim instanceof EntityCrimsonMosquito) ((EntityCrimsonMosquito) tongueVictim).setShrinking(false);
        tongueVictim = null;
    }

    void abortTongue() {
        setTongueOut(false);
        releaseVictim();
        attackProgress = prevAttackProgress = 0;
    }

    @Override
    public void setDead() {
        releaseVictim();
        super.setDead();
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        if (attackProgress > 0 || jumpProgress > 0 || shouldSwim()) {
            renderYawOffset = rotationYaw;
            return limb;
        }
        return super.func_110146_f(yaw, limb);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isSitting()) strafe = forward = 0;
        if (!isSitting() && shouldSwim()) {
            if (!worldObj.isRemote) moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            if (getAttackTarget() == null) motionY -= .005;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private boolean free() {
        return !isSitting() && !isInLove() && getAttackTarget() == null && ridingEntity == null;
    }

    private void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("ToadTrace"))
            MobRewind.LOG.info("[ToadTrace17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    /** Food lying about that it goes for when it is free to: Alex's Mobs' {@code CreatureAITargetItems}. */
    @Override
    public boolean canTargetItem(ItemStack stack) {
        return WarpedToadRegistry.isFood(stack) && !isSitting()
            && !isInLove()
            && getAttackTarget() == null
            && ridingEntity == null;
    }

    @Override
    public void onGetItem(EntityItem item) {
        heal(5);
    }

    /** It follows its owner when told to. */
    @Override
    public boolean shouldFollow() {
        return getCommand() == 1 && free();
    }

    @Override
    public boolean shouldStopMoving() {
        return isSitting();
    }

    @Override
    public int getWaterSearchRange() {
        return 8;
    }

    /**
     * Alex's Mobs' {@code TongueAttack}: with prey, it hops after it and shoots out its tongue when within 8 blocks
     * and in sight, at most every 10 checks.
     */
    private static final class Tongue extends ModernGoal<EntityWarpedToad> {

        private int cooldown;

        Tongue(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = mob.getAttackTarget();
            return t != null && t.isEntityAlive()
                && !mob.allied(t)
                && !mob.isSitting()
                && !mob.isInLove()
                && mob.riddenByEntity == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            cooldown = 20;
            navigation().stop();
            mob.abortTongue();
        }

        @Override
        public void tick() {
            if (cooldown > 0) cooldown--;
            EntityLivingBase t = mob.getAttackTarget();
            if (t == null) return;
            if (cooldown == 0 && mob.beginTongue(t)) cooldown = 10;
            lookControl().setLookAt(t, 30, 30);
            if (mob.isTongueOut()) {
                // Alex's Mobs snaps it to face its victim while the tongue is out; it turns to it.
                navigation().stop();
                moveControl().face((float) Math.toDegrees(Math.atan2(t.posZ - mob.posZ, t.posX - mob.posX)) - 90, 0);
            } else navigation().moveTo(t, 1.4D);
        }
    }

    /**
     * Its {@code EntityAINearestTarget3D} for what the warped toad registry calls prey, one check in 50, within 32
     * blocks, that it sees within 8 or has a path to.
     */
    private static final class Prey extends ModernGoal<EntityWarpedToad> {

        private EntityLivingBase prey;

        Prey(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!mob.free() || random().nextInt(50) != 0) return false;
            prey = null;
            double best = 1024;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(32, 32, 32))) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = mob.getDistanceSqToEntity(e);
                if (e.isEntityAlive() && !mob.allied(e) && WarpedToadRegistry.isPrey(e) && d < best) {
                    prey = e;
                    best = d;
                }
            }
            return prey != null && (mob.getDistanceSqToEntity(prey) < 64 && mob.canEntityBeSeen(prey)
                || navigation().createPath(prey) != null);
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isEntityAlive()
                && !mob.allied(prey)
                && !mob.isSitting()
                && !mob.isInLove()
                && mob.getDistanceSqToEntity(prey) < 1024;
        }

        @Override
        public void start() {
            mob.setAttackTarget(prey);
        }

        @Override
        public void stop() {
            if (mob.getAttackTarget() == prey) mob.setAttackTarget(null);
            prey = null;
        }
    }
}
