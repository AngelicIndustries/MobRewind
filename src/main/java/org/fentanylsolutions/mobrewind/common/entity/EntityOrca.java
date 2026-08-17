/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.OrcaLookHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.OrcaMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Faithful 1.7.10 adaptation of Alex's Mobs' Orca. */
public final class EntityOrca extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal {

    public static final Animation ANIMATION_BITE = Animation.create(8);
    public static final Animation ANIMATION_TAILSWING = Animation.create(20);
    public static final int MAX_AIR = 4800;
    public static final int MAX_MOISTNESS = 2400;

    private static final Animation[] ANIMATIONS = { ANIMATION_BITE, ANIMATION_TAILSWING };
    private static final int MOISTNESS_WATCHER = 20;
    private static final int VARIANT_WATCHER = 21;
    private static final int[] JUMP_DISTANCES = { 0, 1, 4, 5, 6, 7, 10 };
    private static final double ATTACK_DAMAGE = 10;
    private static final double MAX_SHORE_HOP_HORIZONTAL_SPEED = 0.2D;
    private static final float MAX_SHORE_HOP_YAW_CHANGE = 10;
    private static final float MAX_SHORE_WATER_TURN = 20;
    private static final float SHORE_PIVOT_THRESHOLD = 45;
    private static final double SHORE_PIVOT_SPEED = 0.025D;
    private static final double SHORE_WATER_HOP_SPEED = 0.18D;
    private static final int SHORE_WATER_SEARCH_RADIUS = 24;
    private static final int SHORE_WATER_VERTICAL_RADIUS = 8;
    private static final double MOVEMENT_SPEED = 1.35D;

    public int jumpCooldown;

    private final OrcaMoveHelper orcaMoveHelper;
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private int blockBreakCounter;
    private boolean qaBoatTest;
    private boolean qaMoveOverride;
    private double qaMoveX;
    private double qaMoveY;
    private double qaMoveZ;
    private double qaMoveSpeed;
    private boolean hasShoreWaterTarget;
    private int shoreWaterX;
    private int shoreWaterY;
    private int shoreWaterZ;
    private int shoreWaterSearchCooldown;

    public EntityOrca(World world) {
        super(world);
        setSize(3.75F, 1.75F);
        orcaMoveHelper = new OrcaMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(orcaMoveHelper);
        ((AccessorEntityLiving) (Object) this).mobrewind$setLookHelper(new OrcaLookHelper(this, orcaMoveHelper));
        // Modern Mob runs a full goal-selector pass every other entity tick. Legacy scans every third tick and
        // updates active goals every tick, so scan at the modern cadence and gate ordinary-goal updates below.
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) (Object) targetTasks).mobrewind$setTickRate(2);
        getNavigator().setAvoidsWater(false);
        getNavigator().setCanSwim(true);
        configureTasks();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(MOISTNESS_WATCHER, Integer.valueOf(MAX_MOISTNESS));
        dataWatcher.addObject(VARIANT_WATCHER, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.7D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(MOVEMENT_SPEED);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(ATTACK_DAMAGE);
    }

    private void configureTasks() {
        tasks.addTask(0, new BreathAirGoal());
        tasks.addTask(2, new SwimWithPlayerGoal(4));
        tasks.addTask(4, new RandomSwimGoal(1, 10));
        tasks.addTask(4, new EntityAILookIdle(this));
        tasks.addTask(5, new LookAtPlayerGoal());
        tasks.addTask(5, new IdleJumpGoal(10));
        tasks.addTask(6, new MeleeJumpGoal());
        tasks.addTask(6, new MeleeGoal(1.2D));
        tasks.addTask(8, new FollowBoatGoal());

        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        targetTasks.addTask(
            3,
            new EntityAINearestTarget3D(this, EntityLivingBase.class, 200, false, true, new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity entity) {
                    return entity instanceof EntityLivingBase && OrcaPreyRegistry.isPrey((EntityLivingBase) entity);
                }
            }));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return 1;
    }

    @Override
    protected float func_110146_f(float movementYaw, float limbSwing) {
        if (!worldObj.isRemote) return super.func_110146_f(movementYaw, limbSwing);

        float beforePreviousBodyYaw = prevRenderYawOffset;
        float beforePreviousHeadYaw = prevRotationYawHead;
        float beforeBodyYaw = renderYawOffset;
        float beforeHeadYaw = rotationYawHead;
        // In 1.7, renderYawOffset is reconstructed locally from horizontal displacement; it is not synchronized
        // with the server. That is unsuitable for a large swimming model whose whole body consumes netHeadYaw:
        // collision can leave the local body more than 90 degrees behind the synchronized travel/head rotations.
        // Anchor the rendered body to travel yaw and express head yaw on the same 360-degree branch. The latter is
        // orientation-preserving but prevents equivalent angles such as +41 and -319 from becoming a 360-degree
        // model rotation.
        renderYawOffset = rotationYaw;
        rotationYawHead = resolveClientHeadYaw(rotationYaw, rotationYawHead, isDryRenderYawLocked());
        if (isDryRenderYawLocked()) {
            // S19 head-look packets are applied immediately, while the matching S14 travel yaw is interpolated over
            // three client ticks. EntityLivingBase snapshots that future head yaw before onLivingUpdate advances the
            // travel yaw, producing one frame where ModelOrca receives a large netHeadYaw and twists its whole body.
            // A beached Orca has no independent head, so both interpolation pairs must use the travel-yaw history.
            prevRenderYawOffset = prevRotationYaw;
            prevRotationYawHead = prevRotationYaw;
        }
        if (isTraceOrca() && ticksExisted <= 1200
            && (Math.abs(beforePreviousBodyYaw - prevRenderYawOffset) > 0.01F
                || Math.abs(beforePreviousHeadYaw - prevRotationYawHead) > 0.01F
                || Math.abs(MathHelper.wrapAngleTo180_float(beforeBodyYaw - renderYawOffset)) > 0.01F
                || Math.abs(beforeHeadYaw - rotationYawHead) > 0.01F))
            trace(
                "CLIENT_RENDER_YAW_BRIDGE",
                "previousTravel=" + prevRotationYaw
                    + " previousBody="
                    + beforePreviousBodyYaw
                    + "->"
                    + prevRenderYawOffset
                    + " previousHead="
                    + beforePreviousHeadYaw
                    + "->"
                    + prevRotationYawHead
                    + " travel="
                    + rotationYaw
                    + " body="
                    + beforeBodyYaw
                    + "->"
                    + renderYawOffset
                    + " head="
                    + beforeHeadYaw
                    + "->"
                    + rotationYawHead
                    + " netHead="
                    + MathHelper.wrapAngleTo180_float(rotationYawHead - renderYawOffset));
        return limbSwing;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationYawHead(float networkHeadYaw) {
        // Do not let an immediate head-look packet get one to three interpolation ticks ahead of a beached Orca's
        // travel yaw. In water the head remains independent and keeps vanilla packet handling.
        rotationYawHead = resolveClientHeadYaw(rotationYaw, networkHeadYaw, isDryRenderYawLocked());
    }

    public boolean isDryRenderYawLocked() {
        return !isInWater() && jumpCooldown == 0;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 1;
    }

    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        // 1.7 hard-codes 300 when a land-breathing mob recovers air. Preserve the source Orca's long air supply.
        if (isEntityAlive() && !isInsideOfMaterial(Material.water)) setAir(MAX_AIR);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        // This is the single final-state lock for ordinary dry ticks. Controllers may do their normal bookkeeping,
        // but a beached Orca uses its whole model as its "head", so the state exposed to body-yaw calculation and
        // networking must not contain an independent head pose. Breaches retain their dedicated pitch/yaw handling.
        if (!isInWater() && jumpCooldown == 0) {
            renderYawOffset = rotationYaw;
            rotationYawHead = rotationYaw;
            rotationPitch = 0;
        }
        if (jumpCooldown > 0) {
            --jumpCooldown;
            rotationPitch = (float) (-motionY * 180D / Math.PI);
        }

        if (!worldObj.isRemote) {
            updateMoistureAndLandHop();
            performAnimatedCombat();
            removeMightFromHostilePlayer();
        } else if (isInWater() && getMotionLengthSquared() > 0.03D) {
            spawnSwimWake();
        }

        AnimationHandler.INSTANCE.updateAnimations(this);
        if (isTraceOrca() && ticksExisted <= 1200) trace(
            "TICK",
            "side=" + (worldObj.isRemote ? "client" : "server")
                + " tick="
                + ticksExisted
                + " pos=("
                + posX
                + ","
                + posY
                + ","
                + posZ
                + ") motion=("
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + ") pitch="
                + rotationPitch
                + " yaw="
                + rotationYaw
                + " bodyYaw="
                + renderYawOffset
                + " headYaw="
                + rotationYawHead
                + " water="
                + isInWater()
                + " wet="
                + isWet()
                + " ground="
                + onGround
                + " hcol="
                + isCollidedHorizontally
                + " vcol="
                + isCollidedVertically
                + " fall="
                + fallDistance
                + " health="
                + getHealth()
                + " air="
                + getAir()
                + " moisture="
                + getMoistness()
                + " jumpCooldown="
                + jumpCooldown
                + " animation="
                + animationName()
                + " animationTick="
                + animationTick
                + " target="
                + (getAttackTarget() == null ? -1 : getAttackTarget().getEntityId())
                + " wanted="
                + orcaMoveHelper.isUpdating()
                + " wantedPos=("
                + orcaMoveHelper.getTargetX()
                + ","
                + orcaMoveHelper.getTargetY()
                + ","
                + orcaMoveHelper.getTargetZ()
                + ")");
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        breakBlocks();
        if (qaMoveOverride) setSwimTarget(qaMoveX, qaMoveY, qaMoveZ, qaMoveSpeed);
    }

    private void updateMoistureAndLandHop() {
        if (isWet()) {
            setMoistness(MAX_MOISTNESS);
            hasShoreWaterTarget = false;
            shoreWaterSearchCooldown = 0;
            return;
        }
        setMoistness(getMoistness() - 1);
        if (getMoistness() <= 0) attackEntityFrom(DamageSource.generic, 1);
        findShoreWaterTarget();
        if (onGround) {
            double beforeMotionX = motionX;
            double beforeMotionY = motionY;
            double beforeMotionZ = motionZ;
            float beforeYaw = rotationYaw;
            float beforeBodyYaw = renderYawOffset;
            float beforeHeadYaw = rotationYawHead;
            float beforePitch = rotationPitch;
            int beforeJumpCooldown = jumpCooldown;
            float desiredYaw;
            float maximumTurn;
            if (hasShoreWaterTarget) {
                desiredYaw = yawForHorizontalMotion(shoreWaterX + 0.5D - posX, shoreWaterZ + 0.5D - posZ, rotationYaw);
                maximumTurn = MAX_SHORE_WATER_TURN;
            } else {
                desiredYaw = rotationYaw + (rand.nextFloat() * 2 - 1) * MAX_SHORE_HOP_YAW_CHANGE;
                maximumTurn = MAX_SHORE_HOP_YAW_CHANGE;
            }
            rotationYaw = turnTowardYaw(rotationYaw, desiredYaw, maximumTurn);
            float remainingTurn = Math.abs(MathHelper.wrapAngleTo180_float(desiredYaw - rotationYaw));
            double horizontalSpeed = hasShoreWaterTarget
                ? remainingTurn > SHORE_PIVOT_THRESHOLD ? SHORE_PIVOT_SPEED : SHORE_WATER_HOP_SPEED
                : 0.08D + rand.nextFloat() * (MAX_SHORE_HOP_HORIZONTAL_SPEED - 0.08D);
            // Turning hops barely translate. Once aligned, the impulse follows the body toward a fixed water
            // target, so an Orca that was spawned facing inland cannot keep flopping farther inland.
            motionX = shoreHopMotionX(rotationYaw, horizontalSpeed);
            motionY += 0.5D;
            motionZ = shoreHopMotionZ(rotationYaw, horizontalSpeed);
            renderYawOffset = rotationYaw;
            rotationYawHead = rotationYaw;
            // A breach cooldown can still be active after landing on shore. Its airborne pitch tracking makes each
            // subsequent land hop seesaw nose-first, so end that state as soon as the Orca is beached.
            jumpCooldown = 0;
            rotationPitch = 0;
            onGround = false;
            velocityChanged = true;
            trace(
                "LAND_HOP",
                "beforeMotion=(" + beforeMotionX
                    + ","
                    + beforeMotionY
                    + ","
                    + beforeMotionZ
                    + ") waterTarget="
                    + (hasShoreWaterTarget ? "(" + shoreWaterX + "," + shoreWaterY + "," + shoreWaterZ + ")" : "none")
                    + " desiredYaw="
                    + desiredYaw
                    + " remainingTurn="
                    + remainingTurn
                    + " forwardImpulse=("
                    + motionX
                    + ",0.5,"
                    + motionZ
                    + ") afterMotion=("
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + ") yaw="
                    + beforeYaw
                    + "->"
                    + rotationYaw
                    + " bodyYaw="
                    + beforeBodyYaw
                    + "->"
                    + renderYawOffset
                    + " headYaw="
                    + beforeHeadYaw
                    + "->"
                    + rotationYawHead
                    + " pitch="
                    + beforePitch
                    + "->"
                    + rotationPitch
                    + " jumpCooldown="
                    + beforeJumpCooldown
                    + "->"
                    + jumpCooldown
                    + " horizontalSpeed="
                    + horizontalSpeed
                    + " collisions=(ground="
                    + onGround
                    + ",horizontal="
                    + isCollidedHorizontally
                    + ",vertical="
                    + isCollidedVertically
                    + ")"
                    + " moisture="
                    + getMoistness());
        } else if (hasShoreWaterTarget && isCollidedHorizontally && motionY > 0.05D) {
            float desiredYaw = yawForHorizontalMotion(
                shoreWaterX + 0.5D - posX,
                shoreWaterZ + 0.5D - posZ,
                rotationYaw);
            float remainingTurn = Math.abs(MathHelper.wrapAngleTo180_float(desiredYaw - rotationYaw));
            if (remainingTurn <= SHORE_PIVOT_THRESHOLD) {
                // Entity collision zeros horizontal velocity at the foot of a one-block rise before the upward
                // part of the hop has cleared it. Preserve the forward component while ascending; otherwise a
                // large Orca retries the exact same blocked first frame forever.
                motionX = shoreHopMotionX(rotationYaw, SHORE_WATER_HOP_SPEED);
                motionZ = shoreHopMotionZ(rotationYaw, SHORE_WATER_HOP_SPEED);
                trace(
                    "SHORE_OBSTACLE_RETRY",
                    "waterTarget=(" + shoreWaterX
                        + ","
                        + shoreWaterY
                        + ","
                        + shoreWaterZ
                        + ") motion=("
                        + motionX
                        + ","
                        + motionY
                        + ","
                        + motionZ
                        + ") remainingTurn="
                        + remainingTurn);
            }
        }
    }

    private void findShoreWaterTarget() {
        double targetDeltaX = shoreWaterX + 0.5D - posX;
        double targetDeltaZ = shoreWaterZ + 0.5D - posZ;
        double maximumCachedDistance = SHORE_WATER_SEARCH_RADIUS + 4;
        if (hasShoreWaterTarget
            && targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ
                <= maximumCachedDistance * maximumCachedDistance
            && isShoreWaterTarget(shoreWaterX, shoreWaterY, shoreWaterZ)) return;

        hasShoreWaterTarget = false;
        if (shoreWaterSearchCooldown > 0) {
            --shoreWaterSearchCooldown;
            return;
        }
        // Missing water is the expensive case. Retry once per second instead of scanning ~26k blocks every tick.
        shoreWaterSearchCooldown = 20;
        int centerX = MathHelper.floor_double(posX);
        int centerY = MathHelper.floor_double(boundingBox.minY);
        int centerZ = MathHelper.floor_double(posZ);
        double closestDistance = Double.MAX_VALUE;
        for (int x = centerX - SHORE_WATER_SEARCH_RADIUS; x <= centerX + SHORE_WATER_SEARCH_RADIUS; ++x) {
            for (int z = centerZ - SHORE_WATER_SEARCH_RADIUS; z <= centerZ + SHORE_WATER_SEARCH_RADIUS; ++z) {
                for (int y = centerY + 2; y >= centerY - SHORE_WATER_VERTICAL_RADIUS; --y) {
                    if (!isShoreWaterTarget(x, y, z)) continue;
                    double deltaX = x + 0.5D - posX;
                    double deltaY = y + 0.5D - posY;
                    double deltaZ = z + 0.5D - posZ;
                    double distance = deltaX * deltaX + deltaZ * deltaZ + deltaY * deltaY * 0.25D;
                    if (distance >= closestDistance) continue;
                    closestDistance = distance;
                    shoreWaterX = x;
                    shoreWaterY = y;
                    shoreWaterZ = z;
                    hasShoreWaterTarget = true;
                }
            }
        }
        if (hasShoreWaterTarget) trace(
            "SHORE_WATER_TARGET",
            "target=(" + shoreWaterX + "," + shoreWaterY + "," + shoreWaterZ + ") distanceSq=" + closestDistance);
    }

    private boolean isShoreWaterTarget(int x, int y, int z) {
        if (!isWater(x, y, z) || isWater(x, y + 1, z)) return false;
        // Aim inside the water rather than at a single wet shoreline block. A 3x3 surface is enough to carry the
        // center of the 3.75-block-wide Orca across the edge before land control releases it.
        for (int offsetX = -1; offsetX <= 1; ++offsetX)
            for (int offsetZ = -1; offsetZ <= 1; ++offsetZ) if (!isWater(x + offsetX, y, z + offsetZ)) return false;
        return true;
    }

    private void spawnSwimWake() {
        float yaw = rotationYaw * (float) Math.PI / 180;
        float sideX = MathHelper.cos(yaw) * 0.9F;
        float sideZ = MathHelper.sin(yaw) * 0.9F;
        float behind = 1.2F - rand.nextFloat() * 0.7F;
        double viewX = -MathHelper.sin(yaw);
        double viewY = -MathHelper.sin(rotationPitch * (float) Math.PI / 180);
        double viewZ = MathHelper.cos(yaw);
        for (int i = 0; i < 2; ++i) {
            worldObj.spawnParticle(
                "bubble",
                posX - viewX * behind + sideX,
                posY - viewY,
                posZ - viewZ * behind + sideZ,
                0,
                0,
                0);
            worldObj.spawnParticle(
                "bubble",
                posX - viewX * behind - sideX,
                posY - viewY,
                posZ - viewZ * behind - sideZ,
                0,
                0,
                0);
        }
    }

    private void performAnimatedCombat() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || getDistanceToEntity(target) >= target.width + width + 2) return;
        if (animation == ANIMATION_BITE && animationTick == 4) hitAnimatedTarget(target, false);
        if (animation == ANIMATION_TAILSWING && animationTick == 6) {
            hitAnimatedTarget(target, true);
            float yaw = rotationYaw * (float) Math.PI / 180;
            target.knockBack(this, 1, MathHelper.sin(yaw), -MathHelper.cos(yaw));
            target.motionY += clamp(
                1 - getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(),
                0,
                1) * 0.4F;
            target.velocityChanged = true;
        }
    }

    private void hitAnimatedTarget(EntityLivingBase target, boolean tail) {
        float damage = getDamageAgainst(target);
        boolean accepted = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        trace(
            tail ? "TAIL_HIT" : "BITE_HIT",
            "tick=" + animationTick
                + " damage="
                + damage
                + " accepted="
                + accepted
                + " target="
                + target.getEntityId());
        if (accepted) playSound("random.splash", 1, 1);
    }

    public void onJumpHit(EntityLivingBase target) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean accepted = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        trace("JUMP_HIT", "damage=" + damage + " accepted=" + accepted + " target=" + target.getEntityId());
        if (accepted) playSound("random.splash", 1, 1);
    }

    private float getDamageAgainst(EntityLivingBase target) {
        return calculateAttackDamage(
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(),
            OrcaPreyRegistry.takesDoubleDamage(target));
    }

    private void removeMightFromHostilePlayer() {
        EntityLivingBase target = getAttackTarget();
        if (target instanceof EntityPlayer && ModEffects.ORCAS_MIGHT != null
            && target.isPotionActive(ModEffects.ORCAS_MIGHT)) target.removePotionEffect(ModEffects.ORCAS_MIGHT.id);
    }

    private void breakBlocks() {
        if (blockBreakCounter > 0) {
            --blockBreakCounter;
            return;
        }
        boolean broke = false;
        int minX = (int) Math.round(boundingBox.minX);
        int maxX = (int) Math.round(boundingBox.maxX);
        int minY = (int) Math.round(boundingBox.minY) - 1;
        int maxY = Math.min(127, (int) Math.round(boundingBox.maxY) + 1);
        int minZ = (int) Math.round(boundingBox.minZ);
        int maxZ = (int) Math.round(boundingBox.maxZ);
        for (int x = minX; x <= maxX; ++x) {
            for (int y = minY; y <= maxY; ++y) {
                for (int z = minZ; z <= maxZ; ++z) {
                    if (!worldObj.blockExists(x, y, z) || !OrcaBreakableRegistry.isBreakable(worldObj, x, y, z))
                        continue;
                    Block block = worldObj.getBlock(x, y, z);
                    if (block == Blocks.air || block.getMaterial()
                        .isLiquid()) continue;
                    motionX *= 0.6D;
                    motionZ *= 0.6D;
                    broke = true;
                    trace(
                        "BREAK",
                        "pos=(" + x + "," + y + "," + z + ") block=" + Block.blockRegistry.getNameForObject(block));
                    if (OrcaBreakableRegistry.isIceReplacement(worldObj, x, y, z)) {
                        worldObj.func_147480_a(x, y, z, false);
                        worldObj.setBlock(x, y, z, Blocks.water, 0, 3);
                    } else {
                        worldObj.func_147480_a(x, y, z, true);
                    }
                }
            }
        }
        if (broke) blockBreakCounter = 20;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.9D;
            motionY *= 0.9D;
            motionZ *= 0.9D;
            if (getAttackTarget() == null) motionY -= 0.005D;
            prevLimbSwingAmount = limbSwingAmount;
            float moved = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ) * 4;
            if (moved > 1) moved = 1;
            limbSwingAmount += (moved - limbSwingAmount) * 0.4F;
            limbSwing += limbSwingAmount;
        } else {
            boolean traceLandTravel = isTraceOrca() && ticksExisted <= 600 && !isInWater();
            if (traceLandTravel) trace(
                "LAND_TRAVEL_BEGIN",
                "pos=(" + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + ") motion=("
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + ") input=("
                    + strafe
                    + ","
                    + forward
                    + ") aiSpeed="
                    + getAIMoveSpeed()
                    + " moveForward="
                    + moveForward
                    + " yaw="
                    + rotationYaw
                    + " ground="
                    + onGround
                    + " collisions=(horizontal="
                    + isCollidedHorizontally
                    + ",vertical="
                    + isCollidedVertically
                    + ") boundsY=("
                    + boundingBox.minY
                    + ","
                    + boundingBox.maxY
                    + ")");
            super.moveEntityWithHeading(strafe, forward);
            if (traceLandTravel) trace(
                "LAND_TRAVEL_END",
                "pos=(" + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + ") motion=("
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + ") yaw="
                    + rotationYaw
                    + " ground="
                    + onGround
                    + " collisions=(horizontal="
                    + isCollidedHorizontally
                    + ",vertical="
                    + isCollidedVertically
                    + ") fall="
                    + fallDistance
                    + " boundsY=("
                    + boundingBox.minY
                    + ","
                    + boundingBox.maxY
                    + ")");
        }
    }

    @Override
    protected void fall(float distance) {
        fallDistance = 0;
    }

    @Override
    protected void updateFallState(double distance, boolean landed) {
        // Breaches are part of ordinary Orca locomotion and may end on a shoreline. Never let that movement hurt it.
        fallDistance = 0;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        Animation selected = isInWater() && rand.nextBoolean() ? ANIMATION_TAILSWING : ANIMATION_BITE;
        AnimationHandler.INSTANCE.sendAnimationMessage(this, selected);
        trace(
            "ATTACK_SELECT",
            "type=" + (selected == ANIMATION_TAILSWING ? "tail" : "bite") + " target=" + target.getEntityId());
        return true;
    }

    public boolean shouldUseJumpAttack(EntityLivingBase target) {
        if (jumpCooldown != 0) return false;
        if (!target.isInWater()) return true;
        int x = MathHelper.floor_double(target.posX);
        int y = MathHelper.floor_double(target.boundingBox.minY);
        int z = MathHelper.floor_double(target.posZ);
        return worldObj.getBlock(x, y + 2, z)
            .getMaterial() != Material.water
            && worldObj.getBlock(x, y + 3, z)
                .getMaterial() != Material.water;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return false;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    protected boolean canDespawn() {
        // EntityAnimal disables despawning in 1.7; the source Orca explicitly opts wild individuals back in.
        return !isTamed();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 4;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        return isValidSpawnHeight(y, worldObj.provider.getAverageGroundLevel()) && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water
            && rand.nextInt(6) == 0
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAir(MAX_AIR);
        setMoistness(MAX_MOISTNESS);
        setVariant(determineVariant(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)));
        rotationPitch = 0;
        trace("SPAWN", "variant=" + getVariant() + " pos=(" + posX + "," + posY + "," + posZ + ")");
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == Items.fish && stack.getItemDamage() == 1;
    }

    @Override
    public EntityOrca createChild(EntityAgeable mate) {
        return new EntityOrca(worldObj);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.ORCA_SPAWN_EGG);
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 1 + rand.nextInt(3);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.orca.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.orca.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.orca.death";
    }

    public int getMoistness() {
        return dataWatcher.getWatchableObjectInt(MOISTNESS_WATCHER);
    }

    public void setMoistness(int moisture) {
        dataWatcher.updateObject(MOISTNESS_WATCHER, Integer.valueOf(moisture));
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT_WATCHER);
    }

    public boolean isShoreReturnActive() {
        return hasShoreWaterTarget;
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT_WATCHER, Integer.valueOf(Math.max(0, Math.min(3, variant))));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("Moistness", getMoistness());
        nbt.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setMoistness(nbt.hasKey("Moistness") ? nbt.getInteger("Moistness") : MAX_MOISTNESS);
        setVariant(
            nbt.hasKey("Variant") ? nbt.getInteger("Variant")
                : determineVariant(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)));
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation value) {
        animation = value;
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

    public boolean isTraceOrca() {
        String name = getCustomNameTag();
        return name != null && name.startsWith("OrcaTrace");
    }

    public void trace(String event, String details) {
        if (isTraceOrca()) MobRewind.LOG.info(
            "[ORCATRACE17] {} side={} id={} name={} tick={} {}",
            event,
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            getCustomNameTag(),
            ticksExisted,
            details);
    }

    private String animationName() {
        if (animation == ANIMATION_BITE) return "bite";
        if (animation == ANIMATION_TAILSWING) return "tail";
        return "none";
    }

    static int determineVariant(int x, int z) {
        if (z < 0) return x < 0 ? 1 : 0;
        return x < 0 ? 3 : 2;
    }

    static boolean isValidSpawnHeight(int y, int seaLevel) {
        return y > 45 && y < seaLevel;
    }

    static float calculateAttackDamage(float baseDamage, boolean doubled) {
        return doubled ? baseDamage * 2 : baseDamage;
    }

    static double meleeJumpHorizontalImpulse(double delta) {
        return delta * 0.09D * clamp(Math.abs(delta), 0, 1);
    }

    static float yawForHorizontalMotion(double motionX, double motionZ, float fallbackYaw) {
        if (motionX * motionX + motionZ * motionZ < 1.0E-8D) return fallbackYaw;
        return (float) (Math.atan2(motionZ, motionX) * 180D / Math.PI) - 90;
    }

    static float turnTowardYaw(float currentYaw, float targetYaw, float maximumChange) {
        float difference = MathHelper.wrapAngleTo180_float(targetYaw - currentYaw);
        difference = MathHelper.clamp_float(difference, -maximumChange, maximumChange);
        return currentYaw + difference;
    }

    static float normalizeYawAround(float referenceYaw, float yaw) {
        return referenceYaw + MathHelper.wrapAngleTo180_float(yaw - referenceYaw);
    }

    static float resolveClientHeadYaw(float travelYaw, float networkHeadYaw, boolean lockToTravelYaw) {
        return lockToTravelYaw ? travelYaw : normalizeYawAround(travelYaw, networkHeadYaw);
    }

    static double shoreHopMotionX(float yaw, double speed) {
        return -Math.sin(yaw * Math.PI / 180D) * speed;
    }

    static double shoreHopMotionZ(float yaw, double speed) {
        return Math.cos(yaw * Math.PI / 180D) * speed;
    }

    static boolean isAnimatedHitTick(Animation animation, int tick) {
        return animation == ANIMATION_BITE ? tick == 4 : animation == ANIMATION_TAILSWING && tick == 6;
    }

    static double meleeAttackReachSquared(float attackerWidth, float targetWidth) {
        return attackerWidth * 2 * attackerWidth * 2 + targetWidth;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private double getMotionLengthSquared() {
        return motionX * motionX + motionY * motionY + motionZ * motionZ;
    }

    private boolean isModernGoalTick() {
        return (ticksExisted & 1) != 0;
    }

    private void setSwimTarget(double x, double y, double z, double speed) {
        orcaMoveHelper.setMoveTo(x, y, z, speed);
    }

    void setQaMoveOverride(double x, double y, double z, double speed) {
        requireQaMode();
        qaMoveOverride = true;
        qaMoveX = x;
        qaMoveY = y;
        qaMoveZ = z;
        qaMoveSpeed = speed;
        setSwimTarget(x, y, z, speed);
    }

    void clearQaMoveOverride() {
        requireQaMode();
        qaMoveOverride = false;
        orcaMoveHelper.stop();
    }

    void enableQaBoatTest() {
        requireQaMode();
        qaBoatTest = true;
    }

    void runBlockBreakForQa() {
        requireQaMode();
        blockBreakCounter = 0;
        breakBlocks();
    }

    void runDryStateForQa() {
        requireQaMode();
        updateMoistureAndLandHop();
    }

    void applyFallForQa(float distance) {
        requireQaMode();
        fall(distance);
    }

    void runAnimatedCombatForQa(Animation attackAnimation, int tick, EntityLivingBase target) {
        requireQaMode();
        setAttackTarget(target);
        animation = attackAnimation;
        animationTick = tick;
        performAnimatedCombat();
    }

    void forceBreachForQa(int directionX, int directionZ, float up, int cooldown) {
        requireQaMode();
        motionX += directionX * 0.6D;
        motionY += up;
        motionZ += directionZ * 0.6D;
        jumpCooldown = cooldown;
        onGround = false;
        velocityChanged = true;
        trace(
            "QA_BREACH_START",
            "direction=(" + directionX + "," + directionZ + ") up=" + up + " cooldown=" + cooldown);
    }

    void removeMightForQa() {
        requireQaMode();
        removeMightFromHostilePlayer();
    }

    String[] getSoundContractForQa() {
        requireQaMode();
        return new String[] { getLivingSound(), getHurtSound(), getDeathSound() };
    }

    boolean canDespawnForQa() {
        requireQaMode();
        return canDespawn();
    }

    private static void requireQaMode() {
        if (!MobRewind.isDebugMode()) throw new IllegalStateException("Orca QA hooks require debug mode");
    }

    private boolean isWater(int x, int y, int z) {
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    private int[] movementDirection() {
        if (Math.abs(motionX) > Math.abs(motionZ) && Math.abs(motionX) > 1.0E-4D)
            return new int[] { motionX > 0 ? 1 : -1, 0 };
        if (Math.abs(motionZ) > 1.0E-4D) return new int[] { 0, motionZ > 0 ? 1 : -1 };
        int direction = MathHelper.floor_double(rotationYaw * 4 / 360 + 0.5D) & 3;
        if (direction == 0) return new int[] { 0, 1 };
        if (direction == 1) return new int[] { -1, 0 };
        if (direction == 2) return new int[] { 0, -1 };
        return new int[] { 1, 0 };
    }

    private void updateJumpPitch() {
        double horizontal = Math.sqrt(motionX * motionX + motionZ * motionZ);
        double length = Math.sqrt(horizontal * horizontal + motionY * motionY);
        if (motionY * motionY < 0.1D && rotationPitch != 0) {
            rotationPitch += (0 - rotationPitch) * 0.2F;
        } else if (length > 1.0E-7D) {
            rotationPitch = (float) (Math.signum(-motionY) * Math.acos(clamp(horizontal / length, -1, 1))
                * 180D
                / Math.PI);
        }
    }

    private final class BreathAirGoal extends EntityAIBase {

        private int airX;
        private int airY;
        private int airZ;

        BreathAirGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !qaMoveOverride && getAir() < 140;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && getAir() < 140 && isEntityAlive();
        }

        @Override
        public boolean isInterruptible() {
            return false;
        }

        @Override
        public void startExecuting() {
            findAir();
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            findAir();
            setSwimTarget(airX, airY + 1, airZ, 1);
            moveFlying(moveStrafing, moveForward, 0.02F);
            moveEntity(motionX, motionY, motionZ);
        }

        private void findAir() {
            int minX = MathHelper.floor_double(posX - 1);
            int baseY = MathHelper.floor_double(boundingBox.minY);
            int minZ = MathHelper.floor_double(posZ - 1);
            int maxX = MathHelper.floor_double(posX + 1);
            int maxY = MathHelper.floor_double(posY + 8);
            int maxZ = MathHelper.floor_double(posZ + 1);
            airX = MathHelper.floor_double(posX);
            airY = baseY + 8;
            airZ = MathHelper.floor_double(posZ);
            for (int z = minZ; z <= maxZ; ++z) {
                for (int y = baseY; y <= maxY; ++y) {
                    for (int x = minX; x <= maxX; ++x) {
                        Block block = worldObj.getBlock(x, y, z);
                        if (!isWater(x, y, z) && block.getCollisionBoundingBoxFromPool(worldObj, x, y, z) == null) {
                            airX = x;
                            airY = y;
                            airZ = z;
                            return;
                        }
                    }
                }
            }
        }
    }

    private final class SwimWithPlayerGoal extends EntityAIBase {

        private final double speed;
        private EntityPlayer player;

        SwimWithPlayerGoal(double speed) {
            this.speed = speed;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (qaMoveOverride) return false;
            player = worldObj.getClosestPlayerToEntity(EntityOrca.this, 24);
            return isActivelySwimming(player) && getAttackTarget() != player;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && isActivelySwimming(player)
                && getAttackTarget() != player
                && getDistanceSqToEntity(player) < 256;
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            getLookHelper().setLookPositionWithEntity(player, 21, 1);
            if (getDistanceSqToEntity(player) < 10) orcaMoveHelper.stop();
            else setSwimTarget(player.posX, player.posY, player.posZ, speed);
            if (player.worldObj.rand.nextInt(6) == 0 && ModEffects.ORCAS_MIGHT != null) {
                player.addPotionEffect(new PotionEffect(ModEffects.ORCAS_MIGHT.id, 1000));
                trace("MIGHT", "player=" + player.getEntityId() + " duration=1000");
            }
        }

        @Override
        public void resetTask() {
            player = null;
            orcaMoveHelper.stop();
        }

        private boolean isActivelySwimming(EntityPlayer candidate) {
            // Sprint-swimming is the closest legacy equivalent of the source's dedicated swimming pose.
            return candidate != null && candidate.isEntityAlive() && candidate.isInWater() && candidate.isSprinting();
        }
    }

    private final class RandomSwimGoal extends EntityAIBase {

        private final double speed;
        private final int interval;
        private double targetX;
        private double targetY;
        private double targetZ;

        RandomSwimGoal(double speed, int interval) {
            this.speed = speed;
            this.interval = Math.max(1, (interval + 1) / 2);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (qaMoveOverride || qaBoatTest || !isInWater() || rand.nextInt(interval) != 0) return false;
            int baseX = MathHelper.floor_double(posX);
            int baseY = MathHelper.floor_double(posY);
            int baseZ = MathHelper.floor_double(posZ);
            for (int i = 0; i < 10; ++i) {
                int x = baseX + rand.nextInt(21) - 10;
                int y = baseY + rand.nextInt(15) - 7;
                int z = baseZ + rand.nextInt(21) - 10;
                if (isWater(x, y, z)) {
                    targetX = x + 0.5D;
                    targetY = y + 0.5D;
                    targetZ = z + 0.5D;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && orcaMoveHelper.isUpdating() && getDistanceSq(targetX, targetY, targetZ) > 2;
        }

        @Override
        public void startExecuting() {
            setSwimTarget(targetX, targetY, targetZ, speed);
        }

        @Override
        public void updateTask() {
            if (isModernGoalTick()) setSwimTarget(targetX, targetY, targetZ, speed);
        }

        @Override
        public void resetTask() {
            orcaMoveHelper.stop();
        }
    }

    private final class IdleJumpGoal extends EntityAIBase {

        private final int interval;
        private boolean enteredWater;

        IdleJumpGoal(int interval) {
            this.interval = interval;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (qaMoveOverride || qaBoatTest
                || rand.nextInt(interval) != 0
                || getAttackTarget() != null
                || jumpCooldown != 0) return false;
            int[] direction = movementDirection();
            int x = MathHelper.floor_double(posX);
            int y = MathHelper.floor_double(boundingBox.minY);
            int z = MathHelper.floor_double(posZ);
            for (int distance : JUMP_DISTANCES) {
                int testX = x + direction[0] * distance;
                int testZ = z + direction[1] * distance;
                if (!isWater(testX, y, testZ) || !worldObj.isAirBlock(testX, y + 1, testZ)
                    || !worldObj.isAirBlock(testX, y + 2, testZ)) return false;
            }
            trace("IDLE_JUMP_CAN_USE", "direction=(" + direction[0] + "," + direction[1] + ")");
            return true;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && continueJumping();
        }

        @Override
        public boolean isInterruptible() {
            return false;
        }

        @Override
        public void startExecuting() {
            int[] direction = movementDirection();
            float up = 0.7F + rand.nextFloat() * 0.8F;
            motionX += direction[0] * 0.6D;
            motionY += up;
            motionZ += direction[1] * 0.6D;
            getNavigator().clearPathEntity();
            orcaMoveHelper.stop();
            jumpCooldown = rand.nextInt(256) + 256;
            trace(
                "IDLE_JUMP_START",
                "direction=(" + direction[0] + "," + direction[1] + ") up=" + up + " cooldown=" + jumpCooldown);
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            boolean wasInWater = enteredWater;
            if (!enteredWater) enteredWater = isInWater();
            if (enteredWater && !wasInWater) playSound("random.splash", 1, 1);
            updateJumpPitch();
        }

        @Override
        public void resetTask() {
            rotationPitch = 0;
            trace("IDLE_JUMP_STOP", "inWater=" + enteredWater);
        }
    }

    private final class MeleeJumpGoal extends EntityAIBase {

        private int attackCooldown;
        private boolean enteredWater;

        MeleeJumpGoal() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            return !qaMoveOverride && target != null
                && shouldUseJumpAttack(target)
                && !onGround
                && isInWater()
                && jumpCooldown == 0;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && getAttackTarget() != null && continueJumping();
        }

        @Override
        public boolean isInterruptible() {
            return false;
        }

        @Override
        public void startExecuting() {
            EntityLivingBase target = getAttackTarget();
            if (target == null) return;
            double dx = target.posX - posX;
            double dz = target.posZ - posZ;
            double distanceXZ = dx * dx + dz * dz;
            if (distanceXZ < 150) {
                getLookHelper().setLookPositionWithEntity(target, 260, 30);
                double impulseX = meleeJumpHorizontalImpulse(dx);
                double impulseZ = meleeJumpHorizontalImpulse(dz);
                float up = 1 + rand.nextFloat() * 0.8F;
                motionX += impulseX;
                motionY += up;
                motionZ += impulseZ;
                getNavigator().clearPathEntity();
                orcaMoveHelper.stop();
                jumpCooldown = rand.nextInt(32) + 64;
                trace(
                    "MELEE_JUMP_START",
                    "target=" + target.getEntityId()
                        + " distanceXZ="
                        + distanceXZ
                        + " impulse=("
                        + impulseX
                        + ","
                        + up
                        + ","
                        + impulseZ
                        + ") cooldown="
                        + jumpCooldown);
            } else {
                setSwimTarget(target.posX, target.posY, target.posZ, 1);
                trace("MELEE_JUMP_APPROACH", "target=" + target.getEntityId() + " distanceXZ=" + distanceXZ);
            }
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick()) return;
            boolean wasInWater = enteredWater;
            if (!enteredWater) enteredWater = isInWater();
            if (attackCooldown > 0) --attackCooldown;
            if (enteredWater && !wasInWater) playSound("random.splash", 1, 1);
            EntityLivingBase target = getAttackTarget();
            if (target != null) {
                float distance = getDistanceToEntity(target);
                if (distance < 3 && attackCooldown <= 0) {
                    onJumpHit(target);
                    attackCooldown = 20;
                    trace("MELEE_JUMP_CONTACT", "target=" + target.getEntityId() + " cooldown=20");
                } else if (distance < 5) {
                    AnimationHandler.INSTANCE.sendAnimationMessage(EntityOrca.this, ANIMATION_BITE);
                }
            }
            updateJumpPitch();
        }

        @Override
        public void resetTask() {
            rotationPitch = 0;
            attackCooldown = 0;
            trace("MELEE_JUMP_STOP", "inWater=" + enteredWater);
        }
    }

    private boolean continueJumping() {
        double ySquared = motionY * motionY;
        return jumpCooldown > 0
            && (ySquared >= 0.03D || rotationPitch == 0 || Math.abs(rotationPitch) >= 10 || !isInWater())
            && !onGround;
    }

    private final class MeleeGoal extends EntityAIBase {

        private final double speed;
        private int attackTick;

        MeleeGoal(double speed) {
            this.speed = speed;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            return !qaMoveOverride && target != null && target.isEntityAlive() && !shouldUseJumpAttack(target);
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return shouldExecute();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = getAttackTarget();
            if (target == null) return;
            getLookHelper().setLookPositionWithEntity(target, 10, 1);
            setSwimTarget(target.posX, target.posY, target.posZ, speed);
            if (attackTick > 0) --attackTick;
            double reachSquared = meleeAttackReachSquared(width, target.width);
            if (attackTick <= 0 && getDistanceSqToEntity(target) <= reachSquared) {
                attackTick = 20;
                attackEntityAsMob(target);
            }
        }

        @Override
        public void resetTask() {
            orcaMoveHelper.stop();
        }
    }

    private final class FollowBoatGoal extends EntityAIBase {

        private static final int GO_TO_BOAT = 0;
        private static final int GO_IN_BOAT_DIRECTION = 1;

        private EntityPlayer following;
        private int currentGoal;
        private int timeToRecalculatePath;

        FollowBoatGoal() {}

        @Override
        public boolean shouldExecute() {
            if (qaMoveOverride) return false;
            boolean nearbyMovingBoat = false;
            @SuppressWarnings("unchecked")
            List<EntityBoat> boats = worldObj.getEntitiesWithinAABB(EntityBoat.class, boundingBox.expand(5, 5, 5));
            for (EntityBoat candidate : boats) {
                if (candidate.riddenByEntity instanceof EntityPlayer
                    && hasMovementInput((EntityPlayer) candidate.riddenByEntity)) {
                    nearbyMovingBoat = true;
                    break;
                }
            }
            if (qaBoatTest) {
                Entity rider = boats.isEmpty() ? null : boats.get(0).riddenByEntity;
                trace(
                    "BOAT_SCAN",
                    "boats=" + boats.size()
                        + " rider="
                        + (rider == null ? "none"
                            : rider.getClass()
                                .getName())
                        + " input="
                        + (rider instanceof EntityPlayer && hasMovementInput((EntityPlayer) rider))
                        + " following="
                        + (following != null));
            }
            return following != null && hasMovementInput(following) || nearbyMovingBoat;
        }

        @Override
        public boolean continueExecuting() {
            if (!isModernGoalTick()) return true;
            return !qaMoveOverride && following != null
                && following.ridingEntity instanceof EntityBoat
                && hasMovementInput(following);
        }

        @Override
        public void startExecuting() {
            @SuppressWarnings("unchecked")
            List<EntityBoat> boats = worldObj.getEntitiesWithinAABB(EntityBoat.class, boundingBox.expand(5, 5, 5));
            for (EntityBoat candidate : boats) {
                if (candidate.riddenByEntity instanceof EntityPlayer) {
                    following = (EntityPlayer) candidate.riddenByEntity;
                    break;
                }
            }
            timeToRecalculatePath = 0;
            currentGoal = GO_TO_BOAT;
            trace("BOAT_START", "following=" + (following == null ? -1 : following.getEntityId()));
        }

        @Override
        public void updateTask() {
            if (!isModernGoalTick() || following == null) return;
            boolean moving = hasMovementInput(following);
            float impulse = currentGoal == GO_IN_BOAT_DIRECTION ? moving ? 0.01F : 0 : 0.015F;
            moveFlying(moveStrafing, moveForward, impulse);
            moveEntity(motionX, motionY, motionZ);
            if (--timeToRecalculatePath > 0) return;
            timeToRecalculatePath = 5;

            int[] direction;
            int x = MathHelper.floor_double(following.posX);
            int y = MathHelper.floor_double(following.posY);
            int z = MathHelper.floor_double(following.posZ);
            if (currentGoal == GO_TO_BOAT) {
                direction = horizontalDirection(following.rotationYaw);
                setSwimTarget(x - direction[0], y - 1, z - direction[1], 1);
                if (getDistanceToEntity(following) < 4) {
                    timeToRecalculatePath = 0;
                    currentGoal = GO_IN_BOAT_DIRECTION;
                }
            } else {
                direction = boatMotionDirection((EntityBoat) following.ridingEntity, following.rotationYaw);
                setSwimTarget(x + direction[0] * 10, y - 1, z + direction[1] * 10, 1);
                if (getDistanceToEntity(following) > 12) {
                    timeToRecalculatePath = 0;
                    currentGoal = GO_TO_BOAT;
                }
            }
            trace(
                "BOAT_TARGET",
                "goal=" + currentGoal
                    + " player="
                    + following.getEntityId()
                    + " distance="
                    + getDistanceToEntity(following));
        }

        @Override
        public void resetTask() {
            following = null;
        }

        private boolean hasMovementInput(EntityPlayer candidate) {
            return Math.abs(candidate.moveStrafing) > 0 || Math.abs(candidate.moveForward) > 0;
        }

        private int[] boatMotionDirection(EntityBoat boat, float fallbackYaw) {
            if (Math.abs(boat.motionX) > Math.abs(boat.motionZ) && Math.abs(boat.motionX) > 1.0E-4D)
                return new int[] { boat.motionX > 0 ? 1 : -1, 0 };
            if (Math.abs(boat.motionZ) > 1.0E-4D) return new int[] { 0, boat.motionZ > 0 ? 1 : -1 };
            return horizontalDirection(fallbackYaw);
        }
    }

    private final class LookAtPlayerGoal extends EntityAIWatchClosest {

        LookAtPlayerGoal() {
            super(EntityOrca.this, EntityPlayer.class, 6);
        }

        @Override
        public boolean continueExecuting() {
            return !isModernGoalTick() || super.continueExecuting();
        }

        @Override
        public void updateTask() {
            if (isModernGoalTick()) super.updateTask();
        }
    }

    private static int[] horizontalDirection(float yaw) {
        int direction = MathHelper.floor_double(yaw * 4 / 360 + 0.5D) & 3;
        if (direction == 0) return new int[] { 0, 1 };
        if (direction == 1) return new int[] { -1, 0 };
        if (direction == 2) return new int[] { 0, -1 };
        return new int[] { 1, 0 };
    }
}
