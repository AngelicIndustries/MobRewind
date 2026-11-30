/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.moose.MooseRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

public class EntityMoose extends EntityAnimal
    implements IAnimatedEntity, IModernBabyGrowthAnimal, IModernKnockbackEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its foods from {@link MooseRegistry}. As
     * before, it neither breeds nor follows a tempter while it has a target, and doesn't wander off in love, after a
     * target, with a jostling partner or while grazing.
     */
    public static final Behavior<EntityMoose> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityMoose>targetSelector()
                    .add(1, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityMoose>goalSelector()
                    .add(1, "float", p -> new FloatGoal<>(p, NAV))
                    .add(2, "jostle", JostleGoal::new)
                    .add(3, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                    .add(4, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.1D, true))
                    .add(
                        5,
                        "breed",
                        p -> ModernGoals.onlyWhen(mob -> mob.getAttackTarget() == null, new BreedGoal<>(p, NAV, 1.0D)))
                    .add(6, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(
                        7,
                        "tempt",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.free() && mob.partner == null,
                            new TemptGoal<>(p, NAV, 1.1D, MooseRegistry::isFood, false)))
                    .add(
                        7,
                        "wander",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.free() && mob.partner == null && mob.getAnimation() == NO_ANIMATION,
                            new AnimalAIWanderRanged<>(p, NAV, 120, 1.0D, 14, 7)))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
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

    public static final Animation ANIMATION_EAT_GRASS = Animation.create(30), ANIMATION_ATTACK = Animation.create(15);
    private static final Animation[] ANIMATIONS = { ANIMATION_ATTACK, ANIMATION_EAT_GRASS };
    private static final int ANTLERS = 20, JOSTLE = 21, ANGLE = 22, SNOW = 23, DAY = 24000;
    private Animation animation = NO_ANIMATION;
    private int animationTick, snowTimer;
    public int timeUntilAntlerDrop = 7 * DAY + rand.nextInt(3) * DAY, jostleCooldown = 100 + rand.nextInt(40),
        jostleTimer;
    public float jostleProgress, prevJostleProgress, prevJostleAngle;
    private EntityMoose partner;
    private boolean permanentSnow, jostleDirection, forceJostle;

    public EntityMoose(World world) {
        super(world);
        setSize(1.7F, 2.4F);
        stepHeight = 1.1F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ANTLERS, (byte) 1);
        dataWatcher.addObject(JOSTLE, (byte) 0);
        dataWatcher.addObject(ANGLE, 0F);
        dataWatcher.addObject(SNOW, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(55);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.5);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(7.5);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        setSize(1.7F, 2.4F);
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    public boolean isAntlered() {
        return dataWatcher.getWatchableObjectByte(ANTLERS) != 0;
    }

    public void setAntlered(boolean antlers) {
        dataWatcher.updateObject(ANTLERS, (byte) (antlers ? 1 : 0));
        if (!antlers && !worldObj.isRemote) endJostle(false);
    }

    public boolean isJostling() {
        return dataWatcher.getWatchableObjectByte(JOSTLE) != 0;
    }

    public void setJostling(boolean jostle) {
        dataWatcher.updateObject(JOSTLE, (byte) (jostle ? 1 : 0));
    }

    public float getJostleAngle() {
        return dataWatcher.getWatchableObjectFloat(ANGLE);
    }

    public void setJostleAngle(float angle) {
        dataWatcher.updateObject(ANGLE, Float.isFinite(angle) ? MathHelper.clamp_float(angle, -30, 30) : 0F);
    }

    public boolean isSnowy() {
        return dataWatcher.getWatchableObjectByte(SNOW) != 0;
    }

    public void setSnowy(boolean snow) {
        dataWatcher.updateObject(SNOW, (byte) (snow ? 1 : 0));
    }

    boolean permanentSnowForQa() {
        return permanentSnow;
    }

    EntityMoose partnerForQa() {
        return partner;
    }

    @Override
    public void setAttackTarget(EntityLivingBase t) {
        if (t == null || !isChild()) super.setAttackTarget(t);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof EntityWolf || attacker instanceof EntityOrca) amount = (amount + 1) * 3;
        float before = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && accepted && getHealth() + getAbsorptionAmount() < before) {
            endJostle(false);
            if (isChild() && attacker instanceof EntityLivingBase)
                for (Object o : worldObj.getEntitiesWithinAABB(EntityMoose.class, boundingBox.expand(16, 10, 16))) {
                    EntityMoose adult = (EntityMoose) o;
                    if (!adult.isChild() && adult.getAttackTarget() == null)
                        adult.setAttackTarget((EntityLivingBase) attacker);
                }
        }
        return accepted;
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        if (worldObj.isRemote || isChild() || e == null) return false;
        if (animation == NO_ANIMATION) setAnimation(ANIMATION_ATTACK);
        return true;
    }

    void attackContact() {
        EntityLivingBase t = getAttackTarget();
        if (worldObj.isRemote || isChild()
            || t == null
            || !t.isEntityAlive()
            || getDistanceSqToEntity(t) > width * 2 * width * 2 + t.width
            || !canEntityBeSeen(t)) return;
        float damage = !isAntlered() ? 3
            : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        if (t instanceof EntityWolf || t instanceof EntityOrca) damage = 2;
        float before = t.getHealth() + t.getAbsorptionAmount();
        double vx = t.motionX, vy = t.motionY, vz = t.motionZ;
        boolean changed = t.velocityChanged;
        boolean accepted = t.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
            && t.getHealth() + t.getAbsorptionAmount() < before;
        if (accepted)
            industries.angelic.mobrewind.common.event.MooseHeadgearHandler.knock(t, t.posX - posX, t.posZ - posZ, 1);
        else {
            t.motionX = vx;
            t.motionY = vy;
            t.motionZ = vz;
            t.velocityChanged = changed;
        }
        trace("ATTACK", "target=" + t.getEntityId() + " accepted=" + accepted + " damage=" + damage);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return MooseRegistry.isFood(s) && getGrowingAge() == 0 && !isInLove();
    }

    @Override
    public EntityMoose createChild(EntityAgeable other) {
        return new EntityMoose(worldObj);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityMoose && other != this && isInLove() && other.isInLove();
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack s = p.getHeldItem();
        if (s != null && s.getItem() == ModItems.MOOSE_SPAWN_EGG) return s.getItem()
            .itemInteractionForEntity(s, p, this);
        if (s != null && s.getItem() == Items.name_tag) return false;
        if (MooseRegistry.isFood(s)) {
            if (getGrowingAge() != 0 || isInLove()) return false;
            if (!worldObj.isRemote) {
                if (rand.nextInt(5) == 0) {
                    consume(p, s);
                    func_146082_f(p);
                    endJostle(false);
                } else worldObj.setEntityState(this, (byte) 6);
            }
            return true;
        }
        if (s != null && s.getItem() == Item.getItemFromBlock(Blocks.snow_layer) && !isSnowy()) {
            if (!worldObj.isRemote) {
                consume(p, s);
                permanentSnow = true;
                setSnowy(true);
                playSound("step.snow", getSoundVolume(), getSoundPitch());
            }
            return true;
        }
        if (s != null && s.getItem() instanceof ItemSpade && isSnowy()) {
            if (!worldObj.isRemote) {
                permanentSnow = false;
                setSnowy(false);
                if (!p.capabilities.isCreativeMode) s.damageItem(1, p);
                playSound("dig.snow", getSoundVolume(), getSoundPitch());
            }
            return true;
        }
        return super.interact(p);
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == 6) {
            for (int i = 0; i < 7; i++) worldObj.spawnParticle(
                "smoke",
                posX + (rand.nextDouble() - .5) * width * 2,
                posY + rand.nextDouble() * height + .5,
                posZ + (rand.nextDouble() - .5) * width * 2,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        } else super.handleHealthUpdate(status);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Antlered", isAntlered());
        tag.setInteger("AntlerTime", timeUntilAntlerDrop);
        tag.setInteger("JostlingCooldown", jostleCooldown);
        tag.setBoolean("Snowy", isSnowy());
        tag.setBoolean("SnowPerm", permanentSnow);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setAntlered(!tag.hasKey("Antlered") || tag.getBoolean("Antlered"));
        if (tag.hasKey("AntlerTime"))
            timeUntilAntlerDrop = MathHelper.clamp_int(tag.getInteger("AntlerTime"), 0, 9 * DAY);
        jostleCooldown = MathHelper.clamp_int(tag.getInteger("JostlingCooldown"), 0, 2499);
        setSnowy(tag.getBoolean("Snowy"));
        permanentSnow = tag.getBoolean("SnowPerm");
        endJostle(false);
        setAnimation(NO_ANIMATION);
        snowTimer = 0;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        net.minecraft.block.Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.mooseSpawnRolls <= 1 || rand.nextInt(MobConfig.mooseSpawnRolls) == 0)
            && (below == Blocks.grass || below == Blocks.snow_layer
                || below == Blocks.snow && worldObj.getBlockLightValue(x, y, z) > 8)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:moose_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:moose_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hit, int looting) {
        dropItem(
            isBurning() ? ModItems.COOKED_MOOSE_RIBS : ModItems.MOOSE_RIBS,
            1 + rand.nextInt(3) + Math.round(rand.nextFloat() * Math.max(0, looting)));
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.MOOSE_SPAWN_EGG);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevJostleProgress = jostleProgress;
        prevJostleAngle = getJostleAngle();
        jostleProgress = MathHelper.clamp_float(jostleProgress + (isJostling() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            if (jostleCooldown > 0) jostleCooldown--;
            tickAntlers();
            if (--snowTimer <= 0) {
                snowTimer = 200 + rand.nextInt(400);
                updateSnow();
            }
            if (partner != null && (!canJostle() || !partner.canJostle() || getDistanceSqToEntity(partner) > 1024))
                endJostle(false);
            if (animation == NO_ANIMATION && free()
                && partner == null
                && rand.nextInt(120) == 0
                && worldObj.getBlock(
                    MathHelper.floor_double(posX),
                    MathHelper.floor_double(posY) - 1,
                    MathHelper.floor_double(posZ)) == Blocks.grass
                && rand.nextInt(3) == 0) setAnimation(ANIMATION_EAT_GRASS);
            if (animation == ANIMATION_ATTACK && animationTick == 8) attackContact();
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (ticksExisted <= 2400 && ticksExisted % 20 == 0) trace(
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
                + " jostle="
                + isJostling()
                + " timer="
                + jostleTimer
                + " partner="
                + (partner == null ? -1 : partner.getEntityId()));
    }

    void tickAntlers() {
        if (worldObj.isRemote) return;
        if (timeUntilAntlerDrop > 0) timeUntilAntlerDrop--;
        if (timeUntilAntlerDrop == 0) {
            if (isAntlered()) {
                setAntlered(false);
                dropItem(ModItems.MOOSE_ANTLER, 1);
                timeUntilAntlerDrop = (2 + rand.nextInt(3)) * DAY;
            } else {
                setAntlered(true);
                timeUntilAntlerDrop = (7 + rand.nextInt(3)) * DAY;
            }
        }
    }

    void updateSnow() {
        if (worldObj.isRemote) return;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (isSnowy()) {
            if (!permanentSnow && (isBurning() || isInWater() || !EntityGrizzlyBear.isSnowingAt(worldObj, x, y + 1, z)))
                setSnowy(false);
        } else if (EntityGrizzlyBear.isSnowingAt(worldObj, x, y, z)) setSnowy(true);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInWater()) {
            double oldY = posY;
            moveFlying(strafe, forward, .02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .98;
            motionY *= .8;
            motionZ *= .98;
            motionY -= .02;
            if (isCollidedHorizontally && isOffsetPositionInLiquid(motionX, motionY + .6 - posY + oldY, motionZ))
                motionY = .3;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private boolean free() {
        return getAttackTarget() == null && !isInLove();
    }

    private boolean canJostle() {
        return isEntityAlive() && !isChild()
            && isAntlered()
            && free()
            && animation == NO_ANIMATION
            && jostleCooldown == 0;
    }

    void forceJostleWith(EntityMoose other) {
        if (other == null || other == this || !canJostle() || !other.canJostle()) return;
        partner = other;
        other.partner = this;
        forceJostle = other.forceJostle = true;
    }

    private void endJostle(boolean cooldown) {
        EntityMoose other = partner;
        partner = null;
        jostleTimer = 0;
        forceJostle = false;
        setJostling(false);
        setJostleAngle(0);
        if (cooldown) jostleCooldown = 500 + rand.nextInt(2000);
        if (other != null && other.partner == this) {
            other.partner = null;
            other.jostleTimer = 0;
            other.forceJostle = false;
            other.setJostling(false);
            other.setJostleAngle(0);
            if (cooldown) other.jostleCooldown = 500 + other.rand.nextInt(2000);
        }
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote) endJostle(false);
        super.setDead();
    }

    private void pushFrom(EntityMoose other, float strength) {
        if (!onGround) return;
        double dx = posX - other.posX, dz = posZ - other.posZ, r = Math.sqrt(dx * dx + dz * dz);
        if (r < .001) return;
        motionX = motionX * .5 + dx / r * strength;
        motionY = .3;
        motionZ = motionZ * .5 + dz / r * strength;
        velocityChanged = true;
    }

    private void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("MooseTrace"))
            MobRewind.LOG.info("[MooseTrace17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        if (a == animation) return;
        animation = a == null ? NO_ANIMATION : a;
        animationTick = 0;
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
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    /**
     * Alex's Mobs' {@code MooseAIJostle}: an antlered adult with nothing else to do and no cooldown left picks the
     * nearest other within 16 blocks that can jostle, which takes it as its partner too. The two close to 4 to 4.5
     * blocks apart and, facing each other, circle side to side with antlers locked, shoving now and then, until a
     * thousand of its ticks pass or one ends up 2 blocks above the other; then they push apart and leave it for 25 to
     * 125 seconds. It runs every other tick, as modern goals tick.
     */
    private static final class JostleGoal extends ModernGoal<EntityMoose> {

        private float angle;
        private boolean odd;
        private float strafeForward;
        private float strafeRight;
        private boolean strafing;

        JostleGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!mob.canJostle()) return false;
            if (mob.partner != null) return true;
            if (!mob.forceJostle && random().nextInt(30) != 0) return false;
            EntityMoose nearest = null;
            double best = 256;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityMoose.class, mob.boundingBox.expand(16, 16, 16))) {
                EntityMoose m = (EntityMoose) o;
                double d = mob.getDistanceSqToEntity(m);
                if (m != mob && m.canJostle() && m.partner == null && d < best) {
                    nearest = m;
                    best = d;
                }
            }
            if (nearest != null) mob.forceJostleWith(nearest);
            return mob.partner != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.canJostle() && mob.partner != null
                && mob.partner.canJostle()
                && mob.getDistanceSqToEntity(mob.partner) < 1024;
        }

        @Override
        public void start() {
            mob.jostleTimer = 0;
            angle = 0;
            strafing = false;
            mob.forceJostle = false;
            mob.jostleDirection = random().nextBoolean();
            if (mob.partner != null) mob.partner.jostleDirection = mob.jostleDirection;
        }

        @Override
        public void stop() {
            mob.endJostle(false);
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityMoose other = mob.partner;
            if (other == null) return;
            odd = !odd;
            if (!odd) return;
            count(other);
            // A modern strafe lasts a tick and modern goals tick every other one, so it strafes every other tick.
            if (strafing) moveControl().strafe(strafeForward, strafeRight, other);
        }

        private void count(EntityMoose other) {
            double dx = mob.posX - other.posX, dz = mob.posZ - other.posZ, d = Math.sqrt(dx * dx + dz * dz);
            mob.setJostling(d <= 4.5);
            strafing = d <= 4.5;
            if (d < 4) {
                navigation().stop();
                strafeForward = -.5F;
                strafeRight = 0;
            } else if (d > 4.5) {
                navigation().moveTo(other, 1.0D);
            } else {
                navigation().stop();
                strafeForward = 0;
                if (mob.jostleDirection) {
                    angle = Math.min(30, angle + 1);
                    strafeRight = -.2F;
                } else {
                    angle = Math.max(-30, angle - 1);
                    strafeRight = .2F;
                }
                if (random().nextInt(55) == 0 && mob.onGround) mob.pushFrom(other, .2F);
                if (random().nextInt(25) == 0 && mob.onGround)
                    mob.playSound("mobrewind:moose_jostle", mob.getSoundPitch(), mob.getSoundVolume());
                mob.setJostleAngle(angle);
                if (mob.jostleTimer % 60 == 0 || random().nextInt(80) == 0)
                    other.jostleDirection = mob.jostleDirection = !mob.jostleDirection;
                mob.jostleTimer++;
                other.jostleTimer++;
                if (mob.jostleTimer > 1000 || Math.abs(mob.posY - other.posY) > 2) {
                    mob.pushFrom(other, .9F);
                    other.pushFrom(mob, .9F);
                    mob.endJostle(true);
                }
            }
        }
    }
}
