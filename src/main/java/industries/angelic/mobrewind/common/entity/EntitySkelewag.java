/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIRandomSwimming;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' skelewag: the skeleton of a swordfish haunting the deep sea, charging swimmers to stab them and
 * slashing about it close up. A zombie rides some, as a drowned does in Alex's Mobs. Out of the water it flops about.
 */
public final class EntitySkelewag extends EntityMob implements IAnimatedEntity {

    /** Alex's Mobs' semi-aquatic navigator: by path in water and on land. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    public static final Animation ANIMATION_STAB = Animation.create(10);
    public static final Animation ANIMATION_SLASH = Animation.create(25);
    private static final Animation[] ANIMATIONS = { ANIMATION_SLASH, ANIMATION_STAB };

    /** Alex's Mobs' skelewag goals; it has no dolphins to hunt in 1.7.10. */
    public static final Behavior<EntitySkelewag> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySkelewag>targetSelector()
                    .add(
                        1,
                        "hurtBy",
                        p -> new TargetGoals.HurtBy<>(p, NAV, false, EntityZombie.class, EntitySkelewag.class))
                    .add(2, "players", p -> new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, true))
                    .build(),
                ModernGoals.<EntitySkelewag>goalSelector()
                    .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(2, "attack", AttackGoal::new)
                    .add(3, "swim", p -> new AnimalAIRandomSwimming<>(p, NAV, 1.0D, 12, 5))
                    .add(4, "flop", FlopGoal::new)
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1, 15).
        .motor(AquaticMotor.of(1.0F, 15.0F))
        .build();

    private static final int VARIANT = 20, SWIM_PITCH = 21;

    public float prevOnLandProgress, onLandProgress, prevSwimPitch;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntitySkelewag(World world) {
        super(world);
        setSize(2.0F, 1.2F);
        experienceValue = 10;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(SWIM_PITCH, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.45);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    /** Its body's pitch, turned toward its swim five degrees a tick; kept apart from its head's pitch. */
    public float getSwimPitch() {
        return dataWatcher.getWatchableObjectFloat(SWIM_PITCH);
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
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
    protected String getLivingSound() {
        return "mobrewind:entity.skelewag.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.skelewag.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SKELEWAG_SPAWN_EGG);
    }

    /**
     * Alex's Mobs' loot: bones; now and then fish bones; rarely its sword. Its rarest drop, a novelty hat, isn't here.
     */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int bones = rand.nextInt(3) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (bones > 0) entityDropItem(new ItemStack(Items.bone, bones), 0);
        if (byPlayer && rand.nextFloat() < .3F + .2F * looting) entityDropItem(new ItemStack(ModItems.FISH_BONES), 0);
        if (byPlayer && rand.nextFloat() < .1F + .05F * looting)
            entityDropItem(new ItemStack(ModItems.SKELEWAG_SWORD), 0);
        if (rand.nextFloat() < .01F + .015F * looting) entityDropItem(new ItemStack(ModItems.NOVELTY_HAT), 0);
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return forSpawnCount ? type == EnumCreatureType.waterCreature : super.isCreatureType(type, false);
    }

    /** Alex's Mobs': in deep water, in the dark, rarely; never on peaceful. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.skelewagSpawnRolls <= 1 || rand.nextInt(MobConfig.skelewagSpawnRolls) == 0)
            && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.getBlock(x, y - 1, z)
                .getMaterial() == Material.water
            && isValidLightLevel()
            && rand.nextInt(40) == 0
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    /** Three in ten are the second kind; one in five comes with a zombie riding it. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        dataWatcher.updateObject(VARIANT, rand.nextFloat() < .3F ? 1 : 0);
        if (!worldObj.isRemote && rand.nextFloat() < .2F) {
            EntityZombie rider = new EntityZombie(worldObj);
            rider.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
            rider.onSpawnWithEgg(null);
            worldObj.spawnEntityInWorld(rider);
            rider.mountEntity(this);
        }
        return super.onSpawnWithEgg(data);
    }

    /** Its rider sits on its back, tipped with its pitch. */
    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double pitch = Math.toRadians(getSwimPitch()), yaw = Math.toRadians(rotationYaw);
        double y = height * .4, z = width * -.2;
        double ry = y * Math.cos(pitch) - z * Math.sin(-pitch), rz = y * Math.sin(-pitch) + z * Math.cos(pitch);
        riddenByEntity
            .setPosition(posX - rz * Math.sin(yaw), posY + ry + riddenByEntity.getYOffset(), posZ + rz * Math.cos(yaw));
        if (riddenByEntity instanceof EntityLivingBase)
            ((EntityLivingBase) riddenByEntity).renderYawOffset = renderYawOffset;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        prevSwimPitch = getSwimPitch();
        boolean onLand = !isInWater() && onGround;
        onLandProgress = MathHelper.clamp_float(onLandProgress + (onLand ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            float pitch = 0, speed = (float) Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            if (speed > .09F)
                pitch = (float) -Math.toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)));
            float now = getSwimPitch();
            Entities.syncAngle(this, SWIM_PITCH, MathHelper.clamp_float(pitch, now - 5, now + 5));
            strike();
            if (onLandProgress >= 5 && riddenByEntity != null) riddenByEntity.mountEntity(null);
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /** The stab lands seven ticks in, with a shove; the slash cuts all about its target every quarter second. */
    private void strike() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || getDistanceToEntity(target) >= 2 + target.width || !canEntityBeSeen(target)) return;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        if (animation == ANIMATION_STAB && animationTick == 7) {
            double yaw = Math.toRadians(rotationYaw);
            motionX += -Math.sin(yaw) * .02;
            motionZ += Math.cos(yaw) * .02;
            ModernKnockback.pullBeforeHit(this, target, 1);
            target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        }
        if (animation == ANIMATION_SLASH && animationTick % 5 == 0 && animationTick > 0 && animationTick < 25) {
            for (Object o : worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, target.boundingBox.expand(2, 2, 2))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (e != this && e != riddenByEntity && !isOnSameTeam(e))
                    e.attackEntityFrom(DamageSource.causeMobDamage(this), damage * .5F);
            }
        }
    }

    /** In water it swims with drag, sinking while it has nothing to chase. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .9;
        motionZ *= .9;
        if (getAttackTarget() == null) motionY -= .005;
        MobLocomotion.updateSwimGait(this);
    }

    void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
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
    public void setAnimation(Animation next) {
        animation = next == null ? NO_ANIMATION : next;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataWatcher.updateObject(VARIANT, tag.getInteger("Variant"));
    }

    /**
     * Alex's Mobs' skelewag {@code AttackGoal}: from more than five blocks off it charges and stabs; close up it stabs
     * or slashes.
     */
    private static final class AttackGoal extends ModernGoal<EntitySkelewag> {

        private boolean charging;

        AttackGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getAttackTarget() != null;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double distance = mob.getDistanceToEntity(target);
            if (distance > 5) charging = true;
            navigation().moveTo(target, charging ? 1.3F : .8F);
            if (distance < 5 + target.width / 2 && mob.animation == NO_ANIMATION) {
                mob.startAnimation(
                    charging ? ANIMATION_STAB : random().nextBoolean() ? ANIMATION_SLASH : ANIMATION_STAB);
                charging = false;
            }
        }

        @Override
        public void stop() {
            charging = false;
        }
    }

    /** Alex's Mobs' skelewag tick on dry land: one tick in five it hops, turning some other way, and rattles. */
    private static final class FlopGoal extends ModernGoal<EntitySkelewag> {

        FlopGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return mob.onGround && !mob.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!mob.onGround || mob.isInWater() || random().nextFloat() >= .2F) return;
            moveControl().launch(
                mob.motionX + (random().nextFloat() * 2 - 1) * .2F,
                mob.motionY + .5,
                mob.motionZ + (random().nextFloat() * 2 - 1) * .2F,
                random().nextFloat() * 360);
            mob.playSound("mobrewind:entity.skelewag.hurt", mob.getSoundVolume(), mob.getSoundPitch());
        }
    }
}
