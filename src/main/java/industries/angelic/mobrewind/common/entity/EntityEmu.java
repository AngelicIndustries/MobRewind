/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.HerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.emu.EmuActionEvent;
import industries.angelic.mobrewind.api.emu.EmuRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Server-authoritative emu with bounded intent yaw and protected scratch/egg/dodge transactions. */
public final class EntityEmu extends EntityAnimal implements IAnimatedEntity, IModernBabyGrowthAnimal, HerdPanic {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its foods and enemies from
     * {@link EmuRegistry}. A hurt emu and its flock panic together for about five seconds; one hit by an attacker it
     * can see turns on it after a second or two instead, and adults near it join in unless they are panicking. As
     * before, it doesn't wander off in love or after a target.
     */
    public static final Behavior<EntityEmu> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityEmu>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<EntityEmu>(p, NAV, false) {

                    @Override
                    public void start() {
                        if (!mob.isChild() && mob.directlyAttacked) super.start();
                        else alertOthers();
                    }

                    @Override
                    protected void alertOther(net.minecraft.entity.EntityCreature other, EntityLivingBase target) {
                        if (other instanceof EntityEmu && !other.isChild()
                            && !mob.directlyAttacked
                            && ((EntityEmu) other).revengeCooldown <= 0) super.alertOther(other, target);
                    }
                })
                .add(
                    2,
                    "skeletons",
                    p -> ModernGoals.onlyWhen(
                        mob -> MobConfig.emuTargetSkeletons && !mob.isChild(),
                        new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            10,
                            false,
                            false,
                            EmuRegistry::isSkeleton)))
                .add(
                    3,
                    "pillagers",
                    p -> ModernGoals.onlyWhen(
                        mob -> MobConfig.emuTargetSkeletons && !mob.isChild(),
                        new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            10,
                            false,
                            false,
                            EmuRegistry::isPillager)))
                .build(),
            ModernGoals.<EntityEmu>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "melee", p -> new MeleeAttackGoal<EntityEmu>(p, NAV, 1.3D, true) {

                    @Override
                    protected double getAttackReachSqr(EntityLivingBase target) {
                        return super.getAttackReachSqr(target) + 2.5D;
                    }
                }.onlyWhile(mob -> mob.revengeCooldown <= 0))
                .add(2, "herdPanic", p -> new AnimalAIHerdPanic<>(p, NAV, 1.5D))
                .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(4, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EmuRegistry::isFood, false))
                .add(
                    5,
                    "wander",
                    p -> ModernGoals.onlyWhen(
                        mob -> !mob.isInLove() && mob.getAttackTarget() == null,
                        new AnimalAIWanderRanged<>(p, NAV, 110, 1.0D, 10, 7)))
                .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_DODGE_LEFT = Animation.create(10),
        ANIMATION_DODGE_RIGHT = Animation.create(10), ANIMATION_PECK_GROUND = Animation.create(25),
        ANIMATION_SCRATCH = Animation.create(20), ANIMATION_PUZZLED = Animation.create(30);
    private Animation animation = NO_ANIMATION;
    private int animationTick, revengeCooldown;
    private boolean directlyAttacked, noAI, laying, dodging;
    public int timeUntilNextEgg;
    private EntityLivingBase scratchVictim;

    public EntityEmu(World w) {
        super(w);
        setSize(1.1F, 1.8F);
        setScale(1);
        stepHeight = 1;
        timeUntilNextEgg = 6000 + rand.nextInt(6000);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.35F);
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
        // The brain rests while NoAI holds.
        Hosts.setNoAI(this, value);
        if (value) {
            setAttackTarget(null);
            setRevengeTarget(null);
        }
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setVariant(int v) {
        dataWatcher.updateObject(20, MathHelper.clamp_int(v, 0, 2));
    }

    public int getRevengeCooldown() {
        return revengeCooldown;
    }

    public boolean wasDirectlyAttacked() {
        return directlyAttacked;
    }

    public boolean isDodging() {
        return animation == ANIMATION_DODGE_LEFT || animation == ANIMATION_DODGE_RIGHT;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityEmu baby = new EntityEmu(worldObj);
        baby.setVariant(getVariant());
        return baby;
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return EmuRegistry.isFood(s);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(200) == 0 ? 2 : rand.nextInt(3) == 0 ? 1 : 0);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            if (revengeCooldown > 0) revengeCooldown--;
            if (getAITarget() != null && (!getAITarget().isEntityAlive() || revengeCooldown <= 0 && !directlyAttacked))
                setRevengeTarget(null);
            if (getAttackTarget() != null && (!getAttackTarget().isEntityAlive() || isChild() || noAI))
                setAttackTarget(null);
            if (!noAI && isEntityAlive()) {
                if (getAITarget() == null && getAttackTarget() == null
                    && motionX * motionX + motionY * motionY + motionZ * motionZ < .03
                    && rand.nextInt(190) == 0
                    && animation == NO_ANIMATION) {
                    if (rand.nextInt(3) == 0) setAnimation(ANIMATION_PUZZLED);
                    else if (onGround) setAnimation(ANIMATION_PECK_GROUND);
                }
                if (animation == ANIMATION_SCRATCH && (animationTick == 8 || animationTick == 15)) scratch();
            }
            if (isEntityAlive() && !isChild() && --timeUntilNextEgg <= 0) layEgg();
            if (MobRewind.isDebugMode() && hasCustomNameTag()
                && getCustomNameTag().startsWith("EmuTrace")
                && ticksExisted <= 3000
                && ticksExisted % 10 == 0) trace("TICK");
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /** It all but stops while it pecks at the ground or stands puzzled, and wades through lava. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            float slow = (animation == ANIMATION_PECK_GROUND || animation == ANIMATION_PUZZLED ? .15F : 1)
                * (handleLavaMovement() ? .2F : 1);
            strafe *= slow;
            forward *= slow;
        }
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public void onPanic() {}

    @Override
    public boolean canPanic() {
        return true;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || noAI || isChild() || !(target instanceof EntityLivingBase) || !target.isEntityAlive())
            return false;
        if (animation == NO_ANIMATION) {
            setAnimation(ANIMATION_SCRATCH);
            scratchVictim = (EntityLivingBase) target;
        }
        return true;
    }

    private void scratch() {
        EntityLivingBase victim = scratchVictim != null ? scratchVictim : getAttackTarget();
        if (victim == null || victim != getAttackTarget()
            || !victim.isEntityAlive()
            || getDistanceSqToEntity(victim) >= 16
            || !getEntitySenses().canSee(victim)) return;
        float hp = victim.getHealth() + victim.getAbsorptionAmount();
        double vx = victim.motionX, vy = victim.motionY, vz = victim.motionZ;
        EntityLivingBase revenge = victim.getAITarget();
        victim.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue());
        if (victim.getHealth() + victim.getAbsorptionAmount() < hp) {
            double dx = victim.posX - posX, dz = victim.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz);
            double strength = .4 * (1 - MathHelper.clamp_double(
                victim.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue(),
                0,
                1));
            if (len > 1E-8) {
                victim.motionX = vx * .5 - dx / len * strength;
                victim.motionZ = vz * .5 - dz / len * strength;
                if (victim.onGround) victim.motionY = Math.min(.4, vy * .5 + strength);
                victim.isAirBorne = true;
                victim.velocityChanged = true;
            }
            double yaw = Math.toRadians(rotationYaw);
            motionX -= Math.sin(yaw) * .02;
            motionZ += Math.cos(yaw) * .02;
            trace("SCRATCH_ACCEPTED");
        } else {
            victim.motionX = vx;
            victim.motionY = vy;
            victim.motionZ = vz;
            victim.setRevengeTarget(revenge);
            trace("SCRATCH_REJECTED");
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float hp = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase revenge = getAITarget();
        int oldImmunity = hurtResistantTime, oldHurt = hurtTime, oldMaxHurt = maxHurtTime;
        float oldDamage = lastDamage, oldYaw = attackedAtYaw;
        boolean result = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote) {
            if (getHealth() + getAbsorptionAmount() < hp && !noAI) {
                int flee = 100 + rand.nextInt(5);
                revengeCooldown = flee;
                for (Object o : worldObj.getEntitiesWithinAABB(EntityEmu.class, boundingBox.expand(15, 7.5, 15))) {
                    EntityEmu other = (EntityEmu) o;
                    if (other.noAI) continue;
                    other.revengeCooldown = flee;
                    if (other.isChild() && rand.nextInt(2) == 0) {
                        other.directlyAttacked = getAITarget() != null;
                        other.revengeCooldown = other.directlyAttacked ? 10 + rand.nextInt(30) : flee;
                    }
                }
                directlyAttacked = getAITarget() != null;
                revengeCooldown = directlyAttacked ? 10 + rand.nextInt(30) : flee;
                trace("HURT");
            } else if (getHealth() + getAbsorptionAmount() >= hp) {
                motionX = x;
                motionY = y;
                motionZ = z;
                setRevengeTarget(revenge);
                hurtResistantTime = oldImmunity;
                hurtTime = oldHurt;
                maxHurtTime = oldMaxHurt;
                lastDamage = oldDamage;
                attackedAtYaw = oldYaw;
                result = false;
            }
        }
        return result;
    }

    /** Returns true only when this collision is canceled, not when ordinary damage is rejected. */
    public boolean dodgeProjectile(Entity projectile) {
        if (worldObj.isRemote || isDead || noAI || dodging) return false;
        if (isDodging()) return animationTick < 7;
        dodging = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new EmuActionEvent(EmuActionEvent.Kind.DODGE, this, projectile)) || isDead
                || noAI) return false;
            double yaw = Math.toRadians(rotationYaw), rightX = Math.cos(yaw), rightZ = Math.sin(yaw);
            double right = projectile.getDistanceSq(posX + rightX, posY, posZ + rightZ),
                left = projectile.getDistanceSq(posX - rightX, posY, posZ - rightZ);
            boolean toLeft = right == left ? rand.nextBoolean() : right > left;
            double dx = (toLeft ? -1 : 1) * projectile.motionZ, dz = (toLeft ? 1 : -1) * projectile.motionX;
            double length = Math.sqrt(dx * dx + projectile.motionY * projectile.motionY + dz * dz);
            if (length > 1E-8) {
                dx /= length;
                dz /= length;
            } else {
                dx = 0;
                dz = 0;
            }
            setAnimation(toLeft ? ANIMATION_DODGE_LEFT : ANIMATION_DODGE_RIGHT);
            AxisAlignedBB sweep = boundingBox.addCoord(dx * .25, .1, dz * .25);
            if (!isCollidedHorizontally && loaded(worldObj, sweep)) moveEntity(dx * .25, .1, dz * .25);
            motionX += dx * .5;
            motionY += .32F;
            motionZ += dz * .5;
            isAirBorne = true;
            velocityChanged = true;
            trace("DODGE");
            return true;
        } finally {
            dodging = false;
        }
    }

    public static boolean loaded(World w, AxisAlignedBB box) {
        return box.minY >= 0 && box.maxY < 256
            && w.checkChunksExist(
                MathHelper.floor_double(box.minX),
                MathHelper.floor_double(box.minY),
                MathHelper.floor_double(box.minZ),
                MathHelper.floor_double(box.maxX),
                MathHelper.floor_double(box.maxY),
                MathHelper.floor_double(box.maxZ));
    }

    private void layEgg() {
        if (laying) return;
        laying = true;
        timeUntilNextEgg = 20;
        try {
            EntityItem egg = new EntityItem(worldObj, posX, posY, posZ, new ItemStack(ModItems.EMU_EGG));
            if (MinecraftForge.EVENT_BUS.post(new EmuActionEvent(EmuActionEvent.Kind.LAY, this, egg))
                || !isEntityAlive()
                || isChild()) return;
            if (worldObj.spawnEntityInWorld(egg)) {
                playSound("mob.chicken.plop", 1, (rand.nextFloat() - rand.nextFloat()) * .2F + 1);
                timeUntilNextEgg = 6000 + rand.nextInt(6000);
                trace("LAY");
            }
        } finally {
            laying = false;
        }
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {
        int feathers = rand.nextInt(3) + Math.round(rand.nextFloat() * looting);
        if (feathers > 0) entityDropItem(new ItemStack(ModItems.EMU_FEATHER, feathers), 0);
        int ordinary = rand.nextInt(3) - 1 + Math.round(rand.nextFloat() * looting);
        if (ordinary > 0) entityDropItem(new ItemStack(Items.feather, ordinary), 0);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.emu.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.emu.hurt";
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
        return EmuRegistry.isSpawnBase(worldObj, x, y - 1, z) && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && (MobConfig.emuSpawnRolls <= 0 || rand.nextInt(MobConfig.emuSpawnRolls) == 0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("Variant", getVariant());
        n.setInteger("EggLayTime", timeUntilNextEgg);
        n.setInteger("RevengeCooldown", revengeCooldown);
        n.setBoolean("AttackedDirectly", directlyAttacked);
        n.setBoolean("NoAI", noAI);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setVariant(n.getInteger("Variant"));
        if (n.hasKey("EggLayTime", 99)) timeUntilNextEgg = MathHelper.clamp_int(n.getInteger("EggLayTime"), 1, 12000);
        revengeCooldown = MathHelper.clamp_int(n.getInteger("RevengeCooldown"), 0, 104);
        directlyAttacked = n.getBoolean("AttackedDirectly");
        setAnimation(NO_ANIMATION);
        setAttackTarget(null);
        setRevengeTarget(null);
        setNoAI(n.getBoolean("NoAI"));
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        animation = a == null ? NO_ANIMATION : a;
        animationTick = 0;
        // Citadel re-applies the same animation when broadcasting frame zero. Keep its original victim binding.
        if (animation != ANIMATION_SCRATCH) scratchVictim = null;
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
        return new Animation[] { ANIMATION_DODGE_LEFT, ANIMATION_DODGE_RIGHT, ANIMATION_PECK_GROUND, ANIMATION_SCRATCH,
            ANIMATION_PUZZLED };
    }

    public void trace(String label) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("EmuTrace"))
            MobRewind.LOG.info(
                "[EmuTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} hp={} variant={} baby={} anim={}/{} panic={} direct={} target={} egg={}",
                label,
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
                getVariant(),
                isChild(),
                animation == NO_ANIMATION ? 0
                    : java.util.Arrays.asList(getAnimations())
                        .indexOf(animation) + 1,
                animationTick,
                revengeCooldown,
                directlyAttacked,
                getAttackTarget() == null ? -1 : getAttackTarget().getEntityId(),
                timeUntilNextEgg);
    }
}
