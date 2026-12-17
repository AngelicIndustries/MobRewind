/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAISwimBottom;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * Alex's Mobs' sea bear, its April Fools joke: a huge bear of the sea that goes for anyone in the water wearing a
 * sombrero. Standing on a sand circle keeps it off; it points at whoever stands on one and swims away from the circle
 * for a while. Out of the water it flops about.
 */
public final class EntitySeaBear extends EntityWaterMob implements IAnimatedEntity {

    /** Alex's Mobs' semi-aquatic navigator: by path in water and on land. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    public static final Animation ANIMATION_ATTACK = Animation.create(17);
    public static final Animation ANIMATION_POINT = Animation.create(25);
    private static final Animation[] ANIMATIONS = { ANIMATION_POINT, ANIMATION_ATTACK };

    /** Alex's Mobs' sea bear goals. */
    public static final Behavior<EntitySeaBear> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntitySeaBear>targetSelector()
                .add(
                    1,
                    "sombreros",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        10,
                        false,
                        EntitySeaBear::sombrero))
                .build(),
            ModernGoals.<EntitySeaBear>goalSelector()
                .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                .add(2, "attack", AttackGoal::new)
                .add(3, "avoidCircle", AvoidCircleGoal::new)
                .add(4, "swimBottom", p -> new AnimalAISwimBottom<EntitySeaBear>(p, NAV, 1.0D, 7) {

                    @Override
                    public boolean canUse() {
                        return super.canUse() && mob.getAnimation() == NO_ANIMATION;
                    }

                    @Override
                    public boolean canContinueToUse() {
                        return super.canContinueToUse() && mob.getAnimation() == NO_ANIMATION;
                    }
                })
                .add(5, "flop", FlopGoal::new)
                .build(),
            ModernGoals.controls()))
        // AquaticMoveController(this, 1, 10).
        .motor(AquaticMotor.of(1.0F, 10.0F))
        .build();

    public float prevOnLandProgress, onLandProgress;
    int circleCooldown;
    private int[] lastCircle;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntitySeaBear(World world) {
        super(world);
        setSize(2.4F, 1.99F);
    }

    /** Alex's Mobs' {@code SOMBRERO}: wearing a sombrero. */
    private static boolean sombrero(EntityLivingBase e) {
        ItemStack head = e.getEquipmentInSlot(4);
        return head != null && head.getItem() == ModItems.SOMBRERO;
    }

    /** Safe from it: a player in creative, or anyone on a sand circle. */
    public static boolean isMobSafe(Entity e) {
        if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode) return true;
        int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.boundingBox.minY - .01),
            z = MathHelper.floor_double(e.posZ);
        return e.worldObj.getBlock(x, y, z) == ModBlocks.SAND_CIRCLE;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(200);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.325);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return !hasCustomNameTag();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.grizzly_bear.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.grizzly_bear.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:entity.grizzly_bear.death";
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SEA_BEAR_SPAWN_EGG);
    }

    /** Whoever is safe from it, it neither targets nor pushes. */
    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !isMobSafe(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void applyEntityCollision(Entity e) {
        if (!isMobSafe(e)) super.applyEntityCollision(e);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        onLandProgress = MathHelper.clamp_float(onLandProgress + (isInWater() ? -1 : 1), 0, 5);
        if (circleCooldown > 0) {
            circleCooldown--;
            setAttackTarget(null);
            setRevengeTarget(null);
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /** In water it swims with drag, sinking while it has nothing to chase; pointing, it stays put. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (animation == ANIMATION_POINT || !isInWater()) {
            super.moveEntityWithHeading(
                animation == ANIMATION_POINT ? 0 : strafe,
                animation == ANIMATION_POINT ? 0 : forward);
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

    /** Whether the block above a spot is water. */
    private boolean waterAbove(Vec3 at) {
        return worldObj
            .getBlock(
                MathHelper.floor_double(at.xCoord),
                MathHelper.floor_double(at.yCoord) + 1,
                MathHelper.floor_double(at.zCoord))
            .getMaterial() == Material.water;
    }

    /**
     * Alex's Mobs' {@code AttackAI}: it charges anyone it hunts who is in the water and mauls them, six damage every
     * quarter second, unless they stand on a sand circle; then it stops, points at them, and leaves the circle be for
     * five to ten seconds.
     */
    private static final class AttackGoal extends ModernGoal<EntitySeaBear> {

        AttackGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isInWater()
                && target.isEntityAlive()
                && (mob.circleCooldown == 0 || mob.animation == ANIMATION_POINT);
        }

        @Override
        public void tick() {
            EntityLivingBase enemy = mob.getAttackTarget();
            if (enemy == null) return;
            if (mob.animation == ANIMATION_POINT) {
                // It stops and turns its body to point, as Alex's Mobs' lookAt, at its motor's rate.
                navigation().stop();
                float yaw = (float) Math.toDegrees(Math.atan2(enemy.posZ - mob.posZ, enemy.posX - mob.posX)) - 90;
                moveControl().launch(0, mob.motionY, 0, yaw);
                lookControl().setLookAt(enemy, 360, 50);
            } else if (isMobSafe(enemy) && mob.getDistanceToEntity(enemy) < 6) {
                mob.circleCooldown = 100 + random().nextInt(100);
                mob.startAnimation(ANIMATION_POINT);
                lookControl().setLookAt(enemy, 360, 50);
                mob.lastCircle = new int[] { MathHelper.floor_double(enemy.posX), MathHelper.floor_double(enemy.posY),
                    MathHelper.floor_double(enemy.posZ) };
            } else {
                navigation().moveTo(enemy.posX, enemy.posY + enemy.height * .5, enemy.posZ, 1.6D);
                if (mob.canEntityBeSeen(enemy) && mob.getDistanceToEntity(enemy) < 3.5F) {
                    if (mob.animation != ANIMATION_ATTACK) mob.startAnimation(ANIMATION_ATTACK);
                    if (mob.animationTick % 5 == 0) enemy.attackEntityFrom(DamageSource.causeMobDamage(mob), 6);
                }
            }
        }
    }

    /** Alex's Mobs' {@code AvoidCircleAI}: after pointing it swims off, twenty blocks from the circle, in water. */
    private static final class AvoidCircleGoal extends ModernGoal<EntitySeaBear> {

        private Vec3 target;

        AvoidCircleGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.circleCooldown > 0 && mob.lastCircle != null && mob.animation != ANIMATION_POINT;
        }

        @Override
        public void tick() {
            int[] circle = mob.lastCircle;
            if (target == null || mob.getDistanceSq(target.xCoord, target.yCoord, target.zCoord) < 2
                || !mob.waterAbove(target))
                target = RandomPos.away(mob, NAV, 20, 7, RandomPos.Where.WATER, circle[0] + .5, circle[2] + .5);
            if (target != null && mob.waterAbove(target))
                navigation().moveTo(target.xCoord, target.yCoord, target.zCoord, 1.0D);
        }

        @Override
        public void stop() {
            target = null;
        }
    }

    /**
     * Alex's Mobs' sea bear tick on dry land: it bounces about, turning some other way each time, whatever else it is
     * doing, so this goal takes no flags and goes last to have the last word on the hop.
     */
    private static final class FlopGoal extends ModernGoal<EntitySeaBear> {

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
            if (!mob.onGround || mob.isInWater()) return;
            moveControl().launch(
                mob.motionX + (random().nextFloat() * 2 - 1) * .2F,
                mob.motionY + .5,
                mob.motionZ + (random().nextFloat() * 2 - 1) * .2F,
                random().nextFloat() * 360);
        }
    }
}
