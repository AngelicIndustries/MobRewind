/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.straddler.StraddlerEvent;
import industries.angelic.mobrewind.api.straddler.StraddlerRegistry;
import industries.angelic.mobrewind.common.entity.ai.StraddlerGoals;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Lava-surface artillery. No ranged ammo gate: the source count watcher is only saved metadata. */
public final class EntityStraddler extends EntityMob implements IAnimatedEntity {

    /** Alex's Mobs' {@code LavaPathNavigator}: it walks over lava and through fire as on ground. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.with(
        Ground.walker()
            .withCosts(8.0, 0.0)
            .lavaSafe(true));

    public static final Behavior<EntityStraddler> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityStraddler>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    // Alex's Mobs' EntityAINearestTarget3D: a box as tall as it is wide, so it sees prey up on a ledge.
                    .add(2, "players", p -> new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, true))
                    .add(3, "villagers", p -> new EntityAINearestTarget3D<>(p, NAV, EntityVillager.class, true))
                    .build(),
                ModernGoals.<EntityStraddler>goalSelector()
                    .add(1, "shoot", p -> new StraddlerGoals.Shoot(p, NAV))
                    .add(7, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 8.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    // LookAtPlayerGoal(this, Strider.class, 8.0F): striders as the registry knows them.
                    .add(
                        9,
                        "lookAtStrider",
                        p -> new LookGoals.LookAtPlayer<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            8.0F,
                            0.02F,
                            e -> StraddlerRegistry.strider((EntityLivingBase) e)))
                    .build(),
                ModernGoals.controls(EntityStraddler::isNoAI)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_LAUNCH = Animation.create(30);
    private static final Animation[] ANIMATIONS = { ANIMATION_LAUNCH };
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private double beforeTravelX, beforeTravelZ;
    private boolean noAI, launching, emitted;

    public EntityStraddler(World world) {
        super(world);
        setSize(1.65F, 3);
        stepHeight = .6F;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(28);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        Hosts.setNoAI(this, value);
        if (value) setAttackTarget(null);
    }

    @Override
    public int getTotalArmorValue() {
        return 5;
    }

    @Override
    protected float applyArmorCalculations(DamageSource d, float amount) {
        return d.isUnblockable() ? amount : EntityAlligatorSnappingTurtle.armoredDamage(amount, 5, 0);
    }

    @Override
    public void knockBack(net.minecraft.entity.Entity e, float amount, double x, double z) {
        double d = Math.sqrt(x * x + z * z);
        if (d < 1E-8) return;
        double resistance = 1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        if (resistance <= 0) return;
        motionX = motionX * .5 - x / d * .4 * resistance;
        motionZ = motionZ * .5 - z / d * .4 * resistance;
        motionY = Math.min(.4, motionY * .5 + .4 * resistance);
    }

    @Override
    public boolean attackEntityFrom(DamageSource d, float amount) {
        if (d.isFireDamage()) return false;
        float hp = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase revenge = getAITarget(), target = getAttackTarget();
        net.minecraft.entity.Entity old = entityToAttack;
        EntityPlayer p = attackingPlayer;
        int recent = recentlyHit;
        boolean hit = super.attackEntityFrom(d, amount);
        if (getHealth() + getAbsorptionAmount() >= hp) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(revenge);
            setAttackTarget(target);
            entityToAttack = old;
            attackingPlayer = p;
            recentlyHit = recent;
            return false;
        }
        return hit;
    }

    public int getStradpoleCount() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setStradpoleCount(int count) {
        dataWatcher.updateObject(20, MathHelper.clamp_int(count, 0, 100000));
    }

    public boolean shouldShoot() {
        return true;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:straddler_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:straddler_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected void fall(float distance) {
        if (StraddlerLiquids.depth(this, Material.lava) <= 0) super.fall(distance);
    }

    @Override
    protected float func_110146_f(float yaw, float amount) {
        renderYawOffset = rotationYaw;
        return amount;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            boolean lava = StraddlerLiquids.depth(this, Material.lava) > 0;
            float oldForward = moveForward;
            float speed = (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()
                * (animation == ANIMATION_LAUNCH ? .5F : 1)
                * (lava ? .2F : 1);
            setAIMoveSpeed(speed);
            setMoveForward(oldForward);
            if (lava || isInWater()) {
                // Modern LivingEntity zeros below .003; legacy zeros below .005 before travel.
                // Preserve the narrow source-valid range so slow lava acceleration can accumulate.
                if (motionX == 0 && Math.abs(beforeTravelX) >= .003 && Math.abs(beforeTravelX) < .005)
                    motionX = beforeTravelX;
                if (motionZ == 0 && Math.abs(beforeTravelZ) >= .003 && Math.abs(beforeTravelZ) < .005)
                    motionZ = beforeTravelZ;
                if (lava) {
                    double depth = StraddlerLiquids.depth(this, Material.lava);
                    // Preserve deep buoyancy; settle toward half-submersion without zeroing horizontal intent.
                    motionY = MathHelper.clamp_double((depth - .5) * .2, -.1, .2);
                    fallDistance = 0;
                }
                moveFlying(strafe, forward, speed);
                moveEntity(motionX, motionY, motionZ);
                motionX *= .9F;
                motionY *= .9F;
                motionZ *= .9F;
                if (getAttackTarget() == null && !lava) motionY -= .005;
                if (lava && StraddlerLiquids.depth(this, Material.lava) <= .52) onGround = true;
            } else super.moveEntityWithHeading(strafe, forward);
        }
        prevLimbSwingAmount = limbSwingAmount;
        double x = posX - prevPosX, z = posZ - prevPosZ;
        float gait = Math.min(1, (float) Math.sqrt(x * x + z * z) * 4);
        limbSwingAmount += (gait - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public void onLivingUpdate() {
        beforeTravelX = motionX;
        beforeTravelZ = motionZ;
        super.onLivingUpdate();
        if (!worldObj.isRemote && !noAI && isEntityAlive() && animation == ANIMATION_LAUNCH) {
            if (animationTick == 2) playSound("random.bow", 2, .8F + rand.nextFloat() * .4F);
            if (animationTick == 20 && !emitted) {
                emitted = true;
                launch(getAttackTarget());
            }
        }
        if (!worldObj.isRemote && ticksExisted % 10 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " anim="
                + animationTick
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId()));
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    boolean launch(EntityLivingBase target) {
        if (worldObj.isRemote || launching || noAI || !validTarget(target)) return false;
        launching = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.LAUNCH, this, null))
                || !validTarget(target)
                || noAI
                || !isEntityAlive()) return false;
            EntityStradpole pole = new EntityStradpole(worldObj);
            pole.setParentId(getUniqueID());
            pole.setPosition(posX, posY + getEyeHeight(), posZ);
            double x = target.posX - posX, y = target.posY + target.getEyeHeight() - 1.1F - pole.posY,
                z = target.posZ - posZ;
            pole.shoot(x, y + Math.sqrt(x * x + y * y + z * z) * .2, z, 2, 0);
            if (!worldObj.getCollidingBoundingBoxes(pole, pole.boundingBox)
                .isEmpty() || !worldObj.spawnEntityInWorld(pole)) return false;
            if (!validTarget(target) || !isEntityAlive() || noAI) {
                pole.setDead();
                return false;
            }
            playSound("random.bow", 2, 1 / (rand.nextFloat() * .4F + .8F));
            trace("LAUNCH", "pole=" + pole.getEntityId() + " target=" + target.getEntityId());
            return true;
        } finally {
            launching = false;
        }
    }

    public boolean validTarget(EntityLivingBase target) {
        return target != null && target.isEntityAlive()
            && target.worldObj == worldObj
            && getDistanceSqToEntity(target) <= 32 * 32
            && canEntityBeSeen(target)
            && !(target instanceof EntityStraddler)
            && !(target instanceof EntityStradpole)
            && (!(target instanceof EntityPlayer) || !((EntityPlayer) target).capabilities.disableDamage);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && (MobConfig.straddlerSpawnRolls <= 1 || rand.nextInt(MobConfig.straddlerSpawnRolls) == 0)
            && StraddlerRegistry.base(worldObj.getBlock(x, y, z), worldObj.getBlockMetadata(x, y, z))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (rand.nextFloat() < .2F + .05F * looting) entityDropItem(new ItemStack(ModItems.STRADDLITE), 0);
        int count = rand.nextInt(4) + Math.round(rand.nextFloat() * looting);
        ItemStack stone = StraddlerRegistry.basaltDrop();
        if (count > 0 && stone != null) {
            stone.stackSize = count;
            entityDropItem(stone, 0);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("StradpoleCount", getStradpoleCount());
        n.setBoolean("NoAI", noAI);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setStradpoleCount(n.getInteger("StradpoleCount"));
        setNoAI(n.getBoolean("NoAI"));
        animation = NO_ANIMATION;
        animationTick = 0;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value == null ? NO_ANIMATION : value;
        animationTick = 0;
        emitted = false;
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

    public void startLaunch() {
        if (animation != ANIMATION_LAUNCH) AnimationHandler.INSTANCE.sendAnimationMessage(this, ANIMATION_LAUNCH);
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && MobConfig.debugStraddler)
            MobRewind.LOG.info("[STRADDLERTRACE17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }
}
