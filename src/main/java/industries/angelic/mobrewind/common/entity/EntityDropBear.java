/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.dropbear.DropbearActionEvent;
import industries.angelic.mobrewind.api.dropbear.DropbearActionEvent.Kind;
import industries.angelic.mobrewind.common.entity.ai.DropbearGoals;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Ceiling-anchored ambusher: one intent-yaw owner, bounded rise, damage before dependent impulses. */
public final class EntityDropBear extends EntityMob implements IAnimatedEntity, IModernKnockbackEntity {

    /**
     * Alex's Mobs' {@code GroundPathNavigatorWide} on the ground; hanging from a ceiling its {@code
     * DirectPathNavigator}, straight to the spot.
     */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER
        .whenever(EntityDropBear::isUpsideDown, NavProfile.MODERN_WALKER.direct());

    public static final Behavior<EntityDropBear> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityDropBear>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false, EntityDropBear.class))
                    .add(2, "prey", p -> new DropbearGoals.Prey(p, NAV))
                    .build(),
                ModernGoals.<EntityDropBear>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "dropMelee", p -> new DropbearGoals.DropMelee(p, NAV))
                    .add(2, "wander", p -> new DropbearGoals.UpsideDownWander(p, NAV))
                    .add(6, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(7, "lookAtLiving", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityLivingBase.class, 30.0F))
                    .build(),
                ModernGoals.controls(EntityDropBear::isNoAI)))
        // Alex's Mobs swaps in a FlightMoveController(1.1) while it hangs from a ceiling.
        .motor(SwitchMotor.flying(EntityDropBear::isUpsideDown, FlightMotor.Profile.thrust(1.1F)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_BITE = Animation.create(9), ANIMATION_SWIPE_L = Animation.create(15),
        ANIMATION_SWIPE_R = Animation.create(15), ANIMATION_JUMPUP = Animation.create(20);
    public float prevUpsideDownProgress, upsideDownProgress;
    public boolean fallRotation;
    private Animation animation = NO_ANIMATION;
    private int animationTick, detachTicks, riseTicks;
    private boolean noAI, rising, acting, naturalCandidate, droppingLoot;
    private EntityLivingBase animationVictim;

    public EntityDropBear(World w) {
        super(w);
        setSize(1.65F, 1.5F);
        stepHeight = 1;
        isImmuneToFire = true;
        experienceValue = 5;
        fallRotation = rand.nextBoolean();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(22);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25F);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.7F);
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
        if (value) {
            setJumping(false);
            setAttackTarget(null);
            setRevengeTarget(null);
            rising = false;
            setAnimation(NO_ANIMATION);
        }
    }

    public boolean isUpsideDown() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setUpsideDown(boolean value) {
        if (value == isUpsideDown()) return;
        dataWatcher.updateObject(20, (byte) (value ? 1 : 0));
        rising = false;
        if (!value) detachTicks = 20;
        trace(value ? "ATTACH" : "DETACH");
    }

    public boolean isRising() {
        return rising;
    }

    /** Over its prey, it lets go of the ceiling and drops. */
    public void letGo() {
        setUpsideDown(false);
        motionY = Math.min(motionY, -.08);
    }

    /** Sturdy downward face and a complete loaded, collision-free adult volume beneath it. */
    public int ceiling(double x, double z, int from, int limit) {
        int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
        for (int y = Math.max(1, from), end = Math.min(worldObj.getActualHeight() - 1, from + limit); y <= end; y++) {
            if (!worldObj.checkChunksExist(ix - 1, y - 2, iz - 1, ix + 1, y, iz + 1)) return -1;
            if (worldObj.getBlock(ix, y, iz)
                .isSideSolid(worldObj, ix, y, iz, ForgeDirection.DOWN)) {
                AxisAlignedBB box = AxisAlignedBB
                    .getBoundingBox(x - width * .5, y - height, z - width * .5, x + width * .5, y, z + width * .5);
                return worldObj.getCollidingBoundingBoxes(this, box)
                    .isEmpty() ? y : -1;
            }
        }
        return -1;
    }

    public int nearbyCeiling() {
        return ceiling(posX, posZ, MathHelper.floor_double(boundingBox.maxY + .001), 1);
    }

    public boolean startCeilingJump() {
        if (noAI || !onGround
            || isUpsideDown()
            || animation != NO_ANIMATION
            || ceiling(posX, posZ, MathHelper.floor_double(boundingBox.maxY + 2), 128) < 0) return false;
        setAnimation(ANIMATION_JUMPUP);
        trace("JUMP_WINDUP");
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        AnimationHandler.INSTANCE.updateAnimations(this);
        prevUpsideDownProgress = upsideDownProgress;
        upsideDownProgress = MathHelper.clamp_float(upsideDownProgress + (isUpsideDown() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        if (detachTicks > 0) detachTicks--;
        int roof = nearbyCeiling();
        if (isUpsideDown() && (roof < 0 || onGround)) setUpsideDown(false);
        else if (!isUpsideDown() && detachTicks == 0 && !onGround && motionY >= 0 && roof >= 0) {
            setUpsideDown(true);
            motionY = 0;
        }
        if (!noAI) {
            if (animation == ANIMATION_JUMPUP && animationTick > 10 && onGround) {
                rising = true;
                riseTicks = 0;
            }
            if (rising && (++riseTicks > 240 || isInWater())) rising = false;
            if ((getAttackTarget() == null || !getAttackTarget().isEntityAlive()) && rand.nextInt(300) == 0)
                startCeilingJump();
            if (animationTick == 6 && animation == ANIMATION_BITE
                || animationTick == 9 && (animation == ANIMATION_SWIPE_L || animation == ANIMATION_SWIPE_R)) strike();
        }
        if (ticksExisted % 20 == 0 && ticksExisted < 3000) trace("TICK");
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateGait();
            return;
        }
        if (isUpsideDown() && nearbyCeiling() >= 0) {
            int roof = nearbyCeiling();
            motionY = MathHelper.clamp_double(roof - height - posY, 0, .2);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91 * .91;
            motionZ *= .91 * .91;
            fallDistance = 0;
            updateGait();
        } else if (rising && !noAI) {
            motionY = Math.min(.8, motionY + .16);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionZ *= .91;
            fallDistance = 0;
            updateGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateGait() {
        double x = posX - prevPosX, z = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(x * x + z * z) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public boolean attackEntityAsMob(Entity victim) {
        if (noAI || acting
            || worldObj.isRemote
            || !(victim instanceof EntityLivingBase)
            || !victim.isEntityAlive()
            || animation != NO_ANIMATION) return false;
        setAnimation(rand.nextBoolean() ? ANIMATION_BITE : rand.nextBoolean() ? ANIMATION_SWIPE_L : ANIMATION_SWIPE_R);
        animationVictim = (EntityLivingBase) victim;
        return true;
    }

    private void strike() {
        EntityLivingBase v = animationVictim;
        double range = v == null ? 0 : v.width + width + 1;
        if (v == null || v != getAttackTarget() || getDistanceSqToEntity(v) >= range * range || !canEntityBeSeen(v))
            return;
        float yaw = rotationYaw + (animation == ANIMATION_SWIPE_L ? 90 : animation == ANIMATION_SWIPE_R ? -90 : 0);
        if (damage(v, (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue(), Kind.HIT)) {
            ModernKnockback.apply(v, -Math.sin(Math.toRadians(yaw)), Math.cos(Math.toRadians(yaw)), .5);
            trace("HIT");
        }
    }

    private boolean validVictim(EntityLivingBase v, Kind kind) {
        if (worldObj.isRemote || noAI
            || !isEntityAlive()
            || v == null
            || v.worldObj != worldObj
            || !v.isEntityAlive()
            || v == this
            || v instanceof EntityDropBear
            || isOnSameTeam(v)
            || v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage) return false;
        double range = v.width + width + 1;
        return canEntityBeSeen(v) && (kind == Kind.HIT
            ? v == animationVictim && v == getAttackTarget() && getDistanceSqToEntity(v) < range * range
            : boundingBox.expand(2.5, 2.5, 2.5)
                .intersectsWith(v.boundingBox));
    }

    private boolean damage(EntityLivingBase v, float amount, Kind kind) {
        if (acting || !validVictim(v, kind)) return false;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new DropbearActionEvent(kind, this, v)) || !validVictim(v, kind))
                return false;
            RejectedMobHitState state = new RejectedMobHitState(v);
            float before = v.getHealth() + v.getAbsorptionAmount();
            boolean accepted = v.attackEntityFrom(DamageSource.causeMobDamage(this), amount)
                && v.getHealth() + v.getAbsorptionAmount() < before;
            if (!accepted) state.restore();
            // Damage callbacks may teleport, tame/protect or remove a target; never launch the stale target.
            return accepted && validVictim(v, kind);
        } finally {
            acting = false;
        }
    }

    @Override
    protected void fall(float distance) {
        if (distance > 3 && !worldObj.isRemote && !noAI) slam();
    }

    public void slam() {
        if (worldObj.isRemote || noAI || acting || !isEntityAlive()) return;
        worldObj.setEntityState(this, (byte) 39);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(2.5, 2.5, 2.5))) {
            EntityLivingBase v = (EntityLivingBase) o;
            boolean grounded = v.onGround;
            if (damage(v, 2 + rand.nextFloat() * 5, Kind.SLAM) && grounded) {
                double dx = v.posX - posX, dz = v.posZ - posZ, d = Math.max(.001, dx * dx + dz * dz), x = dx / d * .5,
                    z = dz / d * .5;
                double length = Math.hypot(x, z);
                if (length > .75) {
                    x *= .75 / length;
                    z *= .75 / length;
                }
                v.addVelocity(x, .5, z);
                v.velocityChanged = true;
            }
        }
        playSound("step.stone", .5F, .75F);
        trace("SLAM");
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 39) {
            for (int i = 0; i < 20 + rand.nextInt(12); i++) {
                double angle = i + Math.toRadians(renderYawOffset), x = posX + 2.3 * Math.sin(Math.PI + angle),
                    z = posZ + 2.3 * Math.cos(angle);
                int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z), y = MathHelper.floor_double(posY);
                for (int n = 0; n < 32 && y > 2 && worldObj.isAirBlock(ix, y, iz); n++) y--;
                net.minecraft.block.Block b = worldObj.getBlock(ix, y, iz);
                if (!b.isAir(worldObj, ix, y, iz)) worldObj.spawnParticle(
                    "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(b)
                        + "_"
                        + worldObj.getBlockMetadata(ix, y, iz),
                    x,
                    y + .8,
                    z,
                    rand.nextGaussian() * .07,
                    rand.nextGaussian() * .07,
                    rand.nextGaussian() * .07);
            }
        } else super.handleHealthUpdate(state);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.inWall || source.isFireDamage()) return false;
        double mx = motionX, my = motionY, mz = motionZ;
        float before = getHealth() + getAbsorptionAmount(), last = lastDamage, oldYaw = attackedAtYaw;
        int immunity = hurtResistantTime, hurt = hurtTime, maxHurt = maxHurtTime;
        EntityLivingBase revenge = getAITarget();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < before;
        if (!accepted) {
            motionX = mx;
            motionY = my;
            motionZ = mz;
            lastDamage = last;
            attackedAtYaw = oldYaw;
            hurtResistantTime = immunity;
            hurtTime = hurt;
            maxHurtTime = maxHurt;
            setRevengeTarget(revenge);
        }
        return accepted;
    }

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
    protected void dropFewItems(boolean player, int looting) {
        if (worldObj.isRemote || droppingLoot) return;
        droppingLoot = true;
        try {
            int count = rand.nextInt(3) + Math.round(rand.nextFloat() * Math.max(0, looting));
            if (count > 0 && !MinecraftForge.EVENT_BUS.post(new DropbearActionEvent(Kind.LOOT, this, null)))
                entityDropItem(new ItemStack(ModItems.DROPBEAR_CLAW, count), 0);
        } finally {
            droppingLoot = false;
        }
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:dropbear_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:dropbear_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        naturalCandidate = worldObj.difficultySetting != EnumDifficulty.PEACEFUL && worldObj.getBlock(x, y - 1, z)
            .isSideSolid(worldObj, x, y - 1, z, ForgeDirection.UP)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && (MobConfig.dropbearSpawnRolls <= 1 || rand.nextInt(MobConfig.dropbearSpawnRolls) == 0);
        return naturalCandidate;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData d) {
        if (naturalCandidate) {
            int roof = ceiling(posX, posZ, MathHelper.floor_double(boundingBox.maxY), 128);
            if (roof > 0) {
                setPosition(posX, roof - height, posZ);
                setUpsideDown(true);
            }
            naturalCandidate = false;
        }
        return super.onSpawnWithEgg(d);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("UpsideDown", isUpsideDown());
        n.setBoolean("FallRotation", fallRotation);
        n.setBoolean("NoAI", noAI);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setUpsideDown(n.getBoolean("UpsideDown"));
        fallRotation = n.getBoolean("FallRotation");
        rising = false;
        setAnimation(NO_ANIMATION);
        setNoAI(n.getBoolean("NoAI"));
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        if (a == null) a = NO_ANIMATION;
        if (animation == a) return;
        animation = a;
        animationTick = 0;
        animationVictim = null;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int t) {
        animationTick = t;
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_BITE, ANIMATION_SWIPE_L, ANIMATION_SWIPE_R, ANIMATION_JUMPUP };
    }

    public void trace(String kind) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("DropbearTrace"))
            MobRewind.LOG.info(
                "[DropbearTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} hp={} ceiling={} rising={} ground={} animTick={}",
                kind,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                renderYawOffset,
                getHealth(),
                isUpsideDown(),
                rising,
                onGround,
                animationTick);
    }
}
