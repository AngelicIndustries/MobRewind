/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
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

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.moose.MooseRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernGroundMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public class EntityMoose extends EntityAnimal
    implements IAnimatedEntity, IModernBabyGrowthAnimal, IModernKnockbackEntity {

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
    private final ModernGroundMoveHelper move;

    public EntityMoose(World world) {
        super(world);
        setSize(1.7F, 2.4F);
        stepHeight = 1.1F;
        move = new ModernGroundMoveHelper(this);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(move);
        ((AccessorEntityLiving) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, world));
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, new JostleGoal());
        tasks.addTask(3, new EntityAIPanic(this, 1.25) {

            @Override
            public boolean shouldExecute() {
                return isChild() && super.shouldExecute();
            }
        });
        tasks.addTask(4, new MeleeGoal());
        tasks.addTask(5, new EntityAIMate(this, 1) {

            @Override
            public boolean shouldExecute() {
                return getAttackTarget() == null && super.shouldExecute();
            }
        });
        EntityAIFollowParent follow = new EntityAIFollowParent(this, 1.1);
        follow.setMutexBits(1);
        tasks.addTask(6, follow);
        tasks.addTask(7, new TemptGoal());
        tasks.addTask(7, new ModernRandomStrollGoal(this, 1, 120, 14, 7) {

            @Override
            public boolean shouldExecute() {
                return free() && partner == null && getAnimation() == NO_ANIMATION && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return free() && partner == null && getAnimation() == NO_ANIMATION && super.continueExecuting();
            }
        });
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 15));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false) {

            @Override
            public boolean shouldExecute() {
                return !isChild() && super.shouldExecute();
            }
        });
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
            org.fentanylsolutions.mobrewind.common.event.MooseHeadgearHandler.knock(t, t.posX - posX, t.posZ - posZ, 1);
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
        if (move != null) move.stop();
        if (cooldown) jostleCooldown = 500 + rand.nextInt(2000);
        if (other != null && other.partner == this) {
            other.partner = null;
            other.jostleTimer = 0;
            other.forceJostle = false;
            other.setJostling(false);
            other.setJostleAngle(0);
            other.move.stop();
            other.getNavigator()
                .clearPathEntity();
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

    private final class MeleeGoal extends EntityAIBase {

        int cooldown, repath;

        MeleeGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = getAttackTarget();
            return !isChild() && t != null && t.isEntityAlive();
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void resetTask() {
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            EntityLivingBase t = getAttackTarget();
            getLookHelper().setLookPositionWithEntity(t, 30, getVerticalFaceSpeed());
            if (--repath <= 0) {
                getNavigator().tryMoveToEntityLiving(t, 1.1);
                repath = 4 + rand.nextInt(7);
            }
            if (cooldown > 0) cooldown--;
            if (cooldown == 0 && getDistanceSqToEntity(t) <= width * 2 * width * 2 + t.width && canEntityBeSeen(t)) {
                attackEntityAsMob(t);
                cooldown = 20;
            }
        }
    }

    private final class TemptGoal extends EntityAIBase {

        EntityPlayer p;
        int cooldown;

        TemptGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!free() || partner != null) return false;
            p = worldObj.getClosestPlayerToEntity(EntityMoose.this, 10);
            return p != null && MooseRegistry.isFood(p.getHeldItem());
        }

        public boolean continueExecuting() {
            return p != null && p.isEntityAlive()
                && free()
                && partner == null
                && getDistanceSqToEntity(p) < 100
                && MooseRegistry.isFood(p.getHeldItem());
        }

        public void resetTask() {
            p = null;
            cooldown = 34;
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(p, 30, getVerticalFaceSpeed());
            if (getDistanceSqToEntity(p) < 6.25) getNavigator().clearPathEntity();
            else getNavigator().tryMoveToEntityLiving(p, 1.1);
        }
    }

    private final class JostleGoal extends EntityAIBase {

        float angle;

        JostleGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!canJostle()) return false;
            if (partner != null) return true;
            if (!forceJostle && rand.nextInt(30) != 0) return false;
            EntityMoose nearest = null;
            double best = 256;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityMoose.class, boundingBox.expand(16, 16, 16))) {
                EntityMoose m = (EntityMoose) o;
                double d = getDistanceSqToEntity(m);
                if (m != EntityMoose.this && m.canJostle() && m.partner == null && d < best) {
                    nearest = m;
                    best = d;
                }
            }
            if (nearest != null) forceJostleWith(nearest);
            return partner != null;
        }

        public boolean continueExecuting() {
            return canJostle() && partner != null && partner.canJostle() && getDistanceSqToEntity(partner) < 1024;
        }

        public void startExecuting() {
            jostleTimer = 0;
            angle = 0;
            forceJostle = false;
            jostleDirection = rand.nextBoolean();
            if (partner != null) partner.jostleDirection = jostleDirection;
        }

        public void resetTask() {
            endJostle(false);
            getNavigator().clearPathEntity();
        }

        public void updateTask() {
            if ((ticksExisted & 1) == 0) return;
            EntityMoose other = partner;
            if (other == null) return;
            double dx = posX - other.posX, dz = posZ - other.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if (d <= 4.5) {
                faceEntity(other, 30, 30);
                renderYawOffset = rotationYawHead = rotationYaw;
            }
            setJostling(d <= 4.5);
            if (d < 4) {
                getNavigator().clearPathEntity();
                move.strafe(-.5F, 0);
            } else if (d > 4.5) {
                // Avoid selecting a sideways grid node each time a small shove crosses the contact band.
                if (d < 6 && canEntityBeSeen(other)
                    && worldObj
                        .getCollidingBoundingBoxes(
                            EntityMoose.this,
                            boundingBox.addCoord(-dx / d * (d - 4.25), 0, -dz / d * (d - 4.25)))
                        .isEmpty()) {
                    getNavigator().clearPathEntity();
                    move.setMoveTo(posX - dx / d * (d - 4.25), posY, posZ - dz / d * (d - 4.25), 1);
                } else getNavigator().tryMoveToEntityLiving(other, 1);
            } else {
                getNavigator().clearPathEntity();
                if (jostleDirection) {
                    angle = Math.min(30, angle + 1);
                    move.strafe(0, -.2F);
                } else {
                    angle = Math.max(-30, angle - 1);
                    move.strafe(0, .2F);
                }
                if (rand.nextInt(55) == 0 && onGround) pushFrom(other, .2F);
                if (rand.nextInt(25) == 0 && onGround)
                    playSound("mobrewind:moose_jostle", getSoundPitch(), getSoundVolume());
                setJostleAngle(angle);
                if (jostleTimer % 60 == 0 || rand.nextInt(80) == 0)
                    other.jostleDirection = jostleDirection = !jostleDirection;
                jostleTimer++;
                other.jostleTimer++;
                if (jostleTimer > 1000 || Math.abs(posY - other.posY) > 2) {
                    pushFrom(other, .9F);
                    other.pushFrom(EntityMoose.this, .9F);
                    endJostle(true);
                }
            }
        }
    }
}
