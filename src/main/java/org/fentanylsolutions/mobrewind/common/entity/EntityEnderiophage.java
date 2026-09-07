/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.block.EnderiophageWorldData;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.ai.EnderiophageMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/**
 * Virus-like neutral hunter. Independent attachment preserves native single-rider vehicles and supports four phages.
 */
public final class EntityEnderiophage extends EntityAnimal implements IMob, IModernKnockbackEntity {

    private final EnderiophageMoveHelper movement;
    private boolean noAI, acting, dropping;
    private int fleeTime, attachTime, dismountCooldown, slowDownTicks, timeFlying, squishCooldown, searchTicks,
        repathTicks, wanderTicks;
    private UUID hostUuid, angryUuid;
    private EntityLivingBase host, angryEnderman;
    private boolean destination, landing;
    private double destinationX, destinationY, destinationZ;
    private float phase, rotationVelocity, pulse = .01F;
    public float prevPhagePitch, prevFlyProgress, flyProgress, prevEnderiophageScale = 1, lastTentacleAngle,
        tentacleAngle;

    public EntityEnderiophage(World w) {
        super(w);
        setSize(.85F, 1.95F);
        stepHeight = .6F;
        experienceValue = 5;
        rotationVelocity = 1F / (rand.nextFloat() + 1) * .2F;
        movement = new EnderiophageMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, w));
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(3);
            }

            @Override
            public boolean shouldExecute() {
                return !noAI;
            }

            @Override
            public void updateTask() {
                brain();
            }

            @Override
            public void resetTask() {
                stopMoving();
            }
        });
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 0F);
        dataWatcher.addObject(23, 1F);
        dataWatcher.addObject(24, -1);
        dataWatcher.addObject(25, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.15F);
    }

    private boolean flag(int n) {
        return (dataWatcher.getWatchableObjectByte(20) & n) != 0;
    }

    private void flag(int n, boolean b) {
        int f = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (b ? f | n : f & ~n));
    }

    public boolean isFlying() {
        return flag(1);
    }

    public void setFlying(boolean b) {
        if (b != isFlying() && movement != null) stopMoving();
        flag(1, b);
    }

    public boolean isMissingEye() {
        return flag(2);
    }

    public void setMissingEye(boolean b) {
        flag(2, b);
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public void setVariant(int v) {
        dataWatcher.updateObject(21, MathHelper.clamp_int(v, 0, 2));
    }

    public float getPhagePitch() {
        return dataWatcher.getWatchableObjectFloat(22);
    }

    public void setPhagePitch(float v) {
        dataWatcher.updateObject(22, Float.isFinite(v) ? MathHelper.clamp_float(v, -90, 10) : 0);
    }

    public float getPhageScale() {
        return dataWatcher.getWatchableObjectFloat(23);
    }

    public void setPhageScale(float v) {
        dataWatcher.updateObject(23, Float.isFinite(v) ? MathHelper.clamp_float(v, .2F, 1) : 1);
    }

    public boolean isAttached() {
        return dataWatcher.getWatchableObjectInt(24) >= 0;
    }

    public int passengerIndex() {
        return dataWatcher.getWatchableObjectInt(25);
    }

    public EntityLivingBase getHost() {
        if (worldObj.isRemote) {
            Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(24));
            return e instanceof EntityLivingBase ? (EntityLivingBase) e : null;
        }
        return host;
    }

    public int getFleeTime() {
        return fleeTime;
    }

    public int getAttachTime() {
        return attachTime;
    }

    public int getDismountCooldown() {
        return dismountCooldown;
    }

    public void setStandardFleeTime() {
        fleeTime = 20;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean b) {
        noAI = b;
        if (b) {
            stopMoving();
            setAttackTarget(null);
        }
    }

    @Override
    public boolean isAIEnabled() {
        return !noAI;
    }

    @Override
    protected void updateEntityActionState() {
        if (noAI) {
            moveForward = moveStrafing = 0;
            isJumping = false;
            return;
        }
        super.updateEntityActionState();
    }

    @Override
    public float getEyeHeight() {
        return 1.8F;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return null;
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return false;
    }

    @Override
    public boolean interact(EntityPlayer p) {
        return false;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:enderiophage_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block b) {
        if (!isFlying() && !isAttached()) playSound("mobrewind:enderiophage_walk", .4F, 1);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public void setRotationYawHead(float yaw) {}

    @Override
    protected void fall(float amount) {}

    @Override
    public void knockBack(Entity e, float amount, double x, double z) {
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
    protected void updateFallState(double d, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData d) {
        setSkinForDimension();
        return super.onSpawnWithEgg(d);
    }

    public void setSkinForDimension() {
        setVariant(worldObj.provider.dimensionId == -1 ? 2 : worldObj.provider.dimensionId == 0 ? 1 : 0);
    }

    public void onSpawnFromEffect() {
        prevEnderiophageScale = .2F;
        setPhageScale(.2F);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    public boolean getCanSpawnHere() {
        return EnderiophageRegistry
            .habitat(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)))
            && (MobConfig.enderiophageSpawnRolls <= 1 || rand.nextInt(MobConfig.enderiophageSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (dropping || worldObj.isRemote) return;
        dropping = true;
        if (worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot"))
            EnderiophageWorldData.queueItem(worldObj, posX, posY, posZ, new ItemStack(ModBlocks.CAPSID));
    }

    @Override
    public boolean attackEntityFrom(DamageSource d, float amount) {
        if (d == DamageSource.fall) return false;
        Entity e = d.getEntity();
        if (e instanceof EntityEnderman) amount = (amount + 1) * .35F;
        boolean hit = super.attackEntityFrom(d, amount);
        if (hit && !worldObj.isRemote && e instanceof EntityLivingBase && valid((EntityLivingBase) e)) {
            if (e instanceof EntityEnderman) {
                angryEnderman = (EntityLivingBase) e;
                angryUuid = e.getUniqueID();
            } else if (!isMissingEye()) setAttackTarget((EntityLivingBase) e);
        }
        return hit;
    }

    private boolean valid(EntityLivingBase v) {
        return isEntityAlive() && !noAI
            && v != null
            && v != this
            && v.isEntityAlive()
            && v.worldObj == worldObj
            && !(v instanceof EntityEnderiophage)
            && !isOnSameTeam(v)
            && (!(v instanceof EntityPlayer) || !((EntityPlayer) v).capabilities.disableDamage);
    }

    public boolean canHunt(EntityLivingBase v) {
        return valid(v) && (isMissingEye() ? v instanceof EntityEnderman
            : v instanceof EntityEndergrade || ModEffects.ENDER_FLU != null && v.isPotionActive(ModEffects.ENDER_FLU));
    }

    public int attachedCount(EntityLivingBase v) {
        int count = 0;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityEnderiophage.class, v.boundingBox.expand(4, 4, 4))) {
            EntityEnderiophage p = (EntityEnderiophage) o;
            if (p.isEntityAlive() && p.getHost() == v) count++;
        }
        return count;
    }

    public boolean tryAttach(EntityLivingBase v) {
        if (worldObj.isRemote || acting
            || !valid(v)
            || isAttached()
            || ridingEntity != null
            || dismountCooldown > 0
            || fleeTime > 0
            || isMissingEye() != (v instanceof EntityEnderman)
            || attachedCount(v) >= 4
            || !boundingBox.expand(.3, .3, .3)
                .intersectsWith(v.boundingBox)
            || !getEntitySenses().canSee(v)) return false;
        acting = true;
        try {
            if (!EnderiophageRegistry.permit(
                Kind.ATTACH,
                worldObj,
                this,
                v,
                MathHelper.floor_double(v.posX),
                MathHelper.floor_double(v.posY),
                MathHelper.floor_double(v.posZ),
                null) || !valid(v)
                || isAttached()
                || ridingEntity != null
                || dismountCooldown > 0
                || fleeTime > 0
                || isMissingEye() != (v instanceof EntityEnderman)
                || attachedCount(v) >= 4
                || !boundingBox.expand(.3, .3, .3)
                    .intersectsWith(v.boundingBox)
                || !getEntitySenses().canSee(v)) return false;
            boolean[] used = new boolean[4];
            for (Object o : worldObj.getEntitiesWithinAABB(EntityEnderiophage.class, v.boundingBox.expand(4, 4, 4))) {
                EntityEnderiophage p = (EntityEnderiophage) o;
                if (p.getHost() == v && p.passengerIndex() < 4) used[p.passengerIndex()] = true;
            }
            int index = 0;
            while (index < 3 && used[index]) index++;
            host = v;
            hostUuid = v.getUniqueID();
            dataWatcher.updateObject(24, v.getEntityId());
            dataWatcher.updateObject(25, index);
            attachTime = 0;
            stopMoving();
            motionX = motionY = motionZ = 0;
            trace("ATTACH");
            return true;
        } finally {
            acting = false;
        }
    }

    public void detach() {
        host = null;
        hostUuid = null;
        dataWatcher.updateObject(24, -1);
        attachTime = 0;
        dismountCooldown = 100;
        setAttackTarget(null);
        setFlying(true);
        trace("DETACH");
    }

    private void stopMoving() {
        destination = false;
        if (movement != null) movement.stop();
        getNavigator().clearPathEntity();
        moveForward = moveStrafing = 0;
    }

    @Override
    public void onLivingUpdate() {
        prevPhagePitch = getPhagePitch();
        prevFlyProgress = flyProgress;
        prevEnderiophageScale = getPhageScale();
        super.onLivingUpdate();
        flyProgress = approach(flyProgress, isFlying() ? 5 : 0, 1);
        lastTentacleAngle = tentacleAngle;
        phase += rotationVelocity;
        if (phase > Math.PI * 2) {
            if (worldObj.isRemote) phase = (float) Math.PI * 2;
            else {
                phase -= (float) Math.PI * 2;
                if (rand.nextInt(10) == 0) rotationVelocity = 1F / (rand.nextFloat() + 1) * .2F;
                worldObj.setEntityState(this, (byte) 19);
            }
        }
        if (phase < Math.PI) {
            float f = phase / (float) Math.PI;
            tentacleAngle = MathHelper.sin(f * f * (float) Math.PI) * 4.275F;
            pulse = f > .75F ? 1 : .01F;
        }
        if (!worldObj.isRemote) {
            if (dismountCooldown > 0) dismountCooldown--;
            if (slowDownTicks > 0) slowDownTicks--;
            if (squishCooldown > 0) squishCooldown--;
            if (getPhageScale() < 1) setPhageScale(getPhageScale() + .05F);
            if (isFlying()) timeFlying++;
            else timeFlying = 0;
            if (!noAI && isFlying() && pulse == 1 && squishCooldown == 0 && phase < Math.PI) {
                squishCooldown = 20;
                playSound("mobrewind:enderiophage_squish", 3, getSoundPitch());
            }
            resolveSavedHost();
            if (host != null) {
                if (!host.isEntityAlive() || host.worldObj != worldObj
                    || host instanceof EntityPlayer && ((EntityPlayer) host).capabilities.disableDamage) detach();
                else if (!noAI) {
                    attachTime++;
                    if (attachTime > 15) biteHost();
                }
            }
            if (fleeTime > 0) {
                fleeTime--;
                if (fleeTime == 0) clearOwnEndermanAnger();
            }
            setPhagePitch(approach(getPhagePitch(), isAttached() ? 0 : isFlying() ? -89 : 0, 10));
            if (!noAI && onGround && isFlying() && timeFlying > 100 && fleeTime == 0 && getAttackTarget() == null)
                setFlying(false);
        }
        if (isAttached()) positionOnHost();
        if (worldObj.isRemote) MobRewind.proxy.phageParticles(this, false);
        rotationYawHead = renderYawOffset = rotationYaw;
        prevRotationYawHead = prevRenderYawOffset = prevRotationYaw;
        if (!worldObj.isRemote && ticksExisted % 20 == 0) trace("TICK");
    }

    private static float approach(float from, float to, float rate) {
        return from + MathHelper.clamp_float(to - from, -rate, rate);
    }

    private void resolveSavedHost() {
        if (hostUuid == null || host != null) return;
        for (Object o : worldObj.loadedEntityList) if (o instanceof EntityLivingBase && ((Entity) o).getUniqueID()
            .equals(hostUuid)) {
                host = (EntityLivingBase) o;
                dataWatcher.updateObject(24, host.getEntityId());
                break;
            }
        // A missing host after load is not a reason to force its chunk or hold an invisible attachment forever.
        if (host == null && ticksExisted > 40) {
            hostUuid = null;
            dataWatcher.updateObject(24, -1);
            dismountCooldown = 100;
        }
    }

    private void positionOnHost() {
        EntityLivingBase v = getHost();
        if (v == null) return;
        double angle = Math.toRadians(v.renderYawOffset + passengerIndex() * 90), radius = v.width;
        setPosition(
            v.posX - radius * Math.sin(angle),
            v.posY + Math.max(0, v.getEyeHeight() * .25F),
            v.posZ + radius * Math.cos(angle));
        rotationYaw = v.renderYawOffset;
        prevRotationYaw = v.prevRenderYawOffset;
        motionX = motionY = motionZ = 0;
    }

    private void biteHost() {
        EntityLivingBase v = host;
        if (acting || !valid(v) || isMissingEye() != (v instanceof EntityEnderman)) {
            if (!noAI && host != null) detach();
            return;
        }
        acting = true;
        try {
            boolean end = v instanceof EntityEnderman;
            boolean missing = isMissingEye();
            if (!EnderiophageRegistry.permit(
                end ? Kind.STEAL_EYE : Kind.INFECT,
                worldObj,
                this,
                v,
                MathHelper.floor_double(v.posX),
                MathHelper.floor_double(v.posY),
                MathHelper.floor_double(v.posZ),
                null) || !valid(v) || host != v || missing != isMissingEye()) return;
            float before = v.getHealth() + v.getAbsorptionAmount();
            float damage = v.getHealth() > v.getMaxHealth() * .2F ? 6 : 1;
            if (!v.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
                || v.getHealth() + v.getAbsorptionAmount() >= before
                || !isEntityAlive()
                || noAI
                || host != v
                || missing != isMissingEye()) return;
            if (!v.isEntityAlive()) {
                detach();
                return;
            }
            dismountCooldown = 100;
            if (end) {
                setMissingEye(false);
                heal(5);
                v.addPotionEffect(new PotionEffect(Potion.blindness.id, 400));
                fleeTime = 400;
                angryEnderman = v;
                angryUuid = v.getUniqueID();
                playSound("random.orb", 1, getSoundPitch());
                detach();
            } else if (rand.nextInt(3) == 0 && ModEffects.ENDER_FLU != null) {
                PotionEffect old = v.getActivePotionEffect(ModEffects.ENDER_FLU);
                int duration = old == null ? 12000 : old.getDuration(),
                    amplifier = old == null ? 0 : Math.min(4, old.getAmplifier() + 1);
                PotionEffect next = new PotionEffect(ModEffects.ENDER_FLU.id, duration, amplifier);
                if (!v.isPotionApplicable(next)) return;
                v.addPotionEffect(next);
                PotionEffect added = v.getActivePotionEffect(ModEffects.ENDER_FLU);
                if (added != null && added.getAmplifier() >= amplifier) {
                    heal(5);
                    setMissingEye(true);
                    playSound("random.break", 1, getSoundPitch());
                    setRevengeTarget(null);
                    detach();
                }
            }
            trace("BITE");
        } finally {
            acting = false;
        }
    }

    private void clearOwnEndermanAnger() {
        if (angryEnderman instanceof EntityEnderman) {
            EntityEnderman e = (EntityEnderman) angryEnderman;
            if (e.getEntityToAttack() == this) e.setTarget(null);
            if (e.getAttackTarget() == this) e.setAttackTarget(null);
            if (e.getAITarget() == this) e.setRevengeTarget(null);
        }
        angryEnderman = null;
        angryUuid = null;
    }

    private void brain() {
        if (noAI || !isEntityAlive()) return;
        if (isAttached() || hostUuid != null || ridingEntity != null) {
            stopMoving();
            return;
        }
        if (fleeTime > 0) {
            setAttackTarget(null);
            if (angryEnderman == null && angryUuid != null && ticksExisted % 20 == 0)
                for (Object o : worldObj.loadedEntityList) if (o instanceof EntityEnderman && ((Entity) o).getUniqueID()
                    .equals(angryUuid)) {
                        angryEnderman = (EntityLivingBase) o;
                        break;
                    }
            if (!destination || --wanderTicks <= 0 || getDistanceSq(destinationX, destinationY, destinationZ) < 2)
                chooseFlight(true);
            if (destination) movement.setMoveTo(destinationX, destinationY, destinationZ, 1.3);
            return;
        }
        EntityLivingBase target = getAttackTarget();
        if (!valid(target) || isMissingEye() && !(target instanceof EntityEnderman)
            || !isMissingEye() && target instanceof EntityEnderman
            || target != null && getDistanceSqToEntity(target) > 1024) {
            setAttackTarget(null);
            target = null;
        }
        if (--searchTicks <= 0 && target == null) {
            searchTicks = 15;
            double distance = 256;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(16, 16, 16))) {
                EntityLivingBase v = (EntityLivingBase) o;
                double d = getDistanceSqToEntity(v);
                if (d < distance && canHunt(v) && attachedCount(v) < 4 && getEntitySenses().canSee(v)) {
                    distance = d;
                    target = v;
                }
            }
            setAttackTarget(target);
        }
        if (target != null) {
            if (attachedCount(target) >= 4) {
                setAttackTarget(null);
                stopMoving();
                return;
            }
            if (tryAttach(target)) return;
            if (target.posY > posY + 1.2 || isInWater()) setFlying(true);
            if (isFlying()) {
                getNavigator().clearPathEntity();
                movement.setMoveTo(target.posX, target.posY, target.posZ, getDistanceSqToEntity(target) < 16 ? 1.6 : 1);
            } else if (--repathTicks <= 0 || getNavigator().noPath()) {
                repathTicks = 10;
                getNavigator().tryMoveToEntityLiving(target, 1.2);
            }
            return;
        }
        if (isFlying()) {
            if (!destination || --wanderTicks <= 0 || getDistanceSq(destinationX, destinationY, destinationZ) < 2) {
                if (timeFlying > 50 && !overVoidOrWater()) chooseLanding();
                else chooseFlight(false);
            }
            if (destination) movement.setMoveTo(destinationX, destinationY, destinationZ, 1.3);
            if (landing && onGround) setFlying(false);
        } else if (isInWater() || overVoidOrWater()) {
            chooseFlight(false);
        } else if (getNavigator().noPath() && rand.nextInt(30) == 0) {
            if (rand.nextInt(12) == 0) chooseFlight(false);
            else {
                Vec3 pos = net.minecraft.entity.ai.RandomPositionGenerator.findRandomTarget(this, 10, 7);
                if (pos != null) getNavigator().tryMoveToXYZ(pos.xCoord, pos.yCoord, pos.zCoord, 1);
            }
        }
    }

    private int ground(int x, int z) {
        int top = Math.min(worldObj.getActualHeight() - 1, Math.max(1, MathHelper.floor_double(posY)));
        if (!worldObj.blockExists(x, top, z)) return -1;
        for (int y = top; y >= 0; y--) if (worldObj.getBlock(x, y, z)
            .getMaterial()
            .blocksMovement()) return y;
        return -1;
    }

    private boolean overVoidOrWater() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), g = ground(x, z);
        if (g < 0) return true;
        for (int y = g + 1; y <= MathHelper.floor_double(posY); y++) if (worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid()) return true;
        return false;
    }

    private void chooseFlight(boolean flee) {
        stopMoving();
        landing = false;
        setFlying(true);
        for (int i = 0; i < 8; i++) {
            double angle = flee && angryEnderman != null
                ? Math.atan2(posZ - angryEnderman.posZ, posX - angryEnderman.posX) + (rand.nextDouble() - .5)
                : rand.nextDouble() * Math.PI * 2;
            double radius = 9 + rand.nextInt(24), x = posX + Math.cos(angle) * radius,
                z = posZ + Math.sin(angle) * radius;
            int g = ground(MathHelper.floor_double(x), MathHelper.floor_double(z));
            double y = g < 0 ? Math.max(32, posY) : g + 6 + rand.nextInt(10);
            y = MathHelper.clamp_double(y, 2, worldObj.getActualHeight() - height - 1);
            if (clearDestination(x, y, z)) {
                destinationX = x;
                destinationY = y;
                destinationZ = z;
                destination = true;
                wanderTicks = 100;
                return;
            }
        }
    }

    private void chooseLanding() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), g = ground(x, z);
        if (g < 0) {
            chooseFlight(false);
            return;
        }
        double y = g + 1;
        if (clearDestination(posX, y, posZ)) {
            destinationX = posX;
            destinationY = y;
            destinationZ = posZ;
            destination = true;
            landing = true;
            wanderTicks = 100;
        } else chooseFlight(false);
    }

    private boolean clearDestination(double x, double y, double z) {
        if (!worldObj.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(x - width * .5, y, z - width * .5, x + width * .5, y + height, z + width * .5);
        return EnderiophageWorldData.clear(worldObj, box) && worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(posX, posY + height * .5, posZ),
            Vec3.createVectorHelper(x, y + height * .5, z)) == null;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += ((float) Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isAttached() || hostUuid != null) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (isFlying()) {
            double factor = noAI ? 1 : pulse * (slowDownTicks > 0 ? .33 : 1);
            motionX *= factor;
            motionZ *= factor;
            motionY *= noAI ? 1 : pulse * (slowDownTicks > 0 ? .1 : 1);
            if (!noAI && isCollidedHorizontally && movement.isUpdating()) motionY = Math.min(.3, motionY + .2);
            double speed = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            if (speed > .6) {
                motionX *= .6 / speed;
                motionY *= .6 / speed;
                motionZ *= .6 / speed;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionY *= .91;
            motionZ *= .91;
            fallDistance = 0;
        } else {
            super.moveEntityWithHeading(noAI ? 0 : strafe, noAI ? 0 : forward);
            if (!onGround && motionY < 0) motionY *= .6;
        }
    }

    @Override
    public void applyEntityCollision(Entity e) {
        if (e == getHost()
            || isAttached() && e instanceof EntityEnderiophage && ((EntityEnderiophage) e).getHost() == getHost())
            return;
        super.applyEntityCollision(e);
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 19) phase = 0;
        else super.handleHealthUpdate(id);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Flying", isFlying());
        n.setBoolean("MissingEye", isMissingEye());
        n.setInteger("Variant", getVariant());
        n.setFloat("PhageScale", getPhageScale());
        n.setInteger("SlowDownTicks", slowDownTicks);
        n.setInteger("FleeTime", fleeTime);
        n.setInteger("DismountCooldown", dismountCooldown);
        n.setInteger("AttachTime", attachTime);
        n.setInteger("AttachmentIndex", passengerIndex());
        if (hostUuid != null) n.setString("PhageHost", hostUuid.toString());
        if (angryUuid != null) n.setString("AngryEnderman", angryUuid.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setFlying(n.getBoolean("Flying"));
        setMissingEye(n.getBoolean("MissingEye"));
        setVariant(n.getInteger("Variant"));
        setPhageScale(n.hasKey("PhageScale") ? n.getFloat("PhageScale") : 1);
        prevEnderiophageScale = getPhageScale();
        slowDownTicks = Math.max(0, n.getInteger("SlowDownTicks"));
        fleeTime = MathHelper.clamp_int(n.getInteger("FleeTime"), 0, 400);
        dismountCooldown = MathHelper.clamp_int(n.getInteger("DismountCooldown"), 0, 100);
        attachTime = Math.max(0, n.getInteger("AttachTime"));
        dataWatcher.updateObject(25, MathHelper.clamp_int(n.getInteger("AttachmentIndex"), 0, 3));
        hostUuid = uuid(n.getString("PhageHost"));
        angryUuid = uuid(n.getString("AngryEnderman"));
        setNoAI(n.getBoolean("NoAI"));
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void trace(String action) {
        if (!MobRewind.isDebugMode() || !hasCustomNameTag()
            || !getCustomNameTag().startsWith("PhageQa")
            || ticksExisted > 2400) return;
        MobRewind.LOG.info(
            "[EnderiophageTrace] {} id={} tick={} pos={},{},{} yaw={} flying={} missingEye={} host={} attach={} flee={} cooldown={} pulse={}",
            action,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            rotationYaw,
            isFlying(),
            isMissingEye(),
            host == null ? -1 : host.getEntityId(),
            attachTime,
            fleeTime,
            dismountCooldown,
            pulse);
    }
}
